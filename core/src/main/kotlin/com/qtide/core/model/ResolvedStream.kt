package com.qtide.core.model

/** What a backend returns for a stream request, before a media token is issued. */
sealed class ResolvedStream {
    /** File served from [com.qtide.core.server.AudioCache]; download job fills the cache if missing. */
    data class Cached(val cacheKey: String, val meta: StreamMeta) : ResolvedStream()

    /** Progressive passthrough of an upstream URL (Qobuz/Tidal). */
    data class Proxy(
        val upstreamUrl: String,
        val headers: Map<String, String> = emptyMap(),
        val meta: StreamMeta,
    ) : ResolvedStream()

    /** DASH manifest served from memory at `<token>.mpd` (Tidal Hi-Res). */
    class Dash(val xml: ByteArray, val meta: StreamMeta) : ResolvedStream()
}

/** Minimal backend contract used by the router. Extended in later phases. */
interface ServiceBackend {
    val service: Service

    /** Returns 0..20 candidates; throws [ServiceException] on upstream failures. */
    fun search(query: String, quality: Quality): List<TrackCandidate>

    /** Returns null when the track id is unknown. Throws [ServiceException] on signed-out/upstream errors. */
    fun resolveStream(trackId: String, quality: Quality): ResolvedStream?

    /** Bytes for [ResolvedStream.Cached] when the cache entry is missing (dummy/test backends). */
    fun cachedBytes(trackId: String, quality: Quality): ByteArray? = null
}

/** Error raised by backends that maps to a JSON error response. */
class ServiceException(
    val code: String,
    val httpStatus: Int,
    val retryAfterSeconds: Int? = null,
    cause: Throwable? = null,
) : Exception(code, cause)
