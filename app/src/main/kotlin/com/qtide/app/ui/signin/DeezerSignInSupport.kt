package com.qtide.app.ui.signin

import androidx.annotation.StringRes
import com.qtide.app.R
import com.qtide.core.sources.deezer.DeezerFailure
import com.qtide.core.sources.deezer.DeezerLoginResult
import com.qtide.core.sources.deezer.DeezerLoginStage

/**
 * Pure helpers shared by the Deezer sign-in ViewModel/screen and its JVM unit tests.
 * Nothing here ever receives or formats the e-mail, password, hash, token, sid or ARL;
 * log lines carry only stage, result, numeric code and exception class name.
 */
internal object DeezerSignInSupport {
    const val TIMEOUT_MS = 45_000L
    const val ARL_SUGGEST_AFTER = 3

    /** Localized message key plus the single format argument it needs, if any. */
    internal data class FailureMessage(
        @param:StringRes val res: Int,
        val code: String? = null,
        val stage: DeezerLoginStage? = null,
    )

    /**
     * Only a real password refusal counts toward the "3 failed attempts -> ARL suggestion"
     * counter. Network errors, timeouts, challenges/captchas and server errors do not.
     */
    fun isCredentialRefusal(failed: DeezerLoginResult.Failed): Boolean {
        if (failed.stage != DeezerLoginStage.PASSWORD_CHECK) return false
        if (failed.retryable || failed.captcha) return false
        return failed.reason == DeezerFailure.BAD_CREDENTIALS || failed.code in CREDENTIAL_CODES
    }

    /** Maps a structured core failure to the localized string resource shown to the user. */
    fun failureMessage(failed: DeezerLoginResult.Failed): FailureMessage = when (failed.reason) {
        DeezerFailure.AUTH_PAGE_HTTP -> FailureMessage(R.string.signin_deezer_error_auth_page_http, code = failed.code)
        DeezerFailure.NO_SESSION_COOKIE -> FailureMessage(R.string.signin_deezer_error_no_session_cookie)
        DeezerFailure.BAD_CREDENTIALS -> FailureMessage(R.string.signin_deezer_error_bad_credentials)
        DeezerFailure.PASSWORD_CHECK_HTTP -> FailureMessage(R.string.signin_deezer_error_password_http, code = failed.code)
        DeezerFailure.PASSWORD_RESPONSE_UNREADABLE -> FailureMessage(R.string.signin_deezer_error_response_unreadable)
        DeezerFailure.ARL_HTTP -> FailureMessage(R.string.signin_deezer_error_arl_http, code = failed.code)
        DeezerFailure.ARL_NOT_RETURNED ->
            if (failed.code != null) {
                FailureMessage(R.string.signin_deezer_error_arl_not_returned_code, code = failed.code)
            } else {
                FailureMessage(R.string.signin_deezer_error_arl_not_returned)
            }
        DeezerFailure.ARL_MISSING -> FailureMessage(R.string.signin_deezer_error_arl_missing)
        DeezerFailure.CODE_150 -> FailureMessage(R.string.signin_deezer_error_code_150)
        DeezerFailure.CAPTCHA -> FailureMessage(R.string.signin_deezer_error_captcha)
        DeezerFailure.PASSWORD_REFUSED_CODE -> FailureMessage(R.string.signin_deezer_error_refused_code, code = failed.code)
        DeezerFailure.PASSWORD_REFUSED -> FailureMessage(R.string.signin_deezer_error_password_refused)
        DeezerFailure.REDIRECT_UNEXPECTED -> FailureMessage(R.string.signin_deezer_error_redirect_unexpected, code = failed.code)
        DeezerFailure.TOO_MANY_REDIRECTS -> FailureMessage(R.string.signin_deezer_error_too_many_redirects)
        DeezerFailure.UNSAFE_REDIRECT -> FailureMessage(R.string.signin_deezer_error_unsafe_redirect)
        DeezerFailure.DNS_FAILED -> FailureMessage(R.string.signin_deezer_error_dns)
        DeezerFailure.TIMEOUT -> FailureMessage(R.string.signin_deezer_error_auth_timeout_stage, stage = failed.stage)
        DeezerFailure.TLS_FAILED -> FailureMessage(R.string.signin_deezer_error_tls, stage = failed.stage)
        DeezerFailure.CONNECT_FAILED -> FailureMessage(R.string.signin_deezer_error_connect, stage = failed.stage)
        DeezerFailure.NETWORK_FAILED -> FailureMessage(R.string.signin_deezer_error_network_stage, stage = failed.stage)
        DeezerFailure.RATE_LIMITED -> FailureMessage(R.string.signin_deezer_error_rate_limited)
        DeezerFailure.BOT_CHALLENGE -> FailureMessage(R.string.signin_deezer_error_bot_challenge)
        DeezerFailure.UNEXPECTED -> FailureMessage(R.string.signin_deezer_error_unexpected)
    }

    /** Safe diagnostics line for a failed direct login attempt. */
    fun failureLogLine(failed: DeezerLoginResult.Failed): String {
        val code = failed.code?.takeIf { it.isNotBlank() } ?: "-"
        val exception = failed.exception?.takeIf { it.isNotBlank() }
        return buildString {
            append("deezer login: stage=")
            append(failed.stage.name.lowercase())
            append(" result=failed code=")
            append(code)
            if (exception != null) {
                append(" exception=")
                append(exception)
            }
        }
    }

    /** Safe diagnostics line for a timeout (no exception class from the caller). */
    fun timeoutLogLine(stage: DeezerLoginStage?): String =
        "deezer login: stage=${(stage ?: DeezerLoginStage.AUTH_PAGE).name.lowercase()} result=failed code=timeout"

    /** Resource for the timeout message; the staged variant takes the short stage label. */
    @StringRes
    fun timeoutMessageRes(stage: DeezerLoginStage?): Int =
        if (stage == null) R.string.signin_deezer_error_timeout else R.string.signin_deezer_error_timeout_stage

    /** Short localized stage label used in error details. */
    @StringRes
    fun stageLabelRes(stage: DeezerLoginStage): Int = when (stage) {
        DeezerLoginStage.AUTH_PAGE -> R.string.signin_deezer_stage_short_auth_page
        DeezerLoginStage.PASSWORD_CHECK -> R.string.signin_deezer_stage_short_password_check
        DeezerLoginStage.ARL_FETCH -> R.string.signin_deezer_stage_short_arl_fetch
    }

    private val CREDENTIAL_CODES = setOf("160", "400", "401", "403")
}
