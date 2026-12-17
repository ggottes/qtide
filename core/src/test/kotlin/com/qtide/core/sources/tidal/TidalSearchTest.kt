package com.qtide.core.sources.tidal

import com.qtide.core.model.Quality
import com.qtide.core.model.SecretSource
import com.qtide.core.model.ServiceException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TidalSearchTest {

    private val secrets = SecretSource.of(mapOf(SecretSource.TIDAL_REFRESH_TOKEN to "rt-1"))

    @Test
    fun searchMapsRowsToTrackCandidates() {
        val http = FakeTidalHttp()
        enqueueSession(http, country = "TR")
        http.enqueueJson(
            200,
            """
            {"items":[
              {"id":123,"title":"Harder Better Faster Stronger","duration":224,"isrc":"GBDUW0000059","audioQuality":"LOSSLESS",
               "artists":[{"name":"Daft Punk"},{"name":"Guest"}],
               "album":{"title":"Discovery","cover":"https://resources.tidal.com/images/a.jpg"}},
              {"id":456,"title":"Fallback Artist","duration":180,"audioQuality":"HIGH",
               "artist":{"name":"Solo"},
               "album":{"title":"Album","cover":"abc-123"}},
              {"title":"Missing id"}
            ]}
            """.trimIndent(),
        )

        val tracks = TidalClient(secrets, http).search("daft punk", Quality.HIRES)

        assertEquals(2, tracks.size)
        val first = tracks[0]
        assertEquals("123", first.id)
        assertEquals("Harder Better Faster Stronger", first.title)
        assertEquals("Daft Punk, Guest", first.artist)
        assertEquals("Discovery", first.album)
        assertEquals(224.0, first.durationSec!!, 0.0)
        assertEquals("GBDUW0000059", first.isrc)
        assertEquals("https://resources.tidal.com/images/a.jpg", first.artworkUrl)
        assertEquals("LOSSLESS", first.audioQuality)

        val second = tracks[1]
        assertEquals("456", second.id)
        assertEquals("Solo", second.artist)
        assertNull(second.artworkUrl)

        val search = http.requests.last()
        assertEquals("GET", search.method)
        assertEquals("https://api.tidal.com/v1/search/tracks?query=daft%20punk&limit=20&countryCode=TR", search.url)
        assertEquals("Bearer cd-access", search.headers["Authorization"])
    }

    @Test
    fun blankQueryMakesNoRequestAndNonOkAnswerIsEmpty() {
        val untouched = FakeTidalHttp()
        assertTrue(TidalClient(secrets, untouched).search("  ", Quality.HIRES).isEmpty())
        assertTrue(untouched.requests.isEmpty())

        val http = FakeTidalHttp()
        enqueueSession(http)
        http.enqueue(503, "down")
        assertTrue(TidalClient(secrets, http).search("x", Quality.HIRES).isEmpty())
    }

    @Test
    fun searchUnauthorizedRefreshesOnceThenSignsOut() {
        val http = FakeTidalHttp()
        enqueueSession(http)
        http.enqueue(401, "unauthorized")
        enqueueSession(http)
        http.enqueueJson(200, """{"items":[{"id":1,"title":"T","artists":[{"name":"A"}],"album":{"title":"X"}}]}""")
        val tracks = TidalClient(secrets, http).search("x", Quality.HIRES)
        assertEquals(1, tracks.size)
        assertEquals(2, http.requests.count { it.url == TidalAuth.SESSIONS_URL })

        val denied = FakeTidalHttp()
        enqueueSession(denied)
        denied.enqueue(401, "unauthorized")
        enqueueSession(denied)
        denied.enqueue(401, "unauthorized")
        try {
            TidalClient(secrets, denied).search("x", Quality.HIRES)
            org.junit.Assert.fail("expected signed_out")
        } catch (e: ServiceException) {
            assertEquals("signed_out", e.code)
        }
    }
}
