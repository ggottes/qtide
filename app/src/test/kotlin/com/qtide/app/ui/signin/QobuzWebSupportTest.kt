package com.qtide.app.ui.signin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QobuzWebSupportTest {

    @Test
    fun parsesQuotedJavascriptResultOnly() {
        assertEquals("player-token-123", QobuzWebToken.parseJavascriptResult("\"player-token-123\""))
        assertEquals("token", QobuzWebToken.parseJavascriptResult("  \"token\"  "))
        assertEquals("a\"b", QobuzWebToken.parseJavascriptResult("\"a\\\"b\""))
        assertNull(QobuzWebToken.parseJavascriptResult(null))
        assertNull(QobuzWebToken.parseJavascriptResult(""))
        assertNull(QobuzWebToken.parseJavascriptResult("null"))
        assertNull(QobuzWebToken.parseJavascriptResult("undefined"))
        assertNull(QobuzWebToken.parseJavascriptResult("\"\""))
        assertNull(QobuzWebToken.parseJavascriptResult("\"   \""))
        assertNull(QobuzWebToken.parseJavascriptResult("\"has space\""))
        assertNull(QobuzWebToken.parseJavascriptResult("\"line\\nbreak\""))
        assertNull(QobuzWebToken.parseJavascriptResult("42"))
        assertNull(QobuzWebToken.parseJavascriptResult("\"${"a".repeat(513)}\""))
        assertNull(QobuzWebToken.parseJavascriptResult("\"unterminated"))
    }

    @Test
    fun readsTokenFromLocaluserJson() {
        val json = """{"id":12,"token":"web-token-abc","email":"x@y.z"}"""
        assertEquals("web-token-abc", QobuzWebToken.localUserToken(json))
        assertEquals("only-token", QobuzWebToken.localUserToken("""{"token":"only-token"}"""))
        assertEquals("fallback-token", QobuzWebToken.localUserToken("""broken {"token": "fallback-token" """))
        assertNull(QobuzWebToken.localUserToken(null))
        assertNull(QobuzWebToken.localUserToken(""))
        assertNull(QobuzWebToken.localUserToken("""{"id":12}"""))
        assertNull(QobuzWebToken.localUserToken("""{"token":"has space"}"""))
    }

    @Test
    fun onlyHttpsQobuzHostsLoadInsideWebView() {
        assertTrue(QobuzWebToken.isAllowedQobuzUrl("https://play.qobuz.com/login"))
        assertTrue(QobuzWebToken.isAllowedQobuzUrl("https://qobuz.com/"))
        assertTrue(QobuzWebToken.isAllowedQobuzUrl("https://www.qobuz.com/signin"))
        assertTrue(QobuzWebToken.isAllowedQobuzUrl("https://PLAY.QOBUZ.COM/login"))

        assertFalse(QobuzWebToken.isAllowedQobuzUrl("http://play.qobuz.com/login"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("https://qobuz.com.evil.example/login"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("https://evil.example/qobuz.com"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("https://notqobuz.com/"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("intent://play.qobuz.com/#Intent;end"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("javascript:alert(1)"))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl(null))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl(""))
        assertFalse(QobuzWebToken.isAllowedQobuzUrl("https://play.qobuz.com/a b"))
        assertTrue(QobuzWebToken.isAllowedQobuzUrl(QobuzWebToken.LOGIN_URL))
    }

    @Test
    fun cookieHelpers() {
        assertEquals(
            listOf("qobuz_session", "user_auth_token"),
            QobuzWebToken.cookieNames("qobuz_session=abc; user_auth_token=t; qobuz_session=again"),
        )
        assertEquals(emptyList<String>(), QobuzWebToken.cookieNames(null))
        assertEquals(emptyList<String>(), QobuzWebToken.cookieNames("novalue; =x"))

        val headers = QobuzWebToken.expiryHeaders("user_auth_token")
        assertEquals(2, headers.size)
        assertTrue(headers.all { it.startsWith("user_auth_token=;") })
        assertTrue(headers.all { it.contains("Max-Age=0") })
        assertTrue(headers.any { it.contains("Domain=.qobuz.com") })
        assertTrue(QobuzWebToken.KNOWN_COOKIE_NAMES.none { it.contains("deezer", ignoreCase = true) })
        assertTrue(QobuzWebToken.KNOWN_COOKIE_NAMES.none { it == "arl" })
    }
}
