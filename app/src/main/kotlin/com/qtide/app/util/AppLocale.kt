package com.qtide.app.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * In-app language ("en" default, "tr" optional). The choice lives in the app's settings
 * preferences so it can be read from `attachBaseContext` before any container exists, and is
 * applied on the activity, service and application contexts so every string resource follows
 * it regardless of the system language. Android 13+ also mirrors the choice to the system
 * per-app locale so the OS language picker stays in sync.
 */
object AppLocale {
    const val ENGLISH = "en"
    const val TURKISH = "tr"
    const val DEFAULT = ENGLISH

    /** Keys shared with [com.qtide.app.data.SettingsStore]. */
    const val PREFS_NAME = "qtide_settings"
    const val PREF_KEY_LANGUAGE = "language"

    /** Only English and Turkish are supported; anything else falls back to English. */
    fun sanitize(raw: String?): String = when {
        raw == null -> DEFAULT
        raw.equals(TURKISH, ignoreCase = true) || raw.startsWith("tr", ignoreCase = true) -> TURKISH
        else -> ENGLISH
    }

    /** Saved language tag ("en" or "tr"), read straight from preferences. */
    fun saved(context: Context): String = sanitize(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_KEY_LANGUAGE, DEFAULT),
    )

    private fun hasSaved(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).contains(PREF_KEY_LANGUAGE)

    /** Persists [tag] and applies it to the system per-app locale on Android 13+. */
    fun set(context: Context, tag: String) {
        val app = context.applicationContext
        val value = sanitize(tag)
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEY_LANGUAGE, value)
            .apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val manager = app.getSystemService(LocaleManager::class.java)
                manager.applicationLocales = LocaleList.forLanguageTags(value)
            }
        }
    }

    /**
     * Changes the language from an [activity]. Android 13+ recreates the activity when the
     * per-app locale changes; older versions are recreated here. Compose state survives the
     * recreation through saved instance state (the onboarding step lives in SavedStateHandle).
     */
    fun apply(activity: Activity, tag: String) {
        val value = sanitize(tag)
        val previous = saved(activity)
        set(activity, value)
        if (value == previous) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // Pre-Android 13 there is no per-app locale; recreate so the wrapped context reloads.
            activity.recreate()
        }
    }

    /**
     * Forces the saved language onto the running app even when the preference was already
     * replaced (backup restore): on Android 13+ this updates the per-app locale, below it
     * recreates the activity.
     */
    fun reapply(activity: Activity, tag: String) {
        set(activity, sanitize(tag))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity.recreate()
    }

    /** Walks [ContextWrapper]s from [context] to the hosting [Activity], or null outside one. */
    tailrec fun activity(context: Context): Activity? = when (context) {
        is Activity -> context
        is android.content.ContextWrapper -> activity(context.baseContext)
        else -> null
    }

    /** First launch starts in English regardless of the system language (Android 13+ locale). */
    fun ensureDefault(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSaved(context)) {
            set(context, DEFAULT)
        }
    }

    /** Returns a context whose resources and layout direction use the saved language. */
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(saved(base))
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
