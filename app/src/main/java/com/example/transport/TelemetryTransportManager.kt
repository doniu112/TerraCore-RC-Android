package com.example.transport

import android.content.Context
import com.example.domain.BenchScenario
import com.example.domain.ConnectionState
import com.example.domain.ControlCommand
import com.example.domain.DiscoveredDevice
import com.example.domain.FrameDirection
import com.example.domain.LinkStatus
import com.example.domain.RawFrameLog
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TransportProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.util.concurrent.atomic.AtomicLong

internal const val MAX_RX_LINE_CHARS = 32_768

internal fun BufferedReader.readBoundedLine(maxChars: Int = MAX_RX_LINE_CHARS): String? {
    val sb = StringBuilder()
    var overflow = false
    while (true) {
        val code = read()
        if (code == -1) {
            return if (sb.isEmpty() && !overflow) null else if (overflow) "" else sb.toString()
        }
        val ch = code.toChar()
        if (ch == '\n') {
            return if (overflow) "" else sb.toString()
        }
        if (ch == '\r') continue
        if (!overflow) {
            if (sb.length < maxChars) {
                sb.append(ch)
            } else {
                overflow = true
                sb.clear()
            }
        }
    }
}

class TelemetryTransportManager(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val frameSeq = AtomicLong(1L)
    private var activeCellCount: Int = 3
    private var lastRxLogMs: Long = 0L
    private var lastTxLogMs: Long = 0L

    private val _connectionState = MutableStateFlow(ConnectionState())
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetryPacket())
    val telemetry: StateFlow<TelemetryPacket> = _telemetry.asStateFlow()

    private val _frameLogs = MutableStateFlow<List<RawFrameLog>>(emptyList())
    val frameLogs: StateFlow<List<RawFrameLog>> = _frameLogs.asStateFlow()

    private val _activeBenchScenario = MutableStateFlow(BenchScenario.FLAT_TRACK)
    val activeBenchScenario: StateFlow<BenchScenario> = _activeBenchScenario.asStateFlow()

    private val _rxIdentity = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val rxIdentity: SharedFlow<String> = _rxIdentity.asSharedFlow()

    private val _rxConfig = MutableSharedFlow<TelemetryCodec.ReceiverConfigPayload>(extraBufferCapacity = 16)
    val rxConfig: SharedFlow<TelemetryCodec.ReceiverConfigPayload> = _rxConfig.asSharedFlow()

    private val bluetoothClient = BluetoothTransportClient(
        context = context,
        scope = scope,
        onState = { state -> updateConnectionState(state) },
        onRxLine = { line -> handleRxLine(line) },
        onTxLine = { line -> appendLog(FrameDirection.TX, line) },
    )

    private val wifiClient = WifiTransportClient(
        scope = scope,
        onState = { state -> updateConnectionState(state) },
        onRxLine = { line -> handleRxLine(line) },
        onTxLine = { line -> appendLog(FrameDirection.TX, line) },
    )

    private val benchSession = BenchTestSession(
        scope = scope,
        onState = { state -> updateConnectionState(state) },
        onPacket = { pkt, json ->
            _telemetry.value = pkt
            val now = System.currentTimeMillis()
            if (now - lastRxLogMs >= 800L) {
                lastRxLogMs = now
                appendLog(FrameDirection.RX, json)
            }
        },
        onTxLog = { json -> appendLog(FrameDirection.TX, json) },
    )

    val pairedDevices: StateFlow<List<DiscoveredDevice>> = bluetoothClient.pairedDevices
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = bluetoothClient.discoveredDevices
    val isScanning: StateFlow<Boolean> = bluetoothClient.isScanning

    fun setCellCount(cells: Int) {
        activeCellCount = cells.coerceIn(1, 6)
    }

    fun hasBluetoothScanPermission(): Boolean = bluetoothClient.hasScanPermission()
    fun hasBluetoothConnectPermission(): Boolean = bluetoothClient.hasConnectPermission()
    fun isBluetoothEnabled(): Boolean = bluetoothClient.isBluetoothEnabled()
    fun bluetoothRequiredPermissions(): Array<String> = bluetoothClient.requiredPermissions()
    fun refreshPairedDevices() = bluetoothClient.refreshPairedDevices()
    fun startBluetoothScan(protocol: TransportProtocol) = bluetoothClient.startScan(protocol)
    fun stopBluetoothScan() = bluetoothClient.stopScan()

    fun connectBluetooth(protocol: TransportProtocol, address: String, name: String, cellCount: Int) {
        disconnectAll()
        activeCellCount = cellCount
        appendLog(FrameDirection.SYS, "Connecting ${protocol.label} -> $name ($address)")
        bluetoothClient.connect(protocol, address, name)
    }

    fun connectWifi(protocol: TransportProtocol, host: String, port: Int, targetName: String, cellCount: Int) {
        disconnectAll()
        activeCellCount = cellCount
        appendLog(FrameDirection.SYS, "Connecting ${protocol.label} -> $host:$port")
        wifiClient.connect(protocol, host, port, targetName)
    }

    fun startBenchTest(scenario: BenchScenario, cellCount: Int, vehicleName: String) {
        disconnectAll()
        activeCellCount = cellCount
        _activeBenchScenario.value = scenario
        appendLog(FrameDirection.SYS, "BENCH TEST STARTED ($vehicleName / ${scenario.id})")
        benchSession.start(scenario, cellCount, vehicleName)
    }

    fun updateBenchScenario(scenario: BenchScenario, vehicleName: String) {
        _activeBenchScenario.value = scenario
        if (_connectionState.value.isBenchTest) {
            appendLog(FrameDirection.SYS, "Bench scenario -> ${scenario.id}")
            benchSession.switchScenario(scenario, vehicleName)
        }
    }

    fun sendControlCommand(cmd: ControlCommand, forceLog: Boolean = false) {
        val state = _connectionState.value
        if (!state.isConnected) return
        val json = TelemetryCodec.encodeCommand(cmd)
        val now = System.currentTimeMillis()
        val shouldLog = forceLog || (now - lastTxLogMs >= 900L)
        if (shouldLog) lastTxLogMs = now

        when {
            state.isBenchTest -> benchSession.sendCommand(cmd, json, forceLog = shouldLog)
            state.protocol?.isWifi == true -> wifiClient.send(json, logFrame = shouldLog)
            state.protocol?.isBluetooth == true -> bluetoothClient.send(json, logFrame = shouldLog)
        }
    }

    fun sendRawPayload(raw: String) {
        val state = _connectionState.value
        if (!state.isConnected || raw.isBlank()) return
        when {
            state.isBenchTest -> benchSession.sendRaw(raw)
            state.protocol?.isWifi == true -> wifiClient.send(raw, logFrame = true)
            state.protocol?.isBluetooth == true -> bluetoothClient.send(raw, logFrame = true)
        }
    }

    fun disconnectAll() {
        benchSession.stop()
        wifiClient.disconnect()
        bluetoothClient.disconnect()
        if (_connectionState.value.status != LinkStatus.DISCONNECTED) {
            appendLog(FrameDirection.SYS, "Disconnected")
        }
        _connectionState.value = ConnectionState()
        _telemetry.value = TelemetryPacket()
    }

    fun clearLogs() {
        _frameLogs.value = emptyList()
    }

    private fun updateConnectionState(state: ConnectionState) {
        _connectionState.value = state
        if (state.status == LinkStatus.ERROR && !state.errorMessage.isNullOrBlank()) {
            appendLog(FrameDirection.SYS, "ERR: ${state.errorMessage}")
        }
    }

    private fun handleRxLine(line: String) {
        if (line.length > MAX_RX_LINE_CHARS) return
        val cfg = TelemetryCodec.parseReceiverConfig(line)
        if (cfg != null) {
            _rxConfig.tryEmit(cfg)
            appendLog(FrameDirection.RX, line)
            return
        }
        val packet = TelemetryCodec.parsePacket(line, activeCellCount)
        if (packet != null) {
            _telemetry.value = packet
        }
        TelemetryCodec.parseReceiverIdentity(line)?.let { rxId ->
            _rxIdentity.tryEmit(rxId)
        }
        val now = System.currentTimeMillis()
        if (now - lastRxLogMs >= 250L || packet == null) {
            lastRxLogMs = now
            appendLog(FrameDirection.RX, line)
        }
    }

    private fun appendLog(direction: FrameDirection, payload: String) {
        val entry = RawFrameLog(
            id = frameSeq.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            direction = direction,
            payload = payload.take(240),
        )
        val updated = (_frameLogs.value + entry).takeLast(120)
        _frameLogs.value = updated
    }
}
