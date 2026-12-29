package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.IgnitionState
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderHighlight
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.CautionOrange
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.LinkHealthy
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal
import kotlin.math.cos
import kotlin.math.sin

/**
 * Compact rugged heavy-equipment rotary ignition key switch (`stacyjka`)
 * with animated starter cranking, RPM status, and one-tap Start/Stop actions.
 */
@Composable
fun IgnitionSwitchCard(
    state: IgnitionState,
    progress: Float,
    rpm: Int,
    onCycleKey: () -> Unit,
    onStartEngine: () -> Unit,
    onStopEngine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current.ignition
    val accent = when (state) {
        IgnitionState.OFF -> TextMuted
        IgnitionState.ACC -> TelemetryCyan
        IgnitionState.CRANKING -> AmberBright
        IgnitionState.RUNNING -> LinkHealthy
        IgnitionState.STOPPING -> CautionOrange
    }
    val stateLabel = when (state) {
        IgnitionState.OFF -> strings.stateOff
        IgnitionState.ACC -> strings.stateAcc
        IgnitionState.CRANKING -> strings.stateCranking
        IgnitionState.RUNNING -> strings.stateRunning
        IgnitionState.STOPPING -> strings.stateStopping
    }
    val subText = when (state) {
        IgnitionState.OFF -> strings.offSub
        IgnitionState.ACC -> strings.accSub
        IgnitionState.CRANKING -> strings.crankingSub
        IgnitionState.RUNNING -> "${strings.runningSub}: $rpm"
        IgnitionState.STOPPING -> strings.stoppingSub
    }

    val targetAngle = when (state) {
        IgnitionState.OFF -> -48f
        IgnitionState.ACC -> -8f
        IgnitionState.RUNNING -> 34f
        IgnitionState.CRANKING -> 76f
        IgnitionState.STOPPING -> -20f
    }
    val keyAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 280),
        label = "ignition_key_angle",
    )

    val infinite = rememberInfiniteTransition(label = "ignition_pulse")
    val crankJitter by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 65, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crank_jitter",
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crank_glow",
    )

    val effectiveAngle = if (state == IgnitionState.CRANKING) keyAngle + crankJitter else keyAngle
    val ringAlpha = if (state == IgnitionState.CRANKING) glowAlpha else 0.9f

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceArmored,
        border = BorderStroke(
            width = if (state == IgnitionState.CRANKING || state == IgnitionState.STOPPING) 1.5.dp else 1.dp,
            color = if (state == IgnitionState.OFF) BorderSteel else accent.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Interactive Rotary Key Cylinder
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(
                            enabled = state != IgnitionState.CRANKING && state != IgnitionState.STOPPING,
                            onClick = onCycleKey,
                        )
                        .semantics { contentDescription = "${strings.title} $stateLabel" }
                        .testTag("ignition_key_cylinder"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(52.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 3.dp.toPx()

                        // Outer metallic bezel
                        drawCircle(color = SurfaceElevated, radius = r, center = c)
                        drawCircle(
                            color = BorderHighlight,
                            radius = r,
                            center = c,
                            style = Stroke(width = 2.dp.toPx()),
                        )

                        // Glowing status halo ring
                        drawCircle(
                            color = accent.copy(alpha = ringAlpha),
                            radius = r - 3.5.dp.toPx(),
                            center = c,
                            style = Stroke(width = 2.5.dp.toPx()),
                        )

                        // Position detents around rim: OFF, ACC, ON, START
                        listOf(-48f, -8f, 34f, 76f).forEachIndexed { idx, deg ->
                            val rad = Math.toRadians((deg - 90f).toDouble())
                            val x1 = c.x + (r - 1.dp.toPx()) * cos(rad).toFloat()
                            val y1 = c.y + (r - 1.dp.toPx()) * sin(rad).toFloat()
                            val x2 = c.x + (r + 2.dp.toPx()) * cos(rad).toFloat()
                            val y2 = c.y + (r + 2.dp.toPx()) * sin(rad).toFloat()
                            val tickColor = when (idx) {
                                0 -> if (state == IgnitionState.OFF) TextPrimary else TextMuted
                                1 -> if (state == IgnitionState.ACC) TelemetryCyan else TextMuted
                                2 -> if (state == IgnitionState.RUNNING) LinkHealthy else TextMuted
                                else -> if (state == IgnitionState.CRANKING) AmberBright else TextMuted
                            }
                            drawLine(tickColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }

                        // Rotating key blade & grip
                        rotate(degrees = effectiveAngle, pivot = c) {
                            drawRoundRect(
                                color = VoidCharcoal,
                                topLeft = Offset(c.x - 4.dp.toPx(), c.y - r * 0.62f),
                                size = Size(8.dp.toPx(), r * 1.24f),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.95f),
                                topLeft = Offset(c.x - 2.2.dp.toPx(), c.y - r * 0.56f),
                                size = Size(4.4.dp.toPx(), r * 1.12f),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            )
                            // Pointer notch on key top (shows current position clearly)
                            drawCircle(
                                color = TextPrimary,
                                radius = 2.dp.toPx(),
                                center = Offset(c.x, c.y - r * 0.42f),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextMuted,
                            fontWeight = FontWeight.Bold,
                        )
                        StatusPill(
                            label = stateLabel,
                            color = accent,
                            pulsing = state == IgnitionState.CRANKING || state == IgnitionState.RUNNING,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontFamily = if (state == IgnitionState.RUNNING) FontFamily.Monospace else FontFamily.Default,
                        ),
                        color = if (state == IgnitionState.CRANKING) AmberBright else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(6.dp))

                // Primary Action Button: ODPAL (Start) / ZGAŚ (Stop)
                val isBusy = state == IgnitionState.CRANKING || state == IgnitionState.STOPPING
                val isRunning = state == IgnitionState.RUNNING
                Button(
                    onClick = { if (isRunning) onStopEngine() else onStartEngine() },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) CriticalCrimson else LinkHealthy,
                        contentColor = if (isRunning) TextPrimary else VoidCharcoal,
                        disabledContainerColor = AmberPrimary.copy(alpha = 0.3f),
                        disabledContentColor = AmberBright,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(if (isRunning) "ignition_stop_btn" else "ignition_start_btn"),
                ) {
                    Icon(
                        imageVector = when {
                            state == IgnitionState.CRANKING -> Icons.Filled.PowerSettingsNew
                            isRunning -> Icons.Filled.Stop
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when (state) {
                            IgnitionState.CRANKING -> strings.stateCranking
                            IgnitionState.STOPPING -> strings.stateStopping
                            IgnitionState.RUNNING -> strings.stopBtn
                            else -> strings.startBtn
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (state == IgnitionState.CRANKING || state == IgnitionState.STOPPING) {
                Spacer(Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = VoidCharcoal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}
