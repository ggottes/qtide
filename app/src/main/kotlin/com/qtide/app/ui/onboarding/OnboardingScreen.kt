package com.qtide.app.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.util.AppLocale
import com.qtide.core.model.Service

/**
 * Navigation entry of the onboarding wizard. [viewModel] is scoped to the ONBOARDING
 * back-stack entry so the `onboarding/signin/{svc}` route shares the same queue state.
 */
@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    onStartSignIn: (Service) -> Unit,
    onExit: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = viewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    LaunchedEffect(ui.finish) {
        if (ui.finish is OnboardingFinish.Done) onDone()
    }

    OnboardingFlow(
        ui = ui,
        canExit = onExit != null,
        onExit = { onExit?.invoke() },
        onNext = viewModel::next,
        onPrevious = viewModel::previous,
        onLanguageChange = { tag ->
            // The step lives in the SavedStateHandle, so it survives the activity recreation
            // the language switch triggers (immediate on Android 13+, explicit below it).
            viewModel.setLanguage(tag)
            AppLocale.activity(context)?.let { AppLocale.apply(it, tag) }
        },
        onRescan = viewModel::rescanTargets,
        onTargetsChange = viewModel::setTargets,
        onToggleService = viewModel::toggleService,
        onStartSignIn = onStartSignIn,
        onSkipService = { viewModel.onSkipped(it) },
        onRefreshPermissions = viewModel::refreshPermissions,
        onJumpTo = viewModel::jumpTo,
        onFinish = viewModel::finish,
        onFinishAnyway = viewModel::finishAnyway,
    )
}
