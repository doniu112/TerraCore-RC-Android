package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BenchScenario
import com.example.domain.ConnectionState
import com.example.domain.DiscoveredDevice
import com.example.domain.FrameDirection
import com.example.domain.LinkStatus
import com.example.domain.RawFrameLog
import com.example.domain.TelemetryCodec
import com.example.domain.TransportProtocol
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.transport.TelemetryTransportManager
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConnectScreen(
    vehicles: List<VehicleProfile>,
    activeVehicle: VehicleProfile?,
    connectionState: ConnectionState,
    transportManager: TelemetryTransportManager,
    pairedDevices: List<DiscoveredDevice>,
    discoveredDevices: List<DiscoveredDevice>,
    isScanning: Boolean,
    activeBenchScenario: BenchScenario,
    frameLogs: List<RawFrameLog>,
    onConnectBluetooth: (TransportProtocol, DiscoveredDevice, Boolean) -> Unit,
    onConnectWifi: (TransportProtocol, String, Int, Boolean) -> Unit,
    onStartBenchTest: (BenchScenario) -> Unit,
    onSelectBenchScenario: (BenchScenario) -> Unit,
    onDisconnect: () -> Unit,
    onSendRaw: (String) -> Unit,
    onClearConsole: () -> Unit,
    onNavigateCockpit: () -> Unit,
    isSyncingRxConfig: Boolean = false,
    rxConfigSynced: Boolean = false,
    onPullRxConfig: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(if (connectionState.isBenchTest) 2 else 0) }
    var btProtocol by remember { mutableStateOf(TransportProtocol.BLUETOOTH_BLE) }
    var wifiProtocol by remember(activeVehicle?.id) {
        mutableStateOf(
            if (activeVehicle?.protocol?.isWifi == true) activeVehicle.protocol else TransportProtocol.WIFI_WS
        )
    }
    var hostInput by remember(activeVehicle?.id) {
        mutableStateOf(
            activeVehicle?.endpoint?.takeIf { it.isNotBlank() && !it.contains(":") } ?: "192.168.4.1"
        )
    }
    var portInput by remember(activeVehicle?.id) {
        mutableStateOf(
            activeVehicle?.port?.takeIf { it > 0 }?.toString() ?: wifiProtocol.defaultPort.toString()
        )
    }
    var saveToVehicle by remember { mutableStateOf(false) }
    var btSaveToVehicle by remember { mutableStateOf(false) }
    var wifiError by remember { mutableStateOf<String?>(null) }
    var consoleExpanded by remember { mutableStateOf(true) }
    var rawCmdInput by remember { mutableStateOf("") }

    var hasBtPerms by remember {
        mutableStateOf(transportManager.hasBluetoothScanPermission() && transportManager.hasBluetoothConnectPermission())
    }
    var btEnabled by remember { mutableStateOf(transportManager.isBluetoothEnabled()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasBtPerms = result.values.all { it }
        btEnabled = transportManager.isBluetoothEnabled()
        if (hasBtPerms && btEnabled) {
            transportManager.refreshPairedDevices()
        }
    }

    LaunchedEffect(selectedTab, hasBtPerms) {
        if (selectedTab == 0) {
            btEnabled = transportManager.isBluetoothEnabled()
            if (hasBtPerms && btEnabled) {
                transportManager.refreshPairedDevices()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.connectTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = strings.connectSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (connectionState.isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        border = BorderStroke(1.dp, CriticalCrimson),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("connect_disconnect_btn"),
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = null, tint = CriticalCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.disconnectBtn, color = CriticalCrimson, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (connectionState.isBenchTest) {
            item {
                BenchTestBanner(onExitClick = onDisconnect)
            }
        } else if (connectionState.isConnected) {
            item {
                TacticalCard(
                    borderColor = if (rxConfigSynced) LinkHealthy.copy(alpha = 0.65f) else AmberPrimary.copy(alpha = 0.55f),
                    contentPadding = 10.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (isSyncingRxConfig) Icons.Filled.Sync else Icons.Filled.CloudDownload,
                                contentDescription = null,
                                tint = if (rxConfigSynced) LinkHealthy else AmberBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                StatusPill(
                                    label = when {
                                        isSyncingRxConfig -> strings.autoMatch.pullingConfigLabel
                                        rxConfigSynced -> strings.autoMatch.configSyncedBadge
                                        else -> activeVehicle?.name ?: connectionState.targetName ?: connectionState.endpoint ?: strings.statusConnected
                                    },
                                    color = if (rxConfigSynced) LinkHealthy else AmberBright,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onPullRxConfig,
                            enabled = !isSyncingRxConfig,
                            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("connect_pull_cfg_btn"),
                        ) {
                            Icon(
                                Icons.Filled.CloudDownload,
                                contentDescription = null,
                                tint = AmberBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.autoMatch.pullConfigBtn,
                                color = AmberBright,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Active Error Banner
        if (connectionState.status == LinkStatus.ERROR && !connectionState.errorMessage.isNullOrBlank()) {
            item {
                TacticalCard(borderColor = CriticalCrimson) {
                    Text(
                        text = "${strings.statusError}: ${connectionState.errorMessage}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CriticalCrimson,
                    )
                }
            }
        }

        // Mode Segmented Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple(0, strings.tabBluetooth, Icons.Filled.Bluetooth),
                    Triple(1, strings.tabWifi, Icons.Filled.Wifi),
                    Triple(2, strings.tabBenchTest, Icons.Filled.Science),
                ).forEach { (index, label, icon) ->
                    val active = selectedTab == index
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = index }
                            .testTag("connect_tab_$index"),
                        color = if (active) AmberContainer else SurfaceArmored,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, if (active) AmberPrimary else BorderSteel),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) AmberBright else TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AmberBright else TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            0 -> {
                // Bluetooth Section
                item {
                    TacticalCard {
                        Text(strings.btProtocolLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(TransportProtocol.BLUETOOTH_BLE, TransportProtocol.BLUETOOTH_SPP).forEach { proto ->
                                FilterChip(
                                    selected = btProtocol == proto,
                                    onClick = { btProtocol = proto },
                                    label = { Text(proto.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberContainer,
                                        selectedLabelColor = AmberBright,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        when {
                            !hasBtPerms -> {
                                Text(strings.btPermissionTitle, style = MaterialTheme.typography.titleSmall, color = AmberBright)
                                Spacer(Modifier.height(4.dp))
                                Text(strings.btPermissionDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(transportManager.bluetoothRequiredPermissions()) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(strings.grantPermission, fontWeight = FontWeight.Bold)
                                }
                            }
                            !btEnabled -> {
                                Text(strings.btDisabledTitle, style = MaterialTheme.typography.titleSmall, color = AmberBright)
                                Spacer(Modifier.height(4.dp))
                                Text(strings.btDisabledDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Bluetooth Settings", color = TextPrimary)
                                }
                            }
                            else -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(
                                        label = if (isScanning) strings.statusScanning else btProtocol.label,
                                        color = if (isScanning) AmberPrimary else TelemetryCyan,
                                        pulsing = isScanning,
                                    )
                                    Button(
                                        onClick = {
                                            if (isScanning) transportManager.stopBluetoothScan()
                                            else transportManager.startBluetoothScan(btProtocol)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isScanning) SurfaceElevated else AmberPrimary,
                                            contentColor = if (isScanning) TextPrimary else VoidCharcoal,
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("bt_scan_btn"),
                                    ) {
                                        Icon(Icons.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isScanning) strings.btScanStop else strings.btScanStart)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { btSaveToVehicle = !btSaveToVehicle },
                        ) {
                            Checkbox(
                                checked = btSaveToVehicle,
                                onCheckedChange = { btSaveToVehicle = it },
                                colors = CheckboxDefaults.colors(checkedColor = AmberPrimary, checkmarkColor = VoidCharcoal),
                            )
                            Text(strings.autoMatch.btSaveToVehicle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                if (hasBtPerms && btEnabled) {
                    item {
                        Text(strings.btPairedDevices, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    }
                    if (pairedDevices.isEmpty() && discoveredDevices.isEmpty()) {
                        item {
                            TacticalCard {
                                Text(strings.btNoDevices, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                    items(pairedDevices, key = { "p_${it.address}" }) { device ->
                        val matched = remember(vehicles, btProtocol, device.address) {
                            TelemetryCodec.findMatchingVehicle(vehicles, btProtocol, device.address)
                        }
                        DeviceRowCard(
                            device = device,
                            matchedModelName = matched?.name,
                            onConnect = { onConnectBluetooth(btProtocol, device, btSaveToVehicle) },
                        )
                    }
                    if (discoveredDevices.isNotEmpty()) {
                        item {
                            Text(strings.btDiscoveredDevices, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        }
                        items(discoveredDevices, key = { "d_${it.address}" }) { device ->
                            val matched = remember(vehicles, btProtocol, device.address) {
                                TelemetryCodec.findMatchingVehicle(vehicles, btProtocol, device.address)
                            }
                            DeviceRowCard(
                                device = device,
                                matchedModelName = matched?.name,
                                onConnect = { onConnectBluetooth(btProtocol, device, btSaveToVehicle) },
                            )
                        }
                    }
                }
            }

            1 -> {
                // Wi-Fi Section
                item {
                    TacticalCard {
                        Text(strings.wifiProtocolLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                TransportProtocol.WIFI_WS,
                                TransportProtocol.WIFI_TCP,
                                TransportProtocol.WIFI_UDP,
                            ).forEach { proto ->
                                FilterChip(
                                    selected = wifiProtocol == proto,
                                    onClick = {
                                        wifiProtocol = proto
                                        portInput = proto.defaultPort.toString()
                                    },
                                    label = {
                                        Text(
                                            text = proto.label.removePrefix("Wi-Fi "),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberContainer,
                                        selectedLabelColor = AmberBright,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = hostInput,
                                onValueChange = {
                                    hostInput = it
                                    wifiError = null
                                },
                                label = { Text(strings.wifiHostLabel) },
                                singleLine = true,
                                colors = textFieldColors(),
                                modifier = Modifier
                                    .weight(0.68f)
                                    .testTag("wifi_host_input"),
                            )
                            OutlinedTextField(
                                value = portInput,
                                onValueChange = {
                                    portInput = it.filter { ch -> ch.isDigit() }
                                    wifiError = null
                                },
                                label = { Text(strings.wifiPortLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = textFieldColors(),
                                modifier = Modifier
                                    .weight(0.32f)
                                    .testTag("wifi_port_input"),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { saveToVehicle = !saveToVehicle },
                        ) {
                            Checkbox(
                                checked = saveToVehicle,
                                onCheckedChange = { saveToVehicle = it },
                                colors = CheckboxDefaults.colors(checkedColor = AmberPrimary, checkmarkColor = VoidCharcoal),
                            )
                            Text(strings.wifiSaveToVehicle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        val wifiMatch = remember(vehicles, wifiProtocol, hostInput, portInput) {
                            TelemetryCodec.findMatchingVehicle(
                                vehicles = vehicles,
                                protocol = wifiProtocol,
                                endpoint = hostInput,
                                port = portInput.toIntOrNull() ?: 0,
                            )
                        }
                        if (wifiMatch != null) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusPill(label = strings.autoMatch.linkedBadge, color = LinkHealthy)
                                Text(
                                    text = "${strings.autoMatch.matchedHintPrefix}: ${wifiMatch.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LinkHealthy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (wifiError != null) {
                            Text(wifiError ?: "", style = MaterialTheme.typography.bodySmall, color = CriticalCrimson)
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(strings.wifiHelperHint, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (!TelemetryCodec.isValidHost(hostInput)) {
                                    wifiError = strings.wifiInvalidHost
                                    return@Button
                                }
                                val validPort = TelemetryCodec.isValidPort(portInput)
                                if (validPort == null) {
                                    wifiError = strings.wifiInvalidPort
                                    return@Button
                                }
                                onConnectWifi(wifiProtocol, hostInput.trim(), validPort, saveToVehicle)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("wifi_connect_btn"),
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.wifiConnectBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            2 -> {
                // Bench Test Section
                item {
                    TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.6f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Science, contentDescription = null, tint = AmberBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.benchTitle, style = MaterialTheme.typography.titleMedium, color = AmberBright)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.benchDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        listOf(
                            Triple(BenchScenario.FLAT_TRACK, strings.benchScenarioFlat, strings.benchScenarioFlatDesc),
                            Triple(BenchScenario.ROCK_CRAWL, strings.benchScenarioCrawl, strings.benchScenarioCrawlDesc),
                            Triple(BenchScenario.HIGH_SPEED, strings.benchScenarioSpeed, strings.benchScenarioSpeedDesc),
                        ).forEach { (scenario, title, desc) ->
                            val selected = activeBenchScenario == scenario
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectBenchScenario(scenario) }
                                    .testTag("bench_scenario_${scenario.id}"),
                                color = if (selected) AmberContainer else SurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) AmberPrimary else BorderSteel),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) AmberBright else TextPrimary,
                                    )
                                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    onStartBenchTest(activeBenchScenario)
                                    onNavigateCockpit()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("launch_bench_test_btn"),
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.startBenchTest, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (connectionState.isBenchTest) {
                            Spacer(Modifier.height(8.dp))
                            Text(strings.benchActiveNotice, style = MaterialTheme.typography.labelMedium, color = LinkHealthy)
                        }
                    }
                }
            }
        }

        // Collapsible Live Raw Frame Inspector Console
        item {
            TacticalCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { consoleExpanded = !consoleExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${strings.packetConsoleTitle} (${frameLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClearConsole, modifier = Modifier.testTag("clear_console_btn")) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = strings.clearBtn, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                        Icon(
                            imageVector = if (consoleExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                }
                AnimatedVisibility(visible = consoleExpanded) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp, max = 210.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidCharcoal)
                                .border(1.dp, BorderSteel, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                        ) {
                            if (frameLogs.isEmpty()) {
                                Text(
                                    text = strings.packetConsoleEmpty,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    frameLogs.takeLast(14).reversed().forEach { log ->
                                        val dirColor = when (log.direction) {
                                            FrameDirection.TX -> AmberPrimary
                                            FrameDirection.RX -> LinkHealthy
                                            FrameDirection.SYS -> TelemetryCyan
                                        }
                                        Text(
                                            text = "${timeFmt.format(Date(log.timestampMs))} [${log.direction.name}] ${log.payload}",
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dirColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = rawCmdInput,
                                onValueChange = { rawCmdInput = it },
                                placeholder = { Text(strings.packetInputHint, style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                colors = textFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("raw_cmd_input"),
                            )
                            Button(
                                onClick = {
                                    if (rawCmdInput.isNotBlank()) {
                                        onSendRaw(rawCmdInput.trim())
                                        rawCmdInput = ""
                                    }
                                },
                                enabled = connectionState.isConnected && rawCmdInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 52.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendBtn, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DeviceRowCard(
    device: DiscoveredDevice,
    matchedModelName: String?,
    onConnect: () -> Unit,
) {
    val strings = LocalAppStrings.current
    TacticalCard(
        borderColor = if (matchedModelName != null) LinkHealthy.copy(alpha = 0.6f) else BorderSteel,
        contentPadding = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${device.address} · ${device.rssiDbm} dBm",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                if (matchedModelName != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(label = strings.autoMatch.linkedBadge, color = LinkHealthy)
                        Text(
                            text = matchedModelName,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConnect,
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.btConnectBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AmberPrimary,
    unfocusedBorderColor = BorderSteel,
    focusedLabelColor = AmberBright,
    unfocusedLabelColor = TextMuted,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = AmberPrimary,
)
