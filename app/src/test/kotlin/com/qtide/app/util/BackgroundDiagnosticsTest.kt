package com.qtide.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundDiagnosticsTest {
    @Test
    fun vendorMappingCoversTheAggressiveOems() {
        assertEquals(OemVendor.XIAOMI, OemBattery.vendorOf("Xiaomi", "Redmi"))
        assertEquals(OemVendor.XIAOMI, OemBattery.vendorOf("Xiaomi", "POCO"))
        assertEquals(OemVendor.VIVO, OemBattery.vendorOf("vivo", "iQOO"))
        assertEquals(OemVendor.VIVO, OemBattery.vendorOf("vivo", "vivo"))
        assertEquals(OemVendor.OPPO, OemBattery.vendorOf("OPPO", "realme"))
        assertEquals(OemVendor.OPPO, OemBattery.vendorOf("OnePlus", "OnePlus"))
        assertEquals(OemVendor.HUAWEI, OemBattery.vendorOf("HUAWEI", "HONOR"))
        assertEquals(OemVendor.SAMSUNG, OemBattery.vendorOf("samsung", "samsung"))
        assertEquals(OemVendor.MEIZU, OemBattery.vendorOf("Meizu", "Meizu"))
        assertEquals(OemVendor.ASUS, OemBattery.vendorOf("asus", "asus"))
        assertNull(OemBattery.vendorOf("Google", "google"))
        assertNull(OemBattery.vendorOf(null, null))
    }

    @Test
    fun everyVendorHasAtLeastOneScreenAndGenericHasNone() {
        for (vendor in OemVendor.entries) {
            val screens = OemBattery.screens(vendor)
            assertTrue("$vendor needs a screen", screens.isNotEmpty())
            assertTrue(screens.all { it.pkg.isNotBlank() && (it.cls != null || it.action != null) })
        }
        assertTrue(OemBattery.screens(null).isEmpty())
        // Vivo (Funtouch) uses the iQOO security / vivo permission manager screens.
        assertTrue(OemBattery.screens(OemVendor.VIVO).any { it.pkg == "com.iqoo.secure" })
        assertTrue(OemBattery.screens(OemVendor.VIVO).any { it.pkg == "com.vivo.permissionmanager" })
        // Xiaomi's classic autostart activity comes first.
        assertEquals(
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
            OemBattery.screens(OemVendor.XIAOMI).first().cls,
        )
    }

    @Test
    fun batterySetupConfirmationResetsWhenFingerprintChanges() {
        assertFalse(BatterySetup.isCurrent(null, "fp1"))
        assertFalse(BatterySetup.isCurrent("", "fp1"))
        assertTrue(BatterySetup.isCurrent("fp1", "fp1"))
        assertFalse(BatterySetup.isCurrent("fp1", "fp2"))
    }

    @Test
    fun exitReasonsAreNamedAndMemoryKillsDetected() {
        assertEquals("LOW_MEMORY", ProcessDiagnostics.reasonName(ProcessDiagnostics.REASON_LOW_MEMORY))
        assertEquals("FREEZER", ProcessDiagnostics.reasonName(ProcessDiagnostics.REASON_FREEZER))
        assertEquals("SIGNALED", ProcessDiagnostics.reasonName(ProcessDiagnostics.REASON_SIGNALED))
        assertEquals("USER_STOPPED", ProcessDiagnostics.reasonName(ProcessDiagnostics.REASON_USER_STOPPED))
        assertEquals("REASON_99", ProcessDiagnostics.reasonName(99))

        assertTrue(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_LOW_MEMORY))
        assertTrue(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_EXCESSIVE_RESOURCE_USAGE))
        assertTrue(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_DEPENDENCY_DIED))
        assertFalse(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_USER_STOPPED))
        assertFalse(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_CRASH))
        assertFalse(ProcessDiagnostics.isMemoryKill(ProcessDiagnostics.REASON_ANR))
    }

    @Test
    fun exitRecordLineIsSingleLineAndPlain() {
        val line = ProcessDiagnostics.formatExit(
            ExitRecord(
                timestamp = 1_700_000_000_000L,
                reason = ProcessDiagnostics.REASON_LOW_MEMORY,
                status = 0,
                description = "line1\nline2",
                importance = 400,
                pssKb = 128 * 1024,
                rssKb = 200 * 1024,
                processName = "com.qtide.app",
            ),
        )
        assertTrue(line.contains("reason=LOW_MEMORY"))
        assertTrue(line.contains("status=0"))
        assertTrue(line.contains("pss=128MB"))
        assertTrue(line.contains("rss=200MB"))
        assertTrue(line.contains("importance=400"))
        assertTrue(line.contains("process=com.qtide.app"))
        assertFalse(line.contains("\n"))
    }

    @Test
    fun memorySnapshotLineAndPressure() {
        val ok = MemorySnapshot(
            totalMb = 8000,
            availableMb = 3000,
            thresholdMb = 400,
            lowMemory = false,
            heapUsedMb = 64,
            heapMaxMb = 256,
        )
        assertFalse(ok.underPressure())
        assertEquals(
            "memory total=8000MB available=3000MB threshold=400MB low=false heap=64/256MB",
            ProcessDiagnostics.formatMemory(ok),
        )
        val tight = ok.copy(availableMb = 300, lowMemory = false)
        assertTrue(tight.underPressure())
        val flagged = ok.copy(lowMemory = true)
        assertTrue(flagged.underPressure())
    }
}
