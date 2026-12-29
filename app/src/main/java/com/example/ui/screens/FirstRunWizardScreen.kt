package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.ChassisPreset
import com.example.domain.ChassisType
import com.example.domain.GearboxMode
import com.example.domain.TelemetryCodec
import com.example.domain.TransportProtocol
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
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
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FirstRunWizardScreen(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCompleteWithVehicle: (VehicleProfile) -> Unit,
    onImportVehicle: (VehicleProfile) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var importError by remember { mutableStateOf(false) }

    val initialPreset = remember { ChassisPreset.forChassis(ChassisType.DUMP_TRUCK) }
    var chassis by remember { mutableStateOf(ChassisType.DUMP_TRUCK) }
    var customImagePath by remember { mutableStateOf("") }
    var photoError by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var gearboxMode by remember { mutableStateOf(initialPreset.gearboxMode) }
    var cells by remember { mutableIntStateOf(initialPreset.cellCount.coerceIn(1, 6)) }
    var lowVolt by remember { mutableFloatStateOf(initialPreset.lowVoltAlert) }
    var critVolt by remember { mutableFloatStateOf(initialPreset.criticalVoltAlert) }
    var maxTemp by remember { mutableFloatStateOf(initialPreset.maxMotorTempC) }
    var throttleCap by remember { mutableFloatStateOf(initialPreset.throttleLimitPct.toFloat()) }
    var enabledSensors by remember { mutableStateOf(initialPreset.enabledSensors) }
    var channels by remember { mutableStateOf(initialPreset.channels) }
    var gamepadConfig by remember { mutableStateOf(initialPreset.gamepadConfig) }
    var smartPadConfig by remember { mutableStateOf(initialPreset.smartPadConfig) }

    var protocol by remember { mutableStateOf(TransportProtocol.WIFI_WS) }
    var endpoint by remember { mutableStateOf("") }
    var portStr by remember { mutableStateOf(TransportProtocol.WIFI_WS.defaultPort.toString()) }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = readTextFromUri(context, uri)
                val decoded = raw?.let { TelemetryCodec.decodeVehicleProfileJson(it) }
                if (decoded != null) {
                    importError = false
                    onImportVehicle(decoded)
                } else {
                    importError = true
                }
            }
        }
    }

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

    fun applyClassPreset(target: ChassisType) {
        val p = ChassisPreset.forChassis(target)
        val switched = chassis != target
        chassis = target
        if (switched && !customImagePath.startsWith("/")) {
            customImagePath = ""
        }
        gearboxMode = p.gearboxMode
        cells = p.cellCount.coerceIn(1, 6)
        lowVolt = p.lowVoltAlert
        critVolt = p.criticalVoltAlert
        maxTemp = p.maxMotorTempC
        throttleCap = p.throttleLimitPct.toFloat()
        enabledSensors = p.enabledSensors
        channels = p.channels
        gamepadConfig = p.gamepadConfig
        smartPadConfig = p.smartPadConfig
    }

    fun buildVehicleProfile(): VehicleProfile {
        val finalName = name.trim().ifEmpty { chassisLabel(chassis, strings) }
        val finalPort = if (protocol.isBluetooth) 0 else (portStr.toIntOrNull()?.coerceIn(1, 65535) ?: protocol.defaultPort)
        return VehicleProfile(
            id = 0L,
            name = finalName,
            chassisType = chassis,
            protocol = protocol,
            endpoint = endpoint.trim(),
            port = finalPort,
            cellCount = cells.coerceIn(1, 6),
            lowVoltAlert = lowVolt,
            criticalVoltAlert = critVolt,
            maxMotorTempC = maxTemp,
            throttleLimitPct = throttleCap.toInt().coerceIn(25, 100),
            steeringTrim = 0f,
            gearboxMode = gearboxMode,
            enabledSensors = enabledSensors,
            channels = channels,
            gamepadConfig = gamepadConfig,
            smartPadConfig = smartPadConfig,
            customImagePath = customImagePath,
            createdAtMs = System.currentTimeMillis(),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center),
        ) {
            // Top bar: step indicator pills + Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (0..3).forEach { idx ->
                        val active = idx == step
                        val done = idx < step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 28.dp else 14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        active -> AmberPrimary
                                        done -> LinkHealthy
                                        else -> BorderSteel
                                    }
                                )
                        )
                    }
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wizard_skip_btn"),
                ) {
                    Text(
                        text = strings.onboarding.skipBtn,
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Main scrollable step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (step) {
                    0 -> WelcomeStep(
                        currentLanguage = currentLanguage,
                        importError = importError,
                        onSelectLanguage = onSelectLanguage,
                        onStartNew = {
                            importError = false
                            step = 1
                        },
                        onImport = {
                            importError = false
                            importLauncher.launch(arrayOf("application/json", "text/*"))
                        },
                        onSkip = onSkip,
                    )

                    1 -> ClassAndLookStep(
                        chassis = chassis,
                        customImagePath = customImagePath,
                        photoError = photoError,
                        onSelectChassis = ::applyClassPreset,
                        onSelectPresetImage = { idx ->
                            customImagePath = if (idx == 0) "" else "$PRESET_IMAGE_PREFIX$idx"
                            photoError = false
                        },
                        onUploadPhoto = {
                            photoError = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onResetPhoto = {
                            customImagePath = ""
                            photoError = false
                        },
                    )

                    2 -> NameGearboxBatteryStep(
                        chassis = chassis,
                        name = name,
                        gearboxMode = gearboxMode,
                        cells = cells,
                        throttleCap = throttleCap,
                        onNameChange = { name = it },
                        onGearboxChange = { gearboxMode = it },
                        onCellsChange = { c ->
                            cells = c
                            lowVolt = c * 3.55f
                            critVolt = c * 3.30f
                        },
                        onThrottleCapChange = { throttleCap = it },
                    )

                    else -> ReceiverSummaryStep(
                        vehicle = buildVehicleProfile(),
                        protocol = protocol,
                        endpoint = endpoint,
                        portStr = portStr,
                        onSelectProtocol = { next ->
                            protocol = next
                            portStr = if (next.isBluetooth) "" else next.defaultPort.toString()
                        },
                        onEndpointChange = { endpoint = it },
                        onPortChange = { portStr = it.filter(Char::isDigit) },
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // Bottom action bar for steps 1..3
            if (step > 0) {
                Surface(
                    color = SurfaceArmored,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, BorderSteel),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            border = BorderStroke(1.dp, BorderSteel),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(0.4f)
                                .heightIn(min = 48.dp)
                                .testTag("wizard_back_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.onboarding.backBtn, color = TextSecondary)
                        }
                        if (step < 3) {
                            Button(
                                onClick = { step += 1 },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wizard_next_btn"),
                            ) {
                                Text(strings.onboarding.nextBtn, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            Button(
                                onClick = { onCompleteWithVehicle(buildVehicleProfile()) },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = VoidCharcoal),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wizard_finish_btn"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.onboarding.finishBtn,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    currentLanguage: AppLanguage,
    importError: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onStartNew: () -> Unit,
    onImport: () -> Unit,
    onSkip: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val heroRes = remember { chassisDrawable(ChassisType.DUMP_TRUCK) }
    val heroPainter = painterResource(heroRes)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 8f)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceElevated)
            .border(1.dp, BorderSteel, RoundedCornerShape(14.dp)),
    ) {
        AsyncImage(
            model = heroRes,
            contentDescription = strings.appName,
            placeholder = if (LocalInspectionMode.current) heroPainter else null,
            error = heroPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to VoidCharcoal.copy(alpha = 0.25f),
                            0.55f to VoidCharcoal.copy(alpha = 0.50f),
                            1f to VoidCharcoal.copy(alpha = 0.90f),
                        )
                    )
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatusPill(label = strings.onboarding.badge, color = AmberBright)
            Text(
                text = strings.onboarding.welcomeTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = strings.onboarding.welcomeSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }

    // Compact language switcher
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = currentLanguage == lang
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectLanguage(lang) }
                    .testTag("wizard_lang_${lang.code}"),
                color = if (selected) AmberContainer else SurfaceArmored,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, if (selected) AmberPrimary else BorderSteel),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = lang.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) AmberBright else TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }

    WizardChoiceCard(
        icon = Icons.Filled.AddCircleOutline,
        title = strings.onboarding.startNewTitle,
        subtitle = strings.onboarding.startNewDesc,
        accent = AmberPrimary,
        highlighted = true,
        onClick = onStartNew,
        testTag = "wizard_start_new_btn",
    )

    WizardChoiceCard(
        icon = Icons.Filled.FileUpload,
        title = strings.onboarding.importTitle,
        subtitle = strings.onboarding.importDesc,
        accent = LinkHealthy,
        highlighted = false,
        onClick = onImport,
        testTag = "wizard_import_btn",
    )

    if (importError) {
        Text(
            text = strings.onboarding.importErrorMsg,
            style = MaterialTheme.typography.labelMedium,
            color = CriticalCrimson,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    WizardChoiceCard(
        icon = Icons.Filled.PlayArrow,
        title = strings.onboarding.skipCardTitle,
        subtitle = strings.onboarding.skipCardDesc,
        accent = TextSecondary,
        highlighted = false,
        onClick = onSkip,
        testTag = "wizard_skip_card_btn",
    )
}

@Composable
private fun WizardChoiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    TacticalCard(
        borderColor = if (highlighted) AmberPrimary else BorderSteel,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (highlighted) AmberContainer else SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (highlighted) AmberBright else TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ClassAndLookStep(
    chassis: ChassisType,
    customImagePath: String,
    photoError: Boolean,
    onSelectChassis: (ChassisType) -> Unit,
    onSelectPresetImage: (Int) -> Unit,
    onUploadPhoto: () -> Unit,
    onResetPhoto: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val classDrawables = remember(chassis) { chassisDrawables(chassis) }
    val previewResolved = remember(customImagePath, chassis) {
        resolveVehicleImage(customImagePath, chassis)
    }
    val previewFallback = painterResource(previewResolved.fallbackRes)

    Text(strings.onboarding.stepClassTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    Text(strings.onboarding.stepClassDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ChassisType.entries.forEach { type ->
            FilterChip(
                selected = chassis == type,
                onClick = { onSelectChassis(type) },
                label = { Text(chassisLabel(type, strings), style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wizard_chassis_${type.id}"),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 7f)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .border(1.dp, BorderSteel, RoundedCornerShape(12.dp)),
    ) {
        AsyncImage(
            model = previewResolved.model,
            contentDescription = chassisLabel(chassis, strings),
            placeholder = if (LocalInspectionMode.current) previewFallback else null,
            error = previewFallback,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
        ) {
            StatusPill(
                label = if (previewResolved.isCustomFile) strings.garagePhoto.customBadge else chassisLabel(chassis, strings).uppercase(Locale.US),
                color = AmberBright,
            )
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
                    .clickable { onSelectPresetImage(idx) }
                    .testTag("wizard_preset_img_$idx"),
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
            onClick = onUploadPhoto,
            border = BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("wizard_upload_photo_btn"),
        ) {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.garagePhoto.uploadBtn, color = AmberBright, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (previewResolved.isCustomFile) {
            OutlinedButton(
                onClick = onResetPhoto,
                border = BorderStroke(1.dp, BorderSteel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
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
}

@Composable
private fun NameGearboxBatteryStep(
    chassis: ChassisType,
    name: String,
    gearboxMode: GearboxMode,
    cells: Int,
    throttleCap: Float,
    onNameChange: (String) -> Unit,
    onGearboxChange: (GearboxMode) -> Unit,
    onCellsChange: (Int) -> Unit,
    onThrottleCapChange: (Float) -> Unit,
) {
    val strings = LocalAppStrings.current

    Text(strings.onboarding.stepPowerTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    Text(strings.onboarding.stepPowerDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(strings.vehicleNameLabel) },
        placeholder = { Text(chassisLabel(chassis, strings)) },
        singleLine = true,
        colors = textFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wizard_name_input"),
    )

    Text(strings.gearboxLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GearboxMode.entries.forEach { mode ->
            FilterChip(
                selected = gearboxMode == mode,
                onClick = { onGearboxChange(mode) },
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wizard_gearbox_${mode.id}"),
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
                onClick = { onCellsChange(c) },
                label = { Text("${c}S", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wizard_lipo_${c}s"),
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(strings.throttleLimitLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Text("${throttleCap.toInt()}%", style = MaterialTheme.typography.labelLarge, color = AmberPrimary)
    }
    Slider(
        value = throttleCap,
        onValueChange = onThrottleCapChange,
        valueRange = 25f..100f,
        colors = SliderDefaults.colors(
            thumbColor = AmberBright,
            activeTrackColor = AmberPrimary,
            inactiveTrackColor = SurfaceElevated,
        ),
    )
}

@Composable
private fun ReceiverSummaryStep(
    vehicle: VehicleProfile,
    protocol: TransportProtocol,
    endpoint: String,
    portStr: String,
    onSelectProtocol: (TransportProtocol) -> Unit,
    onEndpointChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val resolved = remember(vehicle.customImagePath, vehicle.chassisType) {
        resolveVehicleImage(vehicle.customImagePath, vehicle.chassisType)
    }
    val fallbackPainter = painterResource(resolved.fallbackRes)
    val linkProtocols = remember {
        listOf(
            TransportProtocol.WIFI_WS,
            TransportProtocol.WIFI_TCP,
            TransportProtocol.WIFI_UDP,
            TransportProtocol.BLUETOOTH_BLE,
            TransportProtocol.BLUETOOTH_SPP,
        )
    }

    Text(strings.onboarding.stepLinkTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    Text(strings.onboarding.stepLinkDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        linkProtocols.forEach { p ->
            FilterChip(
                selected = protocol == p,
                onClick = { onSelectProtocol(p) },
                label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberContainer,
                    selectedLabelColor = AmberBright,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wizard_proto_${p.id}"),
            )
        }
    }

    if (protocol.isWifi) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = endpoint,
                onValueChange = onEndpointChange,
                label = { Text(strings.endpointLabel) },
                placeholder = { Text("192.168.4.1") },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier
                    .weight(0.68f)
                    .testTag("wizard_endpoint_input"),
            )
            OutlinedTextField(
                value = portStr,
                onValueChange = onPortChange,
                label = { Text(strings.wifiPortLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = textFieldColors(),
                modifier = Modifier.weight(0.32f),
            )
        }
    } else {
        OutlinedTextField(
            value = endpoint,
            onValueChange = onEndpointChange,
            label = { Text("MAC") },
            placeholder = { Text("AA:BB:CC:DD:EE:FF") },
            singleLine = true,
            colors = textFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wizard_endpoint_input"),
        )
    }
    Text(strings.onboarding.optionalHint, style = MaterialTheme.typography.labelSmall, color = TextMuted)

    Spacer(Modifier.height(4.dp))

    // Summary Card
    TacticalCard(borderColor = AmberPrimary.copy(alpha = 0.7f), contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = resolved.model,
                contentDescription = vehicle.name,
                placeholder = if (LocalInspectionMode.current) fallbackPainter else null,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(104.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceElevated),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = vehicle.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${chassisLabel(vehicle.chassisType, strings)} · ${vehicle.gearboxMode.id} · ${vehicle.cellCount}S",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberBright,
                )
                Text(
                    text = "${vehicle.throttleLimitPct}% · ${vehicle.enabledSensors.size} sens · ${vehicle.smartPadConfig.buttons.count { it.enabled }} pad",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(
                    text = if (vehicle.endpoint.isBlank()) {
                        vehicle.protocol.label
                    } else if (vehicle.protocol.isWifi) {
                        "${vehicle.protocol.label} · ${vehicle.endpoint}:${vehicle.port}"
                    } else {
                        "${vehicle.protocol.label} · ${vehicle.endpoint}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
