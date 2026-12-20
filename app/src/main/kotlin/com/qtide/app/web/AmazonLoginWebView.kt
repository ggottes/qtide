package com.qtide.app.web

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.atomic.AtomicBoolean

/** Pure URL policy of the Amazon Music browser sign-in (also unit-tested on the JVM). */
object AmazonWebPolicy {
    /** The OpenID return URL (`https://www.amazon.com/ap/maplanding?openid.oa2.authorization_code=…`). */
    const val CALLBACK_PATH = "/ap/maplanding"
    const val CODE_PARAM = "openid.oa2.authorization_code"

    /**
     * True when [url] is Amazon's OAuth callback: an Amazon host carrying the one-time
     * authorization code (normally on the [CALLBACK_PATH] landing page). The browser stops
     * there and hands the URL to the finish step.
     */
    fun isCallback(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        if (!raw.contains("$CODE_PARAM=", ignoreCase = true)) return false
        val host = hostOf(raw)?.lowercase()?.trimEnd('.') ?: return false
        return isAmazonHost(host)
    }

    /** Only Amazon's own sign-in hosts, CDNs and challenge assets may load inside the WebView. */
    fun isAllowed(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val lower = raw.lowercase()
        if (lower.startsWith("about:") || lower.startsWith("data:") || lower.startsWith("blob:")) return false
        val host = hostOf(raw)?.lowercase()?.trimEnd('.') ?: return false
        return ALLOWED_SUFFIXES.any { suffix -> host == suffix || host.endsWith(".$suffix") }
    }

    private fun isAmazonHost(host: String): Boolean =
        ALLOWED_SUFFIXES.any { suffix -> host == suffix || host.endsWith(".$suffix") }

    private fun hostOf(raw: String): String? = try {
        val uri = java.net.URI(raw)
        uri.host ?: if (uri.scheme == null) java.net.URI("https://$raw").host else null
    } catch (_: Exception) {
        null
    }

    private val ALLOWED_SUFFIXES = listOf(
        // Amazon marketplaces (the OAuth page is on amazon.com; others are redirects/assets).
        "amazon.com", "amazon.ca", "amazon.com.mx", "amazon.com.br", "amazon.co.uk", "amazon.de",
        "amazon.fr", "amazon.it", "amazon.es", "amazon.nl", "amazon.se", "amazon.pl", "amazon.com.tr",
        "amazon.co.jp", "amazon.in", "amazon.com.au", "amazon.sg", "amazon.ae", "amazon.sa", "amazon.eg",
        // Sign-in page assets, challenge widgets and static CDNs.
        "media-amazon.com", "ssl-images-amazon.com", "images-amazon.com", "amazon-adsystem.com",
        "amazonaws.com", "amazonpay.com", "a2z.com", "awswaf.com",
    )
}

/**
 * In-app Amazon sign-in page. Loads the OAuth URL built by `login_start` for the chosen
 * marketplace, keeps navigation inside Amazon hosts and reports the first callback URL
 * (`/ap/maplanding?openid.oa2.authorization_code=…`) through [onCallback]; the caller
 * finishes sign-in with `login_finish`. A main-frame load error calls [onError] and
 * navigation progress calls [onLoading].
 *
 * On dispose the WebView is destroyed and Amazon cookies + web storage are cleared.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AmazonLoginWebView(
    url: String,
    onCallback: (String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
    onLoading: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val currentOnCallback = rememberUpdatedState(onCallback)
    val currentOnError = rememberUpdatedState(onError)
    val currentOnLoading = rememberUpdatedState(onLoading)
    val delivered = remember(url) { AtomicBoolean(false) }

    val webView = remember(url, context) {
        fun deliver(raw: String?) {
            val target = raw?.trim().orEmpty()
            if (target.isEmpty() || !AmazonWebPolicy.isCallback(target)) return
            if (delivered.compareAndSet(false, true)) currentOnCallback.value(target)
        }
        WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            @Suppress("DEPRECATION")
            settings.saveFormData = false
            runCatching {
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val target = request.url?.toString().orEmpty()
                    if (AmazonWebPolicy.isCallback(target)) {
                        deliver(target)
                        return true
                    }
                    return !AmazonWebPolicy.isAllowed(target)
                }

                override fun onPageStarted(view: WebView, target: String?, favicon: Bitmap?) {
                    currentOnLoading.value(true)
                    if (AmazonWebPolicy.isCallback(target)) {
                        deliver(target)
                        view.stopLoading()
                    }
                }

                override fun onPageFinished(view: WebView, target: String?) {
                    currentOnLoading.value(false)
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (!request.isForMainFrame) return
                    currentOnLoading.value(false)
                    if (!delivered.get()) currentOnError.value()
                }
            }
            loadUrl(url)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching { webView.stopLoading() }
            runCatching { webView.clearHistory() }
            runCatching { webView.removeAllViews() }
            runCatching { webView.destroy() }
            clearAmazonWebData()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}

/** Clears Amazon cookies and web storage after sign-in (the session is not kept in the WebView). */
private fun clearAmazonWebData() {
    runCatching { WebStorage.getInstance().deleteAllData() }
    val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
    for (url in listOf(
        "https://www.amazon.com",
        "https://amazon.com",
        "https://www.amazon.co.uk",
        "https://www.amazon.de",
        "https://www.amazon.co.jp",
    )) {
        runCatching { manager.setCookie(url, "qtide_session=; Max-Age=0; Path=/") }
        val existing = runCatching { manager.getCookie(url) }.getOrNull()
        if (!existing.isNullOrBlank()) {
            val names = existing.split(';').mapNotNull { part ->
                part.substringBefore('=').trim().takeIf { it.isNotEmpty() }
            }
            for (name in names) {
                runCatching { manager.setCookie(url, "$name=; Max-Age=0; Path=/") }
            }
        }
    }
    runCatching { manager.flush() }
}
