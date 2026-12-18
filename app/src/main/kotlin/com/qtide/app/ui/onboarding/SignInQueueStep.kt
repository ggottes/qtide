package com.qtide.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.data.OnboardingPlan
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.core.model.Service

/**
 * Step 5 (conditional): the next service to sign in is the single emphasized (primaryContainer)
 * surface; remaining queued services are flat "Up next" rows and finished services are listed
 * with a check icon. The footer holds the full-width "Sign in · <Service>" button and a
 * centered "Skip for now" text button.
 */
@Composable
fun SignInQueueStep(
    ui: OnboardingUi,
    modifier: Modifier = Modifier,
) {
    val summary = ui.plan.summary
    val pending = summary.pendingSignIn
    val current = pending.firstOrNull()
    val schemes = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.onboarding_signin_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.onboarding_signin_body),
            style = MaterialTheme.typography.bodyMedium,
            color = schemes.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(240)) { height -> height / 6 }) togetherWith
                    fadeOut(tween(120))
            },
            label = "signInCurrent",
        ) { active ->
            if (active != null) {
                val position = pending.indexOf(active).coerceAtLeast(0) + 1
                EmphasizedCard(tone = EmphasizedTone.PRIMARY) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandTile(glyph = BrandGlyph.of(active), size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shortServiceName(active),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.sign_in_to_use, shortServiceName(active)),
                                style = MaterialTheme.typography.bodySmall,
                                color = schemes.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.onboarding_signin_position,
                                position,
                                pending.size,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        if (current != null) Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
        ) {
            var hasPrevious = false
            pending.drop(1).forEach { service ->
                if (hasPrevious) HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                hasPrevious = true
                PendingQueueRow(
                    service = service,
                    label = stringResource(R.string.onboarding_signin_up_next),
                )
            }
            summary.signedIn.forEach { service ->
                if (hasPrevious) HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                hasPrevious = true
                StatusLineRow(
                    iconRes = R.drawable.ic_symbol_check_circle,
                    iconTint = schemes.secondary,
                    text = stringResource(
                        R.string.onboarding_signin_signed_in_row,
                        shortServiceName(service),
                    ),
                )
            }
            summary.skipped.forEach { service ->
                if (hasPrevious) HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                hasPrevious = true
                StatusLineRow(
                    iconRes = R.drawable.ic_symbol_close,
                    iconTint = schemes.onSurfaceVariant,
                    text = stringResource(
                        R.string.onboarding_signin_skipped_row,
                        shortServiceName(service),
                    ),
                )
            }
        }
    }
}

@Composable
private fun PendingQueueRow(
    service: Service,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
        Text(
            text = shortServiceName(service),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusLineRow(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SymbolIcon(
            iconRes = iconRes,
            contentDescription = null,
            tint = iconTint,
            size = 20.dp,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

/** "Sign in 1/2 · Deezer" eyebrow shown on the onboarding sign-in screens. */
@Composable
fun signInEyebrow(plan: OnboardingPlan, service: Service): String {
    val active = Service.entries.filter {
        it in plan.wantedServices && (it in plan.signedIn || it in plan.signInQueue)
    }
    val position = active.indexOf(service).let { if (it >= 0) it + 1 else 1 }
    val total = active.size.coerceAtLeast(position)
    return stringResource(
        R.string.signin_eyebrow,
        position,
        total,
        shortServiceName(service),
    )
}
