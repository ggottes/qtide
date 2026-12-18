package com.qtide.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.qtide.app.R

/** The three root tabs shown in the bottom [ShortNavigationBar]. */
enum class RootTab(
    val route: String,
    val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val selectedIconRes: Int,
) {
    HOME(Routes.HOME, R.string.tab_home, R.drawable.ic_symbol_home, R.drawable.ic_symbol_home_filled),
    SERVICES(
        Routes.SERVICES,
        R.string.tab_services,
        R.drawable.ic_symbol_graphic_eq,
        R.drawable.ic_symbol_graphic_eq_filled,
    ),
    CONNECTIONS(
        Routes.CONNECTIONS,
        R.string.tab_connections,
        R.drawable.ic_symbol_link,
        R.drawable.ic_symbol_link_filled,
    ),
}

/**
 * Material 3 Expressive bottom navigation for the root tabs. Only the three root screens pass
 * this as their `bottomBar`; detail, sign-in, diagnostics, logs and onboarding stay full-height.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QtideBottomBar(
    selected: RootTab,
    onSelect: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // No fillMaxWidth() here: ShortNavigationBar's Surface propagates min constraints and its
    // equal-weight measure policy calls Constraints.constrain(fixed(itemWidth)), which would
    // clamp every item to the full bar width and push all but the first item off-screen.
    ShortNavigationBar(modifier = modifier) {
        for (tab in RootTab.entries) {
            ShortNavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        painter = painterResource(if (tab == selected) tab.selectedIconRes else tab.iconRes),
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
