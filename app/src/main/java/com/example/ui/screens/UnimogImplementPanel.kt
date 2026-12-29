package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AuxState
import com.example.domain.BladePreset
import com.example.domain.UnimogImplementState
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import kotlin.math.roundToInt

private const val IMP_PLOW = 0
private const val IMP_SPREADER = 1
private const val IMP_SWEEPER = 2
private const val IMP_CRANE = 3

/**
 * Unimog UNI-TOUCH municipal implement console:
 * front snow plow (height, angle, float, blade mode), salt/sand spreader (rate, width, brine),
 * PTO sweeper/mower (active, RPM, raise/lower), and rear tipper bed & crane arm.
 */
@Composable
fun UnimogImplementPanel(
    aux: AuxState,
    implements: UnimogImplementState,
    bladePreset: BladePreset,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
    onSetBladePreset: (BladePreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val u = LocalAppStrings.current.uniImp
    var selectedTab by remember { mutableIntStateOf(IMP_PLOW) }

    val tabs = listOf(
        Triple(IMP_PLOW, u.tabPlow, implements.plowMounted),
        Triple(IMP_SPREADER, u.tabSpreader, implements.spreaderActive),
        Triple(IMP_SWEEPER, u.tabSweeper, implements.sweeperActive),
        Triple(IMP_CRANE, u.tabCrane, implements.craneActive || aux.bedUp || aux.bedDown),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("unitouch_implement_panel"),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Sub-tab selector strip with active status LED dots
        item(key = "imp_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tabs.forEach { (idx, label, isOn) ->
                    val selected = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                            .testTag("imp_tab_$idx"),
                        color = if (selected) AmberContainer else VoidCharcoal,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) AmberPrimary else BorderSteel,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isOn) LinkHealthy else TextMuted.copy(alpha = 0.45f)),
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) AmberBright else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        item(key = "imp_body_$selectedTab") {
            when (selectedTab) {
                IMP_PLOW -> PlowControlCard(
                    implements = implements,
                    bladePreset = bladePreset,
                    onUpdateImplements = onUpdateImplements,
                    onSetBladePreset = onSetBladePreset,
                )
                IMP_SPREADER -> SpreaderControlCard(
                    implements = implements,
                    onUpdateImplements = onUpdateImplements,
                )
                IMP_SWEEPER -> SweeperControlCard(
                    aux = aux,
                    implements = implements,
                    onUpdateAux = onUpdateAux,
                    onUpdateImplements = onUpdateImplements,
                )
                else -> CraneAndTipperCard(
                    aux = aux,
                    implements = implements,
                    onUpdateAux = onUpdateAux,
                    onUpdateImplements = onUpdateImplements,
                )
            }
        }
    }
}

@Composable
private fun PlowControlCard(
    implements: UnimogImplementState,
    bladePreset: BladePreset,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
    onSetBladePreset: (BladePreset) -> Unit,
) {
    val u = LocalAppStrings.current.uniImp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VoidCharcoal)
            .border(1.dp, if (implements.plowMounted) AmberPrimary.copy(alpha = 0.7f) else BorderSteel, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(u.plowTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
            ImplementToggleButton(
                active = implements.plowMounted,
                activeLabel = u.mountedLabel,
                inactiveLabel = u.stowedLabel,
                accent = AmberPrimary,
                testTag = "plow_mount_toggle",
                onClick = { onUpdateImplements { it.copy(plowMounted = !it.plowMounted) } },
            )
        }

        // Live top-down snow plow blade preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceArmored),
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f + 10.dp.toPx()
            val accent = when {
                !implements.plowMounted -> TextMuted
                implements.plowFloat -> TelemetryCyan
                else -> CautionOrange
            }
            // Cab bumper reference
            drawRoundRect(
                color = SurfaceElevated,
                topLeft = Offset(cx - 32.dp.toPx(), cy + 6.dp.toPx()),
                size = Size(64.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            // Hydraulic push arms
            drawLine(BorderSteel, Offset(cx - 18.dp.toPx(), cy + 6.dp.toPx()), Offset(cx - 18.dp.toPx(), cy - 12.dp.toPx()), 3.dp.toPx())
            drawLine(BorderSteel, Offset(cx + 18.dp.toPx(), cy + 6.dp.toPx()), Offset(cx + 18.dp.toPx(), cy - 12.dp.toPx()), 3.dp.toPx())

            rotate(degrees = implements.plowAngleDeg.toFloat(), pivot = Offset(cx, cy - 12.dp.toPx())) {
                val halfW = 54.dp.toPx()
                val bladeY = cy - 14.dp.toPx()
                val path = Path().apply {
                    when (bladePreset) {
                        BladePreset.V_PLOW -> {
                            moveTo(cx - halfW, bladeY + 6.dp.toPx())
                            lineTo(cx, bladeY - 12.dp.toPx())
                            lineTo(cx + halfW, bladeY + 6.dp.toPx())
                        }
                        BladePreset.U_PLOW -> {
                            moveTo(cx - halfW, bladeY - 10.dp.toPx())
                            lineTo(cx - halfW * 0.65f, bladeY)
                            lineTo(cx + halfW * 0.65f, bladeY)
                            lineTo(cx + halfW, bladeY - 10.dp.toPx())
                        }
                        else -> {
                            moveTo(cx - halfW, bladeY)
                            lineTo(cx + halfW, bladeY)
                        }
                    }
                }
                drawPath(path, color = accent, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
            }
        }

        // Blade shape preset chips
        Text(u.plowShapeLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BladePreset.entries.forEach { preset ->
                FilterChip(
                    selected = bladePreset == preset,
                    onClick = { onSetBladePreset(preset) },
                    label = { Text(preset.id, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberBright,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("plow_preset_${preset.id}"),
                )
            }
        }

        // Height Slider
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.plowHeightLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = if (implements.plowFloat) "FLOAT" else "${implements.plowHeightPct}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = if (implements.plowFloat) TelemetryCyan else AmberBright,
            )
        }
        Slider(
            value = implements.plowHeightPct.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(plowMounted = true, plowFloat = false, plowHeightPct = v.roundToInt()) } },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = AmberBright, activeTrackColor = AmberPrimary, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("plow_height_slider"),
        )

        // Angle Slider
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.plowAngleLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "${if (implements.plowAngleDeg > 0) "+" else ""}${implements.plowAngleDeg}°",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = TelemetryCyan,
            )
        }
        Slider(
            value = implements.plowAngleDeg.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(plowMounted = true, plowAngleDeg = v.roundToInt()) } },
            valueRange = -30f..30f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("plow_angle_slider"),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onUpdateImplements { it.copy(plowAngleDeg = 0) } },
                border = BorderStroke(1.dp, BorderSteel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("plow_center_btn"),
            ) {
                Text(u.plowCenterBtn, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
            }
            Button(
                onClick = {
                    onUpdateImplements {
                        val nextFloat = !it.plowFloat
                        it.copy(plowMounted = true, plowFloat = nextFloat, plowHeightPct = if (nextFloat) 0 else 40)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (implements.plowFloat) TelemetryCyan else SurfaceElevated,
                    contentColor = if (implements.plowFloat) VoidCharcoal else TextPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("plow_float_btn"),
            ) {
                Text(u.plowFloatBtn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SpreaderControlCard(
    implements: UnimogImplementState,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
) {
    val u = LocalAppStrings.current.uniImp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VoidCharcoal)
            .border(1.dp, if (implements.spreaderActive) TelemetryCyan.copy(alpha = 0.7f) else BorderSteel, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(u.spreaderTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
            ImplementToggleButton(
                active = implements.spreaderActive,
                activeLabel = u.mountedLabel,
                inactiveLabel = u.stowedLabel,
                accent = TelemetryCyan,
                testTag = "spreader_active_toggle",
                onClick = { onUpdateImplements { it.copy(spreaderActive = !it.spreaderActive) } },
            )
        }

        // Live spray fan visualization behind Unimog tailgate
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceArmored),
        ) {
            val cx = size.width / 2f
            val spinnerY = 18.dp.toPx()
            drawRoundRect(SurfaceElevated, Offset(cx - 26.dp.toPx(), 4.dp.toPx()), Size(52.dp.toPx(), 16.dp.toPx()), CornerRadius(4.dp.toPx()))
            if (implements.spreaderActive) {
                val halfSpan = (size.width * 0.16f) + (size.width * 0.30f) * (implements.spreaderWidthPct / 100f)
                val fanColor = if (implements.brineSpray) TelemetryCyan else AmberBright
                val alpha = 0.12f + 0.32f * (implements.spreaderRatePct / 100f)
                val fan = Path().apply {
                    moveTo(cx, spinnerY)
                    lineTo(cx - halfSpan, size.height - 6.dp.toPx())
                    lineTo(cx + halfSpan, size.height - 6.dp.toPx())
                    close()
                }
                drawPath(fan, color = fanColor.copy(alpha = alpha))
                drawPath(fan, color = fanColor.copy(alpha = 0.7f), style = Stroke(width = 1.5.dp.toPx()))
            }
            drawCircle(if (implements.spreaderActive) AmberBright else TextMuted, 5.dp.toPx(), Offset(cx, spinnerY))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.spreaderRateLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${implements.spreaderRatePct}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = AmberBright)
        }
        Slider(
            value = implements.spreaderRatePct.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(spreaderRatePct = v.roundToInt()) } },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = AmberBright, activeTrackColor = AmberPrimary, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("spreader_rate_slider"),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.spreaderWidthLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${implements.spreaderWidthPct}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = TelemetryCyan)
        }
        Slider(
            value = implements.spreaderWidthPct.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(spreaderWidthPct = v.roundToInt()) } },
            valueRange = 20f..100f,
            colors = SliderDefaults.colors(thumbColor = TelemetryCyan, activeTrackColor = TelemetryCyan, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("spreader_width_slider"),
        )

        Button(
            onClick = { onUpdateImplements { it.copy(brineSpray = !it.brineSpray) } },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (implements.brineSpray) TelemetryCyan else SurfaceElevated,
                contentColor = if (implements.brineSpray) VoidCharcoal else TextPrimary,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("spreader_brine_btn"),
        ) {
            Text(u.spreaderBrineBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SweeperControlCard(
    aux: AuxState,
    implements: UnimogImplementState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
) {
    val u = LocalAppStrings.current.uniImp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VoidCharcoal)
            .border(1.dp, if (implements.sweeperActive) LinkHealthy.copy(alpha = 0.7f) else BorderSteel, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(u.sweeperTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            ImplementToggleButton(
                active = implements.sweeperActive,
                activeLabel = u.mountedLabel,
                inactiveLabel = u.stowedLabel,
                accent = LinkHealthy,
                testTag = "sweeper_active_toggle",
                onClick = {
                    val nextOn = !implements.sweeperActive
                    onUpdateImplements { it.copy(sweeperActive = nextOn) }
                    if (nextOn && !aux.ptoActive) onUpdateAux { it.copy(ptoActive = true) }
                },
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.sweeperSpeedLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${implements.sweeperSpeedPct}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = LinkHealthy)
        }
        Slider(
            value = implements.sweeperSpeedPct.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(sweeperSpeedPct = v.roundToInt()) } },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = LinkHealthy, activeTrackColor = LinkHealthy, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("sweeper_speed_slider"),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdateImplements { it.copy(sweeperLowered = true) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (implements.sweeperLowered) AmberPrimary else SurfaceElevated,
                    contentColor = if (implements.sweeperLowered) VoidCharcoal else TextPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sweeper_lower_btn"),
            ) {
                Text(u.sweeperLowerBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onUpdateImplements { it.copy(sweeperLowered = false) } },
                border = BorderStroke(1.dp, if (!implements.sweeperLowered) TelemetryCyan else BorderSteel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sweeper_raise_btn"),
            ) {
                Text(u.sweeperRaiseBtn, style = MaterialTheme.typography.labelMedium, color = if (!implements.sweeperLowered) TelemetryCyan else TextSecondary)
            }
        }
    }
}

@Composable
private fun CraneAndTipperCard(
    aux: AuxState,
    implements: UnimogImplementState,
    onUpdateAux: ((AuxState) -> AuxState) -> Unit,
    onUpdateImplements: ((UnimogImplementState) -> UnimogImplementState) -> Unit,
) {
    val strings = LocalAppStrings.current
    val u = strings.uniImp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(VoidCharcoal)
            .border(1.dp, if (implements.craneActive || aux.bedUp || aux.bedDown) CautionOrange.copy(alpha = 0.7f) else BorderSteel, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(u.craneTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            ImplementToggleButton(
                active = implements.craneActive,
                activeLabel = u.mountedLabel,
                inactiveLabel = u.stowedLabel,
                accent = CautionOrange,
                testTag = "crane_active_toggle",
                onClick = { onUpdateImplements { it.copy(craneActive = !it.craneActive) } },
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onUpdateAux { it.copy(bedUp = !it.bedUp, bedDown = false) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (aux.bedUp) AmberPrimary else SurfaceElevated,
                    contentColor = if (aux.bedUp) VoidCharcoal else TextPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("unimog_bed_up_btn"),
            ) {
                Text(strings.smartPad.bedUp, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { onUpdateAux { it.copy(bedDown = !it.bedDown, bedUp = false) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (aux.bedDown) TelemetryCyan else SurfaceElevated,
                    contentColor = if (aux.bedDown) VoidCharcoal else TextPrimary,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("unimog_bed_down_btn"),
            ) {
                Text(strings.smartPad.bedDown, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(u.craneBoomLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${implements.craneBoomPct}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = CautionOrange)
        }
        Slider(
            value = implements.craneBoomPct.toFloat(),
            onValueChange = { v -> onUpdateImplements { it.copy(craneActive = true, craneBoomPct = v.roundToInt()) } },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = CautionOrange, activeTrackColor = CautionOrange, inactiveTrackColor = SurfaceElevated),
            modifier = Modifier.testTag("crane_boom_slider"),
        )
    }
}

@Composable
private fun ImplementToggleButton(
    active: Boolean,
    activeLabel: String,
    inactiveLabel: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = if (active) accent.copy(alpha = 0.22f) else SurfaceArmored,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) accent else BorderSteel),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = if (active) activeLabel else inactiveLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (active) accent else TextSecondary,
            )
        }
    }
}
