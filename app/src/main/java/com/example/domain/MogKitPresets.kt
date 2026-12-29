package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt

enum class MogKitVariant(
    val id: String,
    val displayName: String,
    val isSixBySix: Boolean,
    val isOverland: Boolean,
    val throttleCapPct: Int,
    val driveRampMs: Int,
    val imagePreset: String,
) {
    FLATBED_6X6(
        id = "MOG_6X6_FLAT",
        displayName = "MOG 6x6 Flatbed (v4.1)",
        isSixBySix = true,
        isOverland = false,
        throttleCapPct = 80,
        driveRampMs = 320,
        imagePreset = "preset:0",
    ),
    FLATBED_4X4(
        id = "MOG_4X4_FLAT",
        displayName = "MOG 4x4 Flatbed (v4.1)",
        isSixBySix = false,
        isOverland = false,
        throttleCapPct = 85,
        driveRampMs = 260,
        imagePreset = "preset:1",
    ),
    OVERLAND_6X6(
        id = "MOG_6X6_OVL",
        displayName = "MOG 6x6 Overland (v4.1)",
        isSixBySix = true,
        isOverland = true,
        throttleCapPct = 60,
        driveRampMs = 450,
        imagePreset = "preset:2",
    ),
    OVERLAND_4X4(
        id = "MOG_4X4_OVL",
        displayName = "MOG 4x4 Overland (v4.1)",
        isSixBySix = false,
        isOverland = true,
        throttleCapPct = 65,
        driveRampMs = 420,
        imagePreset = "preset:2",
    );
}

/**
 * Factory calibration presets for the Casadio Design MOG 1:7.4 3D-printed truck (Build Guide v4.1).
 *
 * Receiver wiring (guide pp. 480–484, 500–506):
 * - CH1: Front steering servo (100% travel, FL/FR endpoints via Printable #049)
 * - CH2: Drive motor / ESC (recommended 1800KV 2-in-1 FOC, 2S–3S LiPo up to 7100 mAh)
 * - CH3: Rear steering servo on 6x6 builds — counter-phase at ~38% of front angle (RL/RR #049)
 * - CH4–CH12: Optional LED lighting, roof/camper pods, hazard, horn, winch
 */
object MogKitPresets {

    const val REAR_STEER_RATIO_PCT = 38
    const val MAX_BATTERY_MAH = 7100

    fun rearSteerEndpoints(neutralUs: Int = 1500, ratioPct: Int = REAR_STEER_RATIO_PCT): Pair<Int, Int> {
        val mid = neutralUs.coerceIn(1300, 1700)
        val halfThrow = ((ratioPct.coerceIn(0, 100) / 100f) * 500f).roundToInt()
        val minUs = (mid - halfThrow).coerceIn(800, 2200)
        val maxUs = (mid + halfThrow).coerceIn(800, 2200)
        return minUs to maxUs
    }

    fun rearSteerRatioPct(cfg: ChannelConfig): Int {
        val downSpan = abs(cfg.neutralUs - cfg.minUs)
        val upSpan = abs(cfg.maxUs - cfg.neutralUs)
        val halfSpan = maxOf(downSpan, upSpan)
        return ((halfSpan / 500f) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun computeRearSteer(steering: Float, cfg: ChannelConfig?): Float {
        if (cfg == null || cfg.mode != ChannelMode.REAR_STEER) return 0f
        val ratio = rearSteerRatioPct(cfg) / 100f
        val sign = if (cfg.reverse) -1f else 1f
        return (steering.coerceIn(-1f, 1f) * ratio * sign).coerceIn(-1f, 1f)
    }

    fun channelsFor(variant: MogKitVariant): List<ChannelConfig> {
        val (rMin, rMax) = rearSteerEndpoints(1500, REAR_STEER_RATIO_PCT)
        val ch3 = if (variant.isSixBySix) {
            ChannelConfig(
                channel = 3,
                name = "Rear Steer (38%)",
                mode = ChannelMode.REAR_STEER,
                minUs = rMin,
                neutralUs = 1500,
                maxUs = rMax,
                deadbandPct = 4,
                expoPct = 20,
                reverse = true,
                rampMs = 140,
                pumpDemandPct = 0,
            )
        } else {
            ChannelConfig(
                channel = 3,
                name = "Aux / Spare (4x4)",
                mode = ChannelMode.TOGGLE,
                minUs = 1000,
                neutralUs = 1500,
                maxUs = 2000,
                deadbandPct = 0,
                expoPct = 0,
                reverse = false,
                rampMs = 50,
                pumpDemandPct = 0,
            )
        }

        val roofLabel = if (variant.isOverland) "Camper Roof LEDs" else "Roof Light Pods"

        return listOf(
            ChannelConfig(1, "Front Steer", ChannelMode.PROPORTIONAL, 1000, 1500, 2000, 4, 25, false, 120, 0),
            ChannelConfig(2, "Drive Motor / ESC", ChannelMode.PROPORTIONAL, 1000, 1500, 2000, 5, 30, false, variant.driveRampMs, 0),
            ch3,
            ChannelConfig(4, "Headlights LED", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 40, 0),
            ChannelConfig(5, "Taillights / Stop", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 40, 0),
            ChannelConfig(6, roofLabel, ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 40, 0),
            ChannelConfig(7, "Hazard / Beacon", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 40, 0),
            ChannelConfig(8, "Turn Signals", ChannelMode.THREE_POS, 1000, 1500, 2000, 0, 0, false, 40, 0),
            ChannelConfig(9, "Diff Lock (Opt.)", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 50, 0),
            ChannelConfig(10, "Work Lights", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 50, 0),
            ChannelConfig(11, "Winch / Recovery", ChannelMode.DUAL_INPUT, 1000, 1500, 2000, 4, 10, false, 180, 0),
            ChannelConfig(12, "Horn / Sound", ChannelMode.MOMENTARY, 1000, 1500, 2000, 0, 0, false, 20, 0),
        )
    }

    fun smartPadFor(variant: MogKitVariant): SmartPadConfig {
        val enabled = buildList {
            add(SmartPadButtonId.LEFT_TURN)
            add(SmartPadButtonId.HAZARD)
            add(SmartPadButtonId.RIGHT_TURN)
            add(SmartPadButtonId.POS_LIGHTS)
            add(SmartPadButtonId.LOW_BEAM)
            add(SmartPadButtonId.HIGH_BEAM)
            add(SmartPadButtonId.ROOF_BAR)
            add(SmartPadButtonId.WORK_FRONT)
            add(SmartPadButtonId.WORK_REAR)
            add(SmartPadButtonId.BEACON)
            add(SmartPadButtonId.STOP_REV)
            add(SmartPadButtonId.PARK_BRAKE)
            add(SmartPadButtonId.WINCH)
            add(SmartPadButtonId.DIFF_LOCK)
            if (variant.isSixBySix) add(SmartPadButtonId.U_TURN)
            add(SmartPadButtonId.ENGINE_START)
            add(SmartPadButtonId.ENGINE_STOP)
            add(SmartPadButtonId.HORN)
            add(SmartPadButtonId.AIR_HORN)
        }
        val enabledSet = enabled.toSet()
        val orderInTab = mutableMapOf<Int, Int>()
        val items = SmartPadButtonId.entries.map { id ->
            val isOn = id in enabledSet
            val order = if (isOn) {
                enabled.indexOf(id)
            } else {
                val cur = orderInTab.getOrDefault(id.defaultTab, 50)
                orderInTab[id.defaultTab] = cur + 1
                cur
            }
            SmartPadButtonConfig(
                id = id,
                tab = id.defaultTab,
                enabled = isOn,
                customLabel = "",
                accent = id.defaultAccent,
                order = order,
            )
        }
        return SmartPadConfig(items)
    }

    fun buildProfile(
        variant: MogKitVariant,
        protocol: TransportProtocol = TransportProtocol.WIFI_WS,
        endpoint: String = "",
        port: Int = protocol.defaultPort,
    ): VehicleProfile {
        val sensors = setOf(
            TelemetrySensor.BATTERY_V,
            TelemetrySensor.CELL_V,
            TelemetrySensor.CURRENT_A,
            TelemetrySensor.USED_MAH,
            TelemetrySensor.POWER_W,
            TelemetrySensor.MOTOR_TEMP,
            TelemetrySensor.ESC_TEMP,
            TelemetrySensor.SPEED,
            TelemetrySensor.STEER_ANGLE,
            TelemetrySensor.ROLL,
            TelemetrySensor.PITCH,
            TelemetrySensor.RSSI,
        )
        return VehicleProfile(
            id = 0L,
            name = variant.displayName,
            chassisType = ChassisType.UNIMOG,
            protocol = protocol,
            endpoint = endpoint,
            port = if (protocol.isBluetooth) 0 else port,
            cellCount = 3,
            lowVoltAlert = 10.6f,
            criticalVoltAlert = 9.9f,
            maxMotorTempC = 72f,
            throttleLimitPct = variant.throttleCapPct,
            steeringTrim = 0f,
            gearboxMode = GearboxMode.MANUAL,
            enabledSensors = sensors,
            channels = channelsFor(variant),
            gamepadConfig = GamepadConfig(),
            smartPadConfig = smartPadFor(variant),
            customImagePath = variant.imagePreset,
            createdAtMs = System.currentTimeMillis(),
        )
    }
}
