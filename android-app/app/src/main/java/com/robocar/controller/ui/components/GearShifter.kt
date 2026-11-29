package com.robocar.controller.ui.components

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import kotlin.math.roundToInt

private val GEAR_DESC = listOf(4, 3, 2, 1)

private fun gearToProgress(gear: Int): Float = ((4 - gear.coerceIn(1, 4)) / 4f)

private fun progressToGear(progress: Float): Int {
    val clamped = progress.coerceIn(0f, 1f)
    val percent = (1f - clamped) * 100f
    return when {
        percent <= 37.5f -> 1
        percent <= 62.5f -> 2
        percent <= 87.5f -> 3
        else -> 4
    }
}

@Composable
fun GearShifter(
    activeGear: Int,
    gearSpeeds: Map<Int, Int>,
    isVi: Boolean,
    onSelectGear: (Int) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var draggingProgress by remember { mutableStateOf<Float?>(null) }
    var activeGearState by remember { mutableStateOf(activeGear) }
    activeGearState = activeGear

    val targetProgress = if (enabled) draggingProgress ?: gearToProgress(activeGear) else gearToProgress(activeGear)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (draggingProgress != null) {
            snap()
        } else {
            spring(dampingRatio = 0.9f, stiffness = 420f)
        },
        label = "gearLeverProgress"
    )

    val fillRatio = (1f - animatedProgress).coerceIn(0f, 1f)
    val isSportGear = enabled && activeGear == 4
    val activeLimit = gearSpeeds[activeGear] ?: (activeGear * 25)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Compact Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isVi) "Hộp số" else "Gearbox",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF1F5F9),
                    maxLines = 1
                )
                Text(
                    text = if (enabled) "$activeLimit%" else "PWM 150",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSportGear) StatusAmber else AccentCyan
                )
            }

            // Calibrated 0..100% Vertical Drag Rail + Enclosed Square Gear Boxes (4, 3, 2, 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val trackPaddingV = 14.dp
                // Left: Draggable Gear Lever Rail
                BoxWithConstraints(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF05080F))
                        .border(1.5.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(vertical = trackPaddingV)
                        .pointerInput(enabled) {
                            if (enabled) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    fun dispatch(posY: Float) {
                                        val p = (posY / h).coerceIn(0f, 1f)
                                        draggingProgress = p
                                        val nextGear = progressToGear(p)
                                        if (nextGear != activeGearState) onSelectGear(nextGear)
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
                                        draggingProgress = null
                                    }
                                }
                            }
                        }
                ) {
                    val density = LocalDensity.current
                    val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val knobHeightDp = 22.dp
                    val knobHalfPx = with(density) { knobHeightDp.toPx() / 2f }

                    // Central Shift Track
                    Box(
                        modifier = Modifier
                            .width(9.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFF0A101C))
                            .border(1.dp, Color(0xFF1E293B), CircleShape)
                    ) {
                        // Active bottom-up power fill from 0% base up to knob
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(fillRatio)
                                .background(
                                    color = if (isSportGear) {
                                        StatusAmber.copy(alpha = 0.78f)
                                    } else {
                                        AccentCyan.copy(alpha = 0.78f)
                                    }
                                )
                        )
                    }

                    // Calibrated Quarter Notches (100, 75, 50, 25, 0%)
                    listOf(0f, 0.25f, 0.50f, 0.75f, 1f).forEachIndexed { idx, p ->
                        val gearForNotch = 4 - idx
                        val isNotchActive = gearForNotch == activeGear
                        val notchColor = when {
                            idx == 4 -> Color(0xFF1E293B)
                            isNotchActive && gearForNotch == 4 -> StatusAmber
                            isNotchActive -> AccentCyan
                            else -> Color(0xFF334155)
                        }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(0, (p * trackHeightPx).roundToInt())
                                }
                                .width(if (idx == 4) 16.dp else 22.dp)
                                .height(2.dp)
                                .background(notchColor, CircleShape)
                        )
                    }

                    // Tactile 3D Shifter Knob
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(0, (animatedProgress * trackHeightPx - knobHalfPx).roundToInt())
                            }
                            .size(width = 30.dp, height = knobHeightDp)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = if (!enabled) {
                                        listOf(Color(0xFF64748B), Color(0xFF334155))
                                    } else if (isSportGear) {
                                        listOf(Color(0xFFFBBF24), Color(0xFFD97706))
                                    } else {
                                        listOf(Color(0xFF22D3EE), Color(0xFF0891B2))
                                    }
                                ),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (!enabled) Color(0xFF94A3B8) else if (isSportGear) Color(0xFFFDE68A) else Color(0xFF67E8F9),
                                shape = RoundedCornerShape(7.dp)
                            )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (enabled) "$activeGear" else "—",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF06080D),
                                lineHeight = 10.sp
                            )
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(1.5.dp)
                                    .background(Color(0xFF06080D).copy(alpha = 0.55f), CircleShape)
                            )
                        }
                    }
                }

                // Right: Enclosed Square Gear Boxes (4, 3, 2, 1) aligned at 100/75/50/25% + 0% at base
                BoxWithConstraints(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight()
                        .padding(vertical = trackPaddingV)
                ) {
                    val density = LocalDensity.current
                    val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val boxSizeDp = 24.dp
                    val boxHalfPx = with(density) { boxSizeDp.toPx() / 2f }

                    GEAR_DESC.forEach { gearNum ->
                        val p = gearToProgress(gearNum)
                        val isSelected = enabled && activeGear == gearNum
                        val accent = if (!enabled) Color(0xFF334155) else if (gearNum == 4) StatusAmber else AccentCyan
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) accent else Color(0xFF060911),
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (isSelected) {
                                    if (gearNum == 4) Color(0xFFFDE68A) else Color(0xFF67E8F9)
                                } else {
                                    Color(0xFF334155)
                                }
                            ),
                            modifier = Modifier
                                .offset {
                                    IntOffset(0, (p * trackHeightPx - boxHalfPx).roundToInt())
                                }
                                .size(boxSizeDp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = enabled) { onSelectGear(gearNum) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$gearNum",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (isSelected) Color(0xFF06080D) else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }

                    // 0% Base Label aligned to bottom notch
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset {
                                IntOffset(0, (trackHeightPx - with(density) { 6.dp.toPx() }).roundToInt())
                            }
                            .width(boxSizeDp)
                    ) {
                        Text(
                            text = if (enabled) "0%" else "FIX",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }
    }
}
