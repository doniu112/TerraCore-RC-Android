package com.example.transport

import com.example.domain.BenchScenario
import com.example.domain.ConnectionState
import com.example.domain.ControlCommand
import com.example.domain.IgnitionState
import com.example.domain.LinkStatus
import com.example.domain.PumpMode
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TransportProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure physics engine for Bench Test simulation — covers RC trucks, excavators, dump trucks, snowcats, and crawlers.
 */
class BenchPhysicsEngine(
    private var scenario: BenchScenario = BenchScenario.FLAT_TRACK,
    private var cellCount: Int = 3,
) {
    private var elapsedSec = 0f
    private var speedKmh = 0f
    private var motorTempC = 28f
    private var escTempC = 26f
    private var oilTempC = 27f
    private var hydPressureBar = 4.0f
    private var bedAngleDeg = 0f
    private var headingDeg = 42f
    private var consumedMah = 0f
    private var engineHours = 14.2f
    private var simRpm = 780f
    private var crankElapsedSec = 0f
    private var prevIgnition = IgnitionState.RUNNING
    private var catchFlareSec = 0f
    private var lastCommand = ControlCommand()

    fun setScenario(newScenario: BenchScenario) {
        scenario = newScenario
    }

    fun reset(cells: Int) {
        cellCount = cells.coerceIn(1, 6)
        elapsedSec = 0f
        speedKmh = 0f
        motorTempC = 28f
        escTempC = 26f
        oilTempC = 27f
        hydPressureBar = 4.0f
        bedAngleDeg = 0f
        headingDeg = 42f
        consumedMah = 0f
        simRpm = 780f
        crankElapsedSec = 0f
        catchFlareSec = 0f
        prevIgnition = IgnitionState.RUNNING
        lastCommand = ControlCommand()
    }

    fun updateCommand(cmd: ControlCommand) {
        lastCommand = cmd
    }

    fun step(dtSec: Float, nowMs: Long = System.currentTimeMillis()): TelemetryPacket {
        val dt = dtSec.coerceIn(0.01f, 0.5f)
        elapsedSec += dt
        engineHours += dt / 3600f

        val maxSpeed = when (scenario) {
            BenchScenario.FLAT_TRACK -> 24f
            BenchScenario.ROCK_CRAWL -> 9.5f
            BenchScenario.HIGH_SPEED -> 52f
        }
        val ign = lastCommand.ignitionState
        if (prevIgnition == IgnitionState.CRANKING && ign == IgnitionState.RUNNING) {
            catchFlareSec = 0.75f
        }
        if (ign == IgnitionState.CRANKING) {
            crankElapsedSec += dt
        } else {
            crankElapsedSec = 0f
        }
        if (catchFlareSec > 0f) {
            catchFlareSec = (catchFlareSec - dt).coerceAtLeast(0f)
        }
        prevIgnition = ign

        val driveAllowed = ign.allowsDrive && !lastCommand.eStop && !lastCommand.aux.parkingBrake
        val activeThrottle = if (driveAllowed) abs(lastCommand.throttle) else 0f
        val effectiveLoad = if (activeThrottle > 0.02f) {
            activeThrottle
        } else {
            if (!driveAllowed) 0f
            else 0.16f + 0.08f * sin(elapsedSec * 0.7f).toFloat()
        }

        val gearMultiplier = when (lastCommand.gear) {
            1 -> 0.55f
            2 -> 0.80f
            else -> 1.0f
        }
        val targetSpeed = if (!driveAllowed) 0f else effectiveLoad * maxSpeed * gearMultiplier
        val accelRate = if (lastCommand.eStop || !ign.allowsDrive) 5.0f else 2.8f
        speedKmh += (targetSpeed - speedKmh) * (accelRate * dt).coerceIn(0f, 1f)
        speedKmh = speedKmh.coerceIn(0f, 95f)

        // Tip bed articulation
        val bedDelta = when {
            !ign.allowsDrive -> 0f
            lastCommand.aux.bedUp -> 18f * dt
            lastCommand.aux.bedDown -> -18f * dt
            else -> 0f
        }
        bedAngleDeg = (bedAngleDeg + bedDelta).coerceIn(0f, 52f)

        // Hydraulics pressure responds to ignition + pump mode + boom/bed activity
        val hydActive = ign.allowsDrive && (lastCommand.aux.bedUp || lastCommand.aux.bedDown || lastCommand.aux.rampUp ||
            lastCommand.aux.rampDown || abs(lastCommand.boomAxis) > 0.05f)
        val pumpBase = if (!ign.allowsDrive) 0f else when (lastCommand.pumpMode) {
            PumpMode.OFF -> 0f
            PumpMode.IDLE -> 8f
            PumpMode.ECO -> 14f
            PumpMode.AUTO -> if (hydActive) 28f else 11f
            PumpMode.POWER -> if (hydActive) 38f else 22f
        }
        val targetBar = if (!ign.allowsDrive) 0f else {
            (pumpBase + abs(lastCommand.boomAxis) * 14f + (if (scenario == BenchScenario.ROCK_CRAWL) 6f else 2f))
                .coerceIn(0f, 55f)
        }
        hydPressureBar += (targetBar - hydPressureBar) * (3.2f * dt).coerceIn(0f, 1f)

        val terrainFactor = when (scenario) {
            BenchScenario.FLAT_TRACK -> 1.0f
            BenchScenario.ROCK_CRAWL -> 1.65f
            BenchScenario.HIGH_SPEED -> 1.45f
        }
        val auxAmps = (if (ign.isPowered && (lastCommand.aux.lights || lastCommand.aux.lowBeam)) 0.4f else 0f) +
            (if (ign.allowsDrive && lastCommand.aux.diffLock) 0.6f else 0f) +
            (if (ign.allowsDrive && lastCommand.aux.winch) 3.8f else 0f) +
            (hydPressureBar * 0.14f)
        val starterSpikeA = when (ign) {
            IgnitionState.CRANKING -> 22.0f + sin(crankElapsedSec * 24f).toFloat() * 4.0f
            IgnitionState.ACC -> 0.8f
            IgnitionState.OFF -> 0.15f
            else -> 0f
        }
        val baseDriveAmps = if (ign.allowsDrive) (speedKmh / maxSpeed) * 14f * terrainFactor + effectiveLoad * 6f else 0f
        val currentA = (baseDriveAmps + auxAmps + starterSpikeA).coerceIn(0.1f, 75f)
        consumedMah += currentA * (dt / 3.6f)

        // Thermal rise
        val ambient = 24f
        val heatTarget = ambient + currentA * (if (scenario == BenchScenario.ROCK_CRAWL) 2.9f else 2.1f)
        motorTempC += (heatTarget - motorTempC) * (0.045f * dt)
        escTempC += ((heatTarget - 4f) - escTempC) * (0.055f * dt)
        oilTempC += ((ambient + hydPressureBar * 1.1f) - oilTempC) * (0.03f * dt)

        val restingPerCell = (4.16f - (consumedMah / 2200f) * 0.78f).coerceIn(3.15f, 4.20f)
        val sagPerCell = currentA * (if (ign == IgnitionState.CRANKING) 0.017f else 0.011f)
        val packVoltage = ((restingPerCell - sagPerCell) * cellCount).coerceIn(cellCount * 3.0f, cellCount * 4.22f)

        val pitchAmp = when (scenario) {
            BenchScenario.FLAT_TRACK -> 3.5f
            BenchScenario.ROCK_CRAWL -> 24f
            BenchScenario.HIGH_SPEED -> 7.5f
        }
        val rollAmp = when (scenario) {
            BenchScenario.FLAT_TRACK -> 2.5f
            BenchScenario.ROCK_CRAWL -> 18f
            BenchScenario.HIGH_SPEED -> 6f
        }
        val crankShake = if (ign == IgnitionState.CRANKING) sin(crankElapsedSec * 32f).toFloat() * 1.2f else 0f
        val pitch = pitchAmp * sin(elapsedSec * 0.85f).toFloat() + (lastCommand.throttle * -5f) + crankShake
        val roll = rollAmp * sin(elapsedSec * 0.62f + PI.toFloat() / 4f).toFloat() + (lastCommand.steering * 6f) + crankShake * 0.6f

        val turnRate = if (!ign.allowsDrive) 0f else if (abs(lastCommand.steering) > 0.03f) lastCommand.steering * 42f else sin(elapsedSec * 0.35f).toFloat() * 8f
        headingDeg = ((headingDeg + turnRate * dt) % 360f + 360f) % 360f

        val baseRssi = when (scenario) {
            BenchScenario.FLAT_TRACK -> -54
            BenchScenario.ROCK_CRAWL -> -67
            BenchScenario.HIGH_SPEED -> -61
        }
        val rssi = (baseRssi + (sin(elapsedSec * 1.1f) * 6).toInt() + Random.nextInt(-2, 3)).coerceIn(-96, -32)

        val targetRpm = when (ign) {
            IgnitionState.OFF, IgnitionState.ACC -> 0f
            IgnitionState.CRANKING -> 260f + (crankElapsedSec * 420f).coerceAtMost(520f) + sin(crankElapsedSec * 28f).toFloat() * 75f
            IgnitionState.STOPPING -> 0f
            IgnitionState.RUNNING -> {
                val flare = if (catchFlareSec > 0f) 680f * (catchFlareSec / 0.75f) else 0f
                (if (lastCommand.aux.engineRunning) 780f else 0f) + flare + (speedKmh * 135f) + (hydPressureBar * 35f)
            }
        }
        val rpmRate = when (ign) {
            IgnitionState.CRANKING -> 6.5f
            IgnitionState.STOPPING -> 3.6f
            IgnitionState.OFF, IgnitionState.ACC -> 5.0f
            IgnitionState.RUNNING -> 4.5f
        }
        simRpm += (targetRpm - simRpm) * (rpmRate * dt).coerceIn(0f, 1f)
        if (simRpm < 15f && targetRpm == 0f) simRpm = 0f
        val rpm = simRpm.toInt().coerceAtLeast(0)

        return TelemetryPacket(
            timestampMs = nowMs,
            speedKmh = speedKmh,
            voltageV = packVoltage,
            currentA = currentA,
            usedMah = consumedMah,
            motorTempC = motorTempC,
            escTempC = escTempC,
            oilTempC = oilTempC,
            hydPressureBar = hydPressureBar,
            rpm = rpm,
            steerAngleDeg = lastCommand.steering * 36f,
            bedAngleDeg = bedAngleDeg,
            engineHours = engineHours,
            rssiDbm = rssi,
            pitchDeg = pitch.coerceIn(-45f, 45f),
            rollDeg = roll.coerceIn(-45f, 45f),
            headingDeg = headingDeg,
            batteryPct = TelemetryCodec.estimateLipoPercent(packVoltage, cellCount),
        )
    }

    fun packetToJson(p: TelemetryPacket): String {
        return String.format(
            Locale.US,
            """{"spd":%.1f,"v":%.2f,"a":%.1f,"mah":%.0f,"tmp":%.0f,"esc":%.0f,"oil":%.0f,"bar":%.1f,"rpm":%d,"bed":%.0f,"rssi":%d,"pit":%.1f,"rol":%.1f,"hdg":%.0f}""",
            p.speedKmh, p.voltageV, p.currentA, p.usedMah, p.motorTempC, p.escTempC,
            p.oilTempC, p.hydPressureBar, p.rpm, p.bedAngleDeg, p.rssiDbm, p.pitchDeg, p.rollDeg, p.headingDeg
        )
    }
}

class BenchTestSession(
    private val scope: CoroutineScope,
    private val onState: (ConnectionState) -> Unit,
    private val onPacket: (TelemetryPacket, String) -> Unit,
    private val onTxLog: (String) -> Unit,
) {
    private val engine = BenchPhysicsEngine()
    private var loopJob: Job? = null
    private var lastTxLogMs = 0L

    fun start(scenario: BenchScenario, cellCount: Int, vehicleName: String) {
        stop()
        engine.reset(cellCount)
        engine.setScenario(scenario)
        onState(
            ConnectionState(
                status = LinkStatus.CONNECTED,
                protocol = TransportProtocol.BENCH_TEST,
                targetName = "$vehicleName (${scenario.id})",
                endpoint = "LOCAL-SIM",
                latencyMs = 4,
                isBenchTest = true,
            )
        )
        loopJob = scope.launch {
            while (isActive) {
                val pkt = engine.step(0.1f)
                onPacket(pkt, engine.packetToJson(pkt))
                delay(100L)
            }
        }
    }

    fun switchScenario(scenario: BenchScenario, vehicleName: String) {
        engine.setScenario(scenario)
        if (loopJob?.isActive == true) {
            onState(
                ConnectionState(
                    status = LinkStatus.CONNECTED,
                    protocol = TransportProtocol.BENCH_TEST,
                    targetName = "$vehicleName (${scenario.id})",
                    endpoint = "LOCAL-SIM",
                    latencyMs = 4,
                    isBenchTest = true,
                )
            )
        }
    }

    fun sendCommand(cmd: ControlCommand, rawJson: String, forceLog: Boolean = false) {
        engine.updateCommand(cmd)
        val now = System.currentTimeMillis()
        if (forceLog || now - lastTxLogMs >= 850L) {
            lastTxLogMs = now
            onTxLog(rawJson)
        }
    }

    fun sendRaw(raw: String) {
        onTxLog(raw)
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
    }
}
