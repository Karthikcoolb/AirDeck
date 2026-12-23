package com.airdeck.remote.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airdeck.remote.AirDeckApp
import com.airdeck.remote.hid.AirMouseController
import com.airdeck.remote.hid.HidDescriptor
import com.airdeck.remote.hid.HidKeyCodes
import com.airdeck.remote.hid.HidKeyMap
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.model.HidLedState
import com.airdeck.remote.model.ModifierState
import com.airdeck.remote.model.ShortcutPreset
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.transport.ConnectionState
import com.airdeck.remote.transport.InputTransport
import com.airdeck.remote.transport.TargetDevice
import com.airdeck.remote.transport.TransportKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

enum class RemoteTab(val label: String) {
    TRACKPAD("Trackpad"),
    AIR("Air / TV"),
    KEYBOARD("Keyboard"),
    MEDIA("Media"),
    CONNECT("Connect")
}

data class ActiveModifiers(
    val ctrl: ModifierState = ModifierState.OFF,
    val shift: ModifierState = ModifierState.OFF,
    val alt: ModifierState = ModifierState.OFF,
    val gui: ModifierState = ModifierState.OFF
) {
    fun toBitmask(): Int {
        var mask = 0
        if (ctrl != ModifierState.OFF) mask = mask or HidKeyCodes.MOD_LCTRL
        if (shift != ModifierState.OFF) mask = mask or HidKeyCodes.MOD_LSHIFT
        if (alt != ModifierState.OFF) mask = mask or HidKeyCodes.MOD_LALT
        if (gui != ModifierState.OFF) mask = mask or HidKeyCodes.MOD_LGUI
        return mask
    }

    fun afterKeyPress(): ActiveModifiers = copy(
        ctrl = if (ctrl == ModifierState.LATCHED) ModifierState.OFF else ctrl,
        shift = if (shift == ModifierState.LATCHED) ModifierState.OFF else shift,
        alt = if (alt == ModifierState.LATCHED) ModifierState.OFF else alt,
        gui = if (gui == ModifierState.LATCHED) ModifierState.OFF else gui
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class AirDeckViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AirDeckApp
    private val settingsRepo = app.settingsRepository
    private val transportManager = app.transportManager

    val settings: StateFlow<AppSettings> = settingsRepo.settings

    val activeTransport: StateFlow<InputTransport> = transportManager.activeTransport

    val connectionState: StateFlow<ConnectionState> = activeTransport
        .flatMapLatest { it.state }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ConnectionState.Idle)

    val targets: StateFlow<List<TargetDevice>> = activeTransport
        .flatMapLatest { it.targets }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val ledState: StateFlow<HidLedState> = activeTransport
        .flatMapLatest { it.ledState }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HidLedState())

    private val _selectedTab = MutableStateFlow(RemoteTab.TRACKPAD)
    val selectedTab: StateFlow<RemoteTab> = _selectedTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showAbout = MutableStateFlow(false)
    val showAbout: StateFlow<Boolean> = _showAbout.asStateFlow()

    private val _isDragLocked = MutableStateFlow(false)
    val isDragLocked: StateFlow<Boolean> = _isDragLocked.asStateFlow()

    private val _modifiers = MutableStateFlow(ActiveModifiers())
    val modifiers: StateFlow<ActiveModifiers> = _modifiers.asStateFlow()

    private val _isAirMouseActive = MutableStateFlow(false)
    val isAirMouseActive: StateFlow<Boolean> = _isAirMouseActive.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating: StateFlow<Boolean> = _isCalibrating.asStateFlow()

    private val airMouseController = AirMouseController(
        context = application,
        onMove = { dx, dy -> activeTransport.value.sendMouseMove(dx, dy, 0, 0) },
        onCalibrationDone = { _isCalibrating.value = false }
    )

    val gyroSupported: Boolean = airMouseController.isSupported

    private var pressedButtonsMask: Int = 0

    fun initializeTransport() {
        transportManager.startDefault()
        syncAirMouseSettings(settings.value)
    }

    fun selectTab(tab: RemoteTab) {
        val previous = _selectedTab.value
        _selectedTab.value = tab
        if (tab == RemoteTab.AIR) {
            syncAirMouseSettings(settings.value)
            airMouseController.start()
        } else if (previous == RemoteTab.AIR) {
            setAirMouseActive(false)
            airMouseController.stop()
        }
    }

    fun setAirMouseActive(active: Boolean) {
        if (!gyroSupported) return
        if (active) {
            syncAirMouseSettings(settings.value)
            airMouseController.start()
        }
        airMouseController.isPointing = active
        _isAirMouseActive.value = active
    }

    fun calibrateAirMouse() {
        if (!gyroSupported) return
        airMouseController.start()
        _isCalibrating.value = true
        airMouseController.startCalibration()
    }

    fun onAppPaused() {
        setAirMouseActive(false)
        airMouseController.stop()
    }

    fun onAppResumed() {
        refreshTargets()
        if (_selectedTab.value == RemoteTab.AIR) {
            syncAirMouseSettings(settings.value)
            airMouseController.start()
        }
    }

    private fun syncAirMouseSettings(s: AppSettings) {
        airMouseController.sensitivity = s.airMouseSensitivity
        airMouseController.invertY = s.airMouseInvertY
    }

    fun setSettingsVisible(visible: Boolean) {
        _showSettings.value = visible
    }

    fun setAboutVisible(visible: Boolean) {
        _showAbout.value = visible
    }

    fun selectTransport(kind: TransportKind) {
        transportManager.selectTransport(kind)
    }

    fun refreshTargets() {
        activeTransport.value.refreshTargets()
    }

    fun connect(target: TargetDevice) {
        activeTransport.value.connect(target)
    }

    fun disconnect() {
        setAirMouseActive(false)
        _isDragLocked.value = false
        pressedButtonsMask = 0
        activeTransport.value.sendMouseButtons(0)
        activeTransport.value.disconnect()
    }

    fun selectTargetOs(os: TargetOs) {
        settingsRepo.update { current ->
            if (current.targetOs == os) {
                current
            } else {
                current.copy(
                    targetOs = os,
                    naturalScroll = os.defaultNaturalScroll
                )
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepo.update(transform)
        syncAirMouseSettings(settings.value)
    }

    // Trackpad actions
    fun moveCursor(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        activeTransport.value.sendMouseMove(dx, dy, 0, 0)
    }

    fun scroll(vertical: Int, horizontal: Int = 0) {
        if (vertical == 0 && horizontal == 0) return
        val sign = if (settings.value.naturalScroll) 1 else -1
        // HID wheel positive scrolls up; pulling finger down should scroll up on natural scrolling
        val adjustedV = vertical * sign
        val adjustedH = horizontal * (-sign)
        activeTransport.value.sendMouseMove(0, 0, adjustedV, adjustedH)
    }

    fun clickLeft() {
        if (_isDragLocked.value) {
            toggleDragLock()
            return
        }
        activeTransport.value.clickMouseButton(HidDescriptor.BUTTON_LEFT)
    }

    fun clickRight() {
        activeTransport.value.clickMouseButton(HidDescriptor.BUTTON_RIGHT)
    }

    fun clickMiddle() {
        activeTransport.value.clickMouseButton(HidDescriptor.BUTTON_MIDDLE)
    }

    fun setButtonPressed(buttonMask: Int, pressed: Boolean) {
        pressedButtonsMask = if (pressed) {
            pressedButtonsMask or buttonMask
        } else {
            pressedButtonsMask and buttonMask.inv()
        }
        if (buttonMask == HidDescriptor.BUTTON_LEFT && !pressed && _isDragLocked.value) {
            _isDragLocked.value = false
        }
        val effective = if (_isDragLocked.value) pressedButtonsMask or HidDescriptor.BUTTON_LEFT else pressedButtonsMask
        activeTransport.value.sendMouseButtons(effective)
    }

    fun toggleDragLock() {
        val next = !_isDragLocked.value
        _isDragLocked.value = next
        val effective = if (next) pressedButtonsMask or HidDescriptor.BUTTON_LEFT else pressedButtonsMask and HidDescriptor.BUTTON_LEFT.inv()
        pressedButtonsMask = if (next) pressedButtonsMask or HidDescriptor.BUTTON_LEFT else pressedButtonsMask and HidDescriptor.BUTTON_LEFT.inv()
        activeTransport.value.sendMouseButtons(effective)
    }

    // Keyboard actions
    fun cycleModifier(which: String) {
        fun next(state: ModifierState): ModifierState = when (state) {
            ModifierState.OFF -> ModifierState.LATCHED
            ModifierState.LATCHED -> ModifierState.LOCKED
            ModifierState.LOCKED -> ModifierState.OFF
        }
        _modifiers.value = when (which) {
            "ctrl" -> _modifiers.value.copy(ctrl = next(_modifiers.value.ctrl))
            "shift" -> _modifiers.value.copy(shift = next(_modifiers.value.shift))
            "alt" -> _modifiers.value.copy(alt = next(_modifiers.value.alt))
            "gui" -> _modifiers.value.copy(gui = next(_modifiers.value.gui))
            else -> _modifiers.value
        }
    }

    fun clearModifiers() {
        _modifiers.value = ActiveModifiers()
    }

    fun pressKey(keyCode: Int, extraModifiers: Int = 0) {
        val combined = _modifiers.value.toBitmask() or extraModifiers
        activeTransport.value.sendKeyPress(combined, keyCode)
        _modifiers.value = _modifiers.value.afterKeyPress()
    }

    fun pressShortcut(preset: ShortcutPreset) {
        activeTransport.value.sendKeyPress(preset.modifiers, preset.keyCode)
        _modifiers.value = _modifiers.value.afterKeyPress()
    }

    fun sendLiveChar(ch: Char) {
        val stroke = HidKeyMap.charToStroke(ch) ?: return
        val combined = _modifiers.value.toBitmask() or stroke.modifiers
        activeTransport.value.sendKeyPress(combined, stroke.keyCode)
        _modifiers.value = _modifiers.value.afterKeyPress()
    }

    fun sendTextBatch(text: String) {
        activeTransport.value.sendText(text)
    }

    fun sendMediaKey(usageId: Int) {
        activeTransport.value.sendMediaKey(usageId)
    }

    fun onBluetoothPermissionsChanged() {
        transportManager.bluetoothTransport.start()
    }

    override fun onCleared() {
        super.onCleared()
        airMouseController.stop()
        activeTransport.value.sendMouseButtons(0)
    }
}
