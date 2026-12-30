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
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Native Android Bluetooth HID Device transport (API 28+).
 *
 * Registers the phone as a standard composite Keyboard + Mouse + Consumer Control HID device
 * so Windows, macOS, and Android TV pair and accept input with zero extra software.
 *
 * Includes active connection reconciliation, ACL disconnect monitoring, pending-connect queuing,
 * single retry on transient connect failure, and connection timeout protection.
 */
class BluetoothHidTransport(
    private val context: Context,
    private val onLastConnectedAddress: (String) -> Unit = {}
) : InputTransport {

    companion object {
        private const val TAG = "BluetoothHidTransport"
        private const val SDP_NAME = "AirDeck Remote"
        private const val SDP_DESCRIPTION = "Wireless Keyboard, Trackpad & Air Mouse"
        private const val SDP_PROVIDER = "AirDeck"
        private const val CONNECT_TIMEOUT_SECONDS = 12L

        fun requiredRuntimePermissions(): List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_SCAN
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
    private var isInitializing: Boolean = false

    @Volatile
    private var registrationRetried: Boolean = false

    @Volatile
    private var receiverRegistered: Boolean = false

    @Volatile
    private var activeButtonsMask: Int = 0

    @Volatile
    private var pendingConnectAddress: String? = null

    @Volatile
    private var connectionTimeoutFuture: ScheduledFuture<*>? = null

    private val sdpSettings = BluetoothHidDeviceAppSdpSettings(
        SDP_NAME,
        SDP_DESCRIPTION,
        SDP_PROVIDER,
        BluetoothHidDevice.SUBCLASS1_COMBO,
        HidDescriptor.COMPOSITE_DESCRIPTOR
    )

    private val stateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    when (btState) {
                        BluetoothAdapter.STATE_ON -> start()
                        BluetoothAdapter.STATE_OFF, BluetoothAdapter.STATE_TURNING_OFF -> {
                            cancelConnectionTimeout()
                            pendingConnectAddress = null
                            connectedHost = null
                            activeButtonsMask = 0
                            isAppRegistered = false
                            _targets.value = emptyList()
                            _state.value = ConnectionState.Unavailable("Bluetooth is turned off")
                        }
                    }
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    reconcileAndRefreshTargets()
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = getParcelableDevice(intent)
                    if (device != null && device.address == connectedHost?.address) {
                        Log.i(TAG, "ACL disconnected for ${device.address}; clearing stale host")
                        cancelConnectionTimeout()
                        connectedHost = null
                        activeButtonsMask = 0
                        _state.value = if (isAppRegistered) ConnectionState.Ready else ConnectionState.Idle
                        reconcileAndRefreshTargets()
                    }
                }

                BluetoothHidDevice.ACTION_CONNECTION_STATE_CHANGED -> {
                    reconcileAndRefreshTargets()
                }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile != BluetoothProfile.HID_DEVICE || proxy !is BluetoothHidDevice) return
            Log.i(TAG, "HID_DEVICE profile proxy connected")
            isInitializing = false
            hidDevice = proxy
            registrationRetried = false
            registerHidApp(proxy)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            Log.w(TAG, "HID_DEVICE profile proxy disconnected")
            cancelConnectionTimeout()
            isInitializing = false
            hidDevice = null
            connectedHost = null
            activeButtonsMask = 0
            isAppRegistered = false
            _state.value = ConnectionState.Error("Bluetooth HID service disconnected")
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.i(TAG, "onAppStatusChanged registered=$registered plugged=${pluggedDevice?.address}")
            isAppRegistered = registered
            if (!registered) {
                val hid = hidDevice
                if (hid != null && !registrationRetried && hasConnectPermission()) {
                    registrationRetried = true
                    Log.w(TAG, "HID registerApp failed; unregistering stale app and retrying once")
                    callbackExecutor.schedule({
                        try {
                            hid.unregisterApp()
                        } catch (_: Exception) {
                        }
                        try {
                            hid.registerApp(sdpSettings, null, null, callbackExecutor, this)
                        } catch (e: SecurityException) {
                            _state.value = ConnectionState.PermissionRequired(missingPermissions())
                        }
                    }, 400, TimeUnit.MILLISECONDS)
                    return
                }
                cancelConnectionTimeout()
                connectedHost = null
                activeButtonsMask = 0
                _state.value = ConnectionState.Error(
                    "Could not register Bluetooth HID profile on this phone. Turn Bluetooth off & on, then reopen AirDeck."
                )
                return
            }

            registrationRetried = false

            // Verify pluggedDevice is ACTUALLY connected right now (OEMs sometimes pass a stale
            // previously-bonded device in onAppStatusChanged).
            val hid = hidDevice
            val actuallyConnected = pluggedDevice != null &&
                hid != null &&
                hasConnectPermission() &&
                try {
                    hid.getConnectionState(pluggedDevice) == BluetoothProfile.STATE_CONNECTED
                } catch (_: SecurityException) {
                    false
                }

            if (actuallyConnected && pluggedDevice != null) {
                connectedHost = pluggedDevice
                val name = safeDeviceName(pluggedDevice)
                _state.value = ConnectionState.Connected(name, pluggedDevice.address)
                onLastConnectedAddress(pluggedDevice.address)
            } else {
                connectedHost = null
                _state.value = ConnectionState.Ready
            }

            reconcileAndRefreshTargets()

            val pending = pendingConnectAddress
            if (pending != null && connectedHost?.address != pending) {
                pendingConnectAddress = null
                connectByAddress(pending)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val name = safeDeviceName(device)
            val address = device?.address ?: ""
            Log.i(TAG, "onConnectionStateChanged host=$address ($name) state=$state")
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    cancelConnectionTimeout()
                    pendingConnectAddress = null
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
                    cancelConnectionTimeout()
                    if (connectedHost?.address == device?.address || connectedHost == null) {
                        connectedHost = null
                        activeButtonsMask = 0
                    }
                    if (_state.value !is ConnectionState.Error) {
                        _state.value = if (isAppRegistered) ConnectionState.Ready else ConnectionState.Idle
                    }
                }
            }
            reconcileAndRefreshTargets()
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
            val hid = hidDevice ?: return
            if (device == null || !hasConnectPermission()) return
            val reply = when (id.toInt()) {
                HidDescriptor.REPORT_ID_KEYBOARD -> HidReportBuilder.EMPTY_KEYBOARD_REPORT
                HidDescriptor.REPORT_ID_MOUSE -> HidReportBuilder.mouseReport(activeButtonsMask, 0, 0)
                HidDescriptor.REPORT_ID_CONSUMER -> HidReportBuilder.EMPTY_CONSUMER_REPORT
                HidDescriptor.REPORT_ID_SYSTEM -> HidReportBuilder.EMPTY_SYSTEM_REPORT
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
            cancelConnectionTimeout()
            if (connectedHost?.address == device?.address) {
                connectedHost = null
                activeButtonsMask = 0
                _state.value = if (isAppRegistered) ConnectionState.Ready else ConnectionState.Idle
            }
            reconcileAndRefreshTargets()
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
                reconcileAndRefreshTargets()
            }
            return
        }

        if (isInitializing) return
        isInitializing = true
        _state.value = ConnectionState.Initializing
        val ok = adapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
        if (!ok) {
            isInitializing = false
            _state.value = ConnectionState.Unavailable(
                "Bluetooth HID Device profile is unavailable on this phone"
            )
        }
    }

    @SuppressLint("MissingPermission")
    override fun stop() {
        cancelConnectionTimeout()
        pendingConnectAddress = null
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
        activeButtonsMask = 0
        isAppRegistered = false
        _state.value = ConnectionState.Idle
    }

    override fun refreshTargets() {
        reconcileAndRefreshTargets()
    }

    @SuppressLint("MissingPermission")
    private fun reconcileAndRefreshTargets() {
        if (!hasConnectPermission()) {
            _targets.value = emptyList()
            return
        }
        val adapter = bluetoothAdapter ?: run {
            _targets.value = emptyList()
            return
        }
        val hid = hidDevice
        val bonded = try {
            adapter.bondedDevices.orEmpty()
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException reading bonded devices", e)
            emptySet()
        }

        // Query actual live HID connections directly from BluetoothHidDevice
        val actualConnectedMap: Map<String, BluetoothDevice> = if (hid != null) {
            try {
                hid.getDevicesMatchingConnectionStates(intArrayOf(BluetoothProfile.STATE_CONNECTED))
                    .orEmpty()
                    .filter { dev ->
                        try {
                            hid.getConnectionState(dev) == BluetoothProfile.STATE_CONNECTED
                        } catch (_: Exception) {
                            false
                        }
                    }
                    .associateBy { it.address }
            } catch (e: SecurityException) {
                emptyMap()
            }
        } else {
            emptyMap()
        }

        val resolvedAddr = ConnectionReconciler.resolveConnectedAddress(
            ConnectionReconciler.Snapshot(
                actualConnectedAddresses = actualConnectedMap.keys,
                cachedAddress = connectedHost?.address
            )
        )

        if (resolvedAddr != null) {
            val dev = actualConnectedMap[resolvedAddr] ?: connectedHost
            if (dev != null) {
                connectedHost = dev
                val name = safeDeviceName(dev)
                if (_state.value !is ConnectionState.Connected ||
                    (_state.value as? ConnectionState.Connected)?.deviceAddress != resolvedAddr
                ) {
                    _state.value = ConnectionState.Connected(name, resolvedAddr)
                }
            }
        } else {
            if (connectedHost != null || _state.value is ConnectionState.Connected) {
                Log.i(TAG, "Clearing stale connectedHost (no active HID connections)")
                connectedHost = null
                activeButtonsMask = 0
                if (isAppRegistered && _state.value !is ConnectionState.Connecting) {
                    _state.value = ConnectionState.Ready
                }
            }
        }

        _targets.value = bonded
            .map { device ->
                val isLiveConnected = device.address == resolvedAddr
                val name = safeDeviceName(device)
                TargetDevice(
                    id = device.address,
                    name = name,
                    address = device.address,
                    transportKind = TransportKind.BLUETOOTH_HID,
                    isConnected = isLiveConnected,
                    subtitle = if (isLiveConnected) "Connected" else "Paired • ${device.address}"
                )
            }
            .sortedWith(compareByDescending<TargetDevice> { it.isConnected }.thenBy { it.name.lowercase() })
    }

    override fun connect(target: TargetDevice) {
        connectByAddress(target.address, target.name)
    }

    @SuppressLint("MissingPermission")
    private fun connectByAddress(address: String, fallbackName: String? = null) {
        if (!hasConnectPermission()) {
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
            return
        }
        val hid = hidDevice
        val adapter = bluetoothAdapter
        if (hid == null || adapter == null || !isAppRegistered) {
            pendingConnectAddress = address
            start()
            return
        }
        val device = try {
            adapter.bondedDevices?.firstOrNull { it.address == address }
                ?: adapter.getRemoteDevice(address)
        } catch (e: Exception) {
            _state.value = ConnectionState.Error("Device not found: ${fallbackName ?: address}")
            return
        }

        val name = fallbackName ?: safeDeviceName(device)

        // If already connected to this exact device, just reconcile and return
        if (try { hid.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED } catch (_: Exception) { false }) {
            connectedHost = device
            _state.value = ConnectionState.Connected(name, device.address)
            reconcileAndRefreshTargets()
            return
        }

        _state.value = ConnectionState.Connecting(name)
        scheduleConnectionTimeout(device, name)

        try {
            if (adapter.isDiscovering) {
                adapter.cancelDiscovery()
            }
            val current = connectedHost
            if (current != null && current.address != device.address) {
                hid.disconnect(current)
            }
            val initiated = hid.connect(device)
            if (!initiated) {
                // Retry once after 350ms in case the Bluetooth stack was settling
                callbackExecutor.schedule({
                    try {
                        if (!hasConnectPermission()) return@schedule
                        val retried = hid.connect(device)
                        if (!retried) {
                            cancelConnectionTimeout()
                            _state.value = ConnectionState.Error(
                                "Could not connect to $name. Make sure the laptop is awake and Bluetooth is on, or unpair & re-pair if it still fails."
                            )
                        }
                    } catch (e: SecurityException) {
                        cancelConnectionTimeout()
                        _state.value = ConnectionState.PermissionRequired(missingPermissions())
                    }
                }, 350, TimeUnit.MILLISECONDS)
            }
        } catch (e: SecurityException) {
            cancelConnectionTimeout()
            _state.value = ConnectionState.PermissionRequired(missingPermissions())
        }
    }

    @SuppressLint("MissingPermission")
    override fun disconnect() {
        cancelConnectionTimeout()
        pendingConnectAddress = null
        val hid = hidDevice ?: return
        val host = connectedHost
        if (!hasConnectPermission()) return
        try {
            if (host != null) {
                hid.disconnect(host)
            }
            // Also disconnect any other lingering HID host just in case
            hid.getDevicesMatchingConnectionStates(
                intArrayOf(BluetoothProfile.STATE_CONNECTED, BluetoothProfile.STATE_CONNECTING)
            )?.forEach { dev ->
                hid.disconnect(dev)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException disconnecting", e)
        }
        connectedHost = null
        activeButtonsMask = 0
        if (isAppRegistered) {
            _state.value = ConnectionState.Ready
        }
        reconcileAndRefreshTargets()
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

    override fun sendSystemKey(mask: Int) {
        reportExecutor.execute {
            dispatchReport(HidDescriptor.REPORT_ID_SYSTEM, HidReportBuilder.systemReport(mask))
            Thread.sleep(24)
            dispatchReport(HidDescriptor.REPORT_ID_SYSTEM, HidReportBuilder.EMPTY_SYSTEM_REPORT)
        }
    }

    fun getDiagnostics(): Map<String, Any?> {
        val adapter = bluetoothAdapter
        val btSupported = adapter != null
        val btEnabled = adapter?.isEnabled == true
        val permsGranted = missingPermissions().isEmpty()
        val proxyReady = hidDevice != null
        val appRegistered = isAppRegistered
        val pairedCount = _targets.value.size
        val hostConnected = connectedHost != null && _state.value.isConnected
        return mapOf(
            "btSupported" to btSupported,
            "btEnabled" to btEnabled,
            "permissionsGranted" to permsGranted,
            "proxyConnected" to proxyReady,
            "hidRegistered" to appRegistered,
            "pairedCount" to pairedCount,
            "hostConnected" to hostConnected
        )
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

    @SuppressLint("MissingPermission")
    private fun scheduleConnectionTimeout(device: BluetoothDevice, name: String) {
        cancelConnectionTimeout()
        connectionTimeoutFuture = callbackExecutor.schedule({
            val current = _state.value
            val hid = hidDevice
            val liveConnected = hid != null && hasConnectPermission() && try {
                hid.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED
            } catch (_: Exception) {
                false
            }
            if (current is ConnectionState.Connecting && !liveConnected) {
                Log.w(TAG, "Connection attempt to $name (${device.address}) timed out")
                try {
                    if (hasConnectPermission()) {
                        hid?.disconnect(device)
                    }
                } catch (_: Exception) {
                }
                _state.value = ConnectionState.Error(
                    "Connection to $name timed out. Ensure Bluetooth is on & the device is nearby, or remove AirDeck on the laptop and pair again."
                )
                reconcileAndRefreshTargets()
            }
        }, CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    private fun cancelConnectionTimeout() {
        connectionTimeoutFuture?.cancel(false)
        connectionTimeoutFuture = null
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
                callbackExecutor.schedule({
                    try {
                        hid.unregisterApp()
                        val retried = hid.registerApp(sdpSettings, null, null, callbackExecutor, hidCallback)
                        if (!retried) {
                            _state.value = ConnectionState.Error(
                                "Unable to initialize Bluetooth HID profile on this device"
                            )
                        }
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
        if (device == null) return "Unknown Device"
        return try {
            if (hasConnectPermission()) {
                device.name?.takeIf { it.isNotBlank() } ?: device.address
            } else {
                "Paired Device"
            }
        } catch (_: SecurityException) {
            "Paired Device"
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothHidDevice.ACTION_CONNECTION_STATE_CHANGED)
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
