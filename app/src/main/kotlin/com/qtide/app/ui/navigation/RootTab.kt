package com.qtide.app.ui.navigation

import androidx.annotation.DrawableRes
import com.qtide.app.R

/** The root tabs shown in the floating pill [FloatingNavBar]. */
enum class RootTab(
    val route: String,
    val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    HOME(Routes.HOME, R.string.tab_home, R.drawable.ic_symbol_home),
    LIBRARY(Routes.LIBRARY, R.string.library_title, R.drawable.ic_symbol_library_music),
    SERVICES(Routes.SERVICES, R.string.tab_services, R.drawable.ic_symbol_graphic_eq),
    CONNECTIONS(Routes.CONNECTIONS, R.string.tab_connections, R.drawable.ic_symbol_extension),
}
