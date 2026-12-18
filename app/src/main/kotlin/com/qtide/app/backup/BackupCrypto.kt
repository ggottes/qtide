package com.qtide.app.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Outer JSON envelope of a `.qtidebak` backup file. */
@Serializable
data class BackupEnvelope(
    val format: String = BackupCrypto.FORMAT,
    val version: Int = BackupCrypto.VERSION,
    val kdf: String = BackupCrypto.KDF,
    val iterations: Int = BackupCrypto.ITERATIONS,
    val salt: String = "",
    val iv: String = "",
    val ciphertext: String = "",
)

/** The file is not a Qtide backup or is structurally invalid. */
class BackupFormatException(message: String = "Invalid backup file") : Exception(message)

/** The backup was written by a newer format version than this app supports. */
class BackupVersionException(message: String = "Unsupported backup version") : Exception(message)

/** GCM authentication failed: wrong password or tampered/corrupted ciphertext. */
class BackupDecryptException(message: String = "Wrong password or damaged file", cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Password-based encryption for `.qtidebak` files, pure JVM so it can be unit tested:
 * PBKDF2-HMAC-SHA256 (210 000 iterations, 16-byte salt) derives a 256-bit key; the payload
 * is sealed with AES-256-GCM (12-byte IV, 128-bit tag) and the constant
 * [AAD] `qtide-backup-v1` as additional authenticated data.
 */
object BackupCrypto {
    const val FORMAT = "qtide-backup"
    const val VERSION = 1
    const val KDF = "PBKDF2-HMAC-SHA256"
    const val ITERATIONS = 210_000
    const val AAD = "qtide-backup-v1"
    const val MAX_ENVELOPE_CHARS = 4 * 1024 * 1024

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val MAX_ITERATIONS = 2_000_000
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    /** Encrypts [plaintext] with [password] and returns the sealed envelope. */
    fun encrypt(
        plaintext: ByteArray,
        password: CharArray,
        iterations: Int = ITERATIONS,
        random: SecureRandom = SecureRandom(),
    ): BackupEnvelope {
        require(iterations in 1..MAX_ITERATIONS) { "iterations out of range" }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt, iterations)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(AAD.toByteArray(Charsets.UTF_8))
            val ciphertext = cipher.doFinal(plaintext)
            return BackupEnvelope(
                iterations = iterations,
                salt = encodeBase64(salt),
                iv = encodeBase64(iv),
                ciphertext = encodeBase64(ciphertext),
            )
        } finally {
            key.fill(0)
        }
    }

    /** Decrypts [envelope] with [password]; throws the specific backup exception on failure. */
    fun decrypt(envelope: BackupEnvelope, password: CharArray): ByteArray {
        val (salt, iv) = validateEnvelope(envelope)
        val ciphertext = decodeBase64(envelope.ciphertext)
        val key = deriveKey(password, salt, envelope.iterations)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(AAD.toByteArray(Charsets.UTF_8))
            return cipher.doFinal(ciphertext)
        } catch (e: AEADBadTagException) {
            throw BackupDecryptException(cause = e)
        } catch (e: Exception) {
            throw BackupDecryptException(cause = e)
        } finally {
            key.fill(0)
        }
    }

    /** Serializes the envelope as compact JSON for writing to a `.qtidebak` file. */
    fun encode(envelope: BackupEnvelope): String = json.encodeToString(envelope)

    /** Parses and validates envelope JSON (format, version, KDF, parameter sizes). */
    fun decode(text: String): BackupEnvelope {
        if (text.length > MAX_ENVELOPE_CHARS) throw BackupFormatException()
        val envelope = try {
            json.decodeFromString<BackupEnvelope>(text)
        } catch (e: Exception) {
            throw BackupFormatException()
        }
        validateEnvelope(envelope)
        return envelope
    }

    /** Returns (salt, iv) after validating format, version, KDF, iterations and field sizes. */
    private fun validateEnvelope(envelope: BackupEnvelope): Pair<ByteArray, ByteArray> {
        if (envelope.format != FORMAT) throw BackupFormatException()
        if (envelope.version > VERSION) throw BackupVersionException()
        if (envelope.version != VERSION) throw BackupFormatException()
        if (envelope.kdf != KDF) throw BackupFormatException()
        if (envelope.iterations !in 1..MAX_ITERATIONS) throw BackupFormatException()
        val salt = decodeBase64(envelope.salt)
        if (salt.size != SALT_BYTES) throw BackupFormatException()
        val iv = decodeBase64(envelope.iv)
        if (iv.size != IV_BYTES) throw BackupFormatException()
        val ciphertext = decodeBase64(envelope.ciphertext)
        if (ciphertext.size < TAG_BITS / 8) throw BackupFormatException()
        return salt to iv
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encodeBase64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decodeBase64(text: String): ByteArray = try {
        Base64.getDecoder().decode(text)
    } catch (e: IllegalArgumentException) {
        throw BackupFormatException()
    }
}
