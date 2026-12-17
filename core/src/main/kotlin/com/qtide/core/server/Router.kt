package com.qtide.core.server

import com.qtide.core.model.MediaKind
import com.qtide.core.model.Quality
import com.qtide.core.model.ResolvedStream
import com.qtide.core.model.Service
import com.qtide.core.model.ServiceBackend
import com.qtide.core.model.ServiceException
import com.qtide.core.model.StreamMeta
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.protocol.CombinedJson
import com.qtide.core.protocol.ManifestBuilder
import com.qtide.core.util.QtideVersion
import java.io.IOException

/**
 * Maps `/<pathKey>/...` routes to manifest/search/stream/audio handlers.
 * The `/bc/` prefix selects the BitChord manifest flags (and, from Phase 8, auth);
 * Mochy routes never require auth and `/audio` is always token-only.
 */
class Router(
    private val pathKey: String,
    /** Port advertised in absolute media URLs (8765 in production, bound port in tests). */
    private val port: Int,
    private val backends: (Service) -> ServiceBackend?,
    private val tokens: TokenManager,
    private val cache: AudioCache,
    private val jobs: DownloadJobs,
    private val httpClient: HttpClient = OkHttpHttpClient(),
    private val jobAwaitMs: Long = DEFAULT_JOB_AWAIT_MS,
    private val bitchordAuthEnabled: Boolean = false,
    private val version: String = QtideVersion.MANIFEST,
    /** Phase 8 hook: return null to allow, or a ready 401/503 response to reject a `/bc` search/stream call. */
    private val bitChordAuthVerifier: ((HttpRequest) -> HttpResponse?)? = null,
) {
    private val prefix = "/$pathKey/"

    fun handle(req: HttpRequest): HttpResponse {
        if (req.method != "GET" && req.method != "HEAD") {
            return HttpResponse.error(405, "method_not_allowed", mapOf("Allow" to "GET, HEAD"))
        }
        val path = req.path
        if (!path.startsWith(prefix)) return HttpResponse.error(404, "not_found")
        val rest = path.substring(prefix.length)

        if (rest == "health") {
            return json(200, CombinedJson.healthResponse(version))
        }
        if (rest.startsWith("icon/")) {
            return HttpResponse.error(404, "not_found")
        }
        if (rest.startsWith("audio/")) {
            return handleAudio(req, rest.removePrefix("audio/"))
        }

        val bitChord = rest.startsWith("bc/")
        val serviceAndRoute = if (bitChord) rest.removePrefix("bc/") else rest
        val slash = serviceAndRoute.indexOf('/')
        if (slash <= 0) return HttpResponse.error(404, "not_found")
        val slug = serviceAndRoute.substring(0, slash)
        val route = serviceAndRoute.substring(slash + 1)
        val service = Service.fromSlug(slug) ?: return HttpResponse.error(404, "not_found")

        return when {
            route == "manifest.json" -> {
                val authed = bitChord && bitchordAuthEnabled && bitChordAuthVerified()
                json(
                    200,
                    ManifestBuilder.manifest(service, bitChordPath = bitChord, bitchordAuth = authed),
                    mapOf("Cache-Control" to "no-store"),
                )
            }
            route == "search" -> {
                if (bitChord) authGate(req)?.let { return it }
                handleSearch(req, service)
            }
            route.startsWith("stream/") -> {
                if (bitChord) authGate(req)?.let { return it }
                handleStream(req, service, route.removePrefix("stream/"))
            }
            else -> HttpResponse.error(404, "not_found")
        }
    }

    /** Placeholder for the Phase 8 flag; the verifier hook is wired in then. */
    private fun bitChordAuthVerified(): Boolean = bitChordAuthVerifier != null && bitchordAuthEnabled

    private fun authGate(req: HttpRequest): HttpResponse? {
        if (!bitchordAuthEnabled) return null
        val verifier = bitChordAuthVerifier ?: return null
        return verifier(req)
    }

    // ---- search -------------------------------------------------------------

    private fun handleSearch(req: HttpRequest, service: Service): HttpResponse {
        val q = req.queryParam("q")?.trim().orEmpty()
        if (q.isEmpty()) return json(200, CombinedJson.searchResponse(emptyList()), NO_STORE)
        if (q.length > MAX_QUERY_LENGTH) return HttpResponse.error(400, "bad_request")
        val quality = Quality.parse(service, req.queryParam("quality"))
        val backend = backends(service) ?: return json(200, CombinedJson.searchResponse(emptyList()), NO_STORE)
        val tracks = try {
            backend.search(q, quality)
        } catch (e: ServiceException) {
            if (e.code == "signed_out") return json(200, CombinedJson.searchResponse(emptyList()), NO_STORE)
            return serviceError(e)
        } catch (e: IOException) {
            return HttpResponse.error(502, "upstream_error")
        } catch (e: Exception) {
            return HttpResponse.error(502, "upstream_error")
        }
        return json(200, CombinedJson.searchResponse(tracks), NO_STORE)
    }

    // ---- stream -------------------------------------------------------------

    private fun handleStream(req: HttpRequest, service: Service, idSegment: String): HttpResponse {
        val trackId = idSegment
        if (trackId.isEmpty() || trackId.length > MAX_TRACK_ID || trackId.contains('/')) {
            return HttpResponse.error(400, "bad_request")
        }
        val quality = Quality.parse(service, req.queryParam("quality"))
        val backend = backends(service) ?: return HttpResponse.error(404, "not_found")
        val resolved = try {
            backend.resolveStream(trackId, quality)
        } catch (e: ServiceException) {
            return serviceError(e)
        } catch (e: IOException) {
            return HttpResponse.error(502, "upstream_error")
        } catch (e: Exception) {
            return HttpResponse.error(502, "upstream_error")
        } ?: return HttpResponse.error(404, "not_found")

        val grant: MediaGrant
        val meta: StreamMeta
        var url: String
        when (resolved) {
            is ResolvedStream.Cached -> {
                meta = resolved.meta
                grant = tokens.issue(
                    service = service,
                    trackId = trackId,
                    quality = quality,
                    kind = MediaKind.CACHE_FILE,
                    cacheKey = resolved.cacheKey,
                    contentType = resolved.meta.contentType,
                    meta = resolved.meta,
                )
                url = "http://127.0.0.1:$port$prefix" + "audio/${grant.token}"
            }
            is ResolvedStream.Proxy -> {
                meta = resolved.meta
                grant = tokens.issue(
                    service = service,
                    trackId = trackId,
                    quality = quality,
                    kind = MediaKind.PROXY,
                    upstreamUrl = resolved.upstreamUrl,
                    upstreamHeaders = resolved.headers,
                    contentType = resolved.meta.contentType,
                    meta = resolved.meta,
                )
                url = "http://127.0.0.1:$port$prefix" + "audio/${grant.token}"
            }
            is ResolvedStream.Dash -> {
                meta = resolved.meta
                grant = tokens.issue(
                    service = service,
                    trackId = trackId,
                    quality = quality,
                    kind = MediaKind.DASH_MANIFEST,
                    dashXml = resolved.xml,
                    contentType = "application/dash+xml",
                    meta = resolved.meta,
                )
                url = "http://127.0.0.1:$port$prefix" + "audio/${grant.token}.mpd"
            }
        }
        return json(200, CombinedJson.streamResponse(url, meta), NO_STORE)
    }

    // ---- audio --------------------------------------------------------------

    private fun handleAudio(req: HttpRequest, tokenPart: String): HttpResponse {
        val isMpd = tokenPart.endsWith(".mpd")
        val token = if (isMpd) tokenPart.removeSuffix(".mpd") else tokenPart
        if (!TokenManager.isValidTokenFormat(token)) return HttpResponse.error(404, "unknown_token")
        val grant = when (val looked = tokens.lookup(token)) {
            is TokenLookup.Found -> looked.grant
            TokenLookup.Expired -> return HttpResponse.error(410, "token_expired")
            TokenLookup.NotFound -> return HttpResponse.error(404, "unknown_token")
        }
        if (isMpd) return handleDash(grant)
        return when (grant.kind) {
            MediaKind.CACHE_FILE -> handleCachedAudio(req, grant)
            MediaKind.PROXY -> handleProxyAudio(req, grant)
            MediaKind.DASH_MANIFEST -> HttpResponse.error(404, "not_found")
        }
    }

    private fun handleDash(grant: MediaGrant): HttpResponse {
        if (grant.kind != MediaKind.DASH_MANIFEST) return HttpResponse.error(404, "not_found")
        val xml = grant.dashXml ?: return HttpResponse.error(404, "not_found")
        val headers = LinkedHashMap<String, String>()
        headers["Content-Type"] = "application/dash+xml"
        headers["Cache-Control"] = "no-store"
        headers["Content-Length"] = xml.size.toString()
        return HttpResponse(200, headers, HttpResponse.Body.Bytes(xml))
    }

    private fun handleCachedAudio(req: HttpRequest, grant: MediaGrant): HttpResponse {
        val key = grant.cacheKey ?: return HttpResponse.error(404, "not_found")
        var meta = cache.get(key)
        if (meta == null) {
            val backend = backends(grant.service) ?: return HttpResponse.error(404, "signed_out")
            val metaSpec = grant.meta
            val outcome = jobs.ensure(key) {
                val bytes = backend.cachedBytes(grant.trackId, grant.quality)
                    ?: throw IOException("no cached bytes for ${grant.service.slug}")
                cache.store(
                    key = key,
                    service = grant.service,
                    trackId = grant.trackId,
                    quality = grant.quality,
                    bytes = bytes,
                    mime = metaSpec?.contentType ?: AudioCache.mimeFor(metaSpec?.format ?: metaSpec?.codec),
                    codec = metaSpec?.codec ?: metaSpec?.format,
                    sampleRate = metaSpec?.sampleRate,
                    bitDepth = metaSpec?.bitDepth,
                    bitrate = metaSpec?.bitrate,
                    label = metaSpec?.quality,
                )
            }
            when (outcome) {
                is DownloadJobs.EnsureOutcome.Started, is DownloadJobs.EnsureOutcome.Joined -> {
                    val job = outcome.job!!
                    val finished = job.await(jobAwaitMs)
                    if (!finished) return HttpResponse.error(504, "upstream_timeout")
                    val err = job.error
                    if (job.state == DownloadJobs.State.FAILED || err != null) {
                        return if (err is java.util.concurrent.RejectedExecutionException) {
                            HttpResponse.error(503, "busy", mapOf("Retry-After" to "1"))
                        } else {
                            HttpResponse.error(502, "audio_unavailable")
                        }
                    }
                }
                DownloadJobs.EnsureOutcome.Busy ->
                    return HttpResponse.error(503, "busy", mapOf("Retry-After" to "1"))
            }
            meta = cache.get(key) ?: return HttpResponse.error(502, "audio_unavailable")
        }
        val file = cache.file(meta)
        if (!file.isFile) {
            // Cache entry vanished (LRU or external delete): let the next request restart the job.
            return HttpResponse.error(502, "audio_unavailable")
        }
        val contentType = meta.mime.ifBlank { grant.contentType ?: "application/octet-stream" }
        return RangeResponder.respond(req, file, meta.sizeBytes, contentType)
    }

    /**
     * Phase 1 minimal progressive passthrough: forwards Range and streams the body.
     * Hardened in Phase 3 (200 slicing, 416 mapping, re-resolve on 403/410, cancellation).
     */
    private fun handleProxyAudio(req: HttpRequest, grant: MediaGrant): HttpResponse {
        val url = grant.upstreamUrl ?: return HttpResponse.error(404, "not_found")
        val headers = LinkedHashMap<String, String>()
        headers.putAll(grant.upstreamHeaders)
        req.header("Range")?.let { headers["Range"] = it }
        val call = try {
            httpClient.openStream(url, "GET", headers)
        } catch (e: IOException) {
            return HttpResponse.error(502, "upstream_error")
        }
        val status = call.status
        if (status == 200 || status == 206) {
            val h = LinkedHashMap<String, String>()
            h["Content-Type"] = call.header("content-type") ?: grant.contentType ?: "application/octet-stream"
            h["Accept-Ranges"] = "bytes"
            call.header("content-range")?.let { h["Content-Range"] = it }
            val len = call.header("content-length")?.toLongOrNull()
            len?.let { h["Content-Length"] = it.toString() }
            return HttpResponse(status, h, HttpResponse.Body.Stream(len) { out ->
                try {
                    call.body.copyTo(out, 64 * 1024)
                    out.flush()
                } catch (e: IOException) {
                    call.cancel()
                    throw e
                } finally {
                    call.close()
                }
            })
        }
        call.close()
        if (status == 416) {
            val h = LinkedHashMap<String, String>()
            call.header("content-range")?.let { h["Content-Range"] = it }
            h["Accept-Ranges"] = "bytes"
            return HttpResponse.error(416, "range_not_satisfiable", h)
        }
        return HttpResponse.error(502, "upstream_error")
    }

    private fun serviceError(e: ServiceException): HttpResponse {
        val headers = LinkedHashMap<String, String>()
        e.retryAfterSeconds?.let { headers["Retry-After"] = it.toString() }
        return HttpResponse.error(e.httpStatus, e.code, headers)
    }

    private fun json(status: Int, element: kotlinx.serialization.json.JsonElement, headers: Map<String, String> = emptyMap()): HttpResponse =
        HttpResponse.json(status, element, headers)

    companion object {
        const val DEFAULT_JOB_AWAIT_MS: Long = 60_000
        private const val MAX_QUERY_LENGTH = 256
        private const val MAX_TRACK_ID = 64
        private val NO_STORE = mapOf("Cache-Control" to "no-store")
    }
}
