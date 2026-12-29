package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppPreferences
import com.example.domain.ChannelMode
import com.example.domain.ConnectionState
import com.example.domain.MogKitPresets
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySensor
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BatteryPackBar
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.TacticalCard
import com.example.ui.components.ThermalBar
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryReadoutStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import java.util.Locale
import kotlin.math.abs

/**
 * Unimog UNI-TOUCH inspired telemetry monitor featuring live pitch/roll chassis attitude gauges,
 * 7100 mAh MOG LiPo energy readout, CH1/CH3 axle steering angles, and grouped instrument bars.
 */
@Composable
fun UnimogUniTouchTelemetry(
    activeVehicle: VehicleProfile,
    connectionState: ConnectionState,
    telemetry: TelemetryPacket,
    preferences: AppPreferences,
    onOpenPicker: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniTouch
    val enabled = activeVehicle.enabledSensors
    val maxTemp = activeVehicle.maxMotorTempC.coerceAtLeast(50f)
    val rearCh = activeVehicle.channels.firstOrNull { it.mode == ChannelMode.REAR_STEER }
    val rearRatio = rearCh?.let { MogKitPresets.rearSteerRatioPct(it) } ?: 0
    val highTilt = abs(telemetry.pitchDeg) > 22f || abs(telemetry.rollDeg) > 22f
    val steerNorm = (telemetry.steerAngleDeg / 30f).coerceIn(-1f, 1f)
    val rearAngleDeg = MogKitPresets.computeRearSteer(steerNorm, rearCh) * 30f
    val packCapacityMah = activeVehicle.batteryCapacityMah.coerceAtLeast(500)
    val packUsedFrac = (telemetry.usedMah / packCapacityMah.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("unitouch_telemetry"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.telemetryTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    UniTouchBadge(label = u.badge, accent = TelemetryCyan)
                }
                Text(
                    text = activeVehicle.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onOpenPicker,
                border = BorderStroke(1.dp, TelemetryCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("telemetry_edit_sensors_btn"),
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = TelemetryCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.editSensors, color = TelemetryCyan, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (connectionState.isBenchTest) {
            Spacer(Modifier.height(8.dp))
            BenchTestBanner(onExitClick = onDisconnect)
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Hero Card 1: Live Chassis Pitch / Roll Attitude + CH1/CH3 Axle Angles
            item(key = "hero_attitude") {
                TacticalCard(borderColor = if (highTilt) CautionOrange else TelemetryCyan.copy(alpha = 0.55f), contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = u.telemetryHeroTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TelemetryCyan,
                        )
                        UniTouchBadge(
                            label = if (highTilt) u.tiltWarning else u.tiltOk,
                            accent = if (highTilt) CautionOrange else LinkHealthy,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AttitudeGaugeBox(
                            title = strings.pitchLabel,
                            angleDeg = telemetry.pitchDeg,
                            isRoll = false,
                            modifier = Modifier.weight(1f),
                        )
                        AttitudeGaugeBox(
                            title = strings.rollLabel,
                            angleDeg = telemetry.rollDeg,
                            isRoll = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniReadoutPill(
                            label = u.frontAxleLabel,
                            value = String.format(Locale.US, "%+.0f°", telemetry.steerAngleDeg),
                            accent = TelemetryCyan,
                            modifier = Modifier.weight(1f),
                        )
                        MiniReadoutPill(
                            label = u.rearAxleLabel,
                            value = if (rearCh != null) String.format(Locale.US, "%+.0f° (%d%%)", rearAngleDeg, rearRatio) else "—",
                            accent = if (rearCh != null) AmberBright else TextMuted,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Hero Card 2: Powertrain & 7100 mAh MOG LiPo Pack
            item(key = "hero_power") {
                TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.45f), contentPadding = 12.dp) {
                    Text(
                        text = u.telemetryPowerTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = AmberBright,
                    )
                    Spacer(Modifier.height(8.dp))
                    BatteryPackBar(
                        voltageV = telemetry.voltageV,
                        cellCount = activeVehicle.cellCount,
                        batteryPct = telemetry.batteryPct,
                        currentA = telemetry.currentA,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = "${strings.usedMahLabel}: ${String.format(Locale.US, "%.0f mAh", telemetry.usedMah)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = TextPrimary,
                        )
                        Text(
                            text = String.format(Locale.US, u.packCapacityHint, packCapacityMah),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    ) {
                        drawRoundRect(SurfaceElevated, cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                        val fillW = (size.width * packUsedFrac).coerceAtLeast(if (packUsedFrac > 0.01f) 6.dp.toPx() else 0f)
                        if (fillW > 0f) {
                            val color = when {
                                packUsedFrac > 0.85f -> CriticalCrimson
                                packUsedFrac > 0.65f -> CautionOrange
                                else -> TelemetryCyan
                            }
                            drawRoundRect(
                                color = color,
                                size = Size(fillW, size.height),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThermalBar(
                            label = strings.motorTempLabel,
                            tempText = TelemetryCodec.formatTemp(telemetry.motorTempC, preferences.unitSystem),
                            unitLabel = TelemetryCodec.tempUnitLabel(preferences.unitSystem),
                            fraction = (telemetry.motorTempC / maxTemp).coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f),
                        )
                        ThermalBar(
                            label = strings.escTempLabel,
                            tempText = TelemetryCodec.formatTemp(telemetry.escTempC, preferences.unitSystem),
                            unitLabel = TelemetryCodec.tempUnitLabel(preferences.unitSystem),
                            fraction = (telemetry.escTempC / maxTemp).coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Grouped Sensor Cards (respecting user's enabledSensors selection)
            val groups = listOf(
                u.telemetryDriveGroup to listOf(TelemetrySensor.SPEED, TelemetrySensor.RPM, TelemetrySensor.STEER_ANGLE),
                u.telemetryElecGroup to listOf(TelemetrySensor.BATTERY_V, TelemetrySensor.CELL_V, TelemetrySensor.CURRENT_A, TelemetrySensor.POWER_W, TelemetrySensor.USED_MAH, TelemetrySensor.MOTOR_TEMP, TelemetrySensor.ESC_TEMP),
                u.telemetryHydGroup to listOf(TelemetrySensor.PITCH, TelemetrySensor.ROLL, TelemetrySensor.OIL_TEMP, TelemetrySensor.HYD_PRESSURE, TelemetrySensor.BED_ANGLE, TelemetrySensor.ENGINE_HOURS),
                u.telemetryLinkGroup to listOf(TelemetrySensor.RSSI, TelemetrySensor.LATENCY),
            )
            groups.forEach { (title, candidates) ->
                val activeList = candidates.filter { it in enabled }
                if (activeList.isNotEmpty()) {
                    item(key = "group_$title") {
                        TacticalCard(borderColor = BorderSteel, contentPadding = 12.dp) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = TextMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            activeList.chunked(2).forEachIndexed { rowIdx, pair ->
                                if (rowIdx > 0) Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { sensor ->
                                        val d = sensorDisplay(sensor, telemetry, activeVehicle, connectionState, preferences, strings)
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            color = VoidCharcoal,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, d.accent.copy(alpha = 0.35f)),
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                Text(d.label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
                                                Spacer(Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.Bottom) {
                                                    Text(d.value, style = TelemetryReadoutStyle, color = d.accent, maxLines = 1)
                                                    if (d.unit.isNotEmpty()) {
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(d.unit, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttitudeGaugeBox(
    title: String,
    angleDeg: Float,
    isRoll: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        abs(angleDeg) > 28f -> CriticalCrimson
        abs(angleDeg) > 20f -> CautionOrange
        else -> TelemetryCyan
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VoidCharcoal)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(
                text = String.format(Locale.US, "%+.1f°", angleDeg),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f + 4.dp.toPx()
            // Ground horizon ticks
            drawLine(
                color = BorderSteel,
                start = Offset(8.dp.toPx(), cy + 12.dp.toPx()),
                end = Offset(size.width - 8.dp.toPx(), cy + 12.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Tilting Unimog silhouette
            rotate(degrees = angleDeg.coerceIn(-45f, 45f), pivot = Offset(cx, cy)) {
                if (isRoll) {
                    // Rear silhouette (cab + tires)
                    drawRoundRect(
                        color = SurfaceElevated,
                        topLeft = Offset(cx - 18.dp.toPx(), cy - 16.dp.toPx()),
                        size = Size(36.dp.toPx(), 24.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - 18.dp.toPx(), cy - 16.dp.toPx()),
                        size = Size(36.dp.toPx(), 24.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    drawRoundRect(accent, Offset(cx - 22.dp.toPx(), cy + 2.dp.toPx()), Size(8.dp.toPx(), 12.dp.toPx()), CornerRadius(2.dp.toPx()))
                    drawRoundRect(accent, Offset(cx + 14.dp.toPx(), cy + 2.dp.toPx()), Size(8.dp.toPx(), 12.dp.toPx()), CornerRadius(2.dp.toPx()))
                } else {
                    // Side profile (cab + flatbed + 3 wheels)
                    drawRoundRect(
                        color = SurfaceElevated,
                        topLeft = Offset(cx - 34.dp.toPx(), cy - 10.dp.toPx()),
                        size = Size(44.dp.toPx(), 14.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = SurfaceElevated,
                        topLeft = Offset(cx + 12.dp.toPx(), cy - 18.dp.toPx()),
                        size = Size(22.dp.toPx(), 22.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx + 12.dp.toPx(), cy - 18.dp.toPx()),
                        size = Size(22.dp.toPx(), 22.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    listOf(-24f, -6f, 22f).forEach { dx ->
                        drawCircle(VoidCharcoal, 7.dp.toPx(), Offset(cx + dx.dp.toPx(), cy + 6.dp.toPx()))
                        drawCircle(accent, 7.dp.toPx(), Offset(cx + dx.dp.toPx(), cy + 6.dp.toPx()), style = Stroke(width = 1.8.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniReadoutPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = SurfaceArmored,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted, maxLines = 1)
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
        }
    }
}
