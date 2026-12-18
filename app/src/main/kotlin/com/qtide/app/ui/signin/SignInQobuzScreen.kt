package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideScaffold

/**
 * Qobuz sign-in (mockup phone 4). The single main path opens Qobuz's own login page in the
 * in-app browser frame; pasting a token and the optional app id / secret pair live under the
 * collapsed "Other methods" accordions. Every path shares the same verified finish path.
 */
@Composable
fun SignInQobuzScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onWebSignIn: () -> Unit,
    openTokenOnReturn: Boolean = false,
    onOpenTokenConsumed: (() -> Unit)? = null,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInQobuzViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy = state is QobuzSignInState.Working
    val failed = state as? QobuzSignInState.Failed

    var token by remember { mutableStateOf(TextFieldValue("")) }
    var appPair by remember { mutableStateOf(TextFieldValue("")) }
    var tokenExpanded by rememberSaveable { mutableStateOf(false) }
    var appPairExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state is QobuzSignInState.Done) {
            token = TextFieldValue("")
            appPair = TextFieldValue("")
            onSignedIn()
        }
    }

    LaunchedEffect(openTokenOnReturn) {
        if (openTokenOnReturn) {
            tokenExpanded = true
            onOpenTokenConsumed?.invoke()
        }
    }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_qobuz_title),
                onBack = {
                    viewModel.clearError()
                    onBack()
                },
                eyebrow = eyebrow,
                onSkip = onSkip?.let { skip ->
                    {
                        viewModel.clearError()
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
                glyph = BrandGlyph.QOBUZ,
                title = stringResource(R.string.signin_qobuz_head_title),
                subtitle = stringResource(R.string.signin_qobuz_head_subtitle),
            )

            FullWidthButton(
                text = stringResource(R.string.signin_qobuz_web_title),
                onClick = {
                    viewModel.clearError()
                    onWebSignIn()
                },
                modifier = Modifier.padding(top = 14.dp),
                iconRes = R.drawable.ic_symbol_open_in_new,
                enabled = !busy,
            )

            if (busy) {
                SignInProgressBlock(
                    stageText = stringResource(R.string.signin_qobuz_working),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            if (failed != null) {
                SignInErrorBlock(
                    message = qobuzErrorText(failed.reason),
                    retryText = stringResource(R.string.signin_qobuz_retry),
                    onRetry = { viewModel.clearError() },
                    modifier = Modifier.padding(top = 8.dp),
                    retryEnabled = !busy,
                )
            }

            SignInDivider(Modifier.padding(top = 16.dp))
            SignInOtherMethodsLabel()

            SignInMethodAccordion(
                title = stringResource(R.string.signin_qobuz_token_section),
                expanded = tokenExpanded,
                onToggle = { tokenExpanded = !tokenExpanded },
            ) {
                SignInFineText(
                    text = stringResource(R.string.signin_qobuz_token_hint),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                )
                SignInField(
                    value = token,
                    onValueChange = { token = it },
                    label = stringResource(R.string.signin_qobuz_token_label),
                    placeholder = stringResource(R.string.signin_qobuz_token_placeholder),
                    enabled = !busy,
                    secret = true,
                )
                FullWidthButton(
                    text = stringResource(R.string.signin_qobuz_save),
                    onClick = { viewModel.submitToken(token.text, appPair.text) },
                    variant = ButtonVariant.TONAL,
                    enabled = !busy && token.text.isNotBlank(),
                )
            }

            SignInDivider()

            SignInMethodAccordion(
                title = stringResource(R.string.signin_qobuz_app_pair_section),
                expanded = appPairExpanded,
                onToggle = { appPairExpanded = !appPairExpanded },
            ) {
                SignInFineText(
                    text = stringResource(R.string.signin_qobuz_app_pair_hint),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                )
                SignInField(
                    value = appPair,
                    onValueChange = { appPair = it },
                    label = stringResource(R.string.signin_qobuz_app_pair_label),
                    placeholder = "—",
                    enabled = !busy,
                    secret = true,
                )
            }

            SignInFineText(
                text = stringResource(R.string.signin_qobuz_privacy_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
