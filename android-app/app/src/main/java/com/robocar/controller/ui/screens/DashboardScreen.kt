package com.robocar.controller.ui.screens

import android.graphics.Paint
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val CardBackground = Color(0xFF0C111A)
private val InnerBackground = Color(0xFF070A10)
private val TextPrimary = Color(0xFFF1F5F9)
private val TextMuted = Color(0xFF94A3B8)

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
    val isVi = state.settings.language == AppLanguage.VI
    val livePercent = if (state.isEmergencyStopped) 0 else {
        (max(abs(state.command.left), abs(state.command.right)) / 255f * 100f)
            .roundToInt()
            .coerceIn(0, 100)
    }
    val maxPwm = (state.settings.speedPercent * 255f / 100f).roundToInt()

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF06080D))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        ThrottlePanel(
            throttleY = state.driveVector.y,
            mode = state.controlMode,
            isVi = isVi,
            onChange = onThrottleChange,
            modifier = Modifier.weight(3f)
        )

        Column(
            modifier = Modifier.weight(5.1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RoadPanel(
                left = state.command.left,
                right = state.command.right,
                maxPwm = maxPwm,
                isStopped = state.isEmergencyStopped,
                isVi = isVi,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f)
            )
            SpeedometerPanel(
                livePercent = livePercent,
                limitPercent = state.settings.speedPercent,
                gear = state.settings.activeGear,
                left = state.command.left,
                right = state.command.right,
                isStopped = state.isEmergencyStopped,
                isVi = isVi,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.35f)
            )
            EmergencyStopButton(
                isStopped = state.isEmergencyStopped,
                isVi = isVi,
                onClick = onEmergencyStop
            )
        }

        Row(
            modifier = Modifier.weight(4f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SteeringPanel(
                steeringX = state.driveVector.x,
                mode = state.controlMode,
                isVi = isVi,
                onChange = onSteeringChange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            GearShifterPanel(
                activeGear = state.settings.activeGear,
                speedPercent = state.settings.speedPercent,
                isVi = isVi,
                onSelectGear = onSelectGear,
                onShiftUp = onShiftUp,
                onShiftDown = onShiftDown,
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ThrottlePanel(
    throttleY: Float,
    mode: ControlMode,
    isVi: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val forward = throttleY > 0.05f
    val reverse = throttleY < -0.05f
    Surface(
        modifier = modifier.fillMaxHeight(),
        color = CardBackground,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isVi) "Ga" else "Throttle",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${(throttleY * 100).roundToInt()}%",
                    color = when {
                        forward -> AccentCyan
                        reverse -> StatusAmber
                        else -> TextMuted
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (mode == ControlMode.SPLIT_PADS) {
                HoldPad(
                    label = if (isVi) "TIẾN" else "FORWARD",
                    active = forward,
                    accent = AccentCyan,
                    onPress = { onChange(1f) },
                    onRelease = { onChange(0f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = if (forward) Color.White else AccentCyan,
                        modifier = Modifier.size(33.dp)
                    )
                }
                HoldPad(
                    label = if (isVi) "LÙI" else "REVERSE",
                    active = reverse,
                    accent = StatusAmber,
                    onPress = { onChange(-1f) },
                    onRelease = { onChange(0f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (reverse) Color.White else StatusAmber,
                        modifier = Modifier.size(33.dp)
                    )
                }
            } else {
                AxisStick(
                    value = throttleY,
                    vertical = true,
                    accent = AccentCyan,
                    positiveLabel = if (isVi) "TIẾN" else "FORWARD",
                    negativeLabel = if (isVi) "LÙI" else "REVERSE",
                    onChange = onChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            Text(
                text = if (isVi) "Giữ để điều khiển" else "Hold to drive",
                color = Color(0xFF64748B),
                fontSize = 8.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SteeringPanel(
    steeringX: Float,
    mode: ControlMode,
    isVi: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val left = steeringX < -0.05f
    val right = steeringX > 0.05f
    Surface(
        modifier = modifier,
        color = CardBackground,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.32f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "Lái" else "Steering",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${(steeringX * 100).roundToInt()}%",
                    color = AccentIndigo,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (mode == ControlMode.SPLIT_PADS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HoldPad(
                        label = if (isVi) "TRÁI" else "LEFT",
                        active = left,
                        accent = AccentIndigo,
                        onPress = { onChange(-1f) },
                        onRelease = { onChange(0f) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = if (left) Color.White else AccentIndigo,
                            modifier = Modifier.size(29.dp)
                        )
                    }
                    HoldPad(
                        label = if (isVi) "PHẢI" else "RIGHT",
                        active = right,
                        accent = AccentIndigo,
                        onPress = { onChange(1f) },
                        onRelease = { onChange(0f) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (right) Color.White else AccentIndigo,
                            modifier = Modifier.size(29.dp)
                        )
                    }
                }
            } else {
                AxisStick(
                    value = steeringX,
                    vertical = false,
                    accent = AccentIndigo,
                    positiveLabel = if (isVi) "PHẢI" else "RIGHT",
                    negativeLabel = if (isVi) "TRÁI" else "LEFT",
                    onChange = onChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            Text(
                text = if (isVi) "Giữ để rẽ" else "Hold to steer",
                color = Color(0xFF64748B),
                fontSize = 8.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun HoldPad(
    label: String,
    active: Boolean,
    accent: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val gradient = if (active) {
        Brush.verticalGradient(
            listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.14f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF132136), Color(0xFF0C1422))
        )
    }
    Box(
        modifier = modifier
            .shadow(if (active) 2.dp else 3.dp, RoundedCornerShape(12.dp))
            .border(
                1.5.dp,
                if (active) accent else accent.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp)
            )
            .background(gradient, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            icon()
            Text(
                text = label,
                color = if (active) Color.White else accent.copy(alpha = 0.95f),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.35.sp
            )
        }
    }
}

@Composable
private fun AxisStick(
    value: Float,
    vertical: Boolean,
    accent: Color,
    positiveLabel: String,
    negativeLabel: String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var trackSize by remember { mutableStateOf(IntSize.Zero) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }

    fun updateFromPosition(position: Offset) {
        val dimension = if (vertical) trackSize.height.toFloat() else trackSize.width.toFloat()
        if (dimension <= 0f) return
        val center = dimension / 2f
        val raw = if (vertical) {
            (center - position.y) / (center * 0.8f)
        } else {
            (position.x - center) / (center * 0.8f)
        }
        onChange(raw.coerceIn(-1f, 1f))
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = if (vertical) positiveLabel else negativeLabel,
            color = accent,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .then(if (vertical) Modifier.width(66.dp) else Modifier.fillMaxWidth())
                .then(if (!vertical) Modifier.height(90.dp) else Modifier)
                .onSizeChanged { trackSize = it }
                .clip(RoundedCornerShape(50))
                .background(InnerBackground)
                .border(1.5.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                .pointerInput(vertical, trackSize) {
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            dragPosition = it
                            updateFromPosition(it)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragPosition = dragPosition + amount
                            updateFromPosition(dragPosition)
                        },
                        onDragEnd = {
                            dragging = false
                            onChange(0f)
                        },
                        onDragCancel = {
                            dragging = false
                            onChange(0f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    color = Color(0xFF334155),
                    start = if (vertical) Offset(size.width * 0.16f, size.height / 2f)
                    else Offset(size.width / 2f, size.height * 0.16f),
                    end = if (vertical) Offset(size.width * 0.84f, size.height / 2f)
                    else Offset(size.width / 2f, size.height * 0.84f),
                    strokeWidth = 1.5f
                )
                val axis = if (dragging) {
                    val dim = if (vertical) size.height else size.width
                    val pos = if (vertical) dragPosition.y else dragPosition.x
                    val center = dim / 2f
                    if (vertical) ((center - pos) / (center * 0.8f)).coerceIn(-1f, 1f)
                    else ((pos - center) / (center * 0.8f)).coerceIn(-1f, 1f)
                } else value
                val knob = if (vertical) {
                    Offset(size.width / 2f, size.height / 2f - axis * size.height * 0.38f)
                } else {
                    Offset(size.width / 2f + axis * size.width * 0.38f, size.height / 2f)
                }
                drawLine(
                    color = accent.copy(alpha = 0.38f),
                    start = Offset(size.width / 2f, size.height / 2f),
                    end = knob,
                    strokeWidth = 7f
                )
                drawCircle(accent.copy(alpha = 0.16f), radius = 22f, center = knob)
                drawCircle(accent, radius = 11f, center = knob)
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 3f, center = knob)
            }
        }
        Text(
            text = if (vertical) negativeLabel else positiveLabel,
            color = accent,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RoadPanel(
    left: Int,
    right: Int,
    maxPwm: Int,
    isStopped: Boolean,
    isVi: Boolean,
    modifier: Modifier = Modifier
) {
    val avg = (left + right) / 2f
    val difference = left - right
    val forward = avg > 8f
    val reverse = avg < -8f
    val tilt = when {
        difference < -15f -> -10f
        difference > 15f -> 10f
        else -> 0f
    }
    val transition = rememberInfiniteTransition(label = "road-lane-motion")
    val lanePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lane-phase"
    )

    Surface(
        modifier = modifier,
        color = CardBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isStopped) SafetyCrimson.copy(alpha = 0.55f) else BorderSlate
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isVi) "MÔ PHỎNG ĐƯỜNG & KÊNH LÁI" else "Road Sim & Drive Channels",
                    color = TextPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "Max ±$maxPwm",
                    color = AccentCyan,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 3.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF05070C))
            ) {
                val laneWidth = size.width * 0.5f
                val laneLeft = (size.width - laneWidth) / 2f
                drawRect(
                    color = Color(0xFF0B1220),
                    topLeft = Offset(laneLeft, 0f),
                    size = Size(laneWidth, size.height)
                )
                drawLine(
                    color = AccentCyan.copy(alpha = 0.55f),
                    start = Offset(laneLeft, 0f),
                    end = Offset(laneLeft, size.height),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = AccentCyan.copy(alpha = 0.55f),
                    start = Offset(laneLeft + laneWidth, 0f),
                    end = Offset(laneLeft + laneWidth, size.height),
                    strokeWidth = 1.5f
                )
                val shift = when {
                    forward -> lanePhase * 30f
                    reverse -> -lanePhase * 30f
                    else -> 0f
                }
                var y = -20f + shift
                while (y < size.height + 20f) {
                    drawRoundRect(
                        color = AccentCyan.copy(alpha = 0.75f),
                        topLeft = Offset(size.width / 2f - 2f, y),
                        size = Size(4f, 13f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    y += 30f
                }

                val carWidth = size.width * 0.075f
                val carHeight = size.height * 0.42f
                val carCenter = Offset(
                    x = size.width / 2f + when {
                        difference < -15f -> -size.width * 0.025f
                        difference > 15f -> size.width * 0.025f
                        else -> 0f
                    },
                    y = size.height / 2f + when {
                        forward -> -size.height * 0.025f
                        reverse -> size.height * 0.025f
                        else -> 0f
                    }
                )
                rotate(tilt, pivot = carCenter) {
                    val tireColor = if (isStopped) SafetyCrimson else Color(0xFF02050A)
                    val bodyColor = if (isStopped) Color(0xFF5C1224) else Color(0xFF071B28)
                    val bodyBorder = if (isStopped) SafetyCrimson else AccentCyan
                    val tireW = carWidth * 0.28f
                    val tireH = carHeight * 0.25f
                    val tirePositions = listOf(
                        Offset(carCenter.x - carWidth * 0.56f, carCenter.y - carHeight * 0.30f),
                        Offset(carCenter.x + carWidth * 0.28f, carCenter.y - carHeight * 0.30f),
                        Offset(carCenter.x - carWidth * 0.56f, carCenter.y + carHeight * 0.10f),
                        Offset(carCenter.x + carWidth * 0.28f, carCenter.y + carHeight * 0.10f)
                    )
                    tirePositions.forEach {
                        drawRoundRect(
                            color = tireColor,
                            topLeft = it,
                            size = Size(tireW, tireH),
                            cornerRadius = CornerRadius(tireW * 0.25f, tireW * 0.25f)
                        )
                        drawRoundRect(
                            color = Color(0xFF64748B).copy(alpha = 0.8f),
                            topLeft = Offset(it.x + tireW * 0.1f, it.y + tireH * 0.15f),
                            size = Size(tireW * 0.8f, tireH * 0.7f),
                            cornerRadius = CornerRadius(3f, 3f),
                            style = Stroke(width = 1f)
                        )
                    }
                    drawRoundRect(
                        color = bodyColor,
                        topLeft = Offset(carCenter.x - carWidth / 2f, carCenter.y - carHeight / 2f),
                        size = Size(carWidth, carHeight),
                        cornerRadius = CornerRadius(carWidth * 0.25f, carWidth * 0.25f)
                    )
                    drawRoundRect(
                        color = bodyBorder,
                        topLeft = Offset(carCenter.x - carWidth / 2f, carCenter.y - carHeight / 2f),
                        size = Size(carWidth, carHeight),
                        cornerRadius = CornerRadius(carWidth * 0.25f, carWidth * 0.25f),
                        style = Stroke(width = 2f)
                    )
                    drawRoundRect(
                        color = Color(0xFF0C3345),
                        topLeft = Offset(carCenter.x - carWidth * 0.34f, carCenter.y - carHeight * 0.20f),
                        size = Size(carWidth * 0.68f, carHeight * 0.34f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawRoundRect(
                        color = Color(0xFF04111D),
                        topLeft = Offset(carCenter.x - carWidth * 0.31f, carCenter.y + carHeight * 0.03f),
                        size = Size(carWidth * 0.62f, carHeight * 0.19f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(
                        color = Color(0xFF5EEBFF),
                        start = Offset(carCenter.x - carWidth * 0.23f, carCenter.y - carHeight * 0.39f),
                        end = Offset(carCenter.x + carWidth * 0.23f, carCenter.y - carHeight * 0.39f),
                        strokeWidth = 2f
                    )
                    val lamp = if (isStopped) SafetyCrimson else AccentCyan
                    drawRoundRect(
                        color = lamp,
                        topLeft = Offset(carCenter.x - carWidth * 0.38f, carCenter.y - carHeight * 0.43f),
                        size = Size(carWidth * 0.22f, carHeight * 0.07f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        color = lamp,
                        topLeft = Offset(carCenter.x + carWidth * 0.16f, carCenter.y - carHeight * 0.43f),
                        size = Size(carWidth * 0.22f, carHeight * 0.07f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawLine(
                        color = Color(0xFF7DD3FC),
                        start = Offset(carCenter.x, carCenter.y - carHeight * 0.1f),
                        end = Offset(carCenter.x, carCenter.y + carHeight * 0.1f),
                        strokeWidth = 1f
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedometerPanel(
    livePercent: Int,
    limitPercent: Int,
    gear: Int,
    left: Int,
    right: Int,
    isStopped: Boolean,
    isVi: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedLive by animateFloatAsState(
        targetValue = livePercent.toFloat(),
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "speed-value"
    )
    val animatedLimit by animateFloatAsState(
        targetValue = limitPercent.toFloat(),
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "speed-limit"
    )

    Surface(
        modifier = modifier,
        color = Color(0xFF080D16),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isStopped) SafetyCrimson.copy(alpha = 0.55f) else AccentCyan.copy(alpha = 0.24f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "ĐỒNG HỒ TỐC ĐỘ (MÔ PHỎNG)" else "Speedometer (SIMULATED)",
                    color = TextPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Limit: ${limitPercent}%  ▣ $gear",
                    color = AccentCyan,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                ) {
                    val diameter = minOf(size.width * 0.92f, size.height * 1.25f)
                    val radius = diameter / 2f
                    val center = Offset(size.width * 0.5f, size.height * 0.57f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(diameter, diameter)
                    val start = 150f
                    val sweep = 240f

                    drawArc(
                        color = Color(0xFF1E293B),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 9f)
                    )
                    drawArc(
                        color = AccentCyan.copy(alpha = 0.34f),
                        startAngle = start,
                        sweepAngle = sweep * (animatedLimit / 100f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 9f)
                    )
                    if (animatedLive > 0.2f) {
                        drawArc(
                            color = if (isStopped) SafetyCrimson else AccentCyan,
                            startAngle = start,
                            sweepAngle = sweep * (animatedLive / 100f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 5f)
                        )
                    }

                    for (step in 0..20) {
                        val pct = step * 5
                        val angle = (start + sweep * pct / 100f) * PI / 180.0
                        val major = pct % 10 == 0
                        val outer = radius * 0.92f
                        val inner = radius * if (major) 0.79f else 0.85f
                        val p1 = Offset(
                            center.x + outer * cos(angle).toFloat(),
                            center.y + outer * sin(angle).toFloat()
                        )
                        val p2 = Offset(
                            center.x + inner * cos(angle).toFloat(),
                            center.y + inner * sin(angle).toFloat()
                        )
                        drawLine(
                            color = when {
                                pct >= 80 -> StatusAmber.copy(alpha = 0.85f)
                                pct <= limitPercent -> AccentCyan
                                else -> Color(0xFF475569)
                            },
                            start = p1,
                            end = p2,
                            strokeWidth = if (major) 2f else 1f
                        )
                    }

                    val needleAngle = (start + sweep * (animatedLive / 100f)) * PI / 180.0
                    val needle = Offset(
                        center.x + radius * 0.72f * cos(needleAngle).toFloat(),
                        center.y + radius * 0.72f * sin(needleAngle).toFloat()
                    )
                    drawLine(
                        color = if (isStopped) SafetyCrimson else Color(0xFFFF244C),
                        start = center,
                        end = needle,
                        strokeWidth = 3f
                    )
                    drawCircle(Color(0xFFFF244C), radius = 5f, center = center)

                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.LTGRAY
                        textSize = radius * 0.11f
                        textAlign = Paint.Align.CENTER
                    }
                    for (pct in listOf(0, 20, 40, 60, 80, 100)) {
                        val angle = (start + sweep * pct / 100f) * PI / 180.0
                        val labelRadius = radius * 0.64f
                        val x = center.x + labelRadius * cos(angle).toFloat()
                        val y = center.y + labelRadius * sin(angle).toFloat() + paint.textSize * 0.35f
                        drawContext.canvas.nativeCanvas.drawText(pct.toString(), x, y, paint)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(start = 4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${animatedLive.roundToInt()}%",
                        color = if (isStopped) SafetyCrimson else TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Gear $gear · $limitPercent%",
                        color = AccentCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isStopped) "STOP LATCHED" else "L:$left · R:$right",
                        color = if (isStopped) SafetyCrimson else TextMuted,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun EmergencyStopButton(
    isStopped: Boolean,
    isVi: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .shadow(4.dp, RoundedCornerShape(11.dp))
            .border(1.5.dp, Color(0xFFFFA7B9), RoundedCornerShape(11.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF43F5E), Color(0xFFBE123C))
                ),
                RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isStopped) "⊗" else "✕",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = when {
                isStopped && isVi -> "ĐÃ KHÓA DỪNG KHẨN CẤP"
                isStopped -> "STOP LATCHED"
                isVi -> "DỪNG KHẨN CẤP"
                else -> "EMERGENCY STOP"
            },
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
private fun GearShifterPanel(
    activeGear: Int,
    speedPercent: Int,
    isVi: Boolean,
    onSelectGear: (Int) -> Unit,
    onShiftUp: () -> Unit,
    onShiftDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CardBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isVi) "SỐ" else "Gearbox",
                color = TextPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$speedPercent%",
                color = AccentCyan,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF05080F)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val railHeight = maxHeight
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(railHeight) {
                                detectTapGestures { offset ->
                                    val progress = (offset.y / size.height).coerceIn(0f, 1f)
                                    val gear = (4 - (progress * 3f).roundToInt()).coerceIn(1, 4)
                                    onSelectGear(gear)
                                }
                            }
                            .pointerInput(railHeight) {
                                detectDragGestures(
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val progress = (change.position.y / size.height).coerceIn(0f, 1f)
                                        val gear = (4 - (progress * 3f).roundToInt()).coerceIn(1, 4)
                                        onSelectGear(gear)
                                    }
                                )
                            },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            Modifier
                                .width(4.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF334155), RoundedCornerShape(2.dp))
                        )
                        val progress = (4 - activeGear).coerceIn(0, 3) / 3f
                        Box(
                            modifier = Modifier
                                .offset(y = (railHeight - 25.dp).coerceAtLeast(0.dp) * progress)
                                .size(width = 27.dp, height = 25.dp)
                                .background(
                                    if (activeGear == 4) StatusAmber else AccentCyan,
                                    RoundedCornerShape(7.dp)
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$activeGear",
                                color = Color(0xFF061019),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    listOf(4, 3, 2, 1).forEach { gear ->
                        val selected = gear == activeGear
                        Box(
                            modifier = Modifier
                                .size(25.dp)
                                .border(
                                    1.5.dp,
                                    if (selected) Color.White else Color(0xFF334155),
                                    RoundedCornerShape(6.dp)
                                )
                                .background(
                                    when {
                                        !selected -> Color(0xFF060911)
                                        gear == 4 -> StatusAmber
                                        else -> AccentCyan
                                    },
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectGear(gear) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$gear",
                                color = if (selected) Color(0xFF061019) else TextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "−",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable(onClick = onShiftDown)
                )
                Text(
                    text = "+",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable(onClick = onShiftUp)
                )
            }
            Text(
                text = if (isVi) "MÔ PHỎNG" else "SIMULATED",
                color = TextMuted,
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
