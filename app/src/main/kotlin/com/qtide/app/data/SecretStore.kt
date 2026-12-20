package com.qtide.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.qtide.core.model.SecretSource
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Names of the encrypted values kept in [SecretStore]; single source is core [SecretSource]. */
object SecretNames {
    const val DEEZER_ARL = SecretSource.DEEZER_ARL
    const val QOBUZ_USER_TOKEN = SecretSource.QOBUZ_USER_TOKEN
    const val QOBUZ_APP_PAIR = SecretSource.QOBUZ_APP_PAIR
    const val TIDAL_REFRESH_TOKEN = SecretSource.TIDAL_REFRESH_TOKEN
    const val AMAZON_CREDENTIALS = SecretSource.AMAZON_CREDENTIALS

    /** Every known secret name, in export order. */
    val ALL: List<String> = listOf(
        DEEZER_ARL,
        QOBUZ_USER_TOKEN,
        QOBUZ_APP_PAIR,
        TIDAL_REFRESH_TOKEN,
        AMAZON_CREDENTIALS,
    )
}

/**
 * Secrets encrypted with an Android Keystore AES-256-GCM key (alias `qtide.secrets.v1`).
 * Stored in SharedPreferences "qtide_secrets" as base64(iv || ciphertext); the key name is
 * bound as AAD so values cannot be swapped between entries. Nothing is ever logged here.
 */
class SecretStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    fun put(name: String, value: String): Boolean {
        val key = keyOrNull() ?: return false
        return try {
            val sealed = AesGcmBox.seal(key, name.toByteArray(Charsets.UTF_8), value.toByteArray(Charsets.UTF_8))
            prefs.edit().putString(name, Base64.encodeToString(sealed, Base64.NO_WRAP)).commit()
        } catch (e: Exception) {
            false
        }
    }

    /** Returns null when absent or undecryptable (key lost / restored backup → re-sign-in required). */
    @Synchronized
    fun get(name: String): String? {
        val stored = prefs.getString(name, null) ?: return null
        val key = keyOrNull() ?: return null
        return try {
            val sealed = Base64.decode(stored, Base64.NO_WRAP)
            String(AesGcmBox.open(key, name.toByteArray(Charsets.UTF_8), sealed), Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    @Synchronized
    fun remove(name: String) {
        prefs.edit().remove(name).commit()
    }

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().commit()
    }

    fun has(name: String): Boolean = prefs.contains(name)

    /** Decrypted values of the present [SecretNames.ALL] entries, for the encrypted backup. */
    @Synchronized
    fun snapshot(): Map<String, String> {
        val values = LinkedHashMap<String, String>()
        for (name in SecretNames.ALL) {
            val value = get(name) ?: continue
            values[name] = value
        }
        return values
    }

    /**
     * Replaces every stored secret with [values] (backup restore). Each value is re-encrypted
     * with this device's Keystore key before anything is written, and the clear+puts are
     * committed in one edit, so a failure leaves the previous secrets untouched.
     */
    @Synchronized
    fun replaceAll(values: Map<String, String>): Boolean {
        val key = keyOrNull() ?: return false
        val editor = prefs.edit().clear()
        for (name in SecretNames.ALL) {
            val value = values[name] ?: continue
            if (value.isEmpty()) continue
            val sealed = try {
                AesGcmBox.seal(key, name.toByteArray(Charsets.UTF_8), value.toByteArray(Charsets.UTF_8))
            } catch (e: Exception) {
                return false
            }
            editor.putString(name, Base64.encodeToString(sealed, Base64.NO_WRAP))
        }
        return editor.commit()
    }

    private fun keyOrNull(): SecretKey? = try {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey) ?: generateKey()
    } catch (e: Exception) {
        null
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val ALIAS = "qtide.secrets.v1"
        private const val PREFS = "qtide_secrets"
    }
}
