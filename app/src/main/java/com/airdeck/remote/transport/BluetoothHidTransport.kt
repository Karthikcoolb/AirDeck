package com.airdeck.remote.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.airdeck.remote.hid.HidDescriptor
import com.airdeck.remote.hid.HidKeyMap
import com.airdeck.remote.hid.HidReportBuilder
import com.airdeck.remote.model.HidLedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Native Android Bluetooth HID Device transport (API 28+).
 *
 * Registers the phone as a standard composite Keyboard + Mouse + Consumer Control HID device
 * so Windows and macOS pair and accept input with zero PC software or scripts.
 */
class BluetoothHidTransport(
    private val context: Context,
    private val onLastConnectedAddress: (String) -> Unit = {}
) : InputTransport {

    companion object {
        private const val TAG = "BluetoothHidTransport"
        private const val SDP_NAME = "AirDeck Remote"
        private const val SDP_DESCRIPTION = "Wireless Keyboard & Trackpad"
        private const val SDP_PROVIDER = "AirDeck"

        fun requiredRuntimePermissions(): List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            emptyList()
        }
    }

    override val kind: TransportKind = TransportKind.BLUETOOTH_HID

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val callbackExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()
    private val reportExecutor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Idle)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _targets = MutableStateFlow<List<TargetDevice>>(emptyList())
    override val targets: StateFlow<List<TargetDevice>> = _targets.asStateFlow()

    private val _ledState = MutableStateFlow(HidLedState())
    override val ledState: StateFlow<HidLedState> = _ledState.asStateFlow()

    @Volatile
    private var hidDevice: BluetoothHidDevice? = null

    @Volatile
    private var connectedHost: BluetoothDevice? = null

    @Volatile
    private var isAppRegistered: Boolean = false

    @Volatile
    private var receiverRegistered: Boolean = false

    @Volatile
    private var activeButtonsMask: Int = 0

    private val sdpSettings = BluetoothHidDeviceAppSdpSettings(
        SDP_NAME,
        SDP_DESCRIPTION,
        SDP_PROVIDER,
        BluetoothHidDevice.SUBCLASS1_COMBO,
        HidDescriptor.COMPOSITE_DESCRIPTOR
    )

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    when (btState) {
                        BluetoothAdapter.STATE_ON -> start()
                        BluetoothAdapter.STATE_OFF -> {
                            connectedHost = null
                            isAppRegistered = false
                            _targets.value = emptyList()
                            _state.value = ConnectionState.Unavailable("Bluetooth is turned off")
                        }
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    refreshTargets()
                }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile != BluetoothProfile.HID_DEVICE || proxy !is BluetoothHidDevice) return
            Log.i(TAG, "HID_DEVICE profile proxy connected")
            hidDevice = proxy
            registerHidApp(proxy)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            Log.w(TAG, "HID_DEVICE profile proxy disconnected")
            hidDevice = null
            connectedHost = null
            isAppRegistered = false
            _state.value = ConnectionState.Error("Bluetooth HID service disconnected")
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.i(TAG, "onAppStatusChanged registered=$registered plugged=${pluggedDevice?.address}")
            isAppRegistered = registered
            if (!registered) {
                connectedHost = null
                _state.value = ConnectionState.Error("Could not register HID profile on this device")
                return
            }
            if (pluggedDevice != null) {
                connectedHost = pluggedDevice
                val name = safeDeviceName(pluggedDevice)
                _state.value = ConnectionState.Connected(name, pluggedDevice.address)
                onLastConnectedAddress(pluggedDevice.address)
            } else {
                _state.value = ConnectionState.Ready
            }
            refreshTargets()
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val name = safeDeviceName(device)
            val address = device?.address ?: ""
            Log.i(TAG, "onConnectionStateChanged host=$address ($name) state=$state")
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedHost = device
                    activeButtonsMask = 0
                    _state.value = ConnectionState.Connected(name, address)
                    if (address.isNotEmpty()) {
                        onLastConnectedAddress(address)
                    }
                }

                BluetoothProfile.STATE_CONNECTING -> {
                    _state.value = ConnectionState.Connecting(name)
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (connectedHost?.address == device?.address) {
                        connectedHost = null
                        activeButtonsMask = 0
                    }
                    _state.value = if (isAppRegistered) ConnectionState.Ready else ConnectionState.Idle
                }
            }
            refreshTargets()
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            val hid = hidDevice ?: return
            if (device == null || !hasConnectPermission()) return
            val reply = when (id.toInt()) {
                HidDescriptor.REPORT_ID_KEYBOARD -> HidReportBuilder.EMPTY_KEYBOARD_REPORT
                HidDescriptor.REPORT_ID_MOUSE -> HidReportBuilder.mouseReport(activeButtonsMask, 0, 0)
                HidDescriptor.REPORT_ID_CONSUMER -> HidReportBuilder.EMPTY_CONSUMER_REPORT
                else -> null
            }
            try {
                if (reply != null) {
                    hid.replyReport(device, type, id, reply)
                } else {
                    hid.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException replying to onGetReport", e)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
            val hid = hidDevice ?: return
            if (device == null || !hasConnectPermission()) return
            if (type == BluetoothHidDevice.REPORT_TYPE_OUTPUT &&
                id.toInt() == HidDescriptor.REPORT_ID_KEYBOARD &&
                data != null && data.isNotEmpty()
            ) {
                _ledState.value = HidLedState.fromReportByte(data[0].toInt() and 0xFF)
            }
            try {
                hid.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException replying to onSetReport", e)
            }
        }

        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
            Log.d(TAG, "onSetProtocol protocol=$protocol")
        }

        override fun onVirtualCableUnplug(device: BluetoothDevice?) {
            Log.i(TAG, "onVirtualCableUnplug device=${device?.address}")
            if (connectedHost?.address == device?.address) {
                connectedHost = null
                _state.value = if (isAppRegistered) ConnectionState.Ready else ConnectionState.Idle
            }
            refreshTargets()
        }
    }

    override fun start() {
        registerReceiverIfNeeded()

        val missing = missingPermissions()
        if (missing.isNotEmpty()) {
            _state.value = ConnectionState.PermissionRequired(missing)
            return
        }

        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.value = ConnectionState.Unavailable("This device does not support Bluetooth")
            return
        }
        if (!adapter.isEnabled) {
            _state.value = ConnectionState.Unavailable("Bluetooth is turned off")
            return
        }

        val existing = hidDevice
        if (existing != null) {
            if (!isAppRegistered) {
                registerHidApp(existing)
            } else {
                refreshTargets()
            }
            return
        }

        _state.value = ConnectionState.Initializing
        val ok = adapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            _state.value = ConnectionState.Unavailable(
                "Bluetooth HID Device profile is unavailable on this phone"
            )
        }
    }

    @SuppressLint("MissingPermission")
    override fun stop() {
        disconnect()
        unregisterReceiverIfNeeded()
        val hid = hidDevice
        if (hid != null && hasConnectPermission()) {
            try {
                if (isAppRegistered) {
                    hid.unregisterApp()
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException unregistering HID app", e)
            }
            try {
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
            } catch (_: Exception) {
            }
        }
        hidDevice = null
        connectedHost = null
        isAppRegistered = false
        _state.value = ConnectionState.Idle
    }

    @SuppressLint("MissingPermission")
    override fun refreshTargets() {
        if (!hasConnectPermission()) {
            _targets.value = emptyList()
            return
        }
        val adapter = bluetoothAdapter ?: run {
            _targets.value = emptyList()
            return
        }
        val bonded = try {
            adapter.bondedDevices.orEmpty()
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException reading bonded devices", e)
            emptySet()
        }
        val currentAddr = connectedHost?.address
        _targets.value = bonded
            .map { device ->
                val name = safeDeviceName(device)
                TargetDevice(
                    id = device.address,
                    name = name,
                    address = device.address,
                    transportKind = TransportKind.BLUETOOTH_HID,
                    isConnected = device.address == currentAddr,
                    subtitle = if (device.address == currentAddr) "Connected" else "Paired • ${device.address}"
                )
            }
            .sortedWith(compareByDescending<TargetDevice> { it.isConnected }.thenBy { it.name.lowercase() })
    }

    @SuppressLint("MissingPermission")
    override fun connect(target: TargetDevice) {
        if (!hasConnectPermission()) {
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
            return
        }
        val hid = hidDevice
        val adapter = bluetoothAdapter
        if (hid == null || adapter == null || !isAppRegistered) {
            start()
            return
        }
        val device = try {
            adapter.bondedDevices?.firstOrNull { it.address == target.address }
                ?: adapter.getRemoteDevice(target.address)
        } catch (e: Exception) {
            _state.value = ConnectionState.Error("Device not found: ${target.name}")
            return
        }

        _state.value = ConnectionState.Connecting(target.name)
        try {
            val current = connectedHost
            if (current != null && current.address != device.address) {
                hid.disconnect(current)
            }
            val initiated = hid.connect(device)
            if (!initiated) {
                _state.value = ConnectionState.Error(
                    "Could not connect to ${target.name}. Make sure Bluetooth is on and the PC is awake."
                )
            }
        } catch (e: SecurityException) {
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
        }
    }

    @SuppressLint("MissingPermission")
    override fun disconnect() {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasConnectPermission()) return
        try {
            hid.disconnect(host)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException disconnecting", e)
        }
    }

    override fun sendMouseMove(dx: Int, dy: Int, wheel: Int, pan: Int) {
        if (dx == 0 && dy == 0 && wheel == 0 && pan == 0) return
        val buttons = activeButtonsMask
        reportExecutor.execute {
            val chunks = HidReportBuilder.chunkedMouseReports(buttons, dx, dy, wheel, pan)
            for (report in chunks) {
                dispatchReport(HidDescriptor.REPORT_ID_MOUSE, report)
            }
        }
    }

    override fun sendMouseButtons(buttonsMask: Int) {
        activeButtonsMask = buttonsMask and 0x07
        val report = HidReportBuilder.mouseReport(activeButtonsMask, 0, 0)
        reportExecutor.execute {
            dispatchReport(HidDescriptor.REPORT_ID_MOUSE, report)
        }
    }

    override fun clickMouseButton(buttonMask: Int) {
        val masked = buttonMask and 0x07
        reportExecutor.execute {
            dispatchReport(HidDescriptor.REPORT_ID_MOUSE, HidReportBuilder.mouseReport(masked, 0, 0))
            Thread.sleep(16)
            dispatchReport(
                HidDescriptor.REPORT_ID_MOUSE,
                HidReportBuilder.mouseReport(activeButtonsMask and masked.inv(), 0, 0)
            )
        }
    }

    override fun sendKeyPress(modifiers: Int, keyCode: Int) {
        reportExecutor.execute {
            sendKeyPressSync(modifiers, keyCode)
        }
    }

    override fun sendKeyDown(modifiers: Int, keyCode: Int) {
        reportExecutor.execute {
            dispatchReport(
                HidDescriptor.REPORT_ID_KEYBOARD,
                HidReportBuilder.keyboardReport(modifiers, keyCode)
            )
        }
    }

    override fun sendKeyUp() {
        reportExecutor.execute {
            dispatchReport(HidDescriptor.REPORT_ID_KEYBOARD, HidReportBuilder.EMPTY_KEYBOARD_REPORT)
        }
    }

    override fun sendMediaKey(usageId: Int) {
        reportExecutor.execute {
            dispatchReport(HidDescriptor.REPORT_ID_CONSUMER, HidReportBuilder.consumerReport(usageId))
            Thread.sleep(24)
            dispatchReport(HidDescriptor.REPORT_ID_CONSUMER, HidReportBuilder.EMPTY_CONSUMER_REPORT)
        }
    }

    override fun sendText(text: String) {
        if (text.isEmpty()) return
        reportExecutor.execute {
            for (ch in text) {
                val stroke = HidKeyMap.charToStroke(ch) ?: continue
                sendKeyPressSync(stroke.modifiers, stroke.keyCode, holdMs = 8, gapMs = 8)
            }
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun missingPermissions(): List<String> = requiredRuntimePermissions().filter { permission ->
        ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
    }

    private fun sendKeyPressSync(
        modifiers: Int,
        keyCode: Int,
        holdMs: Long = 12,
        gapMs: Long = 10
    ) {
        dispatchReport(
            HidDescriptor.REPORT_ID_KEYBOARD,
            HidReportBuilder.keyboardReport(modifiers, keyCode)
        )
        try {
            Thread.sleep(holdMs)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            return
        }
        dispatchReport(HidDescriptor.REPORT_ID_KEYBOARD, HidReportBuilder.EMPTY_KEYBOARD_REPORT)
        if (gapMs > 0) {
            try {
                Thread.sleep(gapMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerHidApp(hid: BluetoothHidDevice) {
        if (!hasConnectPermission()) {
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
            return
        }
        try {
            val started = hid.registerApp(sdpSettings, null, null, callbackExecutor, hidCallback)
            if (!started) {
                // Sometimes unregistering a stale registration and retrying once succeeds cleanly.
                callbackExecutor.schedule({
                    try {
                        hid.unregisterApp()
                        hid.registerApp(sdpSettings, null, null, callbackExecutor, hidCallback)
                    } catch (e: Exception) {
                        _state.value = ConnectionState.Error(
                            "Unable to initialize Bluetooth HID profile: ${e.message}"
                        )
                    }
                }, 250, TimeUnit.MILLISECONDS)
            }
        } catch (e: SecurityException) {
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
        }
    }

    @SuppressLint("MissingPermission")
    private fun dispatchReport(reportId: Int, data: ByteArray) {
        val hid = hidDevice ?: return
        val host = connectedHost ?: return
        if (!hasConnectPermission()) return
        try {
            hid.sendReport(host, reportId, data)
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException sending report id=$reportId", e)
        } catch (e: Exception) {
            Log.w(TAG, "Failed sending report id=$reportId", e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice?): String {
        if (device == null) return "Unknown PC"
        return try {
            if (hasConnectPermission()) {
                device.name?.takeIf { it.isNotBlank() } ?: device.address
            } else {
                "Paired PC"
            }
        } catch (_: SecurityException) {
            "Paired PC"
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(stateReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterReceiverIfNeeded() {
        if (!receiverRegistered) return
        try {
            context.unregisterReceiver(stateReceiver)
        } catch (_: Exception) {
        }
        receiverRegistered = false
    }
}
