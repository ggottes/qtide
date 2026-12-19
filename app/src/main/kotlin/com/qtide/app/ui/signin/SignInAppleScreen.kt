package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideScaffold

/**
 * Apple Music sign-in (no WebView): Apple ID e-mail and password fields, plus a 6-digit
 * two-factor code field that appears only when Apple asks for it. FLAG_SECURE hides the
 * screen from screenshots/recents while it is open, autofill is disabled, and the password
 * and code fields are cleared as soon as sign-in succeeds or the user leaves the screen.
 */
@Composable
fun SignInAppleScreen(
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    viewModel: SignInAppleViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var email by remember { mutableStateOf(TextFieldValue("")) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var code by remember { mutableStateOf(TextFieldValue("")) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val working = state is AppleSignInState.Working
    val needsTwoFactor = SignInAppleViewModel.expectsCode(state)
    val done = state is AppleSignInState.Done
    val editable = !working && !done

    LaunchedEffect(state) {
        if (state is AppleSignInState.Done) {
            password = TextFieldValue("")
            code = TextFieldValue("")
            onSignedIn()
        }
    }

    val leave: (() -> Unit) -> Unit = { next ->
        viewModel.reset()
        password = TextFieldValue("")
        code = TextFieldValue("")
        next()
    }

    QtideScaffold(
        topBar = {
            SignInTopBar(
                title = stringResource(R.string.signin_apple_title),
                onBack = { leave(onBack) },
                eyebrow = eyebrow,
                onSkip = onSkip?.let { skip -> { leave(skip) } },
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
                glyph = BrandGlyph.APPLE,
                title = stringResource(R.string.signin_apple_head_title),
                subtitle = stringResource(R.string.signin_apple_head_subtitle),
            )

            Column(modifier = Modifier.padding(top = 14.dp)) {
                SignInField(
                    value = email,
                    onValueChange = { next -> email = next.copy(selection = TextRange(next.text.length)) },
                    label = stringResource(R.string.signin_apple_email_label),
                    placeholder = stringResource(R.string.signin_apple_email_placeholder),
                    enabled = editable,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )
                SignInField(
                    value = password,
                    onValueChange = { next -> password = next.copy(selection = TextRange(next.text.length)) },
                    label = stringResource(R.string.signin_apple_password_label),
                    placeholder = stringResource(R.string.signin_apple_password_placeholder),
                    enabled = editable,
                    secret = true,
                    visible = passwordVisible,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (needsTwoFactor) ImeAction.Next else ImeAction.Done,
                    ),
                    trailing = {
                        SignInVisibilityToggle(
                            visible = passwordVisible,
                            onToggle = { passwordVisible = !passwordVisible },
                            enabled = editable,
                        )
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )

                if (needsTwoFactor) {
                    SignInField(
                        value = code,
                        onValueChange = { next ->
                            val digits = next.text.filter { it.isDigit() }.take(SignInAppleViewModel.CODE_LENGTH)
                            code = TextFieldValue(digits, TextRange(digits.length))
                        },
                        label = stringResource(R.string.signin_apple_code_label),
                        placeholder = stringResource(R.string.signin_apple_code_placeholder),
                        enabled = editable,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.signin_apple_code_hint),
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val current = state
                if (current is AppleSignInState.Working) {
                    SignInProgressBlock(
                        stageText = stringResource(
                            if (current.verifyingCode) {
                                R.string.signin_apple_verifying_code
                            } else {
                                R.string.signin_apple_working
                            },
                        ),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                } else if (current is AppleSignInState.Failed) {
                    Text(
                        text = stringResource(current.messageRes),
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                val ready = email.text.isNotBlank() && password.text.isNotEmpty() &&
                    (!needsTwoFactor || code.text.length == SignInAppleViewModel.CODE_LENGTH)
                FullWidthButton(
                    text = stringResource(
                        if (needsTwoFactor) R.string.signin_apple_verify else R.string.signin_apple_sign_in,
                    ),
                    onClick = { viewModel.submit(email.text, password.text, code.text) },
                    modifier = Modifier.padding(top = 14.dp),
                    enabled = editable && ready,
                    loading = working,
                )
            }

            SignInFineText(
                text = stringResource(R.string.signin_apple_privacy_note),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp),
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
