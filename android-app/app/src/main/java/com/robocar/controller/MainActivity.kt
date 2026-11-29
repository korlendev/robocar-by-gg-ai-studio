package com.robocar.controller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.robocar.controller.bluetooth.BluetoothTransport
import com.robocar.controller.bluetooth.MockBluetoothTransport
import com.robocar.controller.domain.model.AppLanguage
import com.robocar.controller.domain.model.ConnectionState
import com.robocar.controller.domain.model.ControlMode
import com.robocar.controller.ui.components.BluetoothDeviceSheet
import com.robocar.controller.ui.screens.ActivityLogScreen
import com.robocar.controller.ui.screens.DashboardScreen
import com.robocar.controller.ui.screens.SettingsScreen
import com.robocar.controller.ui.theme.AccentCyan
import com.robocar.controller.ui.theme.BgCanvas
import com.robocar.controller.ui.theme.BorderSlate
import com.robocar.controller.ui.theme.RobocarTheme
import com.robocar.controller.ui.theme.SafetyCrimson
import com.robocar.controller.ui.theme.StatusAmber
import com.robocar.controller.ui.viewmodel.RobocarUiState
import com.robocar.controller.ui.viewmodel.RobocarViewModel

private enum class RobocarRoute {
    CONTROL, SETTINGS, LOGS
}

class MainActivity : ComponentActivity() {

    // P4 Mock Mode: keep MockBluetoothTransport active; do NOT activate AndroidClassicBluetoothTransport.
    private val transport: BluetoothTransport by lazy { MockBluetoothTransport() }

    private val viewModel: RobocarViewModel by viewModels {
        RobocarViewModel.Factory(transport)
    }

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) viewModel.refreshPairedDevices()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!transport.isMock) ensureBluetoothPermissions()

        setContent {
            RobocarTheme {
                RobocarAppShell(
                    viewModel = viewModel,
                    onRequestPermissions = {
                        if (!transport.isMock) ensureBluetoothPermissions()
                    }
                )
            }
        }
    }

    private fun ensureBluetoothPermissions() {
        if (transport.isMock) return
        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.BLUETOOTH)
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) bluetoothPermissionLauncher.launch(missing.toTypedArray())
    }
}

@Composable
private fun RobocarAppShell(
    viewModel: RobocarViewModel,
    onRequestPermissions: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var route by remember { mutableStateOf(RobocarRoute.CONTROL) }
    var showBtSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        RobocarTopBar(
            state = state,
            route = route,
            onSelectRoute = { route = it },
            onSelectMode = viewModel::selectControlMode,
            onOpenLogs = { route = RobocarRoute.LOGS },
            onOpenBluetooth = {
                if (!state.isMockMode) onRequestPermissions()
                viewModel.refreshPairedDevices()
                showBtSheet = true
            }
        )

        when (route) {
            RobocarRoute.CONTROL -> DashboardScreen(
                state = state,
                modifier = Modifier.weight(1f),
                onSelectMode = viewModel::selectControlMode,
                onThrottleChange = viewModel::setThrottleAxis,
                onSteeringChange = viewModel::setSteeringAxis,
                onSelectGear = viewModel::selectGear,
                onShiftUp = viewModel::shiftUp,
                onShiftDown = viewModel::shiftDown,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onOpenBluetooth = {
                    if (!state.isMockMode) onRequestPermissions()
                    viewModel.refreshPairedDevices()
                    showBtSheet = true
                }
            )
            RobocarRoute.SETTINGS -> SettingsScreen(
                state = state,
                modifier = Modifier.weight(1f),
                onLanguageChange = viewModel::updateLanguage,
                onDefaultModeChange = viewModel::updateDefaultControlMode,
                onTrimChange = viewModel::updateTrimOffset,
                onReset = viewModel::resetSettings
            )
            RobocarRoute.LOGS -> ActivityLogScreen(
                state = state,
                modifier = Modifier.weight(1f),
                onClearLogs = viewModel::clearLogs
            )
        }
    }

    if (showBtSheet) {
        BluetoothDeviceSheet(
            state = state,
            onDismiss = { showBtSheet = false },
            onConnect = { address ->
                viewModel.connect(address)
                showBtSheet = false
            },
            onDisconnect = { viewModel.disconnect() }
        )
    }
}

/**
 * Native Compose port of the AI Studio TopBar:
 * branding and Control/Settings navigation stay on the top edge in landscape,
 * while Logs remains available through the small history action.
 */
@Composable
private fun RobocarTopBar(
    state: RobocarUiState,
    route: RobocarRoute,
    onSelectRoute: (RobocarRoute) -> Unit,
    onSelectMode: (ControlMode) -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBluetooth: () -> Unit
) {
    val isVi = state.settings.language == AppLanguage.VI
    val connected = state.connectionState == ConnectionState.CONNECTED
    val selectedMode = state.controlMode

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(Color(0xFF06080D))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ROBOCAR",
                    color = Color(0xFFF8FAFC),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Controller",
                    color = AccentCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HeaderTag(
                    text = "v1.0",
                    color = AccentCyan,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }

            HeaderTag(
                text = "MOCK MODE",
                color = StatusAmber
            )

            Spacer(Modifier.weight(1f))

            if (route == RobocarRoute.LOGS) {
                HeaderNavItem(
                    text = if (isVi) "Quay lại" else "Back",
                    selected = false,
                    onClick = { onSelectRoute(RobocarRoute.CONTROL) }
                )
                Text(
                    text = if (isVi) "Nhật ký hoạt động" else "Activity Log",
                    color = Color(0xFFE2E8F0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                HeaderNavItem(
                    text = if (isVi) "Điều khiển" else "Control",
                    selected = route == RobocarRoute.CONTROL,
                    onClick = { onSelectRoute(RobocarRoute.CONTROL) }
                )
                HeaderNavItem(
                    text = if (isVi) "Cài đặt" else "Settings",
                    selected = route == RobocarRoute.SETTINGS,
                    onClick = { onSelectRoute(RobocarRoute.SETTINGS) }
                )

                if (route == RobocarRoute.CONTROL) {
                    Spacer(Modifier.width(4.dp))
                    ModeSegment(
                        selected = selectedMode == ControlMode.SPLIT_PADS,
                        first = true,
                        label = if (isVi) "Nút" else "Split Pads",
                        onClick = { onSelectMode(ControlMode.SPLIT_PADS) }
                    )
                    ModeSegment(
                        selected = selectedMode == ControlMode.SPLIT_STICKS,
                        first = false,
                        label = if (isVi) "Cần" else "Split Sticks",
                        onClick = { onSelectMode(ControlMode.SPLIT_STICKS) }
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLogs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = if (isVi) "Nhật ký" else "Activity log",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(16.dp)
                )
            }

            HeaderTag(
                text = when {
                    connected -> if (state.isMockMode) "MOCK SIM" else "BT ON"
                    else -> "MOCK IDLE"
                },
                color = if (connected) Color(0xFF10F5A0) else SafetyCrimson,
                filled = true
            )

            Box(
                modifier = Modifier
                    .height(30.dp)
                    .border(
                        width = 1.dp,
                        color = AccentCyan.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .background(AccentCyan, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenBluetooth)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        connected -> if (isVi) "Thiết bị Demo" else "Demo Linked"
                        else -> if (isVi) "Kết nối Demo" else "Demo BT"
                    },
                    color = Color(0xFF061019),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AccentCyan.copy(alpha = 0.16f))
        )
    }
}

@Composable
private fun HeaderTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Box(
        modifier = modifier
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .background(
                if (filled) color.copy(alpha = 0.13f) else Color.Transparent,
                RoundedCornerShape(4.dp)
            )
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
private fun HeaderNavItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp)
            .width(58.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFFBAF7FF) else Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) AccentCyan else Color.Transparent)
        )
    }
}

@Composable
private fun ModeSegment(
    selected: Boolean,
    first: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .border(
                1.dp,
                if (selected) AccentCyan else BorderSlate,
                RoundedCornerShape(
                    topStart = if (first) 6.dp else 2.dp,
                    bottomStart = if (first) 6.dp else 2.dp,
                    topEnd = if (first) 2.dp else 6.dp,
                    bottomEnd = if (first) 2.dp else 6.dp
                )
            )
            .background(
                if (selected) AccentCyan else Color(0xFF070A10),
                RoundedCornerShape(
                    topStart = if (first) 6.dp else 2.dp,
                    bottomStart = if (first) 6.dp else 2.dp,
                    topEnd = if (first) 2.dp else 6.dp,
                    bottomEnd = if (first) 2.dp else 6.dp
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF061019) else Color(0xFF94A3B8),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
