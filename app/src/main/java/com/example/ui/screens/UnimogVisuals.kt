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

private data class MogMotion(val wheel: Float = 0f, val tool: Float = 0f, val flash: Float = 0f)

/** Visual motion only. No simulated encoder or attachment positions are published to the receiver. */
@Composable
private fun rememberMogMotion(drive: Float, tool: Float, flashing: Boolean): State<MogMotion> {
    val d = safe(drive,-1f,1f)
    val t = safe(tool,0f,1f)
    val latestDrive by rememberUpdatedState(d)
    val latestTool by rememberUpdatedState(t)
    val motion = remember { mutableStateOf(MogMotion()) }
    val running = abs(d) > 0.015f || t > 0.01f || flashing
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last != 0L && now-last < 30_000_000L) return@withFrameNanos
                val dt = if (last == 0L) 0f else ((now-last)/1_000_000_000f).coerceIn(0f,0.06f)
                last = now
                val old = motion.value
                motion.value = MogMotion(phase(old.wheel+latestDrive*3f*dt),phase(old.tool+latestTool*5f*dt),phase(old.flash+1.25f*dt))
            }
        }
    }
    return motion
}

private data class MogPoint(val x: Float,val y: Float,val z: Float = 0f)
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
        val s=sin(radians(angle)); val c=cos(radians(angle))
        fun at(x: Float,y: Float,z: Float)=MogPoint(89f+(x-89f)*c+(z-40f)*s,y,40f-(x-89f)*s+(z-40f)*c)
        face(MogSteel,at(2f,-36f,40f),at(89f,-36f,40f),at(89f,36f,40f),at(2f,36f,40f))
        face(MogSide,at(2f,36f,40f),at(89f,36f,40f),at(89f,36f,56f),at(2f,36f,56f))
        face(MogRoof,at(2f,-36f,56f),at(89f,-36f,56f),at(89f,-32f,56f),at(2f,-32f,56f))
        face(MogOrange,at(2f,-36f,40f),at(2f,36f,40f),at(2f,36f,57f),at(2f,-36f,57f))
        face(MogOrange,at(89f,-36f,40f),at(89f,36f,40f),at(89f,36f,56f),at(89f,-36f,56f))
        for(x in 8..84 step 16) line(at(x.toFloat(),36.2f,42f),at(x.toFloat(),36.2f,54f),MogRoof,1.8f)
        if(angle>1f) line(MogPoint(34f,0f,28f),at(25f,0f,40f),MogSilver,3.5f)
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
    val spreadMounted by mogFloat(if(implements.spreaderActive) 1f else 0f,"spreaderMounted")
    val spread by mogFloat(if(implements.spreaderActive) implements.spreaderRatePct.coerceIn(0,100)/100f else 0f,"spread")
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
        if(implements.spreaderActive) implements.spreaderRatePct.coerceIn(0,100)/100f else 0f,
        if(aux.ptoActive) 0.45f else 0f)
    val motion by rememberMogMotion(drive,tool,aux.beacon||aux.hazard||aux.leftTurn||aux.rightTurn)
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).border(1.dp,BorderSteel,RoundedCornerShape(10.dp)).testTag("unitouch_vehicle_scene")) {
        if(size.width<1f||size.height<1f) return@Canvas
        drawRect(Brush.verticalGradient(listOf(Color(0xFF263F4B),Color(0xFF10232E))))
        // Bound every raised attachment, and the uphill/downhill tilt, before projecting.
        val unit=MogProjection(Offset.Zero,1f,pitchView,rollView)
        val minX=if(plow>0.02f || brush>0.02f) -150f else -96f
        val maxX=if(spreadMounted>0.02f || crane>0.02f || brush>0.02f) 132f else if(bed>1f) 113f else 98f
        val top= maxOf(98f,if(crane>0.02f) 110f+boom*30f else 98f,if(bed>1f) 56f+90f*sin(radians(bed)) else 98f)
        val bounds=buildList { for(x in listOf(minX,maxX)) for(y in listOf(-61f,61f)) for(z in listOf(0f,top)) add(unit.at(MogPoint(x,y,z))) }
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
        if(spread>0.02f) {
            val color=if(implements.brineSpray)TelemetryCyan else MogAmber
            val span=35f+spreadWidth*61f
            drawPath(polygon(listOf(p.at(MogPoint(100f,0f,12f)),p.at(MogPoint(166f,-span),true),p.at(MogPoint(166f,span),true))),color.copy(alpha=0.15f*spread))
            for(i in 0 until 30) {
                val f=phase(motion.tool+i/30f)
                val cross= ((i*17%29)/14f-1f)*span
                drawCircle(color.copy(alpha=(1f-f)*spread),(0.9f*scale).coerceAtLeast(0.7f),p.at(MogPoint(103f+f*62f,cross*f,4f*(1f-f)),true))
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
        if(spreadMounted>0.02f) {
            painter.box(33f,87f,-29f,29f,56f,76f,MogSide,MogOrange,MogRoof)
            painter.box(92f,106f,-18f,18f,14f,22f,MogSteel,MogRubber,MogSilver)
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
internal fun UnimogAttitudeGraphic(angle:Float,roll:Boolean,sixBySix:Boolean,available:Boolean,modifier:Modifier=Modifier) {
    val a by mogFloat(if(available)safe(angle,-45f,45f) else 0f,"attitude",230)
    Canvas(modifier.testTag(if(roll)"unitouch_roll_graphic" else "unitouch_pitch_graphic")) {
        if(size.width<1f||size.height<1f)return@Canvas
        val s=minOf(size.width/190f,size.height/112f)
        val c=Offset(size.width/2f,size.height*0.52f)
        fun pt(x:Float,y:Float)=c+Offset(x*s,y*s)
        fun rect(x:Float,y:Float,w:Float,h:Float,color:Color,r:Float=2f) {
            drawRoundRect(color,pt(x,y),Size(w*s,h*s),CornerRadius(r*s))
        }
        val accent=if(!available)TextMuted else if(abs(angle)>22f)CautionOrange else TelemetryCyan
        drawLine(BorderSteel,pt(-92f,29f),pt(92f,29f),1.5.dp.toPx())
        for(x in -80..80 step 20)drawLine(BorderSteel,pt(x.toFloat(),29f),pt(x.toFloat(),34f),1.dp.toPx())
        rotate(a,c) {
            if(roll) {
                rect(-37f,-36f,74f,53f,MogOrange,4f)
                rect(-31f,-30f,62f,25f,MogGlass,3f)
                rect(-29f,-2f,58f,14f,MogTread)
                rect(-43f,12f,86f,7f,MogSteel)
                for(x in listOf(-43f,29f)) rect(x,16f,14f,22f,MogRubber,4f)
                for(x in listOf(-30f,30f)) drawCircle(MogWhite,3f*s,pt(x,9f))
            } else {
                rect(-77f,4f,151f,10f,MogSteel)
                rect(-73f,-18f,37f,22f,MogOrange)
                drawPath(polygon(listOf(pt(-50f,-34f),pt(-13f,-34f),pt(-13f,5f),pt(-62f,5f),pt(-59f,-15f))),MogOrange)
                drawPath(polygon(listOf(pt(-47f,-29f),pt(-19f,-29f),pt(-19f,-8f),pt(-54f,-8f))),MogGlass)
                rect(-9f,-16f,82f,21f,MogSide)
                rect(-9f,-20f,82f,5f,MogRoof)
                val wheels=if(sixBySix)listOf(-51f,29f,60f)else listOf(-51f,54f)
                wheels.forEach{x->drawCircle(MogRubber,15f*s,pt(x,21f));drawCircle(MogSteel,8f*s,pt(x,21f));drawCircle(MogOutline,3f*s,pt(x,21f))}
            }
            drawLine(accent,pt(-42f,2f),pt(42f,2f),1f*s)
        }
    }
}
