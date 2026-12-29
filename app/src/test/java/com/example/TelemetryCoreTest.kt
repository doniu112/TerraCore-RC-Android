package com.example

import com.example.domain.AlarmCode
import com.example.domain.AuxState
import com.example.domain.BenchScenario
import com.example.domain.BladePreset
import com.example.domain.ChannelConfig
import com.example.domain.ChannelMode
import com.example.domain.ChassisPreset
import com.example.domain.ChassisType
import com.example.domain.ControlCommand
import com.example.domain.ControlLayer
import com.example.domain.DriveDirection
import com.example.domain.GamepadAction
import com.example.domain.GamepadBinding
import com.example.domain.GamepadConfig
import com.example.domain.GamepadControl
import com.example.domain.GamepadType
import com.example.domain.GearboxMode
import com.example.domain.IgnitionState
import com.example.domain.MogKitPresets
import com.example.domain.MogKitVariant
import com.example.domain.SmartPadAccent
import com.example.domain.SmartPadButtonId
import com.example.domain.SmartPadConfig
import com.example.domain.SnowcatControlState
import com.example.domain.SnowcatProfile
import com.example.domain.TelemetryCodec
import com.example.domain.UnimogImplementState
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySample
import com.example.domain.TelemetrySensor
import com.example.domain.TelemetrySession
import com.example.domain.TransportProtocol
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
import com.example.i18n.stringsForLanguage
import com.example.transport.BenchPhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TelemetryCoreTest {

    @Test
    fun parsePacket_validJson_decodesHeavyEquipmentFields() {
        val raw = """{"spd":14.2,"v":11.8,"a":6.4,"mah":340,"tmp":42,"esc":38,"oil":51,"bar":24.5,"rpm":2450,"bed":18,"rssi":-58,"pit":4.5,"rol":-2.3,"hdg":128}"""
        val pkt = TelemetryCodec.parsePacket(raw, cellCount = 3, nowMs = 1000L)
        assertNotNull(pkt)
        assertEquals(14.2f, pkt!!.speedKmh, 0.01f)
        assertEquals(51f, pkt.oilTempC, 0.01f)
        assertEquals(24.5f, pkt.hydPressureBar, 0.01f)
        assertEquals(2450, pkt.rpm)
        assertEquals(18f, pkt.bedAngleDeg, 0.01f)
        assertEquals(340f, pkt.usedMah, 0.01f)
    }

    @Test
    fun parsePacket_malformedJson_returnsNull() {
        assertNull(TelemetryCodec.parsePacket("NOT_JSON", 3))
        assertNull(TelemetryCodec.parsePacket("{broken", 3))
    }

    @Test
    fun encodeCommand_includesGearboxAndSmartPadFlags() {
        val json = TelemetryCodec.encodeCommand(
            ControlCommand(
                throttle = 1.5f,
                steering = -0.25f,
                gear = 2,
                gearboxMode = GearboxMode.MANUAL,
                direction = DriveDirection.D,
                aux = AuxState(lights = true, beacon = true, bedUp = true, parkingBrake = false),
                eStop = false,
            )
        )
        assertTrue(json.contains("\"thr\":1.00"))
        assertTrue(json.contains("\"gear\":2"))
        assertTrue(json.contains("\"gmode\":\"MANUAL\""))
        assertTrue(json.contains("\"dnr\":\"D\""))
        assertTrue(json.contains("\"beacon\":1"))
        assertTrue(json.contains("\"bed\":1"))
    }

    @Test
    fun valueToPwmUs_appliesDeadbandExpoAndReverse() {
        val cfg = ChannelConfig(
            channel = 5,
            name = "Boom",
            mode = ChannelMode.HYDRAULIC_VALVE,
            minUs = 1100,
            neutralUs = 1500,
            maxUs = 1900,
            deadbandPct = 10,
            expoPct = 25,
            reverse = false,
        )
        assertEquals(1500, TelemetryCodec.valueToPwmUs(0.05f, cfg))
        assertEquals(1900, TelemetryCodec.valueToPwmUs(1.0f, cfg))
        assertEquals(1100, TelemetryCodec.valueToPwmUs(-1.0f, cfg))
        val revCfg = cfg.copy(reverse = true)
        assertEquals(1100, TelemetryCodec.valueToPwmUs(1.0f, revCfg))
    }

    @Test
    fun channelAndSensorSerialization_roundTripsCleanly() {
        val sensors = setOf(TelemetrySensor.BATTERY_V, TelemetrySensor.HYD_PRESSURE, TelemetrySensor.BED_ANGLE)
        val csv = TelemetryCodec.serializeSensors(sensors)
        assertEquals(sensors, TelemetryCodec.deserializeSensors(csv, ChassisType.DUMP_TRUCK))

        val chs = ChannelConfig.defaultChannels()
        val json = TelemetryCodec.serializeChannels(chs)
        val restored = TelemetryCodec.deserializeChannels(json)
        assertEquals(12, restored.size)
        assertEquals("Steering", restored.first().name)
    }

    @Test
    fun evaluateAlarms_detectsCriticalConditions() {
        val vehicle = VehicleProfile(
            id = 1L,
            name = "Test Rig",
            chassisType = ChassisType.DUMP_TRUCK,
            protocol = TransportProtocol.WIFI_WS,
            endpoint = "192.168.4.1",
            port = 81,
            cellCount = 3,
            lowVoltAlert = 10.6f,
            criticalVoltAlert = 10.0f,
            maxMotorTempC = 72f,
            throttleLimitPct = 80,
            steeringTrim = 0f,
        )
        val packet = TelemetryPacket(voltageV = 9.8f, motorTempC = 75f, escTempC = 70f, rssiDbm = -88)
        val codes = TelemetryCodec.evaluateAlarms(packet, vehicle, isConnected = true, isEStop = true).map { it.code }.toSet()
        assertTrue(AlarmCode.E_STOP in codes)
        assertTrue(AlarmCode.CRITICAL_BATTERY in codes)
        assertTrue(AlarmCode.MOTOR_OVERHEAT in codes)
        assertTrue(AlarmCode.ESC_OVERHEAT in codes)
        assertTrue(AlarmCode.WEAK_SIGNAL in codes)
    }

    @Test
    fun allFiveLanguages_returnNonEmptyNavigationLabels() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue(s.navCockpit.isNotBlank())
            assertTrue(s.navSmartPad.isNotBlank())
            assertTrue(s.navTelemetry.isNotBlank())
            assertTrue(s.gearboxAuto.isNotBlank())
            assertTrue(s.gearboxManual.isNotBlank())
            assertTrue(s.settingsSimplifiedModeTitle.isNotBlank())
        }
    }

    @Test
    fun lipoCellCounts_oneToSixSupported() {
        assertEquals(100, TelemetryCodec.estimateLipoPercent(4.2f, 1))
        assertEquals(0, TelemetryCodec.estimateLipoPercent(3.3f, 1))
        assertEquals(100, TelemetryCodec.estimateLipoPercent(21.0f, 5))

        val engine = BenchPhysicsEngine(BenchScenario.FLAT_TRACK, cellCount = 1)
        engine.reset(1)
        val pkt1s = engine.step(0.1f)
        assertTrue(pkt1s.voltageV in 3.0f..4.25f)

        engine.reset(6)
        val pkt6s = engine.step(0.1f)
        assertTrue(pkt6s.voltageV in 18.0f..25.4f)
    }

    @Test
    fun gamepadConfig_roundTripAndResetLayer() {
        val original = GamepadConfig().withBinding(
            GamepadBinding(
                layer = ControlLayer.L1,
                control = GamepadControl.CROSS,
                action = GamepadAction.BEACON,
                invert = false,
                deadzonePct = 10,
                expoPct = 35,
            )
        )
        val json = TelemetryCodec.serializeGamepadConfig(original)
        val restored = TelemetryCodec.deserializeGamepadConfig(json)
        assertEquals(GamepadAction.BEACON, restored.bindingFor(ControlLayer.L1, GamepadControl.CROSS).action)

        val reset = restored.resetLayer(ControlLayer.L1)
        assertEquals(GamepadAction.PUMP_MODE, reset.bindingFor(ControlLayer.L1, GamepadControl.CROSS).action)
    }

    @Test
    fun shapeAxis_appliesDeadzoneExpoAndInvert() {
        assertEquals(0f, TelemetryCodec.shapeAxis(0.05f, deadzonePct = 10, expoPct = 20, invert = false), 0.001f)
        assertEquals(1f, TelemetryCodec.shapeAxis(1f, deadzonePct = 10, expoPct = 30, invert = false), 0.001f)
        assertEquals(-1f, TelemetryCodec.shapeAxis(1f, deadzonePct = 10, expoPct = 30, invert = true), 0.001f)
    }

    @Test
    fun gamepadType_mapsNativeButtonSymbols() {
        assertEquals("✕", GamepadControl.CROSS.symbolFor(GamepadType.PS5))
        assertEquals("L1", GamepadControl.L1.symbolFor(GamepadType.PS5))
        assertEquals("A", GamepadControl.CROSS.symbolFor(GamepadType.XBOX))
        assertEquals("LB", GamepadControl.L1.symbolFor(GamepadType.XBOX))
        assertEquals("RT", GamepadControl.R2.symbolFor(GamepadType.XBOX))
    }

    @Test
    fun benchPhysicsEngine_eStopBringsSpeedToZero() {
        val engine = BenchPhysicsEngine(BenchScenario.HIGH_SPEED, cellCount = 4)
        engine.updateCommand(ControlCommand(throttle = 1f, gear = 3, eStop = false))
        repeat(20) { engine.step(0.1f) }
        assertTrue(engine.step(0.1f).speedKmh > 10f)
        engine.updateCommand(ControlCommand(throttle = 1f, gear = 3, eStop = true))
        repeat(25) { engine.step(0.1f) }
        assertTrue(engine.step(0.1f).speedKmh < 1.0f)
    }

    @Test
    fun smartPadConfig_roundTripPreservesCustomizations() {
        val base = SmartPadConfig.defaultFor(ChassisType.EXCAVATOR)
        val hornCfg = base.buttons.first { it.id == SmartPadButtonId.HORN }
        val edited = base
            .updateButton(
                hornCfg.copy(
                    tab = 0,
                    customLabel = "SYRENA",
                    accent = SmartPadAccent.CYAN,
                    enabled = true,
                )
            )
            .toggleButton(SmartPadButtonId.BEACON)

        val json = TelemetryCodec.serializeSmartPadConfig(edited)
        val restored = TelemetryCodec.deserializeSmartPadConfig(json, ChassisType.EXCAVATOR)
        val restoredHorn = restored.buttons.first { it.id == SmartPadButtonId.HORN }
        assertEquals(0, restoredHorn.tab)
        assertEquals("SYRENA", restoredHorn.customLabel)
        assertEquals(SmartPadAccent.CYAN, restoredHorn.accent)
        assertTrue(restored.buttons.none { it.id == SmartPadButtonId.BEACON && it.enabled })
    }

    @Test
    fun chassisPresets_allClassesValidAndDistinct() {
        ChassisType.entries.forEach { chassis ->
            val preset = ChassisPreset.forChassis(chassis)
            assertTrue(preset.cellCount in 1..6)
            assertTrue(preset.throttleLimitPct in 25..100)
            assertTrue(preset.enabledSensors.isNotEmpty())
            assertEquals(12, preset.channels.size)
            val ids = preset.smartPadConfig.buttons.map { it.id }
            assertEquals(ids.size, ids.toSet().size)
        }

        assertEquals(14, ChassisType.entries.size)
        val unimog = ChassisPreset.forChassis(ChassisType.UNIMOG)
        val exc = ChassisPreset.forChassis(ChassisType.EXCAVATOR)
        val dump = ChassisPreset.forChassis(ChassisType.DUMP_TRUCK)
        val snow = ChassisPreset.forChassis(ChassisType.SNOWCAT)
        val fork = ChassisPreset.forChassis(ChassisType.FORKLIFT)
        val trailer = ChassisPreset.forChassis(ChassisType.TRUCK_TRAILER)
        assertEquals(ChannelMode.REAR_STEER, unimog.channels.first { it.channel == 3 }.mode)
        assertEquals(GamepadAction.BOOM, exc.gamepadConfig.bindingFor(ControlLayer.STD, GamepadControl.R_STICK_Y).action)
        assertEquals(GamepadAction.SLEW, exc.gamepadConfig.bindingFor(ControlLayer.STD, GamepadControl.L_STICK_X).action)
        assertTrue(exc.smartPadConfig.buttonsForTab(2).any { it.id == SmartPadButtonId.EXC_LAYOUT })
        assertTrue(dump.smartPadConfig.buttonsForTab(0).size > exc.smartPadConfig.buttonsForTab(0).size)
        assertTrue(snow.smartPadConfig.buttonsForTab(2).any { it.id == SmartPadButtonId.BLADE_PRESET })
        assertEquals(55, fork.throttleLimitPct)
        assertTrue(trailer.channels.any { it.name == "Trailer Ramps" })
    }

    @Test
    fun ignitionSimulation_crankingSpikesCurrentAndStopsAtOff() {
        val engine = BenchPhysicsEngine(BenchScenario.FLAT_TRACK, cellCount = 3)
        engine.updateCommand(ControlCommand(throttle = 1f, ignitionState = IgnitionState.OFF))
        repeat(20) { engine.step(0.1f) }
        val offPkt = engine.step(0.1f)
        assertEquals(0, offPkt.rpm)
        assertTrue(offPkt.speedKmh < 0.5f)
        assertTrue(offPkt.currentA < 1.0f)

        engine.updateCommand(ControlCommand(throttle = 1f, ignitionState = IgnitionState.CRANKING))
        val crankPkt = engine.step(0.2f)
        assertTrue(crankPkt.currentA > 15f)
        assertTrue(crankPkt.rpm > 100)
        assertTrue(crankPkt.speedKmh < 0.5f)
    }

    @Test
    fun receiverAutoMatch_matchesWifiBtAndIdentity() {
        val dump = VehicleProfile(
            id = 1L,
            name = "Volvo A60J Dump Truck",
            chassisType = ChassisType.DUMP_TRUCK,
            protocol = TransportProtocol.WIFI_WS,
            endpoint = "192.168.4.1",
            port = 81,
            cellCount = 3,
            lowVoltAlert = 10.6f,
            criticalVoltAlert = 10.0f,
            maxMotorTempC = 72f,
            throttleLimitPct = 85,
            steeringTrim = 0f,
        )
        val snowcat = dump.copy(
            id = 2L,
            name = "PistenBully 600 Polar",
            chassisType = ChassisType.SNOWCAT,
            protocol = TransportProtocol.BLUETOOTH_BLE,
            endpoint = "AA:BB:CC:DD:EE:FF",
            port = 0,
        )
        val fleet = listOf(dump, snowcat)

        assertEquals(dump.id, TelemetryCodec.findMatchingVehicle(fleet, TransportProtocol.WIFI_WS, "192.168.4.1", 81)?.id)
        assertEquals(snowcat.id, TelemetryCodec.findMatchingVehicle(fleet, TransportProtocol.BLUETOOTH_SPP, "aa:bb:cc:dd:ee:ff")?.id)
        assertEquals(null, TelemetryCodec.findMatchingVehicle(fleet, TransportProtocol.WIFI_WS, "10.0.0.99", 81))
        assertEquals("PistenBully 600 Polar", TelemetryCodec.parseReceiverIdentity("""{"rx_id":"PistenBully 600 Polar","spd":0}"""))
        assertEquals(snowcat.id, TelemetryCodec.findMatchingVehicleByIdentity(fleet, "PistenBully")?.id)
    }

    @Test
    fun vehicleProfileJson_roundTripsConfigAndRejectsInvalidJson() {
        val preset = ChassisPreset.forChassis(ChassisType.EXCAVATOR)
        val original = VehicleProfile(
            id = 42L,
            name = "Liebherr R9800",
            chassisType = ChassisType.EXCAVATOR,
            protocol = TransportProtocol.WIFI_TCP,
            endpoint = "192.168.4.55",
            port = 8888,
            cellCount = 4,
            lowVoltAlert = 14.2f,
            criticalVoltAlert = 13.2f,
            maxMotorTempC = 78f,
            throttleLimitPct = 70,
            steeringTrim = 0.05f,
            gearboxMode = GearboxMode.MANUAL,
            enabledSensors = preset.enabledSensors,
            channels = preset.channels,
            gamepadConfig = preset.gamepadConfig,
            smartPadConfig = preset.smartPadConfig,
            customImagePath = "preset:2",
        )

        val json = TelemetryCodec.encodeVehicleProfileJson(original)
        val restored = TelemetryCodec.decodeVehicleProfileJson(json)
        assertNotNull(restored)
        assertEquals(0L, restored!!.id)
        assertEquals("Liebherr R9800", restored.name)
        assertEquals(ChassisType.EXCAVATOR, restored.chassisType)
        assertEquals(TransportProtocol.WIFI_TCP, restored.protocol)
        assertEquals("192.168.4.55", restored.endpoint)
        assertEquals(8888, restored.port)
        assertEquals(4, restored.cellCount)
        assertEquals(70, restored.throttleLimitPct)
        assertEquals(GearboxMode.MANUAL, restored.gearboxMode)
        assertEquals("preset:2", restored.customImagePath)
        assertEquals(12, restored.channels.size)
        assertEquals(original.enabledSensors, restored.enabledSensors)
        assertEquals(
            original.smartPadConfig.buttons.count { it.enabled },
            restored.smartPadConfig.buttons.count { it.enabled },
        )

        assertNull(TelemetryCodec.decodeVehicleProfileJson("not json"))
        assertNull(TelemetryCodec.decodeVehicleProfileJson("{}"))
        assertNull(TelemetryCodec.decodeVehicleProfileJson("""{"foo":"bar"}"""))
    }

    @Test
    fun receiverConfig_parsesFullModelChannelAndIgnoresTelemetry() {
        assertEquals("""{"cmd":"get_cfg"}""", TelemetryCodec.encodeConfigRequest())

        val wrappedJson = """
            {"cfg":"model","data":{
                "name":"Actros Lowboy",
                "chassisType":"TRUCK_TRAILER",
                "cellCount":4,
                "gearboxMode":"MANUAL",
                "throttleLimitPct":75,
                "channels":[{"ch":5,"name":"Ramps","mode":"HYD_V","min":1050,"mid":1500,"max":1950,"db":6,"expo":15,"rev":1,"ramp":310,"pdem":80}]
            }}
        """.trimIndent()
        val parsedModel = TelemetryCodec.parseReceiverConfig(wrappedJson)
        assertTrue(parsedModel is TelemetryCodec.ReceiverConfigPayload.FullModel)
        val model = (parsedModel as TelemetryCodec.ReceiverConfigPayload.FullModel).profile
        assertEquals("Actros Lowboy", model.name)
        assertEquals(ChassisType.TRUCK_TRAILER, model.chassisType)
        assertEquals(4, model.cellCount)
        assertEquals(GearboxMode.MANUAL, model.gearboxMode)
        assertEquals(75, model.throttleLimitPct)
        val ch5 = model.channels.first { it.channel == 5 }
        assertEquals("Ramps", ch5.name)
        assertEquals(ChannelMode.HYDRAULIC_VALVE, ch5.mode)
        assertEquals(1050, ch5.minUs)
        assertTrue(ch5.reverse)
        assertEquals(310, ch5.rampMs)

        val chJson = """{"cfg":"ch","ch":2,"mode":"PROP","min":1000,"mid":1500,"max":2000,"db":4,"expo":25,"rev":0,"ramp":180,"pdem":40}"""
        val parsedCh = TelemetryCodec.parseReceiverConfig(chJson)
        assertTrue(parsedCh is TelemetryCodec.ReceiverConfigPayload.SingleChannel)
        val ch2 = (parsedCh as TelemetryCodec.ReceiverConfigPayload.SingleChannel).channel
        assertEquals(2, ch2.channel)
        assertEquals(1000, ch2.minUs)
        assertEquals(2000, ch2.maxUs)

        // Regular telemetry frames must never be misinterpreted as config
        assertNull(TelemetryCodec.parseReceiverConfig("""{"spd":14.2,"v":11.8,"a":6.4,"rssi":-58}"""))
        assertNull(TelemetryCodec.parseReceiverConfig("{broken"))
    }

    @Test
    fun securityHardening_rejectsOversizedPayloadsAndClampsUntrustedValues() {
        val hugePayload = "{\"spd\":1,\"pad\":\"" + "A".repeat(40_000) + "\"}"
        assertNull(TelemetryCodec.parsePacket(hugePayload, 3))
        assertNull(TelemetryCodec.parseReceiverConfig(hugePayload))
        assertNull(TelemetryCodec.parseReceiverIdentity(hugePayload))

        val hugeImport = "{\"name\":\"" + "B".repeat(270_000) + "\"}"
        assertNull(TelemetryCodec.decodeVehicleProfileJson(hugeImport))

        val longNameCfg = """{"cfg":"model","data":{"name":"${"X".repeat(200)}","chassisType":"TRACTOR","endpoint":"${"1".repeat(300)}","lowVoltAlert":999,"maxMotorTempC":999}}"""
        val decoded = TelemetryCodec.parseReceiverConfig(longNameCfg) as? TelemetryCodec.ReceiverConfigPayload.FullModel
        assertNotNull(decoded)
        assertEquals(64, decoded!!.profile.name.length)
        assertEquals(128, decoded.profile.endpoint.length)
        assertEquals(35f, decoded.profile.lowVoltAlert, 0.01f)
        assertEquals(180f, decoded.profile.maxMotorTempC, 0.01f)

        assertNull(TelemetryCodec.parsePacket("""{"spd":NaN,"v":NaN}""", 3))
        val overflowPacket = TelemetryCodec.parsePacket("""{"spd":1e40,"v":1e40}""", 3)
        assertNotNull(overflowPacket)
        assertEquals(0f, overflowPacket!!.speedKmh, 0.01f)
        assertEquals(0f, overflowPacket.voltageV, 0.01f)

        val session = TelemetrySession(
            id = 7L,
            vehicleId = 1L,
            vehicleName = "Rig\n#Injected",
            protocolId = "WS\r\nBad",
            isBenchTest = true,
            startTimeMs = 1L,
            endTimeMs = 2L,
            durationMs = 1000L,
            sampleCount = 0,
            peakSpeedKmh = 0f,
            minVoltageV = 0f,
            peakMotorTempC = 0f,
            minRssiDbm = -60,
        )
        val csv = TelemetryCodec.buildCsvExport(session, emptyList<TelemetrySample>())
        assertTrue(csv.contains("# Vehicle: Rig #Injected, Protocol: WS Bad, BenchTest: true"))
    }

    @Test
    fun mogKitPresets_configure38PctCounterPhaseRearSteerAndOverlandThrottleCap() {
        val mog6x6 = MogKitPresets.buildProfile(MogKitVariant.FLATBED_6X6)
        assertEquals(ChassisType.UNIMOG, mog6x6.chassisType)
        assertEquals(3, mog6x6.cellCount)
        assertEquals(80, mog6x6.throttleLimitPct)
        val ch1 = mog6x6.channels.first { it.channel == 1 }
        val ch3 = mog6x6.channels.first { it.channel == 3 }
        assertEquals(ChannelMode.REAR_STEER, ch3.mode)
        assertTrue(ch3.reverse)
        assertEquals(1310, ch3.minUs)
        assertEquals(1500, ch3.neutralUs)
        assertEquals(1690, ch3.maxUs)
        assertEquals(38, MogKitPresets.rearSteerRatioPct(ch3))

        // Full right steering -> CH1 goes high (2000us), CH3 counter-steers low (1310us)
        assertEquals(2000, TelemetryCodec.valueToPwmUs(1.0f, ch1))
        assertEquals(1310, TelemetryCodec.valueToPwmUs(1.0f, ch3))
        assertEquals(-0.38f, MogKitPresets.computeRearSteer(1.0f, ch3), 0.005f)
        assertEquals(0.0f, MogKitPresets.computeRearSteer(0.0f, ch3), 0.005f)

        val jsonCmd = TelemetryCodec.encodeCommand(
            ControlCommand(steering = 1.0f, rearSteering = MogKitPresets.computeRearSteer(1.0f, ch3))
        )
        assertTrue(jsonCmd.contains("\"rstr\":-0.38"))

        // Overland 6x6 has gentle throttle cap & softer ramp for heavy camper body
        val ovl6x6 = MogKitPresets.buildProfile(MogKitVariant.OVERLAND_6X6)
        assertEquals(60, ovl6x6.throttleLimitPct)
        assertEquals(450, ovl6x6.channels.first { it.channel == 2 }.rampMs)

        // 4x4 does not enable rear-steer on CH3
        val mog4x4 = MogKitPresets.buildProfile(MogKitVariant.FLATBED_4X4)
        assertEquals(ChannelMode.TOGGLE, mog4x4.channels.first { it.channel == 3 }.mode)

        // JSON export/import round-trip preserves REAR_STEER channel, 38% endpoints & custom pack capacity
        val customCapMog = mog6x6.copy(batteryCapacityMah = 5200)
        val exported = TelemetryCodec.encodeVehicleProfileJson(customCapMog)
        val restored = TelemetryCodec.decodeVehicleProfileJson(exported)
        assertNotNull(restored)
        assertEquals(5200, restored!!.batteryCapacityMah)
        val restoredCh3 = restored.channels.first { it.channel == 3 }
        assertEquals(ChannelMode.REAR_STEER, restoredCh3.mode)
        assertEquals(1310, restoredCh3.minUs)
        assertEquals(1690, restoredCh3.maxUs)
        assertTrue(restoredCh3.reverse)
    }

    @Test
    fun unimogImplements_encodePlowSpreaderSweeperAndCraneInCommandJson() {
        val cmd = ControlCommand(
            bladePreset = BladePreset.V_PLOW,
            implements = UnimogImplementState(
                plowMounted = true,
                plowHeightPct = 20,
                plowAngleDeg = -18,
                plowFloat = true,
                spreaderActive = true,
                spreaderRatePct = 65,
                spreaderWidthPct = 80,
                brineSpray = true,
                sweeperActive = true,
                sweeperSpeedPct = 70,
                sweeperLowered = true,
                craneActive = true,
                craneBoomPct = 45,
            ),
        )
        val encoded = TelemetryCodec.encodeCommand(cmd)
        assertTrue(encoded.contains("\"imp\":{"))
        assertTrue(encoded.contains("\"plow\":1"))
        assertTrue(encoded.contains("\"ph\":20"))
        assertTrue(encoded.contains("\"pa\":-18"))
        assertTrue(encoded.contains("\"pflt\":1"))
        assertTrue(encoded.contains("\"pmod\":\"V\""))
        assertTrue(encoded.contains("\"spr\":1"))
        assertTrue(encoded.contains("\"srate\":65"))
        assertTrue(encoded.contains("\"swid\":80"))
        assertTrue(encoded.contains("\"brn\":1"))
        assertTrue(encoded.contains("\"swp\":1"))
        assertTrue(encoded.contains("\"sspd\":70"))
        assertTrue(encoded.contains("\"sdn\":1"))
        assertTrue(encoded.contains("\"crn\":1"))
        assertTrue(encoded.contains("\"cbm\":45"))
    }

    @Test
    fun smartPadFKeys_roundTripAndLegacyArrayFallback() {
        val base = SmartPadConfig.defaultFor(ChassisType.UNIMOG)
        val updated = base
            .updateFKey(0, SmartPadButtonId.HIGH_BEAM)
            .updateFKey(2, SmartPadButtonId.BLADE_PRESET)
            .updateFKey(5, SmartPadButtonId.AIR_HORN)

        val serialized = TelemetryCodec.serializeSmartPadConfig(updated)
        assertTrue(serialized.startsWith("{"))
        assertTrue(serialized.contains("\"fKeys\""))

        val restored = TelemetryCodec.deserializeSmartPadConfig(serialized, ChassisType.UNIMOG)
        assertEquals(6, restored.fKeys.size)
        assertEquals(SmartPadButtonId.HIGH_BEAM, restored.fKeys[0])
        assertEquals(SmartPadButtonId.BLADE_PRESET, restored.fKeys[2])
        assertEquals(SmartPadButtonId.AIR_HORN, restored.fKeys[5])

        // Legacy JSONArray format still deserializes cleanly with chassis default fKeys
        val legacy = """[{"id":"low","tab":0,"en":true,"lbl":"LOW","acc":"GREEN","ord":0}]"""
        val fromLegacy = TelemetryCodec.deserializeSmartPadConfig(legacy, ChassisType.SNOWCAT)
        assertEquals(SmartPadConfig.defaultFKeysFor(ChassisType.SNOWCAT), fromLegacy.fKeys)
        assertEquals("LOW", fromLegacy.buttons.first { it.id == SmartPadButtonId.LOW_BEAM }.customLabel)
    }

    @Test
    fun snowcatITerminal_encodesProfileTillerWinchAndTracerInCommandJson() {
        val cmd = ControlCommand(
            bladePreset = BladePreset.U_PLOW,
            snowcat = SnowcatControlState(
                profile = SnowcatProfile.STEEP,
                tillerActive = true,
                tillerRpmPct = 85,
                tillerPressurePct = 72,
                tillerLowered = true,
                slopeTracer = true,
                autoTracer = true,
                winchAuto = true,
                winchTensionPct = 68,
                bladeHeightPct = 18,
                bladeTiltDeg = -12,
            ),
        )
        val encoded = TelemetryCodec.encodeCommand(cmd)
        assertTrue(encoded.contains("\"cat\":{"))
        assertTrue(encoded.contains("\"prof\":\"STEEP\""))
        assertTrue(encoded.contains("\"tlr\":1"))
        assertTrue(encoded.contains("\"trpm\":85"))
        assertTrue(encoded.contains("\"tprs\":72"))
        assertTrue(encoded.contains("\"tdn\":1"))
        assertTrue(encoded.contains("\"slpt\":1"))
        assertTrue(encoded.contains("\"autot\":1"))
        assertTrue(encoded.contains("\"wauto\":1"))
        assertTrue(encoded.contains("\"wtens\":68"))
        assertTrue(encoded.contains("\"bh\":18"))
        assertTrue(encoded.contains("\"btilt\":-12"))
    }
}
