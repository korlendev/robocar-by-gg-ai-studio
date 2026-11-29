package com.robocar.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onLanguageChange: (AppLanguage) -> Unit,
    onDefaultModeChange: (ControlMode) -> Unit,
    onTrimChange: (Int) -> Unit,
    onReset: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF06080D))
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        val horizontalCards = maxWidth >= 620.dp
        if (horizontalCards) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LanguageAndModeCard(
                    state = state,
                    isVi = isVi,
                    onLanguageChange = onLanguageChange,
                    onDefaultModeChange = onDefaultModeChange,
                    modifier = Modifier.weight(1f)
                )
                TrimCard(
                    state = state,
                    isVi = isVi,
                    onTrimChange = onTrimChange,
                    onReset = onReset,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LanguageAndModeCard(
                    state = state,
                    isVi = isVi,
                    onLanguageChange = onLanguageChange,
                    onDefaultModeChange = onDefaultModeChange,
                    modifier = Modifier.weight(1f)
                )
                TrimCard(
                    state = state,
                    isVi = isVi,
                    onTrimChange = onTrimChange,
                    onReset = onReset,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LanguageAndModeCard(
    state: RobocarUiState,
    isVi: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onDefaultModeChange: (ControlMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0C111A),
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isVi) "Cài đặt điều khiển" else "Drive & Trim Settings",
                color = Color(0xFFF8FAFC),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (isVi) "Ngôn ngữ giao diện" else "Interface Language",
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceButton(
                    text = "Tiếng Việt",
                    selected = state.settings.language == AppLanguage.VI,
                    modifier = Modifier.weight(1f),
                    onClick = { onLanguageChange(AppLanguage.VI) }
                )
                ChoiceButton(
                    text = "English",
                    selected = state.settings.language == AppLanguage.EN,
                    modifier = Modifier.weight(1f),
                    onClick = { onLanguageChange(AppLanguage.EN) }
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderSlate.copy(alpha = 0.8f))
            )

            Text(
                text = if (isVi) "Giao diện điều khiển mặc định" else "Default Control Interface",
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceButton(
                    text = if (isVi) "Nút tách đôi" else "Split Pads",
                    selected = state.settings.defaultControlMode == ControlMode.SPLIT_PADS,
                    modifier = Modifier.weight(1f),
                    onClick = { onDefaultModeChange(ControlMode.SPLIT_PADS) }
                )
                ChoiceButton(
                    text = if (isVi) "Cần gạt đôi" else "Split Sticks",
                    selected = state.settings.defaultControlMode == ControlMode.SPLIT_STICKS,
                    modifier = Modifier.weight(1f),
                    onClick = { onDefaultModeChange(ControlMode.SPLIT_STICKS) }
                )
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun TrimCard(
    state: RobocarUiState,
    isVi: Boolean,
    onTrimChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trim = state.settings.trimOffset
    val trimValue = when {
        trim == 0 -> if (isVi) "0 (Cân bằng)" else "0 (Balanced)"
        trim > 0 -> "+$trim"
        else -> trim.toString()
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0C111A),
        border = BorderStroke(1.dp, BorderSlate.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isVi) "Cân chỉnh Trái / Phải" else "Left / Right Software Trim",
                    color = Color(0xFFF1F5F9),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = trimValue,
                    color = AccentCyan,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Slider(
                value = trim.toFloat(),
                onValueChange = { onTrimChange(it.roundToInt()) },
                valueRange = -30f..30f,
                colors = SliderDefaults.colors(
                    thumbColor = AccentCyan,
                    activeTrackColor = AccentCyan,
                    inactiveTrackColor = Color(0xFF1E293B),
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Trim Left (-30%)", color = Color(0xFF64748B), fontSize = 9.sp)
                Text(
                    text = if (isVi) "Cân giữa" else "Center Trim",
                    color = AccentCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onTrimChange(0) }
                )
                Text("Trim Right (+30%)", color = Color(0xFF64748B), fontSize = 9.sp)
            }

            Text(
                text = if (isVi) {
                    "Điều chỉnh cân bằng PWM giữa hai cụm động cơ để bù sai lệch cơ khí."
                } else {
                    "Adjusts software PWM balance between Left and Right motor groups to compensate for mechanical drift."
                },
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(Modifier.weight(1f))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderSlate.copy(alpha = 0.8f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Dev by KorlenDev · v1.0",
                    color = AccentCyan,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .border(1.dp, BorderSlate, RoundedCornerShape(9.dp))
                        .background(Color(0xFF151D2B), RoundedCornerShape(9.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (isVi) "Khôi phục" else "Reset Preferences",
                        color = Color(0xFFE2E8F0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) AccentCyan else BorderSlate,
                shape = RoundedCornerShape(10.dp)
            )
            .background(
                if (selected) AccentCyan.copy(alpha = 0.17f) else Color(0xFF070A10),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFFBAF7FF) else Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
