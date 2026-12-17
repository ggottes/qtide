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
