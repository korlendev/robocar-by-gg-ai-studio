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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.domain.model.FirmwareProtocolMode
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.viewmodel.RobocarUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onLanguageChange: (AppLanguage) -> Unit,
    onDefaultModeChange: (ControlMode) -> Unit,
    onTrimChange: (Int) -> Unit,
    onFirmwareProtocolModeChange: (FirmwareProtocolMode) -> Unit,
    onReset: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val useSideBySide = maxWidth >= 540.dp
        val canSwitchFirmwareMode = state.connectionState == com.robocar.controller.domain.model.ConnectionState.DISCONNECTED

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (useSideBySide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 900.dp)
                        .fillMaxWidth()
                        .height(244.dp)
                        .align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LanguageAndModeCard(
                        state = state,
                        isVi = isVi,
                        onLanguageChange = onLanguageChange,
                        onDefaultModeChange = onDefaultModeChange,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    TrimAndResetCard(
                        state = state,
                        isVi = isVi,
                        isMockMode = state.isMockMode || state.isRobocarV2Mode,
                        onTrimChange = onTrimChange,
                        onReset = onReset,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                LanguageAndModeCard(
                    state = state,
                    isVi = isVi,
                    onLanguageChange = onLanguageChange,
                    onDefaultModeChange = onDefaultModeChange,
                    modifier = Modifier.fillMaxWidth()
                )
                TrimAndResetCard(
                    state = state,
                    isVi = isVi,
                    isMockMode = state.isMockMode || state.isRobocarV2Mode,
                    onTrimChange = onTrimChange,
                    onReset = onReset,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FirmwareProtocolCard(
                state = state,
                isVi = isVi,
                enabled = canSwitchFirmwareMode,
                onModeChange = onFirmwareProtocolModeChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FirmwareProtocolCard(
    state: RobocarUiState,
    isVi: Boolean,
    enabled: Boolean,
    onModeChange: (FirmwareProtocolMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isV2 = state.settings.firmwareProtocolMode == FirmwareProtocolMode.ROBOCAR_V2
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = if (isVi) "Giao thức firmware" else "Firmware Protocol",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF8FAFC)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileSettingChoice(
                    label = "Legacy RC Man",
                    selected = !isV2,
                    enabled = enabled,
                    onClick = { onModeChange(FirmwareProtocolMode.LEGACY_RC_MAN) },
                    modifier = Modifier.weight(1f)
                )
                TactileSettingChoice(
                    label = "ROBOCAR v2 · P6",
                    selected = isV2,
                    enabled = enabled,
                    onClick = { onModeChange(FirmwareProtocolMode.ROBOCAR_V2) },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = when {
                    isV2 && isVi -> "Chỉ chọn ROBOCAR v2 sau khi firmware P6 tương ứng đã được cài trên Arduino. App sẽ chờ READY v2 trước khi gửi lệnh điều khiển."
                    isV2 -> "Select ROBOCAR v2 only after the matching P6 firmware is installed. The app waits for READY v2 before sending drive commands."
                    isVi -> "Mặc định an toàn tương thích firmware RC Man hiện tại: lệnh một ký tự, PWM cố định 150, không ACK hoặc watchdog."
                    else -> "Default for the existing RC Man firmware: one-character commands, fixed PWM 150, no ACK or watchdog."
                },
                fontSize = 10.sp,
                color = if (isV2) StatusAmber else Color(0xFF94A3B8)
            )
            if (!enabled) {
                Text(
                    text = if (isVi) "Ngắt kết nối Bluetooth trước khi đổi giao thức." else "Disconnect Bluetooth before changing protocol mode.",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusAmber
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
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isVi) "Cài đặt lái & Cân bằng" else "Drive & Trim Settings",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )
            }

            // Language Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isVi) "Ngôn ngữ giao diện" else "Interface Language",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFCBD5E1)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileSettingChoice(
                        label = "Tiếng Việt",
                        selected = state.settings.language == AppLanguage.VI,
                        onClick = { onLanguageChange(AppLanguage.VI) },
                        modifier = Modifier.weight(1f)
                    )
                    TactileSettingChoice(
                        label = "English",
                        selected = state.settings.language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = BorderSlate.copy(alpha = 0.85f))

            // Default Control Interface Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isVi) "Chế độ điều khiển mặc định" else "Default Control Interface",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFCBD5E1)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileSettingChoice(
                        label = if (isVi) "Nút tách đôi" else "Split Pads",
                        selected = state.settings.defaultControlMode == ControlMode.SPLIT_PADS,
                        onClick = { onDefaultModeChange(ControlMode.SPLIT_PADS) },
                        modifier = Modifier.weight(1f)
                    )
                    TactileSettingChoice(
                        label = if (isVi) "Cần gạt đôi" else "Split Sticks",
                        selected = state.settings.defaultControlMode == ControlMode.SPLIT_STICKS,
                        onClick = { onDefaultModeChange(ControlMode.SPLIT_STICKS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrimAndResetCard(
    state: RobocarUiState,
    isVi: Boolean,
    isMockMode: Boolean,
    onTrimChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trim = state.settings.trimOffset
    val trimStatusText = when {
        trim == 0 -> if (isVi) "0 (Cân bằng)" else "0 (Centered)"
        trim > 0 -> if (isVi) "+$trim (Lệch Trái)" else "+$trim (Left Bias)"
        else -> if (isVi) "$trim (Lệch Phải)" else "$trim (Right Bias)"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, BorderSlate.copy(alpha = 0.9f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Cân chỉnh lệch Trái / Phải (Trim)" else "Left / Right Software Trim",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF1F5F9)
                    )
                    Text(
                        text = trimStatusText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )
                }

                Slider(
                    value = trim.toFloat(),
                    onValueChange = { onTrimChange(it.roundToInt()) },
                    enabled = isMockMode,
                    valueRange = -30f..30f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentCyan,
                        activeTrackColor = AccentCyan,
                        inactiveTrackColor = Color(0xFF1E293B)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Trim Trái (-30%)" else "Trim Left (-30%)",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = if (isVi) "Đưa về 0" else "Center Trim",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(enabled = isMockMode) { onTrimChange(0) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Text(
                        text = if (isVi) "Trim Phải (+30%)" else "Trim Right (+30%)",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Text(
                    text = if (isVi) {
                        "Bù trừ sự chênh lệch tốc độ giữa bánh trái và bánh phải giúp xe đi thẳng."
                    } else {
                        "Balances differential left/right motor wheel speed asymmetry so the car tracks straight."
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (!isMockMode) {
                    Text(
                        text = if (isVi) {
                            "Firmware legacy cố định PWM 150; Trim chỉ có tác dụng trong mô phỏng."
                        } else {
                            "Legacy firmware is fixed at PWM 150; trim applies to simulation only."
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = BorderSlate.copy(alpha = 0.85f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Phát triển bởi KorlenDev · v1.0" else "Dev by KorlenDev · v1.0",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF151D2B),
                        border = BorderStroke(1.5.dp, Color(0xFF334155)),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onReset)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isVi) "Khôi phục mặc định" else "Reset Preferences",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileSettingChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) AccentCyan.copy(alpha = 0.18f) else Color(0xFF070A10),
        animationSpec = tween(durationMillis = 220),
        label = "settingChoiceBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) AccentCyan else Color(0xFF1E293B),
        animationSpec = tween(durationMillis = 220),
        label = "settingChoiceBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color(0xFFA5F3FC) else Color(0xFF94A3B8),
        animationSpec = tween(durationMillis = 220),
        label = "settingChoiceText"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor, RoundedCornerShape(10.dp))
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}
