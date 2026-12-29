package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.domain.SmartPadButtonId
import com.example.domain.SmartPadConfig
import com.example.domain.SnowcatControlState
import com.example.domain.SnowcatProfile
import com.example.domain.VehicleProfile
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
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import com.example.viewmodel.CockpitControlsState
import kotlin.math.roundToInt

private const val PB_RAIL_FAV = 0
private const val PB_RAIL_BLADE = 1
private const val PB_RAIL_TILLER = 2
private const val PB_RAIL_WINCH = 3
private const val PB_RAIL_LIGHTS = 4
private const val PB_RAIL_ASSIST = 5

/**
 * Polished PistenBully 600 / iTerminal SmartPad for ChassisType.SNOWCAT.
 * Features the alpine-blue interactive cab lighting silhouette map (from PB600 Image 5),
 * live isometric AllWayBlade preview, AlpineFlexTiller & ActiveWinch interactive blue bars,
 * 4 metallic working profiles, and customizable F1–F6 armrest soft keys.
 */
@Composable
fun SnowcatITerminalSmartPad(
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
    onSetBladePreset: (BladePreset) -> Unit = {},
    onUpdateSnowcatState: ((SnowcatControlState) -> SnowcatControlState) -> Unit = {},
    onApplySnowcatProfile: (SnowcatProfile) -> Unit = {},
    onSaveSmartPadConfig: (SmartPadConfig) -> Unit = {},
    onOpenEditor: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val it = strings.iTerminal
    var activeRail by remember { mutableIntStateOf(PB_RAIL_LIGHTS) }
    var editingFKeySlot by remember { mutableStateOf<Int?>(null) }

    val railItems = listOf(
        Triple(PB_RAIL_LIGHTS, it.railLights, Icons.Filled.LightMode),
        Triple(PB_RAIL_BLADE, it.railBlade, Icons.Filled.PrecisionManufacturing),
        Triple(PB_RAIL_TILLER, it.railTiller, Icons.Filled.Grain),
        Triple(PB_RAIL_WINCH, it.railWinch, Icons.Filled.Anchor),
        Triple(PB_RAIL_ASSIST, it.railAssist, Icons.Filled.AutoFixHigh),
        Triple(PB_RAIL_FAV, it.railFav, Icons.Filled.Star),
    )

    val favButtons = remember(padConfig, controls.aux, controls.bladePreset, controls.trackMode, controls.pumpMode, controls.pumpLevelPct, strings) {
        (padConfig.buttonsForTab(0).take(4) + padConfig.buttonsForTab(1).take(4) + padConfig.buttonsForTab(2).take(2))
            .distinctBy { it.id }
            .map { cfg ->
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
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("iterminal_smartpad"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.smartPadTitle, style = MaterialTheme.typography.headlineSmall, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
                    UniTouchBadge(label = it.badge, accent = PBColors.PBRedBright)
                }
                Text(activeVehicle.name, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = controls.snowcat.profile.id,
                    color = if (controls.snowcat.profile == SnowcatProfile.STEEP) PBColors.PBRedBright else PBColors.PBBlueBright,
                )
                IconButton(onClick = onOpenEditor, modifier = Modifier.testTag("smartpad_customize_btn")) {
                    Icon(Icons.Filled.Tune, contentDescription = strings.smartPad.editBtn, tint = AmberBright)
                }
            }
        }

        if (connectionState.isBenchTest) {
            Spacer(Modifier.height(6.dp))
            BenchTestBanner(onExitClick = onDisconnect)
        }

        Spacer(Modifier.height(6.dp))
        ITerminalProfileBar(activeProfile = controls.snowcat.profile, onSelectProfile = onApplySnowcatProfile)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Left brushed-gunmetal navigation rail
            Surface(
                modifier = Modifier.width(74.dp).fillMaxHeight(),
                color = PBColors.MetalDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF525A64)),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    railItems.forEach { (id, label, icon) ->
                        val selected = activeRail == id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) Brush.verticalGradient(listOf(Color(0xFF525A64), Color(0xFF333940)))
                                    else Brush.verticalGradient(listOf(Color(0xFF282D33), Color(0xFF1E2226)))
                                )
                                .border(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) PBColors.PBRedBright else Color(0xFF3F464F),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { activeRail = id }
                                .testTag("iterminal_rail_$id"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 2.dp)) {
                                Icon(icon, contentDescription = label, tint = if (selected) PBColors.TextCrisp else PBColors.TextDim, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) PBColors.PBRedBright else PBColors.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Right iTerminal interactive workspace
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                color = PBColors.MetalDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF525A64)),
            ) {
                when (activeRail) {
                    PB_RAIL_LIGHTS -> ITerminalCabLightingMap(controls.aux, onUpdateAux)
                    PB_RAIL_BLADE -> BladePanel(controls.snowcat, controls.bladePreset, controls.aux, onUpdateSnowcatState, onSetBladePreset)
                    PB_RAIL_TILLER -> TillerPanel(controls.snowcat, onUpdateSnowcatState)
                    PB_RAIL_WINCH -> WinchPanel(controls.snowcat, controls.aux, onUpdateAux, onUpdateSnowcatState)
                    PB_RAIL_ASSIST -> AssistPanel(controls.snowcat, onUpdateSnowcatState)
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(favButtons, key = { it.id.id }) { btn ->
                            ITerminalSwitchTile(btn = btn)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        UniTouchFunctionKeyBar(
            padConfig = padConfig,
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

    val activeSlot = editingFKeySlot
    if (activeSlot != null) {
        FKeyPickerDialog(
            slotIndex = activeSlot,
            currentId = padConfig.normalizedFKeys(ChassisType.SNOWCAT)[activeSlot],
            padConfig = padConfig,
            chassisType = ChassisType.SNOWCAT,
            onAssign = { btnId ->
                onSaveSmartPadConfig(padConfig.updateFKey(activeSlot, btnId))
                editingFKeySlot = null
            },
            onResetAll = {
                onSaveSmartPadConfig(padConfig.copy(fKeys = SmartPadConfig.defaultFKeysFor(ChassisType.SNOWCAT)))
                editingFKeySlot = null
            },
            onDismiss = { editingFKeySlot = null },
        )
    }
}

/**
 * Interactive PistenBully 600 cab silhouette lighting map directly inspired by Image 5!
 * Tap lamp icons positioned around the cab/boom, or pick quick scene presets (1, 2, 3).
 */
@Composable
private fun ITerminalCabLightingMap(
    aux: AuxState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PBColors.AlpineTop, PBColors.AlpineMid, PBColors.AlpineDeep)))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top preset strip (1 / 2 / 3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = LocalAppStrings.current.iTerminal.railLights,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PBColors.TextCrisp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    "1" to { a: AuxState -> a.copy(lights = true, lowBeam = true, posLights = true, highBeam = false, roofBar = false, workFront = false, workRear = false, beacon = true) },
                    "2" to { a: AuxState -> a.copy(lights = true, lowBeam = true, posLights = true, highBeam = false, roofBar = true, workFront = true, workRear = true, beacon = true) },
                    "3" to { a: AuxState -> a.copy(lights = true, lowBeam = true, posLights = true, highBeam = true, roofBar = true, workFront = true, workRear = true, fogLights = true, beacon = true) },
                ).forEach { (num, presetFn) ->
                    Surface(
                        color = Color(0xFF3E454E),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .width(48.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { onUpdateAux(presetFn) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(num, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold), color = PBColors.TextCrisp)
                        }
                    }
                }
            }
        }

        // Cab silhouette with live lamp cones + positioned clickable buttons
        Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Stylized side-profile PistenBully cab & winch boom silhouette (grey metallic like Image 5)
                val cab = Path().apply {
                    moveTo(w * 0.22f, h * 0.88f)
                    lineTo(w * 0.25f, h * 0.42f)
                    lineTo(w * 0.60f, h * 0.34f)
                    lineTo(w * 0.78f, h * 0.56f)
                    lineTo(w * 0.72f, h * 0.88f)
                    close()
                }
                drawPath(cab, color = Color(0xFF94A3B8).copy(alpha = 0.75f))
                drawPath(cab, color = Color(0xFF1E293B), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                // Tinted side glass
                val glass = Path().apply {
                    moveTo(w * 0.27f, h * 0.82f)
                    lineTo(w * 0.29f, h * 0.48f)
                    lineTo(w * 0.55f, h * 0.43f)
                    lineTo(w * 0.62f, h * 0.82f)
                    close()
                }
                drawPath(glass, color = Color(0xFF334155))
                // Sweeping roof winch boom arm
                val boom = Path().apply {
                    moveTo(w * 0.14f, h * 0.44f)
                    quadraticTo(w * 0.46f, h * 0.20f, w * 0.80f, h * 0.30f)
                }
                drawPath(boom, color = Color(0xFFCBD5E1), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                drawPath(boom, color = Color(0xFF1E293B), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))

                // Glowing lamp halos when active
                if (aux.beacon) drawCircle(PBColors.PBAmber.copy(alpha = 0.48f), 20.dp.toPx(), Offset(w * 0.50f, h * 0.16f))
                if (aux.roofBar) drawCircle(PBColors.PBBlueBright.copy(alpha = 0.42f), 24.dp.toPx(), Offset(w * 0.14f, h * 0.32f))
                if (aux.lowBeam || aux.highBeam) drawCircle(PBColors.PBYellow.copy(alpha = 0.42f), 28.dp.toPx(), Offset(w * 0.18f, h * 0.64f))
                if (aux.workRear) drawCircle(PBColors.PBBlueBright.copy(alpha = 0.42f), 24.dp.toPx(), Offset(w * 0.86f, h * 0.56f))
            }

            // Clean tactile 2-row lamp control overlay matching real cab zones
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Roof & Front Bar Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CabLampButton(SmartPadButtonId.ROOF_BAR, aux.roofBar, PBColors.PBBlueBright) {
                        onUpdateAux { it.copy(roofBar = !it.roofBar) }
                    }
                    CabLampButton(SmartPadButtonId.BEACON, aux.beacon, PBColors.PBAmber) {
                        onUpdateAux { it.copy(beacon = !it.beacon) }
                    }
                    CabLampButton(SmartPadButtonId.WORK_REAR, aux.workRear, PBColors.PBBlueBright) {
                        onUpdateAux { it.copy(workRear = !it.workRear) }
                    }
                }
                // Main Beam & Aux Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CabLampButton(SmartPadButtonId.POS_LIGHTS, aux.posLights, PBColors.PBGreen) {
                        onUpdateAux { it.copy(posLights = !it.posLights) }
                    }
                    CabLampButton(SmartPadButtonId.LOW_BEAM, aux.lowBeam, PBColors.PBYellow) {
                        onUpdateAux { it.copy(lowBeam = !it.lowBeam, lights = !it.lowBeam) }
                    }
                    CabLampButton(SmartPadButtonId.HIGH_BEAM, aux.highBeam, PBColors.PBBlueBright) {
                        onUpdateAux { it.copy(highBeam = !it.highBeam) }
                    }
                }
                // Lower Front Work / Fog / Hazard Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CabLampButton(SmartPadButtonId.WORK_FRONT, aux.workFront, PBColors.PBBlueBright) {
                        onUpdateAux { it.copy(workFront = !it.workFront) }
                    }
                    CabLampButton(SmartPadButtonId.FOG_LIGHTS, aux.fogLights, PBColors.PBYellow) {
                        onUpdateAux { it.copy(fogLights = !it.fogLights) }
                    }
                    CabLampButton(SmartPadButtonId.HAZARD, aux.hazard, PBColors.PBRedBright) {
                        onUpdateAux { it.copy(hazard = !it.hazard) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CabLampButton(
    id: SmartPadButtonId,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val label = defaultSmartPadLabel(id, LocalAppStrings.current)
    Surface(
        modifier = Modifier
            .size(width = 74.dp, height = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .testTag("pad_btn_${id.id}"),
        color = if (active) accent.copy(alpha = 0.28f) else Color(0xCC28313A),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (active) 2.dp else 1.2.dp, if (active) accent else Color.White.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SmartPadIsoIcon(
                id = id,
                tint = if (active) accent else PBColors.TextCrisp,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = if (active) PBColors.TextCrisp else PBColors.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BladePanel(
    cat: SnowcatControlState,
    bladePreset: BladePreset,
    aux: AuxState,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
    onSetBladePreset: (BladePreset) -> Unit,
) {
    val it = LocalAppStrings.current.iTerminal
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(it.bladeTitle, style = MaterialTheme.typography.titleSmall, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            ITerminalGroomerStage(
                snowcat = cat,
                bladePreset = bladePreset,
                aux = aux,
                steerNorm = 0f,
                pitchDeg = 0f,
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )
        }
        item {
            Text(it.bladeModeLabel, style = MaterialTheme.typography.labelSmall, color = PBColors.TextDim)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BladePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = bladePreset == preset,
                        onClick = { onSetBladePreset(preset) },
                        label = { Text(preset.id, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AmberContainer, selectedLabelColor = AmberBright),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(it.bladeHeightLabel, style = MaterialTheme.typography.labelMedium, color = PBColors.TextCrisp)
                Text("${cat.bladeHeightPct}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = PBColors.PBBlueBright)
            }
            Slider(
                value = cat.bladeHeightPct.toFloat(),
                onValueChange = { v -> onUpdateSnowcat { it.copy(bladeHeightPct = v.roundToInt()) } },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = PBColors.PBBlueBright, activeTrackColor = PBColors.PBBlue),
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(it.bladeTiltLabel, style = MaterialTheme.typography.labelMedium, color = PBColors.TextCrisp)
                Text("${cat.bladeTiltDeg}°", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = PBColors.PBYellow)
            }
            Slider(
                value = cat.bladeTiltDeg.toFloat(),
                onValueChange = { v -> onUpdateSnowcat { it.copy(bladeTiltDeg = v.roundToInt()) } },
                valueRange = -30f..30f,
                colors = SliderDefaults.colors(thumbColor = PBColors.PBYellow, activeTrackColor = PBColors.PBYellow),
            )
            OutlinedButton(
                onClick = { onUpdateSnowcat { it.copy(bladeTiltDeg = 0) } },
                border = BorderStroke(1.dp, Color(0xFF64748B)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(it.bladeCenterBtn, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TillerPanel(
    cat: SnowcatControlState,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
) {
    val it = LocalAppStrings.current.iTerminal
    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(it.tillerTitle, style = MaterialTheme.typography.titleSmall, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdateSnowcat { it.copy(tillerActive = !it.tillerActive) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (cat.tillerActive) PBColors.PBRed else SurfaceElevated,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(it.tillerActiveBtn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { onUpdateSnowcat { it.copy(tillerLowered = !it.tillerLowered) } },
                border = BorderStroke(1.5.dp, if (cat.tillerLowered) PBColors.PBYellow else Color(0xFF64748B)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(if (cat.tillerLowered) it.tillerLowerBtn else it.tillerRaiseBtn, color = if (cat.tillerLowered) PBColors.PBYellow else PBColors.TextDim, fontWeight = FontWeight.Bold)
            }
        }
        // Twin tall interactive PistenBully blue bars!
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ITerminalVerticalBar(
                icon = Icons.Filled.Grain,
                label = it.tillerRpmLabel,
                value = cat.tillerRpmPct,
                active = cat.tillerActive,
                onValueChange = { v -> onUpdateSnowcat { it.copy(tillerRpmPct = v, tillerActive = v > 0) } },
                modifier = Modifier.weight(1f),
            )
            ITerminalVerticalBar(
                icon = Icons.Filled.PrecisionManufacturing,
                label = it.tillerPressureLabel,
                value = cat.tillerPressurePct,
                active = cat.tillerActive && cat.tillerLowered,
                onValueChange = { v -> onUpdateSnowcat { it.copy(tillerPressurePct = v) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WinchPanel(
    cat: SnowcatControlState,
    aux: AuxState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
) {
    val it = LocalAppStrings.current.iTerminal
    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(it.winchTitle, style = MaterialTheme.typography.titleSmall, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdateAux { it.copy(winch = !it.winch) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (aux.winch) PBColors.PBBlue else SurfaceElevated,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(it.winchEnableBtn, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { onUpdateSnowcat { it.copy(winchAuto = !it.winchAuto) } },
                border = BorderStroke(1.5.dp, if (cat.winchAuto) PBColors.PBYellow else Color(0xFF64748B)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(it.winchAutoBtn, color = if (cat.winchAuto) PBColors.PBYellow else PBColors.TextDim, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.Center) {
            ITerminalVerticalBar(
                icon = Icons.Filled.Anchor,
                label = it.winchTensionLabel,
                value = cat.winchTensionPct,
                active = aux.winch,
                onValueChange = { v -> onUpdateSnowcat { it.copy(winchTensionPct = v) } },
                modifier = Modifier.width(120.dp),
            )
        }
        OutlinedButton(
            onClick = {
                onUpdateAux { it.copy(winch = false) }
                onUpdateSnowcat { it.copy(winchAuto = false, winchTensionPct = 0) }
            },
            border = BorderStroke(1.5.dp, PBColors.PBAmber),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = PBColors.PBAmber, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(it.winchReleaseBtn, color = PBColors.PBAmber, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AssistPanel(
    cat: SnowcatControlState,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
) {
    val it = LocalAppStrings.current.iTerminal
    val items = listOf(
        Triple(it.slopeTracerLabel, it.slopeTracerDesc, cat.slopeTracer) to { onUpdateSnowcat { s -> s.copy(slopeTracer = !s.slopeTracer) } },
        Triple(it.autoTracerLabel, it.autoTracerDesc, cat.autoTracer) to { onUpdateSnowcat { s -> s.copy(autoTracer = !s.autoTracer) } },
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(it.assistTitle, style = MaterialTheme.typography.titleSmall, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold)
        }
        items.forEachIndexed { idx, (meta, toggle) ->
            val (title, desc, active) = meta
            val badgeChar = if (idx == 0) "S" else "A"
            val accent = if (idx == 0) PBColors.PBBlueBright else PBColors.PBYellow
            item {
                Surface(
                    color = if (active) accent.copy(alpha = 0.16f) else PBColors.MetalRecess,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, if (active) accent else Color(0xFF475569)),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = toggle),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(if (active) accent else Color(0xFF334155)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(badgeChar, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (active) Color(0xFF0F172A) else PBColors.TextDim)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = if (active) accent else PBColors.TextCrisp, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = PBColors.TextDim)
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { toggle() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0F172A), checkedTrackColor = accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ITerminalSwitchTile(btn: SmartPadButtonItem) {
    val bgBrush = if (btn.active) {
        Brush.verticalGradient(listOf(btn.baseColor.copy(alpha = 0.28f), btn.baseColor.copy(alpha = 0.14f)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF383E46), PBColors.MetalRecess))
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
            .testTag("pad_btn_${btn.id.id}"),
    ) {
        Surface(
            modifier = Modifier.matchParentSize(),
            color = Color.Transparent,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(if (btn.active) 1.6.dp else 1.dp, if (btn.active) btn.baseColor else Color(0xFF4F565E)),
        ) {}
        Box(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(4.dp)
                .background(if (btn.active) btn.baseColor else btn.baseColor.copy(alpha = 0.25f)),
        )
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.Center).padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmartPadIsoIcon(id = btn.id, tint = if (btn.active) btn.baseColor else PBColors.TextCrisp, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(btn.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = if (btn.active) btn.baseColor else PBColors.TextCrisp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(btn.channelTag, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp), color = if (btn.active) btn.baseColor.copy(alpha = 0.85f) else PBColors.TextDim, maxLines = 1)
            }
        }
    }
}
