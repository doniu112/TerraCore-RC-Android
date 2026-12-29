package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Height
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.SnowcatControlState
import com.example.domain.SnowcatProfile
import com.example.i18n.LocalAppStrings
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// TerraCore industrial snowcat palette: neutral graphite, ice blue and high-contrast signals.
internal object PBColors {
    val PanelBackground = Color(0xFF111820)
    val PanelBorder = Color(0xFF506173)
    val AlpineTop = Color(0xFF3C6684)
    val AlpineMid = Color(0xFF28506E)
    val AlpineDeep = Color(0xFF19354A)
    val GridLine = Color(0x38C8E1F2)

    val MetalLight = Color(0xFF34424E)
    val MetalDark = Color(0xFF202C37)
    val MetalRecess = Color(0xFF101A23)
    val BezelOuter = Color(0xFFCBD4DE)
    val BezelInner = Color(0xFF6F7883)

    val PBRed = Color(0xFFE0202C)
    val PBRedBright = Color(0xFFFF6570)
    val PBRedDark = Color(0xFF9C121B)
    val PBYellow = Color(0xFFFACC15)
    val PBAmber = Color(0xFFF97316)
    val PBBlue = Color(0xFF0EA5E9)
    val PBBlueBright = Color(0xFF72D7FF)
    val PBGreen = Color(0xFF55D98C)
    val SnowWhite = Color(0xFFF1F5F9)
    val CorduroyStripe = Color(0xFFCBD5E1)
    val TextCrisp = Color(0xFFF8FAFC)
    val TextDim = Color(0xFFD4DFE9)
}

/**
 * Metallic PistenBully iTerminal profile strip (4 selectable grooming profiles).
 */
@Composable
internal fun ITerminalProfileBar(
    activeProfile: SnowcatProfile,
    onSelectProfile: (SnowcatProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val it = LocalAppStrings.current.iTerminal
    val profiles = listOf(
        Triple(SnowcatProfile.GROOM, it.profileGroom, PBColors.PBBlueBright),
        Triple(SnowcatProfile.STEEP, it.profileSteep, PBColors.PBRedBright),
        Triple(SnowcatProfile.PARK, it.profilePark, PBColors.PBYellow),
        Triple(SnowcatProfile.TRANSIT, it.profileTransit, PBColors.PBGreen),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        profiles.forEach { (prof, label, accent) ->
            val selected = activeProfile == prof
            val bg = if (selected) {
                Brush.verticalGradient(listOf(Color(0xFF535B65), Color(0xFF2E3339)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF3E444C), Color(0xFF272B30)))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) accent else Color(0xFF5E6670),
                        shape = RoundedCornerShape(9.dp),
                    )
                    .clickable { onSelectProfile(prof) }
                    .testTag("iterminal_profile_${prof.id.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) accent else Color(0xFF4F565E)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.sp,
                        ),
                        color = if (selected) PBColors.TextCrisp else PBColors.TextDim,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Original TerraCore working-machine stage: adaptively framed articulated isometric model
 * plus command preset and attitude/assist status badges.
 */
@Composable
internal fun ITerminalGroomerStage(
    snowcat: SnowcatControlState,
    bladePreset: BladePreset,
    aux: AuxState,
    steerNorm: Float,
    pitchDeg: Float,
    throttleNorm: Float = 0f,
    rollDeg: Float = 0f,
    telemetryAvailable: Boolean = true,
    showAttitude: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val bladeLabel = bladePreset.id
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(PBColors.AlpineTop, PBColors.AlpineMid, PBColors.AlpineDeep)
                )
            )
            .border(1.dp, Color(0xFF8AA3BA).copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
    ) {
        SnowcatVehicleScene(
            snowcat = snowcat,
            bladePreset = bladePreset,
            aux = aux,
            steer = steerNorm,
            drive = throttleNorm,
            pitch = if (telemetryAvailable) pitchDeg else 0f,
            roll = if (telemetryAvailable) rollDeg else 0f,
            modifier = Modifier.fillMaxSize(),
        )

        // Crisp HUD overlay pills (top-left pitch grade, top-right blade/winch status, bottom-right AutoTracer (A))
        if (showAttitude) {
            Surface(
                color = PBColors.MetalRecess,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) {
                val validGrade = telemetryAvailable && pitchDeg.isFinite() && abs(pitchDeg) < 89f
                Text(
                    text = if (validGrade) String.format(Locale.US, "%+.0f%%", kotlin.math.tan(pitchDeg * PI / 180.0) * 100.0) else "—",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    color = if (validGrade && abs(pitchDeg) > 25f) PBColors.PBRedBright else PBColors.TextCrisp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (aux.winch) {
                BadgeChip(
                    text = if (snowcat.winchAuto) "WINCH A" else "WINCH",
                    bg = if (snowcat.winchAuto) PBColors.PBBlue else PBColors.PBYellow,
                    fg = Color(0xFF0F172A),
                )
            }
            BadgeChip(text = bladeLabel, bg = Color(0xCC1E293B), fg = PBColors.SnowWhite)
        }

        if (snowcat.autoTracer || snowcat.slopeTracer) {
            Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (snowcat.slopeTracer) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PBColors.PBBlue.copy(alpha = 0.92f))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("S", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                    }
                }
                if (snowcat.autoTracer) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PBColors.PBYellow)
                            .border(1.5.dp, Color(0xFF422006), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("A", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFF1E293B))
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, bg: Color, fg: Color) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

/**
 * Dedicated instrument panel: large speed and exact RPM at the center of the dial;
 * battery, temperature, pressure and inclinations remain outside the dial.
 */
@Composable
internal fun ITerminalRoundDial(
    speedText: String,
    unitLabel: String,
    rpm: Int,
    batteryPct: Int,
    powerFraction: Float,
    pitchDeg: Float,
    rollDeg: Float,
    tempText: String,
    pressureBar: Float,
    ecoAutoActive: Boolean,
    telemetryAvailable: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val rpmFraction by animateFloatAsState(
        targetValue = if (telemetryAvailable) (rpm / 2500f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(220),
        label = "snowcatRpmArc",
    )
    val pressureFraction by animateFloatAsState(
        targetValue = if (telemetryAvailable && powerFraction.isFinite()) powerFraction.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(220),
        label = "snowcatHydraulicArc",
    )
    val batteryAccent = if (!telemetryAvailable) PBColors.TextDim else if (batteryPct < 20) PBColors.PBRedBright else PBColors.PBGreen
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PBColors.MetalDark)
            .border(1.dp, PBColors.PanelBorder, RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.weight(1.12f).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val diameter = size.minDimension * 0.88f
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val topLeft = Offset(center.x - radius, center.y - radius)
                val ring = Size(diameter, diameter)
                val width = 8.dp.toPx().coerceAtMost(diameter * 0.065f)
                drawCircle(PBColors.MetalRecess, radius + width / 2, center)
                drawCircle(PBColors.PanelBorder, radius + width / 2, center, style = Stroke(1.dp.toPx()))
                drawArc(Color(0xFF435363), 135f, 270f, false, topLeft, ring, style = Stroke(width, cap = StrokeCap.Round))
                // Red outer sector and optional eco operating range.
                drawArc(PBColors.PBRedDark, 135f + 270f * 0.72f, 270f * 0.28f, false, topLeft, ring, style = Stroke(width))
                if (ecoAutoActive) {
                    drawArc(PBColors.PBGreen, 135f + 270f * 0.38f, 270f * 0.12f, false, topLeft, ring, style = Stroke(width))
                }
                if (rpmFraction > 0f) {
                    drawArc(
                        if (rpmFraction >= 0.72f) PBColors.PBRedBright else PBColors.PBBlueBright,
                        135f, 270f * rpmFraction, false, topLeft, ring,
                        style = Stroke(width, cap = StrokeCap.Round),
                    )
                }
                for (i in 0..10) {
                    val rad = (135.0 + i * 27.0) * PI / 180.0
                    val from = radius - width * 1.5f
                    val to = radius - width * 0.75f
                    drawLine(
                        PBColors.TextDim,
                        Offset(center.x + (from * cos(rad)).toFloat(), center.y + (from * sin(rad)).toFloat()),
                        Offset(center.x + (to * cos(rad)).toFloat(), center.y + (to * sin(rad)).toFloat()),
                        strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (telemetryAvailable) speedText else "—",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp),
                    color = PBColors.TextCrisp, maxLines = 1,
                )
                Text(unitLabel, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = PBColors.TextDim)
                Spacer(Modifier.height(6.dp))
                Text(if (telemetryAvailable) "$rpm" else "—", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 17.sp), color = PBColors.PBBlueBright, maxLines = 1)
                Text(strings.rpmLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = PBColors.TextDim, maxLines = 1)
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            ITerminalReadout(strings.batteryLabel, if (telemetryAvailable) "$batteryPct%" else "—", batteryAccent)
            ITerminalReadout(strings.motorTempLabel, if (telemetryAvailable) tempText else "—", PBColors.TextCrisp)
            ITerminalReadout(strings.hydPressureLabel, if (telemetryAvailable) String.format(Locale.US, "%.1f bar", pressureBar) else "—", PBColors.PBBlueBright)
            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                drawRoundRect(PBColors.MetalRecess, cornerRadius = CornerRadius(2.dp.toPx()))
                drawRoundRect(PBColors.PBBlueBright, size = Size(size.width * pressureFraction, size.height), cornerRadius = CornerRadius(2.dp.toPx()))
            }
            ITerminalReadout(strings.iTerminal.slopePitchTitle, if (telemetryAvailable) String.format(Locale.US, "%+.0f°", pitchDeg) else "—",
                if (telemetryAvailable && abs(pitchDeg) > 25f) PBColors.PBRedBright else PBColors.TextCrisp)
            ITerminalReadout(strings.iTerminal.slopeRollTitle, if (telemetryAvailable) String.format(Locale.US, "%+.0f°", rollDeg) else "—",
                if (telemetryAvailable && abs(rollDeg) > 22f) PBColors.PBRedBright else PBColors.TextCrisp)
        }
    }
}

@Composable
private fun ITerminalReadout(label: String, value: String, accent: Color) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = PBColors.TextDim, fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = accent, fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Tall recessed PistenBully iTerminal vertical blue-fill parameter bar with top icon badge,
 * white scale ticks, bright sky-blue liquid fill, bottom digital readout box, and direct
 * vertical drag-to-adjust touch interaction!
 */
@Composable
internal fun ITerminalVerticalBar(
    icon: ImageVector,
    label: String,
    value: Int,
    active: Boolean,
    centerZero: Boolean = false,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = value.coerceIn(0, 100)
    val updateValue by rememberUpdatedState(onValueChange)
    val fillBrush = if (active) {
        Brush.verticalGradient(listOf(PBColors.PBBlueBright, PBColors.PBBlue))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(PBColors.MetalDark)
            .border(1.dp, if (active) PBColors.PanelBorder else Color(0xFF3F464F), RoundedCornerShape(10.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .semantics { contentDescription = "$label $clamped" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top icon badge (crisp white + orange accent when active)
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (active) PBColors.PBAmber.copy(alpha = 0.2f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) PBColors.PBAmber else PBColors.TextDim,
                modifier = Modifier.size(18.dp),
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold),
            color = PBColors.TextCrisp,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))

        // Interactive vertical liquid tube
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(PBColors.MetalRecess)
                .border(1.dp, Color(0xFF94A3B8).copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                .pointerInput(label) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        updateValue((frac * 100f).roundToInt())
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frac = clamped / 100f
                val pad = 2.dp.toPx()
                val usableH = size.height - pad * 2f
                if (centerZero) {
                    val midY = size.height / 2f
                    val y = pad + (1f - frac) * usableH
                    val topY = minOf(midY, y)
                    val barH = abs(midY - y).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        brush = fillBrush,
                        topLeft = Offset(pad, topY),
                        size = Size(size.width - pad * 2f, barH),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    drawLine(PBColors.PBYellow, Offset(0f, midY), Offset(size.width, midY), 1.5.dp.toPx())
                } else {
                    val barH = (usableH * frac).coerceAtLeast(if (frac > 0.02f) 4.dp.toPx() else 0f)
                    if (barH > 0f) {
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(pad, size.height - pad - barH),
                            size = Size(size.width - pad * 2f, barH),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
                // Quarter-scale ticks and a clear midpoint.
                for (tick in 1..3) {
                    val y = size.height * tick / 4f
                    drawLine(Color.White.copy(alpha = if (tick == 2) 0.65f else 0.35f),
                        Offset(0f, y), Offset(8.dp.toPx(), y), 1.dp.toPx())
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Digital value box underneath tube
        Surface(
            color = PBColors.MetalRecess,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, Color(0xFF475569)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (centerZero) "${clamped - 50}" else "$clamped%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
                color = if (active) PBColors.TextCrisp else PBColors.TextDim,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
    }
}

/**
 * Four equal-width parameter controls with readable labels and percent readouts.
 */
@Composable
internal fun ITerminalFourBarDeck(
    snowcat: SnowcatControlState,
    winchArmed: Boolean,
    onUpdateSnowcat: ((SnowcatControlState) -> SnowcatControlState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val it = LocalAppStrings.current.iTerminal
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ITerminalVerticalBar(
            icon = Icons.Filled.Height,
            label = it.bladeHeightLabel,
            value = snowcat.bladeHeightPct,
            active = true,
            centerZero = false,
            onValueChange = { v -> onUpdateSnowcat { it.copy(bladeHeightPct = v) } },
            modifier = Modifier.weight(1f),
        )
        ITerminalVerticalBar(
            icon = Icons.Filled.Grain,
            label = it.tillerRpmLabel,
            value = snowcat.tillerRpmPct,
            active = snowcat.tillerActive,
            onValueChange = { v -> onUpdateSnowcat { it.copy(tillerRpmPct = v, tillerActive = v > 0) } },
            modifier = Modifier.weight(1f),
        )
        ITerminalVerticalBar(
            icon = Icons.Filled.Compress,
            label = it.tillerPressureLabel,
            value = snowcat.tillerPressurePct,
            active = snowcat.tillerActive && snowcat.tillerLowered,
            onValueChange = { v -> onUpdateSnowcat { it.copy(tillerPressurePct = v) } },
            modifier = Modifier.weight(1f),
        )
        ITerminalVerticalBar(
            icon = Icons.Filled.Anchor,
            label = it.winchTensionLabel,
            value = snowcat.winchTensionPct,
            active = winchArmed,
            onValueChange = { v -> onUpdateSnowcat { it.copy(winchTensionPct = v) } },
            modifier = Modifier.weight(1f),
        )
    }
}
