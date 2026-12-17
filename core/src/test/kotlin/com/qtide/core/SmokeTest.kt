package com.qtide.core

import com.qtide.core.util.QtideVersion
import org.junit.Assert.assertEquals
import org.junit.Test

class SmokeTest {
    @Test
    fun manifestVersionIsNotBlank() {
        assertEquals("0.1.0", QtideVersion.MANIFEST)
    }
}
