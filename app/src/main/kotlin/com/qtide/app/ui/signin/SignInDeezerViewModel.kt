package com.qtide.app.ui.signin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.data.SecretNames
import com.qtide.app.data.StoredAccount
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.sources.deezer.DeezerAuth
import com.qtide.core.sources.deezer.DeezerLoginResult
import com.qtide.core.util.AccountLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

sealed interface DeezerSignInState {
    data object Idle : DeezerSignInState
    data object Working : DeezerSignInState
    data class Failed(val message: String, val suggestArl: Boolean = false) : DeezerSignInState
    data class Done(val label: String) : DeezerSignInState
}

/**
 * Deezer sign-in off the main thread: e-mail + password (`DeezerAuth.login`) or the ARL
 * fallback. Both paths validate the ARL with `getUserData` before it is stored in
 * [com.qtide.app.data.SecretStore]. The password never leaves the form, is never stored
 * and is never logged; every network step is cancelled after 20 seconds.
 */
class SignInDeezerViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val http: HttpClient = OkHttpHttpClient()

    private val _state = MutableStateFlow<DeezerSignInState>(DeezerSignInState.Idle)
    val state: StateFlow<DeezerSignInState> = _state.asStateFlow()

    private var passwordFailures = 0
    private var pending: Job? = null

    fun signIn(email: String, password: String) {
        if (_state.value is DeezerSignInState.Working || _state.value is DeezerSignInState.Done) return
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || password.isEmpty()) {
            _state.value = DeezerSignInState.Failed("E-posta ve şifre gerekli.")
            return
        }
        _state.value = DeezerSignInState.Working
        pending = viewModelScope.launch {
            val login = withTimeoutOrNull(TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    try {
                        DeezerAuth.login(trimmedEmail, password, http)
                    } catch (e: IOException) {
                        DeezerLoginResult.Failed(NETWORK_MESSAGE)
                    } catch (e: Exception) {
                        DeezerLoginResult.Failed("Deezer girişi tamamlanamadı.")
                    }
                }
            }
            if (login == null) {
                passwordFailures++
                _state.value = DeezerSignInState.Failed(
                    "Deezer'a ulaşılamadı (zaman aşımı). İnterneti kontrol edip tekrar dene.",
                    suggestArl = passwordFailures >= ARL_SUGGEST_AFTER,
                )
                return@launch
            }
            when (login) {
                is DeezerLoginResult.Failed -> {
                    passwordFailures++
                    _state.value = DeezerSignInState.Failed(
                        login.message,
                        suggestArl = passwordFailures >= ARL_SUGGEST_AFTER,
                    )
                }
                is DeezerLoginResult.Ok -> {
                    val finished = finish(login.arl)
                    if (finished is DeezerSignInState.Failed) passwordFailures++
                    _state.value = finished.copyWithSuggestion()
                }
            }
        }
    }

    fun submitArl(arl: String) {
        if (_state.value is DeezerSignInState.Working || _state.value is DeezerSignInState.Done) return
        val trimmed = arl.trim()
        if (trimmed.isEmpty()) {
            _state.value = DeezerSignInState.Failed("ARL alanı boş.")
            return
        }
        _state.value = DeezerSignInState.Working
        pending = viewModelScope.launch {
            val finished = withTimeoutOrNull(TIMEOUT_MS) {
                withContext(Dispatchers.IO) { finish(trimmed) }
            } ?: DeezerSignInState.Failed(NETWORK_MESSAGE)
            _state.value = finished.copyWithSuggestion()
        }
    }

    /** Aborts the in-flight sign-in (the user pressed İptal). Nothing is stored. */
    fun cancel() {
        pending?.cancel()
        pending = null
        if (_state.value is DeezerSignInState.Working) _state.value = DeezerSignInState.Idle
    }

    fun clearError() {
        if (_state.value is DeezerSignInState.Failed) _state.value = DeezerSignInState.Idle
    }

    private fun DeezerSignInState.copyWithSuggestion(): DeezerSignInState =
        if (this is DeezerSignInState.Failed && passwordFailures >= ARL_SUGGEST_AFTER) {
            copy(suggestArl = true)
        } else {
            this
        }

    private fun finish(arl: String): DeezerSignInState {
        val candidate = SecretSource.of(mapOf(SecretSource.DEEZER_ARL to arl))
        val info = try {
            DeezerAuth.verify(candidate, http)
        } catch (e: IOException) {
            return DeezerSignInState.Failed(NETWORK_MESSAGE)
        } catch (e: Exception) {
            return DeezerSignInState.Failed(REJECTED_MESSAGE)
        } ?: return DeezerSignInState.Failed(REJECTED_MESSAGE)

        if (!container.putSecret(SecretNames.DEEZER_ARL, arl)) {
            container.log.warn("account", "deezer: oturum cihaza kaydedilemedi")
            return DeezerSignInState.Failed("Oturum cihaza kaydedilemedi. Tekrar dene.")
        }
        val label = AccountLabel.format(Service.DEEZER, info.displayName)
        container.settings.saveAccount(
            Service.DEEZER,
            StoredAccount(
                label = label,
                plan = info.plan,
                country = info.country,
                qualitySummary = info.qualitySummary,
            ),
        )
        container.log.info("account", "deezer: giriş başarılı")
        return DeezerSignInState.Done(label)
    }

    companion object {
        private const val TIMEOUT_MS = 20_000L
        private const val ARL_SUGGEST_AFTER = 3
        private val NETWORK_MESSAGE: String
            get() = "Deezer'a ulaşılamadı. İnterneti kontrol edip tekrar dene."
        private val REJECTED_MESSAGE: String
            get() = "Deezer bu oturumu kabul etmedi. ARL'ı kontrol edip tekrar dene."
    }
}
