package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import com.example.domain.ChassisType

/**
 * Class-specific side-profile (PITCH) and front-view (ROLL) silhouettes for all vehicle types
 * except UNIMOG (uses UnimogAttitudeGraphic) and SNOWCAT (uses PistenBully iTerminal HMI).
 */
internal fun drawVehiclePitch(d: AttDraw, chassisType: ChassisType) {
    when (chassisType) {
        ChassisType.TRUCK -> drawTruckPitch(d)
        ChassisType.TRUCK_TRAILER -> drawTruckTrailerPitch(d)
        ChassisType.DUMP_TRUCK -> drawDumpTruckPitch(d)
        ChassisType.ARTICULATED_HAULER -> drawArticulatedHaulerPitch(d)
        ChassisType.TRACTOR -> drawTractorPitch(d)
        ChassisType.FORKLIFT -> drawForkliftPitch(d)
        ChassisType.EXCAVATOR -> drawExcavatorPitch(d)
        ChassisType.LOADER -> drawLoaderPitch(d)
        ChassisType.BUGGY -> drawBuggyPitch(d)
        ChassisType.ROVER -> drawRoverPitch(d)
        ChassisType.TRACKED -> drawTrackedPitch(d)
        ChassisType.CRAWLER, ChassisType.UNIMOG, ChassisType.SNOWCAT -> drawCrawlerPitch(d)
    }
}

internal fun drawVehicleRoll(d: AttDraw, chassisType: ChassisType) {
    when (chassisType) {
        ChassisType.TRUCK -> drawTruckRoll(d, withTrailer = false)
        ChassisType.TRUCK_TRAILER -> drawTruckRoll(d, withTrailer = true)
        ChassisType.DUMP_TRUCK -> drawDumpTruckRoll(d)
        ChassisType.ARTICULATED_HAULER -> drawHaulerRoll(d)
        ChassisType.TRACTOR -> drawTractorRoll(d)
        ChassisType.FORKLIFT -> drawForkliftRoll(d)
        ChassisType.EXCAVATOR -> drawExcavatorRoll(d)
        ChassisType.LOADER -> drawLoaderRoll(d)
        ChassisType.BUGGY -> drawBuggyRoll(d)
        ChassisType.ROVER -> drawRoverRoll(d)
        ChassisType.TRACKED -> drawTrackedRoll(d)
        ChassisType.CRAWLER, ChassisType.UNIMOG, ChassisType.SNOWCAT -> drawCrawlerRoll(d)
    }
}

// ── TRUCK / TRUCK_TRAILER (Cobalt-blue heavy cabover) ────────────────────────
private fun drawTruckPitch(d: AttDraw) {
    val bodyHi = Color(0xFF5A98E6)
    val bodyMid = Color(0xFF2B67B2)
    val bodyLo = Color(0xFF1E4980)
    d.shadow(-76f, 152f)
    // Heavy frame rail + fuel tank
    d.rr(-74f, 0f, 148f, 9f, AttColors.Frame, 2f, stroke = true)
    d.rr(-24f, 2f, 34f, 12f, AttColors.DarkSteel, 2.5f, stroke = true)
    // Fifth-wheel saddle on rear frame
    d.poly(listOf(34f to -1f, 52f to -1f, 48f to -5f, 38f to -5f), Color(0xFF27333C))
    // Exhaust stack behind cab
    d.rr(-21f, -38f, 3.6f, 38f, AttColors.Silver, 1f, stroke = true)
    // Tall aero cabover + roof spoiler
    d.polyGrad(
        listOf(-73f to -1f, -73f to -34f, -66f to -38f, -24f to -38f, -24f to -1f),
        listOf(bodyHi, bodyMid, bodyLo),
    )
    d.poly(listOf(-58f to -38f, -30f to -46f, -24f to -46f, -24f to -38f), bodyHi)
    d.glassPoly(listOf(-70f to -33f, -50f to -33f, -50f to -18f, -70f to -18f))
    d.rr(-70f, -15f, 2f, 5f, AttColors.DarkSteel, 0.8f)
    d.rr(-56f, -14f, 5f, 2f, AttColors.Outline, 0.6f)
    d.line(-73f, -9f, -25f, -9f, AttColors.Silver.copy(alpha = 0.5f), 1.3f)
    d.rr(-77f, 0f, 8f, 8f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.lamp(-73.5f, -4.5f, AttColors.White, 2f)
    d.lamp(72f, 2f, AttColors.Red, 1.6f)
    d.beacon(-44f, -38f)
    d.wheel(-51f, 12.2f, 13.8f, AttColors.Silver, knobby = false)
    d.wheel(26f, 12.2f, 13.8f, AttColors.Silver, knobby = false)
    d.wheel(56f, 12.2f, 13.8f, AttColors.Silver, knobby = false)
}

private fun drawTruckTrailerPitch(d: AttDraw) {
    val bodyHi = Color(0xFF5A98E6)
    val bodyMid = Color(0xFF2B67B2)
    val bodyLo = Color(0xFF1E4980)
    d.shadow(-84f, 168f)
    // Tractor frame + rear semi-trailer chassis
    d.rr(-80f, 1f, 66f, 8f, AttColors.Frame, 1.5f, stroke = true)
    d.rr(-22f, 3f, 104f, 6.5f, AttColors.Frame, 1.5f, stroke = true)
    // Landing gear legs
    d.rr(-11f, 9f, 3.5f, 9f, AttColors.DarkSteel, 0.8f, stroke = true)
    // Full box semi-trailer
    d.rrGrad(-24f, -36f, 107f, 39f, Color(0xFFDCE6EC), Color(0xFF9EB0BC), 2f)
    d.line(-22f, -15f, 81f, -15f, bodyMid, 2.2f)
    for (x in listOf(-4f, 16f, 36f, 56f)) {
        d.line(x, -34f, x, 1f, Color(0xFF7B8E9B).copy(alpha = 0.4f), 0.9f)
    }
    for (x in listOf(-10f, 20f, 50f)) d.lamp(x, 4f, AttColors.Amber, 1.1f)
    d.lamp(81.5f, 0f, AttColors.Red, 1.4f)
    // Cabover tractor
    d.polyGrad(
        listOf(-81f to 0f, -81f to -28f, -75f to -33f, -34f to -33f, -34f to 0f),
        listOf(bodyHi, bodyMid, bodyLo),
    )
    d.poly(listOf(-64f to -33f, -36f to -39f, -34f to -39f, -34f to -33f), bodyHi)
    d.glassPoly(listOf(-78f to -28f, -58f to -28f, -58f to -14f, -78f to -14f))
    d.rr(-84f, 1f, 6f, 7f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.lamp(-81f, -4f, AttColors.White, 1.8f)
    // Wheels: steer, drive, tandem trailer
    d.wheel(-64f, 13.5f, 12.2f, AttColors.Silver, knobby = false)
    d.wheel(-36f, 13.5f, 12.2f, AttColors.Silver, knobby = false)
    d.wheel(46f, 13.5f, 12.2f, AttColors.Silver, knobby = false)
    d.wheel(71f, 13.5f, 12.2f, AttColors.Silver, knobby = false)
}

private fun drawTruckRoll(d: AttDraw, withTrailer: Boolean) {
    val bodyHi = Color(0xFF5A98E6)
    val bodyMid = Color(0xFF2B67B2)
    val bodyLo = Color(0xFF1E4980)
    d.shadow(-44f, 88f)
    if (withTrailer) {
        d.rrGrad(-36f, -49f, 72f, 22f, Color(0xFFDCE6EC), Color(0xFF9EB0BC), 3f)
        d.line(-34f, -44f, 34f, -44f, bodyMid, 2f)
    }
    d.frontTire(-41f, -1f, 17f, 27f)
    d.frontTire(24f, -1f, 17f, 27f)
    d.rr(-26f, 10f, 52f, 6f, AttColors.DarkSteel, 2f, stroke = true)
    d.frontMirrors(32f, -34f, 17f)
    d.rrGrad(-32f, -42f, 64f, 40f, bodyHi, bodyLo, 4f)
    d.glassPoly(listOf(-27f to -37f, 27f to -37f, 27f to -20f, -27f to -20f))
    d.line(-14f, -20.5f, -4f, -25f, AttColors.Outline, 1.2f)
    d.line(6f, -20.5f, 16f, -25f, AttColors.Outline, 1.2f)
    // Chrome horizontal grille bars
    d.rr(-21f, -16f, 42f, 11f, Color(0xFF19232B), 2f, stroke = true)
    for (gy in listOf(-13.5f, -10.5f, -7.5f)) d.line(-18f, gy, 18f, gy, AttColors.Silver, 1.2f)
    d.rr(-40f, -4f, 80f, 8f, AttColors.DarkSteel, 2f, stroke = true)
    for (side in listOf(-1f, 1f)) {
        d.lamp(side * 27f, -10f, AttColors.White, 2.3f)
        d.lamp(side * 24f, 0f, AttColors.Amber, 1.6f)
    }
    for (mx in listOf(-18f, 0f, 18f)) d.lamp(mx, -40f, AttColors.Amber, 1.1f)
}

// ── DUMP TRUCK (Safety-yellow heavy tipper) ──────────────────────────────────
private fun drawDumpTruckPitch(d: AttDraw) {
    val hi = Color(0xFFFFD15C)
    val mid = Color(0xFFE6A324)
    val lo = Color(0xFFB37412)
    d.shadow(-76f, 154f)
    d.rr(-74f, 0f, 150f, 9f, AttColors.Frame, 2f, stroke = true)
    // Sloped ribbed steel dump body with cab protector visor
    d.polyGrad(
        listOf(-31f to -25f, -31f to -28f, -15f to -28f, -13f to -24f, 76f to -24f, 70f to -1f, -13f to -1f),
        listOf(hi, mid, lo),
    )
    for (x in listOf(4f, 22f, 40f, 58f)) {
        d.line(x, -23f, x - 1.5f, -2f, Color(0xFF7D4E09), 2f)
        d.line(x + 1.5f, -23f, x, -2f, hi, 1f)
    }
    // Hydraulic lift cylinder hint
    d.line(-16f, -1f, -13f, -20f, AttColors.Silver, 2.6f)
    // Forward cab
    d.polyGrad(
        listOf(-73f to -1f, -73f to -18f, -58f to -21f, -49f to -35f, -19f to -35f, -19f to -1f),
        listOf(hi, mid, lo),
    )
    d.glassPoly(listOf(-54f to -19f, -46f to -31f, -24f to -31f, -24f to -19f))
    d.beacon(-34f, -35f)
    d.rr(-78f, 0f, 9f, 8f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.lamp(-73.5f, -10f, AttColors.White, 2f)
    d.lamp(72f, -3f, AttColors.Red, 1.5f)
    d.wheel(-51f, 11.8f, 14.2f, AttColors.DarkSteel)
    d.wheel(24f, 11.8f, 14.2f, AttColors.DarkSteel)
    d.wheel(56f, 11.8f, 14.2f, AttColors.DarkSteel)
}

private fun drawDumpTruckRoll(d: AttDraw) {
    val hi = Color(0xFFFFD15C)
    val lo = Color(0xFFB37412)
    d.shadow(-46f, 92f)
    // Tall dump bed visor behind cab
    d.polyGrad(listOf(-36f to -45f, 36f to -45f, 39f to -16f, -39f to -16f), listOf(Color(0xFFD2931B), Color(0xFF8C580B)))
    d.frontTire(-43f, -2f, 19f, 28f)
    d.frontTire(24f, -2f, 19f, 28f)
    d.rr(-26f, 10f, 52f, 6.5f, AttColors.DarkSteel, 2f, stroke = true)
    d.frontMirrors(31f, -32f, 15f)
    d.rrGrad(-31f, -38f, 62f, 36f, hi, lo, 4f)
    d.glassPoly(listOf(-25f to -33f, 25f to -33f, 25f to -18f, -25f to -18f))
    d.rr(-20f, -14f, 40f, 10f, Color(0xFF1A242B), 2f, stroke = true)
    for (gy in listOf(-11.5f, -9f, -6.5f)) d.line(-17f, gy, 17f, gy, AttColors.Steel, 1.2f)
    d.rr(-41f, -3f, 82f, 8f, AttColors.DarkSteel, 2f, stroke = true)
    d.beacon(14f, -38f)
    for (side in listOf(-1f, 1f)) {
        d.lamp(side * 25.5f, -9f, AttColors.White, 2.2f)
        d.lamp(side * 25f, 1f, AttColors.Amber, 1.6f)
    }
}

// ── ARTICULATED HAULER (Ochre quarry dump hauler, giant tires) ───────────────
private fun drawArticulatedHaulerPitch(d: AttDraw) {
    val hi = Color(0xFFF3C447)
    val mid = Color(0xFFC99018)
    val lo = Color(0xFF8D600C)
    d.shadow(-78f, 158f)
    // Rear massive V-body dump bin
    d.polyGrad(
        listOf(-4f to -28f, 75f to -28f, 63f to 4f, -6f to 4f),
        listOf(hi, mid, lo),
    )
    for (x in listOf(14f, 33f, 52f)) d.line(x, -26f, x - 3f, 2f, Color(0xFF6B4707), 2f)
    // Central articulation hitch
    d.rr(-17f, -4f, 14f, 10f, Color(0xFF28343C), 1.5f, stroke = true)
    // Sloped engine hood + compact cab
    d.polyGrad(
        listOf(-78f to 4f, -75f to -14f, -44f to -17f, -39f to -34f, -15f to -34f, -15f to 4f),
        listOf(hi, mid, lo),
    )
    d.glassPoly(listOf(-40f to -17f, -36f to -30f, -19f to -30f, -19f to -17f))
    d.beacon(-27f, -34f)
    d.lamp(-75f, -6f, AttColors.White, 2f)
    d.wheel(-52f, 10f, 16f, Color(0xFFC99018))
    d.wheel(20f, 10f, 16f, Color(0xFFC99018))
    d.wheel(56f, 10f, 16f, Color(0xFFC99018))
}

private fun drawHaulerRoll(d: AttDraw) {
    val hi = Color(0xFFF3C447)
    val lo = Color(0xFF8D600C)
    d.shadow(-48f, 96f)
    d.polyGrad(listOf(-41f to -32f, 41f to -32f, 36f to 4f, -36f to 4f), listOf(Color(0xFFD59B1B), lo))
    d.frontTire(-47f, -8f, 23f, 34f)
    d.frontTire(24f, -8f, 23f, 34f)
    d.rr(-24f, 8f, 48f, 7f, AttColors.DarkSteel, 2f, stroke = true)
    d.rrGrad(-20f, -18f, 40f, 24f, hi, lo, 3f)
    d.rrGrad(-19f, -44f, 38f, 27f, hi, Color(0xFFC99018), 3f)
    d.glassPoly(listOf(-15f to -40f, 15f to -40f, 15f to -24f, -15f to -24f))
    d.rr(-13f, -13f, 26f, 12f, Color(0xFF1A242B), 2f, stroke = true)
    for (gy in listOf(-10f, -7f, -4f)) d.line(-11f, gy, 11f, gy, AttColors.Steel, 1.1f)
    d.beacon(12f, -44f)
    for (side in listOf(-1f, 1f)) d.lamp(side * 22f, -9f, AttColors.White, 2f)
}

// ── TRACTOR (Emerald-green ag tractor, oversized rear wheels) ────────────────
private fun drawTractorPitch(d: AttDraw) {
    val hi = Color(0xFF56BA5C)
    val mid = Color(0xFF2D8C37)
    val lo = Color(0xFF1D6224)
    d.shadow(-66f, 132f)
    // Front cast counterweight block
    d.rr(-67f, -2f, 11f, 13f, AttColors.DarkSteel, 1.5f, stroke = true)
    // Exhaust pipe
    d.rr(-30f, -39f, 3.4f, 24f, Color(0xFF222D35), 1f, stroke = true)
    // Sloped green engine hood
    d.polyGrad(
        listOf(-56f to -2f, -56f to -15f, -51f to -19f, -4f to -19f, -4f to -2f),
        listOf(hi, mid, lo),
    )
    d.line(-52f, -11f, -8f, -11f, AttColors.Amber, 2f)
    // Tall panoramic cab
    d.rrGrad(-6f, -42f, 44f, 28f, Color(0xFF33444E), Color(0xFF1B272E), 3f)
    d.glassPoly(listOf(-2f to -38f, 34f to -38f, 34f to -21f, -2f to -21f))
    d.rr(-9f, -45f, 50f, 4f, hi, 1.5f, stroke = true)
    // Large rounded rear mudguard fender
    d.polyGrad(listOf(8f to -5f, 16f to -18f, 49f to -18f, 57f to -5f), listOf(hi, lo))
    d.beacon(32f, -45f)
    d.lamp(-54f, -14f, AttColors.White, 2f)
    // Iconic small front / huge rear wheels
    d.wheel(-41f, 13f, 12.8f, AttColors.Amber)
    d.wheel(34f, 5.5f, 20.5f, AttColors.Amber)
}

private fun drawTractorRoll(d: AttDraw) {
    val hi = Color(0xFF56BA5C)
    val lo = Color(0xFF1D6224)
    d.shadow(-49f, 98f)
    // Huge rear tires peeking out wide behind smaller front wheels
    d.frontTire(-49f, -12f, 20f, 38f)
    d.frontTire(29f, -12f, 20f, 38f)
    d.frontTire(-32f, 2f, 12f, 24f)
    d.frontTire(20f, 2f, 12f, 24f)
    d.rr(-22f, 11f, 44f, 5f, AttColors.DarkSteel, 1.5f, stroke = true)
    // Tall narrow cab + wide roof
    d.rrGrad(-20f, -43f, 40f, 26f, Color(0xFF2E3E47), Color(0xFF182229), 3f)
    d.glassPoly(listOf(-16f to -39f, 16f to -39f, 16f to -23f, -16f to -23f))
    d.rr(-24f, -46f, 48f, 4.5f, hi, 1.5f, stroke = true)
    // Narrow sculpted green hood + grille
    d.rrGrad(-13f, -21f, 26f, 24f, hi, lo, 3f)
    d.rr(-9f, -14f, 18f, 13f, Color(0xFF182229), 1.5f, stroke = true)
    for (gy in listOf(-11f, -8f, -5f)) d.line(-7f, gy, 7f, gy, AttColors.Amber, 0.9f)
    d.rr(-11f, 4f, 22f, 8f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.beacon(14f, -46f)
    for (side in listOf(-1f, 1f)) d.lamp(side * 10f, -16f, AttColors.White, 1.8f)
}

// ── FORKLIFT (Orange-yellow compact chassis, counterweight, mast & forks) ────
private fun drawForkliftPitch(d: AttDraw) {
    val hi = Color(0xFFFFA94D)
    val mid = Color(0xFFE87320)
    val lo = Color(0xFFA94A10)
    d.shadow(-54f, 116f)
    // Solid steel vertical mast & forks on the LEFT (front)
    d.rr(-32f, -48f, 5.5f, 67f, Color(0xFF2B3740), 1.2f, stroke = true)
    d.rr(-27f, -40f, 3f, 54f, AttColors.Silver, 0.8f, stroke = true)
    d.rr(-36f, -3f, 4.5f, 24f, AttColors.DarkSteel, 1f, stroke = true)
    d.rr(-67f, 17f, 34f, 4f, AttColors.Silver, 1f, stroke = true)
    // Overhead roll-bar guard
    d.line(-22f, -1f, -15f, -36f, Color(0xFF243038), 2.8f)
    d.line(-15f, -36f, 24f, -36f, Color(0xFF243038), 2.8f)
    d.line(24f, -36f, 29f, -10f, Color(0xFF243038), 2.8f)
    // Operator seat
    d.rr(4f, -18f, 12f, 5f, Color(0xFF1A2228), 1.5f)
    d.rr(11f, -29f, 5f, 13f, Color(0xFF1A2228), 1.5f)
    // Heavy rounded rear counterweight body
    d.polyGrad(
        listOf(-25f to 14f, -25f to -5f, 28f to -5f, 39f to -13f, 48f to -11f, 52f to 4f, 45f to 14f),
        listOf(hi, mid, lo),
    )
    d.beacon(18f, -36f)
    d.lamp(46f, -5f, AttColors.Red, 1.5f)
    d.wheel(-15f, 14f, 12f, AttColors.Silver, knobby = false)
    d.wheel(33f, 16.5f, 9.5f, AttColors.Silver, knobby = false)
}

private fun drawForkliftRoll(d: AttDraw) {
    val hi = Color(0xFFFFA94D)
    val lo = Color(0xFFA94A10)
    d.shadow(-34f, 68f)
    d.frontTire(-31f, 3f, 13f, 23f)
    d.frontTire(18f, 3f, 13f, 23f)
    d.rr(-20f, 11f, 40f, 5f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.rrGrad(-20f, -12f, 40f, 24f, hi, lo, 3f)
    // Overhead guard cage
    d.rr(-19f, -40f, 38f, 4f, Color(0xFF243038), 1.2f, stroke = true)
    d.line(-17f, -38f, -17f, -11f, Color(0xFF243038), 2.5f)
    d.line(17f, -38f, 17f, -11f, Color(0xFF243038), 2.5f)
    // Twin vertical mast rails + fork tips
    d.rr(-13f, -48f, 4f, 66f, Color(0xFF33434D), 1f, stroke = true)
    d.rr(9f, -48f, 4f, 66f, Color(0xFF33434D), 1f, stroke = true)
    d.rr(-11f, -38f, 22f, 3.5f, AttColors.Silver, 0.8f)
    d.rr(-11f, -12f, 22f, 3.5f, AttColors.Silver, 0.8f)
    d.rr(-11f, 14f, 5f, 6f, AttColors.Silver, 0.8f, stroke = true)
    d.rr(6f, 14f, 5f, 6f, AttColors.Silver, 0.8f, stroke = true)
    d.beacon(12f, -40f)
    for (side in listOf(-1f, 1f)) d.lamp(side * 16f, -32f, AttColors.White, 1.8f)
}

// ── EXCAVATOR (Industrial amber tracked excavator + boom/stick/bucket) ───────
private fun drawExcavatorPitch(d: AttDraw) {
    val hi = Color(0xFFFFCF54)
    val mid = Color(0xFFE3A11E)
    val lo = Color(0xFF9C690E)
    d.shadow(-60f, 128f)
    // Undercarriage tracks
    d.trackBelt(-22f, 42f, 16.5f, 9f, rollerCount = 5)
    // Slew ring + upper rotating house
    d.rr(-6f, 2f, 32f, 6f, AttColors.DarkSteel, 1f, stroke = true)
    d.rrGrad(-12f, -15f, 62f, 18f, hi, lo, 3f)
    d.rr(34f, -15f, 17f, 18f, Color(0xFF2B3740), 3.5f, stroke = true)
    // Cab on front-left of house
    d.rrGrad(-16f, -35f, 25f, 23f, Color(0xFF2E3C46), Color(0xFF1A252C), 2.5f)
    d.glassPoly(listOf(-13f to -32f, 6f to -32f, 6f to -17f, -13f to -17f))
    // Hydraulic boom, stick & digging bucket reaching left
    d.line(-11f, -8f, -44f, -38f, mid, 7.5f)
    d.line(-11f, -8f, -44f, -38f, hi, 2.2f)
    d.line(-44f, -38f, -64f, -10f, mid, 5.5f)
    d.line(-17f, -18f, -32f, -33f, AttColors.Silver, 2.2f) // hydraulic cylinder
    d.line(-41f, -42f, -55f, -25f, AttColors.Silver, 1.8f)
    // Bucket scoop
    d.poly(
        listOf(-62f to -10f, -72f to -4f, -70f to 6f, -58f to 4f, -57f to -5f),
        Color(0xFF3E4D57),
    )
    d.beacon(-2f, -35f)
    d.lamp(-14f, -33f, AttColors.White, 1.8f)
}

private fun drawExcavatorRoll(d: AttDraw) {
    val hi = Color(0xFFFFCF54)
    val lo = Color(0xFF9C690E)
    d.shadow(-42f, 84f)
    d.frontTire(-41f, 6f, 15f, 20f)
    d.frontTire(26f, 6f, 15f, 20f)
    d.rr(-26f, 12f, 52f, 6f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.rrGrad(-31f, -14f, 62f, 22f, hi, lo, 3f)
    // Offset cab left, raised boom right-center
    d.rrGrad(-29f, -38f, 24f, 26f, Color(0xFF2D3C46), Color(0xFF1A252C), 2.5f)
    d.glassPoly(listOf(-25f to -34f, -9f to -34f, -9f to -18f, -25f to -18f))
    d.rrGrad(4f, -48f, 12f, 38f, hi, lo, 2.5f)
    d.rr(7.5f, -42f, 5f, 16f, AttColors.Silver, 1f)
    d.beacon(-17f, -38f)
    for (x in listOf(-25f, 10f)) d.lamp(x, -36f, AttColors.White, 1.7f)
}

// ── LOADER (Heavy amber wheel loader with front bucket) ──────────────────────
private fun drawLoaderPitch(d: AttDraw) {
    val hi = Color(0xFFFFCA4F)
    val mid = Color(0xFFE0971E)
    val lo = Color(0xFF9E640F)
    d.shadow(-76f, 152f)
    // Articulated frame
    d.rr(-42f, 1f, 86f, 8f, AttColors.Frame, 2f, stroke = true)
    // Rear engine hood
    d.polyGrad(listOf(8f to -19f, 56f to -19f, 61f to -2f, 8f to -2f), listOf(hi, mid, lo))
    for (x in listOf(30f, 40f, 50f)) d.line(x, -15f, x, -6f, AttColors.Outline, 1.2f)
    // Elevated glass cab
    d.rrGrad(-18f, -39f, 30f, 28f, Color(0xFF2E3D47), Color(0xFF1B252C), 2.5f)
    d.glassPoly(listOf(-14f to -35f, 8f to -35f, 8f to -17f, -14f to -17f))
    d.beacon(-3f, -39f)
    // Loader lift arms & front steel bucket
    d.line(-16f, -16f, -56f, 6f, mid, 6f)
    d.line(-16f, -16f, -56f, 6f, hi, 1.8f)
    d.line(-24f, -7f, -45f, -4f, AttColors.Silver, 2f)
    d.poly(
        listOf(-55f to 2f, -76f to 2f, -79f to 16f, -56f to 16f, -50f to 11f),
        Color(0xFF3E4D57),
    )
    d.line(-77f, 16f, -56f, 16f, AttColors.Silver, 1.6f)
    d.wheel(-36f, 11f, 15f, Color(0xFFE0971E))
    d.wheel(38f, 11f, 15f, Color(0xFFE0971E))
}

private fun drawLoaderRoll(d: AttDraw) {
    val hi = Color(0xFFFFCA4F)
    val lo = Color(0xFF9E640F)
    d.shadow(-44f, 88f)
    d.frontTire(-43f, -5f, 20f, 31f)
    d.frontTire(23f, -5f, 20f, 31f)
    d.rr(-24f, 8f, 48f, 7f, AttColors.DarkSteel, 2f, stroke = true)
    d.rrGrad(-19f, -42f, 38f, 28f, Color(0xFF2E3D47), Color(0xFF1A242B), 3f)
    d.glassPoly(listOf(-15f to -38f, 15f to -38f, 15f to -20f, -15f to -20f))
    // Wide steel bucket sitting low across the front
    d.rrGrad(-39f, 1f, 78f, 19f, Color(0xFF5D6F7A), Color(0xFF34434B), 2.5f)
    d.line(-38f, 18.5f, 38f, 18.5f, AttColors.Silver, 2f)
    // Twin lift arms flanking cab
    d.rr(-25f, -16f, 6f, 20f, hi, 1.5f, stroke = true)
    d.rr(19f, -16f, 6f, 20f, hi, 1.5f, stroke = true)
    d.beacon(12f, -42f)
    for (side in listOf(-1f, 1f)) d.lamp(side * 16f, -34f, AttColors.White, 1.8f)
}

// ── CRAWLER (Tactical olive-green lifted 4x4 SUV rock crawler) ───────────────
private fun drawCrawlerPitch(d: AttDraw) {
    val hi = Color(0xFF7CA368)
    val mid = Color(0xFF4F7340)
    val lo = Color(0xFF344D2A)
    d.shadow(-68f, 136f)
    // Lifted ladder frame & portal axle clearance
    d.rr(-66f, 1f, 132f, 6f, AttColors.Frame, 1.5f, stroke = true)
    // Rear-mounted spare tire
    d.rr(61f, -20f, 10f, 24f, AttColors.Rubber, 3f, stroke = true)
    // Iconic boxy 4x4 off-road body
    d.polyGrad(
        listOf(-64f to 2f, -64f to -13f, -58f to -15f, -36f to -16f, -27f to -32f, 58f to -32f, 61f to -14f, 61f to 2f),
        listOf(hi, mid, lo),
    )
    // Side windows
    d.glassPoly(listOf(-32f to -16f, -24f to -29f, 1f to -29f, 1f to -16f))
    d.glassPoly(listOf(6f to -29f, 30f to -29f, 30f to -16f, 6f to -16f))
    d.glassPoly(listOf(35f to -29f, 54f to -29f, 54f to -16f, 35f to -16f))
    // Roof rack + LED light bar
    d.rr(-22f, -36f, 76f, 4f, Color(0xFF263138), 1f, stroke = true)
    d.lamp(-24f, -34f, AttColors.White, 1.8f)
    // Wheel arch flares
    for (fx in listOf(-40f, 38f)) {
        d.poly(listOf(fx - 19f to 4f, fx - 14f to -5f, fx + 14f to -5f, fx + 19f to 4f), Color(0xFF222D35))
    }
    d.rr(-69f, -1f, 8f, 6.5f, AttColors.DarkSteel, 1.5f, stroke = true)
    d.lamp(-63f, -8f, AttColors.White, 1.9f)
    d.lamp(59f, -8f, AttColors.Red, 1.5f)
    d.wheel(-40f, 11f, 15f, Color(0xFF6B8460))
    d.wheel(38f, 11f, 15f, Color(0xFF6B8460))
}

private fun drawCrawlerRoll(d: AttDraw) {
    val hi = Color(0xFF7CA368)
    val lo = Color(0xFF344D2A)
    d.shadow(-46f, 92f)
    d.frontTire(-45f, -4f, 19f, 30f)
    d.frontTire(26f, -4f, 19f, 30f)
    // Lifted portal axle beam + differential
    d.rr(-27f, 10f, 54f, 5.5f, AttColors.DarkSteel, 2f, stroke = true)
    d.rr(-8f, 7f, 16f, 11f, Color(0xFF2A363E), 4f, stroke = true)
    d.frontMirrors(27f, -27f, 13f)
    // Body + wide fenders
    d.rrGrad(-36f, -11f, 72f, 9f, Color(0xFF263138), Color(0xFF1A2228), 2.5f)
    d.rrGrad(-27f, -35f, 54f, 31f, hi, lo, 4f)
    d.glassPoly(listOf(-22f to -30f, 22f to -30f, 22f to -16f, -22f to -16f))
    // Roof rack + LED bar
    d.rr(-24f, -40f, 48f, 4.5f, Color(0xFF263138), 1.5f, stroke = true)
    d.rr(-17f, -39f, 34f, 2.5f, AttColors.White, 1f)
    // Classic grille slots + round headlights + heavy winch bumper
    d.rr(-16f, -12f, 32f, 7.5f, Color(0xFF1A242B), 1.5f, stroke = true)
    for (gx in listOf(-10f, -5f, 0f, 5f, 10f)) d.line(gx, -11f, gx, -5.5f, AttColors.Steel, 1.2f)
    d.rr(-37f, -4f, 74f, 7f, AttColors.DarkSteel, 2f, stroke = true)
    for (side in listOf(-1f, 1f)) {
        d.lamp(side * 21f, -8.5f, AttColors.White, 2.4f)
        d.lamp(side * 20f, -0.5f, AttColors.Amber, 1.5f)
    }
}

// ── BUGGY (Low-slung cyan/white racing RC desert buggy) ──────────────────────
private fun drawBuggyPitch(d: AttDraw) {
    val hi = Color(0xFF56D8F2)
    val mid = Color(0xFF1BA3C6)
    val lo = Color(0xFF116B85)
    d.shadow(-68f, 136f)
    // Slammed flat race chassis
    d.rr(-56f, 7f, 112f, 5f, Color(0xFF25323A), 1.5f, stroke = true)
    // Rear high-downforce wing
    d.line(42f, -2f, 54f, -26f, Color(0xFF25323A), 2.5f)
    d.poly(listOf(42f to -28f, 67f to -32f, 64f to -24f, 41f to -22f), hi)
    // Sleek wedge body + tubular roll cage
    d.polyGrad(
        listOf(-62f to 9f, -54f to 0f, -18f to -7f, 45f to -7f, 55f to 7f),
        listOf(hi, mid, lo),
    )
    d.line(-22f, -5f, -7f, -22f, AttColors.Silver, 2.3f)
    d.line(-7f, -22f, 24f, -20f, AttColors.Silver, 2.3f)
    d.line(24f, -20f, 35f, -5f, AttColors.Silver, 2.3f)
    d.glassPoly(listOf(-18f to -6f, -6f to -19f, 22f to -18f, 29f to -6f))
    // Shock towers hinting at long-travel RC suspension
    d.line(-42f, 9f, -34f, -8f, AttColors.Amber, 2.1f)
    d.line(38f, 9f, 30f, -8f, AttColors.Amber, 2.1f)
    d.wheel(-46f, 13.5f, 12.5f, AttColors.Silver)
    d.wheel(43f, 11.5f, 14.5f, AttColors.Silver)
}

private fun drawBuggyRoll(d: AttDraw) {
    val hi = Color(0xFF56D8F2)
    val lo = Color(0xFF116B85)
    d.shadow(-49f, 98f)
    // Wide racing stance tires + exposed A-arms & coilover shocks
    d.frontTire(-49f, 0f, 20f, 26f)
    d.frontTire(29f, 0f, 20f, 26f)
    for (side in listOf(-1f, 1f)) {
        d.line(side * 12f, 14f, side * 31f, 16f, AttColors.DarkSteel, 2.4f)
        d.line(side * 16f, 13f, side * 12f, -8f, AttColors.Amber, 2.2f)
    }
    // Wide rear wing visible above cage
    d.rr(-32f, -34f, 64f, 6f, hi, 1.8f, stroke = true)
    d.rrGrad(-18f, -3f, 36f, 18f, hi, lo, 4f)
    d.poly(listOf(-15f to -2f, -11f to -21f, 11f to -21f, 15f to -2f), Color(0xFF283640))
    d.glassPoly(listOf(-12f to -4f, -9f to -17f, 9f to -17f, 12f to -4f))
    for (side in listOf(-1f, 1f)) d.lamp(side * 9f, -19.5f, AttColors.White, 1.6f)
}

// ── ROVER (Silver/titanium 6-wheel rocker-bogie exploration rover) ───────────
private fun drawRoverPitch(d: AttDraw) {
    d.shadow(-68f, 136f)
    // Rocker-bogie titanium suspension arms
    d.line(-48f, 14f, -10f, -2f, AttColors.Silver, 2.6f)
    d.line(-10f, -2f, 16f, 2f, AttColors.Silver, 2.6f)
    d.line(16f, 2f, 0f, 14f, AttColors.Silver, 2.4f)
    d.line(16f, 2f, 48f, 14f, AttColors.Silver, 2.4f)
    // Main equipment deck + gold thermal foil side panel
    d.rrGrad(-36f, -14f, 74f, 14f, Color(0xFFDFE9EE), Color(0xFF9EB0BA), 2.5f)
    d.rr(-24f, -11f, 44f, 8f, Color(0xFFDDA938), 1.5f, stroke = true)
    // Rear RTG finned power pack
    d.poly(listOf(34f to -12f, 52f to -24f, 58f to -18f, 39f to -4f), AttColors.DarkSteel)
    // Tall camera mast & stereo optical head
    d.rr(-24f, -40f, 4.5f, 27f, AttColors.Silver, 1f, stroke = true)
    d.rr(-32f, -46f, 19f, 9f, Color(0xFFE5EFF4), 2f, stroke = true)
    d.lamp(-29f, -41.5f, TelemetryCyanColor, 2.1f)
    d.lamp(-20f, -41.5f, AttColors.White, 1.4f)
    // 6-wheel spoked exploration wheels
    d.wheel(-48f, 14.5f, 11.2f, AttColors.DarkSteel)
    d.wheel(0f, 14.5f, 11.2f, AttColors.DarkSteel)
    d.wheel(48f, 14.5f, 11.2f, AttColors.DarkSteel)
}

private fun drawRoverRoll(d: AttDraw) {
    d.shadow(-44f, 88f)
    d.frontTire(-43f, 3f, 16f, 23f)
    d.frontTire(27f, 3f, 16f, 23f)
    for (side in listOf(-1f, 1f)) {
        d.line(side * 22f, -4f, side * 32f, 12f, AttColors.Silver, 2.4f)
    }
    d.rrGrad(-26f, -16f, 52f, 16f, Color(0xFFDFE9EE), Color(0xFF9EB0BA), 2.5f)
    d.rr(-17f, -12f, 34f, 8f, Color(0xFFDDA938), 1.5f, stroke = true)
    d.rr(-2.5f, -40f, 5f, 24f, AttColors.Silver, 1f, stroke = true)
    d.rr(-14f, -46f, 28f, 9f, Color(0xFFE5EFF4), 2f, stroke = true)
    d.lamp(-6f, -41.5f, TelemetryCyanColor, 2.2f)
    d.lamp(6f, -41.5f, AttColors.White, 1.7f)
}

// ── TRACKED (Tactical slate-olive tracked carrier) ───────────────────────────
private fun drawTrackedPitch(d: AttDraw) {
    val hi = Color(0xFF839689)
    val mid = Color(0xFF56685B)
    val lo = Color(0xFF39473D)
    d.shadow(-68f, 136f)
    d.trackBelt(-52f, 52f, 15.5f, 10.2f, rollerCount = 5)
    // Sloped armored/utility hull
    d.polyGrad(
        listOf(-64f to 7f, -55f to -13f, -20f to -18f, 58f to -18f, 64f to 7f),
        listOf(hi, mid, lo),
    )
    // Cab cupola / viewport + rear equipment hatch
    d.rrGrad(-30f, -31f, 36f, 14f, hi, mid, 2.5f)
    d.glassPoly(listOf(-26f to -28f, -4f to -28f, -4f to -20f, -26f to -20f))
    d.rr(16f, -23f, 30f, 6f, Color(0xFF344239), 1.5f, stroke = true)
    d.line(-48f, -11f, 54f, -11f, AttColors.Silver.copy(alpha = 0.25f), 1.2f)
    d.lamp(-58f, -6f, AttColors.White, 2f)
    d.beacon(32f, -23f)
}

private fun drawTrackedRoll(d: AttDraw) {
    val hi = Color(0xFF839689)
    val lo = Color(0xFF39473D)
    d.shadow(-44f, 88f)
    d.frontTire(-43f, 0f, 18f, 26f)
    d.frontTire(25f, 0f, 18f, 26f)
    d.rrGrad(-27f, -16f, 54f, 26f, hi, lo, 3f)
    d.rrGrad(-20f, -33f, 40f, 18f, hi, Color(0xFF56685B), 3f)
    d.glassPoly(listOf(-15f to -29f, 15f to -29f, 15f to -19f, -15f to -19f))
    d.rr(-16f, -7f, 32f, 9f, Color(0xFF26312A), 2f, stroke = true)
    d.beacon(12f, -33f)
    for (side in listOf(-1f, 1f)) d.lamp(side * 20f, -9f, AttColors.White, 2f)
}

private val TelemetryCyanColor = Color(0xFF42D6F5)
