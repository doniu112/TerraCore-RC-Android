package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppPreferences
import com.example.domain.ConnectionState
import com.example.domain.SnowcatControlState
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetryPacket
import com.example.domain.TelemetrySensor
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BatteryPackBar
import com.example.ui.components.BenchTestBanner
import com.example.ui.components.TacticalCard
import com.example.ui.components.ThermalBar
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.TelemetryReadoutStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import java.util.Locale
import kotlin.math.abs

/**
 * Polished PistenBully 600 / iTerminal telemetry screen for ChassisType.SNOWCAT.
 * Features the CAN/module diagnostics diagram (inspired by Image 4), alpine pitch/roll
 * tilt cards, bright sky-blue meter bars for Winch / Tiller RPM / Pressure, and crisp sensors.
 */
@Composable
fun SnowcatITerminalTelemetry(
    activeVehicle: VehicleProfile,
    connectionState: ConnectionState,
    telemetry: TelemetryPacket,
    snowcat: SnowcatControlState,
    winchArmed: Boolean,
    preferences: AppPreferences,
    onOpenPicker: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val it = strings.iTerminal
    val enabled = activeVehicle.enabledSensors
    val maxTemp = activeVehicle.maxMotorTempC.coerceAtLeast(50f)
    val steepSlope = abs(telemetry.pitchDeg) > 25f || abs(telemetry.rollDeg) > 22f
    val hotMotor = telemetry.motorTempC > maxTemp * 0.85f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PBColors.PanelBackground)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("iterminal_telemetry"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.telemetryTitle, style = MaterialTheme.typography.titleLarge, color = PBColors.TextCrisp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(activeVehicle.name, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onOpenPicker,
                border = BorderStroke(1.dp, PBColors.PBRedBright),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("telemetry_edit_sensors_btn"),
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = PBColors.PBRedBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.editSensors, color = PBColors.PBRedBright, style = MaterialTheme.typography.labelMedium)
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
            // Hero 1: PistenBully CAN / Module Topology Status Card (inspired by Image 4!)
            item(key = "pb_can_diag") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(PBColors.MetalLight, PBColors.MetalDark)))
                        .border(1.5.dp, Color(0xFF64748B).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = it.telemetryHeroTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PBColors.TextCrisp,
                                modifier = Modifier.weight(1f),
                            )
                            UniTouchBadge(
                                label = if (!connectionState.isConnected) strings.statusDisconnected else if (steepSlope) it.steepWarn else it.stableTag,
                                accent = if (!connectionState.isConnected) PBColors.TextDim else if (steepSlope) PBColors.PBRedBright else PBColors.PBGreen,
                            )
                        }
                        SnowcatDiagnosticGraphic(
                            connected = connectionState.isConnected || connectionState.isBenchTest,
                            hotMotor = hotMotor,
                            tillerActive = snowcat.tillerActive,
                            winchArmed = winchArmed,
                            modifier = Modifier.fillMaxWidth().height(110.dp),
                        )
                        // Crisp labels under each bus node
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            BusPill("BLADE", "${snowcat.bladeHeightPct}%", PBColors.PBBlueBright, Modifier.weight(1f))
                            BusPill("ECU", if (!connectionState.isConnected) "—" else if (hotMotor) "HOT" else "OK", if (!connectionState.isConnected) PBColors.TextDim else if (hotMotor) PBColors.PBRedBright else PBColors.PBGreen, Modifier.weight(1f))
                            BusPill("LINK", if (connectionState.isConnected) "${telemetry.rssiDbm}" else it.offTag, if (connectionState.isConnected) PBColors.PBGreen else PBColors.PBAmber, Modifier.weight(1f))
                            BusPill("TILLER", if (snowcat.tillerActive) "${snowcat.tillerRpmPct}%" else it.offTag, if (snowcat.tillerActive) PBColors.PBBlueBright else PBColors.TextDim, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Hero 2: Slope Attitude + Sky-Blue Live Bars
            item(key = "snowcat_hero_slope") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(PBColors.AlpineMid, PBColors.AlpineDeep)))
                        .border(1.dp, Color(0xFF8AA3BA).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SnowcatAttitudeBox(it.slopePitchTitle, telemetry.pitchDeg, isRoll = false, available = connectionState.isConnected || connectionState.isBenchTest, modifier = Modifier.weight(1f))
                            SnowcatAttitudeBox(it.slopeRollTitle, telemetry.rollDeg, isRoll = true, available = connectionState.isConnected || connectionState.isBenchTest, modifier = Modifier.weight(1f))
                        }
                        BlueProgressBar(it.winchTensionLabel, if (winchArmed) "${snowcat.winchTensionPct}%" else it.offTag, if (winchArmed) snowcat.winchTensionPct / 100f else 0f, if (snowcat.winchTensionPct > 80) PBColors.PBRedBright else PBColors.PBBlueBright)
                        BlueProgressBar(it.tillerRpmLabel, if (snowcat.tillerActive) "${snowcat.tillerRpmPct}%" else it.offTag, if (snowcat.tillerActive) snowcat.tillerRpmPct / 100f else 0f, PBColors.PBBlueBright)
                        BlueProgressBar(it.tillerPressureLabel, "${snowcat.tillerPressurePct}%", snowcat.tillerPressurePct / 100f, PBColors.PBYellow)
                    }
                }
            }

            // Hero 3: Power & Thermals
            item(key = "snowcat_hero_power") {
                TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.45f), contentPadding = 12.dp) {
                    BatteryPackBar(telemetry.voltageV, activeVehicle.cellCount, telemetry.batteryPct, telemetry.currentA)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

            val groups = listOf(
                it.telemetryTrackGroup to listOf(TelemetrySensor.SPEED, TelemetrySensor.RPM, TelemetrySensor.PITCH, TelemetrySensor.ROLL),
                it.telemetryElecGroup to listOf(TelemetrySensor.BATTERY_V, TelemetrySensor.CELL_V, TelemetrySensor.CURRENT_A, TelemetrySensor.POWER_W, TelemetrySensor.USED_MAH, TelemetrySensor.MOTOR_TEMP, TelemetrySensor.ESC_TEMP),
                it.telemetryHydGroup to listOf(TelemetrySensor.OIL_TEMP, TelemetrySensor.HYD_PRESSURE, TelemetrySensor.ENGINE_HOURS, TelemetrySensor.RSSI, TelemetrySensor.LATENCY),
            )
            groups.forEach { (title, candidates) ->
                val activeList = candidates.filter { s -> s in enabled }
                if (activeList.isNotEmpty()) {
                    item(key = "cat_group_$title") {
                        TacticalCard(borderColor = BorderSteel, contentPadding = 12.dp) {
                            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp), color = TextMuted)
                            Spacer(Modifier.height(8.dp))
                            activeList.chunked(2).forEachIndexed { rowIdx, pair ->
                                if (rowIdx > 0) Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { sensor ->
                                        val d = sensorDisplay(sensor, telemetry, activeVehicle, connectionState, preferences, strings)
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            color = VoidCharcoal,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, d.accent.copy(alpha = 0.35f)),
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                                Text(d.label, style = MaterialTheme.typography.labelMedium, color = PBColors.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                Spacer(Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.Bottom) {
                                                    Text(d.value, style = TelemetryReadoutStyle, color = PBColors.TextCrisp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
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
private fun BusPill(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = PBColors.MetalRecess,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 3.dp, vertical = 7.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = PBColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BlueProgressBar(label: String, valueText: String, fraction: Float, accent: Color) {
    val animatedFraction by animateFloatAsState(
        targetValue = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(260),
        label = "snowcatProgress",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp), color = PBColors.TextCrisp, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Text(valueText, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = accent)
        }
        Spacer(Modifier.height(3.dp))
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            drawRoundRect(PBColors.MetalRecess, cornerRadius = CornerRadius(4.5.dp.toPx()))
            val clamped = animatedFraction
            if (clamped > 0.01f) {
                drawRoundRect(color = accent, size = Size(size.width * clamped, size.height), cornerRadius = CornerRadius(4.5.dp.toPx()))
            }
        }
    }
}

@Composable
private fun SnowcatAttitudeBox(title: String, angleDeg: Float, isRoll: Boolean, available: Boolean, modifier: Modifier = Modifier) {
    val hasAngle = available && angleDeg.isFinite()
    val accent = when {
        !hasAngle -> PBColors.TextDim
        abs(angleDeg) > 25f -> PBColors.PBRedBright
        abs(angleDeg) > 18f -> PBColors.PBAmber
        else -> PBColors.PBYellow
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB31E293B))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = PBColors.TextDim, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(if (hasAngle) String.format(Locale.US, "%+.1f°", angleDeg) else "—", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = accent)
        }
        Spacer(Modifier.height(4.dp))
        SnowcatAttitudeGraphic(
            angle = if (hasAngle) angleDeg else 0f,
            isRoll = isRoll,
            available = hasAngle,
            modifier = Modifier.fillMaxWidth().height(82.dp),
        )
    }
}
