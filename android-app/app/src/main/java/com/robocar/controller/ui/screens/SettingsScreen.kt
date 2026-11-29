package com.robocar.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.protocol.LegacyFirmwareReference
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVi) "Cài đặt lái & Cân bằng" else "Drive & Trim Settings",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )

                Text(
                    text = if (isVi) "Ngôn ngữ giao diện" else "Interface Language",
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }

                Text(
                    text = if (isVi) "Chế độ điều khiển mặc định" else "Default Control Interface",
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.settings.defaultControlMode == ControlMode.SPLIT_PADS,
                        onClick = { onDefaultModeChange(ControlMode.SPLIT_PADS) },
                        label = { Text(if (isVi) "Nút tách đôi" else "Split Pads") }
                    )
                    FilterChip(
                        selected = state.settings.defaultControlMode == ControlMode.SPLIT_STICKS,
                        onClick = { onDefaultModeChange(ControlMode.SPLIT_STICKS) },
                        label = { Text(if (isVi) "Cần gạt đôi" else "Split Sticks") }
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, BorderSlate),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isVi) {
                        "Cân chỉnh lệch Trái / Phải (Trim): ${state.settings.trimOffset}%"
                    } else {
                        "Left / Right Software Trim: ${state.settings.trimOffset}%"
                    },
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFE2E8F0)
                )
                Slider(
                    value = state.settings.trimOffset.toFloat(),
                    onValueChange = { onTrimChange(it.toInt()) },
                    valueRange = -30f..30f
                )

                Text(
                    text = if (isVi) "Phát triển bởi KorlenDev · v1.0" else "Dev by KorlenDev · v1.0",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = AccentCyan
                )

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isVi) "Khôi phục mặc định" else "Reset Preferences")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isVi) "Giao thức & Tương thích Legacy (P4)" else "Protocol & Legacy Compatibility (P4)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF8FAFC)
                    )
                    if (state.isMockMode) {
                        Text(
                            text = "MOCK MODE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = StatusAmber
                        )
                    }
                }
                Text(
                    text = "Transport: ${state.diagnostics.transportName}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF94A3B8)
                )
                Text(
                    text = "Draft Codec: ${state.diagnostics.protocolLabel}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = AccentCyan
                )
                Text(
                    text = if (isVi) {
                        "Lưu ý Legacy .ino: Firmware cũ dùng ký tự F/B/L/R/I/G/J/H/S ở 9600 baud, tốc độ cố định PWM ${LegacyFirmwareReference.FIXED_PWM_DUTY}. Giao thức Draft v1 chưa tương thích firmware legacy và hiện không gửi lệnh xuống phần cứng thật."
                    } else {
                        "Legacy .ino note: Existing firmware uses F/B/L/R/I/G/J/H/S at 9600 baud with speed fixed at PWM ${LegacyFirmwareReference.FIXED_PWM_DUTY}. Draft v1 protocol is NOT compatible with legacy firmware; no hardware commands are transmitted in Mock Mode."
                    },
                    fontSize = 12.sp,
                    color = Color(0xFFCBD5E1)
                )
            }
        }
    }
}
