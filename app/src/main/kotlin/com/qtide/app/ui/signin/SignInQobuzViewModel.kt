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
import com.qtide.core.sources.qobuz.QobuzAuth
import com.qtide.core.util.AccountLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

enum class QobuzSignInError {
    EXCHANGE_FAILED,
    TOKEN_REJECTED,
    NETWORK,
    STORE_FAILED,
}

sealed interface QobuzSignInState {
    data object Idle : QobuzSignInState
    data object Working : QobuzSignInState
    data class Failed(val reason: QobuzSignInError) : QobuzSignInState
    data class Done(val label: String) : QobuzSignInState
}

private sealed interface SignInOutcome {
    data class Ok(val label: String) : SignInOutcome
    data class Failed(val reason: QobuzSignInError) : SignInOutcome
}

/**
 * Handles both Qobuz sign-in paths off the main thread: OAuth callback code exchange and
 * manual token paste. A token is verified with `user/get` before anything is stored; the
 * token/app pair live only in [com.qtide.app.data.SecretStore] and are never logged.
 */
class SignInQobuzViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val http: HttpClient = OkHttpHttpClient()

    private val _state = MutableStateFlow<QobuzSignInState>(QobuzSignInState.Idle)
    val state: StateFlow<QobuzSignInState> = _state.asStateFlow()

    fun exchangeCode(code: String, appPair: String) {
        if (_state.value is QobuzSignInState.Working || _state.value is QobuzSignInState.Done) return
        if (code.isBlank()) {
            _state.value = QobuzSignInState.Failed(QobuzSignInError.EXCHANGE_FAILED)
            return
        }
        _state.value = QobuzSignInState.Working
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { exchange(code, appPair) }
            _state.value = outcome.toState()
        }
    }

    fun submitToken(token: String, appPair: String) {
        if (_state.value is QobuzSignInState.Working || _state.value is QobuzSignInState.Done) return
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
            _state.value = QobuzSignInState.Failed(QobuzSignInError.TOKEN_REJECTED)
            return
        }
        _state.value = QobuzSignInState.Working
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { finish(trimmed, appPair) }
            _state.value = outcome.toState()
        }
    }

    fun clearError() {
        if (_state.value is QobuzSignInState.Failed) _state.value = QobuzSignInState.Idle
    }

    private fun SignInOutcome.toState(): QobuzSignInState = when (this) {
        is SignInOutcome.Ok -> QobuzSignInState.Done(label)
        is SignInOutcome.Failed -> QobuzSignInState.Failed(reason)
    }

    private fun exchange(code: String, appPair: String): SignInOutcome {
        val token = try {
            QobuzAuth.exchangeCode(code, http)
        } catch (e: IOException) {
            return SignInOutcome.Failed(QobuzSignInError.NETWORK)
        } catch (e: Exception) {
            return SignInOutcome.Failed(QobuzSignInError.EXCHANGE_FAILED)
        } ?: return SignInOutcome.Failed(QobuzSignInError.EXCHANGE_FAILED)
        return finish(token, appPair)
    }

    private fun finish(token: String, appPair: String): SignInOutcome {
        val trimmedPair = appPair.trim()
        val candidate = buildMap {
            put(SecretSource.QOBUZ_USER_TOKEN, token)
            if (trimmedPair.isNotEmpty()) put(SecretSource.QOBUZ_APP_PAIR, trimmedPair)
        }
        val info = try {
            QobuzAuth.verify(SecretSource.of(candidate), http)
        } catch (e: IOException) {
            return SignInOutcome.Failed(QobuzSignInError.NETWORK)
        } catch (e: Exception) {
            return SignInOutcome.Failed(QobuzSignInError.TOKEN_REJECTED)
        } ?: return SignInOutcome.Failed(QobuzSignInError.TOKEN_REJECTED)

        if (!container.putSecret(SecretNames.QOBUZ_USER_TOKEN, token)) {
            container.log.warn("account", "qobuz: session could not be saved on this device")
            return SignInOutcome.Failed(QobuzSignInError.STORE_FAILED)
        }
        if (trimmedPair.isNotEmpty()) {
            if (!container.putSecret(SecretNames.QOBUZ_APP_PAIR, trimmedPair)) {
                return SignInOutcome.Failed(QobuzSignInError.STORE_FAILED)
            }
        } else {
            container.secrets.remove(SecretNames.QOBUZ_APP_PAIR)
        }

        val label = AccountLabel.format(Service.QOBUZ, info.displayName)
        container.settings.saveAccount(
            Service.QOBUZ,
            StoredAccount(
                label = label,
                plan = info.plan,
                country = info.country,
                qualitySummary = info.qualitySummary,
            ),
        )
        container.accountHealth.clear(Service.QOBUZ)
        container.log.info("account", "qobuz: sign-in successful")
        return SignInOutcome.Ok(label)
    }
}
