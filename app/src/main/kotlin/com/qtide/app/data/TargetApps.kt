package com.qtide.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

/**
 * The three applications Qtide serves (Mochy, BitChord, LastWave). Package candidates
 * are ordered by preference: release > profileable > debug > benchmark.
 */
enum class TargetApp(val label: String, val packageCandidates: List<String>) {
    MOCHY(
        label = "Mochy",
        packageCandidates = listOf(
            "com.mochy.mochymusic",
            "com.mochy.mochymusic.profileable",
            "com.mochy.mochymusic.debug",
        ),
    ),
    BITCHORD(
        label = "BitChord",
        packageCandidates = listOf(
            "com.music.bitchord",
            "com.music.bitchord.benchmark",
            "com.dev.bitchord",
            "com.dev.bitchord.benchmark",
        ),
    ),
    LASTWAVE(
        label = "LastWave",
        packageCandidates = listOf("com.lastwave.app"),
    ),
    ;

    /** Candidate package names in preference order (convenience for UI summaries). */
    val preferredPackage: String get() = packageCandidates.first()
}

/** A target app found on the device, with its own launcher icon and label. */
data class InstalledTarget(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
)

/**
 * Pure candidate selection: the first preferred package that is installed, or null.
 * Kept free of Android types so it can be unit-tested on the JVM.
 */
fun pickInstalled(candidates: List<String>, availablePackages: Set<String>): String? =
    candidates.firstOrNull { it in availablePackages }

/** Finds installed target-app variants and opens them; manifest `<queries>` limits visibility. */
object TargetApps {
    /** Scans all target apps. Missing apps map to null. */
    fun scan(pm: PackageManager): Map<TargetApp, InstalledTarget?> =
        TargetApp.entries.associateWith { find(pm, it) }

    /** Resolves the preferred installed variant of [target], or null when none is installed. */
    fun find(pm: PackageManager, target: TargetApp): InstalledTarget? {
        val pkg = pickInstalled(target.packageCandidates, installedPackages(pm, target)) ?: return null
        return runCatching {
            val info = pm.getApplicationInfo(pkg, 0)
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: target.label
            val icon = runCatching { pm.getApplicationIcon(info) }.getOrNull()
            InstalledTarget(packageName = pkg, label = label, icon = icon)
        }.getOrNull()
    }

    /** Launch intent for the preferred installed variant, or null when the target is absent. */
    fun opener(pm: PackageManager, target: TargetApp): Intent? {
        val pkg = pickInstalled(target.packageCandidates, installedPackages(pm, target)) ?: return null
        return pm.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun installedPackages(pm: PackageManager, target: TargetApp): Set<String> =
        target.packageCandidates.filter { pkg ->
            runCatching { pm.getApplicationInfo(pkg, 0) }.isSuccess
        }.toSet()
}

/** Launch intent for the preferred installed variant, or null when the target app is absent. */
fun openTargetIntent(context: Context, target: TargetApp): Intent? =
    TargetApps.opener(context.packageManager, target)
