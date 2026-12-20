package com.qtide.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The account quality line is reduced to the canonical words with their glyphs. */
class QualityBadgeTest {

    private fun labels(summary: String?): List<String> = qualityTags(summary).map { it.label }

    private fun glyphs(summary: String?): List<QualityGlyph> = qualityTags(summary).map { it.glyph }

    @Test
    fun canonicalSummariesKeepTheirWordsAndGlyphs() {
        assertEquals(emptyList<String>(), labels(null))
        assertEquals(emptyList<String>(), labels("  "))
        assertEquals(listOf("Lossless"), labels("Lossless"))
        assertEquals(listOf(QualityGlyph.LOSSLESS), glyphs("Lossless"))

        assertEquals(listOf("Hi-Res", "Lossless"), labels("Hi-Res · Lossless"))
        assertEquals(listOf(QualityGlyph.HI_RES, QualityGlyph.LOSSLESS), glyphs("Hi-Res · Lossless"))

        assertEquals(
            listOf("Hi-Res", "Lossless", "Dolby Atmos"),
            labels("Hi-Res · Lossless · Dolby Atmos"),
        )
        assertEquals(
            listOf(QualityGlyph.HI_RES, QualityGlyph.LOSSLESS, QualityGlyph.DOLBY_ATMOS),
            glyphs("Hi-Res · Lossless · Dolby Atmos"),
        )
    }

    @Test
    fun legacySummariesFoldIntoTheSameWords() {
        // Labels stored by versions up to 1.5.0.
        assertEquals(listOf("Hi-Res", "Lossless"), labels("Hi-Res (up to 24-bit/192 kHz) · Lossless (CD 16-bit)"))
        assertEquals(listOf("Hi-Res"), labels("Hi-Res (purchased albums)"))
        assertEquals(listOf("Lossless"), labels("HiFi (FLAC)"))
        assertEquals(listOf("Hi-Res", "Lossless", "Dolby Atmos"), labels("UHD/HD FLAC · Dolby Atmos"))
        assertEquals(listOf("Hi-Res", "Lossless", "Dolby Atmos"), labels("Hi-Res · Lossless · Atmos"))
    }

    @Test
    fun lossyPlansKeepTheirPlainFallback() {
        assertEquals(listOf("MP3 320"), labels("MP3 320"))
        assertEquals(listOf(QualityGlyph.NONE), glyphs("MP3 320"))
        assertEquals(listOf("MP3"), labels("MP3"))
    }

    @Test
    fun orderIsAlwaysHiResLosslessAtmosAndDuplicatesCollapse() {
        assertEquals(
            listOf("Hi-Res", "Lossless", "Dolby Atmos"),
            labels("Dolby Atmos · Lossless · Hi-Res · Lossless"),
        )
        assertTrue(qualityTags("Lossless · Lossless").size == 1)
    }
}
