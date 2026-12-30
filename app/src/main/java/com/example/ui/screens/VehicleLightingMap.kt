package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AuxState
import com.example.domain.ChassisType
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.isActive

private data class LightAnchors(
    val headX: Float = -58f,
    val headY: Float = 20f,
    val fogY: Float = 14f,
    val roofBarX: Float = -34f,
    val workFrontX: Float = -46f,
    val rearX: Float = 60f,
    val rearY: Float = 20f,
    val turnFrontX: Float = -55f,
    val turnRearX: Float = 57f,
    val turnY: Float = 25f,
    val beaconX: Float = -24f,
    val beaconY: Float = 14f,
    val frontAxleX: Float = -42f,
    val rearAxlesX: List<Float> = listOf(42f),
    val wheelY: Float = 33f,
    val wheelLen: Float = 24f,
    val wheelW: Float = 13f,
)

private fun anchorsFor(chassis: ChassisType): LightAnchors = when (chassis) {
    ChassisType.TRUCK -> LightAnchors(
        headX = -62f, headY = 19f, fogY = 13f, roofBarX = -38f, workFrontX = -50f,
        rearX = 68f, rearY = 19f, turnFrontX = -58f, turnRearX = 66f, turnY = 24f,
        beaconX = -34f, beaconY = 15f,
        frontAxleX = -46f, rearAxlesX = listOf(22f, 52f), wheelY = 31f, wheelLen = 22f, wheelW = 12f,
    )
    ChassisType.TRUCK_TRAILER -> LightAnchors(
        headX = -78f, headY = 18f, fogY = 12f, roofBarX = -56f, workFrontX = -66f,
        rearX = 78f, rearY = 21f, turnFrontX = -74f, turnRearX = 76f, turnY = 25f,
        beaconX = -52f, beaconY = 14f,
        frontAxleX = -64f, rearAxlesX = listOf(-32f, 44f, 66f), wheelY = 30f, wheelLen = 19f, wheelW = 11f,
    )
    ChassisType.DUMP_TRUCK -> LightAnchors(
        headX = -64f, headY = 20f, fogY = 13f, roofBarX = -38f, workFrontX = -50f,
        rearX = 68f, rearY = 22f, turnFrontX = -60f, turnRearX = 66f, turnY = 26f,
        beaconX = -34f, beaconY = 15f,
        frontAxleX = -46f, rearAxlesX = listOf(22f, 52f), wheelY = 32f, wheelLen = 22f, wheelW = 13f,
    )
    ChassisType.ARTICULATED_HAULER -> LightAnchors(
        headX = -70f, headY = 18f, fogY = 11f, roofBarX = -36f, workFrontX = -48f,
        rearX = 68f, rearY = 23f, turnFrontX = -66f, turnRearX = 66f, turnY = 24f,
        beaconX = -30f, beaconY = 12f,
        frontAxleX = -48f, rearAxlesX = listOf(20f, 52f), wheelY = 35f, wheelLen = 25f, wheelW = 15f,
    )
    ChassisType.TRACTOR -> LightAnchors(
        headX = -56f, headY = 12f, fogY = 8f, roofBarX = 2f, workFrontX = -6f,
        rearX = 48f, rearY = 20f, turnFrontX = -46f, turnRearX = 46f, turnY = 24f,
        beaconX = 24f, beaconY = 16f,
        frontAxleX = -42f, rearAxlesX = listOf(30f), wheelY = 34f, wheelLen = 28f, wheelW = 16f,
    )
    ChassisType.FORKLIFT -> LightAnchors(
        headX = -32f, headY = 18f, fogY = 12f, roofBarX = -16f, workFrontX = -22f,
        rearX = 44f, rearY = 16f, turnFrontX = -28f, turnRearX = 42f, turnY = 20f,
        beaconX = 16f, beaconY = 12f,
        frontAxleX = -18f, rearAxlesX = listOf(30f), wheelY = 26f, wheelLen = 18f, wheelW = 10f,
    )
    ChassisType.EXCAVATOR -> LightAnchors(
        headX = -28f, headY = 21f, fogY = 14f, roofBarX = -20f, workFrontX = -24f,
        rearX = 52f, rearY = 22f, turnFrontX = -24f, turnRearX = 50f, turnY = 25f,
        beaconX = 18f, beaconY = 16f,
        frontAxleX = -18f, rearAxlesX = emptyList(), wheelY = 34f, wheelLen = 68f, wheelW = 14f,
    )
    ChassisType.LOADER -> LightAnchors(
        headX = -36f, headY = 18f, fogY = 12f, roofBarX = -16f, workFrontX = -26f,
        rearX = 58f, rearY = 19f, turnFrontX = -34f, turnRearX = 56f, turnY = 24f,
        beaconX = -8f, beaconY = 14f,
        frontAxleX = -30f, rearAxlesX = listOf(38f), wheelY = 34f, wheelLen = 24f, wheelW = 14f,
    )
    ChassisType.BUGGY -> LightAnchors(
        headX = -48f, headY = 14f, fogY = 9f, roofBarX = -18f, workFrontX = -34f,
        rearX = 52f, rearY = 16f, turnFrontX = -44f, turnRearX = 48f, turnY = 20f,
        beaconX = 14f, beaconY = 8f,
        frontAxleX = -42f, rearAxlesX = listOf(38f), wheelY = 36f, wheelLen = 22f, wheelW = 15f,
    )
    ChassisType.ROVER -> LightAnchors(
        headX = -36f, headY = 16f, fogY = 10f, roofBarX = -26f, workFrontX = -32f,
        rearX = 42f, rearY = 16f, turnFrontX = -34f, turnRearX = 40f, turnY = 20f,
        beaconX = 18f, beaconY = 12f,
        frontAxleX = -46f, rearAxlesX = listOf(0f, 46f), wheelY = 34f, wheelLen = 18f, wheelW = 11f,
    )
    ChassisType.TRACKED -> LightAnchors(
        headX = -56f, headY = 20f, fogY = 13f, roofBarX = -24f, workFrontX = -40f,
        rearX = 56f, rearY = 20f, turnFrontX = -52f, turnRearX = 52f, turnY = 26f,
        beaconX = 28f, beaconY = 16f,
        frontAxleX = -40f, rearAxlesX = emptyList(), wheelY = 33f, wheelLen = 96f, wheelW = 15f,
    )
    ChassisType.CRAWLER, ChassisType.UNIMOG, ChassisType.SNOWCAT -> LightAnchors(
        headX = -58f, headY = 19f, fogY = 12f, roofBarX = -24f, workFrontX = -42f,
        rearX = 58f, rearY = 19f, turnFrontX = -54f, turnRearX = 54f, turnY = 24f,
        beaconX = 22f, beaconY = 14f,
        frontAxleX = -40f, rearAxlesX = listOf(38f), wheelY = 32f, wheelLen = 24f, wheelW = 13f,
    )
}

/**
 * Compact, animated top-down lighting map card shown in SmartPad for all non-Unimog,
 * non-Snowcat vehicle classes. Lights, cones, turn signals, hazards, and beacon pulse live.
 */
@Composable
fun VehicleLightingMapCard(
    chassisType: ChassisType,
    aux: AuxState,
    steeringNorm: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val activeTags = buildList {
        if (aux.posLights) add("POS" to TelemetryCyan)
        if (aux.lights || aux.lowBeam) add("LOW" to AttColors.White)
        if (aux.highBeam) add("HI" to AttColors.White)
        if (aux.fogLights) add("FOG" to AttColors.Amber)
        if (aux.roofBar) add("BAR" to TelemetryCyan)
        if (aux.workFront) add("WF" to AttColors.White)
        if (aux.workRear) add("WR" to AttColors.White)
        if (aux.beacon) add("BCN" to AttColors.Amber)
        if (aux.hazard) add("HAZ" to AttColors.Amber)
        else {
            if (aux.leftTurn) add("◀ L" to AttColors.Amber)
            if (aux.rightTurn) add("R ▶" to AttColors.Amber)
        }
        if (aux.parkingBrake) add("BRK" to AttColors.Red)
        if (aux.diffLock) add("DIFF" to AttColors.Amber)
        if (aux.ptoActive) add("PTO" to TelemetryCyan)
    }

    val borderAccent = when {
        aux.hazard || aux.beacon -> AttColors.Amber.copy(alpha = 0.60f)
        aux.highBeam || aux.roofBar || aux.workFront || aux.workRear -> TelemetryCyan.copy(alpha = 0.55f)
        aux.lights || aux.lowBeam || aux.posLights -> LinkHealthy.copy(alpha = 0.45f)
        else -> BorderSteel
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0D171E))
            .border(1.dp, borderAccent, RoundedCornerShape(14.dp))
            .padding(6.dp)
            .testTag("vehicle_lighting_map_card"),
    ) {
        VehicleLightingMap(
            chassisType = chassisType,
            aux = aux,
            steeringNorm = steeringNorm,
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp),
        )
        if (activeTags.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                activeTags.forEach { (label, color) ->
                    Surface(
                        color = color.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.8.dp, color.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.4.sp,
                            ),
                            color = color,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VehicleLightingMap(
    chassisType: ChassisType,
    aux: AuxState,
    steeringNorm: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val headTarget = if (aux.highBeam) 1f else if (aux.lowBeam || aux.lights) 0.65f else 0f
    val headAnim by animateFloatAsState(headTarget, tween(220), label = "lm_head")
    val roofAnim by animateFloatAsState(if (aux.roofBar) 1f else 0f, tween(200), label = "lm_roof")
    val workFAnim by animateFloatAsState(if (aux.workFront) 1f else 0f, tween(200), label = "lm_work_f")
    val workRAnim by animateFloatAsState(if (aux.workRear) 1f else 0f, tween(200), label = "lm_work_r")
    val fogAnim by animateFloatAsState(if (aux.fogLights) 1f else 0f, tween(200), label = "lm_fog")
    val revAnim by animateFloatAsState(if (aux.parkingBrake) 1f else 0f, tween(180), label = "lm_brake")
    val steerDeg by animateFloatAsState((steeringNorm.takeIf { it.isFinite() } ?: 0f).coerceIn(-1f, 1f) * 26f, tween(150), label = "lm_steer")

    val blinking = aux.beacon || aux.hazard || aux.leftTurn || aux.rightTurn
    val animated = blinking || aux.ptoActive
    var flashPhase by remember { mutableFloatStateOf(0f) }
    var ptoPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(animated) {
        if (!animated) {
            flashPhase = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L && now - last < 28_000_000L) return@withFrameNanos
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.06f)
                last = now
                flashPhase = (flashPhase + 1.35f * dt) % 1f
                ptoPhase = (ptoPhase + 1.15f * dt) % 1f
            }
        }
    }

    val pulseOn = flashPhase < 0.5f
    val a = anchorsFor(chassisType)
    val markerOn = aux.posLights || aux.lights || aux.lowBeam || aux.highBeam

    Canvas(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .testTag("vehicle_lighting_map"),
    ) {
        if (size.width < 1f || size.height < 1f) return@Canvas

        // Sleek alpine-slate backdrop + subtle garage floor grid
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1D3340), Color(0xFF102029), Color(0xFF0B161C)),
            ),
        )
        val s = minOf(size.width / 252f, size.height / 108f)
        val o = Offset(size.width * 0.50f, size.height * 0.50f)
        fun xy(x: Float, y: Float) = o + Offset(x * s, y * s)

        for (gx in -110..110 step 22) {
            drawLine(
                Color(0xFF3E5A6B).copy(alpha = 0.25f),
                Offset(xy(gx.toFloat(), 0f).x, 0f),
                Offset(xy(gx.toFloat(), 0f).x, size.height),
                0.7.dp.toPx(),
            )
        }
        for (gy in -44..44 step 22) {
            drawLine(
                Color(0xFF3E5A6B).copy(alpha = 0.25f),
                Offset(0f, xy(0f, gy.toFloat()).y),
                Offset(size.width, xy(0f, gy.toFloat()).y),
                0.7.dp.toPx(),
            )
        }

        // Helper functions for light cones & glowing diodes
        fun beamLeft(x: Float, y: Float, reach: Float, halfSpread: Float, color: Color, power: Float) {
            if (power < 0.02f) return
            val path = Path().apply {
                moveTo(xy(x, y - 3f).x, xy(x, y - 3f).y)
                lineTo(xy(x, y + 3f).x, xy(x, y + 3f).y)
                lineTo(xy(reach, y + halfSpread).x, xy(reach, y + halfSpread).y)
                lineTo(xy(reach, y - halfSpread).x, xy(reach, y - halfSpread).y)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(color.copy(alpha = 0.42f * power), color.copy(alpha = 0.02f)),
                    start = xy(x, y),
                    end = xy(reach, y),
                ),
            )
        }

        fun beamRight(x: Float, y: Float, reach: Float, halfSpread: Float, color: Color, power: Float) {
            if (power < 0.02f) return
            val path = Path().apply {
                moveTo(xy(x, y - 3f).x, xy(x, y - 3f).y)
                lineTo(xy(x, y + 3f).x, xy(x, y + 3f).y)
                lineTo(xy(reach, y + halfSpread).x, xy(reach, y + halfSpread).y)
                lineTo(xy(reach, y - halfSpread).x, xy(reach, y - halfSpread).y)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(color.copy(alpha = 0.40f * power), color.copy(alpha = 0.02f)),
                    start = xy(x, y),
                    end = xy(reach, y),
                ),
            )
        }

        fun lamp(x: Float, y: Float, color: Color, power: Float, r: Float = 3.0f) {
            val c = xy(x, y)
            if (power > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.72f * power), color.copy(alpha = 0f)),
                        center = c,
                        radius = (r * 3.8f * s).coerceAtLeast(4f),
                    ),
                    radius = (r * 3.8f * s).coerceAtLeast(4f),
                    center = c,
                )
            }
            drawCircle(
                color = if (power > 0.02f) color.copy(alpha = 0.45f + 0.55f * power) else Color(0xFF3E4E58),
                radius = (r * s).coerceAtLeast(1.8f),
                center = c,
            )
        }

        // Light cones underneath chassis silhouette (front is LEFT, rear is RIGHT)
        val headReach = if (aux.highBeam) -126f else -108f
        for (sign in listOf(-1f, 1f)) {
            beamLeft(a.headX, sign * a.headY, headReach, 20f, AttColors.White, headAnim)
            beamLeft(a.roofBarX, sign * (a.headY * 0.72f), -122f, 26f, TelemetryCyan, roofAnim)
            beamLeft(a.workFrontX, sign * (a.headY * 0.9f), -106f, 22f, AttColors.White, workFAnim)
            beamLeft(a.headX, sign * a.fogY, -98f, 18f, AttColors.Amber, fogAnim)
            beamRight(a.rearX, sign * a.rearY, 118f, 20f, AttColors.White, workRAnim)
            beamRight(a.rearX, sign * (a.rearY * 0.65f), 88f, 13f, AttColors.Red, revAnim * 0.65f)
        }

        // Top-down silhouette for active chassis class
        drawTopDownChassis(this, chassisType, a, aux, steerDeg, ptoPhase, s, o)

        // Glowing diodes on top of chassis
        for (sign in listOf(-1f, 1f)) {
            lamp(a.headX, sign * a.headY, AttColors.White, maxOf(headAnim, if (markerOn) 0.45f else 0f), 3.1f)
            lamp(a.headX - 1f, sign * a.fogY, AttColors.Amber, fogAnim, 2.3f)
            lamp(a.roofBarX, sign * (a.headY * 0.72f), TelemetryCyan, roofAnim, 2.5f)
            lamp(a.workFrontX, sign * (a.headY * 0.9f), AttColors.White, workFAnim, 2.6f)
            lamp(a.rearX, sign * a.rearY, AttColors.White, workRAnim, 2.5f)
            lamp(a.rearX + 1f, sign * (a.rearY * 0.65f), AttColors.Red, maxOf(revAnim, if (markerOn) 0.65f else 0f), 2.3f)

            // Vehicle faces LEFT (-X): driver's RIGHT is TOP (-Y, sign < 0) and LEFT is BOTTOM (+Y, sign > 0).
            val turnActive = aux.hazard || (if (sign < 0f) aux.rightTurn else aux.leftTurn)
            val turnPower = if (turnActive && pulseOn) 1f else 0f
            lamp(a.turnFrontX, sign * a.turnY, AttColors.Amber, turnPower, 2.7f)
            lamp(a.turnRearX, sign * a.turnY, AttColors.Amber, turnPower, 2.7f)
        }
        // Rotating / pulsing roof beacon halo
        val beaconPower = if (aux.beacon) (if (pulseOn) 1f else 0.30f) else 0f
        if (aux.beacon) {
            val bc = xy(a.beaconX, a.beaconY)
            drawCircle(
                color = AttColors.Amber.copy(alpha = if (pulseOn) 0.28f else 0.08f),
                radius = (if (pulseOn) 20f else 13f) * s,
                center = bc,
            )
        }
        lamp(a.beaconX, a.beaconY, AttColors.Amber, beaconPower, 3.6f)
    }
}

private fun drawTopDownChassis(
    scope: DrawScope,
    chassis: ChassisType,
    a: LightAnchors,
    aux: AuxState,
    steerDeg: Float,
    ptoPhase: Float,
    s: Float,
    o: Offset,
) = with(scope) {
    fun xy(x: Float, y: Float) = o + Offset(x * s, y * s)
    fun rr(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 3f) {
        drawRoundRect(color, xy(x, y), Size(w * s, h * s), CornerRadius(r * s, r * s))
        drawRoundRect(AttColors.Outline, xy(x, y), Size(w * s, h * s), CornerRadius(r * s, r * s), style = Stroke((0.95f * s).coerceAtLeast(0.6f)))
    }
    fun wheel(cx: Float, cy: Float, len: Float, w: Float, deg: Float) {
        rotate(deg, xy(cx, cy)) {
            drawRoundRect(AttColors.Rubber, xy(cx - len / 2f, cy - w / 2f), Size(len * s, w * s), CornerRadius(3.2f * s, 3.2f * s))
            val accent = if (aux.diffLock) AttColors.Amber else if (kotlin.math.abs(deg) > 1.5f) TelemetryCyan else AttColors.DarkSteel
            drawRoundRect(accent, xy(cx - len / 2f, cy - w / 2f), Size(len * s, w * s), CornerRadius(3.2f * s, 3.2f * s), style = Stroke((1.2f * s).coerceAtLeast(0.7f)))
            var tx = cx - len / 2f + 4f
            while (tx < cx + len / 2f - 2f) {
                drawLine(AttColors.Tread, xy(tx, cy - w / 2f + 1.5f), xy(tx, cy + w / 2f - 1.5f), (1.0f * s).coerceAtLeast(0.6f))
                tx += 5f
            }
        }
    }

    // Center chassis rail & optional PTO shaft pulse
    rr(-54f, -18f, 108f, 36f, Color(0xFF1C262D), 4f)
    if (aux.ptoActive) {
        drawLine(TelemetryCyan, xy(-48f, 0f), xy(52f, 0f), (2.4f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        drawCircle(AttColors.White, (2.2f * s).coerceAtLeast(1.2f), xy(-48f + 100f * ptoPhase, 0f))
    }

    // Tracks or axles + wheels
    if (chassis == ChassisType.EXCAVATOR || chassis == ChassisType.TRACKED) {
        for (sign in listOf(-1f, 1f)) {
            val topY = if (sign < 0) -a.wheelY - a.wheelW / 2f else a.wheelY - a.wheelW / 2f
            rr(-a.wheelLen / 2f, topY, a.wheelLen, a.wheelW, AttColors.Rubber, 4f)
            var tx = -a.wheelLen / 2f + 5f
            while (tx < a.wheelLen / 2f - 3f) {
                drawLine(AttColors.Tread, xy(tx, topY + 1.5f), xy(tx, topY + a.wheelW - 1.5f), (1.2f * s).coerceAtLeast(0.7f))
                tx += 6.5f
            }
        }
    } else {
        val axleColor = if (aux.diffLock) AttColors.Amber else AttColors.Steel
        drawLine(axleColor, xy(a.frontAxleX, -a.wheelY), xy(a.frontAxleX, a.wheelY), (2.8f * s).coerceAtLeast(1.4f))
        for (sign in listOf(-1f, 1f)) wheel(a.frontAxleX, sign * a.wheelY, a.wheelLen, a.wheelW, steerDeg)
        a.rearAxlesX.forEach { rx ->
            val rearW = if (chassis == ChassisType.TRACTOR) 16f else a.wheelW
            val rearL = if (chassis == ChassisType.TRACTOR) 29f else a.wheelLen
            drawLine(axleColor, xy(rx, -a.wheelY), xy(rx, a.wheelY), (2.8f * s).coerceAtLeast(1.4f))
            for (sign in listOf(-1f, 1f)) wheel(rx, sign * a.wheelY, rearL, rearW, 0f)
        }
    }

    // Class-distinct top-down body plates
    when (chassis) {
        ChassisType.TRUCK -> {
            rr(-62f, -25f, 40f, 50f, Color(0xFF2E6CB8), 6f)
            rr(-56f, -22f, 9f, 44f, AttColors.GlassMid, 2f)
            rr(-22f, -15f, 88f, 30f, Color(0xFF31404A), 3f)
            drawCircle(Color(0xFF1F2A32), 9f * s, xy(36f, 0f))
        }
        ChassisType.TRUCK_TRAILER -> {
            rr(-78f, -24f, 34f, 48f, Color(0xFF2E6CB8), 5f)
            rr(-73f, -20f, 8f, 40f, AttColors.GlassMid, 2f)
            rr(-40f, -26f, 120f, 52f, Color(0xFFD5E1E8), 3f)
            drawLine(Color(0xFF2E6CB8), xy(-36f, 0f), xy(76f, 0f), 2f * s)
        }
        ChassisType.DUMP_TRUCK -> {
            rr(-64f, -25f, 38f, 50f, Color(0xFFE6A324), 5f)
            rr(-58f, -21f, 9f, 42f, AttColors.GlassMid, 2f)
            rr(-24f, -27f, 92f, 54f, Color(0xFFB37412), 3f)
            for (rx in listOf(-8f, 12f, 32f, 52f)) drawLine(Color(0xFFFFD15C).copy(alpha = 0.45f), xy(rx, -24f), xy(rx, 24f), 1.4f * s)
        }
        ChassisType.ARTICULATED_HAULER -> {
            rr(-70f, -22f, 46f, 44f, Color(0xFFC99018), 5f)
            rr(-44f, -18f, 14f, 36f, AttColors.GlassMid, 2f)
            rr(-22f, -10f, 16f, 20f, Color(0xFF29353D), 2f)
            rr(-6f, -28f, 74f, 56f, Color(0xFFA87212), 4f)
            rr(2f, -22f, 60f, 44f, Color(0xFF7D530B), 2f)
        }
        ChassisType.TRACTOR -> {
            rr(-56f, -13f, 46f, 26f, Color(0xFF2D8C37), 5f)
            rr(-12f, -21f, 52f, 42f, Color(0xFF1F6A28), 5f)
            rr(-8f, -18f, 14f, 36f, AttColors.GlassMid, 2f)
        }
        ChassisType.FORKLIFT -> {
            rr(-66f, -13f, 34f, 4.5f, AttColors.Silver, 1f)
            rr(-66f, 8.5f, 34f, 4.5f, AttColors.Silver, 1f)
            rr(-34f, -21f, 6f, 42f, Color(0xFF2B3740), 2f)
            rr(-28f, -21f, 72f, 42f, Color(0xFFE87320), 6f)
            rr(-12f, -15f, 32f, 30f, Color(0xFF263138), 3f)
        }
        ChassisType.EXCAVATOR -> {
            rr(-24f, -26f, 74f, 52f, Color(0xFFE3A11E), 5f)
            rr(34f, -26f, 18f, 52f, Color(0xFF28343C), 5f)
            rr(-22f, -23f, 26f, 18f, AttColors.GlassMid, 2f)
            rr(-76f, -5f, 64f, 10f, Color(0xFFFFCF54), 3f)
            rr(-86f, -13f, 14f, 26f, Color(0xFF42525C), 2f)
        }
        ChassisType.LOADER -> {
            rr(-74f, -28f, 20f, 56f, Color(0xFF4A5B66), 3f)
            rr(-56f, -20f, 24f, 6f, Color(0xFFE0971E), 2f)
            rr(-56f, 14f, 24f, 6f, Color(0xFFE0971E), 2f)
            rr(-34f, -21f, 92f, 42f, Color(0xFFE0971E), 5f)
            rr(-22f, -17f, 28f, 34f, AttColors.GlassMid, 2f)
        }
        ChassisType.BUGGY -> {
            rr(-48f, -16f, 96f, 32f, Color(0xFF1BA3C6), 8f)
            rr(-22f, -12f, 38f, 24f, AttColors.GlassMid, 4f)
            rr(40f, -28f, 14f, 56f, Color(0xFF56D8F2), 2f)
        }
        ChassisType.ROVER -> {
            rr(-36f, -22f, 76f, 44f, Color(0xFFCFDCE3), 4f)
            rr(-22f, -16f, 44f, 32f, Color(0xFFDDA938), 2f)
            rr(-32f, -10f, 12f, 20f, Color(0xFFE5EFF4), 2f)
        }
        ChassisType.TRACKED -> {
            rr(-56f, -24f, 112f, 48f, Color(0xFF56685B), 5f)
            rr(-28f, -18f, 42f, 36f, Color(0xFF3E4E43), 3f)
            rr(-24f, -14f, 14f, 28f, AttColors.GlassMid, 2f)
        }
        ChassisType.CRAWLER, ChassisType.UNIMOG, ChassisType.SNOWCAT -> {
            rr(-58f, -24f, 116f, 48f, Color(0xFF4F7340), 6f)
            rr(-32f, -20f, 12f, 40f, AttColors.GlassMid, 2f)
            rr(-18f, -19f, 66f, 38f, Color(0xFF28343C), 3f)
            for (rx in listOf(-6f, 10f, 26f, 42f)) drawLine(AttColors.Silver.copy(alpha = 0.35f), xy(rx, -17f), xy(rx, 17f), 1.3f * s)
            rr(57f, -12f, 7f, 24f, AttColors.Rubber, 2f)
        }
    }
}
