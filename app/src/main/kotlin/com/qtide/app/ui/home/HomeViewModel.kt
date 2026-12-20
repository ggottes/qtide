package com.qtide.app.ui.home

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.app.data.HealthRecord
import com.qtide.app.data.HealthSnapshot
import com.qtide.app.data.HealthStatus
import com.qtide.app.data.SettingsStore
import com.qtide.app.data.StoredAccount
import com.qtide.app.server.ServiceRegistry
import com.qtide.app.service.ServerController
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.AppState
import com.qtide.app.update.UpdateState
import com.qtide.core.model.Service
import com.qtide.core.server.ServerStatsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single source of truth for the UI: combines the shared server state, settings revision
 * (account labels, onboarding), a manual refresh tick (notification permission) and the
 * session account-health store into [AppState].
 *
 * Connected accounts are verified once per app session when the first view model starts; the
 * result is kept in the shared [com.qtide.app.data.AccountHealthStore] so Home, Services and
 * Service Detail all observe the same pills and "Last check" times.
 */
open class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val refreshTick = MutableStateFlow(0)

    val settings: SettingsStore get() = container.settings

    /** Live server statistics (uptime, request count, bytes sent) shown in the Home hero. */
    val stats: StateFlow<ServerStatsSnapshot> = container.serverStats.state

    /** Update lifecycle observed by the Home update card. */
    val updateState: StateFlow<UpdateState> = container.updates.state

    fun autoCheckUpdatesIfDue() {
        container.updates.autoCheckIfDue()
    }

    fun downloadUpdate() {
        container.updates.download()
    }

    fun cancelUpdate() {
        container.updates.cancelDownload()
    }

    fun installUpdate(): Boolean = container.updates.install()

    fun openInstallSettings(): Boolean = container.updates.openInstallSettings()

    fun canInstallUpdate(): Boolean = container.updates.canInstallFromThisSource()

    /** "Later": hide the Home card for this version until a newer release appears. */
    fun dismissUpdate(version: String) {
        settings.updateDismissedVersion = HomeUpdateCards.dismissedVersionAfterLater(version)
    }

    private val registry by lazy {
        ServiceRegistry.productionBackends(
            container.secretSource,
            appleEngine = container.appleEngine,
            amazonEngine = container.amazonEngine,
        )
    }

    val state: StateFlow<AppState> = combine(
        ServerController.state,
        settings.revision,
        refreshTick,
        container.accountHealth.state,
    ) { _, _, _, health -> snapshot(health) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, snapshot())

    init {
        verifyConnectedOnce()
    }

    fun refresh() {
        refreshTick.value = refreshTick.value + 1
    }

    fun clearAccount(service: Service) {
        container.clearAccount(service)
        refresh()
    }

    fun completeOnboarding() {
        settings.onboardingDone = true
        ServerController.start(getApplication())
        refresh()
    }

    /** Verifies one connected service now and reports the outcome to [onResult] on main. */
    fun verify(service: Service, onResult: ((Boolean) -> Unit)? = null) {
        if (settings.storedAccount(service) == null) return
        if (service in container.accountHealth.state.value.verifying) return
        viewModelScope.launch {
            val ok = verifySuspend(service)
            onResult?.invoke(ok)
        }
    }

    /** Verifies every connected account sequentially, updating pills as each one finishes. */
    fun verifyAll(onDone: ((checked: Int, failed: Int) -> Unit)? = null) {
        viewModelScope.launch {
            var checked = 0
            var failed = 0
            for (service in Service.entries) {
                if (settings.storedAccount(service) == null) continue
                checked++
                if (!verifySuspend(service)) failed++
            }
            onDone?.invoke(checked, failed)
        }
    }

    private fun verifyConnectedOnce() {
        if (!container.accountHealth.claimInitialVerification()) return
        viewModelScope.launch {
            for (service in Service.entries) {
                if (settings.storedAccount(service) != null) verifySuspend(service)
            }
        }
    }

    private suspend fun verifySuspend(service: Service): Boolean {
        val health = container.accountHealth
        if (service in health.state.value.verifying) return true
        health.setVerifying(service, true)
        val now = System.currentTimeMillis()
        return try {
            val info = withContext(Dispatchers.IO) {
                runCatching { registry[service]?.verify(container.secretSource) }
            }
            val account = info.getOrNull()
            if (account != null) {
                val existing = settings.storedAccount(service)
                val updated = StoredAccount(
                    label = existing?.label?.takeIf { it.isNotBlank() }
                        ?: account.labelFor(service).takeIf { it.isNotBlank() }
                        ?: service.displayName,
                    plan = account.plan,
                    country = account.country,
                    qualitySummary = account.qualitySummary,
                )
                if (updated != existing) settings.saveAccount(service, updated)
                health.record(service, HealthRecord(HealthStatus.OK, null, now))
                true
            } else {
                health.record(
                    service,
                    HealthRecord(HealthStatus.NEEDS_REAUTH, verifyFailedMessage(), now),
                )
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            health.record(
                service,
                HealthRecord(HealthStatus.ERROR, verifyFailedMessage(), now),
            )
            false
        } finally {
            health.setVerifying(service, false)
        }
    }

    private fun verifyFailedMessage(): String =
        getApplication<Application>().getString(R.string.service_detail_verify_failed)

    private fun snapshot(health: HealthSnapshot = container.accountHealth.state.value): AppState {
        val failureMessage = verifyFailedMessage()
        val accounts = Service.entries.associateWith { service ->
            val stored = settings.storedAccount(service)
            when {
                stored == null -> AccountUiState.SignedOut
                service in health.verifying -> AccountUiState.Checking
                else -> when (val record = health.records[service]) {
                    null -> stored.toUiState()
                    else -> when (record.status) {
                        HealthStatus.OK -> stored.toUiState()
                        HealthStatus.NEEDS_REAUTH -> AccountUiState.NeedsReauth(record.message ?: failureMessage)
                        HealthStatus.ERROR -> AccountUiState.Error(record.message ?: failureMessage)
                    }
                }
            }
        }
        val targets = selectedTargets()
        return AppState(
            server = ServerController.state.value,
            pathKey = settings.pathKey(),
            accounts = accounts,
            onboardingDone = settings.onboardingDone,
            notificationsAllowed = NotificationManagerCompat.from(getApplication()).areNotificationsEnabled(),
            selectedTargets = targets,
            connectionsOnboarded = settings.connectionsOnboarded,
            verifying = health.verifying,
            lastCheckAt = health.records.mapValues { it.value.checkedAt },
        )
    }

    private fun StoredAccount.toUiState(): AccountUiState.SignedIn = AccountUiState.SignedIn(
        label = label,
        plan = plan,
        country = country,
        qualitySummary = qualitySummary,
    )

    private fun selectedTargets(): Set<com.qtide.app.data.TargetApp> = buildSet {
        if (settings.targetMochy) add(com.qtide.app.data.TargetApp.MOCHY)
        if (settings.targetBitchord) add(com.qtide.app.data.TargetApp.BITCHORD)
        if (settings.targetLastWave) add(com.qtide.app.data.TargetApp.LASTWAVE)
    }

    /** Starts the server (also used by the Home hero retry action). */
    fun startServer() {
        ServerController.start(getApplication())
    }

    fun stopServer() {
        ServerController.stop(getApplication())
    }

    fun restartServer() {
        ServerController.restart(getApplication())
    }

    /** Persists the target-app selection from the picker sheet. */
    fun setTargets(targets: Set<com.qtide.app.data.TargetApp>) {
        settings.targetMochy = com.qtide.app.data.TargetApp.MOCHY in targets
        settings.targetBitchord = com.qtide.app.data.TargetApp.BITCHORD in targets
        settings.targetLastWave = com.qtide.app.data.TargetApp.LASTWAVE in targets
        refresh()
    }
}
