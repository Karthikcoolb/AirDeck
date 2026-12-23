package com.airdeck.remote.hid

/**
 * USB HID Usage IDs (Usage Page 0x07 Keyboard/Keypad and 0x0C Consumer Control)
 * plus US-ANSI ASCII character mapping.
 */
object HidKeyCodes {
    // Modifier bitmask (Report ID 1, byte 0)
    const val MOD_NONE = 0x00
    const val MOD_LCTRL = 0x01
    const val MOD_LSHIFT = 0x02
    const val MOD_LALT = 0x04
    const val MOD_LGUI = 0x08
    const val MOD_RCTRL = 0x10
    const val MOD_RSHIFT = 0x20
    const val MOD_RALT = 0x40
    const val MOD_RGUI = 0x80

    // Letters
    const val KEY_A = 0x04
    const val KEY_B = 0x05
    const val KEY_C = 0x06
    const val KEY_D = 0x07
    const val KEY_E = 0x08
    const val KEY_F = 0x09
    const val KEY_G = 0x0A
    const val KEY_H = 0x0B
    const val KEY_I = 0x0C
    const val KEY_J = 0x0D
    const val KEY_K = 0x0E
    const val KEY_L = 0x0F
    const val KEY_M = 0x10
    const val KEY_N = 0x11
    const val KEY_O = 0x12
    const val KEY_P = 0x13
    const val KEY_Q = 0x14
    const val KEY_R = 0x15
    const val KEY_S = 0x16
    const val KEY_T = 0x17
    const val KEY_U = 0x18
    const val KEY_V = 0x19
    const val KEY_W = 0x1A
    const val KEY_X = 0x1B
    const val KEY_Y = 0x1C
    const val KEY_Z = 0x1D

    // Digits
    const val KEY_1 = 0x1E
    const val KEY_2 = 0x1F
    const val KEY_3 = 0x20
    const val KEY_4 = 0x21
    const val KEY_5 = 0x22
    const val KEY_6 = 0x23
    const val KEY_7 = 0x24
    const val KEY_8 = 0x25
    const val KEY_9 = 0x26
    const val KEY_0 = 0x27

    // Control & editing
    const val KEY_ENTER = 0x28
    const val KEY_ESC = 0x29
    const val KEY_BACKSPACE = 0x2A
    const val KEY_TAB = 0x2B
    const val KEY_SPACE = 0x2C
    const val KEY_MINUS = 0x2D
    const val KEY_EQUAL = 0x2E
    const val KEY_LEFT_BRACKET = 0x2F
    const val KEY_RIGHT_BRACKET = 0x30
    const val KEY_BACKSLASH = 0x31
    const val KEY_SEMICOLON = 0x33
    const val KEY_APOSTROPHE = 0x34
    const val KEY_GRAVE = 0x35
    const val KEY_COMMA = 0x36
    const val KEY_PERIOD = 0x37
    const val KEY_SLASH = 0x38
    const val KEY_CAPS_LOCK = 0x39

    // Function keys
    const val KEY_F1 = 0x3A
    const val KEY_F2 = 0x3B
    const val KEY_F3 = 0x3C
    const val KEY_F4 = 0x3D
    const val KEY_F5 = 0x3E
    const val KEY_F6 = 0x3F
    const val KEY_F7 = 0x40
    const val KEY_F8 = 0x41
    const val KEY_F9 = 0x42
    const val KEY_F10 = 0x43
    const val KEY_F11 = 0x44
    const val KEY_F12 = 0x45

    // Navigation
    const val KEY_PRINT_SCREEN = 0x46
    const val KEY_INSERT = 0x49
    const val KEY_HOME = 0x4A
    const val KEY_PAGE_UP = 0x4B
    const val KEY_DELETE = 0x4C
    const val KEY_END = 0x4D
    const val KEY_PAGE_DOWN = 0x4E
    const val KEY_RIGHT = 0x4F
    const val KEY_LEFT = 0x50
    const val KEY_DOWN = 0x51
    const val KEY_UP = 0x52

    // Consumer Control usages (Usage Page 0x0C, Report ID 3)
    const val MEDIA_NEXT = 0x00B5
    const val MEDIA_PREVIOUS = 0x00B6
    const val MEDIA_STOP = 0x00B7
    const val MEDIA_PLAY_PAUSE = 0x00CD
    const val MEDIA_MUTE = 0x00E2
    const val MEDIA_VOLUME_UP = 0x00E9
    const val MEDIA_VOLUME_DOWN = 0x00EA
    const val MEDIA_BRIGHTNESS_UP = 0x006F
    const val MEDIA_BRIGHTNESS_DOWN = 0x0070
    const val AC_SEARCH = 0x0221
    const val AC_HOME = 0x0223
    const val AC_BACK = 0x0224
    const val CHANNEL_UP = 0x009C
    const val CHANNEL_DOWN = 0x009D
}

data class HidKeyStroke(
    val modifiers: Int,
    val keyCode: Int
)

object HidKeyMap {
    fun charToStroke(ch: Char): HidKeyStroke? = when (ch) {
        in 'a'..'z' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_A + (ch - 'a'))
        in 'A'..'Z' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_A + (ch - 'A'))
        in '1'..'9' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_1 + (ch - '1'))
        '0' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_0)
        '\n', '\r' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER)
        '\t' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_TAB)
        '\b' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_BACKSPACE)
        ' ' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SPACE)
        '!' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_1)
        '@' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_2)
        '#' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_3)
        '$' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_4)
        '%' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_5)
        '^' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_6)
        '&' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_7)
        '*' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_8)
        '(' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_9)
        ')' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_0)
        '-' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_MINUS)
        '_' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_MINUS)
        '=' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_EQUAL)
        '+' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_EQUAL)
        '[' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_LEFT_BRACKET)
        '{' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_LEFT_BRACKET)
        ']' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_RIGHT_BRACKET)
        '}' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_RIGHT_BRACKET)
        '\\' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_BACKSLASH)
        '|' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_BACKSLASH)
        ';' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SEMICOLON)
        ':' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_SEMICOLON)
        '\'' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_APOSTROPHE)
        '"' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_APOSTROPHE)
        '`' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_GRAVE)
        '~' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_GRAVE)
        ',' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_COMMA)
        '<' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_COMMA)
        '.' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_PERIOD)
        '>' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_PERIOD)
        '/' -> HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SLASH)
        '?' -> HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_SLASH)
        else -> null
    }
}
