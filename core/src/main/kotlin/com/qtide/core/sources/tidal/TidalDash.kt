package com.qtide.core.sources.tidal

import java.net.URI

/**
 * Tidal Hi-Res DASH manifests carry their audio as fMP4/FLAC segments. The XML mostly
 * points at absolute CDN URLs, but relative `<BaseURL>`, `media=` and `initialization=`
 * values are resolved against the manifest's own URL before it is served from
 * `/audio/<token>.mpd` (a `data:` URL is never produced).
 */
object TidalDash {
    const val DEFAULT_RATE: Int = 96000
    const val MAX_MANIFEST_BYTES: Int = 4 * 1024 * 1024

    private val ATTRIBUTE_RATE = Regex("audioSamplingRate=\"(\\d+)\"")
    private val ATTRIBUTE_DEPTH = Regex("bitDepth=\"(\\d+)\"")
    private val ATTRIBUTE_INIT = Regex("(?<![A-Za-z])initialization=\"([^\"]+)\"")
    private val ATTRIBUTE_MEDIA = Regex("(?<![A-Za-z])media=\"([^\"]+)\"")
    private val BASE_URL = Regex("<BaseURL>([^<]+)</BaseURL>")
    private val SEGMENT_TIMELINE = Regex("<S d=\"\\d+\"(?: r=\"(\\d+)\")?")

    /** First `audioSamplingRate="NNNNN"` (Hz) in the manifest, or null when absent/invalid. */
    fun sampleRate(xml: String): Int? =
        ATTRIBUTE_RATE.find(xml)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 8000..384000 }

    /**
     * `bitDepth` when the manifest names one; otherwise Hi-Res rates (above 48 kHz) are
     * 24-bit and CD rates 16-bit. Null when the sample rate is unknown too.
     */
    fun bitDepth(xml: String, sampleRate: Int?): Int? {
        ATTRIBUTE_DEPTH.find(xml)?.groupValues?.get(1)?.toIntOrNull()
            ?.takeIf { it in 8..32 }?.let { return it }
        val rate = sampleRate ?: return null
        return if (rate > 48000) 24 else 16
    }

    private fun isAbsolute(value: String): Boolean =
        value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true) ||
            value.startsWith("data:", ignoreCase = true)

    internal fun resolve(value: String, base: String?): String {
        val trimmed = value.trim()
        if (isAbsolute(trimmed)) return trimmed
        if (trimmed.startsWith("//")) return "https:$trimmed"
        val root = base?.trim()?.takeIf { it.isNotEmpty() } ?: return trimmed
        return try {
            URI(root).resolve(trimmed).toString()
        } catch (e: Exception) {
            trimmed
        }
    }

    /**
     * Returns the manifest with relative `<BaseURL>`, `media=` and `initialization=`
     * values made absolute against [baseUrl]. Absolute URLs and everything else are left
     * byte-for-byte untouched.
     */
    fun prepare(xml: String, baseUrl: String?): String {
        var effectiveBase = baseUrl
        val withBase = BASE_URL.replace(xml) { match ->
            val raw = match.groupValues[1]
            val resolved = resolve(raw, baseUrl)
            if (isAbsolute(resolved)) effectiveBase = resolved
            if (resolved == raw) match.value else "<BaseURL>$resolved</BaseURL>"
        }
        val withInit = ATTRIBUTE_INIT.replace(withBase) { match ->
            val raw = match.groupValues[1]
            val resolved = resolve(raw, effectiveBase)
            if (resolved == raw) match.value else "initialization=\"$resolved\""
        }
        return ATTRIBUTE_MEDIA.replace(withInit) { match ->
            val raw = match.groupValues[1]
            val resolved = resolve(raw, effectiveBase)
            if (resolved == raw) match.value else "media=\"$resolved\""
        }
    }

    /** Segment URL count is informational only (diagnostics): `media` templates + `<S>` rows. */
    fun segmentHints(xml: String): Int =
        ATTRIBUTE_MEDIA.findAll(xml).count() + SEGMENT_TIMELINE.findAll(xml).count()
}
