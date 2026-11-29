package com.robocar.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.LogCategory
import com.robocar.controller.domain.model.LogEntry
import com.robocar.controller.protocol.LegacyFirmwareReference
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.AccentIndigo
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.StatusEmerald
import com.robocar.controller.ui.theme.SurfaceElevated
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ActivityLogScreen(
    state: RobocarUiState,
    modifier: Modifier = Modifier,
    onClearLogs: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI
    var selectedCategory by remember { mutableStateOf<LogCategory?>(null) }
    val filteredLogs = remember(state.logs, selectedCategory) {
        if (selectedCategory == null) state.logs
        else state.logs.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isVi) "Nhật ký hoạt động" else "Activity Log",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    if (state.isMockMode) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StatusAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "MOCK MODE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${filteredLogs.size}/${state.logs.size}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                OutlinedButton(
                    onClick = onClearLogs,
                    enabled = state.logs.isNotEmpty(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SafetyCrimson
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isVi) " Xóa nhật ký" else " Clear Log",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Category Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text(if (isVi) "Tất cả" else "All", fontSize = 11.sp) }
            )
            LogCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = {
                        selectedCategory = if (selectedCategory == category) null else category
                    },
                    label = { Text(category.name, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
                )
            }
        }

        if (filteredLogs.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfacePanel,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = if (isVi) {
                            "Chưa có sự kiện nào trong mục này."
                        } else {
                            "No activity log entries to display."
                        },
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredLogs, key = { it.id }) { entry ->
                    ActivityLogRow(entry = entry)
                }
            }
        }

        // Compact P4 Protocol & Legacy Reference Strip (kept out of Settings so Settings remains 2 cards)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transport: ${state.diagnostics.transportName} · ${state.diagnostics.protocolLabel}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentCyan
                    )
                    Text(
                        text = if (state.isMockMode) "NO REAL TX" else "LIVE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusAmber
                    )
                }
                Text(
                    text = when {
                        state.isMockMode -> if (isVi) {
                            "Legacy .ino reference: F/B/L/R/I/G/J/H/S · 9600 baud · PWM cố định 150. Draft v1 không tương thích firmware legacy."
                        } else {
                            LegacyFirmwareReference.SUMMARY
                        }
                        state.isRobocarV2Mode -> if (isVi) {
                            "ROBOCAR Protocol v2: rb2 frames · READY/ACK/PONG · heartbeat · watchdog firmware 1250 ms. Không có telemetry cảm biến."
                        } else {
                            "ROBOCAR Protocol v2: rb2 frames · READY/ACK/PONG · heartbeat · 1250 ms firmware watchdog. No sensor telemetry."
                        }
                        else -> if (isVi) {
                            "Legacy Adapter đang hoạt động: F/B/L/R/I/G/J/H/S · 9600 baud · PWM cố định 150. Không ACK, telemetry hoặc watchdog."
                        } else {
                            "Legacy Adapter active: F/B/L/R/I/G/J/H/S · 9600 baud · fixed PWM 150. No ACK, telemetry or watchdog."
                        }
                    },
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1)
                )
                if (state.isLegacyLiveMode) {
                    Text(
                        text = if (isVi) {
                            "Cảnh báo: firmware Legacy không có watchdog; mất Bluetooth có thể giữ lệnh motor cuối. S chỉ dừng logic, không thay thế ngắt nguồn vật lý."
                        } else {
                            "Warning: legacy firmware has no watchdog; Bluetooth loss may leave the last command latched. S is logic stop, not a physical power cutoff."
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusAmber
                    )
                } else if (state.isRobocarV2Mode) {
                    Text(
                        text = if (isVi) {
                            "P6 có watchdog 1250 ms khi mất frame hợp lệ. STOP vẫn là lệnh phần mềm, không thay thế ngắt nguồn vật lý."
                        } else {
                            "P6 firmware watchdog stops outputs after 1250 ms without valid frames. STOP remains software control, not a physical power cutoff."
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityLogRow(entry: LogEntry) {
    val style = categoryVisualStyle(entry.category)
    val timeText = remember(entry.timestampMs) {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(entry.timestampMs))
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, style.accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = style.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, style.accent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = entry.category.name,
                        tint = style.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = entry.category.name,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.accent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.summary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF1F5F9)
                )
                if (!entry.detail.isNullOrBlank()) {
                    Text(
                        text = entry.detail,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Text(
                text = timeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Color(0xFF64748B)
            )
        }
    }
}

private data class CategoryStyle(
    val accent: Color,
    val icon: ImageVector
)

private fun categoryVisualStyle(category: LogCategory): CategoryStyle = when (category) {
    LogCategory.LINK -> CategoryStyle(AccentCyan, Icons.Default.Bluetooth)
    LogCategory.COMMAND -> CategoryStyle(AccentIndigo, Icons.Default.Tune)
    LogCategory.PROTOCOL -> CategoryStyle(StatusEmerald, Icons.Default.Terminal)
    LogCategory.SAFETY -> CategoryStyle(StatusAmber, Icons.Default.Security)
    LogCategory.ERROR -> CategoryStyle(SafetyCrimson, Icons.Default.ErrorOutline)
}
