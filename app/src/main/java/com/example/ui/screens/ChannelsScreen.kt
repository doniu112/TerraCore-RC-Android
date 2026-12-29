package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ChannelConfig
import com.example.domain.ChannelMode
import com.example.domain.MogKitPresets
import com.example.domain.VehicleProfile
import com.example.i18n.LocalAppStrings
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal

@Composable
fun ChannelsScreen(
    activeVehicle: VehicleProfile?,
    livePwmProvider: (ChannelConfig) -> Int,
    onSaveChannel: (ChannelConfig, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val channels = activeVehicle?.channels ?: ChannelConfig.defaultChannels()
    var expandedChannel by remember { mutableIntStateOf(1) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            Text(strings.channelsTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Text(
                "${activeVehicle?.name ?: ""} · ${strings.channelsSubtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // Compact Live Output Monitor Bars (CH1..CH8 preview inspired by Paladin PL18 EV screen)
        item {
            TacticalCard(contentPadding = 10.dp) {
                Text(strings.channelPwmMonitor, style = MaterialTheme.typography.labelSmall, color = AmberBright)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    channels.take(8).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { cfg ->
                                val us = livePwmProvider(cfg)
                                PwmBar(
                                    label = "CH${cfg.channel} ${cfg.name.take(8)}",
                                    us = us,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // MOG 6x6 Rear-Axle 4WS Steering Calibration Card (CH3 vs CH1)
        val frontSteerCh = channels.firstOrNull { it.channel == 1 }
        val rearSteerCh = channels.firstOrNull { it.mode == ChannelMode.REAR_STEER }
        if (rearSteerCh != null) {
            item(key = "mog_rear_steer_card") {
                MogRearSteerCalibrationCard(
                    frontCh = frontSteerCh,
                    rearCh = rearSteerCh,
                    liveFrontUs = frontSteerCh?.let { livePwmProvider(it) } ?: 1500,
                    liveRearUs = livePwmProvider(rearSteerCh),
                    onSaveRearChannel = { updated -> onSaveChannel(updated, true) },
                )
            }
        }

        // Editable Per-Channel Receiver Settings
        items(channels, key = { it.channel }) { cfg ->
            val expanded = expandedChannel == cfg.channel
            ChannelConfigCard(
                cfg = cfg,
                liveUs = livePwmProvider(cfg),
                expanded = expanded,
                onToggleExpand = { expandedChannel = if (expanded) -1 else cfg.channel },
                onSaveAndSend = { updated -> onSaveChannel(updated, true) },
            )
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun PwmBar(label: String, us: Int, modifier: Modifier = Modifier) {
    val norm = ((us - 1000) / 1000f).coerceIn(0f, 1f)
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            Text("${us}µs", style = MaterialTheme.typography.labelSmall, color = TelemetryCyan)
        }
        Spacer(Modifier.height(2.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            drawRoundRect(SurfaceElevated, cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
            val center = size.width / 2f
            val targetX = norm * size.width
            val left = minOf(center, targetX)
            val width = kotlin.math.abs(targetX - center).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = if (kotlin.math.abs(us - 1500) < 25) LinkHealthy else AmberPrimary,
                topLeft = Offset(left, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawLine(TextPrimary.copy(alpha = 0.6f), Offset(center, 0f), Offset(center, size.height), 1.dp.toPx())
        }
    }
}

@Composable
private fun ChannelConfigCard(
    cfg: ChannelConfig,
    liveUs: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSaveAndSend: (ChannelConfig) -> Unit,
) {
    val strings = LocalAppStrings.current
    var mode by remember(cfg) { mutableStateOf(cfg.mode) }
    var minUs by remember(cfg) { mutableStateOf(cfg.minUs.toFloat()) }
    var midUs by remember(cfg) { mutableStateOf(cfg.neutralUs.toFloat()) }
    var maxUs by remember(cfg) { mutableStateOf(cfg.maxUs.toFloat()) }
    var deadband by remember(cfg) { mutableStateOf(cfg.deadbandPct.toFloat()) }
    var expo by remember(cfg) { mutableStateOf(cfg.expoPct.toFloat()) }
    var rampMs by remember(cfg) { mutableStateOf(cfg.rampMs.toFloat()) }
    var pumpDemand by remember(cfg) { mutableStateOf(cfg.pumpDemandPct.toFloat()) }
    var reverse by remember(cfg) { mutableStateOf(cfg.reverse) }

    TacticalCard(borderColor = if (expanded) AmberPrimary else BorderSteel) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CH${cfg.channel} · ${cfg.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                )
                Text(
                    text = "${cfg.mode.label} · ${cfg.minUs}/${cfg.neutralUs}/${cfg.maxUs}µs${if (cfg.reverse) " · REV" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${liveUs}µs", style = MaterialTheme.typography.labelMedium, color = TelemetryCyan)
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Spacer(Modifier.height(8.dp))
                Text(strings.channelModeLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChannelMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberBright,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                LabeledSlider(strings.channelMinLabel, "${minUs.toInt()} µs", minUs, 800f..1400f) { minUs = it }
                LabeledSlider(strings.channelNeutralLabel, "${midUs.toInt()} µs", midUs, 1300f..1700f) { midUs = it }
                LabeledSlider(strings.channelMaxLabel, "${maxUs.toInt()} µs", maxUs, 1600f..2200f) { maxUs = it }
                LabeledSlider(strings.channelDeadbandLabel, "${deadband.toInt()}%", deadband, 0f..20f) { deadband = it }
                LabeledSlider(strings.channelExpoLabel, "${expo.toInt()}%", expo, 0f..80f) { expo = it }
                LabeledSlider(strings.channelRampLabel, "${rampMs.toInt()} ms", rampMs, 0f..800f) { rampMs = it }
                if (mode == ChannelMode.HYDRAULIC_VALVE || mode == ChannelMode.HYDRAULIC_PUMP) {
                    LabeledSlider(strings.channelPumpDemandLabel, "${pumpDemand.toInt()}%", pumpDemand, 0f..100f) { pumpDemand = it }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.channelReverseLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Switch(
                        checked = reverse,
                        onCheckedChange = { reverse = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = VoidCharcoal, checkedTrackColor = AmberPrimary),
                    )
                }
                Button(
                    onClick = {
                        onSaveAndSend(
                            cfg.copy(
                                mode = mode,
                                minUs = minUs.toInt(),
                                neutralUs = midUs.toInt(),
                                maxUs = maxUs.toInt(),
                                deadbandPct = deadband.toInt(),
                                expoPct = expo.toInt(),
                                rampMs = rampMs.toInt(),
                                pumpDemandPct = pumpDemand.toInt(),
                                reverse = reverse,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_ch_${cfg.channel}_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sendChannelConfig, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = AmberBright)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = AmberBright, activeTrackColor = AmberPrimary, inactiveTrackColor = SurfaceElevated),
        )
    }
}

@Composable
private fun MogRearSteerCalibrationCard(
    frontCh: ChannelConfig?,
    rearCh: ChannelConfig,
    liveFrontUs: Int,
    liveRearUs: Int,
    onSaveRearChannel: (ChannelConfig) -> Unit,
) {
    val strings = LocalAppStrings.current
    var ratioPct by remember(rearCh) { mutableStateOf(MogKitPresets.rearSteerRatioPct(rearCh).toFloat()) }
    var reverse by remember(rearCh) { mutableStateOf(rearCh.reverse) }
    val (previewMin, previewMax) = remember(rearCh.neutralUs, ratioPct) {
        MogKitPresets.rearSteerEndpoints(rearCh.neutralUs, ratioPct.toInt())
    }
    val modeLabel = when {
        ratioPct.toInt() == 0 -> strings.mog.modeFrontOnly
        reverse -> "${ratioPct.toInt()}% · OPP"
        else -> "${ratioPct.toInt()}% · CRAB"
    }

    TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.7f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.mog.rearSteerTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                label = modeLabel,
                color = if (ratioPct.toInt() == 0) TextSecondary else if (reverse) AmberBright else LinkHealthy,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = strings.mog.fixtureHint,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "CH${frontCh?.channel ?: 1}: ${liveFrontUs}µs",
                style = MaterialTheme.typography.labelSmall,
                color = TelemetryCyan,
            )
            Text(
                text = "CH${rearCh.channel}: ${liveRearUs}µs ($previewMin/${rearCh.neutralUs}/$previewMax)",
                style = MaterialTheme.typography.labelSmall,
                color = AmberBright,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = ratioPct.toInt() > 0 && reverse,
                onClick = {
                    if (ratioPct.toInt() == 0) ratioPct = MogKitPresets.REAR_STEER_RATIO_PCT.toFloat()
                    reverse = true
                },
                label = { Text(strings.mog.modeCounter, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mog_mode_counter_chip"),
            )
            FilterChip(
                selected = ratioPct.toInt() > 0 && !reverse,
                onClick = {
                    if (ratioPct.toInt() == 0) ratioPct = MogKitPresets.REAR_STEER_RATIO_PCT.toFloat()
                    reverse = false
                },
                label = { Text(strings.mog.modeCrab, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mog_mode_crab_chip"),
            )
            FilterChip(
                selected = ratioPct.toInt() == 0,
                onClick = { ratioPct = 0f },
                label = { Text(strings.mog.modeFrontOnly, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mog_mode_front_only_chip"),
            )
            FilterChip(
                selected = ratioPct.toInt() == MogKitPresets.REAR_STEER_RATIO_PCT && reverse,
                onClick = {
                    ratioPct = MogKitPresets.REAR_STEER_RATIO_PCT.toFloat()
                    reverse = true
                },
                label = { Text(strings.mog.preset38Btn, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mog_preset_38_chip"),
            )
        }
        Spacer(Modifier.height(4.dp))
        LabeledSlider(
            label = strings.mog.rearSteerRatio,
            valueText = "${ratioPct.toInt()}%",
            value = ratioPct,
            range = 0f..100f,
            onChange = { ratioPct = it },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(label = strings.mog.fixturePill, color = TelemetryCyan)
            StatusPill(label = strings.mog.batterySafetyPill, color = AmberBright)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                onSaveRearChannel(
                    rearCh.copy(
                        mode = ChannelMode.REAR_STEER,
                        minUs = previewMin,
                        maxUs = previewMax,
                        reverse = reverse,
                    )
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("mog_save_rear_steer_btn"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.sendChannelConfig, fontWeight = FontWeight.Bold)
        }
    }
}
