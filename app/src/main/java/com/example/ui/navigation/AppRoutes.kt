package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.i18n.AppStrings

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_CATEGORIES = "categories"
    const val ROUTE_FAVORITES = "favorites"
    const val ROUTE_MANAGER = "manager"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_PLAYER = "player/{channelId}"

    fun playerRoute(channelId: String): String = "player/${Uri.encode(channelId)}"
}

enum class TopLevelDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: (AppStrings) -> String
) {
    HOME(
        route = AppRoutes.ROUTE_HOME,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        label = { it.navHome }
    ),
    CATEGORIES(
        route = AppRoutes.ROUTE_CATEGORIES,
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        label = { it.navCategories }
    ),
    FAVORITES(
        route = AppRoutes.ROUTE_FAVORITES,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        label = { it.navFavorites }
    ),
    MANAGER(
        route = AppRoutes.ROUTE_MANAGER,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        label = { it.navManager }
    ),
    SETTINGS(
        route = AppRoutes.ROUTE_SETTINGS,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        label = { it.navSettings }
    )
}
