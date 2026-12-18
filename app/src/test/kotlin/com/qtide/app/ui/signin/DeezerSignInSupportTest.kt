package com.qtide.app.ui.signin

import com.qtide.app.R
import com.qtide.core.sources.deezer.DeezerFailure
import com.qtide.core.sources.deezer.DeezerLoginResult
import com.qtide.core.sources.deezer.DeezerLoginStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeezerSignInSupportTest {

    private fun failed(
        reason: DeezerFailure = DeezerFailure.BAD_CREDENTIALS,
        stage: DeezerLoginStage = DeezerLoginStage.PASSWORD_CHECK,
        code: String? = "160",
        retryable: Boolean = false,
        captcha: Boolean = false,
        exception: String? = null,
    ) = DeezerLoginResult.Failed(
        reason = reason,
        stage = stage,
        code = code,
        retryable = retryable,
        captcha = captcha,
        exception = exception,
    )

    @Test
    fun onlyPasswordRefusalsCountAsCredentialFailures() {
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(reason = DeezerFailure.BAD_CREDENTIALS, code = "160")))
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(reason = DeezerFailure.BAD_CREDENTIALS, code = null)))
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(reason = DeezerFailure.BAD_CREDENTIALS, code = "403")))

        assertFalse(
            DeezerSignInSupport.isCredentialRefusal(
                failed(reason = DeezerFailure.CODE_150, code = "150"),
            ),
        )
        assertFalse(
            DeezerSignInSupport.isCredentialRefusal(
                failed(reason = DeezerFailure.PASSWORD_REFUSED, code = null),
            ),
        )
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(code = "timeout", retryable = true)))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(code = "160", captcha = true)))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(stage = DeezerLoginStage.AUTH_PAGE, code = "160")))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(stage = DeezerLoginStage.ARL_FETCH, code = "160")))
        assertFalse(
            DeezerSignInSupport.isCredentialRefusal(
                failed(reason = DeezerFailure.NETWORK_FAILED, code = "160", retryable = true),
            ),
        )
    }

    @Test
    fun failureLogLineContainsOnlyStageResultCodeAndException() {
        val line = DeezerSignInSupport.failureLogLine(
            failed(
                reason = DeezerFailure.BAD_CREDENTIALS,
                stage = DeezerLoginStage.PASSWORD_CHECK,
                code = "160",
            ),
        )
        assertEquals("deezer login: stage=password_check result=failed code=160", line)
        assertFalse(line.contains("@"))

        val dns = DeezerSignInSupport.failureLogLine(
            failed(
                reason = DeezerFailure.DNS_FAILED,
                stage = DeezerLoginStage.AUTH_PAGE,
                code = null,
                retryable = true,
                exception = "UnknownHostException",
            ),
        )
        assertEquals(
            "deezer login: stage=auth_page result=failed code=- exception=UnknownHostException",
            dns,
        )
        assertFalse(dns.contains("token"))
        assertFalse(dns.contains("connect.deezer.com"))
    }

    @Test
    fun timeoutLinesAndMessagesIncludeStageWithoutSecrets() {
        assertEquals(
            "deezer login: stage=auth_page result=failed code=timeout",
            DeezerSignInSupport.timeoutLogLine(null),
        )
        assertEquals(
            "deezer login: stage=arl_fetch result=failed code=timeout",
            DeezerSignInSupport.timeoutLogLine(DeezerLoginStage.ARL_FETCH),
        )
        assertEquals(
            R.string.signin_deezer_error_timeout_stage,
            DeezerSignInSupport.timeoutMessageRes(DeezerLoginStage.PASSWORD_CHECK),
        )
        assertEquals(R.string.signin_deezer_error_timeout, DeezerSignInSupport.timeoutMessageRes(null))

        val timeout = DeezerSignInSupport.failureMessage(
            failed(reason = DeezerFailure.TIMEOUT, stage = DeezerLoginStage.PASSWORD_CHECK, code = null, retryable = true),
        )
        assertEquals(R.string.signin_deezer_error_auth_timeout_stage, timeout.res)
        assertEquals(DeezerLoginStage.PASSWORD_CHECK, timeout.stage)
    }

    @Test
    fun failureReasonsMapToLocalizedResources() {
        assertEquals(
            R.string.signin_deezer_error_bad_credentials,
            DeezerSignInSupport.failureMessage(failed(reason = DeezerFailure.BAD_CREDENTIALS)).res,
        )
        val http = DeezerSignInSupport.failureMessage(
            failed(reason = DeezerFailure.AUTH_PAGE_HTTP, stage = DeezerLoginStage.AUTH_PAGE, code = "503", retryable = true),
        )
        assertEquals(R.string.signin_deezer_error_auth_page_http, http.res)
        assertEquals("503", http.code)

        val arlCode = DeezerSignInSupport.failureMessage(
            failed(reason = DeezerFailure.ARL_NOT_RETURNED, stage = DeezerLoginStage.ARL_FETCH, code = "700"),
        )
        assertEquals(R.string.signin_deezer_error_arl_not_returned_code, arlCode.res)
        assertEquals("700", arlCode.code)

        val arlPlain = DeezerSignInSupport.failureMessage(
            failed(reason = DeezerFailure.ARL_NOT_RETURNED, stage = DeezerLoginStage.ARL_FETCH, code = null),
        )
        assertEquals(R.string.signin_deezer_error_arl_not_returned, arlPlain.res)

        val dns = DeezerSignInSupport.failureMessage(
            failed(reason = DeezerFailure.DNS_FAILED, stage = DeezerLoginStage.AUTH_PAGE, code = null, retryable = true),
        )
        assertEquals(R.string.signin_deezer_error_dns, dns.res)
    }

    @Test
    fun labelsAndConstantsMatchPlan() {
        assertEquals(45_000L, DeezerSignInSupport.TIMEOUT_MS)
        assertEquals(3, DeezerSignInSupport.ARL_SUGGEST_AFTER)
        assertEquals(R.string.signin_deezer_stage_short_auth_page, DeezerSignInSupport.stageLabelRes(DeezerLoginStage.AUTH_PAGE))
        assertEquals(R.string.signin_deezer_stage_short_password_check, DeezerSignInSupport.stageLabelRes(DeezerLoginStage.PASSWORD_CHECK))
        assertEquals(R.string.signin_deezer_stage_short_arl_fetch, DeezerSignInSupport.stageLabelRes(DeezerLoginStage.ARL_FETCH))
    }
}
