package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppPreferences
import com.example.domain.ChassisType
import com.example.domain.ConnectionState
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySensor
import com.example.domain.VehicleProfile
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryReadoutStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelemetryDashboardScreen(
    activeVehicle: VehicleProfile?,
    connectionState: ConnectionState,
    telemetry: TelemetryPacket,
    preferences: AppPreferences,
    onToggleSensor: (TelemetrySensor) -> Unit,
    onDisconnect: () -> Unit,
    snowcat: com.example.domain.SnowcatControlState = com.example.domain.SnowcatControlState(),
    winchArmed: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var showPicker by remember { mutableStateOf(false) }
    val enabledSensors = remember(activeVehicle?.enabledSensors) {
        TelemetrySensor.entries.filter { activeVehicle?.enabledSensors?.contains(it) == true }
    }

    if (activeVehicle?.chassisType == ChassisType.UNIMOG) {
        UnimogUniTouchTelemetry(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            telemetry = telemetry,
            preferences = preferences,
            onOpenPicker = { showPicker = true },
            onDisconnect = onDisconnect,
            modifier = modifier,
        )
    } else if (activeVehicle?.chassisType == ChassisType.SNOWCAT) {
        SnowcatITerminalTelemetry(
            activeVehicle = activeVehicle,
            connectionState = connectionState,
            telemetry = telemetry,
            snowcat = snowcat,
            winchArmed = winchArmed,
            preferences = preferences,
            onOpenPicker = { showPicker = true },
            onDisconnect = onDisconnect,
            modifier = modifier,
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(VoidCharcoal)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.telemetryTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    text = activeVehicle?.name ?: strings.telemetrySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            OutlinedButton(
                onClick = { showPicker = true },
                border = BorderStroke(1.dp, AmberPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("telemetry_edit_sensors_btn"),
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = AmberBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.editSensors, color = AmberBright, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (connectionState.isBenchTest) {
            Spacer(Modifier.height(8.dp))
            BenchTestBanner(onExitClick = onDisconnect)
        }

        Spacer(Modifier.height(10.dp))

        val available = connectionState.isConnected || connectionState.isBenchTest
        val pitchAvailable = available && TelemetrySensor.PITCH in enabledSensors && telemetry.pitchDeg.isFinite()
        val rollAvailable = available && TelemetrySensor.ROLL in enabledSensors && telemetry.rollDeg.isFinite()

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "hero_attitude", span = { GridItemSpan(maxLineSpan) }) {
                ChassisAttitudeCard(
                    chassisType = activeVehicle?.chassisType ?: ChassisType.CRAWLER,
                    pitchDeg = telemetry.pitchDeg,
                    rollDeg = telemetry.rollDeg,
                    pitchAvailable = pitchAvailable,
                    rollAvailable = rollAvailable,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (enabledSensors.isEmpty()) {
                item(key = "no_sensors", span = { GridItemSpan(maxLineSpan) }) {
                    TacticalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(strings.noSensorsEnabled, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            } else {
                items(enabledSensors, key = { it.id }) { sensor ->
                    val data = sensorDisplay(
                        sensor = sensor,
                        pkt = telemetry,
                        vehicle = activeVehicle,
                        conn = connectionState,
                        prefs = preferences,
                        strings = strings,
                    )
                    TacticalCard(
                        borderColor = data.accent.copy(alpha = 0.45f),
                        contentPadding = 12.dp,
                    ) {
                        Text(
                            text = data.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = data.value,
                                style = TelemetryReadoutStyle,
                                color = data.accent,
                                maxLines = 1,
                            )
                            if (data.unit.isNotEmpty()) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = data.unit,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                        if (data.sub.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(data.sub, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
            }
        }
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = SurfaceArmored,
            contentColor = TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(strings.editSensors, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(strings.selectSensorsHint, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    items(TelemetrySensor.entries, key = { it.id }) { sensor ->
                        val checked = activeVehicle?.enabledSensors?.contains(sensor) == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSensor(sensor) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleSensor(sensor) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = AmberPrimary,
                                    checkmarkColor = VoidCharcoal,
                                ),
                            )
                            Text(
                                text = sensorLabel(sensor, strings),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showPicker = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(strings.saveBtn, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

internal data class SensorTileData(
    val label: String,
    val value: String,
    val unit: String,
    val sub: String,
    val accent: Color,
)

private fun sensorLabel(sensor: TelemetrySensor, s: AppStrings): String = when (sensor) {
    TelemetrySensor.BATTERY_V -> s.batteryLabel
    TelemetrySensor.CELL_V -> s.cellAvgLabel
    TelemetrySensor.CURRENT_A -> s.currentLabel
    TelemetrySensor.USED_MAH -> s.usedMahLabel
    TelemetrySensor.POWER_W -> s.powerLabel
    TelemetrySensor.MOTOR_TEMP -> s.motorTempLabel
    TelemetrySensor.ESC_TEMP -> s.escTempLabel
    TelemetrySensor.OIL_TEMP -> s.oilTempLabel
    TelemetrySensor.HYD_PRESSURE -> s.hydPressureLabel
    TelemetrySensor.SPEED -> s.speedLabel
    TelemetrySensor.RPM -> s.rpmLabel
    TelemetrySensor.STEER_ANGLE -> s.steerAngleLabel
    TelemetrySensor.BED_ANGLE -> s.bedAngleLabel
    TelemetrySensor.ROLL -> s.rollLabel
    TelemetrySensor.PITCH -> s.pitchLabel
    TelemetrySensor.ENGINE_HOURS -> s.engineHoursLabel
    TelemetrySensor.RSSI -> s.signalLabel
    TelemetrySensor.LATENCY -> s.latencyLabel
}

internal fun sensorDisplay(
    sensor: TelemetrySensor,
    pkt: TelemetryPacket,
    vehicle: VehicleProfile?,
    conn: ConnectionState,
    prefs: AppPreferences,
    strings: AppStrings,
): SensorTileData {
    val cells = (vehicle?.cellCount ?: 3).coerceAtLeast(1)
    return when (sensor) {
        TelemetrySensor.BATTERY_V -> SensorTileData(
            strings.batteryLabel,
            String.format(Locale.US, "%.1f", pkt.voltageV),
            "V",
            "${pkt.batteryPct}% · ${cells}S LiPo",
            if (pkt.batteryPct <= 20) CriticalCrimson else LinkHealthy,
        )
        TelemetrySensor.CELL_V -> SensorTileData(
            strings.cellAvgLabel,
            String.format(Locale.US, "%.2f", pkt.voltageV / cells),
            "V",
            "avg / cell",
            LinkHealthy,
        )
        TelemetrySensor.CURRENT_A -> SensorTileData(
            strings.currentLabel,
            String.format(Locale.US, "%.1f", pkt.currentA),
            "A",
            "",
            AmberPrimary,
        )
        TelemetrySensor.USED_MAH -> SensorTileData(
            strings.usedMahLabel,
            String.format(Locale.US, "%.0f", pkt.usedMah),
            "mAh",
            "",
            TelemetryCyan,
        )
        TelemetrySensor.POWER_W -> SensorTileData(
            strings.powerLabel,
            String.format(Locale.US, "%.0f", pkt.powerWatts),
            "W",
            "V × A",
            AmberBright,
        )
        TelemetrySensor.MOTOR_TEMP -> SensorTileData(
            strings.motorTempLabel,
            TelemetryCodec.formatTemp(pkt.motorTempC, prefs.unitSystem),
            TelemetryCodec.tempUnitLabel(prefs.unitSystem),
            "",
            if (pkt.motorTempC >= (vehicle?.maxMotorTempC ?: 75f)) CriticalCrimson else CautionOrange,
        )
        TelemetrySensor.ESC_TEMP -> SensorTileData(
            strings.escTempLabel,
            TelemetryCodec.formatTemp(pkt.escTempC, prefs.unitSystem),
            TelemetryCodec.tempUnitLabel(prefs.unitSystem),
            "",
            CautionOrange,
        )
        TelemetrySensor.OIL_TEMP -> SensorTileData(
            strings.oilTempLabel,
            TelemetryCodec.formatTemp(pkt.oilTempC, prefs.unitSystem),
            TelemetryCodec.tempUnitLabel(prefs.unitSystem),
            "Hyd. circuit",
            AmberPrimary,
        )
        TelemetrySensor.HYD_PRESSURE -> SensorTileData(
            strings.hydPressureLabel,
            String.format(Locale.US, "%.1f", pkt.hydPressureBar),
            "bar",
            "Load sensing",
            TelemetryCyan,
        )
        TelemetrySensor.SPEED -> SensorTileData(
            strings.speedLabel,
            TelemetryCodec.formatSpeed(pkt.speedKmh, prefs.unitSystem),
            TelemetryCodec.speedUnitLabel(prefs.unitSystem),
            "",
            AmberBright,
        )
        TelemetrySensor.RPM -> SensorTileData(
            strings.rpmLabel,
            pkt.rpm.toString(),
            "rpm",
            "",
            TextPrimary,
        )
        TelemetrySensor.STEER_ANGLE -> SensorTileData(
            strings.steerAngleLabel,
            String.format(Locale.US, "%+.0f", pkt.steerAngleDeg),
            "°",
            "",
            TelemetryCyan,
        )
        TelemetrySensor.BED_ANGLE -> SensorTileData(
            strings.bedAngleLabel,
            String.format(Locale.US, "%.0f", pkt.bedAngleDeg),
            "°",
            "Tipper",
            AmberPrimary,
        )
        TelemetrySensor.ROLL -> SensorTileData(
            strings.rollLabel,
            String.format(Locale.US, "%+.1f", pkt.rollDeg),
            "°",
            "IMU",
            TextPrimary,
        )
        TelemetrySensor.PITCH -> SensorTileData(
            strings.pitchLabel,
            String.format(Locale.US, "%+.1f", pkt.pitchDeg),
            "°",
            "IMU",
            TextPrimary,
        )
        TelemetrySensor.ENGINE_HOURS -> SensorTileData(
            strings.engineHoursLabel,
            String.format(Locale.US, "%.1f", pkt.engineHours),
            "h",
            "Total",
            TextSecondary,
        )
        TelemetrySensor.RSSI -> SensorTileData(
            strings.signalLabel,
            pkt.rssiDbm.toString(),
            "dBm",
            if (pkt.rssiDbm <= -82) "LOW" else "OK",
            if (pkt.rssiDbm <= -82) CautionOrange else LinkHealthy,
        )
        TelemetrySensor.LATENCY -> SensorTileData(
            strings.latencyLabel,
            conn.latencyMs.toString(),
            "ms",
            "RTT",
            TelemetryCyan,
        )
    }
}
