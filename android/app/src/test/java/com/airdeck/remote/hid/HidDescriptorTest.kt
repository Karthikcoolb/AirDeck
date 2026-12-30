package com.airdeck.remote.hid

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HidDescriptorTest {

    @Test
    fun compositeDescriptor_hasBalancedCollectionsAndExpectedReportSizes() {
        val desc = HidDescriptor.COMPOSITE_DESCRIPTOR
        var index = 0
        var depth = 0
        var currentReportId = -1
        var reportSize = 0
        var reportCount = 0
        val inputBitsById = mutableMapOf<Int, Int>()
        val outputBitsById = mutableMapOf<Int, Int>()

        while (index < desc.size) {
            val prefix = desc[index].toInt() and 0xFF
            val sizeCode = prefix and 0x03
            val dataLen = when (sizeCode) {
                3 -> 4
                else -> sizeCode
            }
            val type = (prefix shr 2) and 0x03
            val tag = (prefix shr 4) and 0x0F
            var value = 0
            for (i in 0 until dataLen) {
                value = value or ((desc[index + 1 + i].toInt() and 0xFF) shl (8 * i))
            }
            when (type) {
                0 -> when (tag) { // Main
                    0xA -> depth++ // Collection
                    0xC -> depth-- // End Collection
                    0x8 -> { // Input
                        assertTrue("Input item outside report ID", currentReportId > 0)
                        inputBitsById[currentReportId] =
                            (inputBitsById[currentReportId] ?: 0) + (reportSize * reportCount)
                    }
                    0x9 -> { // Output
                        assertTrue("Output item outside report ID", currentReportId > 0)
                        outputBitsById[currentReportId] =
                            (outputBitsById[currentReportId] ?: 0) + (reportSize * reportCount)
                    }
                }
                1 -> when (tag) { // Global
                    0x7 -> reportSize = value
                    0x8 -> currentReportId = value
                    0x9 -> reportCount = value
                }
            }
            assertTrue("Collection depth went negative at index $index", depth >= 0)
            index += 1 + dataLen
        }

        assertEquals("Collections must be balanced", 0, depth)
        assertEquals(HidDescriptor.KEYBOARD_REPORT_SIZE * 8, inputBitsById[HidDescriptor.REPORT_ID_KEYBOARD])
        assertEquals(8, outputBitsById[HidDescriptor.REPORT_ID_KEYBOARD])
        assertEquals(HidDescriptor.MOUSE_REPORT_SIZE * 8, inputBitsById[HidDescriptor.REPORT_ID_MOUSE])
        assertEquals(HidDescriptor.CONSUMER_REPORT_SIZE * 8, inputBitsById[HidDescriptor.REPORT_ID_CONSUMER])
        assertEquals(HidDescriptor.SYSTEM_REPORT_SIZE * 8, inputBitsById[HidDescriptor.REPORT_ID_SYSTEM])
    }

    @Test
    fun keyboardReport_encodesModifiersAndKeyCode() {
        val report = HidReportBuilder.keyboardReport(
            modifiers = HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT,
            keyCode = HidKeyCodes.KEY_ESC
        )
        assertEquals(HidDescriptor.KEYBOARD_REPORT_SIZE, report.size)
        assertEquals((HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT).toByte(), report[0])
        assertEquals(0.toByte(), report[1])
        assertEquals(HidKeyCodes.KEY_ESC.toByte(), report[2])
        for (i in 3 until report.size) assertEquals(0.toByte(), report[i])
    }

    @Test
    fun chunkedMouseReports_splitsLargeDeltasAccurately() {
        val reports = HidReportBuilder.chunkedMouseReports(
            buttonsMask = HidDescriptor.BUTTON_LEFT,
            dx = 300,
            dy = -200,
            wheel = 5,
            pan = -10
        )
        assertTrue(reports.size >= 3)
        assertEquals(300, reports.sumOf { it[1].toInt() })
        assertEquals(-200, reports.sumOf { it[2].toInt() })
        assertEquals(5, reports.sumOf { it[3].toInt() })
        assertEquals(-10, reports.sumOf { it[4].toInt() })
        reports.forEach {
            assertEquals(HidDescriptor.BUTTON_LEFT.toByte(), it[0])
        }
    }

    @Test
    fun consumerReport_encodesLittleEndianUsage() {
        val report = HidReportBuilder.consumerReport(HidKeyCodes.MEDIA_PLAY_PAUSE)
        assertArrayEquals(byteArrayOf(0xCD.toByte(), 0x00), report)
    }

    @Test
    fun charToStroke_mapsAsciiAndRejectsNonAscii() {
        assertEquals(HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_A), HidKeyMap.charToStroke('a'))
        assertEquals(HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_A), HidKeyMap.charToStroke('A'))
        assertEquals(HidKeyStroke(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_1), HidKeyMap.charToStroke('!'))
        assertEquals(HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SPACE), HidKeyMap.charToStroke(' '))
        assertEquals(HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER), HidKeyMap.charToStroke('\n'))
        assertNotNull(HidKeyMap.charToStroke('~'))
        assertNull(HidKeyMap.charToStroke('₹'))
        assertNull(HidKeyMap.charToStroke('é'))
    }
}
