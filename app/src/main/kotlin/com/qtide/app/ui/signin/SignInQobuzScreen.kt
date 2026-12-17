package com.qtide.app.ui.signin

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.web.QobuzLoginWebView
import com.qtide.core.sources.qobuz.QobuzAuth

@Composable
fun SignInQobuzScreen(
    manual: Boolean,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    viewModel: SignInQobuzViewModel = viewModel(),
) {
    SecureSignInScreen()
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var token by remember { mutableStateOf("") }
    var appPair by remember { mutableStateOf("") }
    var advanced by remember { mutableStateOf(false) }
    var webReload by remember { mutableIntStateOf(0) }
    var webError by remember { mutableStateOf(false) }
    val busy = state is QobuzSignInState.Working

    LaunchedEffect(state) {
        if (state is QobuzSignInState.Done) onSignedIn()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        QtideTopBar(
            title = stringResource(R.string.signin_qobuz_title),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!manual) {
                SectionCard(title = stringResource(R.string.signin_qobuz_web_title)) {
                    Text(
                        text = stringResource(R.string.signin_qobuz_web_note),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    key(webReload) {
                        QobuzLoginWebView(
                            onCode = { code -> viewModel.exchangeCode(code, appPair) },
                            onError = { webError = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp),
                        )
                    }
                    if (webError) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.signin_qobuz_web_error),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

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
                            context.startActivity(Intent(Intent.ACTION_VIEW, QobuzAuth.REDIRECT_URL.toUri()))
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
                    onClick = { viewModel.submitToken(token, appPair) },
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
                val failed = state as? QobuzSignInState.Failed
                if (failed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = qobuzErrorText(failed.reason),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.clearError()
                            if (!manual) {
                                webError = false
                                webReload++
                            }
                        },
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
private fun SecureSignInScreen() {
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
