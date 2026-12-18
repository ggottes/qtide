package com.qtide.app.data

import com.qtide.core.model.Service

/** Ordered steps of the onboarding wizard. */
enum class OnboardingStep {
    LANGUAGE,
    WELCOME,
    TARGETS,
    SERVICES,
    SIGN_IN,
    PERMISSIONS,
    FINISH,
}

/** Structured summary shown on the final step; the UI maps each field to localized text. */
data class OnboardingSummary(
    val targets: List<TargetApp>,
    val services: List<Service>,
    val signedIn: List<Service>,
    val pendingSignIn: List<Service>,
    val skipped: List<Service>,
    val notificationsGranted: Boolean,
    val batteryExempt: Boolean,
)

/**
 * Pure onboarding state machine (no Android types): derives the visible steps, the sign-in
 * queue and the summary from the current selections. [OnboardingStep.SIGN_IN] only appears
 * while [signInQueue] is not empty and [OnboardingStep.LANGUAGE] is skipped when onboarding
 * is re-run from Settings (the language is changed in Settings), so the counter is 6/7 steps
 * on a fresh install and 5/6 on a re-run.
 */
data class OnboardingPlan(
    val installed: Set<TargetApp> = emptySet(),
    val selectedTargets: Set<TargetApp> = emptySet(),
    val signedIn: Set<Service> = emptySet(),
    val wantedServices: Set<Service> = emptySet(),
    val skippedServices: Set<Service> = emptySet(),
    val notificationsGranted: Boolean = false,
    val batteryExempt: Boolean = false,
    val showLanguage: Boolean = true,
) {
    /** Services the user wants that are not connected yet and not skipped, in tab order. */
    val signInQueue: List<Service> = Service.entries.filter {
        it in wantedServices && it !in signedIn && it !in skippedServices
    }

    /** Visible steps in order; LANGUAGE and SIGN_IN are conditional. */
    val steps: List<OnboardingStep> = buildList {
        if (showLanguage) add(OnboardingStep.LANGUAGE)
        add(OnboardingStep.WELCOME)
        add(OnboardingStep.TARGETS)
        add(OnboardingStep.SERVICES)
        if (signInQueue.isNotEmpty()) add(OnboardingStep.SIGN_IN)
        add(OnboardingStep.PERMISSIONS)
        add(OnboardingStep.FINISH)
    }

    /** Next visible step after [step], or null on the last step. */
    fun next(step: OnboardingStep): OnboardingStep? {
        val index = steps.indexOf(step)
        return if (index < 0) null else steps.getOrNull(index + 1)
    }

    /** Previous visible step before [step], or null on the first step. */
    fun previous(step: OnboardingStep): OnboardingStep? {
        val index = steps.indexOf(step)
        return if (index <= 0) null else steps.getOrNull(index - 1)
    }

    /** The step to land on when [step] disappeared from [steps] (e.g. the queue emptied). */
    fun nearest(step: OnboardingStep): OnboardingStep =
        if (step in steps) step else steps.lastOrNull { it.ordinal <= step.ordinal } ?: steps.first()

    val summary: OnboardingSummary = OnboardingSummary(
        targets = TargetApp.entries.filter { it in selectedTargets },
        services = Service.entries.filter { it in wantedServices },
        signedIn = Service.entries.filter { it in signedIn },
        pendingSignIn = signInQueue,
        skipped = Service.entries.filter { it in skippedServices && it in wantedServices && it !in signedIn },
        notificationsGranted = notificationsGranted,
        batteryExempt = batteryExempt,
    )
}
