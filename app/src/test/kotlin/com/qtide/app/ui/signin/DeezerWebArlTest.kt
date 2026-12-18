package com.qtide.app.ui.signin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeezerWebArlTest {

    // 192 hex characters, shaped like a real ARL but synthetic (repeating pattern, not a secret).
    private val arl = "0123456789abcdef".repeat(12)

    @Test
    fun extractsArlFromCookieHeader() {
        assertEquals(arl, DeezerWebArl.extract("arl=$arl"))
        assertEquals(arl, DeezerWebArl.extract("sid=abc; arl=$arl; dzr_uniq_id=u1"))
        assertEquals(arl, DeezerWebArl.extract("dzr_uniq_id=u1; arl=$arl"))
        assertEquals(arl.uppercase(), DeezerWebArl.extract("arl=${arl.uppercase()}; Path=/"))
        assertNull(DeezerWebArl.extract(null))
        assertNull(DeezerWebArl.extract(""))
        assertNull(DeezerWebArl.extract("sid=abc; dzr_uniq_id=u1"))
    }

    @Test
    fun rejectsMalformedArlValues() {
        assertNull(DeezerWebArl.extract("arl=short"))
        assertNull(DeezerWebArl.extract("arl=${"z".repeat(192)}"))
        assertNull(DeezerWebArl.extract("myarl=$arl"))
        assertNull(DeezerWebArl.extract("arl=${arl}zz"))
        assertNull(DeezerWebArl.extract("arl=${"a".repeat(221)}"))
    }

    @Test
    fun cookieNamesSplitsHeader() {
        assertEquals(
            listOf("sid", "dzr_uniq_id", "_abck", "bm_sz"),
            DeezerWebArl.cookieNames("sid=abc; dzr_uniq_id=u1; _abck=a; bm_sz=b"),
        )
        assertEquals(emptyList<String>(), DeezerWebArl.cookieNames(null))
        assertEquals(emptyList<String>(), DeezerWebArl.cookieNames("  "))
        assertEquals(listOf("sid"), DeezerWebArl.cookieNames("sid=abc; sid=def; =novalue"))
    }

    @Test
    fun expiryHeadersExpireBothDomainAndHostCookie() {
        val headers = DeezerWebArl.expiryHeaders("arl")
        assertEquals(2, headers.size)
        assertTrue(headers.all { it.startsWith("arl=;") })
        assertTrue(headers.all { it.contains("Max-Age=0") })
        assertTrue(headers.any { it.contains("Domain=.deezer.com") })
        assertTrue(DeezerWebArl.KNOWN_COOKIE_NAMES.containsAll(listOf("arl", "sid", "dzr_uniq_id", "_abck", "bm_sz")))
        assertTrue(DeezerWebArl.KNOWN_COOKIE_NAMES.none { it.contains("qobuz", ignoreCase = true) })
    }

    @Test
    fun onlyHttpsDeezerHostsLoadInsideWebView() {
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://www.deezer.com/login"))
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://deezer.com/"))
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://connect.deezer.com/oauth/auth.php?x=1"))
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://accounts.deezer.com/login"))

        assertFalse(DeezerWebArl.isAllowedDeezerUrl("http://www.deezer.com/login"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://deezer.com.evil.example/login"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://evil.example/deezer.com"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://notdeezer.com/"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("intent://www.deezer.com/#Intent;scheme=https;end"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("javascript:alert(1)"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl(null))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl(""))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://www.deezer.com/a b"))
    }

    @Test
    fun postLoginRedirectsStayOnDeezerOrAreBlocked() {
        assertEquals("https://www.deezer.com/login", DeezerWebArl.LOGIN_URL)
        assertTrue(DeezerWebArl.isAllowedDeezerUrl(DeezerWebArl.LOGIN_URL))
        // Post-login upsell page and URLs with characters java.net.URI rejects stay inside.
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://www.deezer.com/tr/offers"))
        assertTrue(DeezerWebArl.isAllowedDeezerUrl("https://www.deezer.com/tr/offers?x=ë"))
        // App deep-link hops (opened the browser before) are blocked.
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://deezer.onelink.me/abc"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("https://play.google.com/store/apps/details?id=deezer.android.app"))
        assertFalse(DeezerWebArl.isAllowedDeezerUrl("market://details?id=deezer.android.app"))
    }
}
