package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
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
import com.example.domain.ChassisType
import com.example.domain.ConnectionState
import com.example.domain.DriveDirection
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
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.IgnitionSwitchCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StickAxis
import com.example.ui.components.TacticalCard
import com.example.ui.components.VirtualThumbstick
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionContainer
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalContainer
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.CockpitControlsState

/**
 * Polished TerraCore snowcat cockpit for ChassisType.SNOWCAT.
 * Original industrial dashboard layout:
 * - Upper alpine-blue perspective grid with isometric red snowcat, white blade, yellow/red tiller & corduroy snow trail
 * - Red accent horizon divider into brushed gunmetal lower deck
 * - Left round analog-digital RPM/speed dial with live pitch/roll tilt icons & corner temp/pressure
 * - Right 4 interactive vertical sky-blue parameter bars (Blade, Tiller RPM, Pressure, Winch Tension)
 * - Customizable F1–F6 armrest soft-key strip along the bottom
 */
@Composable
fun SnowcatITerminalCockpit(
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
    onToggleShowJoysticks: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onTriggerEStop: () -> Unit,
    onCycleIgnitionKey: () -> Unit,
    onStartEngine: () -> Unit,
    onStopEngine: () -> Unit,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateSnowcatState: ((SnowcatControlState) -> SnowcatControlState) -> Unit = {},
    onApplySnowcatProfile: (SnowcatProfile) -> Unit = {},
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
    val it = strings.iTerminal
    var editingFKeySlot by remember { mutableStateOf<Int?>(null) }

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
            .background(PBColors.PanelBackground)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("iterminal_cockpit"),
    ) {
        val sideSticks = maxWidth >= 600.dp
        val compactHeader = maxWidth < 420.dp
        val stickHeight = if (maxHeight < 560.dp) 104.dp else 144.dp
        val showSticks = preferences.showOnScreenJoysticks

        Column(modifier = Modifier.fillMaxSize()) {
            // Compact metallic header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = activeVehicle.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = if (compactHeader) 15.sp else 20.sp),
                            fontWeight = FontWeight.Bold,
                            color = PBColors.TextCrisp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (!compactHeader) {
                            Spacer(Modifier.width(6.dp))
                            UniTouchBadge(label = it.badge, accent = PBColors.PBRedBright)
                        }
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            label = linkLabel,
                            color = linkColor,
                            pulsing = connectionState.isConnected || connectionState.status == LinkStatus.CONNECTING,
                        )
                        Text(
                            text = "${controls.trackMode.id} · ${controls.bladePreset.id}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            color = PBColors.PBBlueBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onTriggerEStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (controls.isEStop) AmberPrimary else PBColors.PBRed,
                        contentColor = if (controls.isEStop) VoidCharcoal else Color.White,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("estop_button"),
                ) {
                    Icon(if (controls.isEStop) Icons.Filled.Lock else Icons.Filled.Stop, contentDescription = strings.eStop, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (controls.isEStop) strings.rearmVehicle else strings.eStop, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            AnimatedVisibility(visible = alarms.isNotEmpty()) {
                val topAlarm = alarms.firstOrNull()
                if (topAlarm != null) {
                    val isCrit = topAlarm.level == AlarmLevel.CRITICAL
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCrit) CriticalContainer else CautionContainer)
                            .border(1.dp, if (isCrit) CriticalCrimson else CautionOrange, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = if (isCrit) CriticalCrimson else CautionOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(alarmMessage(topAlarm.code, strings), style = MaterialTheme.typography.labelMedium, color = if (isCrit) CriticalCrimson else CautionOrange, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (sideSticks && showSticks) {
                    VirtualThumbstick(
                        label = "${strings.throttleStick} · ${activeVehicle.throttleLimitPct}%",
                        axis = StickAxis.VERTICAL,
                        value = controls.throttle,
                        disabled = controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive,
                        onValueChange = onThrottleChange,
                        modifier = Modifier.weight(0.18f).fillMaxHeight(),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AnimatedVisibility(visible = connectionState.isBenchTest) {
                        BenchTestBanner(onExitClick = onDisconnect, modifier = Modifier.padding(bottom = 5.dp))
                    }

                    AnimatedVisibility(visible = !connectionState.isConnected) {
                        TacticalCard(
                            borderColor = PBColors.PBRed.copy(alpha = 0.55f),
                            contentPadding = 8.dp,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                        ) {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.offlineBannerTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(strings.offlineBannerSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = onOpenConnect, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, BorderSteel), modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(strings.openConnect, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    }
                                    Button(
                                        onClick = onStartBenchTest,
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("offline_bench_button"),
                                    ) {
                                        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.startBenchTest, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 4 PistenBully Work Profile pills
                    ITerminalProfileBar(
                        activeProfile = controls.snowcat.profile,
                        onSelectProfile = onApplySnowcatProfile,
                    )
                    Spacer(Modifier.height(5.dp))

                    ITerminalHeroFrame(
                        telemetry = telemetry,
                        telemetryAvailable = connectionState.isConnected || connectionState.isBenchTest,
                        controls = controls,
                        preferences = preferences,
                        onUpdateSnowcat = onUpdateSnowcatState,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    IgnitionSwitchCard(
                        state = controls.ignitionState,
                        progress = controls.ignitionProgress,
                        rpm = telemetry.rpm,
                        onCycleKey = onCycleIgnitionKey,
                        onStartEngine = onStartEngine,
                        onStopEngine = onStopEngine,
                    )
                    GearboxAndGamepadStrip(
                        controls = controls,
                        showSticks = showSticks,
                        onToggleGearboxMode = onToggleGearboxMode,
                        onSetDirection = onSetDirection,
                        onShiftGear = onShiftGear,
                        onToggleShowJoysticks = onToggleShowJoysticks,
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
                if (sideSticks && showSticks) {
                    VirtualThumbstick(
                        label = strings.steeringStick,
                        axis = StickAxis.HORIZONTAL,
                        value = controls.steering,
                        disabled = controls.isEStop,
                        onValueChange = onSteeringChange,
                        modifier = Modifier.weight(0.18f).fillMaxHeight(),
                    )
                }
            }
            // Drive controls are not scrolled out of view with the dashboard.
            if (!sideSticks && showSticks) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(stickHeight),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VirtualThumbstick(
                        label = "${strings.throttleStick} · ${activeVehicle.throttleLimitPct}%",
                        axis = StickAxis.VERTICAL,
                        value = controls.throttle,
                        disabled = controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive,
                        onValueChange = onThrottleChange,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    VirtualThumbstick(
                        label = strings.steeringStick,
                        axis = StickAxis.HORIZONTAL,
                        value = controls.steering,
                        disabled = controls.isEStop,
                        onValueChange = onSteeringChange,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            Spacer(Modifier.height(5.dp))
            UniTouchFunctionKeyBar(
                padConfig = activeVehicle.smartPadConfig,
                chassisType = ChassisType.SNOWCAT,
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
            currentId = activeVehicle.smartPadConfig.normalizedFKeys(ChassisType.SNOWCAT)[activeSlot],
            padConfig = activeVehicle.smartPadConfig,
            chassisType = ChassisType.SNOWCAT,
            onAssign = { btnId ->
                onSaveSmartPadConfig(activeVehicle.smartPadConfig.updateFKey(activeSlot, btnId))
                editingFKeySlot = null
            },
            onResetAll = {
                onSaveSmartPadConfig(
                    activeVehicle.smartPadConfig.copy(fKeys = SmartPadConfig.defaultFKeysFor(ChassisType.SNOWCAT))
                )
                editingFKeySlot = null
            },
            onDismiss = { editingFKeySlot = null },
        )
    }
}

/**
 * Responsive dashboard: a vehicle overview and a dedicated instruments panel, then
 * four equally sized touch controls. The dashboard can scroll independently of driving controls.
 */
@Composable
private fun ITerminalHeroFrame(
    telemetry: TelemetryPacket,
    telemetryAvailable: Boolean,
    controls: CockpitControlsState,
    preferences: AppPreferences,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val split = maxWidth >= 540.dp
        val stage: @Composable (Modifier) -> Unit = { stageModifier ->
            ITerminalGroomerStage(
                snowcat = controls.snowcat,
                bladePreset = controls.bladePreset,
                aux = controls.aux,
                steerNorm = if (controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive) 0f else (controls.steering + controls.steeringTrim).coerceIn(-1f, 1f),
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                telemetryAvailable = telemetryAvailable,
                throttleNorm = if (controls.isEStop || controls.aux.parkingBrake || !controls.ignitionState.allowsDrive) 0f else controls.throttle,
                modifier = stageModifier,
            )
        }
        val dial: @Composable (Modifier) -> Unit = { dialModifier ->
            ITerminalRoundDial(
                speedText = TelemetryCodec.formatSpeed(telemetry.speedKmh, preferences.unitSystem),
                unitLabel = TelemetryCodec.speedUnitLabel(preferences.unitSystem),
                rpm = telemetry.rpm,
                batteryPct = telemetry.batteryPct,
                powerFraction = (telemetry.hydPressureBar / 100f).coerceIn(0f, 1f),
                pitchDeg = telemetry.pitchDeg,
                rollDeg = telemetry.rollDeg,
                tempText = "${TelemetryCodec.formatTemp(telemetry.motorTempC, preferences.unitSystem)}${TelemetryCodec.tempUnitLabel(preferences.unitSystem)}",
                pressureBar = telemetry.hydPressureBar,
                ecoAutoActive = controls.snowcat.slopeTracer || controls.snowcat.autoTracer,
                telemetryAvailable = telemetryAvailable,
                modifier = dialModifier,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (split) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stage(Modifier.weight(1.25f).fillMaxHeight())
                    dial(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                stage(Modifier.fillMaxWidth().height(194.dp))
                dial(Modifier.fillMaxWidth().height(188.dp))
            }
            ITerminalFourBarDeck(
                snowcat = controls.snowcat,
                winchArmed = controls.aux.winch,
                onUpdateSnowcat = onUpdateSnowcat,
                modifier = Modifier.fillMaxWidth().height(188.dp),
            )
        }
    }
}
