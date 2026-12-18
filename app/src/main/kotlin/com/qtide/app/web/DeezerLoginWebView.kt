package com.qtide.app.web

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.qtide.app.ui.signin.DeezerWebArl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val COOKIE_POLL_MS = 400L

/**
 * In-app Deezer login page (`www.deezer.com/login`). JavaScript + DOM storage are on
 * (Deezer's login needs them), file access, mixed content and popup windows are off, and
 * only HTTPS `deezer.com` / `*.deezer.com` loads inside. Every other navigation — including
 * the post-login upsell/deep-link hops (`/offers`, `onelink.me` …) — is blocked in place,
 * never handed to the external browser; cookies are scanned before a navigation is dropped
 * so the captured `arl` is never lost.
 *
 * The `www.deezer.com` cookies are scanned on every navigation, page finish and once every
 * [COOKIE_POLL_MS] while no ARL was captured yet (the login page sets `arl` from script and
 * jumps to `deezer.com/tr/offers` right away); the first fresh `arl=<hex>` value is handed
 * to [onArl] and stops the pending navigation. A main-frame load error calls [onError] and
 * page progress calls [onLoading]. On dispose the WebView is destroyed, its history cleared
 * and Deezer cookies expired — Qobuz cookies are untouched.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DeezerLoginWebView(
    onArl: (String) -> Unit,
    modifier: Modifier = Modifier,
    onError: () -> Unit = {},
    onLoading: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val currentOnArl = rememberUpdatedState(onArl)
    val currentOnError = rememberUpdatedState(onError)
    val currentOnLoading = rememberUpdatedState(onLoading)
    val capture = remember(context) { ArlCapture() }
    val scanCookies: () -> Unit = {
        capture.fresh()?.let { arl -> currentOnArl.value(arl) }
    }
    val webView = remember(context) {
        WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            @Suppress("DEPRECATION")
            settings.saveFormData = false
            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message,
                ): Boolean = false
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url?.toString().orEmpty()
                    scanCookies()
                    // Keep the WebView in place once the ARL is captured and block anything
                    // that is not deezer.com; the external browser is never opened here.
                    if (capture.hasArl || !DeezerWebArl.isAllowedDeezerUrl(url)) return true
                    return false
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    currentOnLoading.value(true)
                    scanCookies()
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    currentOnLoading.value(false)
                    scanCookies()
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (!request.isForMainFrame) return
                    currentOnLoading.value(false)
                    currentOnError.value()
                }
            }
            loadUrl(DeezerWebArl.LOGIN_URL)
        }
    }

    // Deezer sets the ARL cookie from script and may navigate to `deezer.com/tr/offers`
    // before `onPageFinished` runs, so poll the cookie jar until the ARL is captured and
    // stop whatever navigation is still in flight.
    LaunchedEffect(webView, capture) {
        while (isActive && !capture.hasArl) {
            delay(COOKIE_POLL_MS)
            scanCookies()
        }
        if (capture.hasArl) runCatching { webView.stopLoading() }
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching { webView.stopLoading() }
            runCatching { webView.clearHistory() }
            runCatching { webView.removeAllViews() }
            runCatching { webView.destroy() }
            clearDeezerCookies()
        }
    }
    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}

/** Remembered holder that hands out each fresh `arl` cookie value exactly once. */
private class ArlCapture {
    private var delivered: String? = null

    val hasArl: Boolean get() = delivered != null

    fun fresh(): String? {
        val cookie = runCatching {
            CookieManager.getInstance().getCookie(DeezerWebArl.COOKIE_URL)
        }.getOrNull()
        val arl = DeezerWebArl.extract(cookie) ?: return null
        if (arl == delivered) return null
        delivered = arl
        return arl
    }
}

/** Expires every Deezer cookie (known names + whatever www/connect.deezer.com holds). */
fun clearDeezerCookies() {
    val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
    for (url in listOf(
        DeezerWebArl.COOKIE_URL,
        "https://connect.deezer.com",
        "https://deezer.com",
    )) {
        val existing = runCatching { manager.getCookie(url) }.getOrNull()
        val names = (DeezerWebArl.cookieNames(existing) + DeezerWebArl.KNOWN_COOKIE_NAMES).distinct()
        for (name in names) {
            for (header in DeezerWebArl.expiryHeaders(name)) {
                runCatching { manager.setCookie(url, header) }
            }
        }
    }
    runCatching { manager.flush() }
}
