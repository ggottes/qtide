package com.qtide.core.util

import com.qtide.core.model.AccountInfo
import com.qtide.core.model.Service
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountLabelTest {

    @Test
    fun joinsServiceAndPresentPartsWithMiddleDot() {
        assertEquals(
            "Qtide Deezer · Ada · Family · TR",
            AccountLabel.format(Service.DEEZER, "Ada", "Family", "TR"),
        )
        assertEquals("Qtide Qobuz · Ada", AccountLabel.format(Service.QOBUZ, "Ada", null, "  "))
        assertEquals("Qtide Tidal", AccountLabel.format(Service.TIDAL, null, "", " "))
        assertEquals("Qtide Tidal · Bağlı", AccountLabel.forAccount(Service.TIDAL, AccountInfo(displayName = "Bağlı")))
    }

    @Test
    fun forAccountSkipsQualitySummaryAndBlankFields() {
        val info = AccountInfo(displayName = " j***@example.com ", plan = " Premium ", country = null, qualitySummary = "FLAC")
        assertEquals("Qtide Deezer · j***@example.com · Premium", info.labelFor(Service.DEEZER))
        assertEquals("Custom", AccountLabel.format("Custom", " ", null))
    }

    @Test
    fun maskEmailHidesLocalPartAndLeavesNonEmails() {
        assertEquals("j***@example.com", AccountLabel.maskEmail("john.doe@example.com"))
        assertEquals("a***@b.co", AccountLabel.maskEmail("  a@b.co "))
        assertEquals("no-email", AccountLabel.maskEmail("no-email"))
        assertEquals("", AccountLabel.maskEmail("  "))
        assertEquals("@example.com", AccountLabel.maskEmail("@example.com"))
    }
}
