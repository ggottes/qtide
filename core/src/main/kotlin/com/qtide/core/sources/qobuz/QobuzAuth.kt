package com.qtide.core.sources.qobuz

import com.qtide.core.model.AccountInfo
import com.qtide.core.model.SecretSource
import com.qtide.core.net.HttpClient
import com.qtide.core.net.OkHttpHttpClient
import com.qtide.core.util.AccountLabel
import com.qtide.core.util.UrlCodec
import java.net.URI

/** Parsed Qobuz app id + signing secrets; without an override pair the fixed web-player pair is used. */
data class QobuzAppCredentials(
    val appId: String,
    val secrets: List<String>,
)

/**
 * Qobuz OAuth helpers and the small JSON API plumbing shared by [QobuzClient].
 * No token or app secret is ever placed in an error message or log line.
 */
object QobuzAuth {
    const val API = "https://www.qobuz.com/api.json/0.2"
    const val APP_ID = "798273057"
    val SECRETS: List<String> = listOf("abb21364945c0583309667d13ca3d93a")
    const val PRIVATE_KEY = "6lz8C03UDIC7"
    const val REDIRECT_URL = "https://ggottes.github.io/qtide/qobuz.html"
    const val OAUTH_URL = "https://www.qobuz.com/signin/oauth?ext_app_id=$APP_ID&redirect_url=$REDIRECT_URL"

    private val WHITESPACE = Regex("\\s+")

    /** Trades the one-time OAuth code for the account token, or null when Qobuz refused. */
    fun exchangeCode(code: String, http: HttpClient = OkHttpHttpClient()): String? {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return null
        val url = "$API/oauth/callback?code=${UrlCodec.percentEncode(trimmed)}&private_key=$PRIVATE_KEY"
        val response = http.get(
            url,
            mapOf(
                "X-App-Id" to APP_ID,
                "Accept" to "application/json",
            ),
        )
        if (response.status !in 200..299) return null
        val body = parseJsonObject(response.bodyText()) ?: return null
        return body.text("token")?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Validates the candidate/stored token and returns the non-secret account identity. */
    fun verify(secret: SecretSource, http: HttpClient = OkHttpHttpClient()): AccountInfo? {
        val token = secret.get(SecretSource.QOBUZ_USER_TOKEN)?.trim().orEmpty()
        if (token.isEmpty()) return null
        val credentials = parseAppPair(secret.get(SecretSource.QOBUZ_APP_PAIR))
        return accountFor(http, token, credentials.appId)
    }

    /** True only for the exact Qtide callback URL on GitHub Pages (`/qtide/qobuz.html`). */
    fun isCallbackUrl(url: String): Boolean = callbackUri(url) != null

    /** Extracts the one-time authorization code from the callback URL, if present. */
    fun callbackCode(url: String): String? {
        val uri = callbackUri(url) ?: return null
        val params = queryParams(uri.rawQuery)
        return (params["code_autorisation"] ?: params["code"])?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun callbackUri(url: String): URI? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true)) return null
        if (!"ggottes.github.io".equals(uri.host, ignoreCase = true)) return null
        if (uri.path != "/qtide/qobuz.html") return null
        return uri
    }

    private fun queryParams(raw: String?): Map<String, String> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (part in raw.split("&")) {
            if (part.isEmpty()) continue
            val eq = part.indexOf('=')
            val rawKey = if (eq < 0) part else part.substring(0, eq)
            val rawValue = if (eq < 0) "" else part.substring(eq + 1)
            val key = runCatching { UrlCodec.percentDecode(rawKey, plusAsSpace = true) }.getOrNull() ?: continue
            val value = runCatching { UrlCodec.percentDecode(rawValue, plusAsSpace = true) }.getOrNull() ?: continue
            if (key !in out) out[key] = value
        }
        return out
    }

    internal fun parseAppPair(raw: String?): QobuzAppCredentials {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return QobuzAppCredentials(APP_ID, SECRETS)
        val parts = text.split(":", limit = 2)
        val appId = parts.getOrNull(0)?.trim().orEmpty().ifBlank { APP_ID }
        val secret = parts.getOrNull(1)?.trim().orEmpty()
        val secrets = if (secret.isEmpty()) SECRETS else listOf(secret)
        return QobuzAppCredentials(appId, secrets)
    }

    internal fun accountFor(http: HttpClient, token: String, appId: String): AccountInfo? {
        val answer = call(http, appId, "user/get", mapOf("app_id" to appId), token)
        val me = answer.body ?: return null
        val subscription = me.obj("subscription")
        val plan = subscription?.text("offer")?.trim().orEmpty()
            .ifBlank { subscription?.text("label")?.trim().orEmpty() }
            .ifBlank { null }
        val displayName = me.text("display_name")?.trim().orEmpty()
            .ifBlank { me.text("login")?.trim().orEmpty() }
            .ifBlank {
                me.text("email")?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let(AccountLabel::maskEmail)
                    .orEmpty()
            }
            .ifBlank { null }
        val country = me.text("country_code")?.trim()?.takeIf { it.isNotEmpty() } ?: "US"
        return AccountInfo(displayName = displayName, plan = plan, country = country)
    }

    internal fun call(
        http: HttpClient,
        appId: String,
        endpoint: String,
        params: Map<String, String>,
        token: String,
    ): QobuzAnswer {
        val query = params.entries.joinToString("&") { (key, value) ->
            "$key=${UrlCodec.percentEncode(value)}"
        }
        val headers = LinkedHashMap<String, String>()
        headers["X-User-Auth-Token"] = token
        if (params.containsKey("app_id")) headers["X-App-Id"] = appId
        val response = http.get("$API/$endpoint?$query", headers)
        if (response.status !in 200..299) {
            val compact = response.bodyText().take(160)
                .split(WHITESPACE)
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            return QobuzAnswer(
                status = response.status,
                body = null,
                refusal = compact,
                retryAfterSeconds = response.header("retry-after")?.trim()?.toIntOrNull()?.takeIf { it >= 0 },
            )
        }
        val body = parseJsonObject(response.bodyText())
        return QobuzAnswer(
            status = response.status,
            body = body,
            refusal = if (body == null) "invalid json" else "",
        )
    }
}
