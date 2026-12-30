package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ChassisType
import com.example.i18n.LocalAppStrings
import com.example.ui.components.TacticalCard
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal object AttColors {
    val Outline = Color(0xFF0E171F)
    val Rubber = Color(0xFF1F2A31)
    val Tread = Color(0xFF475863)
    val Steel = Color(0xFF8396A2)
    val DarkSteel = Color(0xFF495A65)
    val Frame = Color(0xFF33424B)
    val Silver = Color(0xFFD5E2E8)
    val GlassTop = Color(0xFF3F7288)
    val GlassMid = Color(0xFF1A3644)
    val GlassLow = Color(0xFF11242E)
    val White = Color(0xFFE5F7FF)
    val Amber = Color(0xFFFFC84B)
    val Red = Color(0xFFFB5752)
    val Warning = Color(0xFFFFA043)
}

internal fun attRad(deg: Float): Float = deg * PI.toFloat() / 180f

internal fun attPoly(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        close()
    }
}

/** Shared canvas coordinate & shape painter for vehicle pitch/roll inclinometer silhouettes. */
internal class AttDraw(
    val scope: DrawScope,
    val pivot: Offset,
    val s: Float,
    val accent: Color,
    val available: Boolean,
) {
    val thin: Float = (1.0f * s).coerceAtLeast(0.75f)
    val outline: Float = (1.25f * s).coerceAtLeast(0.85f)

    fun pt(x: Float, y: Float): Offset = pivot + Offset(x * s, y * s)

    fun rr(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        color: Color,
        r: Float = 2f,
        stroke: Boolean = false,
    ) = with(scope) {
        drawRoundRect(
            color = color,
            topLeft = pt(x, y),
            size = Size(w * s, h * s),
            cornerRadius = CornerRadius(r * s, r * s),
        )
        if (stroke) {
            drawRoundRect(
                color = AttColors.Outline,
                topLeft = pt(x, y),
                size = Size(w * s, h * s),
                cornerRadius = CornerRadius(r * s, r * s),
                style = Stroke(width = outline),
            )
        }
    }

    fun rrGrad(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        top: Color,
        bottom: Color,
        r: Float = 2f,
        stroke: Boolean = true,
    ) = with(scope) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(top, bottom),
                startY = pt(x, y).y,
                endY = pt(x, y + h).y,
            ),
            topLeft = pt(x, y),
            size = Size(w * s, h * s),
            cornerRadius = CornerRadius(r * s, r * s),
        )
        if (stroke) {
            drawRoundRect(
                color = AttColors.Outline,
                topLeft = pt(x, y),
                size = Size(w * s, h * s),
                cornerRadius = CornerRadius(r * s, r * s),
                style = Stroke(width = outline),
            )
        }
    }

    fun poly(
        points: List<Pair<Float, Float>>,
        color: Color,
        stroke: Boolean = true,
    ) = with(scope) {
        val path = attPoly(points.map { pt(it.first, it.second) })
        drawPath(path, color)
        if (stroke) drawPath(path, AttColors.Outline, style = Stroke(width = outline))
    }

    fun polyGrad(
        points: List<Pair<Float, Float>>,
        colors: List<Color>,
        stroke: Boolean = true,
    ) = with(scope) {
        val offsets = points.map { pt(it.first, it.second) }
        val minY = offsets.minOf { it.y }
        val maxY = offsets.maxOf { it.y }.coerceAtLeast(minY + 1f)
        val path = attPoly(offsets)
        drawPath(path, Brush.verticalGradient(colors = colors, startY = minY, endY = maxY))
        if (stroke) drawPath(path, AttColors.Outline, style = Stroke(width = outline))
    }

    fun line(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        color: Color,
        width: Float = 1.4f,
    ) = with(scope) {
        drawLine(
            color = color,
            start = pt(x1, y1),
            end = pt(x2, y2),
            strokeWidth = (width * s).coerceAtLeast(0.65f),
            cap = StrokeCap.Round,
        )
    }

    fun shadow(x: Float, w: Float, y: Float = 22f, h: Float = 7.5f) = with(scope) {
        drawOval(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = pt(x, y),
            size = Size(w * s, h * s),
        )
    }

    fun glassPoly(points: List<Pair<Float, Float>>) = with(scope) {
        polyGrad(points, listOf(AttColors.GlassTop, AttColors.GlassMid, AttColors.GlassLow))
        val xs = points.map { it.first }
        val ys = points.map { it.second }
        val l = xs.minOrNull() ?: return@with
        val r = xs.maxOrNull() ?: return@with
        val t = ys.minOrNull() ?: return@with
        val b = ys.maxOrNull() ?: return@with
        val mid = (l + r) * 0.5f
        val hw = ((r - l) * 0.22f).coerceAtLeast(2f)
        val sheen = attPoly(
            listOf(
                pt(mid - hw * 0.4f, t + 1f),
                pt(mid + hw * 0.7f, t + 1f),
                pt(mid - hw * 0.2f, b - 1f),
                pt(mid - hw * 1.1f, b - 1f),
            ),
        )
        drawPath(sheen, Color.White.copy(alpha = 0.14f))
    }

    fun lamp(x: Float, y: Float, color: Color = AttColors.White, r: Float = 2.1f) = with(scope) {
        val c = pt(x, y)
        drawCircle(color.copy(alpha = 0.26f), r * 2.5f * s, c)
        drawCircle(color, r * s, c)
    }

    fun beacon(x: Float, y: Float) = with(scope) {
        rr(x - 3f, y - 4f, 6f, 4f, AttColors.Amber, 1.5f, stroke = true)
        drawCircle(AttColors.Amber.copy(alpha = 0.25f), 6.2f * s, pt(x, y - 2f))
    }

    /** Deep-tread side-profile wheel with metallic rim, lugs, and subtle center cap. */
    fun wheel(
        cx: Float,
        cy: Float,
        radius: Float,
        rimColor: Color = AttColors.Steel,
        knobby: Boolean = true,
    ) = with(scope) {
        val wc = pt(cx, cy)
        val r = radius * s
        val rim = r * 0.54f
        if (knobby) {
            val count = if (radius >= 15f) 16 else 12
            for (i in 0 until count) {
                val tr = i * (2f * PI.toFloat() / count)
                val pA = wc + Offset(cos(tr) * (r - 1.2f * s), sin(tr) * (r - 1.2f * s))
                val pB = wc + Offset(cos(tr) * (r + 1.0f * s), sin(tr) * (r + 1.0f * s))
                drawLine(AttColors.Tread, pA, pB, (2.3f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round)
            }
        }
        drawCircle(AttColors.Rubber, r, wc)
        drawCircle(AttColors.Outline, r, wc, style = Stroke(outline))
        drawCircle(Color(0xFF33424B), r * 0.78f, wc, style = Stroke(thin))
        drawCircle(rimColor, rim, wc)
        drawCircle(AttColors.Outline, rim, wc, style = Stroke(thin))
        drawCircle(Color(0xFF36454E), rim * 0.50f, wc)
        for (i in 0 until 6) {
            val lr = i * (2f * PI.toFloat() / 6f)
            drawCircle(AttColors.Silver.copy(alpha = 0.85f), (0.85f * s).coerceAtLeast(0.5f), wc + Offset(cos(lr) * rim * 0.74f, sin(lr) * rim * 0.74f))
        }
        drawCircle(accent.copy(alpha = if (available) 0.9f else 0.45f), (1.5f * s).coerceAtLeast(0.9f), wc)
    }

    /** Chunky front-view tire block with horizontal tread grooves. */
    fun frontTire(x: Float, y: Float, w: Float, h: Float, treadColor: Color = AttColors.Tread) = with(scope) {
        rr(x, y, w, h, AttColors.Rubber, 4f, stroke = true)
        rr(x + 1.5f, y + 1.5f, w - 3f, h - 3f, Color(0xFF182228), 2.8f)
        val step = (h / 6f).coerceAtLeast(3.5f)
        var ty = y + 3f
        while (ty < y + h - 2f) {
            line(x + 1.8f, ty, x + w - 1.8f, ty, treadColor, 1.5f)
            ty += step
        }
    }

    /** Continuous side-profile tracked undercarriage belt with sprocket, idler, and rollers. */
    fun trackBelt(xLeft: Float, xRight: Float, yCenter: Float, radius: Float, rollerCount: Int = 5) = with(scope) {
        val h = radius * 2f
        rr(xLeft - radius, yCenter - radius, (xRight - xLeft) + h, h, Color(0xFF1C262D), radius, stroke = true)
        rr(xLeft - radius + 2.5f, yCenter - radius + 2.5f, (xRight - xLeft) + h - 5f, h - 5f, Color(0xFF33424B), radius - 2.5f, stroke = true)
        // Outer track cleats
        var tx = xLeft
        while (tx <= xRight) {
            line(tx, yCenter - radius - 0.8f, tx, yCenter - radius + 1.1f, AttColors.Tread, 1.6f)
            line(tx, yCenter + radius - 1.1f, tx, yCenter + radius + 0.8f, AttColors.Tread, 1.6f)
            tx += 8.5f
        }
        // Drive sprocket & front idler
        wheel(xLeft, yCenter, radius * 0.72f, AttColors.DarkSteel, knobby = false)
        wheel(xRight, yCenter, radius * 0.72f, AttColors.DarkSteel, knobby = false)
        // Road rollers
        if (rollerCount > 0) {
            val span = (xRight - xLeft) * 0.68f
            val startX = (xLeft + xRight) * 0.5f - span * 0.5f
            val step = if (rollerCount > 1) span / (rollerCount - 1) else 0f
            for (i in 0 until rollerCount) {
                val rc = pt(startX + i * step, yCenter + radius * 0.25f)
                drawCircle(AttColors.DarkSteel, radius * 0.30f * s, rc)
                drawCircle(AttColors.Outline, radius * 0.30f * s, rc, style = Stroke(thin))
                drawCircle(AttColors.Silver.copy(alpha = 0.6f), radius * 0.10f * s, rc)
            }
        }
    }

    /** Side mirrors for front-view cabs. */
    fun frontMirrors(cabHalfW: Float, yTop: Float, height: Float = 15f) {
        for (side in listOf(-1f, 1f)) {
            line(side * cabHalfW, yTop + 5f, side * (cabHalfW + 8f), yTop + 5f, AttColors.DarkSteel, 1.5f)
            line(side * cabHalfW, yTop + height - 2f, side * (cabHalfW + 8f), yTop + height - 4f, AttColors.DarkSteel, 1.2f)
            rr(if (side < 0) -cabHalfW - 12f else cabHalfW + 7f, yTop, 5.5f, height, Color(0xFF1D2830), 1.6f, stroke = true)
        }
    }
}

/**
 * Shared automotive-grade Pitch & Roll inclinometer card matching the Unimog UNI-TOUCH
 * CHASSIS & ATTITUDE visual language for all non-Unimog, non-Snowcat vehicle classes.
 */
@Composable
fun ChassisAttitudeCard(
    chassisType: ChassisType,
    pitchDeg: Float,
    rollDeg: Float,
    pitchAvailable: Boolean,
    rollAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    val highTilt = (pitchAvailable && abs(pitchDeg) > 22f) || (rollAvailable && abs(rollDeg) > 22f)
    val anyAvailable = pitchAvailable || rollAvailable
    val cardAccent = when {
        highTilt -> CautionOrange
        anyAvailable -> TelemetryCyan
        else -> TextMuted
    }
    val statusText = when {
        highTilt -> u.tiltWarning
        pitchAvailable && rollAvailable -> u.tiltOk
        anyAvailable -> u.tiltOk
        else -> "—"
    }
    val statusColor = when {
        highTilt -> CautionOrange
        anyAvailable -> LinkHealthy
        else -> TextMuted
    }

    TacticalCard(
        borderColor = cardAccent.copy(alpha = if (anyAvailable) 0.55f else 0.35f),
        contentPadding = 12.dp,
        modifier = modifier.testTag("chassis_attitude_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = u.telemetryHeroTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = TelemetryCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                color = statusColor.copy(alpha = if (anyAvailable) 0.14f else 0.10f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = if (anyAvailable) 0.55f else 0.25f)),
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GenericAttitudeTile(
                chassisType = chassisType,
                title = strings.pitchLabel,
                angleDeg = pitchDeg,
                isRoll = false,
                available = pitchAvailable,
                modifier = Modifier.weight(1f),
            )
            GenericAttitudeTile(
                chassisType = chassisType,
                title = strings.rollLabel,
                angleDeg = rollDeg,
                isRoll = true,
                available = rollAvailable,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun GenericAttitudeTile(
    chassisType: ChassisType,
    title: String,
    angleDeg: Float,
    isRoll: Boolean,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        !available -> TextMuted
        abs(angleDeg) > 28f -> CriticalCrimson
        abs(angleDeg) > 20f -> CautionOrange
        else -> TelemetryCyan
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0D171E))
            .border(1.dp, accent.copy(alpha = if (available) 0.55f else 0.30f), RoundedCornerShape(12.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = if (available) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                color = accent.copy(alpha = if (available) 0.16f else 0.10f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.8.dp, accent.copy(alpha = if (available) 0.55f else 0.25f)),
            ) {
                Text(
                    text = if (available) String.format(Locale.US, "%+.1f°", angleDeg) else "—",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = if (available) accent else TextMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        VehicleAttitudeGraphic(
            chassisType = chassisType,
            angle = angleDeg,
            roll = isRoll,
            available = available,
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp),
        )
    }
}

@Composable
internal fun VehicleAttitudeGraphic(
    chassisType: ChassisType,
    angle: Float,
    roll: Boolean,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = if (available && angle.isFinite()) angle.coerceIn(-45f, 45f) else 0f
    val animAngle by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 230),
        label = "vehicle_attitude",
    )

    Canvas(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .testTag(if (roll) "vehicle_roll_graphic" else "vehicle_pitch_graphic"),
    ) {
        if (size.width < 1f || size.height < 1f) return@Canvas

        // Alpine-slate instrument backdrop matching Unimog UNI-TOUCH attitude panel.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF162732), Color(0xFF0C171E), Color(0xFF091116)),
            ),
        )

        val s = minOf(size.width / 196f, size.height / 118f)
        val pivot = Offset(size.width / 2f, size.height * 0.62f)
        val accent = when {
            !available -> Color(0xFF6B808E)
            abs(clamped) > 28f -> AttColors.Red
            abs(clamped) > 20f -> AttColors.Warning
            else -> TelemetryCyan
        }

        // Crosshair guidelines
        drawLine(
            color = Color(0xFF314957).copy(alpha = 0.35f),
            start = Offset(size.width * 0.06f, pivot.y),
            end = Offset(size.width * 0.94f, pivot.y),
            strokeWidth = 0.8.dp.toPx(),
        )
        drawLine(
            color = Color(0xFF314957).copy(alpha = 0.35f),
            start = Offset(pivot.x, size.height * 0.08f),
            end = Offset(pivot.x, size.height * 0.90f),
            strokeWidth = 0.8.dp.toPx(),
        )

        // Technical degree arc (-35°..+35°)
        val arcR = if (roll) 56f * s else 66f * s
        val arcCenter = Offset(pivot.x, pivot.y + 4f * s)
        val arcTopLeft = Offset(arcCenter.x - arcR, arcCenter.y - arcR)
        val arcSize = Size(arcR * 2f, arcR * 2f)

        drawArc(
            color = Color(0xFF3B5566).copy(alpha = 0.55f),
            startAngle = -125f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = (2.2f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )
        for (sign in listOf(-1f, 1f)) {
            drawArc(
                color = AttColors.Warning.copy(alpha = if (available) 0.65f else 0.28f),
                startAngle = if (sign < 0) -125f else -68f,
                sweepAngle = 13f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = (2.6f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round),
            )
            drawArc(
                color = AttColors.Red.copy(alpha = if (available) 0.75f else 0.32f),
                startAngle = if (sign < 0) -125f else -62f,
                sweepAngle = 7f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = (2.8f * s).coerceAtLeast(1.6f), cap = StrokeCap.Round),
            )
        }
        for (deg in -35..35 step 5) {
            val major = deg % 15 == 0
            val rad = attRad(deg - 90f)
            val rInner = arcR - (if (major) 6f else 3.2f) * s
            val rOuter = arcR + (if (major) 2.5f else 1f) * s
            val p1 = Offset(arcCenter.x + cos(rad) * rInner, arcCenter.y + sin(rad) * rInner)
            val p2 = Offset(arcCenter.x + cos(rad) * rOuter, arcCenter.y + sin(rad) * rOuter)
            val tickColor = when {
                deg == 0 -> accent.copy(alpha = if (available) 0.95f else 0.5f)
                abs(deg) >= 30 -> AttColors.Red.copy(alpha = if (available) 0.8f else 0.35f)
                abs(deg) >= 20 -> AttColors.Warning.copy(alpha = if (available) 0.7f else 0.3f)
                else -> Color(0xFF6B8596).copy(alpha = 0.65f)
            }
            drawLine(
                color = tickColor,
                start = p1,
                end = p2,
                strokeWidth = ((if (major) 1.5f else 0.9f) * s).coerceAtLeast(0.6f),
                cap = StrokeCap.Round,
            )
        }
        // Moving pointer pip on degree arc
        run {
            val ptrRad = attRad(animAngle.coerceIn(-35f, 35f) - 90f)
            val tip = Offset(arcCenter.x + cos(ptrRad) * (arcR - 1.5f * s), arcCenter.y + sin(ptrRad) * (arcR - 1.5f * s))
            val bR = arcR + 6.5f * s
            val ptr = attPoly(
                listOf(
                    tip,
                    Offset(arcCenter.x + cos(ptrRad - 0.085f) * bR, arcCenter.y + sin(ptrRad - 0.085f) * bR),
                    Offset(arcCenter.x + cos(ptrRad + 0.085f) * bR, arcCenter.y + sin(ptrRad + 0.085f) * bR),
                ),
            )
            drawPath(ptr, color = accent)
        }

        // Ground deck baseline with soft gradient shadow & ticks
        val groundY = pivot.y + 26f * s
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1D2E38).copy(alpha = 0.65f), Color(0xFF070E12)),
                startY = groundY,
                endY = size.height,
            ),
            topLeft = Offset(0f, groundY),
            size = Size(size.width, (size.height - groundY).coerceAtLeast(0f)),
        )
        drawLine(
            color = accent.copy(alpha = if (available) 0.55f else 0.30f),
            start = Offset(size.width * 0.05f, groundY),
            end = Offset(size.width * 0.95f, groundY),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        for (x in -80..80 step 16) {
            val major = x % 32 == 0
            val px = pivot.x + x * s
            drawLine(
                color = if (x == 0) accent.copy(alpha = 0.85f) else Color(0xFF4C6575).copy(alpha = 0.50f),
                start = Offset(px, groundY),
                end = Offset(px, groundY + (if (major) 6f else 3.5f) * s),
                strokeWidth = ((if (x == 0) 1.6f else 0.9f) * s).coerceAtLeast(0.6f),
            )
        }

        // Tilted class-specific silhouette
        rotate(animAngle, pivot) {
            val d = AttDraw(this, pivot, s, accent, available)
            if (roll) {
                drawVehicleRoll(d, chassisType)
            } else {
                drawVehiclePitch(d, chassisType)
            }
        }
    }
}
