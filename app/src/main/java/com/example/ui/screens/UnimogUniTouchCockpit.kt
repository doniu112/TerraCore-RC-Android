package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AlarmLevel
import com.example.domain.AppPreferences
import com.example.domain.AuxState
import com.example.domain.ChannelMode
import com.example.domain.ConnectionState
import com.example.domain.ControlLayer
import com.example.domain.DriveDirection
import com.example.domain.LinkStatus
import com.example.domain.MogKitPresets
import com.example.domain.ChassisType
import com.example.domain.SmartPadConfig
import com.example.domain.TelemetryAlarm
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySensor
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BatteryPackBar
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.IgnitionSwitchCard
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

/**
 * Mercedes-Benz Unimog UNI-TOUCH inspired cockpit for ChassisType.UNIMOG.
 * Features a dual-area central cluster (speed gauge + animated utility truck & status matrix)
 * paired with the signature F1–F6 quick-access soft-key strip along the bottom edge.
 */
@Composable
fun UnimogUniTouchCockpit(
    activeVehicle: VehicleProfile,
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
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onCyclePumpMode: () -> Unit = {},
    onAdjustPumpLevel: (Int) -> Unit = {},
    onCycleBladePreset: () -> Unit = {},
    onCycleTrackMode: () -> Unit = {},
    onToggleExcavatorLayout: () -> Unit = {},
    onSaveSmartPadConfig: (SmartPadConfig) -> Unit = {},
    onStartBenchTest: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenConnect: () -> Unit,
    onCycleLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    var editingFKeySlot by remember { mutableStateOf<Int?>(null) }
    val rearCh = activeVehicle.channels.firstOrNull { it.mode == ChannelMode.REAR_STEER }
    val isSixBySix = rearCh != null
    val steerNorm = (controls.steering + controls.steeringTrim).coerceIn(-1f, 1f)
    val rearSteerNorm = MogKitPresets.computeRearSteer(steerNorm, rearCh)
    val rearRatioPct = rearCh?.let { MogKitPresets.rearSteerRatioPct(it) } ?: 0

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
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("unitouch_cockpit"),
    ) {
        val isWide = maxWidth >= 680.dp
        val showSticks = preferences.showOnScreenJoysticks

        Column(modifier = Modifier.fillMaxSize()) {
            // UNI-TOUCH Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = activeVehicle.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(6.dp))
                        UniTouchBadge(label = u.badge, accent = TelemetryCyan)
                        Spacer(Modifier.width(6.dp))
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
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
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
                        Text(
                            text = if (isSixBySix) "${u.fourWsLabel} $rearRatioPct%" else u.twoWsLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (isSixBySix) TelemetryCyan else TextSecondary,
                        )
                        if (connectionState.isConnected) {
                            Text(
                                text = "${telemetry.rssiDbm}dBm",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextMuted,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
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
                BenchTestBanner(onExitClick = onDisconnect, modifier = Modifier.padding(bottom = 6.dp))
            }

            AnimatedVisibility(visible = !connectionState.isConnected) {
                TacticalCard(
                    borderColor = AmberPrimary.copy(alpha = 0.5f),
                    contentPadding = 8.dp,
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

            // Rotary Ignition & Gearbox strip
            IgnitionSwitchCard(
                state = controls.ignitionState,
                progress = controls.ignitionProgress,
                rpm = telemetry.rpm,
                onCycleKey = onCycleIgnitionKey,
                onStartEngine = onStartEngine,
                onStopEngine = onStopEngine,
            )
            Spacer(Modifier.height(6.dp))
            GearboxAndGamepadStrip(
                controls = controls,
                showSticks = showSticks,
                onToggleGearboxMode = onToggleGearboxMode,
                onSetDirection = onSetDirection,
                onShiftGear = onShiftGear,
                onToggleShowJoysticks = onToggleShowJoysticks,
            )
            Spacer(Modifier.height(6.dp))

            // Central UNI-TOUCH Split Display
            val deckWeight = when {
                !showSticks -> 1f
                isWide -> 1f
                else -> 0.46f
            }

            if (isWide && showSticks) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VirtualThumbstick(
                        label = "${strings.throttleStick} (${activeVehicle.throttleLimitPct}%)",
                        axis = StickAxis.VERTICAL,
                        value = controls.throttle,
                        disabled = controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive,
                        onValueChange = onThrottleChange,
                        modifier = Modifier
                            .weight(0.23f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UniTouchInstrumentCluster(
                            activeVehicle = activeVehicle,
                            telemetry = telemetry,
                            controls = controls,
                            preferences = preferences,
                            isSixBySix = isSixBySix,
                            frontSteerNorm = steerNorm,
                            rearSteerNorm = rearSteerNorm,
                            telemetryAvailable = connectionState.isConnected || connectionState.isBenchTest,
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
                            .weight(0.23f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                UniTouchInstrumentCluster(
                    activeVehicle = activeVehicle,
                    telemetry = telemetry,
                    controls = controls,
                    preferences = preferences,
                    isSixBySix = isSixBySix,
                    frontSteerNorm = steerNorm,
                    rearSteerNorm = rearSteerNorm,
                    telemetryAvailable = connectionState.isConnected || connectionState.isBenchTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(deckWeight),
                )
                Spacer(Modifier.height(6.dp))
                if (!showSticks) {
                    TacticalCard(borderColor = TelemetryCyan.copy(alpha = 0.55f), contentPadding = 8.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = controls.gamepadName ?: strings.gamepadNone,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (controls.gamepadName != null) LinkHealthy else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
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
                            .weight(0.36f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VirtualThumbstick(
                            label = "${strings.throttleStick} · ${activeVehicle.throttleLimitPct}%",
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

            Spacer(Modifier.height(6.dp))
            // Signature UNI-TOUCH Bottom Shortcut Strip (F1–F6, customizable per vehicle)
            UniTouchFunctionKeyBar(
                padConfig = activeVehicle.smartPadConfig,
                chassisType = ChassisType.UNIMOG,
                controls = controls,
                onUpdateAux = onUpdateAux,
                onCyclePumpMode = onCyclePumpMode,
                onAdjustPumpLevel = onAdjustPumpLevel,
                onCycleBladePreset = onCycleBladePreset,
                onCycleTrackMode = onCycleTrackMode,
                onToggleExcavatorLayout = onToggleExcavatorLayout,
                onToggleGearboxMode = onToggleGearboxMode,
                onEditFKey = { slot -> editingFKeySlot = slot },
            )
        }
    }

    val activeSlot = editingFKeySlot
    if (activeSlot != null) {
        FKeyPickerDialog(
            slotIndex = activeSlot,
            currentId = activeVehicle.smartPadConfig.normalizedFKeys(ChassisType.UNIMOG)[activeSlot],
            padConfig = activeVehicle.smartPadConfig,
            chassisType = ChassisType.UNIMOG,
            onAssign = { btnId ->
                onSaveSmartPadConfig(activeVehicle.smartPadConfig.updateFKey(activeSlot, btnId))
                editingFKeySlot = null
            },
            onResetAll = {
                onSaveSmartPadConfig(
                    activeVehicle.smartPadConfig.copy(
                        fKeys = SmartPadConfig.defaultFKeysFor(ChassisType.UNIMOG),
                    )
                )
                editingFKeySlot = null
            },
            onDismiss = { editingFKeySlot = null },
        )
    }
}

@Composable
private fun UniTouchInstrumentCluster(
    activeVehicle: VehicleProfile,
    telemetry: TelemetryPacket,
    controls: CockpitControlsState,
    preferences: AppPreferences,
    isSixBySix: Boolean,
    frontSteerNorm: Float,
    rearSteerNorm: Float,
    telemetryAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    val maxTemp = activeVehicle.maxMotorTempC.coerceAtLeast(50f)
    val pitchAvailable = telemetryAvailable && TelemetrySensor.PITCH in activeVehicle.enabledSensors && telemetry.pitchDeg.isFinite()
    val rollAvailable = telemetryAvailable && TelemetrySensor.ROLL in activeVehicle.enabledSensors && telemetry.rollDeg.isFinite()
    val speedAvailable = telemetryAvailable && TelemetrySensor.SPEED in activeVehicle.enabledSensors && telemetry.speedKmh.isFinite()
    val animatedSpeed by animateFloatAsState(
        if (speedAvailable) (kotlin.math.abs(telemetry.speedKmh) / 26f).coerceIn(0f,1f) else 0f,
        animationSpec = tween(220), label = "unitouchSpeed",
    )
    val axleLabel = if (isSixBySix) "6×6" else "4×4"
    val frontAngleLabel = String.format(Locale.US, "%+.0f°", frontSteerNorm * 30f)
    val pitchLabel = if (pitchAvailable) String.format(Locale.US, "%+.0f°", telemetry.pitchDeg) else "—"
    val rollLabel = if (rollAvailable) String.format(Locale.US, "%+.0f°", telemetry.rollDeg) else "—"
    val canDrive = telemetryAvailable && !controls.isEStop && !controls.aux.parkingBrake && controls.ignitionState.allowsDrive && controls.direction != DriveDirection.N
    val driveVisual = if (canDrive) {
        val throttle = controls.throttle.coerceIn(-1f, 1f)
        if (controls.direction == DriveDirection.R) -kotlin.math.abs(throttle) else throttle
    } else 0f

    TacticalCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = TelemetryCyan.copy(alpha = 0.35f),
        contentPadding = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left area: Speed Arc + Battery & Motor Temp
            Column(
                modifier = Modifier
                    .weight(0.43f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SpeedArcGauge(
                    speedText = if (speedAvailable) TelemetryCodec.formatSpeed(telemetry.speedKmh, preferences.unitSystem) else "—",
                    unitLabel = TelemetryCodec.speedUnitLabel(preferences.unitSystem),
                    speedFraction = animatedSpeed,
                    accentColor = TelemetryCyan,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                if (telemetryAvailable && TelemetrySensor.BATTERY_V in activeVehicle.enabledSensors) {
                    BatteryPackBar(
                        voltageV = telemetry.voltageV,
                        cellCount = activeVehicle.cellCount,
                        batteryPct = telemetry.batteryPct,
                        currentA = telemetry.currentA,
                    )
                } else {
                    Text("${strings.batteryLabel}: —", style = MaterialTheme.typography.labelMedium, color = TextMuted, maxLines = 1)
                }
                Spacer(Modifier.height(4.dp))
                ThermalBar(
                    label = strings.motorTempLabel,
                    tempText = if (telemetryAvailable && TelemetrySensor.MOTOR_TEMP in activeVehicle.enabledSensors) TelemetryCodec.formatTemp(telemetry.motorTempC, preferences.unitSystem) else "—",
                    unitLabel = TelemetryCodec.tempUnitLabel(preferences.unitSystem),
                    fraction = if (telemetryAvailable && TelemetrySensor.MOTOR_TEMP in activeVehicle.enabledSensors && telemetry.motorTempC.isFinite()) (telemetry.motorTempC / maxTemp).coerceIn(0f, 1f) else 0f,
                )
            }

            // Right area: animated utility-truck model + status matrix
            Column(
                modifier = Modifier
                    .weight(0.57f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VoidCharcoal)
                    .border(1.dp, BorderSteel, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = u.commandViewLabel,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = TelemetryCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$axleLabel  $frontAngleLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp),
                        color = TextSecondary,
                    )
                }

                UnimogVehicleScene(
                    sixBySix = isSixBySix,
                    frontSteer = frontSteerNorm,
                    rearSteer = rearSteerNorm,
                    aux = controls.aux,
                    implements = controls.implements,
                    bladePreset = controls.bladePreset,
                    drive = driveVisual,
                    pitch = if (pitchAvailable) telemetry.pitchDeg else 0f,
                    roll = if (rollAvailable) telemetry.rollDeg else 0f,
                    measuredBedAngle = if (telemetryAvailable && TelemetrySensor.BED_ANGLE in activeVehicle.enabledSensors) telemetry.bedAngleDeg else 0f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 2.dp),
                )

                // Compact live status pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MiniAxlePill(
                        label = "DIFF",
                        value = if (controls.aux.diffLock) u.diffLocked else u.diffOpen,
                        color = if (controls.aux.diffLock) LinkHealthy else TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                    MiniAxlePill(
                        label = "PTO",
                        value = if (controls.aux.ptoActive) u.ptoOn else u.ptoOff,
                        color = if (controls.aux.ptoActive) TelemetryCyan else TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "P $pitchLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = if (pitchAvailable && kotlin.math.abs(telemetry.pitchDeg) > 22f) CautionOrange else TextSecondary,
                    )
                    Text(
                        text = "R $rollLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = if (rollAvailable && kotlin.math.abs(telemetry.rollDeg) > 22f) CautionOrange else TextSecondary,
                    )
                    if (isSixBySix) {
                        Text(
                            text = "${(rearSteerNorm * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                            color = AmberBright,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAxlePill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = if (color != TextMuted) color.copy(alpha = 0.14f) else SurfaceArmored,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (color != TextMuted) color.copy(alpha = 0.65f) else BorderSteel),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = TextMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
