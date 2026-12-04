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
import androidx.compose.material3.Switch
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
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onLanguageChange: (AppLanguage) -> Unit,
    onTrimChange: (Int) -> Unit,
    onObstacleSafetyChange: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val useSideBySide = maxWidth >= 540.dp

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
                    LanguageSettingsCard(
                        state = state,
                        isVi = isVi,
                        onLanguageChange = onLanguageChange,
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
                LanguageSettingsCard(
                    state = state,
                    isVi = isVi,
                    onLanguageChange = onLanguageChange,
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

            ObstacleSafetySettingsCard(
                state = state,
                isVi = isVi,
                onEnabledChange = onObstacleSafetyChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LanguageSettingsCard(
    state: RobocarUiState,
    isVi: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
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


        }
    }
}

@Composable
private fun ObstacleSafetySettingsCard(
    state: RobocarUiState,
    isVi: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = state.connectionState == ConnectionState.CONNECTED
    val canToggle = state.isMockMode || !connected || state.isObstacleSafetySupported
    val description = when {
        connected && !state.isObstacleSafetySupported ->
            if (isVi) "Firmware đang kết nối chưa hỗ trợ chế độ khóa va chạm. Hãy cập nhật firmware P6." else "Connected firmware does not support the obstacle interlock. Update P6 firmware."
        !state.isBuzzerSupported && !state.isMockMode ->
            if (isVi) "Tắt: chỉ đo khoảng cách. Bật: khóa tiến ở ≤25 cm, nhả ở ≥30 cm. Còi hiện chưa hoạt động vì firmware đang tắt ngõ ra buzzer." else "Off: distance display only. On: block forward at ≤25 cm and release at ≥30 cm. Audible alerts are unavailable because this firmware keeps the buzzer output disabled."
        else ->
            if (isVi) "Tắt: chỉ hiển thị khoảng cách. Bật: khóa tiến khi vật cản ≤25 cm và nhả khóa ở ≥30 cm." else "Off: distance display only. On: block forward at ≤25 cm and release at ≥30 cm."
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfacePanel,
        border = BorderStroke(1.dp, if (state.settings.obstacleSafetyEnabled) AccentCyan.copy(alpha = 0.55f) else BorderSlate.copy(alpha = 0.9f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (isVi) "Tự động khóa cảm biến va chạm" else "Automatic obstacle interlock",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = if (connected && !state.isObstacleSafetySupported) Color(0xFFFBBF24) else Color(0xFF94A3B8)
                )
                Text(
                    text = if (state.settings.obstacleSafetyEnabled) {
                        if (isVi) "ĐANG BẬT" else "ENABLED"
                    } else {
                        if (isVi) "ĐANG TẮT · MẶC ĐỊNH" else "OFF · DEFAULT"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.settings.obstacleSafetyEnabled) AccentCyan else Color(0xFF94A3B8)
                )
            }
            Switch(
                checked = state.settings.obstacleSafetyEnabled,
                onCheckedChange = onEnabledChange,
                enabled = canToggle
            )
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
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = BorderSlate.copy(alpha = 0.85f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Phát triển bởi KorlenDev · v0.8.1" else "Dev by KorlenDev · v0.8.1",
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
