package com.example.transport

import com.example.domain.ConnectionState
import com.example.domain.LinkStatus
import com.example.domain.TransportProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class WifiTransportClient(
    private val scope: CoroutineScope,
    private val onState: (ConnectionState) -> Unit,
    private val onRxLine: (String) -> Unit,
    private val onTxLine: (String) -> Unit,
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(5, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var tcpSocket: Socket? = null
    private var tcpWriter: PrintWriter? = null
    private var udpSocket: DatagramSocket? = null
    private var udpAddress: InetAddress? = null
    private var udpPort: Int = 0
    private var ioJob: Job? = null
    private var activeProtocol: TransportProtocol? = null

    fun connect(protocol: TransportProtocol, host: String, port: Int, targetName: String) {
        disconnect()
        activeProtocol = protocol
        val endpoint = "$host:$port"
        onState(
            ConnectionState(
                status = LinkStatus.CONNECTING,
                protocol = protocol,
                targetName = targetName,
                endpoint = endpoint,
            )
        )
        when (protocol) {
            TransportProtocol.WIFI_WS -> connectWebSocket(host, port, targetName, endpoint)
            TransportProtocol.WIFI_TCP -> connectTcp(host, port, targetName, endpoint)
            TransportProtocol.WIFI_UDP -> connectUdp(host, port, targetName, endpoint)
            else -> Unit
        }
    }

    private fun connectWebSocket(host: String, port: Int, targetName: String, endpoint: String) {
        val cleanHost = host.trim()
        val hasControlOrSpace = cleanHost.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }
        val lower = cleanHost.lowercase()
        val isWsScheme = lower.startsWith("ws://") || lower.startsWith("wss://")
        val hasOtherScheme = !isWsScheme && cleanHost.contains("://")
        val validPort = port in 1..65535
        if (cleanHost.isEmpty() || hasControlOrSpace || hasOtherScheme || (!isWsScheme && !validPort)) {
            onState(
                ConnectionState(
                    status = LinkStatus.ERROR,
                    protocol = TransportProtocol.WIFI_WS,
                    targetName = targetName,
                    endpoint = endpoint,
                    errorMessage = "Invalid WebSocket URL",
                )
            )
            return
        }
        val url = if (isWsScheme) cleanHost else "ws://$cleanHost:$port"
        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder().url(url).build()
            webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(ws: WebSocket, response: Response) {
                    val rtt = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
                    onState(
                        ConnectionState(
                            status = LinkStatus.CONNECTED,
                            protocol = TransportProtocol.WIFI_WS,
                            targetName = targetName,
                            endpoint = endpoint,
                            latencyMs = rtt,
                        )
                    )
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    if (text.length <= MAX_RX_LINE_CHARS) {
                        onRxLine(text)
                    }
                }

                override fun onClosing(ws: WebSocket, code: Int, reason: String) {
                    ws.close(code, reason)
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    onState(ConnectionState(status = LinkStatus.DISCONNECTED))
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    onState(
                        ConnectionState(
                            status = LinkStatus.ERROR,
                            protocol = TransportProtocol.WIFI_WS,
                            targetName = targetName,
                            endpoint = endpoint,
                            errorMessage = t.message ?: "WebSocket connection failed",
                        )
                    )
                }
            })
        } catch (e: Exception) {
            onState(
                ConnectionState(
                    status = LinkStatus.ERROR,
                    protocol = TransportProtocol.WIFI_WS,
                    endpoint = endpoint,
                    errorMessage = e.message ?: "Invalid WebSocket URL",
                )
            )
        }
    }

    private fun connectTcp(host: String, port: Int, targetName: String, endpoint: String) {
        ioJob = scope.launch(Dispatchers.IO) {
            try {
                val startMs = System.currentTimeMillis()
                val socket = Socket()
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(host, port), 5000)
                tcpSocket = socket
                tcpWriter = PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)
                val rtt = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
                onState(
                    ConnectionState(
                        status = LinkStatus.CONNECTED,
                        protocol = TransportProtocol.WIFI_TCP,
                        targetName = targetName,
                        endpoint = endpoint,
                        latencyMs = rtt,
                    )
                )
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                while (isActive && !socket.isClosed) {
                    val line = reader.readBoundedLine() ?: break
                    if (line.isNotBlank()) onRxLine(line)
                }
                onState(ConnectionState(status = LinkStatus.DISCONNECTED))
            } catch (e: Exception) {
                if (isActive) {
                    onState(
                        ConnectionState(
                            status = LinkStatus.ERROR,
                            protocol = TransportProtocol.WIFI_TCP,
                            targetName = targetName,
                            endpoint = endpoint,
                            errorMessage = e.message ?: "TCP connection error",
                        )
                    )
                }
            }
        }
    }

    private fun connectUdp(host: String, port: Int, targetName: String, endpoint: String) {
        ioJob = scope.launch(Dispatchers.IO) {
            try {
                val address = InetAddress.getByName(host)
                val socket = DatagramSocket()
                socket.soTimeout = 1000
                udpAddress = address
                udpPort = port
                udpSocket = socket
                onState(
                    ConnectionState(
                        status = LinkStatus.CONNECTED,
                        protocol = TransportProtocol.WIFI_UDP,
                        targetName = targetName,
                        endpoint = endpoint,
                        latencyMs = 0,
                    )
                )
                val buf = ByteArray(1024)
                while (isActive && !socket.isClosed) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                        if (text.isNotEmpty()) onRxLine(text)
                    } catch (_: java.net.SocketTimeoutException) {
                        // Keep listening until canceled
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    onState(
                        ConnectionState(
                            status = LinkStatus.ERROR,
                            protocol = TransportProtocol.WIFI_UDP,
                            targetName = targetName,
                            endpoint = endpoint,
                            errorMessage = e.message ?: "UDP socket error",
                        )
                    )
                }
            }
        }
    }

    fun send(payload: String, logFrame: Boolean = false) {
        when (activeProtocol) {
            TransportProtocol.WIFI_WS -> {
                webSocket?.send(payload)
                if (logFrame) onTxLine(payload)
            }
            TransportProtocol.WIFI_TCP -> {
                val writer = tcpWriter ?: return
                scope.launch(Dispatchers.IO) {
                    runCatching { writer.println(payload) }
                }
                if (logFrame) onTxLine(payload)
            }
            TransportProtocol.WIFI_UDP -> {
                val socket = udpSocket ?: return
                val addr = udpAddress ?: return
                val bytes = (payload + "\n").toByteArray(Charsets.UTF_8)
                scope.launch(Dispatchers.IO) {
                    runCatching { socket.send(DatagramPacket(bytes, bytes.size, addr, udpPort)) }
                }
                if (logFrame) onTxLine(payload)
            }
            else -> Unit
        }
    }

    fun disconnect() {
        ioJob?.cancel()
        ioJob = null
        runCatching { webSocket?.close(1000, "User disconnected") }
        webSocket = null
        runCatching { tcpWriter?.close() }
        tcpWriter = null
        runCatching { tcpSocket?.close() }
        tcpSocket = null
        runCatching { udpSocket?.close() }
        udpSocket = null
        udpAddress = null
        activeProtocol = null
    }
}
