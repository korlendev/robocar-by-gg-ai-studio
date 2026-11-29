package com.robocar.controller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.theme.StatusEmerald
import com.robocar.controller.ui.theme.SurfaceElevated
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDeviceSheet(
    state: RobocarUiState,
    onDismiss: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfacePanel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (state.isMockMode) {
                        if (isVi) "Thiết bị Demo (MOCK MODE)" else "Demo Device Picker (MOCK MODE)"
                    } else {
                        "Bluetooth Classic (SPP)"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )
            }
            Text(
                text = if (state.isMockMode) {
                    if (isVi) {
                        "Chế độ mô phỏng: Không kết nối HC-05 thật và không yêu cầu quyền Bluetooth."
                    } else {
                        "Mock Mode active: Demo targets only — no real HC-05 hardware or Bluetooth permission used."
                    }
                } else {
                    "Select a paired HC-05 module"
                },
                fontSize = 12.sp,
                color = if (state.isMockMode) StatusAmber else Color(0xFF94A3B8)
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.pairedDevices, key = { it.address }) { device ->
                    val isActive = state.connectionState == ConnectionState.CONNECTED &&
                        state.connectedDevice?.address == device.address
                    Surface(
                        shape = RoundedCornerShape(14.dp),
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
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = device.name,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF1F5F9)
                                    )
                                    if (device.isDemo || state.isMockMode) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = StatusAmber.copy(alpha = 0.16f),
                                            border = BorderStroke(
                                                1.dp,
                                                StatusAmber.copy(alpha = 0.6f)
                                            )
                                        ) {
                                            Text(
                                                text = "DEMO",
                                                fontSize = 9.sp,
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
                                        "${device.address} · Simulated demo only"
                                    } else {
                                        device.address
                                    },
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF94A3B8)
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
                                        if (state.isMockMode) {
                                            if (isVi) "Dừng mô phỏng" else "End Sim"
                                        } else {
                                            "Disconnect"
                                        }
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onConnect(device.address) },
                                    enabled = state.connectionState != ConnectionState.CONNECTING,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AccentCyan,
                                        contentColor = Color(0xFF06080D)
                                    )
                                ) {
                                    Text(
                                        if (state.isMockMode) {
                                            if (isVi) "Mô phỏng" else "Simulate"
                                        } else {
                                            "Connect"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
