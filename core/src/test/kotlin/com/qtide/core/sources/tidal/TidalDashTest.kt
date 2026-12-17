package com.qtide.core.sources.tidal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TidalDashTest {

    @Test
    fun sampleRateAndBitDepthComeFromTheManifest() {
        val xml = """<MPD><Period><AdaptationSet><Representation audioSamplingRate="96000" id="1"></Representation></AdaptationSet></Period></MPD>"""
        assertEquals(96000, TidalDash.sampleRate(xml))
        assertEquals(24, TidalDash.bitDepth(xml, 96000))

        val cd = """<MPD><Representation audioSamplingRate="44100"></Representation></MPD>"""
        assertEquals(44100, TidalDash.sampleRate(cd))
        assertEquals(16, TidalDash.bitDepth(cd, 44100))

        val explicit = """<MPD><Representation audioSamplingRate="96000" bitDepth="16"></Representation></MPD>"""
        assertEquals(16, TidalDash.bitDepth(explicit, 96000))
        assertEquals(16, TidalDash.bitDepth(explicit, 192000))

        assertNull(TidalDash.sampleRate("<MPD/>"))
        assertNull(TidalDash.sampleRate("""<Representation audioSamplingRate="12"/>"""))
        assertNull(TidalDash.bitDepth("<MPD/>", null))
    }

    @Test
    fun relativeBaseUrlAndAttributesAreAbsolutizedAgainstTheManifestUrl() {
        val xml = """<MPD><Period><BaseURL>media/</BaseURL><AdaptationSet><Representation id="audio">
            <SegmentTemplate initialization="${'$'}RepresentationID$/init.mp4" media="${'$'}RepresentationID$/seg-${'$'}Number$.m4s" />
        </Representation></AdaptationSet></Period></MPD>"""

        val prepared = TidalDash.prepare(xml, "https://api.tidal.com/v1/tracks/123/playbackinfopostpaywall")

        assertTrue(prepared.contains("<BaseURL>https://api.tidal.com/v1/tracks/123/media/</BaseURL>"))
        assertTrue(prepared.contains("initialization=\"https://api.tidal.com/v1/tracks/123/media/\$RepresentationID\$/init.mp4\""))
        assertTrue(prepared.contains("media=\"https://api.tidal.com/v1/tracks/123/media/\$RepresentationID\$/seg-\$Number\$.m4s\""))
        assertTrue(prepared.contains("<Representation id=\"audio\">"))
    }

    @Test
    fun absoluteBaseUrlIsKeptAndRelativeAttributesResolveAgainstIt() {
        val xml = """<MPD><Period><BaseURL>https://cdn.tidal.example/music/</BaseURL><AdaptationSet><Representation>
            <SegmentTemplate initialization="init.mp4" media="seg-${'$'}Number$.m4s" />
        </Representation></AdaptationSet></Period></MPD>"""

        val prepared = TidalDash.prepare(xml, "https://api.tidal.com/whatever")

        assertTrue(prepared.contains("<BaseURL>https://cdn.tidal.example/music/</BaseURL>"))
        assertTrue(prepared.contains("initialization=\"https://cdn.tidal.example/music/init.mp4\""))
        assertTrue(prepared.contains("media=\"https://cdn.tidal.example/music/seg-\$Number\$.m4s\""))
    }

    @Test
    fun absoluteUrlsAndUnrelatedAttributesAreUntouched() {
        val xml = """<MPD><Period><AdaptationSet><Representation id="a" audioSamplingRate="96000">
            <BaseURL>https://cdn.example/a/b/</BaseURL>
            <SegmentTemplate timescale="96000" initialization="https://cdn.example/a/init.mp4" media="https://cdn.example/a/seg-${'$'}Number$.m4s" />
        </Representation></AdaptationSet></Period></MPD>"""

        assertEquals(xml, TidalDash.prepare(xml, "https://api.tidal.com/other"))
    }

    @Test
    fun relativeMediaWithoutBaseUrlUsesTheManifestUrlAndProtocolRelativeBecomesHttps() {
        val xml = """<MPD><Representation><SegmentTemplate media="chunks/seg-${'$'}Number$.m4s" initialization="//cdn.example/init.mp4" /></Representation></MPD>"""
        val prepared = TidalDash.prepare(xml, "https://cdn.example/dir/manifest.mpd")
        assertTrue(prepared.contains("media=\"https://cdn.example/dir/chunks/seg-\$Number\$.m4s\""))
        assertTrue(prepared.contains("initialization=\"https://cdn.example/init.mp4\""))

        // Without any base URL a bare relative path cannot be resolved, but //host still can.
        val noBase = TidalDash.prepare(xml, null)
        assertTrue(noBase.contains("media=\"chunks/seg-\$Number\$.m4s\""))
        assertTrue(noBase.contains("initialization=\"https://cdn.example/init.mp4\""))
    }

    @Test
    fun preparedDashXmlNeverContainsDataUriPrefix() {
        val xml = """<MPD><Period><Representation audioSamplingRate="96000"><SegmentTimeline><S d="100" r="3"/><S d="50"/></SegmentTimeline></Representation></Period></MPD>"""
        val prepared = TidalDash.prepare(xml, "https://api.tidal.com/playback")
        assertFalse(prepared.contains("data:application/dash+xml"))
        assertEquals(2, TidalDash.segmentHints(prepared))
    }
}
