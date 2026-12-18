package com.qtide.app.ui.signin

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.TextActionButton

private const val TIDAL_HOST = "link.tidal.com"

/**
 * Tidal sign-in (mockup phone 7). The primary path is the device code: the user taps
 * "Get Tidal code", sees the big user code, opens link.tidal.com through a Custom Tab and
 * the ViewModel polls until the login is approved. A pasted refresh token is the fallback
 * under "Other methods". FLAG_SECURE is on for the whole screen and the token field keeps
 * a collapsed selection.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SignInTidalScreen(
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
    var refreshExpanded by rememberSaveable { mutableStateOf(false) }
    val busy = state is TidalSignInState.Starting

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
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            Spacer(Modifier.height(4.dp))
            SignInBrandHead(
                glyph = BrandGlyph.TIDAL,
                title = stringResource(R.string.signin_tidal_head_title),
                subtitle = stringResource(R.string.signin_tidal_head_subtitle),
            )

            when (val s = state) {
                TidalSignInState.Idle, is TidalSignInState.Done -> {
                    FullWidthButton(
                        text = stringResource(R.string.signin_tidal_get_code),
                        onClick = { viewModel.requestCode(false) },
                        modifier = Modifier.padding(top = 14.dp),
                        enabled = state !is TidalSignInState.Done,
                    )
                }
                TidalSignInState.Starting -> {
                    SignInProgressBlock(
                        stageText = stringResource(R.string.signin_tidal_starting),
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
                is TidalSignInState.Code -> {
                    val login = s.login
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(22.dp),
                            )
                            .padding(start = 14.dp, end = 8.dp, top = 18.dp, bottom = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = login.userCode,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            letterSpacing = 4.sp,
                            lineHeight = 38.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    val instruction = stringResource(R.string.signin_tidal_code_instruction, TIDAL_HOST)
                    val hostIndex = instruction.indexOf(TIDAL_HOST)
                    val styledInstruction = buildAnnotatedString {
                        append(instruction)
                        if (hostIndex >= 0) {
                            addStyle(
                                SpanStyle(fontWeight = FontWeight.SemiBold),
                                hostIndex,
                                hostIndex + TIDAL_HOST.length,
                            )
                        }
                    }
                    Text(
                        text = styledInstruction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FullWidthButton(
                        text = stringResource(R.string.signin_tidal_open),
                        onClick = { openTidal(context, login.link) },
                        iconRes = R.drawable.ic_symbol_open_in_new,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularWavyProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                            )
                            Text(
                                text = stringResource(R.string.signin_tidal_waiting),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextActionButton(
                            text = stringResource(R.string.signin_tidal_cancel),
                            onClick = { viewModel.cancel() },
                        )
                    }
                    TextActionButton(
                        text = stringResource(R.string.signin_tidal_new_code),
                        onClick = { viewModel.requestCode(true) },
                        iconRes = R.drawable.ic_symbol_refresh,
                    )
                }
                is TidalSignInState.Failed -> {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        Text(
                            text = s.message,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                        FullWidthButton(
                            text = stringResource(R.string.signin_tidal_new_code),
                            onClick = { viewModel.requestCode(true) },
                            modifier = Modifier.padding(top = 8.dp),
                            enabled = !busy,
                        )
                    }
                }
            }

            SignInDivider(
                Modifier.padding(top = if (state is TidalSignInState.Code) 4.dp else 16.dp),
            )
            SignInOtherMethodsLabel()

            SignInMethodAccordion(
                title = stringResource(R.string.signin_tidal_refresh_section),
                expanded = refreshExpanded,
                onToggle = { refreshExpanded = !refreshExpanded },
            ) {
                SignInField(
                    value = refreshToken,
                    onValueChange = { next ->
                        refreshToken = next.copy(selection = TextRange(next.text.length))
                    },
                    label = stringResource(R.string.signin_tidal_refresh_label),
                    placeholder = stringResource(R.string.signin_tidal_refresh_placeholder),
                    enabled = !busy,
                    secret = true,
                )
                FullWidthButton(
                    text = stringResource(R.string.signin_tidal_save),
                    onClick = { viewModel.submitRefreshToken(refreshToken.text) },
                    variant = ButtonVariant.TONAL,
                    enabled = !busy && refreshToken.text.isNotBlank(),
                )
            }

            SignInFineText(
                text = stringResource(R.string.signin_tidal_privacy_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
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
