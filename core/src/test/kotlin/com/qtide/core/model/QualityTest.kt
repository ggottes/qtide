package com.qtide.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class QualityTest {

    @Test
    fun deezerAliases() {
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.DEEZER, "FLAC"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.DEEZER, "flac"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.DEEZER, null))
        assertEquals(Quality.HIGH, Quality.parse(Service.DEEZER, "HIGH"))
        assertEquals(Quality.HIGH, Quality.parse(Service.DEEZER, "high"))
        assertEquals(Quality.HIGH, Quality.parse(Service.DEEZER, "320"))
        assertEquals(Quality.HIGH, Quality.parse(Service.DEEZER, "MP3_320"))
        assertEquals(Quality.LOW, Quality.parse(Service.DEEZER, "LOW"))
        assertEquals(Quality.LOW, Quality.parse(Service.DEEZER, "low"))
        assertEquals(Quality.LOW, Quality.parse(Service.DEEZER, "128"))
        assertEquals(Quality.LOW, Quality.parse(Service.DEEZER, "data saver"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.DEEZER, "nonsense"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.DEEZER, ""))
    }

    @Test
    fun qobuzAliasesAndFallback() {
        assertEquals(Quality.HIRES, Quality.parse(Service.QOBUZ, "hires"))
        assertEquals(Quality.HIRES, Quality.parse(Service.QOBUZ, "HI-RES"))
        assertEquals(Quality.HIRES, Quality.parse(Service.QOBUZ, "hi_res"))
        assertEquals(Quality.HIRES, Quality.parse(Service.QOBUZ, "24"))
        assertEquals(Quality.HIRES, Quality.parse(Service.QOBUZ, null))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "lossless"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "CD"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "FLAC"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "HIGH"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "LOW"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.QOBUZ, "unknown"))
    }

    @Test
    fun tidalAliases() {
        assertEquals(Quality.HIRES, Quality.parse(Service.TIDAL, "HI_RES_LOSSLESS"))
        assertEquals(Quality.HIRES, Quality.parse(Service.TIDAL, "hires"))
        assertEquals(Quality.HIRES, Quality.parse(Service.TIDAL, null))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.TIDAL, "LOSSLESS"))
        assertEquals(Quality.HIGH, Quality.parse(Service.TIDAL, "HIGH"))
        assertEquals(Quality.HIGH, Quality.parse(Service.TIDAL, "AAC320"))
        assertEquals(Quality.LOW, Quality.parse(Service.TIDAL, "LOW"))
        assertEquals(Quality.HIRES, Quality.parse(Service.TIDAL, "unknown"))
    }

    @Test
    fun appleAliases() {
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "hires"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "HI-RES"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "hi_res_lossless"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "hi-res-lossless"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "hireslossless"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "24-bit"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "atmos"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "alac"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, null))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.APPLE, "lossless"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.APPLE, "cd"))
        assertEquals(Quality.LOSSLESS, Quality.parse(Service.APPLE, "16-bit"))
        assertEquals(Quality.HIGH, Quality.parse(Service.APPLE, "high"))
        assertEquals(Quality.HIGH, Quality.parse(Service.APPLE, "aac"))
        assertEquals(Quality.HIGH, Quality.parse(Service.APPLE, "256"))
        // No data-saver tier for Apple Music: low falls back to the service default.
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "low"))
        assertEquals(Quality.HIRES, Quality.parse(Service.APPLE, "unknown"))
        assertEquals(listOf(Quality.HIRES, Quality.LOSSLESS, Quality.HIGH), Quality.optionsFor(Service.APPLE))
        assertEquals(Quality.HIRES, Quality.defaultFor(Service.APPLE))
    }

    @Test
    fun bitChordDownloadTiersMatchOptionValues() {
        // BitChord sends HIGH / LOW for High/Standard and Low/Saver downloads.
        assertEquals("high", Quality.parse(Service.DEEZER, "HIGH").value)
        assertEquals("low", Quality.parse(Service.DEEZER, "LOW").value)
        assertEquals("high", Quality.parse(Service.TIDAL, "HIGH").value)
        assertEquals("low", Quality.parse(Service.TIDAL, "LOW").value)
        // Option values are exactly what the manifest advertises.
        assertEquals(listOf("lossless", "high", "low"), Quality.optionsFor(Service.DEEZER).map { it.value })
        assertEquals("high", Quality.parse(Service.DEEZER, Quality.optionsFor(Service.DEEZER)[1].value).value)
    }
}
