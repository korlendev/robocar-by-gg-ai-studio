package com.robocar.controller.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private const val LEGACY_PWM_PERCENT = 150f / 255f * 100f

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
    isLegacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val displayLimitPercent = if (!isLegacyMode) {
        targetLimitPercent.coerceIn(0, 100).toFloat()
    } else {
        LEGACY_PWM_PERCENT
    }
    val rawLivePercent = when {
        isEmergencyStopped -> 0f
        isLegacyMode && (command.left != 0 || command.right != 0) -> LEGACY_PWM_PERCENT
        else -> ((max(abs(command.left), abs(command.right)) / 255f) * 100f).coerceIn(0f, 100f)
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
                    text = when {
                        isMockMode -> if (isVi) "Đồng hồ tốc độ" else "Speedometer"
                        isLegacyMode -> if (isVi) "PWM lệnh" else "PWM Command"
                        else -> if (isVi) "Mức lệnh điều khiển" else "Drive Command Level"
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
                    if (!isLegacyMode) {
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
                    } else {
                        Text(
                            text = if (isVi) "PWM CỐ ĐỊNH: 150" else "FIXED PWM: 150",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber
                        )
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

                // Vertical Divider + Compact Right-Side Telemetry
                Row(
                    modifier = Modifier
                        .height(IntrinsicSize.Min)
                        .widthIn(min = 96.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(BorderSlate)
                    )
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (!isLegacyMode) {
                                if (isVi) "ĐẦU RA" else "OUTPUT"
                            } else {
                                if (isVi) "PWM LỆNH" else "PWM CMD"
                            },
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                            maxLines = 1
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$shownPercent",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isEmergencyStopped) SafetyCrimson else Color(0xFFF8FAFC),
                                lineHeight = 18.sp
                            )
                            Text(
                                text = "%",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isEmergencyStopped) SafetyCrimson else AccentCyan,
                                modifier = Modifier.padding(start = 1.dp, bottom = 1.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(
                                text = if (isVi) "ĐIỆN ÁP" else "VOLTAGE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                            Text(
                                text = "--.- V",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E8F0),
                                maxLines = 1
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(
                                text = if (isVi) "DÒNG ĐIỆN" else "CURRENT",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                            Text(
                                text = "--.-- A",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E8F0),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (isMockMode) {
                                if (isVi) "CHỈ MÔ PHỎNG" else "SIM · NO SENSOR"
                            } else {
                                if (isVi) "CHƯA CÓ TELEMETRY" else "NO TELEMETRY"
                            },
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
