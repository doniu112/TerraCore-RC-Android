package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

// Authentic PistenBully 600 / iTerminal HMI palette (cool alpine grid + brushed gunmetal + PB crimson + sky-blue bars)
internal object PBColors {
    val AlpineTop = Color(0xFF6E8BA5)
    val AlpineMid = Color(0xFF4F6B84)
    val AlpineDeep = Color(0xFF344A5E)
    val GridLine = Color(0x30DCE9F5)

    val MetalLight = Color(0xFF484E56)
    val MetalDark = Color(0xFF23272C)
    val MetalRecess = Color(0xFF171A1E)
    val BezelOuter = Color(0xFFCBD4DE)
    val BezelInner = Color(0xFF6F7883)

    val PBRed = Color(0xFFE0202C)
    val PBRedBright = Color(0xFFFF3845)
    val PBRedDark = Color(0xFF9C121B)
    val PBYellow = Color(0xFFFACC15)
    val PBAmber = Color(0xFFF97316)
    val PBBlue = Color(0xFF0EA5E9)
    val PBBlueBright = Color(0xFF38BDF8)
    val PBGreen = Color(0xFF22C55E)
    val SnowWhite = Color(0xFFF1F5F9)
    val CorduroyStripe = Color(0xFFCBD5E1)
    val TextCrisp = Color(0xFFF8FAFC)
    val TextDim = Color(0xFFCBD5E1)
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
                    .heightIn(min = 48.dp)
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
                            fontSize = 11.sp,
                            letterSpacing = 0.3.sp,
                        ),
                        color = if (selected) PBColors.TextCrisp else PBColors.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Full-bleed Alpine Blue Perspective Grid stage showing the iconic isometric red PistenBully 600,
 * angled front blade, optional ActiveWinch roof boom & cable, rear red/yellow AlpineFlexTiller
 * laying down ribbed fresh corduroy snow, and glowing (A) AutoTracer badge.
 */
@Composable
internal fun ITerminalGroomerStage(
    snowcat: SnowcatControlState,
    bladePreset: BladePreset,
    aux: AuxState,
    steerNorm: Float,
    pitchDeg: Float,
    throttleNorm: Float = 0f,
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
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Diagonal perspective alpine grid lines
            val gridStepX = w / 7f
            for (i in -3..10) {
                val xTop = i * gridStepX
                val xBot = xTop - h * 0.65f
                drawLine(PBColors.GridLine, Offset(xTop, 0f), Offset(xBot, h), 1.dp.toPx())
            }
            val gridStepY = h / 4.2f
            for (j in 0..5) {
                val y = j * gridStepY
                drawLine(PBColors.GridLine, Offset(0f, y), Offset(w, y + h * 0.14f), 1.dp.toPx())
            }

            // 2. Subtle top-left curved slope/grade arc
            val arcCenter = Offset(0f, h * 0.08f)
            val arcR = (h * 0.56f).coerceAtMost(w * 0.34f)
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = 82f,
                useCenter = false,
                topLeft = Offset(arcCenter.x - arcR, arcCenter.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            for (k in 0..5) {
                val deg = 12.0 + k * 12.5
                val rad = deg * PI / 180.0
                val tx = arcCenter.x + (arcR * cos(rad)).toFloat()
                val ty = arcCenter.y + (arcR * sin(rad)).toFloat()
                drawCircle(
                    color = if (k == 0) PBColors.PBBlueBright else Color.White.copy(alpha = 0.65f),
                    radius = if (k % 2 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    center = Offset(tx, ty),
                )
            }
            // Live pitch tick marker along arc
            val pitchFrac = ((pitchDeg.coerceIn(0f, 45f)) / 45f)
            val pRad = (12.0 + pitchFrac * 62.5) * PI / 180.0
            val pOuter = arcR + 8.dp.toPx()
            val pInner = arcR - 6.dp.toPx()
            drawLine(
                color = PBColors.PBRedBright,
                start = Offset(arcCenter.x + (pInner * cos(pRad)).toFloat(), arcCenter.y + (pInner * sin(pRad)).toFloat()),
                end = Offset(arcCenter.x + (pOuter * cos(pRad)).toFloat(), arcCenter.y + (pOuter * sin(pRad)).toFloat()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // 3. Isometric snowcat center
            val cx = w * 0.50f
            val cy = h * 0.54f
            val sc = (h / 185.dp.toPx()).coerceIn(0.68f, 1.35f)

            fun pt(dx: Float, dy: Float): Offset = Offset(cx + dx * sc.dp.toPx(), cy + dy * sc.dp.toPx())

            // Ground shadow
            drawOval(
                color = Color(0x5512202E),
                topLeft = Offset(cx - 88f * sc * density * 0.5f, cy + 12f * sc * density * 0.5f),
                size = Size(176f * sc * density * 0.5f, 48f * sc * density * 0.5f),
            )

            // 4. Fresh white corduroy snow trail streaming behind rear tiller
            if (snowcat.tillerActive && snowcat.tillerLowered) {
                val trailPath = Path().apply {
                    moveTo(pt(18f, -12f).x, pt(18f, -12f).y)
                    lineTo(pt(56f, 22f).x, pt(56f, 22f).y)
                    lineTo(pt(185f, 68f).x, pt(185f, 68f).y)
                    lineTo(pt(115f, 92f).x, pt(115f, 92f).y)
                    close()
                }
                drawPath(trailPath, color = PBColors.SnowWhite.copy(alpha = 0.88f))
                // Corduroy ribs
                for (r in 0..8) {
                    val t = r / 8f
                    val sx = 18f + t * 38f
                    val sy = -12f + t * 34f
                    drawLine(
                        color = PBColors.CorduroyStripe,
                        start = pt(sx, sy),
                        end = pt(sx + 108f, sy + 52f),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                }
            }

            // 5. Rear dark rubber track pair
            val trackPath = Path().apply {
                moveTo(pt(-46f, -16f).x, pt(-46f, -16f).y)
                lineTo(pt(6f, -34f).x, pt(6f, -34f).y)
                lineTo(pt(44f, -4f).x, pt(44f, -4f).y)
                lineTo(pt(-10f, 18f).x, pt(-10f, 18f).y)
                close()
            }
            drawPath(trackPath, color = Color(0xFF474E56))
            drawPath(trackPath, color = Color(0xFF1F2327), style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))

            // Near track side wall (white tread band)
            val nearTrack = Path().apply {
                moveTo(pt(-46f, -16f).x, pt(-46f, -16f).y)
                lineTo(pt(-46f, -4f).x, pt(-46f, -4f).y)
                lineTo(pt(-10f, 28f).x, pt(-10f, 28f).y)
                lineTo(pt(-10f, 18f).x, pt(-10f, 18f).y)
                close()
            }
            drawPath(nearTrack, color = Color(0xFFDDE3EA))
            drawPath(nearTrack, color = Color(0xFF23272B), style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))

            // Direction arrows on track
            val arrowColor = if (throttleNorm < -0.05f) Color.White.copy(alpha = 0.6f) else PBColors.PBYellow
            drawLine(arrowColor, pt(-22f, -2f), pt(-38f, -14f), 4.5.dp.toPx(), StrokeCap.Round)
            drawLine(arrowColor, pt(-38f, -14f), pt(-30f, -14f), 3.dp.toPx(), StrokeCap.Round)
            drawLine(arrowColor, pt(-38f, -14f), pt(-36f, -7f), 3.dp.toPx(), StrokeCap.Round)

            // 6. Iconic red PistenBully rear deck & cab
            val cabDeck = Path().apply {
                moveTo(pt(-18f, -34f).x, pt(-18f, -34f).y)
                lineTo(pt(14f, -44f).x, pt(14f, -44f).y)
                lineTo(pt(24f, -20f).x, pt(24f, -20f).y)
                lineTo(pt(-8f, -8f).x, pt(-8f, -8f).y)
                close()
            }
            drawPath(cabDeck, color = PBColors.PBRed)
            drawPath(cabDeck, color = PBColors.PBRedDark, style = Stroke(width = 1.4.dp.toPx()))

            // Cab house
            val cabPath = Path().apply {
                moveTo(pt(-42f, -22f).x, pt(-22f, -22f).y)
                lineTo(pt(-36f, -48f).x, pt(-36f, -48f).y)
                lineTo(pt(-12f, -52f).x, pt(-12f, -52f).y)
                lineTo(pt(-4f, -26f).x, pt(-4f, -26f).y)
                lineTo(pt(-24f, -14f).x, pt(-24f, -14f).y)
                close()
            }
            drawPath(cabPath, color = PBColors.PBRed)
            drawPath(cabPath, color = Color(0xFF4C090D), style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))

            // Tinted curved windshield
            val glassPath = Path().apply {
                moveTo(pt(-39f, -26f).x, pt(-39f, -26f).y)
                lineTo(pt(-34f, -45f).x, pt(-34f, -45f).y)
                lineTo(pt(-22f, -42f).x, pt(-22f, -42f).y)
                lineTo(pt(-25f, -20f).x, pt(-25f, -20f).y)
                close()
            }
            drawPath(glassPath, color = Color(0xFF283440))
            drawPath(glassPath, color = Color(0xFF9FB4C8), style = Stroke(width = 1.dp.toPx()))

            // Roof beacon glow
            if (aux.beacon) {
                drawCircle(PBColors.PBAmber.copy(alpha = 0.45f), 9.dp.toPx(), pt(-22f, -52f))
                drawCircle(PBColors.PBYellow, 3.5.dp.toPx(), pt(-22f, -52f))
            }

            // Headlight beam cones
            if (aux.lowBeam || aux.highBeam || aux.workFront) {
                val beam = Path().apply {
                    moveTo(pt(-36f, -34f).x, pt(-36f, -34f).y)
                    lineTo(pt(-118f, -48f).x, pt(-118f, -48f).y)
                    lineTo(pt(-95f, -10f).x, pt(-95f, -10f).y)
                    close()
                }
                drawPath(beam, color = (if (aux.highBeam) Color(0x55FFF7CC) else Color(0x3838BDF8)))
            }

            // 7. Front AllWayBlade (silver/white with lift offset & angle)
            val liftDy = -(snowcat.bladeHeightPct - 25) * 0.14f
            val tiltAngle = snowcat.bladeTiltDeg * 0.65f
            val bladeCenter = pt(-58f, -10f + liftDy)
            rotate(degrees = tiltAngle, pivot = bladeCenter) {
                val bladePath = Path().apply {
                    moveTo(pt(-74f, -20f + liftDy).x, pt(-74f, -20f + liftDy).y)
                    lineTo(pt(-54f, -28f + liftDy).x, pt(-54f, -28f + liftDy).y)
                    lineTo(pt(-42f, -8f + liftDy).x, pt(-42f, -8f + liftDy).y)
                    lineTo(pt(-62f, 2f + liftDy).x, pt(-62f, 2f + liftDy).y)
                    close()
                }
                drawPath(
                    bladePath,
                    color = if (bladePreset == BladePreset.TRANSPORT) PBColors.PBGreen else PBColors.SnowWhite,
                )
                drawPath(
                    bladePath,
                    color = Color(0xFF334155),
                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round),
                )
            }

            // 8. ActiveWinch turret & sweeping red boom (when armed)
            if (aux.winch) {
                val boom = Path().apply {
                    moveTo(pt(10f, -34f).x, pt(10f, -34f).y)
                    cubicTo(
                        pt(4f, -66f).x, pt(4f, -66f).y,
                        pt(-24f, -62f).x, pt(-24f, -62f).y,
                        pt(-30f, -44f).x, pt(-30f, -44f).y,
                    )
                }
                drawPath(boom, color = PBColors.PBRed, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(boom, color = Color(0xFF4C090D), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                // Uphill tension cable
                val cableColor = if (snowcat.winchAuto) PBColors.PBBlueBright else PBColors.PBYellow
                drawLine(
                    color = cableColor,
                    start = pt(-30f, -44f),
                    end = Offset(w * (0.28f + steerNorm * 0.12f), 0f),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f),
                    cap = StrokeCap.Round,
                )
            }

            // 9. Rear AlpineFlexTiller (red carrier + bright yellow comb when active!)
            val tillerFill = if (snowcat.tillerActive) PBColors.PBYellow else Color(0xFFE2E8F0)
            val tillerFrame = if (snowcat.tillerActive) PBColors.PBRed else Color(0xFF94A3B8)
            val tillerBaseY = if (snowcat.tillerLowered) 0f else -8f

            // Red push hitch from rear deck
            drawLine(tillerFrame, pt(16f, -10f), pt(34f, 6f + tillerBaseY), 4.dp.toPx(), StrokeCap.Round)
            // Tiller main yellow drum bar
            val drumPath = Path().apply {
                moveTo(pt(14f, -8f + tillerBaseY).x, pt(14f, -8f + tillerBaseY).y)
                lineTo(pt(58f, 22f + tillerBaseY).x, pt(58f, 22f + tillerBaseY).y)
                lineTo(pt(46f, 34f + tillerBaseY).x, pt(46f, 34f + tillerBaseY).y)
                lineTo(pt(4f, 2f + tillerBaseY).x, pt(4f, 2f + tillerBaseY).y)
                close()
            }
            drawPath(drumPath, color = tillerFill)
            drawPath(drumPath, color = Color(0xFF334155), style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
            // Red top housing strip
            drawLine(tillerFrame, pt(16f, -6f + tillerBaseY), pt(54f, 20f + tillerBaseY), 5.dp.toPx(), StrokeCap.Round)

            // Side finishing flaps (yellow when active)
            val flapL = Path().apply {
                moveTo(pt(12f, -10f + tillerBaseY).x, pt(12f, -10f + tillerBaseY).y)
                lineTo(pt(2f, -24f + tillerBaseY).x, pt(2f, -24f + tillerBaseY).y)
                lineTo(pt(-4f, -10f + tillerBaseY).x, pt(-4f, -10f + tillerBaseY).y)
                close()
            }
            drawPath(flapL, color = tillerFill)
            drawPath(flapL, color = Color(0xFF334155), style = Stroke(width = 1.2.dp.toPx()))
            val flapR = Path().apply {
                moveTo(pt(56f, 24f + tillerBaseY).x, pt(56f, 24f + tillerBaseY).y)
                lineTo(pt(68f, 40f + tillerBaseY).x, pt(68f, 40f + tillerBaseY).y)
                lineTo(pt(52f, 42f + tillerBaseY).x, pt(52f, 42f + tillerBaseY).y)
                close()
            }
            drawPath(flapR, color = tillerFill)
            drawPath(flapR, color = Color(0xFF334155), style = Stroke(width = 1.2.dp.toPx()))
        }

        // Crisp HUD overlay pills (top-left pitch grade, top-right blade/winch status, bottom-right AutoTracer (A))
        Surface(
            color = Color(0xCC1E293B),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
            Text(
                text = String.format(Locale.US, "%+.0f%%", kotlin.math.tan(pitchDeg * PI / 180.0) * 100.0),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = if (abs(pitchDeg) > 25f) PBColors.PBRedBright else PBColors.TextCrisp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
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
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

/**
 * Signature round PistenBully 600 iTerminal instrument dial:
 * metallic outer bezel, 0–25 (×100 rpm) arc with green/blue/red zones, crimson needle,
 * central large white digital speed readout, left orange battery arc, right blue hydro/power arc,
 * bottom live pitch & roll snowcat tilt icons with numeric values, and corner temp / pressure badges.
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
    modifier: Modifier = Modifier,
) {
    val rpmHundreds = (rpm / 100f).coerceIn(0f, 25f)
    val clampedBat = (batteryPct / 100f).coerceIn(0f, 1f)
    val clampedPwr = powerFraction.coerceIn(0f, 1f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = side * 0.47f

            // Outer chrome/metallic bezel
            drawCircle(
                brush = Brush.verticalGradient(listOf(PBColors.BezelOuter, PBColors.BezelInner, Color(0xFF2B3036))),
                radius = outerR,
                center = Offset(cx, cy),
            )
            // White scale ring
            val scaleRingR = outerR * 0.90f
            drawCircle(color = Color(0xFFEDF2F7), radius = scaleRingR, center = Offset(cx, cy))

            // Outer colored RPM zone arcs (start 135°, sweep 270°)
            val arcR = scaleRingR * 0.87f
            val strokeW = side * 0.075f
            val tl = Offset(cx - arcR, cy - arcR)
            val sz = Size(arcR * 2f, arcR * 2f)

            // Green optimal zone (11..16 of 25 => 118.8°..172.8°)
            drawArc(
                color = PBColors.PBGreen.copy(alpha = 0.85f),
                startAngle = 135f + (11f / 25f) * 270f,
                sweepAngle = (5f / 25f) * 270f,
                useCenter = false,
                topLeft = tl,
                size = sz,
                style = Stroke(strokeW),
            )
            // Optional blue eco/auto zone (9.5..12)
            if (ecoAutoActive) {
                drawArc(
                    color = PBColors.PBBlueBright.copy(alpha = 0.9f),
                    startAngle = 135f + (9.5f / 25f) * 270f,
                    sweepAngle = (2.5f / 25f) * 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = sz,
                    style = Stroke(strokeW),
                )
            }
            // Red danger zone (18..25)
            drawArc(
                color = PBColors.PBRedBright.copy(alpha = 0.9f),
                startAngle = 135f + (18f / 25f) * 270f,
                sweepAngle = (7f / 25f) * 270f,
                useCenter = false,
                topLeft = tl,
                size = sz,
                style = Stroke(strokeW),
            )

            // Tick marks 0..25
            for (t in 0..25) {
                val deg = 135.0 + (t / 25.0) * 270.0
                val rad = deg * PI / 180.0
                val major = t % 5 == 0
                val r1 = scaleRingR * (if (major) 0.78f else 0.84f)
                val r2 = scaleRingR * 0.96f
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(cx + (r1 * cos(rad)).toFloat(), cy + (r1 * sin(rad)).toFloat()),
                    end = Offset(cx + (r2 * cos(rad)).toFloat(), cy + (r2 * sin(rad)).toFloat()),
                    strokeWidth = if (major) 2.2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Inner dark face
            val innerR = scaleRingR * 0.73f
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFF282D32), Color(0xFF171A1E))),
                radius = innerR,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color(0xFF64748B).copy(alpha = 0.45f),
                radius = innerR,
                center = Offset(cx, cy),
                style = Stroke(1.2.dp.toPx()),
            )

            // Inner left amber battery bar
            val miniR = innerR * 0.84f
            val miniW = side * 0.036f
            val miniTl = Offset(cx - miniR, cy - miniR)
            val miniSz = Size(miniR * 2f, miniR * 2f)
            drawArc(Color(0xFF334155), 148f, 64f, false, miniTl, miniSz, style = Stroke(miniW, cap = StrokeCap.Round))
            drawArc(
                color = if (batteryPct < 20) PBColors.PBRedBright else PBColors.PBAmber,
                startAngle = 212f - 64f * clampedBat,
                sweepAngle = 64f * clampedBat,
                useCenter = false,
                topLeft = miniTl,
                size = miniSz,
                style = Stroke(miniW, cap = StrokeCap.Round),
            )

            // Inner right sky-blue power / hydro demand bar
            drawArc(Color(0xFF334155), 328f, 64f, false, miniTl, miniSz, style = Stroke(miniW, cap = StrokeCap.Round))
            drawArc(
                color = PBColors.PBBlueBright,
                startAngle = 392f - 64f * clampedPwr,
                sweepAngle = 64f * clampedPwr,
                useCenter = false,
                topLeft = miniTl,
                size = miniSz,
                style = Stroke(miniW, cap = StrokeCap.Round),
            )

            // Red needle sweeping RPM ring
            val needleDeg = 135f + (rpmHundreds / 25f) * 270f
            val nRad = needleDeg * PI / 180.0
            val nStart = innerR * 0.98f
            val nEnd = scaleRingR * 0.97f
            drawLine(
                color = PBColors.PBRedBright,
                start = Offset(cx + (nStart * cos(nRad)).toFloat(), cy + (nStart * sin(nRad)).toFloat()),
                end = Offset(cx + (nEnd * cos(nRad)).toFloat(), cy + (nEnd * sin(nRad)).toFloat()),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Crisp center text overlay: large speed + pitch/roll mini gauges
        Column(
            modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = speedText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                    ),
                    color = PBColors.TextCrisp,
                    maxLines = 1,
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = PBColors.TextDim,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = PBColors.PBAmber, modifier = Modifier.size(11.dp))
                    Text("$batteryPct%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp), color = PBColors.PBAmber)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Filled.Speed, contentDescription = null, tint = PBColors.PBBlueBright, modifier = Modifier.size(11.dp))
                    Text("${(rpm / 100)}×100", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp), color = PBColors.PBBlueBright)
                }
            }
            Spacer(Modifier.height(5.dp))
            // Mini PistenBully pitch & roll balance readouts
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MiniTiltChip(pitchDeg, isRoll = false)
                MiniTiltChip(rollDeg, isRoll = true)
            }
        }

        // Bottom-left temperature badge
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(Icons.Filled.Thermostat, contentDescription = null, tint = PBColors.TextDim, modifier = Modifier.size(13.dp))
            Text(tempText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp), color = PBColors.TextCrisp)
        }
        // Bottom-right hydraulic pressure badge
        Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(Icons.Filled.OilBarrel, contentDescription = null, tint = PBColors.TextDim, modifier = Modifier.size(13.dp))
            Text(
                text = String.format(Locale.US, "%.1f bar", pressureBar),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = PBColors.TextCrisp,
            )
        }
    }
}

@Composable
private fun MiniTiltChip(angleDeg: Float, isRoll: Boolean) {
    val accent = when {
        abs(angleDeg) > 25f -> PBColors.PBRedBright
        abs(angleDeg) > 18f -> PBColors.PBAmber
        else -> PBColors.PBYellow
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(width = 24.dp, height = 10.dp)) {
            drawLine(accent, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
            rotate(degrees = angleDeg.coerceIn(-35f, 35f), pivot = Offset(size.width / 2f, size.height / 2f)) {
                drawRoundRect(
                    color = PBColors.PBBlueBright,
                    topLeft = Offset(if (isRoll) 5.dp.toPx() else 3.dp.toPx(), 1.dp.toPx()),
                    size = Size(if (isRoll) 14.dp.toPx() else 18.dp.toPx(), 6.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
        }
        Text(
            text = String.format(Locale.US, "%+.0f°", angleDeg),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = if (abs(angleDeg) > 18f) accent else PBColors.TextCrisp,
        )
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
    val fillBrush = if (active) {
        Brush.verticalGradient(listOf(PBColors.PBBlueBright, PBColors.PBBlue))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155)))
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2B3036))
            .border(1.dp, if (active) Color(0xFF64748B) else Color(0xFF3F464F), RoundedCornerShape(10.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .semantics { contentDescription = "$label $clamped" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top icon badge (crisp white + orange accent when active)
        Box(
            modifier = Modifier
                .size(24.dp)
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

        Spacer(Modifier.height(3.dp))

        // Interactive vertical liquid tube
        Box(
            modifier = Modifier
                .weight(1f)
                .width(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(PBColors.MetalRecess)
                .border(1.dp, Color(0xFF94A3B8).copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                .pointerInput(label) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange((frac * 100f).roundToInt())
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
                // Crisp mid tick
                drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, size.height * 0.5f), Offset(5.dp.toPx(), size.height * 0.5f), 1.dp.toPx())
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
                text = if (centerZero) "${clamped - 50}" else "$clamped",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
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
 * Brushed-gunmetal 4-column PistenBully parameter deck directly matching the real iTerminal HMI.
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
            centerZero = true,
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
