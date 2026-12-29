package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AlarmCode
import com.example.domain.AlarmLevel
import com.example.domain.AppPreferences
import com.example.domain.AuxState
import com.example.domain.ChassisType
import com.example.domain.ConnectionState
import com.example.domain.ControlLayer
import com.example.domain.DriveDirection
import com.example.domain.GearboxMode
import com.example.domain.LinkStatus
import com.example.domain.SmartPadConfig
import com.example.domain.SnowcatControlState
import com.example.domain.SnowcatProfile
import com.example.domain.TelemetryAlarm
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BatteryPackBar
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.IgnitionSwitchCard
import com.example.ui.components.InclinometerCompass
import com.example.ui.components.SpeedArcGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.StickAxis
import com.example.ui.components.TacticalCard
import com.example.ui.components.ThermalBar
import com.example.ui.components.VirtualThumbstick
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionContainer
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalContainer
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.CockpitControlsState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CockpitScreen(
    activeVehicle: VehicleProfile?,
    connectionState: ConnectionState,
    telemetry: TelemetryPacket,
    controls: CockpitControlsState,
    alarms: List<TelemetryAlarm>,
    preferences: AppPreferences,
    onThrottleChange: (Float) -> Unit,
    onSteeringChange: (Float) -> Unit,
    onTrimAdjust: (Float) -> Unit,
    onTrimReset: () -> Unit,
    onToggleGearboxMode: () -> Unit,
    onSetDirection: (DriveDirection) -> Unit,
    onShiftGear: (Int) -> Unit,
    onToggleParkingBrake: () -> Unit,
    onSelectLayer: (ControlLayer) -> Unit,
    onToggleShowJoysticks: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onTriggerEStop: () -> Unit,
    onCycleIgnitionKey: () -> Unit,
    onStartEngine: () -> Unit,
    onStopEngine: () -> Unit,
    onStartBenchTest: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenConnect: () -> Unit,
    onCycleLanguage: (AppLanguage) -> Unit,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit = {},
    onCyclePumpMode: () -> Unit = {},
    onAdjustPumpLevel: (Int) -> Unit = {},
    onCycleBladePreset: () -> Unit = {},
    onCycleTrackMode: () -> Unit = {},
    onToggleExcavatorLayout: () -> Unit = {},
    onSaveSmartPadConfig: (SmartPadConfig) -> Unit = {},
    onApplySnowcatProfile: (SnowcatProfile) -> Unit = {},
    onUpdateSnowcatState: ((SnowcatControlState) -> SnowcatControlState) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    DisposableEffect(preferences.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (preferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    if (activeVehicle?.chassisType == ChassisType.UNIMOG) {
        UnimogUniTouchCockpit(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            telemetry = telemetry,
            controls = controls,
            alarms = alarms,
            preferences = preferences,
            onThrottleChange = onThrottleChange,
            onSteeringChange = onSteeringChange,
            onTrimAdjust = onTrimAdjust,
            onTrimReset = onTrimReset,
            onToggleGearboxMode = onToggleGearboxMode,
            onSetDirection = onSetDirection,
            onShiftGear = onShiftGear,
            onToggleParkingBrake = onToggleParkingBrake,
            onSelectLayer = onSelectLayer,
            onToggleShowJoysticks = onToggleShowJoysticks,
            onToggleRecording = onToggleRecording,
            onTriggerEStop = onTriggerEStop,
            onCycleIgnitionKey = onCycleIgnitionKey,
            onStartEngine = onStartEngine,
            onStopEngine = onStopEngine,
            onUpdateAux = onUpdateAux,
            onCyclePumpMode = onCyclePumpMode,
            onAdjustPumpLevel = onAdjustPumpLevel,
            onCycleBladePreset = onCycleBladePreset,
            onCycleTrackMode = onCycleTrackMode,
            onToggleExcavatorLayout = onToggleExcavatorLayout,
            onSaveSmartPadConfig = onSaveSmartPadConfig,
            onStartBenchTest = onStartBenchTest,
            onDisconnect = onDisconnect,
            onOpenConnect = onOpenConnect,
            onCycleLanguage = onCycleLanguage,
            modifier = modifier,
        )
        return
    }

    if (activeVehicle?.chassisType == ChassisType.SNOWCAT) {
        SnowcatITerminalCockpit(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            telemetry = telemetry,
            controls = controls,
            alarms = alarms,
            preferences = preferences,
            onThrottleChange = onThrottleChange,
            onSteeringChange = onSteeringChange,
            onTrimAdjust = onTrimAdjust,
            onTrimReset = onTrimReset,
            onToggleGearboxMode = onToggleGearboxMode,
            onSetDirection = onSetDirection,
            onShiftGear = onShiftGear,
            onToggleParkingBrake = onToggleParkingBrake,
            onToggleShowJoysticks = onToggleShowJoysticks,
            onToggleRecording = onToggleRecording,
            onTriggerEStop = onTriggerEStop,
            onCycleIgnitionKey = onCycleIgnitionKey,
            onStartEngine = onStartEngine,
            onStopEngine = onStopEngine,
            onUpdateAux = onUpdateAux,
            onApplySnowcatProfile = onApplySnowcatProfile,
            onUpdateSnowcatState = onUpdateSnowcatState,
            onCyclePumpMode = onCyclePumpMode,
            onAdjustPumpLevel = onAdjustPumpLevel,
            onCycleBladePreset = onCycleBladePreset,
            onCycleTrackMode = onCycleTrackMode,
            onToggleExcavatorLayout = onToggleExcavatorLayout,
            onSaveSmartPadConfig = onSaveSmartPadConfig,
            onStartBenchTest = onStartBenchTest,
            onDisconnect = onDisconnect,
            onOpenConnect = onOpenConnect,
            onCycleLanguage = onCycleLanguage,
            modifier = modifier,
        )
        return
    }

    val linkColor = when {
        connectionState.isBenchTest -> AmberBright
        connectionState.status == LinkStatus.CONNECTED -> LinkHealthy
        connectionState.status == LinkStatus.CONNECTING || connectionState.status == LinkStatus.SCANNING -> AmberPrimary
        connectionState.status == LinkStatus.ERROR -> CriticalCrimson
        else -> TextMuted
    }
    val linkLabel = when {
        connectionState.isBenchTest -> strings.benchTestBadge
        connectionState.status == LinkStatus.CONNECTED -> strings.statusConnected
        connectionState.status == LinkStatus.CONNECTING -> strings.statusConnecting
        connectionState.status == LinkStatus.SCANNING -> strings.statusScanning
        connectionState.status == LinkStatus.ERROR -> strings.statusError
        else -> strings.statusDisconnected
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val isWide = maxWidth >= 680.dp
        val showSticks = preferences.showOnScreenJoysticks

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Tactical Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = activeVehicle?.name ?: strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(6.dp))
                        // 5-language instant cycle pill
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    val langs = AppLanguage.entries
                                    val next = langs[(langs.indexOf(preferences.language) + 1) % langs.size]
                                    onCycleLanguage(next)
                                }
                                .testTag("cockpit_lang_toggle"),
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderSteel),
                        ) {
                            Text(
                                text = preferences.language.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            label = linkLabel,
                            color = linkColor,
                            pulsing = connectionState.isConnected || connectionState.status == LinkStatus.CONNECTING,
                        )
                        if (connectionState.isConnected) {
                            Text(
                                text = "${telemetry.rssiDbm}dBm · ${connectionState.latencyMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                // E-Stop Button
                Button(
                    onClick = onTriggerEStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (controls.isEStop) AmberPrimary else CriticalCrimson,
                        contentColor = if (controls.isEStop) VoidCharcoal else TextPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("estop_button"),
                ) {
                    Icon(
                        imageVector = if (controls.isEStop) Icons.Filled.Lock else Icons.Filled.Stop,
                        contentDescription = strings.eStop,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (controls.isEStop) strings.rearmVehicle else strings.eStop,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            AnimatedVisibility(visible = connectionState.isBenchTest) {
                BenchTestBanner(
                    onExitClick = onDisconnect,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            AnimatedVisibility(visible = !connectionState.isConnected) {
                TacticalCard(
                    borderColor = AmberPrimary.copy(alpha = 0.5f),
                    contentPadding = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.offlineBannerTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(strings.offlineBannerSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onOpenConnect,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BorderSteel),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(strings.openConnect, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Button(
                                onClick = onStartBenchTest,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("offline_bench_button"),
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.startBenchTest, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = alarms.isNotEmpty()) {
                val topAlarm = alarms.firstOrNull()
                if (topAlarm != null) {
                    val isCrit = topAlarm.level == AlarmLevel.CRITICAL
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCrit) CriticalContainer else CautionContainer)
                            .border(1.dp, if (isCrit) CriticalCrimson else CautionOrange, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = if (isCrit) CriticalCrimson else CautionOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = alarmMessage(topAlarm.code, strings),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCrit) CriticalCrimson else CautionOrange,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Rotary Ignition Key Switch & Start/Stop Simulation
            IgnitionSwitchCard(
                state = controls.ignitionState,
                progress = controls.ignitionProgress,
                rpm = telemetry.rpm,
                onCycleKey = onCycleIgnitionKey,
                onStartEngine = onStartEngine,
                onStopEngine = onStopEngine,
            )

            Spacer(Modifier.height(6.dp))

            // Gearbox (AUTO/MANUAL + D/N/R + Gear 1/2/3) + Gamepad Sticks Toggle Bar
            GearboxAndGamepadStrip(
                controls = controls,
                showSticks = showSticks,
                onToggleGearboxMode = onToggleGearboxMode,
                onSetDirection = onSetDirection,
                onShiftGear = onShiftGear,
                onToggleShowJoysticks = onToggleShowJoysticks,
            )

            Spacer(Modifier.height(6.dp))

            // Main Instrument Deck (expands cleanly when touch joysticks are disabled for PS5/Xbox!)
            val deckWeight = when {
                !showSticks -> 1f
                isWide -> 1f
                else -> 0.45f
            }

            if (isWide && showSticks) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VirtualThumbstick(
                        label = "${strings.throttleStick} (${activeVehicle?.throttleLimitPct ?: 100}%)",
                        axis = StickAxis.VERTICAL,
                        value = controls.throttle,
                        disabled = controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive,
                        onValueChange = onThrottleChange,
                        modifier = Modifier
                            .weight(0.26f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryDeckCard(
                            activeVehicle = activeVehicle,
                            telemetry = telemetry,
                            preferences = preferences,
                            expanded = false,
                            modifier = Modifier.weight(1f),
                        )
                        QuickActionBar(
                            controls = controls,
                            connectionState = connectionState,
                            onToggleParkingBrake = onToggleParkingBrake,
                            onToggleRecording = onToggleRecording,
                            onTrimAdjust = onTrimAdjust,
                            onTrimReset = onTrimReset,
                        )
                    }
                    VirtualThumbstick(
                        label = strings.steeringStick,
                        axis = StickAxis.HORIZONTAL,
                        value = controls.steering,
                        disabled = controls.isEStop,
                        onValueChange = onSteeringChange,
                        modifier = Modifier
                            .weight(0.26f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                TelemetryDeckCard(
                    activeVehicle = activeVehicle,
                    telemetry = telemetry,
                    preferences = preferences,
                    expanded = !showSticks,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(deckWeight),
                )
                Spacer(Modifier.height(6.dp))
                if (!showSticks) {
                    // Gamepad Layer Status Card (PS5 DualSense / Xbox)
                    TacticalCard(borderColor = TelemetryCyan.copy(alpha = 0.55f), contentPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = controls.gamepadName ?: strings.gamepadNone,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (controls.gamepadName != null) LinkHealthy else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "L2/R2 Gas · L-Stick Steer · R-Stick Boom · D-Pad Gear",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ControlLayer.entries.forEach { layer ->
                                    val selected = controls.activeLayer == layer
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onSelectLayer(layer) },
                                        color = if (selected) AmberContainer else SurfaceElevated,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, if (selected) AmberPrimary else BorderSteel),
                                    ) {
                                        Text(
                                            layer.id,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) AmberBright else TextMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                QuickActionBar(
                    controls = controls,
                    connectionState = connectionState,
                    onToggleParkingBrake = onToggleParkingBrake,
                    onToggleRecording = onToggleRecording,
                    onTrimAdjust = onTrimAdjust,
                    onTrimReset = onTrimReset,
                )
                if (showSticks) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.42f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VirtualThumbstick(
                            label = "${strings.throttleStick} · ${activeVehicle?.throttleLimitPct ?: 100}%",
                            axis = StickAxis.VERTICAL,
                            value = controls.throttle,
                            disabled = controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive,
                            onValueChange = onThrottleChange,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        VirtualThumbstick(
                            label = strings.steeringStick,
                            axis = StickAxis.HORIZONTAL,
                            value = controls.steering,
                            disabled = controls.isEStop,
                            onValueChange = onSteeringChange,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GearboxAndGamepadStrip(
    controls: CockpitControlsState,
    showSticks: Boolean,
    onToggleGearboxMode: () -> Unit,
    onSetDirection: (DriveDirection) -> Unit,
    onShiftGear: (Int) -> Unit,
    onToggleShowJoysticks: (Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // AUTO / MANUAL Gearbox Mode toggle
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleGearboxMode)
                .testTag("gearbox_mode_toggle"),
            color = if (controls.gearboxMode == GearboxMode.MANUAL) AmberContainer else SurfaceArmored,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (controls.gearboxMode == GearboxMode.MANUAL) AmberPrimary else BorderSteel),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(strings.gearboxLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = if (controls.gearboxMode == GearboxMode.AUTO) strings.gearboxAuto else strings.gearboxManual,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberBright,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        // D / N / R Direction Selector
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceArmored)
                .border(1.dp, BorderSteel, RoundedCornerShape(8.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DriveDirection.entries.forEach { dir ->
                val active = controls.direction == dir
                val dirColor = when (dir) {
                    DriveDirection.D -> LinkHealthy
                    DriveDirection.N -> TextSecondary
                    DriveDirection.R -> CautionOrange
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSetDirection(dir) }
                        .testTag("dnr_${dir.id}"),
                    color = if (active) dirColor.copy(alpha = 0.22f) else VoidCharcoal,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            dir.id,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) dirColor else TextMuted,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        // Gear 1 / 2 / 3 readout + manual shift steppers
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceArmored)
                .border(1.dp, BorderSteel, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (controls.gearboxMode == GearboxMode.MANUAL) {
                IconButton(onClick = { onShiftGear(-1) }, modifier = Modifier.testTag("gear_down_btn")) {
                    Icon(Icons.Filled.Remove, contentDescription = "Gear down", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = "G${controls.gear}",
                style = MaterialTheme.typography.labelLarge,
                color = AmberBright,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = if (controls.gearboxMode == GearboxMode.MANUAL) 2.dp else 10.dp),
            )
            if (controls.gearboxMode == GearboxMode.MANUAL) {
                IconButton(onClick = { onShiftGear(1) }, modifier = Modifier.testTag("gear_up_btn")) {
                    Icon(Icons.Filled.Add, contentDescription = "Gear up", tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        // Toggle On-Screen Joysticks (for PS5 DualSense / Xbox gamepad mode)
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onToggleShowJoysticks(!showSticks) }
                .testTag("toggle_joysticks_btn"),
            color = if (!showSticks) TelemetryCyan.copy(alpha = 0.2f) else SurfaceArmored,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (!showSticks) TelemetryCyan else BorderSteel),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (showSticks) Icons.Filled.TouchApp else Icons.Filled.SportsEsports,
                    contentDescription = if (showSticks) strings.joysticksVisible else strings.joysticksHidden,
                    tint = if (!showSticks) TelemetryCyan else TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (showSticks) "PAD" else "TOUCH",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!showSticks) TelemetryCyan else TextMuted,
                )
            }
        }
    }
}

@Composable
private fun TelemetryDeckCard(
    activeVehicle: VehicleProfile?,
    telemetry: TelemetryPacket,
    preferences: AppPreferences,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val maxSpeed = when (activeVehicle?.chassisType) {
        com.example.domain.ChassisType.BUGGY -> 60f
        com.example.domain.ChassisType.TRUCK,
        com.example.domain.ChassisType.TRUCK_TRAILER,
        com.example.domain.ChassisType.DUMP_TRUCK,
        com.example.domain.ChassisType.ARTICULATED_HAULER -> 35f
        com.example.domain.ChassisType.UNIMOG -> 26f
        com.example.domain.ChassisType.TRACTOR -> 28f
        com.example.domain.ChassisType.FORKLIFT,
        com.example.domain.ChassisType.EXCAVATOR,
        com.example.domain.ChassisType.SNOWCAT -> 18f
        else -> 30f
    }
    val maxTemp = (activeVehicle?.maxMotorTempC ?: 75f).coerceAtLeast(50f)

    TacticalCard(modifier = modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpeedArcGauge(
                speedText = TelemetryCodec.formatSpeed(telemetry.speedKmh, preferences.unitSystem),
                unitLabel = TelemetryCodec.speedUnitLabel(preferences.unitSystem),
                speedFraction = (telemetry.speedKmh / maxSpeed).coerceIn(0f, 1f),
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
            )
            InclinometerCompass(
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                headingDeg = telemetry.headingDeg,
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
            )
        }
        Spacer(Modifier.height(6.dp))
        BatteryPackBar(
            voltageV = telemetry.voltageV,
            cellCount = activeVehicle?.cellCount ?: 3,
            batteryPct = telemetry.batteryPct,
            currentA = telemetry.currentA,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ThermalBar(
                label = strings.motorTempLabel,
                tempText = TelemetryCodec.formatTemp(telemetry.motorTempC, preferences.unitSystem),
                unitLabel = TelemetryCodec.tempUnitLabel(preferences.unitSystem),
                fraction = (telemetry.motorTempC / maxTemp).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
            )
            ThermalBar(
                label = strings.oilTempLabel,
                tempText = TelemetryCodec.formatTemp(telemetry.oilTempC, preferences.unitSystem),
                unitLabel = TelemetryCodec.tempUnitLabel(preferences.unitSystem),
                fraction = (telemetry.oilTempC / 95f).coerceIn(0f, 1f),
                modifier = Modifier.weight(1f),
            )
        }
        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MiniHudMetric(strings.hydPressureLabel, String.format(Locale.US, "%.1f bar", telemetry.hydPressureBar), TelemetryCyan)
                MiniHudMetric(strings.rpmLabel, "${telemetry.rpm}", AmberBright)
                MiniHudMetric(strings.bedAngleLabel, String.format(Locale.US, "%.0f°", telemetry.bedAngleDeg), AmberPrimary)
                MiniHudMetric(strings.usedMahLabel, String.format(Locale.US, "%.0f mAh", telemetry.usedMah), LinkHealthy)
            }
        }
    }
}

@Composable
private fun MiniHudMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun QuickActionBar(
    controls: CockpitControlsState,
    connectionState: ConnectionState,
    onToggleParkingBrake: () -> Unit,
    onToggleRecording: () -> Unit,
    onTrimAdjust: (Float) -> Unit,
    onTrimReset: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Parking Brake
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleParkingBrake)
                .testTag("parking_brake_btn"),
            color = if (controls.aux.parkingBrake) CautionContainer else SurfaceArmored,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (controls.aux.parkingBrake) CautionOrange else BorderSteel),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.FrontHand, contentDescription = strings.parkingBrake, tint = if (controls.aux.parkingBrake) CautionOrange else TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.parkingBrake, style = MaterialTheme.typography.labelSmall, color = if (controls.aux.parkingBrake) CautionOrange else TextSecondary)
            }
        }
        // Trim bar
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceArmored)
                .border(1.dp, BorderSteel, RoundedCornerShape(10.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onTrimAdjust(-0.02f) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Trim left", tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "${strings.trimLabel} ${String.format(Locale.US, "%+d%%", (controls.steeringTrim * 100).roundToInt())}",
                style = MaterialTheme.typography.labelSmall,
                color = if (kotlin.math.abs(controls.steeringTrim) > 0.005f) AmberPrimary else TextSecondary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onTrimReset),
            )
            IconButton(onClick = { onTrimAdjust(0.02f) }) {
                Icon(Icons.Filled.Add, contentDescription = "Trim right", tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
        }
        // Record Button
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = connectionState.isConnected || controls.isRecording) { onToggleRecording() }
                .testTag("record_toggle_btn"),
            color = if (controls.isRecording) CriticalContainer else SurfaceArmored,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (controls.isRecording) CriticalCrimson else BorderSteel),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (controls.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = strings.recordStart,
                    tint = if (controls.isRecording || connectionState.isConnected) CriticalCrimson else TextMuted,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (controls.isRecording) TelemetryCodec.formatDuration(controls.recordingDurationMs) else strings.recordStart,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (controls.isRecording) CriticalCrimson else TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

internal fun alarmMessage(code: AlarmCode, strings: com.example.i18n.AppStrings): String = when (code) {
    AlarmCode.E_STOP -> strings.alarmEStopActive
    AlarmCode.CRITICAL_BATTERY -> strings.alarmCriticalBattery
    AlarmCode.LOW_BATTERY -> strings.alarmLowBattery
    AlarmCode.MOTOR_OVERHEAT -> strings.alarmMotorOverheat
    AlarmCode.ESC_OVERHEAT -> strings.alarmEscOverheat
    AlarmCode.WEAK_SIGNAL -> strings.alarmWeakSignal
}
