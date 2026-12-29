package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.SmartPadButtonId

/**
 * Crisp ISO automotive & heavy-equipment outline symbols drawn in vector Canvas,
 * matching the clean line-art SmartPad deck style.
 */
@Composable
fun SmartPadIsoIcon(
    id: SmartPadButtonId,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val u = minOf(w, h)
        val stroke = Stroke(width = u * 0.082f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = u * 0.068f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (id) {
            SmartPadButtonId.LEFT_TURN -> drawTurnArrow(left = true, tint = tint, stroke = stroke)
            SmartPadButtonId.RIGHT_TURN -> drawTurnArrow(left = false, tint = tint, stroke = stroke)
            SmartPadButtonId.HAZARD -> drawHazardTriangle(tint = tint, stroke = stroke)
            SmartPadButtonId.POS_LIGHTS -> drawPositionLights(tint = tint, stroke = thinStroke)
            SmartPadButtonId.LOW_BEAM -> drawHeadlamp(raysMode = LampMode.LOW, tint = tint, stroke = thinStroke)
            SmartPadButtonId.HIGH_BEAM -> drawHeadlamp(raysMode = LampMode.HIGH, tint = tint, stroke = thinStroke)
            SmartPadButtonId.FOG_LIGHTS -> drawHeadlamp(raysMode = LampMode.FOG, tint = tint, stroke = thinStroke)
            SmartPadButtonId.WORK_FRONT -> drawWorkLightBar(raysUp = true, tint = tint, stroke = thinStroke)
            SmartPadButtonId.WORK_REAR -> drawWorkLightBar(raysUp = false, tint = tint, stroke = thinStroke)
            SmartPadButtonId.BEACON -> drawBeacon(tint = tint, stroke = thinStroke)
            SmartPadButtonId.ROOF_BAR -> drawCabinDomeLight(tint = tint, stroke = thinStroke)
            SmartPadButtonId.STOP_REV -> drawBrakeLamp(tint = tint, stroke = thinStroke)
            SmartPadButtonId.HORN -> drawSpeakerHorn(tint = tint, stroke = thinStroke)
            SmartPadButtonId.AIR_HORN -> drawAirHorn(tint = tint, stroke = thinStroke)
            SmartPadButtonId.CB_RADIO -> drawCbRadio(tint = tint, stroke = thinStroke)
            SmartPadButtonId.BED_UP -> drawTipBed(up = true, tint = tint, stroke = thinStroke)
            SmartPadButtonId.BED_DOWN -> drawTipBed(up = false, tint = tint, stroke = thinStroke)
            SmartPadButtonId.RAMP_UP -> drawRamp(up = true, tint = tint, stroke = thinStroke)
            SmartPadButtonId.RAMP_DOWN -> drawRamp(up = false, tint = tint, stroke = thinStroke)
            SmartPadButtonId.PARK_BRAKE -> drawParkBrake(tint = tint, stroke = thinStroke)
            SmartPadButtonId.DIFF_LOCK -> drawDiffLock(tint = tint, stroke = thinStroke)
            SmartPadButtonId.U_TURN -> drawUTurn(tint = tint, stroke = thinStroke)
            SmartPadButtonId.TRAILER_LEGS -> drawTrailerLegs(tint = tint, stroke = thinStroke)
            SmartPadButtonId.PTO -> drawPtoGear(tint = tint, stroke = thinStroke)
            SmartPadButtonId.WINCH -> drawWinch(tint = tint, stroke = thinStroke)
            SmartPadButtonId.PUMP_PLUS -> drawPumpSign(plus = true, tint = tint, stroke = thinStroke)
            SmartPadButtonId.PUMP_MINUS -> drawPumpSign(plus = false, tint = tint, stroke = thinStroke)
            SmartPadButtonId.ENGINE_START -> drawEngineStart(tint = tint, stroke = thinStroke)
            SmartPadButtonId.ENGINE_STOP -> drawEngineStop(tint = tint, stroke = thinStroke)
            SmartPadButtonId.PUMP_MODE -> drawHydDrop(tint = tint, stroke = thinStroke)
            SmartPadButtonId.GEARBOX_MODE -> drawShiftGate(tint = tint, stroke = thinStroke)
            SmartPadButtonId.BLADE_PRESET -> drawDozerBlade(tint = tint, stroke = thinStroke)
            SmartPadButtonId.TRACK_MODE -> drawTrackLoop(tint = tint, stroke = thinStroke)
            SmartPadButtonId.EXC_LAYOUT -> drawExcavatorArm(tint = tint, stroke = thinStroke)
        }
    }
}

private enum class LampMode { LOW, HIGH, FOG }

private fun DrawScope.drawTurnArrow(left: Boolean, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val dir = if (left) -1f else 1f
    val path = Path().apply {
        moveTo(cx + dir * u * 0.36f, cy)
        lineTo(cx + dir * u * 0.02f, cy - u * 0.30f)
        lineTo(cx + dir * u * 0.02f, cy - u * 0.13f)
        lineTo(cx - dir * u * 0.36f, cy - u * 0.13f)
        lineTo(cx - dir * u * 0.36f, cy + u * 0.13f)
        lineTo(cx + dir * u * 0.02f, cy + u * 0.13f)
        lineTo(cx + dir * u * 0.02f, cy + u * 0.30f)
        close()
    }
    drawPath(path = path, color = tint, style = stroke)
}

private fun DrawScope.drawHazardTriangle(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val path = Path().apply {
        moveTo(cx, cy - u * 0.34f)
        lineTo(cx + u * 0.36f, cy + u * 0.28f)
        lineTo(cx - u * 0.36f, cy + u * 0.28f)
        close()
    }
    drawPath(path = path, color = tint, style = stroke)
    // Exclamation mark
    drawLine(
        color = tint,
        start = Offset(cx, cy - u * 0.10f),
        end = Offset(cx, cy + u * 0.09f),
        strokeWidth = stroke.width * 0.95f,
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = tint,
        radius = u * 0.042f,
        center = Offset(cx, cy + u * 0.19f),
    )
}

private fun DrawScope.drawPositionLights(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)

    // Left D-lamp (facing left)
    val leftD = Path().apply {
        moveTo(cx - u * 0.07f, cy - u * 0.20f)
        lineTo(cx - u * 0.07f, cy + u * 0.20f)
        arcTo(
            rect = Rect(cx - u * 0.26f, cy - u * 0.20f, cx + u * 0.10f, cy + u * 0.20f),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        close()
    }
    drawPath(leftD, tint, style = stroke)

    // Right D-lamp (facing right)
    val rightD = Path().apply {
        moveTo(cx + u * 0.07f, cy - u * 0.20f)
        lineTo(cx + u * 0.07f, cy + u * 0.20f)
        arcTo(
            rect = Rect(cx - u * 0.10f, cy - u * 0.20f, cx + u * 0.26f, cy + u * 0.20f),
            startAngleDegrees = 90f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
        close()
    }
    drawPath(rightD, tint, style = stroke)

    // 3 short rays on each side
    listOf(-1f to -0.18f, 0f to 0f, 1f to 0.18f).forEach { (yDir, yOff) ->
        // Left rays
        drawLine(
            color = tint,
            start = Offset(cx - u * 0.28f, cy + u * yOff * 0.85f),
            end = Offset(cx - u * 0.41f, cy + u * (yOff * 0.85f + yDir * 0.11f)),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        // Right rays
        drawLine(
            color = tint,
            start = Offset(cx + u * 0.28f, cy + u * yOff * 0.85f),
            end = Offset(cx + u * 0.41f, cy + u * (yOff * 0.85f + yDir * 0.11f)),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawHeadlamp(raysMode: LampMode, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)

    // D-shaped lamp facing left
    val lensX = cx - u * 0.02f
    val dPath = Path().apply {
        moveTo(lensX, cy - u * 0.24f)
        lineTo(lensX, cy + u * 0.24f)
        arcTo(
            rect = Rect(lensX - u * 0.28f, cy - u * 0.24f, lensX + u * 0.36f, cy + u * 0.24f),
            startAngleDegrees = 90f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false,
        )
        close()
    }
    drawPath(dPath, tint, style = stroke)

    val rayYs = listOf(-0.16f, 0f, 0.16f)
    rayYs.forEach { ry ->
        val y0 = cy + u * ry
        val xStart = lensX - u * 0.11f
        val xEnd = xStart - u * 0.25f
        val yEnd = when (raysMode) {
            LampMode.LOW -> y0 + u * 0.12f
            LampMode.HIGH -> y0
            LampMode.FOG -> y0 + u * 0.10f
        }
        drawLine(
            color = tint,
            start = Offset(xStart, y0),
            end = Offset(xEnd, yEnd),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }

    if (raysMode == LampMode.FOG) {
        // Vertical wavy fog curtain intersecting the rays
        val wx = lensX - u * 0.22f
        val wave = Path().apply {
            moveTo(wx + u * 0.03f, cy - u * 0.24f)
            cubicTo(
                wx - u * 0.06f, cy - u * 0.12f,
                wx + u * 0.08f, cy + u * 0.02f,
                wx - u * 0.04f, cy + u * 0.12f,
            )
            cubicTo(
                wx - u * 0.08f, cy + u * 0.18f,
                wx + u * 0.03f, cy + u * 0.22f,
                wx + u * 0.02f, cy + u * 0.27f,
            )
        }
        drawPath(wave, tint, style = stroke)
    }
}

private fun DrawScope.drawWorkLightBar(raysUp: Boolean, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val boxTop = if (raysUp) cy - u * 0.04f else cy - u * 0.28f
    val boxH = u * 0.30f
    val boxW = u * 0.56f
    val boxLeft = cx - boxW / 2f

    drawRoundRect(
        color = tint,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(u * 0.06f, u * 0.06f),
        style = stroke,
    )
    // 3 internal vertical LED fins
    listOf(-0.12f, 0f, 0.12f).forEach { xo ->
        drawLine(
            color = tint,
            start = Offset(cx + u * xo, boxTop + u * 0.09f),
            end = Offset(cx + u * xo, boxTop + boxH - u * 0.09f),
            strokeWidth = stroke.width * 0.9f,
            cap = StrokeCap.Round,
        )
    }
    // 5 radiating rays above (front) or below (rear)
    val rayAngles = listOf(-0.22f to -0.10f, -0.11f to -0.05f, 0f to 0f, 0.11f to 0.05f, 0.22f to 0.10f)
    val ySign = if (raysUp) -1f else 1f
    val baseEdgeY = if (raysUp) boxTop - u * 0.08f else boxTop + boxH + u * 0.08f
    rayAngles.forEach { (xo, spread) ->
        drawLine(
            color = tint,
            start = Offset(cx + u * xo, baseEdgeY),
            end = Offset(cx + u * (xo + spread), baseEdgeY + ySign * u * 0.14f),
            strokeWidth = stroke.width * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawBeacon(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)

    // Base plinth
    drawLine(
        color = tint,
        start = Offset(cx - u * 0.30f, cy + u * 0.28f),
        end = Offset(cx + u * 0.30f, cy + u * 0.28f),
        strokeWidth = stroke.width * 1.05f,
        cap = StrokeCap.Round,
    )
    // Lower collar
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - u * 0.22f, cy + u * 0.14f),
        size = Size(u * 0.44f, u * 0.14f),
        cornerRadius = CornerRadius(u * 0.04f, u * 0.04f),
        style = stroke,
    )
    // Rotating glass dome
    val dome = Path().apply {
        moveTo(cx - u * 0.17f, cy + u * 0.14f)
        lineTo(cx - u * 0.12f, cy - u * 0.06f)
        arcTo(
            rect = Rect(cx - u * 0.12f, cy - u * 0.16f, cx + u * 0.12f, cy + u * 0.04f),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        lineTo(cx + u * 0.17f, cy + u * 0.14f)
    }
    drawPath(dome, tint, style = stroke)
    // Radiating light rays around dome
    val rays = listOf(
        Offset(0f, -0.24f) to Offset(0f, -0.35f),
        Offset(-0.18f, -0.18f) to Offset(-0.27f, -0.27f),
        Offset(0.18f, -0.18f) to Offset(0.27f, -0.27f),
        Offset(-0.25f, -0.02f) to Offset(-0.36f, -0.04f),
        Offset(0.25f, -0.02f) to Offset(0.36f, -0.04f),
    )
    rays.forEach { (s, e) ->
        drawLine(
            color = tint,
            start = Offset(cx + u * s.x, cy + u * s.y),
            end = Offset(cx + u * e.x, cy + u * e.y),
            strokeWidth = stroke.width * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawCabinDomeLight(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)

    // Wide trapezoid lamp fixture at top
    val shade = Path().apply {
        moveTo(cx - u * 0.20f, cy - u * 0.22f)
        lineTo(cx + u * 0.20f, cy - u * 0.22f)
        lineTo(cx + u * 0.30f, cy - u * 0.04f)
        lineTo(cx - u * 0.30f, cy - u * 0.04f)
        close()
    }
    drawPath(shade, tint, style = stroke)
    // 5 downward rays
    listOf(-0.22f to -0.09f, -0.11f to -0.04f, 0f to 0f, 0.11f to 0.04f, 0.22f to 0.09f).forEach { (xo, spread) ->
        drawLine(
            color = tint,
            start = Offset(cx + u * xo, cy + u * 0.06f),
            end = Offset(cx + u * (xo + spread), cy + u * 0.25f),
            strokeWidth = stroke.width * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawBrakeLamp(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(color = tint, radius = u * 0.22f, center = Offset(cx, cy), style = stroke)
    // Brake shoe arcs left & right
    drawArc(tint, 130f, 100f, false, Offset(cx - u * 0.35f, cy - u * 0.30f), Size(u * 0.70f, u * 0.60f), style = stroke)
    drawArc(tint, -50f, 100f, false, Offset(cx - u * 0.35f, cy - u * 0.30f), Size(u * 0.70f, u * 0.60f), style = stroke)
    // Exclamation mark
    drawLine(tint, Offset(cx, cy - u * 0.10f), Offset(cx, cy + u * 0.04f), stroke.width, StrokeCap.Round)
    drawCircle(tint, u * 0.032f, Offset(cx, cy + u * 0.12f))
}

private fun DrawScope.drawSpeakerHorn(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val cone = Path().apply {
        moveTo(cx - u * 0.30f, cy - u * 0.12f)
        lineTo(cx - u * 0.14f, cy - u * 0.12f)
        lineTo(cx + u * 0.06f, cy - u * 0.28f)
        lineTo(cx + u * 0.06f, cy + u * 0.28f)
        lineTo(cx - u * 0.14f, cy + u * 0.12f)
        lineTo(cx - u * 0.30f, cy + u * 0.12f)
        close()
    }
    drawPath(cone, tint, style = stroke)
    // Sound wave arcs
    drawArc(tint, -48f, 96f, false, Offset(cx - u * 0.02f, cy - u * 0.16f), Size(u * 0.24f, u * 0.32f), style = stroke)
    drawArc(tint, -48f, 96f, false, Offset(cx - u * 0.04f, cy - u * 0.28f), Size(u * 0.42f, u * 0.56f), style = stroke)
}

private fun DrawScope.drawAirHorn(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    // Dual trumpet bells
    listOf(-0.14f, 0.12f).forEach { yo ->
        val bell = Path().apply {
            moveTo(cx - u * 0.34f, cy + u * yo)
            lineTo(cx + u * 0.12f, cy + u * yo - u * 0.05f)
            lineTo(cx + u * 0.28f, cy + u * yo - u * 0.13f)
            lineTo(cx + u * 0.28f, cy + u * yo + u * 0.09f)
            lineTo(cx + u * 0.12f, cy + u * yo + u * 0.03f)
            close()
        }
        drawPath(bell, tint, style = stroke)
    }
}

private fun DrawScope.drawCbRadio(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawRoundRect(
        tint,
        Offset(cx - u * 0.22f, cy - u * 0.12f),
        Size(u * 0.44f, u * 0.44f),
        CornerRadius(u * 0.07f),
        style = stroke,
    )
    drawLine(tint, Offset(cx - u * 0.12f, cy - u * 0.12f), Offset(cx - u * 0.12f, cy - u * 0.36f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx - u * 0.10f, cy + u * 0.08f), Offset(cx + u * 0.10f, cy + u * 0.08f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx - u * 0.10f, cy + u * 0.19f), Offset(cx + u * 0.10f, cy + u * 0.19f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawTipBed(up: Boolean, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    // Chassis base
    drawLine(tint, Offset(cx - u * 0.34f, cy + u * 0.20f), Offset(cx + u * 0.34f, cy + u * 0.20f), stroke.width, StrokeCap.Round)
    drawCircle(tint, u * 0.07f, Offset(cx - u * 0.16f, cy + u * 0.25f), style = stroke)
    drawCircle(tint, u * 0.07f, Offset(cx + u * 0.18f, cy + u * 0.25f), style = stroke)
    // Tipped bed box
    val tip = Path().apply {
        if (up) {
            moveTo(cx - u * 0.28f, cy + u * 0.14f)
            lineTo(cx + u * 0.18f, cy - u * 0.18f)
            lineTo(cx + u * 0.32f, cy - u * 0.02f)
            lineTo(cx - u * 0.10f, cy + u * 0.18f)
        } else {
            moveTo(cx - u * 0.30f, cy + u * 0.14f)
            lineTo(cx - u * 0.30f, cy - u * 0.06f)
            lineTo(cx + u * 0.26f, cy - u * 0.06f)
            lineTo(cx + u * 0.26f, cy + u * 0.14f)
        }
        close()
    }
    drawPath(tip, tint, style = stroke)
    // Up / Down arrow
    val ax = cx - u * 0.26f
    val y1 = if (up) cy - u * 0.06f else cy - u * 0.32f
    val y2 = if (up) cy - u * 0.32f else cy - u * 0.08f
    drawLine(tint, Offset(ax, y1), Offset(ax, y2), stroke.width, StrokeCap.Round)
    val headDir = if (up) 1f else -1f
    drawLine(tint, Offset(ax, y2), Offset(ax - u * 0.08f, y2 + headDir * u * 0.09f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(ax, y2), Offset(ax + u * 0.08f, y2 + headDir * u * 0.09f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawRamp(up: Boolean, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawLine(tint, Offset(cx - u * 0.36f, cy + u * 0.22f), Offset(cx + u * 0.02f, cy + u * 0.22f), stroke.width, StrokeCap.Round)
    val endX = if (up) cx + u * 0.16f else cx + u * 0.36f
    val endY = if (up) cy - u * 0.22f else cy + u * 0.24f
    drawLine(tint, Offset(cx + u * 0.02f, cy + u * 0.22f), Offset(endX, endY), stroke.width * 1.1f, StrokeCap.Round)
    // Curved motion arrow
    val ax = cx + u * 0.14f
    val yStart = if (up) cy + u * 0.04f else cy - u * 0.22f
    val yEnd = if (up) cy - u * 0.24f else cy + u * 0.04f
    drawLine(tint, Offset(ax - u * 0.24f, yStart), Offset(ax - u * 0.24f, yEnd), stroke.width, StrokeCap.Round)
    val hd = if (up) 1f else -1f
    drawLine(tint, Offset(ax - u * 0.24f, yEnd), Offset(ax - u * 0.32f, yEnd + hd * u * 0.08f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(ax - u * 0.24f, yEnd), Offset(ax - u * 0.16f, yEnd + hd * u * 0.08f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawParkBrake(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(color = tint, radius = u * 0.22f, center = Offset(cx, cy), style = stroke)
    drawArc(tint, 130f, 100f, false, Offset(cx - u * 0.35f, cy - u * 0.30f), Size(u * 0.70f, u * 0.60f), style = stroke)
    drawArc(tint, -50f, 100f, false, Offset(cx - u * 0.35f, cy - u * 0.30f), Size(u * 0.70f, u * 0.60f), style = stroke)
    // Letter P
    val pPath = Path().apply {
        moveTo(cx - u * 0.06f, cy + u * 0.12f)
        lineTo(cx - u * 0.06f, cy - u * 0.12f)
        lineTo(cx + u * 0.04f, cy - u * 0.12f)
        arcTo(Rect(cx - u * 0.02f, cy - u * 0.12f, cx + u * 0.10f, cy), -90f, 180f, false)
        lineTo(cx - u * 0.06f, cy)
    }
    drawPath(pPath, tint, style = stroke)
}

private fun DrawScope.drawDiffLock(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    // Wheels
    drawRoundRect(tint, Offset(cx - u * 0.34f, cy - u * 0.18f), Size(u * 0.13f, u * 0.36f), CornerRadius(u * 0.04f), style = stroke)
    drawRoundRect(tint, Offset(cx + u * 0.21f, cy - u * 0.18f), Size(u * 0.13f, u * 0.36f), CornerRadius(u * 0.04f), style = stroke)
    // Axle shafts
    drawLine(tint, Offset(cx - u * 0.21f, cy), Offset(cx - u * 0.09f, cy), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx + u * 0.09f, cy), Offset(cx + u * 0.21f, cy), stroke.width, StrokeCap.Round)
    // Diff pumpkin with X lock
    drawCircle(tint, u * 0.10f, Offset(cx, cy), style = stroke)
    drawLine(tint, Offset(cx - u * 0.06f, cy - u * 0.06f), Offset(cx + u * 0.06f, cy + u * 0.06f), stroke.width * 0.85f, StrokeCap.Round)
    drawLine(tint, Offset(cx + u * 0.06f, cy - u * 0.06f), Offset(cx - u * 0.06f, cy + u * 0.06f), stroke.width * 0.85f, StrokeCap.Round)
}

private fun DrawScope.drawUTurn(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawArc(tint, 180f, 180f, false, Offset(cx - u * 0.22f, cy - u * 0.28f), Size(u * 0.44f, u * 0.36f), style = stroke)
    drawLine(tint, Offset(cx - u * 0.22f, cy - u * 0.10f), Offset(cx - u * 0.22f, cy + u * 0.26f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx + u * 0.22f, cy - u * 0.10f), Offset(cx + u * 0.22f, cy + u * 0.24f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx - u * 0.22f, cy + u * 0.26f), Offset(cx - u * 0.32f, cy + u * 0.15f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx - u * 0.22f, cy + u * 0.26f), Offset(cx - u * 0.12f, cy + u * 0.15f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawTrailerLegs(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawLine(tint, Offset(cx - u * 0.34f, cy - u * 0.16f), Offset(cx + u * 0.34f, cy - u * 0.16f), stroke.width * 1.1f, StrokeCap.Round)
    listOf(-0.18f, 0.18f).forEach { xo ->
        drawLine(tint, Offset(cx + u * xo, cy - u * 0.16f), Offset(cx + u * xo, cy + u * 0.24f), stroke.width, StrokeCap.Round)
        drawLine(tint, Offset(cx + u * (xo - 0.08f), cy + u * 0.24f), Offset(cx + u * (xo + 0.08f), cy + u * 0.24f), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawPtoGear(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(tint, u * 0.20f, Offset(cx, cy), style = stroke)
    drawCircle(tint, u * 0.07f, Offset(cx, cy), style = stroke)
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(tint, Offset(cx + dx * u * 0.22f, cy + dy * u * 0.22f), Offset(cx + dx * u * 0.32f, cy + dy * u * 0.32f), stroke.width * 1.1f, StrokeCap.Round)
    }
}

private fun DrawScope.drawWinch(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawRoundRect(tint, Offset(cx - u * 0.28f, cy - u * 0.24f), Size(u * 0.44f, u * 0.30f), CornerRadius(u * 0.05f), style = stroke)
    drawLine(tint, Offset(cx + u * 0.16f, cy - u * 0.09f), Offset(cx + u * 0.34f, cy - u * 0.09f), stroke.width, StrokeCap.Round)
    drawLine(tint, Offset(cx + u * 0.34f, cy - u * 0.09f), Offset(cx + u * 0.34f, cy + u * 0.18f), stroke.width, StrokeCap.Round)
    drawArc(tint, 0f, 200f, false, Offset(cx + u * 0.20f, cy + u * 0.10f), Size(u * 0.18f, u * 0.18f), style = stroke)
}

private fun DrawScope.drawPumpSign(plus: Boolean, tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(tint, u * 0.30f, Offset(cx, cy), style = stroke)
    drawLine(tint, Offset(cx - u * 0.15f, cy), Offset(cx + u * 0.15f, cy), stroke.width * 1.1f, StrokeCap.Round)
    if (plus) {
        drawLine(tint, Offset(cx, cy - u * 0.15f), Offset(cx, cy + u * 0.15f), stroke.width * 1.1f, StrokeCap.Round)
    }
}

private fun DrawScope.drawEngineStart(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(tint, u * 0.30f, Offset(cx, cy), style = stroke)
    val play = Path().apply {
        moveTo(cx - u * 0.08f, cy - u * 0.15f)
        lineTo(cx + u * 0.17f, cy)
        lineTo(cx - u * 0.08f, cy + u * 0.15f)
        close()
    }
    drawPath(play, tint, style = stroke)
}

private fun DrawScope.drawEngineStop(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawCircle(tint, u * 0.30f, Offset(cx, cy), style = stroke)
    drawRoundRect(tint, Offset(cx - u * 0.12f, cy - u * 0.12f), Size(u * 0.24f, u * 0.24f), CornerRadius(u * 0.03f), style = stroke)
}

private fun DrawScope.drawHydDrop(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val drop = Path().apply {
        moveTo(cx, cy - u * 0.32f)
        cubicTo(cx + u * 0.28f, cy - u * 0.02f, cx + u * 0.26f, cy + u * 0.28f, cx, cy + u * 0.28f)
        cubicTo(cx - u * 0.26f, cy + u * 0.28f, cx - u * 0.28f, cy - u * 0.02f, cx, cy - u * 0.32f)
    }
    drawPath(drop, tint, style = stroke)
}

private fun DrawScope.drawShiftGate(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    listOf(-0.22f, 0f, 0.22f).forEach { xo ->
        drawLine(tint, Offset(cx + u * xo, cy - u * 0.26f), Offset(cx + u * xo, cy + u * 0.26f), stroke.width, StrokeCap.Round)
    }
    drawLine(tint, Offset(cx - u * 0.22f, cy), Offset(cx + u * 0.22f, cy), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawDozerBlade(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val blade = Path().apply {
        moveTo(cx - u * 0.14f, cy - u * 0.26f)
        cubicTo(cx - u * 0.02f, cy - u * 0.02f, cx + u * 0.04f, cy + u * 0.18f, cx + u * 0.26f, cy + u * 0.24f)
        lineTo(cx + u * 0.26f, cy + u * 0.30f)
        lineTo(cx - u * 0.20f, cy + u * 0.30f)
    }
    drawPath(blade, tint, style = stroke)
    drawLine(tint, Offset(cx - u * 0.34f, cy + u * 0.04f), Offset(cx - u * 0.04f, cy + u * 0.04f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawTrackLoop(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    drawRoundRect(
        tint,
        Offset(cx - u * 0.36f, cy - u * 0.16f),
        Size(u * 0.72f, u * 0.32f),
        CornerRadius(u * 0.16f, u * 0.16f),
        style = stroke,
    )
    listOf(-0.20f, 0f, 0.20f).forEach { xo ->
        drawCircle(tint, u * 0.055f, Offset(cx + u * xo, cy), style = stroke)
    }
}

private fun DrawScope.drawExcavatorArm(tint: Color, stroke: Stroke) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = minOf(size.width, size.height)
    val arm = Path().apply {
        moveTo(cx - u * 0.30f, cy + u * 0.20f)
        lineTo(cx - u * 0.06f, cy - u * 0.24f)
        lineTo(cx + u * 0.22f, cy - u * 0.04f)
        lineTo(cx + u * 0.12f, cy + u * 0.22f)
        lineTo(cx + u * 0.30f, cy + u * 0.22f)
    }
    drawPath(arm, tint, style = stroke)
    drawLine(tint, Offset(cx - u * 0.34f, cy + u * 0.26f), Offset(cx - u * 0.04f, cy + u * 0.26f), stroke.width, StrokeCap.Round)
}
