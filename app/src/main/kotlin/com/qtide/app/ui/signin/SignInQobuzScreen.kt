package com.qtide.app.ui.signin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.web.QobuzLoginWebView
import com.qtide.core.sources.qobuz.QobuzAuth

/**
 * Qobuz sign-in. The default route is a full-screen in-app WebView of Qobuz's own login
 * page; "Tarayıcı yöntemi" (or the manual route) switches to the browser + token paste
 * fallback. Both paths share one ViewModel so a pending state does not leak between them.
 */
@Composable
fun SignInQobuzScreen(
    manual: Boolean,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInQobuzViewModel = viewModel(),
) {
    SecureSignInScreen()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy = state is QobuzSignInState.Working
    val failed = state as? QobuzSignInState.Failed
    var manualMode by remember { mutableStateOf(manual) }

    LaunchedEffect(state) {
        if (state is QobuzSignInState.Done) onSignedIn()
    }

    if (manualMode) {
        ManualTokenContent(
            busy = busy,
            failed = failed,
            onBack = if (!manual) {
                { manualMode = false }
            } else {
                onBack
            },
            onSubmit = { token, appPair -> viewModel.submitToken(token, appPair) },
            onRetry = { viewModel.clearError() },
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
    } else {
        WebLoginContent(
            busy = busy,
            failed = failed,
            onBack = onBack,
            onCode = { code -> viewModel.exchangeCode(code, "") },
            onRetry = { viewModel.clearError() },
            onManual = {
                viewModel.clearError()
                manualMode = true
            },
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
    }
}

@Composable
private fun WebLoginContent(
    busy: Boolean,
    failed: QobuzSignInState.Failed?,
    onBack: () -> Unit,
    onCode: (String) -> Unit,
    onRetry: () -> Unit,
    onManual: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    var webReload by remember { mutableIntStateOf(0) }
    var webError by remember { mutableStateOf(false) }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_qobuz_web_title),
                onBack = onBack,
                eyebrow = eyebrow,
                onSkip = onSkip,
                actions = {
                    TextButton(onClick = onManual, enabled = !busy) {
                        Text(stringResource(R.string.signin_qobuz_use_fallback), fontSize = 13.sp)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            Text(
                text = stringResource(R.string.signin_qobuz_web_note),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                key(webReload) {
                    QobuzLoginWebView(
                        onCode = onCode,
                        onError = { webError = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (busy) {
                    Surface(
                        modifier = Modifier.matchParentSize(),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.signin_qobuz_working),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (webError || failed != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (failed != null) {
                                    qobuzErrorText(failed.reason)
                                } else {
                                    stringResource(R.string.signin_qobuz_web_error)
                                },
                                fontSize = 13.sp,
                                color = if (failed != null) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onRetry()
                                        webError = false
                                        webReload++
                                    },
                                ) {
                                    Text(stringResource(R.string.signin_qobuz_retry))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRetry()
                                        onManual()
                                    },
                                ) {
                                    Text(stringResource(R.string.signin_qobuz_use_fallback))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualTokenContent(
    busy: Boolean,
    failed: QobuzSignInState.Failed?,
    onBack: () -> Unit,
    onSubmit: (String, String) -> Unit,
    onRetry: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var token by remember { mutableStateOf("") }
    var appPair by remember { mutableStateOf("") }
    var advanced by remember { mutableStateOf(false) }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_qobuz_title),
                onBack = onBack,
                eyebrow = eyebrow,
                onSkip = onSkip,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = stringResource(R.string.signin_qobuz_fallback_title)) {
                Text(
                    text = stringResource(R.string.signin_qobuz_fallback_note),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, QobuzAuth.REDIRECT_URL.toUri()),
                            )
                        }
                    },
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.signin_qobuz_open_browser))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text(stringResource(R.string.signin_qobuz_token_label)) },
                    singleLine = false,
                    maxLines = 3,
                    visualTransformation = PasswordVisualTransformation(),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onSubmit(token, appPair) },
                    enabled = !busy && token.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.signin_qobuz_save))
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { advanced = !advanced }) {
                    Text(
                        stringResource(
                            if (advanced) R.string.signin_qobuz_advanced_hide
                            else R.string.signin_qobuz_advanced_show,
                        ),
                    )
                }
                if (advanced) {
                    OutlinedTextField(
                        value = appPair,
                        onValueChange = { appPair = it },
                        label = { Text(stringResource(R.string.signin_qobuz_app_pair_label)) },
                        supportingText = { Text(stringResource(R.string.signin_qobuz_app_pair_hint)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (busy) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.signin_qobuz_working),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (failed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = qobuzErrorText(failed.reason),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.signin_qobuz_retry))
                    }
                }
            }

            Text(
                text = stringResource(R.string.signin_qobuz_privacy_note),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun qobuzErrorText(reason: QobuzSignInError): String = when (reason) {
    QobuzSignInError.EXCHANGE_FAILED -> stringResource(R.string.signin_qobuz_error_exchange)
    QobuzSignInError.TOKEN_REJECTED -> stringResource(R.string.signin_qobuz_error_rejected)
    QobuzSignInError.NETWORK -> stringResource(R.string.signin_qobuz_error_network)
    QobuzSignInError.STORE_FAILED -> stringResource(R.string.signin_qobuz_error_store)
}

/** Keeps the token field off screenshots and the recents thumbnail while sign-in is open. */
@Composable
internal fun SecureSignInScreen() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            val hadFlag =
                window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
            if (!hadFlag) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                if (!hadFlag) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
