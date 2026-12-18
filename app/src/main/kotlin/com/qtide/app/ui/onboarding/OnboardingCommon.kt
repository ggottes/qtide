package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.SymbolIcon

/** Group label for flat onboarding lists (e.g. INSTALLED / NOT INSTALLED). */
@Composable
internal fun OnboardingSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(top = 20.dp, bottom = 6.dp)
            .semantics { heading() },
    )
}

/** Supporting note on the page background (not a card or banner): small icon + short text. */
@Composable
internal fun OnboardingNote(
    text: String,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_symbol_info,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SymbolIcon(
            iconRes = iconRes,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 18.dp,
            modifier = Modifier.padding(top = 1.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
