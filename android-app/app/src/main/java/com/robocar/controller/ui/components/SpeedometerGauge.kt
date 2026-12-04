package com.robocar.controller.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.battery.TwoCellLiIonChargeEstimator
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private const val GAUGE_START_DEG = 150f
private const val GAUGE_SWEEP_DEG = 240f

private fun resolveSpeedColor(livePercent: Float, stopped: Boolean): Color = when {
    stopped -> SafetyCrimson
    livePercent >= 80f -> StatusAmber
    livePercent > 0.5f -> AccentCyan
    else -> Color(0xFF38BDF8)
}

@Composable
fun SpeedometerGauge(
    command: DifferentialCommand,
    targetLimitPercent: Int,
    activeGear: Int,
    isEmergencyStopped: Boolean,
    isVi: Boolean,
    isMockMode: Boolean,
    batteryVoltageMv: Int? = null,
    batterySocVoltageMv: Int? = null,
    isBatteryVoltageSupported: Boolean = false,
    obstacleDistanceCm: Int? = null,
    isDistanceSensorSupported: Boolean = false,
    isObstacleDetected: Boolean = false,
    obstacleSafetyEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val displayLimitPercent = targetLimitPercent.coerceIn(0, 100).toFloat()
    val rawLivePercent = if (isEmergencyStopped) {
        0f
    } else {
        ((max(abs(command.left), abs(command.right)) / 255f) * 100f).coerceIn(0f, 100f)
    }

    val animatedLive by animateFloatAsState(
        targetValue = rawLivePercent,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
        label = "speedLive"
    )
    val animatedLimit by animateFloatAsState(
        targetValue = displayLimitPercent,
        animationSpec = spring(dampingRatio = 0.94f, stiffness = 360f),
        label = "speedLimit"
    )

    val shownPercent = animatedLive.roundToInt().coerceIn(0, 100)
    val liveColor = resolveSpeedColor(animatedLive, isEmergencyStopped)
    val batteryLive = !isMockMode && isBatteryVoltageSupported && batteryVoltageMv != null
    val estimatedBatteryPercent = if (batteryLive) {
        (batterySocVoltageMv ?: batteryVoltageMv)?.let(TwoCellLiIonChargeEstimator::estimatePercent)
    } else {
        null
    }
    val batteryVoltageLabel = when {
        isMockMode -> if (isVi) "DEMO" else "DEMO"
        !isBatteryVoltageSupported -> if (isVi) "CHỜ BT" else "WAIT BT"
        batteryVoltageMv == null -> if (isVi) "CHỜ" else "WAIT"
        else -> {
            val centivolts = (batteryVoltageMv + 5) / 10
            (centivolts / 100).toString() + "." +
                (centivolts % 100).toString().padStart(2, '0') + "V"
        }
    }
    val distanceAccent = when {
        isMockMode || !isDistanceSensorSupported || obstacleDistanceCm == null -> StatusAmber
        obstacleSafetyEnabled && isObstacleDetected -> SafetyCrimson
        obstacleDistanceCm <= 60 -> StatusAmber
        else -> Color(0xFF4ADE80)
    }
    val distanceValueLabel = when {
        isMockMode -> "--"
        !isDistanceSensorSupported || obstacleDistanceCm == null -> "--"
        else -> "$obstacleDistanceCm cm"
    }
    val distanceStatusLabel = when {
        isMockMode -> if (isVi) "MÔ PHỎNG" else "DEMO"
        !isDistanceSensorSupported -> if (isVi) "CHỜ BT" else "WAIT BT"
        obstacleSafetyEnabled && isObstacleDetected -> if (isVi) "KHÓA TIẾN" else "LOCKED"
        obstacleDistanceCm == null -> if (isVi) "ĐANG ĐO" else "MEASURING"
        !obstacleSafetyEnabled -> if (isVi) "CHỈ ĐO" else "MONITOR"
        obstacleDistanceCm <= 60 -> if (isVi) "CẢNH BÁO" else "CAUTION"
        else -> if (isVi) "AN TOÀN" else "CLEAR"
    }
    val textMeasurer = rememberTextMeasurer()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(
            1.dp,
            if (isEmergencyStopped) SafetyCrimson.copy(alpha = 0.65f) else AccentCyan.copy(alpha = 0.22f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header: Title (Simulated) + Limit % + Active Gear Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isMockMode) {
                        if (isVi) "Đồng hồ tốc độ" else "Speedometer"
                    } else {
                        if (isVi) "Mức lệnh điều khiển" else "Drive Command Level"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2E8F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (isVi) "Giới hạn: $targetLimitPercent%" else "Limit: $targetLimitPercent%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan.copy(alpha = 0.9f)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = AccentCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$activeGear",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AccentCyan
                            )
                        }
                    }
                }
            }

            // Dial + Right-Side Digital Telemetry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Calibrated Analog Arc Dial (0..100%, 21 ticks every 5%, labels every 10%, 80-100 amber)
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // Shift the dial left and reserve a wider, dedicated lane for telemetry.
                        .graphicsLayer { translationX = -12.dp.toPx() }
                ) {
                    val radius = minOf(size.width * 0.37f, size.height * 0.49f).coerceAtLeast(22f * density)
                    val scale = radius / 47f
                    val scaleDp = (radius / density) / 47f
                    val arcCenter = Offset(size.width / 2f, size.height * 0.57f)
                    val arcTopLeft = Offset(arcCenter.x - radius, arcCenter.y - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)
                    val trackWidth = (7f * scale).coerceAtLeast(4f * density)

                    // 1. Base Track
                    drawArc(
                        color = Color(0xFF162033),
                        startAngle = GAUGE_START_DEG,
                        sweepAngle = GAUGE_SWEEP_DEG,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = trackWidth, cap = StrokeCap.Butt)
                    )

                    // 2. Selected Gear / Speed Cap Arc
                    if (animatedLimit > 0.5f) {
                        drawArc(
                            color = Color(0xFF38BDF8).copy(alpha = 0.32f),
                            startAngle = GAUGE_START_DEG,
                            sweepAngle = GAUGE_SWEEP_DEG * (animatedLimit / 100f),
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = trackWidth, cap = StrokeCap.Butt)
                        )
                    }

                    // 3. Double-Stroke Live Halo + Live Speed Arc
                    if (animatedLive > 0.5f) {
                        val liveSweep = GAUGE_SWEEP_DEG * (animatedLive / 100f)
                        drawArc(
                            color = liveColor.copy(alpha = 0.24f),
                            startAngle = GAUGE_START_DEG,
                            sweepAngle = liveSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = (11f * scale).coerceAtLeast(6f * density), cap = StrokeCap.Butt)
                        )
                        drawArc(
                            color = liveColor,
                            startAngle = GAUGE_START_DEG,
                            sweepAngle = liveSweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = trackWidth, cap = StrokeCap.Butt)
                        )
                    }

                    // 4. Calibrated 0..100% Scale (21 ticks every 5%, labels every 10%, 80-100 amber zone)
                    for (step in 0..20) {
                        val tickVal = step * 5
                        val isMajor = tickVal % 10 == 0
                        val isQuarter = tickVal % 25 == 0
                        val isRedline = tickVal >= 80
                        val isWithinLimit = tickVal <= displayLimitPercent
                        val angleRad = ((GAUGE_START_DEG + (tickVal / 100f) * GAUGE_SWEEP_DEG) * PI / 180.0).toFloat()

                        val outerR = radius - 5f * scale
                        val innerR = when {
                            isMajor -> radius - 11.5f * scale
                            isQuarter -> radius - 10f * scale
                            else -> radius - 8.2f * scale
                        }

                        val tickColor = when {
                            isRedline -> if (isWithinLimit) Color(0xFFFBBF24) else Color(0xFF78350F)
                            isWithinLimit -> Color(0xFF67F3FF)
                            else -> Color(0xFF334155)
                        }

                        drawLine(
                            color = tickColor,
                            start = Offset(
                                arcCenter.x + outerR * cos(angleRad),
                                arcCenter.y + outerR * sin(angleRad)
                            ),
                            end = Offset(
                                arcCenter.x + innerR * cos(angleRad),
                                arcCenter.y + innerR * sin(angleRad)
                            ),
                            strokeWidth = (if (isMajor) 1.6f else 1.0f) * scale,
                            cap = StrokeCap.Round
                        )

                        if (isMajor && scaleDp >= 0.65f) {
                            val labelR = radius - 18.5f * scale
                            val labelColor = when {
                                isRedline -> Color(0xFFFBBF24)
                                isWithinLimit -> Color(0xFF94A3B8)
                                else -> Color(0xFF475569)
                            }
                            val labelStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = (6.2f * scaleDp).coerceIn(5.5f, 9f).sp,
                                fontWeight = if (tickVal == 0 || tickVal == 50 || tickVal == 100) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.SemiBold
                                },
                                color = labelColor
                            )
                            val measured = textMeasurer.measure(tickVal.toString(), style = labelStyle)
                            val lx = arcCenter.x + labelR * cos(angleRad) - measured.size.width / 2f
                            val ly = arcCenter.y + labelR * sin(angleRad) - measured.size.height / 2f
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(lx, ly)
                            )
                        }
                    }

                    // 5. Outer Gear Limit Marker
                    if (animatedLimit > 0.5f) {
                        val limitRad = ((GAUGE_START_DEG + (animatedLimit / 100f) * GAUGE_SWEEP_DEG) * PI / 180.0).toFloat()
                        drawLine(
                            color = Color(0xFF67F3FF),
                            start = Offset(
                                arcCenter.x + (radius - 4.5f * scale) * cos(limitRad),
                                arcCenter.y + (radius - 4.5f * scale) * sin(limitRad)
                            ),
                            end = Offset(
                                arcCenter.x + (radius + 4.5f * scale) * cos(limitRad),
                                arcCenter.y + (radius + 4.5f * scale) * sin(limitRad)
                            ),
                            strokeWidth = (1.8f * scale).coerceAtLeast(1.5f * density),
                            cap = StrokeCap.Round
                        )
                    }

                    // 6. Sweeping Analog Needle + Center Pivot
                    val needleRad = ((GAUGE_START_DEG + (animatedLive / 100f) * GAUGE_SWEEP_DEG) * PI / 180.0).toFloat()
                    val tailLen = 7f * scale
                    val tipLen = radius - 5.5f * scale
                    drawLine(
                        color = if (isEmergencyStopped) SafetyCrimson else Color(0xFFF8FAFC),
                        start = Offset(
                            arcCenter.x - tailLen * cos(needleRad),
                            arcCenter.y - tailLen * sin(needleRad)
                        ),
                        end = Offset(
                            arcCenter.x + tipLen * cos(needleRad),
                            arcCenter.y + tipLen * sin(needleRad)
                        ),
                        strokeWidth = (2.3f * scale).coerceAtLeast(2f * density),
                        cap = StrokeCap.Round
                    )

                    val pivotRadius = (4.5f * scale).coerceAtLeast(3.5f * density)
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = pivotRadius,
                        center = arcCenter
                    )
                    drawCircle(
                        color = liveColor,
                        radius = pivotRadius,
                        center = arcCenter,
                        style = Stroke(width = (2f * scale).coerceAtLeast(1.5f * density))
                    )

                }

                // Compact telemetry rail: all three readouts fit without vertical clipping.
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(150.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(BorderSlate)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .padding(start = 7.dp, end = 1.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {

                        // Output percentage.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isVi) "ĐẦU RA" else "OUTPUT",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$shownPercent",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isEmergencyStopped) SafetyCrimson else Color(0xFFF8FAFC),
                                    lineHeight = 17.sp
                                )
                                Text(
                                    text = "%",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEmergencyStopped) SafetyCrimson else AccentCyan,
                                    modifier = Modifier.padding(start = 1.dp, bottom = 1.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(BorderSlate)
                        )

                        // Distance and battery are side-by-side in one fixed-height row.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isVi) "KHOẢNG CÁCH" else "DISTANCE",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (distanceValueLabel == "--") "-- cm" else distanceValueLabel,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = distanceAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = distanceStatusLabel,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = distanceAccent.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(42.dp)
                                    .background(BorderSlate)
                            )

                            Column(
                                modifier = Modifier.width(68.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val batteryAccent = when {
                                    !batteryLive -> StatusAmber
                                    estimatedBatteryPercent != null && estimatedBatteryPercent <= 15 -> SafetyCrimson
                                    estimatedBatteryPercent != null && estimatedBatteryPercent <= 35 -> StatusAmber
                                    else -> Color(0xFF34D399)
                                }
                                val batteryPercentLabel = estimatedBatteryPercent?.let { it.toString() + "%" } ?: "--%"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    AnimatedBatteryGlyph(
                                        percent = estimatedBatteryPercent,
                                        tint = batteryAccent,
                                        modifier = Modifier.size(width = 25.dp, height = 17.dp)
                                    )
                                    Text(
                                        text = batteryPercentLabel,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (batteryLive) Color(0xFFE6FCFF) else StatusAmber,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = if (isVi) "PIN" else "BAT",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1
                                )
                                // Always reserve a readable, explicitly labelled real-voltage line.
                                // The number is the measured pack voltage; SOC uses its filtered partner.
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (isVi) "VOLT " else "VOLT ",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = batteryVoltageLabel,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (batteryLive) AccentCyan else StatusAmber,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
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
private fun AnimatedBatteryGlyph(
    percent: Int?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val fillTarget = (percent ?: 0).coerceIn(0, 100) / 100f
    val animatedFill by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "speedPanelBatteryFill"
    )

    Canvas(modifier = modifier) {
        val stroke = 1.5.dp.toPx()
        val shellLeft = stroke
        val shellTop = stroke
        val shellWidth = size.width * 0.78f
        val shellHeight = size.height - stroke * 2f
        val innerInset = stroke * 2f
        val innerWidth = shellWidth - innerInset * 2f
        val innerHeight = shellHeight - innerInset * 2f
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        drawRoundRect(
            color = tint.copy(alpha = if (percent == null) 0.08f else 0.14f),
            topLeft = Offset(shellLeft, shellTop),
            size = Size(shellWidth, shellHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.95f),
            topLeft = Offset(shellLeft, shellTop),
            size = Size(shellWidth, shellHeight),
            cornerRadius = radius,
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.9f),
            topLeft = Offset(shellLeft + shellWidth, shellTop + shellHeight * 0.30f),
            size = Size(size.width * 0.13f, shellHeight * 0.40f),
            cornerRadius = CornerRadius(stroke, stroke)
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.16f),
            topLeft = Offset(shellLeft + innerInset, shellTop + innerInset),
            size = Size(innerWidth, innerHeight),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
        if (animatedFill > 0.001f) {
            drawRoundRect(
                color = tint.copy(alpha = 0.9f),
                topLeft = Offset(shellLeft + innerInset, shellTop + innerInset),
                size = Size(innerWidth * animatedFill, innerHeight),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}
