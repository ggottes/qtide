package com.qtide.app.web

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.qtide.core.sources.qobuz.QobuzAuth

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/126.0.0.0 Safari/537.36"

/**
 * In-app Qobuz OAuth page. Only qobuz.com over HTTPS is browsable; the exact Qtide
 * callback on GitHub Pages is intercepted before loading and its one-time code is handed
 * to [onCode]. Other hosts and non-HTTPS schemes (including `intent://`) are blocked.
 * The WebView is destroyed when the sign-in screen leaves composition.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun QobuzLoginWebView(
    onCode: (String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnCode = rememberUpdatedState(onCode)
    val currentOnError = rememberUpdatedState(onError)
    val webView = remember {
        var delivered = false
        fun deliverCallback(url: String): Boolean {
            if (!QobuzAuth.isCallbackUrl(url)) return false
            if (delivered) return true
            delivered = true
            val code = QobuzAuth.callbackCode(url)
            if (code != null) currentOnCode.value(code) else currentOnError.value()
            return true
        }
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.userAgentString = DESKTOP_USER_AGENT
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            @Suppress("DEPRECATION")
            settings.saveFormData = false
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url.toString()
                    if (deliverCallback(url)) return true
                    val uri = request.url
                    val scheme = uri.scheme?.lowercase()
                    val host = uri.host?.lowercase().orEmpty()
                    val allowed = scheme == "https" &&
                        (host == "qobuz.com" || host.endsWith(".qobuz.com"))
                    return !allowed
                }

                /** Safety net for clients that load a redirect instead of asking [shouldOverrideUrlLoading]. */
                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    if (url != null && deliverCallback(url)) view.stopLoading()
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (!request.isForMainFrame) return
                    // The callback is stopped on purpose (code already taken) and never an error.
                    if (delivered || QobuzAuth.isCallbackUrl(request.url.toString())) return
                    currentOnError.value()
                }
            }
            loadUrl(QobuzAuth.OAUTH_URL)
        }
    }
    DisposableEffect(webView) {
        onDispose {
            runCatching { webView.stopLoading() }
            runCatching { webView.destroy() }
        }
    }
    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}
