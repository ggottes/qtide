package com.qtide.app.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Edge-to-edge page shell shared by every Qtide screen.
 *
 * The [Scaffold] consumes [WindowInsets.safeDrawing] (status bar, display cutout, navigation
 * bar and the IME) and hands the remaining padding to [content]. Top bars built on Material 3
 * (`TopAppBar`, `MediumFlexibleTopAppBar`, ...) already include the status bar / cutout inset
 * through their own `windowInsets`, and Scaffold uses the measured top bar height instead of
 * the raw inset, so the two never stack. Passing the [PaddingValues] to the page root keeps
 * every title, field, button and snackbar clear of the system bars and the keyboard.
 */
@Composable
fun QtideScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        contentWindowInsets = contentWindowInsets,
        content = content,
    )
}
