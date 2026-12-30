package com.airdeck.remote.data

import android.content.Context
import android.content.SharedPreferences
import com.airdeck.remote.model.AppSettings
import com.airdeck.remote.model.TargetOs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val osName = prefs.getString(KEY_TARGET_OS, TargetOs.WINDOWS.name)
        val os = TargetOs.entries.firstOrNull { it.name == osName } ?: TargetOs.WINDOWS
        return AppSettings(
            targetOs = os,
            themeMode = prefs.getString(KEY_THEME_MODE, "MIDNIGHT") ?: "MIDNIGHT",
            accentColor = prefs.getString(KEY_ACCENT_COLOR, "CYAN") ?: "CYAN",
            pointerSensitivity = prefs.getFloat(KEY_POINTER_SENSITIVITY, 1.6f).coerceIn(0.5f, 3.5f),
            scrollSpeed = prefs.getFloat(KEY_SCROLL_SPEED, 1.2f).coerceIn(0.5f, 3.0f),
            airMouseSensitivity = prefs.getFloat(KEY_AIR_MOUSE_SENSITIVITY, 1.6f).coerceIn(0.5f, 3.5f),
            airMouseInvertY = prefs.getBoolean(KEY_AIR_MOUSE_INVERT_Y, false),
            naturalScroll = prefs.getBoolean(KEY_NATURAL_SCROLL, os.defaultNaturalScroll),
            tapToClick = prefs.getBoolean(KEY_TAP_TO_CLICK, true),
            twoFingerRightClick = prefs.getBoolean(KEY_TWO_FINGER_RIGHT_CLICK, true),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, true),
            lastConnectedAddress = prefs.getString(KEY_LAST_CONNECTED_ADDRESS, null)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_TARGET_OS, next.targetOs.name)
            .putString(KEY_THEME_MODE, next.themeMode)
            .putString(KEY_ACCENT_COLOR, next.accentColor)
            .putFloat(KEY_POINTER_SENSITIVITY, next.pointerSensitivity)
            .putFloat(KEY_SCROLL_SPEED, next.scrollSpeed)
            .putFloat(KEY_AIR_MOUSE_SENSITIVITY, next.airMouseSensitivity)
            .putBoolean(KEY_AIR_MOUSE_INVERT_Y, next.airMouseInvertY)
            .putBoolean(KEY_NATURAL_SCROLL, next.naturalScroll)
            .putBoolean(KEY_TAP_TO_CLICK, next.tapToClick)
            .putBoolean(KEY_TWO_FINGER_RIGHT_CLICK, next.twoFingerRightClick)
            .putBoolean(KEY_HAPTIC_FEEDBACK, next.hapticFeedback)
            .putBoolean(KEY_KEEP_SCREEN_AWAKE, next.keepScreenAwake)
            .putString(KEY_LAST_CONNECTED_ADDRESS, next.lastConnectedAddress)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "airdeck_settings"
        private const val KEY_TARGET_OS = "target_os"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ACCENT_COLOR = "accent_color"
        private const val KEY_POINTER_SENSITIVITY = "pointer_sensitivity"
        private const val KEY_SCROLL_SPEED = "scroll_speed"
        private const val KEY_AIR_MOUSE_SENSITIVITY = "air_mouse_sensitivity"
        private const val KEY_AIR_MOUSE_INVERT_Y = "air_mouse_invert_y"
        private const val KEY_NATURAL_SCROLL = "natural_scroll"
        private const val KEY_TAP_TO_CLICK = "tap_to_click"
        private const val KEY_TWO_FINGER_RIGHT_CLICK = "two_finger_right_click"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback"
        private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        private const val KEY_LAST_CONNECTED_ADDRESS = "last_connected_address"
    }
}
