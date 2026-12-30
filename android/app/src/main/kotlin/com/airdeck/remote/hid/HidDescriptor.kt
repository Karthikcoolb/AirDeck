package com.airdeck.remote.hid

import kotlin.math.abs

/**
 * Standards-compliant composite USB/Bluetooth HID Report Descriptor combining:
 * - Report ID 1: Standard 6KRO Keyboard + 5-bit LED Output report (8 bytes in, 1 byte out)
 * - Report ID 2: 3-Button Relative Mouse with Vertical Wheel & Horizontal AC Pan (5 bytes in)
 * - Report ID 3: Consumer Control / Media Keys (2 bytes in, 16-bit usage ID)
 *
 * Accepted natively by Windows and macOS Bluetooth stacks with zero extra software or drivers.
 */
object HidDescriptor {
    const val REPORT_ID_KEYBOARD: Int = 1
    const val REPORT_ID_MOUSE: Int = 2
    const val REPORT_ID_CONSUMER: Int = 3
    const val REPORT_ID_SYSTEM: Int = 4

    const val KEYBOARD_REPORT_SIZE: Int = 8
    const val MOUSE_REPORT_SIZE: Int = 5
    const val CONSUMER_REPORT_SIZE: Int = 2
    const val SYSTEM_REPORT_SIZE: Int = 1

    const val SYSTEM_POWER_DOWN: Int = 0x01
    const val SYSTEM_SLEEP: Int = 0x02
    const val SYSTEM_WAKE_UP: Int = 0x04

    const val BUTTON_LEFT: Int = 0x01
    const val BUTTON_RIGHT: Int = 0x02
    const val BUTTON_MIDDLE: Int = 0x04

    val COMPOSITE_DESCRIPTOR: ByteArray = byteArrayOf(
        // ------------------------------------------------------------------
        // Report ID 1: Keyboard
        // ------------------------------------------------------------------
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(), // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_KEYBOARD.toByte(), // Report ID (1)
        // Modifier byte (bits 0..7 -> Left Ctrl .. Right GUI)
        0x05.toByte(), 0x07.toByte(), // Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(), // Usage Minimum (Left Control)
        0x29.toByte(), 0xE7.toByte(), // Usage Maximum (Right GUI)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), // Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x95.toByte(), 0x08.toByte(), // Report Count (8)
        0x81.toByte(), 0x02.toByte(), // Input (Data, Variable, Absolute)
        // Reserved byte
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x81.toByte(), 0x01.toByte(), // Input (Constant)
        // LED Output report (5 LEDs + 3 padding bits)
        0x95.toByte(), 0x05.toByte(), // Report Count (5)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x05.toByte(), 0x08.toByte(), // Usage Page (LEDs)
        0x19.toByte(), 0x01.toByte(), // Usage Minimum (Num Lock)
        0x29.toByte(), 0x05.toByte(), // Usage Maximum (Kana)
        0x91.toByte(), 0x02.toByte(), // Output (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x03.toByte(), // Report Size (3)
        0x91.toByte(), 0x01.toByte(), // Output (Constant)
        // 6-key rollover array
        0x95.toByte(), 0x06.toByte(), // Report Count (6)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x73.toByte(), // Logical Maximum (115 / F24)
        0x05.toByte(), 0x07.toByte(), // Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(), // Usage Minimum (0)
        0x29.toByte(), 0x73.toByte(), // Usage Maximum (115 / F24)
        0x81.toByte(), 0x00.toByte(), // Input (Data, Array)
        0xC0.toByte(),                // End Collection

        // ------------------------------------------------------------------
        // Report ID 2: Mouse / Trackpad with Vertical Wheel & Horizontal Pan
        // ------------------------------------------------------------------
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x02.toByte(), // Usage (Mouse)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_MOUSE.toByte(), // Report ID (2)
        0x09.toByte(), 0x01.toByte(), // Usage (Pointer)
        0xA1.toByte(), 0x00.toByte(), // Collection (Physical)
        // 3 Buttons + 5-bit padding
        0x05.toByte(), 0x09.toByte(), // Usage Page (Button)
        0x19.toByte(), 0x01.toByte(), // Usage Minimum (Button 1)
        0x29.toByte(), 0x03.toByte(), // Usage Maximum (Button 3)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), // Logical Maximum (1)
        0x95.toByte(), 0x03.toByte(), // Report Count (3)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x81.toByte(), 0x02.toByte(), // Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x05.toByte(), // Report Size (5)
        0x81.toByte(), 0x01.toByte(), // Input (Constant)
        // Relative X, Y, Vertical Wheel (-127..127)
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x30.toByte(), // Usage (X)
        0x09.toByte(), 0x31.toByte(), // Usage (Y)
        0x09.toByte(), 0x38.toByte(), // Usage (Wheel)
        0x15.toByte(), 0x81.toByte(), // Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(), // Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x95.toByte(), 0x03.toByte(), // Report Count (3)
        0x81.toByte(), 0x06.toByte(), // Input (Data, Variable, Relative)
        // Horizontal Scroll / AC Pan (-127..127)
        0x05.toByte(), 0x0C.toByte(), // Usage Page (Consumer)
        0x0A.toByte(), 0x38.toByte(), 0x02.toByte(), // Usage (AC Pan)
        0x15.toByte(), 0x81.toByte(), // Logical Minimum (-127)
        0x25.toByte(), 0x7F.toByte(), // Logical Maximum (127)
        0x75.toByte(), 0x08.toByte(), // Report Size (8)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x81.toByte(), 0x06.toByte(), // Input (Data, Variable, Relative)
        0xC0.toByte(),                // End Collection (Physical)
        0xC0.toByte(),                // End Collection (Application)

        // ------------------------------------------------------------------
        // Report ID 3: Consumer Control (Media & Volume keys)
        // ------------------------------------------------------------------
        0x05.toByte(), 0x0C.toByte(), // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(), // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_CONSUMER.toByte(), // Report ID (3)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // Logical Maximum (0x03FF)
        0x19.toByte(), 0x00.toByte(), // Usage Minimum (0)
        0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(), // Usage Maximum (0x03FF)
        0x75.toByte(), 0x10.toByte(), // Report Size (16)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x81.toByte(), 0x00.toByte(), // Input (Data, Array)
        0xC0.toByte(),                // End Collection

        // ------------------------------------------------------------------
        // Report ID 4: System Control (Power / Sleep / Wake)
        // ------------------------------------------------------------------
        0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop)
        0x09.toByte(), 0x80.toByte(), // Usage (System Control)
        0xA1.toByte(), 0x01.toByte(), // Collection (Application)
        0x85.toByte(), REPORT_ID_SYSTEM.toByte(), // Report ID (4)
        0x19.toByte(), 0x81.toByte(), // Usage Minimum (System Power Down)
        0x29.toByte(), 0x83.toByte(), // Usage Maximum (System Wake Up)
        0x15.toByte(), 0x00.toByte(), // Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(), // Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(), // Report Size (1)
        0x95.toByte(), 0x03.toByte(), // Report Count (3)
        0x81.toByte(), 0x02.toByte(), // Input (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(), // Report Count (1)
        0x75.toByte(), 0x05.toByte(), // Report Size (5)
        0x81.toByte(), 0x03.toByte(), // Input (Constant)
        0xC0.toByte()                 // End Collection
    )
}

object HidReportBuilder {
    val EMPTY_KEYBOARD_REPORT: ByteArray = ByteArray(HidDescriptor.KEYBOARD_REPORT_SIZE)
    val EMPTY_CONSUMER_REPORT: ByteArray = ByteArray(HidDescriptor.CONSUMER_REPORT_SIZE)
    val EMPTY_SYSTEM_REPORT: ByteArray = ByteArray(HidDescriptor.SYSTEM_REPORT_SIZE)

    fun keyboardReport(modifiers: Int, keyCode: Int): ByteArray = ByteArray(HidDescriptor.KEYBOARD_REPORT_SIZE).apply {
        this[0] = (modifiers and 0xFF).toByte()
        this[1] = 0x00
        this[2] = (keyCode and 0xFF).toByte()
    }

    fun mouseReport(buttonsMask: Int, dx: Int, dy: Int, wheel: Int = 0, pan: Int = 0): ByteArray =
        ByteArray(HidDescriptor.MOUSE_REPORT_SIZE).apply {
            this[0] = (buttonsMask and 0x07).toByte()
            this[1] = dx.coerceIn(-127, 127).toByte()
            this[2] = dy.coerceIn(-127, 127).toByte()
            this[3] = wheel.coerceIn(-127, 127).toByte()
            this[4] = pan.coerceIn(-127, 127).toByte()
        }

    /**
     * Splits large relative movements into one or more valid HID reports within [-127, 127].
     */
    fun chunkedMouseReports(
        buttonsMask: Int,
        dx: Int,
        dy: Int,
        wheel: Int = 0,
        pan: Int = 0
    ): List<ByteArray> {
        var rx = dx
        var ry = dy
        var rw = wheel
        var rp = pan
        if (abs(rx) <= 127 && abs(ry) <= 127 && abs(rw) <= 127 && abs(rp) <= 127) {
            return listOf(mouseReport(buttonsMask, rx, ry, rw, rp))
        }
        val reports = mutableListOf<ByteArray>()
        while (rx != 0 || ry != 0 || rw != 0 || rp != 0) {
            val stepX = rx.coerceIn(-127, 127)
            val stepY = ry.coerceIn(-127, 127)
            val stepW = rw.coerceIn(-127, 127)
            val stepP = rp.coerceIn(-127, 127)
            reports.add(mouseReport(buttonsMask, stepX, stepY, stepW, stepP))
            rx -= stepX
            ry -= stepY
            rw -= stepW
            rp -= stepP
        }
        return reports
    }

    fun consumerReport(usageId: Int): ByteArray = ByteArray(HidDescriptor.CONSUMER_REPORT_SIZE).apply {
        this[0] = (usageId and 0xFF).toByte()
        this[1] = ((usageId shr 8) and 0xFF).toByte()
    }

    fun systemReport(mask: Int): ByteArray = byteArrayOf((mask and 0x07).toByte())
}
