package com.qtide.app.ui.signin

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.app.data.StoredAccount
import com.qtide.core.model.AccountInfo
import com.qtide.core.model.Service
import com.qtide.core.sources.apple.AppleClient
import com.qtide.core.sources.apple.AppleException
import com.qtide.core.sources.apple.AppleLoginResult
import com.qtide.core.sources.apple.AppleLoginStatus
import com.qtide.core.util.AccountLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AppleSignInState {
    /** Waiting for the Apple ID e-mail and password. */
    data object Idle : AppleSignInState

    /** Signing in with the password ([verifyingCode] when a 2FA code was submitted too). */
    data class Working(val verifyingCode: Boolean) : AppleSignInState

    /** Apple asked for two-factor authentication: the screen reveals the 6-digit code field. */
    data object NeedsTwoFactor : AppleSignInState

    data class Failed(
        @param:StringRes val messageRes: Int,
        /** True when the failure happened while verifying a 2FA code, so the code field stays visible. */
        val needsTwoFactor: Boolean = false,
    ) : AppleSignInState

    data class Done(val label: String) : AppleSignInState
}

/**
 * Apple Music sign-in through the embedded Hiro runtime: the screen collects the Apple ID
 * e-mail, password and (when Apple asks for it) the 6-digit two-factor code, and passes
 * them straight to [com.qtide.core.sources.apple.AppleEngine.login] on an IO thread.
 * Password and code are never stored in the ViewModel, settings or logs. Hiro persists the
 * resulting session under `filesDir/apple_state`; a successful sign-in only saves the
 * non-secret account label in [com.qtide.app.data.SettingsStore].
 */
class SignInAppleViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container

    private val _state = MutableStateFlow<AppleSignInState>(AppleSignInState.Idle)
    val state: StateFlow<AppleSignInState> = _state.asStateFlow()

    /**
     * One sign-in attempt. [code] is empty on the first try; when the state is
     * [AppleSignInState.NeedsTwoFactor] the same e-mail/password plus the 6-digit code are
     * submitted together (Hiro validates the code inside the login call).
     */
    fun submit(email: String, password: String, code: String) {
        val current = _state.value
        if (current is AppleSignInState.Working || current is AppleSignInState.Done) return
        val account = email.trim()
        val secret = password
        val otp = code.trim()
        if (account.isEmpty() || secret.isEmpty()) {
            _state.value = AppleSignInState.Failed(R.string.signin_apple_error_credentials_required)
            return
        }
        val needsCode = expectsCode(current)
        if (needsCode && otp.length != CODE_LENGTH) {
            _state.value = AppleSignInState.Failed(R.string.signin_apple_error_code_invalid, needsTwoFactor = true)
            return
        }
        _state.value = AppleSignInState.Working(verifyingCode = needsCode)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    container.appleEngine.login(account, secret, otp)
                } catch (e: AppleException) {
                    AppleLoginResult(AppleLoginStatus.FAILED, reason = "network", message = e.message.orEmpty())
                } catch (e: Exception) {
                    AppleLoginResult(AppleLoginStatus.FAILED, message = e.message.orEmpty())
                }
            }
            _state.value = if (result.status == AppleLoginStatus.OK) {
                finish(account, result)
            } else {
                toState(result, needsCode)
            }
        }
    }

    /** Returns to the initial screen (after navigating back or skipping). */
    fun reset() {
        if (_state.value is AppleSignInState.Done) return
        _state.value = AppleSignInState.Idle
    }

    private fun finish(account: String, result: AppleLoginResult): AppleSignInState {
        val country = result.country.trim().uppercase()
        val info = AccountInfo(
            displayName = AccountLabel.maskEmail(account),
            plan = PLAN,
            country = country,
            qualitySummary = QUALITY_SUMMARY,
        )
        val label = AccountLabel.format(Service.APPLE, country)
        container.settings.saveAccount(
            Service.APPLE,
            StoredAccount(
                label = label,
                plan = info.plan,
                country = info.country,
                qualitySummary = info.qualitySummary,
            ),
        )
        container.accountHealth.clear(Service.APPLE)
        container.log.info("account", "apple: sign-in successful")
        return AppleSignInState.Done(label)
    }

    private fun toState(result: AppleLoginResult, wasVerifyingCode: Boolean): AppleSignInState =
        when (result.status) {
            AppleLoginStatus.OK -> AppleSignInState.Idle
            AppleLoginStatus.NEEDS_TWO_FACTOR -> AppleSignInState.NeedsTwoFactor
            AppleLoginStatus.BAD_TWO_FACTOR -> AppleSignInState.Failed(
                R.string.signin_apple_error_bad_code,
                needsTwoFactor = true,
            )
            AppleLoginStatus.FAILED -> AppleSignInState.Failed(
                when (result.reason) {
                    "device_limit" -> R.string.signin_apple_error_device_limit
                    "storage" -> R.string.signin_apple_error_store
                    "network" -> R.string.signin_apple_error_network
                    else -> if (wasVerifyingCode) {
                        R.string.signin_apple_error_bad_code
                    } else {
                        R.string.signin_apple_error_rejected
                    }
                },
                needsTwoFactor = wasVerifyingCode,
            )
        }

    companion object {
        const val CODE_LENGTH: Int = 6
        const val PLAN: String = "Appel Music"
        const val QUALITY_SUMMARY: String = AppleClient.QUALITY_SUMMARY

        /** Whether [state] should keep the verification code field on screen. */
        fun expectsCode(state: AppleSignInState): Boolean =
            state is AppleSignInState.NeedsTwoFactor ||
                (state is AppleSignInState.Failed && state.needsTwoFactor)
    }
}
