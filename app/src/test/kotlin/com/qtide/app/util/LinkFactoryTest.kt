package com.qtide.app.util

import com.qtide.core.model.Service
import com.qtide.core.util.UrlCodec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkFactoryTest {
    private val key = "0123456789abcdef0123456789abcdef"

    @Test
    fun mochyLinksUseServiceSlugRoot() {
        assertEquals("http://127.0.0.1:8765/$key/deezer", LinkFactory.mochyLink(key, Service.DEEZER))
        assertEquals("http://127.0.0.1:8765/$key/qobuz", LinkFactory.mochyLink(key, Service.QOBUZ))
        assertEquals("http://127.0.0.1:8765/$key/tidal", LinkFactory.mochyLink(key, Service.TIDAL))
    }

    @Test
    fun bitchordLinksLiveUnderBcPrefix() {
        for (service in Service.entries) {
            val link = LinkFactory.bitchordLink(key, service)
            assertEquals("http://127.0.0.1:8765/$key/bc/${service.slug}", link)
            assertTrue(link.endsWith("/bc/${service.slug}"))
        }
    }

    @Test
    fun lastwaveLinksLiveUnderLwPrefixWithoutTrailingSlash() {
        for (service in Service.entries) {
            val link = LinkFactory.lastwaveLink(key, service)
            assertEquals("http://127.0.0.1:8765/$key/lw/${service.slug}", link)
            assertTrue(link.endsWith("/lw/${service.slug}"))
            assertFalse(link.endsWith("/"))
        }
    }

    @Test
    fun serviceLinksBundleAllForms() {
        val links = LinkFactory.serviceLinks(key, Service.QOBUZ)
        assertEquals("http://127.0.0.1:8765/$key/qobuz", links.mochy)
        assertEquals("http://127.0.0.1:8765/$key/bc/qobuz", links.bitchord)
        assertEquals("http://127.0.0.1:8765/$key/lw/qobuz", links.lastwave)
        assertEquals(LinkFactory.shareCode(links.bitchord), links.shareCode)
        // The BitChord share code always wraps the BitChord link, never Mochy or LastWave.
        assertEquals(links.bitchord, decodeAddonCode(links.shareCode))
    }

    @Test
    fun shareCodeMatchesBitChordAddonUrlCodec() {
        // Mirrors BitChord AddonUrlCodec.resolve: strip optional scheme, base64url-decode, read {"url":...}.
        for (service in Service.entries) {
            val link = LinkFactory.bitchordLink(key, service)
            val blob = LinkFactory.shareCode(link)
            assertFalse("padding must be omitted", blob.contains('='))
            assertTrue("must be url-safe base64", blob.matches(Regex("[A-Za-z0-9_-]+")))
            assertEquals(link, decodeAddonCode(blob))
            assertEquals(link, decodeAddonCode("bitchord-addon://$blob"))
            assertEquals(link, decodeAddonCode(UrlCodec.shareCode(link)))
        }
    }

    @Test
    fun shareCodeDecodesToExpectedJson() {
        val link = LinkFactory.bitchordLink(key, Service.DEEZER)
        val json = String(UrlCodec.base64UrlDecode(LinkFactory.shareCode(link)), Charsets.UTF_8)
        val obj = Json.parseToJsonElement(json).jsonObject
        assertEquals(link, obj["url"]!!.jsonPrimitive.content)
        assertEquals("""{"url":"$link"}""", json)
    }

    @Test
    fun portIsConfigurableForTests() {
        assertEquals("http://127.0.0.1:9000/$key/tidal", LinkFactory.mochyLink(key, Service.TIDAL, 9000))
        assertEquals("http://127.0.0.1:9000/$key/bc/tidal", LinkFactory.bitchordLink(key, Service.TIDAL, 9000))
        assertEquals("http://127.0.0.1:9000/$key/lw/tidal", LinkFactory.lastwaveLink(key, Service.TIDAL, 9000))
    }

    @Test
    fun lanHostIsUsedWhenProvided() {
        val lan = "192.168.1.50"
        assertEquals("http://$lan:8765/$key/deezer", LinkFactory.mochyLink(key, Service.DEEZER, host = lan))
        val links = LinkFactory.serviceLinks(key, Service.QOBUZ, host = lan)
        assertEquals("http://$lan:8765/$key/qobuz", links.mochy)
        assertEquals("http://$lan:8765/$key/bc/qobuz", links.bitchord)
        assertEquals("http://$lan:8765/$key/lw/qobuz", links.lastwave)
        assertEquals(links.bitchord, decodeAddonCode(links.shareCode))
        // The default stays loopback (LAN sharing off).
        assertEquals("http://127.0.0.1:8765/$key/qobuz", LinkFactory.mochyLink(key, Service.QOBUZ))
    }

    private fun decodeAddonCode(raw: String): String {
        val trimmed = raw.trim()
        val blob = when {
            trimmed.startsWith("bitchord-addon://") -> trimmed.removePrefix("bitchord-addon://")
            else -> trimmed
        }
        val decoded = String(UrlCodec.base64UrlDecode(blob), Charsets.UTF_8)
        return Json.parseToJsonElement(decoded).jsonObject["url"]!!.jsonPrimitive.content
    }
}
