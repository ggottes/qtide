package com.qtide.app.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class AppleSessionFilesTest {

    @Test
    fun clearSessionRemovesSessionAndTokensButKeepsDeviceIdentity() {
        val dir = Files.createTempDirectory("qtide-apple-session").toFile()
        try {
            val identity = listOf(
                "device.json",
                "device.json.bak-20261218",
                "identity.json",
                "store-identity.json",
                "adi.pb",
                "adi-1A2B3C4D.pb",
            )
            val session = listOf(
                "session.json",
                "store.json",
                "account.json",
                "cookies.txt",
                "adi-nothex.pb",
            )
            for (name in identity + session) {
                dir.resolve(name).writeText("data")
            }
            assertEquals(session.size, AppleSessionFiles.clearSession(dir))

            for (name in identity) {
                assertTrue("$name must be kept", dir.resolve(name).isFile)
            }
            for (name in session) {
                assertFalse("$name must be removed", dir.resolve(name).exists())
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun clearSessionOnMissingDirectoryIsHarmless() {
        val dir = Files.createTempDirectory("qtide-apple-missing").toFile().resolve("absent")
        assertEquals(0, AppleSessionFiles.clearSession(dir))
    }
}
