package com.robocar.controller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.robocar.controller.bluetooth.AndroidClassicBluetoothTransport
import com.robocar.controller.bluetooth.BluetoothTransport
import com.robocar.controller.ui.components.BluetoothDeviceSheet
import com.robocar.controller.ui.components.RobocarTopBar
import com.robocar.controller.ui.screens.ActivityLogScreen
import com.robocar.controller.ui.screens.DashboardScreen
import com.robocar.controller.ui.screens.SettingsScreen
import com.robocar.controller.ui.theme.BgCanvas
import com.robocar.controller.ui.theme.RobocarTheme
import com.robocar.controller.ui.viewmodel.RobocarViewModel

enum class RobocarRoute(val label: String) {
    CONTROL("Control"),
    LOGS("Logs"),
    SETTINGS("Settings")
}

class MainActivity : ComponentActivity() {

    // P5 live mode: connect only to an already-paired HC-05 after explicit user selection.
    private val transport: BluetoothTransport by lazy {
        AndroidClassicBluetoothTransport(applicationContext)
    }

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
        hideSystemBars()
        // Ask for Bluetooth permission only after the user opens the device picker.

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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        // Legacy firmware has no disconnect watchdog; request logic STOP before leaving the app.
        viewModel.triggerEmergencyStop()
        super.onPause()
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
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
    var route by remember { mutableStateOf(RobocarRoute.CONTROL) }
    var showBtSheet by remember { mutableStateOf(false) }

    val openBluetoothDialog = {
        if (!state.isMockMode) {
            onRequestPermissions()
        }
        viewModel.refreshPairedDevices()
        showBtSheet = true
    }

    Scaffold(
        containerColor = BgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            RobocarTopBar(
                state = state,
                activeRoute = route,
                onSelectRoute = { route = it },
                onSelectControlMode = viewModel::selectControlMode,
                onOpenBluetooth = openBluetoothDialog
            )
        }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                fadeIn(animationSpec = tween(180)) togetherWith
                    fadeOut(animationSpec = tween(140))
            },
            label = "robocarScreenTransition"
        ) { targetRoute ->
            when (targetRoute) {
                RobocarRoute.CONTROL -> DashboardScreen(
                    state = state,
                    modifier = contentModifier,
                    onThrottleChange = viewModel::setThrottleAxis,
                    onSteeringChange = viewModel::setSteeringAxis,
                    onSelectGear = viewModel::selectGear,
                    onEmergencyStop = viewModel::triggerEmergencyStop
                )
                RobocarRoute.LOGS -> ActivityLogScreen(
                    state = state,
                    modifier = contentModifier,
                    onClearLogs = viewModel::clearLogs
                )
                RobocarRoute.SETTINGS -> SettingsScreen(
                    state = state,
                    modifier = contentModifier,
                    onLanguageChange = viewModel::updateLanguage,
                    onDefaultModeChange = viewModel::updateDefaultControlMode,
                    onTrimChange = viewModel::updateTrimOffset,
                    onFirmwareProtocolModeChange = viewModel::updateFirmwareProtocolMode,
                    onReset = viewModel::resetSettings
                )
            }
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
