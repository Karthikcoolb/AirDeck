package com.airdeck.remote

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.airdeck.remote.hid.AirMouseController
import com.airdeck.remote.hid.HidKeyMap
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.service.HidConnectionService
import com.airdeck.remote.transport.BluetoothHidTransport
import com.airdeck.remote.transport.ConnectionState
import com.airdeck.remote.transport.TargetDevice
import com.airdeck.remote.transport.TransportKind
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainActivity : FlutterActivity() {

    companion object {
        private const val METHOD_CHANNEL = "com.airdeck.remote/hid"
        private const val EVENT_CHANNEL = "com.airdeck.remote/events"
        private const val REQ_BT_PERMISSIONS = 1001
        private const val REQ_DISCOVERABLE = 1002
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var app: AirDeckApp
    private lateinit var airMouseController: AirMouseController
    private var eventSink: EventChannel.EventSink? = null
    private var isAirMouseActive: Boolean = false
    private var isCalibrating: Boolean = false

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        app = application as AirDeckApp

        airMouseController = AirMouseController(
            context = this,
            onMove = { dx, dy ->
                app.transportManager.activeTransport.value.sendMouseMove(dx, dy, 0, 0)
            },
            onCalibrationDone = {
                mainHandler.post {
                    isCalibrating = false
                    emitSnapshot()
                }
            }
        )

        syncAirMouseSettings()

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, METHOD_CHANNEL)
            .setMethodCallHandler(::handleMethodCall)

        EventChannel(flutterEngine.dartExecutor.binaryMessenger, EVENT_CHANNEL)
            .setStreamHandler(object : EventChannel.StreamHandler {
                override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
                    eventSink = events
                    emitSnapshot()
                }

                override fun onCancel(arguments: Any?) {
                    eventSink = null
                }
            })

        observeTransportStreams()
        app.transportManager.startDefault()
    }

    private fun observeTransportStreams() {
        val tm = app.transportManager

        scope.launch {
            tm.activeTransport.flatMapLatest { it.state }.collect { state ->
                when (state) {
                    is ConnectionState.Connected -> {
                        HidConnectionService.start(this@MainActivity, state.deviceName)
                    }
                    else -> {
                        HidConnectionService.stop(this@MainActivity)
                        if (isAirMouseActive) {
                            setAirMouseActive(false)
                        }
                    }
                }
                updateKeepScreenAwake()
                emitSnapshot()
            }
        }

        scope.launch {
            tm.activeTransport.flatMapLatest { it.targets }.collect {
                emitSnapshot()
            }
        }

        scope.launch {
            tm.activeTransport.flatMapLatest { it.ledState }.collect {
                emitSnapshot()
            }
        }

        scope.launch {
            app.settingsRepository.settings.collect {
                syncAirMouseSettings()
                updateKeepScreenAwake()
                emitSnapshot()
            }
        }
    }

    private fun handleMethodCall(call: MethodCall, result: MethodChannel.Result) {
        val transport = app.transportManager.activeTransport.value
        when (call.method) {
            "getSnapshot" -> {
                result.success(buildSnapshot())
            }

            "initialize" -> {
                val curState = transport.state.value
                if (curState is ConnectionState.Idle || curState is ConnectionState.Error || curState is ConnectionState.PermissionRequired || curState is ConnectionState.Unavailable) {
                    app.transportManager.startDefault()
                } else {
                    transport.refreshTargets()
                }
                result.success(null)
            }

            "selectTransport" -> {
                val kindName = call.argument<String>("kind") ?: "BLUETOOTH_HID"
                val kind = TransportKind.entries.firstOrNull { it.name == kindName }
                    ?: TransportKind.BLUETOOTH_HID
                app.transportManager.selectTransport(kind)
                emitSnapshot()
                result.success(null)
            }

            "refreshTargets" -> {
                transport.refreshTargets()
                result.success(null)
            }

            "connect" -> {
                val address = call.argument<String>("address") ?: ""
                val name = call.argument<String>("name") ?: address
                val kindName = call.argument<String>("kind") ?: transport.kind.name
                val kind = TransportKind.entries.firstOrNull { it.name == kindName } ?: transport.kind
                transport.connect(
                    TargetDevice(
                        id = address,
                        name = name,
                        address = address,
                        transportKind = kind
                    )
                )
                result.success(null)
            }

            "disconnect" -> {
                setAirMouseActive(false)
                transport.sendMouseButtons(0)
                transport.disconnect()
                result.success(null)
            }

            "requestBluetoothPermissions" -> {
                requestBtPermissions()
                result.success(null)
            }

            "makeDiscoverable" -> {
                val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                    putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                }
                try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(intent, REQ_DISCOVERABLE)
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
                result.success(null)
            }

            "openBluetoothSettings" -> {
                startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                result.success(null)
            }

            "openUrl" -> {
                val url = call.argument<String>("url") ?: ""
                if (url.isNotEmpty()) {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: Exception) {
                    }
                }
                result.success(null)
            }

            "sendMouseMove" -> {
                val dx = call.argument<Int>("dx") ?: 0
                val dy = call.argument<Int>("dy") ?: 0
                val wheel = call.argument<Int>("wheel") ?: 0
                val pan = call.argument<Int>("pan") ?: 0
                transport.sendMouseMove(dx, dy, wheel, pan)
                result.success(null)
            }

            "sendMouseButtons" -> {
                val mask = call.argument<Int>("mask") ?: 0
                transport.sendMouseButtons(mask)
                result.success(null)
            }

            "clickMouseButton" -> {
                val mask = call.argument<Int>("mask") ?: 1
                transport.clickMouseButton(mask)
                result.success(null)
            }

            "sendKeyPress" -> {
                val modifiers = call.argument<Int>("modifiers") ?: 0
                val keyCode = call.argument<Int>("keyCode") ?: 0
                transport.sendKeyPress(modifiers, keyCode)
                result.success(null)
            }

            "sendMediaKey" -> {
                val usageId = call.argument<Int>("usageId") ?: 0
                transport.sendMediaKey(usageId)
                result.success(null)
            }

            "sendSystemKey" -> {
                val mask = call.argument<Int>("mask") ?: 0
                transport.sendSystemKey(mask)
                result.success(null)
            }

            "sendLiveChar" -> {
                val charStr = call.argument<String>("char") ?: ""
                val extraMods = call.argument<Int>("modifiers") ?: 0
                if (charStr.isNotEmpty()) {
                    val stroke = HidKeyMap.charToStroke(charStr[0])
                    if (stroke != null) {
                        transport.sendKeyPress(extraMods or stroke.modifiers, stroke.keyCode)
                    }
                }
                result.success(null)
            }

            "sendText" -> {
                val text = call.argument<String>("text") ?: ""
                transport.sendText(text)
                result.success(null)
            }

            "setAirMouseActive" -> {
                val active = call.argument<Boolean>("active") ?: false
                setAirMouseActive(active)
                result.success(null)
            }

            "calibrateAirMouse" -> {
                if (airMouseController.isSupported) {
                    airMouseController.start()
                    isCalibrating = true
                    airMouseController.startCalibration()
                    emitSnapshot()
                }
                result.success(null)
            }

            "startAirMouseSensor" -> {
                if (airMouseController.isSupported) {
                    syncAirMouseSettings()
                    airMouseController.start()
                }
                result.success(null)
            }

            "stopAirMouseSensor" -> {
                setAirMouseActive(false)
                airMouseController.stop()
                result.success(null)
            }

            "updateSettings" -> {
                val map = call.arguments as? Map<*, *>
                if (map != null) {
                    app.settingsRepository.update { cur ->
                        val osName = map["targetOs"] as? String
                        val os = TargetOs.entries.firstOrNull { it.name == osName } ?: cur.targetOs
                        cur.copy(
                            targetOs = os,
                            themeMode = (map["themeMode"] as? String) ?: cur.themeMode,
                            accentColor = (map["accentColor"] as? String) ?: cur.accentColor,
                            pointerSensitivity = (map["pointerSensitivity"] as? Number)?.toFloat()
                                ?: cur.pointerSensitivity,
                            scrollSpeed = (map["scrollSpeed"] as? Number)?.toFloat()
                                ?: cur.scrollSpeed,
                            airMouseSensitivity = (map["airMouseSensitivity"] as? Number)?.toFloat()
                                ?: cur.airMouseSensitivity,
                            airMouseInvertY = (map["airMouseInvertY"] as? Boolean)
                                ?: cur.airMouseInvertY,
                            naturalScroll = (map["naturalScroll"] as? Boolean)
                                ?: cur.naturalScroll,
                            tapToClick = (map["tapToClick"] as? Boolean) ?: cur.tapToClick,
                            twoFingerRightClick = (map["twoFingerRightClick"] as? Boolean)
                                ?: cur.twoFingerRightClick,
                            hapticFeedback = (map["hapticFeedback"] as? Boolean)
                                ?: cur.hapticFeedback,
                            keepScreenAwake = (map["keepScreenAwake"] as? Boolean)
                                ?: cur.keepScreenAwake
                        )
                    }
                }
                result.success(null)
            }

            else -> result.notImplemented()
        }
    }

    private fun setAirMouseActive(active: Boolean) {
        if (!airMouseController.isSupported) return
        if (active) {
            syncAirMouseSettings()
            airMouseController.start()
        }
        airMouseController.isPointing = active
        isAirMouseActive = active
        emitSnapshot()
    }

    private fun syncAirMouseSettings() {
        val s = app.settingsRepository.settings.value
        airMouseController.sensitivity = s.airMouseSensitivity
        airMouseController.invertY = s.airMouseInvertY
    }

    private fun updateKeepScreenAwake() {
        val keepAwake = app.settingsRepository.settings.value.keepScreenAwake &&
            app.transportManager.activeTransport.value.state.value.isConnected
        if (keepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun requestBtPermissions() {
        val missing = buildList {
            BluetoothHidTransport.requiredRuntimePermissions().forEach { perm ->
                if (ContextCompat.checkSelfPermission(this@MainActivity, perm) != PackageManager.PERMISSION_GRANTED) {
                    add(perm)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val notif = Manifest.permission.POST_NOTIFICATIONS
                if (ContextCompat.checkSelfPermission(this@MainActivity, notif) != PackageManager.PERMISSION_GRANTED) {
                    add(notif)
                }
            }
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQ_BT_PERMISSIONS)
        } else {
            app.transportManager.bluetoothTransport.start()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_BT_PERMISSIONS) {
            app.transportManager.bluetoothTransport.start()
            emitSnapshot()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_DISCOVERABLE) {
            app.transportManager.activeTransport.value.refreshTargets()
            emitSnapshot()
        }
    }

    override fun onResume() {
        super.onResume()
        app.transportManager.activeTransport.value.refreshTargets()
        emitSnapshot()
    }

    override fun onPause() {
        super.onPause()
        setAirMouseActive(false)
        airMouseController.stop()
    }

    override fun onDestroy() {
        airMouseController.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun emitSnapshot() {
        val sink = eventSink ?: return
        mainHandler.post {
            sink.success(buildSnapshot())
        }
    }

    private fun buildSnapshot(): Map<String, Any?> {
        val transport = app.transportManager.activeTransport.value
        val state = transport.state.value
        val targets = transport.targets.value
        val leds = transport.ledState.value
        val settings = app.settingsRepository.settings.value

        val (statusType, statusTitle, statusSubtitle, deviceName, deviceAddress) = when (state) {
            ConnectionState.Idle -> Tuple5("idle", "Idle", "Initializing Bluetooth HID", "", "")
            ConnectionState.Initializing -> Tuple5("initializing", "Starting HID…", "Registering keyboard & mouse profile", "", "")
            ConnectionState.Ready -> Tuple5("ready", "Ready to connect", "Select a paired device or tap Make Discoverable", "", "")
            is ConnectionState.Connecting -> Tuple5("connecting", "Connecting…", "Reaching ${state.deviceName}", state.deviceName, "")
            is ConnectionState.Connected -> Tuple5("connected", state.deviceName, "Connected via Bluetooth HID", state.deviceName, state.deviceAddress)
            is ConnectionState.PermissionRequired -> Tuple5("permission", "Permission needed", "Grant Nearby Devices access to pair", "", "")
            is ConnectionState.Unavailable -> Tuple5("unavailable", "Bluetooth off", state.reason, "", "")
            is ConnectionState.Error -> Tuple5("error", "Connection issue", state.message, "", "")
        }

        val appVersion = try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0"
        } catch (_: Exception) {
            "2.0.0"
        }

        return mapOf(
            "transportKind" to transport.kind.name,
            "connection" to mapOf(
                "type" to statusType,
                "title" to statusTitle,
                "subtitle" to statusSubtitle,
                "deviceName" to deviceName,
                "deviceAddress" to deviceAddress,
                "isConnected" to state.isConnected,
                "isConnecting" to state.isConnecting
            ),
            "targets" to targets.map { t ->
                mapOf(
                    "id" to t.id,
                    "name" to t.name,
                    "address" to t.address,
                    "kind" to t.transportKind.name,
                    "isConnected" to t.isConnected,
                    "subtitle" to (t.subtitle ?: t.address)
                )
            },
            "leds" to mapOf(
                "numLock" to leds.numLock,
                "capsLock" to leds.capsLock,
                "scrollLock" to leds.scrollLock
            ),
            "airMouse" to mapOf(
                "supported" to airMouseController.isSupported,
                "active" to isAirMouseActive,
                "calibrating" to isCalibrating
            ),
            "diagnostics" to app.transportManager.bluetoothTransport.getDiagnostics(),
            "settings" to mapOf(
                "targetOs" to settings.targetOs.name,
                "themeMode" to settings.themeMode,
                "accentColor" to settings.accentColor,
                "pointerSensitivity" to settings.pointerSensitivity.toDouble(),
                "scrollSpeed" to settings.scrollSpeed.toDouble(),
                "airMouseSensitivity" to settings.airMouseSensitivity.toDouble(),
                "airMouseInvertY" to settings.airMouseInvertY,
                "naturalScroll" to settings.naturalScroll,
                "tapToClick" to settings.tapToClick,
                "twoFingerRightClick" to settings.twoFingerRightClick,
                "hapticFeedback" to settings.hapticFeedback,
                "keepScreenAwake" to settings.keepScreenAwake
            ),
            "appVersion" to appVersion
        )
    }

    private data class Tuple5<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
