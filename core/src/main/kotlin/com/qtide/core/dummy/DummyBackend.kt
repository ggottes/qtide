package com.qtide.core.dummy

import com.qtide.core.model.Quality
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.model.StreamMeta
import com.qtide.core.model.TrackCandidate
import com.qtide.core.server.AudioCache

/** Embedded 12-second MP3 test tone (205 KB) served in Phase 1 to prove the whole pipeline. */
object DummyAssets {
    val TONE_BYTES: ByteArray by lazy {
        val stream = DummyAssets::class.java.getResourceAsStream("/dummy/tone.mp3")
            ?: error("missing /dummy/tone.mp3 resource")
        stream.use { it.readBytes() }
    }
}

/**
 * Phase 1 stand-in backend for all three services: fixed search rows and a short
 * embedded MP3 served from [AudioCache] through a [com.qtide.core.server.DownloadJobs] job.
 */
class DummyBackend(
    override val service: Service,
    private val toneProvider: () -> ByteArray = { DummyAssets.TONE_BYTES },
) : ServiceBackend {

    override fun search(query: String, quality: Quality): List<TrackCandidate> =
        if (query.isBlank()) emptyList() else TRACKS

    override fun resolveStream(trackId: String, quality: Quality): ResolvedStream? {
        if (trackId !in TRACK_IDS) return null
        return ResolvedStream.Cached(
            cacheKey = AudioCache.keyFor(service, trackId, quality),
            meta = META,
        )
    }

    override fun cachedBytes(trackId: String, quality: Quality): ByteArray? =
        if (trackId in TRACK_IDS) toneProvider() else null

    companion object {
        const val TRACK_ID = "dummy-1"
        val TRACK_IDS: Set<String> = setOf("dummy-1", "dummy-2", "dummy-3")

        val META = StreamMeta(
            format = "mp3",
            codec = "mp3",
            container = "mp3",
            manifest = "none",
            quality = "MP3 128 · 44.1 kHz · Dummy test tone",
            sampleRate = 44100,
            bitrate = 128000,
            contentType = "audio/mpeg",
        )

        val TRACKS: List<TrackCandidate> = listOf(
            TrackCandidate(
                id = "dummy-1",
                title = "Qtide Test Tone",
                artist = "Qtide",
                album = "Local Server Self-Test",
                durationSec = 12.0,
                format = "mp3",
                audioQuality = "HIGH",
            ),
            TrackCandidate(
                id = "dummy-2",
                title = "Qtide Test Tone (2)",
                artist = "Qtide",
                album = "Local Server Self-Test",
                durationSec = 12.0,
                format = "mp3",
                audioQuality = "HIGH",
            ),
            TrackCandidate(
                id = "dummy-3",
                title = "Qtide Test Tone (3)",
                artist = "Qtide",
                album = "Local Server Self-Test",
                durationSec = 12.0,
                format = "mp3",
                audioQuality = "HIGH",
            ),
        )
    }
}
