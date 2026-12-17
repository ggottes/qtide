package com.qtide.app.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Message
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.qtide.app.ui.signin.DeezerWebArl
import java.util.Locale

/**
 * In-app Deezer login page used as the fallback when connect.deezer.com is blocked.
 * JavaScript + DOM storage are on (Deezer's login needs them), file access, mixed content
 * and popup windows are off, and only HTTPS `deezer.com` / `*.deezer.com` loads inside.
 * Every other http(s) link opens in the browser; unknown schemes are dropped.
 *
 * Whenever the page finishes loading or navigates, the `www.deezer.com` cookies are scanned
 * for `arl=<hex>` and the first fresh value is handed to [onArl]. On dispose the WebView is
 * destroyed, its history cleared and Deezer cookies expired — Qobuz cookies are untouched.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DeezerLoginWebView(
    onArl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnArl = rememberUpdatedState(onArl)
    val webView = remember {
        var delivered: String? = null
        fun scanCookies() {
            val cookie = runCatching {
                CookieManager.getInstance().getCookie(DeezerWebArl.COOKIE_URL)
            }.getOrNull()
            val arl = DeezerWebArl.extract(cookie) ?: return
            if (arl == delivered) return
            delivered = arl
            currentOnArl.value(arl)
        }
        WebView(context).apply {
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
                    if (DeezerWebArl.isAllowedDeezerUrl(url)) {
                        scanCookies()
                        return false
                    }
                    openExternally(context, url)
                    return true
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    scanCookies()
                }
            }
            loadUrl(DeezerWebArl.LOGIN_URL)
        }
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

private fun openExternally(context: Context, url: String) {
    if (!DeezerWebArl.isExternalHttpUrl(url)) return
    val scheme = runCatching { Uri.parse(url).scheme?.lowercase(Locale.ROOT) }.getOrNull()
    if (scheme != "https" && scheme != "http") return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser installed: the external link is simply dropped.
    }
}
