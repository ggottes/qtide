package com.qtide.core.sources.deezer

import com.qtide.core.audio.Blowfish
import com.qtide.core.model.ServiceException
import com.qtide.core.net.HttpClient
import com.qtide.core.util.Hash
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Downloads one Deezer file in 8 MiB Range chunks, decrypts the BF_CBC_STRIPE slices and
 * describes what actually arrived. The 30-second preview is never accepted: a preview URL
 * (or a full-file request that only yields a preview) fails the job with `preview`.
 */
internal object DeezerDownloader {
    const val CHUNK_BYTES: Int = 8 * 1024 * 1024
    const val MAX_FILE_BYTES: Long = 512L * 1024 * 1024
    private const val STRIPE_KEY_TEXT = "g4el58wc0zvf9na1"

    /** Deezer's preview URLs live on `cdns-preview-*`; they are never a full stream. */
    fun isPreviewUrl(url: String): Boolean = url.contains("preview", ignoreCase = true)

    /** `bytes 0-8388607/25275843` → 25275843, null when the answer did not come in ranges. */
    fun totalBytes(contentRange: String?): Long? {
        val text = contentRange?.trim().orEmpty()
        if (!text.startsWith("bytes ", ignoreCase = true)) return null
        return text.substringAfter('/', "").trim().toLongOrNull()?.takeIf { it > 0 }
    }

    /** MD5(trackId) hex half-xored with Deezer's stripe secret (16 ASCII bytes). */
    fun blowfishKey(trackId: String): ByteArray {
        val hex = Hash.md5Hex(trackId)
        return ByteArray(16) { i ->
            (hex[i].code xor hex[i + 16].code xor STRIPE_KEY_TEXT[i].code).toByte()
        }
    }

    /** 20-bit sample rate from a FLAC STREAMINFO header, falling back to 44100. */
    fun flacRate(bytes: ByteArray): Int {
        if (bytes.size < 26 || bytes[0] != 'f'.code.toByte() || bytes[1] != 'L'.code.toByte() ||
            bytes[2] != 'a'.code.toByte() || bytes[3] != 'C'.code.toByte()
        ) return 44100
        val a = bytes[18].toInt() and 0xff
        val b = bytes[19].toInt() and 0xff
        val c = bytes[20].toInt() and 0xff
        val rate = (a shl 12) or (b shl 4) or (c shr 4)
        return rate.takeIf { it in 8000..384000 } ?: 44100
    }

    fun needsDecrypt(url: String): Boolean = url.contains("/media/") || url.contains("/mobile/")

    fun bytesLabel(format: String): String = when (format) {
        "FLAC" -> "FLAC"
        "MP3_128" -> "MP3 128"
        "MP3_MISC" -> "upload"
        else -> "MP3 320"
    }

    /**
     * Fetches the whole file: `Range: bytes=0-(chunkBytes-1)`, total from `Content-Range`,
     * then one Range request per remaining chunk. A server that ignores Range and returns
     * `200` with the complete body is accepted as-is. Returns null on a malformed/short
     * chunk or non-2xx status; IO failures propagate so the job can retry once.
     */
    fun download(http: HttpClient, url: String, chunkBytes: Int = CHUNK_BYTES): ByteArray? {
        require(chunkBytes > 0)
        val headers = mapOf("User-Agent" to DeezerAuth.USER_AGENT)
        val first = fetch(http, url, headers + ("Range" to "bytes=0-${chunkBytes - 1}")) ?: return null
        if (first.status != 200 && first.status != 206) return null
        if (first.body.isEmpty()) return null

        val described = totalBytes(first.headers["content-range"])
        if (first.status == 200 && described == null) return first.body
        val total = described ?: return first.body
        if (first.body.size.toLong() >= total) {
            return if (first.body.size.toLong() == total) first.body else first.body.copyOf(total.toInt())
        }
        if (total > MAX_FILE_BYTES) throw IOException("deezer file too large")
        if (total > Int.MAX_VALUE - 8) return null
        val out = ByteArray(total.toInt())
        first.body.copyInto(out, 0, 0, first.body.size)
        var offset = first.body.size
        while (offset < total) {
            val end = minOf(total - 1, offset + chunkBytes - 1L)
            val part = fetch(http, url, headers + ("Range" to "bytes=$offset-$end")) ?: return null
            if (part.status != 206 || part.body.isEmpty()) return null
            val expected = (end - offset + 1).toInt()
            if (part.body.size < expected) return null
            part.body.copyInto(out, offset, 0, expected)
            offset += expected
        }
        return out
    }

    /**
     * Decrypts (when the URL is a striped `/media/` or `/mobile/` path) and reports the
     * actual format metadata. Preview URLs are rejected before any byte is trusted.
     */
    fun decode(trackId: String, format: String, url: String, raw: ByteArray): DeezerAudio {
        if (isPreviewUrl(url)) throw ServiceException("preview", 502)
        val bytes = if (needsDecrypt(url)) Blowfish.decryptStripe(raw, blowfishKey(trackId)) else raw
        if (bytes.isEmpty()) throw ServiceException("upstream_error", 502)
        return when (format) {
            "FLAC" -> DeezerAudio(bytes, "audio/flac", "flac", flacRate(bytes), null, "CD · FLAC")
            "MP3_128" -> DeezerAudio(bytes, "audio/mpeg", "mp3", 44100, 128000, "MP3 128")
            "MP3_MISC" -> DeezerAudio(bytes, "audio/mpeg", "mp3", 44100, null, "Upload · MP3")
            else -> DeezerAudio(bytes, "audio/mpeg", "mp3", 44100, 320000, "MP3 320")
        }
    }

    internal data class Raw(val status: Int, val headers: Map<String, String>, val body: ByteArray)

    private fun fetch(http: HttpClient, url: String, headers: Map<String, String>): Raw? {
        val call = http.openStream(url, "GET", headers)
        call.use {
            val status = call.status
            if (status != 200 && status != 206) return null
            val declared = call.header("content-length")?.toLongOrNull()
            if (declared != null && declared > MAX_FILE_BYTES) throw IOException("deezer file too large")
            val body = readLimited(call.body)
            return Raw(status, call.headers.mapKeys { it.key.lowercase() }, body)
        }
    }

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        input.use { stream ->
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                total += n
                if (total > MAX_FILE_BYTES) throw IOException("deezer file too large")
                out.write(buffer, 0, n)
            }
        }
        return out.toByteArray()
    }
}
