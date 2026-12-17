package com.qtide.app.data

import android.content.Context
import android.content.Intent

/** Launch intent for the first visible package variant, or null when the target app is absent. */
fun openTargetIntent(context: Context, target: TargetApp): Intent? {
    val pm = context.packageManager
    for (pkg in target.packageCandidates) {
        val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return null
}

/**
 * The two applications Qtide serves. Package candidates are ordered by preference:
 * release > profileable > debug > benchmark.
 */
enum class TargetApp(val label: String, val packageCandidates: List<String>) {
    MOCHY(
        label = "Mochy",
        packageCandidates = listOf(
            "com.mochyy.mochymusic",
            "com.mochyy.mochymusic.profileable",
            "com.mochyy.mochymusic.debug",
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
}
