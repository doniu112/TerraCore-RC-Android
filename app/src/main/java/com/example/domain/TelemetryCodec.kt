package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

object TelemetryCodec {

    private const val MAX_FRAME_JSON_CHARS = 32_768
    private const val MAX_CONFIG_IMPORT_CHARS = 262_144
    private const val MAX_CHANNELS = 24
    private const val MAX_ARRAY_ITEMS = 64
    private const val MAX_NAME_CHARS = 64
    private const val MAX_CHANNEL_NAME_CHARS = 32
    private const val MAX_ENDPOINT_CHARS = 128
    private const val MAX_LABEL_CHARS = 24

    private fun Double.finiteFloatOr(fallback: Float): Float {
        val f = toFloat()
        return if (f.isFinite()) f else fallback
    }

    fun estimateLipoPercent(voltageV: Float, cellCount: Int): Int {
        if (cellCount <= 0 || !voltageV.isFinite() || voltageV <= 0f) return 0
        val cellV = voltageV / cellCount.toFloat()
        val pct = ((cellV - 3.30f) / (4.20f - 3.30f)) * 100f
        return pct.roundToInt().coerceIn(0, 100)
    }

    fun parsePacket(raw: String, cellCount: Int, nowMs: Long = System.currentTimeMillis()): TelemetryPacket? {
        if (raw.length > MAX_FRAME_JSON_CHARS) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        return try {
            val json = JSONObject(trimmed)
            val spd = json.optDouble("spd", json.optDouble("speed", 0.0)).finiteFloatOr(0f).coerceIn(0f, 180f)
            val v = json.optDouble("v", json.optDouble("volt", 0.0)).finiteFloatOr(0f).coerceIn(0f, 60f)
            val a = json.optDouble("a", json.optDouble("amp", 0.0)).finiteFloatOr(0f).coerceIn(0f, 300f)
            val mah = json.optDouble("mah", 0.0).finiteFloatOr(0f).coerceIn(0f, 50000f)
            val tmp = json.optDouble("tmp", json.optDouble("motor", 0.0)).finiteFloatOr(0f).coerceIn(-20f, 200f)
            val esc = json.optDouble("esc", tmp.toDouble()).finiteFloatOr(tmp).coerceIn(-20f, 200f)
            val oil = json.optDouble("oil", tmp.toDouble()).finiteFloatOr(tmp).coerceIn(-20f, 200f)
            val bar = json.optDouble("bar", 0.0).finiteFloatOr(0f).coerceIn(0f, 120f)
            val rpm = json.optInt("rpm", 0).coerceIn(0, 60000)
            val steerA = json.optDouble("sa", 0.0).finiteFloatOr(0f).coerceIn(-60f, 60f)
            val bedA = json.optDouble("bed", 0.0).finiteFloatOr(0f).coerceIn(0f, 75f)
            val hours = json.optDouble("hrs", 12.4).finiteFloatOr(12.4f).coerceIn(0f, 99999f)
            val rssi = json.optInt("rssi", -60).coerceIn(-120, -10)
            val pit = json.optDouble("pit", json.optDouble("pitch", 0.0)).finiteFloatOr(0f).coerceIn(-90f, 90f)
            val rol = json.optDouble("rol", json.optDouble("roll", 0.0)).finiteFloatOr(0f).coerceIn(-90f, 90f)
            val hdg = ((json.optDouble("hdg", json.optDouble("heading", 0.0)).finiteFloatOr(0f) % 360f) + 360f) % 360f
            val pct = if (json.has("bat")) {
                json.optInt("bat", estimateLipoPercent(v, cellCount)).coerceIn(0, 100)
            } else {
                estimateLipoPercent(v, cellCount)
            }
            TelemetryPacket(
                timestampMs = nowMs,
                speedKmh = spd,
                voltageV = v,
                currentA = a,
                usedMah = mah,
                motorTempC = tmp,
                escTempC = esc,
                oilTempC = oil,
                hydPressureBar = bar,
                rpm = rpm,
                steerAngleDeg = steerA,
                bedAngleDeg = bedA,
                engineHours = hours,
                rssiDbm = rssi,
                pitchDeg = pit,
                rollDeg = rol,
                headingDeg = hdg,
                batteryPct = pct,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeCommand(cmd: ControlCommand): String {
        val thr = String.format(Locale.US, "%.2f", cmd.throttle.coerceIn(-1f, 1f))
        val str = String.format(Locale.US, "%.2f", cmd.steering.coerceIn(-1f, 1f))
        val rstr = String.format(Locale.US, "%.2f", cmd.rearSteering.coerceIn(-1f, 1f))
        val boom = String.format(Locale.US, "%.2f", cmd.boomAxis.coerceIn(-1f, 1f))
        val a = cmd.aux
        val imp = cmd.implements
        val cat = cmd.snowcat
        val estop = if (cmd.eStop) 1 else 0
        val impJson = """{"plow":${b(imp.plowMounted)},"ph":${imp.plowHeightPct.coerceIn(0, 100)},"pa":${imp.plowAngleDeg.coerceIn(-30, 30)},"pflt":${b(imp.plowFloat)},"pmod":"${cmd.bladePreset.id}","spr":${b(imp.spreaderActive)},"srate":${imp.spreaderRatePct.coerceIn(0, 100)},"swid":${imp.spreaderWidthPct.coerceIn(0, 100)},"brn":${b(imp.brineSpray)},"swp":${b(imp.sweeperActive)},"sspd":${imp.sweeperSpeedPct.coerceIn(0, 100)},"sdn":${b(imp.sweeperLowered)},"crn":${b(imp.craneActive)},"cbm":${imp.craneBoomPct.coerceIn(0, 100)}}"""
        val catJson = """{"prof":"${cat.profile.id}","tlr":${b(cat.tillerActive)},"trpm":${cat.tillerRpmPct.coerceIn(0, 100)},"tprs":${cat.tillerPressurePct.coerceIn(0, 100)},"tdn":${b(cat.tillerLowered)},"slpt":${b(cat.slopeTracer)},"autot":${b(cat.autoTracer)},"wauto":${b(cat.winchAuto)},"wtens":${cat.winchTensionPct.coerceIn(0, 100)},"bh":${cat.bladeHeightPct.coerceIn(0, 100)},"btilt":${cat.bladeTiltDeg.coerceIn(-30, 30)}}"""
        return """{"thr":$thr,"str":$str,"rstr":$rstr,"boom":$boom,"gear":${cmd.gear},"gmode":"${cmd.gearboxMode.id}","dnr":"${cmd.direction.id}","pump":"${cmd.pumpMode.id}","plvl":${cmd.pumpLevelPct},"ign":"${cmd.ignitionState.id}","eng":${b(a.engineRunning)},"aux":{"lights":${b(a.lights || a.lowBeam)},"pos":${b(a.posLights)},"high":${b(a.highBeam)},"beacon":${b(a.beacon)},"haz":${b(a.hazard)},"lturn":${b(a.leftTurn)},"rturn":${b(a.rightTurn)},"diff":${b(a.diffLock)},"pbrk":${b(a.parkingBrake)},"pto":${b(a.ptoActive)},"winch":${b(a.winch)},"bed":${if (a.bedUp) 1 else if (a.bedDown) -1 else 0},"ramp":${if (a.rampUp) 1 else if (a.rampDown) -1 else 0},"horn":${b(a.hornActive || a.airHornActive)}},"imp":$impJson,"cat":$catJson,"estop":$estop}"""
    }

    fun encodeChannelConfig(ch: ChannelConfig): String =
        """{"cfg":"ch","ch":${ch.channel},"mode":"${ch.mode.id}","min":${ch.minUs},"mid":${ch.neutralUs},"max":${ch.maxUs},"db":${ch.deadbandPct},"expo":${ch.expoPct},"rev":${b(ch.reverse)},"ramp":${ch.rampMs},"pdem":${ch.pumpDemandPct}}"""

    fun encodeConfigRequest(): String = """{"cmd":"get_cfg"}"""

    sealed class ReceiverConfigPayload {
        data class FullModel(val profile: VehicleProfile) : ReceiverConfigPayload()
        data class SingleChannel(val channel: ChannelConfig) : ReceiverConfigPayload()
    }

    fun parseReceiverConfig(raw: String): ReceiverConfigPayload? {
        if (raw.length > MAX_FRAME_JSON_CHARS) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        return try {
            val root = JSONObject(trimmed)
            val cfgTag = root.optString("cfg", "").lowercase(Locale.US)
            val typeTag = root.optString("type", "").lowercase(Locale.US)
            val schemaTag = root.optString("schema", "").lowercase(Locale.US)

            if (cfgTag == "ch") {
                parseChannelObject(root)?.let { return ReceiverConfigPayload.SingleChannel(it) }
                return null
            }

            val payloadObj = when {
                root.has("data") && root.optJSONObject("data") != null &&
                    (cfgTag == "model" || cfgTag == "full" || typeTag == "model_cfg") ->
                    root.getJSONObject("data")
                cfgTag == "model" || cfgTag == "full" ||
                    typeTag == "model_cfg" ||
                    schemaTag == "terracore_model_v1" ||
                    root.has("channelsJson") ||
                    root.has("smartPadConfigJson") ||
                    root.has("gamepadConfigJson") ||
                    root.has("chassisType") ||
                    (root.has("channels") && root.optJSONArray("channels") != null) ->
                    root
                else -> return null
            }

            val profile = decodeVehicleProfileObject(payloadObj) ?: return null
            ReceiverConfigPayload.FullModel(profile)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseChannelObject(o: JSONObject): ChannelConfig? {
        val ch = o.optInt("ch", -1)
        if (ch !in 1..12) return null
        val revRaw = o.opt("rev")
        val reverse = when (revRaw) {
            is Boolean -> revRaw
            is Number -> revRaw.toInt() != 0
            is String -> revRaw == "1" || revRaw.equals("true", ignoreCase = true)
            else -> false
        }
        return ChannelConfig(
            channel = ch,
            name = o.optString("n", o.optString("name", "CH $ch")).trim().take(MAX_CHANNEL_NAME_CHARS).ifBlank { "CH $ch" },
            mode = ChannelMode.fromId(o.optString("mode", o.optString("m", ChannelMode.PROPORTIONAL.id))),
            minUs = o.optInt("min", 1100).coerceIn(800, 2200),
            neutralUs = o.optInt("mid", 1500).coerceIn(800, 2200),
            maxUs = o.optInt("max", 1900).coerceIn(800, 2200),
            deadbandPct = o.optInt("db", 5).coerceIn(0, 30),
            expoPct = o.optInt("expo", o.optInt("ex", 20)).coerceIn(0, 90),
            reverse = reverse,
            rampMs = o.optInt("ramp", o.optInt("rmp", 250)).coerceIn(0, 5000),
            pumpDemandPct = o.optInt("pdem", o.optInt("pd", 50)).coerceIn(0, 100),
        )
    }

    fun parseReceiverIdentity(raw: String): String? {
        if (raw.length > MAX_FRAME_JSON_CHARS) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        return try {
            val json = JSONObject(trimmed)
            val id = json.optString("rx_id", "")
                .ifBlank { json.optString("model", "") }
                .ifBlank { json.optString("rx", "") }
                .trim()
                .take(MAX_NAME_CHARS)
            id.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun findMatchingVehicle(
        vehicles: List<VehicleProfile>,
        protocol: TransportProtocol,
        endpoint: String,
        port: Int = 0,
    ): VehicleProfile? {
        val cleanEndpoint = endpoint.trim()
        if (cleanEndpoint.isEmpty() || vehicles.isEmpty()) return null
        vehicles.firstOrNull { v ->
            v.endpoint.trim().equals(cleanEndpoint, ignoreCase = true) &&
                v.protocol == protocol &&
                (protocol.isBluetooth || port <= 0 || v.port == port)
        }?.let { return it }
        vehicles.firstOrNull { v ->
            v.endpoint.trim().equals(cleanEndpoint, ignoreCase = true) && v.protocol == protocol
        }?.let { return it }
        return vehicles.firstOrNull { v ->
            v.endpoint.trim().equals(cleanEndpoint, ignoreCase = true) &&
                v.protocol.isBluetooth == protocol.isBluetooth
        }
    }

    fun findMatchingVehicleByIdentity(
        vehicles: List<VehicleProfile>,
        identity: String,
    ): VehicleProfile? {
        val clean = identity.trim()
        if (clean.isEmpty() || vehicles.isEmpty()) return null
        return vehicles.firstOrNull { it.name.trim().equals(clean, ignoreCase = true) }
            ?: vehicles.firstOrNull { it.endpoint.trim().equals(clean, ignoreCase = true) }
            ?: vehicles.firstOrNull { it.name.trim().contains(clean, ignoreCase = true) }
    }

    fun encodeVehicleProfileJson(v: VehicleProfile): String {
        val root = JSONObject()
        root.put("schema", "terracore_model_v1")
        root.put("name", v.name)
        root.put("chassisType", v.chassisType.id)
        root.put("protocol", v.protocol.id)
        root.put("endpoint", v.endpoint)
        root.put("port", v.port)
        root.put("cellCount", v.cellCount)
        root.put("batteryCapacityMah", v.batteryCapacityMah.coerceIn(500, 25000))
        root.put("lowVoltAlert", v.lowVoltAlert.toDouble())
        root.put("criticalVoltAlert", v.criticalVoltAlert.toDouble())
        root.put("maxMotorTempC", v.maxMotorTempC.toDouble())
        root.put("throttleLimitPct", v.throttleLimitPct)
        root.put("steeringTrim", v.steeringTrim.toDouble())
        root.put("gearboxMode", v.gearboxMode.id)
        root.put("enabledSensorsCsv", serializeSensors(v.enabledSensors))
        root.put("channelsJson", serializeChannels(v.channels))
        root.put("gamepadConfigJson", serializeGamepadConfig(v.gamepadConfig))
        root.put("smartPadConfigJson", serializeSmartPadConfig(v.smartPadConfig))
        if (v.customImagePath.startsWith("preset:")) {
            root.put("imagePreset", v.customImagePath)
        }
        return root.toString(2)
    }

    fun decodeVehicleProfileJson(raw: String): VehicleProfile? {
        if (raw.length > MAX_CONFIG_IMPORT_CHARS) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        return try {
            decodeVehicleProfileObject(JSONObject(trimmed))
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeVehicleProfileObject(root: JSONObject): VehicleProfile? {
        val chassisRaw = root.optString("chassisType", "")
        val name = root.optString("name", root.optString("rx_id", root.optString("model", ""))).trim().take(MAX_NAME_CHARS)
        val hasChannelsArray = root.has("channels") && root.optJSONArray("channels") != null
        val hasConfigPayload = root.has("channelsJson") || hasChannelsArray ||
            root.has("smartPadConfigJson") || root.has("gamepadConfigJson") ||
            root.has("cellCount") || root.has("throttleLimitPct") || root.has("gearboxMode")
        if (chassisRaw.isBlank() && name.isBlank() && !hasConfigPayload) return null
        val chassis = ChassisType.fromId(chassisRaw.ifBlank { ChassisType.DUMP_TRUCK.id })
        val preset = ChassisPreset.forChassis(chassis)
        val protocol = TransportProtocol.fromId(root.optString("protocol", TransportProtocol.WIFI_WS.id))
        val cells = root.optInt("cellCount", preset.cellCount).coerceIn(1, 6)
        val port = root.optInt("port", protocol.defaultPort).let { p ->
            if (protocol.isBluetooth) 0 else p.coerceIn(1, 65535)
        }
        val imgPreset = root.optString("imagePreset", "").trim().take(32).takeIf { it.startsWith("preset:") } ?: ""
        val channels = when {
            hasChannelsArray -> {
                val arr = root.getJSONArray("channels")
                val parsed = mutableListOf<ChannelConfig>()
                val limit = minOf(arr.length(), MAX_CHANNELS)
                for (i in 0 until limit) {
                    arr.optJSONObject(i)?.let { obj -> parseChannelObject(obj)?.let(parsed::add) }
                }
                if (parsed.isEmpty()) preset.channels else mergeChannels(preset.channels, parsed)
            }
            root.optString("channelsJson", "").isNotBlank() ->
                deserializeChannels(root.optString("channelsJson", ""))
            else -> preset.channels
        }
        val defaultLowVolt = cells * 3.55f
        val defaultCritVolt = cells * 3.30f
        return VehicleProfile(
            id = 0L,
            name = name.ifBlank { chassis.id },
            chassisType = chassis,
            protocol = protocol,
            endpoint = root.optString("endpoint", "").trim().take(MAX_ENDPOINT_CHARS),
            port = port,
            cellCount = cells,
            batteryCapacityMah = root.optInt("batteryCapacityMah", 5000).coerceIn(500, 25000),
            lowVoltAlert = root.optDouble("lowVoltAlert", defaultLowVolt.toDouble()).finiteFloatOr(defaultLowVolt).coerceIn(0f, 35f),
            criticalVoltAlert = root.optDouble("criticalVoltAlert", defaultCritVolt.toDouble()).finiteFloatOr(defaultCritVolt).coerceIn(0f, 35f),
            maxMotorTempC = root.optDouble("maxMotorTempC", preset.maxMotorTempC.toDouble()).finiteFloatOr(preset.maxMotorTempC).coerceIn(20f, 180f),
            throttleLimitPct = root.optInt("throttleLimitPct", preset.throttleLimitPct).coerceIn(25, 100),
            steeringTrim = root.optDouble("steeringTrim", 0.0).finiteFloatOr(0f).coerceIn(-0.4f, 0.4f),
            gearboxMode = GearboxMode.fromId(root.optString("gearboxMode", preset.gearboxMode.id)),
            enabledSensors = deserializeSensors(root.optString("enabledSensorsCsv", ""), chassis),
            channels = channels,
            gamepadConfig = if (root.optString("gamepadConfigJson", "").isNotBlank()) {
                deserializeGamepadConfig(root.optString("gamepadConfigJson", ""))
            } else {
                preset.gamepadConfig
            },
            smartPadConfig = deserializeSmartPadConfig(root.optString("smartPadConfigJson", ""), chassis),
            customImagePath = imgPreset,
            createdAtMs = System.currentTimeMillis(),
        )
    }

    private fun mergeChannels(base: List<ChannelConfig>, overrides: List<ChannelConfig>): List<ChannelConfig> {
        val byCh = base.associateBy { it.channel }.toMutableMap()
        overrides.forEach { byCh[it.channel] = it }
        return byCh.values.sortedBy { it.channel }
    }

    fun valueToPwmUs(value: Float, cfg: ChannelConfig): Int {
        val norm = (if (cfg.reverse) -value else value).coerceIn(-1f, 1f)
        val absNorm = kotlin.math.abs(norm)
        val db = (cfg.deadbandPct / 100f).coerceIn(0f, 0.3f)
        if (absNorm <= db) return cfg.neutralUs
        val rescaled = ((absNorm - db) / (1f - db)).coerceIn(0f, 1f)
        val expo = (cfg.expoPct / 100f).coerceIn(0f, 0.9f)
        val shaped = rescaled * (1f - expo) + (rescaled * rescaled * rescaled) * expo
        val signed = if (norm >= 0f) shaped else -shaped
        val out = if (signed >= 0f) {
            cfg.neutralUs + signed * (cfg.maxUs - cfg.neutralUs)
        } else {
            cfg.neutralUs + signed * (cfg.neutralUs - cfg.minUs)
        }
        return out.roundToInt().coerceIn(800, 2200)
    }

    fun serializeSensors(sensors: Set<TelemetrySensor>): String =
        sensors.joinToString(",") { it.id }

    fun deserializeSensors(raw: String, fallbackChassis: ChassisType): Set<TelemetrySensor> {
        if (raw.isBlank()) return TelemetrySensor.defaultFor(fallbackChassis)
        val ids = raw.split(",").map { it.trim() }.toSet()
        val parsed = TelemetrySensor.entries.filter { it.id in ids }.toSet()
        return parsed.ifEmpty { TelemetrySensor.defaultFor(fallbackChassis) }
    }

    fun serializeChannels(channels: List<ChannelConfig>): String {
        val arr = JSONArray()
        channels.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("ch", c.channel)
                    put("n", c.name)
                    put("m", c.mode.id)
                    put("min", c.minUs)
                    put("mid", c.neutralUs)
                    put("max", c.maxUs)
                    put("db", c.deadbandPct)
                    put("ex", c.expoPct)
                    put("rev", c.reverse)
                    put("rmp", c.rampMs)
                    put("pd", c.pumpDemandPct)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeChannels(raw: String): List<ChannelConfig> {
        if (raw.isBlank()) return ChannelConfig.defaultChannels()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChannelConfig>()
            val limit = minOf(arr.length(), MAX_CHANNELS)
            for (i in 0 until limit) {
                val o = arr.getJSONObject(i)
                list.add(
                    ChannelConfig(
                        channel = o.optInt("ch", i + 1).coerceIn(1, 12),
                        name = o.optString("n", "CH ${i + 1}").take(MAX_CHANNEL_NAME_CHARS),
                        mode = ChannelMode.fromId(o.optString("m", ChannelMode.PROPORTIONAL.id)),
                        minUs = o.optInt("min", 1100).coerceIn(800, 2200),
                        neutralUs = o.optInt("mid", 1500).coerceIn(800, 2200),
                        maxUs = o.optInt("max", 1900).coerceIn(800, 2200),
                        deadbandPct = o.optInt("db", 5).coerceIn(0, 30),
                        expoPct = o.optInt("ex", 20).coerceIn(0, 90),
                        reverse = o.optBoolean("rev", false),
                        rampMs = o.optInt("rmp", 250).coerceIn(0, 5000),
                        pumpDemandPct = o.optInt("pd", 50).coerceIn(0, 100),
                    )
                )
            }
            if (list.isEmpty()) ChannelConfig.defaultChannels() else list.sortedBy { it.channel }
        } catch (_: Exception) {
            ChannelConfig.defaultChannels()
        }
    }

    fun shapeAxis(raw: Float, deadzonePct: Int, expoPct: Int, invert: Boolean): Float {
        val v = (if (invert) -raw else raw).coerceIn(-1f, 1f)
        val absV = kotlin.math.abs(v)
        val dz = (deadzonePct / 100f).coerceIn(0f, 0.3f)
        if (absV <= dz) return 0f
        val norm = ((absV - dz) / (1f - dz)).coerceIn(0f, 1f)
        val expo = (expoPct / 100f).coerceIn(0f, 0.9f)
        val shaped = norm * (1f - expo) + (norm * norm * norm) * expo
        return if (v >= 0f) shaped else -shaped
    }

    fun serializeGamepadConfig(config: GamepadConfig): String {
        val arr = JSONArray()
        config.bindings.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("l", b.layer.id)
                    put("c", b.control.id)
                    put("a", b.action.id)
                    put("inv", b.invert)
                    put("dz", b.deadzonePct)
                    put("ex", b.expoPct)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeGamepadConfig(raw: String): GamepadConfig {
        if (raw.isBlank()) return GamepadConfig()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<GamepadBinding>()
            val limit = minOf(arr.length(), MAX_ARRAY_ITEMS)
            for (i in 0 until limit) {
                val o = arr.getJSONObject(i)
                val layer = ControlLayer.entries.firstOrNull { it.id == o.optString("l") } ?: ControlLayer.STD
                val ctrl = GamepadControl.fromId(o.optString("c"))
                val action = GamepadAction.fromId(o.optString("a"))
                list.add(
                    GamepadBinding(
                        layer = layer,
                        control = ctrl,
                        action = action,
                        invert = o.optBoolean("inv", false),
                        deadzonePct = o.optInt("dz", 8).coerceIn(0, 30),
                        expoPct = o.optInt("ex", 20).coerceIn(0, 90),
                    )
                )
            }
            if (list.isEmpty()) GamepadConfig() else GamepadConfig(list)
        } catch (_: Exception) {
            GamepadConfig()
        }
    }

    fun serializeSmartPadConfig(config: SmartPadConfig): String {
        val arr = JSONArray()
        config.allSorted().forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id.id)
                    put("tab", b.tab.coerceIn(0, 2))
                    put("en", b.enabled)
                    put("lbl", b.customLabel)
                    put("acc", b.accent.id)
                    put("ord", b.order)
                }
            )
        }
        val fKeysArr = JSONArray()
        config.normalizedFKeys().forEach { id -> fKeysArr.put(id.id) }
        return JSONObject().apply {
            put("buttons", arr)
            put("fKeys", fKeysArr)
        }.toString()
    }

    fun deserializeSmartPadConfig(raw: String, fallbackChassis: ChassisType): SmartPadConfig {
        if (raw.isBlank()) return SmartPadConfig.defaultFor(fallbackChassis)
        return try {
            val trimmed = raw.trim()
            val arr: JSONArray
            val parsedFKeys = mutableListOf<SmartPadButtonId>()
            if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                arr = root.optJSONArray("buttons") ?: JSONArray()
                val fkArr = root.optJSONArray("fKeys")
                if (fkArr != null) {
                    val fkLimit = minOf(fkArr.length(), SmartPadConfig.F_KEY_COUNT)
                    for (i in 0 until fkLimit) {
                        SmartPadButtonId.fromId(fkArr.optString(i))?.let(parsedFKeys::add)
                    }
                }
            } else {
                arr = JSONArray(trimmed)
            }
            val list = mutableListOf<SmartPadButtonConfig>()
            val limit = minOf(arr.length(), MAX_ARRAY_ITEMS)
            for (i in 0 until limit) {
                val o = arr.getJSONObject(i)
                val btnId = SmartPadButtonId.fromId(o.optString("id")) ?: continue
                list.add(
                    SmartPadButtonConfig(
                        id = btnId,
                        tab = o.optInt("tab", btnId.defaultTab).coerceIn(0, 2),
                        enabled = o.optBoolean("en", true),
                        customLabel = o.optString("lbl", "").take(MAX_LABEL_CHARS),
                        accent = SmartPadAccent.fromId(o.optString("acc", btnId.defaultAccent.id)),
                        order = o.optInt("ord", btnId.ordinal),
                    )
                )
            }
            val defaults = SmartPadConfig.defaultFor(fallbackChassis)
            val resolvedFKeys = List(SmartPadConfig.F_KEY_COUNT) { idx ->
                parsedFKeys.getOrNull(idx) ?: defaults.fKeys[idx]
            }
            if (list.isEmpty()) {
                defaults.copy(fKeys = resolvedFKeys)
            } else {
                SmartPadConfig(list, resolvedFKeys).normalizeWithDefaults(fallbackChassis)
            }
        } catch (_: Exception) {
            SmartPadConfig.defaultFor(fallbackChassis)
        }
    }

    private fun b(v: Boolean): Int = if (v) 1 else 0

    fun evaluateAlarms(
        packet: TelemetryPacket,
        vehicle: VehicleProfile?,
        isConnected: Boolean,
        isEStop: Boolean,
    ): List<TelemetryAlarm> {
        val alarms = mutableListOf<TelemetryAlarm>()
        if (isEStop) {
            alarms.add(TelemetryAlarm(AlarmCode.E_STOP, AlarmLevel.CRITICAL))
        }
        if (!isConnected || vehicle == null) return alarms

        if (packet.voltageV > 0.5f) {
            if (packet.voltageV <= vehicle.criticalVoltAlert) {
                alarms.add(TelemetryAlarm(AlarmCode.CRITICAL_BATTERY, AlarmLevel.CRITICAL))
            } else if (packet.voltageV <= vehicle.lowVoltAlert) {
                alarms.add(TelemetryAlarm(AlarmCode.LOW_BATTERY, AlarmLevel.CAUTION))
            }
        }
        if (packet.motorTempC >= vehicle.maxMotorTempC) {
            alarms.add(TelemetryAlarm(AlarmCode.MOTOR_OVERHEAT, AlarmLevel.CRITICAL))
        }
        if (packet.escTempC >= (vehicle.maxMotorTempC - 5f).coerceAtLeast(60f)) {
            alarms.add(TelemetryAlarm(AlarmCode.ESC_OVERHEAT, AlarmLevel.CAUTION))
        }
        if (packet.rssiDbm <= -82) {
            alarms.add(TelemetryAlarm(AlarmCode.WEAK_SIGNAL, AlarmLevel.CAUTION))
        }
        return alarms
    }

    fun formatSpeed(speedKmh: Float, units: UnitSystem): String {
        val value = if (units == UnitSystem.IMPERIAL) speedKmh * 0.621371f else speedKmh
        return String.format(Locale.US, "%.1f", value)
    }

    fun speedUnitLabel(units: UnitSystem): String = if (units == UnitSystem.IMPERIAL) "mph" else "km/h"

    fun formatTemp(tempC: Float, units: UnitSystem): String {
        val value = if (units == UnitSystem.IMPERIAL) tempC * 9f / 5f + 32f else tempC
        return String.format(Locale.US, "%.0f", value)
    }

    fun tempUnitLabel(units: UnitSystem): String = if (units == UnitSystem.IMPERIAL) "°F" else "°C"

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    fun isValidHost(host: String): Boolean {
        val trimmed = host.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return false
        return trimmed.matches(Regex("^[a-zA-Z0-9._-]+$"))
    }

    fun isValidPort(portStr: String): Int? {
        val parsed = portStr.trim().toIntOrNull() ?: return null
        return if (parsed in 1..65535) parsed else null
    }

    fun buildCsvExport(session: TelemetrySession, samples: List<TelemetrySample>): String {
        val sb = StringBuilder()
        sb.appendLine("# TerraCore-RC Telemetry Export")
        val safeName = session.vehicleName.replace(Regex("[\\r\\n]+"), " ").take(64)
        val safeProto = session.protocolId.replace(Regex("[\\r\\n]+"), " ").take(32)
        sb.appendLine("# Vehicle: $safeName, Protocol: $safeProto, BenchTest: ${session.isBenchTest}")
        sb.appendLine("offset_ms,speed_kmh,voltage_v,current_a,motor_temp_c,esc_temp_c,rssi_dbm,pitch_deg,roll_deg,heading_deg,throttle_cmd,steering_cmd")
        for (s in samples) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%d,%.2f,%.2f,%.2f,%.1f,%.1f,%d,%.1f,%.1f,%.1f,%.2f,%.2f",
                    s.offsetMs,
                    s.speedKmh,
                    s.voltageV,
                    s.currentA,
                    s.motorTempC,
                    s.escTempC,
                    s.rssiDbm,
                    s.pitchDeg,
                    s.rollDeg,
                    s.headingDeg,
                    s.throttleCmd,
                    s.steeringCmd,
                )
            )
        }
        return sb.toString()
    }
}
