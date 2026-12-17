package com.qtide.app.ui.signin

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard

/**
 * Deezer sign-in. Method 1 is the in-app e-mail + password form (posted to
 * connect.deezer.com; the password is never stored or logged). Method 2 is the advanced
 * ARL paste fallback, which shares the same verified finish path in the ViewModel.
 *
 * The screen is FLAG_SECURE, the form view opts out of autofill and both secret fields keep
 * a collapsed selection so nothing can be copied.
 */
@Composable
fun SignInDeezerScreen(
    manual: Boolean,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    viewModel: SignInDeezerViewModel = viewModel(),
) {
    SecureSignInScreen()
    DisableAutofill()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val busy = state is DeezerSignInState.Working
    val failed = state as? DeezerSignInState.Failed

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var arl by remember { mutableStateOf(TextFieldValue("")) }
    var advanced by remember { mutableStateOf(manual) }

    LaunchedEffect(state) {
        if (state is DeezerSignInState.Done) {
            email = ""
            password = TextFieldValue("")
            arl = TextFieldValue("")
            onSignedIn()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        QtideTopBar(
            title = stringResource(R.string.signin_deezer_title),
            onBack = {
                viewModel.cancel()
                onBack()
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = stringResource(R.string.signin_deezer_title)) {
                Text(
                    text = stringResource(R.string.signin_deezer_plan_note),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.signin_deezer_email_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { next ->
                        // Collapsed selection only: long-press never offers "copy".
                        password = next.copy(selection = TextRange(next.text.length))
                    },
                    label = { Text(stringResource(R.string.signin_deezer_password_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.signIn(email, password.text) },
                    enabled = !busy && email.isNotBlank() && password.text.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.signin_deezer_sign_in))
                }
                if (busy) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.signin_deezer_working),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { viewModel.cancel() }) {
                            Text(stringResource(R.string.signin_deezer_cancel), fontSize = 12.sp)
                        }
                    }
                }
                if (failed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = failed.message,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (failed.suggestArl && !advanced) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { advanced = true }, enabled = !busy) {
                            Text(stringResource(R.string.signin_deezer_suggest_arl))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { viewModel.clearError() }, enabled = !busy) {
                        Text(stringResource(R.string.signin_deezer_retry))
                    }
                }
            }

            if (advanced) {
                SectionCard(title = stringResource(R.string.signin_deezer_arl_section)) {
                    Text(
                        text = stringResource(R.string.signin_deezer_arl_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = arl,
                        onValueChange = { next ->
                            arl = next.copy(selection = TextRange(next.text.length))
                        },
                        label = { Text(stringResource(R.string.signin_deezer_arl_label)) },
                        singleLine = false,
                        maxLines = 3,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.submitArl(arl.text) },
                        enabled = !busy && arl.text.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.signin_deezer_arl_save))
                    }
                }
            } else {
                TextButton(onClick = { advanced = true }, enabled = !busy) {
                    Text(stringResource(R.string.signin_deezer_advanced_show))
                }
            }

            Text(
                text = stringResource(R.string.signin_deezer_privacy_note),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Keeps the system autofill service away from the credential fields of a sign-in screen. */
@Composable
internal fun DisableAutofill() {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.importantForAutofill
        view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        onDispose { view.importantForAutofill = previous }
    }
}
