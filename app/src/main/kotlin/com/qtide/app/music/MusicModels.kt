package com.qtide.app.music

import com.qtide.app.ui.components.QualityTag
import com.qtide.app.ui.components.qualityTags
import com.qtide.core.model.Quality
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.Service
import com.qtide.core.model.StreamMeta
import com.qtide.core.model.TrackCandidate
import kotlinx.serialization.Serializable

/** One track known to the local library (downloaded through Qtide or found in the folder). */
@Serializable
data class MusicTrack(
    val id: String,
    val service: String = "",
    val trackId: String = "",
    val title: String,
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    /** Absolute path of the cached cover image inside the app's files dir. */
    val coverFile: String? = null,
    val durationMs: Long = 0L,
    val qualityLabel: String? = null,
    val format: String? = null,
    val isrc: String? = null,
    val explicit: Boolean? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    /** Relative path inside the active [LibraryStorage]. */
    val storagePath: String = "",
    val sizeBytes: Long = 0L,
    val addedAt: Long = 0L,
    val source: String = SOURCE_DOWNLOAD,
) {
    val isLocalFile: Boolean get() = source == SOURCE_LOCAL

    val coverModel: String?
        get() = coverFile?.takeIf { it.isNotBlank() } ?: artworkUrl?.takeIf { it.isNotBlank() }

    companion object {
        const val SOURCE_DOWNLOAD = "download"
        const val SOURCE_LOCAL = "local"
    }
}

@Serializable
data class DownloadRequest(
    val service: String,
    val trackId: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    val durationSec: Double? = null,
    val isrc: String? = null,
    val explicit: Boolean? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
) {
    val key: String get() = "$service:$trackId"
}

enum class DownloadState { QUEUED, RUNNING, DONE, FAILED, CANCELED }

data class DownloadTask(
    val id: String,
    val request: DownloadRequest,
    val state: DownloadState = DownloadState.QUEUED,
    val bytes: Long = 0L,
    val total: Long = 0L,
    val error: String? = null,
    val fileName: String? = null,
)

enum class ReleaseKind { ALBUM, SINGLE, EP }

fun releaseKindOf(trackCount: Int): ReleaseKind = when {
    trackCount <= 2 -> ReleaseKind.SINGLE
    trackCount <= 6 -> ReleaseKind.EP
    else -> ReleaseKind.ALBUM
}

/** One search row tagged with the service it came from. */
data class ServiceTrack(val service: Service, val candidate: TrackCandidate) {
    val key: String get() = "${service.slug}:${candidate.id}"
    val qualitySummary: String get() = qualitySummaryOf(candidate)
    val bestTag: QualityTag? get() = qualityTags(qualitySummary).firstOrNull()
}

/** The same song offered by several services, best offer first. */
data class TrackGroup(val primary: ServiceTrack, val offers: List<ServiceTrack>)

/** An album/single/EP collected from one service's search rows. */
data class RemoteAlbum(
    val service: Service,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val tracks: List<ServiceTrack>,
    val year: Int? = null,
) {
    val kind: ReleaseKind get() = releaseKindOf(if (tracks.isEmpty()) 1 else tracks.size)
}

/** Common [StreamMeta] of any [ResolvedStream] variant. */
val ResolvedStream.meta: StreamMeta
    get() = when (this) {
        is ResolvedStream.Cached -> this.meta
        is ResolvedStream.Proxy -> this.meta
        is ResolvedStream.Dash -> this.meta
    }

data class RemoteArtist(
    val service: Service,
    val name: String,
    val artworkUrl: String?,
    val tracks: List<ServiceTrack>,
)

data class CatalogSearch(
    val tracks: List<TrackGroup>,
    val albums: List<RemoteAlbum>,
    val artists: List<RemoteArtist>,
)

/** Whether (and at what quality) a connected service offers an album or track. */
data class ServiceOffer(val service: Service, val label: String?, val detail: String? = null) {
    val available: Boolean get() = label != null
}

fun qualitySummaryOf(c: TrackCandidate): String {
    val q = c.audioQuality?.uppercase().orEmpty()
    val fmt = c.format?.lowercase().orEmpty()
    val atmos = c.atmos == true || q.contains("ATMOS") || fmt.contains("eac3")
    val hires = q.contains("HI_RES") || q == "HIRES" || (c.bitDepth ?: 0) >= 24
    val lossless = hires || q.contains("LOSSLESS") || fmt == "flac" || fmt == "alac"
    val parts = ArrayList<String>()
    if (atmos) parts += "Dolby Atmos"
    if (hires) parts += "Hi-Res"
    if (lossless) parts += "Lossless"
    if (parts.isEmpty()) {
        parts += when {
            fmt.contains("mp3") || fmt == "mpeg" -> "MP3"
            fmt == "aac" || fmt == "m4a" -> "AAC"
            else -> "Lossless"
        }
    }
    return parts.joinToString(" · ")
}

fun qualityRank(c: TrackCandidate): Int {
    val q = c.audioQuality?.uppercase().orEmpty()
    val fmt = c.format?.lowercase().orEmpty()
    return when {
        q.contains("HI_RES") || q == "HIRES" || (c.bitDepth ?: 0) >= 24 -> 5
        c.atmos == true || q.contains("ATMOS") || fmt.contains("eac3") -> 4
        q.contains("LOSSLESS") || fmt == "flac" || fmt == "alac" -> 3
        q == "HIGH" || fmt == "mp3" || fmt == "aac" || fmt == "m4a" -> 2
        else -> 1
    }
}

fun qualityDetailOf(c: TrackCandidate): String? {
    val bits = c.bitDepth?.takeIf { it > 0 }
    val rate = c.sampleRate?.takeIf { it > 0 }
    if (bits == null && rate == null) return null
    val parts = ArrayList<String>()
    if (bits != null) parts += "$bits-bit"
    if (rate != null) {
        val khz = if (rate % 1000 == 0) "${rate / 1000}" else String.format(java.util.Locale.US, "%.1f", rate / 1000.0)
        parts += "$khz kHz"
    }
    return parts.joinToString(" / ")
}

fun bestQualityLabelOf(offers: List<ServiceTrack>): String? =
    offers.maxByOrNull { qualityRank(it.candidate) }?.let { tag ->
        qualityTags(tag.qualitySummary).firstOrNull()?.label
    }

fun normalizeKey(s: String?): String =
    s.orEmpty().lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

/** Quality tier requested for a download/stream preference key ("best", "hires", …). */
fun qualityForPreference(service: Service, pref: String): Quality = when (pref) {
    "best" -> Quality.defaultFor(service)
    "hires" -> Quality.HIRES
    "lossless" -> Quality.LOSSLESS
    "high" -> Quality.HIGH
    "low" -> Quality.LOW
    else -> Quality.defaultFor(service)
}
