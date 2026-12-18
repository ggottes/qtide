package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile

/** Step 0: intro, privacy note and a small brand row; the primary "Get started" sits in the footer. */
@Composable
fun WelcomeStep(modifier: Modifier = Modifier) {
    var privacyOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BrandTile(glyph = BrandGlyph.MOCHY, size = 56.dp)
            BrandTile(glyph = BrandGlyph.BITCHORD, size = 56.dp)
            BrandTile(glyph = BrandGlyph.DEEZER, size = 56.dp)
            BrandTile(glyph = BrandGlyph.QOBUZ, size = 56.dp)
            BrandTile(glyph = BrandGlyph.TIDAL, size = 56.dp)
        }
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WelcomePoint(stringResource(R.string.onboarding_welcome_point_local))
                WelcomePoint(stringResource(R.string.onboarding_welcome_point_control))
                WelcomePoint(stringResource(R.string.onboarding_welcome_point_apps))
            }
        }
        TextButton(onClick = { privacyOpen = true }) {
            Text(stringResource(R.string.settings_privacy_open))
        }
    }

    if (privacyOpen) {
        AlertDialog(
            onDismissRequest = { privacyOpen = false },
            title = { Text(stringResource(R.string.settings_privacy_title)) },
            text = { Text(stringResource(R.string.settings_privacy_body)) },
            confirmButton = {
                TextButton(onClick = { privacyOpen = false }) {
                    Text(stringResource(R.string.signin_deezer_web_close))
                }
            },
        )
    }
}

@Composable
private fun WelcomePoint(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}
