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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.ChannelMode
import com.example.domain.MogKitPresets
import com.example.domain.ConnectionState
import com.example.domain.SmartPadConfig
import com.example.domain.UnimogImplementState
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.SmartPadIsoIcon
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.CockpitControlsState

private const val RAIL_FAV = 0
private const val RAIL_ROAD = 1
private const val RAIL_WORK = 2
private const val RAIL_EQUIP = 3
private const val RAIL_AUDIO = 4
private const val RAIL_MACRO = 5

/**
 * Unimog UNI-TOUCH inspired SmartPad console featuring the classic left navigation rail,
 * right color-coded piano-key switch deck, one-touch automated Macros, and F1–F6 bottom keys.
 */
@Composable
fun UnimogUniTouchSmartPad(
    activeVehicle: VehicleProfile,
    connectionState: ConnectionState,
    controls: CockpitControlsState,
    padConfig: SmartPadConfig,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onCyclePumpMode: () -> Unit,
    onAdjustPumpLevel: (Int) -> Unit,
    onCycleBladePreset: () -> Unit,
    onCycleTrackMode: () -> Unit,
    onToggleExcavatorLayout: () -> Unit,
    onToggleGearboxMode: () -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit = {},
    onSetBladePreset: (BladePreset) -> Unit = {},
    onSaveSmartPadConfig: (SmartPadConfig) -> Unit = {},
    onOpenEditor: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    val uiImp = strings.uniImp
    val rearCh = activeVehicle.channels.firstOrNull { it.mode == ChannelMode.REAR_STEER }
    val frontSteer = (controls.steering + controls.steeringTrim).coerceIn(-1f,1f)
    val rearSteer = MogKitPresets.computeRearSteer(frontSteer,rearCh)
    var activeRail by remember { mutableIntStateOf(RAIL_FAV) }
    var editingFKeySlot by remember { mutableStateOf<Int?>(null) }

    val railItems = listOf(
        Triple(RAIL_FAV, u.railFav, Icons.Filled.Star),
        Triple(RAIL_ROAD, u.railRoad, Icons.Filled.LightMode),
        Triple(RAIL_WORK, u.railWork, Icons.Filled.Build),
        Triple(RAIL_EQUIP, uiImp.railLabel, Icons.Filled.PrecisionManufacturing),
        Triple(RAIL_AUDIO, u.railAudio, Icons.Filled.GraphicEq),
        Triple(RAIL_MACRO, u.railMacro, Icons.Filled.AutoAwesome),
    )

    val tileButtons = when (activeRail) {
        RAIL_FAV -> (padConfig.buttonsForTab(0).take(4) + padConfig.buttonsForTab(1).take(4) + padConfig.buttonsForTab(2).take(2))
            .distinctBy { it.id }
        RAIL_ROAD -> padConfig.buttonsForTab(0)
        RAIL_WORK -> padConfig.buttonsForTab(1)
        RAIL_AUDIO -> padConfig.buttonsForTab(2)
        else -> emptyList()
    }.map { cfg ->
        buildSmartPadItem(
            cfg = cfg,
            aux = controls.aux,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("unitouch_smartpad"),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.smartPadTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    UniTouchBadge(label = u.badge, accent = TelemetryCyan)
                }
                Text(
                    text = activeVehicle.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = if (controls.aux.diffLock) u.diffLocked else "${controls.pumpMode.id} ${controls.pumpLevelPct}%",
                    color = if (controls.aux.diffLock) LinkHealthy else AmberBright,
                )
                IconButton(
                    onClick = onOpenEditor,
                    modifier = Modifier.testTag("smartpad_customize_btn"),
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = strings.smartPad.editBtn, tint = AmberBright)
                }
            }
        }

        if (connectionState.isBenchTest) {
            Spacer(Modifier.height(6.dp))
            BenchTestBanner(onExitClick = onDisconnect)
        }

        Spacer(Modifier.height(10.dp))

        // Dual-area UNI-TOUCH body: Left navigation rail + Right function panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left Vertical Category Rail
            Surface(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight(),
                color = SurfaceArmored,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSteel),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    railItems.forEach { (id, label, icon) ->
                        val selected = activeRail == id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) TelemetryCyan.copy(alpha = 0.16f) else VoidCharcoal)
                                .clickable { activeRail = id }
                                .testTag("unitouch_rail_$id"),
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(3.dp)
                                        .fillMaxHeight(0.62f)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(TelemetryCyan),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) TelemetryCyan else TextSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) TextPrimary else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Right Function Area
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                color = SurfaceArmored,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSteel),
            ) {
                when (activeRail) {
                    RAIL_EQUIP -> UnimogImplementPanel(
                        aux = controls.aux,
                        implements = controls.implements,
                        bladePreset = controls.bladePreset,
                        isSixBySix = rearCh != null,
                        onUpdateAux = onUpdateAux,
                        onUpdateImplements = onUpdateImplements,
                        onSetBladePreset = onSetBladePreset,
                    )
                    RAIL_MACRO -> UniTouchMacroPanel(
                        aux = controls.aux,
                        implements = controls.implements,
                        onUpdateAux = onUpdateAux,
                        onUpdateImplements = onUpdateImplements,
                        onSetBladePreset = onSetBladePreset,
                    )
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (activeRail == RAIL_ROAD || activeRail == RAIL_WORK || activeRail == RAIL_FAV) {
                            item(key = "unitouch_map", span = { GridItemSpan(maxLineSpan) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(u.commandViewLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    UniTouchAxleSchematic(
                                        isSixBySix = rearCh != null,
                                        frontSteerNorm = frontSteer,
                                        rearSteerNorm = rearSteer,
                                        aux = controls.aux,
                                        implements = controls.implements,
                                        modifier = Modifier.fillMaxWidth().height(166.dp),
                                    )
                                }
                            }
                        }
                        items(tileButtons, key = { it.id.id }) { btn ->
                            UniTouchRockerTile(btn = btn)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        UniTouchFunctionKeyBar(
            padConfig = padConfig,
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

    val activeSlot = editingFKeySlot
    if (activeSlot != null) {
        FKeyPickerDialog(
            slotIndex = activeSlot,
            currentId = padConfig.normalizedFKeys(ChassisType.UNIMOG)[activeSlot],
            padConfig = padConfig,
            chassisType = ChassisType.UNIMOG,
            onAssign = { btnId ->
                onSaveSmartPadConfig(padConfig.updateFKey(activeSlot, btnId))
                editingFKeySlot = null
            },
            onResetAll = {
                onSaveSmartPadConfig(
                    padConfig.copy(fKeys = SmartPadConfig.defaultFKeysFor(ChassisType.UNIMOG))
                )
                editingFKeySlot = null
            },
            onDismiss = { editingFKeySlot = null },
        )
    }
}

@Composable
private fun UniTouchRockerTile(btn: SmartPadButtonItem) {
    val bgBrush = if (btn.active) {
        Brush.verticalGradient(listOf(btn.baseColor.copy(alpha = 0.28f), btn.baseColor.copy(alpha = 0.14f)))
    } else {
        Brush.verticalGradient(listOf(SurfaceElevated, VoidCharcoal))
    }
    val interaction = if (btn.isMomentary && btn.onPressChange != null) {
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
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .then(interaction)
            .semantics { contentDescription = "${btn.label} ${btn.channelTag}" }
            .testTag("pad_btn_${btn.id.id}"),
    ) {
        Surface(
            modifier = Modifier.matchParentSize(),
            color = Color.Transparent,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(if (btn.active) 1.5.dp else 1.dp, if (btn.active) btn.baseColor else BorderSteel),
        ) {}
        // Color-coded UNI-TOUCH piano-key top LED strip
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(4.dp)
                .background(if (btn.active) btn.baseColor else btn.baseColor.copy(alpha = 0.28f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmartPadIsoIcon(
                id = btn.id,
                tint = if (btn.active) btn.baseColor else btn.baseColor.copy(alpha = 0.85f),
                modifier = Modifier.size(32.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = btn.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = if (btn.active) btn.baseColor else TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = btn.channelTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp),
                    color = if (btn.active) btn.baseColor.copy(alpha = 0.8f) else TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

private data class UniTouchMacroDef(
    val key: String,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val accent: Color,
    val isActive: (AuxState) -> Boolean,
    val apply: (AuxState) -> AuxState,
)

@Composable
private fun UniTouchMacroPanel(
    aux: AuxState,
    implements: UnimogImplementState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
    onSetBladePreset: (BladePreset) -> Unit,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    val uiImp = strings.uniImp
    val rearCh = activeVehicle.channels.firstOrNull { it.mode == ChannelMode.REAR_STEER }
    val frontSteer = (controls.steering + controls.steeringTrim).coerceIn(-1f,1f)
    val rearSteer = MogKitPresets.computeRearSteer(frontSteer,rearCh)
    val macros = listOf(
        UniTouchMacroDef(
            key = "winter",
            title = uiImp.macroWinterTitle,
            desc = uiImp.macroWinterDesc,
            icon = Icons.Filled.AcUnit,
            accent = TelemetryCyan,
            isActive = { it.beacon && it.lowBeam && it.workFront && it.workRear && it.ptoActive && implements.plowMounted && implements.plowFloat && implements.spreaderActive },
            apply = {
                onSetBladePreset(BladePreset.FLOAT)
                onUpdateImplements {
                    it.copy(
                        plowMounted = true,
                        plowFloat = true,
                        plowHeightPct = 0,
                        spreaderActive = true,
                        spreaderRatePct = 50,
                        spreaderWidthPct = 70,
                        brineSpray = true,
                    )
                }
                it.copy(
                    beacon = true,
                    lights = true,
                    lowBeam = true,
                    workFront = true,
                    workRear = true,
                    ptoActive = true,
                    parkingBrake = false,
                )
            },
        ),
        UniTouchMacroDef(
            key = "transit",
            title = u.macroTransitTitle,
            desc = u.macroTransitDesc,
            icon = Icons.Filled.DirectionsCar,
            accent = LinkHealthy,
            isActive = { it.lowBeam && it.posLights && !it.diffLock && !it.ptoActive && !it.beacon && !it.winch },
            apply = {
                it.copy(
                    lights = true,
                    lowBeam = true,
                    posLights = true,
                    highBeam = false,
                    roofBar = false,
                    workFront = false,
                    workRear = false,
                    beacon = false,
                    hazard = false,
                    diffLock = false,
                    ptoActive = false,
                    winch = false,
                    parkingBrake = false,
                )
            },
        ),
        UniTouchMacroDef(
            key = "crawl",
            title = u.macroCrawlTitle,
            desc = u.macroCrawlDesc,
            icon = Icons.Filled.Terrain,
            accent = AmberPrimary,
            isActive = { it.diffLock && it.lowBeam && it.roofBar && it.workFront && !it.parkingBrake },
            apply = {
                it.copy(
                    diffLock = true,
                    lights = true,
                    lowBeam = true,
                    roofBar = true,
                    workFront = true,
                    parkingBrake = false,
                    hazard = false,
                )
            },
        ),
        UniTouchMacroDef(
            key = "recovery",
            title = u.macroRecoveryTitle,
            desc = u.macroRecoveryDesc,
            icon = Icons.Filled.Nightlight,
            accent = CautionOrange,
            isActive = { it.beacon && it.hazard && it.workFront && it.workRear && it.winch && it.ptoActive },
            apply = {
                it.copy(
                    beacon = true,
                    hazard = true,
                    workFront = true,
                    workRear = true,
                    winch = true,
                    ptoActive = true,
                    lights = true,
                    lowBeam = true,
                )
            },
        ),
        UniTouchMacroDef(
            key = "safe",
            title = u.macroSafeTitle,
            desc = u.macroSafeDesc,
            icon = Icons.Filled.Shield,
            accent = TelemetryCyan,
            isActive = { it.parkingBrake && it.hazard && !it.winch && !it.ptoActive && !it.workFront && !it.workRear },
            apply = {
                it.copy(
                    parkingBrake = true,
                    hazard = true,
                    beacon = false,
                    roofBar = false,
                    highBeam = false,
                    workFront = false,
                    workRear = false,
                    winch = false,
                    ptoActive = false,
                    diffLock = false,
                )
            },
        ),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 2.dp)) {
                Text(u.macroTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(u.macroSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        items(macros, key = { it.key }) { macro ->
            val active = macro.isActive(aux)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onUpdateAux(macro.apply) }
                    .testTag("unitouch_macro_${macro.key}"),
                color = if (active) macro.accent.copy(alpha = 0.16f) else VoidCharcoal,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) macro.accent else BorderSteel),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(macro.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(macro.icon, contentDescription = macro.title, tint = macro.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = macro.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) macro.accent else TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            if (active) {
                                UniTouchBadge(label = u.macroAppliedTag, accent = macro.accent)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(macro.desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
