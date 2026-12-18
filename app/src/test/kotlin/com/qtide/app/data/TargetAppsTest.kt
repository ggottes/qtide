package com.qtide.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetAppsTest {
    @Test
    fun mochyPrefersReleaseOverProfileableOverDebug() {
        val candidates = TargetApp.MOCHY.packageCandidates
        assertEquals("com.mochy.mochymusic", candidates[0])
        assertEquals("com.mochy.mochymusic.profileable", candidates[1])
        assertEquals("com.mochy.mochymusic.debug", candidates[2])
        assertEquals("com.mochy.mochymusic", pickInstalled(candidates, candidates.toSet()))
    }

    @Test
    fun bitchordPrefersReleaseVariant() {
        val candidates = TargetApp.BITCHORD.packageCandidates
        assertEquals("com.music.bitchord", candidates[0])
        assertEquals("com.music.bitchord", pickInstalled(candidates, candidates.toSet()))
        assertEquals(
            "com.music.bitchord.benchmark",
            pickInstalled(candidates, setOf("com.music.bitchord.benchmark", "com.dev.bitchord")),
        )
        assertEquals(
            "com.dev.bitchord",
            pickInstalled(candidates, setOf("com.dev.bitchord", "com.dev.bitchord.benchmark")),
        )
        assertEquals(
            "com.dev.bitchord.benchmark",
            pickInstalled(candidates, setOf("com.dev.bitchord.benchmark")),
        )
    }

    @Test
    fun pickInstalledIgnoresUnknownPackages() {
        assertNull(pickInstalled(TargetApp.MOCHY.packageCandidates, setOf("com.example.other")))
        assertNull(pickInstalled(TargetApp.BITCHORD.packageCandidates, emptySet()))
        assertNull(pickInstalled(emptyList(), setOf("com.music.bitchord")))
    }

    @Test
    fun lastWaveUsesComDotLastwaveDotAppPackage() {
        assertEquals(listOf("com.lastwave.app"), TargetApp.LASTWAVE.packageCandidates)
        assertEquals("com.lastwave.app", TargetApp.LASTWAVE.preferredPackage)
        assertEquals("LastWave", TargetApp.LASTWAVE.label)
        assertEquals("com.lastwave.app", pickInstalled(TargetApp.LASTWAVE.packageCandidates, setOf("com.lastwave.app")))
        assertNull(pickInstalled(TargetApp.LASTWAVE.packageCandidates, setOf("com.lastwave.other")))
    }

    @Test
    fun candidatesAreUniqueAndIncludePreferredPackage() {
        for (target in TargetApp.entries) {
            assertEquals(target.packageCandidates.size, target.packageCandidates.toSet().size)
            assertEquals(target.packageCandidates.first(), target.preferredPackage)
            assertTrue(target.packageCandidates.isNotEmpty())
        }
        assertEquals(3, TargetApp.entries.size)
        assertEquals(
            listOf(TargetApp.MOCHY, TargetApp.BITCHORD, TargetApp.LASTWAVE),
            TargetApp.entries.toList(),
        )
    }
}
