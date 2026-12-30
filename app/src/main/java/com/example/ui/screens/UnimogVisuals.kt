package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.unit.dp
import com.example.domain.AuxState
import com.example.domain.BladePreset
import com.example.domain.UnimogImplementState
import com.example.ui.theme.AmberBright
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val MogOrange = Color(0xFFE88B32)
private val MogRoof = Color(0xFFFFB45C)
private val MogSide = Color(0xFFA95622)
private val MogRubber = Color(0xFF202B32)
private val MogTread = Color(0xFF46565F)
private val MogSteel = Color(0xFF8C9EA8)
private val MogSilver = Color(0xFFD8E5E9)
private val MogGlass = Color(0xFF244554)
private val MogOutline = Color(0xFF101A23)
private val MogWhite = Color(0xFFE0F8FF)
private val MogRed = Color(0xFFFB5752)
private val MogAmber = Color(0xFFFFCC52)

private fun safe(value: Float, low: Float, high: Float) = if (value.isFinite()) value.coerceIn(low,high) else 0f
private fun radians(value: Float) = value * PI.toFloat() / 180f
private fun phase(value: Float) = ((value % 1f) + 1f) % 1f

@Composable
private fun mogFloat(value: Float, label: String, ms: Int = 280): State<Float> =
    animateFloatAsState(if (value.isFinite()) value else 0f, tween(durationMillis = ms), label = label)

private data class MogMotion(
    val wheel: Float = 0f,
    val tool: Float = 0f,
    val flash: Float = 0f,
    val salt: Float = 0f,
)

/** Visual motion only. No simulated encoder or attachment positions are published to the receiver. */
@Composable
private fun rememberMogMotion(drive: Float, tool: Float, flashing: Boolean, saltRate: Float = 0f): State<MogMotion> {
    val d = safe(drive,-1f,1f)
    val t = safe(tool,0f,1f)
    val latestDrive by rememberUpdatedState(d)
    val latestTool by rememberUpdatedState(t)
    val salt = safe(saltRate,0f,1f)
    val latestSalt by rememberUpdatedState(salt)
    val motion = remember { mutableStateOf(MogMotion()) }
    val running = abs(d) > 0.015f || t > 0.01f || salt > 0f || flashing
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L && now-last < 30_000_000L) return@withFrameNanos
                val dt = if (last == 0L) 0f else ((now-last)/1_000_000_000f).coerceIn(0f,0.06f)
                last = now
                val old = motion.value
                motion.value = MogMotion(
                    wheel = phase(old.wheel+latestDrive*3f*dt),
                    tool = phase(old.tool+latestTool*5f*dt),
                    flash = phase(old.flash+1.25f*dt),
                    salt = phase(old.salt + (if(latestSalt>0f) (0.65f+latestSalt*1.35f)*dt else 0f)),
                )
            }
        }
    }
    return motion
}

private data class MogPoint(val x: Float,val y: Float,val z: Float = 0f)

// The hopper is bolted to the bed: use its existing hinge transform for all parts.
private fun bedPoint(angle: Float, point: MogPoint): MogPoint {
    val s = sin(radians(angle))
    val c = cos(radians(angle))
    return MogPoint(
        89f+(point.x-89f)*c+(point.z-40f)*s,
        point.y,
        40f-(point.x-89f)*s+(point.z-40f)*c,
    )
}
private val SaltOutlet = MogPoint(116f,0f,17f)

private class MogProjection(val origin: Offset,val scale: Float, pitch: Float, roll: Float) {
    private val cp = cos(radians(pitch)); private val sp = sin(radians(pitch))
    private val cr = cos(radians(roll)); private val sr = sin(radians(roll))
    fun at(p: MogPoint, ground: Boolean = false): Offset {
        val x = if (ground) p.x else p.x*cp+p.z*sp
        val z0 = if (ground) p.z else -p.x*sp+p.z*cp
        val y = if (ground) p.y else p.y*cr+z0*sr
        val z = if (ground) z0 else -p.y*sr+z0*cr
        return origin+Offset((x*0.92f-y*0.48f)*scale,(x*0.27f+y*0.48f-z*0.90f)*scale)
    }
}
private fun polygon(points: List<Offset>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x,points.first().y)
        points.drop(1).forEach { lineTo(it.x,it.y) }
        close()
    }
}
private class MogPainter(val scope: DrawScope,val p: MogProjection) {
    fun face(color: Color,vararg vertices: MogPoint, outline: Boolean = true) = with(scope) {
        val shape = polygon(vertices.map { p.at(it) })
        drawPath(shape,color)
        if (outline) drawPath(shape,MogOutline,style=Stroke((p.scale*0.8f).coerceAtLeast(0.65f)))
        Unit
    }
    fun line(a: MogPoint,b: MogPoint,color: Color,width: Float = 1.6f) = with(scope) {
        drawLine(color,p.at(a),p.at(b),(width*p.scale).coerceAtLeast(0.6f),cap=StrokeCap.Round)
    }
    fun box(x0: Float,x1: Float,y0: Float,y1: Float,z0: Float,z1: Float,front: Color,side: Color,top: Color) {
        face(front,MogPoint(x0,y0,z0),MogPoint(x0,y1,z0),MogPoint(x0,y1,z1),MogPoint(x0,y0,z1))
        face(side,MogPoint(x0,y1,z0),MogPoint(x1,y1,z0),MogPoint(x1,y1,z1),MogPoint(x0,y1,z1))
        face(top,MogPoint(x0,y0,z1),MogPoint(x1,y0,z1),MogPoint(x1,y1,z1),MogPoint(x0,y1,z1))
    }
    fun lamp(point: MogPoint,color: Color,on: Float,radius: Float = 2.4f) = with(scope) {
        val c = p.at(point)
        val r = (radius*p.scale).coerceAtLeast(1.2f)
        if (on > 0.01f) drawCircle(Brush.radialGradient(listOf(color.copy(alpha=0.55f*on),color.copy(alpha=0f)),c,r*3.2f),r*3.2f,c)
        drawCircle(if(on>0.02f) color.copy(alpha=0.48f+0.52f*on) else Color(0xFF52606A),r,c)
    }
    fun beam(x: Float,z: Float,far: Float,span: Float,color: Color,power: Float) = with(scope) {
        if (power < 0.01f) return@with
        val a=p.at(MogPoint(x,-25f,z)); val b=p.at(MogPoint(x,25f,z))
        val c=p.at(MogPoint(far,span),true); val d=p.at(MogPoint(far,-span),true)
        drawPath(polygon(listOf(a,b,c,d)),Brush.linearGradient(listOf(color.copy(alpha=0.30f*power),color.copy(alpha=0.015f)),(a+b)/2f,(c+d)/2f))
    }
    fun wheel(x: Float,y: Float,steer: Float,spin: Float,locked: Boolean) {
        val a=radians(-steer)
        fun point(angle: Float,r: Float,side: Float): MogPoint {
            val xx=cos(angle)*r
            return MogPoint(x+xx*cos(a)-side*sin(a),y+xx*sin(a)+side*cos(a),20f+sin(angle)*r)
        }
        fun disc(r: Float,side: Float)=(0 until 24).map{point(it*PI.toFloat()/12f,r,side)}
        face(MogRubber,*disc(19f,-9f).toTypedArray())
        for (i in 0 until 24) {
            val a0=i*PI.toFloat()/12f; val a1=(i+1)*PI.toFloat()/12f
            face(if(i%2==0) MogTread else MogRubber,point(a0,19f,-9f),point(a1,19f,-9f),point(a1,19f,9f),point(a0,19f,9f),outline=false)
        }
        face(MogRubber,*disc(19f,9f).toTypedArray())
        face(MogTread,*disc(13f,9.3f).toTypedArray())
        face(MogSteel,*disc(8.7f,9.6f).toTypedArray())
        face(if(locked) MogAmber else MogOutline,*disc(3.2f,9.9f).toTypedArray(),outline=false)
        for(i in 0 until 6) {
            val a0=(spin+i/6f)*2f*PI.toFloat()
            line(point(a0,3.8f,10f),point(a0,7.3f,10f),MogOutline,1.3f)
        }
    }
    fun cab() {
        // High-clearance utility cab, hood, slanted windscreen, wheel arches and mirror.
        box(-82f,-45f,-30f,30f,37f,53f,MogSide,MogOrange,MogRoof)
        box(-81f,-78f,-29f,29f,39f,50f,MogOutline,MogOutline,MogSteel)
        for(y in -22..22 step 8) line(MogPoint(-82f,y.toFloat(),40f),MogPoint(-82f,y.toFloat(),49f),MogSteel,0.9f)
        box(-87f,-77f,-35f,35f,30f,37f,MogSteel,MogRubber,MogSilver)
        face(MogOrange,MogPoint(-58f,-31f,47f),MogPoint(-58f,31f,47f),MogPoint(-45f,31f,89f),MogPoint(-45f,-31f,89f))
        face(MogSide,MogPoint(-58f,31f,47f),MogPoint(-6f,31f,47f),MogPoint(-6f,31f,91f),MogPoint(-45f,31f,89f))
        face(MogRoof,MogPoint(-46f,-33f,91f),MogPoint(-5f,-33f,91f),MogPoint(-5f,33f,91f),MogPoint(-46f,33f,91f))
        face(MogGlass,MogPoint(-55f,-27f,61f),MogPoint(-55f,27f,61f),MogPoint(-47f,27f,85f),MogPoint(-47f,-27f,85f))
        line(MogPoint(-55.5f,0f,61f),MogPoint(-47.5f,0f,85f),MogSteel,1.4f)
        face(MogGlass,MogPoint(-50f,31.5f,61f),MogPoint(-13f,31.5f,61f),MogPoint(-13f,31.5f,85f),MogPoint(-42f,31.5f,85f))
        line(MogPoint(-11f,31.6f,49f),MogPoint(-11f,31.6f,86f),MogOutline,1.1f)
        line(MogPoint(-21f,32f,55f),MogPoint(-13f,32f,55f),MogSilver,2.1f)
        line(MogPoint(-47f,32f,75f),MogPoint(-57f,40f,75f),MogSteel,1.8f)
        box(-60f,-55f,39f,43f,68f,80f,MogOutline,MogRubber,MogTread)
        box(-44f,-12f,31f,38f,28f,34f,MogRubber,MogSteel,MogTread)
        box(-11f,-6f,-35f,-30f,35f,94f,MogRubber,MogTread,MogSteel)
        box(-42f,-12f,-27f,27f,91f,94f,MogRubber,MogTread,MogSteel)
    }
    fun bed(angle: Float) {
        fun at(x: Float,y: Float,z: Float) = bedPoint(angle,MogPoint(x,y,z))
        face(MogSteel,at(2f,-36f,40f),at(89f,-36f,40f),at(89f,36f,40f),at(2f,36f,40f))
        face(MogSide,at(2f,36f,40f),at(89f,36f,40f),at(89f,36f,56f),at(2f,36f,56f))
        face(MogRoof,at(2f,-36f,56f),at(89f,-36f,56f),at(89f,-32f,56f),at(2f,-32f,56f))
        face(MogOrange,at(2f,-36f,40f),at(2f,36f,40f),at(2f,36f,57f),at(2f,-36f,57f))
        face(MogOrange,at(89f,-36f,40f),at(89f,36f,40f),at(89f,36f,56f),at(89f,-36f,56f))
        for(x in 8..84 step 16) line(at(x.toFloat(),36.2f,42f),at(x.toFloat(),36.2f,54f),MogRoof,1.8f)
        if(angle>1f) line(MogPoint(34f,0f,28f),at(25f,0f,40f),MogSilver,3.5f)
    }
    /**
     * Skid-mounted municipal salt/sand spreader: a tapered hopper sits inside the
     * flatbed, with steel support rails, a peaked tarpaulin, feed chute and a low
     * spinner disc behind the tailgate. Its geometry is independent of the motor.
     */
    fun spreader(angle: Float, spin: Float) {
        val steelDark = Color(0xFF53636B)
        val cover = Color(0xFF33434A)
        val coverLight = Color(0xFF657984)
        val rim = Color(0xFFB7C6C9)
        fun q(x: Float,y: Float,z: Float) = bedPoint(angle,MogPoint(x,y,z))
        fun panel(color: Color,vararg vertices: MogPoint) =
            face(color,*vertices.map { bedPoint(angle,it) }.toTypedArray())
        fun bar(a: MogPoint,b: MogPoint,color: Color,width: Float = 1.8f) =
            line(bedPoint(angle,a),bedPoint(angle,b),color,width)

        // Mounting saddle, stainless skid rails and cross braces.
        for(y in listOf(-25f,25f)) {
            bar(MogPoint(6f,y,55f),MogPoint(87f,y,55f),MogSilver,4.7f)
            for(x in listOf(16f,72f)) {
                bar(MogPoint(x,y,55f),MogPoint(x,y*0.62f,65f),steelDark,4f)
            }
        }
        for(x in listOf(14f,76f)) {
            bar(MogPoint(x,-25f,55f),MogPoint(x,25f,55f),MogSteel,3.8f)
        }

        // Hopper tapers toward the conveyor, not a cargo box.
        panel(MogSide,MogPoint(6f,-32f,88f),MogPoint(6f,32f,88f),MogPoint(19f,15f,58f),MogPoint(19f,-15f,58f))
        panel(MogOrange,MogPoint(6f,32f,88f),MogPoint(88f,32f,88f),MogPoint(78f,15f,58f),MogPoint(19f,15f,58f))
        panel(MogSide,MogPoint(88f,-32f,88f),MogPoint(88f,32f,88f),MogPoint(78f,15f,58f),MogPoint(78f,-15f,58f))
        // Stiffening ribs and continuous lower auger channel.
        for(x in listOf(22f,43f,64f,83f)) {
            val bottomX=19f+(x-6f)*59f/82f
            bar(MogPoint(x,32.4f,87f),MogPoint(bottomX,15.4f,59f),MogRoof,2.1f)
        }
        bar(MogPoint(19f,15.5f,59f),MogPoint(78f,15.5f,59f),steelDark,4.2f)
        bar(MogPoint(20f,16f,64f),MogPoint(77f,16f,64f),MogOutline,1.0f)

        // Reinforced rim and shallow peaked cover with tension straps.
        panel(cover,MogPoint(6f,-32f,88f),MogPoint(88f,-32f,88f),MogPoint(88f,0f,98f),MogPoint(6f,0f,98f))
        panel(coverLight,MogPoint(6f,0f,98f),MogPoint(88f,0f,98f),MogPoint(88f,32f,88f),MogPoint(6f,32f,88f))
        panel(cover,MogPoint(88f,-32f,88f),MogPoint(88f,32f,88f),MogPoint(88f,0f,98f))
        bar(MogPoint(6f,32f,88f),MogPoint(88f,32f,88f),rim,2.9f)
        bar(MogPoint(6f,-32f,88f),MogPoint(88f,-32f,88f),rim,2.9f)
        bar(MogPoint(88f,-32f,88f),MogPoint(88f,32f,88f),rim,2.9f)
        bar(MogPoint(6f,-32f,88f),MogPoint(6f,32f,88f),rim,2.9f)
        for(x in listOf(18f,46f,74f)) {
            bar(MogPoint(x,-32f,89f),MogPoint(x,0f,99f),MogOutline,1.9f)
            bar(MogPoint(x,0f,99f),MogPoint(x,32f,89f),MogOutline,1.9f)
        }

        // Rear feed housing, descending chute and adjustment bracket directly
        // above the actual emitter. Draw these behind the bumper and spinner.
        panel(MogSteel,MogPoint(79f,-13f,59f),MogPoint(100f,-13f,59f),MogPoint(100f,13f,59f),MogPoint(79f,13f,59f))
        panel(steelDark,MogPoint(79f,13f,59f),MogPoint(100f,13f,59f),MogPoint(106f,10f,43f),MogPoint(91f,10f,43f))
        panel(MogSilver,MogPoint(100f,-13f,59f),MogPoint(100f,13f,59f),MogPoint(106f,10f,43f),MogPoint(106f,-10f,43f))
        panel(MogSteel,MogPoint(96f,10f,43f),MogPoint(106f,10f,43f),MogPoint(119f,7f,25f),MogPoint(109f,7f,25f))
        panel(MogSilver,MogPoint(106f,-10f,43f),MogPoint(106f,10f,43f),MogPoint(119f,7f,25f),MogPoint(119f,-7f,25f))
        bar(MogPoint(89f,23f,55f),MogPoint(115f,12f,27f),MogOutline,3.3f)
        bar(MogPoint(89f,-23f,55f),MogPoint(115f,-12f,27f),MogOutline,3.3f)

        // Disc, hub and six fins. Only the fins rotate when salt is emitted.
        fun discPoint(a: Float,r: Float,z: Float)=q(SaltOutlet.x+cos(a)*r,sin(a)*r,z)
        val discAngle = 2f*PI.toFloat()
        face(steelDark,*(0 until 24).map{discPoint(it*discAngle/24f,17f,15f)}.toTypedArray())
        face(MogSilver,*(0 until 24).map{discPoint(it*discAngle/24f,17f,18f)}.toTypedArray())
        for(i in 0 until 6) {
            val a=(spin+i/6f)*discAngle
            line(discPoint(a,4f,19f),discPoint(a+0.22f,14.7f,19f),steelDark,2.1f)
        }
        face(MogOutline,*(0 until 12).map{discPoint(it*discAngle/12f,3.8f,20f)}.toTypedArray(),outline=false)
        // Orange protective shroud, rear reflector strips and small side step.
        bar(MogPoint(118f,-20f,24f),MogPoint(132f,-12f,24f),MogOrange,3.1f)
        bar(MogPoint(132f,-12f,24f),MogPoint(132f,12f,24f),MogOrange,3.1f)
        bar(MogPoint(132f,12f,24f),MogPoint(118f,20f,24f),MogOrange,3.1f)
        bar(MogPoint(88.5f,-27f,72f),MogPoint(88.5f,-14f,72f),MogWhite,2f)
        bar(MogPoint(88.5f,14f,72f),MogPoint(88.5f,27f,72f),MogWhite,2f)
        for(z in listOf(61f,70f,79f)) {
            bar(MogPoint(79f,33.5f,z),MogPoint(85f,33.5f,z),MogSteel,1.8f)
        }
    }

    fun plow(lift: Float,bend: Float,yaw: Float,opacity: Float,floatMode: Boolean) {
        if(opacity<0.02f) return
        val c=cos(radians(yaw)); val s=sin(radians(yaw))
        val z=2f+lift*26f
        fun edge(y: Float,upper: Boolean): MogPoint {
            val outer=abs(y)/47f
            val x=if(bend>=0f) -bend*13f*(1f-outer) else bend*13f*outer
            val lx=x+if(upper) 6f else 0f
            return MogPoint(-108f+lx*c-y*s,lx*s+y*c,z+if(upper) 23f else 0f)
        }
        for(y in listOf(-19f,19f)) line(MogPoint(-83f,y,32f),MogPoint(-106f,y,z+12f),MogSteel,3.1f)
        val ys=listOf(-47f,-25f,0f,25f,47f)
        val color=if(floatMode) TelemetryCyan else MogOrange
        for(i in 0 until ys.lastIndex) {
            face((if(i<2) color else MogRoof).copy(alpha=opacity),edge(ys[i],false),edge(ys[i+1],false),edge(ys[i+1],true),edge(ys[i],true))
            line(edge(ys[i],false),edge(ys[i+1],false),MogSilver,2.9f)
        }
    }
}

/** Original TerraCore vector truck, sized to fit the working envelope. */
@Composable
internal fun UnimogVehicleScene(
    sixBySix: Boolean,
    frontSteer: Float,
    rearSteer: Float,
    aux: AuxState,
    implements: UnimogImplementState,
    bladePreset: BladePreset,
    drive: Float = 0f,
    pitch: Float = 0f,
    roll: Float = 0f,
    measuredBedAngle: Float = 0f,
    modifier: Modifier = Modifier,
    // Equipment preview can explicitly display an installed, switched-off hopper.
    showSpreader: Boolean = implements.spreaderActive,
) {
    val front by mogFloat(safe(frontSteer,-1f,1f)*30f,"frontSteer",170)
    val rear by mogFloat(safe(rearSteer,-1f,1f)*30f,"rearSteer",170)
    val pitchView by mogFloat(safe(pitch,-30f,30f),"pitch")
    val rollView by mogFloat(safe(roll,-30f,30f),"roll")
    val bed by mogFloat(safe(measuredBedAngle,0f,50f),"bed",350)
    val plow by mogFloat(if(implements.plowMounted) 1f else 0f,"plowMounted")
    val height by mogFloat(implements.plowHeightPct.coerceIn(0,100)/100f,"plowHeight")
    val yaw by mogFloat(implements.plowAngleDeg.coerceIn(-30,30).toFloat(),"plowYaw")
    val bend by mogFloat(when(bladePreset){BladePreset.V_PLOW->1f;BladePreset.U_PLOW->-1f;else->0f},"plowShape",350)
    val brush by mogFloat(if(implements.sweeperActive || implements.sweeperLowered) 1f else 0f,"sweeper")
    val brushLift by mogFloat(if(implements.sweeperLowered) 0f else 1f,"brushLift")
    // Hardware and camera must not depend on motor state in the SALT preview.
    val spread = if(showSpreader && implements.spreaderActive) implements.spreaderRatePct.coerceIn(0,100)/100f else 0f
    val spreadWidth by mogFloat(implements.spreaderWidthPct.coerceIn(20,100)/100f,"spreadWidth")
    val crane by mogFloat(if(implements.craneActive) 1f else 0f,"crane")
    val boom by mogFloat(implements.craneBoomPct.coerceIn(0,100)/100f,"boom")
    val head by mogFloat(if(aux.highBeam)1f else if(aux.lowBeam||aux.lights)0.60f else 0f,"head")
    val workF by mogFloat(if(aux.workFront)1f else 0f,"workF")
    val roof by mogFloat(if(aux.roofBar)1f else 0f,"roof")
    val markers by mogFloat(if(aux.posLights || aux.lowBeam || aux.highBeam || aux.lights)1f else 0f,"markers")
    val workR by mogFloat(if(aux.workRear)1f else 0f,"workR")
    val fog by mogFloat(if(aux.fogLights)1f else 0f,"fog")
    val tool= maxOf(if(implements.sweeperActive) implements.sweeperSpeedPct.coerceIn(0,100)/100f else 0f,
        if(aux.ptoActive) 0.45f else 0f)
    val motion by rememberMogMotion(drive,tool,aux.beacon||aux.hazard||aux.leftTurn||aux.rightTurn,saltRate=spread)
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).border(1.dp,BorderSteel,RoundedCornerShape(10.dp)).testTag("unitouch_vehicle_scene")) {
        if(size.width<1f||size.height<1f) return@Canvas
        drawRect(Brush.verticalGradient(listOf(Color(0xFF263F4B),Color(0xFF10232E))))
        // Bound every raised attachment, and the uphill/downhill tilt, before projecting.
        val unit=MogProjection(Offset.Zero,1f,pitchView,rollView)
        val minX=if(plow>0.02f || brush>0.02f) -150f else -96f
        val maxX=if(showSpreader || crane>0.02f || brush>0.02f) 135f else if(bed>1f) 113f else 98f
        val top= maxOf(if(showSpreader)102f else 98f,if(crane>0.02f) 110f+boom*30f else 98f,if(bed>1f) 56f+90f*sin(radians(bed)) else 98f)
        val bounds=buildList {
            for(x in listOf(minX,maxX)) for(y in listOf(-61f,61f)) for(z in listOf(0f,top)) add(unit.at(MogPoint(x,y,z)))
            // Reserve the entire salt fan in BOTH states, including the widest setting,
            // so toggling Active does not shift/resize the truck or clip the particles.
            if(showSpreader) {
                for(y in listOf(-84f,84f)) add(unit.at(MogPoint(186f,y),true))
                for(x in listOf(6f,135f)) for(y in listOf(-34f,34f)) for(z in listOf(15f,99f))
                    add(unit.at(bedPoint(bed,MogPoint(x,y,z))))
                add(unit.at(bedPoint(bed,SaltOutlet)))
            }
        }
        val l=bounds.minOf{it.x}; val r=bounds.maxOf{it.x}; val t=bounds.minOf{it.y}; val b=bounds.maxOf{it.y}
        val scale=minOf(size.width*0.94f/(r-l),size.height*0.90f/(b-t))
        val p=MogProjection(Offset(size.width/2f-(l+r)*scale/2f,size.height/2f-(t+b)*scale/2f),scale,pitchView,rollView)
        for(i in -5..5) {
            val n=i*36f
            drawLine(Color(0xFF4A6877).copy(alpha=0.36f),p.at(MogPoint(n,-180f),true),p.at(MogPoint(n,180f),true),0.8f)
            drawLine(Color(0xFF4A6877).copy(alpha=0.36f),p.at(MogPoint(-220f,n),true),p.at(MogPoint(220f,n),true),0.8f)
        }
        val painter=MogPainter(this,p)
        painter.beam(-83f,44f,-175f,56f,MogWhite,head)
        painter.beam(-43f,94f,-167f,75f,TelemetryCyan,roof)
        painter.beam(-58f,72f,-148f,68f,MogWhite,workF)
        painter.beam(-85f,33f,-150f,59f,MogAmber,fog)
        painter.beam(90f,49f,177f,64f,MogWhite,workR)
        if(spread>0f) {
            val brine=implements.brineSpray
            val color=if(brine) TelemetryCyan else Color(0xFFFFF1D1)
            val span=25f+spreadWidth*58f
            val outlet=p.at(bedPoint(bed,SaltOutlet))
            val farLeft=p.at(MogPoint(180f,-span),true)
            val farRight=p.at(MogPoint(180f,span),true)
            // A subtle cone underneath clearly visible grains; rate controls
            // particle density and disc speed, width controls only the fan.
            drawPath(polygon(listOf(outlet,farLeft,farRight)),
                Brush.linearGradient(listOf(color.copy(alpha=0.25f),color.copy(alpha=0.04f)),outlet,(farLeft+farRight)/2f))
            val count= (9+spread*54f).toInt()
            for(i in 0 until count) {
                val f=phase(motion.salt+i.toFloat()/count)
                val cross=((i*17%53)/26f-1f)*span
                val reach=155f+(i*11%31)
                val ground=p.at(MogPoint(reach,cross),true)
                val path=outlet+(ground-outlet)*f+Offset(0f,-sin(f*PI.toFloat())*7f*p.scale)
                val radius=(if(brine) 0.7f else 1.35f)*p.scale
                drawCircle(color.copy(alpha=0.45f+0.5f*(1f-f)),radius.coerceAtLeast(0.9.dp.toPx()),path)
            }
        }
        val axles=if(sixBySix) listOf(-55f,33f,71f) else listOf(-55f,65f)
        fun angle(i:Int)=if(i==0)front else if(sixBySix && i==axles.lastIndex)rear else 0f
        axles.forEachIndexed{i,x->painter.wheel(x,-39f,angle(i),motion.wheel,aux.diffLock)}
        painter.box(-76f,91f,-21f,21f,20f,37f,MogRubber,MogRubber,MogTread)
        axles.forEach{x->painter.line(MogPoint(x,-40f,20f),MogPoint(x,40f,20f),if(aux.diffLock)MogAmber else MogSteel,3.4f)}
        if(aux.ptoActive) painter.line(MogPoint(-80f,0f,37f),MogPoint(94f,0f,37f),TelemetryCyan,3.2f)
        painter.bed(bed)
        painter.cab()
        if(crane>0.02f) {
            val z=68f+boom*35f
            painter.box(2f,16f,-14f,14f,40f,64f,MogSide,MogOrange,MogRoof)
            painter.line(MogPoint(9f,0f,64f),MogPoint(27f+boom*27f,0f,z),MogOrange,7f)
            painter.line(MogPoint(27f+boom*27f,0f,z),MogPoint(52f+boom*51f,0f,z-8f),MogRoof,5f)
            painter.line(MogPoint(52f+boom*51f,0f,z-8f),MogPoint(52f+boom*51f,0f,z-28f),MogSilver,1.4f)
            painter.lamp(MogPoint(52f+boom*51f,0f,z-28f),MogAmber,crane,2.3f)
        }
        if(showSpreader) {
            painter.spreader(bed,motion.salt)
        }
        axles.forEachIndexed{i,x->painter.wheel(x,39f,angle(i),motion.wheel,aux.diffLock)}
        if(brush>0.02f) {
            val x=if(plow>0.02f) 110f else -105f
            val z=12f+brushLift*24f
            painter.line(MogPoint(if(x>0)88f else -84f,0f,30f),MogPoint(x,0f,z),MogSteel,4f)
            painter.box(x-13f,x+13f,-43f,43f,z,z+8f,MogSide,MogOrange,MogRoof)
            painter.line(MogPoint(x,-42f,z-5f),MogPoint(x,42f,z-5f),MogRubber,13f)
            for(i in 0..10) {
                val y=-41f+i*8f
                val shift=sin((motion.tool+i*0.12f)*2f*PI.toFloat())*6f
                painter.line(MogPoint(x+shift,y,z-4f),MogPoint(x-shift,y,z-10f),MogTread,2.1f)
            }
        }
        painter.plow(height,bend,yaw,plow,implements.plowFloat || bladePreset==BladePreset.FLOAT)
        for(y in listOf(-25f,25f)) {
            painter.lamp(MogPoint(-83f,y,46f),MogWhite,head,3.3f)
            painter.lamp(MogPoint(-87f,y,33f),MogAmber,fog,2f)
            painter.lamp(MogPoint(-43f,y,94f),MogWhite,roof,2.5f)
            painter.lamp(MogPoint(-56f,y,72f),MogWhite,workF,2.8f)
            painter.lamp(MogPoint(-85f,y,39f),MogWhite,markers,1.5f)
            painter.lamp(MogPoint(90f,y,42f),MogWhite,workR,2.3f)
            painter.lamp(MogPoint(90f,y,37f),MogRed,markers*0.75f)
        }
        val pulse=if(motion.flash<0.49f)1f else 0f
        for(y in listOf(-34f,34f)) {
            val signal=if(y<0)aux.leftTurn else aux.rightTurn
            painter.lamp(MogPoint(-84f,y,41f),MogAmber,if(signal||aux.hazard)pulse else 0f)
            painter.lamp(MogPoint(91f,y,39f),MogAmber,if(signal||aux.hazard)pulse else 0f)
        }
        painter.lamp(MogPoint(-14f,23f,96f),MogAmber,if(aux.beacon)0.25f+0.75f*pulse else 0f,3.6f)
        if(aux.winch) {
            painter.box(-92f,-85f,-9f,9f,29f,37f,MogSteel,MogRubber,MogSilver)
            painter.lamp(MogPoint(-93f,0f,32f),MogAmber,1f)
        }
        // Raise/lower are momentary requests, not a measured bed angle.
        if(aux.bedUp||aux.bedDown) {
            val a=p.at(MogPoint(82f,39f,65f))
            val dy=if(aux.bedUp)-10f*scale else 10f*scale
            drawLine(MogAmber,a,a+Offset(0f,dy),2.dp.toPx(),cap=StrokeCap.Round)
            drawLine(MogAmber,a+Offset(0f,dy),a+Offset(-4f*scale,dy*0.5f),1.5.dp.toPx())
            drawLine(MogAmber,a+Offset(0f,dy),a+Offset(4f*scale,dy*0.5f),1.5.dp.toPx())
        }
    }
}

/** Top-down lighting and drivetrain status map, not a photograph or measured axle lock sensor. */
@Composable
internal fun UnimogLightingMap(
    sixBySix:Boolean,frontSteer:Float,rearSteer:Float,aux:AuxState,implements:UnimogImplementState,modifier:Modifier=Modifier,
) {
    val f by mogFloat(safe(frontSteer,-1f,1f)*30f,"mapFront",160)
    val r by mogFloat(safe(rearSteer,-1f,1f)*30f,"mapRear",160)
    val bladeAngle by mogFloat(implements.plowAngleDeg.coerceIn(-30,30).toFloat(),"mapBladeAngle")
    val bladeVisible by mogFloat(if(implements.plowMounted)1f else 0f,"mapBlade")
    val fan by mogFloat(if(implements.spreaderActive) implements.spreaderRatePct.coerceIn(0,100)/100f else 0f,"mapSpread")
    val width by mogFloat(implements.spreaderWidthPct.coerceIn(20,100)/100f,"mapSpreadWidth")
    val motion by rememberMogMotion(0f,if(aux.ptoActive)0.5f else 0f,aux.beacon||aux.hazard||aux.leftTurn||aux.rightTurn)
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).border(1.dp,BorderSteel,RoundedCornerShape(10.dp)).testTag("unitouch_lighting_map")) {
        if(size.width<1f||size.height<1f)return@Canvas
        drawRect(Brush.verticalGradient(listOf(Color(0xFF253E50),Color(0xFF112630))))
        val horizontal = size.width > size.height * 1.15f
        val s=if(horizontal) minOf(size.width/228f,size.height/122f) else minOf(size.width/122f,size.height/228f)
        val o=Offset(size.width/2f,size.height/2f)
        rotate(if(horizontal) -90f else 0f,o) {
        fun xy(x:Float,y:Float)=o+Offset(x*s,y*s)
        fun rect(x:Float,y:Float,w:Float,h:Float,color:Color,radius:Float=3f) {
            drawRoundRect(color,xy(x,y),Size(w*s,h*s),CornerRadius(radius*s))
            drawRoundRect(MogOutline,xy(x,y),Size(w*s,h*s),CornerRadius(radius*s),style=Stroke(0.8f*s))
        }
        fun lamp(x:Float,y:Float,color:Color,on:Boolean) {
            val c=xy(x,y)
            if(on) drawCircle(Brush.radialGradient(listOf(color.copy(alpha=0.65f),color.copy(alpha=0f)),c,10f*s),10f*s,c)
            drawCircle(if(on)color else MogTread,2.7f*s,c)
        }
        fun beam(x:Float,y:Float,end:Float,width:Float,color:Color,on:Boolean) {
            if(!on)return
            drawPath(polygon(listOf(xy(x-3f,y),xy(x+3f,y),xy(x+width,end),xy(x-width,end))),Brush.linearGradient(listOf(color.copy(alpha=0.38f),color.copy(alpha=0.018f)),xy(x,y),xy(x,end)))
        }
        val lights=aux.lights||aux.lowBeam||aux.highBeam
        for(x in listOf(-21f,21f)) {
            beam(x,-70f,if(aux.highBeam)-111f else -99f,18f,MogWhite,lights)
            beam(x,-38f,-111f,24f,TelemetryCyan,aux.roofBar)
            beam(x,-49f,-103f,22f,MogWhite,aux.workFront)
            beam(x,-68f,-93f,22f,MogAmber,aux.fogLights)
            beam(x,71f,111f,20f,MogWhite,aux.workRear)
        }
        rect(-24f,-58f,48f,130f,MogRubber)
        rect(-29f,-68f,58f,50f,MogOrange,7f)
        rect(-25f,-64f,50f,15f,MogRoof)
        rect(-26f,-46f,52f,9f,MogGlass)
        rect(-25f,-32f,50f,13f,MogRoof)
        rect(-31f,-17f,62f,85f,MogSteel)
        rect(-26f,-12f,52f,75f,Color(0xFF425560))
        for(y in -8..61 step 10) drawLine(MogTread,xy(-23f,y.toFloat()),xy(23f,y.toFloat()),1f*s)
        val axles=if(sixBySix) listOf(-49f,29f,59f) else listOf(-49f,53f)
        drawLine(if(aux.ptoActive)TelemetryCyan else MogTread,xy(0f,-58f),xy(0f,65f),3f*s,cap=StrokeCap.Round)
        if(aux.ptoActive) drawCircle(MogWhite,2f*s,xy(0f,-58f+123f*motion.tool))
        axles.forEachIndexed{i,y->
            val deg=if(i==0)f else if(sixBySix&&i==axles.lastIndex)r else 0f
            val accent=if(aux.diffLock)MogAmber else MogSteel
            drawLine(accent,xy(-40f,y),xy(40f,y),3f*s)
            drawCircle(if(aux.diffLock)LinkHealthy else MogOutline,4f*s,xy(0f,y))
            for(x in listOf(-39f,39f)) rotate(deg,xy(x,y)) {
                rect(x-9f,y-15f,18f,30f,MogRubber,4f)
                for(iy in -10..10 step 5) drawLine(MogTread,xy(x-7f,y+iy),xy(x+7f,y+iy),1.2f*s)
                drawRoundRect(if(abs(deg)>1f)TelemetryCyan else accent,xy(x-9f,y-15f),Size(18f*s,30f*s),CornerRadius(4f*s),style=Stroke(1.3f*s))
            }
        }
        val pulse=motion.flash<0.49f
        for(x in listOf(-21f,21f)) {
            lamp(x,-70f,MogWhite,lights||aux.posLights)
            lamp(x,-38f,MogWhite,aux.roofBar)
            lamp(x,-49f,MogWhite,aux.workFront)
            lamp(x*0.7f,-66f,MogAmber,aux.fogLights)
            lamp(x,71f,MogWhite,aux.workRear)
            lamp(x+if(x<0)-6f else 6f,69f,MogRed,lights||aux.posLights)
            val signal=aux.hazard||(if(x<0)aux.leftTurn else aux.rightTurn)
            lamp(x+if(x<0)-8f else 8f,-65f,MogAmber,signal&&pulse)
            lamp(x+if(x<0)-8f else 8f,64f,MogAmber,signal&&pulse)
        }
        lamp(17f,-28f,MogAmber,aux.beacon&&pulse)
        if(aux.winch)rect(-9f,-77f,18f,7f,MogAmber)
        if(bladeVisible>0.02f) rotate(bladeAngle,xy(0f,-85f)) {
            drawLine(if(implements.plowFloat)TelemetryCyan else MogAmber,
                xy(-39f,-85f),xy(39f,-85f),5f*s*bladeVisible,cap=StrokeCap.Round)
        }
        if(fan>0.02f) {
            val color = if(implements.brineSpray)TelemetryCyan else MogAmber
            val span = 15f+width*39f
            drawPath(polygon(listOf(xy(0f,75f),xy(-span,111f),xy(span,111f))),color.copy(alpha=fan*0.25f))
        }
        }
    }
}

@Composable
internal fun UnimogAttitudeGraphic(
    angle: Float,
    roll: Boolean,
    sixBySix: Boolean,
    available: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = if (available) safe(angle, -45f, 45f) else 0f
    val a by mogFloat(clamped, "attitude", 230)
    Canvas(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .testTag(if (roll) "unitouch_roll_graphic" else "unitouch_pitch_graphic"),
    ) {
        if (size.width < 1f || size.height < 1f) return@Canvas

        // Subtle alpine-slate instrument backdrop so orange bodywork pops crisply.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF162732), Color(0xFF0C171E), Color(0xFF091116)),
            ),
        )

        val s = minOf(size.width / 196f, size.height / 118f)
        // Rotate around the lower chassis/wheel midpoint so tilt reads naturally.
        val pivot = Offset(size.width / 2f, size.height * 0.62f)
        fun pt(x: Float, y: Float) = pivot + Offset(x * s, y * s)
        fun rr(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 2f, outline: Boolean = false) {
            drawRoundRect(
                color = color,
                topLeft = pt(x, y),
                size = Size(w * s, h * s),
                cornerRadius = CornerRadius(r * s, r * s),
            )
            if (outline) {
                drawRoundRect(
                    color = MogOutline,
                    topLeft = pt(x, y),
                    size = Size(w * s, h * s),
                    cornerRadius = CornerRadius(r * s, r * s),
                    style = Stroke(width = (1.1f * s).coerceAtLeast(0.8f)),
                )
            }
        }

        val accent = when {
            !available -> Color(0xFF6B808E)
            abs(clamped) > 28f -> Color(0xFFFB5752)
            abs(clamped) > 20f -> CautionOrange
            else -> TelemetryCyan
        }

        // Faint horizontal crosshair & vertical plumb line behind the vehicle.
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

        // Technical inclinometer degree arc (-35°..+35°) above the cab.
        val arcR = if (roll) 56f * s else 66f * s
        val arcCenter = Offset(pivot.x, pivot.y + 4f * s)
        val arcTopLeft = Offset(arcCenter.x - arcR, arcCenter.y - arcR)
        val arcSize = Size(arcR * 2f, arcR * 2f)
        // Base subtle arc
        drawArc(
            color = Color(0xFF3B5566).copy(alpha = 0.55f),
            startAngle = -125f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = (2.2f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round),
        )
        // Outer amber/danger zone ticks (-35..-22 and +22..+35)
        for (sign in listOf(-1f, 1f)) {
            drawArc(
                color = CautionOrange.copy(alpha = if (available) 0.65f else 0.28f),
                startAngle = if (sign < 0) -125f else -68f,
                sweepAngle = 13f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = (2.6f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round),
            )
            drawArc(
                color = MogRed.copy(alpha = if (available) 0.75f else 0.32f),
                startAngle = if (sign < 0) -125f else -62f,
                sweepAngle = 7f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = (2.8f * s).coerceAtLeast(1.6f), cap = StrokeCap.Round),
            )
        }
        // Degree tick marks every 5° (major at 0°, ±15°, ±30°)
        for (deg in -35..35 step 5) {
            val major = deg % 15 == 0
            val rad = radians(deg - 90f)
            val rInner = arcR - (if (major) 6f else 3.2f) * s
            val rOuter = arcR + (if (major) 2.5f else 1f) * s
            val p1 = Offset(arcCenter.x + cos(rad) * rInner, arcCenter.y + sin(rad) * rInner)
            val p2 = Offset(arcCenter.x + cos(rad) * rOuter, arcCenter.y + sin(rad) * rOuter)
            val tickColor = when {
                deg == 0 -> accent.copy(alpha = if (available) 0.95f else 0.5f)
                abs(deg) >= 30 -> MogRed.copy(alpha = if (available) 0.8f else 0.35f)
                abs(deg) >= 20 -> CautionOrange.copy(alpha = if (available) 0.7f else 0.3f)
                else -> Color(0xFF6B8596).copy(alpha = 0.65f)
            }
            drawLine(tickColor, p1, p2, strokeWidth = (if (major) 1.5f else 0.9f) * s.coerceAtLeast(0.6f), cap = StrokeCap.Round)
        }
        // Active angle pointer triangle on the arc.
        run {
            val ptrRad = radians(a.coerceIn(-35f, 35f) - 90f)
            val tip = Offset(arcCenter.x + cos(ptrRad) * (arcR - 1.5f * s), arcCenter.y + sin(ptrRad) * (arcR - 1.5f * s))
            val bRadL = ptrRad - 0.085f
            val bRadR = ptrRad + 0.085f
            val bR = arcR + 6.5f * s
            val ptrPath = polygon(
                listOf(
                    tip,
                    Offset(arcCenter.x + cos(bRadL) * bR, arcCenter.y + sin(bRadL) * bR),
                    Offset(arcCenter.x + cos(bRadR) * bR, arcCenter.y + sin(bRadR) * bR),
                ),
            )
            drawPath(ptrPath, color = accent)
        }

        // Ground deck / horizon baseline with subtle gradient shadow underneath.
        val groundY = pt(0f, 26f).y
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
            color = accent.copy(alpha = if (available) 0.55f else 0.3f),
            start = Offset(size.width * 0.05f, groundY),
            end = Offset(size.width * 0.95f, groundY),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        for (x in -80..80 step 16) {
            val major = x % 32 == 0
            drawLine(
                color = if (x == 0) accent.copy(alpha = 0.85f) else Color(0xFF4C6575).copy(alpha = 0.5f),
                start = Offset(pt(x.toFloat(), 0f).x, groundY),
                end = Offset(pt(x.toFloat(), 0f).x, groundY + (if (major) 6f else 3.5f) * s),
                strokeWidth = (if (x == 0) 1.6f else 0.9f) * s.coerceAtLeast(0.6f),
            )
        }

        // Rotate the Unimog silhouette cleanly around its chassis center.
        rotate(a, pivot) {
            val strokeThin = (1.0f * s).coerceAtLeast(0.75f)
            val outlineW = (1.25f * s).coerceAtLeast(0.85f)

            if (roll) {
                // ── FRONT VIEW (ROLL) ─────────────────────────────────────────
                // Ground shadow strip directly under axle span
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = pt(-48f, 21f),
                    size = Size(96f * s, 9f * s),
                )

                // Deep-tread front tires (wider, chunkier stance)
                for (tx in listOf(-43f, 24f)) {
                    rr(tx, -3f, 19f, 29f, MogRubber, 4.5f, outline = true)
                    // Subtle sidewall edge highlight
                    rr(tx + 1.5f, -1f, 16f, 25f, Color(0xFF192228), 3f)
                    // Aggressive tread lugs across tire face
                    for (ty in 0..22 step 4) {
                        drawLine(
                            color = MogTread,
                            start = pt(tx + 1.5f, ty.toFloat()),
                            end = pt(tx + 17.5f, ty.toFloat()),
                            strokeWidth = (1.7f * s).coerceAtLeast(1f),
                            cap = StrokeCap.Round,
                        )
                    }
                    // Portal hub edge peeking inward
                    drawLine(
                        color = MogSteel.copy(alpha = 0.7f),
                        start = pt(if (tx < 0) tx + 19f else tx, 9f),
                        end = pt(if (tx < 0) tx + 19f else tx, 15f),
                        strokeWidth = 2.6f * s,
                    )
                }

                // Heavy portal axle beam + central differential pumpkin + coil springs
                rr(-27f, 9f, 54f, 6.5f, Color(0xFF475761), 2.5f, outline = true)
                drawCircle(Color(0xFF394750), 7.8f * s, pt(0f, 12.2f))
                drawCircle(MogOutline, 7.8f * s, pt(0f, 12.2f), style = Stroke(strokeThin))
                drawCircle(MogSteel.copy(alpha = 0.55f), 2.6f * s, pt(0f, 12.2f))
                // Skid plate beneath bumper
                drawPath(
                    polygon(listOf(pt(-18f, 3f), pt(18f, 3f), pt(14f, 10f), pt(-14f, 10f))),
                    color = Color(0xFF627580),
                )
                drawPath(
                    polygon(listOf(pt(-18f, 3f), pt(18f, 3f), pt(14f, 10f), pt(-14f, 10f))),
                    color = MogOutline,
                    style = Stroke(strokeThin),
                )

                // Flared wheel fenders / mudguards
                for (side in listOf(-1f, 1f)) {
                    val fPath = polygon(
                        listOf(
                            pt(side * 24f, -11f),
                            pt(side * 42f, -11f),
                            pt(side * 46f, -3f),
                            pt(side * 24f, -3f),
                        ),
                    )
                    drawPath(fPath, Color(0xFF28353D))
                    drawPath(fPath, MogOutline, style = Stroke(outlineW))
                }

                // Heavy steel front bumper with tow shackles & amber fog lenses
                rr(-44f, -4f, 88f, 8.5f, Color(0xFF566872), 2.5f, outline = true)
                drawLine(MogSilver.copy(alpha = 0.45f), pt(-41f, -2.5f), pt(41f, -2.5f), strokeThin)
                // Central tow pin recess
                rr(-9f, -2.5f, 18f, 5.5f, Color(0xFF1A2329), 1.5f)
                for (tx in listOf(-17f, 17f)) {
                    drawCircle(MogSteel, 2f * s, pt(tx, 0.5f))
                }
                // Warm amber fog lamps in bumper
                for (fx in listOf(-26f, 26f)) {
                    drawCircle(MogAmber.copy(alpha = 0.9f), 2.1f * s, pt(fx, 0.5f))
                }

                // Dual wide side mirrors on brackets extending outside cab
                for (side in listOf(-1f, 1f)) {
                    drawLine(Color(0xFF42525C), pt(side * 31f, -27f), pt(side * 40f, -27f), 1.6f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFF42525C), pt(side * 31f, -19f), pt(side * 40f, -22f), 1.3f * s, cap = StrokeCap.Round)
                    rr(if (side < 0) -45f else 39f, -34f, 6f, 16f, Color(0xFF1E2930), 1.8f, outline = true)
                }

                // Sculpted Unimog cab body with gradient shading
                val cabPath = polygon(
                    listOf(
                        pt(-32f, -4f),
                        pt(32f, -4f),
                        pt(32f, -21f),
                        pt(29f, -40f),
                        pt(23f, -44f),
                        pt(-23f, -44f),
                        pt(-29f, -40f),
                        pt(-32f, -21f),
                    ),
                )
                drawPath(
                    path = cabPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(MogRoof, MogOrange, Color(0xFFC86A20)),
                        startY = pt(0f, -44f).y,
                        endY = pt(0f, -4f).y,
                    ),
                )
                drawPath(cabPath, MogOutline, style = Stroke(outlineW))

                // Roof bar / orange beacon pods
                rr(-16f, -47f, 32f, 3f, Color(0xFF28353D), 1.5f, outline = true)
                rr(12f, -50f, 6f, 4f, MogAmber, 1.5f, outline = true)
                drawCircle(MogAmber.copy(alpha = 0.25f), 6f * s, pt(15f, -48f))
                for (mx in listOf(-12f, 12f)) {
                    drawCircle(MogWhite.copy(alpha = 0.85f), 1.3f * s, pt(mx, -45.5f))
                }

                // Panoramic windshield with deep tinted glass & diagonal reflection
                val wsPath = polygon(
                    listOf(
                        pt(-25f, -22f),
                        pt(25f, -22f),
                        pt(22f, -38.5f),
                        pt(-22f, -38.5f),
                    ),
                )
                drawPath(
                    wsPath,
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF3A6A7E), Color(0xFF1A3644), Color(0xFF11242E)),
                        startY = pt(0f, -38.5f).y,
                        endY = pt(0f, -22f).y,
                    ),
                )
                drawPath(wsPath, MogOutline, style = Stroke(outlineW))
                // Subtle diagonal glass highlight reflection
                drawPath(
                    polygon(listOf(pt(-16f, -37.5f), pt(-6f, -37.5f), pt(-14f, -23f), pt(-22f, -23f))),
                    color = Color.White.copy(alpha = 0.14f),
                )
                // Twin windshield wipers
                drawLine(Color(0xFF10191F), pt(-14f, -22.5f), pt(-4f, -28f), 1.3f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFF10191F), pt(6f, -22.5f), pt(16f, -28f), 1.3f * s, cap = StrokeCap.Round)

                // Dark upper cowl intake & iconic louvered Unimog radiator grille
                rr(-22f, -19.5f, 44f, 3f, Color(0xFF222E36), 1f)
                rr(-21f, -14.5f, 42f, 10f, Color(0xFF1B242B), 2f, outline = true)
                for (gy in listOf(-12f, -9.5f, -7f)) {
                    drawLine(Color(0xFF475762), pt(-18.5f, gy), pt(18.5f, gy), 1.0f * s, cap = StrokeCap.Round)
                }
                // Clean metallic emblem ring centered on grille bar
                drawLine(MogSilver.copy(alpha = 0.75f), pt(-17f, -9.5f), pt(17f, -9.5f), 0.9f * s)
                drawCircle(Color(0xFF1B242B), 4.2f * s, pt(0f, -9.5f))
                drawCircle(MogSilver.copy(alpha = 0.9f), 4.2f * s, pt(0f, -9.5f), style = Stroke((1.2f * s).coerceAtLeast(0.8f)))

                // Headlight housings + warm LED glow + corner amber indicators
                for (side in listOf(-1f, 1f)) {
                    val hx = if (side < 0) -31f else 22f
                    rr(hx, -13.5f, 9f, 6.5f, Color(0xFF1B252C), 1.5f, outline = true)
                    val lampCenter = pt(hx + (if (side < 0) 4.2f else 4.8f), -10.2f)
                    drawCircle(MogWhite.copy(alpha = 0.25f), 5.5f * s, lampCenter)
                    drawCircle(MogWhite, 2.3f * s, lampCenter)
                    drawCircle(MogAmber.copy(alpha = 0.9f), 1.4f * s, pt(hx + (if (side < 0) 1.3f else 7.7f), -10.2f))
                }
            } else {
                // ── SIDE PROFILE VIEW (PITCH) ─────────────────────────────────
                val wheelCenters = if (sixBySix) listOf(-52f, 25f, 57f) else listOf(-50f, 52f)

                // Soft contact shadow strip beneath tires
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = pt(-76f, 22f),
                    size = Size(154f * s, 8f * s),
                )

                // Heavy steel ladder frame + undercarriage fuel tank & air tanks
                rr(-78f, -1f, 156f, 9f, Color(0xFF3E4D57), 2f, outline = true)
                drawLine(MogSilver.copy(alpha = 0.4f), pt(-75f, 0.5f), pt(75f, 0.5f), strokeThin)
                // Fuel tank / battery box slung between front & rear axles
                rr(-26f, 2f, 26f, 12f, Color(0xFF28343C), 2.5f, outline = true)
                for (bx in listOf(-21f, -5f)) {
                    drawLine(MogSteel.copy(alpha = 0.7f), pt(bx, 2.5f), pt(bx, 13.5f), 1.2f * s)
                }

                // Rear wheel fender arch / mudguard
                if (sixBySix) {
                    val arch = polygon(listOf(pt(7f, 6f), pt(12f, -3f), pt(69f, -3f), pt(74f, 6f)))
                    drawPath(arch, Color(0xFF253139))
                    drawPath(arch, MogOutline, style = Stroke(outlineW))
                } else {
                    val arch = polygon(listOf(pt(34f, 6f), pt(39f, -3f), pt(65f, -3f), pt(70f, 6f)))
                    drawPath(arch, Color(0xFF253139))
                    drawPath(arch, MogOutline, style = Stroke(outlineW))
                }

                // Cargo flatbed with structural stakes, top rail & bevel shading
                rr(-8f, -20f, 84f, 19f, Color(0xFFAA531C), 2f, outline = true)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFC96823), Color(0xFF914517)),
                        startY = pt(0f, -20f).y,
                        endY = pt(0f, -1f).y,
                    ),
                    topLeft = pt(-7f, -19f),
                    size = Size(82f * s, 17f * s),
                )
                // Metallic side rail cap & bottom bed lip
                rr(-9f, -23f, 86f, 4f, MogRoof, 1.5f, outline = true)
                rr(-9f, -3.5f, 86f, 3.5f, Color(0xFF6B7D88), 1f, outline = true)
                // Vertical ribbed bed panel pillars
                for (rx in listOf(4f, 22f, 40f, 58f, 74f)) {
                    drawLine(Color(0xFFDF8735), pt(rx, -19f), pt(rx, -4f), (1.7f * s).coerceAtLeast(1f))
                    drawLine(Color(0xFF6E320D), pt(rx + 1.5f, -19f), pt(rx + 1.5f, -4f), (0.9f * s).coerceAtLeast(0.6f))
                }
                // Rear bumper + red tail lamp + amber marker
                rr(72f, 0f, 7f, 7f, Color(0xFF566872), 1.5f, outline = true)
                rr(74f, -3f, 4f, 3.2f, MogRed, 1f)
                drawCircle(MogAmber, 1.2f * s, pt(68f, -1f))

                // Snorkel & vertical exhaust stack behind cab
                rr(-15f, -39f, 3.8f, 37f, Color(0xFF28343C), 1.5f, outline = true)
                rr(-17f, -42f, 7f, 3.5f, Color(0xFF42525C), 1f, outline = true)

                // Iconic Unimog short-nose cab silhouette with gradient shading
                val cabPath = polygon(
                    listOf(
                        pt(-75f, -1f),
                        pt(-75f, -16f),
                        pt(-68f, -19f),
                        pt(-58f, -20f),
                        pt(-49f, -37f),
                        pt(-16f, -37f),
                        pt(-16f, -1f),
                    ),
                )
                drawPath(
                    path = cabPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(MogRoof, MogOrange, Color(0xFFC8691F)),
                        startY = pt(0f, -37f).y,
                        endY = pt(0f, -1f).y,
                    ),
                )
                drawPath(cabPath, MogOutline, style = Stroke(outlineW))

                // Roof beacon pod & front visor
                rr(-45f, -41.5f, 6f, 4.5f, MogAmber, 1.5f, outline = true)
                drawCircle(MogAmber.copy(alpha = 0.25f), 6f * s, pt(-42f, -39.5f))
                drawLine(Color(0xFF253139), pt(-51f, -36f), pt(-47f, -38.5f), 1.8f * s, cap = StrokeCap.Round)

                // Slanted panoramic side + front windshield glass with sheen
                val glassPath = polygon(
                    listOf(
                        pt(-55f, -19.5f),
                        pt(-46.5f, -33.5f),
                        pt(-22f, -33.5f),
                        pt(-22f, -19.5f),
                    ),
                )
                drawPath(
                    glassPath,
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF3E7085), Color(0xFF1A3644), Color(0xFF122630)),
                        startY = pt(0f, -33.5f).y,
                        endY = pt(0f, -19.5f).y,
                    ),
                )
                drawPath(glassPath, MogOutline, style = Stroke(outlineW))
                // Diagonal window reflection highlight
                drawPath(
                    polygon(listOf(pt(-43f, -32.5f), pt(-35f, -32.5f), pt(-42f, -20.5f), pt(-49f, -20.5f))),
                    color = Color.White.copy(alpha = 0.14f),
                )
                // Side mirror housing & door handle / seam
                drawLine(MogOutline, pt(-21f, -33f), pt(-21f, -2f), strokeThin)
                rr(-29f, -15f, 5.5f, 2f, Color(0xFF1F2A30), 0.8f)
                rr(-57.5f, -31f, 3.8f, 10.5f, Color(0xFF1E2930), 1.2f, outline = true)

                // Front wheel arch cut-out flare & boarding step
                val fArch = polygon(listOf(pt(-71f, 6f), pt(-66f, -3f), pt(-36f, -3f), pt(-32f, 6f)))
                drawPath(fArch, Color(0xFF253139))
                drawPath(fArch, MogOutline, style = Stroke(outlineW))
                // Boarding step rungs behind front wheel
                rr(-32f, 0f, 7f, 11f, Color(0xFF2B3740), 1f, outline = true)
                drawLine(MogSilver.copy(alpha = 0.7f), pt(-31f, 5f), pt(-26f, 5f), strokeThin)

                // Front heavy steel bumper + tow shackle + glowing headlight
                rr(-81f, -2f, 10f, 8.5f, Color(0xFF5C6F7A), 2f, outline = true)
                rr(-77f, -13f, 4.5f, 6.5f, Color(0xFF1C272E), 1f, outline = true)
                drawCircle(MogWhite.copy(alpha = 0.28f), 5.5f * s, pt(-75.5f, -9.8f))
                drawCircle(MogWhite, 2.2f * s, pt(-75.5f, -9.8f))
                drawCircle(MogAmber, 1.3f * s, pt(-73.5f, -6f))

                // Deep-tread off-road tires with portal hubs & bolt pattern
                val tireR = 14.8f * s
                val rimR = 8.0f * s
                wheelCenters.forEach { wx ->
                    val wc = pt(wx, 11.2f)
                    // Outer knobby tire tread ring
                    for (t in 0 until 16) {
                        val tr = t * (2f * PI.toFloat() / 16f)
                        val pA = wc + Offset(cos(tr) * (tireR - 1.2f * s), sin(tr) * (tireR - 1.2f * s))
                        val pB = wc + Offset(cos(tr) * (tireR + 1.0f * s), sin(tr) * (tireR + 1.0f * s))
                        drawLine(MogTread, pA, pB, (2.6f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                    }
                    // Rubber sidewall
                    drawCircle(MogRubber, tireR, wc)
                    drawCircle(MogOutline, tireR, wc, style = Stroke(outlineW))
                    drawCircle(Color(0xFF33424B), tireR * 0.78f, wc, style = Stroke(strokeThin))
                    // Steel rim dish
                    drawCircle(MogSteel, rimR, wc)
                    drawCircle(MogOutline, rimR, wc, style = Stroke(strokeThin))
                    // Inner recessed hub + 6 lug dots
                    drawCircle(Color(0xFF3A4952), 4.2f * s, wc)
                    for (l in 0 until 6) {
                        val lr = l * (2f * PI.toFloat() / 6f)
                        drawCircle(MogSilver.copy(alpha = 0.85f), 0.9f * s, wc + Offset(cos(lr) * 5.9f * s, sin(lr) * 5.9f * s))
                    }
                    drawCircle(accent.copy(alpha = if (available) 0.9f else 0.45f), 1.7f * s, wc)
                }
            }
        }
    }
}
