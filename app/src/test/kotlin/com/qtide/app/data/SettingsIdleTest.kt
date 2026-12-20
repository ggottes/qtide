package com.qtide.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsIdleTest {
    @Test
    fun idleAutoStopDefaultsTo30MinutesAndAllowsOnlyListedChoices() {
        assertEquals(30, SettingsStore.DEFAULT_IDLE_AUTO_STOP_MINUTES)
        assertEquals(listOf(5, 10, 15, 30, 60, 0), SettingsStore.IDLE_AUTO_STOP_OPTIONS)
        for (m in SettingsStore.IDLE_AUTO_STOP_OPTIONS) {
            assertEquals(m, SettingsStore.normalizeIdleAutoStopMinutes(m))
        }
        // Unknown / corrupted values fall back to the default instead of disabling the stop.
        assertEquals(30, SettingsStore.normalizeIdleAutoStopMinutes(-4))
        assertEquals(30, SettingsStore.normalizeIdleAutoStopMinutes(7))
        assertEquals(30, SettingsStore.normalizeIdleAutoStopMinutes(999))
    }

    @Test
    fun neverIsRepresentedByZero() {
        assertEquals(0, SettingsStore.IDLE_AUTO_STOP_NEVER)
        assertTrue(SettingsStore.IDLE_AUTO_STOP_OPTIONS.contains(SettingsStore.IDLE_AUTO_STOP_NEVER))
        assertFalse(SettingsStore.IDLE_AUTO_STOP_OPTIONS.any { it < 0 })
    }

    @Test
    fun serverPortDefaultsTo8765AndAcceptsOnlyUserPorts() {
        assertEquals(8765, SettingsStore.DEFAULT_PORT)
        assertEquals(1024, SettingsStore.MIN_PORT)
        assertEquals(65535, SettingsStore.MAX_PORT)
        assertEquals(8765, SettingsStore.normalizePort(8765))
        assertEquals(1024, SettingsStore.normalizePort(1024))
        assertEquals(65535, SettingsStore.normalizePort(65535))
        assertEquals(9000, SettingsStore.normalizePort(9000))
        // Out-of-range or corrupted values fall back to the default port.
        assertEquals(8765, SettingsStore.normalizePort(80))
        assertEquals(8765, SettingsStore.normalizePort(1023))
        assertEquals(8765, SettingsStore.normalizePort(65536))
        assertEquals(8765, SettingsStore.normalizePort(-1))
        assertEquals(8765, SettingsStore.normalizePort(0))
    }
}
