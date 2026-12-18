package com.qtide.app.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class BackupCryptoTest {
    private val payload = "{\"settings\":{\"theme_mode\":\"dark\"}}".toByteArray(Charsets.UTF_8)
    private val password = "correct horse".toCharArray()

    @Test
    fun roundTripThroughEnvelopeJson() {
        val envelope = BackupCrypto.encrypt(payload, password, iterations = 1_000)
        assertEquals(BackupCrypto.FORMAT, envelope.format)
        assertEquals(BackupCrypto.VERSION, envelope.version)
        assertEquals(BackupCrypto.KDF, envelope.kdf)
        assertEquals(1_000, envelope.iterations)

        val text = BackupCrypto.encode(envelope)
        assertTrue(text.contains("\"format\":\"qtide-backup\""))
        assertTrue(text.contains("\"kdf\":\"PBKDF2-HMAC-SHA256\""))

        val decoded = BackupCrypto.decode(text)
        assertArrayEquals(payload, BackupCrypto.decrypt(decoded, password))
    }

    @Test
    fun defaultEnvelopeUses210000IterationsAndFreshSaltAndIv() {
        val first = BackupCrypto.encrypt(payload, password)
        val second = BackupCrypto.encrypt(payload, password)
        assertEquals(210_000, first.iterations)
        assertTrue(first.salt.isNotBlank() && first.iv.isNotBlank())
        assertTrue(first.salt != second.salt)
        assertTrue(first.iv != second.iv)
        assertTrue(first.ciphertext != second.ciphertext)
    }

    @Test
    fun wrongPasswordIsRejectedByGcm() {
        val envelope = BackupCrypto.encrypt(payload, password, iterations = 1_000)
        assertThrows(BackupDecryptException::class.java) {
            BackupCrypto.decrypt(envelope, "wrong horse".toCharArray())
        }
    }

    @Test
    fun tamperedCiphertextIsRejectedByGcm() {
        val envelope = BackupCrypto.encrypt(payload, password, iterations = 1_000)
        val bytes = Base64.getDecoder().decode(envelope.ciphertext)
        bytes[0] = (bytes[0].toInt() xor 0x01).toByte()
        val tampered = envelope.copy(ciphertext = Base64.getEncoder().encodeToString(bytes))
        assertThrows(BackupDecryptException::class.java) {
            BackupCrypto.decrypt(tampered, password)
        }
    }

    @Test
    fun newerVersionIsReportedSeparately() {
        val envelope = BackupCrypto.encrypt(payload, password, iterations = 1_000)
        val text = BackupCrypto.encode(envelope.copy(version = BackupCrypto.VERSION + 1))
        assertThrows(BackupVersionException::class.java) { BackupCrypto.decode(text) }
    }

    @Test
    fun malformedOrForeignFilesAreRejected() {
        assertThrows(BackupFormatException::class.java) { BackupCrypto.decode("not json") }
        assertThrows(BackupFormatException::class.java) { BackupCrypto.decode("{}") }
        val envelope = BackupCrypto.encrypt(payload, password, iterations = 1_000)
        assertThrows(BackupFormatException::class.java) {
            BackupCrypto.decode(BackupCrypto.encode(envelope.copy(format = "other")))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCrypto.decode(BackupCrypto.encode(envelope.copy(kdf = "scrypt")))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCrypto.decode(BackupCrypto.encode(envelope.copy(iterations = 0)))
        }
        assertThrows(BackupFormatException::class.java) {
            BackupCrypto.decode(BackupCrypto.encode(envelope.copy(iv = "AAAA")))
        }
    }

    @Test
    fun backupSettingsRoundTripTheirSharedPreferencesTypes() {
        assertEquals("dark", BackupSetting.of("dark")?.toValue())
        assertEquals(true, BackupSetting.of(true)?.toValue())
        assertEquals(42, BackupSetting.of(42)?.toValue())
        assertEquals(9_000_000_000L, BackupSetting.of(9_000_000_000L)?.toValue())
        assertEquals(setOf("b", "a"), BackupSetting.of(setOf("a", "b"))?.toValue())
        assertEquals(BackupSetting.TYPE_STRING_SET, BackupSetting.of(setOf("a")).let { it?.type })
        assertEquals(null, BackupSetting.of(1.5f))
        assertThrows(BackupFormatException::class.java) { BackupSetting("weird").toValue() }
    }

    @Test
    fun parsedBackupSummaryCountsAccountsAndSettings() {
        val payload = BackupPayload(
            createdAt = 1_700_000_000_000L,
            appVersion = "1.3.0",
            settings = mapOf("theme_mode" to BackupSetting(BackupSetting.TYPE_STRING, value = "dark")),
            accounts = mapOf("deezer" to BackupAccount("user@example.com")),
        )
        val summary = ParsedBackup(payload).summary
        assertEquals(1_700_000_000_000L, summary.createdAt)
        assertEquals("1.3.0", summary.appVersion)
        assertEquals(1, summary.accountCount)
        assertEquals(1, summary.settingCount)
    }
}
