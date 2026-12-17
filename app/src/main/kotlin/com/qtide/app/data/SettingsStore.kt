package com.qtide.app.data

import android.content.Context
import com.qtide.core.util.Hash
import java.security.SecureRandom

/**
 * Persistent app settings (SharedPreferences). Secrets never live here — they go to
 * SecretStore in Phase 2. Phase 1 only needs the stable route root `path_key`.
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 32 hex chars generated once on first access and kept forever (links depend on it). */
    @Synchronized
    fun pathKey(): String {
        val existing = prefs.getString(KEY_PATH, null)
        if (existing != null && VALID_PATH_KEY.matches(existing)) return existing
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val key = Hash.hex(bytes)
        prefs.edit().putString(KEY_PATH, key).commit()
        return key
    }

    /** Port is fixed in v1; changing it would break every saved Mochy/BitChord link. */
    val port: Int get() = DEFAULT_PORT

    companion object {
        const val DEFAULT_PORT: Int = 8765
        private const val PREFS = "qtide_settings"
        private const val KEY_PATH = "path_key"
        private val VALID_PATH_KEY = Regex("[0-9a-f]{32}")
    }
}
