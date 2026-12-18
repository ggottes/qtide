package com.qtide.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetAppsTest {
    @Test
    fun mochyPrefersReleaseOverProfileableOverDebug() {
        val candidates = TargetApp.MOCHY.packageCandidates
        assertEquals("com.mochyy.mochymusic", candidates[0])
        assertEquals("com.mochyy.mochymusic.profileable", candidates[1])
        assertEquals("com.mochyy.mochymusic.debug", candidates[2])
        assertEquals("com.mochyy.mochymusic", pickInstalled(candidates, candidates.toSet()))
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
    fun candidatesAreUniqueAndIncludePreferredPackage() {
        for (target in TargetApp.entries) {
            assertEquals(target.packageCandidates.size, target.packageCandidates.toSet().size)
            assertEquals(target.packageCandidates.first(), target.preferredPackage)
            assertTrue(target.packageCandidates.isNotEmpty())
        }
        assertEquals(2, TargetApp.entries.size)
    }
}
