package com.qtide.app.ui.signin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.QtideTopBar

/**
 * Shared top bar of the three sign-in screens. In onboarding mode it adds an eyebrow
 * ("Giriş 1/2 · Deezer") and a "Şimdilik atla" action while keeping the existing bar,
 * back handler and actions unchanged.
 */
@Composable
internal fun SignInTopBar(
    title: String,
    onBack: () -> Unit,
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column {
        QtideTopBar(title = title, onBack = onBack, actions = actions)
        if (eyebrow != null || onSkip != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (eyebrow != null) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (onSkip != null) {
                    TextButton(onClick = onSkip) {
                        Text(stringResource(R.string.signin_skip_for_now))
                    }
                }
            }
        }
    }
}
