package com.robocar.controller.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.DriveVector
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun UnifiedDriveJoystick(
    vector: DriveVector,
    isVi: Boolean,
    onVectorChange: (DriveVector) -> Unit,
    modifier: Modifier = Modifier
) {
    val throttlePercent = (vector.y * 100f).toInt()
    val steeringPercent = (vector.x * 100f).toInt()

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isVi) "ĐIỀU KHIỂN" else "DRIVE",
                    color = Color(0xFFF8FAFC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Y:$throttlePercent%  X:$steeringPercent%",
                    color = if (vector.x != 0f || vector.y != 0f) AccentCyan else Color(0xFF64748B),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val padSize = minOf(maxWidth, maxHeight) * 0.94f
                Box(
                    modifier = Modifier
                        .size(padSize)
                        .clip(CircleShape)
                        .background(Color(0xFF070B12), CircleShape)
                        .border(2.dp, AccentIndigo.copy(alpha = 0.42f), CircleShape)
                        .pointerInput(onVectorChange) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                fun dispatch(position: Offset) {
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val maxTravel = min(size.width, size.height) * 0.34f
                                    if (maxTravel <= 0f) return

                                    var dx = position.x - centerX
                                    var dy = centerY - position.y
                                    val distance = hypot(dx, dy)
                                    if (distance > maxTravel) {
                                        val scale = maxTravel / distance
                                        dx *= scale
                                        dy *= scale
                                    }
                                    onVectorChange(
                                        DriveVector(
                                            x = (dx / maxTravel).coerceIn(-1f, 1f),
                                            y = (dy / maxTravel).coerceIn(-1f, 1f)
                                        )
                                    )
                                }

                                try {
                                    dispatch(down.position)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        change.consume()
                                        dispatch(change.position)
                                    }
                                } finally {
                                    // Neutral always wins, including cancellation or leaving the screen.
                                    onVectorChange(DriveVector())
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = min(size.width, size.height) * 0.43f
                        val travel = radius * 0.79f
                        drawCircle(Color(0xFF111C2C), radius, center)
                        drawCircle(AccentIndigo.copy(alpha = 0.45f), radius * 0.68f, center, style = Stroke(2.dp.toPx()))
                        drawCircle(Color(0xFF26364B), radius * 0.34f, center, style = Stroke(1.dp.toPx()))
                        drawLine(Color(0xFF334155), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1.dp.toPx())
                        drawLine(Color(0xFF334155), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1.dp.toPx())

                        val knob = Offset(center.x + vector.x * travel, center.y - vector.y * travel)
                        if (vector.x != 0f || vector.y != 0f) {
                            drawLine(
                                color = if (vector.y < -0.05f) StatusAmber else AccentCyan,
                                start = center,
                                end = knob,
                                strokeWidth = 5.dp.toPx()
                            )
                        }
                        drawCircle(
                            color = if (vector.y < -0.05f) Color(0xFF3A2B19) else Color(0xFF153247),
                            radius = radius * 0.23f,
                            center = knob
                        )
                        drawCircle(
                            color = if (vector.y < -0.05f) StatusAmber else AccentCyan,
                            radius = radius * 0.23f,
                            center = knob,
                            style = Stroke(3.dp.toPx())
                        )
                        drawCircle(Color.White.copy(alpha = 0.82f), radius * 0.035f, knob)
                    }

                    Box(Modifier.fillMaxSize().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
                        Text(if (isVi) "TIẾN" else "FWD", color = AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.fillMaxSize().padding(bottom = 8.dp), contentAlignment = Alignment.BottomCenter) {
                        Text(if (isVi) "LÙI" else "REV", color = StatusAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.fillMaxSize().padding(start = 8.dp), contentAlignment = Alignment.CenterStart) {
                        Text(if (isVi) "TRÁI" else "L", color = Color(0xFFA5B4FC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.fillMaxSize().padding(end = 8.dp), contentAlignment = Alignment.CenterEnd) {
                        Text(if (isVi) "PHẢI" else "R", color = Color(0xFFA5B4FC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
