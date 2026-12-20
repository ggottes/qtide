package com.qtide.app.music

import android.content.Context
import com.qtide.app.data.AppLog
import com.qtide.app.data.SettingsStore
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * App-scoped sequential download queue: resolves a track on its service, writes the audio into
 * the active [LibraryStorage] as `Artist/Album (Year)/NN - Title.ext`, caches the cover and
 * registers the track in [LibraryStore]. Pending requests survive an app restart.
 */
class DownloadManager(
    private val context: Context,
    private val settings: SettingsStore,
    private val backends: () -> Map<Service, ServiceBackend>,
    private val library: LibraryStore,
    private val storage: () -> LibraryStorage,
    private val log: AppLog,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val dir = File(context.filesDir, "library")
    private val pendingFile = File(dir, "downloads.json")
    private val work = Channel<String>(Channel.UNLIMITED)

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks

    private val coverHttp: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    }

    init {
        worker()
        restorePending()
    }

    private fun worker() {
        scope.launch {
            for (id in work) {
                val task = _tasks.value.firstOrNull { it.id == id } ?: continue
                if (task.state != DownloadState.QUEUED) continue
                runTask(task)
            }
        }
    }

    private fun restorePending() {
        val pending = runCatching {
            if (pendingFile.isFile) json.decodeFromString<List<DownloadRequest>>(pendingFile.readText(Charsets.UTF_8)) else emptyList()
        }.getOrNull().orEmpty()
        if (pending.isEmpty()) return
        val restored = pending.map { DownloadTask(newTaskId(), it, DownloadState.QUEUED) }
        _tasks.update { restored + it }
        restored.forEach { work.trySend(it.id) }
    }

    private fun savePending() {
        runCatching {
            dir.mkdirs()
            val waiting = _tasks.value.filter { it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING }.map { it.request }
            pendingFile.writeText(json.encodeToString(waiting), Charsets.UTF_8)
        }
    }

    /** Adds [request] to the queue. Returns false when it is already downloaded or queued. */
    fun enqueue(request: DownloadRequest): Boolean {
        if (library.isDownloaded(request.service, request.trackId)) return false
        if (_tasks.value.any { it.request.key == request.key && (it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING) }) return false
        val task = DownloadTask(newTaskId(), request, DownloadState.QUEUED)
        _tasks.update { listOf(task) + it }
        savePending()
        work.trySend(task.id)
        return true
    }

    /** Queues every track of an album that is not downloaded yet; returns how many were added. */
    fun enqueueAll(requests: List<DownloadRequest>): Int = requests.count { enqueue(it) }

    fun cancel(id: String) {
        _tasks.update { list -> list.map { if (it.id == id && (it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING)) it.copy(state = DownloadState.CANCELED) else it } }
        savePending()
    }

    fun retry(id: String) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        if (task.state != DownloadState.FAILED && task.state != DownloadState.CANCELED) return
        if (library.isDownloaded(task.request.service, task.request.trackId)) return
        _tasks.update { list -> list.map { if (it.id == id) it.copy(state = DownloadState.QUEUED, bytes = 0, total = 0, error = null) else it } }
        savePending()
        work.trySend(id)
    }

    fun clearFinished() {
        _tasks.update { list -> list.filter { it.state == DownloadState.QUEUED || it.state == DownloadState.RUNNING } }
    }

    private fun update(id: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private suspend fun runTask(task: DownloadTask) {
        val id = task.id
        val req = task.request
        if (library.isDownloaded(req.service, req.trackId)) {
            update(id) { it.copy(state = DownloadState.DONE) }
            savePending()
            return
        }
        if (settings.downloadWifiOnly && !onWifi()) {
            update(id) { it.copy(state = DownloadState.QUEUED, error = "wifi_only") }
            scope.launch {
                kotlinx.coroutines.delay(15_000)
                work.trySend(id)
            }
            return
        }
        update(id) { it.copy(state = DownloadState.RUNNING, bytes = 0, total = 0, error = null) }
        val partDir = File(context.cacheDir, "downloads").apply { mkdirs() }
        val part = File(partDir, "$id.part")
        try {
            val service = Service.fromSlug(req.service) ?: throw IllegalStateException("unknown service")
            val backend = backends()[service] ?: throw IllegalStateException("service unavailable")
            val quality = qualityForPreference(service, settings.downloadQuality)
            val wantAtmos = settings.downloadAtmos && quality != com.qtide.core.model.Quality.HIGH && quality != com.qtide.core.model.Quality.LOW
            val filled = MediaFiller.fillToFile(
                backend = backend,
                trackId = req.trackId,
                quality = quality,
                atmosWanted = wantAtmos,
                alacExtension = settings.alacExtension,
                atmosExtension = settings.atmosExtension,
                target = part,
                onProgress = { bytes -> update(id) { if (it.state == DownloadState.RUNNING) it.copy(bytes = bytes) else it } },
            )
            if (isCanceled(id)) return
            if (!part.isFile || part.length() <= 0L) throw IllegalStateException("empty file")
            val cover = cacheCover(req.artworkUrl)
            embedTags(part, filled.extension, req, cover)
            val storageNow = storage()
            val relative = uniquePath(storageNow, relativePathFor(req, filled.extension))
            if (!storageNow.write(relative, part)) throw IllegalStateException("could not write to folder")
            val size = runCatching { part.length() }.getOrDefault(0L)
            val track = MusicTrack(
                id = req.key,
                service = req.service,
                trackId = req.trackId,
                title = req.title,
                artist = req.artist,
                album = req.album,
                artworkUrl = req.artworkUrl,
                coverFile = cover,
                durationMs = ((req.durationSec ?: 0.0) * 1000.0).toLong(),
                qualityLabel = filled.label,
                format = filled.extension,
                isrc = req.isrc,
                explicit = req.explicit,
                trackNumber = req.trackNumber,
                discNumber = req.discNumber,
                year = req.year,
                storagePath = relative,
                sizeBytes = size,
                addedAt = System.currentTimeMillis(),
                source = MusicTrack.SOURCE_DOWNLOAD,
            )
            library.add(track)
            log.info("music", "downloaded ${service.slug} ${req.trackId} -> $relative (${filled.extension}, ${filled.label ?: "?"})")
            update(id) { it.copy(state = DownloadState.DONE, bytes = size, total = size, fileName = relative) }
        } catch (e: CancellationException) {
            update(id) { it.copy(state = DownloadState.CANCELED) }
            throw e
        } catch (e: Exception) {
            log.warn("music", "download failed ${req.service}:${req.trackId}: ${e.message ?: e.javaClass.simpleName}")
            update(id) { if (it.state == DownloadState.CANCELED) it else it.copy(state = DownloadState.FAILED, error = e.message ?: e.javaClass.simpleName) }
        } finally {
            runCatching { part.delete() }
            savePending()
        }
    }

    private fun onWifi(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
    }.getOrDefault(true)

    private fun isCanceled(id: String): Boolean = _tasks.value.firstOrNull { it.id == id }?.state == DownloadState.CANCELED

    private fun uniquePath(storageNow: LibraryStorage, wanted: String): String {
        if (!storageNow.exists(wanted)) return wanted
        val dot = wanted.lastIndexOf('.')
        val base = if (dot > 0) wanted.substring(0, dot) else wanted
        val ext = if (dot > 0) wanted.substring(dot) else ""
        for (i in 2..99) {
            val candidate = "$base ($i)$ext"
            if (!storageNow.exists(candidate)) return candidate
        }
        return "$base (${System.currentTimeMillis()})$ext"
    }

    private fun relativePathFor(req: DownloadRequest, ext: String): String {
        val artist = sanitizeName(req.artist.ifBlank { "Bilinmeyen Sanatçı" })
        val albumRaw = req.album.ifBlank { req.title }
        val albumBase = sanitizeName(albumRaw)
        val year = req.year
        val albumDir = if (year != null && !albumBase.contains(year.toString())) "$albumBase ($year)" else albumBase
        val title = sanitizeName(req.title.ifBlank { "Parça" }).take(90)
        val number = req.trackNumber?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%02d", it) } ?: "00"
        val disc = req.discNumber?.takeIf { it > 1 }?.let { "d$it-" } ?: ""
        return "$artist/$albumDir/$disc$number - $title.$ext"
    }

    private fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().map { ch ->
            when {
                ch.code < 32 -> ' '
                ch in "\\/:*?\"<>|" -> ' '
                else -> ch
            }
        }.joinToString("").replace(Regex("\\s+"), " ").trim().trimEnd('.')
        return cleaned.ifBlank { "—" }.take(80)
    }

    /** Downloads the cover art into `filesDir/covers` so it shows offline; returns the file path. */
    private fun cacheCover(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        val name = hash(url) + ".img"
        val target = File(coversDir, name)
        if (target.isFile && target.length() > 0) return target.absolutePath
        return runCatching {
            coverHttp.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return null
                val bytes = response.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                target.writeBytes(bytes)
                target.absolutePath
            }
        }.getOrNull()
    }

    /** Fetches lyrics and embeds title/artist/album/cover/lyrics into the finished file. */
    private fun embedTags(part: File, extension: String, req: DownloadRequest, cover: String?) {
        runCatching {
            val lyrics = runCatching {
                LyricsFetcher.fetch(req.title, req.artist, req.album, req.durationSec)?.best
            }.getOrNull()
            val ok = TagEmbedder.embed(
                file = part,
                extension = extension,
                meta = TagEmbedder.Meta(
                    title = req.title,
                    artist = req.artist,
                    album = req.album,
                    trackNumber = req.trackNumber,
                    discNumber = req.discNumber,
                    year = req.year,
                    isrc = req.isrc,
                    lyrics = lyrics,
                    coverFile = cover?.let { File(it) },
                ),
            )
            if (ok) log.info("music", "tagged ${req.service}:${req.trackId} (${if (lyrics != null) "lyrics" else "no lyrics"})")
        }.onFailure { log.warn("music", "tag embed failed ${req.service}:${req.trackId}: ${it.message ?: it.javaClass.simpleName}") }
    }

    private fun hash(text: String): String =
        MessageDigest.getInstance("MD5").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}
