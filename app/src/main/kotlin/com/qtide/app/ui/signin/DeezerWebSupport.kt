package com.qtide.app.ui.signin

import java.net.URI
import java.util.Locale

/**
 * Pure helpers for the in-app Deezer login WebView: cookie header parsing, ARL capture
 * and the URL policy. No Android classes, so the rules are unit-tested on the JVM. The ARL
 * is never logged.
 */
internal object DeezerWebArl {
    const val LOGIN_URL = "https://www.deezer.com/login"
    const val COOKIE_URL = "https://www.deezer.com"

    /** Cookies Deezer (and its Akamai bot layer) may set; expired on cleanup. */
    val KNOWN_COOKIE_NAMES = listOf(
        "arl",
        "sid",
        "dzr_uniq_id",
        "_abck",
        "bm_sz",
        "bm_sv",
        "ak_bmsc",
        "dzr_session",
        "dzr_remember_token",
    )

    private val ARL_COOKIE = Regex("""(?:^|;\s*)arl=([0-9a-fA-F]{150,220})(?:;|$)""")
    private val FALLBACK_URL = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*)://([^/?#]*)(?:[/?#].*)?$""")

    /** `arl=<150..220 hex>` from a `Cookie` header; null when absent or malformed. */
    fun extract(header: String?): String? =
        header?.let { ARL_COOKIE.find(it)?.groupValues?.get(1) }

    /** Cookie names in a `Cookie` header (`a=1; b=2` → `[a, b]`), in order. */
    fun cookieNames(header: String?): List<String> {
        if (header.isNullOrBlank()) return emptyList()
        val out = ArrayList<String>()
        for (part in header.split(';')) {
            val pair = part.trim()
            val equals = pair.indexOf('=')
            if (equals <= 0) continue
            val name = pair.substring(0, equals).trim()
            if (name.isNotEmpty() && name !in out) out += name
        }
        return out
    }

    /**
     * `Set-Cookie` values that expire [name] for deezer.com (both the `.deezer.com`
     * domain cookie and a host-only cookie on the URL the manager is called with).
     */
    fun expiryHeaders(name: String): List<String> = listOf(
        "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Domain=.deezer.com; Secure",
        "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Secure",
    )

    /** Only HTTPS `deezer.com` / `*.deezer.com` may load inside the login WebView. */
    fun isAllowedDeezerUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (url.any { it.isWhitespace() || it.code < 0x20 }) return false
        val uri = runCatching { URI(url) }.getOrNull()
        val scheme: String?
        val host: String?
        if (uri != null) {
            scheme = uri.scheme
            host = uri.host
        } else {
            // Navigation URLs may carry non-ASCII or unescaped characters `URI` rejects; fall
            // back to a plain `scheme://host` parse so they still stay inside the WebView.
            val match = FALLBACK_URL.matchEntire(url) ?: return false
            scheme = match.groupValues[1]
            host = match.groupValues[2].substringAfterLast('@').substringBefore(':')
        }
        if (!scheme.equals("https", ignoreCase = true)) return false
        val h = host?.lowercase(Locale.ROOT).orEmpty()
        return h == "deezer.com" || h.endsWith(".deezer.com")
    }
}
