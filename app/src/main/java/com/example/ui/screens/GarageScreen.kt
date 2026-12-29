package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.ChannelConfig
import com.example.domain.ChassisPreset
import com.example.domain.ChassisType
import com.example.domain.GamepadConfig
import com.example.domain.GearboxMode
import com.example.domain.SmartPadConfig
import com.example.domain.TelemetryCodec
import com.example.domain.TelemetrySensor
import com.example.domain.TransportProtocol
import com.example.domain.VehicleProfile
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.StatusPill
import com.example.ui.components.TacticalCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    vehicles: List<VehicleProfile>,
    activeVehicleId: Long?,
    onSelectVehicle: (Long) -> Unit,
    onSaveVehicle: (VehicleProfile) -> Unit,
    onDeleteVehicle: (Long) -> Unit,
    onImportConfig: (VehicleProfile) -> Unit = {},
    onConfigExported: () -> Unit = {},
    onConfigImportError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingVehicle by remember { mutableStateOf<VehicleProfile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<VehicleProfile?>(null) }
    var pendingExport by remember { mutableStateOf<VehicleProfile?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = readTextFromUri(context, uri)
                val decoded = raw?.let { TelemetryCodec.decodeVehicleProfileJson(it) }
                if (decoded != null) {
                    onImportConfig(decoded)
                } else {
                    onConfigImportError()
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val target = pendingExport
        pendingExport = null
        if (uri != null && target != null) {
            scope.launch {
                val json = TelemetryCodec.encodeVehicleProfileJson(target)
                if (writeTextToUri(context, uri, json)) {
                    onConfigExported()
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.garageTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text(strings.garageSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                        border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("garage_import_json_btn"),
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.onboarding.importBtn,
                            color = AmberBright,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }

            items(vehicles, key = { it.id }) { vehicle ->
                val isActive = vehicle.id == activeVehicleId
                VehicleProfileCard(
                    vehicle = vehicle,
                    isActive = isActive,
                    onSelect = { onSelectVehicle(vehicle.id) },
                    onEdit = {
                        editingVehicle = vehicle
                        showEditor = true
                    },
                    onExport = {
                        pendingExport = vehicle
                        val safeName = vehicle.name
                            .replace(Regex("[^a-zA-Z0-9_-]+"), "_")
                            .trim('_')
                            .ifBlank { vehicle.chassisType.id.lowercase(Locale.US) }
                        exportLauncher.launch("terracore_$safeName.json")
                    },
                    onDelete = { pendingDelete = vehicle },
                    canDelete = vehicles.size > 1,
                )
            }

            item { Spacer(Modifier.height(84.dp)) }
        }

        FloatingActionButton(
            onClick = {
                editingVehicle = null
                showEditor = true
            },
            containerColor = AmberPrimary,
            contentColor = VoidCharcoal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("garage_add_fab"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = strings.addVehicle)
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = SurfaceArmored,
            contentColor = TextPrimary,
        ) {
            VehicleEditorSheet(
                existing = editingVehicle,
                onSave = { profile ->
                    onSaveVehicle(profile)
                    showEditor = false
                },
                onCancel = { showEditor = false },
            )
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = SurfaceArmored,
            title = { Text(strings.deleteConfirmTitle, color = TextPrimary) },
            text = { Text(strings.deleteConfirmBody, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVehicle(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CriticalCrimson, contentColor = TextPrimary),
                ) {
                    Text(strings.deleteConfirmBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancelBtn, color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun VehicleProfileCard(
    vehicle: VehicleProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean,
) {
    val strings = LocalAppStrings.current
    val resolved = remember(vehicle.customImagePath, vehicle.chassisType) {
        resolveVehicleImage(vehicle.customImagePath, vehicle.chassisType)
    }
    val fallbackPainter = painterResource(resolved.fallbackRes)

    TacticalCard(
        borderColor = if (isActive) AmberPrimary else BorderSteel,
        contentPadding = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(SurfaceElevated),
        ) {
            AsyncImage(
                model = resolved.model,
                contentDescription = vehicle.name,
                placeholder = if (LocalInspectionMode.current) fallbackPainter else null,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to VoidCharcoal.copy(alpha = 0.50f),
                                0.35f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1f to VoidCharcoal.copy(alpha = 0.65f),
                            )
                        )
                    ),
            )
            BadgeOverlayRow(vehicle, isActive, isCustomPhoto = resolved.isCustomFile, strings = strings)
        }

        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vehicle.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${vehicle.protocol.label} · ${vehicle.cellCount}S · ${vehicle.gearboxMode.id} · ${vehicle.enabledSensors.size} sens · ${vehicle.smartPadConfig.buttons.count { it.enabled }} pad",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Row {
                    IconButton(onClick = onExport, modifier = Modifier.testTag("export_vehicle_${vehicle.id}")) {
                        Icon(Icons.Filled.FileDownload, contentDescription = strings.onboarding.exportBtn, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_vehicle_${vehicle.id}")) {
                        Icon(Icons.Filled.Edit, contentDescription = strings.editVehicle, tint = AmberPrimary, modifier = Modifier.size(20.dp))
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_vehicle_${vehicle.id}")) {
                            Icon(Icons.Filled.Delete, contentDescription = strings.deleteVehicle, tint = TextMuted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            if (!isActive) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSelect,
                    border = BorderStroke(1.dp, AmberPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.setActiveBtn, color = AmberBright, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun BadgeOverlayRow(
    vehicle: VehicleProfile,
    isActive: Boolean,
    isCustomPhoto: Boolean,
    strings: AppStrings,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(label = chassisLabel(vehicle.chassisType, strings).uppercase(Locale.US), color = AmberBright)
            if (isCustomPhoto) {
                StatusPill(label = strings.garagePhoto.customBadge, color = TextPrimary)
            }
        }
        if (isActive) {
            StatusPill(label = strings.activeBadge, color = LinkHealthy)
        }
    }
}

@Composable
private fun VehicleEditorSheet(
    existing: VehicleProfile?,
    onSave: (VehicleProfile) -> Unit,
    onCancel: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initialPreset = remember { ChassisPreset.forChassis(existing?.chassisType ?: ChassisType.DUMP_TRUCK) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var chassis by remember { mutableStateOf(existing?.chassisType ?: ChassisType.DUMP_TRUCK) }
    var gearboxMode by remember { mutableStateOf(existing?.gearboxMode ?: initialPreset.gearboxMode) }
    var protocol by remember { mutableStateOf(existing?.protocol ?: TransportProtocol.WIFI_WS) }
    var endpoint by remember { mutableStateOf(existing?.endpoint ?: "192.168.4.1") }
    var portStr by remember { mutableStateOf((existing?.port ?: protocol.defaultPort).takeIf { it > 0 }?.toString() ?: "") }
    var cells by remember { mutableIntStateOf((existing?.cellCount ?: initialPreset.cellCount).coerceIn(1, 6)) }
    var capacityStr by remember { mutableStateOf((existing?.batteryCapacityMah ?: 5000).coerceIn(500, 25000).toString()) }
    var lowVolt by remember { mutableStateOf(String.format(Locale.US, "%.1f", existing?.lowVoltAlert ?: initialPreset.lowVoltAlert)) }
    var critVolt by remember { mutableStateOf(String.format(Locale.US, "%.1f", existing?.criticalVoltAlert ?: initialPreset.criticalVoltAlert)) }
    var maxTemp by remember { mutableStateOf(String.format(Locale.US, "%.0f", existing?.maxMotorTempC ?: initialPreset.maxMotorTempC)) }
    var throttleCap by remember { mutableFloatStateOf((existing?.throttleLimitPct ?: initialPreset.throttleLimitPct).toFloat()) }
    var enabledSensors by remember { mutableStateOf(existing?.enabledSensors ?: initialPreset.enabledSensors) }
    var channels by remember { mutableStateOf(existing?.channels ?: initialPreset.channels) }
    var gamepadConfig by remember { mutableStateOf(existing?.gamepadConfig ?: initialPreset.gamepadConfig) }
    var smartPadConfig by remember { mutableStateOf(existing?.smartPadConfig ?: initialPreset.smartPadConfig) }
    var customImagePath by remember { mutableStateOf(existing?.customImagePath ?: "") }
    var photoError by remember { mutableStateOf(false) }
    var presetAppliedNotice by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyVehiclePhotoToInternal(context, uri)
                if (savedPath != null) {
                    customImagePath = savedPath
                    photoError = false
                } else {
                    photoError = true
                }
            }
        }
    }

    fun applyPreset(targetChassis: ChassisType) {
        val p = ChassisPreset.forChassis(targetChassis)
        gearboxMode = p.gearboxMode
        cells = p.cellCount
        lowVolt = String.format(Locale.US, "%.1f", p.lowVoltAlert)
        critVolt = String.format(Locale.US, "%.1f", p.criticalVoltAlert)
        maxTemp = String.format(Locale.US, "%.0f", p.maxMotorTempC)
        throttleCap = p.throttleLimitPct.toFloat()
        enabledSensors = p.enabledSensors
        channels = p.channels
        gamepadConfig = p.gamepadConfig
        smartPadConfig = p.smartPadConfig
        presetAppliedNotice = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (existing == null) strings.addVehicle else strings.editVehicle,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(strings.vehicleNameLabel) },
            singleLine = true,
            colors = textFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vehicle_name_input"),
        )
        Text(strings.chassisTypeLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ChassisType.entries.forEach { type ->
                FilterChip(
                    selected = chassis == type,
                    onClick = {
                        val switched = chassis != type
                        chassis = type
                        if (switched && !customImagePath.startsWith("/")) {
                            customImagePath = ""
                        }
                        if (existing == null) applyPreset(type) else presetAppliedNotice = false
                    },
                    label = { Text(chassisLabel(type, strings), style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberBright,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        val classDrawables = remember(chassis) { chassisDrawables(chassis) }
        val previewResolved = remember(customImagePath, chassis) {
            resolveVehicleImage(customImagePath, chassis)
        }
        val previewFallback = painterResource(previewResolved.fallbackRes)
        Text(strings.garagePhoto.photoLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7f)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceElevated),
        ) {
            AsyncImage(
                model = previewResolved.model,
                contentDescription = chassisLabel(chassis, strings),
                placeholder = if (LocalInspectionMode.current) previewFallback else null,
                error = previewFallback,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (previewResolved.isCustomFile) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    StatusPill(label = strings.garagePhoto.customBadge, color = AmberBright)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            classDrawables.forEachIndexed { idx, resId ->
                val isSelected = !previewResolved.isCustomFile && previewResolved.selectedPresetIndex == idx
                val thumbPainter = painterResource(resId)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(16f / 9f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) AmberPrimary else BorderSteel,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable {
                            customImagePath = if (idx == 0) "" else "$PRESET_IMAGE_PREFIX$idx"
                            photoError = false
                        }
                        .testTag("vehicle_preset_img_$idx"),
                ) {
                    AsyncImage(
                        model = resId,
                        contentDescription = "${chassisLabel(chassis, strings)} ${idx + 1}",
                        placeholder = if (LocalInspectionMode.current) thumbPainter else null,
                        error = thumbPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(AmberPrimary.copy(alpha = 0.14f)),
                        )
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = AmberBright,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(18.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    photoError = false
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("upload_vehicle_photo_btn"),
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.garagePhoto.uploadBtn, color = AmberBright, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (previewResolved.isCustomFile) {
                OutlinedButton(
                    onClick = {
                        customImagePath = ""
                        photoError = false
                    },
                    border = BorderStroke(1.dp, BorderSteel),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_vehicle_photo_btn"),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.garagePhoto.resetBtn, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (photoError) {
            Text(strings.garagePhoto.errorMsg, style = MaterialTheme.typography.labelSmall, color = CriticalCrimson)
        }
        OutlinedButton(
            onClick = { applyPreset(chassis) },
            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("apply_class_preset_btn"),
        ) {
            Text(
                text = if (presetAppliedNotice) {
                    "${strings.smartPad.presetAppliedMsg} (${chassisLabel(chassis, strings)})"
                } else {
                    "${strings.smartPad.applyPresetBtn}: ${chassisLabel(chassis, strings)}"
                },
                color = if (presetAppliedNotice) LinkHealthy else AmberBright,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(strings.gearboxLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GearboxMode.entries.forEach { mode ->
                FilterChip(
                    selected = gearboxMode == mode,
                    onClick = { gearboxMode = mode },
                    label = {
                        Text(
                            if (mode == GearboxMode.AUTO) strings.gearboxAuto else strings.gearboxManual,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.cellCountLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(
                text = String.format(Locale.US, "%dS · %.1fV / %.1fV max", cells, cells * 3.7f, cells * 4.2f),
                style = MaterialTheme.typography.labelSmall,
                color = AmberPrimary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (1..6).forEach { c ->
                FilterChip(
                    selected = cells == c,
                    onClick = {
                        cells = c
                        lowVolt = String.format(Locale.US, "%.1f", c * 3.55f)
                        critVolt = String.format(Locale.US, "%.1f", c * 3.30f)
                    },
                    label = { Text("${c}S", style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lipo_cell_${c}s"),
                )
            }
        }
        // Configurable Battery Pack Capacity (mAh)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.uniTouch.packCapacityLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            if (chassis == ChassisType.UNIMOG) {
                Text(strings.uniTouch.mogBayLimitHint, style = MaterialTheme.typography.labelSmall, color = AmberPrimary)
            }
        }
        OutlinedTextField(
            value = capacityStr,
            onValueChange = { capacityStr = it.filter { ch -> ch.isDigit() }.take(5) },
            label = { Text(strings.uniTouch.packCapacityLabel) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = textFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("battery_capacity_input"),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(2200, 3300, 5000, 6200, 7100).forEach { cap ->
                FilterChip(
                    selected = capacityStr.toIntOrNull() == cap,
                    onClick = { capacityStr = cap.toString() },
                    label = { Text("${cap} mAh", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("battery_cap_$cap"),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                label = { Text(strings.endpointLabel) },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.weight(0.68f),
            )
            OutlinedTextField(
                value = portStr,
                onValueChange = { portStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(strings.wifiPortLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = textFieldColors(),
                modifier = Modifier.weight(0.32f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = lowVolt,
                onValueChange = { lowVolt = it },
                label = { Text(strings.lowVoltAlertLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = textFieldColors(),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = critVolt,
                onValueChange = { critVolt = it },
                label = { Text(strings.critVoltAlertLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = textFieldColors(),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = maxTemp,
                onValueChange = { maxTemp = it },
                label = { Text(strings.maxTempAlertLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = textFieldColors(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.throttleLimitLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text("${throttleCap.toInt()}%", style = MaterialTheme.typography.labelLarge, color = AmberPrimary)
        }
        Slider(
            value = throttleCap,
            onValueChange = { throttleCap = it },
            valueRange = 25f..100f,
            colors = SliderDefaults.colors(thumbColor = AmberBright, activeTrackColor = AmberPrimary, inactiveTrackColor = SurfaceElevated),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, BorderSteel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(strings.cancelBtn, color = TextSecondary)
            }
            Button(
                onClick = {
                    val trimmedName = name.trim().ifEmpty { chassisLabel(chassis, strings) }
                    onSave(
                        VehicleProfile(
                            id = existing?.id ?: 0L,
                            name = trimmedName,
                            chassisType = chassis,
                            protocol = protocol,
                            endpoint = endpoint.trim(),
                            port = portStr.toIntOrNull() ?: protocol.defaultPort,
                            cellCount = cells.coerceIn(1, 6),
                            batteryCapacityMah = (capacityStr.toIntOrNull() ?: 5000).coerceIn(500, 25000),
                            lowVoltAlert = lowVolt.toFloatOrNull() ?: (cells * 3.55f),
                            criticalVoltAlert = critVolt.toFloatOrNull() ?: (cells * 3.30f),
                            maxMotorTempC = maxTemp.toFloatOrNull() ?: 72f,
                            throttleLimitPct = throttleCap.toInt().coerceIn(25, 100),
                            steeringTrim = existing?.steeringTrim ?: 0f,
                            gearboxMode = gearboxMode,
                            enabledSensors = enabledSensors,
                            channels = channels,
                            gamepadConfig = gamepadConfig,
                            smartPadConfig = smartPadConfig,
                            customImagePath = customImagePath,
                            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis(),
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_vehicle_btn"),
            ) {
                Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

private const val MAX_PHOTO_IMPORT_BYTES = 15L * 1024L * 1024L
private const val MAX_CONFIG_IMPORT_BYTES = 262_144

internal suspend fun copyVehiclePhotoToInternal(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "vehicle_photos").apply { mkdirs() }
            val dest = File(dir, "veh_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_PHOTO_IMPORT_BYTES) {
                            dest.delete()
                            return@withContext null
                        }
                        output.write(buffer, 0, read)
                    }
                    if (total <= 0L) {
                        dest.delete()
                        return@withContext null
                    }
                }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

internal suspend fun readTextFromUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_CONFIG_IMPORT_BYTES) return@withContext null
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrNull()
    }

internal suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(content)
            } ?: return@withContext false
            true
        }.getOrDefault(false)
    }

internal const val PRESET_IMAGE_PREFIX = "preset:"

internal data class ResolvedVehicleImage(
    val model: Any,
    val fallbackRes: Int,
    val isCustomFile: Boolean,
    val selectedPresetIndex: Int?,
)

internal fun resolveVehicleImage(customImagePath: String, chassisType: ChassisType): ResolvedVehicleImage {
    val options = chassisDrawables(chassisType)
    val defaultRes = options.first()
    if (customImagePath.isBlank()) {
        return ResolvedVehicleImage(model = defaultRes, fallbackRes = defaultRes, isCustomFile = false, selectedPresetIndex = 0)
    }
    if (customImagePath.startsWith(PRESET_IMAGE_PREFIX)) {
        val idx = customImagePath.removePrefix(PRESET_IMAGE_PREFIX).toIntOrNull()?.coerceIn(0, options.lastIndex) ?: 0
        val res = options[idx]
        return ResolvedVehicleImage(model = res, fallbackRes = defaultRes, isCustomFile = false, selectedPresetIndex = idx)
    }
    if (customImagePath.contains("..")) {
        return ResolvedVehicleImage(model = defaultRes, fallbackRes = defaultRes, isCustomFile = false, selectedPresetIndex = 0)
    }
    val file = File(customImagePath)
    return if (file.exists() && file.isFile) {
        ResolvedVehicleImage(model = file, fallbackRes = defaultRes, isCustomFile = true, selectedPresetIndex = null)
    } else {
        ResolvedVehicleImage(model = defaultRes, fallbackRes = defaultRes, isCustomFile = false, selectedPresetIndex = 0)
    }
}

fun chassisDrawables(type: ChassisType): List<Int> = when (type) {
    ChassisType.DUMP_TRUCK -> listOf(
        R.drawable.img_vehicle_dump_truck_1798451678752,
        R.drawable.img_dump_truck_yellow_1798465379722,
        R.drawable.img_dump_truck_white_1798465380684,
    )
    ChassisType.TRUCK -> listOf(
        R.drawable.img_vehicle_truck_1798451725990,
        R.drawable.img_truck_red_1798465381434,
        R.drawable.img_truck_blue_1798465381635,
    )
    ChassisType.TRUCK_TRAILER -> listOf(
        R.drawable.img_trailer_black_1798466789404,
        R.drawable.img_trailer_red_1798466788995,
        R.drawable.img_trailer_blue_1798466790210,
    )
    ChassisType.UNIMOG -> listOf(
        R.drawable.img_unimog_olive_1798571064407,
        R.drawable.img_unimog_orange_1798571064062,
        R.drawable.img_unimog_sand_1798571064490,
    )
    ChassisType.ARTICULATED_HAULER -> listOf(
        R.drawable.img_hauler_yellow_1798466789614,
        R.drawable.img_hauler_orange_1798466790608,
        R.drawable.img_hauler_grey_1798466790292,
    )
    ChassisType.TRACTOR -> listOf(
        R.drawable.img_tractor_green_1798466804676,
        R.drawable.img_tractor_red_1798466804779,
        R.drawable.img_tractor_blue_1798466805144,
    )
    ChassisType.FORKLIFT -> listOf(
        R.drawable.img_forklift_yellow_1798466805755,
        R.drawable.img_forklift_orange_1798466806467,
        R.drawable.img_forklift_grey_1798466806385,
    )
    ChassisType.EXCAVATOR -> listOf(
        R.drawable.img_vehicle_excavator_1798451678561,
        R.drawable.img_excavator_yellow_1798465381870,
        R.drawable.img_excavator_orange_1798465382227,
    )
    ChassisType.LOADER -> listOf(
        R.drawable.img_vehicle_loader_1798451724637,
        R.drawable.img_loader_yellow_1798465403733,
        R.drawable.img_loader_green_1798465403797,
    )
    ChassisType.SNOWCAT -> listOf(
        R.drawable.img_vehicle_snowcat_1798451678653,
        R.drawable.img_snowcat_red_1798465404132,
        R.drawable.img_snowcat_blue_1798465406876,
    )
    ChassisType.TRACKED -> listOf(
        R.drawable.img_vehicle_tracked_1798451724563,
        R.drawable.img_tracked_olive_1798465405201,
        R.drawable.img_tracked_orange_1798465405016,
    )
    ChassisType.CRAWLER -> listOf(
        R.drawable.img_vehicle_crawler,
        R.drawable.img_crawler_olive_1798465428022,
        R.drawable.img_crawler_sand_1798465429369,
    )
    ChassisType.BUGGY -> listOf(
        R.drawable.img_vehicle_buggy,
        R.drawable.img_buggy_red_1798465429055,
        R.drawable.img_buggy_cyan_1798465430083,
    )
    ChassisType.ROVER -> listOf(
        R.drawable.img_vehicle_rover,
        R.drawable.img_rover_white_1798465429636,
        R.drawable.img_rover_olive_1798465429008,
    )
}

fun chassisDrawable(type: ChassisType): Int = chassisDrawables(type).first()

internal fun chassisLabel(type: ChassisType, strings: AppStrings): String = when (type) {
    ChassisType.TRUCK -> strings.chassisTruck
    ChassisType.TRUCK_TRAILER -> strings.extraChassis.truckTrailer
    ChassisType.UNIMOG -> strings.extraChassis.unimog
    ChassisType.DUMP_TRUCK -> strings.chassisDumpTruck
    ChassisType.ARTICULATED_HAULER -> strings.extraChassis.articulatedHauler
    ChassisType.TRACTOR -> strings.extraChassis.tractor
    ChassisType.FORKLIFT -> strings.extraChassis.forklift
    ChassisType.EXCAVATOR -> strings.chassisExcavator
    ChassisType.LOADER -> strings.chassisLoader
    ChassisType.SNOWCAT -> strings.chassisSnowcat
    ChassisType.CRAWLER -> strings.chassisCrawler
    ChassisType.BUGGY -> strings.chassisBuggy
    ChassisType.ROVER -> strings.chassisRover
    ChassisType.TRACKED -> strings.chassisTracked
}
