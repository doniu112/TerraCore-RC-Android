package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.ChassisType
import com.example.domain.SmartPadAccent
import com.example.domain.SmartPadButtonId
import com.example.domain.SmartPadConfig
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SmartPadIsoIcon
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
import java.util.Locale

/**
 * Editable list of the 6 quick-access shortcut slots (F1–F6).
 * Used inside SmartPadEditorSheet as a dedicated tab.
 */
@Composable
internal fun FKeySlotEditorList(
    fKeys: List<SmartPadButtonId>,
    padConfig: SmartPadConfig,
    chassisType: ChassisType,
    onSelectSlot: (Int) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val fk = strings.fKeys
    val normalized = List(SmartPadConfig.F_KEY_COUNT) { idx ->
        fKeys.getOrNull(idx) ?: SmartPadConfig.defaultFKeysFor(chassisType)[idx]
    }
    val btnById = padConfig.buttons.associateBy { it.id }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = fk.sectionHint,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items((0 until SmartPadConfig.F_KEY_COUNT).toList(), key = { it }) { slotIdx ->
                val id = normalized[slotIdx]
                val cfg = btnById[id]
                val accent = (cfg?.accent ?: id.defaultAccent).let {
                    if (it == SmartPadAccent.STEEL) TextPrimary.copy(alpha = 0.9f) else it.toColor()
                }
                val label = cfg?.customLabel?.takeIf { it.isNotBlank() } ?: defaultSmartPadLabel(id, strings)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSlot(slotIdx) }
                        .testTag("fkey_slot_row_${slotIdx + 1}"),
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSteel),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = AmberContainer,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = "F${slotIdx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = AmberBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidCharcoal.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            SmartPadIsoIcon(id = id, tint = accent, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = id.id.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                ),
                                color = TextMuted,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = fk.editDesc,
                            tint = AmberBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onResetDefaults,
            border = BorderStroke(1.dp, BorderSteel),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("fkey_reset_defaults_btn"),
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(fk.resetBtn, color = AmberBright)
        }
    }
}

/**
 * Modal picker allowing the user to assign any SmartPadButtonId function to a specific F1–F6 slot.
 */
@Composable
internal fun FKeyPickerDialog(
    slotIndex: Int,
    currentId: SmartPadButtonId,
    padConfig: SmartPadConfig,
    chassisType: ChassisType,
    onAssign: (SmartPadButtonId) -> Unit,
    onResetAll: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val fk = strings.fKeys
    val slotCode = "F${slotIndex + 1}"
    val btnById = padConfig.buttons.associateBy { it.id }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fkey_picker_dialog"),
            color = SurfaceArmored,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSteel),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Text(
                    text = String.format(Locale.US, fk.pickerTitle, slotCode),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = fk.sectionHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(SmartPadButtonId.entries, key = { it.id }) { btnId ->
                        val cfg = btnById[btnId]
                        val selected = btnId == currentId
                        val accent = (cfg?.accent ?: btnId.defaultAccent).let {
                            if (it == SmartPadAccent.STEEL) TextPrimary.copy(alpha = 0.9f) else it.toColor()
                        }
                        val label = cfg?.customLabel?.takeIf { it.isNotBlank() } ?: defaultSmartPadLabel(btnId, strings)
                        val tabName = when (cfg?.tab ?: btnId.defaultTab) {
                            0 -> strings.padRoadTab
                            1 -> strings.padWorkTab
                            else -> strings.padSoundTab
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAssign(btnId) }
                                .testTag("fkey_pick_${btnId.id}"),
                            color = if (selected) AmberContainer else VoidCharcoal,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) AmberPrimary else BorderSteel),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SmartPadIsoIcon(id = btnId, tint = accent, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) AmberBright else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tabName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = TextMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = fk.assignedBadge,
                                        tint = AmberBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onResetAll != null) {
                        TextButton(
                            onClick = onResetAll,
                            colors = ButtonDefaults.textButtonColors(contentColor = AmberPrimary),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(fk.resetBtn)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.cancelBtn)
                    }
                }
            }
        }
    }
}
