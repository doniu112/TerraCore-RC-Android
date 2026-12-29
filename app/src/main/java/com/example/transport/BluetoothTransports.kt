package com.example.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.ConnectionState
import com.example.domain.DiscoveredDevice
import com.example.domain.LinkStatus
import com.example.domain.TransportProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
private val BLE_UART_SERVICE: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
private val BLE_UART_RX_CHAR: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
private val BLE_UART_TX_CHAR: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
private const val MAX_BLE_RX_BUFFER_CHARS = 16_384

class BluetoothTransportClient(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onState: (ConnectionState) -> Unit,
    private val onRxLine: (String) -> Unit,
    private val onTxLine: (String) -> Unit,
) {
    private val btManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = btManager?.adapter

    private val _pairedDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val pairedDevices: StateFlow<List<DiscoveredDevice>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var sppSocket: BluetoothSocket? = null
    private var sppOut: OutputStream? = null
    private var sppJob: Job? = null

    private var gatt: BluetoothGatt? = null
    private var bleWriteChar: BluetoothGattCharacteristic? = null
    private var activeProtocol: TransportProtocol? = null
    private val bleRxBuffer = StringBuilder()

    private var receiverRegistered = false
    private val classicReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != BluetoothDevice.ACTION_FOUND) return
            if (!hasConnectPermission()) return
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, -70).toInt()
            device?.let { d ->
                val name = d.name ?: "RC Device (${d.address.takeLast(5)})"
                upsertDiscovered(
                    DiscoveredDevice(
                        name = name,
                        address = d.address,
                        rssiDbm = rssi,
                        isPaired = d.bondState == BluetoothDevice.BOND_BONDED,
                        isBleCapable = d.type == BluetoothDevice.DEVICE_TYPE_LE || d.type == BluetoothDevice.DEVICE_TYPE_DUAL,
                    )
                )
            }
        }
    }

    private val bleScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (!hasConnectPermission()) return
            val device = result.device ?: return
            val name = device.name ?: result.scanRecord?.deviceName ?: "BLE Node (${device.address.takeLast(5)})"
            upsertDiscovered(
                DiscoveredDevice(
                    name = name,
                    address = device.address,
                    rssiDbm = result.rssi,
                    isPaired = device.bondState == BluetoothDevice.BOND_BONDED,
                    isBleCapable = true,
                )
            )
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        if (!hasConnectPermission() || !isBluetoothEnabled()) {
            _pairedDevices.value = emptyList()
            return
        }
        val list = runCatching {
            adapter?.bondedDevices?.map { d ->
                DiscoveredDevice(
                    name = d.name ?: "Paired RC (${d.address.takeLast(5)})",
                    address = d.address,
                    rssiDbm = -55,
                    isPaired = true,
                    isBleCapable = d.type == BluetoothDevice.DEVICE_TYPE_LE || d.type == BluetoothDevice.DEVICE_TYPE_DUAL,
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())
        _pairedDevices.value = list
    }

    @SuppressLint("MissingPermission")
    fun startScan(protocol: TransportProtocol) {
        if (!hasScanPermission() || !hasConnectPermission() || !isBluetoothEnabled()) return
        stopScan()
        refreshPairedDevices()
        _discoveredDevices.value = emptyList()
        _isScanning.value = true

        if (protocol == TransportProtocol.BLUETOOTH_BLE) {
            runCatching { adapter?.bluetoothLeScanner?.startScan(bleScanCallback) }
        } else {
            if (!receiverRegistered) {
                runCatching {
                    context.registerReceiver(classicReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
                    receiverRegistered = true
                }
            }
            runCatching { adapter?.startDiscovery() }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!_isScanning.value) return
        _isScanning.value = false
        if (hasScanPermission()) {
            runCatching { adapter?.bluetoothLeScanner?.stopScan(bleScanCallback) }
            runCatching { adapter?.cancelDiscovery() }
        }
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(classicReceiver) }
            receiverRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(protocol: TransportProtocol, address: String, name: String) {
        if (!hasConnectPermission() || !isBluetoothEnabled()) {
            onState(ConnectionState(status = LinkStatus.ERROR, protocol = protocol, errorMessage = "Bluetooth permission or adapter unavailable"))
            return
        }
        stopScan()
        disconnect()
        activeProtocol = protocol
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull() ?: run {
            onState(ConnectionState(status = LinkStatus.ERROR, protocol = protocol, errorMessage = "Invalid Bluetooth address"))
            return
        }
        onState(ConnectionState(status = LinkStatus.CONNECTING, protocol = protocol, targetName = name, endpoint = address))

        if (protocol == TransportProtocol.BLUETOOTH_BLE) {
            connectBle(device, name, address)
        } else {
            connectSpp(device, name, address)
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectSpp(device: BluetoothDevice, name: String, address: String) {
        sppJob = scope.launch(Dispatchers.IO) {
            try {
                val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()
                sppSocket = socket
                sppOut = socket.outputStream
                onState(
                    ConnectionState(
                        status = LinkStatus.CONNECTED,
                        protocol = TransportProtocol.BLUETOOTH_SPP,
                        targetName = name,
                        endpoint = address,
                        latencyMs = 12,
                    )
                )
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
                while (isActive && socket.isConnected) {
                    val line = reader.readBoundedLine() ?: break
                    if (line.isNotBlank()) onRxLine(line)
                }
                onState(ConnectionState(status = LinkStatus.DISCONNECTED))
            } catch (e: Exception) {
                if (isActive) {
                    onState(
                        ConnectionState(
                            status = LinkStatus.ERROR,
                            protocol = TransportProtocol.BLUETOOTH_SPP,
                            targetName = name,
                            endpoint = address,
                            errorMessage = e.message ?: "Bluetooth SPP connection failed",
                        )
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectBle(device: BluetoothDevice, name: String, address: String) {
        gatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    onState(
                        ConnectionState(
                            status = LinkStatus.CONNECTED,
                            protocol = TransportProtocol.BLUETOOTH_BLE,
                            targetName = name,
                            endpoint = address,
                            latencyMs = 18,
                        )
                    )
                    g.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    onState(ConnectionState(status = LinkStatus.DISCONNECTED))
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                val uartService = g.getService(BLE_UART_SERVICE)
                bleWriteChar = uartService?.getCharacteristic(BLE_UART_RX_CHAR)
                val notifyChar = uartService?.getCharacteristic(BLE_UART_TX_CHAR)

                if (bleWriteChar == null || notifyChar == null) {
                    // Fallback: discover any writable and notifiable GATT characteristic
                    for (service in g.services) {
                        for (c in service.characteristics) {
                            if (bleWriteChar == null && (c.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0) {
                                bleWriteChar = c
                            }
                            if ((c.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
                                enableNotify(g, c)
                            }
                        }
                    }
                } else {
                    enableNotify(g, notifyChar)
                }
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                handleBleBytes(characteristic.value)
            }

            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
                handleBleBytes(value)
            }
        })
    }

    @SuppressLint("MissingPermission")
    private fun enableNotify(g: BluetoothGatt, char: BluetoothGattCharacteristic) {
        g.setCharacteristicNotification(char, true)
        val desc = char.getDescriptor(CCCD_UUID) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            @Suppress("DEPRECATION")
            desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            g.writeDescriptor(desc)
        }
    }

    private fun handleBleBytes(bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) return
        if (bytes.size > MAX_BLE_RX_BUFFER_CHARS) {
            bleRxBuffer.clear()
            return
        }
        val chunk = String(bytes, Charsets.UTF_8)
        if (bleRxBuffer.length + chunk.length > MAX_BLE_RX_BUFFER_CHARS) {
            bleRxBuffer.clear()
            val lastNewline = chunk.lastIndexOf('\n')
            if (lastNewline >= 0 && lastNewline + 1 < chunk.length) {
                bleRxBuffer.append(chunk.substring(lastNewline + 1))
            }
            return
        }
        bleRxBuffer.append(chunk)
        var idx = bleRxBuffer.indexOf("\n")
        while (idx >= 0) {
            val line = bleRxBuffer.substring(0, idx).trim()
            bleRxBuffer.delete(0, idx + 1)
            if (line.isNotEmpty() && line.length <= MAX_RX_LINE_CHARS) onRxLine(line)
            idx = bleRxBuffer.indexOf("\n")
        }
    }

    @SuppressLint("MissingPermission")
    fun send(payload: String, logFrame: Boolean = false) {
        val bytes = (payload + "\n").toByteArray(Charsets.UTF_8)
        when (activeProtocol) {
            TransportProtocol.BLUETOOTH_SPP -> {
                val out = sppOut ?: return
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        out.write(bytes)
                        out.flush()
                    }
                }
                if (logFrame) onTxLine(payload)
            }
            TransportProtocol.BLUETOOTH_BLE -> {
                val g = gatt ?: return
                val c = bleWriteChar ?: return
                if (!hasConnectPermission()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        g.writeCharacteristic(c, bytes, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    c.value = bytes
                    @Suppress("DEPRECATION")
                    g.writeCharacteristic(c)
                }
                if (logFrame) onTxLine(payload)
            }
            else -> Unit
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        sppJob?.cancel()
        sppJob = null
        runCatching { sppOut?.close() }
        sppOut = null
        runCatching { sppSocket?.close() }
        sppSocket = null
        runCatching { gatt?.disconnect(); gatt?.close() }
        gatt = null
        bleWriteChar = null
        bleRxBuffer.clear()
        activeProtocol = null
    }

    private fun upsertDiscovered(device: DiscoveredDevice) {
        val current = _discoveredDevices.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.address == device.address }
        if (existingIdx >= 0) current[existingIdx] = device else current.add(device)
        _discoveredDevices.value = current.sortedByDescending { it.rssiDbm }
    }
}
