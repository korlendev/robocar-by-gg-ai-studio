package com.robocar.controller.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.LogCategory
import com.robocar.controller.domain.model.LogEntry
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
    var showDiagnostics by remember { mutableStateOf(false) }
    val filteredLogs = remember(state.logs, selectedCategory) {
        if (selectedCategory == null) state.logs
        else state.logs.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filteredLogs, key = { it.id }) { entry ->
                    ActivityLogRow(entry = entry)
                }
            }
        }

        // Keep diagnostics available without permanently consuming the log viewport.
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfacePanel,
            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDiagnostics = !showDiagnostics }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        color = AccentCyan,
                        maxLines = 1
                    )
                    Text(
                        text = if (showDiagnostics) {
                            if (isVi) "Thu gọn ▲" else "Less ▲"
                        } else {
                            if (isVi) "Chi tiết ▼" else "Details ▼"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = StatusAmber
                    )
                }
                if (showDiagnostics) {
                    Text(
                        text = if (state.isMockMode) {
                            if (isVi) {
                                "Mô phỏng ROBOCAR Protocol v2: frame rb2, READY/ACK/PONG và watchdog 1250 ms. Không gửi lệnh tới phần cứng."
                            } else {
                                "ROBOCAR Protocol v2 simulation: rb2 frames, READY/ACK/PONG and 1250 ms watchdog. No hardware transmission."
                            }
                        } else {
                            if (isVi) {
                                "ROBOCAR Protocol v2: rb2 frames · READY/ACK/PONG · heartbeat 350 ms · watchdog firmware 850 ms · timeout app 1700 ms. Telemetry theo capability."
                            } else {
                                "ROBOCAR Protocol v2: rb2 frames · READY/ACK/PONG · 350 ms heartbeat · 850 ms firmware watchdog · 1700 ms app timeout. Telemetry follows capabilities."
                            }
                        },
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    if (state.isRobocarV2Mode || state.isMockMode) {
                        Text(
                            text = if (isVi) {
                                "P6 dừng hai đầu ra motor sau 850 ms không nhận frame hợp lệ. App khóa lái sau 1700 ms mất ACK/PONG. STOP không thay thế ngắt nguồn vật lý."
                            } else {
                                "P6 firmware stops both motor outputs after 850 ms without a valid frame. The app locks drive after 1700 ms without ACK/PONG. STOP is not a physical power cutoff."
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusAmber
                        )
                    }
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
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = style.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, style.accent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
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

            var expanded by remember(entry.id) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { expanded = !expanded }
            ) {
                Text(
                    text = entry.summary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF1F5F9),
                    maxLines = if (expanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry.detail.isNullOrBlank()) {
                    Text(
                        text = entry.detail,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF94A3B8),
                        maxLines = if (expanded) 8 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = timeText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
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
