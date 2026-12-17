package com.qtide.app.ui.signin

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

    /**
     * Only a real password refusal counts toward the "3 failed attempts -> ARL suggestion"
     * counter. Network errors, timeouts, challenges/captchas and server errors do not.
     */
    fun isCredentialRefusal(failed: DeezerLoginResult.Failed): Boolean {
        if (failed.stage != DeezerLoginStage.PASSWORD_CHECK) return false
        if (failed.retryable || failed.captcha) return false
        return failed.code in CREDENTIAL_CODES || failed.message == "E-posta veya şifre hatalı."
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

    fun timeoutMessage(stage: DeezerLoginStage?): String {
        val label = stageLabel(stage) ?: "giriş"
        return "Deezer'a ulaşılamadı (zaman aşımı, aşama: $label). İnterneti kontrol edip tekrar dene."
    }

    fun stageLabel(stage: DeezerLoginStage?): String? = when (stage) {
        DeezerLoginStage.AUTH_PAGE -> "giriş sayfası"
        DeezerLoginStage.PASSWORD_CHECK -> "şifre denetimi"
        DeezerLoginStage.ARL_FETCH -> "anahtar alma"
        null -> null
    }

    private val CREDENTIAL_CODES = setOf("160", "400", "401", "403")
}
