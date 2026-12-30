package com.airdeck.remote.transport

import com.airdeck.remote.model.HidLedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Placeholder transport wired into [TransportManager] for future Wi-Fi / Hotspot support.
 *
 * Stock Windows and macOS do not expose a native, zero-software Wi-Fi HID receiver protocol,
 * so Wi-Fi hotspot control requires a companion receiver process (e.g., WebSocket or UDP server)
 * running on the PC. When you are ready to add Wi-Fi mode, implement the socket client here
 * using the exact same [InputTransport] contract — no UI screen changes required.
 */
class WifiHotspotTransport : InputTransport {
    override val kind: TransportKind = TransportKind.WIFI_HOTSPOT

    private val _state = MutableStateFlow<ConnectionState>(
        ConnectionState.Unavailable(
            "Wi-Fi Hotspot mode is ready to plug in later. It requires a lightweight PC receiver because Windows and macOS block unauthenticated Wi-Fi input."
        )
    )
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _targets = MutableStateFlow<List<TargetDevice>>(emptyList())
    override val targets: StateFlow<List<TargetDevice>> = _targets.asStateFlow()

    private val _ledState = MutableStateFlow(HidLedState())
    override val ledState: StateFlow<HidLedState> = _ledState.asStateFlow()

    override fun start() {
        // Ready for future mDNS / UDP discovery or manual hotspot IP entry.
    }

    override fun stop() {
        // Clean up future socket/WebSocket session here.
    }

    override fun refreshTargets() {
        // Ready for future LAN / hotspot peer discovery.
    }

    override fun connect(target: TargetDevice) {
        // Ready for future connection handshake (e.g. WebSocket ws://<host>:<port>).
    }

    override fun disconnect() = Unit

    override fun sendMouseMove(dx: Int, dy: Int, wheel: Int, pan: Int) = Unit

    override fun sendMouseButtons(buttonsMask: Int) = Unit

    override fun clickMouseButton(buttonMask: Int) = Unit

    override fun sendKeyPress(modifiers: Int, keyCode: Int) = Unit

    override fun sendKeyDown(modifiers: Int, keyCode: Int) = Unit

    override fun sendKeyUp() = Unit

    override fun sendMediaKey(usageId: Int) = Unit

    override fun sendSystemKey(mask: Int) = Unit

    override fun sendText(text: String) = Unit
}
