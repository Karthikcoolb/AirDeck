package com.airdeck.remote.transport

import com.airdeck.remote.model.HidLedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TransportKind(
    val displayName: String,
    val shortLabel: String,
    val requiresPcSoftware: Boolean
) {
    BLUETOOTH_HID(
        displayName = "Bluetooth HID",
        shortLabel = "Bluetooth",
        requiresPcSoftware = false
    ),
    WIFI_HOTSPOT(
        displayName = "Wi-Fi / Hotspot",
        shortLabel = "Wi-Fi",
        requiresPcSoftware = true
    )
}

sealed interface ConnectionState {
    data object Idle : ConnectionState
    data object Initializing : ConnectionState
    data object Ready : ConnectionState
    data class Connecting(val deviceName: String) : ConnectionState
    data class Connected(val deviceName: String, val deviceAddress: String) : ConnectionState
    data class PermissionRequired(val missingPermissions: List<String>) : ConnectionState
    data class Unavailable(val reason: String) : ConnectionState
    data class Error(val message: String) : ConnectionState

    val isConnected: Boolean
        get() = this is Connected

    val isConnecting: Boolean
        get() = this is Connecting
}

data class TargetDevice(
    val id: String,
    val name: String,
    val address: String,
    val transportKind: TransportKind,
    val isConnected: Boolean = false,
    val subtitle: String? = null
)

/**
 * Pluggable transport abstraction so AirDeck can drive a PC via native Bluetooth HID today
 * and drop in a Wi-Fi Hotspot transport (e.g., WebSocket / UDP / TCP companion) later without
 * modifying any UI screens or gesture logic.
 */
interface InputTransport {
    val kind: TransportKind
    val state: StateFlow<ConnectionState>
    val targets: StateFlow<List<TargetDevice>>
    val ledState: StateFlow<HidLedState>

    fun start()
    fun stop()
    fun refreshTargets()
    fun connect(target: TargetDevice)
    fun disconnect()

    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0, pan: Int = 0)
    fun sendMouseButtons(buttonsMask: Int)
    fun clickMouseButton(buttonMask: Int)

    fun sendKeyPress(modifiers: Int, keyCode: Int)
    fun sendKeyDown(modifiers: Int, keyCode: Int)
    fun sendKeyUp()
    fun sendMediaKey(usageId: Int)
    fun sendSystemKey(mask: Int)
    fun sendText(text: String)
}

/**
 * Coordinates registered [InputTransport] implementations and exposes the currently active one.
 */
class TransportManager(
    val bluetoothTransport: BluetoothHidTransport,
    val wifiTransport: WifiHotspotTransport
) {
    val availableTransports: List<InputTransport> = listOf(bluetoothTransport, wifiTransport)

    private val _activeTransport = MutableStateFlow<InputTransport>(bluetoothTransport)
    val activeTransport: StateFlow<InputTransport> = _activeTransport.asStateFlow()

    fun selectTransport(kind: TransportKind) {
        val next = availableTransports.firstOrNull { it.kind == kind } ?: return
        if (_activeTransport.value.kind != next.kind) {
            _activeTransport.value = next
            next.start()
        }
    }

    fun startDefault() {
        bluetoothTransport.start()
    }

    fun stopAll() {
        availableTransports.forEach { it.stop() }
    }
}
