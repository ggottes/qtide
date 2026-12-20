package com.qtide.app.util

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** Phone makers whose battery savers kill background apps unless the user exempts them. */
enum class OemVendor(val label: String) {
    XIAOMI("Xiaomi / Redmi / POCO"),
    VIVO("Vivo / iQOO"),
    OPPO("Oppo / Realme / OnePlus"),
    HUAWEI("Huawei / Honor"),
    SAMSUNG("Samsung"),
    MEIZU("Meizu"),
    ASUS("Asus"),
}

/** One OEM autostart / background screen: explicit component or package-scoped action. */
data class OemScreen(
    val pkg: String,
    val cls: String? = null,
    val action: String? = null,
)

/**
 * Background-survival helpers for aggressive OEM battery savers (Xiaomi MIUI/HyperOS, Vivo
 * Funtouch/OriginOS, Oppo ColorOS, Huawei EMUI, Samsung One UI, Meizu, Asus). The pure tables
 * ([vendorOf], [screens]) are plain Kotlin so they are covered by JVM unit tests; the Android
 * helpers resolve the first installed screen and fall back to the standard app-info / battery
 * optimisation pages so nothing ever crashes on an unknown ROM.
 */
object OemBattery {

    /** Maps [Build.MANUFACTURER] / [Build.BRAND] to a known OEM family (null = generic Android). */
    fun vendorOf(manufacturer: String?, brand: String?): OemVendor? {
        val text = "${manufacturer.orEmpty()} ${brand.orEmpty()}".lowercase()
        return when {
            listOf("xiaomi", "redmi", "poco", "blackshark").any { it in text } -> OemVendor.XIAOMI
            listOf("vivo", "iqoo").any { it in text } -> OemVendor.VIVO
            listOf("oppo", "realme", "oneplus", "heytap").any { it in text } -> OemVendor.OPPO
            listOf("huawei", "honor").any { it in text } -> OemVendor.HUAWEI
            "samsung" in text -> OemVendor.SAMSUNG
            "meizu" in text -> OemVendor.MEIZU
            "asus" in text -> OemVendor.ASUS
            else -> null
        }
    }

    /** Known autostart / background screens for [vendor], best first. */
    fun screens(vendor: OemVendor?): List<OemScreen> = when (vendor) {
        OemVendor.XIAOMI -> listOf(
            OemScreen("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            OemScreen("com.miui.securitycenter", action = "miui.intent.action.OP_AUTO_START"),
            OemScreen(
                pkg = "com.miui.securitycenter",
                cls = "com.miui.permcenter.permissions.PermissionsEditorActivity",
                action = "miui.intent.action.APP_PERM_EDITOR",
            ),
        )
        OemVendor.VIVO -> listOf(
            OemScreen("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            OemScreen("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
            OemScreen("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgUpgradeSettings"),
            OemScreen("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        )
        OemVendor.OPPO -> listOf(
            OemScreen("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            OemScreen("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            OemScreen("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            OemScreen("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"),
        )
        OemVendor.HUAWEI -> listOf(
            OemScreen("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            OemScreen("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"),
            OemScreen("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            OemScreen("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        )
        OemVendor.SAMSUNG -> listOf(
            OemScreen("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            OemScreen("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
        )
        OemVendor.MEIZU -> listOf(
            OemScreen("com.meizu.safe", "com.meizu.safe.permission.SmartBGActivity"),
        )
        OemVendor.ASUS -> listOf(
            OemScreen("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity"),
            OemScreen("com.asus.mobilemanager", "com.asus.mobilemanager.MainActivity"),
        )
        null -> emptyList()
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        val pm = context.getSystemService(PowerManager::class.java) ?: return false
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(false)

    fun areNotificationsEnabled(context: Context): Boolean = runCatching {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return true
        nm.areNotificationsEnabled()
    }.getOrDefault(true)

    /** System dialog asking to exempt Qtide from Doze/battery optimisation (needs the manifest permission). */
    fun requestIgnoreBatteryOptimizations(context: Context): Intent =
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )

    /** The system battery-optimisation list (fallback when the direct dialog is unavailable). */
    fun batteryOptimizationSettings(): Intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    fun appDetails(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )

    fun notificationSettings(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    /**
     * Opens the first OEM autostart/background screen installed on this phone. Returns false
     * when the ROM has none of the known screens (caller falls back to [appDetails]).
     */
    fun openAutostart(context: Context, vendor: OemVendor?): Boolean {
        for (spec in screens(vendor)) {
            val intent = Intent().apply {
                if (spec.cls != null) {
                    setComponent(ComponentName(spec.pkg, spec.cls))
                } else {
                    setPackage(spec.pkg)
                }
                spec.action?.let { action = it }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching {
                if (intent.resolveActivity(context.packageManager) == null) return@runCatching false
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return false
    }

    fun startSafely(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    /** Build fingerprint used to reset the "battery setup done" tick after a system update. */
    fun fingerprint(): String = "${Build.FINGERPRINT}/${Build.VERSION.INCREMENTAL}"
}

/** Pure rule for the persisted battery-setup confirmation (reset on ROM/system update). */
object BatterySetup {
    fun isCurrent(storedFingerprint: String?, currentFingerprint: String): Boolean =
        !storedFingerprint.isNullOrBlank() && storedFingerprint == currentFingerprint
}
