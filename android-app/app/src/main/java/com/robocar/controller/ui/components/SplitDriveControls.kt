package com.robocar.controller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ThrottleDeck(
    mode: ControlMode,
    throttleY: Float,
    isVi: Boolean,
    onThrottleChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isForward = throttleY > 0.05f
    val isReverse = throttleY < -0.05f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "Tiến / Lùi" else "Throttle",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF8FAFC)
                )
                Text(
                    text = "${(throttleY * 100f).roundToInt()}%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isForward -> AccentCyan
                        isReverse -> StatusAmber
                        else -> Color(0xFF64748B)
                    }
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp)
            ) {
                if (mode == ControlMode.SPLIT_PADS) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TactileDrivePad(
                            label = if (isVi) "TIẾN" else "FORWARD",
                            active = isForward,
                            topColor = Color(0xFF132136),
                            bottomColor = Color(0xFF0C1422),
                            activeTop = AccentCyan.copy(alpha = 0.35f),
                            activeBottom = AccentCyan.copy(alpha = 0.14f),
                            borderColor = if (isForward) Color(0xFF67E8F9) else AccentCyan.copy(alpha = 0.38f),
                            ledgeColor = Color(0xFF0E7490),
                            onPress = { onThrottleChange(1f) },
                            onRelease = { onThrottleChange(0f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            ForwardThrusterVector(active = isForward)
                        }

                        TactileDrivePad(
                            label = if (isVi) "LÙI" else "REVERSE",
                            active = isReverse,
                            topColor = Color(0xFF1A1A26),
                            bottomColor = Color(0xFF10121B),
                            activeTop = StatusAmber.copy(alpha = 0.35f),
                            activeBottom = StatusAmber.copy(alpha = 0.14f),
                            borderColor = if (isReverse) Color(0xFFFCD34D) else StatusAmber.copy(alpha = 0.34f),
                            ledgeColor = Color(0xFF92400E),
                            onPress = { onThrottleChange(-1f) },
                            onRelease = { onThrottleChange(0f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            ReverseThrusterVector(active = isReverse)
                        }
                    }
                } else {
                    VerticalThrottleStick(
                        throttleY = throttleY,
                        forwardLabel = if (isVi) "TIẾN" else "FORWARD",
                        reverseLabel = if (isVi) "LÙI" else "REVERSE",
                        onThrottleChange = onThrottleChange,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun SteeringDeck(
    mode: ControlMode,
    steeringX: Float,
    isVi: Boolean,
    onSteeringChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLeft = steeringX < -0.05f
    val isRight = steeringX > 0.05f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isVi) "Rẽ Trái / Phải" else "Steering",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF8FAFC)
                )
                val pct = (steeringX * 100f).roundToInt()
                Text(
                    text = if (pct > 0) "+$pct%" else "$pct%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLeft || isRight) Color(0xFFA5B4FC) else Color(0xFF64748B)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp)
            ) {
                if (mode == ControlMode.SPLIT_PADS) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TactileDrivePad(
                            label = if (isVi) "TRÁI" else "LEFT",
                            active = isLeft,
                            topColor = Color(0xFF151D33),
                            bottomColor = Color(0xFF0D1322),
                            activeTop = AccentIndigo.copy(alpha = 0.42f),
                            activeBottom = AccentIndigo.copy(alpha = 0.18f),
                            borderColor = if (isLeft) Color(0xFFA5B4FC) else AccentIndigo.copy(alpha = 0.38f),
                            ledgeColor = Color(0xFF3730A3),
                            onPress = { onSteeringChange(-1f) },
                            onRelease = { onSteeringChange(0f) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            TurnLeftVector(active = isLeft)
                        }

                        TactileDrivePad(
                            label = if (isVi) "PHẢI" else "RIGHT",
                            active = isRight,
                            topColor = Color(0xFF151D33),
                            bottomColor = Color(0xFF0D1322),
                            activeTop = AccentIndigo.copy(alpha = 0.42f),
                            activeBottom = AccentIndigo.copy(alpha = 0.18f),
                            borderColor = if (isRight) Color(0xFFA5B4FC) else AccentIndigo.copy(alpha = 0.38f),
                            ledgeColor = Color(0xFF3730A3),
                            onPress = { onSteeringChange(1f) },
                            onRelease = { onSteeringChange(0f) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            TurnRightVector(active = isRight)
                        }
                    }
                } else {
                    HorizontalSteeringStick(
                        steeringX = steeringX,
                        leftLabel = if (isVi) "TRÁI" else "LEFT",
                        rightLabel = if (isVi) "PHẢI" else "RIGHT",
                        onSteeringChange = onSteeringChange,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalThrottleStick(
    throttleY: Float,
    forwardLabel: String,
    reverseLabel: String,
    onThrottleChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = forwardLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF67E8F9)
        )

        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(64.dp)
                .weight(1f)
                .clip(CircleShape)
                .background(Color(0xFF070B12))
                .border(2.dp, AccentCyan.copy(alpha = 0.38f), CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val knobHalfPx = 22.dp.toPx()
                        val halfTravel = ((size.height / 2f) - knobHalfPx).coerceAtLeast(16f)
                        fun dispatch(posY: Float) {
                            val center = size.height / 2f
                            val normalized = ((center - posY) / halfTravel).coerceIn(-1f, 1f)
                            onThrottleChange(normalized)
                        }
                        dispatch(down.position.y)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                dispatch(change.position.y)
                            }
                        } finally {
                            onThrottleChange(0f)
                        }
                    }
                }
        ) {
            val density = LocalDensity.current
            val heightPx = with(density) { maxHeight.toPx() }
            val knobHeightPx = with(density) { 42.dp.toPx() }
            val halfTravelPx = ((heightPx / 2f) - knobHeightPx / 2f - with(density) { 6.dp.toPx() }).coerceAtLeast(12f)
            val offsetY = (-throttleY * halfTravelPx).roundToInt()

            // Center neutral line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(1.dp)
                    .background(Color(0xFF334155))
            )

            // Active proportional power trace from center
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                if (abs(throttleY) > 0.02f) {
                    val barLen = abs(throttleY) * halfTravelPx
                    val topY = if (throttleY > 0f) cy - barLen else cy
                    drawRoundRect(
                        color = if (throttleY > 0f) AccentCyan else StatusAmber,
                        topLeft = Offset(cx - 5f, topY),
                        size = Size(10f, barLen),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }
            }

            // Draggable Pill Knob
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(0, offsetY) }
                    .size(width = 52.dp, height = 40.dp)
                    .background(
                        color = if (abs(throttleY) > 0.05f) Color(0xFF16324A) else Color(0xFF142033),
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = if (throttleY < -0.05f) StatusAmber else AccentCyan.copy(alpha = 0.75f),
                        shape = CircleShape
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 4.dp)
                        .background(
                            color = if (throttleY < -0.05f) Color(0xFFFCD34D) else Color(0xFF67E8F9),
                            shape = CircleShape
                        )
                )
            }
        }

        Text(
            text = reverseLabel,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFCD34D)
        )
    }
}

@Composable
private fun HorizontalSteeringStick(
    steeringX: Float,
    leftLabel: String,
    rightLabel: String,
    onSteeringChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(CircleShape)
                .background(Color(0xFF070B12))
                .border(2.dp, AccentIndigo.copy(alpha = 0.38f), CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val knobHalfPx = 22.dp.toPx()
                        val halfTravel = ((size.width / 2f) - knobHalfPx).coerceAtLeast(16f)
                        fun dispatch(posX: Float) {
                            val center = size.width / 2f
                            val normalized = ((posX - center) / halfTravel).coerceIn(-1f, 1f)
                            onSteeringChange(normalized)
                        }
                        dispatch(down.position.x)
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                dispatch(change.position.x)
                            }
                        } finally {
                            onSteeringChange(0f)
                        }
                    }
                }
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val knobWidthPx = with(density) { 40.dp.toPx() }
            val halfTravelPx = ((widthPx / 2f) - knobWidthPx / 2f - with(density) { 6.dp.toPx() }).coerceAtLeast(12f)
            val offsetX = (steeringX * halfTravelPx).roundToInt()

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 10.dp)
                    .width(1.dp)
                    .background(Color(0xFF334155))
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                if (abs(steeringX) > 0.02f) {
                    val barLen = abs(steeringX) * halfTravelPx
                    val leftX = if (steeringX < 0f) cx - barLen else cx
                    drawRoundRect(
                        color = AccentIndigo,
                        topLeft = Offset(leftX, cy - 5f),
                        size = Size(barLen, 10f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(offsetX, 0) }
                    .size(width = 40.dp, height = 48.dp)
                    .background(
                        color = if (abs(steeringX) > 0.05f) AccentIndigo.copy(alpha = 0.35f) else Color(0xFF151E33),
                        shape = CircleShape
                    )
                    .border(
                        width = 2.dp,
                        color = if (abs(steeringX) > 0.05f) Color(0xFFA5B4FC) else AccentIndigo.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 20.dp)
                        .background(Color(0xFFA5B4FC), CircleShape)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFA5B4FC)
            )
            Text(
                text = rightLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFA5B4FC)
            )
        }
    }
}

@Composable
private fun TactileDrivePad(
    label: String,
    active: Boolean,
    topColor: Color,
    bottomColor: Color,
    activeTop: Color,
    activeBottom: Color,
    borderColor: Color,
    ledgeColor: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val pressOffsetY by animateDpAsState(
        targetValue = if (active) 2.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 720f),
        label = "drivePadPress"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onPress()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                        }
                    } finally {
                        onRelease()
                    }
                }
            }
    ) {
        // 3D Bottom Ledge
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .background(ledgeColor.copy(alpha = if (active) 0.4f else 0.72f), RoundedCornerShape(12.dp))
        )
        // Tactile Face
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (active) 1.dp else 3.dp)
                .offset(y = pressOffsetY)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (active) listOf(activeTop, activeBottom) else listOf(topColor, bottomColor)
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(2.dp, borderColor, RoundedCornerShape(12.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                icon()
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (active) Color.White else Color(0xFFE2E8F0)
                )
            }
        }
    }
}

@Composable
private fun ForwardThrusterVector(active: Boolean) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val lower = Path().apply {
            moveTo(w * 0.21f, h * 0.71f)
            lineTo(w * 0.50f, h * 0.40f)
            lineTo(w * 0.79f, h * 0.71f)
        }
        val upper = Path().apply {
            moveTo(w * 0.25f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.19f)
            lineTo(w * 0.75f, h * 0.46f)
        }
        drawPath(
            path = lower,
            color = if (active) Color(0xFF67F3FF) else Color(0xFF22D3EE).copy(alpha = 0.62f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = upper,
            color = if (active) Color.White else AccentCyan,
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = if (active) Color(0xFF67F3FF) else Color(0xFF0891B2),
            start = Offset(w * 0.50f, h * 0.67f),
            end = Offset(w * 0.50f, h * 0.88f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ReverseThrusterVector(active: Boolean) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = if (active) Color(0xFFFDE68A) else Color(0xFFB45309),
            start = Offset(w * 0.50f, h * 0.12f),
            end = Offset(w * 0.50f, h * 0.33f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
        val upper = Path().apply {
            moveTo(w * 0.21f, h * 0.29f)
            lineTo(w * 0.50f, h * 0.60f)
            lineTo(w * 0.79f, h * 0.29f)
        }
        val lower = Path().apply {
            moveTo(w * 0.25f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.81f)
            lineTo(w * 0.75f, h * 0.54f)
        }
        drawPath(
            path = upper,
            color = if (active) Color(0xFFFDE68A) else Color(0xFFF59E0B).copy(alpha = 0.65f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = lower,
            color = if (active) Color.White else Color(0xFFFBBF24),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun TurnLeftVector(active: Boolean) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val curve = Path().apply {
            moveTo(w * 0.75f, h * 0.77f)
            cubicTo(w * 0.75f, h * 0.50f, w * 0.58f, h * 0.40f, w * 0.29f, h * 0.40f)
        }
        val head = Path().apply {
            moveTo(w * 0.46f, h * 0.21f)
            lineTo(w * 0.23f, h * 0.40f)
            lineTo(w * 0.46f, h * 0.58f)
        }
        val trail = Path().apply {
            moveTo(w * 0.67f, h * 0.27f)
            lineTo(w * 0.52f, h * 0.40f)
            lineTo(w * 0.67f, h * 0.52f)
        }
        drawPath(
            path = curve,
            color = if (active) Color(0xFFC7D2FE) else Color(0xFF6366F1),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        )
        drawPath(
            path = head,
            color = if (active) Color.White else Color(0xFFA5B4FC),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = trail,
            color = if (active) Color(0xFFA5B4FC) else Color(0xFF6366F1).copy(alpha = 0.55f),
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun TurnRightVector(active: Boolean) {
    Canvas(modifier = Modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val curve = Path().apply {
            moveTo(w * 0.25f, h * 0.77f)
            cubicTo(w * 0.25f, h * 0.50f, w * 0.42f, h * 0.40f, w * 0.71f, h * 0.40f)
        }
        val head = Path().apply {
            moveTo(w * 0.54f, h * 0.21f)
            lineTo(w * 0.77f, h * 0.40f)
            lineTo(w * 0.54f, h * 0.58f)
        }
        val trail = Path().apply {
            moveTo(w * 0.33f, h * 0.27f)
            lineTo(w * 0.48f, h * 0.40f)
            lineTo(w * 0.33f, h * 0.52f)
        }
        drawPath(
            path = curve,
            color = if (active) Color(0xFFC7D2FE) else Color(0xFF6366F1),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        )
        drawPath(
            path = head,
            color = if (active) Color.White else Color(0xFFA5B4FC),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = trail,
            color = if (active) Color(0xFFA5B4FC) else Color(0xFF6366F1).copy(alpha = 0.55f),
            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
