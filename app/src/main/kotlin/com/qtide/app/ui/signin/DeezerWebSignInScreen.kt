package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.web.DeezerLoginWebView

/**
 * "Deezer sayfasından giriş yap": loads Deezer's own login page in an in-app WebView and
 * hands the captured `arl` cookie to the same verified finish/store path as the password
 * and manual-ARL methods ([SignInDeezerViewModel.submitWebArl]). The password never reaches
 * app code; the WebView and its Deezer cookies are cleaned up when the screen leaves
 * composition (success, cancel or back).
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
    var captured by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state) {
        if (state is DeezerSignInState.Done) {
            captured = null
            onSignedIn()
        }
    }

    QtideScaffold(
        topBar = {
            QtideTopBar(
                title = stringResource(R.string.signin_deezer_web_title),
                onBack = {
                    viewModel.cancel()
                    onBack()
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
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                    text = stringResource(R.string.signin_deezer_web_hint),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (working) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.signin_deezer_web_working),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (failed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = failed.message,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.clearError()
                                captured?.let { viewModel.submitWebArl(it) }
                            },
                            enabled = !working && captured != null,
                        ) {
                            Text(stringResource(R.string.signin_deezer_retry))
                        }
                        TextButton(
                            onClick = {
                                viewModel.cancel()
                                onBack()
                            },
                        ) {
                            Text(stringResource(R.string.signin_deezer_web_close))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            DeezerLoginWebView(
                onArl = { arl ->
                    val current = viewModel.state.value
                    if (current !is DeezerSignInState.Working && current !is DeezerSignInState.Done) {
                        captured = arl
                        viewModel.submitWebArl(arl)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}
