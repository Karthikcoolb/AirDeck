package com.airdeck.remote

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.airdeck.remote.hid.HidKeyCodes
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.service.HidConnectionService
import com.airdeck.remote.transport.BluetoothHidTransport
import com.airdeck.remote.transport.ConnectionState
import com.airdeck.remote.ui.AirDeckViewModel
import com.airdeck.remote.ui.RemoteTab
import com.airdeck.remote.ui.screens.AboutSheet
import com.airdeck.remote.ui.screens.AirMouseScreen
import com.airdeck.remote.ui.screens.ConnectScreen
import com.airdeck.remote.ui.screens.KeyboardScreen
import com.airdeck.remote.ui.screens.MediaScreen
import com.airdeck.remote.ui.screens.SettingsSheet
import com.airdeck.remote.ui.screens.TrackpadScreen
import com.airdeck.remote.ui.theme.AirDeckColors
import com.airdeck.remote.ui.theme.AirDeckTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AirDeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        viewModel.initializeTransport()

        setContent {
            AirDeckTheme {
                val settings by viewModel.settings.collectAsState()
                val activeTransport by viewModel.activeTransport.collectAsState()
                val connectionState by viewModel.connectionState.collectAsState()
                val targets by viewModel.targets.collectAsState()
                val ledState by viewModel.ledState.collectAsState()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val showSettings by viewModel.showSettings.collectAsState()
                val showAbout by viewModel.showAbout.collectAsState()
                val isDragLocked by viewModel.isDragLocked.collectAsState()
                val modifiers by viewModel.modifiers.collectAsState()
                val isAirMouseActive by viewModel.isAirMouseActive.collectAsState()
                val isCalibrating by viewModel.isCalibrating.collectAsState()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.onBluetoothPermissionsChanged()
                }

                val discoverableLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshTargets()
                }

                fun requestBtPermissions() {
                    val perms = buildList {
                        addAll(BluetoothHidTransport.requiredRuntimePermissions())
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    if (perms.isNotEmpty()) {
                        permissionLauncher.launch(perms.toTypedArray())
                    } else {
                        viewModel.onBluetoothPermissionsChanged()
                    }
                }

                fun makeDiscoverable() {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                        putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                    }
                    try {
                        discoverableLauncher.launch(intent)
                    } catch (_: Exception) {
                        startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                }

                // Request runtime Bluetooth permissions on first launch if missing
                LaunchedEffect(Unit) {
                    if (connectionState is ConnectionState.PermissionRequired) {
                        requestBtPermissions()
                    }
                }

                // Keep foreground service running only while connected
                LaunchedEffect(connectionState) {
                    when (val state = connectionState) {
                        is ConnectionState.Connected -> {
                            HidConnectionService.start(this@MainActivity, state.deviceName)
                        }
                        else -> {
                            HidConnectionService.stop(this@MainActivity)
                        }
                    }
                }

                // Keep screen awake while actively connected if user enabled the setting
                val keepAwake = settings.keepScreenAwake && connectionState.isConnected
                DisposableEffect(keepAwake) {
                    if (keepAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                Scaffold(
                    containerColor = AirDeckColors.Background,
                    topBar = {
                        AirDeckTopBar(
                            connectionState = connectionState,
                            targetOs = settings.targetOs,
                            onStatusClick = { viewModel.selectTab(RemoteTab.CONNECT) },
                            onToggleOs = {
                                val entries = TargetOs.entries
                                val next = entries[(settings.targetOs.ordinal + 1) % entries.size]
                                viewModel.selectTargetOs(next)
                            },
                            onOpenSettings = { viewModel.setSettingsVisible(true) }
                        )
                    },
                    bottomBar = {
                        AirDeckBottomNav(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            RemoteTab.TRACKPAD -> TrackpadScreen(
                                settings = settings,
                                isConnected = connectionState.isConnected,
                                isDragLocked = isDragLocked,
                                onMoveCursor = viewModel::moveCursor,
                                onScroll = viewModel::scroll,
                                onClickLeft = viewModel::clickLeft,
                                onClickRight = viewModel::clickRight,
                                onClickMiddle = viewModel::clickMiddle,
                                onSetButtonPressed = viewModel::setButtonPressed,
                                onToggleDragLock = viewModel::toggleDragLock,
                                onOpenKeyboard = { viewModel.selectTab(RemoteTab.KEYBOARD) },
                                onPressEsc = { viewModel.pressKey(HidKeyCodes.KEY_ESC) },
                                onOpenConnect = { viewModel.selectTab(RemoteTab.CONNECT) }
                            )

                            RemoteTab.AIR -> AirMouseScreen(
                                settings = settings,
                                isConnected = connectionState.isConnected,
                                gyroSupported = viewModel.gyroSupported,
                                isAirMouseActive = isAirMouseActive,
                                isCalibrating = isCalibrating,
                                onSetAirMouseActive = viewModel::setAirMouseActive,
                                onCalibrate = viewModel::calibrateAirMouse,
                                onClickLeft = viewModel::clickLeft,
                                onClickRight = viewModel::clickRight,
                                onScroll = { v -> viewModel.scroll(v, 0) },
                                onPressKey = viewModel::pressKey,
                                onSendMediaKey = viewModel::sendMediaKey,
                                onOpenConnect = { viewModel.selectTab(RemoteTab.CONNECT) }
                            )

                            RemoteTab.KEYBOARD -> KeyboardScreen(
                                settings = settings,
                                modifiers = modifiers,
                                ledState = ledState,
                                onCycleModifier = viewModel::cycleModifier,
                                onClearModifiers = viewModel::clearModifiers,
                                onPressKey = viewModel::pressKey,
                                onPressShortcut = viewModel::pressShortcut,
                                onSendLiveChar = viewModel::sendLiveChar,
                                onSendTextBatch = viewModel::sendTextBatch
                            )

                            RemoteTab.MEDIA -> MediaScreen(
                                settings = settings,
                                onSendMediaKey = viewModel::sendMediaKey,
                                onPressKey = viewModel::pressKey
                            )

                            RemoteTab.CONNECT -> ConnectScreen(
                                activeKind = activeTransport.kind,
                                connectionState = connectionState,
                                targets = targets,
                                targetOs = settings.targetOs,
                                onSelectTransport = viewModel::selectTransport,
                                onRequestPermissions = ::requestBtPermissions,
                                onMakeDiscoverable = ::makeDiscoverable,
                                onOpenBluetoothSettings = {
                                    startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                },
                                onRefreshTargets = viewModel::refreshTargets,
                                onConnect = viewModel::connect,
                                onDisconnect = viewModel::disconnect
                            )
                        }
                    }
                }

                if (showSettings) {
                    SettingsSheet(
                        settings = settings,
                        onSelectOs = viewModel::selectTargetOs,
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenAbout = {
                            viewModel.setSettingsVisible(false)
                            viewModel.setAboutVisible(true)
                        },
                        onDismiss = { viewModel.setSettingsVisible(false) }
                    )
                }

                if (showAbout) {
                    AboutSheet(
                        onDismiss = { viewModel.setAboutVisible(false) }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}

@Composable
private fun AirDeckTopBar(
    connectionState: ConnectionState,
    targetOs: TargetOs,
    onStatusClick: () -> Unit,
    onToggleOs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val dotColor = when (connectionState) {
        is ConnectionState.Connected -> AirDeckColors.Success
        is ConnectionState.Connecting, ConnectionState.Initializing -> AirDeckColors.Warning
        is ConnectionState.Error, is ConnectionState.Unavailable -> AirDeckColors.Danger
        else -> AirDeckColors.TextMuted
    }
    val statusLabel = when (connectionState) {
        is ConnectionState.Connected -> connectionState.deviceName
        is ConnectionState.Connecting -> "Connecting…"
        ConnectionState.Ready -> "Not connected"
        is ConnectionState.PermissionRequired -> "Allow BT"
        is ConnectionState.Unavailable -> "BT Off"
        else -> "Connect PC"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AirDeckColors.Background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "AirDeck",
            color = AirDeckColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )

        Spacer(modifier = Modifier.weight(1f))

        // Compact live connection status pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(AirDeckColors.SurfaceElevated)
                .border(1.dp, AirDeckColors.Border, CircleShape)
                .clickable { onStatusClick() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = statusLabel,
                color = AirDeckColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }

        // Quick Windows / macOS / Android TV toggle pill
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(AirDeckColors.PrimaryContainer)
                .border(1.dp, AirDeckColors.Primary.copy(alpha = 0.45f), CircleShape)
                .clickable { onToggleOs() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = when (targetOs) {
                    TargetOs.WINDOWS -> "Win"
                    TargetOs.MACOS -> "Mac"
                    TargetOs.ANDROID_TV -> "TV"
                },
                color = AirDeckColors.Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = AirDeckColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AirDeckBottomNav(
    selectedTab: RemoteTab,
    onSelectTab: (RemoteTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AirDeckColors.Surface)
            .border(1.dp, AirDeckColors.Border)
            .navigationBarsPadding()
            .height(64.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RemoteTab.entries.forEach { tab ->
            val icon: ImageVector = when (tab) {
                RemoteTab.TRACKPAD -> Icons.Rounded.Mouse
                RemoteTab.AIR -> Icons.Rounded.ScreenRotation
                RemoteTab.KEYBOARD -> Icons.Rounded.Keyboard
                RemoteTab.MEDIA -> Icons.Rounded.PlayCircle
                RemoteTab.CONNECT -> Icons.Rounded.Bluetooth
            }
            val selected = selectedTab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) AirDeckColors.PrimaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) AirDeckColors.Primary else AirDeckColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = tab.label,
                    color = if (selected) AirDeckColors.Primary else AirDeckColors.TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
