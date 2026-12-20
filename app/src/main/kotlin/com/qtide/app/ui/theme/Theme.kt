package com.qtide.app.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.qtide.app.R

/** Resolved success/running roles for the active light or dark theme (see [SuccessRoles]). */
internal val LocalSuccessRoles = staticCompositionLocalOf { QtideLightSuccess }

/** User-selectable appearance mode stored under `theme_mode`. */
enum class ThemeMode(val key: String, @param:StringRes val labelRes: Int) {
    SYSTEM("system", R.string.theme_mode_system),
    LIGHT("light", R.string.theme_mode_light),
    DARK("dark", R.string.theme_mode_dark),
    ;

    companion object {
        fun fromKey(raw: String?): ThemeMode = entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

/**
 * Material 3 Expressive theme: brand palette (or Android 12+ wallpaper colors when
 * [dynamicColor] is on) with the expressive motion scheme, shapes and type scale.
 * The system bar icon color follows the resolved light/dark mode, not just the system one,
 * so a forced light/dark theme keeps status and navigation icons readable.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QtideTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> QtideDarkColors
        else -> QtideLightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context.findQtideActivity()
        LaunchedEffect(activity, darkTheme) {
            activity?.enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            )
        }
    }

    val successRoles = if (darkTheme) QtideDarkSuccess else QtideLightSuccess
    val brandRoles = remember(colorScheme, darkTheme) { brandRolesMap(colorScheme, darkTheme) }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = QtideShapes,
        typography = QtideTypography,
    ) {
        CompositionLocalProvider(
            LocalSuccessRoles provides successRoles,
            LocalBrandRoles provides brandRoles,
            LocalQtideDark provides darkTheme,
            content = content,
        )
    }
}

private tailrec fun Context.findQtideActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findQtideActivity()
    else -> null
}
