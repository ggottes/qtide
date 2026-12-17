package com.qtide.core.sources.deezer

import com.qtide.core.model.AccountInfo
import com.qtide.core.model.SecretSource
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.util.Hash
import com.qtide.core.util.UrlCodec
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Random

/**
 * Deezer sign-in and gateway plumbing ported from the legacy Deezer module.
 *
 * App constants below are the public web-login pair every connect.deezer.com browser
 * sign-in posts (never account data) and are documented as such in plan 06. The user's
 * ARL, e-mail, password and password MD5 are never logged or placed in error messages.
 */
object DeezerAuth {
    // Desktop user agent copy from the legacy module; kept out of docs/logs.
    internal const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"

    const val APP_ID = "447462"
    const val APP_SALT = "a83bf7f38ad2f137e444727cfc3775cf"
    private const val AUTH_URL = "https://connect.deezer.com/oauth/auth.php"
    private const val USER_AUTH_URL = "https://connect.deezer.com/oauth/user_auth.php"
    private const val GW_LIGHT = "https://www.deezer.com/ajax/gw-light.php"
    private const val MEDIA_URL = "https://media.deezer.com/v1/get_url"
    private const val SEARCH_URL = "https://api.deezer.com/search"

    private val SID = Regex("""(?:^|[,\s;])sid=([^;,\s]+)""")
    private val ARL_SHAPE = Regex("[0-9a-f]{150,220}", RegexOption.IGNORE_CASE)
    private val WHITESPACE = Regex("\\s+")

    /**
     * Email + password → account ARL via connect.deezer.com's own three calls.
     * IO failures propagate as IOException; refusals come back as [DeezerLoginResult.Failed]
     * with a user-safe message that never contains the password.
     */
    fun login(email: String, password: String, http: HttpClient = OkHttpHttpClient()): DeezerLoginResult {
        val auth = http.get(AUTH_URL, mapOf("User-Agent" to USER_AGENT, "Accept" to "*/*"))
        if (auth.status !in 200..299) {
            return DeezerLoginResult.Failed("Deezer giriş sayfası yanıt vermedi (HTTP ${auth.status}).")
        }
        val sid = SID.find(auth.header("set-cookie").orEmpty())?.groupValues?.get(1)
        if (sid.isNullOrBlank()) {
            return DeezerLoginResult.Failed("Deezer oturum çerezi vermedi. Tekrar dene.")
        }
        val passwordMd5 = Hash.md5Hex(password)
        val hash = Hash.md5Hex(APP_ID + email + passwordMd5 + APP_SALT)
        val query = "app_id=$APP_ID&login=${UrlCodec.percentEncode(email)}" +
            "&password=$passwordMd5&hash=$hash"
        val response = http.get(
            "$USER_AUTH_URL?$query",
            mapOf("User-Agent" to USER_AGENT, "Accept" to "*/*", "Cookie" to "sid=$sid"),
        )
        if (response.status !in 200..299) {
            val message = if (response.status == 400 || response.status == 401 || response.status == 403) {
                "E-posta veya şifre hatalı."
            } else {
                "Deezer girişi reddetti (HTTP ${response.status})."
            }
            return DeezerLoginResult.Failed(message)
        }
        val answer = parseJsonObject(response.bodyText())
        val token = answer.text("access_token")?.trim()?.takeIf { it.isNotEmpty() }
        if (token == null) {
            val said = answer.obj("error").text("message")?.trim().orEmpty()
            val message = when {
                said.contains("captcha", ignoreCase = true) ->
                    "Deezer doğrulama (captcha) istedi. Bilgisayarda deezer.com'a girip ARL yöntemini kullanın."
                said.isNotEmpty() -> "Deezer: ${compact(said)}"
                else -> "Deezer e-posta veya şifreyi reddetti."
            }
            return DeezerLoginResult.Failed(message)
        }
        val cid = 100000 + Random().nextInt(900000)
        val arlUrl = "$GW_LIGHT?api_version=1.0&api_token=null&input=3&method=user.getArl&cid=$cid"
        val arlResponse = http.get(
            arlUrl,
            mapOf(
                "User-Agent" to USER_AGENT,
                "Accept" to "*/*",
                "Authorization" to "Bearer $token",
                "Cookie" to "sid=$sid",
                "Origin" to "https://connect.deezer.com",
                "Referer" to "https://connect.deezer.com/",
            ),
        )
        if (arlResponse.status !in 200..299) {
            return DeezerLoginResult.Failed("Deezer anahtar çağrısı yanıt vermedi (HTTP ${arlResponse.status}).")
        }
        val arl = parseJsonObject(arlResponse.bodyText()).text("results")?.trim().orEmpty()
        if (arl.isEmpty() || !ARL_SHAPE.matches(arl)) {
            return DeezerLoginResult.Failed("Deezer bir ARL döndürmedi. ARL yöntemini deneyin.")
        }
        return DeezerLoginResult.Ok(arl)
    }

    /** Validates the stored ARL and returns the non-secret account identity. */
    fun verify(secret: SecretSource, http: HttpClient = OkHttpHttpClient()): AccountInfo? {
        val arl = secret.get(SecretSource.DEEZER_ARL)?.trim().orEmpty()
        if (arl.isEmpty()) return null
        val session = when (val opened = open(arl, http)) {
            is DeezerOpen.Ok -> opened.session
            is DeezerOpen.Failed -> return null
        }
        val who = session.who.trim().takeIf { it.isNotEmpty() }
        val quality = when {
            session.canLossless -> "HiFi (FLAC)"
            session.canStream -> "MP3"
            else -> null
        }
        return AccountInfo(
            displayName = who,
            plan = session.plan,
            country = session.country,
            qualitySummary = quality,
        )
    }

    /**
     * Opens an ARL with `deezer.getUserData`. A rejected ARL comes back as Deezer's
     * anonymous user (id 0) or HTTP 401/403; both are flagged [DeezerOpen.Failed.signedOut].
     */
    internal fun open(arl: String, http: HttpClient): DeezerOpen {
        val trimmed = arl.trim()
        if (trimmed.isEmpty()) {
            return DeezerOpen.Failed("Deezer oturumu yok.", signedOut = true)
        }
        val answer = gateway(http, trimmed, null, "deezer.getUserData", null, null)
        if (answer.status == 401 || answer.status == 403) {
            return DeezerOpen.Failed("Deezer oturumu reddedildi (HTTP ${answer.status}).", "HTTP ${answer.status}", signedOut = true)
        }
        if (!answer.httpOk) {
            val refusal = answer.errors.ifBlank { "HTTP ${answer.status}" }
            return DeezerOpen.Failed("Deezer'a ulaşılamadı ($refusal).", refusal)
        }
        val user = answer.result
            ?: return DeezerOpen.Failed(
                "Deezer oturumu reddedildi${if (answer.errors.isNotBlank()) ": ${answer.errors}" else ""}.",
                answer.errors,
            )
        val validTokenRequired = user.text("VALID_TOKEN_REQUIRED").orEmpty()
        val token = user.text("checkForm")?.takeIf { it.isNotBlank() }
            ?: return DeezerOpen.Failed(
                "Deezer oturumu doğrulanamadı${if (validTokenRequired.isNotBlank()) ": $validTokenRequired" else ""}.",
                validTokenRequired,
            )
        val sid = user.text("SESSION_ID").orEmpty()
        val profile = user.obj("USER")
        val who = profile.text("BLOG_NAME")?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(profile.text("FIRSTNAME"), profile.text("LASTNAME"))
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
            ?: ""
        val userId = profile.long("USER_ID") ?: 0L
        if (userId == 0L) {
            val offer = user.text("OFFER_NAME") ?: "no plan"
            return DeezerOpen.Failed(
                "Deezer bu oturumu misafir olarak görüyor ($offer). ARL eski olabilir ya da ağ anonim görünüyor.",
                "guest user 0",
                signedOut = true,
            )
        }
        val options = profile.obj("OPTIONS")
        val made = DeezerSession(
            apiToken = token,
            plan = user.text("OFFER_NAME").orEmpty().replace("Deezer ", "").ifBlank { "Deezer" },
            licenseToken = options.text("license_token").orEmpty(),
            canLossless = options.bool("web_lossless") || options.bool("mobile_lossless"),
            canStream = options.bool("web_streaming") || options.bool("mobile_streaming") ||
                options.bool("web_hq") || options.bool("mobile_hq"),
            country = user.text("COUNTRY")?.takeIf { it.isNotBlank() } ?: "US",
            who = who,
            sid = sid,
        )
        return DeezerOpen.Ok(made)
    }

    /**
     * One `gw-light.php` POST. [sid] is the session cookie from `getUserData` (null while
     * opening); [token] is the CSRF `api_token` (null → literal `null` while opening).
     */
    internal fun gateway(
        http: HttpClient,
        arl: String,
        sid: String?,
        method: String,
        args: JsonObject?,
        token: String?,
    ): GatewayAnswer {
        val url = "$GW_LIGHT?api_version=1.0&api_token=${UrlCodec.percentEncode(token ?: "null")}" +
            "&input=3&method=$method"
        val cookie = buildString {
            append("arl=").append(arl)
            if (!sid.isNullOrBlank()) append("; sid=").append(sid)
        }
        val body = (args ?: buildJsonObject { }).toString().toByteArray(Charsets.UTF_8)
        val headers = mapOf(
            "Content-Type" to "application/json",
            "User-Agent" to USER_AGENT,
            "Cookie" to cookie,
            "Origin" to "https://www.deezer.com",
            "Referer" to "https://www.deezer.com/",
        )
        val response = http.post(url, headers, body)
        if (response.status !in 200..299) {
            return GatewayAnswer(response.status, null, "")
        }
        val json = parseJsonObject(response.bodyText())
            ?: return GatewayAnswer(response.status, null, "")
        val errors = errorText(json)
        if (errors.isNotEmpty()) {
            return GatewayAnswer(response.status, null, errors)
        }
        return GatewayAnswer(response.status, json["results"] as? JsonObject, "")
    }

    private fun errorText(body: JsonObject): String {
        val error = body["error"] ?: return ""
        val values: List<String> = when (error) {
            is JsonObject -> error.values.map { valueText(it) }.filter { it.isNotBlank() }
            is kotlinx.serialization.json.JsonArray -> error.map { valueText(it) }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        return values.joinToString("; ")
    }

    private fun valueText(element: kotlinx.serialization.json.JsonElement): String = when (element) {
        is JsonPrimitive -> if (element.isString) element.content else element.toString()
        else -> element.toString()
    }

    /** Search on Deezer's public catalog API (the session is checked by the caller). */
    internal fun search(http: HttpClient, query: String, limit: Int): JsonObject? {
        val url = "$SEARCH_URL?q=${UrlCodec.percentEncode(query)}&limit=$limit"
        val response = http.get(url, mapOf("User-Agent" to USER_AGENT))
        if (response.status !in 200..299) return null
        return parseJsonObject(response.bodyText())
    }

    /** Requests a full-file URL for one format; BF_CBC_STRIPE is mandatory (no plain streams). */
    internal fun licence(
        http: HttpClient,
        licenseToken: String,
        trackToken: String,
        format: String,
    ): DeezerLicence {
        val body = buildJsonObject {
            put("license_token", licenseToken)
            put(
                "media",
                buildJsonArray {
                    add(buildJsonObject {
                        put("type", "FULL")
                        put(
                            "formats",
                            buildJsonArray {
                                add(buildJsonObject {
                                    put("cipher", "BF_CBC_STRIPE")
                                    put("format", format)
                                })
                            },
                        )
                    })
                },
            )
            put("track_tokens", buildJsonArray { add(JsonPrimitive(trackToken)) })
        }
        val headers = mapOf(
            "Content-Type" to "application/json",
            "User-Agent" to USER_AGENT,
            "Origin" to "https://www.deezer.com",
            "Referer" to "https://www.deezer.com/",
        )
        val response = http.post(MEDIA_URL, headers, body.toString().toByteArray(Charsets.UTF_8))
        if (response.status !in 200..299) {
            return DeezerLicence.Failed("media api HTTP ${response.status}")
        }
        val json = parseJsonObject(response.bodyText()) ?: return DeezerLicence.Refused("refused")
        val errorText = json.array("errors")?.firstOrNull()?.let { error ->
            val o = error as? JsonObject ?: return@let null
            listOfNotNull(o.text("message"), o.text("code"))
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { null }
        }
        val data = json.array("data")?.firstOrNull() as? JsonObject
        val media = data?.array("media")?.firstOrNull() as? JsonObject
        val source = media?.array("sources")?.firstOrNull() as? JsonObject
        val url = source.text("url")?.trim()?.takeIf { it.isNotEmpty() }
        if (url != null) return DeezerLicence.Ok(url)
        return DeezerLicence.Refused(errorText ?: "refused")
    }

    private fun compact(text: String): String =
        text.split(WHITESPACE).filter { it.isNotEmpty() }.joinToString(" ").take(160)
}
