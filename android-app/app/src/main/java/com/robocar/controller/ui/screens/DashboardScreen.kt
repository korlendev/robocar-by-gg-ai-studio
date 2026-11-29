package com.robocar.controller.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.domain.model.DifferentialCommand
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.StatusEmerald
import com.robocar.controller.ui.theme.SurfaceElevated
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DashboardScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onSelectMode: (ControlMode) -> Unit,
    onThrottleChange: (Float) -> Unit,
    onSteeringChange: (Float) -> Unit,
    onSelectGear: (Int) -> Unit,
    onShiftUp: () -> Unit,
    onShiftDown: () -> Unit,
    onEmergencyStop: () -> Unit,
    onOpenBluetooth: () -> Unit
) {
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isVi = state.settings.language == AppLanguage.VI
    val livePercent = if (state.isEmergencyStopped) 0 else {
        ((max(abs(state.command.left), abs(state.command.right)) / 255f) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Bluetooth Status & Mode Strip
        val blinkTransition = rememberInfiniteTransition(label = "btRedBlink")
        val disconnectedBlinkAlpha by blinkTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "btBlinkAlpha"
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ROBOCAR Controller",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AccentCyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "v1.0",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (state.isMockMode) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = StatusAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "MOCK MODE",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = StatusAmber,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when {
                            state.isEmergencyStopped -> if (state.isMockMode) {
                                if (isVi) "MOCK MODE · Đã khóa STOP (L:0 · R:0)" else "MOCK MODE · STOP Latched (L:0 · R:0)"
                            } else {
                                if (isVi) "Đã khóa STOP" else "STOP Latched"
                            }
                            isConnected && state.isMockMode -> if (isVi) {
                                "Mô phỏng: ${state.connectedDevice?.name ?: "DEMO"} (Không phải BT thật)"
                            } else {
                                "Simulated: ${state.connectedDevice?.name ?: "DEMO"} (Not real BT)"
                            }
                            isConnected -> state.connectedDevice?.name ?: if (isVi) "RFCOMM SPP Sẵn sàng" else "RFCOMM SPP Ready"
                            state.isMockMode -> if (isVi) "Chế độ mô phỏng · Không dùng HC-05 thật" else "Simulated preview · No real HC-05"
                            else -> if (isVi) "Chưa kết nối BT" else "Bluetooth Disconnected"
                        },
                        fontSize = 11.sp,
                        color = when {
                            state.isEmergencyStopped -> SafetyCrimson
                            isConnected && state.isMockMode -> AccentCyan
                            isConnected -> StatusEmerald
                            else -> StatusAmber
                        }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.controlMode == ControlMode.SPLIT_PADS,
                        onClick = { onSelectMode(ControlMode.SPLIT_PADS) },
                        label = { Text(if (isVi) "Nút bấm" else "Pads", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = state.controlMode == ControlMode.SPLIT_STICKS,
                        onClick = { onSelectMode(ControlMode.SPLIT_STICKS) },
                        label = { Text(if (isVi) "Cần gạt" else "Sticks", fontSize = 11.sp) }
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (isConnected) StatusEmerald else SafetyCrimson).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (isConnected) StatusEmerald else SafetyCrimson),
                        modifier = Modifier.clickable { onOpenBluetooth() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Canvas(modifier = Modifier.size(8.dp)) {
                                drawCircle(
                                    color = if (isConnected) StatusEmerald else SafetyCrimson,
                                    alpha = if (isConnected) 1f else disconnectedBlinkAlpha
                                )
                            }
                            Text(
                                text = when {
                                    state.isMockMode && isConnected -> "MOCK SIM"
                                    state.isMockMode -> "MOCK IDLE"
                                    isConnected -> if (isVi) "Đã BT" else "BT On"
                                    else -> if (isVi) "Chưa BT" else "No BT"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isConnected) StatusEmerald else SafetyCrimson
                            )
                        }
                    }
                    OutlinedButton(onClick = onOpenBluetooth) {
                        Text(
                            text = when {
                                state.isMockMode && isConnected -> if (isVi) "Quản lý Demo" else "Demo Link"
                                state.isMockMode -> if (isVi) "Chọn Demo" else "Demo BT"
                                isConnected -> if (isVi) "Quản lý" else "Link"
                                else -> if (isVi) "Kết nối" else "Connect"
                            },
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Full-Screen Landscape 3-Column Cockpit:
        // [Left Throttle | Center Road + Speedometer + Slider + STOP | Right Steering + Right-Hand Drag Gear Shifter]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT COLUMN: Forward / Reverse
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfacePanel,
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.25f)),
                modifier = Modifier.weight(0.85f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isVi) "Tiến / Lùi" else "Throttle",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    HoldAxisButton(
                        label = if (isVi) "TIẾN" else "FORWARD",
                        active = state.driveVector.y > 0.05f,
                        accent = AccentCyan,
                        onPress = { onThrottleChange(1f) },
                        onRelease = { onThrottleChange(0f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "Forward",
                            tint = AccentCyan
                        )
                    }
                    HoldAxisButton(
                        label = if (isVi) "LÙI" else "REVERSE",
                        active = state.driveVector.y < -0.05f,
                        accent = StatusAmber,
                        onPress = { onThrottleChange(-1f) },
                        onRelease = { onThrottleChange(0f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Reverse",
                            tint = StatusAmber
                        )
                    }
                }
            }

            // CENTER COLUMN: Road Simulation (Top) + Larger Speedometer (Below) + Emergency STOP
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfacePanel,
                    border = BorderStroke(
                        1.dp,
                        if (state.isEmergencyStopped) SafetyCrimson.copy(alpha = 0.7f) else BorderSlate
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.0f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    ) {
                        RoadSimulatorCanvas(
                            command = state.command,
                            isEmergencyStopped = state.isEmergencyStopped,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isVi) "ĐƯỜNG MÔ PHỎNG" else "ROAD (SIMULATED)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = if (state.isEmergencyStopped) {
                                    "STOP · L:0 R:0"
                                } else {
                                    "L:${state.command.left} R:${state.command.right}"
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isEmergencyStopped) SafetyCrimson else AccentCyan
                            )
                        }
                    }
                }

                SpeedometerArcCard(
                    livePercent = livePercent,
                    limitPercent = state.settings.speedPercent,
                    gear = state.settings.activeGear,
                    isStopped = state.isEmergencyStopped,
                    isVi = isVi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.35f)
                )

                Button(
                    onClick = onEmergencyStop,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Text(
                        text = if (isVi) "DỪNG KHẨN CẤP" else "EMERGENCY STOP",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // RIGHT COLUMN: Steering (Left / Right) + Right-Hand Real Drag Gear Shifter
            Row(
                modifier = Modifier.weight(1.1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfacePanel,
                    border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isVi) "Rẽ Trái / Phải" else "Steering",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HoldAxisButton(
                                label = if (isVi) "TRÁI" else "LEFT",
                                active = state.driveVector.x < -0.05f,
                                accent = AccentIndigo,
                                onPress = { onSteeringChange(-1f) },
                                onRelease = { onSteeringChange(0f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Left",
                                    tint = AccentIndigo
                                )
                            }
                            HoldAxisButton(
                                label = if (isVi) "PHẢI" else "RIGHT",
                                active = state.driveVector.x > 0.05f,
                                accent = AccentIndigo,
                                onPress = { onSteeringChange(1f) },
                                onRelease = { onSteeringChange(0f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Right",
                                    tint = AccentIndigo
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }

                // Right-Hand Automotive Drag Gear Shifter (4, 3, 2, 1 enclosed in square boxes)
                DragGearShifterCard(
                    activeGear = state.settings.activeGear,
                    speedPercent = state.settings.speedPercent,
                    title = if (isVi) "Cần số" else "Gear",
                    onSelectGear = onSelectGear,
                    modifier = Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DragGearShifterCard(
    activeGear: Int,
    speedPercent: Int,
    title: String,
    onSelectGear: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf((4 - activeGear) / 4f) }
    var railHeightPx by remember { mutableFloatStateOf(1f) }

    val targetProgress = if (dragging) dragProgress else (4 - activeGear) / 4f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (dragging) 0 else 360,
            easing = FastOutSlowInEasing
        ),
        label = "gearKnobSlide"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF8FAFC)
            )
            Text(
                text = "$speedPercent%",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = AccentCyan
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Physical Vertical Drag Lever Rail (0% base -> 25/50/75/100%)
                BoxWithConstraints(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .width(38.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF05080F), RoundedCornerShape(10.dp))
                        .padding(vertical = 10.dp)
                        .onSizeChanged { size ->
                            railHeightPx = max(1f, size.height.toFloat())
                        }
                        .pointerInput(activeGear) {
                            detectVerticalDragGestures(
                                onDragStart = { offset ->
                                    dragging = true
                                    val p = (offset.y / railHeightPx).coerceIn(0f, 1f)
                                    dragProgress = p
                                    val pct = (1f - p) * 100f
                                    val nextGear = when {
                                        pct <= 37.5f -> 1
                                        pct <= 62.5f -> 2
                                        pct <= 87.5f -> 3
                                        else -> 4
                                    }
                                    if (nextGear != activeGear) onSelectGear(nextGear)
                                },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val p = (change.position.y / railHeightPx).coerceIn(0f, 1f)
                                    dragProgress = p
                                    val pct = (1f - p) * 100f
                                    val nextGear = when {
                                        pct <= 37.5f -> 1
                                        pct <= 62.5f -> 2
                                        pct <= 87.5f -> 3
                                        else -> 4
                                    }
                                    if (nextGear != activeGear) onSelectGear(nextGear)
                                },
                                onDragEnd = { dragging = false },
                                onDragCancel = { dragging = false }
                            )
                        }
                ) {
                    val travelPx = (constraints.maxHeight - 28).coerceAtLeast(1)
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF1E293B), RoundedCornerShape(2.dp))
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (activeGear == 4) StatusAmber else AccentCyan,
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .offset { IntOffset(0, (animatedProgress * travelPx).roundToInt()) }
                            .size(width = 30.dp, height = 26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$activeGear",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF06080D)
                            )
                        }
                    }
                }

                // Bare numbers 4, 3, 2, 1 each inside an enclosed square framed box
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    listOf(4, 3, 2, 1).forEach { gearNum ->
                        val selected = activeGear == gearNum
                        val accent = if (gearNum == 4) StatusAmber else AccentCyan
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (selected) accent else Color(0xFF060911),
                            border = BorderStroke(
                                width = 2.dp,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { onSelectGear(gearNum) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$gearNum",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selected) Color(0xFF06080D) else Color(0xFF94A3B8)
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
private fun SpeedometerArcCard(
    livePercent: Int,
    limitPercent: Int,
    gear: Int,
    isStopped: Boolean,
    isVi: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedLive by animateFloatAsState(
        targetValue = livePercent.toFloat(),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "speedometerLive"
    )
    val animatedLimit by animateFloatAsState(
        targetValue = limitPercent.toFloat(),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "speedometerLimit"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF060911),
        border = BorderStroke(
            1.dp,
            if (isStopped) SafetyCrimson.copy(alpha = 0.65f) else AccentCyan.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "TỐC ĐỘ (MÔ PHỎNG)" else "SPEED (SIMULATED)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8)
                )
                if (isStopped) {
                    Text(
                        text = "STOP",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SafetyCrimson
                    )
                } else {
                    Text(
                        text = "${limitPercent}%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan
                    )
                }
            }
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val diameter = minOf(size.width, size.height)
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                val radius = diameter / 2f
                val arcCenter = Offset(topLeft.x + radius, topLeft.y + radius)

                drawArc(
                    color = Color(0xFF1E293B),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 10f, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = AccentCyan.copy(alpha = 0.32f),
                    startAngle = 150f,
                    sweepAngle = 240f * (animatedLimit / 100f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 10f, cap = StrokeCap.Butt)
                )
                if (animatedLive > 0.5f) {
                    drawArc(
                        color = if (isStopped) SafetyCrimson else AccentCyan,
                        startAngle = 150f,
                        sweepAngle = 240f * (animatedLive / 100f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 10f, cap = StrokeCap.Butt)
                    )
                }

                // 21 Calibrated 5% Scale Ticks (0..100%)
                for (step in 0..20) {
                    val pct = step * 5
                    val isMajor = pct % 10 == 0
                    val rad = ((150f + 240f * (pct / 100f)) * PI / 180.0).toFloat()
                    val outerR = radius - 7f
                    val innerR = if (isMajor) radius - 14f else radius - 10.5f
                    drawLine(
                        color = when {
                            pct >= 80 -> StatusAmber.copy(alpha = if (pct <= limitPercent) 0.9f else 0.35f)
                            pct <= limitPercent -> AccentCyan
                            else -> Color(0xFF334155)
                        },
                        start = Offset(arcCenter.x + outerR * cos(rad), arcCenter.y + outerR * sin(rad)),
                        end = Offset(arcCenter.x + innerR * cos(rad), arcCenter.y + innerR * sin(rad)),
                        strokeWidth = if (isMajor) 2.2f else 1.2f,
                        cap = StrokeCap.Round
                    )
                }

                // Sweeping Analog Needle
                val angleRad = ((150f + 240f * (animatedLive / 100f)) * PI / 180.0).toFloat()
                val tip = Offset(
                    x = arcCenter.x + (radius - 11f) * cos(angleRad),
                    y = arcCenter.y + (radius - 11f) * sin(angleRad)
                )
                drawLine(
                    color = if (isStopped) SafetyCrimson else Color.White,
                    start = arcCenter,
                    end = tip,
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${animatedLive.roundToInt()}%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isStopped) SafetyCrimson else Color(0xFFF8FAFC)
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AccentCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "$gear",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RoadSimulatorCanvas(
    command: DifferentialCommand,
    isEmergencyStopped: Boolean,
    modifier: Modifier = Modifier
) {
    val avgDrive = (command.left + command.right) / 2f
    val diffSteer = (command.left - command.right).toFloat()
    val isForward = avgDrive > 8f
    val isReverse = avgDrive < -8f

    val infiniteTransition = rememberInfiniteTransition(label = "roadScroll")
    val scrollPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laneOffset"
    )

    val targetTilt = if (diffSteer < -15f) -10f else if (diffSteer > 15f) 10f else 0f
    val smoothTilt by animateFloatAsState(
        targetValue = targetTilt,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "carTilt"
    )

    Canvas(modifier = modifier) {
        drawRoundRect(
            color = Color(0xFF060911),
            cornerRadius = CornerRadius(12f, 12f)
        )
        val laneWidth = size.width * 0.56f
        val laneLeft = (size.width - laneWidth) / 2f
        drawRect(
            color = Color(0xFF0B1322),
            topLeft = Offset(laneLeft, 0f),
            size = Size(laneWidth, size.height)
        )

        val dashSpacing = 28f
        val phaseShift = when {
            isForward -> scrollPhase * dashSpacing
            isReverse -> -scrollPhase * dashSpacing
            else -> 0f
        }

        var y = -dashSpacing + phaseShift
        while (y < size.height + dashSpacing) {
            drawRect(
                color = AccentCyan.copy(alpha = 0.6f),
                topLeft = Offset(size.width / 2f - 2f, y),
                size = Size(4f, 14f)
            )
            y += dashSpacing
        }

        rotate(degrees = smoothTilt, pivot = center) {
            val carW = 36f
            val carH = 54f
            drawRoundRect(
                color = if (isEmergencyStopped) SafetyCrimson else AccentCyan,
                topLeft = Offset(center.x - carW / 2f, center.y - carH / 2f),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
    }
}

@Composable
private fun HoldAxisButton(
    label: String,
    active: Boolean,
    accent: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.24f) else SurfaceElevated,
        border = BorderStroke(2.dp, if (active) accent else accent.copy(alpha = 0.4f)),
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    onPress()
                    tryAwaitRelease()
                    onRelease()
                }
            )
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                icon()
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF1F5F9)
                )
            }
        }
    }
}
