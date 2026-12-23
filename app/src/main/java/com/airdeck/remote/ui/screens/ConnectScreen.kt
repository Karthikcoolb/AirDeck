package com.airdeck.remote.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.transport.ConnectionState
import com.airdeck.remote.transport.TargetDevice
import com.airdeck.remote.transport.TransportKind
import com.airdeck.remote.ui.theme.AirDeckColors

@Composable
fun ConnectScreen(
    activeKind: TransportKind,
    connectionState: ConnectionState,
    targets: List<TargetDevice>,
    targetOs: TargetOs,
    onSelectTransport: (TransportKind) -> Unit,
    onRequestPermissions: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onRefreshTargets: () -> Unit,
    onConnect: (TargetDevice) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Transport mode selector
        Text(
            text = "CONNECTION MODE",
            color = AirDeckColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TransportCard(
                title = "Bluetooth HID",
                subtitle = "No PC software",
                badge = "READY",
                icon = Icons.Rounded.Bluetooth,
                selected = activeKind == TransportKind.BLUETOOTH_HID,
                enabledBadgeColor = AirDeckColors.Success,
                onClick = { onSelectTransport(TransportKind.BLUETOOTH_HID) },
                modifier = Modifier.weight(1f)
            )
            TransportCard(
                title = "Wi-Fi Hotspot",
                subtitle = "Future plugin",
                badge = "PLUGGABLE",
                icon = Icons.Rounded.Wifi,
                selected = activeKind == TransportKind.WIFI_HOTSPOT,
                enabledBadgeColor = AirDeckColors.Warning,
                onClick = { onSelectTransport(TransportKind.WIFI_HOTSPOT) },
                modifier = Modifier.weight(1f)
            )
        }

        if (activeKind == TransportKind.WIFI_HOTSPOT) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(AirDeckColors.Surface)
                    .border(1.dp, AirDeckColors.Border, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AirDeckColors.Warning
                    )
                    Text("Architecture Ready for Wi-Fi", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Windows and macOS do not allow unauthenticated mouse/keyboard control over Wi-Fi without a small receiver running on the PC.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "For zero PC setup right now, switch back to Bluetooth HID. When you're ready to add Wi-Fi Hotspot later, implement WifiHotspotTransport using the existing InputTransport interface — no UI changes needed.",
                    color = AirDeckColors.TextMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Button(
                    onClick = { onSelectTransport(TransportKind.BLUETOOTH_HID) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AirDeckColors.Primary,
                        contentColor = AirDeckColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use Bluetooth HID", fontWeight = FontWeight.SemiBold)
                }
            }
            return@Column
        }

        // Status banner card
        ConnectionStatusCard(
            state = connectionState,
            onRequestPermissions = onRequestPermissions,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onDisconnect = onDisconnect
        )

        // Actions for pairing a new PC
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onMakeDiscoverable,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AirDeckColors.Primary,
                    contentColor = AirDeckColors.OnPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Make Discoverable", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenBluetoothSettings,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(46.dp)
            ) {
                Icon(
                    Icons.Rounded.SettingsBluetooth,
                    contentDescription = "Bluetooth Settings",
                    tint = AirDeckColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Paired PCs list
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PAIRED PCS",
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            IconButton(onClick = onRefreshTargets, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh paired devices",
                    tint = AirDeckColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (targets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(AirDeckColors.Surface)
                    .border(1.dp, AirDeckColors.Border, RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "No paired devices yet. Tap “Make Discoverable” above, then pair this phone from your PC’s Bluetooth settings.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                targets.forEach { target ->
                    PairedDeviceRow(
                        target = target,
                        isConnecting = connectionState is ConnectionState.Connecting &&
                            connectionState.deviceName == target.name,
                        onConnect = { onConnect(target) },
                        onDisconnect = onDisconnect
                    )
                }
            }
        }

        // Step-by-step zero-software pairing instructions for selected OS
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(AirDeckColors.Surface)
                .border(1.dp, AirDeckColors.Border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "First-time setup on ${targetOs.displayName}",
                style = MaterialTheme.typography.titleMedium
            )
            val steps = when (targetOs) {
                TargetOs.WINDOWS -> listOf(
                    "1. Tap “Make Discoverable” above.",
                    "2. On Windows, open Settings → Bluetooth & devices → Add device → Bluetooth.",
                    "3. Select your phone (shown as a keyboard/mouse) and confirm the pairing PIN.",
                    "4. Come back here — AirDeck connects automatically with zero PC software."
                )

                TargetOs.MACOS -> listOf(
                    "1. Tap “Make Discoverable” above.",
                    "2. On macOS, open System Settings → Bluetooth.",
                    "3. Click Connect next to your phone and confirm the pairing code on both screens.",
                    "4. Return to Trackpad — your phone now works as a native Bluetooth trackpad & keyboard."
                )

                TargetOs.ANDROID_TV -> listOf(
                    "1. Tap “Make Discoverable” above.",
                    "2. On Android TV / Google TV, open Settings → Remotes & Accessories → Pair accessory.",
                    "3. Select your phone and confirm the pairing prompt on the TV.",
                    "4. Open the Air / TV tab to steer with the gyro air mouse, D-Pad, Back, Home & Volume."
                )
            }
            steps.forEach { step ->
                Text(text = step, style = MaterialTheme.typography.bodyMedium, lineHeight = 19.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TransportCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    selected: Boolean,
    enabledBadgeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) AirDeckColors.PrimaryContainer else AirDeckColors.Surface)
            .border(
                width = 1.dp,
                color = if (selected) AirDeckColors.Primary else AirDeckColors.Border,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) AirDeckColors.Primary else AirDeckColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = badge,
                color = enabledBadgeColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = AirDeckColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = AirDeckColors.TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun ConnectionStatusCard(
    state: ConnectionState,
    onRequestPermissions: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onDisconnect: () -> Unit
) {
    val (dotColor, title, subtitle) = when (state) {
        ConnectionState.Idle -> Triple(
            AirDeckColors.TextMuted,
            "Idle",
            "Initializing Bluetooth HID service"
        )
        ConnectionState.Initializing -> Triple(
            AirDeckColors.Warning,
            "Starting Bluetooth HID…",
            "Registering phone as keyboard & mouse"
        )
        ConnectionState.Ready -> Triple(
            AirDeckColors.Primary,
            "Ready to connect",
            "Select a paired PC below or make discoverable to pair a new one"
        )
        is ConnectionState.Connecting -> Triple(
            AirDeckColors.Warning,
            "Connecting to ${state.deviceName}…",
            "Keep your PC awake with Bluetooth turned on"
        )
        is ConnectionState.Connected -> Triple(
            AirDeckColors.Success,
            "Connected to ${state.deviceName}",
            "Zero-software HID active • ${state.deviceAddress}"
        )
        is ConnectionState.PermissionRequired -> Triple(
            AirDeckColors.Warning,
            "Bluetooth permission required",
            "Grant Nearby Devices access so AirDeck can pair with your PC"
        )
        is ConnectionState.Unavailable -> Triple(
            AirDeckColors.Danger,
            "Bluetooth unavailable",
            state.reason
        )
        is ConnectionState.Error -> Triple(
            AirDeckColors.Danger,
            "Connection issue",
            state.message
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AirDeckColors.Surface)
            .border(1.dp, AirDeckColors.Border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
            }
            if (state is ConnectionState.Connected) {
                IconButton(onClick = onDisconnect) {
                    Icon(
                        imageVector = Icons.Rounded.LinkOff,
                        contentDescription = "Disconnect",
                        tint = AirDeckColors.Danger
                    )
                }
            }
        }
        when (state) {
            is ConnectionState.PermissionRequired -> {
                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AirDeckColors.Primary,
                        contentColor = AirDeckColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Grant Bluetooth Permission", fontWeight = FontWeight.SemiBold)
                }
            }
            is ConnectionState.Unavailable -> {
                OutlinedButton(
                    onClick = onOpenBluetoothSettings,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open Bluetooth Settings", color = AirDeckColors.TextPrimary)
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun PairedDeviceRow(
    target: TargetDevice,
    isConnecting: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (target.isConnected) AirDeckColors.PrimaryContainer else AirDeckColors.Surface)
            .border(
                1.dp,
                if (target.isConnected) AirDeckColors.Primary else AirDeckColors.Border,
                RoundedCornerShape(16.dp)
            )
            .clickable { if (target.isConnected) onDisconnect() else onConnect() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Computer,
            contentDescription = null,
            tint = if (target.isConnected) AirDeckColors.Primary else AirDeckColors.TextSecondary,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = target.name,
                color = AirDeckColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = target.subtitle ?: target.address,
                color = if (target.isConnected) AirDeckColors.Primary else AirDeckColors.TextMuted,
                fontSize = 12.sp
            )
        }
        when {
            isConnecting -> CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = AirDeckColors.Primary
            )
            target.isConnected -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Connected",
                tint = AirDeckColors.Success,
                modifier = Modifier.size(22.dp)
            )
            else -> Text(
                text = "Connect",
                color = AirDeckColors.Primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
