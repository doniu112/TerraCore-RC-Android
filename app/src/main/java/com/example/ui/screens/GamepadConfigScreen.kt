package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.ControlLayer
import com.example.domain.GamepadAction
import com.example.domain.GamepadBinding
import com.example.domain.GamepadConfig
import com.example.domain.GamepadControl
import com.example.domain.GamepadLiveState
import com.example.domain.GamepadType
import com.example.domain.TelemetryCodec
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal

private fun layerAccent(layer: ControlLayer): Color = when (layer) {
    ControlLayer.STD -> AmberPrimary
    ControlLayer.L1 -> TelemetryCyan
    ControlLayer.R1 -> LinkHealthy
}

@Composable
fun GamepadConfigScreen(
    activeVehicle: VehicleProfile?,
    gamepadType: GamepadType,
    activeLayer: ControlLayer,
    liveState: GamepadLiveState,
    onSelectGamepadType: (GamepadType) -> Unit,
    onSelectLayer: (ControlLayer) -> Unit,
    onSaveBinding: (GamepadBinding) -> Unit,
    onResetLayer: (ControlLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val config = activeVehicle?.gamepadConfig ?: GamepadConfig()
    var selectedControl by remember { mutableStateOf(GamepadControl.CROSS) }
    val currentBinding = config.bindingFor(activeLayer, selectedControl)
    val accent = layerAccent(activeLayer)

    var editAction by remember(activeLayer, selectedControl, currentBinding) {
        mutableStateOf(currentBinding.action)
    }
    var editInvert by remember(activeLayer, selectedControl, currentBinding) {
        mutableStateOf(currentBinding.invert)
    }
    var editDeadzone by remember(activeLayer, selectedControl, currentBinding) {
        mutableFloatStateOf(currentBinding.deadzonePct.toFloat())
    }
    var editExpo by remember(activeLayer, selectedControl, currentBinding) {
        mutableFloatStateOf(currentBinding.expoPct.toFloat())
    }

    val layerBindings = remember(config, activeLayer) {
        GamepadControl.entries.map { ctrl -> config.bindingFor(activeLayer, ctrl) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.gamepadTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(strings.gamepadSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    label = if (liveState.deviceName != null) "PAD ON" else "READY",
                    color = if (liveState.deviceName != null) LinkHealthy else AmberBright,
                )
            }
            if (liveState.deviceName != null) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = LinkHealthy, modifier = Modifier.size(16.dp))
                    Text(liveState.deviceName, style = MaterialTheme.typography.labelSmall, color = LinkHealthy)
                }
            }
        }

        // PS5 DualSense / Xbox Series Selector
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GamepadType.entries.forEach { type ->
                    val selected = gamepadType == type
                    val typeColor = if (type == GamepadType.XBOX) LinkHealthy else TelemetryCyan
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectGamepadType(type) }
                            .testTag("gamepad_type_${type.id.lowercase()}"),
                        color = if (selected) typeColor.copy(alpha = 0.2f) else SurfaceArmored,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) typeColor else BorderSteel),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = if (selected) typeColor else TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) typeColor else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Layer Switcher Strip (STD / L1-LB / R1-RB)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlLayer.entries.forEach { layer ->
                        val isActive = layer == activeLayer
                        val color = layerAccent(layer)
                        val title = when (layer) {
                            ControlLayer.STD -> "STD"
                            ControlLayer.L1 -> if (gamepadType == GamepadType.XBOX) "LB" else "L1"
                            ControlLayer.R1 -> if (gamepadType == GamepadType.XBOX) "RB" else "R1"
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectLayer(layer) }
                                .testTag("gamepad_layer_${layer.id.lowercase()}"),
                            color = if (isActive) color.copy(alpha = 0.2f) else SurfaceArmored,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) color else BorderSteel),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isActive) color else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when (layer) {
                                        ControlLayer.STD -> "DRIVE"
                                        ControlLayer.L1 -> "HYD"
                                        ControlLayer.R1 -> "AUX"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) color.copy(alpha = 0.9f) else TextMuted,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = when (activeLayer) {
                        ControlLayer.STD -> strings.gamepadLayerStdDesc
                        ControlLayer.L1 -> strings.gamepadLayerL1Desc
                        ControlLayer.R1 -> strings.gamepadLayerR1Desc
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.9f),
                )
            }
        }

        // Photorealistic Interactive Controller Visual (PS5 DualSense or Xbox Series)
        item {
            ControllerInteractiveCard(
                gamepadType = gamepadType,
                layer = activeLayer,
                accent = accent,
                selectedControl = selectedControl,
                liveState = liveState,
                config = config,
                onSelectControl = { selectedControl = it },
            )
        }

        // Quick Stick & Trigger Axis Selector Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    GamepadControl.L_STICK_X,
                    GamepadControl.L_STICK_Y,
                    GamepadControl.R_STICK_X,
                    GamepadControl.R_STICK_Y,
                    GamepadControl.L2,
                    GamepadControl.R2,
                    GamepadControl.L1,
                    GamepadControl.R1,
                ).forEach { ctrl ->
                    val isSelected = selectedControl == ctrl
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedControl = ctrl },
                        label = {
                            Text(
                                "${ctrl.symbolFor(gamepadType)} · ${config.bindingFor(activeLayer, ctrl).action.id}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gp_chip_${ctrl.id}"),
                    )
                }
            }
        }

        // Selected Control Mapping Editor
        item {
            val layerLabel = when (activeLayer) {
                ControlLayer.STD -> "STD"
                ControlLayer.L1 -> if (gamepadType == GamepadType.XBOX) "LB" else "L1"
                ControlLayer.R1 -> if (gamepadType == GamepadType.XBOX) "RB" else "R1"
            }
            TacticalCard(borderColor = accent.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.2f))
                                .border(1.5.dp, accent, RoundedCornerShape(10.dp)),
                        ) {
                            Text(
                                text = selectedControl.symbolFor(gamepadType),
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MonoFontFamily,
                                fontSize = 14.sp,
                            )
                        }
                        Column {
                            Text(
                                text = "$layerLabel · ${selectedControl.nameFor(gamepadType)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = editAction.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    }
                    StatusPill(
                        label = if (selectedControl.isAxis) "AXIS" else "BTN",
                        color = if (selectedControl.isAxis) TelemetryCyan else AmberBright,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(strings.gamepadActionLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Spacer(Modifier.height(6.dp))

                val relevantActions = remember(selectedControl) {
                    if (selectedControl.isAxis) {
                        GamepadAction.entries.filter { it == GamepadAction.NONE || it.isAxisAction }
                    } else {
                        GamepadAction.entries.filter { !it.isAxisAction }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    relevantActions.forEach { act ->
                        val active = editAction == act
                        FilterChip(
                            selected = active,
                            onClick = { editAction = act },
                            label = { Text(act.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gp_action_${act.id}"),
                        )
                    }
                }

                if (selectedControl.isAxis) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.gamepadInvertLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Switch(
                            checked = editInvert,
                            onCheckedChange = { editInvert = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidCharcoal,
                                checkedTrackColor = accent,
                            ),
                        )
                    }
                    AxisSliderRow(
                        label = strings.gamepadDeadzoneLabel,
                        valueText = "${editDeadzone.toInt()}%",
                        value = editDeadzone,
                        range = 0f..25f,
                        accent = accent,
                        onChange = { editDeadzone = it },
                    )
                    AxisSliderRow(
                        label = strings.gamepadExpoLabel,
                        valueText = "${editExpo.toInt()}%",
                        value = editExpo,
                        range = 0f..80f,
                        accent = accent,
                        onChange = { editExpo = it },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(strings.gamepadCurveLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(Modifier.height(4.dp))
                    ResponseCurveCanvas(
                        deadzonePct = editDeadzone.toInt(),
                        expoPct = editExpo.toInt(),
                        invert = editInvert,
                        liveInput = when (selectedControl) {
                            GamepadControl.L_STICK_X -> liveState.leftStickX
                            GamepadControl.L_STICK_Y -> -liveState.leftStickY
                            GamepadControl.R_STICK_X -> liveState.rightStickX
                            GamepadControl.R_STICK_Y -> -liveState.rightStickY
                            GamepadControl.L2 -> liveState.l2
                            GamepadControl.R2 -> liveState.r2
                            else -> 0f
                        },
                        accent = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onResetLayer(activeLayer) },
                        border = BorderStroke(1.dp, BorderSteel),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.44f)
                            .heightIn(min = 48.dp)
                            .testTag("gp_reset_layer_btn"),
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.gamepadResetLayerBtn, color = TextSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onSaveBinding(
                                GamepadBinding(
                                    layer = activeLayer,
                                    control = selectedControl,
                                    action = editAction,
                                    invert = editInvert,
                                    deadzonePct = editDeadzone.toInt(),
                                    expoPct = editExpo.toInt(),
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidCharcoal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.56f)
                            .heightIn(min = 48.dp)
                            .testTag("gp_save_binding_btn"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.gamepadSaveBtn, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        // Layer Summary List
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Gamepad, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = "${strings.gamepadLayerSummary} · ${activeLayer.id}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
            }
        }

        items(layerBindings, key = { "${it.layer.id}_${it.control.id}" }) { binding ->
            val isSelected = binding.control == selectedControl
            val isPressed = binding.control in liveState.pressedControls
            TacticalCard(
                borderColor = when {
                    isPressed -> LinkHealthy
                    isSelected -> accent
                    else -> BorderSteel
                },
                contentPadding = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedControl = binding.control },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.22f) else SurfaceElevated),
                        ) {
                            Text(
                                text = binding.control.symbolFor(gamepadType),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) accent else TextPrimary,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column {
                            Text(binding.control.nameFor(gamepadType), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = binding.action.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (binding.action == GamepadAction.NONE) TextMuted else TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = if (binding.control.isAxis) {
                            "DZ ${binding.deadzonePct}% · E${binding.expoPct}%${if (binding.invert) " · INV" else ""}"
                        } else {
                            binding.action.id
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = if (isPressed) LinkHealthy else TextSecondary,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

private data class HotspotSpec(
    val control: GamepadControl,
    val xFrac: Float,
    val yFrac: Float,
    val color: Color,
)

@Composable
private fun ControllerInteractiveCard(
    gamepadType: GamepadType,
    layer: ControlLayer,
    accent: Color,
    selectedControl: GamepadControl,
    liveState: GamepadLiveState,
    config: GamepadConfig,
    onSelectControl: (GamepadControl) -> Unit,
) {
    val strings = LocalAppStrings.current
    val drawableRes = if (gamepadType == GamepadType.XBOX) {
        R.drawable.img_pad_xbox_1798448869333
    } else {
        R.drawable.img_pad_ps5_1798448868715
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null

    val dpadHotspots = if (gamepadType == GamepadType.XBOX) {
        listOf(
            HotspotSpec(GamepadControl.DPAD_UP, 0.408f, 0.485f, accent),
            HotspotSpec(GamepadControl.DPAD_DOWN, 0.408f, 0.605f, accent),
            HotspotSpec(GamepadControl.DPAD_LEFT, 0.376f, 0.545f, accent),
            HotspotSpec(GamepadControl.DPAD_RIGHT, 0.440f, 0.545f, accent),
        )
    } else {
        listOf(
            HotspotSpec(GamepadControl.DPAD_UP, 0.318f, 0.345f, accent),
            HotspotSpec(GamepadControl.DPAD_DOWN, 0.318f, 0.475f, accent),
            HotspotSpec(GamepadControl.DPAD_LEFT, 0.285f, 0.410f, accent),
            HotspotSpec(GamepadControl.DPAD_RIGHT, 0.352f, 0.410f, accent),
        )
    }

    val faceHotspots = if (gamepadType == GamepadType.XBOX) {
        listOf(
            HotspotSpec(GamepadControl.TRIANGLE, 0.658f, 0.285f, AmberBright), // Y
            HotspotSpec(GamepadControl.CROSS, 0.658f, 0.455f, LinkHealthy),    // A
            HotspotSpec(GamepadControl.SQUARE, 0.618f, 0.370f, TelemetryCyan), // X
            HotspotSpec(GamepadControl.CIRCLE, 0.698f, 0.370f, CriticalCrimson), // B
        )
    } else {
        listOf(
            HotspotSpec(GamepadControl.TRIANGLE, 0.674f, 0.320f, LinkHealthy),   // △
            HotspotSpec(GamepadControl.CROSS, 0.674f, 0.490f, TelemetryCyan),    // ✕
            HotspotSpec(GamepadControl.SQUARE, 0.633f, 0.405f, AmberBright),     // □
            HotspotSpec(GamepadControl.CIRCLE, 0.713f, 0.405f, CriticalCrimson), // ○
        )
    }

    val leftStickPos = if (gamepadType == GamepadType.XBOX) 0.342f to 0.365f else 0.408f to 0.565f
    val rightStickPos = if (gamepadType == GamepadType.XBOX) 0.585f to 0.545f else 0.592f to 0.565f

    TacticalCard(borderColor = accent.copy(alpha = 0.65f), contentPadding = 10.dp) {
        // Top shoulder bumpers & triggers row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShoulderButton(
                    label = GamepadControl.L2.symbolFor(gamepadType),
                    subLabel = config.bindingFor(layer, GamepadControl.L2).action.id,
                    analogFill = liveState.l2,
                    selected = selectedControl == GamepadControl.L2,
                    pressed = liveState.l2 > 0.1f,
                    accent = accent,
                    onClick = { onSelectControl(GamepadControl.L2) },
                )
                ShoulderButton(
                    label = GamepadControl.L1.symbolFor(gamepadType),
                    subLabel = config.bindingFor(layer, GamepadControl.L1).action.id,
                    analogFill = null,
                    selected = selectedControl == GamepadControl.L1,
                    pressed = GamepadControl.L1 in liveState.pressedControls || layer == ControlLayer.L1,
                    accent = TelemetryCyan,
                    onClick = { onSelectControl(GamepadControl.L1) },
                )
            }
            Text(
                text = strings.gamepadTapHint,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShoulderButton(
                    label = GamepadControl.R1.symbolFor(gamepadType),
                    subLabel = config.bindingFor(layer, GamepadControl.R1).action.id,
                    analogFill = null,
                    selected = selectedControl == GamepadControl.R1,
                    pressed = GamepadControl.R1 in liveState.pressedControls || layer == ControlLayer.R1,
                    accent = LinkHealthy,
                    onClick = { onSelectControl(GamepadControl.R1) },
                )
                ShoulderButton(
                    label = GamepadControl.R2.symbolFor(gamepadType),
                    subLabel = config.bindingFor(layer, GamepadControl.R2).action.id,
                    analogFill = liveState.r2,
                    selected = selectedControl == GamepadControl.R2,
                    pressed = liveState.r2 > 0.1f,
                    accent = accent,
                    onClick = { onSelectControl(GamepadControl.R2) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Photorealistic controller image with aligned interactive button overlays
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
        ) {
            val w = maxWidth
            val h = maxHeight

            AsyncImage(
                model = drawableRes,
                contentDescription = gamepadType.label,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Active Layer Pill badge inside top center
            Surface(
                color = VoidCharcoal.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.8f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            ) {
                Text(
                    text = "${gamepadType.id} · LAYER ${layer.id}",
                    color = accent,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }

            // D-Pad Hotspots
            dpadHotspots.forEach { spec ->
                OverlayHotspot(
                    label = spec.control.symbolFor(gamepadType),
                    x = w * spec.xFrac,
                    y = h * spec.yFrac,
                    selected = selectedControl == spec.control,
                    pressed = spec.control in liveState.pressedControls,
                    accent = spec.color,
                    visualSize = 20.dp,
                    onClick = { onSelectControl(spec.control) },
                )
            }

            // Face Button Hotspots
            faceHotspots.forEach { spec ->
                OverlayHotspot(
                    label = spec.control.symbolFor(gamepadType),
                    x = w * spec.xFrac,
                    y = h * spec.yFrac,
                    selected = selectedControl == spec.control,
                    pressed = spec.control in liveState.pressedControls,
                    accent = spec.color,
                    visualSize = 23.dp,
                    onClick = { onSelectControl(spec.control) },
                )
            }

            // Left & Right Analog Stick Live Overlays
            StickOverlayRing(
                label = "L",
                x = w * leftStickPos.first,
                y = h * leftStickPos.second,
                stickX = liveState.leftStickX,
                stickY = liveState.leftStickY,
                selected = selectedControl == GamepadControl.L_STICK_X || selectedControl == GamepadControl.L_STICK_Y,
                accent = accent,
                onClick = {
                    val next = if (selectedControl == GamepadControl.L_STICK_X) GamepadControl.L_STICK_Y else GamepadControl.L_STICK_X
                    onSelectControl(next)
                },
            )
            StickOverlayRing(
                label = "R",
                x = w * rightStickPos.first,
                y = h * rightStickPos.second,
                stickX = liveState.rightStickX,
                stickY = liveState.rightStickY,
                selected = selectedControl == GamepadControl.R_STICK_X || selectedControl == GamepadControl.R_STICK_Y,
                accent = accent,
                onClick = {
                    val next = if (selectedControl == GamepadControl.R_STICK_X) GamepadControl.R_STICK_Y else GamepadControl.R_STICK_X
                    onSelectControl(next)
                },
            )
        }
    }
}

@Composable
private fun ShoulderButton(
    label: String,
    subLabel: String,
    analogFill: Float?,
    selected: Boolean,
    pressed: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("gp_shoulder_$label"),
        color = when {
            pressed -> accent.copy(alpha = 0.32f)
            selected -> accent.copy(alpha = 0.18f)
            else -> SurfaceElevated
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (selected || pressed) 2.dp else 1.dp, if (selected || pressed) accent else BorderSteel),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (analogFill != null && analogFill > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(accent.copy(alpha = (analogFill * 0.45f).coerceIn(0f, 0.45f)))
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (selected || pressed) accent else TextPrimary)
                Text(subLabel, fontSize = 8.sp, color = TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun OverlayHotspot(
    label: String,
    x: Dp,
    y: Dp,
    selected: Boolean,
    pressed: Boolean,
    accent: Color,
    visualSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(x = x - 24.dp, y = y - 24.dp)
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    when {
                        pressed -> accent.copy(alpha = 0.92f)
                        selected -> accent.copy(alpha = 0.42f)
                        else -> VoidCharcoal.copy(alpha = 0.42f)
                    }
                )
                .border(
                    width = if (selected || pressed) 2.dp else 1.dp,
                    color = if (selected || pressed) accent else accent.copy(alpha = 0.55f),
                    shape = CircleShape,
                ),
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (pressed) VoidCharcoal else if (selected) Color.White else accent,
            )
        }
    }
}

@Composable
private fun StickOverlayRing(
    label: String,
    x: Dp,
    y: Dp,
    stickX: Float,
    stickY: Float,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(x = x - 28.dp, y = y - 28.dp)
            .minimumInteractiveComponentSize()
            .size(56.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Canvas(modifier = Modifier.size(42.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = if (selected) accent else accent.copy(alpha = 0.55f),
                radius = r - 1.dp.toPx(),
                center = c,
                style = Stroke(width = if (selected) 2.5.dp.toPx() else 1.5.dp.toPx()),
            )
            val travel = r * 0.48f
            val dotCenter = Offset(c.x + stickX.coerceIn(-1f, 1f) * travel, c.y + stickY.coerceIn(-1f, 1f) * travel)
            drawCircle(
                color = if (selected) accent else LinkHealthy,
                radius = 4.5.dp.toPx(),
                center = dotCenter,
            )
        }
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily,
            color = if (selected) accent else Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 3.dp),
        )
    }
}

@Composable
private fun AxisSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = accent, fontFamily = MonoFontFamily)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SurfaceElevated,
            ),
        )
    }
}

@Composable
private fun ResponseCurveCanvas(
    deadzonePct: Int,
    expoPct: Int,
    invert: Boolean,
    liveInput: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VoidCharcoal)
            .border(1.dp, BorderSteel, RoundedCornerShape(8.dp)),
    ) {
        val w = size.width
        val h = size.height
        val pad = 8.dp.toPx()
        val plotW = w - pad * 2
        val plotH = h - pad * 2
        val cx = w / 2f
        val cy = h / 2f

        drawLine(BorderSteel, Offset(pad, cy), Offset(w - pad, cy), 1.dp.toPx())
        drawLine(BorderSteel, Offset(cx, pad), Offset(cx, h - pad), 1.dp.toPx())

        val dzPx = (deadzonePct / 100f).coerceIn(0f, 0.3f) * (plotW / 2f)
        drawRect(
            color = accent.copy(alpha = 0.12f),
            topLeft = Offset(cx - dzPx, pad),
            size = Size(dzPx * 2, plotH),
        )

        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val raw = -1f + (2f * i / steps)
            val out = TelemetryCodec.shapeAxis(raw, deadzonePct, expoPct, invert)
            val px = cx + raw * (plotW / 2f)
            val py = cy - out * (plotH / 2f)
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path = path, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        val liveOut = TelemetryCodec.shapeAxis(liveInput, deadzonePct, expoPct, invert)
        drawCircle(
            color = LinkHealthy,
            radius = 4.5.dp.toPx(),
            center = Offset(cx + liveInput.coerceIn(-1f, 1f) * (plotW / 2f), cy - liveOut * (plotH / 2f)),
        )
    }
}
