package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ChassisType
import com.example.domain.SmartPadAccent
import com.example.domain.SmartPadButtonConfig
import com.example.domain.SmartPadButtonId
import com.example.domain.SmartPadConfig
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SmartPadIsoIcon
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SteelSecondary
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal

internal fun SmartPadAccent.toColor(): Color = when (this) {
    SmartPadAccent.GREEN -> LinkHealthy
    SmartPadAccent.AMBER -> AmberBright
    SmartPadAccent.CYAN -> TelemetryCyan
    SmartPadAccent.ORANGE -> CautionOrange
    SmartPadAccent.RED -> CriticalCrimson
    SmartPadAccent.STEEL -> SteelSecondary
}

internal fun defaultSmartPadLabel(id: SmartPadButtonId, strings: AppStrings): String = when (id) {
    SmartPadButtonId.POS_LIGHTS -> strings.padPosLights
    SmartPadButtonId.LOW_BEAM -> strings.padLowBeam
    SmartPadButtonId.HIGH_BEAM -> strings.padHighBeam
    SmartPadButtonId.ROOF_BAR -> strings.padRoofBar
    SmartPadButtonId.FOG_LIGHTS -> strings.padFogLights
    SmartPadButtonId.BEACON -> strings.padBeacon
    SmartPadButtonId.WORK_FRONT -> strings.padWorkFront
    SmartPadButtonId.WORK_REAR -> strings.padWorkRear
    SmartPadButtonId.LEFT_TURN -> strings.padLeftTurn
    SmartPadButtonId.HAZARD -> strings.padHazard
    SmartPadButtonId.RIGHT_TURN -> strings.padRightTurn
    SmartPadButtonId.STOP_REV -> strings.padStopRev
    SmartPadButtonId.BED_UP -> strings.padBedUp
    SmartPadButtonId.BED_DOWN -> strings.padBedDown
    SmartPadButtonId.RAMP_UP -> strings.padRampUp
    SmartPadButtonId.RAMP_DOWN -> strings.padRampDown
    SmartPadButtonId.PARK_BRAKE -> strings.parkingBrake
    SmartPadButtonId.DIFF_LOCK -> strings.diffLock
    SmartPadButtonId.U_TURN -> strings.padUTurn
    SmartPadButtonId.TRAILER_LEGS -> strings.padLegs
    SmartPadButtonId.PTO -> strings.padPto
    SmartPadButtonId.WINCH -> strings.padWinch
    SmartPadButtonId.PUMP_PLUS -> strings.padPumpPlus
    SmartPadButtonId.PUMP_MINUS -> strings.padPumpMinus
    SmartPadButtonId.ENGINE_START -> strings.padEngineStart
    SmartPadButtonId.ENGINE_STOP -> strings.padEngineStop
    SmartPadButtonId.HORN -> strings.padHorn
    SmartPadButtonId.AIR_HORN -> strings.padAirHorn
    SmartPadButtonId.CB_RADIO -> strings.padCbRadio
    SmartPadButtonId.PUMP_MODE -> strings.pumpMode
    SmartPadButtonId.GEARBOX_MODE -> strings.gearboxLabel
    SmartPadButtonId.BLADE_PRESET -> strings.padBladePreset
    SmartPadButtonId.TRACK_MODE -> strings.padTrackMode
    SmartPadButtonId.EXC_LAYOUT -> strings.padExcLayout
}

@Composable
internal fun SmartPadEditorSheet(
    initialConfig: SmartPadConfig,
    chassisType: ChassisType,
    initialTab: Int,
    onSave: (SmartPadConfig) -> Unit,
    onCancel: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var draft by remember { mutableStateOf(initialConfig.normalizeWithDefaults(chassisType)) }
    var filterTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var expandedId by remember { mutableStateOf<SmartPadButtonId?>(null) }
    var editingFKeySlot by remember { mutableStateOf<Int?>(null) }

    val tabItems = draft.buttons
        .filter { it.tab == filterTab }
        .sortedBy { it.order }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Text(strings.smartPad.editorTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(
            text = "${strings.smartPad.editorSubtitle} (${chassisType.name})",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        // Filter deck tabs + F1–F6 shortcuts tab
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                0 to "${strings.padRoadTab} (${draft.buttons.count { it.tab == 0 && it.enabled }})",
                1 to "${strings.padWorkTab} (${draft.buttons.count { it.tab == 1 && it.enabled }})",
                2 to "${strings.padSoundTab} (${draft.buttons.count { it.tab == 2 && it.enabled }})",
                3 to strings.fKeys.tabLabel,
            ).forEach { (idx, label) ->
                FilterChip(
                    selected = filterTab == idx,
                    onClick = {
                        filterTab = idx
                        expandedId = null
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("smartpad_editor_tab_$idx"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filterTab == 3) {
            FKeySlotEditorList(
                fKeys = draft.normalizedFKeys(chassisType),
                padConfig = draft,
                chassisType = chassisType,
                onSelectSlot = { slot -> editingFKeySlot = slot },
                onResetDefaults = {
                    draft = draft.copy(fKeys = SmartPadConfig.defaultFKeysFor(chassisType))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(tabItems, key = { _, item -> item.id.id }) { index, cfg ->
                    val isExpanded = expandedId == cfg.id
                    SmartPadEditorRow(
                        cfg = cfg,
                        defaultLabel = defaultSmartPadLabel(cfg.id, strings),
                        isExpanded = isExpanded,
                        canMoveUp = index > 0,
                        canMoveDown = index < tabItems.lastIndex,
                        onToggleExpand = { expandedId = if (isExpanded) null else cfg.id },
                        onToggleEnabled = { draft = draft.toggleButton(cfg.id) },
                        onMove = { delta -> draft = draft.moveButtonInTab(cfg.id, delta) },
                        onUpdate = { updated -> draft = draft.updateButton(updated) },
                    )
                }
            }
        }

        val activeSlot = editingFKeySlot
        if (activeSlot != null) {
            FKeyPickerDialog(
                slotIndex = activeSlot,
                currentId = draft.normalizedFKeys(chassisType)[activeSlot],
                padConfig = draft,
                chassisType = chassisType,
                onAssign = { btnId ->
                    draft = draft.updateFKey(activeSlot, btnId)
                    editingFKeySlot = null
                },
                onResetAll = {
                    draft = draft.copy(fKeys = SmartPadConfig.defaultFKeysFor(chassisType))
                    editingFKeySlot = null
                },
                onDismiss = { editingFKeySlot = null },
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { draft = SmartPadConfig.defaultFor(chassisType) },
                border = BorderStroke(1.dp, BorderSteel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("smartpad_reset_preset_btn"),
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.smartPad.resetPresetBtn, color = AmberBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("smartpad_save_btn"),
            ) {
                Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = onCancel,
            border = BorderStroke(1.dp, BorderSteel.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(strings.cancelBtn, color = TextSecondary)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SmartPadEditorRow(
    cfg: SmartPadButtonConfig,
    defaultLabel: String,
    isExpanded: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleExpand: () -> Unit,
    onToggleEnabled: () -> Unit,
    onMove: (Int) -> Unit,
    onUpdate: (SmartPadButtonConfig) -> Unit,
) {
    val strings = LocalAppStrings.current
    val displayColor = cfg.accent.toColor()
    val shownLabel = cfg.customLabel.ifBlank { defaultLabel }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, if (isExpanded) AmberPrimary else BorderSteel),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoidCharcoal.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    SmartPadIsoIcon(
                        id = cfg.id,
                        tint = if (cfg.enabled) {
                            if (cfg.accent == SmartPadAccent.STEEL) TextPrimary.copy(alpha = 0.92f) else displayColor
                        } else {
                            displayColor.copy(alpha = 0.40f)
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shownLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cfg.enabled) TextPrimary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cfg.customLabel.isNotBlank()) {
                        Text(
                            text = defaultLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                        )
                    }
                }
                IconButton(
                    onClick = { onMove(-1) },
                    enabled = canMoveUp,
                    modifier = Modifier.testTag("smartpad_up_${cfg.id.id}"),
                ) {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = strings.smartPad.moveUp,
                        tint = if (canMoveUp) AmberBright else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { onMove(1) },
                    enabled = canMoveDown,
                    modifier = Modifier.testTag("smartpad_down_${cfg.id.id}"),
                ) {
                    Icon(
                        Icons.Filled.ArrowDownward,
                        contentDescription = strings.smartPad.moveDown,
                        tint = if (canMoveDown) AmberBright else TextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = VoidCharcoal,
                        checkedTrackColor = AmberPrimary,
                    ),
                    modifier = Modifier.testTag("smartpad_toggle_${cfg.id.id}"),
                )
            }

            if (isExpanded) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = cfg.customLabel,
                    onValueChange = { onUpdate(cfg.copy(customLabel = it.take(18))) },
                    label = { Text(strings.smartPad.customLabelHint) },
                    placeholder = { Text(defaultLabel) },
                    singleLine = true,
                    colors = textFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smartpad_label_${cfg.id.id}"),
                )
                Spacer(Modifier.height(8.dp))
                Text(strings.smartPad.tabLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        0 to strings.padRoadTab,
                        1 to strings.padWorkTab,
                        2 to strings.padSoundTab,
                    ).forEach { (tabIdx, tabText) ->
                        FilterChip(
                            selected = cfg.tab == tabIdx,
                            onClick = { onUpdate(cfg.copy(tab = tabIdx)) },
                            label = {
                                Text(tabText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberBright,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(strings.smartPad.colorLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmartPadAccent.entries.forEach { accent ->
                        val color = accent.toColor()
                        val selected = cfg.accent == accent
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) TextPrimary else BorderSteel,
                                    shape = CircleShape,
                                )
                                .clickable { onUpdate(cfg.copy(accent = accent)) }
                                .testTag("smartpad_color_${cfg.id.id}_${accent.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = accent.id,
                                    tint = VoidCharcoal,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
