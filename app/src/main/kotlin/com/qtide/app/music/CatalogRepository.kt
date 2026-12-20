package com.qtide.app.music

import com.qtide.app.ui.components.qualityTags
import com.qtide.core.model.Quality
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.model.TrackCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Cross-service catalogue built on each backend's track search. Tracks are grouped across
 * services (so every row knows which services have it and at what quality), and albums,
 * singles and artists are derived from the same rows.
 */
class CatalogRepository(
    private val backends: () -> Map<Service, ServiceBackend>,
    private val connected: () -> List<Service>,
) {
    private suspend fun searchOn(service: Service, query: String): List<ServiceTrack> {
        val backend = backends()[service] ?: return emptyList()
        val rows = runCatching { backend.search(query, Quality.defaultFor(service)) }.getOrDefault(emptyList())
        return rows.map { ServiceTrack(service, it) }
    }

    suspend fun search(query: String): CatalogSearch = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext CatalogSearch(emptyList(), emptyList(), emptyList())
        val services = connected()
        val offers = coroutineScope {
            services.map { svc -> async { searchOn(svc, q) } }.awaitAll()
        }.flatten()
        CatalogSearch(
            tracks = groupTracks(offers),
            albums = albumsFrom(offers),
            artists = artistsFrom(offers),
        )
    }

    private fun groupTracks(offers: List<ServiceTrack>): List<TrackGroup> {
        val groups = LinkedHashMap<String, MutableList<ServiceTrack>>()
        for (t in offers) {
            val key = normalizeKey(t.candidate.title) + "|" + normalizeKey(firstArtist(t.candidate.artist))
            groups.getOrPut(key) { ArrayList() } += t
        }
        return groups.values.map { list ->
            val sorted = list.sortedByDescending { qualityRank(it.candidate) }
            TrackGroup(primary = sorted.first(), offers = sorted)
        }
    }

    private fun firstArtist(raw: String?): String = raw.orEmpty().substringBefore(",").trim()

    fun albumsFrom(offers: List<ServiceTrack>): List<RemoteAlbum> {
        val groups = LinkedHashMap<String, MutableList<ServiceTrack>>()
        for (t in offers) {
            val album = t.candidate.album?.trim().orEmpty()
            if (album.isEmpty()) continue
            val key = normalizeKey(album) + "|" + normalizeKey(firstArtist(t.candidate.artist))
            groups.getOrPut(key) { ArrayList() } += t
        }
        return groups.values.mapNotNull { list ->
            val distinct = list.distinctBy { normalizeKey(it.candidate.title) + "|" + normalizeKey(it.candidate.artist) }
            val best = distinct.maxByOrNull { qualityRank(it.candidate) } ?: return@mapNotNull null
            RemoteAlbum(
                service = best.service,
                title = best.candidate.album?.trim().orEmpty(),
                artist = best.candidate.artist?.trim().orEmpty(),
                artworkUrl = distinct.firstNotNullOfOrNull { it.candidate.artworkUrl },
                tracks = distinct,
            )
        }.sortedByDescending { it.tracks.size }
    }

    fun artistsFrom(offers: List<ServiceTrack>): List<RemoteArtist> {
        val groups = LinkedHashMap<String, MutableList<ServiceTrack>>()
        for (t in offers) {
            val artist = t.candidate.artist?.trim().orEmpty()
            if (artist.isEmpty()) continue
            groups.getOrPut(normalizeKey(firstArtist(artist))) { ArrayList() } += t
        }
        return groups.values.map { list ->
            val best = list.maxByOrNull { qualityRank(it.candidate) }!!
            RemoteArtist(
                service = best.service,
                name = best.candidate.artist?.trim().orEmpty(),
                artworkUrl = list.firstNotNullOfOrNull { it.candidate.artworkUrl },
                tracks = list.distinctBy { it.candidate.id },
            )
        }.sortedByDescending { it.tracks.size }
    }

    /** Tracks of one album (or single/EP) on [service], matched by album + artist name. */
    suspend fun albumTracks(service: Service, title: String, artist: String): List<ServiceTrack> = withContext(Dispatchers.IO) {
        val q = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val rows = searchOn(service, q)
        val normTitle = normalizeKey(title)
        val normArtist = normalizeKey(firstArtist(artist))
        val exact = rows.filter { normalizeKey(it.candidate.album) == normTitle }
        val loose = if (exact.isEmpty()) {
            rows.filter { t ->
                val a = normalizeKey(t.candidate.album)
                a.isNotEmpty() && (a.contains(normTitle) || normTitle.contains(a))
            }
        } else emptyList()
        val matched = (exact + loose).ifEmpty {
            rows.filter { t -> normArtist.isNotEmpty() && normalizeKey(t.candidate.artist).contains(normArtist) }
        }.ifEmpty { rows }
        matched.distinctBy { it.candidate.id }
    }

    /** Search rows of an artist on [service] (popular tracks + everything to derive releases). */
    suspend fun artistTracks(service: Service, name: String): List<ServiceTrack> = withContext(Dispatchers.IO) {
        val rows = searchOn(service, name)
        val normName = normalizeKey(firstArtist(name))
        val matched = rows.filter { normalizeKey(it.candidate.artist).contains(normName) }
        (matched.ifEmpty { rows }).distinctBy { it.candidate.id }
    }

    /** For every connected service: does it have [title] by [artist], and at what quality? */
    suspend fun albumAvailability(title: String, artist: String): List<ServiceOffer> = withContext(Dispatchers.IO) {
        val normTitle = normalizeKey(title)
        val q = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val services = connected()
        coroutineScope {
            services.map { svc ->
                async {
                    val rows = searchOn(svc, q).filter { normalizeKey(it.candidate.album) == normTitle }
                    val best = rows.maxByOrNull { qualityRank(it.candidate) }
                    if (best == null) {
                        ServiceOffer(svc, null)
                    } else {
                        ServiceOffer(svc, qualityTags(best.qualitySummary).firstOrNull()?.label, qualityDetailOf(best.candidate))
                    }
                }
            }.awaitAll()
        }
    }

    /** For every connected service: best match for one song and its quality label. */
    suspend fun trackAvailability(title: String, artist: String): List<ServiceOffer> = withContext(Dispatchers.IO) {
        val normTitle = normalizeKey(title)
        val normArtist = normalizeKey(firstArtist(artist))
        val q = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val services = connected()
        coroutineScope {
            services.map { svc ->
                async {
                    val rows = searchOn(svc, q)
                    val exact = rows.filter {
                        normalizeKey(it.candidate.title) == normTitle &&
                            (normArtist.isEmpty() || normalizeKey(it.candidate.artist).contains(normArtist) || normArtist.contains(normalizeKey(firstArtist(it.candidate.artist))))
                    }
                    val best = exact.maxByOrNull { qualityRank(it.candidate) }
                    if (best == null) {
                        ServiceOffer(svc, null)
                    } else {
                        ServiceOffer(svc, qualityTags(best.qualitySummary).firstOrNull()?.label, qualityDetailOf(best.candidate))
                    }
                }
            }.awaitAll()
        }
    }

    companion object {
        fun downloadRequestOf(t: ServiceTrack, trackNumber: Int? = null, discNumber: Int? = null, year: Int? = null): DownloadRequest {
            val c = t.candidate
            return DownloadRequest(
                service = t.service.slug,
                trackId = c.id,
                title = c.title.trim(),
                artist = c.artist?.trim().orEmpty(),
                album = c.album?.trim().orEmpty(),
                artworkUrl = c.artworkUrl,
                durationSec = c.durationSec,
                isrc = c.isrc,
                explicit = c.explicit,
                trackNumber = trackNumber,
                discNumber = discNumber,
                year = year,
            )
        }
    }
}
