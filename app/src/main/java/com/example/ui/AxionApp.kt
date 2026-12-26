package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ApiSettingsScreen
import com.example.ui.screens.FloatingPlayerSettingsScreen
import com.example.ui.screens.GeminiParserScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.KeyMappingScreen
import com.example.ui.screens.PermissionsSetupScreen
import com.example.ui.screens.PlaybackHistoryScreen
import com.example.ui.screens.SheetEditorScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

object AxionRoutes {
    const val DASHBOARD = "dashboard"
    const val EDITOR = "editor"
    const val AI_PARSER = "ai_parser"
    const val MAPPING = "mapping"
    const val HISTORY = "history"
    const val FLOATING_SETTINGS = "floating_settings"
    const val API_SETTINGS = "api_settings"
    const val PERMISSIONS = "permissions"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PRIMARY_TABS = listOf(
    NavTab(AxionRoutes.DASHBOARD, "Studio", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(AxionRoutes.EDITOR, "Editor", Icons.Rounded.Description, Icons.Outlined.Description),
    NavTab(AxionRoutes.AI_PARSER, "AI Parse", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab(AxionRoutes.MAPPING, "Keys", Icons.Rounded.Keyboard, Icons.Outlined.Keyboard),
    NavTab(AxionRoutes.HISTORY, "History", Icons.Rounded.History, Icons.Outlined.History)
)

@Composable
fun AxionApp(viewModel: AxionViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sheets by viewModel.sheets.collectAsStateWithLifecycle()
    val keyMappings by viewModel.keyMappings.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val editorTitle by viewModel.editorTitle.collectAsStateWithLifecycle()
    val editorText by viewModel.editorText.collectAsStateWithLifecycle()
    val editorParsed by viewModel.editorParsed.collectAsStateWithLifecycle()
    val aiInputText by viewModel.aiInputText.collectAsStateWithLifecycle()
    val aiHintText by viewModel.aiHintText.collectAsStateWithLifecycle()
    val geminiState by viewModel.geminiState.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    // Re-check overlay, Accessibility, and notification permissions whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showTopLevelNav = currentRoute in PRIMARY_TABS.map { it.route }

    val navigateToRoute: (String) -> Unit = { route ->
        val isTab = PRIMARY_TABS.any { it.route == route }
        if (isTab) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = VoidBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        PRIMARY_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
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
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        PRIMARY_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AxionRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AxionRoutes.DASHBOARD) {
                        HomeDashboardScreen(
                            playbackState = playbackState,
                            permissions = permissions,
                            sheetCount = sheets.size,
                            robloxPackageName = settings.robloxPackageName,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onStop = viewModel::stop,
                            onSeek = viewModel::seekToProgress,
                            onAdjustSpeed = viewModel::adjustSpeed,
                            onAdjustTranspose = viewModel::adjustTranspose,
                            onKeyTap = viewModel::testKey,
                            onToggleFloating = viewModel::toggleFloatingPlayer,
                            onOpenRoute = navigateToRoute,
                            onShowMessage = viewModel::showMessage
                        )
                    }

                    composable(AxionRoutes.EDITOR) {
                        SheetEditorScreen(
                            title = editorTitle,
                            notationText = editorText,
                            parsedSheet = editorParsed,
                            savedSheets = sheets,
                            onTitleChange = viewModel::updateEditorTitle,
                            onTextChange = viewModel::updateEditorText,
                            onNewBlank = viewModel::newBlankSheet,
                            onSave = { viewModel.saveEditorSheet(loadToPlayer = true) },
                            onLoadToPlayerAndPlay = {
                                viewModel.loadEditorIntoPlayer()
                                navigateToRoute(AxionRoutes.DASHBOARD)
                            },
                            onImportTxt = viewModel::importTxtContent,
                            onReadRobloxBox = viewModel::readFromRobloxPasteBox,
                            onSendToGemini = {
                                viewModel.sendEditorToGemini()
                                navigateToRoute(AxionRoutes.AI_PARSER)
                            },
                            onSelectSavedSheet = { sheet ->
                                viewModel.selectSheetToLoad(sheet)
                            },
                            onDeleteSavedSheet = viewModel::deleteSheet,
                            onShowMessage = viewModel::showMessage
                        )
                    }

                    composable(AxionRoutes.AI_PARSER) {
                        GeminiParserScreen(
                            inputText = aiInputText,
                            hintText = aiHintText,
                            geminiState = geminiState,
                            offlineOnlyMode = settings.offlineOnlyMode,
                            onInputChange = viewModel::updateAiInput,
                            onHintChange = viewModel::updateAiHint,
                            onAnalyzeText = viewModel::analyzeWithGemini,
                            onAnalyzeImage = viewModel::analyzeSheetImageWithGemini,
                            onLoadResultAndPlay = { result ->
                                viewModel.applyGeminiResultToPlayer(result, saveToLibrary = true)
                                navigateToRoute(AxionRoutes.DASHBOARD)
                            },
                            onShowMessage = viewModel::showMessage
                        )
                    }

                    composable(AxionRoutes.MAPPING) {
                        KeyMappingScreen(
                            mappings = keyMappings,
                            onTestKey = viewModel::testKey,
                            onUpdateMapping = viewModel::updateKeyMapping,
                            onResetDefaults = viewModel::resetKeyMappings
                        )
                    }

                    composable(AxionRoutes.HISTORY) {
                        PlaybackHistoryScreen(
                            history = history,
                            onBack = null,
                            onReplay = { entry ->
                                viewModel.replayFromHistory(entry)
                                navigateToRoute(AxionRoutes.DASHBOARD)
                            },
                            onDeleteEntry = viewModel::deleteHistoryEntry,
                            onClearAll = viewModel::clearHistory
                        )
                    }

                    composable(AxionRoutes.FLOATING_SETTINGS) {
                        FloatingPlayerSettingsScreen(
                            settings = settings,
                            isFloatingActive = playbackState.isFloatingActive,
                            onBack = { navController.popBackStack() },
                            onToggleFloating = viewModel::toggleFloatingPlayer,
                            onOpacityChange = viewModel::updateFloatingOpacity,
                            onCompactModeChange = viewModel::updateFloatingCompactMode,
                            onSpeedChange = viewModel::setSpeed,
                            onTransposeChange = viewModel::setTranspose,
                            onNoteDurationChange = viewModel::setNoteDurationMs,
                            onArpeggioGapChange = viewModel::updateArpeggioGap,
                            onAudioPreviewChange = viewModel::updateAudioPreviewEnabled,
                            onAutoStopChange = viewModel::updateAutoStopOnRobloxClose,
                            onRobloxPackageChange = viewModel::updateRobloxPackageName
                        )
                    }

                    composable(AxionRoutes.API_SETTINGS) {
                        ApiSettingsScreen(
                            offlineOnlyMode = settings.offlineOnlyMode,
                            connectionTestState = connectionTestState,
                            onBack = { navController.popBackStack() },
                            onOfflineOnlyChange = viewModel::updateOfflineOnlyMode,
                            onTestConnection = viewModel::testGeminiConnection
                        )
                    }

                    composable(AxionRoutes.PERMISSIONS) {
                        PermissionsSetupScreen(
                            permissions = permissions,
                            onBack = { navController.popBackStack() },
                            onRefresh = viewModel::refreshPermissions
                        )
                    }
                }
            }
        }
    }
}
