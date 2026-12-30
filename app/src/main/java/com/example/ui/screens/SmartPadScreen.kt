package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AuxState
import com.example.domain.BladePreset
import com.example.domain.ChassisType
import com.example.domain.ConnectionState
import com.example.domain.SmartPadAccent
import com.example.domain.SmartPadButtonConfig
import com.example.domain.SmartPadButtonId
import com.example.domain.SmartPadConfig
import com.example.domain.UnimogImplementState
import com.example.domain.VehicleProfile
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.SmartPadIsoIcon
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.CockpitControlsState

internal data class SmartPadButtonItem(
    val id: SmartPadButtonId,
    val label: String,
    val channelTag: String,
    val active: Boolean,
    val baseColor: Color,
    val isMomentary: Boolean = false,
    val onPressChange: ((Boolean) -> Unit)? = null,
    val onClick: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPadScreen(
    activeVehicle: VehicleProfile?,
    connectionState: ConnectionState,
    controls: CockpitControlsState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onCyclePumpMode: () -> Unit,
    onAdjustPumpLevel: (Int) -> Unit,
    onCycleBladePreset: () -> Unit,
    onCycleTrackMode: () -> Unit,
    onToggleExcavatorLayout: () -> Unit,
    onToggleGearboxMode: () -> Unit,
    onSaveSmartPadConfig: (SmartPadConfig) -> Unit,
    onDisconnect: () -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit = {},
    onSetBladePreset: (BladePreset) -> Unit = {},
    onUpdateSnowcatState: ((com.example.domain.SnowcatControlState) -> com.example.domain.SnowcatControlState) -> Unit = {},
    onApplySnowcatProfile: (com.example.domain.SnowcatProfile) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditor by remember { mutableStateOf(false) }
    val aux = controls.aux
    val chassis = activeVehicle?.chassisType ?: ChassisType.DUMP_TRUCK
    val padConfig = activeVehicle?.smartPadConfig ?: SmartPadConfig.defaultFor(chassis)

    if (activeVehicle != null && chassis == ChassisType.UNIMOG) {
        UnimogUniTouchSmartPad(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            controls = controls,
            padConfig = padConfig,
            onUpdateAux = onUpdateAux,
            onCyclePumpMode = onCyclePumpMode,
            onAdjustPumpLevel = onAdjustPumpLevel,
            onCycleBladePreset = onCycleBladePreset,
            onCycleTrackMode = onCycleTrackMode,
            onToggleExcavatorLayout = onToggleExcavatorLayout,
            onToggleGearboxMode = onToggleGearboxMode,
            onUpdateImplements = onUpdateImplements,
            onSetBladePreset = onSetBladePreset,
            onSaveSmartPadConfig = onSaveSmartPadConfig,
            onOpenEditor = { showEditor = true },
            onDisconnect = onDisconnect,
            modifier = modifier,
        )
    } else if (activeVehicle != null && chassis == ChassisType.SNOWCAT) {
        SnowcatITerminalSmartPad(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            controls = controls,
            padConfig = padConfig,
            onUpdateAux = onUpdateAux,
            onCyclePumpMode = onCyclePumpMode,
            onAdjustPumpLevel = onAdjustPumpLevel,
            onCycleBladePreset = onCycleBladePreset,
            onCycleTrackMode = onCycleTrackMode,
            onToggleExcavatorLayout = onToggleExcavatorLayout,
            onToggleGearboxMode = onToggleGearboxMode,
            onSetBladePreset = onSetBladePreset,
            onUpdateSnowcatState = onUpdateSnowcatState,
            onApplySnowcatProfile = onApplySnowcatProfile,
            onSaveSmartPadConfig = onSaveSmartPadConfig,
            onOpenEditor = { showEditor = true },
            onDisconnect = onDisconnect,
            modifier = modifier,
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(VoidCharcoal)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.smartPadTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    text = activeVehicle?.let { "${it.name} · ${chassis.name}" } ?: strings.smartPadSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = "${controls.pumpMode.id} ${controls.pumpLevelPct}%",
                    color = AmberBright,
                )
                IconButton(
                    onClick = { showEditor = true },
                    modifier = Modifier.testTag("smartpad_customize_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = strings.smartPad.editBtn,
                        tint = AmberBright,
                    )
                }
            }
        }

        if (connectionState.isBenchTest) {
            Spacer(Modifier.height(8.dp))
            BenchTestBanner(onExitClick = onDisconnect)
        }

        Spacer(Modifier.height(10.dp))

        // 3 Deck Selector Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                0 to strings.padRoadTab,
                1 to strings.padWorkTab,
                2 to strings.padSoundTab,
            ).forEach { (idx, label) ->
                val active = selectedTab == idx
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = idx }
                        .testTag("smartpad_tab_$idx"),
                    color = if (active) AmberContainer else SurfaceArmored,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, if (active) AmberPrimary else BorderSteel),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) AmberBright else TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (selectedTab == 0 || selectedTab == 1) {
            VehicleLightingMapCard(
                chassisType = chassis,
                aux = aux,
                steeringNorm = (controls.steering + controls.steeringTrim).coerceIn(-1f, 1f),
            )
            Spacer(Modifier.height(10.dp))
        }

        val buttons = padConfig.buttonsForTab(selectedTab).map { cfg ->
            buildSmartPadItem(
                cfg = cfg,
                aux = aux,
                controls = controls,
                strings = strings,
                onUpdateAux = onUpdateAux,
                onCyclePumpMode = onCyclePumpMode,
                onAdjustPumpLevel = onAdjustPumpLevel,
                onCycleBladePreset = onCycleBladePreset,
                onCycleTrackMode = onCycleTrackMode,
                onToggleExcavatorLayout = onToggleExcavatorLayout,
                onToggleGearboxMode = onToggleGearboxMode,
            )
        }

        // Tactile Rounded-Square Automotive SmartPad Deck
        if (buttons.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceArmored,
                border = BorderStroke(1.dp, BorderSteel),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = strings.smartPad.emptyTabHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showEditor = true },
                        border = BorderStroke(1.dp, AmberPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = AmberBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.smartPad.editBtn, color = AmberBright)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(buttons, key = { it.id.id }) { btn ->
                    TacticalPadTile(btn = btn)
                }
            }
        }
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = SurfaceArmored,
            contentColor = TextPrimary,
        ) {
            SmartPadEditorSheet(
                initialConfig = padConfig,
                chassisType = chassis,
                initialTab = selectedTab,
                onSave = { updated ->
                    onSaveSmartPadConfig(updated)
                    showEditor = false
                },
                onCancel = { showEditor = false },
            )
        }
    }
}

private fun smartPadChannelTag(id: SmartPadButtonId): String = when (id) {
    SmartPadButtonId.LEFT_TURN -> "CH10"
    SmartPadButtonId.HAZARD -> "CH10 + 11"
    SmartPadButtonId.RIGHT_TURN -> "CH11"
    SmartPadButtonId.POS_LIGHTS -> "CH12"
    SmartPadButtonId.LOW_BEAM -> "CH13"
    SmartPadButtonId.HIGH_BEAM -> "CH14"
    SmartPadButtonId.FOG_LIGHTS -> "CH15"
    SmartPadButtonId.WORK_FRONT -> "CH16"
    SmartPadButtonId.WORK_REAR -> "CH17"
    SmartPadButtonId.BEACON -> "CH18"
    SmartPadButtonId.ROOF_BAR -> "CH19"
    SmartPadButtonId.STOP_REV -> "CH20"
    SmartPadButtonId.BED_UP -> "CH5 +"
    SmartPadButtonId.BED_DOWN -> "CH5 −"
    SmartPadButtonId.RAMP_UP -> "CH6 +"
    SmartPadButtonId.RAMP_DOWN -> "CH6 −"
    SmartPadButtonId.PARK_BRAKE -> "BRAKE"
    SmartPadButtonId.DIFF_LOCK -> "CH9"
    SmartPadButtonId.U_TURN -> "ASSIST"
    SmartPadButtonId.TRAILER_LEGS -> "CH8"
    SmartPadButtonId.PTO -> "CH11"
    SmartPadButtonId.WINCH -> "CH11"
    SmartPadButtonId.PUMP_PLUS -> "CH4 +"
    SmartPadButtonId.PUMP_MINUS -> "CH4 −"
    SmartPadButtonId.ENGINE_START -> "RUN"
    SmartPadButtonId.ENGINE_STOP -> "OFF"
    SmartPadButtonId.HORN -> "CH12"
    SmartPadButtonId.AIR_HORN -> "CH12"
    SmartPadButtonId.CB_RADIO -> "AUDIO"
    SmartPadButtonId.PUMP_MODE -> "CH4"
    SmartPadButtonId.GEARBOX_MODE -> "CH3"
    SmartPadButtonId.BLADE_PRESET -> "BLADE"
    SmartPadButtonId.TRACK_MODE -> "DRIVE"
    SmartPadButtonId.EXC_LAYOUT -> "ISO/SAE"
}

internal fun buildSmartPadItem(
    cfg: SmartPadButtonConfig,
    aux: AuxState,
    controls: CockpitControlsState,
    strings: AppStrings,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onCyclePumpMode: () -> Unit,
    onAdjustPumpLevel: (Int) -> Unit,
    onCycleBladePreset: () -> Unit,
    onCycleTrackMode: () -> Unit,
    onToggleExcavatorLayout: () -> Unit,
    onToggleGearboxMode: () -> Unit,
): SmartPadButtonItem {
    val label = cfg.customLabel.ifBlank { defaultSmartPadLabel(cfg.id, strings) }
    val color = if (cfg.accent == SmartPadAccent.STEEL) TextPrimary.copy(alpha = 0.92f) else cfg.accent.toColor()
    val ch = smartPadChannelTag(cfg.id)
    return when (cfg.id) {
        SmartPadButtonId.POS_LIGHTS -> SmartPadButtonItem(cfg.id, label, ch, aux.posLights, color) {
            onUpdateAux { it.copy(posLights = !it.posLights) }
        }
        SmartPadButtonId.LOW_BEAM -> SmartPadButtonItem(cfg.id, label, ch, aux.lowBeam, color) {
            onUpdateAux { it.copy(lowBeam = !it.lowBeam, lights = !it.lowBeam) }
        }
        SmartPadButtonId.HIGH_BEAM -> SmartPadButtonItem(cfg.id, label, ch, aux.highBeam, color) {
            onUpdateAux { it.copy(highBeam = !it.highBeam) }
        }
        SmartPadButtonId.ROOF_BAR -> SmartPadButtonItem(cfg.id, label, ch, aux.roofBar, color) {
            onUpdateAux { it.copy(roofBar = !it.roofBar) }
        }
        SmartPadButtonId.FOG_LIGHTS -> SmartPadButtonItem(cfg.id, label, ch, aux.fogLights, color) {
            onUpdateAux { it.copy(fogLights = !it.fogLights) }
        }
        SmartPadButtonId.BEACON -> SmartPadButtonItem(cfg.id, label, ch, aux.beacon, color) {
            onUpdateAux { it.copy(beacon = !it.beacon) }
        }
        SmartPadButtonId.WORK_FRONT -> SmartPadButtonItem(cfg.id, label, ch, aux.workFront, color) {
            onUpdateAux { it.copy(workFront = !it.workFront) }
        }
        SmartPadButtonId.WORK_REAR -> SmartPadButtonItem(cfg.id, label, ch, aux.workRear, color) {
            onUpdateAux { it.copy(workRear = !it.workRear) }
        }
        SmartPadButtonId.LEFT_TURN -> SmartPadButtonItem(cfg.id, label, ch, aux.leftTurn, color) {
            onUpdateAux { it.copy(leftTurn = !it.leftTurn, rightTurn = false) }
        }
        SmartPadButtonId.HAZARD -> SmartPadButtonItem(cfg.id, label, ch, aux.hazard, color) {
            onUpdateAux { it.copy(hazard = !it.hazard) }
        }
        SmartPadButtonId.RIGHT_TURN -> SmartPadButtonItem(cfg.id, label, ch, aux.rightTurn, color) {
            onUpdateAux { it.copy(rightTurn = !it.rightTurn, leftTurn = false) }
        }
        SmartPadButtonId.STOP_REV -> SmartPadButtonItem(cfg.id, label, ch, aux.parkingBrake, color) {
            onUpdateAux { it.copy(parkingBrake = !it.parkingBrake) }
        }
        SmartPadButtonId.BED_UP -> SmartPadButtonItem(cfg.id, label, ch, aux.bedUp, color) {
            onUpdateAux { it.copy(bedUp = !it.bedUp, bedDown = false) }
        }
        SmartPadButtonId.BED_DOWN -> SmartPadButtonItem(cfg.id, label, ch, aux.bedDown, color) {
            onUpdateAux { it.copy(bedDown = !it.bedDown, bedUp = false) }
        }
        SmartPadButtonId.RAMP_UP -> SmartPadButtonItem(cfg.id, label, ch, aux.rampUp, color) {
            onUpdateAux { it.copy(rampUp = !it.rampUp, rampDown = false) }
        }
        SmartPadButtonId.RAMP_DOWN -> SmartPadButtonItem(cfg.id, label, ch, aux.rampDown, color) {
            onUpdateAux { it.copy(rampDown = !it.rampDown, rampUp = false) }
        }
        SmartPadButtonId.PARK_BRAKE -> SmartPadButtonItem(cfg.id, label, ch, aux.parkingBrake, color) {
            onUpdateAux { it.copy(parkingBrake = !it.parkingBrake) }
        }
        SmartPadButtonId.DIFF_LOCK -> SmartPadButtonItem(cfg.id, label, ch, aux.diffLock, color) {
            onUpdateAux { it.copy(diffLock = !it.diffLock) }
        }
        SmartPadButtonId.U_TURN -> SmartPadButtonItem(cfg.id, label, ch, aux.uTurnAssist, color) {
            onUpdateAux { it.copy(uTurnAssist = !it.uTurnAssist) }
        }
        SmartPadButtonId.TRAILER_LEGS -> SmartPadButtonItem(cfg.id, label, ch, aux.trailerLegs, color) {
            onUpdateAux { it.copy(trailerLegs = !it.trailerLegs) }
        }
        SmartPadButtonId.PTO -> SmartPadButtonItem(cfg.id, label, ch, aux.ptoActive, color) {
            onUpdateAux { it.copy(ptoActive = !it.ptoActive) }
        }
        SmartPadButtonId.WINCH -> SmartPadButtonItem(cfg.id, label, ch, aux.winch, color) {
            onUpdateAux { it.copy(winch = !it.winch) }
        }
        SmartPadButtonId.PUMP_PLUS -> SmartPadButtonItem(cfg.id, label, ch, false, color) {
            onAdjustPumpLevel(10)
        }
        SmartPadButtonId.PUMP_MINUS -> SmartPadButtonItem(cfg.id, label, ch, false, color) {
            onAdjustPumpLevel(-10)
        }
        SmartPadButtonId.ENGINE_START -> SmartPadButtonItem(cfg.id, label, ch, aux.engineRunning, color) {
            onUpdateAux { it.copy(engineRunning = true) }
        }
        SmartPadButtonId.ENGINE_STOP -> SmartPadButtonItem(cfg.id, label, ch, !aux.engineRunning, color) {
            onUpdateAux { it.copy(engineRunning = false) }
        }
        SmartPadButtonId.HORN -> SmartPadButtonItem(
            id = cfg.id,
            label = label,
            channelTag = ch,
            active = aux.hornActive,
            baseColor = color,
            isMomentary = true,
            onPressChange = { pressed -> onUpdateAux { it.copy(hornActive = pressed) } },
        )
        SmartPadButtonId.AIR_HORN -> SmartPadButtonItem(
            id = cfg.id,
            label = label,
            channelTag = ch,
            active = aux.airHornActive,
            baseColor = color,
            isMomentary = true,
            onPressChange = { pressed -> onUpdateAux { it.copy(airHornActive = pressed) } },
        )
        SmartPadButtonId.CB_RADIO -> SmartPadButtonItem(cfg.id, label, ch, aux.cbRadioActive, color) {
            onUpdateAux { it.copy(cbRadioActive = !it.cbRadioActive) }
        }
        SmartPadButtonId.PUMP_MODE -> SmartPadButtonItem(cfg.id, label, controls.pumpMode.id, true, color) {
            onCyclePumpMode()
        }
        SmartPadButtonId.GEARBOX_MODE -> SmartPadButtonItem(cfg.id, label, controls.gearboxMode.id, true, color) {
            onToggleGearboxMode()
        }
        SmartPadButtonId.BLADE_PRESET -> SmartPadButtonItem(cfg.id, label, controls.bladePreset.id, true, color) {
            onCycleBladePreset()
        }
        SmartPadButtonId.TRACK_MODE -> SmartPadButtonItem(cfg.id, label, controls.trackMode.id, true, color) {
            onCycleTrackMode()
        }
        SmartPadButtonId.EXC_LAYOUT -> SmartPadButtonItem(cfg.id, label, controls.excavatorLayout.id, true, color) {
            onToggleExcavatorLayout()
        }
    }
}

@Composable
private fun TacticalPadTile(btn: SmartPadButtonItem) {
    val bgBrush = if (btn.active) {
        Brush.verticalGradient(
            listOf(
                btn.baseColor.copy(alpha = 0.24f),
                btn.baseColor.copy(alpha = 0.14f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                SurfaceElevated,
                SurfaceArmored,
            )
        )
    }
    val borderColor = if (btn.active) btn.baseColor.copy(alpha = 0.90f) else BorderSteel
    val iconTint = if (btn.active) btn.baseColor else btn.baseColor.copy(alpha = 0.88f)
    val labelColor = if (btn.active) btn.baseColor else TextPrimary
    val subColor = if (btn.active) btn.baseColor.copy(alpha = 0.78f) else TextMuted
    val ledCore = if (btn.active) btn.baseColor else TextMuted.copy(alpha = 0.55f)

    val interactionModifier = if (btn.isMomentary && btn.onPressChange != null) {
        Modifier.pointerInput(btn.id) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                btn.onPressChange.invoke(true)
                try {
                    waitForUpOrCancellation()
                } finally {
                    btn.onPressChange.invoke(false)
                }
            }
        }
    } else {
        Modifier.clickable { btn.onClick() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .then(interactionModifier)
            .semantics { contentDescription = "${btn.label} ${btn.channelTag}" }
            .testTag("pad_btn_${btn.id.id}"),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(if (btn.active) 1.5.dp else 1.dp, borderColor),
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp)) {
                // Top-right LED status dot with soft halo when active
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 0.dp, end = 2.dp)
                        .size(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (btn.active) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(btn.baseColor.copy(alpha = 0.32f)),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ledCore),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    SmartPadIsoIcon(
                        id = btn.id,
                        tint = iconTint,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = btn.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = btn.channelTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = subColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
