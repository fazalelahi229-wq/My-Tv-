package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.components.VoiceCommandDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.TopLevelDestination
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.ChannelManagerScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.PakistanTvTheme
import com.example.ui.theme.SignalCyan

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(NavyVoid.toArgb())
        )
        val appContainer = (application as PakistanTvApp).container
        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(appContainer)
            )
            PakistanTvLiveApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun PakistanTvLiveApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val language = uiState.preferences.language
    val strings = remember(language) { stringsFor(language) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showVoiceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isPlayerRoute = currentRoute?.startsWith("player/") == true

    val navigateToTab: (TopLevelDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openChannel: (String) -> Unit = { channelId ->
        viewModel.recordChannelOpened(channelId)
        navController.navigate(AppRoutes.playerRoute(channelId)) {
            launchSingleTop = true
        }
    }

    PakistanTvTheme(language = language) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp && !isPlayerRoute
                val showVoiceFab = !isPlayerRoute && currentRoute != AppRoutes.ROUTE_MANAGER

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (showVoiceFab) {
                            FloatingActionButton(
                                onClick = { showVoiceDialog = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                modifier = Modifier.testTag("voice_command_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = strings.voiceCommandLabel
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!isPlayerRoute && !useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 4.dp
                            ) {
                                TopLevelDestination.entries.forEach { destination ->
                                    val selected = currentRoute == destination.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) {
                                                    destination.selectedIcon
                                                } else {
                                                    destination.unselectedIcon
                                                },
                                                contentDescription = destination.label(strings)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = destination.label(strings),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = SignalCyan,
                                            selectedTextColor = SignalCyan,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${destination.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ) {
                                TopLevelDestination.entries.forEach { destination ->
                                    val selected = currentRoute == destination.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) {
                                                    destination.selectedIcon
                                                } else {
                                                    destination.unselectedIcon
                                                },
                                                contentDescription = destination.label(strings)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = destination.label(strings),
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SignalCyan,
                                            selectedTextColor = SignalCyan,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.ROUTE_HOME,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(AppRoutes.ROUTE_HOME) {
                                    HomeScreen(
                                        uiState = uiState,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSelectCategory = viewModel::selectCategory,
                                        onOpenChannel = { openChannel(it.id) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onRetryNetwork = { viewModel.refreshConnectivity() },
                                        onOpenCategoriesTab = {
                                            navigateToTab(TopLevelDestination.CATEGORIES)
                                        },
                                        onOpenFavoritesTab = {
                                            navigateToTab(TopLevelDestination.FAVORITES)
                                        },
                                        onVoiceCommand = { showVoiceDialog = true }
                                    )
                                }

                                composable(AppRoutes.ROUTE_CATEGORIES) {
                                    CategoriesScreen(
                                        uiState = uiState,
                                        onOpenChannel = { openChannel(it.id) },
                                        onToggleFavorite = viewModel::toggleFavorite
                                    )
                                }

                                composable(AppRoutes.ROUTE_FAVORITES) {
                                    FavoritesScreen(
                                        uiState = uiState,
                                        onOpenChannel = { openChannel(it.id) },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onClearHistory = viewModel::clearWatchHistory
                                    )
                                }

                                composable(AppRoutes.ROUTE_MANAGER) {
                                    ChannelManagerScreen(
                                        uiState = uiState,
                                        onConsumePendingEdit = viewModel::consumePendingEditChannel,
                                        onSaveExisting = viewModel::saveChannelConfig,
                                        onAddCustom = viewModel::addCustomChannel,
                                        onDeleteCustom = viewModel::deleteCustomChannel,
                                        onResetDefault = viewModel::resetDefaultChannel,
                                        onOpenChannel = { openChannel(it.id) },
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                composable(AppRoutes.ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        preferences = uiState.preferences,
                                        onSelectLanguage = viewModel::setLanguage,
                                        onSelectQuality = viewModel::setStreamQuality,
                                        onAutoPlayChange = viewModel::setAutoPlay,
                                        onRememberChannelChange = viewModel::setRememberLastChannel,
                                        onMutedDefaultChange = viewModel::setMuted
                                    )
                                }

                                composable(
                                    route = AppRoutes.ROUTE_PLAYER,
                                    arguments = listOf(
                                        navArgument("channelId") { type = NavType.StringType }
                                    )
                                ) { entry ->
                                    val channelId = entry.arguments?.getString("channelId")
                                    val channel = uiState.channelById(channelId)
                                    val related = remember(uiState.channels, channelId) {
                                        uiState.channels
                                            .filter { it.id != channelId }
                                            .sortedByDescending { it.hasPlayableStream }
                                            .take(10)
                                    }
                                    PlayerScreen(
                                        channel = channel,
                                        relatedChannels = related,
                                        preferences = uiState.preferences,
                                        isOnline = uiState.isOnline,
                                        onBack = { navController.popBackStack() },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onSelectChannel = { next ->
                                            viewModel.recordChannelOpened(next.id)
                                            navController.navigate(AppRoutes.playerRoute(next.id)) {
                                                popUpTo(AppRoutes.ROUTE_PLAYER) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        onConfigureChannel = { target ->
                                            viewModel.requestEditChannelInManager(target.id)
                                            navController.navigate(AppRoutes.ROUTE_MANAGER) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                            }
                                        },
                                        onVolumeChange = viewModel::setVolume,
                                        onMutedChange = viewModel::setMuted,
                                        onQualityChange = viewModel::setStreamQuality,
                                        onRetryConnectivity = viewModel::refreshConnectivity,
                                        onVoiceCommand = { showVoiceDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showVoiceDialog) {
                    VoiceCommandDialog(
                        channels = uiState.channels,
                        language = language,
                        onChannelMatched = { matched ->
                            viewModel.recordChannelOpened(matched.id)
                            if (isPlayerRoute) {
                                navController.navigate(AppRoutes.playerRoute(matched.id)) {
                                    popUpTo(AppRoutes.ROUTE_PLAYER) { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(AppRoutes.playerRoute(matched.id)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBackCommand = if (isPlayerRoute) {
                            { navController.popBackStack() }
                        } else null,
                        onDismiss = { showVoiceDialog = false }
                    )
                }
            }
        }
    }
}
