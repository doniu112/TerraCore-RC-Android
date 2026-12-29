package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.domain.AppPreferences
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetrySample
import com.example.domain.TelemetrySession
import com.example.i18n.LocalAppStrings
import com.example.ui.components.MultiSeriesTelemetryChart
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun LogDetailScreen(
    session: TelemetrySession?,
    samples: List<TelemetrySample>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onDelete: () -> Unit,
    onCsvExported: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSpeed by remember { mutableStateOf(true) }
    var showVoltage by remember { mutableStateOf(true) }
    var showTemp by remember { mutableStateOf(false) }
    var showSignal by remember { mutableStateOf(false) }
    var selectedIdx by remember { mutableStateOf<Int?>(null) }
    var notesInput by remember { mutableStateOf(session?.notes ?: "") }

    LaunchedEffect(session?.id) {
        if (session != null) notesInput = session.notes
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("log_detail_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(strings.runDetailTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    if (session != null) {
                        Text(session.vehicleName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
            if (session != null) {
                StatusPill(
                    label = if (session.isBenchTest) strings.benchTestBadge else session.protocolId,
                    color = if (session.isBenchTest) AmberBright else LinkHealthy,
                )
            }
        }

        if (session == null) return@Column

        // Summary Card
        TacticalCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DetailMetric(strings.durationLabel, TelemetryCodec.formatDuration(session.durationMs), TextPrimary)
                DetailMetric(
                    strings.peakSpeedLabel,
                    "${TelemetryCodec.formatSpeed(session.peakSpeedKmh, preferences.unitSystem)} ${TelemetryCodec.speedUnitLabel(preferences.unitSystem)}",
                    AmberPrimary,
                )
                DetailMetric(strings.minVoltageLabel, String.format(Locale.US, "%.1fV", session.minVoltageV), LinkHealthy)
                DetailMetric(
                    strings.peakTempLabel,
                    "${TelemetryCodec.formatTemp(session.peakMotorTempC, preferences.unitSystem)}${TelemetryCodec.tempUnitLabel(preferences.unitSystem)}",
                    CautionOrange,
                )
            }
        }

        // Interactive Multi-Series Chart
        TacticalCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SeriesChip(strings.chartSpeed, showSpeed, AmberPrimary, { showSpeed = !showSpeed }, Modifier.weight(1f))
                SeriesChip(strings.chartVoltage, showVoltage, LinkHealthy, { showVoltage = !showVoltage }, Modifier.weight(1f))
                SeriesChip(strings.chartTemp, showTemp, CautionOrange, { showTemp = !showTemp }, Modifier.weight(1f))
                SeriesChip(strings.chartSignal, showSignal, TelemetryCyan, { showSignal = !showSignal }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            MultiSeriesTelemetryChart(
                samples = samples,
                showSpeed = showSpeed,
                showVoltage = showVoltage,
                showTemp = showTemp,
                showSignal = showSignal,
                selectedIndex = selectedIdx,
                onSelectIndex = { selectedIdx = it },
                modifier = Modifier.height(220.dp),
            )
            Spacer(Modifier.height(8.dp))
            val inspected = selectedIdx?.let { samples.getOrNull(it) }
            if (inspected != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "@${TelemetryCodec.formatDuration(inspected.offsetMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${TelemetryCodec.formatSpeed(inspected.speedKmh, preferences.unitSystem)} ${TelemetryCodec.speedUnitLabel(preferences.unitSystem)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberPrimary,
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fV", inspected.voltageV),
                        style = MaterialTheme.typography.labelMedium,
                        color = LinkHealthy,
                    )
                    Text(
                        text = "${TelemetryCodec.formatTemp(inspected.motorTempC, preferences.unitSystem)}${TelemetryCodec.tempUnitLabel(preferences.unitSystem)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CautionOrange,
                    )
                    Text(
                        text = "${inspected.rssiDbm}dBm",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryCyan,
                    )
                }
            } else {
                Text(strings.scrubHint, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }

        // Field Notes
        TacticalCard {
            Text(strings.notesLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                placeholder = { Text(strings.notesHint, style = MaterialTheme.typography.bodySmall) },
                minLines = 3,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onSaveNotes(notesInput.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(strings.saveNotesBtn, fontWeight = FontWeight.Bold)
            }
        }

        // Export CSV & Delete actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        runCatching {
                            val csv = TelemetryCodec.buildCsvExport(session, samples)
                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val file = File(dir, "terracore_run_${session.id}.csv")
                            file.writeText(csv)
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file,
                            )
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, strings.exportCsvBtn))
                            onCsvExported()
                        }
                    }
                },
                border = BorderStroke(1.dp, AmberPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("export_csv_btn"),
            ) {
                Icon(Icons.Filled.IosShare, contentDescription = null, tint = AmberBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.exportCsvBtn, color = AmberBright)
            }
            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, CriticalCrimson),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("delete_run_btn"),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = CriticalCrimson, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.deleteRunBtn, color = CriticalCrimson)
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun DetailMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun SeriesChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = accent.copy(alpha = 0.2f),
            selectedLabelColor = accent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderColor = accent,
            borderColor = BorderSteel,
        ),
        modifier = modifier.heightIn(min = 48.dp),
    )
}
