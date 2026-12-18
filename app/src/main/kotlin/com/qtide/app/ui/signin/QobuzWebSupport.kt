package com.qtide.app.ui.signin

import java.net.URI
import java.util.Locale

/**
 * Pure helpers for the in-app Qobuz login page (mockup phone 6): JavaScript token
 * extraction, `evaluateJavascript` result parsing, URL policy and cookie expiry strings.
 * No Android classes, so the rules are unit-tested on the JVM. The token is never logged.
 */
internal object QobuzWebToken {
    const val LOGIN_URL = "https://play.qobuz.com/login"
    const val HOST = "qobuz.com"
    const val POLL_MS = 1_200L

    private const val MAX_TOKEN_LENGTH = 512

    /** Cookies Qobuz may set while logging in; expired on cleanup. */
    val KNOWN_COOKIE_NAMES = listOf(
        "qobuz_session",
        "qobuz_token",
        "user_auth_token",
        "localuser",
        "session_id",
        "ip",
    )

    /**
     * Reads the web player token from the page: `localStorage.localuser` is a JSON object
     * with a `token` field; some builds keep it in `user_auth_token` instead. Returns the
     * token string or null.
     */
    val EXTRACT_JS: String = """
        (function(){
          try {
            var t = null;
            var raw = localStorage.getItem('localuser');
            if (raw) {
              try {
                var u = JSON.parse(raw);
                if (u && u.token) t = String(u.token);
              } catch (e) {}
              if (!t) {
                var m = /"token"\s*:\s*"([^"]+)"/.exec(raw);
                if (m) t = m[1];
              }
            }
            if (!t) t = localStorage.getItem('user_auth_token');
            if (!t) t = sessionStorage.getItem('user_auth_token');
            return t || null;
          } catch (e) {
            return null;
          }
        })()
    """.trimIndent()

    private val LOCAL_USER_TOKEN = Regex("\"token\"\\s*:\\s*\"([^\"]+)\"")

    /**
     * Parses the JSON value handed to `WebView.evaluateJavascript`'s callback: a quoted
     * string becomes its unescaped token, `null`/anything else becomes null.
     */
    fun parseJavascriptResult(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "null") return null
        if (text.length < 2 || !text.startsWith('"') || !text.endsWith('"')) return null
        val unescaped = unescapeJsonString(text.substring(1, text.length - 1)) ?: return null
        return sanitize(unescaped)
    }

    /** Pure-JVM twin of the `localuser` fallback used by [EXTRACT_JS] (for tests). */
    fun localUserToken(rawJson: String?): String? {
        if (rawJson.isNullOrBlank()) return null
        val match = LOCAL_USER_TOKEN.find(rawJson) ?: return null
        return sanitize(match.groupValues[1])
    }

    /** Rejects blank, control/space characters and absurdly long values. */
    fun sanitize(raw: String?): String? {
        val token = raw?.trim().orEmpty()
        if (token.isEmpty() || token.length > MAX_TOKEN_LENGTH) return null
        if (token.any { it.code < 0x21 || it.code > 0x7e }) return null
        return token
    }

    /** Only HTTPS `qobuz.com` / `*.qobuz.com` may load inside the login WebView. */
    fun isAllowedQobuzUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        return host == "qobuz.com" || host.endsWith(".qobuz.com")
    }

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
     * `Set-Cookie` values that expire [name] for qobuz.com (both the `.qobuz.com` domain
     * cookie and a host-only cookie on the URL the manager is called with).
     */
    fun expiryHeaders(name: String): List<String> = listOf(
        "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Domain=.qobuz.com; Secure",
        "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Secure",
    )

    private fun unescapeJsonString(raw: String): String? {
        if ('\\' !in raw) return raw
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c != '\\') {
                out.append(c)
                i++
                continue
            }
            if (i + 1 >= raw.length) return null
            when (raw[i + 1]) {
                '"' -> out.append('"')
                '\\' -> out.append('\\')
                '/' -> out.append('/')
                'b' -> out.append('\b')
                'f' -> out.append('\u000C')
                'n' -> out.append('\n')
                'r' -> out.append('\r')
                't' -> out.append('\t')
                'u' -> {
                    if (i + 5 >= raw.length) return null
                    val code = raw.substring(i + 2, i + 6).toIntOrNull(16) ?: return null
                    out.append(code.toChar())
                    i += 4
                }
                else -> return null
            }
            i += 2
        }
        return out.toString()
    }
}
