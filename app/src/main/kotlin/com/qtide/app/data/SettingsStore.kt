package com.qtide.app.data

import android.content.Context
import android.content.SharedPreferences
import com.qtide.app.util.AppLocale
import com.qtide.core.model.Service
import com.qtide.core.search.ExplicitPolicy
import com.qtide.core.util.AccountLabel
import com.qtide.core.util.Hash
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.SecureRandom

/** Non-secret account label cached after a successful sign-in (cleared on sign-out). */
data class StoredAccount(
    val label: String,
    val plan: String? = null,
    val country: String? = null,
    val qualitySummary: String? = null,
)

/**
 * Persistent app settings (SharedPreferences "qtide_settings"). Secrets never live here —
 * they go to [SecretStore]. The route root `path_key` is generated once and kept forever.
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _revision = MutableStateFlow(0)

    /** Bumped after every write so UI state flows recompute. */
    val revision: StateFlow<Int> = _revision

    private fun edited(block: (SharedPreferences.Editor) -> Unit) {
        val editor = prefs.edit()
        block(editor)
        editor.apply()
        _revision.value = _revision.value + 1
    }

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

    /** Local server port (default 8765); changing it rebinds on the next server restart. */
    var serverPort: Int
        get() = normalizePort(prefs.getInt(KEY_PORT, DEFAULT_PORT))
        set(value) = edited { it.putInt(KEY_PORT, normalizePort(value)) }

    /** Port the server tries first. If it is taken the server moves to the next free port. */
    val port: Int get() = serverPort

    /** Start the local server when the UI opens (default on). */
    var serverAutostart: Boolean
        get() = prefs.getBoolean(KEY_AUTOSTART, true)
        set(value) = edited { it.putBoolean(KEY_AUTOSTART, value) }

    /** Experimental boot receiver flag (default off; wired in a later phase). */
    var serverBoot: Boolean
        get() = prefs.getBoolean(KEY_BOOT, false)
        set(value) = edited { it.putBoolean(KEY_BOOT, value) }

    /**
     * True while the user (or the system) wants the local server running: set on start,
     * cleared on an explicit stop or the idle auto-stop. Sticky restarts, the 15-minute
     * watchdog alarm and the boot/update receiver only bring the server back when it is set.
     */
    var serverShouldRun: Boolean
        get() = prefs.getBoolean(KEY_SERVER_SHOULD_RUN, false)
        set(value) = edited { it.putBoolean(KEY_SERVER_SHOULD_RUN, value) }

    /** Build fingerprint for which the user finished the battery-protection setup (null = not done). */
    var batterySetupFingerprint: String?
        get() = prefs.getString(KEY_BATTERY_SETUP, null)
        set(value) = edited { putOrRemove(it, KEY_BATTERY_SETUP, value) }

    /** Whether the battery setup was confirmed for [fingerprint] (resets after a system update). */
    fun batterySetupDone(fingerprint: String): Boolean =
        com.qtide.app.util.BatterySetup.isCurrent(batterySetupFingerprint, fingerprint)

    var cacheMaxMb: Int
        get() = prefs.getInt(KEY_CACHE_MB, DEFAULT_CACHE_MB).coerceIn(MIN_CACHE_MB, MAX_CACHE_MB)
        set(value) = edited { it.putInt(KEY_CACHE_MB, value.coerceIn(MIN_CACHE_MB, MAX_CACHE_MB)) }

    var cacheMaxFiles: Int
        get() = prefs.getInt(KEY_CACHE_FILES, DEFAULT_CACHE_FILES).coerceIn(MIN_CACHE_FILES, MAX_CACHE_FILES)
        set(value) = edited { it.putInt(KEY_CACHE_FILES, value.coerceIn(MIN_CACHE_FILES, MAX_CACHE_FILES)) }

    var logToFile: Boolean
        get() = prefs.getBoolean(KEY_LOG_TO_FILE, false)
        set(value) = edited { it.putBoolean(KEY_LOG_TO_FILE, value) }

    /** Feature flag for the Phase 8 BitChord addon auth; off by default. */
    var bitchordAuthEnabled: Boolean
        get() = prefs.getBoolean(KEY_BITCHORD_AUTH, false)
        set(value) = edited { it.putBoolean(KEY_BITCHORD_AUTH, value) }

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = edited { it.putBoolean(KEY_ONBOARDING_DONE, value) }

    /** App language: [AppLocale.ENGLISH] (default) or [AppLocale.TURKISH]. */
    var language: String
        get() = AppLocale.sanitize(prefs.getString(AppLocale.PREF_KEY_LANGUAGE, AppLocale.DEFAULT))
        set(value) = edited { it.putString(AppLocale.PREF_KEY_LANGUAGE, AppLocale.sanitize(value)) }

    /** Appearance mode: "system", "light" or "dark". */
    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = edited {
            it.putString(KEY_THEME_MODE, if (value == THEME_LIGHT || value == THEME_DARK) value else THEME_SYSTEM)
        }

    /** Material You wallpaper colors on Android 12+ (on by default). */
    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        set(value) = edited { it.putBoolean(KEY_DYNAMIC_COLOR, value) }

    /** Selected target app checkboxes (Mochy / BitChord / LastWave); any combination may be on. */
    var targetMochy: Boolean
        get() = prefs.getBoolean(KEY_TARGET_MOCHY, false)
        set(value) = edited { it.putBoolean(KEY_TARGET_MOCHY, value) }

    var targetBitchord: Boolean
        get() = prefs.getBoolean(KEY_TARGET_BITCHORD, false)
        set(value) = edited { it.putBoolean(KEY_TARGET_BITCHORD, value) }

    var targetLastWave: Boolean
        get() = prefs.getBoolean(KEY_TARGET_LASTWAVE, false)
        set(value) = edited { it.putBoolean(KEY_TARGET_LASTWAVE, value) }

    /** Service slugs picked in onboarding (non-secret). */
    var servicesWanted: Set<String>
        get() = prefs.getStringSet(KEY_SERVICES_WANTED, emptySet())?.toSet() ?: emptySet()
        set(value) = edited { it.putStringSet(KEY_SERVICES_WANTED, HashSet(value)) }

    /** True once the target-app step has been completed in onboarding. */
    var onboardingTargetsDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_TARGETS_DONE, false)
        set(value) = edited { it.putBoolean(KEY_ONBOARDING_TARGETS_DONE, value) }

    /** True after the user copied a link in Connections or hid the Home setup card. */
    var connectionsOnboarded: Boolean
        get() = prefs.getBoolean(KEY_CONNECTIONS_ONBOARDED, false)
        set(value) = edited { it.putBoolean(KEY_CONNECTIONS_ONBOARDED, value) }

    /** Automatic update check on launch, at most once every 24 hours (default on). */
    var updateAutoCheck: Boolean
        get() = prefs.getBoolean(KEY_UPDATE_AUTO_CHECK, true)
        set(value) = edited { it.putBoolean(KEY_UPDATE_AUTO_CHECK, value) }

    /** Wall-clock millis of the last update check (0 = never checked). */
    var updateLastCheck: Long
        get() = prefs.getLong(KEY_UPDATE_LAST_CHECK, 0L)
        set(value) = edited { it.putLong(KEY_UPDATE_LAST_CHECK, value) }

    /** Version whose Home update banner was dismissed (null = not dismissed). */
    var updateDismissedVersion: String?
        get() = prefs.getString(KEY_UPDATE_DISMISSED, null)
        set(value) = edited { putOrRemove(it, KEY_UPDATE_DISMISSED, value) }

    /** Explicit/clean ordering preference: explicit_first (default), clean_first or any. */
    var explicitPolicy: String
        get() = ExplicitPolicy.fromKey(prefs.getString(KEY_EXPLICIT_POLICY, null)).key
        set(value) = edited { it.putString(KEY_EXPLICIT_POLICY, ExplicitPolicy.fromKey(value).key) }

    /**
     * LAN sharing (plan 1.4.3, default off): when on, the server binds `0.0.0.0` and accepts
     * the device's LAN IP in the Host header; toggling restarts the server service.
     */
    var lanSharingEnabled: Boolean
        get() = prefs.getBoolean(KEY_LAN_SHARING, false)
        set(value) = edited { it.putBoolean(KEY_LAN_SHARING, value) }

    // ---- music (downloads, playback, library) ------------------------------------------

    /** Quality tier requested for downloads: best, hires, lossless, high or low. */
    var downloadQuality: String
        get() = prefs.getString(KEY_DOWNLOAD_QUALITY, MUSIC_BEST) ?: MUSIC_BEST
        set(value) = edited { it.putString(KEY_DOWNLOAD_QUALITY, normalizeMusicQuality(value)) }

    /** Quality tier requested for streaming playback: best, hires, lossless, high or low. */
    var streamQuality: String
        get() = prefs.getString(KEY_STREAM_QUALITY, MUSIC_BEST) ?: MUSIC_BEST
        set(value) = edited { it.putString(KEY_STREAM_QUALITY, normalizeMusicQuality(value)) }

    /** Ask for Dolby Atmos on downloads when the service offers it (default on). */
    var downloadAtmos: Boolean
        get() = prefs.getBoolean(KEY_DOWNLOAD_ATMOS, true)
        set(value) = edited { it.putBoolean(KEY_DOWNLOAD_ATMOS, value) }

    /** File extension used for ALAC downloads: `m4a` (default) or `alac`. */
    var alacExtension: String
        get() = prefs.getString(KEY_ALAC_EXT, "m4a")?.takeIf { it == "alac" || it == "m4a" } ?: "m4a"
        set(value) = edited { it.putString(KEY_ALAC_EXT, if (value == "alac") "alac" else "m4a") }

    /** File extension used for Atmos (E-AC-3) downloads: `m4a` (default) or `eac3`. */
    var atmosExtension: String
        get() = prefs.getString(KEY_ATMOS_EXT, "m4a")?.takeIf { it == "eac3" || it == "m4a" } ?: "m4a"
        set(value) = edited { it.putString(KEY_ATMOS_EXT, if (value == "eac3") "eac3" else "m4a") }

    /** Only download while on an unmetered Wi-Fi network (default off). */
    var downloadWifiOnly: Boolean
        get() = prefs.getBoolean(KEY_DOWNLOAD_WIFI_ONLY, false)
        set(value) = edited { it.putBoolean(KEY_DOWNLOAD_WIFI_ONLY, value) }

    /** User-picked SAF folder for downloads/library (null = app's Music/Qtide folder). */
    var libraryTreeUri: String?
        get() = prefs.getString(KEY_LIBRARY_TREE, null)?.takeIf { it.isNotBlank() }
        set(value) = edited { putOrRemove(it, KEY_LIBRARY_TREE, value) }

    /** Idle auto-stop for the running server (LAN sharing on or off), minutes; 0 = Never (default 30). */
    var idleAutoStopMinutes: Int
        get() = normalizeIdleAutoStopMinutes(prefs.getInt(KEY_IDLE_AUTO_STOP_MINUTES, DEFAULT_IDLE_AUTO_STOP_MINUTES))
        set(value) = edited { it.putInt(KEY_IDLE_AUTO_STOP_MINUTES, normalizeIdleAutoStopMinutes(value)) }

    fun storedAccount(service: Service): StoredAccount? {
        val label = prefs.getString(accountKey(service, "label"), null)?.takeIf { it.isNotBlank() } ?: return null
        return StoredAccount(
            // Labels cached before 1.5.0 still carry the old service name ("Qtide Qobuz ...").
            label = AccountLabel.refreshed(service, label),
            plan = prefs.getString(accountKey(service, "plan"), null),
            country = prefs.getString(accountKey(service, "country"), null),
            qualitySummary = prefs.getString(accountKey(service, "quality"), null),
        )
    }

    fun saveAccount(service: Service, account: StoredAccount) = edited { e ->
        e.putString(accountKey(service, "label"), account.label)
        putOrRemove(e, accountKey(service, "plan"), account.plan)
        putOrRemove(e, accountKey(service, "country"), account.country)
        putOrRemove(e, accountKey(service, "quality"), account.qualitySummary)
    }

    fun clearAccount(service: Service) = edited { e ->
        e.remove(accountKey(service, "label"))
        e.remove(accountKey(service, "plan"))
        e.remove(accountKey(service, "country"))
        e.remove(accountKey(service, "quality"))
    }

    // ---- pending Tidal device login (non-secret, short-lived: keys tidal.pending.*) ----

    /** String pending Tidal values (device code, user code, link); type-safe lookup. */
    fun tidalPending(key: String): String? = prefs.all["$KEY_TIDAL_PENDING$key"] as? String

    /** Numeric pending Tidal values (expiry / last request millis), stored as `Long`. */
    fun tidalPendingLong(key: String): Long? = when (val stored = prefs.all["$KEY_TIDAL_PENDING$key"]) {
        is Long -> stored
        is Int -> stored.toLong()
        is String -> stored.toLongOrNull()
        else -> null
    }

    /** Records when the last `device_authorization` call was made (30 s re-request guard). */
    fun setTidalPendingRequestedAt(at: Long) = edited { e ->
        e.putLong("$KEY_TIDAL_PENDING$TIDAL_REQUESTED_AT", at)
    }

    fun saveTidalPending(
        deviceCode: String,
        userCode: String,
        expiresAt: Long,
        requestedAt: Long,
        link: String?,
    ) = edited { e ->
        e.putString("$KEY_TIDAL_PENDING$TIDAL_DEVICE_CODE", deviceCode)
        e.putString("$KEY_TIDAL_PENDING$TIDAL_USER_CODE", userCode)
        e.putLong("$KEY_TIDAL_PENDING$TIDAL_EXPIRES_AT", expiresAt)
        e.putLong("$KEY_TIDAL_PENDING$TIDAL_REQUESTED_AT", requestedAt)
        if (link.isNullOrBlank()) e.remove("$KEY_TIDAL_PENDING$TIDAL_LINK") else e.putString("$KEY_TIDAL_PENDING$TIDAL_LINK", link)
    }

    fun clearTidalPending() = edited { e ->
        e.remove("$KEY_TIDAL_PENDING$TIDAL_DEVICE_CODE")
        e.remove("$KEY_TIDAL_PENDING$TIDAL_USER_CODE")
        e.remove("$KEY_TIDAL_PENDING$TIDAL_EXPIRES_AT")
        e.remove("$KEY_TIDAL_PENDING$TIDAL_REQUESTED_AT")
        e.remove("$KEY_TIDAL_PENDING$TIDAL_LINK")
    }

    // ---- backup -----------------------------------------------------------------------

    /** Full typed snapshot of every stored preference, used by the encrypted backup export. */
    fun snapshot(): Map<String, Any?> = prefs.all.toMap()

    /**
     * Replaces every preference with [entries] (backup restore), then bumps [revision] so
     * all observing UI state recomputes.
     */
    fun replaceAll(entries: Map<String, Any?>) {
        val editor = prefs.edit().clear()
        for ((key, value) in entries) {
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        editor.commit()
        _revision.value = _revision.value + 1
    }

    private fun putOrRemove(e: SharedPreferences.Editor, key: String, value: String?) {
        if (value.isNullOrBlank()) e.remove(key) else e.putString(key, value)
    }

    private fun accountKey(service: Service, field: String) = "account.${service.slug}.$field"

    companion object {
        const val DEFAULT_PORT: Int = 8765
        const val MIN_PORT: Int = 1024
        const val MAX_PORT: Int = 65535
        const val DEFAULT_CACHE_MB: Int = 500
        const val MIN_CACHE_MB: Int = 100
        const val MAX_CACHE_MB: Int = 2000
        const val DEFAULT_CACHE_FILES: Int = 10
        const val MIN_CACHE_FILES: Int = 5
        const val MAX_CACHE_FILES: Int = 50
        const val DEFAULT_IDLE_AUTO_STOP_MINUTES: Int = 30
        /** Selectable idle auto-stop values in minutes; 0 means Never. */
        val IDLE_AUTO_STOP_OPTIONS: List<Int> = listOf(5, 10, 15, 30, 60, 0)
        const val IDLE_AUTO_STOP_NEVER: Int = 0

        fun normalizePort(value: Int): Int =
            if (value in MIN_PORT..MAX_PORT) value else DEFAULT_PORT

        fun normalizeIdleAutoStopMinutes(value: Int): Int =
            if (value in IDLE_AUTO_STOP_OPTIONS) value else DEFAULT_IDLE_AUTO_STOP_MINUTES

        private const val PREFS = "qtide_settings"
        private const val KEY_PATH = "path_key"
        private const val KEY_AUTOSTART = "server_autostart"
        private const val KEY_PORT = "server_port"
        private const val KEY_BOOT = "server_boot"
        private const val KEY_SERVER_SHOULD_RUN = "server_should_run"
        private const val KEY_BATTERY_SETUP = "battery_setup_fingerprint"
        private const val KEY_CACHE_MB = "cache_max_mb"
        private const val KEY_CACHE_FILES = "cache_max_files"
        private const val KEY_LOG_TO_FILE = "log_to_file"
        private const val KEY_BITCHORD_AUTH = "bitchord_auth_enabled"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_TARGET_MOCHY = "target_mochy"
        private const val KEY_TARGET_BITCHORD = "target_bitchord"
        private const val KEY_TARGET_LASTWAVE = "target_lastwave"
        private const val KEY_SERVICES_WANTED = "services_wanted"
        private const val KEY_ONBOARDING_TARGETS_DONE = "onboarding_targets_done"
        private const val KEY_CONNECTIONS_ONBOARDED = "connections_onboarded"
        private const val KEY_UPDATE_AUTO_CHECK = "update_auto_check"
        private const val KEY_UPDATE_LAST_CHECK = "update_last_check"
        private const val KEY_UPDATE_DISMISSED = "update_dismissed_version"
        private const val KEY_EXPLICIT_POLICY = "explicit_policy"
        private const val KEY_LAN_SHARING = "lan_sharing_enabled"
        private const val KEY_IDLE_AUTO_STOP_MINUTES = "idle_auto_stop_minutes"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
        private const val KEY_TIDAL_PENDING = "tidal.pending."
        const val MUSIC_BEST = "best"
        val MUSIC_QUALITY_OPTIONS: List<String> = listOf("best", "hires", "lossless", "high", "low")
        fun normalizeMusicQuality(value: String): String =
            if (value in MUSIC_QUALITY_OPTIONS) value else MUSIC_BEST
        private const val KEY_DOWNLOAD_QUALITY = "music_download_quality"
        private const val KEY_STREAM_QUALITY = "music_stream_quality"
        private const val KEY_DOWNLOAD_ATMOS = "music_download_atmos"
        private const val KEY_ALAC_EXT = "music_alac_extension"
        private const val KEY_ATMOS_EXT = "music_atmos_extension"
        private const val KEY_DOWNLOAD_WIFI_ONLY = "music_download_wifi_only"
        private const val KEY_LIBRARY_TREE = "music_library_tree_uri"
        const val TIDAL_REQUESTED_AT = "deviceRequestedAt"
        const val TIDAL_DEVICE_CODE = "deviceCode"
        const val TIDAL_USER_CODE = "deviceUserCode"
        const val TIDAL_EXPIRES_AT = "deviceExpiresAt"
        const val TIDAL_LINK = "deviceLink"
        private val VALID_PATH_KEY = Regex("[0-9a-f]{32}")
    }
}
