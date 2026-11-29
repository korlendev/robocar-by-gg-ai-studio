package com.robocar.controller.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.RobocarRoute
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BgCanvas
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.StatusEmerald
import com.robocar.controller.ui.viewmodel.RobocarUiState

@Composable
fun RobocarTopBar(
    state: RobocarUiState,
    activeRoute: RobocarRoute,
    onSelectRoute: (RobocarRoute) -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onOpenBluetooth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVi = state.settings.language == AppLanguage.VI
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isConnecting = state.connectionState == ConnectionState.CONNECTING

    val blinkTransition = rememberInfiniteTransition(label = "btRedBlink")
    val disconnectedBlinkAlpha by blinkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btBlinkAlpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(BgCanvas.copy(alpha = 0.94f))
    ) {
        val isCompactWidth = maxWidth < 680.dp
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactWidth) 36.dp else 40.dp)
                    .padding(horizontal = if (isCompactWidth) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Title + v1.0 + MOCK MODE indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 3.dp else 5.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFFF8FAFC))) {
                                append("ROBOCAR ")
                            }
                            withStyle(SpanStyle(color = AccentCyan)) {
                                append("Controller")
                            }
                        },
                        fontSize = if (isCompactWidth) 11.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = AccentCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "v1.0",
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (isCompactWidth) 8.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }

                // Desktop route navigation. Compact layouts render a dedicated row below.
                if (!isCompactWidth) {
                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TopNavTab(
                            label = "Control",
                            selected = activeRoute == RobocarRoute.CONTROL,
                            isCompact = false,
                            onClick = { onSelectRoute(RobocarRoute.CONTROL) }
                        )
                        TopNavTab(
                            label = "Logs",
                            selected = activeRoute == RobocarRoute.LOGS,
                            isCompact = false,
                            onClick = { onSelectRoute(RobocarRoute.LOGS) }
                        )
                        TopNavTab(
                            label = "Settings",
                            selected = activeRoute == RobocarRoute.SETTINGS,
                            isCompact = false,
                            onClick = { onSelectRoute(RobocarRoute.SETTINGS) }
                        )
                    }
                }

                // Right: Mode Segmented Toggle (on Control) + Logs pill + BT Status LED + Device Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 3.dp else 5.dp)
                ) {
                    if (activeRoute == RobocarRoute.CONTROL && !isCompactWidth) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF070A10),
                            border = BorderStroke(1.dp, BorderSlate)
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ModeSegmentButton(
                                    label = if (isVi) "Nút tách đôi" else "Split Pads",
                                    selected = state.controlMode == ControlMode.SPLIT_PADS,
                                    isCompact = isCompactWidth,
                                    onClick = { onSelectControlMode(ControlMode.SPLIT_PADS) }
                                )
                                ModeSegmentButton(
                                    label = if (isVi) "Cần gạt đôi" else "Split Sticks",
                                    selected = state.controlMode == ControlMode.SPLIT_STICKS,
                                    isCompact = isCompactWidth,
                                    onClick = { onSelectControlMode(ControlMode.SPLIT_STICKS) }
                                )
                            }
                        }
                    }

                // Red/Green Bluetooth Status LED Pill (Explicitly labeled MOCK in Mock Mode)
                val ledColor = when {
                    isConnected -> StatusEmerald
                    isConnecting -> StatusAmber
                    else -> SafetyCrimson
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ledColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, ledColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenBluetooth() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Canvas(modifier = Modifier.size(7.dp)) {
                            drawCircle(
                                color = ledColor,
                                alpha = if (isConnected) 1f else disconnectedBlinkAlpha
                            )
                        }
                        Text(
                            text = when {
                                isConnected && state.isRobocarV2Mode && state.isProtocolReady -> "V2 READY"
                                isConnected && state.isRobocarV2Mode -> if (isVi) "Đợi V2" else "V2 WAIT"
                                isConnected -> if (isVi) "Đã BT" else "BT On"
                                isConnecting -> "..."
                                else -> if (isVi) "Chưa BT" else "No BT"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ledColor,
                            maxLines = 1
                        )
                    }
                }

                // Connect / Demo Link Action Button
                val btnBg = if (isConnected) StatusEmerald.copy(alpha = 0.15f) else AccentCyan
                val btnContent = if (isConnected) StatusEmerald else Color(0xFF06080D)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = btnBg,
                    border = if (isConnected) BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenBluetooth() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = btnContent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                isConnected && state.connectedDevice != null ->
                                    state.connectedDevice.name
                                else ->
                                    if (isVi) "Kết nối BT" else "Connect BT"
                            },
                            fontSize = if (isCompactWidth) 9.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = btnContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (isCompactWidth) 58.dp else 72.dp)
                        )
                    }
                }
            }

            if (isCompactWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TopNavTab(
                        label = if (isVi) "Điều khiển" else "Control",
                        selected = activeRoute == RobocarRoute.CONTROL,
                        isCompact = true,
                        onClick = { onSelectRoute(RobocarRoute.CONTROL) }
                    )
                    TopNavTab(
                        label = if (isVi) "Nhật ký" else "Logs",
                        selected = activeRoute == RobocarRoute.LOGS,
                        isCompact = true,
                        onClick = { onSelectRoute(RobocarRoute.LOGS) }
                    )
                    TopNavTab(
                        label = if (isVi) "Cài đặt" else "Settings",
                        selected = activeRoute == RobocarRoute.SETTINGS,
                        isCompact = true,
                        onClick = { onSelectRoute(RobocarRoute.SETTINGS) }
                    )
                }

                if (activeRoute == RobocarRoute.CONTROL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF070A10),
                            border = BorderStroke(1.dp, BorderSlate)
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ModeSegmentButton(
                                    label = if (isVi) "Nút tách đôi" else "Split Pads",
                                    selected = state.controlMode == ControlMode.SPLIT_PADS,
                                    isCompact = true,
                                    onClick = { onSelectControlMode(ControlMode.SPLIT_PADS) }
                                )
                                ModeSegmentButton(
                                    label = if (isVi) "Cần gạt đôi" else "Split Sticks",
                                    selected = state.controlMode == ControlMode.SPLIT_STICKS,
                                    isCompact = true,
                                    onClick = { onSelectControlMode(ControlMode.SPLIT_STICKS) }
                                )
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AccentCyan.copy(alpha = 0.16f))
        )
    }
    }
}

@Composable
private fun TopNavTab(
    label: String,
    selected: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(horizontal = if (isCompact) 2.dp else 4.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = if (isCompact) 10.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFFA5F3FC) else Color(0xFF94A3B8),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .width(if (isCompact) 34.dp else 44.dp)
                .height(2.dp)
                .background(if (selected) AccentCyan else Color.Transparent)
        )
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    selected: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) AccentCyan else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = if (isCompact) 9.sp else 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF06080D) else Color(0xFF94A3B8),
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (isCompact) 4.dp else 6.dp,
                vertical = 3.dp
            )
        )
    }
}
