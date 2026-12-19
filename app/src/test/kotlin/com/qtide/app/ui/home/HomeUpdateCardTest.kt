package com.qtide.app.ui.home

import com.qtide.app.update.ReleaseAsset
import com.qtide.app.update.UpdateInfo
import com.qtide.app.update.UpdateState
import com.qtide.app.util.CommunityLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home update card state transitions, "Later" dismissal persistence rules and Discord link. */
class HomeUpdateCardTest {

    private fun info(version: String) = UpdateInfo(
        version = version,
        tagName = "v$version",
        notes = "",
        htmlUrl = "https://github.com/ggottes/qtide/releases/tag/v$version",
        apk = ReleaseAsset(name = "qtide_universal.apk", url = "https://example.invalid/a.apk", size = 1L, sha256 = null),
    )

    @Test
    fun nonActionableStatesShowNoCard() {
        assertNull(HomeUpdateCards.model(UpdateState.Idle, null))
        assertNull(HomeUpdateCards.model(UpdateState.Checking, null))
        assertNull(HomeUpdateCards.model(UpdateState.UpToDate("1.4.2", 1L), null))
        assertNull(HomeUpdateCards.model(UpdateState.CheckFailed(1L), null))
    }

    @Test
    fun availableShowsCardWithDownloadAction() {
        val model = HomeUpdateCards.model(UpdateState.Available(info("1.4.2"), 1L), null)
        assertEquals(HomeUpdateKind.AVAILABLE, model?.kind)
        assertEquals("1.4.2", model?.version)
    }

    @Test
    fun downloadingCarriesProgress() {
        val state = UpdateState.Downloading(info("1.4.2"), bytesRead = 512L, totalBytes = 2048L)
        val model = HomeUpdateCards.model(state, null)
        assertEquals(HomeUpdateKind.DOWNLOADING, model?.kind)
        assertEquals(512L, model?.bytesRead)
        assertEquals(2048L, model?.totalBytes)
    }

    @Test
    fun downloadFailedShowsCardWithVersion() {
        val model = HomeUpdateCards.model(UpdateState.DownloadFailed(info("1.4.2")), null)
        assertEquals(HomeUpdateKind.FAILED, model?.kind)
        assertEquals("1.4.2", model?.version)
    }

    @Test
    fun laterHidesAvailableCardForSameVersionOnly() {
        val dismissed = HomeUpdateCards.dismissedVersionAfterLater("1.4.2")
        assertEquals("1.4.2", dismissed)
        assertNull(HomeUpdateCards.model(UpdateState.Available(info("1.4.2"), 1L), dismissed))
        assertNull(HomeUpdateCards.model(UpdateState.DownloadFailed(info("1.4.2")), dismissed))
        // A newer release shows again even though an older version was dismissed.
        val newer = HomeUpdateCards.model(UpdateState.Available(info("1.4.3"), 1L), dismissed)
        assertEquals(HomeUpdateKind.AVAILABLE, newer?.kind)
        assertEquals("1.4.3", newer?.version)
    }

    @Test
    fun completedDownloadIsNeverHiddenByLaterAndShowsInstall() {
        val dismissed = HomeUpdateCards.dismissedVersionAfterLater("1.4.2")
        val model = HomeUpdateCards.model(UpdateState.Downloaded(info("1.4.2"), "/tmp/a.apk"), dismissed)
        assertEquals(HomeUpdateKind.DOWNLOADED, model?.kind)
        // Downloading is also not suppressed while a previous version was dismissed.
        val downloading = HomeUpdateCards.model(UpdateState.Downloading(info("1.4.2"), 1L, 2L), dismissed)
        assertEquals(HomeUpdateKind.DOWNLOADING, downloading?.kind)
    }

    @Test
    fun discordLinkIsTheCommunityInvite() {
        assertEquals("https://discord.gg/5W4s4s4f8m", CommunityLinks.DISCORD_URL)
        assertTrue(CommunityLinks.DISCORD_URL.startsWith("https://discord.gg/"))
    }
}
