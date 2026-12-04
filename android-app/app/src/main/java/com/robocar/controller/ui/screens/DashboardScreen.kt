package com.robocar.controller.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.battery.TwoCellLiIonChargeEstimator
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.SpeedProfile
import com.robocar.controller.ui.components.GearShifter
import com.robocar.controller.ui.components.RoadSimulationCard
import com.robocar.controller.ui.components.SpeedometerGauge
import com.robocar.controller.ui.components.SteeringDeck
import com.robocar.controller.ui.components.ThrottleDeck
import com.robocar.controller.ui.viewmodel.RobocarUiState

@Composable
fun DashboardScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onThrottleChange: (Float) -> Unit,
    onSteeringChange: (Float) -> Unit,
    onSelectGear: (Int) -> Unit,
    onEmergencyStop: () -> Unit,
    onHorn: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI
    val gearSpeeds = remember(state.settings.profileCaps) {
        mapOf(
            1 to (state.settings.profileCaps[SpeedProfile.PRECISION] ?: 25),
            2 to (state.settings.profileCaps[SpeedProfile.NORMAL] ?: 50),
            3 to 75,
            4 to (state.settings.profileCaps[SpeedProfile.SPORT] ?: 100)
        )
    }

    // Roomy landscape cockpit: telemetry gets a dedicated upper band,
    // while the original four drive controls occupy the larger lower band.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        val useRoomyLayout = maxWidth >= 720.dp && maxWidth >= maxHeight * 1.45f && maxHeight >= 420.dp

        if (useRoomyLayout) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.05f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoadSimulationCard(
                        command = state.command,
                        limitPercent = state.settings.speedPercent,
                        isEmergencyStopped = state.isEmergencyStopped,
                        isVi = isVi,
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeedometerGauge(
                            command = state.command,
                            targetLimitPercent = state.settings.speedPercent,
                            activeGear = state.settings.activeGear,
                            isEmergencyStopped = state.isEmergencyStopped,
                            isVi = isVi,
                            isMockMode = state.isMockMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BatteryVoltageIndicator(
                                isVi = isVi,
                                isMockMode = state.isMockMode,
                                isSupported = state.isBatteryVoltageSupported,
                                millivolts = state.batteryVoltageMv,
                                modifier = Modifier.weight(1f)
                            )
                            DistanceSensorIndicator(
                                isVi = isVi,
                                isMockMode = state.isMockMode,
                                isSupported = state.isDistanceSensorSupported,
                                centimeters = state.obstacleDistanceCm,
                                obstacleDetected = state.isObstacleDetected,
                                obstacleSafetyEnabled = state.settings.obstacleSafetyEnabled,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BeveledHornButton(
                                enabled = state.connectionState == ConnectionState.CONNECTED &&
                                    state.isProtocolReady && state.isBuzzerSupported && !state.isEmergencyStopped,
                                label = if (isVi) "CÒI" else "HORN",
                                onClick = onHorn,
                                modifier = Modifier.weight(0.72f).fillMaxHeight()
                            )
                            BeveledEmergencyStopButton(
                                isEmergencyStopped = state.isEmergencyStopped,
                                label = if (state.isEmergencyStopped) {
                                    if (isVi) "MỞ KHÓA" else "RESET"
                                } else {
                                    if (isVi) "DỪNG KHẨN CẤP" else "EMERGENCY STOP"
                                },
                                onClick = onEmergencyStop,
                                modifier = Modifier.weight(1.28f).fillMaxHeight()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThrottleDeck(
                        throttleY = state.driveVector.y,
                        isVi = isVi,
                        onThrottleChange = onThrottleChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    SteeringDeck(
                        steeringX = state.driveVector.x,
                        isVi = isVi,
                        onSteeringChange = onSteeringChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    GearShifter(
                        activeGear = state.settings.activeGear,
                        gearSpeeds = gearSpeeds,
                        isVi = isVi,
                        onSelectGear = onSelectGear,
                        enabled = state.isMockMode || state.isRobocarV2Mode,
                        modifier = Modifier
                            .width(82.dp)
                            .fillMaxHeight()
                    )
                }
            }
        } else if (maxWidth >= 420.dp && maxWidth >= maxHeight * 1.1f) {
            // Compact landscape cockpit: controls use the full height while telemetry stays in one readable column.
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThrottleDeck(
                    throttleY = state.driveVector.y,
                    isVi = isVi,
                    onThrottleChange = onThrottleChange,
                    modifier = Modifier
                        .weight(2.8f)
                        .fillMaxHeight()
                )

                Column(
                    modifier = Modifier
                        .weight(4.4f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RoadSimulationCard(
                        command = state.command,
                        limitPercent = state.settings.speedPercent,
                        isEmergencyStopped = state.isEmergencyStopped,
                        isVi = isVi,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.12f)
                    )
                    SpeedometerGauge(
                        command = state.command,
                        targetLimitPercent = state.settings.speedPercent,
                        activeGear = state.settings.activeGear,
                        isEmergencyStopped = state.isEmergencyStopped,
                        isVi = isVi,
                        isMockMode = state.isMockMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.08f)
                    )
                    BatteryVoltageIndicator(
                        isVi = isVi,
                        isMockMode = state.isMockMode,
                        isSupported = state.isBatteryVoltageSupported,
                        millivolts = state.batteryVoltageMv,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DistanceSensorIndicator(
                        isVi = isVi,
                        isMockMode = state.isMockMode,
                        isSupported = state.isDistanceSensorSupported,
                        centimeters = state.obstacleDistanceCm,
                        obstacleDetected = state.isObstacleDetected,
                        obstacleSafetyEnabled = state.settings.obstacleSafetyEnabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BeveledHornButton(
                            enabled = state.connectionState == ConnectionState.CONNECTED &&
                                state.isProtocolReady && state.isBuzzerSupported && !state.isEmergencyStopped,
                            label = if (isVi) "CÒI" else "HORN",
                            onClick = onHorn,
                            modifier = Modifier.weight(0.78f).fillMaxHeight()
                        )
                        BeveledEmergencyStopButton(
                            isEmergencyStopped = state.isEmergencyStopped,
                            label = if (state.isEmergencyStopped) {
                                if (isVi) "MỞ KHÓA" else "RESET"
                            } else {
                                if (isVi) "DỪNG KHẨN CẤP" else "EMERGENCY STOP"
                            },
                            onClick = onEmergencyStop,
                            modifier = Modifier.weight(1.42f).fillMaxHeight()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(3.8f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SteeringDeck(
                        steeringX = state.driveVector.x,
                        isVi = isVi,
                        onSteeringChange = onSteeringChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    GearShifter(
                        activeGear = state.settings.activeGear,
                        gearSpeeds = gearSpeeds,
                        isVi = isVi,
                        onSelectGear = onSelectGear,
                        enabled = state.isMockMode || state.isRobocarV2Mode,
                        modifier = Modifier
                            .width(72.dp)
                            .fillMaxHeight()
                    )
                }
            }
        } else {
            // Portrait layout: preserve every control and let the page scroll instead of squeezing text.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoadSimulationCard(
                    command = state.command,
                    limitPercent = state.settings.speedPercent,
                    isEmergencyStopped = state.isEmergencyStopped,
                    isVi = isVi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
                SpeedometerGauge(
                    command = state.command,
                    targetLimitPercent = state.settings.speedPercent,
                    activeGear = state.settings.activeGear,
                    isEmergencyStopped = state.isEmergencyStopped,
                    isVi = isVi,
                    isMockMode = state.isMockMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BatteryVoltageIndicator(
                        isVi = isVi,
                        isMockMode = state.isMockMode,
                        isSupported = state.isBatteryVoltageSupported,
                        millivolts = state.batteryVoltageMv,
                        modifier = Modifier.weight(1f)
                    )
                    DistanceSensorIndicator(
                        isVi = isVi,
                        isMockMode = state.isMockMode,
                        isSupported = state.isDistanceSensorSupported,
                        centimeters = state.obstacleDistanceCm,
                        obstacleDetected = state.isObstacleDetected,
                        obstacleSafetyEnabled = state.settings.obstacleSafetyEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BeveledHornButton(
                        enabled = state.connectionState == ConnectionState.CONNECTED &&
                            state.isProtocolReady && state.isBuzzerSupported && !state.isEmergencyStopped,
                        label = if (isVi) "CÒI" else "HORN",
                        onClick = onHorn,
                        modifier = Modifier.weight(0.72f).fillMaxHeight()
                    )
                    BeveledEmergencyStopButton(
                        isEmergencyStopped = state.isEmergencyStopped,
                        label = if (state.isEmergencyStopped) {
                            if (isVi) "MỞ KHÓA" else "RESET"
                        } else {
                            if (isVi) "DỪNG KHẨN CẤP" else "EMERGENCY STOP"
                        },
                        onClick = onEmergencyStop,
                        modifier = Modifier.weight(1.28f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThrottleDeck(
                        throttleY = state.driveVector.y,
                        isVi = isVi,
                        onThrottleChange = onThrottleChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SteeringDeck(
                        steeringX = state.driveVector.x,
                        isVi = isVi,
                        onSteeringChange = onSteeringChange,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    GearShifter(
                        activeGear = state.settings.activeGear,
                        gearSpeeds = gearSpeeds,
                        isVi = isVi,
                        onSelectGear = onSelectGear,
                        enabled = state.isMockMode || state.isRobocarV2Mode,
                        modifier = Modifier
                            .width(72.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun BeveledHornButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val faceOffsetY by animateDpAsState(
        targetValue = if (pressed) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
        label = "hornPress"
    )
    val top = if (enabled) Color(0xFF0E7490) else Color(0xFF334155)
    val bottom = if (enabled) Color(0xFF164E63) else Color(0xFF1E293B)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .background(bottom, RoundedCornerShape(12.dp))
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (pressed) 1.dp else 3.dp)
                .offset(y = faceOffsetY)
                .background(
                    brush = Brush.verticalGradient(colors = listOf(top, bottom)),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 1.5.dp,
                    color = if (enabled) Color(0xFF67E8F9) else Color(0xFF475569),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFFE0F2FE) else Color(0xFF94A3B8),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = if (enabled) Color.White else Color(0xFF94A3B8)
                )
            }
        }
    }
}

@Composable
private fun BeveledEmergencyStopButton(
    isEmergencyStopped: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val faceOffsetY by animateDpAsState(
        targetValue = if (pressed) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
        label = "emergencyStopPress"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Dark crimson 3D bottom ledge
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .background(Color(0xFF4C0519), RoundedCornerShape(12.dp))
        )
        // Tactile crimson face
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (pressed) 1.dp else 3.dp)
                .offset(y = faceOffsetY)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (isEmergencyStopped) {
                            listOf(Color(0xFFE11D48), Color(0xFF9F1239))
                        } else {
                            listOf(Color(0xFFF43F5E), Color(0xFFBE123C))
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 1.5.dp,
                    color = if (isEmergencyStopped) Color(0xFFFECDD3) else Color(0xFFFDA4AF).copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isEmergencyStopped) Icons.Default.Close else Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isEmergencyStopped) "$label · L:0 R:0" else label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = Color.White
                )
            }
        }
    }
}


@Composable
private fun DistanceSensorIndicator(
    isVi: Boolean,
    isMockMode: Boolean,
    isSupported: Boolean,
    centimeters: Int?,
    obstacleDetected: Boolean,
    obstacleSafetyEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val live = !isMockMode && isSupported
    val accent = when {
        !live -> Color(0xFFF59E0B)
        obstacleSafetyEnabled && obstacleDetected -> Color(0xFFFB7185)
        centimeters == null -> Color(0xFFF59E0B)
        centimeters <= 60 -> Color(0xFFFBBF24)
        else -> Color(0xFF4ADE80)
    }
    val valueText = when {
        isMockMode -> if (isVi) "MÔ PHỎNG" else "DEMO"
        !isSupported -> if (isVi) "CHƯA HỖ TRỢ" else "UNAVAILABLE"
        centimeters == null -> "-- cm"
        else -> "$centimeters cm"
    }
    val statusText = when {
        isMockMode -> if (isVi) "GIẢ LẬP" else "SIMULATED"
        !isSupported -> if (isVi) "CHƯA HỖ TRỢ" else "SENSOR OFF"
        obstacleSafetyEnabled && obstacleDetected -> if (isVi) "VẬT CẢN · KHÓA TIẾN" else "OBSTACLE · LOCKED"
        centimeters == null -> if (isVi) "CHỜ PHẢN HỒI" else "WAITING FOR ECHO"
        !obstacleSafetyEnabled -> if (isVi) "CHỈ ĐO · KHÓA TẮT" else "DISPLAY ONLY"
        centimeters <= 60 -> if (isVi) "CẢNH BÁO VẬT CẢN" else "OBSTACLE CAUTION"
        else -> if (isVi) "ĐƯỜNG THÔNG" else "PATH CLEAR"
    }

    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 190.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF091522), Color(0xFF102638), Color(0xFF0B1725))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(11.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (isVi) "KHOẢNG CÁCH" else "DISTANCE",
                    fontSize = if (compact) 8.sp else 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.35.sp,
                    color = Color(0xFFE2E8F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.05.sp,
                    color = accent.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontSize = if (compact) 11.sp else 14.sp,
                fontWeight = FontWeight.Black,
                color = if (live && centimeters != null) accent else Color(0xFFCBD5E1),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(min = 34.dp, max = if (compact) 48.dp else 58.dp)
            )
        }
    }
}

@Composable
private fun BatteryVoltageIndicator(
    isVi: Boolean,
    isMockMode: Boolean,
    isSupported: Boolean,
    millivolts: Int?,
    modifier: Modifier = Modifier
) {
    val live = !isMockMode && isSupported && millivolts != null
    val estimatedPercent = if (live) {
        millivolts?.let(TwoCellLiIonChargeEstimator::estimatePercent)
    } else {
        null
    }
    val valueText = when {
        isMockMode -> if (isVi) "MÔ PHỎNG" else "DEMO"
        !isSupported -> if (isVi) "TẮT" else "DISABLED"
        millivolts == null -> if (isVi) "ĐANG ĐỌC" else "WAITING"
        else -> {
            val centivolts = (millivolts + 5) / 10
            (centivolts / 100).toString() + "." +
                (centivolts % 100).toString().padStart(2, '0') + " V"
        }
    }
    val accent = when {
        !live -> Color(0xFFF59E0B)
        estimatedPercent != null && estimatedPercent <= 15 -> Color(0xFFFB7185)
        estimatedPercent != null && estimatedPercent <= 35 -> Color(0xFFFBBF24)
        else -> Color(0xFF67E8F9)
    }
    val statusText = when {
        isMockMode -> if (isVi) "GIẢ LẬP" else "SIMULATED"
        !isSupported -> if (isVi) "CHƯA KHẢ DỤNG" else "UNAVAILABLE"
        millivolts == null -> if (isVi) "CHỜ TÍN HIỆU" else "WAITING FOR SIGNAL"
        else -> if (isVi) "ƯỚC TÍNH · 2S LI-ION" else "ESTIMATE · 2S LI-ION"
    }

    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 190.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF091522), Color(0xFF102638), Color(0xFF0B1725))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(11.dp))
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (isVi) "ĐIỆN ÁP PIN" else "BATTERY",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.45.sp,
                    color = Color(0xFFE2E8F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.05.sp,
                    color = accent.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!compact) {
                AnimatedBatteryCore(
                    tint = accent,
                    chargePercent = estimatedPercent,
                    active = live,
                    modifier = Modifier.size(width = 34.dp, height = 27.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.widthIn(min = 38.dp, max = 52.dp)
            ) {
                Text(
                    text = estimatedPercent?.let { "$it%" } ?: "--%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (live) Color(0xFFE6FCFF) else accent,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = valueText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnimatedBatteryCore(
    tint: Color,
    chargePercent: Int?,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val targetFill = (chargePercent ?: 0).coerceIn(0, 100) / 100f
    val animatedFill by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetFill,
        animationSpec = tween(durationMillis = 680),
        label = "batteryChargeFill"
    )
    val animation = rememberInfiniteTransition(label = "batteryEnergy")
    val pulse by animation.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse
        ),
        label = "batteryGlow"
    )
    val sweep by animation.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450),
            repeatMode = RepeatMode.Restart
        ),
        label = "batterySweep"
    )

    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val left = size.width * 0.08f
        val top = size.height * 0.20f
        val bodyWidth = size.width * 0.76f
        val bodyHeight = size.height * 0.60f
        val radius = CornerRadius(bodyHeight * 0.22f, bodyHeight * 0.22f)
        val glow = if (active) pulse else 0.25f

        // Soft outer energy halo
        drawRoundRect(
            color = tint.copy(alpha = 0.10f + glow * 0.13f),
            topLeft = Offset(left - stroke * 1.5f, top - stroke * 1.5f),
            size = Size(bodyWidth + stroke * 3f, bodyHeight + stroke * 3f),
            cornerRadius = CornerRadius(bodyHeight * 0.30f, bodyHeight * 0.30f),
            style = Stroke(width = stroke * 2f)
        )

        // Battery shell
        drawRoundRect(
            color = tint.copy(alpha = 0.08f),
            topLeft = Offset(left, top),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.86f),
            topLeft = Offset(left, top),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = radius,
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.9f),
            topLeft = Offset(left + bodyWidth, top + bodyHeight * 0.31f),
            size = Size(size.width * 0.075f, bodyHeight * 0.38f),
            cornerRadius = CornerRadius(stroke, stroke)
        )

        // Interior track and voltage-derived fill; the animated width follows the displayed estimate.
        val innerLeft = left + stroke * 2.0f
        val innerTop = top + stroke * 1.7f
        val innerWidth = bodyWidth - stroke * 4.0f
        val innerHeight = bodyHeight - stroke * 3.4f
        val gap = stroke * 0.85f
        val cellWidth = (innerWidth - gap * 3f) / 4f

        drawRoundRect(
            color = tint.copy(alpha = 0.13f),
            topLeft = Offset(innerLeft, innerTop),
            size = Size(innerWidth, innerHeight),
            cornerRadius = CornerRadius(stroke, stroke)
        )
        val fillWidth = innerWidth * animatedFill
        if (fillWidth > 0.5f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(tint.copy(alpha = 0.72f), tint, Color(0xFFD9FEFF))
                ),
                topLeft = Offset(innerLeft, innerTop),
                size = Size(fillWidth, innerHeight),
                cornerRadius = CornerRadius(stroke, stroke)
            )
        }

        // Thin separators make the fill level easy to read at a glance.
        for (index in 1..3) {
            val x = innerLeft + index * cellWidth + (index - 0.5f) * gap
            drawLine(
                color = Color(0xFF081522).copy(alpha = 0.72f),
                start = Offset(x, innerTop),
                end = Offset(x, innerTop + innerHeight),
                strokeWidth = stroke * 0.72f
            )
        }

        if (active && fillWidth > stroke) {
            val scanX = innerLeft + sweep * fillWidth
            drawLine(
                color = Color.White.copy(alpha = 0.75f * pulse),
                start = Offset(scanX, innerTop - stroke * 0.3f),
                end = Offset(scanX, innerTop + innerHeight + stroke * 0.3f),
                strokeWidth = stroke * 0.85f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFBDFBFF).copy(alpha = 0.45f + 0.45f * pulse),
                radius = stroke * 0.72f,
                center = Offset(size.width * 0.92f, size.height * 0.22f)
            )
            drawCircle(
                color = tint.copy(alpha = 0.30f + 0.48f * pulse),
                radius = stroke * 0.52f,
                center = Offset(size.width * 0.93f, size.height * 0.78f)
            )
        }
    }
}
