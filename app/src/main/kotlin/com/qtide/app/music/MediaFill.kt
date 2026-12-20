package com.qtide.app.music

import com.qtide.core.model.CachedAudioMeta
import com.qtide.core.model.Quality
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.model.StreamMeta
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Result of filling one track into a local file. */
data class FilledMedia(
    val meta: CachedAudioMeta?,
    val streamMeta: StreamMeta?,
    val extension: String,
    val label: String?,
)

/**
 * Shared "resolve + write a complete local file" helper used by the download manager and by
 * the in-app player for streams that have to be assembled/decrypted before they can play.
 */
object MediaFiller {
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    /** Downloads [url] into [target] (with optional [headers]); reports bytes written. */
    fun downloadUrl(
        url: String,
        headers: Map<String, String>,
        target: File,
        onProgress: (Long) -> Unit = {},
    ) {
        target.parentFile?.mkdirs()
        val builder = Request.Builder().url(url)
        for ((k, v) in headers) builder.header(k, v)
        val call = http.newCall(builder.build())
        call.execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body ?: throw IOException("empty body")
            body.byteStream().use { input ->
                FileOutputStream(target).use { output ->
                    val buf = ByteArray(128 * 1024)
                    var written = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        written += n
                        onProgress(written)
                    }
                }
            }
        }
    }

    /**
     * Resolves [trackId] on [backend] and writes the audio to [target]. For Apple, [alacExtension]
     * and [atmosExtension] decide whether the native single file (`.alac` / `.eac3`) or the
     * playable MP4 wrapper (`.m4a`) is requested; other services ignore them.
     */
    fun fillToFile(
        backend: ServiceBackend,
        trackId: String,
        quality: Quality,
        atmosWanted: Boolean,
        alacExtension: String,
        atmosExtension: String,
        target: File,
        onProgress: (Long) -> Unit = {},
    ): FilledMedia {
        runCatching { target.delete() }
        var resolved = backend.resolveStream(trackId, quality, atmosWanted, nativeFile = true)
            ?: throw IOException("not_found")
        val firstMeta = resolved.meta
        val nativeFile = chooseNativeFile(backend.service, firstMeta, alacExtension, atmosExtension)
        if (!nativeFile) {
            // Apple re-resolves with the playable MP4 wrapper; other services ignore the flag.
            val wrapped = runCatching { backend.resolveStream(trackId, quality, atmosWanted, nativeFile = false) }.getOrNull()
            if (wrapped != null) resolved = wrapped
        }
        when (resolved) {
            is ResolvedStream.Proxy -> {
                downloadUrl(resolved.upstreamUrl, resolved.headers, target, onProgress)
                val ext = extensionFor(backend.service, resolved.meta, null, nativeFile, alacExtension, atmosExtension)
                return FilledMedia(null, resolved.meta, ext, resolved.meta.quality)
            }
            is ResolvedStream.Cached, is ResolvedStream.Dash -> {
                val m = resolved.meta
                val fill = fillFromBackend(backend, trackId, quality, m.atmos == true, nativeFile, target, onProgress)
                val ext = extensionFor(backend.service, m, fill, nativeFile, alacExtension, atmosExtension)
                val label = fill?.label ?: m.quality
                return FilledMedia(fill, m, ext, label)
            }
        }
    }

    private fun chooseNativeFile(service: Service, meta: StreamMeta, alacExtension: String, atmosExtension: String): Boolean {
        if (service != Service.APPLE) return true
        val codec = (meta.codec ?: meta.format ?: "").lowercase()
        return when {
            meta.atmos == true || codec == "eac3" -> atmosExtension == "eac3"
            codec == "alac" -> alacExtension == "alac"
            else -> true
        }
    }

    private fun fillFromBackend(
        backend: ServiceBackend,
        trackId: String,
        quality: Quality,
        atmos: Boolean,
        nativeFile: Boolean,
        target: File,
        onProgress: (Long) -> Unit,
    ): CachedAudioMeta? {
        val poller = object : Thread() {
            @Volatile var running = true
            override fun run() {
                while (running) {
                    val len = runCatching { target.length() }.getOrDefault(0L)
                    if (len > 0) onProgress(len)
                    try {
                        Thread.sleep(300)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }
        }
        poller.isDaemon = true
        poller.start()
        try {
            val streamed = backend.cachedAudioFile(trackId, quality, target, atmosWanted = atmos, nativeFile = nativeFile)
            if (streamed != null && target.isFile && target.length() > 0) return streamed
            val detailed = backend.cachedAudio(trackId, quality)
            if (detailed != null) {
                target.parentFile?.mkdirs()
                FileOutputStream(target).use { it.write(detailed.bytes) }
                onProgress(detailed.bytes.size.toLong())
                return CachedAudioMeta(
                    mime = detailed.mime,
                    codec = detailed.codec,
                    sampleRate = detailed.sampleRate,
                    bitDepth = detailed.bitDepth,
                    bitrate = detailed.bitrate,
                    label = detailed.label,
                )
            }
            val bytes = backend.cachedBytes(trackId, quality) ?: throw IOException("no audio for track")
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { it.write(bytes) }
            onProgress(bytes.size.toLong())
            return null
        } finally {
            poller.running = false
            poller.interrupt()
        }
    }

    fun extensionFor(
        service: Service,
        meta: StreamMeta?,
        fill: CachedAudioMeta?,
        nativeFile: Boolean,
        alacExtension: String,
        atmosExtension: String,
    ): String {
        val codec = (fill?.codec ?: meta?.codec ?: meta?.format ?: "").lowercase()
        val mime = (fill?.mime ?: meta?.contentType ?: "").lowercase()
        if (codec == "alac") return if (nativeFile && alacExtension == "alac") "alac" else "m4a"
        if (codec == "eac3" || codec == "ec-3" || codec == "ec3") {
            return if (nativeFile && atmosExtension == "eac3") "eac3" else "m4a"
        }
        if (codec == "aac") return "m4a"
        if (service == Service.APPLE && meta?.atmos == true) {
            return if (nativeFile && atmosExtension == "eac3") "eac3" else "m4a"
        }
        return when {
            codec == "flac" || mime.contains("flac") -> "flac"
            codec == "mp3" || mime.contains("mpeg") -> "mp3"
            codec == "ac4" -> "ac4"
            codec == "ac3" -> "ac3"
            codec == "opus" || mime.contains("opus") -> "opus"
            codec == "vorbis" || codec == "ogg" || mime.contains("ogg") -> "ogg"
            codec == "wav" -> "wav"
            codec == "m4a" || codec == "mp4" || mime.contains("mp4") || mime.contains("aac") -> "m4a"
            !meta?.fileExtension.isNullOrBlank() -> meta!!.fileExtension!!
            else -> "m4a"
        }
    }
}
