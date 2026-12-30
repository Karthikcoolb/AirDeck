package com.airdeck.remote.model

import com.airdeck.remote.hid.HidKeyCodes

enum class TargetOs(
    val displayName: String,
    val ctrlLabel: String,
    val altLabel: String,
    val superLabel: String,
    val defaultNaturalScroll: Boolean
) {
    WINDOWS(
        displayName = "Windows",
        ctrlLabel = "Ctrl",
        altLabel = "Alt",
        superLabel = "Win",
        defaultNaturalScroll = false
    ),
    MACOS(
        displayName = "macOS",
        ctrlLabel = "⌃ Ctrl",
        altLabel = "⌥ Opt",
        superLabel = "⌘ Cmd",
        defaultNaturalScroll = true
    ),
    ANDROID_TV(
        displayName = "Android TV",
        ctrlLabel = "Ctrl",
        altLabel = "Alt",
        superLabel = "Home",
        defaultNaturalScroll = false
    )
}

enum class ModifierState {
    OFF,
    LATCHED,
    LOCKED
}

data class AppSettings(
    val targetOs: TargetOs = TargetOs.WINDOWS,
    val themeMode: String = "MIDNIGHT",
    val accentColor: String = "CYAN",
    val pointerSensitivity: Float = 1.6f,
    val scrollSpeed: Float = 1.2f,
    val airMouseSensitivity: Float = 1.6f,
    val airMouseInvertY: Boolean = false,
    val naturalScroll: Boolean = false,
    val tapToClick: Boolean = true,
    val twoFingerRightClick: Boolean = true,
    val hapticFeedback: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val lastConnectedAddress: String? = null
)

data class HidLedState(
    val numLock: Boolean = false,
    val capsLock: Boolean = false,
    val scrollLock: Boolean = false
) {
    companion object {
        fun fromReportByte(value: Int): HidLedState = HidLedState(
            numLock = (value and 0x01) != 0,
            capsLock = (value and 0x02) != 0,
            scrollLock = (value and 0x04) != 0
        )
    }
}

data class ShortcutPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val modifiers: Int,
    val keyCode: Int
)

object ShortcutPresets {
    fun forOs(os: TargetOs): List<ShortcutPreset> = when (os) {
        TargetOs.WINDOWS -> listOf(
            ShortcutPreset("copy", "Copy", "Ctrl+C", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_C),
            ShortcutPreset("paste", "Paste", "Ctrl+V", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_V),
            ShortcutPreset("cut", "Cut", "Ctrl+X", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_X),
            ShortcutPreset("undo", "Undo", "Ctrl+Z", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_Z),
            ShortcutPreset("redo", "Redo", "Ctrl+Y", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_Y),
            ShortcutPreset("select_all", "All", "Ctrl+A", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_A),
            ShortcutPreset("switch_app", "Switch", "Alt+Tab", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_TAB),
            ShortcutPreset("desktop", "Desktop", "Win+D", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_D),
            ShortcutPreset("close", "Close", "Alt+F4", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_F4),
            ShortcutPreset("lock", "Lock", "Win+L", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_L),
            ShortcutPreset(
                "task_mgr",
                "Tasks",
                "Ctrl+Shift+Esc",
                HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT,
                HidKeyCodes.KEY_ESC
            ),
            ShortcutPreset("save", "Save", "Ctrl+S", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_S)
        )

        TargetOs.MACOS -> listOf(
            ShortcutPreset("copy", "Copy", "⌘C", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_C),
            ShortcutPreset("paste", "Paste", "⌘V", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_V),
            ShortcutPreset("cut", "Cut", "⌘X", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_X),
            ShortcutPreset("undo", "Undo", "⌘Z", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_Z),
            ShortcutPreset(
                "redo",
                "Redo",
                "⌘⇧Z",
                HidKeyCodes.MOD_LGUI or HidKeyCodes.MOD_LSHIFT,
                HidKeyCodes.KEY_Z
            ),
            ShortcutPreset("select_all", "All", "⌘A", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_A),
            ShortcutPreset("switch_app", "Switch", "⌘Tab", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_TAB),
            ShortcutPreset("spotlight", "Search", "⌘Space", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_SPACE),
            ShortcutPreset("close", "Close", "⌘W", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_W),
            ShortcutPreset("quit", "Quit", "⌘Q", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_Q),
            ShortcutPreset(
                "lock",
                "Lock",
                "⌃⌘Q",
                HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LGUI,
                HidKeyCodes.KEY_Q
            ),
            ShortcutPreset(
                "force_quit",
                "Force Quit",
                "⌘⌥Esc",
                HidKeyCodes.MOD_LGUI or HidKeyCodes.MOD_LALT,
                HidKeyCodes.KEY_ESC
            )
        )

        TargetOs.ANDROID_TV -> listOf(
            ShortcutPreset("select", "OK", "Enter", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER),
            ShortcutPreset("back", "Back", "Esc", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ESC),
            ShortcutPreset("space", "Play/Pause", "Space", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SPACE),
            ShortcutPreset("left", "Left", "←", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_LEFT),
            ShortcutPreset("up", "Up", "↑", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_UP),
            ShortcutPreset("right", "Right", "→", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_RIGHT),
            ShortcutPreset("down", "Down", "↓", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_DOWN),
            ShortcutPreset("del", "Delete", "Bksp", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_BACKSPACE),
            ShortcutPreset("tab", "Next Item", "Tab", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_TAB)
        )
    }
}
