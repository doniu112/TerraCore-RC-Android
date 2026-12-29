package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.AuxState
import com.example.domain.BladePreset
import com.example.domain.SnowcatControlState
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Outline = Color(0xFF14212B)
private val Rubber = Color(0xFF28343D)
private val RubberTop = Color(0xFF465560)
private val Metal = Color(0xFFA8BDCA)
private val Steel = Color(0xFFDCE7ED)
private val CabRed = Color(0xFFD83B40)
private val CabRoof = Color(0xFFF56868)
private val CabSide = Color(0xFFAC252C)
private val Glass = Color(0xFF203746)
private val GlassLight = Color(0xFF4E7488)
private val LampWhite = Color(0xFFE0F8FF)
private val LampWarm = Color(0xFFFFD66E)

/** Animation affects rendering only. None of these states update a receiver command. */
@Composable
private fun visualFloat(value: Float, name: String, duration: Int = 280): State<Float> =
    animateFloatAsState(
        targetValue = if (value.isFinite()) value else 0f,
        animationSpec = tween(durationMillis = duration),
        label = name,
    )

private data class SceneMotion(
    val left: Float = 0f,
    val right: Float = 0f,
    val tiller: Float = 0f,
    val blink: Float = 0f,
)

private fun wrapPhase(value: Float): Float = ((value % 1f) + 1f) % 1f

/** Stop the frame loop altogether when neither motion nor any flashing lamp is requested. */
@Composable
private fun rememberSceneMotion(drive: Float, steering: Float, tiller: Float, flashing: Boolean): State<SceneMotion> {
    val safeDrive = if (drive.isFinite()) drive.coerceIn(-1f, 1f) else 0f
    val safeSteer = if (steering.isFinite()) steering.coerceIn(-1f, 1f) else 0f
    val safeTiller = if (tiller.isFinite()) tiller.coerceIn(0f, 1f) else 0f
    val latestDrive by rememberUpdatedState(safeDrive)
    val latestSteer by rememberUpdatedState(safeSteer)
    val latestTiller by rememberUpdatedState(safeTiller)
    val active = abs(safeDrive) > 0.02f || abs(safeSteer) > 0.02f || safeTiller > 0.01f || flashing
    val motion = remember { mutableStateOf(SceneMotion()) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastFrame = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (lastFrame != 0L && now - lastFrame < 30_000_000L) return@withFrameNanos
                val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrame = now
                val old = motion.value
                motion.value = SceneMotion(
                    left = wrapPhase(old.left + (latestDrive + latestSteer * 0.65f).coerceIn(-1f, 1f) * 2.8f * dt),
                    right = wrapPhase(old.right + (latestDrive - latestSteer * 0.65f).coerceIn(-1f, 1f) * 2.8f * dt),
                    tiller = wrapPhase(old.tiller + latestTiller * 5.5f * dt),
                    blink = wrapPhase(old.blink + dt * 1.15f),
                )
            }
        }
    }
    return motion
}

private data class Point3(val x: Float, val y: Float, val z: Float = 0f)

/**
 * Orthographic isometric projection. Ground geometry does not tilt with the machine.
 * Coordinate convention: negative X is nose, positive Y is visible track, positive Z is up.
 */
private class GroomerProjection(
    private val origin: Offset,
    val scale: Float,
    yawDeg: Float,
    pitchDeg: Float,
    rollDeg: Float,
) {
    private val yaw = yawDeg * PI / 180.0
    private val pitch = pitchDeg * PI / 180.0
    private val roll = rollDeg * PI / 180.0
    private val cy = cos(yaw).toFloat()
    private val sy = sin(yaw).toFloat()
    private val cp = cos(pitch).toFloat()
    private val sp = sin(pitch).toFloat()
    private val cr = cos(roll).toFloat()
    private val sr = sin(roll).toFloat()

    fun at(p: Point3, ground: Boolean = false): Offset {
        val x0 = if (ground) p.x else p.x * cp + p.z * sp
        val z0 = if (ground) p.z else -p.x * sp + p.z * cp
        val y0 = if (ground) p.y else p.y * cr - z0 * sr
        val z = if (ground) z0 else p.y * sr + z0 * cr
        val x = if (ground) x0 else x0 * cy - y0 * sy
        val y = if (ground) y0 else x0 * sy + y0 * cy
        return origin + Offset((0.88f * x - 0.66f * y) * scale, (0.32f * x + 0.43f * y - 0.96f * z) * scale)
    }
}

private fun pathOf(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
}

/** Drawing in model coordinates keeps the geometry proportional on phones and tablets. */
private class GroomerPainter(private val draw: DrawScope, private val p: GroomerProjection) {
    fun point(x: Float, y: Float, z: Float = 0f): Offset = p.at(Point3(x, y, z))
    fun face(color: Color, vararg v: Point3, outline: Boolean = true) = with(draw) {
        val path = pathOf(v.map { p.at(it) })
        drawPath(path, color)
        if (outline) drawPath(path, Outline, style = Stroke(width = (0.8f * p.scale).coerceAtLeast(0.65f), join = StrokeJoin.Round))
    }
    fun line(color: Color, width: Float, a: Point3, b: Point3) = with(draw) {
        drawLine(color, p.at(a), p.at(b), (width * p.scale).coerceAtLeast(0.7f), StrokeCap.Round)
    }
    fun light(color: Color, size: Float, pos: Point3, glow: Float) = with(draw) {
        val at = p.at(pos)
        val r = size * p.scale
        if (glow > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = 0.52f * glow), color.copy(alpha = 0f)), center = at, radius = r * 4f),
                radius = r * 4f,
                center = at,
            )
        }
        drawCircle(if (glow > 0.12f) color else Color(0xFF657781), r, at)
        if (glow > 0.6f) drawCircle(Color.White.copy(alpha = 0.8f), r * 0.4f, at)
    }
    fun beam(color: Color, amount: Float, vararg v: Point3) = with(draw) {
        if (amount > 0.01f) drawPath(pathOf(v.map { p.at(it) }), color.copy(alpha = amount.coerceIn(0f, 1f) * 0.20f))
    }
    fun box(x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float, front: Color, side: Color, top: Color) {
        face(front, Point3(x0,y0,z0), Point3(x0,y1,z0), Point3(x0,y1,z1), Point3(x0,y0,z1))
        face(side, Point3(x0,y1,z0), Point3(x1,y1,z0), Point3(x1,y1,z1), Point3(x0,y1,z1))
        face(top, Point3(x0,y0,z1), Point3(x0,y1,z1), Point3(x1,y1,z1), Point3(x1,y0,z1))
    }

    fun track(y0: Float, y1: Float, phase: Float) {
        val x0 = -57f
        val x1 = 56f
        val profile = listOf(-57f to 6f, -50f to 1f, 48f to 1f, 56f to 6f, 56f to 17f, 49f to 23f, -49f to 23f, -57f to 17f)
        face(Rubber, *profile.map { Point3(it.first, y1, it.second) }.toTypedArray())
        face(Color(0xFF33434F), Point3(x0,y0,6f), Point3(x0,y1,6f), Point3(x0,y1,17f), Point3(x0,y0,17f))
        face(RubberTop, Point3(-49f,y0,23f), Point3(-49f,y1,23f), Point3(49f,y1,23f), Point3(49f,y0,23f))
        face(Color(0xFF536674), Point3(-57f,y0,17f), Point3(-57f,y1,17f), Point3(-49f,y1,23f), Point3(-49f,y0,23f))
        // Wheels, outer track edge and moving crossbars are distinct at any display size.
        for (i in 0..5) {
            val x = -44f + i * 18f
            val radius = if (i == 0 || i == 5) 8f else 6.4f
            val rim = (0..15).map { j ->
                val a = j * 2.0 * PI / 16.0
                Point3(x + cos(a).toFloat() * radius, y1 + 0.3f, 12f + sin(a).toFloat() * radius)
            }
            face(Color(0xFF73818B), *rim.toTypedArray())
            val hub = rim.map { Point3(x + (it.x - x) * 0.42f, y1 + 0.6f, 12f + (it.z - 12f) * 0.42f) }
            face(Color(0xFF2E3942), *hub.toTypedArray())
        }
        for (i in 0..14) {
            val x = -48f + wrapPhase((i + phase) / 15f) * 96f
            line(Steel, 1.7f, Point3(x,y0,23.5f), Point3(x,y1,23.5f))
            line(Color(0xFF9EADB8), 1.6f, Point3(x,y1 + 0.7f,2f), Point3(x,y1 + 0.7f,5f))
        }
        line(Color(0xFF91A2AC), 1.1f, Point3(-49f,y1,22.7f), Point3(49f,y1,22.7f))
    }

    fun tiller(lower: Float, running: Float, pressure: Float, phase: Float) {
        val z = 5f + 22f * (1f - lower)
        val reach = 78f + 6f * lower
        line(Metal, 3f, Point3(47f,-13f,25f), Point3(reach - 9f,-17f,z + 9f))
        line(Metal, 3f, Point3(47f,13f,25f), Point3(reach - 9f,17f,z + 9f))
        box(reach-12f,reach+7f,-48f,48f,z,z+8f,Color(0xFF813137),CabSide,CabRed)
        box(reach+5f,reach+16f,-48f,48f,z-1f,z+4f,Color(0xFF997D42),Color(0xFFB88C31),Color(0xFFD5B24B))
        // Yellow working shaft and grooming ribs, rotating only when commanded active.
        for (i in 0..11) {
            val y = -44f + i * 8f
            val a = (phase + i * 0.085f) * 2f * PI
            val tip = 1.8f + 2.3f * sin(a).toFloat() * running
            line(if (running > 0.1f) LampWarm else Metal, 1.6f, Point3(reach+7f,y,z+1f), Point3(reach+13f,y,z-tip))
        }
        val pressTone = if (pressure > 0.8f) PBColors.PBRedBright else PBColors.PBBlueBright
        line(pressTone, 2f, Point3(reach-5f,-42f,z+8.7f), Point3(reach-5f,42f,z+8.7f))
    }

    fun cabin() {
        // Rear power unit with vent slots.
        box(0f,49f,-25f,25f,27f,38f,CabSide,CabSide,CabRed)
        box(9f,42f,-20f,20f,38f,43f,CabSide,CabSide,CabRoof)
        for (i in 0..5) {
            val x = 14f + i * 4.5f
            line(Outline, 1.1f, Point3(x,-10f,43.4f), Point3(x,10f,43.4f))
        }
        // Broad low front nose and tall sloped glazing.
        box(-48f,-1f,-25f,25f,27f,37f,CabRed,CabSide,CabRoof)
        face(CabRed, Point3(-48f,-25f,37f), Point3(-48f,25f,37f), Point3(-39f,24f,66f), Point3(-39f,-24f,66f))
        face(CabSide, Point3(-48f,25f,37f), Point3(-1f,25f,37f), Point3(-4f,24f,66f), Point3(-39f,24f,66f))
        face(CabRoof, Point3(-39f,-24f,66f), Point3(-39f,24f,66f), Point3(-4f,24f,66f), Point3(-4f,-24f,66f))
        face(Glass, Point3(-46.5f,-20f,42f), Point3(-46.5f,20f,42f), Point3(-40f,20f,63f), Point3(-40f,-20f,63f))
        line(GlassLight, 1.5f, Point3(-46.7f,0f,42f), Point3(-40.3f,0f,63f))
        face(Glass, Point3(-44f,25.3f,41f), Point3(-6f,25.3f,41f), Point3(-8f,24.3f,62f), Point3(-38f,24.3f,62f))
        line(GlassLight, 1.4f, Point3(-24f,25.5f,41f), Point3(-24f,24.5f,62f))
        line(Color(0xFF86A5B6), 1.1f, Point3(-43f,25.6f,44f), Point3(-37f,24.6f,58f))
        line(Outline, 1.5f, Point3(-15f,25.7f,39f), Point3(-9f,25.7f,39f))
        // Wide front fascia, roof highlights, steps, and exhaust.
        line(Color(0xFFFC9A94), 1.5f, Point3(-39f,-23f,66.4f), Point3(-39f,23f,66.4f))
        line(Steel, 2f, Point3(-38f,26f,28f), Point3(-20f,26f,28f))
        box(0f,4f,-20f,-16f,41f,60f,Outline,Rubber,Metal)
    }

    fun winch(extension: Float, tension: Float, auto: Boolean, steer: Float) = with(draw) {
        if (extension <= 0.005f) return@with
        val height = 43f + extension * 34f
        val tipX = 12f - extension * 35f
        val tipY = -steer * 16f * extension
        val base = Point3(20f,0f,43f)
        val joint = Point3(13f,0f,height)
        val tip = Point3(tipX,tipY,height-5f)
        box(10f,29f,-10f,10f,42f,51f,CabSide,CabSide,CabRed)
        line(Outline, 8.5f, base, joint)
        line(CabRed, 6.5f, base, joint)
        line(Outline, 8.5f, joint, tip)
        line(CabRoof, 6.5f, joint, tip)
        line(Metal, 2.7f, Point3(24f,0f,47f), Point3(14f,0f,height-9f))
        val anchor = p.at(Point3(-122f, -28f + steer * 35f, 43f), ground = true)
        val start = p.at(tip)
        val slack = (1f - tension) * 9f * p.scale
        val cable = Path().apply {
            moveTo(start.x,start.y)
            quadraticTo((start.x + anchor.x) / 2f, (start.y + anchor.y) / 2f + slack, anchor.x,anchor.y)
        }
        drawPath(cable, if (auto) PBColors.PBBlueBright else LampWarm, alpha = extension, style = Stroke(1.7f * p.scale, cap = StrokeCap.Round))
        drawCircle(PBColors.PBBlueBright.copy(alpha = extension), 2.5f * p.scale, anchor)
    }

    fun blade(lift: Float, bend: Float, tilt: Float, edgeColor: Color) {
        val base = 4f + lift * 25f
        // Both wings change their longitudinal coordinate. V and U are actual different meshes.
        fun x(y: Float): Float {
            val outer = abs(y) / 55f
            return -84f - if (bend >= 0f) bend * 16f * (1f - outer) else -bend * 16f * outer
        }
        fun bottom(y: Float): Float = (base + sin(tilt * PI / 180.0).toFloat() * y * 0.50f).coerceAtLeast(1f)
        for (side in listOf(-19f,19f)) {
            line(Outline, 5f, Point3(-48f,side,23f), Point3(x(side)+5f,side,bottom(side)+8f))
            line(Metal, 3f, Point3(-48f,side,23f), Point3(x(side)+5f,side,bottom(side)+8f))
            line(Steel, 1.8f, Point3(-55f,side,29f), Point3(x(side)+6f,side,bottom(side)+14f))
        }
        val edges = listOf(-55f,-20f,0f,20f,55f)
        for (i in 0 until edges.lastIndex) {
            val a = edges[i]
            val b = edges[i+1]
            // Curved steel moldboard: two faces and a contrasting wear edge.
            face(Color(0xFF93A9B7), Point3(x(a),a,bottom(a)), Point3(x(b),b,bottom(b)), Point3(x(b)-4f,b,bottom(b)+8f), Point3(x(a)-4f,a,bottom(a)+8f))
            face(Steel, Point3(x(a)-4f,a,bottom(a)+8f), Point3(x(b)-4f,b,bottom(b)+8f), Point3(x(b)+1f,b,bottom(b)+20f), Point3(x(a)+1f,a,bottom(a)+20f))
            line(edgeColor, 2f, Point3(x(a),a,bottom(a)+0.4f), Point3(x(b),b,bottom(b)+0.4f))
            line(Color(0xFFF1FAFF), 1.2f, Point3(x(a)+1f,a,bottom(a)+20f), Point3(x(b)+1f,b,bottom(b)+20f))
        }
        for (y in listOf(-55f,55f)) {
            face(Color(0xFF8398A7), Point3(x(y),y,bottom(y)), Point3(x(y)+12f,y,bottom(y)+5f), Point3(x(y)+12f,y,bottom(y)+17f), Point3(x(y)+1f,y,bottom(y)+20f))
        }
    }
}

private fun DrawScope.drawGround(p: GroomerProjection, trail: Float, drive: Float, phase: Float) {
    val grid = Color(0x307EC5EC)
    for (i in -9..9) {
        val n = i * 23f
        drawLine(grid, p.at(Point3(n,-240f), true), p.at(Point3(n,240f), true), 1.dp.toPx())
        drawLine(grid, p.at(Point3(-240f,n), true), p.at(Point3(240f,n), true), 1.dp.toPx())
    }
    if (trail > 0.01f) {
        // The freshly worked snow is anchored at the rear tiller, never under the front blade.
        val near = 97f
        val far = near + (28f + 34f * abs(drive)) * trail
        val a = p.at(Point3(near,-46f), true)
        val b = p.at(Point3(near,46f), true)
        val c = p.at(Point3(far,46f), true)
        val d = p.at(Point3(far,-46f), true)
        drawPath(pathOf(listOf(a,b,c,d)), Color(0xFFCBDFE9).copy(alpha = 0.68f * trail))
        for (i in 0..17) {
            val y = -44f + i * 5.1f
            drawLine(Color(0xFF6D96B0).copy(alpha = 0.65f * trail), p.at(Point3(near,y),true), p.at(Point3(far,y),true), 0.9f * p.scale)
        }
        // A subtle moving band only during actual forward command.
        if (drive > 0.02f) {
            val x = near + (far-near) * phase
            drawLine(Color.White.copy(alpha = 0.5f * trail), p.at(Point3(x,-46f),true), p.at(Point3(x,46f),true), 1.1f * p.scale)
        }
    }
}

/**
 * Conservative bounds for the movable mesh. Use the same controls as the painter
 * so full lift/tilt and steep telemetry never crop the machine on a narrow phone.
 * Beam cones, cable and worked snow may intentionally run up to the view edge.
 */
private fun DrawScope.fitGroomerCamera(
    steer: Float, pitch: Float, roll: Float,
    lift: Float, bend: Float, bladeTilt: Float, tillerLower: Float,
): GroomerProjection {
    val unit = GroomerProjection(Offset.Zero,1f,steer*10f,pitch,roll)
    val points = mutableListOf<Point3>()
    fun bounds(x0: Float,x1: Float,y0: Float,y1: Float,z0: Float,z1: Float) {
        for(x in listOf(x0,x1)) for(y in listOf(y0,y1)) for(z in listOf(z0,z1)) points += Point3(x,y,z)
    }
    bounds(-57f,56f,-48f,48f,1f,23f)
    bounds(-48f,51f,-28f,28f,18f,28f)
    bounds(-48f,49f,-25f,25f,27f,43f)
    bounds(-44f,0f,-25f,25f,37f,70f)
    // Keep room for the articulated winch in both its stowed and deployed state.
    bounds(-24f,29f,-16f,16f,43f,78f)
    val tillerZ = 5f + 22f * (1f-tillerLower)
    bounds(64f,101f,-48f,48f,tillerZ-4f,tillerZ+9f)
    for(y in listOf(-55f,-20f,0f,20f,55f)) {
        val outer = abs(y)/55f
        val x = -84f - if(bend >= 0f) bend*16f*(1f-outer) else -bend*16f*outer
        val z = (4f+lift*25f+sin(bladeTilt*PI/180.0).toFloat()*y*0.50f).coerceAtLeast(1f)
        points += Point3(x-4f,y,z)
        points += Point3(x+12f,y,z+20f)
    }
    val screen = points.map { unit.at(it) }
    val lowX = screen.minOf { it.x }
    val highX = screen.maxOf { it.x }
    val lowY = screen.minOf { it.y }
    val highY = screen.maxOf { it.y }
    val padX = 7.dp.toPx().coerceAtMost(size.width*0.08f)
    val padTop = 30.dp.toPx().coerceAtMost(size.height*0.23f)
    val padBottom = 9.dp.toPx().coerceAtMost(size.height*0.08f)
    val scale = minOf(
        size.width / 235f,
        (size.width-2f*padX).coerceAtLeast(1f)/(highX-lowX),
        (size.height-padTop-padBottom).coerceAtLeast(1f)/(highY-lowY),
    ).coerceAtLeast(0.001f)
    fun fitAxis(preferred: Float,lower: Float,upper: Float): Float =
        if(lower <= upper) preferred.coerceIn(lower,upper) else (lower+upper)/2f
    val origin = Offset(
        fitAxis(size.width*0.51f,padX-lowX*scale,size.width-padX-highX*scale),
        fitAxis(size.height*0.65f,padTop-lowY*scale,size.height-padBottom-highY*scale),
    )
    return GroomerProjection(origin,scale,steer*10f,pitch,roll)
}

@Composable
internal fun SnowcatVehicleScene(
    snowcat: SnowcatControlState,
    bladePreset: BladePreset,
    aux: AuxState,
    steer: Float,
    drive: Float,
    pitch: Float,
    roll: Float,
    modifier: Modifier = Modifier,
) {
    val bladeLift by visualFloat(snowcat.bladeHeightPct.coerceIn(0,100) / 100f, "bladeLift")
    val bladeTilt by visualFloat(snowcat.bladeTiltDeg.coerceIn(-30,30).toFloat(), "bladeTilt")
    val bladeBend by visualFloat(when (bladePreset) {
        BladePreset.V_PLOW -> 1f
        BladePreset.U_PLOW -> -1f
        else -> 0f
    }, "bladeGeometry", 380)
    val lower by visualFloat(if (snowcat.tillerLowered) 1f else 0f, "tillerLift", 350)
    val tillerSpin = if (snowcat.tillerActive) snowcat.tillerRpmPct.coerceIn(0,100)/100f else 0f
    val tillerLevel by visualFloat(tillerSpin, "tillerSpin")
    val pressure by visualFloat(snowcat.tillerPressurePct.coerceIn(0,100)/100f, "tillerPressure")
    val winch by visualFloat(if (aux.winch) 1f else 0f, "winchDeploy", 420)
    val winchTension by visualFloat(snowcat.winchTensionPct.coerceIn(0,100)/100f, "winchTension")
    val steerView by visualFloat(steer.coerceIn(-1f,1f), "steering", 160)
    val pitchView by visualFloat(pitch.coerceIn(-25f,25f), "pitch", 200)
    val rollView by visualFloat(roll.coerceIn(-25f,25f), "roll", 200)
    val driveView by visualFloat(drive.coerceIn(-1f,1f), "drive", 160)
    val roadLight by visualFloat(if (aux.highBeam) 1f else if (aux.lowBeam || aux.lights) 0.65f else 0f, "roadLights")
    val roofLight by visualFloat(if (aux.roofBar) 1f else 0f, "roofLights")
    val frontWork by visualFloat(if (aux.workFront) 1f else 0f, "frontWorkLights")
    val fogLight by visualFloat(if (aux.fogLights) 1f else 0f, "fogLights")
    val rearLight by visualFloat(if (aux.workRear) 1f else 0f, "rearLights")
    val markerLight by visualFloat(if (aux.posLights) 1f else 0f, "markerLights")
    val trail by visualFloat(if (snowcat.tillerActive && snowcat.tillerLowered) { if (drive > 0.02f) 1f else 0.32f } else 0f, "snowTrail", 420)
    val motion by rememberSceneMotion(drive, steer, tillerSpin, aux.beacon || aux.hazard || aux.leftTurn || aux.rightTurn)
    Canvas(modifier.testTag("snowcat_vehicle_scene")) {
        if (size.width < 1f || size.height < 1f) return@Canvas
        val projection = fitGroomerCamera(steerView,pitchView,rollView,bladeLift,bladeBend,bladeTilt,lower)
        drawGround(projection, trail, driveView, motion.left)
        drawOval(Color(0x50101A22), Offset(size.width * 0.30f,size.height * 0.63f), Size(size.width * 0.44f,size.height * 0.24f))
        val painter = GroomerPainter(this, projection)
        painter.beam(LampWhite, roadLight, Point3(-47f,-20f,38f),Point3(-47f,20f,38f),Point3(-123f,44f,0f),Point3(-123f,-44f,0f))
        painter.beam(PBColors.PBBlueBright, maxOf(roofLight,frontWork), Point3(-39f,-20f,66f),Point3(-39f,20f,66f),Point3(-107f,53f,0f),Point3(-107f,-53f,0f))
        painter.beam(LampWarm, fogLight, Point3(-47f,-15f,30f),Point3(-47f,15f,30f),Point3(-105f,42f,0f),Point3(-105f,-42f,0f))
        painter.beam(LampWhite, rearLight, Point3(46f,-20f,38f),Point3(46f,20f,38f),Point3(115f,48f,0f),Point3(115f,-48f,0f))
        painter.tiller(lower,tillerLevel,pressure,motion.tiller)
        painter.track(-48f,-30f,motion.left)
        painter.track(30f,48f,motion.right)
        painter.box(-48f,51f,-28f,28f,18f,28f,Rubber,Color(0xFF4E606C),Metal)
        painter.cabin()
        painter.winch(winch,winchTension,snowcat.winchAuto,steerView)
        val bladeModeColor = when (bladePreset) {
            BladePreset.TRANSPORT -> PBColors.PBGreen
            BladePreset.FLOAT -> PBColors.PBBlueBright
            else -> LampWarm
        }
        painter.blade(bladeLift,bladeBend,bladeTilt,bladeModeColor)
        painter.light(LampWhite,2.7f,Point3(-48.5f,-19f,36f),roadLight)
        painter.light(LampWhite,2.7f,Point3(-48.5f,19f,36f),roadLight)
        painter.light(LampWhite,2.3f,Point3(-39.5f,-17f,66.5f),roofLight)
        painter.light(LampWhite,2.3f,Point3(-39.5f,17f,66.5f),roofLight)
        painter.light(LampWhite,2.0f,Point3(-41f,-24.5f,60f),frontWork)
        painter.light(LampWhite,2.0f,Point3(-41f,24.5f,60f),frontWork)
        painter.light(LampWarm,1.8f,Point3(-48.5f,-14f,30f),fogLight)
        painter.light(LampWarm,1.8f,Point3(-48.5f,14f,30f),fogLight)
        painter.light(LampWhite,1.5f,Point3(-48.5f,-24f,31f),markerLight)
        painter.light(LampWhite,1.5f,Point3(-48.5f,24f,31f),markerLight)
        painter.light(LampWhite,2.4f,Point3(45f,-20f,39f),rearLight)
        painter.light(LampWhite,2.4f,Point3(45f,20f,39f),rearLight)
        painter.light(PBColors.PBRedBright,1.8f,Point3(49f,25f,30f),markerLight)
        val pulse = if (motion.blink < 0.48f) 1f else 0f
        painter.light(LampWarm,2.8f,Point3(-12f,18f,69f),if(aux.beacon) 0.3f + 0.7f * pulse else 0f)
        painter.light(PBColors.PBAmber,2.1f,Point3(-48f,24f,33f),if(aux.hazard || aux.rightTurn) pulse else 0f)
        painter.light(PBColors.PBAmber,2.1f,Point3(-48f,-24f,33f),if(aux.hazard || aux.leftTurn) pulse else 0f)
    }
}

/** Independently rendered overhead work-light map: beams follow their physical lamp positions. */
@Composable
internal fun SnowcatLightingScene(aux: AuxState, modifier: Modifier = Modifier) {
    val low by visualFloat(if(aux.lowBeam || aux.lights) 1f else 0f, "lowBeam")
    val high by visualFloat(if(aux.highBeam) 1f else 0f, "highBeam")
    val roof by visualFloat(if(aux.roofBar) 1f else 0f, "roofBar")
    val front by visualFloat(if(aux.workFront) 1f else 0f, "workFront")
    val fog by visualFloat(if(aux.fogLights) 1f else 0f, "fogLights")
    val rear by visualFloat(if(aux.workRear) 1f else 0f, "workRear")
    val pos by visualFloat(if(aux.posLights) 1f else 0f, "positionLights")
    val motion by rememberSceneMotion(0f,0f,0f,aux.beacon || aux.hazard || aux.leftTurn || aux.rightTurn)
    Canvas(modifier.testTag("snowcat_lighting_scene")) {
        if (size.width < 1f || size.height < 1f) return@Canvas
        val s = minOf(size.width / 310f, size.height / 152f)
        val center = Offset(size.width / 2f, size.height / 2f)
        fun p(x: Float,y: Float) = center + Offset(x*s,y*s)
        fun polygon(color: Color,vararg vertices: Pair<Float,Float>) {
            drawPath(pathOf(vertices.map { p(it.first,it.second) }),color)
        }
        fun rect(color: Color,x: Float,y: Float,w: Float,h: Float,r: Float=3f, border: Boolean = true) {
            val tl = p(x,y); val z = Size(w*s,h*s); val cr = CornerRadius(r*s)
            drawRoundRect(color,tl,z,cr)
            if (border) drawRoundRect(Outline,tl,z,cr,style=Stroke((s*0.9f).coerceAtLeast(0.65f)))
        }
        fun beam(x: Float,y: Float,length: Float,width: Float, color: Color, amount: Float, rearward: Boolean = false) {
            if (amount <= 0.01f) return
            val end = if(rearward) x+length else x-length
            val path = pathOf(listOf(p(x,y-2f),p(end,y-width),p(end,y+width),p(x,y+2f)))
            drawPath(path,Brush.linearGradient(listOf(color.copy(alpha=0.36f*amount),color.copy(alpha=0f)),start=p(x,y),end=p(end,y)))
        }
        fun lamp(x: Float,y: Float,color: Color,level: Float,r: Float=3f) {
            val at = p(x,y)
            if(level > 0.01f) drawCircle(Brush.radialGradient(listOf(color.copy(alpha=0.58f*level),color.copy(alpha=0f)),center=at,radius=12f*s),12f*s,at)
            drawCircle(if(level > 0.10f) color else Color(0xFF586D7B),r*s,at)
            if(level > 0.60f) drawCircle(Color.White,1.3f*s,at)
        }
        // Ground grid reveals the directional shapes rather than a collection of floating circles.
        for(i in -5..5) {
            val x = center.x+i*28f*s
            drawLine(Color(0x206FA8C8),Offset(x,0f),Offset(x,size.height),1.dp.toPx())
            val y = center.y+i*25f*s
            drawLine(Color(0x206FA8C8),Offset(0f,y),Offset(size.width,y),1.dp.toPx())
        }
        for(y in listOf(-20f,20f)) {
            beam(-51f,y,58f,13f,LampWhite,low)
            beam(-51f,y,96f,18f,LampWhite,high)
            beam(-37f,y,87f,29f,PBColors.PBBlueBright,roof)
            beam(-52f,y + if(y>0) 7f else -7f,53f,25f,LampWhite,front)
            beam(-52f,y * 0.65f,37f,17f,LampWarm,fog)
            beam(48f,y,92f,28f,LampWhite,rear,true)
        }
        drawOval(Color(0x50101921),p(-61f,-49f),Size(131f*s,101f*s))
        // Front blade, two independent tracks, cabin glazing, deck and rear tiller.
        rect(Metal,-81f,-46f,10f,92f,3f)
        rect(Steel,-81f,-42f,3f,84f,1f)
        for(y in listOf(-16f,16f)) {
            drawLine(Metal,p(-71f,y),p(-46f,y),3.7f*s,StrokeCap.Round)
        }
        for(y in listOf(-42f,27f)) {
            rect(Rubber,-54f,y,108f,15f,7f)
            for(i in 0..15) {
                val x = -49f+6.5f*i
                drawLine(Metal,p(x,y+2f),p(x,y+13f),1.1f*s)
            }
        }
        rect(Color(0xFF536877),-48f,-27f,99f,54f,5f)
        rect(CabRed,-46f,-23f,45f,46f,7f)
        polygon(Glass,-46f to -18f,-32f to -18f,-32f to 18f,-46f to 18f)
        rect(CabRoof,-31f,-20f,28f,40f,4f)
        rect(CabSide,2f,-20f,43f,40f,5f)
        for(i in 0..5) drawLine(Outline,p(13f+4f*i,-13f),p(13f+4f*i,13f),1.2f*s)
        for(y in listOf(-15f,15f)) drawLine(Metal,p(47f,y),p(67f,y),3.7f*s,StrokeCap.Round)
        rect(CabRed,65f,-44f,14f,88f,3f)
        rect(Color(0xFFB88C31),76f,-44f,6f,88f,2f)
        // Lamps are drawn over the body after the beams, with distinct front/rear locations.
        for(y in listOf(-19f,19f)) {
            lamp(-49f,y,LampWhite,maxOf(low,high))
            lamp(-36f,y,PBColors.PBBlueBright,roof)
            lamp(-49f,y + if(y>0) 6f else -6f,LampWhite,front,2.4f)
            lamp(-51f,y*0.65f,LampWarm,fog,2f)
            lamp(47f,y,LampWhite,rear)
            lamp(-50f,y*1.26f,LampWhite,pos,1.9f)
            lamp(49f,y*1.26f,PBColors.PBRedBright,pos,2f)
        }
        val blink = if(motion.blink < 0.48f) 1f else 0f
        lamp(-8f,16f,LampWarm,if(aux.beacon) 0.25f+blink*0.75f else 0f,3.8f)
        for(y in listOf(-25f,25f)) {
            val on = aux.hazard || (if(y < 0) aux.leftTurn else aux.rightTurn)
            lamp(-43f,y,PBColors.PBAmber,if(on) blink else 0f,2.6f)
            lamp(45f,y,PBColors.PBAmber,if(on) blink else 0f,2.6f)
        }
    }
}

/** Draw recognisable machine silhouettes with fixed, dimensionless coordinates. */
private fun DrawScope.drawSnowcatProfile(origin: Offset, s: Float, frontView: Boolean, muted: Boolean = false) {
    fun p(x: Float,y: Float) = origin + Offset(x*s,y*s)
    val red = if(muted) Color(0xFF778590) else CabRed
    val roof = if(muted) Color(0xFFA8B5BD) else CabRoof
    fun rect(c: Color,x: Float,y: Float,w: Float,h: Float,r: Float=3f) {
        drawRoundRect(c,p(x,y),Size(w*s,h*s),CornerRadius(r*s))
        drawRoundRect(Outline,p(x,y),Size(w*s,h*s),CornerRadius(r*s),style=Stroke((s*0.9f).coerceAtLeast(0.6f)))
    }
    fun poly(c: Color,vararg xy: Pair<Float,Float>) {
        val path = pathOf(xy.map { p(it.first,it.second) })
        drawPath(path,c)
        drawPath(path,Outline,style=Stroke((s*0.9f).coerceAtLeast(0.6f),join=StrokeJoin.Round))
    }
    if(frontView) {
        for(x in listOf(-48f,29f)) {
            rect(Rubber,x,-17f,19f,18f,4f)
            for(i in 0..3) drawLine(Metal,p(x+2f,-13f+4f*i),p(x+17f,-13f+4f*i),s)
        }
        rect(Metal,-31f,-26f,62f,13f,3f)
        poly(red,-29f to -23f,-25f to -61f,25f to -61f,29f to -23f)
        poly(Glass,-24f to -31f,-21f to -55f,21f to -55f,24f to -31f)
        drawLine(GlassLight,p(0f,-55f),p(0f,-31f),1.3f*s)
        rect(roof,-27f,-63f,54f,5f,2f)
        rect(Steel,-53f,-14f,106f,10f,2f)
        rect(Color(0xFFB6A067),-53f,-6f,106f,3f,1f)
        for(x in listOf(-20f,20f)) drawCircle(LampWhite,2.2f*s,p(x,-25f))
    } else {
        rect(Rubber,-58f,-20f,114f,21f,9f)
        for(i in 0..5) {
            val x = -44f+i*18f
            drawCircle(Metal,6.1f*s,p(x,-9f))
            drawCircle(Outline,2.6f*s,p(x,-9f))
        }
        drawLine(Steel,p(-47f,-19f),p(48f,-19f),2.1f*s,StrokeCap.Round)
        rect(Color(0xFF617380),-48f,-30f,98f,11f,3f)
        rect(red,-1f,-43f,49f,14f,4f)
        poly(red,-48f to -30f,-39f to -63f,-7f to -63f,0f to -30f)
        poly(Glass,-43f to -35f,-36f to -58f,-11f to -58f,-7f to -35f)
        drawLine(GlassLight,p(-23f,-58f),p(-23f,-35f),1.4f*s)
        rect(roof,-40f,-65f,36f,5f,2f)
        for(i in 0..5) drawLine(Outline,p(11f+5f*i,-39f),p(11f+5f*i,-33f),s)
        drawLine(Metal,p(-46f,-23f),p(-67f,-11f),3f*s,StrokeCap.Round)
        poly(Steel,-76f to -27f,-67f to -24f,-62f to 0f,-75f to 0f)
        drawLine(Metal,p(49f,-23f),p(67f,-9f),3f*s,StrokeCap.Round)
        rect(red,64f,-10f,17f,10f,3f)
        rect(Color(0xFFBBA24B),76f,-5f,8f,5f,2f)
    }
}

@Composable
internal fun SnowcatDiagnosticGraphic(
    connected: Boolean,
    hotMotor: Boolean,
    tillerActive: Boolean,
    winchArmed: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.testTag("snowcat_diagnostic_scene")) {
        if (size.width < 1f || size.height < 1f) return@Canvas
        val s = minOf(size.width / 205f, size.height / 94f)
        val origin = Offset(size.width / 2f,size.height * 0.74f)
        drawSnowcatProfile(origin,s,frontView=false,muted=!connected)
        val busY = size.height * 0.94f
        val neutral = Color(0xFF83939E)
        val nodes = listOf(
            Triple(-70f,-16f,if(connected) PBColors.PBBlueBright else neutral),
            Triple(-17f,-45f,if(!connected) neutral else if(hotMotor) PBColors.PBRedBright else PBColors.PBGreen),
            Triple(27f,-21f,if(connected) PBColors.PBGreen else PBColors.PBAmber),
            Triple(75f,-6f,if(!connected) neutral else if(tillerActive || winchArmed) PBColors.PBBlueBright else neutral),
        )
        drawLine(Color(0xFF627586),Offset(origin.x-85f*s,busY),Offset(origin.x+85f*s,busY),2.dp.toPx(),StrokeCap.Round)
        nodes.forEach { (x,y,color) ->
            val at = origin + Offset(x*s,y*s)
            drawLine(color.copy(alpha=0.75f),at,Offset(at.x,busY),1.2.dp.toPx())
            drawCircle(Outline,5.2f*s,at)
            drawCircle(color,4.2f*s,at,style=Stroke(1.7.dp.toPx()))
            drawCircle(color,2.1f*s,at)
        }
    }
}

@Composable
internal fun SnowcatAttitudeGraphic(
    angle: Float,
    isRoll: Boolean,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val angleVisual by visualFloat(if(available) angle.coerceIn(-35f,35f) else 0f,"attitude",220)
    Canvas(modifier.testTag(if(isRoll) "snowcat_roll_scene" else "snowcat_pitch_scene")) {
        if (size.width < 1f || size.height < 1f) return@Canvas
        // Pivot at ground contact; the baseline stays horizontal as the real angle changes.
        val s = minOf(size.width / (if(isRoll) 139f else 204f),size.height / (if(isRoll) 120f else 144f))
        val pivot = Offset(size.width / 2f,size.height * 0.63f)
        drawLine(Color(0xFF6D8798),Offset(5.dp.toPx(),pivot.y),Offset(size.width-5.dp.toPx(),pivot.y),1.dp.toPx())
        val cm = if(available) PBColors.PBBlueBright else Color(0xFF778590)
        val angleRad = angleVisual * PI / 180.0
        val dx = (if(isRoll) 47f else 78f)*s
        drawLine(cm.copy(alpha=0.75f),pivot-Offset(dx*cos(angleRad).toFloat(),dx*sin(angleRad).toFloat()),pivot+Offset(dx*cos(angleRad).toFloat(),dx*sin(angleRad).toFloat()),1.5.dp.toPx(),StrokeCap.Round)
        rotate(angleVisual,pivot) { drawSnowcatProfile(pivot,s,frontView=isRoll,muted=!available) }
    }
}

/** Top-view symbols describe geometry without relying on the abbreviated mode names alone. */
@Composable
internal fun SnowcatBladeModeIcon(preset: BladePreset, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = Path().apply {
            when (preset) {
                BladePreset.V_PLOW -> {
                    moveTo(w*0.10f,h*0.72f); lineTo(w*0.50f,h*0.22f); lineTo(w*0.90f,h*0.72f)
                }
                BladePreset.U_PLOW -> {
                    moveTo(w*0.10f,h*0.22f); lineTo(w*0.28f,h*0.72f); lineTo(w*0.72f,h*0.72f); lineTo(w*0.90f,h*0.22f)
                }
                else -> {
                    moveTo(w*0.10f,h*0.56f); lineTo(w*0.90f,h*0.56f)
                }
            }
        }
        drawPath(line,color,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
        if(preset == BladePreset.FLOAT || preset == BladePreset.TRANSPORT) {
            val down = preset == BladePreset.FLOAT
            val base = if(down) h*0.12f else h*0.44f
            val tip = if(down) h*0.45f else h*0.10f
            val wing = if(down) tip-h*0.12f else tip+h*0.12f
            drawLine(color,Offset(w*0.5f,base),Offset(w*0.5f,tip),1.6.dp.toPx(),StrokeCap.Round)
            drawLine(color,Offset(w*0.5f,tip),Offset(w*0.35f,wing),1.6.dp.toPx(),StrokeCap.Round)
            drawLine(color,Offset(w*0.5f,tip),Offset(w*0.65f,wing),1.6.dp.toPx(),StrokeCap.Round)
        }
    }
}
