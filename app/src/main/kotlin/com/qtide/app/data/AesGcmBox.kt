package com.qtide.app.data

import java.security.InvalidAlgorithmParameterException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Pure JVM AES-256-GCM sealing used by [SecretStore]: output is `iv(12) || ciphertext+tag(16)`.
 * Kept free of Android imports so it can be unit-tested on the PC.
 *
 * Encryption lets the key provider pick the IV when it supports that: AndroidKeyStore keys use
 * randomized encryption and reject a caller-supplied IV ("Caller-provided IV not permitted"), so
 * the keystore's own `Cipher.iv` is used. Software keys (JVM tests) need an explicit random IV.
 * Decryption always passes the stored IV back, which AndroidKeyStore allows.
 */
object AesGcmBox {
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val random = SecureRandom()

    fun seal(key: SecretKey, aad: ByteArray, plaintext: ByteArray): ByteArray {
        val (cipher, iv) = encryptCipher(key)
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plaintext)
        return iv + ciphertext
    }

    fun open(key: SecretKey, aad: ByteArray, sealed: ByteArray): ByteArray {
        require(sealed.size >= IV_BYTES + TAG_BITS / 8) { "sealed blob too short" }
        val iv = sealed.copyOfRange(0, IV_BYTES)
        val ciphertext = sealed.copyOfRange(IV_BYTES, sealed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    private fun encryptCipher(key: SecretKey): Pair<Cipher, ByteArray> {
        val generated = Cipher.getInstance(TRANSFORMATION)
        try {
            generated.init(Cipher.ENCRYPT_MODE, key)
            val providerIv = generated.iv
            if (providerIv != null && providerIv.isNotEmpty()) return generated to providerIv
        } catch (_: InvalidAlgorithmParameterException) {
            // Software key: fall through and supply a random IV ourselves.
        }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val explicit = Cipher.getInstance(TRANSFORMATION)
        explicit.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return explicit to iv
    }
}
