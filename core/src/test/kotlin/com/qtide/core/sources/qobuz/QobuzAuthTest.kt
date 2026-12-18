package com.qtide.core.sources.qobuz

import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QobuzAuthTest {

    @Test
    fun verifyMapsUserGetToAccountInfo() {
        val http = FakeHttpClient()
        http.enqueueJson(
            200,
            """
            {"display_name":"Ada","login":"ada_login","email":"ada@example.com","country_code":"TR",
             "subscription":{"offer":"studio","label":"Studio"}}
            """.trimIndent(),
        )
        val source = SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to "account-token"))

        val info = QobuzAuth.verify(source, http)!!

        assertEquals("Ada", info.displayName)
        assertEquals("studio", info.plan)
        assertEquals("TR", info.country)
        assertEquals("Qtide Qobuz · Ada · studio · TR", info.labelFor(Service.QOBUZ))
        val request = http.requests.single()
        assertEquals("https://www.qobuz.com/api.json/0.2/user/get?app_id=798273057", request.url)
        assertEquals("798273057", request.headers["X-App-Id"])
        assertEquals("account-token", request.headers["X-User-Auth-Token"])
        assertTrue(!request.url.contains("account-token"))
    }

    @Test
    fun verifyFallsBackToLoginThenMaskedEmailAndOfferThenLabel() {
        val emailHttp = FakeHttpClient().apply {
            enqueueJson(200, """{"email":"jane@example.com","subscription":{"label":"Sublime"}}""")
        }
        val emailInfo = QobuzAuth.verify(
            SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to "t")),
            emailHttp,
        )!!
        assertEquals("j***@example.com", emailInfo.displayName)
        assertEquals("Sublime", emailInfo.plan)
        assertEquals("US", emailInfo.country)

        val loginHttp = FakeHttpClient().apply { enqueueJson(200, """{"login":"bob"}""") }
        val loginInfo = QobuzAuth.verify(
            SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to "t")),
            loginHttp,
        )!!
        assertEquals("bob", loginInfo.displayName)
        assertNull(loginInfo.plan)
        assertEquals("US", loginInfo.country)

        val blankHttp = FakeHttpClient().apply {
            enqueueJson(200, """{"display_name":"  ","email":"","subscription":{"offer":"","label":" "}}""")
        }
        val blankInfo = QobuzAuth.verify(
            SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to "t")),
            blankHttp,
        )!!
        assertNull(blankInfo.displayName)
        assertNull(blankInfo.plan)
    }

    @Test
    fun verifyRejectsMissingTokenAndRefusedRequest() {
        val untouched = FakeHttpClient()
        assertNull(QobuzAuth.verify(SecretSource.EMPTY, untouched))
        assertNull(QobuzAuth.verify(SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to " ")), untouched))
        assertTrue(untouched.requests.isEmpty())

        val refused = FakeHttpClient().apply { enqueue(401, "unauthorized") }
        assertNull(QobuzAuth.verify(SecretSource.of(mapOf(SecretSource.QOBUZ_USER_TOKEN to "t")), refused))
    }

    @Test
    fun verifyUsesCustomAppPairAndClientVerifyDelegates() {
        val http = FakeHttpClient()
        http.enqueueJson(200, """{"display_name":"Ada","country_code":"DE"}""")
        val source = SecretSource.of(
            mapOf(
                SecretSource.QOBUZ_USER_TOKEN to "token",
                SecretSource.QOBUZ_APP_PAIR to "myid:mysecret",
            ),
        )

        val info = QobuzClient(SecretSource.EMPTY, http).verify(source)!!

        assertEquals("Ada", info.displayName)
        val request = http.requests.single()
        assertEquals("https://www.qobuz.com/api.json/0.2/user/get?app_id=myid", request.url)
        assertEquals("myid", request.headers["X-App-Id"])
        assertEquals("token", request.headers["X-User-Auth-Token"])
        assertTrue(!request.url.contains("mysecret"))
        assertTrue(request.headers.values.none { it.contains("mysecret") })
    }

    @Test
    fun parseAppPairHandlesDefaultsAndPartialPairs() {
        val default = QobuzAuth.parseAppPair(null)
        assertEquals(QobuzAuth.APP_ID, default.appId)
        assertEquals(QobuzAuth.SECRETS, default.secrets)

        assertEquals(QobuzAuth.APP_ID, QobuzAuth.parseAppPair("  ").appId)
        assertEquals(QobuzAuth.SECRETS, QobuzAuth.parseAppPair("  ").secrets)

        val idOnly = QobuzAuth.parseAppPair("myid")
        assertEquals("myid", idOnly.appId)
        assertEquals(QobuzAuth.SECRETS, idOnly.secrets)

        val secretOnly = QobuzAuth.parseAppPair(":mysecret")
        assertEquals(QobuzAuth.APP_ID, secretOnly.appId)
        assertEquals(listOf("mysecret"), secretOnly.secrets)

        val both = QobuzAuth.parseAppPair(" myid : mysecret ")
        assertEquals("myid", both.appId)
        assertEquals(listOf("mysecret"), both.secrets)
    }
}
