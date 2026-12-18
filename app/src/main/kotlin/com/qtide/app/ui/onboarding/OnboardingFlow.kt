package com.qtide.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.data.OnboardingStep
import com.qtide.app.data.TargetApp
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.PageMaxWidth
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.StepProgress
import com.qtide.core.model.Service

/**
 * Onboarding wizard chrome: expressive top bar with the step counter on the right, a thin
 * progress line, animated step content and a persistent footer with the full-width primary
 * action (plus a centered "Skip for now" on optional steps). Step order and the conditional
 * language/sign-in steps come from [com.qtide.app.data.OnboardingPlan].
 */
@Composable
fun OnboardingFlow(
    ui: OnboardingUi,
    canExit: Boolean,
    onExit: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onRescan: () -> Unit,
    onTargetsChange: (Set<TargetApp>) -> Unit,
    onToggleService: (Service, Boolean) -> Unit,
    onStartSignIn: (Service) -> Unit,
    onSkipService: (Service) -> Unit,
    onRefreshPermissions: () -> Unit,
    onJumpTo: (OnboardingStep) -> Unit,
    onFinish: () -> Unit,
    onFinishAnyway: () -> Unit,
) {
    val step = ui.step
    val waiting = ui.finish is OnboardingFinish.Waiting
    val backAction: (() -> Unit)? = when {
        waiting -> null
        ui.plan.previous(step) != null -> onPrevious
        canExit -> onExit
        else -> null
    }
    BackHandler(enabled = backAction != null) { backAction?.invoke() }

    QtideScaffold(
        topBar = {
            Column {
                ExpressiveTopBar(
                    title = stringResource(stepTitleRes(step)),
                    onBack = backAction,
                    actions = {
                        Text(
                            text = stringResource(R.string.onboarding_step_of, ui.stepNumber, ui.stepCount),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .align(Alignment.CenterVertically),
                        )
                    },
                )
                StepProgress(
                    progress = ui.stepNumber.toFloat() / ui.stepCount.toFloat(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
        },
        bottomBar = {
            OnboardingBottomBar(
                ui = ui,
                onNext = onNext,
                onStartSignIn = onStartSignIn,
                onSkipService = onSkipService,
                onFinish = onFinish,
                onFinishAnyway = onFinishAnyway,
            )
        },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            Spacer(Modifier.height(8.dp))
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { width -> width / 8 }) togetherWith
                        fadeOut(tween(120))
                },
                label = "onboardingStep",
            ) { current ->
                when (current) {
                    OnboardingStep.LANGUAGE -> LanguageStep(
                        selectedLanguage = ui.language,
                        onSelectLanguage = onLanguageChange,
                    )
                    OnboardingStep.WELCOME -> WelcomeStep()
                    OnboardingStep.TARGETS -> TargetsStep(
                        ui = ui,
                        onRescan = onRescan,
                        onTargetsChange = onTargetsChange,
                    )
                    OnboardingStep.SERVICES -> ServicesStep(ui = ui, onToggle = onToggleService)
                    OnboardingStep.SIGN_IN -> SignInQueueStep(ui = ui)
                    OnboardingStep.PERMISSIONS -> PermissionsStep(ui = ui, onRefresh = onRefreshPermissions)
                    OnboardingStep.FINISH -> FinishStep(ui = ui, onEditStep = onJumpTo)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun stepTitleRes(step: OnboardingStep): Int = when (step) {
    OnboardingStep.LANGUAGE -> R.string.onboarding_step_language_title
    OnboardingStep.WELCOME -> R.string.onboarding_step_welcome_title
    OnboardingStep.TARGETS -> R.string.onboarding_step_targets_title
    OnboardingStep.SERVICES -> R.string.onboarding_step_services_title
    OnboardingStep.SIGN_IN -> R.string.onboarding_step_signin_title
    OnboardingStep.PERMISSIONS -> R.string.onboarding_step_permissions_title
    OnboardingStep.FINISH -> R.string.onboarding_step_finish_title
}

@Composable
private fun OnboardingBottomBar(
    ui: OnboardingUi,
    onNext: () -> Unit,
    onStartSignIn: (Service) -> Unit,
    onSkipService: (Service) -> Unit,
    onFinish: () -> Unit,
    onFinishAnyway: () -> Unit,
) {
    // While the server starts, the wavy indicator lives in the summary's server card only.
    if (ui.step == OnboardingStep.FINISH && ui.finish is OnboardingFinish.Waiting) return
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            QtideDivider()
            Column(
                modifier = Modifier
                    .widthIn(max = PageMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                when (ui.step) {
                    OnboardingStep.LANGUAGE -> PrimaryButton(R.string.onboarding_continue, onNext)
                    OnboardingStep.WELCOME -> PrimaryButton(R.string.onboarding_start, onNext)
                    OnboardingStep.TARGETS,
                    OnboardingStep.SERVICES,
                    -> {
                        PrimaryButton(R.string.onboarding_next, onNext)
                        SkipForNow(R.string.onboarding_targets_skip, onNext)
                    }

                    OnboardingStep.SIGN_IN -> {
                        val first = ui.plan.signInQueue.firstOrNull()
                        FullWidthButton(
                            text = if (first != null) {
                                stringResource(R.string.onboarding_signin_go, shortServiceName(first))
                            } else {
                                stringResource(R.string.onboarding_next)
                            },
                            onClick = { first?.let(onStartSignIn) },
                            enabled = first != null,
                        )
                        if (first != null) {
                            SkipForNow(R.string.onboarding_signin_skip) { onSkipService(first) }
                        }
                    }

                    OnboardingStep.PERMISSIONS -> PrimaryButton(R.string.onboarding_next, onNext)
                    OnboardingStep.FINISH -> FinishActions(
                        ui = ui,
                        onFinish = onFinish,
                        onFinishAnyway = onFinishAnyway,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(labelRes: Int, onClick: () -> Unit) {
    FullWidthButton(
        text = stringResource(labelRes),
        onClick = onClick,
        variant = ButtonVariant.FILLED,
    )
}

/** Centered muted text button below the primary action on optional steps. */
@Composable
private fun SkipForNow(labelRes: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(
            onClick = onClick,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun FinishActions(
    ui: OnboardingUi,
    onFinish: () -> Unit,
    onFinishAnyway: () -> Unit,
) {
    when (ui.finish) {
        is OnboardingFinish.PortBusy,
        is OnboardingFinish.Error,
        OnboardingFinish.Timeout,
        -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PillButton(
                text = stringResource(R.string.onboarding_finish_anyway),
                onClick = onFinishAnyway,
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.OUTLINE,
            )
            PillButton(
                text = stringResource(R.string.onboarding_finish_retry),
                onClick = onFinish,
                modifier = Modifier.weight(1f),
                variant = ButtonVariant.FILLED,
            )
        }

        else -> PrimaryButton(R.string.onboarding_finish, onFinish)
    }
}
