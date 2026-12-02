package com.robocar.controller.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    // Canonical 12-column horizontal cockpit proportions (3 : 5 : 4), zero vertical scroll
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // LEFT COLUMN (3/12): Forward / Reverse Throttle (Pads or Proportional Stick)
        ThrottleDeck(
            mode = state.controlMode,
            throttleY = state.driveVector.y,
            isVi = isVi,
            onThrottleChange = onThrottleChange,
            modifier = Modifier
                .weight(3f)
                .fillMaxHeight()
        )

        // CENTER CONSOLE (5/12): Animated Road Sim (Top) + Calibrated Speedometer + Emergency STOP
        Column(
            modifier = Modifier
                .weight(5f)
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
                    .weight(1.16f)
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
                    .weight(1.10f)
            )

            BatteryVoltageIndicator(
                isVi = isVi,
                isMockMode = state.isMockMode,
                isSupported = state.isBatteryVoltageSupported,
                millivolts = state.batteryVoltageMv,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BeveledHornButton(
                    enabled = state.connectionState == ConnectionState.CONNECTED &&
                        state.isProtocolReady && state.isBuzzerSupported && !state.isEmergencyStopped,
                    label = if (isVi) "CÒI" else "HORN",
                    onClick = onHorn,
                    modifier = Modifier.weight(0.78f).height(38.dp)
                )
                BeveledEmergencyStopButton(
                    isEmergencyStopped = state.isEmergencyStopped,
                    label = if (state.isEmergencyStopped) {
                        if (isVi) "MỞ KHÓA" else "RESET"
                    } else {
                        if (isVi) "DỪNG KHẨN CẤP" else "EMERGENCY STOP"
                    },
                    onClick = onEmergencyStop,
                    modifier = Modifier.weight(1.42f).height(38.dp)
                )
            }
        }

        // RIGHT COLUMN (4/12): Steering (Pads or Proportional Stick) + Drag Gear Shifter
        Row(
            modifier = Modifier
                .weight(4f)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SteeringDeck(
                mode = state.controlMode,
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
                    .width(78.dp)
                    .fillMaxHeight()
            )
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
private fun BatteryVoltageIndicator(
    isVi: Boolean,
    isMockMode: Boolean,
    isSupported: Boolean,
    millivolts: Int?,
    modifier: Modifier = Modifier
) {
    val valueText = when {
        isMockMode -> if (isVi) "MÔ PHỎNG" else "DEMO"
        !isSupported -> if (isVi) "CHƯA BẬT" else "DISABLED"
        millivolts == null -> if (isVi) "ĐANG ĐỌC..." else "WAITING..."
        else -> {
            val centivolts = (millivolts + 5) / 10
            (centivolts / 100).toString() + "." +
                (centivolts % 100).toString().padStart(2, '0') + " V"
        }
    }
    val accent = if (isSupported && !isMockMode) Color(0xFF67E8F9) else Color(0xFFF59E0B)
    Row(
        modifier = modifier.height(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0B1422))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = if (isVi) "ĐIỆN ÁP PIN" else "BATTERY VOLTAGE",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = valueText,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
    }
}
