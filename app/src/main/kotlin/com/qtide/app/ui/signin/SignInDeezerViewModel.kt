package com.qtide.app.ui.signin

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.app.data.SecretNames
import com.qtide.app.data.StoredAccount
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.sources.deezer.DeezerAuth
import com.qtide.core.sources.deezer.DeezerFailure
import com.qtide.core.sources.deezer.DeezerLoginResult
import com.qtide.core.sources.deezer.DeezerLoginStage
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

    /** [stage] is the connect.deezer.com call currently running (null while verifying an ARL). */
    data class Working(val stage: DeezerLoginStage? = null) : DeezerSignInState

    data class Failed(
        val message: String,
        val suggestArl: Boolean = false,
        val stage: DeezerLoginStage? = null,
        val code: String? = null,
        val webFallbackSuggested: Boolean = false,
    ) : DeezerSignInState

    data class Done(val label: String) : DeezerSignInState
}

/**
 * Deezer sign-in off the main thread: e-mail + password (`DeezerAuth.login`), the ARL
 * fallback or the WebView ARL. Every path validates the ARL with `getUserData` before it
 * is stored in [com.qtide.app.data.SecretStore]. The password never leaves the form, is
 * never stored and is never logged; every network attempt is cancelled after 45 seconds.
 * Logs contain only stage/result/code/exception metadata.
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
            _state.value = DeezerSignInState.Failed(string(R.string.signin_deezer_error_credentials_required))
            return
        }
        _state.value = DeezerSignInState.Working(DeezerLoginStage.AUTH_PAGE)
        pending = viewModelScope.launch {
            var lastStage: DeezerLoginStage? = DeezerLoginStage.AUTH_PAGE
            val login = withTimeoutOrNull(DeezerSignInSupport.TIMEOUT_MS) {
                withContext(Dispatchers.IO) {
                    try {
                        DeezerAuth.login(trimmedEmail, password, http) { stage ->
                            lastStage = stage
                            if (_state.value is DeezerSignInState.Working) {
                                _state.value = DeezerSignInState.Working(stage)
                            }
                        }
                    } catch (e: IOException) {
                        DeezerLoginResult.Failed(
                            reason = DeezerFailure.NETWORK_FAILED,
                            stage = lastStage ?: DeezerLoginStage.AUTH_PAGE,
                            retryable = true,
                            webFallbackSuggested = true,
                            exception = exceptionName(e),
                        )
                    } catch (e: Exception) {
                        DeezerLoginResult.Failed(
                            reason = DeezerFailure.UNEXPECTED,
                            stage = lastStage ?: DeezerLoginStage.AUTH_PAGE,
                            retryable = true,
                            webFallbackSuggested = true,
                            exception = exceptionName(e),
                        )
                    }
                }
            }
            if (login == null) {
                val stage = lastStage
                container.log.warn("account", DeezerSignInSupport.timeoutLogLine(stage))
                _state.value = DeezerSignInState.Failed(
                    message = timeoutMessage(stage),
                    suggestArl = passwordFailures >= DeezerSignInSupport.ARL_SUGGEST_AFTER,
                    stage = stage,
                    code = "timeout",
                    webFallbackSuggested = true,
                )
                return@launch
            }
            when (login) {
                is DeezerLoginResult.Failed -> {
                    if (DeezerSignInSupport.isCredentialRefusal(login)) passwordFailures++
                    container.log.warn("account", DeezerSignInSupport.failureLogLine(login))
                    _state.value = DeezerSignInState.Failed(
                        message = failureMessage(login),
                        suggestArl = passwordFailures >= DeezerSignInSupport.ARL_SUGGEST_AFTER,
                        stage = login.stage,
                        code = login.code,
                        webFallbackSuggested = login.webFallbackSuggested,
                    )
                }
                is DeezerLoginResult.Ok -> {
                    val finished = finish(login.arl)
                    _state.value = finished.copyWithSuggestion()
                }
            }
        }
    }

    /** Advanced fallback: pasted ARL from a desktop browser. */
    fun submitArl(arl: String) {
        verifyArl(arl, blankRes = R.string.signin_deezer_error_arl_blank)
    }

    /** WebView fallback: ARL captured from the `www.deezer.com` login cookies. */
    fun submitWebArl(arl: String) {
        verifyArl(arl, blankRes = R.string.signin_deezer_error_web_arl_blank)
    }

    private fun verifyArl(arl: String, @StringRes blankRes: Int) {
        if (_state.value is DeezerSignInState.Working || _state.value is DeezerSignInState.Done) return
        val trimmed = arl.trim()
        if (trimmed.isEmpty()) {
            _state.value = DeezerSignInState.Failed(string(blankRes))
            return
        }
        _state.value = DeezerSignInState.Working(null)
        pending = viewModelScope.launch {
            val finished = withTimeoutOrNull(DeezerSignInSupport.TIMEOUT_MS) {
                withContext(Dispatchers.IO) { finish(trimmed) }
            } ?: DeezerSignInState.Failed(
                message = timeoutMessage(null),
                code = "timeout",
                webFallbackSuggested = true,
            )
            _state.value = finished.copyWithSuggestion()
        }
    }

    /** Aborts the in-flight sign-in (the user pressed Cancel). Nothing is stored. */
    fun cancel() {
        pending?.cancel()
        pending = null
        if (_state.value is DeezerSignInState.Working) _state.value = DeezerSignInState.Idle
    }

    fun clearError() {
        if (_state.value is DeezerSignInState.Failed) _state.value = DeezerSignInState.Idle
    }

    private fun DeezerSignInState.copyWithSuggestion(): DeezerSignInState =
        if (this is DeezerSignInState.Failed && passwordFailures >= DeezerSignInSupport.ARL_SUGGEST_AFTER) {
            copy(suggestArl = true)
        } else {
            this
        }

    private fun finish(arl: String): DeezerSignInState {
        val candidate = SecretSource.of(mapOf(SecretSource.DEEZER_ARL to arl))
        val info = try {
            DeezerAuth.verify(candidate, http)
        } catch (e: IOException) {
            container.log.warn("account", "deezer verify: result=failed exception=${exceptionName(e)}")
            return DeezerSignInState.Failed(
                message = string(R.string.signin_deezer_error_network),
                stage = DeezerLoginStage.ARL_FETCH,
                webFallbackSuggested = true,
            )
        } catch (e: Exception) {
            container.log.warn("account", "deezer verify: result=failed exception=${exceptionName(e)}")
            return DeezerSignInState.Failed(string(R.string.signin_deezer_error_rejected))
        } ?: run {
            container.log.warn("account", "deezer verify: result=failed")
            return DeezerSignInState.Failed(string(R.string.signin_deezer_error_rejected))
        }

        if (!container.putSecret(SecretNames.DEEZER_ARL, arl)) {
            container.log.warn("account", "deezer: session could not be saved on this device")
            return DeezerSignInState.Failed(string(R.string.signin_deezer_error_store))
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
        container.accountHealth.clear(Service.DEEZER)
        container.log.info("account", "deezer: sign-in successful")
        return DeezerSignInState.Done(label)
    }

    private fun failureMessage(failed: DeezerLoginResult.Failed): String {
        val message = DeezerSignInSupport.failureMessage(failed)
        return when {
            message.code != null -> string(message.res, message.code)
            message.stage != null -> string(message.res, stageLabel(message.stage))
            else -> string(message.res)
        }
    }

    private fun timeoutMessage(stage: DeezerLoginStage?): String {
        val res = DeezerSignInSupport.timeoutMessageRes(stage)
        return if (stage == null) string(res) else string(res, stageLabel(stage))
    }

    private fun stageLabel(stage: DeezerLoginStage): String =
        string(DeezerSignInSupport.stageLabelRes(stage))

    private fun string(@StringRes res: Int, vararg args: Any): String =
        getApplication<Application>().getString(res, *args)

    private fun exceptionName(e: Exception): String =
        e.javaClass.simpleName.ifBlank { e.javaClass.name.substringAfterLast('.') }
}
