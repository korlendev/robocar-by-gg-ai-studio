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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.robocar.controller.bluetooth.BluetoothTransport
import com.robocar.controller.bluetooth.MockBluetoothTransport
import com.robocar.controller.ui.components.BluetoothDeviceSheet
import com.robocar.controller.ui.screens.ActivityLogScreen
import com.robocar.controller.ui.screens.DashboardScreen
import com.robocar.controller.ui.screens.SettingsScreen
import com.robocar.controller.ui.theme.BgCanvas
import com.robocar.controller.ui.theme.RobocarTheme
import com.robocar.controller.ui.theme.SurfacePanel
import com.robocar.controller.ui.viewmodel.RobocarViewModel

enum class RobocarRoute(val label: String) {
    CONTROL("Control"),
    LOGS("Logs"),
    SETTINGS("Settings")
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
        if (results.values.all { it }) {
            viewModel.refreshPairedDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!transport.isMock) {
            ensureBluetoothPermissions()
        }

        setContent {
            RobocarTheme {
                RobocarAppShell(
                    viewModel = viewModel,
                    onRequestPermissions = {
                        if (!transport.isMock) {
                            ensureBluetoothPermissions()
                        }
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
        if (missing.isNotEmpty()) {
            bluetoothPermissionLauncher.launch(missing.toTypedArray())
        }
    }
}

@Composable
private fun RobocarAppShell(
    viewModel: RobocarViewModel,
    onRequestPermissions: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isVi = state.settings.language == com.robocar.controller.domain.model.AppLanguage.VI
    var route by remember { mutableStateOf(RobocarRoute.CONTROL) }
    var showBtSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BgCanvas,
        bottomBar = {
            NavigationBar(containerColor = SurfacePanel) {
                NavigationBarItem(
                    selected = route == RobocarRoute.CONTROL,
                    onClick = { route = RobocarRoute.CONTROL },
                    icon = { Icon(Icons.Default.Gamepad, contentDescription = null) },
                    label = { Text(if (isVi) "Điều khiển" else RobocarRoute.CONTROL.label) }
                )
                NavigationBarItem(
                    selected = route == RobocarRoute.LOGS,
                    onClick = { route = RobocarRoute.LOGS },
                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                    label = { Text(if (isVi) "Nhật ký" else RobocarRoute.LOGS.label) }
                )
                NavigationBarItem(
                    selected = route == RobocarRoute.SETTINGS,
                    onClick = { route = RobocarRoute.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(if (isVi) "Cài đặt" else RobocarRoute.SETTINGS.label) }
                )
            }
        }
    ) { padding ->
        when (route) {
            RobocarRoute.CONTROL -> DashboardScreen(
                state = state,
                modifier = Modifier.padding(padding),
                onSelectMode = viewModel::selectControlMode,
                onThrottleChange = viewModel::setThrottleAxis,
                onSteeringChange = viewModel::setSteeringAxis,
                onSelectGear = viewModel::selectGear,
                onShiftUp = viewModel::shiftUp,
                onShiftDown = viewModel::shiftDown,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onOpenBluetooth = {
                    if (!state.isMockMode) {
                        onRequestPermissions()
                    }
                    viewModel.refreshPairedDevices()
                    showBtSheet = true
                }
            )
            RobocarRoute.LOGS -> ActivityLogScreen(
                state = state,
                modifier = Modifier.padding(padding),
                onClearLogs = viewModel::clearLogs
            )
            RobocarRoute.SETTINGS -> SettingsScreen(
                state = state,
                modifier = Modifier.padding(padding),
                onLanguageChange = viewModel::updateLanguage,
                onDefaultModeChange = viewModel::updateDefaultControlMode,
                onTrimChange = viewModel::updateTrimOffset,
                onReset = viewModel::resetSettings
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
