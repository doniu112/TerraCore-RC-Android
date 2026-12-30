package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.domain.ChassisType
import com.example.domain.SmartPadButtonConfig
import com.example.domain.SmartPadConfig
import com.example.domain.UnimogImplementState
import com.example.i18n.LocalAppStrings
import com.example.viewmodel.CockpitControlsState
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderHighlight
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal

@Composable
internal fun UniTouchBadge(
    label: String,
    accent: Color = AmberPrimary,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 10.sp,
            ),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Signature bottom quick-access row (F1–F6) with backlit LED status bars.
 * Dynamic per-vehicle mapping from SmartPadConfig.fKeys; long-press a key or tap the edit icon to remap.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UniTouchFunctionKeyBar(
    padConfig: SmartPadConfig,
    chassisType: ChassisType,
    controls: CockpitControlsState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onCyclePumpMode: () -> Unit = {},
    onAdjustPumpLevel: (Int) -> Unit = {},
    onCycleBladePreset: () -> Unit = {},
    onCycleTrackMode: () -> Unit = {},
    onToggleExcavatorLayout: () -> Unit = {},
    onToggleGearboxMode: () -> Unit = {},
    onEditFKey: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val fKeyIds = padConfig.normalizedFKeys(chassisType)
    val cfgById = padConfig.buttons.associateBy { it.id }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceArmored,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSteel),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            fKeyIds.forEachIndexed { idx, btnId ->
                val cfg = cfgById[btnId] ?: SmartPadButtonConfig(id = btnId)
                val item = buildSmartPadItem(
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
                val code = "F${idx + 1}"
                val interaction = if (item.isMomentary && item.onPressChange != null) {
                    Modifier.pointerInput(code, item.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            item.onPressChange.invoke(true)
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                item.onPressChange.invoke(false)
                            }
                        }
                    }
                } else {
                    Modifier.combinedClickable(
                        onClick = item.onClick,
                        onLongClick = if (onEditFKey != null) ({ onEditFKey(idx) }) else null,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (item.active) item.baseColor.copy(alpha = 0.22f) else VoidCharcoal)
                        .then(interaction)
                        .semantics { contentDescription = "$code ${item.label}" }
                        .testTag("unitouch_fkey_${idx + 1}"),
                ) {
                    Surface(
                        modifier = Modifier.matchParentSize(),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (item.active) item.baseColor else BorderSteel,
                        ),
                    ) {}
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .fillMaxWidth(0.56f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (item.active) item.baseColor else BorderHighlight.copy(alpha = 0.55f)),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(top = 6.dp, bottom = 3.dp, start = 2.dp, end = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (item.active) item.baseColor else TextMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = if (item.active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (item.active) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            if (onEditFKey != null) {
                IconButton(
                    onClick = { onEditFKey(0) },
                    modifier = Modifier.testTag("unitouch_fkey_edit_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = strings.fKeys.editDesc,
                        tint = AmberBright,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Animated top-down drivetrain and light map. */
@Composable
internal fun UniTouchAxleSchematic(
    isSixBySix: Boolean,
    frontSteerNorm: Float,
    rearSteerNorm: Float,
    aux: AuxState,
    implements: UnimogImplementState = UnimogImplementState(),
    modifier: Modifier = Modifier,
) {
    UnimogLightingMap(isSixBySix,frontSteerNorm,rearSteerNorm,aux,implements,modifier)
}

internal fun uniTouchAccentForTile(active: Boolean, base: Color): Color =
    if (active) base else AmberContainer.copy(alpha = 0f)
