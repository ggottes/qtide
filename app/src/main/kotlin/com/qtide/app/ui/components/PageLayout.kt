package com.qtide.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Page content is capped at 600 dp and centered; bars stay full width. */
val PageMaxWidth = 600.dp

/**
 * Vertically scrollable page column: centered, max 600 dp wide with the 16 dp page gutter.
 * Pass the Scaffold padding / consumeWindowInsets on [modifier].
 */
@Composable
fun CenteredContent(
    modifier: Modifier = Modifier,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .widthIn(max = PageMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            content = content,
        )
    }
}

/**
 * Entrance animation for list/detail rows: fades and slides up 12 dp after a short staggered
 * delay. Only the first six items are staggered.
 */
@Composable
fun StaggeredAppear(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val offsetPx = with(LocalDensity.current) { 12.dp.roundToPx() }
    LaunchedEffect(Unit) {
        if (!visible) {
            delay(35L * index.coerceIn(0, 5))
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { offsetPx },
    ) {
        // AnimatedVisibility lays its content out in a Box, so multiple children must be
        // stacked in a Column here or they would overlap each other.
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}
