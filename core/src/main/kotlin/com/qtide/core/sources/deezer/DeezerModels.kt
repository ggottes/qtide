package com.qtide.core.sources.deezer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Opened Deezer session (never logged; the ARL stays in SecretStore). */
internal data class DeezerSession(
    val apiToken: String,
    val plan: String,
    val licenseToken: String,
    val canLossless: Boolean,
    val canStream: Boolean,
    val country: String,
    val who: String,
    val sid: String,
)

/** Outcome of opening an ARL against `deezer.getUserData`. */
internal sealed interface DeezerOpen {
    data class Ok(val session: DeezerSession) : DeezerOpen

    /** [signedOut] is true for a guest/expired ARL (HTTP 401/403 or user id 0). */
    data class Failed(
        val reason: String,
        val refusal: String = "",
        val signedOut: Boolean = false,
    ) : DeezerOpen
}

/** Stage of the three-call connect.deezer.com email + password sign-in flow. */
enum class DeezerLoginStage {
    AUTH_PAGE,
    PASSWORD_CHECK,
    ARL_FETCH,
}

/** Outcome of the email + password sign-in flow. Never carries the password or its hash. */
sealed interface DeezerLoginResult {
    data class Ok(val arl: String) : DeezerLoginResult

    /**
     * Safe refusal: [message] is a fixed Turkish text, [code] is only a Deezer error code or
     * an HTTP status, and [exception] is only an exception class name. URLs, bodies and
     * account values never appear here.
     */
    data class Failed(
        val message: String,
        val stage: DeezerLoginStage = DeezerLoginStage.PASSWORD_CHECK,
        val code: String? = null,
        val retryable: Boolean = false,
        val captcha: Boolean = false,
        val webFallbackSuggested: Boolean = false,
        val exception: String? = null,
    ) : DeezerLoginResult
}

/** Raw answer of one `gw-light.php` call. [errors] is the joined non-empty `error` map. */
internal data class GatewayAnswer(
    val status: Int,
    val result: JsonObject?,
    val errors: String = "",
) {
    val httpOk: Boolean get() = status in 200..299
}

/** Outcome of one media licence request (`media.deezer.com/v1/get_url`). */
internal sealed interface DeezerLicence {
    data class Ok(val url: String) : DeezerLicence

    /** The format was refused (try the next rung). */
    data class Refused(val reason: String) : DeezerLicence

    /** Media API HTTP/transport refusal: abort the ladder instead of waiting on every format. */
    data class Failed(val reason: String) : DeezerLicence
}

/** Decrypted, ready-to-cache audio plus the metadata that was actually found in the bytes. */
data class DeezerAudio(
    val bytes: ByteArray,
    val mime: String,
    val codec: String,
    val sampleRate: Int,
    val bitRate: Int?,
    val label: String,
)

internal fun parseJsonObject(text: String): JsonObject? =
    runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()

internal fun JsonObject?.text(key: String): String? {
    val element = this?.get(key) as? JsonPrimitive ?: return null
    if (element is JsonNull) return null
    return element.content
}

internal fun JsonObject?.long(key: String): Long? {
    val element = this?.get(key) as? JsonPrimitive ?: return null
    if (element is JsonNull) return null
    return element.content.toLongOrNull() ?: element.content.toDoubleOrNull()?.toLong()
}

internal fun JsonObject?.bool(key: String): Boolean {
    val element = this?.get(key) as? JsonPrimitive ?: return false
    if (element is JsonNull) return false
    return element.content.equals("true", ignoreCase = true) || element.content == "1"
}

internal fun JsonObject?.obj(key: String): JsonObject? = this?.get(key) as? JsonObject

internal fun JsonObject?.array(key: String): JsonArray? = this?.get(key) as? JsonArray
