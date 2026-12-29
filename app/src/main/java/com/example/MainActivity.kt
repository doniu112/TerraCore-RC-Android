package com.example

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.ControlLayer
import com.example.domain.GamepadControl
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsForLanguage
import com.example.ui.screens.CockpitScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.FirstRunWizardScreen
import com.example.ui.screens.LogDetailScreen
import com.example.ui.screens.SetupHubScreen
import com.example.ui.screens.SmartPadScreen
import com.example.ui.screens.TelemetryDashboardScreen
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.TerraCoreTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.HapticKind
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiMessageKey

private object Routes {
    const val COCKPIT = "cockpit"
    const val SMARTPAD = "smartpad"
    const val TELEMETRY = "telemetry"
    const val CONNECT = "connect"
    const val SETUP = "setup"
    const val LOG_DETAIL = "log_detail/{sessionId}"
    fun logDetail(sessionId: Long) = "log_detail/$sessionId"
}

private data class NavDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String,
    val tag: String,
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = (application as TerraCoreApplication).container
        MainViewModel.factory(
            repository = container.repository,
            prefsRepository = container.preferencesRepository,
            transportManager = container.transportManager,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TerraCoreTheme {
                TerraCoreApp(viewModel = viewModel)
            }
        }
    }

    // Hardware PS5 DualSense / Xbox Controller Analog Axes
    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isJoystick && event.action == MotionEvent.ACTION_MOVE) {
            val deviceName = event.device?.name ?: "Gamepad"
            val leftX = event.getAxisValue(MotionEvent.AXIS_X)
            val leftY = event.getAxisValue(MotionEvent.AXIS_Y)
            val rightX = event.getAxisValue(MotionEvent.AXIS_Z)
            val rightY = event.getAxisValue(MotionEvent.AXIS_RZ)
            val r2 = event.getAxisValue(MotionEvent.AXIS_RTRIGGER).coerceIn(0f, 1f)
            val l2 = event.getAxisValue(MotionEvent.AXIS_LTRIGGER).coerceIn(0f, 1f)
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            viewModel.applyGamepadMotion(leftX, leftY, rightX, rightY, l2, r2, hatX, hatY, deviceName)
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun mapKeyCodeToGamepadControl(keyCode: Int): GamepadControl? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_L1 -> GamepadControl.L1
        KeyEvent.KEYCODE_BUTTON_R1 -> GamepadControl.R1
        KeyEvent.KEYCODE_BUTTON_A -> GamepadControl.CROSS
        KeyEvent.KEYCODE_BUTTON_B -> GamepadControl.CIRCLE
        KeyEvent.KEYCODE_BUTTON_X -> GamepadControl.SQUARE
        KeyEvent.KEYCODE_BUTTON_Y -> GamepadControl.TRIANGLE
        KeyEvent.KEYCODE_DPAD_UP -> GamepadControl.DPAD_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> GamepadControl.DPAD_DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> GamepadControl.DPAD_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadControl.DPAD_RIGHT
        else -> null
    }

    // Hardware PS5 DualSense / Xbox Controller Buttons + customizable layers
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isGamepad && event.repeatCount == 0) {
            val deviceName = event.device?.name ?: "Gamepad"
            val mapped = mapKeyCodeToGamepadControl(keyCode)
            if (mapped != null) {
                viewModel.onGamepadButtonEvent(mapped, down = true, deviceName = deviceName)
                return true
            }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_START) {
                viewModel.triggerEStop()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val isGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (isGamepad) {
            val mapped = mapKeyCodeToGamepadControl(keyCode)
            if (mapped != null) {
                viewModel.onGamepadButtonEvent(mapped, down = false, deviceName = event.device?.name ?: "Gamepad")
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }
}

@Composable
private fun TerraCoreApp(viewModel: MainViewModel) {
    val preferencesLoaded by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
    val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val controls by viewModel.controls.collectAsStateWithLifecycle()
    val gamepadLive by viewModel.gamepadLive.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val frameLogs by viewModel.frameLogs.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val isSyncingRxConfig by viewModel.isSyncingRxConfig.collectAsStateWithLifecycle()
    val rxConfigSynced by viewModel.rxConfigSynced.collectAsStateWithLifecycle()
    val benchScenario by viewModel.activeBenchScenario.collectAsStateWithLifecycle()

    val strings = stringsForLanguage(preferences.language)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.COCKPIT

    LaunchedEffect(Unit) {
        viewModel.haptics.collect { kind -> performHaptic(context, kind) }
    }
    LaunchedEffect(strings) {
        viewModel.messages.collect { key ->
            val msg = when (key) {
                UiMessageKey.VEHICLE_SAVED -> strings.vehicleSavedMsg
                UiMessageKey.VEHICLE_DELETED -> strings.vehicleDeletedMsg
                UiMessageKey.SESSION_SAVED -> strings.sessionSavedMsg
                UiMessageKey.SESSION_DELETED -> strings.sessionDeletedMsg
                UiMessageKey.NOTES_SAVED -> strings.notesSavedMsg
                UiMessageKey.CONSOLE_CLEARED -> strings.consoleClearedMsg
                UiMessageKey.CSV_READY -> strings.csvReadyMsg
                UiMessageKey.CHANNEL_SAVED -> strings.channelSavedMsg
                UiMessageKey.GAMEPAD_SAVED -> strings.gamepadSavedMsg
                UiMessageKey.SMARTPAD_SAVED -> strings.smartPad.savedMsg
                UiMessageKey.PRESET_APPLIED -> strings.smartPad.presetAppliedMsg
                UiMessageKey.TEST_FLEET_ADDED -> strings.testFleet.addedMsg
                UiMessageKey.TEST_FLEET_COMPLETE -> strings.testFleet.allPresentMsg
                UiMessageKey.CONFIG_IMPORTED -> strings.onboarding.importedMsg
                UiMessageKey.CONFIG_EXPORTED -> strings.onboarding.exportedMsg
                UiMessageKey.CONFIG_IMPORT_ERROR -> strings.onboarding.importErrorMsg
                UiMessageKey.MOG_PROFILE_ADDED -> strings.mog.addedMsg
            }
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(strings) {
        viewModel.autoLoadedModelName.collect { modelName ->
            snackbarHostState.showSnackbar("${strings.autoMatch.autoLoadedPrefix}: $modelName")
        }
    }
    LaunchedEffect(strings) {
        viewModel.rxConfigSyncedName.collect { modelName ->
            snackbarHostState.showSnackbar("${strings.autoMatch.rxConfigPulledPrefix}: $modelName")
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        if (!preferencesLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidCharcoal),
            )
            return@CompositionLocalProvider
        }
        if (!preferences.onboardingCompleted) {
            FirstRunWizardScreen(
                currentLanguage = preferences.language,
                onSelectLanguage = viewModel::setLanguage,
                onCompleteWithVehicle = viewModel::completeOnboardingWithVehicle,
                onImportVehicle = { profile -> viewModel.importVehicleConfig(profile, completeOnboarding = true) },
                onSkip = viewModel::completeOnboarding,
            )
            return@CompositionLocalProvider
        }

        val destinations = buildList {
            add(NavDestination(Routes.COCKPIT, Icons.Filled.Speed, Icons.Outlined.Speed, strings.navCockpit, "nav_cockpit"))
            add(NavDestination(Routes.SMARTPAD, Icons.Filled.Apps, Icons.Outlined.Apps, strings.navSmartPad, "nav_smartpad"))
            if (!preferences.simplifiedMode) {
                add(NavDestination(Routes.TELEMETRY, Icons.Filled.Analytics, Icons.Outlined.Analytics, strings.navTelemetry, "nav_telemetry"))
            }
            add(NavDestination(Routes.CONNECT, Icons.Filled.Sensors, Icons.Outlined.Sensors, strings.navConnect, "nav_connect"))
            add(NavDestination(Routes.SETUP, Icons.Filled.Tune, Icons.Outlined.Tune, strings.navSetup, "nav_setup"))
        }
        LaunchedEffect(preferences.simplifiedMode, currentRoute) {
            if (preferences.simplifiedMode && currentRoute == Routes.TELEMETRY) {
                navController.navigate(Routes.COCKPIT) {
                    popUpTo(Routes.COCKPIT) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        val showChrome = currentRoute in destinations.map { it.route }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = VoidCharcoal,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(
                            containerColor = SurfaceArmored,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(dest.route) {
                                                popUpTo(Routes.COCKPIT) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AmberBright,
                                        selectedTextColor = AmberBright,
                                        indicatorColor = AmberContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                    modifier = Modifier.testTag(dest.tag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(
                            containerColor = SurfaceArmored,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(dest.route) {
                                                popUpTo(Routes.COCKPIT) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = AmberBright,
                                        selectedTextColor = AmberBright,
                                        indicatorColor = AmberContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                    modifier = Modifier.testTag(dest.tag),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.COCKPIT,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(Routes.COCKPIT) {
                            CockpitScreen(
                                activeVehicle = activeVehicle,
                                connectionState = connectionState,
                                telemetry = telemetry,
                                controls = controls,
                                alarms = alarms,
                                preferences = preferences,
                                onThrottleChange = viewModel::setThrottle,
                                onSteeringChange = viewModel::setSteering,
                                onTrimAdjust = viewModel::adjustTrim,
                                onTrimReset = viewModel::resetTrim,
                                onToggleGearboxMode = viewModel::toggleGearboxMode,
                                onSetDirection = viewModel::setDirection,
                                onShiftGear = viewModel::shiftGear,
                                onToggleParkingBrake = viewModel::toggleParkingBrake,
                                onSelectLayer = viewModel::setActiveLayer,
                                onToggleShowJoysticks = viewModel::setShowOnScreenJoysticks,
                                onToggleRecording = viewModel::toggleRecording,
                                onTriggerEStop = viewModel::triggerEStop,
                                onCycleIgnitionKey = viewModel::cycleIgnitionKey,
                                onStartEngine = viewModel::startIgnitionSequence,
                                onStopEngine = viewModel::stopIgnitionSequence,
                                onStartBenchTest = { viewModel.startBenchTest(benchScenario) },
                                onDisconnect = viewModel::disconnect,
                                onOpenConnect = {
                                    navController.navigate(Routes.CONNECT) {
                                        popUpTo(Routes.COCKPIT) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onCycleLanguage = viewModel::setLanguage,
                                onUpdateAux = viewModel::updateAux,
                                onCyclePumpMode = viewModel::cyclePumpMode,
                                onAdjustPumpLevel = viewModel::adjustPumpLevel,
                                onCycleBladePreset = viewModel::cycleBladePreset,
                                onCycleTrackMode = viewModel::cycleTrackMode,
                                onToggleExcavatorLayout = viewModel::toggleExcavatorLayout,
                                onSaveSmartPadConfig = viewModel::updateSmartPadConfig,
                                onApplySnowcatProfile = viewModel::applySnowcatProfile,
                                onUpdateSnowcatState = viewModel::updateSnowcatState,
                            )
                        }
                        composable(Routes.SMARTPAD) {
                            SmartPadScreen(
                                activeVehicle = activeVehicle,
                                connectionState = connectionState,
                                controls = controls,
                                onUpdateAux = viewModel::updateAux,
                                onCyclePumpMode = viewModel::cyclePumpMode,
                                onAdjustPumpLevel = viewModel::adjustPumpLevel,
                                onCycleBladePreset = viewModel::cycleBladePreset,
                                onCycleTrackMode = viewModel::cycleTrackMode,
                                onToggleExcavatorLayout = viewModel::toggleExcavatorLayout,
                                onToggleGearboxMode = viewModel::toggleGearboxMode,
                                onSaveSmartPadConfig = viewModel::updateSmartPadConfig,
                                onDisconnect = viewModel::disconnect,
                                onUpdateImplements = viewModel::updateImplements,
                                onSetBladePreset = viewModel::setBladePreset,
                                onUpdateSnowcatState = viewModel::updateSnowcatState,
                                onApplySnowcatProfile = viewModel::applySnowcatProfile,
                            )
                        }
                        composable(Routes.TELEMETRY) {
                            TelemetryDashboardScreen(
                                activeVehicle = activeVehicle,
                                connectionState = connectionState,
                                telemetry = telemetry,
                                preferences = preferences,
                                onToggleSensor = viewModel::toggleTelemetrySensor,
                                onDisconnect = viewModel::disconnect,
                                snowcat = controls.snowcat,
                                winchArmed = controls.aux.winch,
                            )
                        }
                        composable(Routes.CONNECT) {
                            ConnectScreen(
                                vehicles = vehicles,
                                activeVehicle = activeVehicle,
                                connectionState = connectionState,
                                transportManager = viewModel.transportManager,
                                pairedDevices = pairedDevices,
                                discoveredDevices = discoveredDevices,
                                isScanning = isScanning,
                                activeBenchScenario = benchScenario,
                                frameLogs = frameLogs,
                                onConnectBluetooth = viewModel::connectBluetooth,
                                onConnectWifi = viewModel::connectWifi,
                                onStartBenchTest = viewModel::startBenchTest,
                                onSelectBenchScenario = viewModel::selectBenchScenario,
                                onDisconnect = viewModel::disconnect,
                                onSendRaw = viewModel::sendRawConsole,
                                onClearConsole = viewModel::clearPacketConsole,
                                isSyncingRxConfig = isSyncingRxConfig,
                                rxConfigSynced = rxConfigSynced,
                                onPullRxConfig = viewModel::requestConfigFromRx,
                                onNavigateCockpit = {
                                    navController.navigate(Routes.COCKPIT) {
                                        popUpTo(Routes.COCKPIT) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                        composable(Routes.SETUP) {
                            SetupHubScreen(
                                vehicles = vehicles,
                                activeVehicle = activeVehicle,
                                sessions = sessions,
                                preferences = preferences,
                                activeLayer = controls.activeLayer,
                                gamepadLive = gamepadLive,
                                livePwmProvider = viewModel::channelLivePwm,
                                onSelectVehicle = viewModel::selectActiveVehicle,
                                onSaveVehicle = viewModel::saveVehicle,
                                onDeleteVehicle = viewModel::deleteVehicle,
                                onSaveChannel = viewModel::updateChannelConfig,
                                onSelectLayer = viewModel::setActiveLayer,
                                onSelectGamepadType = viewModel::setGamepadType,
                                onSaveGamepadBinding = viewModel::updateGamepadBinding,
                                onResetGamepadLayer = viewModel::resetGamepadLayer,
                                onOpenSession = { id -> navController.navigate(Routes.logDetail(id)) },
                                onSetLanguage = viewModel::setLanguage,
                                onSetUnits = viewModel::setUnitSystem,
                                onSetShowJoysticks = viewModel::setShowOnScreenJoysticks,
                                onSetSimplifiedMode = viewModel::setSimplifiedMode,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                onClearConsole = viewModel::clearPacketConsole,
                                onSeedTestFleet = viewModel::seedAllTestModels,
                                onAddMogProfile = viewModel::addMogKitProfile,
                                onImportConfig = { profile -> viewModel.importVehicleConfig(profile, completeOnboarding = false) },
                                onConfigExported = viewModel::notifyConfigExported,
                                onConfigImportError = viewModel::notifyConfigImportError,
                                onLaunchWizard = viewModel::reopenOnboarding,
                            )
                        }
                        composable(
                            route = Routes.LOG_DETAIL,
                            arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
                        ) { backStack ->
                            val sessionId = backStack.arguments?.getLong("sessionId") ?: return@composable
                            val session by viewModel.observeSession(sessionId).collectAsStateWithLifecycle(initialValue = null)
                            val samples by viewModel.observeSamples(sessionId).collectAsStateWithLifecycle(initialValue = emptyList())
                            LogDetailScreen(
                                session = session,
                                samples = samples,
                                preferences = preferences,
                                onBack = { navController.popBackStack() },
                                onSaveNotes = { notes -> viewModel.saveSessionNotes(sessionId, notes) },
                                onDelete = {
                                    viewModel.deleteSession(sessionId)
                                    navController.popBackStack()
                                },
                                onCsvExported = viewModel::notifyCsvReady,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun performHaptic(context: Context, kind: HapticKind) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        val ms = when (kind) {
            HapticKind.LIGHT_TICK -> 18L
            HapticKind.HEAVY_STOP -> 90L
            HapticKind.ALARM -> 120L
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(ms)
        }
    }
}
