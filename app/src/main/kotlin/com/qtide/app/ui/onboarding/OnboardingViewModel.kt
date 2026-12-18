package com.qtide.app.ui.onboarding

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.data.InstalledTarget
import com.qtide.app.data.OnboardingPlan
import com.qtide.app.data.OnboardingStep
import com.qtide.app.data.SettingsStore
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.core.model.Service
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Outcome of pressing the final "start server and finish" button. */
sealed interface OnboardingFinish {
    data object Idle : OnboardingFinish
    data object Waiting : OnboardingFinish
    data class PortBusy(val port: Int) : OnboardingFinish
    data class Error(val message: String) : OnboardingFinish
    data object Timeout : OnboardingFinish
    data object Done : OnboardingFinish
}

data class OnboardingUi(
    val plan: OnboardingPlan,
    val step: OnboardingStep,
    val installed: Map<TargetApp, InstalledTarget?>,
    val rerun: Boolean,
    val finish: OnboardingFinish,
    val serverState: ServerState,
    val language: String,
    val stepNumber: Int,
    val stepCount: Int,
)

/**
 * Drives the onboarding wizard: step navigation, persisted selections (targets/services live in
 * [SettingsStore], the step and skipped services in [SavedStateHandle] so rotation, language
 * changes and process death resume in place), the sign-in queue and the final server start.
 * Accounts are only ever read here; re-running onboarding never clears them. A re-run skips
 * the language step (language lives in Settings) so the wizard shows 5/6 steps instead of 6/7.
 */
class OnboardingViewModel(app: Application, private val handle: SavedStateHandle) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val settings: SettingsStore get() = container.settings

    /** True when onboarding was already completed once (re-run from Settings). */
    val rerun: Boolean = settings.onboardingDone

    private val installedState = MutableStateFlow(scanTargets())
    private var selectedTargets: Set<TargetApp> = initialTargets()
    private var wanted: Set<Service> = storedWanted()
    private var skipped: Set<Service> = restoreSkipped()
    private var currentStep: OnboardingStep = restoreStep()
    private var finishState: OnboardingFinish = OnboardingFinish.Idle

    private val _ui = MutableStateFlow(buildUi())
    val ui: StateFlow<OnboardingUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            ServerController.state.collect { state ->
                // A late start (after a timeout/port-busy/error card) still completes the wizard:
                // once the server is actually running there is nothing left to retry.
                val retrying = finishState.let {
                    it is OnboardingFinish.Waiting ||
                        it is OnboardingFinish.PortBusy ||
                        it is OnboardingFinish.Error ||
                        it is OnboardingFinish.Timeout
                }
                if (state is ServerState.Running && retrying) {
                    complete()
                } else {
                    recompute()
                }
            }
        }
    }

    private fun scanTargets(): Map<TargetApp, InstalledTarget?> =
        runCatching { TargetApps.scan(getApplication<Application>().packageManager) }
            .getOrDefault(emptyMap())

    private fun storedTargets(): Set<TargetApp> = buildSet {
        if (settings.targetMochy) add(TargetApp.MOCHY)
        if (settings.targetBitchord) add(TargetApp.BITCHORD)
        if (settings.targetLastWave) add(TargetApp.LASTWAVE)
    }

    /** Installed targets are preselected on a fresh install; existing choices win otherwise. */
    private fun initialTargets(): Set<TargetApp> {
        if (handle.get<Boolean>(KEY_TARGETS_TOUCHED) == true) return storedTargets()
        val stored = storedTargets()
        if (stored.isNotEmpty() || settings.onboardingTargetsDone) return stored
        return installedState.value.filterValues { it != null }.keys
    }

    private fun storedWanted(): Set<Service> = settings.servicesWanted
        .mapNotNull { Service.fromSlug(it) }
        .toSet()

    private fun restoreSkipped(): Set<Service> =
        handle.get<ArrayList<String>>(KEY_SKIPPED).orEmpty().mapNotNull { Service.fromSlug(it) }.toSet()

    private fun restoreStep(): OnboardingStep {
        val saved = handle.get<String>(KEY_STEP)?.let { name ->
            OnboardingStep.entries.firstOrNull { it.name == name }
        }
        return saved ?: if (rerun) OnboardingStep.WELCOME else OnboardingStep.LANGUAGE
    }

    private fun signedIn(): Set<Service> =
        Service.entries.filter { settings.storedAccount(it) != null }.toSet()

    private fun notificationsAllowed(): Boolean =
        NotificationManagerCompat.from(getApplication()).areNotificationsEnabled()

    private fun batteryExempt(): Boolean = runCatching {
        val pm = getApplication<Application>().getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(getApplication<Application>().packageName)
    }.getOrDefault(false)

    private fun buildUi(): OnboardingUi {
        val installedNow = installedState.value
        val plan = OnboardingPlan(
            installed = installedNow.filterValues { it != null }.keys,
            selectedTargets = selectedTargets,
            signedIn = signedIn(),
            wantedServices = wanted,
            skippedServices = skipped,
            notificationsGranted = notificationsAllowed(),
            batteryExempt = batteryExempt(),
            showLanguage = !rerun,
        )
        val step = plan.nearest(currentStep)
        if (step != currentStep) {
            currentStep = step
            handle[KEY_STEP] = step.name
        }
        return OnboardingUi(
            plan = plan,
            step = step,
            installed = installedNow,
            rerun = rerun,
            finish = finishState,
            serverState = ServerController.state.value,
            language = settings.language,
            stepNumber = plan.steps.indexOf(step) + 1,
            stepCount = plan.steps.size,
        )
    }

    private fun recompute() {
        _ui.value = buildUi()
    }

    private fun goTo(step: OnboardingStep) {
        currentStep = step
        handle[KEY_STEP] = step.name
        if (step != OnboardingStep.FINISH && finishState !is OnboardingFinish.Waiting) {
            finishState = OnboardingFinish.Idle
        }
        recompute()
    }

    /** Jumps to [step] when it is part of the current plan (summary rows editing a choice). */
    fun jumpTo(step: OnboardingStep) {
        if (finishState is OnboardingFinish.Waiting) return
        if (step in _ui.value.plan.steps) goTo(step)
    }

    // --- Language step ---

    /** Persists the chosen language; the screen applies it and recreates the activity. */
    fun setLanguage(tag: String) {
        settings.language = tag
        recompute()
    }

    // --- Targets step ---

    fun rescanTargets() {
        installedState.value = scanTargets()
        recompute()
    }

    fun setTargets(targets: Set<TargetApp>) {
        selectedTargets = targets
        handle[KEY_TARGETS_TOUCHED] = true
        settings.targetMochy = TargetApp.MOCHY in targets
        settings.targetBitchord = TargetApp.BITCHORD in targets
        settings.targetLastWave = TargetApp.LASTWAVE in targets
        recompute()
    }

    // --- Services step ---

    fun toggleService(service: Service, wantedNow: Boolean) {
        wanted = if (wantedNow) wanted + service else wanted - service
        settings.servicesWanted = wanted.map { it.slug }.toSet()
        recompute()
    }

    // --- Sign-in queue ---

    /**
     * Called after a sign-in screen reports success. The account label must be stored first
     * (token/ARL saved and verified by the sign-in screen); otherwise the service stays queued.
     */
    fun onSignedIn(service: Service): Service? {
        if (settings.storedAccount(service) == null) {
            recompute()
            return null
        }
        recompute()
        val next = _ui.value.plan.signInQueue.firstOrNull()
        if (next == null) goTo(OnboardingStep.PERMISSIONS)
        return next
    }

    /** Removes [service] from the queue and returns the next one, or null when done. */
    fun onSkipped(service: Service): Service? {
        skipped = skipped + service
        handle[KEY_SKIPPED] = ArrayList(skipped.map { it.slug })
        recompute()
        val next = _ui.value.plan.signInQueue.firstOrNull()
        if (next == null) goTo(OnboardingStep.PERMISSIONS)
        return next
    }

    // --- Permissions step ---

    fun refreshPermissions() {
        recompute()
    }

    // --- Navigation ---

    fun next() {
        val snapshot = _ui.value
        when (snapshot.step) {
            OnboardingStep.TARGETS -> {
                handle[KEY_TARGETS_TOUCHED] = true
                settings.targetMochy = TargetApp.MOCHY in selectedTargets
                settings.targetBitchord = TargetApp.BITCHORD in selectedTargets
                settings.targetLastWave = TargetApp.LASTWAVE in selectedTargets
                settings.onboardingTargetsDone = true
            }
            OnboardingStep.SERVICES -> settings.servicesWanted = wanted.map { it.slug }.toSet()
            else -> Unit
        }
        val target = snapshot.plan.next(snapshot.step) ?: return
        goTo(target)
    }

    fun previous() {
        if (finishState is OnboardingFinish.Waiting) return
        val snapshot = _ui.value
        val target = snapshot.plan.previous(snapshot.step) ?: return
        goTo(target)
    }

    // --- Finish step ---

    /**
     * Persists the selections and completes onboarding. Starts the server only when it is not
     * already running and waits up to 3 s for Running; on PortBusy/Error/timeout the UI offers
     * retry or "finish anyway".
     */
    fun finish() {
        if (finishState is OnboardingFinish.Waiting || finishState is OnboardingFinish.Done) return
        persistSelections()
        val server = ServerController.state.value
        if (server is ServerState.Running) {
            complete()
            return
        }
        finishState = OnboardingFinish.Waiting
        recompute()
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (server !is ServerState.Starting) ServerController.start(app)
            val outcome = withTimeoutOrNull(START_TIMEOUT_MS) {
                ServerController.state.first {
                    it is ServerState.Running || it is ServerState.PortBusy || it is ServerState.Error
                }
            }
            finishState = when (outcome) {
                is ServerState.Running -> return@launch complete()
                is ServerState.PortBusy -> OnboardingFinish.PortBusy(outcome.port)
                is ServerState.Error -> OnboardingFinish.Error(outcome.message)
                null -> when (val now = ServerController.state.value) {
                    is ServerState.Running -> return@launch complete()
                    is ServerState.PortBusy -> OnboardingFinish.PortBusy(now.port)
                    is ServerState.Error -> OnboardingFinish.Error(now.message)
                    ServerState.Starting, ServerState.Stopped -> OnboardingFinish.Timeout
                }
                ServerState.Starting, ServerState.Stopped -> OnboardingFinish.Timeout
            }
            recompute()
        }
    }

    /** Marks onboarding done even if the server could not be started (PortBusy/Error/timeout). */
    fun finishAnyway() {
        persistSelections()
        complete()
    }

    private fun persistSelections() {
        settings.targetMochy = TargetApp.MOCHY in selectedTargets
        settings.targetBitchord = TargetApp.BITCHORD in selectedTargets
        settings.targetLastWave = TargetApp.LASTWAVE in selectedTargets
        settings.onboardingTargetsDone = true
        settings.servicesWanted = wanted.map { it.slug }.toSet()
    }

    private fun complete() {
        persistSelections()
        settings.onboardingDone = true
        finishState = OnboardingFinish.Done
        recompute()
    }

    private companion object {
        const val KEY_STEP = "onboarding_step"
        const val KEY_SKIPPED = "onboarding_skipped"
        const val KEY_TARGETS_TOUCHED = "onboarding_targets_touched"
        const val START_TIMEOUT_MS = 3_000L
    }
}
