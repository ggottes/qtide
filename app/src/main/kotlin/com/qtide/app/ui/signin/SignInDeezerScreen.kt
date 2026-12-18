package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import com.qtide.core.sources.deezer.DeezerLoginStage

/**
 * Deezer sign-in (mockup phone 3). The single main path opens Deezer's own login page in the
 * in-app browser frame; the e-mail + password form and the ARL paste method live under the
 * collapsed "Other methods" accordions. All paths share the verified finish path. The screen
 * is FLAG_SECURE, the form view opts out of autofill and the secret fields keep a collapsed
 * selection so nothing can be copied.
 */
@Composable
fun SignInDeezerScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onWebSignIn: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInDeezerViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val working = state as? DeezerSignInState.Working
    val failed = state as? DeezerSignInState.Failed
    val busy = working != null
    val webAvailable = remember(context) {
        runCatching {
            context.packageManager.hasSystemFeature("android.software.webview")
        }.getOrDefault(false)
    }

    var email by remember { mutableStateOf(TextFieldValue("")) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var passwordVisible by remember { mutableStateOf(false) }
    var arl by remember { mutableStateOf(TextFieldValue("")) }
    var emailExpanded by rememberSaveable { mutableStateOf(false) }
    var arlExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state is DeezerSignInState.Done) {
            email = TextFieldValue("")
            password = TextFieldValue("")
            passwordVisible = false
            arl = TextFieldValue("")
            onSignedIn()
        }
    }

    LaunchedEffect(failed?.suggestArl) {
        if (failed?.suggestArl == true) arlExpanded = true
    }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_deezer_title),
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
                glyph = BrandGlyph.DEEZER,
                title = stringResource(R.string.signin_deezer_head_title),
                subtitle = stringResource(R.string.signin_deezer_head_subtitle),
            )

            if (webAvailable) {
                FullWidthButton(
                    text = stringResource(R.string.signin_deezer_web_title),
                    onClick = {
                        viewModel.clearError()
                        onWebSignIn()
                    },
                    modifier = Modifier.padding(top = 14.dp),
                    iconRes = R.drawable.ic_symbol_open_in_new,
                    enabled = !busy,
                )
            } else {
                SignInFineText(
                    text = stringResource(R.string.signin_deezer_web_unavailable),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp),
                )
            }

            if (working != null) {
                SignInProgressBlock(
                    stageText = deezerWorkingText(working.stage),
                    modifier = Modifier.padding(top = 10.dp),
                    cancelText = stringResource(R.string.signin_deezer_cancel),
                    onCancel = { viewModel.cancel() },
                )
            }

            if (failed != null) {
                val detail = deezerFailureDetail(failed)
                SignInErrorBlock(
                    message = failed.message,
                    retryText = stringResource(R.string.signin_deezer_retry),
                    onRetry = { viewModel.clearError() },
                    modifier = Modifier.padding(top = 8.dp),
                    detail = detail.takeIf { it.isNotEmpty() },
                    secondary = if (failed.suggestArl) {
                        stringResource(R.string.signin_deezer_suggest_arl)
                    } else {
                        null
                    },
                    retryEnabled = !busy,
                )
            }

            SignInFineText(
                text = stringResource(R.string.signin_deezer_plan_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
            )

            SignInDivider(Modifier.padding(top = 14.dp))
            SignInOtherMethodsLabel()

            SignInMethodAccordion(
                title = stringResource(R.string.signin_deezer_email_section),
                expanded = emailExpanded,
                onToggle = { emailExpanded = !emailExpanded },
            ) {
                SignInField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.signin_deezer_email_label),
                    placeholder = stringResource(R.string.signin_deezer_email_placeholder),
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        autoCorrectEnabled = false,
                        capitalization = KeyboardCapitalization.None,
                    ),
                )
                SignInField(
                    value = password,
                    onValueChange = { next ->
                        // Collapsed selection only: long-press never offers "copy".
                        password = next.copy(selection = TextRange(next.text.length))
                    },
                    label = stringResource(R.string.signin_deezer_password_label),
                    placeholder = stringResource(R.string.signin_deezer_password_placeholder),
                    enabled = !busy,
                    secret = true,
                    visible = passwordVisible,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        capitalization = KeyboardCapitalization.None,
                    ),
                    trailing = {
                        SignInVisibilityToggle(
                            visible = passwordVisible,
                            onToggle = { passwordVisible = !passwordVisible },
                            enabled = !busy,
                        )
                    },
                )
                FullWidthButton(
                    text = stringResource(R.string.signin_deezer_sign_in),
                    onClick = { viewModel.signIn(email.text, password.text) },
                    variant = ButtonVariant.TONAL,
                    enabled = !busy && email.text.isNotBlank() && password.text.isNotEmpty(),
                )
            }

            SignInDivider()

            SignInMethodAccordion(
                title = stringResource(R.string.signin_deezer_arl_section),
                expanded = arlExpanded,
                onToggle = { arlExpanded = !arlExpanded },
            ) {
                SignInFineText(
                    text = stringResource(R.string.signin_deezer_arl_hint),
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                )
                SignInField(
                    value = arl,
                    onValueChange = { next ->
                        arl = next.copy(selection = TextRange(next.text.length))
                    },
                    label = stringResource(R.string.signin_deezer_arl_label),
                    placeholder = stringResource(R.string.signin_deezer_arl_placeholder),
                    enabled = !busy,
                    secret = true,
                )
                FullWidthButton(
                    text = stringResource(R.string.signin_deezer_arl_save),
                    onClick = { viewModel.submitArl(arl.text) },
                    variant = ButtonVariant.TONAL,
                    enabled = !busy && arl.text.isNotBlank(),
                )
            }

            SignInFineText(
                text = stringResource(R.string.signin_deezer_privacy_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun deezerWorkingText(stage: DeezerLoginStage?): String = stringResource(
    when (stage) {
        DeezerLoginStage.AUTH_PAGE -> R.string.signin_deezer_stage_auth_page
        DeezerLoginStage.PASSWORD_CHECK -> R.string.signin_deezer_stage_password_check
        DeezerLoginStage.ARL_FETCH -> R.string.signin_deezer_stage_arl_fetch
        null -> R.string.signin_deezer_working
    },
)

@Composable
private fun deezerStageLabel(stage: DeezerLoginStage): String = stringResource(
    when (stage) {
        DeezerLoginStage.AUTH_PAGE -> R.string.signin_deezer_stage_short_auth_page
        DeezerLoginStage.PASSWORD_CHECK -> R.string.signin_deezer_stage_short_password_check
        DeezerLoginStage.ARL_FETCH -> R.string.signin_deezer_stage_short_arl_fetch
    },
)

/** Small second error line with the stage and/or HTTP code (mockup note: technical detail). */
@Composable
internal fun deezerFailureDetail(failed: DeezerSignInState.Failed): String {
    val stage = failed.stage?.let { deezerStageLabel(it) }
    val code = failed.code?.takeIf { it.isNotBlank() }
    return when {
        stage != null && code != null -> stringResource(R.string.signin_error_detail, stage, code)
        stage != null -> stringResource(R.string.signin_deezer_failure_stage, stage)
        code != null -> stringResource(R.string.signin_deezer_failure_code, code)
        else -> ""
    }
}
