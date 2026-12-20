package com.qtide.app.music

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.qtide.app.MainActivity
import com.qtide.app.data.AppLog
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.PlaybackService
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.random.Random

/** One row of the play queue (local file and/or a stream on a service). */
data class PlayItem(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    val coverFile: String? = null,
    val storagePath: String? = null,
    val serviceSlug: String? = null,
    val trackId: String? = null,
    val qualityLabel: String? = null,
    val durationMs: Long = 0L,
    val isLocal: Boolean = false,
) {
    val artworkModel: String? get() = coverFile?.takeIf { it.isNotBlank() } ?: artworkUrl?.takeIf { it.isNotBlank() }

    companion object {
        fun of(track: MusicTrack) = PlayItem(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl,
            coverFile = track.coverFile,
            storagePath = track.storagePath,
            serviceSlug = track.service.takeIf { it.isNotBlank() },
            trackId = track.trackId.takeIf { it.isNotBlank() },
            qualityLabel = track.qualityLabel,
            durationMs = track.durationMs,
            isLocal = track.isLocalFile,
        )

        fun of(offer: ServiceTrack) = PlayItem(
            id = offer.key,
            title = offer.candidate.title.trim(),
            artist = offer.candidate.artist?.trim().orEmpty(),
            album = offer.candidate.album?.trim().orEmpty(),
            artworkUrl = offer.candidate.artworkUrl,
            serviceSlug = offer.service.slug,
            trackId = offer.candidate.id,
            qualityLabel = offer.bestTag?.label,
            durationMs = ((offer.candidate.durationSec ?: 0.0) * 1000.0).toLong(),
            isLocal = false,
        )
    }
}

/** Uses the downloaded local file when present, otherwise streams the offer. */
fun LibraryStore.playItemFor(offer: ServiceTrack): PlayItem {
    val local = find(offer.service.slug, offer.candidate.id)
    return if (local != null) PlayItem.of(local) else PlayItem.of(offer)
}

data class PlaybackState(
    val current: PlayItem? = null,
    val queue: List<PlayItem> = emptyList(),
    val index: Int = -1,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: Boolean = false,
    val qualityLabel: String? = null,
    val error: String? = null,
)

/** App-scoped ExoPlayer + MediaSession engine; the UI observes [state] and calls the commands. */
class PlayerEngine(
    private val context: Context,
    private val settings: SettingsStore,
    private val backends: () -> Map<Service, ServiceBackend>,
    private val storage: () -> LibraryStorage,
    private val log: AppLog,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val player: ExoPlayer by lazy {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .also { p ->
                p.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        publish()
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) handleEnded() else publish()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        errorMessage = error.errorCodeName
                        isLoadingFlag = false
                        log.warn("music", "playback error ${error.errorCodeName}")
                        publish()
                    }
                })
            }
    }

    private var session: MediaSession? = null
    private val queue = ArrayList<PlayItem>()
    private var index = -1
    private var shuffled = false
    private var looping = false
    private var isLoadingFlag = false
    private var errorMessage: String? = null
    private var resolvedQuality: String? = null
    private var generation = 0
    private var resolveJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state

    init {
        scope.launch {
            while (isActive) {
                if (queue.isNotEmpty()) publish()
                delay(500)
            }
        }
    }

    /** Called by [PlaybackService] on the main thread. */
    fun createSession(sessionContext: Context): MediaSession {
        session?.let { return it }
        val intent = Intent(sessionContext, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            sessionContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val created = MediaSession.Builder(sessionContext, player)
            .setId("qtide")
            .setSessionActivity(pending)
            .build()
        session = created
        return created
    }

    fun releaseSession() {
        runCatching { session?.release() }
        session = null
    }

    private fun publish() {
        val current = queue.getOrNull(index)
        _state.value = PlaybackState(
            current = current,
            queue = queue.toList(),
            index = index,
            isPlaying = runCatching { player.isPlaying }.getOrDefault(false),
            isLoading = isLoadingFlag,
            positionMs = runCatching { if (player.mediaItemCount > 0) player.currentPosition.coerceAtLeast(0) else 0L }.getOrDefault(0L),
            durationMs = runCatching {
                val d = if (player.mediaItemCount > 0) player.duration else C.TIME_UNSET
                if (d != C.TIME_UNSET && d > 0) d else (current?.durationMs ?: 0L)
            }.getOrDefault(current?.durationMs ?: 0L),
            shuffle = shuffled,
            repeat = looping,
            qualityLabel = resolvedQuality ?: current?.qualityLabel,
            error = errorMessage,
        )
    }

    fun playQueue(items: List<PlayItem>, startIndex: Int) {
        if (items.isEmpty()) return
        queue.clear()
        queue.addAll(items)
        index = startIndex.coerceIn(0, items.lastIndex)
        shuffled = false
        errorMessage = null
        loadCurrent(autoPlay = true)
    }

    fun playNow(item: PlayItem) {
        playQueue(listOf(item), 0)
    }

    fun addToQueue(items: List<PlayItem>) {
        if (items.isEmpty()) return
        val known = queue.map { it.id }.toSet()
        queue.addAll(items.filter { it.id !in known })
        if (index < 0) {
            index = 0
        }
        publish()
    }

    fun removeFromQueue(position: Int) {
        if (position !in queue.indices) return
        queue.removeAt(position)
        if (queue.isEmpty()) {
            stop()
            return
        }
        when {
            position < index -> index -= 1
            position == index -> {
                if (index > queue.lastIndex) index = queue.lastIndex
                loadCurrent(autoPlay = runCatching { player.playWhenReady }.getOrDefault(false))
                return
            }
        }
        publish()
    }

    fun toggle() {
        if (queue.isEmpty()) return
        val p = player
        when {
            p.playbackState == Player.STATE_ENDED -> {
                p.seekTo(0)
                ensureForeground()
                p.play()
            }
            p.isPlaying -> p.pause()
            p.mediaItemCount == 0 -> loadCurrent(autoPlay = true)
            else -> {
                ensureForeground()
                p.play()
            }
        }
    }

    fun next() {
        if (queue.isEmpty()) return
        if (shuffled && queue.size > 1) {
            var pick = index
            while (pick == index) pick = Random.nextInt(queue.size)
            index = pick
        } else if (index < queue.lastIndex) {
            index += 1
        } else {
            index = 0
        }
        loadCurrent(autoPlay = true)
    }

    fun previous() {
        if (queue.isEmpty()) return
        val p = player
        if (runCatching { p.currentPosition }.getOrDefault(0L) > 3000L && p.mediaItemCount > 0) {
            p.seekTo(0)
            return
        }
        index = if (index > 0) index - 1 else queue.lastIndex
        loadCurrent(autoPlay = true)
    }

    fun seekTo(positionMs: Long) {
        runCatching { if (player.mediaItemCount > 0) player.seekTo(positionMs.coerceAtLeast(0L)) }
        publish()
    }

    fun toggleShuffle() {
        shuffled = !shuffled
        publish()
    }

    fun toggleRepeat() {
        looping = !looping
        publish()
    }

    fun stop() {
        generation++
        resolveJob?.cancel()
        runCatching { player.stop() }
        queue.clear()
        index = -1
        isLoadingFlag = false
        errorMessage = null
        resolvedQuality = null
        publish()
    }

    /** Stops playback; called when the media session service is destroyed without a session. */
    fun releasePlayer() {
        runCatching { player.release() }
    }

    private fun handleEnded() {
        if (looping) {
            runCatching {
                player.seekTo(0)
                ensureForeground()
                player.play()
            }
            publish()
            return
        }
        if (index < queue.lastIndex || (shuffled && queue.size > 1)) {
            next()
        } else {
            runCatching { player.seekTo(0) }
            publish()
        }
    }

    private fun ensureForeground() {
        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
        }
    }

    private fun loadCurrent(autoPlay: Boolean) {
        val item = queue.getOrNull(index) ?: return
        val gen = ++generation
        resolveJob?.cancel()
        isLoadingFlag = true
        errorMessage = null
        resolvedQuality = null
        publish()
        resolveJob = scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { resolve(item) } }
            if (gen != generation) return@launch
            result.onSuccess { rp ->
                val artUri = item.artworkModel?.let { model ->
                    if (model.startsWith("http", ignoreCase = true)) Uri.parse(model) else runCatching { Uri.fromFile(File(model)) }.getOrNull()
                }
                val metadata = MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artist)
                    .setAlbumTitle(item.album)
                    .apply { if (artUri != null) setArtworkUri(artUri) }
                    .build()
                val mediaItem = MediaItem.Builder().setUri(rp.uri).setMediaMetadata(metadata).build()
                isLoadingFlag = false
                resolvedQuality = rp.qualityLabel ?: item.qualityLabel
                runCatching {
                    player.setMediaItem(mediaItem)
                    player.prepare()
                    if (autoPlay) {
                        ensureForeground()
                        player.play()
                    }
                }.onFailure { errorMessage = it.message ?: "error" }
                publish()
            }.onFailure { e ->
                isLoadingFlag = false
                errorMessage = e.message ?: e.javaClass.simpleName
                log.warn("music", "resolve failed ${item.id}: $errorMessage")
                publish()
            }
        }
    }

    private data class ResolvedPlayback(val uri: String, val qualityLabel: String?)

    private fun resolve(item: PlayItem): ResolvedPlayback {
        val storageNow = storage()
        val path = item.storagePath
        if (!path.isNullOrBlank() && storageNow.exists(path)) {
            val uri = storageNow.uriFor(path) ?: throw IOException("file missing")
            return ResolvedPlayback(uri, item.qualityLabel)
        }
        val slug = item.serviceSlug
        val trackId = item.trackId
        if (slug.isNullOrBlank() || trackId.isNullOrBlank()) throw IOException("file missing")
        return resolveRemote(slug, trackId)
    }

    private fun resolveRemote(serviceSlug: String, trackId: String): ResolvedPlayback {
        val service = Service.fromSlug(serviceSlug) ?: throw IOException("unknown service")
        val backend = backends()[service] ?: throw IOException("signed out")
        val quality = qualityForPreference(service, settings.streamQuality)
        val resolved = backend.resolveStream(trackId, quality, atmosWanted = false, nativeFile = false)
            ?: throw IOException("not_found")
        val label = resolved.meta.quality
        return when (resolved) {
            is ResolvedStream.Proxy -> {
                if (resolved.headers.isEmpty()) {
                    ResolvedPlayback(resolved.upstreamUrl, label)
                } else {
                    val file = playbackCacheFile(service, trackId, quality, "proxy")
                    if (!file.isFile || file.length() <= 0L) MediaFiller.downloadUrl(resolved.upstreamUrl, resolved.headers, file)
                    ResolvedPlayback(Uri.fromFile(file).toString(), label)
                }
            }
            is ResolvedStream.Cached, is ResolvedStream.Dash -> fillPlayable(backend, service, trackId, quality, resolved)
        }
    }

    private fun fillPlayable(
        backend: ServiceBackend,
        service: Service,
        trackId: String,
        quality: com.qtide.core.model.Quality,
        resolved: ResolvedStream,
    ): ResolvedPlayback {
        val file = playbackCacheFile(service, trackId, quality, "cache")
        val label = resolved.meta.quality
        if (file.isFile && file.length() > 0L) return ResolvedPlayback(Uri.fromFile(file).toString(), label)
        val tmp = File(file.path + ".part")
        runCatching { tmp.delete() }
        val atmos = resolved.meta.atmos == true
        val fill = backend.cachedAudioFile(trackId, quality, tmp, atmosWanted = atmos, nativeFile = false)
        if (fill != null && tmp.isFile && tmp.length() > 0L) {
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            return ResolvedPlayback(Uri.fromFile(file).toString(), fill.label ?: label)
        }
        runCatching { tmp.delete() }
        val blob = backend.cachedAudio(trackId, quality)
        if (blob != null) {
            file.writeBytes(blob.bytes)
            return ResolvedPlayback(Uri.fromFile(file).toString(), blob.label ?: label)
        }
        val bytes = backend.cachedBytes(trackId, quality) ?: throw IOException("audio unavailable")
        file.writeBytes(bytes)
        return ResolvedPlayback(Uri.fromFile(file).toString(), label)
    }

    private fun playbackCacheFile(service: Service, trackId: String, quality: com.qtide.core.model.Quality, mode: String): File {
        val dir = File(context.cacheDir, "playback").apply { mkdirs() }
        val safeId = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(dir, "${service.slug}_${safeId}_${quality.value}_$mode.audio")
    }
}
