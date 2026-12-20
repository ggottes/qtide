package com.qtide.app.music

import android.content.Context
import com.qtide.app.data.AppLog
import com.qtide.app.ui.components.qualityTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/** One album/single/EP in the local library (grouped from tracks). */
data class LocalAlbum(
    val key: String,
    val title: String,
    val artist: String,
    val year: Int?,
    val tracks: List<MusicTrack>,
) {
    val artworkModel: String? get() = tracks.firstNotNullOfOrNull { it.coverModel }
    val kind: ReleaseKind get() = releaseKindOf(tracks.size)
    val durationMs: Long get() = tracks.sumOf { it.durationMs }
}

data class LocalArtist(
    val key: String,
    val name: String,
    val tracks: List<MusicTrack>,
) {
    val artworkModel: String? get() = tracks.firstNotNullOfOrNull { it.coverModel }
}

/**
 * Persistent local music index (`filesDir/library/library.json`) plus a folder scanner that
 * picks up audio files copied into the download folder outside Qtide.
 */
class LibraryStore(
    context: Context,
    private val log: AppLog,
) {
    private val dir = File(context.filesDir, "library")
    private val indexFile = File(dir, "library.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _tracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val tracks: StateFlow<List<MusicTrack>> = _tracks

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    init {
        load()
    }

    @Synchronized
    private fun load() {
        val loaded = runCatching {
            if (indexFile.isFile) json.decodeFromString<List<MusicTrack>>(indexFile.readText(Charsets.UTF_8)) else emptyList()
        }.getOrNull().orEmpty()
        _tracks.value = loaded
    }

    @Synchronized
    private fun save(list: List<MusicTrack>) {
        runCatching {
            dir.mkdirs()
            val tmp = File(indexFile.path + ".tmp")
            tmp.writeText(json.encodeToString(list), Charsets.UTF_8)
            if (indexFile.exists()) indexFile.delete()
            if (!tmp.renameTo(indexFile)) {
                tmp.copyTo(indexFile, overwrite = true)
                tmp.delete()
            }
        }.onFailure { log.warn("music", "library save failed: ${it.message}") }
    }

    fun add(track: MusicTrack) {
        val next = _tracks.value.filterNot { it.id == track.id } + track
        _tracks.value = next
        save(next)
    }

    fun addAll(newTracks: List<MusicTrack>) {
        if (newTracks.isEmpty()) return
        val ids = newTracks.map { it.id }.toSet()
        val next = _tracks.value.filterNot { it.id in ids } + newTracks
        _tracks.value = next
        save(next)
    }

    fun remove(id: String) {
        val next = _tracks.value.filterNot { it.id == id }
        _tracks.value = next
        save(next)
    }

    fun isDownloaded(service: String, trackId: String): Boolean =
        _tracks.value.any { it.service == service && it.trackId == trackId && it.source == MusicTrack.SOURCE_DOWNLOAD }

    fun find(service: String, trackId: String): MusicTrack? =
        _tracks.value.firstOrNull { it.service == service && it.trackId == trackId && it.source == MusicTrack.SOURCE_DOWNLOAD }

    /** Scans [storage] for audio files not yet in the index and adds them as local tracks. */
    suspend fun scan(storage: LibraryStorage): Int = withContext(Dispatchers.IO) {
        _scanning.value = true
        try {
            val files = runCatching { storage.listAudio() }.getOrDefault(emptyList())
            val known = _tracks.value.map { it.storagePath }.toSet()
            val knownIds = _tracks.value.map { it.id }.toSet()
            val added = ArrayList<MusicTrack>()
            for (f in files) {
                if (f.path in known) continue
                val id = "local:" + f.path.hashCode().toUInt().toString(16)
                if (id in knownIds) continue
                added += trackFromFile(f)
            }
            if (added.isNotEmpty()) addAll(added)
            added.size
        } finally {
            _scanning.value = false
        }
    }

    private fun trackFromFile(f: StoredFile): MusicTrack {
        val parts = f.path.split('/').filter { it.isNotEmpty() }
        val baseName = f.name.substringBeforeLast('.')
        // "01 - Title" / "01. Title" / "01 Title"
        val numbered = Regex("^(\\d{1,3})\\s*[-._]?\\s+(.+)$").matchEntire(baseName)
        val trackNo = numbered?.groupValues?.get(1)?.toIntOrNull()
        var title = numbered?.groupValues?.get(2)?.trim() ?: baseName.trim()
        var artist = ""
        var album = ""
        var year: Int? = null
        if (parts.size >= 3) {
            album = parts[parts.size - 2]
            artist = parts[parts.size - 3]
        } else if (parts.size == 2) {
            album = parts[0]
        }
        // "Artist - Title" when there is no folder artist.
        if (artist.isEmpty() && title.contains(" - ")) {
            val idx = title.indexOf(" - ")
            artist = title.substring(0, idx).trim()
            title = title.substring(idx + 3).trim()
        }
        if (album.isNotEmpty()) {
            val yearMatch = Regex("\\((\\d{4})\\)").find(album)
            if (yearMatch != null) {
                year = yearMatch.groupValues[1].toIntOrNull()
                album = album.replace(yearMatch.value, "").trim()
            }
        }
        return MusicTrack(
            id = "local:" + f.path.hashCode().toUInt().toString(16),
            title = title.ifBlank { baseName },
            artist = artist,
            album = album,
            durationMs = 0L,
            format = f.name.substringAfterLast('.', "").lowercase(),
            trackNumber = trackNo,
            year = year,
            storagePath = f.path,
            sizeBytes = f.size,
            addedAt = f.lastModified,
            source = MusicTrack.SOURCE_LOCAL,
        )
    }

    companion object {
        fun albumsOf(tracks: List<MusicTrack>): List<LocalAlbum> {
            val groups = LinkedHashMap<String, MutableList<MusicTrack>>()
            for (t in tracks) {
                val albumName = t.album.ifBlank { t.title }
                val key = normalizeKey(albumName) + "|" + normalizeKey(t.artist)
                groups.getOrPut(key) { ArrayList() } += t
            }
            return groups.map { (key, list) ->
                val sorted = list.sortedWith(compareBy<MusicTrack> { it.discNumber ?: 1 }.thenBy { it.trackNumber ?: 999 }.thenBy { it.title })
                LocalAlbum(
                    key = key,
                    title = sorted.first().album.ifBlank { sorted.first().title },
                    artist = sorted.first().artist,
                    year = sorted.firstNotNullOfOrNull { it.year },
                    tracks = sorted,
                )
            }.sortedBy { it.title.lowercase() }
        }

        fun artistsOf(tracks: List<MusicTrack>): List<LocalArtist> {
            val groups = LinkedHashMap<String, MutableList<MusicTrack>>()
            for (t in tracks) {
                val name = t.artist.ifBlank { "—" }
                groups.getOrPut(normalizeKey(name)) { ArrayList() } += t
            }
            return groups.map { (key, list) -> LocalArtist(key, list.first().artist.ifBlank { "—" }, list) }
                .sortedBy { it.name.lowercase() }
        }

        fun bestQualityLabel(tracks: List<MusicTrack>): String? =
            tracks.asSequence().mapNotNull { it.qualityLabel }.mapNotNull { label ->
                qualityTags(label).firstOrNull()
            }.maxByOrNull { tag ->
                when (tag.glyph) {
                    com.qtide.app.ui.components.QualityGlyph.HI_RES -> 4
                    com.qtide.app.ui.components.QualityGlyph.DOLBY_ATMOS -> 3
                    com.qtide.app.ui.components.QualityGlyph.LOSSLESS -> 2
                    else -> 1
                }
            }?.label
    }
}

fun newTaskId(): String = UUID.randomUUID().toString()
