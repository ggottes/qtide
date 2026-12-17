package com.qtide.core.sources.deezer

import com.qtide.core.model.SecretSource
import com.qtide.core.util.Hash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeezerAuthTest {

    private val email = "ada@example.com"
    private val password = "Sup3rSecret!pw"

    @Test
    fun loginWalksAuthSidUserAuthAndArlCalls() {
        val http = FakeDeezerHttp()
        http.enqueue(200, "", mapOf("Set-Cookie" to "sid=abc123; Path=/; HttpOnly"))
        http.enqueueJson(200, """{"access_token":"access-tok"}""")
        http.enqueueJson(200, """{"results":"$TEST_ARL"}""")

        val result = DeezerAuth.login(email, password, http)

        assertEquals(DeezerLoginResult.Ok(TEST_ARL), result)
        assertEquals(3, http.requests.size)

        val auth = http.requests[0]
        assertEquals("GET", auth.method)
        assertEquals("https://connect.deezer.com/oauth/auth.php", auth.url)
        assertTrue(auth.headers["User-Agent"].orEmpty().contains("Chrome/124"))

        val userAuth = http.requests[1]
        assertEquals("GET", userAuth.method)
        assertTrue(userAuth.url.startsWith("https://connect.deezer.com/oauth/user_auth.php?"))
        val passwordMd5 = Hash.md5Hex(password)
        val expectedHash = Hash.md5Hex(DeezerAuth.APP_ID + email + passwordMd5 + DeezerAuth.APP_SALT)
        assertTrue(userAuth.url.contains("app_id=447462"))
        assertTrue(userAuth.url.contains("login=ada%40example.com"))
        assertTrue(userAuth.url.contains("password=$passwordMd5"))
        assertTrue(userAuth.url.contains("hash=$expectedHash"))
        assertEquals("sid=abc123", userAuth.headers["Cookie"])

        val arl = http.requests[2]
        assertTrue(arl.url.startsWith("https://www.deezer.com/ajax/gw-light.php?"))
        assertTrue(arl.url.contains("api_token=null"))
        assertTrue(arl.url.contains("method=user.getArl"))
        assertTrue(arl.url.contains("cid="))
        assertEquals("Bearer access-tok", arl.headers["Authorization"])
        assertEquals("sid=abc123", arl.headers["Cookie"])
        assertEquals("https://connect.deezer.com", arl.headers["Origin"])
        assertEquals("https://connect.deezer.com/", arl.headers["Referer"])

        // Never the plaintext password anywhere in requests or recorded data.
        for (r in http.requests) {
            assertFalse(r.url.contains(password))
            assertFalse(r.body.contains(password))
            assertFalse(r.headers.values.any { it.contains(password) })
        }
    }

    @Test
    fun wrongPasswordFailsWithoutLeakingPasswordOrHash() {
        val http = FakeDeezerHttp()
        http.enqueue(200, "", mapOf("Set-Cookie" to "sid=abc123; Path=/"))
        http.enqueueJson(200, """{"error":{"message":"Wrong email or password"}}""")

        val result = DeezerAuth.login(email, password, http)

        assertTrue(result is DeezerLoginResult.Failed)
        val message = (result as DeezerLoginResult.Failed).message
        assertTrue(message.contains("Wrong email or password"))
        assertFalse(message.contains(password))
        assertFalse(message.contains(Hash.md5Hex(password)))
    }

    @Test
    fun missingSidCaptchaHttpFailuresAndBadArlBecomeUserSafeMessages() {
        val noSid = FakeDeezerHttp().apply { enqueue(200, "") }
        assertTrue(DeezerAuth.login(email, password, noSid) is DeezerLoginResult.Failed)
        assertEquals(1, noSid.requests.size)

        val captcha = FakeDeezerHttp().apply {
            enqueue(200, "", mapOf("Set-Cookie" to "sid=s1"))
            enqueueJson(200, """{"error":{"message":"Please complete the captcha"}}""")
        }
        val captchaMsg = (DeezerAuth.login(email, password, captcha) as DeezerLoginResult.Failed).message
        assertTrue(captchaMsg.contains("captcha"))
        assertTrue(captchaMsg.contains("ARL"))

        val refused = FakeDeezerHttp().apply {
            enqueue(200, "", mapOf("Set-Cookie" to "sid=s1"))
            enqueue(403, "forbidden")
        }
        val refusedMsg = (DeezerAuth.login(email, password, refused) as DeezerLoginResult.Failed).message
        assertFalse(refusedMsg.contains(password))

        val noArl = FakeDeezerHttp().apply {
            enqueue(200, "", mapOf("Set-Cookie" to "sid=s1"))
            enqueueJson(200, """{"access_token":"t"}""")
            enqueueJson(200, """{"results":"too-short"}""")
        }
        assertTrue(DeezerAuth.login(email, password, noArl) is DeezerLoginResult.Failed)
    }

    @Test
    fun openParsesSessionAndOptions() {
        val http = FakeDeezerHttp()
        http.enqueueJson(200, userDataJson(offer = "Deezer HiFi", country = "TR", who = "Ada"))

        val opened = DeezerAuth.open(TEST_ARL, http) as DeezerOpen.Ok
        val session = opened.session
        assertEquals("csrf-1", session.apiToken)
        assertEquals("sid-1", session.sid)
        assertEquals("HiFi", session.plan)
        assertEquals("TR", session.country)
        assertEquals("Ada", session.who)
        assertEquals("license-token", session.licenseToken)
        assertTrue(session.canLossless)
        assertTrue(session.canStream)

        val req = http.requests.single()
        assertEquals("POST", req.method)
        assertTrue(req.url.startsWith("https://www.deezer.com/ajax/gw-light.php?"))
        assertTrue(req.url.contains("method=deezer.getUserData"))
        assertTrue(req.url.contains("api_token=null"))
        assertEquals("arl=$TEST_ARL", req.headers["Cookie"])
        assertEquals("application/json", req.headers["Content-Type"])
        assertEquals("https://www.deezer.com", req.headers["Origin"])
        assertEquals("{}", req.body)
    }

    @Test
    fun guestAndUnauthorizedArlAreSignedOut() {
        val guestHttp = FakeDeezerHttp()
        guestHttp.enqueueJson(200, userDataJson(userId = 0, offer = "Deezer Free", streaming = false))
        val guest = DeezerAuth.open(TEST_ARL, guestHttp) as DeezerOpen.Failed
        assertTrue(guest.signedOut)
        assertFalse(guest.reason.contains(TEST_ARL))

        val http401 = FakeDeezerHttp().apply { enqueue(401, "unauthorized") }
        val unauthorized = DeezerAuth.open(TEST_ARL, http401) as DeezerOpen.Failed
        assertTrue(unauthorized.signedOut)

        val http500 = FakeDeezerHttp().apply { enqueue(500, "boom") }
        val failed = DeezerAuth.open(TEST_ARL, http500) as DeezerOpen.Failed
        assertFalse(failed.signedOut)

        val errors = FakeDeezerHttp().apply {
            enqueueJson(200, """{"error":{"DATA_ERROR":"bad token"},"results":null}""")
        }
        val refused = DeezerAuth.open(TEST_ARL, errors) as DeezerOpen.Failed
        assertFalse(refused.signedOut)
        assertEquals("bad token", refused.refusal)
    }

    @Test
    fun verifyMapsSessionToAccountInfo() {
        val http = FakeDeezerHttp()
        http.enqueueJson(200, userDataJson(who = "Ada", offer = "Deezer HiFi", country = "TR"))
        val source = SecretSource.of(mapOf(SecretSource.DEEZER_ARL to TEST_ARL))

        val info = DeezerAuth.verify(source, http)!!

        assertEquals("Ada", info.displayName)
        assertEquals("HiFi", info.plan)
        assertEquals("TR", info.country)
        assertEquals("HiFi (FLAC)", info.qualitySummary)
    }

    @Test
    fun verifyReturnsNullWithoutArlOrForGuest() {
        val untouched = FakeDeezerHttp()
        assertNull(DeezerAuth.verify(SecretSource.EMPTY, untouched))
        assertNull(DeezerAuth.verify(SecretSource.of(mapOf(SecretSource.DEEZER_ARL to " ")), untouched))
        assertTrue(untouched.requests.isEmpty())

        val guest = FakeDeezerHttp().apply { enqueueJson(200, userDataJson(userId = 0)) }
        assertNull(DeezerAuth.verify(SecretSource.of(mapOf(SecretSource.DEEZER_ARL to TEST_ARL)), guest))
    }

    @Test
    fun licenceSendsFullStripeRequestAndParsesUrlOrErrors() {
        val http = FakeDeezerHttp()
        http.enqueueJson(200, licenceUrlJson("https://f-cdnt-stream.dzcdn.net/media/x/f.flac"))
        val ok = DeezerAuth.licence(http, "license-token", "track-token", "FLAC")
        assertEquals(DeezerLicence.Ok("https://f-cdnt-stream.dzcdn.net/media/x/f.flac"), ok)
        val req = http.requests.single()
        assertEquals("POST", req.method)
        assertEquals("https://media.deezer.com/v1/get_url", req.url)
        assertEquals("application/json", req.headers["Content-Type"])
        assertEquals("https://www.deezer.com", req.headers["Origin"])
        assertTrue(req.body.contains("\"license_token\":\"license-token\""))
        assertTrue(req.body.contains("\"type\":\"FULL\""))
        assertTrue(req.body.contains("\"cipher\":\"BF_CBC_STRIPE\""))
        assertTrue(req.body.contains("\"format\":\"FLAC\""))
        assertTrue(req.body.contains("\"track_tokens\":[\"track-token\"]"))

        val refused = FakeDeezerHttp().apply { enqueueJson(200, licenceErrorJson("License token has no sufficient rights")) }
        val error = DeezerAuth.licence(refused, "l", "t", "FLAC") as DeezerLicence.Refused
        assertEquals("License token has no sufficient rights 4", error.reason)

        val down = FakeDeezerHttp().apply { enqueue(503, "down") }
        assertTrue(DeezerAuth.licence(down, "l", "t", "FLAC") is DeezerLicence.Failed)
    }
}
