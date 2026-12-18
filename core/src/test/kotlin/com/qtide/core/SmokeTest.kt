package com.qtide.core

import com.qtide.core.util.QtideVersion
import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun manifestVersionIsNotBlank() {
        assertEquals("1.3.2", QtideVersion.MANIFEST)
        assertEquals("Qtide/1.3.2 (Android)", com.qtide.core.net.HttpClient.USER_AGENT)
    }
}
