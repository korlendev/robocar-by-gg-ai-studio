package com.robocar.controller.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import kotlin.math.abs
import kotlin.math.roundToInt

private fun wheelTone(value: Int, stopped: Boolean): Color = when {
    stopped -> SafetyCrimson
    value > 0 -> AccentCyan
    value < 0 -> StatusAmber
    else -> Color(0xFF334155)
}

@Composable
fun RoadSimulationCard(
    command: DifferentialCommand,
    limitPercent: Int,
    isEmergencyStopped: Boolean,
    isVi: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveCeiling = ((limitPercent / 100f) * 255f).roundToInt()
    val avgDrive = (command.left + command.right) / 2f
    val diffSteer = (command.left - command.right).toFloat()

    val isForward = avgDrive > 8f
    val isReverse = avgDrive < -8f
    val isTurningLeft = diffSteer < -15f
    val isTurningRight = diffSteer > 15f

    val motionLabel: String
    val motionColor: Color
    when {
        isEmergencyStopped -> {
            motionLabel = if (isVi) "ĐÃ KHÓA STOP" else "STOP LATCHED"
            motionColor = SafetyCrimson
        }
        isForward && isTurningLeft -> {
            motionLabel = if (isVi) "ĐANG TIẾN · RẼ TRÁI" else "FORWARD · LEFT"
            motionColor = AccentCyan
        }
        isForward && isTurningRight -> {
            motionLabel = if (isVi) "ĐANG TIẾN · RẼ PHẢI" else "FORWARD · RIGHT"
            motionColor = AccentCyan
        }
        isForward -> {
            motionLabel = if (isVi) "ĐANG TIẾN" else "DRIVING FORWARD"
            motionColor = AccentCyan
        }
        isReverse -> {
            motionLabel = if (isVi) "ĐANG LÙI" else "REVERSING"
            motionColor = StatusAmber
        }
        isTurningLeft -> {
            motionLabel = if (isVi) "RẼ TRÁI" else "TURNING LEFT"
            motionColor = AccentIndigo
        }
        isTurningRight -> {
            motionLabel = if (isVi) "RẼ PHẢI" else "TURNING RIGHT"
            motionColor = AccentIndigo
        }
        else -> {
            motionLabel = if (isVi) "ĐANG ĐỨNG YÊN" else "STANDBY"
            motionColor = Color(0xFF94A3B8)
        }
    }

    val maxDriveMagnitude = maxOf(abs(command.left), abs(command.right)).toFloat()
    val roadDurationMillis = if (maxDriveMagnitude > 0f) {
        (((1f - (maxDriveMagnitude / 255f) * 0.72f).coerceAtLeast(0.22f)) * 1000f).roundToInt()
    } else {
        650
    }

    val infiniteTransition = rememberInfiniteTransition(label = "roadScroll")
    val scrollPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = roadDurationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laneDashPhase"
    )

    val tiltDeg by animateFloatAsState(
        targetValue = if (isTurningLeft) -11f else if (isTurningRight) 11f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "carTilt"
    )
    val shiftX by animateFloatAsState(
        targetValue = if (isTurningLeft) -10f else if (isTurningRight) 10f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "carShiftX"
    )
    val shiftY by animateFloatAsState(
        targetValue = if (isForward) -4f else if (isReverse) 4f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "carShiftY"
    )
    val headlightAlpha by animateFloatAsState(
        targetValue = if (isForward && !isEmergencyStopped) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "headlightBeam"
    )

    val leftWheelTarget = wheelTone(command.left, isEmergencyStopped)
    val rightWheelTarget = wheelTone(command.right, isEmergencyStopped)
    val leftWheel by animateColorAsState(
        targetValue = leftWheelTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "leftWheelColor"
    )
    val rightWheel by animateColorAsState(
        targetValue = rightWheelTarget,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "rightWheelColor"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(
            1.dp,
            if (isEmergencyStopped) SafetyCrimson.copy(alpha = 0.65f) else BorderSlate
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "Mô phỏng đường & Lực kéo" else "Road Sim & Drive Channels",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )
                Text(
                    text = "Max ±$effectiveCeiling",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = AccentCyan
                )
            }

            // Road Canvas + Motion Footer Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF05070C))
                    .border(
                        1.dp,
                        if (isEmergencyStopped) SafetyCrimson.copy(alpha = 0.45f) else AccentCyan.copy(alpha = 0.2f),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val roadW = minOf(size.width * 0.66f, 220.dp.toPx())
                    val roadLeft = (size.width - roadW) / 2f

                    // Asphalt road bed
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF090E18), Color(0xFF0B1220), Color(0xFF080D16))
                        ),
                        topLeft = Offset(roadLeft, 0f),
                        size = Size(roadW, size.height)
                    )

                    // Outer & inner road edge lines
                    drawLine(
                        color = AccentCyan.copy(alpha = 0.35f),
                        start = Offset(roadLeft, 0f),
                        end = Offset(roadLeft, size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = AccentCyan.copy(alpha = 0.35f),
                        start = Offset(roadLeft + roadW, 0f),
                        end = Offset(roadLeft + roadW, size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = AccentCyan.copy(alpha = 0.22f),
                        start = Offset(roadLeft + 8.dp.toPx(), 0f),
                        end = Offset(roadLeft + 8.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = AccentCyan.copy(alpha = 0.22f),
                        start = Offset(roadLeft + roadW - 8.dp.toPx(), 0f),
                        end = Offset(roadLeft + roadW - 8.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Scrolling center lane dashes
                    val dashPeriod = 26.dp.toPx()
                    val dashW = 4.dp.toPx()
                    val dashH = 12.dp.toPx()
                    val phasePx = when {
                        isForward && !isEmergencyStopped -> scrollPhase * dashPeriod
                        isReverse && !isEmergencyStopped -> -scrollPhase * dashPeriod
                        else -> 0f
                    }
                    var dashY = -dashPeriod + phasePx
                    while (dashY < size.height + dashPeriod) {
                        drawRect(
                            color = AccentCyan.copy(alpha = 0.7f),
                            topLeft = Offset(size.width / 2f - dashW / 2f, dashY),
                            size = Size(dashW, dashH)
                        )
                        dashY += dashPeriod
                    }

                    // Detailed top-down robot car vector scaled to viewport height (density-independent)
                    val heightDp = size.height / density
                    // Scale the vehicle to occupy most of the available road viewport.
                    // The previous 118.dp reference kept the chassis too small on landscape phones.
                    val unit = ((heightDp / 88f).coerceIn(0.65f, 1.65f)) * density
                    val densityScale = density
                    withTransform({
                        translate(
                            left = center.x + shiftX * densityScale * 0.7f,
                            top = center.y + shiftY * densityScale * 0.7f
                        )
                        rotate(degrees = tiltDeg, pivot = Offset.Zero)
                    }) {
                        // Headlight beams when moving forward
                        if (headlightAlpha > 0.01f) {
                            val leftBeam = Path().apply {
                                moveTo(-18f * unit, -26f * unit)
                                lineTo(-28f * unit, -54f * unit)
                                lineTo(-6f * unit, -54f * unit)
                                lineTo(-9f * unit, -26f * unit)
                                close()
                            }
                            val rightBeam = Path().apply {
                                moveTo(9f * unit, -26f * unit)
                                lineTo(6f * unit, -54f * unit)
                                lineTo(28f * unit, -54f * unit)
                                lineTo(18f * unit, -26f * unit)
                                close()
                            }
                            val beamBrush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, AccentCyan.copy(alpha = 0.42f * headlightAlpha)),
                                startY = -54f * unit,
                                endY = -26f * unit
                            )
                            drawPath(leftBeam, brush = beamBrush)
                            drawPath(rightBeam, brush = beamBrush)
                        }

                        // 4 Independent Color-Coded Wheels (Left group + Right group)
                        val wheelW = 10.5f * unit
                        val wheelH = 19f * unit
                        val wheelOffsets = listOf(
                            Offset(-31f * unit, -24f * unit) to leftWheel,
                            Offset(-31f * unit, 6f * unit) to leftWheel,
                            Offset(20.5f * unit, -24f * unit) to rightWheel,
                            Offset(20.5f * unit, 6f * unit) to rightWheel
                        )
                        wheelOffsets.forEach { (pos, wColor) ->
                            drawRoundRect(
                                color = Color(0xFF070B12),
                                topLeft = pos,
                                size = Size(wheelW, wheelH),
                                cornerRadius = CornerRadius(3.5f * unit, 3.5f * unit)
                            )
                            drawRoundRect(
                                color = wColor,
                                topLeft = pos,
                                size = Size(wheelW, wheelH),
                                cornerRadius = CornerRadius(3.5f * unit, 3.5f * unit),
                                style = Stroke(width = 2.2f * unit)
                            )
                        }

                        // Chassis body
                        val bodyW = 46f * unit
                        val bodyH = 62f * unit
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF162236), Color(0xFF0A101B)),
                                startY = -bodyH / 2f,
                                endY = bodyH / 2f
                            ),
                            topLeft = Offset(-bodyW / 2f, -bodyH / 2f),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(11f * unit, 11f * unit)
                        )
                        drawRoundRect(
                            color = if (isEmergencyStopped) SafetyCrimson else Color(0xFF38BDF8),
                            topLeft = Offset(-bodyW / 2f, -bodyH / 2f),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(11f * unit, 11f * unit),
                            style = Stroke(width = 1.8f * unit)
                        )

                        // Windshield visor
                        val visor = Path().apply {
                            moveTo(-17f * unit, -18f * unit)
                            cubicTo(-12f * unit, -24f * unit, 12f * unit, -24f * unit, 17f * unit, -18f * unit)
                            lineTo(14f * unit, -7f * unit)
                            lineTo(-14f * unit, -7f * unit)
                            close()
                        }
                        drawPath(visor, color = Color(0xFF0B1322))
                        drawPath(visor, color = AccentCyan.copy(alpha = 0.45f), style = Stroke(width = 1f * unit))

                        // Front LED headlights
                        val hlColor = if (isForward) Color(0xFF67F3FF) else Color(0xFF1E293B)
                        drawRoundRect(
                            color = hlColor,
                            topLeft = Offset(-18f * unit, -bodyH / 2f),
                            size = Size(9.5f * unit, 3.2f * unit),
                            cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit)
                        )
                        drawRoundRect(
                            color = hlColor,
                            topLeft = Offset(8.5f * unit, -bodyH / 2f),
                            size = Size(9.5f * unit, 3.2f * unit),
                            cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit)
                        )

                        // Electronics deck + direction chevron
                        drawRoundRect(
                            color = Color(0xFF070B13),
                            topLeft = Offset(-13.5f * unit, -2f * unit),
                            size = Size(27f * unit, 20f * unit),
                            cornerRadius = CornerRadius(4.5f * unit, 4.5f * unit)
                        )
                        drawRoundRect(
                            color = Color(0xFF1E293B),
                            topLeft = Offset(-13.5f * unit, -2f * unit),
                            size = Size(27f * unit, 20f * unit),
                            cornerRadius = CornerRadius(4.5f * unit, 4.5f * unit),
                            style = Stroke(width = 1f * unit)
                        )
                        val chevron = Path().apply {
                            moveTo(-5f * unit, 11f * unit)
                            lineTo(0f, 4f * unit)
                            lineTo(5f * unit, 11f * unit)
                        }
                        drawPath(
                            path = chevron,
                            color = when {
                                isEmergencyStopped -> SafetyCrimson
                                isReverse -> StatusAmber
                                else -> AccentCyan
                            },
                            style = Stroke(width = 2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Rear brake / reverse lamps
                        val tailColor = when {
                            isEmergencyStopped -> SafetyCrimson
                            isReverse -> StatusAmber
                            else -> Color(0xFF7F1D1D)
                        }
                        drawRoundRect(
                            color = tailColor,
                            topLeft = Offset(-18f * unit, bodyH / 2f - 3.5f * unit),
                            size = Size(11f * unit, 3.2f * unit),
                            cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit)
                        )
                        drawRoundRect(
                            color = tailColor,
                            topLeft = Offset(7f * unit, bodyH / 2f - 3.5f * unit),
                            size = Size(11f * unit, 3.2f * unit),
                            cornerRadius = CornerRadius(1.5f * unit, 1.5f * unit)
                        )
                    }
                }

                // Motion State Readout Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF080C14))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = motionLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = motionColor,
                        maxLines = 1
                    )
                    Text(
                        text = "L:${command.left} · R:${command.right}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}
