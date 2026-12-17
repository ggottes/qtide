package com.qtide.app.ui.signin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.data.SecretNames
import com.qtide.app.data.SettingsStore
import com.qtide.app.data.StoredAccount
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.sources.tidal.DeviceLogin
import com.qtide.core.sources.tidal.DevicePoll
import com.qtide.core.sources.tidal.TidalAuth
import com.qtide.core.util.AccountLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

sealed interface TidalSignInState {
    /** Nothing requested yet: the screen shows the "Tidal kodu al" button. */
    data object Idle : TidalSignInState

    /** Requesting a code or verifying a pasted refresh token. */
    data object Starting : TidalSignInState

    /** Code shown; the ViewModel polls Tidal at the login's own interval. */
    data class Code(val login: DeviceLogin) : TidalSignInState

    data class Failed(val message: String) : TidalSignInState

    data class Done(val label: String) : TidalSignInState
}

/**
 * Tidal device-code sign-in: `beginDevice` mints/recalls the code (`tidal.pending.*` keys
 * in [SettingsStore] remember it for its five minutes), the poll loop runs in the
 * ViewModel scope so it keeps going while the app is in the background but stops when
 * the screen is closed, and a successful approval saves the refresh token (never logged)
 * in [com.qtide.app.data.SecretStore] before the account label is stored.
 *
 * A pasted refresh token is the fallback path and runs the same verified finish.
 */
class SignInTidalViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val http: HttpClient = OkHttpHttpClient()

    private val _state = MutableStateFlow<TidalSignInState>(TidalSignInState.Idle)
    val state: StateFlow<TidalSignInState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var finishJob: Job? = null

    /** Requests (or reuses) a device code; [fresh] discards any pending code first. */
    fun requestCode(fresh: Boolean = false) {
        val current = _state.value
        if (current is TidalSignInState.Starting || current is TidalSignInState.Done) return
        pollJob?.cancel()
        pollJob = null
        _state.value = TidalSignInState.Starting
        viewModelScope.launch {
            val begin = withContext(Dispatchers.IO) { beginCode(fresh) }
            when (begin) {
                is BeginOutcome.Ready -> {
                    _state.value = TidalSignInState.Code(begin.login)
                    startPolling(begin.login)
                }
                is BeginOutcome.Failed -> _state.value = TidalSignInState.Failed(begin.message)
            }
        }
    }

    /** Stops polling and returns to the first screen; the pending code stays for its 5 minutes. */
    fun cancel() {
        pollJob?.cancel()
        pollJob = null
        finishJob?.cancel()
        finishJob = null
        if (_state.value !is TidalSignInState.Done) _state.value = TidalSignInState.Idle
    }

    fun submitRefreshToken(token: String) {
        val current = _state.value
        if (current is TidalSignInState.Starting || current is TidalSignInState.Done) return
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            _state.value = TidalSignInState.Failed("Refresh token alanı boş.")
            return
        }
        pollJob?.cancel()
        pollJob = null
        _state.value = TidalSignInState.Starting
        finishJob = viewModelScope.launch {
            val done = withTimeoutOrNull(TIMEOUT_MS) {
                withContext(Dispatchers.IO) { finish(trimmed) }
            } ?: TidalSignInState.Failed(NETWORK_MESSAGE)
            _state.value = done
        }
    }

    // ---- device code flow ------------------------------------------------------

    private sealed interface BeginOutcome {
        data class Ready(val login: DeviceLogin) : BeginOutcome
        data class Failed(val message: String) : BeginOutcome
    }

    private fun beginCode(fresh: Boolean): BeginOutcome {
        val settings = container.settings
        val now = System.currentTimeMillis()
        if (!fresh) {
            val device = settings.tidalPending(SettingsStore.TIDAL_DEVICE_CODE)
            val user = settings.tidalPending(SettingsStore.TIDAL_USER_CODE)
            val until = settings.tidalPending(SettingsStore.TIDAL_EXPIRES_AT)?.toLongOrNull()
            val link = settings.tidalPending(SettingsStore.TIDAL_LINK)
            if (!device.isNullOrBlank() && !user.isNullOrBlank() && until != null && now < until) {
                return BeginOutcome.Ready(
                    DeviceLogin(
                        deviceCode = device,
                        userCode = user,
                        verificationUri = "link.tidal.com",
                        verificationUriComplete = link,
                        expiresIn = ((until - now) / 1000).coerceAtLeast(1),
                        interval = DEFAULT_INTERVAL,
                        link = link ?: TidalAuth.LINK_FALLBACK,
                    ),
                )
            }
        }
        // 30 s re-request guard: never hammer Tidal's device endpoint (fresh or not).
        val asked = settings.tidalPending(SettingsStore.TIDAL_REQUESTED_AT)?.toLongOrNull()
        if (asked != null && now - asked < REQUEST_GUARD_MS) {
            return BeginOutcome.Failed("Tidal kodu az önce istendi. Birkaç saniye sonra tekrar dene.")
        }
        if (fresh) settings.clearTidalPending()
        settings.setTidalPendingRequestedAt(now)
        val login = try {
            TidalAuth.beginDevice(http)
        } catch (e: IOException) {
            return BeginOutcome.Failed(NETWORK_MESSAGE)
        } catch (e: Exception) {
            return BeginOutcome.Failed("Tidal'dan kod alınamadı. Tekrar dene.")
        } ?: return BeginOutcome.Failed("Tidal'dan kod alınamadı. Tekrar dene.")
        settings.saveTidalPending(
            deviceCode = login.deviceCode,
            userCode = login.userCode,
            expiresAt = now + login.expiresIn * 1000,
            requestedAt = now,
            link = login.link,
        )
        return BeginOutcome.Ready(login)
    }

    private fun startPolling(login: DeviceLogin) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            var interval = login.interval.coerceAtLeast(1L)
            val deadline = System.currentTimeMillis() + login.expiresIn * 1000
            while (isActive) {
                delay(interval * 1000)
                if (System.currentTimeMillis() > deadline) {
                    expireCode()
                    return@launch
                }
                val poll = withContext(Dispatchers.IO) {
                    try {
                        TidalAuth.pollDevice(http, login.deviceCode)
                    } catch (e: IOException) {
                        // Network blip while waiting: just poll again on the next tick.
                        DevicePoll.Pending
                    } catch (e: Exception) {
                        DevicePoll.Failed("beklenmeyen yanıt")
                    }
                }
                when (poll) {
                    DevicePoll.Pending -> Unit
                    DevicePoll.SlowDown -> interval += 5
                    DevicePoll.Expired -> {
                        expireCode()
                        return@launch
                    }
                    DevicePoll.Denied -> {
                        container.settings.clearTidalPending()
                        _state.value = TidalSignInState.Failed("Tidal isteği reddedildi. Yeni kod al.")
                        return@launch
                    }
                    is DevicePoll.Ok -> {
                        val done = withContext(Dispatchers.IO) { finish(poll.refreshToken) }
                        _state.value = done
                        return@launch
                    }
                    is DevicePoll.Failed -> {
                        container.settings.clearTidalPending()
                        _state.value = TidalSignInState.Failed("Tidal: ${compact(poll.reason)}")
                        return@launch
                    }
                }
            }
        }
    }

    private fun expireCode() {
        container.settings.clearTidalPending()
        _state.value = TidalSignInState.Failed("Kodun süresi doldu. Yeni kod al.")
    }

    private fun finish(refreshToken: String): TidalSignInState {
        val candidate = SecretSource.of(mapOf(SecretSource.TIDAL_REFRESH_TOKEN to refreshToken))
        val info = try {
            TidalAuth.verify(candidate, http)
        } catch (e: IOException) {
            return TidalSignInState.Failed(NETWORK_MESSAGE)
        } catch (e: Exception) {
            return TidalSignInState.Failed(REJECTED_MESSAGE)
        } ?: return TidalSignInState.Failed(REJECTED_MESSAGE)

        if (!container.putSecret(SecretNames.TIDAL_REFRESH_TOKEN, refreshToken)) {
            container.log.warn("account", "tidal: oturum cihaza kaydedilemedi")
            return TidalSignInState.Failed("Oturum cihaza kaydedilemedi. Tekrar dene.")
        }
        container.settings.clearTidalPending()
        val label = AccountLabel.format(Service.TIDAL, info.country)
        container.settings.saveAccount(
            Service.TIDAL,
            StoredAccount(
                label = label,
                plan = info.plan,
                country = info.country,
                qualitySummary = info.qualitySummary,
            ),
        )
        container.log.info("account", "tidal: giriş başarılı")
        return TidalSignInState.Done(label)
    }

    private fun compact(text: String): String =
        text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ").take(120)

    companion object {
        private const val TIMEOUT_MS = 20_000L
        private const val REQUEST_GUARD_MS = 30_000L
        private const val DEFAULT_INTERVAL = 5L
        private val NETWORK_MESSAGE: String
            get() = "Tidal'a ulaşılamadı. İnterneti kontrol edip tekrar dene."
        private val REJECTED_MESSAGE: String
            get() = "Tidal bu oturumu kabul etmedi. Refresh token'ı kontrol edip tekrar dene."
    }
}
