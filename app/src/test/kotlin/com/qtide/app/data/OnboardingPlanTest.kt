package com.qtide.app.data

import com.qtide.core.model.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPlanTest {
    private val stepsWithoutSignIn = listOf(
        OnboardingStep.LANGUAGE,
        OnboardingStep.WELCOME,
        OnboardingStep.TARGETS,
        OnboardingStep.SERVICES,
        OnboardingStep.PERMISSIONS,
        OnboardingStep.FINISH,
    )

    @Test
    fun noWantedServicesHasNoSignInStep() {
        val plan = OnboardingPlan()
        assertEquals(stepsWithoutSignIn, plan.steps)
        assertEquals(6, plan.steps.size)
        assertEquals(emptyList<Service>(), plan.signInQueue)
        assertEquals(OnboardingStep.PERMISSIONS, plan.next(OnboardingStep.SERVICES))
    }

    @Test
    fun languageIsAlwaysTheFirstStepOnFreshInstall() {
        val plan = OnboardingPlan()
        assertEquals(OnboardingStep.LANGUAGE, plan.steps.first())
        assertEquals(OnboardingStep.LANGUAGE, plan.previous(OnboardingStep.WELCOME))
        assertEquals(OnboardingStep.WELCOME, plan.next(OnboardingStep.LANGUAGE))
        assertNull(plan.previous(OnboardingStep.LANGUAGE))
    }

    @Test
    fun rerunSkipsLanguageStep() {
        val plan = OnboardingPlan(showLanguage = false)
        assertEquals(stepsWithoutSignIn.drop(1), plan.steps)
        assertEquals(5, plan.steps.size)
        assertEquals(OnboardingStep.WELCOME, plan.steps.first())
        assertNull(plan.previous(OnboardingStep.WELCOME))
    }

    @Test
    fun wantedServicesEnterQueueInServiceOrder() {
        val plan = OnboardingPlan(wantedServices = setOf(Service.TIDAL, Service.DEEZER))
        assertEquals(listOf(Service.DEEZER, Service.TIDAL), plan.signInQueue)
        assertEquals(
            listOf(
                OnboardingStep.LANGUAGE,
                OnboardingStep.WELCOME,
                OnboardingStep.TARGETS,
                OnboardingStep.SERVICES,
                OnboardingStep.SIGN_IN,
                OnboardingStep.PERMISSIONS,
                OnboardingStep.FINISH,
            ),
            plan.steps,
        )
        assertEquals(7, plan.steps.size)
    }

    @Test
    fun alreadySignedInServiceStaysOutOfQueue() {
        val plan = OnboardingPlan(
            wantedServices = setOf(Service.DEEZER, Service.QOBUZ),
            signedIn = setOf(Service.DEEZER),
        )
        assertEquals(listOf(Service.QOBUZ), plan.signInQueue)
        assertEquals(OnboardingStep.SIGN_IN, plan.next(OnboardingStep.SERVICES))
    }

    @Test
    fun skippingRemovesServiceFromQueue() {
        val plan = OnboardingPlan(
            wantedServices = setOf(Service.DEEZER, Service.QOBUZ),
            skippedServices = setOf(Service.DEEZER),
        )
        assertEquals(listOf(Service.QOBUZ), plan.signInQueue)
        assertTrue(OnboardingStep.SIGN_IN in plan.steps)
        assertEquals(OnboardingStep.PERMISSIONS, plan.next(OnboardingStep.SIGN_IN))
    }

    @Test
    fun skippingEveryQueuedServiceDropsSignInStep() {
        val plan = OnboardingPlan(
            wantedServices = setOf(Service.DEEZER),
            skippedServices = setOf(Service.DEEZER),
        )
        assertEquals(stepsWithoutSignIn, plan.steps)
        assertEquals(OnboardingStep.PERMISSIONS, plan.next(OnboardingStep.SERVICES))
        assertEquals(OnboardingStep.FINISH, plan.next(OnboardingStep.PERMISSIONS))
        assertNull(plan.next(OnboardingStep.FINISH))
    }

    @Test
    fun rerunWithAllConnectedSkipsLanguageAndSignInSteps() {
        val plan = OnboardingPlan(
            wantedServices = Service.entries.toSet(),
            signedIn = Service.entries.toSet(),
            showLanguage = false,
        )
        assertEquals(stepsWithoutSignIn.drop(1), plan.steps)
        assertEquals(emptyList<Service>(), plan.signInQueue)
    }

    @Test
    fun noTargetsSelectedStillReachesPermissions() {
        val plan = OnboardingPlan(installed = emptySet(), selectedTargets = emptySet())
        assertEquals(OnboardingStep.TARGETS, plan.next(OnboardingStep.WELCOME))
        assertEquals(OnboardingStep.SERVICES, plan.next(OnboardingStep.TARGETS))
        assertEquals(OnboardingStep.PERMISSIONS, plan.next(OnboardingStep.SERVICES))
        assertEquals(OnboardingStep.PERMISSIONS, plan.previous(OnboardingStep.FINISH))
        assertEquals(OnboardingStep.LANGUAGE, plan.previous(OnboardingStep.WELCOME))
        assertNull(plan.previous(OnboardingStep.LANGUAGE))
        assertFalse(OnboardingStep.SIGN_IN in plan.steps)
    }

    @Test
    fun previousWalksBackThroughConditionalSteps() {
        val plan = OnboardingPlan(wantedServices = setOf(Service.QOBUZ))
        assertEquals(OnboardingStep.SIGN_IN, plan.previous(OnboardingStep.PERMISSIONS))
        assertEquals(OnboardingStep.SERVICES, plan.previous(OnboardingStep.SIGN_IN))
        assertEquals(OnboardingStep.FINISH, plan.next(OnboardingStep.PERMISSIONS))
        assertNull(plan.next(OnboardingStep.FINISH))
    }

    @Test
    fun nearestFallsBackWhenSignInStepDisappears() {
        val plan = OnboardingPlan(wantedServices = setOf(Service.DEEZER), signedIn = setOf(Service.DEEZER))
        assertEquals(OnboardingStep.SERVICES, plan.nearest(OnboardingStep.SIGN_IN))
        assertEquals(OnboardingStep.TARGETS, plan.nearest(OnboardingStep.TARGETS))
    }

    @Test
    fun nearestFallsBackToWelcomeWhenLanguageIsHiddenOnRerun() {
        val plan = OnboardingPlan(showLanguage = false)
        assertEquals(OnboardingStep.WELCOME, plan.nearest(OnboardingStep.LANGUAGE))
    }

    @Test
    fun summaryListsTargetsServicesAndPendingQueueInOrder() {
        val plan = OnboardingPlan(
            installed = setOf(TargetApp.MOCHY),
            selectedTargets = setOf(TargetApp.BITCHORD, TargetApp.MOCHY),
            wantedServices = setOf(Service.TIDAL, Service.DEEZER, Service.QOBUZ),
            signedIn = setOf(Service.DEEZER),
            skippedServices = setOf(Service.QOBUZ),
            notificationsGranted = true,
            batteryExempt = false,
        )
        val summary = plan.summary
        assertEquals(listOf(TargetApp.MOCHY, TargetApp.BITCHORD), summary.targets)
        assertEquals(listOf(Service.DEEZER, Service.QOBUZ, Service.TIDAL), summary.services)
        assertEquals(listOf(Service.DEEZER), summary.signedIn)
        assertEquals(listOf(Service.TIDAL), summary.pendingSignIn)
        assertEquals(listOf(Service.QOBUZ), summary.skipped)
        assertTrue(summary.notificationsGranted)
        assertFalse(summary.batteryExempt)
    }

    @Test
    fun summaryTreatsSignedInSkippedOverlapAsSignedIn() {
        val plan = OnboardingPlan(
            wantedServices = setOf(Service.DEEZER),
            signedIn = setOf(Service.DEEZER),
            skippedServices = setOf(Service.DEEZER),
        )
        assertEquals(listOf(Service.DEEZER), plan.summary.signedIn)
        assertEquals(emptyList<Service>(), plan.summary.skipped)
    }
}
