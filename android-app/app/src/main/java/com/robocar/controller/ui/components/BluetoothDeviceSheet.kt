package com.robocar.controller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.bluetooth.ConnectionPolicy
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.StatusEmerald
import com.robocar.controller.ui.theme.SurfaceElevated
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState

@Composable
fun BluetoothDeviceSheet(
    state: RobocarUiState,
    onDismiss: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfacePanel,
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(min = 320.dp, max = 540.dp)
                    .heightIn(max = 480.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (state.isMockMode) {
                                    if (isVi) "Thiết bị Demo" else "Demo Devices"
                                } else {
                                    "Bluetooth Classic (SPP)"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC)
                            )
                            Text(
                                text = if (state.isMockMode) {
                                    if (isVi) {
                                        "Chế độ mô phỏng · Không kết nối HC-05 thật."
                                    } else {
                                        "Mock mode · No real HC-05 hardware connection."
                                    }
                                } else {
                                    if (isVi) "Thiết bị Bluetooth đã ghép đôi" else "Paired Bluetooth devices"
                                },
                                fontSize = 11.sp,
                                color = if (state.isMockMode) StatusAmber else Color(0xFF94A3B8)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isVi) "Đóng" else "Close",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    if (state.pairedDevices.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isVi) "Không tìm thấy thiết bị đã ghép đôi." else "No paired devices found.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.pairedDevices, key = { it.address }) { device ->
                                val isActive = ConnectionPolicy.isCurrentDevice(
                                    state = state.connectionState,
                                    activeAddress = state.connectedDevice?.address,
                                    candidateAddress = device.address
                                )
                                val canConnect = ConnectionPolicy.canStartConnection(state.connectionState)

                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) StatusEmerald.copy(alpha = 0.5f) else BorderSlate
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = device.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFF1F5F9),
                                                    maxLines = 1
                                                )
                                                if (device.isDemo || state.isMockMode) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = StatusAmber.copy(alpha = 0.16f),
                                                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.6f))
                                                    ) {
                                                        Text(
                                                            text = "DEMO",
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = FontFamily.Monospace,
                                                            color = StatusAmber,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (device.isDemo || state.isMockMode) {
                                                    "${device.address} · Simulated"
                                                } else {
                                                    device.address
                                                },
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = Color(0xFF94A3B8),
                                                maxLines = 1
                                            )
                                        }

                                        if (isActive) {
                                            OutlinedButton(
                                                onClick = onDisconnect,
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = SafetyCrimson
                                                )
                                            ) {
                                                Text(
                                                    when {
                                                        state.connectionState == ConnectionState.CONNECTING ->
                                                            if (isVi) "Hủy kết nối" else "Cancel"
                                                        state.isMockMode -> if (isVi) "Dừng" else "Stop"
                                                        isVi -> "Ngắt"
                                                        else -> "Disconnect"
                                                    },
                                                    fontSize = 11.sp
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = { onConnect(device.address) },
                                                enabled = canConnect,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AccentCyan,
                                                    contentColor = Color(0xFF06080D)
                                                )
                                            ) {
                                                Text(
                                                    when {
                                                        state.connectionState == ConnectionState.CONNECTING ->
                                                            if (isVi) "Đang kết nối" else "Connecting"
                                                        state.connectionState == ConnectionState.CONNECTED ->
                                                            if (isVi) "Ngắt kết nối trước" else "Disconnect first"
                                                        state.isMockMode -> if (isVi) "Chạy thử" else "Demo"
                                                        isVi -> "Kết nối"
                                                        else -> "Connect"
                                                    },
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
