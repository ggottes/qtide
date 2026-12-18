package com.qtide.app.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.qtide.app.R

/**
 * Material 3 Expressive top app bar for the root tabs: a flexible title that collapses while
 * the page scrolls ([scrollBehavior]). Pass [large] for top-level tab titles. The default
 * window insets keep the title below the status bar and display cutout.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    large: Boolean = false,
) {
    val titleContent: @Composable () -> Unit = { Text(title) }
    val subtitleContent: (@Composable () -> Unit)? = subtitle?.let { value -> { Text(value) } }
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        }
    }
    // Pass navigationIcon only when there is a back action so the title stays flush left on
    // first steps (no reserved 48 dp slot).
    if (large) {
        if (onBack != null) {
            LargeFlexibleTopAppBar(
                title = titleContent,
                modifier = modifier,
                subtitle = subtitleContent,
                navigationIcon = navigationIcon,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        } else {
            LargeFlexibleTopAppBar(
                title = titleContent,
                modifier = modifier,
                subtitle = subtitleContent,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        }
    } else {
        if (onBack != null) {
            MediumFlexibleTopAppBar(
                title = titleContent,
                modifier = modifier,
                subtitle = subtitleContent,
                navigationIcon = navigationIcon,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        } else {
            MediumFlexibleTopAppBar(
                title = titleContent,
                modifier = modifier,
                subtitle = subtitleContent,
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        }
    }
}
