package com.qtide.app.ui.signin

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.SectionCard

/**
 * Tidal sign-in. The primary path is the device code: the user taps "Tidal kodu al",
 * sees the big user code, opens link.tidal.com through a Custom Tab (the code is already
 * in the link when Tidal sent one) and the ViewModel polls until the login is approved.
 * "Gelişmiş: refresh token yapıştır" is the pasted-token fallback. FLAG_SECURE is on for
 * the whole screen and the token field keeps a collapsed selection.
 */
@Composable
fun SignInTidalScreen(
    manual: Boolean,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInTidalViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var refreshToken by remember { mutableStateOf(TextFieldValue("")) }
    var advanced by remember { mutableStateOf(manual) }
    val busy = state is TidalSignInState.Starting
    val failed = state as? TidalSignInState.Failed

    LaunchedEffect(state) {
        if (state is TidalSignInState.Done) {
            refreshToken = TextFieldValue("")
            onSignedIn()
        }
    }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_tidal_title),
                onBack = {
                    viewModel.cancel()
                    onBack()
                },
                eyebrow = eyebrow,
                onSkip = onSkip?.let { skip ->
                    {
                        viewModel.cancel()
                        skip()
                    }
                },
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
            SectionCard(title = stringResource(R.string.signin_tidal_title)) {
                when (val s = state) {
                    TidalSignInState.Idle, is TidalSignInState.Done -> {
                        Text(
                            text = stringResource(R.string.signin_tidal_note),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.requestCode(false) },
                            enabled = state !is TidalSignInState.Done,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.signin_tidal_get_code))
                        }
                    }
                    TidalSignInState.Starting -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.signin_tidal_starting),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is TidalSignInState.Code -> {
                        val login = s.login
                        Text(
                            text = login.userCode,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.signin_tidal_code_instruction),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { openTidal(context, login.link) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.signin_tidal_open))
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.signin_tidal_waiting),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { viewModel.cancel() }) {
                                Text(stringResource(R.string.signin_tidal_cancel), fontSize = 12.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.requestCode(true) }) {
                                Text(stringResource(R.string.signin_tidal_new_code), fontSize = 12.sp)
                            }
                        }
                    }
                    is TidalSignInState.Failed -> {
                        // Failed is rendered below the card content to keep errors in one place.
                    }
                }
                if (failed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = failed.message,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.requestCode(true) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.signin_tidal_new_code))
                    }
                }
            }

            if (advanced) {
                SectionCard(title = stringResource(R.string.signin_tidal_advanced_show)) {
                    OutlinedTextField(
                        value = refreshToken,
                        onValueChange = { next ->
                            refreshToken = next.copy(selection = TextRange(next.text.length))
                        },
                        label = { Text(stringResource(R.string.signin_tidal_refresh_label)) },
                        singleLine = false,
                        maxLines = 3,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.submitRefreshToken(refreshToken.text) },
                        enabled = !busy && refreshToken.text.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.signin_tidal_save))
                    }
                }
            } else {
                TextButton(onClick = { advanced = true }, enabled = !busy) {
                    Text(stringResource(R.string.signin_tidal_advanced_show))
                }
            }

            Text(
                text = stringResource(R.string.signin_tidal_privacy_note),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun openTidal(context: Context, link: String) {
    val uri = link.toUri()
    val customTab = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .build()
    runCatching { customTab.launchUrl(context, uri) }.onFailure {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }
}
