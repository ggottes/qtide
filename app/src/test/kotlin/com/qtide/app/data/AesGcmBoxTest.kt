package com.qtide.app.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class AesGcmBoxTest {

    private fun newKey(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Test
    fun sealAndOpenRoundTripWithAad() {
        val key = newKey()
        val aad = "deezer.arl".toByteArray()
        val plain = "test-arl-value-not-a-real-account".toByteArray()
        val sealed = AesGcmBox.seal(key, aad, plain)
        assertFalse(sealed.contentEquals(plain))
        assertArrayEquals(plain, AesGcmBox.open(key, aad, sealed))
    }

    @Test
    fun sameInputProducesDifferentCiphertext() {
        val key = newKey()
        val aad = "qobuz.userToken".toByteArray()
        val plain = "token".toByteArray()
        val a = AesGcmBox.seal(key, aad, plain)
        val b = AesGcmBox.seal(key, aad, plain)
        assertFalse("IV must be random per write", a.contentEquals(b))
        assertArrayEquals(plain, AesGcmBox.open(key, aad, a))
        assertArrayEquals(plain, AesGcmBox.open(key, aad, b))
    }

    @Test
    fun sealedBlobIsTwelveByteIvPlusCiphertextAndTag() {
        val key = newKey()
        val plain = ByteArray(64) { it.toByte() }
        val sealed = AesGcmBox.seal(key, ByteArray(0), plain)
        assertEquals(12 + plain.size + 16, sealed.size)
        assertArrayEquals(plain, AesGcmBox.open(key, ByteArray(0), sealed))
    }

    @Test
    fun wrongAadOrKeyFails() {
        val key = newKey()
        val sealed = AesGcmBox.seal(key, "deezer.arl".toByteArray(), "secret".toByteArray())
        assertThrows(Exception::class.java) {
            AesGcmBox.open(key, "tidal.refreshToken".toByteArray(), sealed)
        }
        assertThrows(Exception::class.java) {
            AesGcmBox.open(newKey(), "deezer.arl".toByteArray(), sealed)
        }
    }

    @Test
    fun truncatedBlobRejected() {
        val key = newKey()
        assertThrows(IllegalArgumentException::class.java) {
            AesGcmBox.open(key, ByteArray(0), ByteArray(5))
        }
    }
}
