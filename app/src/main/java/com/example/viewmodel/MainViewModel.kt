package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.TerraCoreRepository
import com.example.domain.AppPreferences
import com.example.domain.AuxState
import com.example.domain.BenchScenario
import com.example.domain.BladePreset
import com.example.domain.ChannelConfig
import com.example.domain.ChannelMode
import com.example.domain.ChassisPreset
import com.example.domain.ChassisType
import com.example.domain.MogKitPresets
import com.example.domain.MogKitVariant
import com.example.domain.ConnectionState
import com.example.domain.ControlCommand
import com.example.domain.ControlLayer
import com.example.domain.DiscoveredDevice
import com.example.domain.DriveDirection
import com.example.domain.ExcavatorLayout
import com.example.domain.GamepadAction
import com.example.domain.GamepadBinding
import com.example.domain.GamepadConfig
import com.example.domain.GamepadControl
import com.example.domain.GamepadLiveState
import com.example.domain.GamepadType
import com.example.domain.GearboxMode
import com.example.domain.IgnitionState
import com.example.domain.PumpMode
import com.example.domain.RawFrameLog
import com.example.domain.SmartPadConfig
import com.example.domain.SnowcatControlState
import com.example.domain.SnowcatProfile
import com.example.domain.TelemetryAlarm
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySample
import com.example.domain.TelemetrySensor
import com.example.domain.TelemetrySession
import com.example.domain.TrackControlMode
import com.example.domain.TransportProtocol
import com.example.domain.UnitSystem
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
import com.example.transport.TelemetryTransportManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class HapticKind { LIGHT_TICK, HEAVY_STOP, ALARM }

enum class UiMessageKey {
    VEHICLE_SAVED,
    VEHICLE_DELETED,
    SESSION_SAVED,
    SESSION_DELETED,
    NOTES_SAVED,
    CONSOLE_CLEARED,
    CSV_READY,
    CHANNEL_SAVED,
    GAMEPAD_SAVED,
    SMARTPAD_SAVED,
    PRESET_APPLIED,
    TEST_FLEET_ADDED,
    TEST_FLEET_COMPLETE,
    CONFIG_IMPORTED,
    CONFIG_EXPORTED,
    CONFIG_IMPORT_ERROR,
    MOG_PROFILE_ADDED,
}

data class CockpitControlsState(
    val throttle: Float = 0f,
    val steering: Float = 0f,
    val boomAxis: Float = 0f,
    val steeringTrim: Float = 0f,
    val gear: Int = 1,
    val gearboxMode: GearboxMode = GearboxMode.AUTO,
    val direction: DriveDirection = DriveDirection.D,
    val activeLayer: ControlLayer = ControlLayer.STD,
    val pumpMode: PumpMode = PumpMode.AUTO,
    val pumpLevelPct: Int = 45,
    val bladePreset: BladePreset = BladePreset.STRAIGHT,
    val trackMode: TrackControlMode = TrackControlMode.ARCADE,
    val excavatorLayout: ExcavatorLayout = ExcavatorLayout.ISO,
    val aux: AuxState = AuxState(),
    val implements: com.example.domain.UnimogImplementState = com.example.domain.UnimogImplementState(),
    val snowcat: SnowcatControlState = SnowcatControlState(),
    val ignitionState: IgnitionState = IgnitionState.RUNNING,
    val ignitionProgress: Float = 0f,
    val isEStop: Boolean = false,
    val isRecording: Boolean = false,
    val recordingDurationMs: Long = 0L,
    val recordingSamples: Int = 0,
    val gamepadName: String? = null,
)

class MainViewModel(
    private val repository: TerraCoreRepository,
    private val prefsRepository: PreferencesRepository,
    val transportManager: TelemetryTransportManager,
) : ViewModel() {

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    val preferences: StateFlow<AppPreferences> = prefsRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppPreferences(),
    )

    val vehicles: StateFlow<List<VehicleProfile>> = repository.vehicles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val activeVehicle: StateFlow<VehicleProfile?> = combine(vehicles, preferences) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeVehicleId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    val sessions: StateFlow<List<TelemetrySession>> = repository.sessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val connectionState: StateFlow<ConnectionState> = transportManager.connectionState
    val telemetry: StateFlow<TelemetryPacket> = transportManager.telemetry
    val frameLogs: StateFlow<List<RawFrameLog>> = transportManager.frameLogs
    val pairedDevices: StateFlow<List<DiscoveredDevice>> = transportManager.pairedDevices
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = transportManager.discoveredDevices
    val isScanning: StateFlow<Boolean> = transportManager.isScanning
    val activeBenchScenario: StateFlow<BenchScenario> = transportManager.activeBenchScenario

    private val _controls = MutableStateFlow(CockpitControlsState())
    val controls: StateFlow<CockpitControlsState> = _controls.asStateFlow()

    private val _gamepadLive = MutableStateFlow(GamepadLiveState())
    val gamepadLive: StateFlow<GamepadLiveState> = _gamepadLive.asStateFlow()

    val alarms: StateFlow<List<TelemetryAlarm>> = combine(
        telemetry,
        activeVehicle,
        connectionState,
        controls,
    ) { pkt, vehicle, conn, ctrl ->
        TelemetryCodec.evaluateAlarms(pkt, vehicle, conn.isConnected, ctrl.isEStop)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _haptics = MutableSharedFlow<HapticKind>(extraBufferCapacity = 4)
    val haptics: SharedFlow<HapticKind> = _haptics.asSharedFlow()

    private val _messages = MutableSharedFlow<UiMessageKey>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessageKey> = _messages.asSharedFlow()

    private val _autoLoadedModelName = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val autoLoadedModelName: SharedFlow<String> = _autoLoadedModelName.asSharedFlow()

    private val _rxConfigSyncedName = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val rxConfigSyncedName: SharedFlow<String> = _rxConfigSyncedName.asSharedFlow()

    private val _isSyncingRxConfig = MutableStateFlow(false)
    val isSyncingRxConfig: StateFlow<Boolean> = _isSyncingRxConfig.asStateFlow()

    private val _rxConfigSynced = MutableStateFlow(false)
    val rxConfigSynced: StateFlow<Boolean> = _rxConfigSynced.asStateFlow()

    private var recordJob: Job? = null
    private var ignitionJob: Job? = null
    private var rxSyncJob: Job? = null
    private var rxChannelToastJob: Job? = null
    private var syncedConnectionKey: String? = null
    private var syncedRxIdentity: String? = null
    private var rxConfigReceivedForLink: Boolean = false
    private var recordingStartMs = 0L
    private var recordingBuffer = mutableListOf<TelemetrySample>()
    private var recordingVehicle: VehicleProfile? = null
    private var recordingProtocolId: String = ""
    private var recordingIsBench: Boolean = false
    private var recPeakSpeed = 0f
    private var recMinVolt = Float.MAX_VALUE
    private var recPeakTemp = 0f
    private var recMinRssi = 0

    init {
        viewModelScope.launch {
            prefsRepository.preferences.collect {
                if (!_preferencesLoaded.value) _preferencesLoaded.value = true
            }
        }
        viewModelScope.launch {
            repository.ensureDefaultProfiles()
        }
        viewModelScope.launch {
            activeVehicle.collect { vehicle ->
                if (vehicle != null) {
                    transportManager.setCellCount(vehicle.cellCount)
                    _controls.value = _controls.value.copy(
                        steeringTrim = vehicle.steeringTrim,
                        gearboxMode = vehicle.gearboxMode,
                    )
                }
            }
        }
        // Automatically request receiver config on hardware connect; fall back to pushing local channels for legacy RX
        viewModelScope.launch {
            connectionState.collect { conn ->
                if (!conn.isConnected) {
                    rxSyncJob?.cancel()
                    rxChannelToastJob?.cancel()
                    syncedConnectionKey = null
                    syncedRxIdentity = null
                    rxConfigReceivedForLink = false
                    _isSyncingRxConfig.value = false
                    _rxConfigSynced.value = false
                    return@collect
                }
                val key = "${conn.protocol?.id}:${conn.endpoint}:${conn.targetName}"
                if (key != syncedConnectionKey) {
                    syncedConnectionKey = key
                    rxConfigReceivedForLink = false
                    _rxConfigSynced.value = false
                    rxSyncJob?.cancel()
                    if (conn.isBenchTest) {
                        val target = activeVehicle.value
                        if (target != null) {
                            rxSyncJob = launch {
                                delay(220L)
                                if (connectionState.value.isConnected) {
                                    pushVehicleChannelsToRx(target)
                                }
                            }
                        }
                    } else {
                        rxSyncJob = launch {
                            _isSyncingRxConfig.value = true
                            delay(220L)
                            if (!connectionState.value.isConnected) {
                                _isSyncingRxConfig.value = false
                                return@launch
                            }
                            transportManager.sendRawPayload(TelemetryCodec.encodeConfigRequest())
                            delay(1200L)
                            _isSyncingRxConfig.value = false
                            if (connectionState.value.isConnected && !rxConfigReceivedForLink) {
                                activeVehicle.value?.let { pushVehicleChannelsToRx(it) }
                            }
                        }
                    }
                }
            }
        }
        // Apply configuration frames automatically downloaded from the receiver
        viewModelScope.launch {
            transportManager.rxConfig.collect { payload ->
                rxConfigReceivedForLink = true
                _isSyncingRxConfig.value = false
                _rxConfigSynced.value = true
                when (payload) {
                    is TelemetryCodec.ReceiverConfigPayload.FullModel -> {
                        applyDownloadedModelConfig(payload.profile)
                    }
                    is TelemetryCodec.ReceiverConfigPayload.SingleChannel -> {
                        applyDownloadedChannelConfig(payload.channel)
                    }
                }
            }
        }
        // Auto-select model if receiver announces rx_id/model in JSON telemetry
        viewModelScope.launch {
            transportManager.rxIdentity.collect { rxId ->
                if (rxId.equals(syncedRxIdentity, ignoreCase = true)) return@collect
                val matched = TelemetryCodec.findMatchingVehicleByIdentity(vehicles.value, rxId)
                if (matched != null) {
                    syncedRxIdentity = rxId
                    if (matched.id != activeVehicle.value?.id) {
                        applyMatchedVehicle(matched, announce = true)
                        if (connectionState.value.isConnected && !rxConfigReceivedForLink) {
                            pushVehicleChannelsToRx(matched)
                        }
                    }
                }
            }
        }
        // 20 Hz control loop with automatic gearbox shifting in AUTO mode
        viewModelScope.launch {
            while (isActive) {
                val ctrl = _controls.value
                val conn = connectionState.value
                if (conn.isConnected && ctrl.gearboxMode == GearboxMode.AUTO && ctrl.direction == DriveDirection.D) {
                    val spd = abs(telemetry.value.speedKmh)
                    val targetGear = when {
                        spd >= 22f -> 3
                        spd >= 10f -> 2
                        else -> 1
                    }
                    if (targetGear != ctrl.gear) {
                        _controls.value = ctrl.copy(gear = targetGear)
                    }
                }
                if (conn.isConnected) {
                    val latest = _controls.value
                    val vehicle = activeVehicle.value
                    val capFactor = ((vehicle?.throttleLimitPct ?: 100) / 100f).coerceIn(0.25f, 1f)
                    val dirSign = when (latest.direction) {
                        DriveDirection.D -> 1f
                        DriveDirection.N -> 0f
                        DriveDirection.R -> -1f
                    }
                    val rawThr = if (latest.isEStop || latest.aux.parkingBrake || !latest.ignitionState.allowsDrive) 0f else latest.throttle * capFactor * dirSign
                    val steerCmd = (latest.steering + latest.steeringTrim).coerceIn(-1f, 1f)
                    val rearCh = vehicle?.channels?.firstOrNull { it.mode == ChannelMode.REAR_STEER }
                    val rearSteerCmd = MogKitPresets.computeRearSteer(steerCmd, rearCh)
                    transportManager.sendControlCommand(
                        ControlCommand(
                            throttle = rawThr.coerceIn(-1f, 1f),
                            steering = steerCmd,
                            rearSteering = rearSteerCmd,
                            boomAxis = latest.boomAxis.coerceIn(-1f, 1f),
                            gear = latest.gear,
                            gearboxMode = latest.gearboxMode,
                            direction = latest.direction,
                            pumpMode = latest.pumpMode,
                            pumpLevelPct = latest.pumpLevelPct,
                            bladePreset = latest.bladePreset,
                            trackMode = latest.trackMode,
                            excavatorLayout = latest.excavatorLayout,
                            aux = latest.aux,
                            implements = latest.implements,
                            snowcat = latest.snowcat,
                            ignitionState = latest.ignitionState,
                            eStop = latest.isEStop,
                        )
                    )
                }
                delay(50L)
            }
        }
    }

    // --- Live Channel PWM Helper ---
    fun channelLivePwm(cfg: ChannelConfig): Int {
        val c = _controls.value
        val norm = if (cfg.mode == ChannelMode.REAR_STEER) {
            (c.steering + c.steeringTrim).coerceIn(-1f, 1f)
        } else when (cfg.channel) {
            1 -> (c.steering + c.steeringTrim).coerceIn(-1f, 1f)
            2 -> if (c.isEStop || c.aux.parkingBrake) 0f else c.throttle
            3 -> when (c.gear) { 1 -> -1f; 2 -> 0f; else -> 1f }
            4 -> (c.pumpLevelPct / 50f - 1f).coerceIn(-1f, 1f)
            5 -> if (c.aux.bedUp) 1f else if (c.aux.bedDown) -1f else c.boomAxis
            6 -> if (c.aux.rampUp) 1f else if (c.aux.rampDown) -1f else 0f
            7 -> (c.boomAxis * 0.6f).coerceIn(-1f, 1f)
            8 -> if (c.aux.trailerLegs) 1f else -1f
            9 -> if (c.aux.diffLock) 1f else -1f
            10 -> if (c.aux.lowBeam || c.aux.lights) 1f else -1f
            11 -> if (c.aux.winch || c.aux.ptoActive) 1f else -1f
            12 -> if (c.aux.hornActive || c.aux.airHornActive) 1f else -1f
            else -> 0f
        }
        return TelemetryCodec.valueToPwmUs(norm, cfg)
    }

    // --- Primary Driving Controls ---
    fun setThrottle(value: Float) {
        if (_controls.value.isEStop) return
        _controls.value = _controls.value.copy(throttle = value.coerceIn(-1f, 1f))
    }

    fun setSteering(value: Float) {
        _controls.value = _controls.value.copy(steering = value.coerceIn(-1f, 1f))
    }

    fun setBoomAxis(value: Float) {
        _controls.value = _controls.value.copy(boomAxis = value.coerceIn(-1f, 1f))
    }

    fun setGamepadDetected(name: String?) {
        if (_controls.value.gamepadName != name) {
            _controls.value = _controls.value.copy(gamepadName = name)
        }
        if (_gamepadLive.value.deviceName != name) {
            _gamepadLive.value = _gamepadLive.value.copy(deviceName = name)
        }
    }

    fun applyGamepadMotion(
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float,
        l2: Float,
        r2: Float,
        hatX: Float,
        hatY: Float,
        deviceName: String,
    ) {
        setGamepadDetected(deviceName)
        val pressed = _gamepadLive.value.pressedControls.toMutableSet()
        fun toggleDpad(ctrl: GamepadControl, active: Boolean) {
            val wasActive = ctrl in pressed
            if (active && !wasActive) {
                pressed.add(ctrl)
                dispatchGamepadAction(ctrl, down = true)
            } else if (!active && wasActive) {
                pressed.remove(ctrl)
                dispatchGamepadAction(ctrl, down = false)
            }
        }
        toggleDpad(GamepadControl.DPAD_LEFT, hatX < -0.5f)
        toggleDpad(GamepadControl.DPAD_RIGHT, hatX > 0.5f)
        toggleDpad(GamepadControl.DPAD_UP, hatY < -0.5f)
        toggleDpad(GamepadControl.DPAD_DOWN, hatY > 0.5f)

        _gamepadLive.value = _gamepadLive.value.copy(
            leftStickX = leftX.coerceIn(-1f, 1f),
            leftStickY = leftY.coerceIn(-1f, 1f),
            rightStickX = rightX.coerceIn(-1f, 1f),
            rightStickY = rightY.coerceIn(-1f, 1f),
            l2 = l2.coerceIn(0f, 1f),
            r2 = r2.coerceIn(0f, 1f),
            pressedControls = pressed,
            deviceName = deviceName,
        )

        if (_controls.value.isEStop) return
        val cfg = activeVehicle.value?.gamepadConfig ?: GamepadConfig()
        val layer = _controls.value.activeLayer
        val axisRaw = mapOf(
            GamepadControl.L_STICK_X to leftX,
            GamepadControl.L_STICK_Y to -leftY,
            GamepadControl.R_STICK_X to rightX,
            GamepadControl.R_STICK_Y to -rightY,
            GamepadControl.L2 to l2,
            GamepadControl.R2 to r2,
        )
        var steer = _controls.value.steering
        var thrPos = 0f
        var thrNeg = 0f
        var boom = _controls.value.boomAxis
        axisRaw.forEach { (ctrl, raw) ->
            val b = cfg.bindingFor(layer, ctrl)
            val shaped = TelemetryCodec.shapeAxis(raw, b.deadzonePct, b.expoPct, b.invert)
            when (b.action) {
                GamepadAction.STEERING -> steer = shaped
                GamepadAction.THROTTLE -> thrPos = shaped.coerceAtLeast(0f)
                GamepadAction.BRAKE -> thrNeg = shaped.coerceAtLeast(0f)
                GamepadAction.BOOM, GamepadAction.STICK -> boom = shaped
                else -> {}
            }
        }
        _controls.value = _controls.value.copy(
            steering = steer.coerceIn(-1f, 1f),
            throttle = (thrPos - thrNeg).coerceIn(-1f, 1f),
            boomAxis = boom.coerceIn(-1f, 1f),
        )
    }

    fun onGamepadButtonEvent(control: GamepadControl, down: Boolean, deviceName: String) {
        setGamepadDetected(deviceName)
        val next = _gamepadLive.value.pressedControls.toMutableSet().apply {
            if (down) add(control) else remove(control)
        }
        _gamepadLive.value = _gamepadLive.value.copy(pressedControls = next, deviceName = deviceName)
        dispatchGamepadAction(control, down)
    }

    private fun dispatchGamepadAction(control: GamepadControl, down: Boolean) {
        val cfg = activeVehicle.value?.gamepadConfig ?: GamepadConfig()
        val binding = cfg.bindingFor(_controls.value.activeLayer, control)
        when (binding.action) {
            GamepadAction.LAYER_L1 -> setActiveLayer(if (down) ControlLayer.L1 else ControlLayer.STD)
            GamepadAction.LAYER_R1 -> setActiveLayer(if (down) ControlLayer.R1 else ControlLayer.STD)
            GamepadAction.HORN -> updateAux { it.copy(hornActive = down) }
            GamepadAction.BED_UP -> updateAux { it.copy(bedUp = down, bedDown = if (down) false else it.bedDown) }
            GamepadAction.BED_DOWN -> updateAux { it.copy(bedDown = down, bedUp = if (down) false else it.bedUp) }
            GamepadAction.PARKING_BRAKE -> if (down) toggleParkingBrake()
            GamepadAction.DIFF_LOCK -> if (down) toggleDiffLock()
            GamepadAction.LIGHTS -> if (down) toggleLights()
            GamepadAction.BEACON -> if (down) updateAux { it.copy(beacon = !it.beacon) }
            GamepadAction.WINCH_PTO -> if (down) updateAux { it.copy(winch = !it.winch, ptoActive = !it.ptoActive) }
            GamepadAction.PUMP_MODE -> if (down) cyclePumpMode()
            GamepadAction.BLADE_PRESET -> if (down) cycleBladePreset()
            GamepadAction.GEAR_UP -> if (down) shiftGear(1)
            GamepadAction.GEAR_DOWN -> if (down) shiftGear(-1)
            GamepadAction.GEARBOX_TOGGLE -> if (down) toggleGearboxMode()
            GamepadAction.ESTOP -> if (down) triggerEStop()
            else -> {}
        }
    }

    fun updateGamepadBinding(binding: GamepadBinding) {
        val vehicle = activeVehicle.value ?: return
        val updatedConfig = vehicle.gamepadConfig.withBinding(binding)
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(gamepadConfig = updatedConfig))
            _messages.tryEmit(UiMessageKey.GAMEPAD_SAVED)
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun resetGamepadLayer(layer: ControlLayer) {
        val vehicle = activeVehicle.value ?: return
        val updatedConfig = vehicle.gamepadConfig.resetLayer(layer)
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(gamepadConfig = updatedConfig))
            _messages.tryEmit(UiMessageKey.GAMEPAD_SAVED)
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setActiveLayer(layer: ControlLayer) {
        _controls.value = _controls.value.copy(activeLayer = layer)
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun adjustTrim(delta: Float) {
        val next = (_controls.value.steeringTrim + delta).coerceIn(-0.4f, 0.4f)
        _controls.value = _controls.value.copy(steeringTrim = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch { repository.saveVehicle(vehicle.copy(steeringTrim = next)) }
    }

    fun resetTrim() {
        _controls.value = _controls.value.copy(steeringTrim = 0f)
        emitHaptic(HapticKind.LIGHT_TICK)
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch { repository.saveVehicle(vehicle.copy(steeringTrim = 0f)) }
    }

    // --- Gearbox & Hydraulics ---
    fun toggleGearboxMode() {
        val next = if (_controls.value.gearboxMode == GearboxMode.AUTO) GearboxMode.MANUAL else GearboxMode.AUTO
        _controls.value = _controls.value.copy(gearboxMode = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch { repository.saveVehicle(vehicle.copy(gearboxMode = next)) }
        forceSendCommand()
    }

    fun setGearboxMode(mode: GearboxMode) {
        _controls.value = _controls.value.copy(gearboxMode = mode)
        emitHaptic(HapticKind.LIGHT_TICK)
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch { repository.saveVehicle(vehicle.copy(gearboxMode = mode)) }
        forceSendCommand()
    }

    fun setDirection(dir: DriveDirection) {
        _controls.value = _controls.value.copy(direction = dir)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun shiftGear(delta: Int) {
        val nextGear = (_controls.value.gear + delta).coerceIn(1, 3)
        _controls.value = _controls.value.copy(gear = nextGear)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun cyclePumpMode() {
        val modes = PumpMode.entries
        val next = modes[(modes.indexOf(_controls.value.pumpMode) + 1) % modes.size]
        _controls.value = _controls.value.copy(pumpMode = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun adjustPumpLevel(delta: Int) {
        val next = (_controls.value.pumpLevelPct + delta).coerceIn(0, 100)
        _controls.value = _controls.value.copy(pumpLevelPct = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun cycleBladePreset() {
        val items = BladePreset.entries
        val next = items[(items.indexOf(_controls.value.bladePreset) + 1) % items.size]
        setBladePreset(next)
    }

    fun setBladePreset(preset: BladePreset) {
        val curImp = _controls.value.implements
        val nextImp = when (preset) {
            BladePreset.FLOAT -> curImp.copy(plowMounted = true, plowFloat = true, plowHeightPct = 0)
            BladePreset.TRANSPORT -> curImp.copy(plowMounted = true, plowFloat = false, plowHeightPct = 100, plowAngleDeg = 0)
            else -> curImp.copy(plowMounted = true, plowFloat = false)
        }
        _controls.value = _controls.value.copy(bladePreset = preset, implements = nextImp)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun updateImplements(transform: (com.example.domain.UnimogImplementState) -> com.example.domain.UnimogImplementState) {
        val next = transform(_controls.value.implements)
        val clamped = next.copy(
            plowHeightPct = next.plowHeightPct.coerceIn(0, 100),
            plowAngleDeg = next.plowAngleDeg.coerceIn(-30, 30),
            spreaderRatePct = next.spreaderRatePct.coerceIn(0, 100),
            spreaderWidthPct = next.spreaderWidthPct.coerceIn(0, 100),
            sweeperSpeedPct = next.sweeperSpeedPct.coerceIn(0, 100),
            craneBoomPct = next.craneBoomPct.coerceIn(0, 100),
        )
        _controls.value = _controls.value.copy(implements = clamped)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun updateSnowcatState(transform: (SnowcatControlState) -> SnowcatControlState) {
        val next = transform(_controls.value.snowcat)
        val clamped = next.copy(
            tillerRpmPct = next.tillerRpmPct.coerceIn(0, 100),
            tillerPressurePct = next.tillerPressurePct.coerceIn(0, 100),
            winchTensionPct = next.winchTensionPct.coerceIn(0, 100),
            bladeHeightPct = next.bladeHeightPct.coerceIn(0, 100),
            bladeTiltDeg = next.bladeTiltDeg.coerceIn(-30, 30),
        )
        _controls.value = _controls.value.copy(snowcat = clamped)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun applySnowcatProfile(profile: SnowcatProfile) {
        val curAux = _controls.value.aux
        val curCat = _controls.value.snowcat
        val (nextCat, nextAux, nextBlade) = when (profile) {
            SnowcatProfile.GROOM -> Triple(
                curCat.copy(
                    profile = profile,
                    tillerActive = true,
                    tillerLowered = true,
                    tillerRpmPct = 75,
                    tillerPressurePct = 65,
                    slopeTracer = true,
                    autoTracer = true,
                    winchAuto = false,
                    bladeHeightPct = 15,
                    bladeTiltDeg = 0,
                ),
                curAux.copy(
                    lights = true,
                    lowBeam = true,
                    workFront = true,
                    workRear = true,
                    beacon = true,
                    parkingBrake = false,
                ),
                BladePreset.STRAIGHT,
            )
            SnowcatProfile.STEEP -> Triple(
                curCat.copy(
                    profile = profile,
                    tillerActive = true,
                    tillerLowered = true,
                    tillerRpmPct = 85,
                    tillerPressurePct = 75,
                    slopeTracer = true,
                    autoTracer = false,
                    winchAuto = true,
                    winchTensionPct = 70,
                    bladeHeightPct = 20,
                ),
                curAux.copy(
                    lights = true,
                    lowBeam = true,
                    workFront = true,
                    workRear = true,
                    beacon = true,
                    winch = true,
                    diffLock = true,
                    parkingBrake = false,
                ),
                BladePreset.STRAIGHT,
            )
            SnowcatProfile.PARK -> Triple(
                curCat.copy(
                    profile = profile,
                    tillerActive = true,
                    tillerLowered = false,
                    tillerRpmPct = 45,
                    tillerPressurePct = 40,
                    slopeTracer = false,
                    autoTracer = false,
                    winchAuto = false,
                    bladeHeightPct = 25,
                ),
                curAux.copy(
                    lights = true,
                    lowBeam = true,
                    workFront = true,
                    roofBar = true,
                    beacon = true,
                    parkingBrake = false,
                ),
                BladePreset.V_PLOW,
            )
            SnowcatProfile.TRANSIT -> Triple(
                curCat.copy(
                    profile = profile,
                    tillerActive = false,
                    tillerLowered = false,
                    slopeTracer = false,
                    autoTracer = false,
                    winchAuto = false,
                    bladeHeightPct = 100,
                    bladeTiltDeg = 0,
                ),
                curAux.copy(
                    lights = true,
                    lowBeam = true,
                    workFront = false,
                    workRear = false,
                    roofBar = false,
                    beacon = true,
                    winch = false,
                    parkingBrake = false,
                ),
                BladePreset.TRANSPORT,
            )
        }
        _controls.value = _controls.value.copy(
            snowcat = nextCat,
            aux = nextAux,
            bladePreset = nextBlade,
        )
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun cycleTrackMode() {
        val items = TrackControlMode.entries
        val next = items[(items.indexOf(_controls.value.trackMode) + 1) % items.size]
        _controls.value = _controls.value.copy(trackMode = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun toggleExcavatorLayout() {
        val next = if (_controls.value.excavatorLayout == ExcavatorLayout.ISO) ExcavatorLayout.SAE else ExcavatorLayout.ISO
        _controls.value = _controls.value.copy(excavatorLayout = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    // --- Ignition Switch & Start/Stop Simulation ---
    fun cycleIgnitionKey() {
        when (_controls.value.ignitionState) {
            IgnitionState.OFF -> {
                ignitionJob?.cancel()
                _controls.value = _controls.value.copy(
                    ignitionState = IgnitionState.ACC,
                    ignitionProgress = 0f,
                    throttle = 0f,
                    aux = _controls.value.aux.copy(engineRunning = false),
                )
                emitHaptic(HapticKind.LIGHT_TICK)
                forceSendCommand()
            }
            IgnitionState.ACC -> startIgnitionSequence()
            IgnitionState.RUNNING -> stopIgnitionSequence()
            IgnitionState.CRANKING, IgnitionState.STOPPING -> Unit
        }
    }

    fun startIgnitionSequence() {
        val current = _controls.value.ignitionState
        if (current == IgnitionState.CRANKING || current == IgnitionState.RUNNING) return
        ignitionJob?.cancel()
        ignitionJob = viewModelScope.launch {
            _controls.value = _controls.value.copy(
                ignitionState = IgnitionState.CRANKING,
                ignitionProgress = 0f,
                throttle = 0f,
                aux = _controls.value.aux.copy(engineRunning = false),
            )
            forceSendCommand()
            val totalSteps = 14
            for (step in 1..totalSteps) {
                delay(95L)
                _controls.value = _controls.value.copy(
                    ignitionProgress = step.toFloat() / totalSteps.toFloat(),
                )
                if (step % 3 == 1) emitHaptic(HapticKind.LIGHT_TICK)
            }
            _controls.value = _controls.value.copy(
                ignitionState = IgnitionState.RUNNING,
                ignitionProgress = 1f,
                aux = _controls.value.aux.copy(engineRunning = true),
            )
            emitHaptic(HapticKind.HEAVY_STOP)
            forceSendCommand()
        }
    }

    fun stopIgnitionSequence() {
        val current = _controls.value.ignitionState
        if (current == IgnitionState.OFF || current == IgnitionState.STOPPING) return
        ignitionJob?.cancel()
        if (current == IgnitionState.ACC) {
            _controls.value = _controls.value.copy(
                ignitionState = IgnitionState.OFF,
                ignitionProgress = 0f,
                throttle = 0f,
                aux = _controls.value.aux.copy(engineRunning = false),
            )
            emitHaptic(HapticKind.LIGHT_TICK)
            forceSendCommand()
            return
        }
        ignitionJob = viewModelScope.launch {
            _controls.value = _controls.value.copy(
                ignitionState = IgnitionState.STOPPING,
                ignitionProgress = 1f,
                throttle = 0f,
                aux = _controls.value.aux.copy(engineRunning = false),
            )
            emitHaptic(HapticKind.LIGHT_TICK)
            forceSendCommand()
            val totalSteps = 9
            for (step in 1..totalSteps) {
                delay(90L)
                _controls.value = _controls.value.copy(
                    ignitionProgress = 1f - (step.toFloat() / totalSteps.toFloat()),
                )
            }
            _controls.value = _controls.value.copy(
                ignitionState = IgnitionState.OFF,
                ignitionProgress = 0f,
                throttle = 0f,
                aux = _controls.value.aux.copy(engineRunning = false),
            )
            emitHaptic(HapticKind.HEAVY_STOP)
            forceSendCommand()
        }
    }

    // --- SmartPad Toggles ---
    fun updateAux(transform: (AuxState) -> AuxState) {
        val prev = _controls.value.aux
        val next = transform(prev)
        if (!prev.engineRunning && next.engineRunning && _controls.value.ignitionState != IgnitionState.RUNNING) {
            startIgnitionSequence()
            return
        }
        if (prev.engineRunning && !next.engineRunning && _controls.value.ignitionState == IgnitionState.RUNNING) {
            stopIgnitionSequence()
            return
        }
        _controls.value = _controls.value.copy(aux = next)
        emitHaptic(HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    fun toggleLights() = updateAux { it.copy(lights = !it.lights, lowBeam = !it.lowBeam) }
    fun toggleDiffLock() = updateAux { it.copy(diffLock = !it.diffLock) }
    fun toggleWinch() = updateAux { it.copy(winch = !it.winch) }
    fun toggleParkingBrake() = updateAux { it.copy(parkingBrake = !it.parkingBrake) }

    fun triggerEStop() {
        val currentlyHalted = _controls.value.isEStop
        _controls.value = _controls.value.copy(isEStop = !currentlyHalted, throttle = 0f)
        emitHaptic(if (!currentlyHalted) HapticKind.HEAVY_STOP else HapticKind.LIGHT_TICK)
        forceSendCommand()
    }

    private fun forceSendCommand() {
        val latest = _controls.value
        val vehicle = activeVehicle.value
        val capFactor = ((vehicle?.throttleLimitPct ?: 100) / 100f).coerceIn(0.25f, 1f)
        val dirSign = when (latest.direction) {
            DriveDirection.D -> 1f; DriveDirection.N -> 0f; DriveDirection.R -> -1f
        }
        val steerCmd = (latest.steering + latest.steeringTrim).coerceIn(-1f, 1f)
        val rearCh = vehicle?.channels?.firstOrNull { it.mode == ChannelMode.REAR_STEER }
        val rearSteerCmd = MogKitPresets.computeRearSteer(steerCmd, rearCh)
        transportManager.sendControlCommand(
            ControlCommand(
                throttle = if (latest.isEStop || latest.aux.parkingBrake || !latest.ignitionState.allowsDrive) 0f else latest.throttle * capFactor * dirSign,
                steering = steerCmd,
                rearSteering = rearSteerCmd,
                boomAxis = latest.boomAxis,
                gear = latest.gear,
                gearboxMode = latest.gearboxMode,
                direction = latest.direction,
                pumpMode = latest.pumpMode,
                pumpLevelPct = latest.pumpLevelPct,
                bladePreset = latest.bladePreset,
                trackMode = latest.trackMode,
                excavatorLayout = latest.excavatorLayout,
                aux = latest.aux,
                implements = latest.implements,
                snowcat = latest.snowcat,
                ignitionState = latest.ignitionState,
                eStop = latest.isEStop,
            ),
            forceLog = true,
        )
    }

    // --- Telemetry Dashboard & Receiver Channel Config ---
    fun toggleTelemetrySensor(sensor: TelemetrySensor) {
        val vehicle = activeVehicle.value ?: return
        val next = vehicle.enabledSensors.toMutableSet().apply {
            if (contains(sensor)) remove(sensor) else add(sensor)
        }
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(enabledSensors = next))
        }
    }

    fun updateChannelConfig(updated: ChannelConfig, sendToRx: Boolean = true) {
        val vehicle = activeVehicle.value ?: return
        val list = vehicle.channels.map { if (it.channel == updated.channel) updated else it }
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(channels = list))
            if (sendToRx) {
                transportManager.sendRawPayload(TelemetryCodec.encodeChannelConfig(updated))
            }
            _messages.tryEmit(UiMessageKey.CHANNEL_SAVED)
        }
    }

    fun updateSmartPadConfig(config: SmartPadConfig) {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(smartPadConfig = config.normalizeWithDefaults(vehicle.chassisType)))
            _messages.tryEmit(UiMessageKey.SMARTPAD_SAVED)
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun resetSmartPadToClassDefault() {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch {
            repository.saveVehicle(vehicle.copy(smartPadConfig = SmartPadConfig.defaultFor(vehicle.chassisType)))
            _messages.tryEmit(UiMessageKey.PRESET_APPLIED)
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun applyChassisPresetToActive(chassis: ChassisType) {
        val vehicle = activeVehicle.value ?: return
        val p = ChassisPreset.forChassis(chassis)
        viewModelScope.launch {
            repository.saveVehicle(
                vehicle.copy(
                    chassisType = chassis,
                    cellCount = p.cellCount,
                    lowVoltAlert = p.lowVoltAlert,
                    criticalVoltAlert = p.criticalVoltAlert,
                    maxMotorTempC = p.maxMotorTempC,
                    throttleLimitPct = p.throttleLimitPct,
                    gearboxMode = p.gearboxMode,
                    enabledSensors = p.enabledSensors,
                    channels = p.channels,
                    gamepadConfig = p.gamepadConfig,
                    smartPadConfig = p.smartPadConfig,
                )
            )
            _messages.tryEmit(UiMessageKey.PRESET_APPLIED)
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    // --- Recording ---
    fun toggleRecording() {
        if (_controls.value.isRecording) stopRecordingAndSave() else startRecording()
    }

    private fun startRecording() {
        val conn = connectionState.value
        if (!conn.isConnected) return
        val vehicle = activeVehicle.value ?: return
        recordingStartMs = System.currentTimeMillis()
        recordingBuffer = mutableListOf()
        recordingVehicle = vehicle
        recordingProtocolId = conn.protocol?.id ?: TransportProtocol.BENCH_TEST.id
        recordingIsBench = conn.isBenchTest
        recPeakSpeed = 0f
        recMinVolt = Float.MAX_VALUE
        recPeakTemp = 0f
        recMinRssi = 0

        _controls.value = _controls.value.copy(isRecording = true, recordingDurationMs = 0L, recordingSamples = 0)
        emitHaptic(HapticKind.LIGHT_TICK)

        recordJob?.cancel()
        recordJob = viewModelScope.launch {
            while (isActive) {
                if (!connectionState.value.isConnected) {
                    stopRecordingAndSave()
                    break
                }
                val now = System.currentTimeMillis()
                val offset = (now - recordingStartMs).coerceAtLeast(0L)
                val p = telemetry.value
                val ctrl = _controls.value
                recPeakSpeed = max(recPeakSpeed, p.speedKmh)
                if (p.voltageV > 0.1f) recMinVolt = min(recMinVolt, p.voltageV)
                recPeakTemp = max(recPeakTemp, p.motorTempC)
                recMinRssi = if (recMinRssi == 0) p.rssiDbm else min(recMinRssi, p.rssiDbm)

                recordingBuffer.add(
                    TelemetrySample(
                        sessionId = 0L,
                        offsetMs = offset,
                        speedKmh = p.speedKmh,
                        voltageV = p.voltageV,
                        currentA = p.currentA,
                        motorTempC = p.motorTempC,
                        escTempC = p.escTempC,
                        rssiDbm = p.rssiDbm,
                        pitchDeg = p.pitchDeg,
                        rollDeg = p.rollDeg,
                        headingDeg = p.headingDeg,
                        throttleCmd = ctrl.throttle,
                        steeringCmd = ctrl.steering,
                    )
                )
                _controls.value = _controls.value.copy(
                    recordingDurationMs = offset,
                    recordingSamples = recordingBuffer.size,
                )
                delay(500L)
            }
        }
    }

    private fun stopRecordingAndSave() {
        recordJob?.cancel()
        recordJob = null
        val snapshot = recordingBuffer.toList()
        val vehicle = recordingVehicle
        val start = recordingStartMs
        val end = System.currentTimeMillis()
        _controls.value = _controls.value.copy(isRecording = false, recordingDurationMs = 0L, recordingSamples = 0)
        if (snapshot.isEmpty() || vehicle == null) return

        val session = TelemetrySession(
            vehicleId = vehicle.id,
            vehicleName = vehicle.name,
            protocolId = recordingProtocolId,
            isBenchTest = recordingIsBench,
            startTimeMs = start,
            endTimeMs = end,
            durationMs = (end - start).coerceAtLeast(500L),
            sampleCount = snapshot.size,
            peakSpeedKmh = recPeakSpeed,
            minVoltageV = if (recMinVolt == Float.MAX_VALUE) 0f else recMinVolt,
            peakMotorTempC = recPeakTemp,
            minRssiDbm = recMinRssi,
        )
        viewModelScope.launch {
            val sessionId = repository.createSession(session)
            repository.saveSamples(snapshot.map { it.copy(sessionId = sessionId) })
            _messages.tryEmit(UiMessageKey.SESSION_SAVED)
        }
    }

    // --- Transports ---
    fun startBenchTest(scenario: BenchScenario = activeBenchScenario.value) {
        val v = activeVehicle.value
        transportManager.startBenchTest(scenario, v?.cellCount ?: 3, v?.name ?: "TerraCore Rig")
        _controls.value = _controls.value.copy(isEStop = false, throttle = 0f, steering = 0f)
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun selectBenchScenario(scenario: BenchScenario) {
        val v = activeVehicle.value
        transportManager.updateBenchScenario(scenario, v?.name ?: "TerraCore Rig")
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun connectWifi(protocol: TransportProtocol, host: String, port: Int, saveToVehicle: Boolean) {
        val current = activeVehicle.value
        val matched = TelemetryCodec.findMatchingVehicle(vehicles.value, protocol, host, port)
        val target = when {
            saveToVehicle && current != null -> {
                val updated = current.copy(protocol = protocol, endpoint = host, port = port)
                viewModelScope.launch { repository.saveVehicle(updated) }
                updated
            }
            matched != null -> {
                applyMatchedVehicle(matched, announce = matched.id != current?.id)
                matched
            }
            else -> current
        }
        transportManager.connectWifi(protocol, host, port, target?.name ?: host, target?.cellCount ?: 3)
    }

    fun connectBluetooth(
        protocol: TransportProtocol,
        device: DiscoveredDevice,
        saveToVehicle: Boolean = false,
    ) {
        val current = activeVehicle.value
        val matched = TelemetryCodec.findMatchingVehicle(vehicles.value, protocol, device.address)
        val target = when {
            matched != null -> {
                applyMatchedVehicle(matched, announce = matched.id != current?.id)
                matched
            }
            (saveToVehicle || (current != null && current.endpoint.isBlank())) && current != null -> {
                val updated = current.copy(protocol = protocol, endpoint = device.address, port = 0)
                viewModelScope.launch { repository.saveVehicle(updated) }
                updated
            }
            else -> current
        }
        transportManager.connectBluetooth(protocol, device.address, device.name, target?.cellCount ?: 3)
    }

    private fun applyMatchedVehicle(matched: VehicleProfile, announce: Boolean) {
        viewModelScope.launch { prefsRepository.setActiveVehicleId(matched.id) }
        transportManager.setCellCount(matched.cellCount)
        _controls.value = _controls.value.copy(
            steeringTrim = matched.steeringTrim,
            gearboxMode = matched.gearboxMode,
        )
        if (announce) {
            _autoLoadedModelName.tryEmit(matched.name)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    fun requestConfigFromRx() {
        val conn = connectionState.value
        if (!conn.isConnected || conn.isBenchTest) return
        rxSyncJob?.cancel()
        rxSyncJob = viewModelScope.launch {
            rxConfigReceivedForLink = false
            _isSyncingRxConfig.value = true
            transportManager.sendRawPayload(TelemetryCodec.encodeConfigRequest())
            delay(1500L)
            _isSyncingRxConfig.value = false
        }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    private suspend fun applyDownloadedModelConfig(incoming: VehicleProfile) {
        val conn = connectionState.value
        val liveProtocol = conn.protocol?.takeUnless { it == TransportProtocol.BENCH_TEST } ?: incoming.protocol
        val liveEndpoint = conn.endpoint?.trim()?.takeIf { it.isNotEmpty() && it != "LOCAL-SIM" } ?: incoming.endpoint
        val livePort = if (liveProtocol.isBluetooth) 0 else if (incoming.port > 0) incoming.port else liveProtocol.defaultPort

        val allVehicles = vehicles.value
        val existingByEndpoint = if (liveEndpoint.isNotBlank()) {
            TelemetryCodec.findMatchingVehicle(allVehicles, liveProtocol, liveEndpoint, livePort)
        } else {
            null
        }
        val existing = existingByEndpoint
            ?: TelemetryCodec.findMatchingVehicleByIdentity(allVehicles, incoming.name)

        val preservedImage = when {
            incoming.customImagePath.isNotBlank() -> incoming.customImagePath
            existing != null -> existing.customImagePath
            else -> ""
        }
        val merged = incoming.copy(
            id = existing?.id ?: 0L,
            protocol = liveProtocol,
            endpoint = liveEndpoint,
            port = livePort,
            customImagePath = preservedImage,
            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis(),
        )
        val savedId = repository.saveVehicle(merged)
        val finalProfile = merged.copy(id = savedId)
        prefsRepository.setActiveVehicleId(savedId)
        transportManager.setCellCount(finalProfile.cellCount)
        _controls.value = _controls.value.copy(
            steeringTrim = finalProfile.steeringTrim,
            gearboxMode = finalProfile.gearboxMode,
        )
        _rxConfigSyncedName.tryEmit(finalProfile.name)
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    private suspend fun applyDownloadedChannelConfig(channelCfg: ChannelConfig) {
        val vehicle = activeVehicle.value ?: return
        val existingIdx = vehicle.channels.indexOfFirst { it.channel == channelCfg.channel }
        val updatedChannels = if (existingIdx >= 0) {
            vehicle.channels.toMutableList().apply {
                this[existingIdx] = channelCfg.copy(
                    name = if (channelCfg.name == "CH ${channelCfg.channel}") this[existingIdx].name else channelCfg.name
                )
            }
        } else {
            (vehicle.channels + channelCfg).sortedBy { it.channel }
        }
        repository.saveVehicle(vehicle.copy(channels = updatedChannels))
        rxChannelToastJob?.cancel()
        rxChannelToastJob = viewModelScope.launch {
            delay(450L)
            _rxConfigSyncedName.tryEmit(vehicle.name)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    private fun pushVehicleChannelsToRx(vehicle: VehicleProfile) {
        vehicle.channels.forEach { ch ->
            transportManager.sendRawPayload(TelemetryCodec.encodeChannelConfig(ch))
        }
    }

    fun disconnect() {
        if (_controls.value.isRecording) stopRecordingAndSave()
        rxSyncJob?.cancel()
        rxChannelToastJob?.cancel()
        syncedConnectionKey = null
        syncedRxIdentity = null
        rxConfigReceivedForLink = false
        _isSyncingRxConfig.value = false
        _rxConfigSynced.value = false
        transportManager.disconnectAll()
        _controls.value = _controls.value.copy(throttle = 0f, steering = 0f, isEStop = false)
    }

    fun sendRawConsole(payload: String) = transportManager.sendRawPayload(payload)

    fun clearPacketConsole() {
        transportManager.clearLogs()
        _messages.tryEmit(UiMessageKey.CONSOLE_CLEARED)
    }

    // --- Garage ---
    fun selectActiveVehicle(id: Long) {
        viewModelScope.launch { prefsRepository.setActiveVehicleId(id) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun saveVehicle(profile: VehicleProfile) {
        viewModelScope.launch {
            val savedId = repository.saveVehicle(profile)
            if (profile.id == 0L) prefsRepository.setActiveVehicleId(savedId)
            _messages.tryEmit(UiMessageKey.VEHICLE_SAVED)
        }
    }

    fun deleteVehicle(id: Long) {
        viewModelScope.launch {
            repository.deleteVehicle(id)
            _messages.tryEmit(UiMessageKey.VEHICLE_DELETED)
        }
    }

    fun seedAllTestModels() {
        viewModelScope.launch {
            val added = repository.seedMissingTestProfiles()
            _messages.tryEmit(if (added > 0) UiMessageKey.TEST_FLEET_ADDED else UiMessageKey.TEST_FLEET_COMPLETE)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    fun addMogKitProfile(variant: MogKitVariant) {
        viewModelScope.launch {
            val existing = vehicles.value.firstOrNull {
                it.name.equals(variant.displayName, ignoreCase = true)
            }
            val profile = MogKitPresets.buildProfile(variant)
            val savedId = if (existing != null) {
                val updated = profile.copy(
                    id = existing.id,
                    endpoint = existing.endpoint,
                    port = existing.port,
                    protocol = existing.protocol,
                    customImagePath = existing.customImagePath.ifBlank { profile.customImagePath },
                    createdAtMs = existing.createdAtMs,
                )
                repository.saveVehicle(updated)
            } else {
                repository.saveVehicle(profile)
            }
            prefsRepository.setActiveVehicleId(savedId)
            _messages.tryEmit(UiMessageKey.MOG_PROFILE_ADDED)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    // --- Logs ---
    fun observeSession(sessionId: Long) = repository.observeSession(sessionId)
    fun observeSamples(sessionId: Long) = repository.observeSamples(sessionId)

    fun saveSessionNotes(sessionId: Long, notes: String) {
        viewModelScope.launch {
            repository.updateSessionNotes(sessionId, notes)
            _messages.tryEmit(UiMessageKey.NOTES_SAVED)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            _messages.tryEmit(UiMessageKey.SESSION_DELETED)
        }
    }

    fun notifyCsvReady() {
        _messages.tryEmit(UiMessageKey.CSV_READY)
    }

    // --- Settings ---
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepository.setLanguage(language) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setUnitSystem(units: UnitSystem) {
        viewModelScope.launch { prefsRepository.setUnitSystem(units) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setShowOnScreenJoysticks(show: Boolean) {
        viewModelScope.launch { prefsRepository.setShowOnScreenJoysticks(show) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setSimplifiedMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setSimplifiedMode(enabled) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setGamepadType(type: GamepadType) {
        viewModelScope.launch { prefsRepository.setGamepadType(type) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setKeepScreenOn(enabled) }
    }

    // --- Onboarding & Config Import/Export ---
    fun completeOnboarding() {
        viewModelScope.launch { prefsRepository.setOnboardingCompleted(true) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun reopenOnboarding() {
        viewModelScope.launch { prefsRepository.setOnboardingCompleted(false) }
        emitHaptic(HapticKind.LIGHT_TICK)
    }

    fun completeOnboardingWithVehicle(profile: VehicleProfile) {
        viewModelScope.launch {
            val savedId = repository.saveVehicle(profile.copy(id = 0L))
            prefsRepository.setActiveVehicleId(savedId)
            prefsRepository.setOnboardingCompleted(true)
            _messages.tryEmit(UiMessageKey.VEHICLE_SAVED)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    fun importVehicleConfig(profile: VehicleProfile, completeOnboarding: Boolean = false) {
        viewModelScope.launch {
            val savedId = repository.saveVehicle(profile.copy(id = 0L))
            prefsRepository.setActiveVehicleId(savedId)
            if (completeOnboarding) {
                prefsRepository.setOnboardingCompleted(true)
            }
            _messages.tryEmit(UiMessageKey.CONFIG_IMPORTED)
            emitHaptic(HapticKind.LIGHT_TICK)
        }
    }

    fun notifyConfigExported() {
        _messages.tryEmit(UiMessageKey.CONFIG_EXPORTED)
    }

    fun notifyConfigImportError() {
        _messages.tryEmit(UiMessageKey.CONFIG_IMPORT_ERROR)
    }

    private fun emitHaptic(kind: HapticKind) {
        if (preferences.value.hapticsEnabled) _haptics.tryEmit(kind)
    }

    override fun onCleared() {
        super.onCleared()
        recordJob?.cancel()
        ignitionJob?.cancel()
        rxSyncJob?.cancel()
        rxChannelToastJob?.cancel()
    }

    companion object {
        fun factory(
            repository: TerraCoreRepository,
            prefsRepository: PreferencesRepository,
            transportManager: TelemetryTransportManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository, prefsRepository, transportManager) as T
            }
        }
    }
}
