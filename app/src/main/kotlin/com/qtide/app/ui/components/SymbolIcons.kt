package com.qtide.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qtide.app.R

/** Material Symbols Rounded icon from the bundled `ic_symbol_*` vector set. */
@Composable
fun SymbolIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp,
) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}

/** 48 dp icon button with a localized content description and a long-press tooltip. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QtideIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tooltipState = rememberTooltipState()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(contentDescription) } },
        state = tooltipState,
    ) {
        IconButton(onClick = onClick, modifier = modifier, enabled = enabled) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
            )
        }
    }
}

/** Diagnostics + Settings actions shown on the root tabs' top app bar. */
@Composable
fun RootTopBarActions(
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    QtideIconButton(
        iconRes = R.drawable.ic_symbol_bug_report,
        contentDescription = stringResource(R.string.home_diagnostics_button),
        onClick = onOpenDiagnostics,
    )
    QtideIconButton(
        iconRes = R.drawable.ic_symbol_settings,
        contentDescription = stringResource(R.string.settings_title),
        onClick = onOpenSettings,
    )
}
