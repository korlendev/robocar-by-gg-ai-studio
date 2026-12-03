package com.robocar.controller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.DriveButton
import com.robocar.controller.domain.model.DriveButtonVector
import com.robocar.controller.domain.model.DriveVector
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel

@Composable
fun FourDirectionDriveControls(
    vector: DriveVector,
    isVi: Boolean,
    onVectorChange: (DriveVector) -> Unit,
    modifier: Modifier = Modifier
) {
    val pressedButtons = remember { mutableStateOf(emptySet<DriveButton>()) }
    val latestOnVectorChange = rememberUpdatedState(onVectorChange)

    val onButtonPressed: (DriveButton, Boolean) -> Unit = remember {
        { button, pressed ->
            val current = pressedButtons.value
            val updated = if (pressed) current + button else current - button
            if (updated != current) {
                pressedButtons.value = updated
                latestOnVectorChange.value(DriveButtonVector.fromPressed(updated))
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isVi) "ĐIỀU KHIỂN" else "DIRECTION",
                    color = Color(0xFFF8FAFC),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = if (vector.x == 0f && vector.y == 0f) {
                        if (isVi) "SẴN SÀNG" else "READY"
                    } else {
                        if (isVi) "ĐANG CHẠY" else "ACTIVE"
                    },
                    color = if (vector.x == 0f && vector.y == 0f) {
                        Color(0xFF64748B)
                    } else {
                        AccentCyan
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.weight(0.65f).fillMaxHeight())
                DirectionHoldButton(
                    direction = DriveButton.FORWARD,
                    symbol = "↑",
                    label = if (isVi) "TIẾN" else "FORWARD",
                    active = DriveButton.FORWARD in pressedButtons.value,
                    onPressedChange = onButtonPressed,
                    modifier = Modifier.weight(1.3f).fillMaxHeight()
                )
                Spacer(Modifier.weight(0.65f).fillMaxHeight())
            }

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                DirectionHoldButton(
                    direction = DriveButton.LEFT,
                    symbol = "←",
                    label = if (isVi) "TRÁI" else "LEFT",
                    active = DriveButton.LEFT in pressedButtons.value,
                    onPressedChange = onButtonPressed,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "4-WAY",
                        color = Color(0xFF475569),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
                DirectionHoldButton(
                    direction = DriveButton.RIGHT,
                    symbol = "→",
                    label = if (isVi) "PHẢI" else "RIGHT",
                    active = DriveButton.RIGHT in pressedButtons.value,
                    onPressedChange = onButtonPressed,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.weight(0.65f).fillMaxHeight())
                DirectionHoldButton(
                    direction = DriveButton.REVERSE,
                    symbol = "↓",
                    label = if (isVi) "LÙI" else "REVERSE",
                    active = DriveButton.REVERSE in pressedButtons.value,
                    onPressedChange = onButtonPressed,
                    modifier = Modifier.weight(1.3f).fillMaxHeight()
                )
                Spacer(Modifier.weight(0.65f).fillMaxHeight())
            }

            Text(
                text = if (isVi) {
                    "NHẤN GIỮ ĐỂ CHẠY · NHẢ TAY ĐỂ DỪNG"
                } else {
                    "HOLD TO DRIVE · RELEASE TO STOP"
                },
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF64748B),
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = 0.35.sp
            )
        }
    }
}

@Composable
private fun DirectionHoldButton(
    direction: DriveButton,
    symbol: String,
    label: String,
    active: Boolean,
    onPressedChange: (DriveButton, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (direction) {
        DriveButton.FORWARD -> AccentCyan
        DriveButton.REVERSE -> StatusAmber
        DriveButton.LEFT, DriveButton.RIGHT -> AccentIndigo
    }
    val latestOnPressedChange = rememberUpdatedState(onPressedChange)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = if (active) {
                        listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.20f))
                    } else {
                        listOf(Color(0xFF172438), Color(0xFF0B1422))
                    }
                ),
                shape = RoundedCornerShape(13.dp)
            )
            .border(
                width = if (active) 2.dp else 1.dp,
                color = accent.copy(alpha = if (active) 0.95f else 0.42f),
                shape = RoundedCornerShape(13.dp)
            )
            .pointerInput(direction) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    try {
                        latestOnPressedChange.value(direction, true)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                        }
                    } finally {
                        latestOnPressedChange.value(direction, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = symbol,
                color = if (active) Color.White else accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 22.sp
            )
            Text(
                text = label,
                color = Color(0xFFE2E8F0),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.45.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
