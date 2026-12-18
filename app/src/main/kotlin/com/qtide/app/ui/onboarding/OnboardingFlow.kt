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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.data.OnboardingStep
import com.qtide.app.data.TargetApp
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.StepProgress
import com.qtide.core.model.Service

/**
 * Onboarding wizard chrome: expressive top bar with step counter + wavy progress, animated
 * step content and a persistent footer with the primary action. Step order and the
 * conditional sign-in step come from [com.qtide.app.data.OnboardingPlan].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingFlow(
    ui: OnboardingUi,
    canExit: Boolean,
    onExit: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRescan: () -> Unit,
    onTargetsChange: (Set<TargetApp>) -> Unit,
    onToggleService: (Service, Boolean) -> Unit,
    onStartSignIn: (Service) -> Unit,
    onSkipService: (Service) -> Unit,
    onRefreshPermissions: () -> Unit,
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
                    subtitle = stringResource(R.string.onboarding_step_of, ui.stepNumber, ui.stepCount),
                    onBack = backAction,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { width -> width / 8 }) togetherWith
                        fadeOut(tween(120))
                },
                label = "onboardingStep",
            ) { current ->
                when (current) {
                    OnboardingStep.WELCOME -> WelcomeStep()
                    OnboardingStep.TARGETS -> TargetsStep(
                        ui = ui,
                        onRescan = onRescan,
                        onTargetsChange = onTargetsChange,
                        onSkip = onNext,
                    )
                    OnboardingStep.SERVICES -> ServicesStep(ui = ui, onToggle = onToggleService)
                    OnboardingStep.SIGN_IN -> SignInQueueStep(ui = ui)
                    OnboardingStep.PERMISSIONS -> PermissionsStep(ui = ui, onRefresh = onRefreshPermissions)
                    OnboardingStep.FINISH -> FinishStep(ui = ui)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun stepTitleRes(step: OnboardingStep): Int = when (step) {
    OnboardingStep.WELCOME -> R.string.onboarding_step_welcome_title
    OnboardingStep.TARGETS -> R.string.onboarding_step_targets_title
    OnboardingStep.SERVICES -> R.string.onboarding_step_services_title
    OnboardingStep.SIGN_IN -> R.string.onboarding_step_signin_title
    OnboardingStep.PERMISSIONS -> R.string.onboarding_step_permissions_title
    OnboardingStep.FINISH -> R.string.onboarding_step_finish_title
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingBottomBar(
    ui: OnboardingUi,
    onNext: () -> Unit,
    onStartSignIn: (Service) -> Unit,
    onSkipService: (Service) -> Unit,
    onFinish: () -> Unit,
    onFinishAnyway: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            when (ui.step) {
                OnboardingStep.WELCOME -> PrimaryButton(R.string.onboarding_start, onNext)
                OnboardingStep.TARGETS,
                OnboardingStep.SERVICES,
                OnboardingStep.PERMISSIONS,
                -> PrimaryButton(R.string.onboarding_next, onNext)

                OnboardingStep.SIGN_IN -> {
                    val first = ui.plan.signInQueue.firstOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (first != null) {
                            TextButton(onClick = { onSkipService(first) }) {
                                Text(stringResource(R.string.onboarding_signin_skip))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { first?.let(onStartSignIn) },
                            enabled = first != null,
                        ) {
                            Text(
                                if (first != null) {
                                    stringResource(R.string.onboarding_signin_go, shortServiceName(first))
                                } else {
                                    stringResource(R.string.onboarding_next)
                                },
                            )
                        }
                    }
                }

                OnboardingStep.FINISH -> FinishActions(
                    ui = ui,
                    onFinish = onFinish,
                    onFinishAnyway = onFinishAnyway,
                )
            }
        }
    }
}

@Composable
private fun PrimaryButton(labelRes: Int, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(labelRes))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishActions(
    ui: OnboardingUi,
    onFinish: () -> Unit,
    onFinishAnyway: () -> Unit,
) {
    when (ui.finish) {
        OnboardingFinish.Waiting -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            CircularWavyProgressIndicator(modifier = Modifier.size(24.dp))
            Text(
                text = stringResource(R.string.onboarding_finish_waiting),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        is OnboardingFinish.PortBusy,
        is OnboardingFinish.Error,
        OnboardingFinish.Timeout,
        -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(onClick = onFinishAnyway, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.onboarding_finish_anyway))
            }
            Button(onClick = onFinish, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.onboarding_finish_retry))
            }
        }

        else -> PrimaryButton(
            labelRes = if (ui.rerun) R.string.onboarding_finish_rerun else R.string.onboarding_finish,
            onClick = onFinish,
        )
    }
}
