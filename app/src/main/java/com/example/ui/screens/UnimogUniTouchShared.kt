package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * Live top-down Unimog 6x6 / 4x4 chassis schematic inspired by UNI-TOUCH axle monitor.
 * Draws front wheel angle (CH1), optional rear counter-steer wheel angle (CH3), diff lock bars,
 * PTO driveshaft, headlights, roof beacon, and turn signal indicators.
 */
@Composable
internal fun UniTouchAxleSchematic(
    isSixBySix: Boolean,
    frontSteerNorm: Float,
    rearSteerNorm: Float,
    aux: AuxState,
    implements: UnimogImplementState = UnimogImplementState(),
    modifier: Modifier = Modifier,
) {
    val frontDeg = frontSteerNorm.coerceIn(-1f, 1f) * 30f
    val rearDeg = rearSteerNorm.coerceIn(-1f, 1f) * 30f
    val diffColor = if (aux.diffLock) AmberPrimary else BorderHighlight
    val ptoColor = if (aux.ptoActive) TelemetryCyan else BorderSteel.copy(alpha = 0.7f)
    val beamColor = when {
        aux.highBeam -> Color(0xFFFFF3C4)
        aux.lowBeam -> AmberBright
        aux.posLights -> AmberPrimary.copy(alpha = 0.5f)
        else -> Color.Transparent
    }
    val beaconColor = if (aux.beacon) CautionOrange else Color.Transparent
    val leftIndColor = if (aux.leftTurn || aux.hazard) AmberBright else Color.Transparent
    val rightIndColor = if (aux.rightTurn || aux.hazard) AmberBright else Color.Transparent

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val bodyW = (size.width * 0.42f).coerceAtMost(size.height * 0.48f)
        val bodyH = size.height * 0.78f
        val topY = (size.height - bodyH) / 2f + size.height * 0.04f
        val bottomY = topY + bodyH

        // Headlight cones in front of cab
        if (beamColor != Color.Transparent) {
            val coneH = (topY - 2.dp.toPx()).coerceAtLeast(8.dp.toPx())
            drawCircle(
                color = beamColor.copy(alpha = 0.28f),
                radius = coneH * 0.85f,
                center = Offset(cx - bodyW * 0.30f, topY - coneH * 0.25f),
            )
            drawCircle(
                color = beamColor.copy(alpha = 0.28f),
                radius = coneH * 0.85f,
                center = Offset(cx + bodyW * 0.30f, topY - coneH * 0.25f),
            )
        }

        // Chassis frame rails
        val railOffset = bodyW * 0.20f
        drawLine(
            color = BorderSteel,
            start = Offset(cx - railOffset, topY + 6.dp.toPx()),
            end = Offset(cx - railOffset, bottomY - 6.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = BorderSteel,
            start = Offset(cx + railOffset, topY + 6.dp.toPx()),
            end = Offset(cx + railOffset, bottomY - 6.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Cab outline (front section)
        val cabH = bodyH * 0.34f
        drawRoundRect(
            color = SurfaceElevated,
            topLeft = Offset(cx - bodyW / 2f, topY),
            size = Size(bodyW, cabH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        drawRoundRect(
            color = if (aux.beacon) CautionOrange.copy(alpha = 0.7f) else BorderHighlight,
            topLeft = Offset(cx - bodyW / 2f, topY),
            size = Size(bodyW, cabH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        // Rear cargo / flatbed frame
        drawRoundRect(
            color = SurfaceArmored,
            topLeft = Offset(cx - bodyW * 0.46f, topY + cabH + 4.dp.toPx()),
            size = Size(bodyW * 0.92f, bodyH - cabH - 4.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        drawRoundRect(
            color = BorderSteel,
            topLeft = Offset(cx - bodyW * 0.46f, topY + cabH + 4.dp.toPx()),
            size = Size(bodyW * 0.92f, bodyH - cabH - 4.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Center PTO driveshaft line
        drawLine(
            color = ptoColor,
            start = Offset(cx, topY + cabH * 0.65f),
            end = Offset(cx, bottomY - 4.dp.toPx()),
            strokeWidth = if (aux.ptoActive) 3.dp.toPx() else 1.5.dp.toPx(),
            pathEffect = if (aux.ptoActive) PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f) else null,
            cap = StrokeCap.Round,
        )

        // Beacon glow on cab roof
        if (beaconColor != Color.Transparent) {
            drawCircle(
                color = beaconColor.copy(alpha = 0.45f),
                radius = 7.dp.toPx(),
                center = Offset(cx, topY + cabH * 0.45f),
            )
            drawCircle(
                color = beaconColor,
                radius = 3.dp.toPx(),
                center = Offset(cx, topY + cabH * 0.45f),
            )
        }

        // Front turn signal corners
        if (leftIndColor != Color.Transparent) {
            drawCircle(leftIndColor, 3.dp.toPx(), Offset(cx - bodyW * 0.46f, topY + 4.dp.toPx()))
            drawCircle(leftIndColor, 3.dp.toPx(), Offset(cx - bodyW * 0.42f, bottomY - 3.dp.toPx()))
        }
        if (rightIndColor != Color.Transparent) {
            drawCircle(rightIndColor, 3.dp.toPx(), Offset(cx + bodyW * 0.46f, topY + 4.dp.toPx()))
            drawCircle(rightIndColor, 3.dp.toPx(), Offset(cx + bodyW * 0.42f, bottomY - 3.dp.toPx()))
        }

        // Axle positions
        val frontAxleY = topY + cabH * 0.68f
        val rearAxleY = bottomY - bodyH * 0.14f
        val midAxleY = if (isSixBySix) bottomY - bodyH * 0.36f else null
        val wheelOffset = bodyW * 0.64f
        val tireW = (size.width * 0.11f).coerceIn(7.dp.toPx(), 13.dp.toPx())
        val tireH = (bodyH * 0.17f).coerceIn(14.dp.toPx(), 26.dp.toPx())

        // Draw axles + diff lock indicator dots
        val axles = buildList {
            add(Triple(frontAxleY, frontDeg, true))
            if (midAxleY != null) add(Triple(midAxleY, 0f, false))
            add(Triple(rearAxleY, if (isSixBySix) rearDeg else 0f, isSixBySix))
        }
        axles.forEach { (y, deg, isSteerable) ->
            drawLine(
                color = diffColor,
                start = Offset(cx - wheelOffset, y),
                end = Offset(cx + wheelOffset, y),
                strokeWidth = if (aux.diffLock) 3.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Diff housing diamond/circle
            drawCircle(
                color = if (aux.diffLock) LinkHealthy else SurfaceElevated,
                radius = 4.dp.toPx(),
                center = Offset(cx, y),
            )
            drawCircle(
                color = if (aux.diffLock) VoidCharcoal else BorderHighlight,
                radius = 4.dp.toPx(),
                center = Offset(cx, y),
                style = Stroke(width = 1.dp.toPx()),
            )
            val tireAccent = when {
                isSteerable && kotlin.math.abs(deg) > 1.5f -> TelemetryCyan
                aux.diffLock -> AmberPrimary
                else -> BorderHighlight
            }
            drawWheel(Offset(cx - wheelOffset, y), tireW, tireH, deg, tireAccent)
            drawWheel(Offset(cx + wheelOffset, y), tireW, tireH, deg, tireAccent)
        }

        // Front winch dot indicator
        if (aux.winch) {
            drawRoundRect(
                color = AmberBright,
                topLeft = Offset(cx - 8.dp.toPx(), topY - 4.dp.toPx()),
                size = Size(16.dp.toPx(), 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }

        // Front snow plow blade indicator when mounted
        if (implements.plowMounted) {
            val bladeColor = if (implements.plowFloat) TelemetryCyan else CautionOrange
            val bladePivot = Offset(cx, topY - 8.dp.toPx())
            rotate(degrees = implements.plowAngleDeg.toFloat(), pivot = bladePivot) {
                drawLine(
                    color = bladeColor,
                    start = Offset(cx - bodyW * 0.72f, bladePivot.y),
                    end = Offset(cx + bodyW * 0.72f, bladePivot.y),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Rear salt spreader spray fan indicator when active
        if (implements.spreaderActive) {
            val fanColor = if (implements.brineSpray) TelemetryCyan else AmberBright
            val span = bodyW * (0.45f + 0.55f * (implements.spreaderWidthPct / 100f))
            val fanDepth = (size.height - bottomY - 2.dp.toPx()).coerceAtLeast(10.dp.toPx())
            val fan = Path().apply {
                moveTo(cx, bottomY)
                lineTo(cx - span, bottomY + fanDepth)
                lineTo(cx + span, bottomY + fanDepth)
                close()
            }
            drawPath(fan, color = fanColor.copy(alpha = 0.25f))
        }
    }
}

private fun DrawScope.drawWheel(
    center: Offset,
    w: Float,
    h: Float,
    angleDeg: Float,
    strokeColor: Color,
) {
    rotate(degrees = angleDeg, pivot = center) {
        drawRoundRect(
            color = VoidCharcoal,
            topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawRoundRect(
            color = strokeColor,
            topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }
}

internal fun uniTouchAccentForTile(active: Boolean, base: Color): Color =
    if (active) base else AmberContainer.copy(alpha = 0f)
