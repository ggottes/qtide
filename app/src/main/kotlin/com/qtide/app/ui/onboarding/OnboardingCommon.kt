package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Page heading shared by the onboarding steps (mockup `.ob-title`). */
@Composable
internal fun OnboardingTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 20.sp,
            lineHeight = 25.sp,
            letterSpacing = (-0.1).sp,
            fontWeight = FontWeight.SemiBold,
        ),
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    )
}

/** Explanatory paragraph shared by the onboarding steps (mockup `.ob-body`). */
@Composable
internal fun OnboardingBody(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** Group label for flat onboarding lists (mockup `.ob-label`, e.g. INSTALLED / NOT INSTALLED). */
@Composable
internal fun OnboardingSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 4.dp)
            .alpha(if (muted) 0.75f else 1f)
            .semantics { heading() },
    )
}

/** Supporting note on the page background (mockup `.ob-note`): small muted text, no icon. */
@Composable
internal fun OnboardingNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}
