package com.qtide.app.ui.signin

import com.qtide.core.sources.deezer.DeezerLoginResult
import com.qtide.core.sources.deezer.DeezerLoginStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeezerSignInSupportTest {

    private fun failed(
        message: String = "E-posta veya şifre hatalı.",
        stage: DeezerLoginStage = DeezerLoginStage.PASSWORD_CHECK,
        code: String? = "160",
        retryable: Boolean = false,
        captcha: Boolean = false,
        exception: String? = null,
    ) = DeezerLoginResult.Failed(
        message = message,
        stage = stage,
        code = code,
        retryable = retryable,
        captcha = captcha,
        exception = exception,
    )

    @Test
    fun onlyPasswordRefusalsCountAsCredentialFailures() {
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(code = "160")))
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(message = "E-posta veya şifre hatalı.", code = null)))
        assertTrue(DeezerSignInSupport.isCredentialRefusal(failed(message = "Deezer girişi reddetti (HTTP 403).", code = "403")))

        assertFalse(
            DeezerSignInSupport.isCredentialRefusal(
                failed(message = "Deezer girişi reddetti (kod 150).", code = "150"),
            ),
        )
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(code = "timeout", retryable = true)))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(code = "160", captcha = true)))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(stage = DeezerLoginStage.AUTH_PAGE, code = "160")))
        assertFalse(DeezerSignInSupport.isCredentialRefusal(failed(stage = DeezerLoginStage.ARL_FETCH, code = "160")))
        assertFalse(
            DeezerSignInSupport.isCredentialRefusal(
                failed(message = "Deezer giriş sunucusuna ulaşılamadı.", code = "160", retryable = true),
            ),
        )
    }

    @Test
    fun failureLogLineContainsOnlyStageResultCodeAndException() {
        val line = DeezerSignInSupport.failureLogLine(
            failed(
                message = "E-posta veya şifre hatalı. supersecret@example.com",
                stage = DeezerLoginStage.PASSWORD_CHECK,
                code = "160",
            ),
        )
        assertEquals("deezer login: stage=password_check result=failed code=160", line)
        assertFalse(line.contains("supersecret"))
        assertFalse(line.contains("@"))

        val dns = DeezerSignInSupport.failureLogLine(
            failed(
                message = "connect.deezer.com blocked token=abc",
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
        assertTrue(DeezerSignInSupport.timeoutMessage(DeezerLoginStage.PASSWORD_CHECK).contains("şifre denetimi"))
        assertTrue(DeezerSignInSupport.timeoutMessage(null).contains("zaman aşımı"))
        assertTrue(DeezerSignInSupport.timeoutMessage(null).contains("tekrar dene"))
    }

    @Test
    fun labelsAndConstantsMatchPlan() {
        assertEquals(45_000L, DeezerSignInSupport.TIMEOUT_MS)
        assertEquals(3, DeezerSignInSupport.ARL_SUGGEST_AFTER)
        assertEquals("giriş sayfası", DeezerSignInSupport.stageLabel(DeezerLoginStage.AUTH_PAGE))
        assertEquals("şifre denetimi", DeezerSignInSupport.stageLabel(DeezerLoginStage.PASSWORD_CHECK))
        assertEquals("anahtar alma", DeezerSignInSupport.stageLabel(DeezerLoginStage.ARL_FETCH))
        assertEquals(null, DeezerSignInSupport.stageLabel(null))
    }
}
