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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.qtide.app.ui.signin.QobuzWebToken
import java.util.concurrent.atomic.AtomicBoolean

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/126.0.0.0 Safari/537.36"

/**
 * In-app Qobuz login page (`play.qobuz.com/login`). Only HTTPS `qobuz.com` / `*.qobuz.com`
 * may load inside; everything else is blocked. The web player keeps the session in
 * `localStorage` (`localuser.token`), which is read through [QobuzWebToken.EXTRACT_JS] once
 * per second and on every page finish; the first valid token is handed to [onToken]. A
 * main-frame load error calls [onError] and navigation progress calls [onLoading].
 *
 * On dispose the WebView is destroyed and Qobuz cookies + web storage are cleared.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun QobuzLoginWebView(
    onToken: (String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
    onLoading: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val currentOnToken = rememberUpdatedState(onToken)
    val currentOnError = rememberUpdatedState(onError)
    val currentOnLoading = rememberUpdatedState(onLoading)
    val delivered = remember { AtomicBoolean(false) }

    val webView = remember(context) {
        fun deliver(raw: String?) {
            if (delivered.get()) return
            val token = QobuzWebToken.parseJavascriptResult(raw) ?: return
            if (delivered.compareAndSet(false, true)) currentOnToken.value(token)
        }
        WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = DESKTOP_USER_AGENT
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
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url?.toString().orEmpty()
                    return !QobuzWebToken.isAllowedQobuzUrl(url)
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    currentOnLoading.value(true)
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    currentOnLoading.value(false)
                    view.evaluateJavascript(QobuzWebToken.EXTRACT_JS) { raw -> deliver(raw) }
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
            loadUrl(QobuzWebToken.LOGIN_URL)
        }
    }

    val poller = remember(webView) {
        object : Runnable {
            override fun run() {
                if (delivered.get()) return
                webView.evaluateJavascript(QobuzWebToken.EXTRACT_JS) { raw ->
                    val token = QobuzWebToken.parseJavascriptResult(raw)
                    if (token != null && delivered.compareAndSet(false, true)) {
                        currentOnToken.value(token)
                    }
                }
                webView.postDelayed(this, QobuzWebToken.POLL_MS)
            }
        }
    }

    LaunchedEffect(webView, poller) {
        webView.postDelayed(poller, QobuzWebToken.POLL_MS)
    }

    DisposableEffect(webView) {
        onDispose {
            webView.removeCallbacks(poller)
            runCatching { webView.stopLoading() }
            runCatching { webView.clearHistory() }
            runCatching { webView.removeAllViews() }
            runCatching { webView.destroy() }
            clearQobuzWebData()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}

/** Clears Qobuz cookies and web storage (localStorage/sessionStorage) after sign-in. */
private fun clearQobuzWebData() {
    runCatching { WebStorage.getInstance().deleteAllData() }
    val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
    for (url in listOf(
        "https://play.qobuz.com",
        "https://www.qobuz.com",
        "https://qobuz.com",
    )) {
        val existing = runCatching { manager.getCookie(url) }.getOrNull()
        val names = (QobuzWebToken.cookieNames(existing) + QobuzWebToken.KNOWN_COOKIE_NAMES).distinct()
        for (name in names) {
            for (header in QobuzWebToken.expiryHeaders(name)) {
                runCatching { manager.setCookie(url, header) }
            }
        }
    }
    runCatching { manager.flush() }
}
