package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.TelemetrySample
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryHeroNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSteel,
    backgroundColor: Color = SurfaceArmored,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun BenchTestBanner(
    onExitClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AmberContainer)
            .border(1.5.dp, AmberPrimary, RoundedCornerShape(10.dp))
    ) {
        // Subtle hazard diagonal stripes on background
        Canvas(modifier = Modifier.matchParentSize()) {
            val stripeW = 14.dp.toPx()
            val gap = 22.dp.toPx()
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = AmberPrimary.copy(alpha = 0.14f),
                    start = Offset(x, size.height),
                    end = Offset(x + size.height, 0f),
                    strokeWidth = stripeW,
                )
                x += stripeW + gap
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AmberBright)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = strings.benchTestBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.benchTestBannerDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onExitClick != null) {
                TextButton(onClick = onExitClick) {
                    Text(
                        text = strings.exitBenchTest,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val alpha = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
            label = "dotAlpha",
        ).value
    } else {
        1f
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = alpha))
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun SpeedArcGauge(
    speedText: String,
    unitLabel: String,
    speedFraction: Float,
    accentColor: Color = AmberPrimary,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val animatedFrac by animateFloatAsState(
        targetValue = speedFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "speedSweep",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 11.dp.toPx()
            val inset = stroke / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer tick ring
            val cx = size.width / 2f
            val cy = size.height / 2f
            val tickOuter = (minOf(size.width, size.height) / 2f) - 1.dp.toPx()
            val tickInner = tickOuter - 5.dp.toPx()
            for (i in 0..10) {
                val deg = 135f + i * 27f
                val rad = Math.toRadians(deg.toDouble())
                val active = i / 10f <= animatedFrac + 0.02f
                drawLine(
                    color = if (active) accentColor else BorderSteel,
                    start = Offset(cx + cos(rad).toFloat() * tickInner, cy + sin(rad).toFloat() * tickInner),
                    end = Offset(cx + cos(rad).toFloat() * tickOuter, cy + sin(rad).toFloat() * tickOuter),
                    strokeWidth = if (i % 5 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Track arc
            drawArc(
                color = SurfaceElevated,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            // Value arc
            if (animatedFrac > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(AmberPrimary, AmberBright, CautionOrange, AmberPrimary)
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * animatedFrac,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = strings.speedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Text(
                text = speedText,
                style = TelemetryHeroNumberStyle,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
            )
        }
    }
}

@Composable
fun ThermalBar(
    label: String,
    tempText: String,
    unitLabel: String,
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val barColor = when {
        fraction >= 0.90f -> CriticalCrimson
        fraction >= 0.72f -> CautionOrange
        else -> AmberPrimary
    }
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(
                text = "$tempText$unitLabel",
                style = MaterialTheme.typography.labelLarge,
                color = if (fraction >= 0.90f) CriticalCrimson else TextPrimary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val segments = 12
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segments - 1)) / segments
            val filled = (fraction.coerceIn(0f, 1f) * segments).roundToInt()
            for (i in 0 until segments) {
                val color = if (i < filled) barColor else SurfaceElevated
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * (segW + gap), 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun BatteryPackBar(
    voltageV: Float,
    cellCount: Int,
    batteryPct: Int,
    currentA: Float,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val cellV = if (cellCount > 0) voltageV / cellCount else 0f
    val color = when {
        batteryPct <= 18 -> CriticalCrimson
        batteryPct <= 35 -> CautionOrange
        else -> LinkHealthy
    }
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "${strings.batteryLabel} · ${cellCount}S",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Text(
                text = String.format(Locale.US, "%.1fV (%d%%)", voltageV, batteryPct),
                style = MaterialTheme.typography.labelLarge,
                color = if (batteryPct <= 18) CriticalCrimson else TextPrimary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            drawRoundRect(
                color = SurfaceElevated,
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            val fillW = size.width * (batteryPct.coerceIn(0, 100) / 100f)
            if (fillW > 2f) {
                drawRoundRect(
                    color = color,
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "%s %.2fV", strings.cellAvgLabel, cellV),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = String.format(Locale.US, "%s %.1fA", strings.currentLabel, currentA),
                style = MaterialTheme.typography.labelSmall,
                color = AmberPrimary,
            )
        }
    }
}

@Composable
fun InclinometerCompass(
    pitchDeg: Float,
    rollDeg: Float,
    headingDeg: Float,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(VoidCharcoal)
                .border(1.dp, BorderSteel, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = minOf(size.width, size.height) * 0.42f

                // Horizon ring
                drawCircle(
                    color = BorderSteel,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                // Crosshair
                drawLine(BorderSteel, Offset(cx - radius, cy), Offset(cx + radius, cy), 1.dp.toPx())
                drawLine(BorderSteel, Offset(cx, cy - radius), Offset(cx, cy + radius), 1.dp.toPx())

                // Artificial horizon bar shifted by pitch & rotated by roll
                val pitchOffset = (pitchDeg / 45f).coerceIn(-1f, 1f) * (radius * 0.65f)
                rotate(degrees = -rollDeg.coerceIn(-45f, 45f), pivot = Offset(cx, cy)) {
                    drawLine(
                        color = AmberPrimary,
                        start = Offset(cx - radius * 0.78f, cy + pitchOffset),
                        end = Offset(cx + radius * 0.78f, cy + pitchOffset),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    // Chassis tick
                    drawLine(
                        color = AmberBright,
                        start = Offset(cx - 6.dp.toPx(), cy + pitchOffset - 6.dp.toPx()),
                        end = Offset(cx, cy + pitchOffset),
                        strokeWidth = 2.dp.toPx(),
                    )
                    drawLine(
                        color = AmberBright,
                        start = Offset(cx + 6.dp.toPx(), cy + pitchOffset - 6.dp.toPx()),
                        end = Offset(cx, cy + pitchOffset),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
                // Center reference reticle
                drawCircle(color = TextPrimary, radius = 3.dp.toPx(), center = Offset(cx, cy))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(Locale.US, "P %+.0f°", pitchDeg),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = String.format(Locale.US, "%s %03.0f°", strings.headingLabel, headingDeg),
                style = MaterialTheme.typography.labelSmall,
                color = AmberPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = String.format(Locale.US, "R %+.0f°", rollDeg),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

enum class StickAxis { VERTICAL, HORIZONTAL }

@Composable
fun VirtualThumbstick(
    label: String,
    axis: StickAxis,
    value: Float,
    disabled: Boolean = false,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    val displayValue by animateFloatAsState(
        targetValue = value.coerceIn(-1f, 1f),
        animationSpec = if (dragging) spring(stiffness = 2200f) else spring(dampingRatio = 0.72f, stiffness = 340f),
        label = "stickPos",
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
            Text(
                text = String.format(Locale.US, "%+d%%", (value * 100).roundToInt()),
                style = MaterialTheme.typography.labelSmall,
                color = if (disabled) CriticalCrimson else AmberPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(VoidCharcoal)
                .border(
                    width = if (dragging) 1.5.dp else 1.dp,
                    color = when {
                        disabled -> CriticalCrimson.copy(alpha = 0.6f)
                        dragging -> AmberPrimary
                        else -> BorderSteel
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                .pointerInput(disabled, axis) {
                    if (disabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val next = computeAxisValue(offset, size.width.toFloat(), size.height.toFloat(), axis)
                            onValueChange(next)
                        },
                        onDragEnd = {
                            dragging = false
                            onValueChange(0f)
                        },
                        onDragCancel = {
                            dragging = false
                            onValueChange(0f)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val next = computeAxisValue(change.position, size.width.toFloat(), size.height.toFloat(), axis)
                            onValueChange(next)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val knobR = 24.dp.toPx()

                // Tactical groove rail
                if (axis == StickAxis.VERTICAL) {
                    val railTop = knobR + 8.dp.toPx()
                    val railBottom = size.height - knobR - 8.dp.toPx()
                    drawLine(SurfaceElevated, Offset(cx, railTop), Offset(cx, railBottom), 12.dp.toPx(), StrokeCap.Round)
                    drawLine(BorderSteel, Offset(cx - 26.dp.toPx(), cy), Offset(cx + 26.dp.toPx(), cy), 1.5.dp.toPx())
                    val knobY = cy - displayValue * ((railBottom - railTop) / 2f)
                    if (!disabled) {
                        drawLine(
                            AmberPrimary.copy(alpha = 0.55f),
                            Offset(cx, cy),
                            Offset(cx, knobY),
                            6.dp.toPx(),
                            StrokeCap.Round,
                        )
                    }
                    drawStickKnob(Offset(cx, knobY), knobR, disabled, dragging)
                } else {
                    val railLeft = knobR + 8.dp.toPx()
                    val railRight = size.width - knobR - 8.dp.toPx()
                    drawLine(SurfaceElevated, Offset(railLeft, cy), Offset(railRight, cy), 12.dp.toPx(), StrokeCap.Round)
                    drawLine(BorderSteel, Offset(cx, cy - 26.dp.toPx()), Offset(cx, cy + 26.dp.toPx()), 1.5.dp.toPx())
                    val knobX = cx + displayValue * ((railRight - railLeft) / 2f)
                    if (!disabled) {
                        drawLine(
                            AmberPrimary.copy(alpha = 0.55f),
                            Offset(cx, cy),
                            Offset(knobX, cy),
                            6.dp.toPx(),
                            StrokeCap.Round,
                        )
                    }
                    drawStickKnob(Offset(knobX, cy), knobR, disabled, dragging)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStickKnob(
    center: Offset,
    radius: Float,
    disabled: Boolean,
    active: Boolean,
) {
    val ringColor = when {
        disabled -> CriticalCrimson
        active -> AmberBright
        else -> AmberPrimary
    }
    drawCircle(
        color = SurfaceElevated,
        radius = radius,
        center = center,
    )
    drawCircle(
        color = ringColor,
        radius = radius - 1.dp.toPx(),
        center = center,
        style = Stroke(width = if (active) 3.5.dp.toPx() else 2.5.dp.toPx()),
    )
    drawCircle(
        color = ringColor.copy(alpha = 0.9f),
        radius = radius * 0.34f,
        center = center,
    )
}

private fun computeAxisValue(pos: Offset, width: Float, height: Float, axis: StickAxis): Float {
    return if (axis == StickAxis.VERTICAL) {
        val half = (height / 2f).coerceAtLeast(1f)
        ((half - pos.y) / (half * 0.78f)).coerceIn(-1f, 1f)
    } else {
        val half = (width / 2f).coerceAtLeast(1f)
        ((pos.x - half) / (half * 0.78f)).coerceIn(-1f, 1f)
    }
}

@Composable
fun MultiSeriesTelemetryChart(
    samples: List<TelemetrySample>,
    showSpeed: Boolean,
    showVoltage: Boolean,
    showTemp: Boolean,
    showSignal: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasWidthPx by remember { mutableFloatStateOf(1f) }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VoidCharcoal)
            .border(1.dp, BorderSteel, RoundedCornerShape(10.dp))
            .pointerInput(samples.size) {
                if (samples.isEmpty()) return@pointerInput
                detectTapGestures { offset ->
                    val idx = ((offset.x / size.width.coerceAtLeast(1)) * (samples.size - 1))
                        .roundToInt()
                        .coerceIn(0, samples.lastIndex)
                    onSelectIndex(idx)
                }
            }
            .pointerInput(samples.size) {
                if (samples.isEmpty()) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (samples.size - 1))
                        .roundToInt()
                        .coerceIn(0, samples.lastIndex)
                    onSelectIndex(idx)
                }
            }
    ) {
        canvasWidthPx = size.width
        val padX = 12.dp.toPx()
        val padY = 14.dp.toPx()
        val w = (size.width - padX * 2).coerceAtLeast(1f)
        val h = (size.height - padY * 2).coerceAtLeast(1f)

        // Subtle horizontal grid
        for (i in 0..4) {
            val y = padY + (h / 4f) * i
            drawLine(BorderSteel.copy(alpha = 0.55f), Offset(padX, y), Offset(padX + w, y), 1.dp.toPx())
        }

        if (samples.size < 2) return@Canvas

        fun drawSeries(values: List<Float>, minVal: Float, maxVal: Float, color: Color) {
            val span = (maxVal - minVal).coerceAtLeast(0.1f)
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = padX + (idx.toFloat() / (samples.size - 1)) * w
                val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                val y = padY + (1f - norm) * h
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
        }

        if (showSpeed) {
            val maxSpd = (samples.maxOf { it.speedKmh } * 1.15f).coerceAtLeast(10f)
            drawSeries(samples.map { it.speedKmh }, 0f, maxSpd, AmberPrimary)
        }
        if (showVoltage) {
            val minV = (samples.minOf { it.voltageV } - 0.5f).coerceAtLeast(0f)
            val maxV = (samples.maxOf { it.voltageV } + 0.5f).coerceAtLeast(minV + 1f)
            drawSeries(samples.map { it.voltageV }, minV, maxV, LinkHealthy)
        }
        if (showTemp) {
            val minT = (samples.minOf { it.motorTempC } - 3f).coerceAtLeast(0f)
            val maxT = (samples.maxOf { it.motorTempC } + 5f).coerceAtLeast(minT + 10f)
            drawSeries(samples.map { it.motorTempC }, minT, maxT, CautionOrange)
        }
        if (showSignal) {
            drawSeries(samples.map { it.rssiDbm.toFloat() }, -100f, -30f, TelemetryCyan)
        }

        selectedIndex?.takeIf { it in samples.indices }?.let { idx ->
            val sx = padX + (idx.toFloat() / (samples.size - 1)) * w
            drawLine(TextPrimary.copy(alpha = 0.7f), Offset(sx, padY), Offset(sx, padY + h), 1.5.dp.toPx())
            drawCircle(TextPrimary, radius = 4.dp.toPx(), center = Offset(sx, padY))
        }
    }
}
