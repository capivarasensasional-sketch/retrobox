package com.example

import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.RetroButton
import com.example.ui.RetroboxViewModel
import com.example.ui.components.GameLaunchStatusDialog
import com.example.ui.components.PrimaryRetroNavItems
import com.example.ui.components.RetroShellLayout
import com.example.ui.navigation.RetroboxRoutes
import com.example.ui.screens.ConsolesScreen
import com.example.ui.screens.ControllerConfigScreen
import com.example.ui.screens.EmulationScreen
import com.example.ui.screens.EnginesConfigScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GameDetailsScreen
import com.example.ui.screens.GeneralSettingsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UsbManagerScreen
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.IceBlueSoft
import com.example.ui.theme.RetroTextPrimary
import com.example.ui.theme.RetroboxTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RetroboxViewModel by viewModels()
    private var activeNavController: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyTvImmersiveFullscreen()

        setContent {
            RetroboxTheme {
                val navController = rememberNavController()
                activeNavController = navController
                RetroboxAppRoot(
                    viewModel = viewModel,
                    navController = navController
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyTvImmersiveFullscreen()
        }
    }

    private fun applyTvImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val currentRoute = activeNavController?.currentBackStackEntry?.destination?.route
        if (currentRoute == RetroboxRoutes.EMULATION && viewModel.activeEmulationSession.value != null) {
            if (viewModel.forwardGameplayKeyEvent(event)) {
                return true
            }
            return super.dispatchKeyEvent(event)
        }

        val remappingActive = viewModel.remappingTarget.value != null
        val mappedAction = viewModel.handleControllerKeyEvent(event)

        if (remappingActive && (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP)) {
            return true
        }

        if (mappedAction != null) {
            when (mappedAction) {
                RetroButton.L1 -> {
                    if (event.action == KeyEvent.ACTION_DOWN) cyclePrimaryTab(direction = -1)
                    return true
                }
                RetroButton.R1 -> {
                    if (event.action == KeyEvent.ACTION_DOWN) cyclePrimaryTab(direction = +1)
                    return true
                }
                RetroButton.START -> {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        val nav = activeNavController
                        if (currentRoute == RetroboxRoutes.GENERAL_SETTINGS && nav?.previousBackStackEntry != null) {
                            nav.popBackStack()
                        } else {
                            nav?.navigate(RetroboxRoutes.GENERAL_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    }
                    return true
                }
                RetroButton.MENU -> {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        activeNavController?.navigate(RetroboxRoutes.HOME) {
                            launchSingleTop = true
                        }
                    }
                    return true
                }
                RetroButton.BACK_B -> {
                    if (event.action == KeyEvent.ACTION_DOWN) {
                        if (viewModel.launchModalState.value != null) {
                            viewModel.dismissLaunchModal()
                            return true
                        }
                        if (currentRoute != RetroboxRoutes.HOME &&
                            activeNavController?.previousBackStackEntry != null
                        ) {
                            activeNavController?.popBackStack()
                            return true
                        }
                    } else if (event.action == KeyEvent.ACTION_UP) {
                        if (currentRoute != RetroboxRoutes.HOME) return true
                    }
                }
                RetroButton.UP, RetroButton.DOWN, RetroButton.LEFT, RetroButton.RIGHT -> {
                    val dpadCode = when (mappedAction) {
                        RetroButton.UP -> KeyEvent.KEYCODE_DPAD_UP
                        RetroButton.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                        RetroButton.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                        RetroButton.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                    }
                    if (dpadCode != event.keyCode) {
                        return super.dispatchKeyEvent(KeyEvent(event.action, dpadCode))
                    }
                }
                RetroButton.CONFIRM_A -> {
                    if (event.keyCode != KeyEvent.KEYCODE_DPAD_CENTER &&
                        event.keyCode != KeyEvent.KEYCODE_ENTER
                    ) {
                        return super.dispatchKeyEvent(
                            KeyEvent(event.action, KeyEvent.KEYCODE_DPAD_CENTER)
                        )
                    }
                }
                else -> Unit
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val currentRoute = activeNavController?.currentBackStackEntry?.destination?.route
        if (currentRoute == RetroboxRoutes.EMULATION && viewModel.activeEmulationSession.value != null) {
            if (viewModel.forwardGameplayMotionEvent(ev)) {
                return true
            }
            return super.dispatchGenericMotionEvent(ev)
        }

        val navDirection = viewModel.handleControllerMotionEvent(ev)
        if (navDirection != null) {
            val dpadKey = when (navDirection) {
                RetroButton.UP -> KeyEvent.KEYCODE_DPAD_UP
                RetroButton.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                RetroButton.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                RetroButton.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                else -> null
            }
            if (dpadKey != null) {
                super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, dpadKey))
                super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, dpadKey))
                return true
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    private fun cyclePrimaryTab(direction: Int) {
        val nav = activeNavController ?: return
        val currentRoute = nav.currentBackStackEntry?.destination?.route ?: return
        if (currentRoute == RetroboxRoutes.SPLASH || currentRoute == RetroboxRoutes.EMULATION) return
        val baseRoute = currentRoute.substringBefore("?")
        val currentIndex = PrimaryRetroNavItems.indexOfFirst { it.route == baseRoute }
        val nextIndex = if (currentIndex < 0) {
            0
        } else {
            (currentIndex + direction + PrimaryRetroNavItems.size) % PrimaryRetroNavItems.size
        }
        val target = PrimaryRetroNavItems[nextIndex].route
        nav.navigate(target) {
            launchSingleTop = true
            restoreState = true
        }
    }
}

@Composable
private fun RetroboxAppRoot(
    viewModel: RetroboxViewModel,
    navController: NavHostController
) {
    val usbState by viewModel.usbState.collectAsStateWithLifecycle()
    val usbHardware by viewModel.usbHardwareInfo.collectAsStateWithLifecycle()
    val lastScanSummary by viewModel.lastScanSummary.collectAsStateWithLifecycle()
    val allRoms by viewModel.allRoms.collectAsStateWithLifecycle()
    val filteredRoms by viewModel.filteredLibraryRoms.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val consoleCounts by viewModel.consoleCounts.collectAsStateWithLifecycle()
    val coreStatuses by viewModel.coreStatuses.collectAsStateWithLifecycle()
    val controllerStatus by viewModel.controllerStatus.collectAsStateWithLifecycle()
    val liveInput by viewModel.liveInput.collectAsStateWithLifecycle()
    val buttonMapping by viewModel.buttonMapping.collectAsStateWithLifecycle()
    val analogDeadzone by viewModel.analogDeadzone.collectAsStateWithLifecycle()
    val remappingTarget by viewModel.remappingTarget.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val bootComplete by viewModel.bootComplete.collectAsStateWithLifecycle()
    val selectedConsoleFilter by viewModel.selectedConsoleFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val launchModalState by viewModel.launchModalState.collectAsStateWithLifecycle()
    val activeEmulationSession by viewModel.activeEmulationSession.collectAsStateWithLifecycle()
    val navigateToEmulation by viewModel.navigateToEmulation.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val appContext = LocalContext.current.applicationContext as RetroboxApplication

    LaunchedEffect(navigateToEmulation) {
        if (navigateToEmulation) {
            viewModel.consumeEmulationNavigation()
            navController.navigate(RetroboxRoutes.EMULATION) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onUsbFolderSelected(uri)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: RetroboxRoutes.SPLASH

    val screenTitle = when {
        currentRoute == RetroboxRoutes.HOME -> "Menu Principal"
        currentRoute == RetroboxRoutes.CONSOLES -> "Seleção de Consoles"
        currentRoute.startsWith(RetroboxRoutes.LIBRARY) -> "Biblioteca de Jogos"
        currentRoute.startsWith("game_details") -> "Detalhes do Jogo"
        currentRoute == RetroboxRoutes.FAVORITES -> "Favoritos"
        currentRoute == RetroboxRoutes.HISTORY -> "Histórico"
        currentRoute == RetroboxRoutes.USB_MANAGER -> "Gerenciador USB"
        currentRoute == RetroboxRoutes.CONTROLLER_CONFIG -> "Controle DualShock 4"
        currentRoute == RetroboxRoutes.ENGINES_CONFIG -> "Motores Libretro NDK"
        currentRoute == RetroboxRoutes.GENERAL_SETTINGS -> "Configurações Gerais"
        currentRoute == RetroboxRoutes.EMULATION -> activeEmulationSession?.rom?.title ?: "Emulação"
        else -> "RETROBOX"
    }

    val navigateSingleTop: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val showChrome = currentRoute != RetroboxRoutes.SPLASH && currentRoute != RetroboxRoutes.EMULATION

    Box(modifier = Modifier.fillMaxSize()) {
        RetroShellLayout(
            showChrome = showChrome,
            currentRoute = currentRoute,
            screenTitle = screenTitle,
            usbState = usbState,
            controllerStatus = controllerStatus,
            appSettings = appSettings,
            onNavigate = navigateSingleTop
        ) {
                NavHost(
                    navController = navController,
                    startDestination = RetroboxRoutes.SPLASH,
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(150)) }
                ) {
                    composable(RetroboxRoutes.SPLASH) {
                        val readyCount = coreStatuses.count {
                            it.availability != com.example.domain.model.CoreAvailability.AWAITING_NATIVE_INTEGRATION
                        }
                        SplashScreen(
                            bootComplete = bootComplete,
                            usbState = usbState,
                            controllerStatus = controllerStatus,
                            bridgeReady = appContext.libretroBridge.isBridgeLoaded,
                            integratedCoresCount = readyCount,
                            onContinue = {
                                viewModel.finishBootImmediately()
                                navController.navigate(RetroboxRoutes.HOME) {
                                    popUpTo(RetroboxRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(RetroboxRoutes.HOME) {
                            HomeScreen(
                                usbState = usbState,
                                controllerStatus = controllerStatus,
                                allRoms = allRoms,
                                favoritesCount = favorites.size,
                                history = history,
                                consoleCounts = consoleCounts,
                                onNavigate = navigateSingleTop,
                                onSelectConsole = { console ->
                                    viewModel.setLibraryConsoleFilter(console.id)
                                    navigateSingleTop(RetroboxRoutes.libraryForConsole(console.id))
                                },
                                onOpenGameDetails = { rom ->
                                    navigateSingleTop(RetroboxRoutes.gameDetails(rom.id))
                                },
                                onLaunchGame = viewModel::launchGame,
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable(RetroboxRoutes.CONSOLES) {
                            ConsolesScreen(
                                consoleCounts = consoleCounts,
                                coreStatuses = coreStatuses,
                                onSelectConsole = { console ->
                                    viewModel.setLibraryConsoleFilter(console.id)
                                    navigateSingleTop(RetroboxRoutes.libraryForConsole(console.id))
                                }
                            )
                        }

                        composable(
                            route = RetroboxRoutes.LIBRARY_WITH_CONSOLE,
                            arguments = listOf(
                                navArgument("consoleId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStack ->
                            val argConsoleId = backStack.arguments?.getString("consoleId")
                            LaunchedEffect(argConsoleId) {
                                viewModel.setLibraryConsoleFilter(argConsoleId)
                            }
                            LibraryScreen(
                                roms = filteredRoms,
                                consoleCounts = consoleCounts,
                                selectedConsoleId = selectedConsoleFilter,
                                searchQuery = searchQuery,
                                usbState = usbState,
                                onSelectConsoleFilter = viewModel::setLibraryConsoleFilter,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onOpenGameDetails = { rom ->
                                    navigateSingleTop(RetroboxRoutes.gameDetails(rom.id))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onGoToUsbManager = { navigateSingleTop(RetroboxRoutes.USB_MANAGER) }
                            )
                        }

                        composable(
                            route = RetroboxRoutes.GAME_DETAILS,
                            arguments = listOf(navArgument("romId") { type = NavType.StringType })
                        ) { backStack ->
                            val romId = backStack.arguments?.getString("romId") ?: ""
                            val rom = allRoms.find { it.id == romId }
                                ?: history.find { it.id == romId }
                                ?: favorites.find { it.id == romId }
                            val coreStatus = coreStatuses.find { it.console.id == rom?.consoleId }

                            GameDetailsScreen(
                                rom = rom,
                                coreStatus = coreStatus,
                                checkSavePresence = viewModel::checkRomSavePresence,
                                onBack = { navController.popBackStack() },
                                onLaunchGame = viewModel::launchGame,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenEngines = { navigateSingleTop(RetroboxRoutes.ENGINES_CONFIG) }
                            )
                        }

                        composable(RetroboxRoutes.FAVORITES) {
                            FavoritesScreen(
                                favorites = favorites,
                                onOpenGameDetails = { rom ->
                                    navigateSingleTop(RetroboxRoutes.gameDetails(rom.id))
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable(RetroboxRoutes.HISTORY) {
                            HistoryScreen(
                                history = history,
                                onOpenGameDetails = { rom ->
                                    navigateSingleTop(RetroboxRoutes.gameDetails(rom.id))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onClearHistory = viewModel::clearHistory
                            )
                        }

                        composable(RetroboxRoutes.USB_MANAGER) {
                            UsbManagerScreen(
                                usbState = usbState,
                                hardwareInfo = usbHardware,
                                lastSummary = lastScanSummary,
                                consoleCounts = consoleCounts,
                                onPickRomsFolder = { folderPickerLauncher.launch(null) },
                                onRescanLibrary = viewModel::rescanUsbLibrary,
                                onVerifyConnection = viewModel::verifyPendriveConnection,
                                onClearConfiguration = viewModel::clearUsbConfiguration
                            )
                        }

                        composable(RetroboxRoutes.CONTROLLER_CONFIG) {
                            ControllerConfigScreen(
                                deviceStatus = controllerStatus,
                                liveInput = liveInput,
                                buttonMapping = buttonMapping,
                                analogDeadzone = analogDeadzone,
                                remappingTarget = remappingTarget,
                                onStartRemap = viewModel::startRemapping,
                                onCancelRemap = viewModel::cancelRemapping,
                                onDeadzoneChange = viewModel::updateAnalogDeadzone,
                                onResetDefaults = viewModel::resetControllerMappings,
                                onRefreshDevices = {
                                    appContext.controllerManager.refreshDevices()
                                }
                            )
                        }

                        composable(RetroboxRoutes.ENGINES_CONFIG) {
                            EnginesConfigScreen(
                                coreStatuses = coreStatuses,
                                onUpdateEngineConfig = viewModel::updateEngineConfig
                            )
                        }

                        composable(RetroboxRoutes.GENERAL_SETTINGS) {
                            val memStats = remember(currentRoute) { viewModel.readSystemMemoryStats() }
                            GeneralSettingsScreen(
                                settings = appSettings,
                                memoryStats = memStats,
                                onUpdateSettings = viewModel::updateSettings,
                                onClearImageCache = viewModel::clearImageCache
                            )
                        }

                        composable(RetroboxRoutes.EMULATION) {
                            EmulationScreen(
                                session = activeEmulationSession,
                                libretroBridge = appContext.libretroBridge,
                                onTogglePause = viewModel::toggleEmulationPause,
                                onSaveState = viewModel::saveStateToSlot,
                                onLoadState = viewModel::loadStateFromSlot,
                                onResetGame = viewModel::resetActiveGame,
                                onExitGame = {
                                    viewModel.exitActiveGame {
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }
                    }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = GlassNavyElevated,
                contentColor = RetroTextPrimary,
                actionColor = IceBlueSoft
            )
        }
    }

    val modalResult = launchModalState
    if (modalResult != null) {
        GameLaunchStatusDialog(
            result = modalResult,
            onDismiss = viewModel::dismissLaunchModal,
            onGoToEngines = {
                viewModel.dismissLaunchModal()
                navigateSingleTop(RetroboxRoutes.ENGINES_CONFIG)
            },
            onGoToUsb = {
                viewModel.dismissLaunchModal()
                navigateSingleTop(RetroboxRoutes.USB_MANAGER)
            }
        )
    }
}
