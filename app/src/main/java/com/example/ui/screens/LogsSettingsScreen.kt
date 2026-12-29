package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AppPreferences
import com.example.domain.MogKitVariant
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetrySession
import com.example.domain.UnitSystem
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.MonoFontFamily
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
fun LogsListTab(
    sessions: List<TelemetrySession>,
    preferences: AppPreferences,
    onOpenSession: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) }

    val filteredSessions = remember(sessions, searchQuery, filterMode) {
        sessions.filter { s ->
            val matchesMode = when (filterMode) {
                1 -> !s.isBenchTest
                2 -> s.isBenchTest
                else -> true
            }
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val matchesQuery = q.isEmpty() ||
                s.vehicleName.lowercase(Locale.ROOT).contains(q) ||
                s.notes.lowercase(Locale.ROOT).contains(q)
            matchesMode && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.logsSearchHint, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    0 to strings.logsFilterAll,
                    1 to strings.logsFilterHardware,
                    2 to strings.logsFilterBench,
                ).forEach { (idx, label) ->
                    FilterChip(
                        selected = filterMode == idx,
                        onClick = { filterMode = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberContainer,
                            selectedLabelColor = AmberBright,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
        if (filteredSessions.isEmpty()) {
            item {
                val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_logs) else null
                TacticalCard(contentPadding = 16.dp) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(
                            model = R.drawable.img_empty_logs,
                            contentDescription = strings.emptyLogsTitle,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(strings.emptyLogsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(strings.emptyLogsDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            val dateFmt = SimpleDateFormat("dd MMM · HH:mm", Locale.US)
            items(filteredSessions, key = { it.id }) { session ->
                TacticalCard(
                    borderColor = if (session.isBenchTest) AmberPrimary.copy(alpha = 0.55f) else BorderSteel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(session.id) }
                        .testTag("session_card_${session.id}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = session.vehicleName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                StatusPill(
                                    label = if (session.isBenchTest) strings.benchTestBadge else session.protocolId,
                                    color = if (session.isBenchTest) AmberBright else LinkHealthy,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${dateFmt.format(Date(session.startTimeMs))} · ${TelemetryCodec.formatDuration(session.durationMs)} · ${session.sampleCount} ${strings.samplesLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SessionStat(
                            strings.peakSpeedLabel,
                            "${TelemetryCodec.formatSpeed(session.peakSpeedKmh, preferences.unitSystem)} ${TelemetryCodec.speedUnitLabel(preferences.unitSystem)}",
                            AmberPrimary,
                        )
                        SessionStat(strings.minVoltageLabel, String.format(Locale.US, "%.1fV", session.minVoltageV), LinkHealthy)
                        SessionStat(
                            strings.peakTempLabel,
                            "${TelemetryCodec.formatTemp(session.peakMotorTempC, preferences.unitSystem)}${TelemetryCodec.tempUnitLabel(preferences.unitSystem)}",
                            TelemetryCyan,
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun SettingsTab(
    preferences: AppPreferences,
    presentClassCount: Int,
    totalClassCount: Int,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetUnits: (UnitSystem) -> Unit,
    onSetShowJoysticks: (Boolean) -> Unit,
    onSetSimplifiedMode: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onClearConsole: () -> Unit,
    onSeedTestFleet: () -> Unit,
    onAddMogProfile: (MogKitVariant) -> Unit = {},
    onLaunchWizard: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var selectedMogVariant by remember { mutableStateOf(MogKitVariant.FLATBED_6X6) }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = AmberBright, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(strings.settingsLanguageTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(strings.settingsLanguageDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = preferences.language == lang
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetLanguage(lang) }
                                .testTag("settings_lang_${lang.code}"),
                            color = if (selected) AmberContainer else SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, if (selected) AmberPrimary else BorderSteel),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${lang.shortLabel} · ${lang.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AmberBright else TextSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            TacticalCard {
                Text(strings.settingsUnitsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        UnitSystem.METRIC to strings.settingsUnitsMetric,
                        UnitSystem.IMPERIAL to strings.settingsUnitsImperial,
                    ).forEach { (unit, label) ->
                        FilterChip(
                            selected = preferences.unitSystem == unit,
                            onClick = { onSetUnits(unit) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberBright,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        )
                    }
                }
            }
        }
        item {
            TacticalCard {
                SettingsToggleRow(
                    title = strings.settingsJoysticksTitle,
                    subtitle = strings.settingsJoysticksDesc,
                    checked = preferences.showOnScreenJoysticks,
                    onCheckedChange = onSetShowJoysticks,
                )
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = strings.settingsSimplifiedModeTitle,
                    subtitle = strings.settingsSimplifiedModeDesc,
                    checked = preferences.simplifiedMode,
                    onCheckedChange = onSetSimplifiedMode,
                    switchTestTag = "settings_simplified_mode_switch",
                )
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = strings.settingsHapticsTitle,
                    subtitle = strings.settingsHapticsDesc,
                    checked = preferences.hapticsEnabled,
                    onCheckedChange = onSetHaptics,
                )
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = strings.settingsKeepScreenTitle,
                    subtitle = strings.settingsKeepScreenDesc,
                    checked = preferences.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn,
                )
            }
        }
        item {
            val allReady = presentClassCount >= totalClassCount
            TacticalCard(borderColor = if (allReady) LinkHealthy.copy(alpha = 0.5f) else AmberPrimary.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.testFleet.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            StatusPill(
                                label = "$presentClassCount/$totalClassCount",
                                color = if (allReady) LinkHealthy else AmberBright,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.testFleet.desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onSeedTestFleet,
                        enabled = !allReady,
                        border = BorderStroke(1.dp, if (allReady) LinkHealthy.copy(alpha = 0.6f) else AmberPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AmberBright,
                            disabledContentColor = LinkHealthy,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_seed_test_fleet_btn"),
                    ) {
                        Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (allReady) strings.testFleet.completeLabel else strings.testFleet.btn)
                    }
                }
            }
        }
        item {
            TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.mog.cardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(label = strings.mog.badge, color = AmberBright)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.mog.cardDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MogKitVariant.entries.forEach { variant ->
                        val label = when (variant) {
                            MogKitVariant.FLATBED_6X6 -> strings.mog.variantFlat6x6
                            MogKitVariant.FLATBED_4X4 -> strings.mog.variantFlat4x4
                            MogKitVariant.OVERLAND_6X6 -> strings.mog.variantOvl6x6
                            MogKitVariant.OVERLAND_4X4 -> strings.mog.variantOvl4x4
                        }
                        FilterChip(
                            selected = selectedMogVariant == variant,
                            onClick = { selectedMogVariant = variant },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberBright,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_mog_variant_${variant.id}"),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (selectedMogVariant.isOverland) {
                        "${strings.mog.overlandNote} ${strings.mog.safetyNote}"
                    } else {
                        strings.mog.safetyNote
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onAddMogProfile(selectedMogVariant) },
                    border = BorderStroke(1.dp, AmberPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_add_mog_btn"),
                ) {
                    Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.mog.addBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.onboarding.rerunTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(strings.onboarding.rerunDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onLaunchWizard,
                        border = BorderStroke(1.dp, AmberPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberBright),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_launch_wizard_btn"),
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.onboarding.rerunBtn)
                    }
                }
            }
        }
        item {
            TacticalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.settingsClearConsoleTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(strings.settingsClearConsoleDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onClearConsole,
                        border = BorderStroke(1.dp, BorderSteel),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.clearBtn)
                    }
                }
            }
        }
        item {
            TacticalCard {
                Text(strings.aboutProtocolTitle, style = MaterialTheme.typography.titleSmall, color = AmberBright)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.aboutProtocolDesc,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SessionStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidCharcoal,
                checkedTrackColor = AmberPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
            ),
        )
    }
}
