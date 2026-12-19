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
 * Builds the copy-paste links shown in the app. Links carry the stable `pathKey`; they point
 * at loopback by default or at the device's LAN IP while LAN sharing is enabled (`host`).
 * The BitChord share code is the base64url (unpadded) `{"url":"..."}` blob that BitChord's
 * AddonUrlCodec resolves and is only offered for BitChord.
 */
object LinkFactory {
    const val HOST = "127.0.0.1"
    const val DEFAULT_PORT = 8765

    fun mochyLink(
        pathKey: String,
        service: Service,
        port: Int = DEFAULT_PORT,
        host: String = HOST,
    ): String = "http://$host:$port/$pathKey/${service.slug}"

    fun bitchordLink(
        pathKey: String,
        service: Service,
        port: Int = DEFAULT_PORT,
        host: String = HOST,
    ): String = "http://$host:$port/$pathKey/bc/${service.slug}"

    /** LastWave addon base URL (no trailing slash: LastWave appends `/manifest.json`, `/search`, `/stream`). */
    fun lastwaveLink(
        pathKey: String,
        service: Service,
        port: Int = DEFAULT_PORT,
        host: String = HOST,
    ): String = "http://$host:$port/$pathKey/lw/${service.slug}"

    /** BitChord share code: unpadded base64url of `{"url":"<bitChordLink>"}`. */
    fun shareCode(bitChordLink: String): String = UrlCodec.shareCode(bitChordLink)

    fun serviceLinks(
        pathKey: String,
        service: Service,
        port: Int = DEFAULT_PORT,
        host: String = HOST,
    ): ServiceLinks {
        val bc = bitchordLink(pathKey, service, port, host)
        return ServiceLinks(
            mochy = mochyLink(pathKey, service, port, host),
            bitchord = bc,
            lastwave = lastwaveLink(pathKey, service, port, host),
            shareCode = shareCode(bc),
        )
    }
}
