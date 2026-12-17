package com.qtide.core.sources.tidal

import com.qtide.core.model.Quality
import org.junit.Assert.assertEquals
import org.junit.Test

class TidalLadderTest {

    @Test
    fun qualityChipsMapToTidalSteps() {
        assertEquals(listOf("HI_RES_LOSSLESS", "LOSSLESS"), TidalClient.baseSteps(Quality.HIRES))
        assertEquals(listOf("LOSSLESS"), TidalClient.baseSteps(Quality.LOSSLESS))
        assertEquals(listOf("HIGH", "LOW"), TidalClient.baseSteps(Quality.HIGH))
        assertEquals(listOf("LOW"), TidalClient.baseSteps(Quality.LOW))
    }

    @Test
    fun audioModesNarrowTheHiResLadder() {
        assertEquals(listOf("HI_RES_LOSSLESS", "LOSSLESS"), TidalClient.planFor(Quality.HIRES, setOf("HIRES_LOSSLESS", "LOSSLESS", "STEREO")))
        assertEquals(listOf("LOSSLESS"), TidalClient.planFor(Quality.HIRES, setOf("LOSSLESS")))
        assertEquals(listOf("HIGH", "LOW"), TidalClient.planFor(Quality.HIRES, setOf("STEREO")))
        assertEquals(listOf("HIGH", "LOW"), TidalClient.planFor(Quality.HIRES, setOf("DOLBY_ATMOS")))
        // Hires-only flag still implies FLAC exists.
        assertEquals(listOf("HI_RES_LOSSLESS", "LOSSLESS"), TidalClient.planFor(Quality.HIRES, setOf("HIRES_LOSSLESS")))
    }

    @Test
    fun emptyOrMissingModesKeepThePlainLadder() {
        assertEquals(listOf("HI_RES_LOSSLESS", "LOSSLESS"), TidalClient.planFor(Quality.HIRES, null))
        assertEquals(listOf("HI_RES_LOSSLESS", "LOSSLESS"), TidalClient.planFor(Quality.HIRES, emptySet()))
        assertEquals(listOf("HIGH", "LOW"), TidalClient.planFor(Quality.HIGH, emptySet()))
        assertEquals(listOf("LOW"), TidalClient.planFor(Quality.LOW, null))
    }

    @Test
    fun nonHiresChipsKeepTheirStepsUnlessTheTrackHasNoAudioModeForThem() {
        assertEquals(listOf("LOSSLESS"), TidalClient.planFor(Quality.LOSSLESS, setOf("HIRES_LOSSLESS", "LOSSLESS", "STEREO")))
        assertEquals(listOf("LOSSLESS"), TidalClient.planFor(Quality.LOSSLESS, setOf("LOSSLESS")))
        assertEquals(emptyList<String>(), TidalClient.planFor(Quality.LOSSLESS, setOf("STEREO")))
        assertEquals(listOf("HIGH", "LOW"), TidalClient.planFor(Quality.HIGH, setOf("STEREO")))
        assertEquals(listOf("LOW"), TidalClient.planFor(Quality.LOW, setOf("STEREO")))
    }
}
