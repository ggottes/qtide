package com.qtide.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.SymbolIcon

/**
 * Step 2: intro. The brand hero is the only emphasized surface; the value points are flat
 * icon rows and the privacy line is plain supporting text, not a card.
 */
@Composable
fun WelcomeStep(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        EmphasizedCard(
            tone = EmphasizedTone.HERO,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(96.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SymbolIcon(
                            iconRes = R.drawable.ic_symbol_graphic_eq,
                            contentDescription = null,
                            size = 52.dp,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
        Column(
            modifier = Modifier.padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OnboardingTitle(stringResource(R.string.onboarding_welcome_title))
            OnboardingBody(stringResource(R.string.onboarding_welcome_body))
        }
        Column(
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WelcomePoint(
                iconRes = R.drawable.ic_symbol_lock,
                text = stringResource(R.string.onboarding_welcome_point_control),
            )
            WelcomePoint(
                iconRes = R.drawable.ic_symbol_apps,
                text = stringResource(R.string.onboarding_welcome_point_apps),
            )
            WelcomePoint(
                iconRes = R.drawable.ic_symbol_shield,
                text = stringResource(R.string.onboarding_welcome_point_local),
            )
        }
        OnboardingNote(
            text = stringResource(R.string.onboarding_welcome_privacy),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun WelcomePoint(
    @DrawableRes iconRes: Int,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SymbolIcon(
            iconRes = iconRes,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            size = 20.dp,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}
