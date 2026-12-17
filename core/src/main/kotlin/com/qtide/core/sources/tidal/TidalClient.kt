package com.qtide.core.sources.tidal

import com.qtide.core.model.AccountInfo
import com.qtide.core.model.Quality
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.SecretSource
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.model.ServiceException
import com.qtide.core.model.StreamMeta
import com.qtide.core.model.TrackCandidate
import com.qtide.core.net.HttpClient
import com.qtide.core.net.HttpResult
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.util.UrlCodec
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException

/**
 * Tidal backend: refresh-token session (CD + Hi-Res client pairs), catalog search, a
 * quality ceiling that falls back (`Hi-Res → CD`, `High → Low`) and the stream answer:
 * Hi-Res DASH manifests are served from `/audio/<token>.mpd` (XML absolutized, never a
 * `data:` URL); progressive FLAC/AAC files are proxied from Tidal's CDN.
 *
 * The client ids/secrets are the public app pairs from the legacy module (plan 06 §4).
 * The user's tokens come live from [SecretSource] and never appear in logs or errors.
 */
class TidalClient(
    private val secrets: SecretSource,
    private val http: HttpClient = OkHttpHttpClient(),
) : ServiceBackend {

    override val service: Service = Service.TIDAL

    /** Non-secret diagnostics (never contains a token). */
    @Volatile
    var lastReason: String = ""
        private set

    @Volatile
    var lastRefusal: String = ""
        private set

    private val lock = Any()
    private var session: TidalSession? = null
    private var sessionToken: String? = null

    override fun verify(secret: SecretSource): AccountInfo? = TidalAuth.verify(secret, http)

    // ---- session -------------------------------------------------------------

    private fun reset() {
        synchronized(lock) {
            session = null
            sessionToken = null
        }
    }

    private fun sessionOrThrow(force: Boolean = false): TidalSession {
        val token = secrets.get(SecretSource.TIDAL_REFRESH_TOKEN)?.trim().orEmpty()
        if (token.isEmpty()) {
            reset()
            throw ServiceException("signed_out", 404)
        }
        if (!force) {
            synchronized(lock) {
                val current = session
                if (current != null && sessionToken == token) return current
            }
        }
        val opened = try {
            TidalAuth.open(http, token)
        } catch (e: IOException) {
            throw ServiceException("upstream_error", 502, cause = e)
        }
        if (opened == null) {
            reset()
            throw ServiceException("signed_out", 404)
        }
        synchronized(lock) {
            session = opened
            sessionToken = token
        }
        return opened
    }

    private fun get(url: String, token: String): HttpResult = try {
        http.get(url, mapOf("Authorization" to "Bearer $token", "Accept" to "application/json"))
    } catch (e: IOException) {
        throw ServiceException("upstream_error", 502, cause = e)
    }

    // ---- search --------------------------------------------------------------

    override fun search(query: String, quality: Quality): List<TrackCandidate> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        var active = sessionOrThrow()
        val url = "https://api.tidal.com/v1/search/tracks?query=${UrlCodec.percentEncode(q)}" +
            "&limit=$SEARCH_LIMIT&countryCode=${UrlCodec.percentEncode(active.country)}"
        var response = get(url, active.accessToken)
        if (response.status == 401) {
            active = sessionOrThrow(force = true)
            response = get(url, active.accessToken)
        }
        if (response.status == 401) throw ServiceException("signed_out", 404)
        if (response.status !in 200..299) return emptyList()
        val body = parseJsonObject(response.bodyText()) ?: return emptyList()
        val items = body.array("items") ?: return emptyList()
        return items.mapNotNull { element ->
            val o = element as? JsonObject ?: return@mapNotNull null
            val id = o.text("id")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val artists = o.array("artists")
                ?.mapNotNull { artist -> (artist as? JsonObject).text("name")?.takeIf { it.isNotBlank() } }
                ?.joinToString(", ")
                .orEmpty()
            val artist = artists.ifBlank { o.obj("artist").text("name").orEmpty() }
            val album = o.obj("album")
            TrackCandidate(
                id = id,
                title = o.text("title").orEmpty(),
                artist = artist.takeIf { it.isNotBlank() },
                album = album.text("title")?.takeIf { it.isNotBlank() },
                durationSec = o.long("duration")?.toDouble(),
                isrc = o.text("isrc")?.takeIf { it.isNotBlank() },
                artworkUrl = normalizeArtwork(album.text("cover")),
                format = null,
                audioQuality = o.text("audioQuality")?.takeIf { it.isNotBlank() },
            )
        }
    }

    private fun normalizeArtwork(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> null
        }
    }

    // ---- stream --------------------------------------------------------------

    private data class Attempt(val found: TidalFound?, val status: Int, val refusal: String = "")

    override fun resolveStream(trackId: String, quality: Quality): ResolvedStream? {
        var active = sessionOrThrow()
        lastReason = ""
        lastRefusal = ""
        val steps = plan(active, trackId, quality)
        val found = ArrayList<TidalFound>()
        var lastStatus = 0
        var lastRefusalText = ""
        var refreshed = false
        for (step in steps) {
            var attempt = one(active, trackId, step)
            if (attempt.status == 401 && !refreshed) {
                refreshed = true
                active = sessionOrThrow(force = true)
                attempt = one(active, trackId, step)
            }
            if (attempt.status != 0) lastStatus = attempt.status
            if (attempt.refusal.isNotBlank()) lastRefusalText = attempt.refusal
            if (attempt.found != null) {
                found += attempt.found
                // Rungs are best-first: the first real FLAC is the one to play.
                if (attempt.found.codec == "flac") break
            }
            if (attempt.status == 401) break
        }
        // What was asked for is FLAC: take the first real FLAC and fall back to AAC only
        // when Tidal had none, with the label saying AAC.
        val picked = found.firstOrNull { it.codec == "flac" } ?: found.lastOrNull()
        if (picked == null) {
            lastRefusal = lastRefusalText
            if (lastStatus == 401) {
                reset()
                throw ServiceException("signed_out", 404)
            }
            if (lastStatus == 404) return null
            lastReason = when {
                lastRefusal.isNotBlank() -> "Tidal stream refused: $lastRefusal"
                else -> "Tidal refused every quality step"
            }
            throw ServiceException("stream_unavailable", 404)
        }
        return if (picked.xml != null) {
            ResolvedStream.Dash(
                xml = picked.xml,
                meta = StreamMeta(
                    format = "dash",
                    codec = "flac",
                    container = "dash",
                    manifest = "dash",
                    quality = picked.label,
                    sampleRate = picked.sampleRate,
                    bitDepth = picked.bitDepth,
                    contentType = "application/dash+xml",
                ),
                baseUrl = picked.baseUrl,
            )
        } else {
            ResolvedStream.Proxy(
                upstreamUrl = picked.url ?: return null,
                headers = emptyMap(),
                meta = StreamMeta(
                    format = picked.format,
                    codec = picked.codec,
                    container = picked.container,
                    manifest = picked.manifest,
                    quality = picked.label,
                    sampleRate = picked.sampleRate,
                    bitDepth = picked.bitDepth,
                    bitrate = picked.bitrate,
                    contentType = picked.contentType,
                ),
            )
        }
    }

    /**
     * Asks Tidal which audio modes the track actually has (`audioModes`) and narrows the
     * chip's ceiling to what the song can deliver. No answer/modes → the plain ladder.
     */
    private fun plan(active: TidalSession, trackId: String, quality: Quality): List<String> {
        val url = "https://api.tidal.com/v1/tracks/$trackId?countryCode=${UrlCodec.percentEncode(active.country)}"
        val response = try {
            get(url, active.accessToken)
        } catch (e: ServiceException) {
            return baseSteps(quality)
        }
        if (response.status !in 200..299) return baseSteps(quality)
        val body = parseJsonObject(response.bodyText()) ?: return baseSteps(quality)
        val song = body.array("data")?.firstOrNull() as? JsonObject ?: return baseSteps(quality)
        val listed = song.array("audioModes")
        val modes: Set<String>? = when {
            listed != null -> listed.mapNotNull { element ->
                val p = element as? JsonPrimitive ?: return@mapNotNull null
                p.content
            }.toSet()
            song.text("audioQuality") != null -> setOf(song.text("audioQuality")!!)
            else -> null
        }
        return planFor(quality, modes)
    }

    private fun one(active: TidalSession, trackId: String, step: String): Attempt {
        val url = "https://api.tidal.com/v1/tracks/$trackId/playbackinfopostpaywall" +
            "?audioquality=$step&playbackmode=STREAM&assetpresentation=FULL" +
            "&countryCode=${UrlCodec.percentEncode(active.country)}"
        val response = get(url, active.tokenFor(step))
        if (response.status !in 200..299) {
            return Attempt(null, response.status, "HTTP ${response.status}")
        }
        val body = parseJsonObject(response.bodyText())
            ?: return Attempt(null, response.status, "bad json")
        val encoded = body.text("manifest")?.takeIf { it.isNotBlank() }
            ?: return Attempt(null, response.status, "missing manifest")
        val manifest = try {
            String(TidalAuth.decodeBase64(encoded), Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            return Attempt(null, response.status, "bad manifest")
        }
        val mime = body.text("manifestMimeType").orEmpty()
        if (mime.contains("dash", ignoreCase = true) || manifest.trimStart().startsWith("<")) {
            val rate = TidalDash.sampleRate(manifest) ?: TidalDash.DEFAULT_RATE
            val depth = TidalDash.bitDepth(manifest, rate)
            val xml = TidalDash.prepare(manifest, url).toByteArray(Charsets.UTF_8)
            val found = TidalFound(
                url = null,
                xml = xml,
                format = "dash",
                codec = "flac",
                container = "dash",
                manifest = "dash",
                label = "${rate / 1000} kHz · FLAC",
                sampleRate = rate,
                bitDepth = depth,
                bitrate = null,
                contentType = "application/dash+xml",
                baseUrl = url,
            )
            return Attempt(found, response.status)
        }
        val parsed = parseJsonObject(manifest)
            ?: return Attempt(null, response.status, "bad manifest")
        val first = parsed.array("urls")?.firstOrNull()
        val streamUrl = when (first) {
            is JsonObject -> first.text("u")
            is JsonPrimitive -> first.content
            else -> null
        }?.trim()?.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
            ?: return Attempt(null, response.status, "missing url")
        val codecs = parsed.text("codecs").orEmpty()
        val found = if (codecs.contains("flac", ignoreCase = true)) {
            TidalFound(
                url = streamUrl,
                xml = null,
                format = "flac",
                codec = "flac",
                container = "flac",
                manifest = "none",
                label = "CD · FLAC",
                sampleRate = 44100,
                bitDepth = 16,
                bitrate = null,
                contentType = "audio/flac",
            )
        } else {
            when (body.text("audioQuality")) {
                "HIGH" -> TidalFound(streamUrl, null, "aac", "aac", "mp4", "none", "AAC 320", 44100, null, 320000, "audio/mp4")
                "LOW" -> TidalFound(streamUrl, null, "aac", "aac", "mp4", "none", "AAC 96", 44100, null, 96000, "audio/mp4")
                else -> TidalFound(streamUrl, null, "aac", "aac", "mp4", "none", "AAC", 44100, null, null, "audio/mp4")
            }
        }
        return Attempt(found, response.status)
    }

    companion object {
        const val SEARCH_LIMIT: Int = 20
        private val RUNGS: Map<Quality, List<String>> = mapOf(
            Quality.HIRES to listOf("HI_RES_LOSSLESS", "LOSSLESS"),
            Quality.LOSSLESS to listOf("LOSSLESS"),
            Quality.HIGH to listOf("HIGH", "LOW"),
            Quality.LOW to listOf("LOW"),
        )

        internal fun baseSteps(quality: Quality): List<String> =
            RUNGS[quality] ?: RUNGS.getValue(Quality.HIRES)

        /**
         * Filters the chip's ladder by the track's own `audioModes`: `STEREO`/`DOLBY_ATMOS`
         * can serve lossy, `LOSSLESS`/`HIRES_LOSSLESS` mean FLAC exists. An empty or unknown
         * set keeps the plain ladder so Tidal itself gets to answer.
         */
        internal fun planFor(quality: Quality, modes: Set<String>?): List<String> {
            val base = baseSteps(quality)
            if (modes.isNullOrEmpty()) return base
            val lossless = "LOSSLESS" in modes || "HIRES_LOSSLESS" in modes
            val hires = "HIRES_LOSSLESS" in modes
            val stereo = "STEREO" in modes || "DOLBY_ATMOS" in modes || lossless
            val steps = if (quality == Quality.HIRES) {
                when {
                    hires -> listOf("HI_RES_LOSSLESS", "LOSSLESS")
                    lossless -> listOf("LOSSLESS")
                    else -> listOf("HIGH", "LOW")
                }
            } else {
                base
            }
            return steps.filter { step ->
                when (step) {
                    "HI_RES_LOSSLESS" -> hires
                    "LOSSLESS" -> lossless
                    "HIGH", "LOW" -> stereo
                    else -> true
                }
            }
        }
    }
}
