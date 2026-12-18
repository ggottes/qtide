package com.qtide.app.util

import com.qtide.core.model.Service
import com.qtide.core.util.UrlCodec

data class ServiceLinks(
    val mochy: String,
    val bitchord: String,
    val lastwave: String,
    val shareCode: String,
)

/**
 * Builds the copy-paste links shown in the app. Links are loopback-only and carry the
 * stable `pathKey`; the BitChord share code is the base64url (unpadded) `{"url":"..."}`
 * blob that BitChord's AddonUrlCodec resolves and is only offered for BitChord.
 */
object LinkFactory {
    const val HOST = "127.0.0.1"
    const val DEFAULT_PORT = 8765

    fun mochyLink(pathKey: String, service: Service, port: Int = DEFAULT_PORT): String =
        "http://$HOST:$port/$pathKey/${service.slug}"

    fun bitchordLink(pathKey: String, service: Service, port: Int = DEFAULT_PORT): String =
        "http://$HOST:$port/$pathKey/bc/${service.slug}"

    /** LastWave addon base URL (no trailing slash: LastWave appends `/manifest.json`, `/search`, `/stream`). */
    fun lastwaveLink(pathKey: String, service: Service, port: Int = DEFAULT_PORT): String =
        "http://$HOST:$port/$pathKey/lw/${service.slug}"

    /** BitChord share code: unpadded base64url of `{"url":"<bitChordLink>"}`. */
    fun shareCode(bitChordLink: String): String = UrlCodec.shareCode(bitChordLink)

    fun serviceLinks(pathKey: String, service: Service, port: Int = DEFAULT_PORT): ServiceLinks {
        val bc = bitchordLink(pathKey, service, port)
        return ServiceLinks(
            mochy = mochyLink(pathKey, service, port),
            bitchord = bc,
            lastwave = lastwaveLink(pathKey, service, port),
            shareCode = shareCode(bc),
        )
    }
}
