package com.qtide.app.ui.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.PageMaxWidth
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.web.DeezerLoginWebView
import com.qtide.app.web.QobuzLoginWebView

/**
 * In-app browser sign-in for Deezer (mockup phone 5): loads Deezer's own login page and
 * hands the captured `arl` cookie to the verified finish path
 * ([SignInDeezerViewModel.submitWebArl]). The WebView and its cookies are cleaned up when
 * the screen leaves composition (success, cancel or back).
 */
@Composable
fun DeezerWebSignInScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    viewModel: SignInDeezerViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val working = state is DeezerSignInState.Working
    val failed = state as? DeezerSignInState.Failed
    var webError by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(state) {
        if (state is DeezerSignInState.Done) onSignedIn()
    }

    val webErrorMessage = stringResource(R.string.signin_deezer_web_error)
    val errorText = when {
        working -> null
        failed != null -> failed.message
        webError -> webErrorMessage
        else -> null
    }
    val errorDetail = if (!working) {
        failed?.let { deezerFailureDetail(it).takeIf { detail -> detail.isNotEmpty() } }
    } else {
        null
    }

    BrowserSignInFrame(
        title = stringResource(R.string.signin_deezer_web_title),
        intro = stringResource(R.string.signin_deezer_web_hint),
        urlPill = stringResource(R.string.signin_deezer_web_url),
        glyph = BrandGlyph.DEEZER,
        hostTitle = stringResource(R.string.signin_deezer_web_host),
        hostBody = stringResource(R.string.signin_deezer_web_body),
        loading = loading,
        onBack = {
            viewModel.cancel()
            onBack()
        },
        workingText = if (working) stringResource(R.string.signin_deezer_web_working) else null,
        errorText = errorText,
        errorDetail = errorDetail,
        retryLabel = stringResource(R.string.signin_deezer_retry),
        dismissLabel = stringResource(R.string.signin_deezer_web_close),
        onRetry = {
            viewModel.clearError()
            webError = false
            loading = true
            reloadKey++
        },
        onDismiss = {
            viewModel.cancel()
            onBack()
        },
    ) { modifier ->
        key(reloadKey) {
            DeezerLoginWebView(
                onArl = { arl ->
                    val current = viewModel.state.value
                    if (current !is DeezerSignInState.Working &&
                        current !is DeezerSignInState.Done &&
                        !webError
                    ) {
                        viewModel.submitWebArl(arl)
                    }
                },
                onError = {
                    loading = false
                    webError = true
                },
                onLoading = { loading = it },
                modifier = modifier,
            )
        }
    }
}

/**
 * In-app browser sign-in for Qobuz (mockup phone 6): same frame as Deezer, loads Qobuz's
 * own login page and hands the captured web player token to
 * [SignInQobuzViewModel.submitWebToken]. When the page fails, "Paste token" returns to the
 * sign-in screen with the token accordion open.
 */
@Composable
fun QobuzWebSignInScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onUseToken: () -> Unit,
    viewModel: SignInQobuzViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val working = state is QobuzSignInState.Working
    val failed = state as? QobuzSignInState.Failed
    var webError by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(state) {
        if (state is QobuzSignInState.Done) onSignedIn()
    }

    val webErrorMessage = stringResource(R.string.signin_qobuz_web_error)
    val errorText = when {
        working -> null
        failed != null -> qobuzErrorText(failed.reason)
        webError -> webErrorMessage
        else -> null
    }

    BrowserSignInFrame(
        title = stringResource(R.string.signin_qobuz_web_title),
        intro = stringResource(R.string.signin_qobuz_web_note),
        urlPill = stringResource(R.string.signin_qobuz_web_url),
        glyph = BrandGlyph.QOBUZ,
        hostTitle = stringResource(R.string.signin_qobuz_web_host),
        hostBody = stringResource(R.string.signin_qobuz_web_body),
        loading = loading,
        onBack = {
            viewModel.clearError()
            onBack()
        },
        workingText = if (working) stringResource(R.string.signin_qobuz_working) else null,
        errorText = errorText,
        retryLabel = stringResource(R.string.signin_qobuz_retry),
        dismissLabel = stringResource(R.string.signin_qobuz_use_token),
        onRetry = {
            viewModel.clearError()
            webError = false
            loading = true
            reloadKey++
        },
        onDismiss = {
            viewModel.clearError()
            onUseToken()
        },
    ) { modifier ->
        key(reloadKey) {
            QobuzLoginWebView(
                onToken = { token ->
                    val current = viewModel.state.value
                    if (current !is QobuzSignInState.Working && current !is QobuzSignInState.Done) {
                        viewModel.submitWebToken(token)
                    }
                },
                onError = {
                    loading = false
                    webError = true
                },
                onLoading = { loading = it },
                modifier = modifier,
            )
        }
    }
}

/** Shared browser frame of phones 5–6: intro, locked URL pill, progress, WebView and overlays. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BrowserSignInFrame(
    title: String,
    intro: String,
    urlPill: String,
    glyph: BrandGlyph,
    hostTitle: String,
    hostBody: String,
    loading: Boolean,
    onBack: () -> Unit,
    workingText: String?,
    errorText: String?,
    retryLabel: String,
    dismissLabel: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    errorDetail: String? = null,
    webContent: @Composable (Modifier) -> Unit,
) {
    QtideScaffold(
        topBar = {
            SignInTopBar(title = title, onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = PageMaxWidth)
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                SignInFineText(
                    text = intro,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
                )
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            UrlPill(urlPill)
                        }
                        if (loading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            BrowserPlaceholder(
                                glyph = glyph,
                                hostTitle = hostTitle,
                                hostBody = hostBody,
                            )
                            webContent(Modifier.fillMaxSize())
                            if (workingText != null) {
                                Surface(
                                    modifier = Modifier.matchParentSize(),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CircularWavyProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = workingText,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (errorText != null) {
                        ErrorPanel(
                            message = errorText,
                            detail = errorDetail,
                            retryLabel = retryLabel,
                            dismissLabel = dismissLabel,
                            onRetry = onRetry,
                            onDismiss = onDismiss,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlPill(text: String) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_symbol_lock),
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BrowserPlaceholder(
    glyph: BrandGlyph,
    hostTitle: String,
    hostBody: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandTile(glyph = glyph, size = 44.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = hostTitle,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = hostBody,
            modifier = Modifier.widthIn(max = 230.dp),
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorPanel(
    message: String,
    detail: String?,
    retryLabel: String,
    dismissLabel: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = message,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.error,
            )
            if (!detail.isNullOrEmpty()) {
                Text(
                    text = detail,
                    modifier = Modifier.padding(top = 2.dp),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextActionButton(text = retryLabel, onClick = onRetry)
                TextActionButton(text = dismissLabel, onClick = onDismiss)
            }
        }
    }
}
