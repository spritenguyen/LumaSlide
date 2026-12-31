package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.MainViewModel
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.MotionScreen
import com.example.ui.screens.SchedulePowerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.LumaSlideTheme
import com.example.wallpaper.WallpaperSystemHelper

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_ALBUMS = "albums"
private const val ROUTE_ALBUM_DETAIL = "album_detail/{albumId}"
private const val ROUTE_MOTION = "motion"
private const val ROUTE_POWER = "power"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = ROUTE_STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.Wallpaper,
        unselectedIcon = Icons.Outlined.Wallpaper,
        testTag = "nav_studio"
    ),
    TopLevelDestination(
        route = ROUTE_ALBUMS,
        labelRes = R.string.nav_albums,
        selectedIcon = Icons.Rounded.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_albums"
    ),
    TopLevelDestination(
        route = ROUTE_MOTION,
        labelRes = R.string.nav_motion,
        selectedIcon = Icons.Rounded.AutoAwesomeMotion,
        unselectedIcon = Icons.Outlined.AutoAwesomeMotion,
        testTag = "nav_motion"
    ),
    TopLevelDestination(
        route = ROUTE_POWER,
        labelRes = R.string.nav_power,
        selectedIcon = Icons.Rounded.BatterySaver,
        unselectedIcon = Icons.Outlined.BatterySaver,
        testTag = "nav_power"
    )
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application as LumaSlideApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumaSlideTheme {
                LumaSlideRootApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LumaSlideRootApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemStatus()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearMessage()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_STUDIO
    val isDetailRoute = currentRoute.startsWith("album_detail/")

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val noPickerError = stringResource(R.string.error_no_live_wallpaper_picker)
    val launchLiveWallpaperPicker: () -> Unit = {
        runCatching {
            val intent = WallpaperSystemHelper.buildLiveWallpaperIntent(context)
            context.startActivity(intent)
        }.onFailure {
            viewModel.postMessage(noPickerError)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && !isDetailRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route ||
                                (dest.route == ROUTE_ALBUMS && isDetailRoute)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_STUDIO,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            uiState = uiState,
                            onSetPreviewLockMode = viewModel::setPreviewMode,
                            onTriggerNextSlide = viewModel::triggerNextSlidePreviewAndEngine,
                            onApplyLiveWallpaper = launchLiveWallpaperPicker,
                            onOpenAlbumsTab = { navigateToTopLevel(ROUTE_ALBUMS) },
                            onPostMessage = viewModel::postMessage
                        )
                    }

                    composable(ROUTE_ALBUMS) {
                        AlbumsScreen(
                            uiState = uiState,
                            onOpenAlbumDetail = { albumId ->
                                navController.navigate("album_detail/$albumId")
                            },
                            onCreateAlbum = { name ->
                                viewModel.createAlbum(name) { createdId ->
                                    navController.navigate("album_detail/$createdId")
                                }
                            },
                            onRenameAlbum = viewModel::renameAlbum,
                            onDeleteAlbum = viewModel::deleteAlbum,
                            onSetActiveAlbum = viewModel::setActiveAlbum,
                            onAssignDayAlbum = viewModel::setDayAlbum,
                            onAssignNightAlbum = viewModel::setNightAlbum
                        )
                    }

                    composable(
                        route = ROUTE_ALBUM_DETAIL,
                        arguments = listOf(navArgument("albumId") { type = NavType.LongType })
                    ) { entry ->
                        val albumId = entry.arguments?.getLong("albumId") ?: -1L
                        val album = uiState.albums.firstOrNull { it.album.id == albumId }
                        AlbumDetailScreen(
                            album = album,
                            isEffective = uiState.effectiveAlbum?.album?.id == albumId,
                            importProgress = uiState.importProgress,
                            onBack = { navController.popBackStack() },
                            onImportPhotos = { uris -> viewModel.importPhotos(albumId, uris) },
                            onDeleteSlide = viewModel::deleteSlide,
                            onSetActiveAlbum = { viewModel.setActiveAlbum(albumId) }
                        )
                    }

                    composable(ROUTE_MOTION) {
                        MotionScreen(
                            uiState = uiState,
                            onSelectTransition = viewModel::updateTransitionType,
                            onDurationChange = viewModel::updateTransitionDuration,
                            onDimChange = viewModel::updateDimAmount,
                            onScrimToggle = viewModel::updateTopBottomScrim,
                            onLockExtraDimToggle = viewModel::updateLockScreenExtraDim,
                            onParallaxToggle = viewModel::updateParallaxEnabled,
                            onMaterialYouToggle = viewModel::updateMaterialYouSync,
                            onTestTransition = viewModel::triggerNextSlidePreviewAndEngine
                        )
                    }

                    composable(ROUTE_POWER) {
                        SchedulePowerScreen(
                            uiState = uiState,
                            onIntervalChange = viewModel::updateIntervalMinutes,
                            onSwitchOnUnlockToggle = viewModel::updateSwitchOnUnlock,
                            onUnlockCooldownChange = viewModel::updateUnlockCooldownSec,
                            onShuffleToggle = viewModel::updateShuffle,
                            onDayNightScheduleToggle = viewModel::updateDayNightScheduleEnabled,
                            onDayStartHourChange = viewModel::updateDayStartHour,
                            onNightStartHourChange = viewModel::updateNightStartHour,
                            onSelectDayAlbum = viewModel::setDayAlbum,
                            onSelectNightAlbum = viewModel::setNightAlbum,
                            onNightExtraDimChange = viewModel::updateNightExtraDim,
                            onPauseOnPowerSaveToggle = viewModel::updatePauseOnPowerSave,
                            onLowBatteryThresholdChange = viewModel::updateLowBatteryThreshold,
                            onInstantSwapLowBatteryToggle = viewModel::updateInstantSwapLowBattery
                        )
                    }
                }
            }
        }
    }
}
