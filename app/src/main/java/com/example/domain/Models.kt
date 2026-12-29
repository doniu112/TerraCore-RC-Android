package com.example.domain

import com.example.i18n.AppLanguage

enum class ChassisType(val id: String, val isHeavyEquipment: Boolean = false) {
    TRUCK("TRUCK", true),
    TRUCK_TRAILER("TRUCK_TRAILER", true),
    UNIMOG("UNIMOG", true),
    DUMP_TRUCK("DUMP_TRUCK", true),
    ARTICULATED_HAULER("ARTICULATED_HAULER", true),
    TRACTOR("TRACTOR", true),
    FORKLIFT("FORKLIFT", true),
    EXCAVATOR("EXCAVATOR", true),
    LOADER("LOADER", true),
    SNOWCAT("SNOWCAT", true),
    CRAWLER("CRAWLER", false),
    BUGGY("BUGGY", false),
    ROVER("ROVER", false),
    TRACKED("TRACKED", true);

    companion object {
        fun fromId(id: String): ChassisType = entries.firstOrNull { it.id == id } ?: CRAWLER
    }
}

enum class TransportProtocol(
    val id: String,
    val label: String,
    val defaultPort: Int,
    val isBluetooth: Boolean,
    val isWifi: Boolean,
) {
    BLUETOOTH_SPP("BT_SPP", "BT Classic SPP", 0, true, false),
    BLUETOOTH_BLE("BT_BLE", "BLE GATT UART", 0, true, false),
    WIFI_WS("WIFI_WS", "Wi-Fi WebSocket", 81, false, true),
    WIFI_TCP("WIFI_TCP", "Wi-Fi TCP", 4210, false, true),
    WIFI_UDP("WIFI_UDP", "Wi-Fi UDP", 4211, false, true),
    BENCH_TEST("BENCH_TEST", "Bench Test", 0, false, false);

    companion object {
        fun fromId(id: String): TransportProtocol = entries.firstOrNull { it.id == id } ?: WIFI_WS
    }
}

enum class BenchScenario(val id: String) {
    FLAT_TRACK("FLAT"),
    ROCK_CRAWL("CRAWL"),
    HIGH_SPEED("SPEED");

    companion object {
        fun fromId(id: String): BenchScenario = entries.firstOrNull { it.id == id } ?: FLAT_TRACK
    }
}

enum class UnitSystem(val id: String) {
    METRIC("METRIC"),
    IMPERIAL("IMPERIAL");

    companion object {
        fun fromId(id: String): UnitSystem = if (id == "IMPERIAL") IMPERIAL else METRIC
    }
}

enum class GearboxMode(val id: String) {
    AUTO("AUTO"),
    MANUAL("MANUAL");

    companion object {
        fun fromId(id: String): GearboxMode = if (id == "MANUAL") MANUAL else AUTO
    }
}

enum class DriveDirection(val id: String) { D("D"), N("N"), R("R") }

enum class ControlLayer(val id: String) { STD("STD"), L1("L1"), R1("R1") }

enum class PumpMode(val id: String) { OFF("OFF"), IDLE("IDLE"), AUTO("AUTO"), ECO("ECO"), POWER("PWR") }

enum class TrackControlMode(val id: String) { TANK("TANK"), ARCADE("ARCADE"), HYBRID("HYBRID") }

enum class ExcavatorLayout(val id: String) { ISO("ISO"), SAE("SAE") }

enum class IgnitionState(val id: String) {
    OFF("OFF"),
    ACC("ACC"),
    CRANKING("CRANK"),
    RUNNING("RUN"),
    STOPPING("STOP");

    val isPowered: Boolean get() = this != OFF
    val allowsDrive: Boolean get() = this == RUNNING

    companion object {
        fun fromId(id: String): IgnitionState = entries.firstOrNull { it.id == id } ?: RUNNING
    }
}

enum class BladePreset(val id: String) {
    STRAIGHT("STR"),
    V_PLOW("V"),
    U_PLOW("U"),
    FLOAT("FLT"),
    TRANSPORT("TRN"),
}

enum class TelemetrySensor(val id: String) {
    BATTERY_V("bat_v"),
    CELL_V("cell_v"),
    CURRENT_A("curr_a"),
    USED_MAH("mah"),
    POWER_W("pwr_w"),
    MOTOR_TEMP("tmp_m"),
    ESC_TEMP("tmp_e"),
    OIL_TEMP("tmp_oil"),
    HYD_PRESSURE("hyd_bar"),
    SPEED("speed"),
    RPM("rpm"),
    STEER_ANGLE("steer_a"),
    BED_ANGLE("bed_a"),
    ROLL("roll"),
    PITCH("pitch"),
    ENGINE_HOURS("hours"),
    RSSI("rssi"),
    LATENCY("ping");

    companion object {
        fun defaultFor(chassis: ChassisType): Set<TelemetrySensor> = when (chassis) {
            ChassisType.EXCAVATOR, ChassisType.LOADER -> setOf(
                BATTERY_V, CURRENT_A, USED_MAH, MOTOR_TEMP, OIL_TEMP, HYD_PRESSURE, RPM, ROLL, PITCH, ENGINE_HOURS, RSSI
            )
            ChassisType.DUMP_TRUCK, ChassisType.ARTICULATED_HAULER, ChassisType.TRUCK, ChassisType.TRUCK_TRAILER -> setOf(
                BATTERY_V, CURRENT_A, POWER_W, MOTOR_TEMP, ESC_TEMP, OIL_TEMP, HYD_PRESSURE, SPEED, RPM, BED_ANGLE, STEER_ANGLE, RSSI
            )
            ChassisType.UNIMOG -> setOf(
                BATTERY_V, CELL_V, CURRENT_A, USED_MAH, POWER_W, MOTOR_TEMP, ESC_TEMP, SPEED, STEER_ANGLE, ROLL, PITCH, ENGINE_HOURS, RSSI
            )
            ChassisType.TRACTOR -> setOf(
                BATTERY_V, CURRENT_A, POWER_W, MOTOR_TEMP, OIL_TEMP, HYD_PRESSURE, SPEED, RPM, ROLL, PITCH, ENGINE_HOURS, RSSI
            )
            ChassisType.FORKLIFT -> setOf(
                BATTERY_V, CELL_V, CURRENT_A, USED_MAH, MOTOR_TEMP, OIL_TEMP, HYD_PRESSURE, PITCH, ENGINE_HOURS, RSSI
            )
            ChassisType.SNOWCAT, ChassisType.TRACKED -> setOf(
                BATTERY_V, CELL_V, CURRENT_A, MOTOR_TEMP, OIL_TEMP, HYD_PRESSURE, SPEED, ROLL, PITCH, ENGINE_HOURS, RSSI
            )
            else -> setOf(
                BATTERY_V, CELL_V, CURRENT_A, POWER_W, MOTOR_TEMP, ESC_TEMP, SPEED, ROLL, PITCH, RSSI, LATENCY
            )
        }
    }
}

enum class ChannelMode(val id: String, val label: String) {
    PROPORTIONAL("PROP", "Proportional"),
    TOGGLE("TOG", "Toggle"),
    MOMENTARY("MOM", "Momentary"),
    THREE_POS("3POS", "3-Position"),
    HYDRAULIC_VALVE("HYD_V", "Hyd. Valve"),
    HYDRAULIC_PUMP("HYD_P", "Hyd. Pump"),
    DUAL_INPUT("DUAL", "Dual Input"),
    REAR_STEER("R_STEER", "Rear Steer");

    companion object {
        fun fromId(id: String): ChannelMode = entries.firstOrNull { it.id == id } ?: PROPORTIONAL
    }
}

data class ChannelConfig(
    val channel: Int,
    val name: String,
    val mode: ChannelMode = ChannelMode.PROPORTIONAL,
    val minUs: Int = 1100,
    val neutralUs: Int = 1500,
    val maxUs: Int = 1900,
    val deadbandPct: Int = 5,
    val expoPct: Int = 20,
    val reverse: Boolean = false,
    val rampMs: Int = 250,
    val pumpDemandPct: Int = 60,
) {
    companion object {
        fun defaultChannels(): List<ChannelConfig> = listOf(
            ChannelConfig(1, "Steering", ChannelMode.PROPORTIONAL, 1050, 1500, 1950, 4, 15, false, 120, 40),
            ChannelConfig(2, "Throttle / Drive", ChannelMode.PROPORTIONAL, 1000, 1500, 2000, 5, 25, false, 200, 0),
            ChannelConfig(3, "Gearbox / Shift", ChannelMode.THREE_POS, 1100, 1500, 1900, 2, 0, false, 80, 0),
            ChannelConfig(4, "Hyd. Pump", ChannelMode.HYDRAULIC_PUMP, 1000, 1000, 2000, 3, 15, false, 300, 100),
            ChannelConfig(5, "Boom / Tip Bed", ChannelMode.HYDRAULIC_VALVE, 1100, 1500, 1900, 5, 30, false, 300, 75),
            ChannelConfig(6, "Stick / Blade Lift", ChannelMode.HYDRAULIC_VALVE, 1100, 1500, 1900, 5, 30, false, 280, 70),
            ChannelConfig(7, "Bucket / Tilt", ChannelMode.HYDRAULIC_VALVE, 1100, 1500, 1900, 5, 25, false, 250, 65),
            ChannelConfig(8, "Slew / Ramp", ChannelMode.HYDRAULIC_VALVE, 1100, 1500, 1900, 5, 25, false, 260, 60),
            ChannelConfig(9, "Diff Lock", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 50, 0),
            ChannelConfig(10, "Lights / SmartPad", ChannelMode.TOGGLE, 1000, 1500, 2000, 0, 0, false, 50, 0),
            ChannelConfig(11, "PTO / Winch", ChannelMode.DUAL_INPUT, 1000, 1500, 2000, 4, 10, false, 180, 50),
            ChannelConfig(12, "Horn / Sound", ChannelMode.MOMENTARY, 1000, 1500, 2000, 0, 0, false, 20, 0),
        )
    }
}

enum class LinkStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class ConnectionState(
    val status: LinkStatus = LinkStatus.DISCONNECTED,
    val protocol: TransportProtocol? = null,
    val targetName: String? = null,
    val endpoint: String? = null,
    val latencyMs: Int = 0,
    val errorMessage: String? = null,
    val isBenchTest: Boolean = false,
) {
    val isConnected: Boolean get() = status == LinkStatus.CONNECTED
}

data class AuxState(
    val lights: Boolean = false,
    val diffLock: Boolean = false,
    val winch: Boolean = false,
    // Road lighting (SmartPad)
    val posLights: Boolean = false,
    val lowBeam: Boolean = false,
    val highBeam: Boolean = false,
    val roofBar: Boolean = false,
    val fogLights: Boolean = false,
    val beacon: Boolean = false,
    val workFront: Boolean = false,
    val workRear: Boolean = false,
    val leftTurn: Boolean = false,
    val hazard: Boolean = false,
    val rightTurn: Boolean = false,
    // Hydraulic / body / trailer
    val parkingBrake: Boolean = false,
    val bedUp: Boolean = false,
    val bedDown: Boolean = false,
    val rampUp: Boolean = false,
    val rampDown: Boolean = false,
    val trailerLegs: Boolean = false,
    val ptoActive: Boolean = false,
    val uTurnAssist: Boolean = false,
    // Sound
    val engineRunning: Boolean = true,
    val hornActive: Boolean = false,
    val airHornActive: Boolean = false,
    val cbRadioActive: Boolean = false,
)

/**
 * Municipal / utility implement state for ChassisType.UNIMOG (UNI-TOUCH):
 * front snow plow, rear salt spreader, front/rear sweeper/mower, and rear crane/tipper.
 */
data class UnimogImplementState(
    val plowMounted: Boolean = false,
    val plowHeightPct: Int = 65,
    val plowAngleDeg: Int = 0,
    val plowFloat: Boolean = false,
    val spreaderActive: Boolean = false,
    val spreaderRatePct: Int = 45,
    val spreaderWidthPct: Int = 60,
    val brineSpray: Boolean = false,
    val sweeperActive: Boolean = false,
    val sweeperSpeedPct: Int = 55,
    val sweeperLowered: Boolean = false,
    val craneActive: Boolean = false,
    val craneBoomPct: Int = 25,
)

enum class SnowcatProfile(val id: String) {
    GROOM("GROOM"),
    STEEP("STEEP"),
    PARK("PARK"),
    TRANSIT("TRANSIT");

    companion object {
        fun fromId(id: String): SnowcatProfile =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GROOM
    }
}

/**
 * PistenBully 600 / iTerminal inspired snowcat state:
 * working profile, AllWayBlade height/tilt, AlpineFlexTiller, SlopeTracer/AutoTracer, and ActiveWinch.
 */
data class SnowcatControlState(
    val profile: SnowcatProfile = SnowcatProfile.GROOM,
    val tillerActive: Boolean = false,
    val tillerRpmPct: Int = 65,
    val tillerPressurePct: Int = 55,
    val tillerLowered: Boolean = false,
    val slopeTracer: Boolean = true,
    val autoTracer: Boolean = false,
    val winchAuto: Boolean = false,
    val winchTensionPct: Int = 40,
    val bladeHeightPct: Int = 35,
    val bladeTiltDeg: Int = 0,
)

data class TelemetryPacket(
    val timestampMs: Long = System.currentTimeMillis(),
    val speedKmh: Float = 0f,
    val voltageV: Float = 0f,
    val currentA: Float = 0f,
    val usedMah: Float = 0f,
    val motorTempC: Float = 0f,
    val escTempC: Float = 0f,
    val oilTempC: Float = 26f,
    val hydPressureBar: Float = 0f,
    val rpm: Int = 0,
    val steerAngleDeg: Float = 0f,
    val bedAngleDeg: Float = 0f,
    val engineHours: Float = 12.4f,
    val rssiDbm: Int = -100,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val headingDeg: Float = 0f,
    val batteryPct: Int = 0,
) {
    val powerWatts: Float get() = voltageV * currentA
}

data class ControlCommand(
    val throttle: Float = 0f,
    val steering: Float = 0f,
    val rearSteering: Float = 0f,
    val boomAxis: Float = 0f,
    val gear: Int = 1,
    val gearboxMode: GearboxMode = GearboxMode.AUTO,
    val direction: DriveDirection = DriveDirection.D,
    val pumpMode: PumpMode = PumpMode.AUTO,
    val pumpLevelPct: Int = 45,
    val bladePreset: BladePreset = BladePreset.STRAIGHT,
    val trackMode: TrackControlMode = TrackControlMode.ARCADE,
    val excavatorLayout: ExcavatorLayout = ExcavatorLayout.ISO,
    val aux: AuxState = AuxState(),
    val implements: UnimogImplementState = UnimogImplementState(),
    val snowcat: SnowcatControlState = SnowcatControlState(),
    val ignitionState: IgnitionState = IgnitionState.RUNNING,
    val eStop: Boolean = false,
)

data class RawFrameLog(
    val id: Long,
    val timestampMs: Long,
    val direction: FrameDirection,
    val payload: String,
)

enum class FrameDirection { TX, RX, SYS }

data class DiscoveredDevice(
    val name: String,
    val address: String,
    val rssiDbm: Int = -65,
    val isPaired: Boolean = false,
    val isBleCapable: Boolean = false,
)

enum class AlarmLevel { NONE, CAUTION, CRITICAL }

enum class AlarmCode {
    E_STOP,
    CRITICAL_BATTERY,
    LOW_BATTERY,
    MOTOR_OVERHEAT,
    ESC_OVERHEAT,
    WEAK_SIGNAL,
}

data class TelemetryAlarm(
    val code: AlarmCode,
    val level: AlarmLevel,
)

enum class GamepadType(val id: String, val label: String) {
    PS5("PS5", "PS5 DualSense"),
    XBOX("XBOX", "Xbox Series");

    companion object {
        fun fromId(id: String): GamepadType = if (id == "XBOX") XBOX else PS5
    }
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val showOnScreenJoysticks: Boolean = true,
    val simplifiedMode: Boolean = false,
    val gamepadType: GamepadType = GamepadType.PS5,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val activeVehicleId: Long = 1L,
    val onboardingCompleted: Boolean = false,
)

enum class GamepadControl(val id: String, val shortLabel: String, val isAxis: Boolean = false) {
    L_STICK_X("LX", "L-X", true),
    L_STICK_Y("LY", "L-Y", true),
    R_STICK_X("RX", "R-X", true),
    R_STICK_Y("RY", "R-Y", true),
    L2("L2", "L2", true),
    R2("R2", "R2", true),
    L1("L1", "L1", false),
    R1("R1", "R1", false),
    DPAD_UP("DU", "↑", false),
    DPAD_DOWN("DD", "↓", false),
    DPAD_LEFT("DL", "←", false),
    DPAD_RIGHT("DR", "→", false),
    CROSS("X", "✕", false),
    CIRCLE("O", "○", false),
    SQUARE("SQ", "□", false),
    TRIANGLE("TR", "△", false);

    fun symbolFor(type: GamepadType): String = if (type == GamepadType.XBOX) {
        when (this) {
            L1 -> "LB"
            R1 -> "RB"
            L2 -> "LT"
            R2 -> "RT"
            CROSS -> "A"
            CIRCLE -> "B"
            SQUARE -> "X"
            TRIANGLE -> "Y"
            else -> shortLabel
        }
    } else shortLabel

    fun nameFor(type: GamepadType): String = if (type == GamepadType.XBOX) {
        when (this) {
            L1 -> "LB Bumper"
            R1 -> "RB Bumper"
            L2 -> "LT Trigger"
            R2 -> "RT Trigger"
            CROSS -> "A Button"
            CIRCLE -> "B Button"
            SQUARE -> "X Button"
            TRIANGLE -> "Y Button"
            else -> name
        }
    } else when (this) {
        L1 -> "L1 Bumper"
        R1 -> "R1 Bumper"
        L2 -> "L2 Trigger"
        R2 -> "R2 Trigger"
        CROSS -> "Cross ✕"
        CIRCLE -> "Circle ○"
        SQUARE -> "Square □"
        TRIANGLE -> "Triangle △"
        else -> name
    }

    companion object {
        fun fromId(id: String): GamepadControl = entries.firstOrNull { it.id == id } ?: CROSS
    }
}

enum class GamepadAction(val id: String, val label: String, val isAxisAction: Boolean = false) {
    NONE("NONE", "—"),
    STEERING("STEER", "Steering", true),
    THROTTLE("THR", "Throttle", true),
    BRAKE("BRK", "Brake / Rev", true),
    BOOM("BOOM", "Boom / Tip Bed", true),
    STICK("STICK", "Stick / Blade Lift", true),
    BUCKET("BKT", "Bucket / Tilt", true),
    SLEW("SLEW", "Slew / Ramp", true),
    GEAR_UP("G_UP", "Gear +"),
    GEAR_DOWN("G_DN", "Gear −"),
    GEARBOX_TOGGLE("G_MODE", "AUTO / MANUAL"),
    PARKING_BRAKE("P_BRK", "Park Brake"),
    DIFF_LOCK("DIFF", "Diff Lock"),
    LIGHTS("LIGHTS", "Lights"),
    BEACON("BEACON", "Beacon"),
    HORN("HORN", "Horn"),
    WINCH_PTO("WINCH", "Winch / PTO"),
    PUMP_MODE("PUMP", "Pump Mode"),
    BED_UP("BED_UP", "Tip Bed ↑"),
    BED_DOWN("BED_DN", "Tip Bed ↓"),
    BLADE_PRESET("BLADE", "Blade Preset"),
    ESTOP("ESTOP", "E-STOP"),
    LAYER_L1("LYR_L1", "Hold: L1 Layer"),
    LAYER_R1("LYR_R1", "Hold: R1 Layer");

    companion object {
        fun fromId(id: String): GamepadAction = entries.firstOrNull { it.id == id } ?: NONE
    }
}

data class GamepadBinding(
    val layer: ControlLayer,
    val control: GamepadControl,
    val action: GamepadAction,
    val invert: Boolean = false,
    val deadzonePct: Int = 8,
    val expoPct: Int = 20,
)

data class GamepadConfig(
    val bindings: List<GamepadBinding> = defaultBindings(),
) {
    fun bindingFor(layer: ControlLayer, control: GamepadControl): GamepadBinding =
        bindings.firstOrNull { it.layer == layer && it.control == control }
            ?: GamepadBinding(layer, control, GamepadAction.NONE)

    fun withBinding(updated: GamepadBinding): GamepadConfig {
        val rest = bindings.filterNot { it.layer == updated.layer && it.control == updated.control }
        return copy(bindings = (rest + updated).sortedWith(compareBy({ it.layer.ordinal }, { it.control.ordinal })))
    }

    fun resetLayer(layer: ControlLayer): GamepadConfig {
        val kept = bindings.filterNot { it.layer == layer }
        val defaults = defaultBindings().filter { it.layer == layer }
        return copy(bindings = (kept + defaults).sortedWith(compareBy({ it.layer.ordinal }, { it.control.ordinal })))
    }

    companion object {
        fun defaultBindings(): List<GamepadBinding> = listOf(
            // STD layer — Driving & Essentials
            GamepadBinding(ControlLayer.STD, GamepadControl.L_STICK_X, GamepadAction.STEERING, deadzonePct = 6, expoPct = 25),
            GamepadBinding(ControlLayer.STD, GamepadControl.L_STICK_Y, GamepadAction.NONE),
            GamepadBinding(ControlLayer.STD, GamepadControl.R_STICK_X, GamepadAction.SLEW, deadzonePct = 8, expoPct = 20),
            GamepadBinding(ControlLayer.STD, GamepadControl.R_STICK_Y, GamepadAction.BOOM, deadzonePct = 8, expoPct = 30),
            GamepadBinding(ControlLayer.STD, GamepadControl.R2, GamepadAction.THROTTLE, deadzonePct = 4, expoPct = 15),
            GamepadBinding(ControlLayer.STD, GamepadControl.L2, GamepadAction.BRAKE, deadzonePct = 4, expoPct = 15),
            GamepadBinding(ControlLayer.STD, GamepadControl.L1, GamepadAction.LAYER_L1),
            GamepadBinding(ControlLayer.STD, GamepadControl.R1, GamepadAction.LAYER_R1),
            GamepadBinding(ControlLayer.STD, GamepadControl.DPAD_UP, GamepadAction.GEAR_UP),
            GamepadBinding(ControlLayer.STD, GamepadControl.DPAD_DOWN, GamepadAction.GEAR_DOWN),
            GamepadBinding(ControlLayer.STD, GamepadControl.DPAD_LEFT, GamepadAction.LIGHTS),
            GamepadBinding(ControlLayer.STD, GamepadControl.DPAD_RIGHT, GamepadAction.BEACON),
            GamepadBinding(ControlLayer.STD, GamepadControl.CROSS, GamepadAction.HORN),
            GamepadBinding(ControlLayer.STD, GamepadControl.CIRCLE, GamepadAction.PARKING_BRAKE),
            GamepadBinding(ControlLayer.STD, GamepadControl.SQUARE, GamepadAction.DIFF_LOCK),
            GamepadBinding(ControlLayer.STD, GamepadControl.TRIANGLE, GamepadAction.GEARBOX_TOGGLE),

            // L1 layer — Hydraulics / Excavator / Dump Body
            GamepadBinding(ControlLayer.L1, GamepadControl.L_STICK_X, GamepadAction.SLEW, deadzonePct = 8, expoPct = 25),
            GamepadBinding(ControlLayer.L1, GamepadControl.L_STICK_Y, GamepadAction.STICK, deadzonePct = 8, expoPct = 30),
            GamepadBinding(ControlLayer.L1, GamepadControl.R_STICK_X, GamepadAction.BUCKET, deadzonePct = 8, expoPct = 25),
            GamepadBinding(ControlLayer.L1, GamepadControl.R_STICK_Y, GamepadAction.BOOM, deadzonePct = 8, expoPct = 35),
            GamepadBinding(ControlLayer.L1, GamepadControl.R2, GamepadAction.THROTTLE, deadzonePct = 4, expoPct = 20),
            GamepadBinding(ControlLayer.L1, GamepadControl.L2, GamepadAction.BRAKE, deadzonePct = 4, expoPct = 20),
            GamepadBinding(ControlLayer.L1, GamepadControl.L1, GamepadAction.LAYER_L1),
            GamepadBinding(ControlLayer.L1, GamepadControl.R1, GamepadAction.LAYER_R1),
            GamepadBinding(ControlLayer.L1, GamepadControl.DPAD_UP, GamepadAction.BED_UP),
            GamepadBinding(ControlLayer.L1, GamepadControl.DPAD_DOWN, GamepadAction.BED_DOWN),
            GamepadBinding(ControlLayer.L1, GamepadControl.DPAD_LEFT, GamepadAction.PUMP_MODE),
            GamepadBinding(ControlLayer.L1, GamepadControl.DPAD_RIGHT, GamepadAction.WINCH_PTO),
            GamepadBinding(ControlLayer.L1, GamepadControl.CROSS, GamepadAction.PUMP_MODE),
            GamepadBinding(ControlLayer.L1, GamepadControl.CIRCLE, GamepadAction.ESTOP),
            GamepadBinding(ControlLayer.L1, GamepadControl.SQUARE, GamepadAction.WINCH_PTO),
            GamepadBinding(ControlLayer.L1, GamepadControl.TRIANGLE, GamepadAction.BEACON),

            // R1 layer — Snowcat / Aux / Lights
            GamepadBinding(ControlLayer.R1, GamepadControl.L_STICK_X, GamepadAction.STEERING, deadzonePct = 6, expoPct = 35),
            GamepadBinding(ControlLayer.R1, GamepadControl.L_STICK_Y, GamepadAction.STICK, deadzonePct = 8, expoPct = 30),
            GamepadBinding(ControlLayer.R1, GamepadControl.R_STICK_X, GamepadAction.BUCKET, deadzonePct = 8, expoPct = 25),
            GamepadBinding(ControlLayer.R1, GamepadControl.R_STICK_Y, GamepadAction.BOOM, deadzonePct = 8, expoPct = 30),
            GamepadBinding(ControlLayer.R1, GamepadControl.R2, GamepadAction.THROTTLE, deadzonePct = 4, expoPct = 25),
            GamepadBinding(ControlLayer.R1, GamepadControl.L2, GamepadAction.BRAKE, deadzonePct = 4, expoPct = 25),
            GamepadBinding(ControlLayer.R1, GamepadControl.L1, GamepadAction.LAYER_L1),
            GamepadBinding(ControlLayer.R1, GamepadControl.R1, GamepadAction.LAYER_R1),
            GamepadBinding(ControlLayer.R1, GamepadControl.DPAD_UP, GamepadAction.BED_UP),
            GamepadBinding(ControlLayer.R1, GamepadControl.DPAD_DOWN, GamepadAction.BED_DOWN),
            GamepadBinding(ControlLayer.R1, GamepadControl.DPAD_LEFT, GamepadAction.BLADE_PRESET),
            GamepadBinding(ControlLayer.R1, GamepadControl.DPAD_RIGHT, GamepadAction.DIFF_LOCK),
            GamepadBinding(ControlLayer.R1, GamepadControl.CROSS, GamepadAction.BLADE_PRESET),
            GamepadBinding(ControlLayer.R1, GamepadControl.CIRCLE, GamepadAction.ESTOP),
            GamepadBinding(ControlLayer.R1, GamepadControl.SQUARE, GamepadAction.LIGHTS),
            GamepadBinding(ControlLayer.R1, GamepadControl.TRIANGLE, GamepadAction.BEACON),
        )
    }
}

data class GamepadLiveState(
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val l2: Float = 0f,
    val r2: Float = 0f,
    val pressedControls: Set<GamepadControl> = emptySet(),
    val deviceName: String? = null,
)

enum class SmartPadAccent(val id: String) {
    GREEN("GREEN"),
    AMBER("AMBER"),
    CYAN("CYAN"),
    ORANGE("ORANGE"),
    RED("RED"),
    STEEL("STEEL");

    companion object {
        fun fromId(id: String): SmartPadAccent = entries.firstOrNull { it.id == id } ?: AMBER
    }
}

enum class SmartPadButtonId(
    val id: String,
    val defaultTab: Int,
    val defaultAccent: SmartPadAccent,
) {
    // Tab 0 — Road Lighting (authentic ISO lamp colors)
    POS_LIGHTS("pos", 0, SmartPadAccent.GREEN),
    LOW_BEAM("low", 0, SmartPadAccent.GREEN),
    HIGH_BEAM("high", 0, SmartPadAccent.CYAN),
    ROOF_BAR("roof", 0, SmartPadAccent.STEEL),
    FOG_LIGHTS("fog", 0, SmartPadAccent.STEEL),
    BEACON("beacon", 0, SmartPadAccent.AMBER),
    WORK_FRONT("work_f", 0, SmartPadAccent.STEEL),
    WORK_REAR("work_r", 0, SmartPadAccent.STEEL),
    LEFT_TURN("turn_l", 0, SmartPadAccent.AMBER),
    HAZARD("haz", 0, SmartPadAccent.RED),
    RIGHT_TURN("turn_r", 0, SmartPadAccent.AMBER),
    STOP_REV("stop", 0, SmartPadAccent.RED),

    // Tab 1 — Hydraulics / Body / Drivetrain
    BED_UP("bed_up", 1, SmartPadAccent.AMBER),
    BED_DOWN("bed_dn", 1, SmartPadAccent.AMBER),
    RAMP_UP("ramp_up", 1, SmartPadAccent.CYAN),
    RAMP_DOWN("ramp_dn", 1, SmartPadAccent.CYAN),
    PARK_BRAKE("pbrk", 1, SmartPadAccent.ORANGE),
    DIFF_LOCK("diff", 1, SmartPadAccent.GREEN),
    U_TURN("uturn", 1, SmartPadAccent.ORANGE),
    TRAILER_LEGS("legs", 1, SmartPadAccent.CYAN),
    PTO("pto", 1, SmartPadAccent.STEEL),
    WINCH("winch", 1, SmartPadAccent.STEEL),
    PUMP_PLUS("pump_p", 1, SmartPadAccent.AMBER),
    PUMP_MINUS("pump_m", 1, SmartPadAccent.ORANGE),

    // Tab 2 — Sound / Operating Modes
    ENGINE_START("eng_on", 2, SmartPadAccent.GREEN),
    ENGINE_STOP("eng_off", 2, SmartPadAccent.RED),
    HORN("horn", 2, SmartPadAccent.AMBER),
    AIR_HORN("air_horn", 2, SmartPadAccent.ORANGE),
    CB_RADIO("cb", 2, SmartPadAccent.CYAN),
    PUMP_MODE("pump_mode", 2, SmartPadAccent.AMBER),
    GEARBOX_MODE("gmode", 2, SmartPadAccent.GREEN),
    BLADE_PRESET("blade", 2, SmartPadAccent.CYAN),
    TRACK_MODE("tracks", 2, SmartPadAccent.STEEL),
    EXC_LAYOUT("exc", 2, SmartPadAccent.AMBER);

    companion object {
        fun fromId(id: String): SmartPadButtonId? = entries.firstOrNull { it.id == id }
    }
}

data class SmartPadButtonConfig(
    val id: SmartPadButtonId,
    val tab: Int = id.defaultTab,
    val enabled: Boolean = true,
    val customLabel: String = "",
    val accent: SmartPadAccent = id.defaultAccent,
    val order: Int = id.ordinal,
)

data class SmartPadConfig(
    val buttons: List<SmartPadButtonConfig> = defaultFor(ChassisType.DUMP_TRUCK).buttons,
    val fKeys: List<SmartPadButtonId> = defaultFKeysFor(ChassisType.UNIMOG),
) {
    fun buttonsForTab(tab: Int): List<SmartPadButtonConfig> =
        buttons.filter { it.enabled && it.tab == tab }.sortedBy { it.order }

    fun allSorted(): List<SmartPadButtonConfig> =
        buttons.sortedWith(compareBy({ it.tab }, { it.order }))

    fun updateButton(updated: SmartPadButtonConfig): SmartPadConfig =
        copy(buttons = buttons.map { if (it.id == updated.id) updated else it })

    fun toggleButton(id: SmartPadButtonId): SmartPadConfig =
        copy(buttons = buttons.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })

    fun updateFKey(slot: Int, id: SmartPadButtonId): SmartPadConfig {
        val normalized = normalizedFKeys(ChassisType.UNIMOG).toMutableList()
        normalized[slot.coerceIn(0, F_KEY_COUNT - 1)] = id
        return copy(fKeys = normalized)
    }

    fun normalizedFKeys(fallbackChassis: ChassisType = ChassisType.UNIMOG): List<SmartPadButtonId> {
        val defaults = defaultFKeysFor(fallbackChassis)
        return List(F_KEY_COUNT) { idx -> fKeys.getOrNull(idx) ?: defaults[idx] }
    }

    fun moveButtonInTab(id: SmartPadButtonId, delta: Int): SmartPadConfig {
        val target = buttons.firstOrNull { it.id == id } ?: return this
        val sameTab = buttons.filter { it.tab == target.tab }.sortedBy { it.order }.toMutableList()
        val idx = sameTab.indexOfFirst { it.id == id }
        val newIdx = (idx + delta).coerceIn(0, sameTab.lastIndex)
        if (idx == -1 || idx == newIdx) return this
        val item = sameTab.removeAt(idx)
        sameTab.add(newIdx, item)
        val reindexed = sameTab.mapIndexed { i, b -> b.copy(order = i) }.associateBy { it.id }
        return copy(buttons = buttons.map { reindexed[it.id] ?: it })
    }

    fun normalizeWithDefaults(fallbackChassis: ChassisType = ChassisType.UNIMOG): SmartPadConfig {
        val existing = buttons.associateBy { it.id }
        val merged = SmartPadButtonId.entries.mapIndexed { idx, id ->
            existing[id] ?: SmartPadButtonConfig(id = id, enabled = false, order = idx + 100)
        }
        return copy(
            buttons = merged,
            fKeys = normalizedFKeys(fallbackChassis),
        )
    }

    companion object {
        const val F_KEY_COUNT = 6

        fun defaultFKeysFor(chassis: ChassisType): List<SmartPadButtonId> = when (chassis) {
            ChassisType.SNOWCAT, ChassisType.TRACKED -> listOf(
                SmartPadButtonId.LOW_BEAM,
                SmartPadButtonId.BEACON,
                SmartPadButtonId.BLADE_PRESET,
                SmartPadButtonId.TRACK_MODE,
                SmartPadButtonId.WINCH,
                SmartPadButtonId.HORN,
            )
            else -> listOf(
                SmartPadButtonId.LOW_BEAM,
                SmartPadButtonId.BEACON,
                SmartPadButtonId.DIFF_LOCK,
                SmartPadButtonId.PTO,
                SmartPadButtonId.WINCH,
                SmartPadButtonId.HORN,
            )
        }

        private fun build(
            enabledIds: List<SmartPadButtonId>,
            fKeys: List<SmartPadButtonId> = defaultFKeysFor(ChassisType.UNIMOG),
        ): SmartPadConfig {
            val orderInTab = mutableMapOf<Int, Int>()
            val enabledSet = enabledIds.toSet()
            val list = SmartPadButtonId.entries.map { id ->
                val isEnabled = id in enabledSet
                val tabOrder = if (isEnabled) {
                    val idx = enabledIds.indexOf(id)
                    idx
                } else {
                    val cur = orderInTab.getOrDefault(id.defaultTab, 50)
                    orderInTab[id.defaultTab] = cur + 1
                    cur
                }
                SmartPadButtonConfig(
                    id = id,
                    tab = id.defaultTab,
                    enabled = isEnabled,
                    customLabel = "",
                    accent = id.defaultAccent,
                    order = tabOrder,
                )
            }
            return SmartPadConfig(list, fKeys)
        }

        fun defaultFor(chassis: ChassisType): SmartPadConfig = when (chassis) {
            ChassisType.EXCAVATOR -> build(
                listOf(
                    SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR, SmartPadButtonId.BEACON,
                    SmartPadButtonId.ROOF_BAR, SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HAZARD,
                    SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.DIFF_LOCK, SmartPadButtonId.PTO, SmartPadButtonId.WINCH,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.PUMP_MODE, SmartPadButtonId.EXC_LAYOUT, SmartPadButtonId.TRACK_MODE,
                )
            )
            ChassisType.LOADER -> build(
                listOf(
                    SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR, SmartPadButtonId.BEACON,
                    SmartPadButtonId.LOW_BEAM, SmartPadButtonId.ROOF_BAR, SmartPadButtonId.HAZARD,
                    SmartPadButtonId.LEFT_TURN, SmartPadButtonId.RIGHT_TURN,
                    SmartPadButtonId.BED_UP, SmartPadButtonId.BED_DOWN, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.DIFF_LOCK, SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS,
                    SmartPadButtonId.PTO,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.AIR_HORN, SmartPadButtonId.PUMP_MODE, SmartPadButtonId.GEARBOX_MODE,
                )
            )
            ChassisType.DUMP_TRUCK, ChassisType.ARTICULATED_HAULER, ChassisType.TRUCK, ChassisType.TRUCK_TRAILER -> build(
                listOf(
                    SmartPadButtonId.LEFT_TURN, SmartPadButtonId.HAZARD, SmartPadButtonId.RIGHT_TURN,
                    SmartPadButtonId.POS_LIGHTS, SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HIGH_BEAM,
                    SmartPadButtonId.FOG_LIGHTS, SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR,
                    SmartPadButtonId.BEACON, SmartPadButtonId.ROOF_BAR, SmartPadButtonId.STOP_REV,
                    SmartPadButtonId.BED_UP, SmartPadButtonId.BED_DOWN, SmartPadButtonId.RAMP_UP,
                    SmartPadButtonId.RAMP_DOWN, SmartPadButtonId.PARK_BRAKE, SmartPadButtonId.DIFF_LOCK,
                    SmartPadButtonId.U_TURN, SmartPadButtonId.TRAILER_LEGS, SmartPadButtonId.PTO,
                    SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.AIR_HORN, SmartPadButtonId.CB_RADIO, SmartPadButtonId.PUMP_MODE,
                    SmartPadButtonId.GEARBOX_MODE,
                )
            )
            ChassisType.UNIMOG -> build(
                listOf(
                    SmartPadButtonId.LEFT_TURN, SmartPadButtonId.HAZARD, SmartPadButtonId.RIGHT_TURN,
                    SmartPadButtonId.POS_LIGHTS, SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HIGH_BEAM,
                    SmartPadButtonId.ROOF_BAR, SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR,
                    SmartPadButtonId.BEACON, SmartPadButtonId.STOP_REV, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.WINCH, SmartPadButtonId.DIFF_LOCK, SmartPadButtonId.PTO,
                    SmartPadButtonId.U_TURN, SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP,
                    SmartPadButtonId.HORN, SmartPadButtonId.AIR_HORN, SmartPadButtonId.GEARBOX_MODE,
                )
            )
            ChassisType.TRACTOR -> build(
                listOf(
                    SmartPadButtonId.LEFT_TURN, SmartPadButtonId.HAZARD, SmartPadButtonId.RIGHT_TURN,
                    SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HIGH_BEAM, SmartPadButtonId.WORK_FRONT,
                    SmartPadButtonId.WORK_REAR, SmartPadButtonId.BEACON, SmartPadButtonId.ROOF_BAR,
                    SmartPadButtonId.PTO, SmartPadButtonId.DIFF_LOCK, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.WINCH, SmartPadButtonId.BED_UP, SmartPadButtonId.BED_DOWN,
                    SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.AIR_HORN, SmartPadButtonId.PUMP_MODE, SmartPadButtonId.GEARBOX_MODE,
                )
            )
            ChassisType.FORKLIFT -> build(
                listOf(
                    SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR, SmartPadButtonId.BEACON,
                    SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HAZARD, SmartPadButtonId.STOP_REV,
                    SmartPadButtonId.BED_UP, SmartPadButtonId.BED_DOWN, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.PUMP_MODE,
                )
            )
            ChassisType.SNOWCAT, ChassisType.TRACKED -> build(
                listOf(
                    SmartPadButtonId.WORK_FRONT, SmartPadButtonId.WORK_REAR, SmartPadButtonId.ROOF_BAR,
                    SmartPadButtonId.BEACON, SmartPadButtonId.FOG_LIGHTS, SmartPadButtonId.LOW_BEAM,
                    SmartPadButtonId.HAZARD,
                    SmartPadButtonId.WINCH, SmartPadButtonId.PUMP_PLUS, SmartPadButtonId.PUMP_MINUS,
                    SmartPadButtonId.PARK_BRAKE, SmartPadButtonId.PTO, SmartPadButtonId.U_TURN,
                    SmartPadButtonId.BED_UP, SmartPadButtonId.BED_DOWN,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.BLADE_PRESET, SmartPadButtonId.TRACK_MODE, SmartPadButtonId.PUMP_MODE,
                    SmartPadButtonId.GEARBOX_MODE,
                ),
                fKeys = defaultFKeysFor(ChassisType.SNOWCAT),
            )
            ChassisType.CRAWLER, ChassisType.BUGGY, ChassisType.ROVER -> build(
                listOf(
                    SmartPadButtonId.LOW_BEAM, SmartPadButtonId.HIGH_BEAM, SmartPadButtonId.ROOF_BAR,
                    SmartPadButtonId.WORK_FRONT, SmartPadButtonId.HAZARD, SmartPadButtonId.BEACON,
                    SmartPadButtonId.DIFF_LOCK, SmartPadButtonId.WINCH, SmartPadButtonId.PARK_BRAKE,
                    SmartPadButtonId.U_TURN,
                    SmartPadButtonId.ENGINE_START, SmartPadButtonId.ENGINE_STOP, SmartPadButtonId.HORN,
                    SmartPadButtonId.GEARBOX_MODE,
                )
            )
        }
    }
}

data class ChassisPreset(
    val chassisType: ChassisType,
    val cellCount: Int,
    val lowVoltAlert: Float,
    val criticalVoltAlert: Float,
    val maxMotorTempC: Float,
    val throttleLimitPct: Int,
    val gearboxMode: GearboxMode,
    val enabledSensors: Set<TelemetrySensor>,
    val channels: List<ChannelConfig>,
    val gamepadConfig: GamepadConfig,
    val smartPadConfig: SmartPadConfig,
) {
    companion object {
        fun forChassis(type: ChassisType): ChassisPreset {
            val baseChannels = ChannelConfig.defaultChannels()
            val baseGamepad = GamepadConfig()
            return when (type) {
                ChassisType.EXCAVATOR -> ChassisPreset(
                    chassisType = type,
                    cellCount = 4,
                    lowVoltAlert = 14.2f,
                    criticalVoltAlert = 13.4f,
                    maxMotorTempC = 75f,
                    throttleLimitPct = 70,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            1 -> it.copy(name = "Left Track")
                            2 -> it.copy(name = "Right Track")
                            5 -> it.copy(name = "Boom", rampMs = 340, pumpDemandPct = 85)
                            6 -> it.copy(name = "Stick", rampMs = 300, pumpDemandPct = 80)
                            7 -> it.copy(name = "Bucket", rampMs = 260, pumpDemandPct = 75)
                            8 -> it.copy(name = "Slew Turret", rampMs = 280, pumpDemandPct = 60)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.L_STICK_X, GamepadAction.SLEW, deadzonePct = 8, expoPct = 25))
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.L_STICK_Y, GamepadAction.STICK, deadzonePct = 8, expoPct = 30))
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.R_STICK_X, GamepadAction.BUCKET, deadzonePct = 8, expoPct = 25))
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.R_STICK_Y, GamepadAction.BOOM, deadzonePct = 8, expoPct = 35)),
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.LOADER -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 80,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            1 -> it.copy(name = "Artic. Steering")
                            5 -> it.copy(name = "Boom Lift", rampMs = 300, pumpDemandPct = 80)
                            6 -> it.copy(name = "Bucket Tilt", rampMs = 260, pumpDemandPct = 75)
                            7 -> it.copy(name = "Aux Hyd.", rampMs = 250, pumpDemandPct = 60)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.DUMP_TRUCK -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 85,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            5 -> it.copy(name = "Tip Bed", rampMs = 360, pumpDemandPct = 85)
                            6 -> it.copy(name = "Rear Ramp", rampMs = 280, pumpDemandPct = 60)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.TRUCK -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 90,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels,
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.TRUCK_TRAILER -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 80,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            5 -> it.copy(name = "Fifth Wheel", rampMs = 300, pumpDemandPct = 65)
                            6 -> it.copy(name = "Trailer Ramps", rampMs = 320, pumpDemandPct = 70)
                            8 -> it.copy(name = "Trailer Legs", rampMs = 280, pumpDemandPct = 60)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.UNIMOG -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 9.9f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 80,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = MogKitPresets.channelsFor(MogKitVariant.FLATBED_6X6),
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.ARTICULATED_HAULER -> ChassisPreset(
                    chassisType = type,
                    cellCount = 4,
                    lowVoltAlert = 14.2f,
                    criticalVoltAlert = 13.4f,
                    maxMotorTempC = 75f,
                    throttleLimitPct = 80,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            1 -> it.copy(name = "Artic. Steering")
                            5 -> it.copy(name = "Dump Body", rampMs = 360, pumpDemandPct = 90)
                            6 -> it.copy(name = "Tailgate", rampMs = 260, pumpDemandPct = 60)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.TRACTOR -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 75,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            5 -> it.copy(name = "Rear Hitch", rampMs = 300, pumpDemandPct = 75)
                            6 -> it.copy(name = "Front Hitch", rampMs = 280, pumpDemandPct = 65)
                            11 -> it.copy(name = "PTO Drive")
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.FORKLIFT -> ChassisPreset(
                    chassisType = type,
                    cellCount = 2,
                    lowVoltAlert = 7.1f,
                    criticalVoltAlert = 6.6f,
                    maxMotorTempC = 68f,
                    throttleLimitPct = 55,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            5 -> it.copy(name = "Mast Lift", rampMs = 260, pumpDemandPct = 75)
                            6 -> it.copy(name = "Mast Tilt", rampMs = 220, pumpDemandPct = 65)
                            7 -> it.copy(name = "Side Shift", rampMs = 200, pumpDemandPct = 55)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.R_STICK_Y, GamepadAction.BOOM, deadzonePct = 8, expoPct = 30)),
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.SNOWCAT -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.8f,
                    criticalVoltAlert = 10.1f,
                    maxMotorTempC = 68f,
                    throttleLimitPct = 75,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels.map {
                        when (it.channel) {
                            1 -> it.copy(name = "Left Track")
                            2 -> it.copy(name = "Right Track")
                            5 -> it.copy(name = "Blade Lift", rampMs = 240, pumpDemandPct = 70)
                            6 -> it.copy(name = "Blade Tilt", rampMs = 220, pumpDemandPct = 65)
                            7 -> it.copy(name = "Blade Angle", rampMs = 220, pumpDemandPct = 65)
                            8 -> it.copy(name = "Rear Tiller", rampMs = 300, pumpDemandPct = 80)
                            else -> it
                        }
                    },
                    gamepadConfig = baseGamepad
                        .withBinding(GamepadBinding(ControlLayer.STD, GamepadControl.SQUARE, GamepadAction.BLADE_PRESET)),
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.TRACKED -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 70f,
                    throttleLimitPct = 75,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels,
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.CRAWLER -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.6f,
                    criticalVoltAlert = 10.0f,
                    maxMotorTempC = 72f,
                    throttleLimitPct = 80,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels,
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.BUGGY -> ChassisPreset(
                    chassisType = type,
                    cellCount = 3,
                    lowVoltAlert = 10.5f,
                    criticalVoltAlert = 9.9f,
                    maxMotorTempC = 78f,
                    throttleLimitPct = 100,
                    gearboxMode = GearboxMode.AUTO,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels,
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
                ChassisType.ROVER -> ChassisPreset(
                    chassisType = type,
                    cellCount = 2,
                    lowVoltAlert = 7.1f,
                    criticalVoltAlert = 6.6f,
                    maxMotorTempC = 65f,
                    throttleLimitPct = 70,
                    gearboxMode = GearboxMode.MANUAL,
                    enabledSensors = TelemetrySensor.defaultFor(type),
                    channels = baseChannels,
                    gamepadConfig = baseGamepad,
                    smartPadConfig = SmartPadConfig.defaultFor(type),
                )
            }
        }
    }
}

data class VehicleProfile(
    val id: Long = 0,
    val name: String,
    val chassisType: ChassisType,
    val protocol: TransportProtocol,
    val endpoint: String,
    val port: Int,
    val cellCount: Int,
    val batteryCapacityMah: Int = 5000,
    val lowVoltAlert: Float,
    val criticalVoltAlert: Float,
    val maxMotorTempC: Float,
    val throttleLimitPct: Int,
    val steeringTrim: Float,
    val gearboxMode: GearboxMode = GearboxMode.AUTO,
    val enabledSensors: Set<TelemetrySensor> = TelemetrySensor.defaultFor(chassisType),
    val channels: List<ChannelConfig> = ChannelConfig.defaultChannels(),
    val gamepadConfig: GamepadConfig = GamepadConfig(),
    val smartPadConfig: SmartPadConfig = SmartPadConfig.defaultFor(chassisType),
    val customImagePath: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class TelemetrySession(
    val id: Long = 0,
    val vehicleId: Long,
    val vehicleName: String,
    val protocolId: String,
    val isBenchTest: Boolean,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val sampleCount: Int,
    val peakSpeedKmh: Float,
    val minVoltageV: Float,
    val peakMotorTempC: Float,
    val minRssiDbm: Int,
    val notes: String = "",
)

data class TelemetrySample(
    val id: Long = 0,
    val sessionId: Long,
    val offsetMs: Long,
    val speedKmh: Float,
    val voltageV: Float,
    val currentA: Float,
    val motorTempC: Float,
    val escTempC: Float,
    val rssiDbm: Int,
    val pitchDeg: Float,
    val rollDeg: Float,
    val headingDeg: Float,
    val throttleCmd: Float,
    val steeringCmd: Float,
)
