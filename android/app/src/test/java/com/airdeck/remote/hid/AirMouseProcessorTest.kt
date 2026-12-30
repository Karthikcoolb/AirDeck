package com.airdeck.remote.hid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AirMouseProcessorTest {

    @Test
    fun flatGrip_turningRightMovesCursorRight() {
        val processor = AirMouseProcessor()
        // Flat face-up on Android reads (0, 0, +9.81) on gravity/accelerometer sensor
        processor.updateGravity(0f, 0f, 9.81f, filter = false)
        // Rotating top edge clockwise from above (turning right) produces negative wz
        val (dx, dy) = processor.processSample(
            wx = 0f,
            wy = 0f,
            wz = -1.2f,
            dtSeconds = 0.02f,
            sensitivity = 1.6f
        )
        assertTrue("Expected positive dx when turning right (flat grip), got $dx", dx > 0)
        assertEquals(0, dy)
    }

    @Test
    fun uprightGrip_turningRightMovesCursorRight() {
        val processor = AirMouseProcessor()
        // Upright portrait reads (0, +9.81, 0) on Android gravity sensor
        processor.updateGravity(0f, 9.81f, 0f, filter = false)
        // Rotating top/back edge right (clockwise from above) produces negative wy
        val (dx, dy) = processor.processSample(
            wx = 0f,
            wy = -1.2f,
            wz = 0f,
            dtSeconds = 0.02f,
            sensitivity = 1.6f
        )
        assertTrue("Expected positive dx when turning right (upright grip), got $dx", dx > 0)
        assertEquals(0, dy)
    }

    @Test
    fun tiltedGrip_projectsYawOntoRoomVerticalAxis() {
        val processor = AirMouseProcessor()
        // ~45 degree remote grip facing TV
        processor.updateGravity(0f, 6.93f, 6.93f, filter = false)
        val (dx, _) = processor.processSample(
            wx = 0f,
            wy = -0.8f,
            wz = -0.8f,
            dtSeconds = 0.02f,
            sensitivity = 1.6f
        )
        assertTrue("Expected positive dx when turning right at 45 deg grip, got $dx", dx > 0)
    }

    @Test
    fun tiltingUpMovesCursorUpAndInvertYFlipsDirection() {
        val normal = AirMouseProcessor()
        normal.updateGravity(0f, 0f, 9.81f, filter = false)
        // Tilting nose up produces positive wx -> negative dy (screen up)
        val (_, dyNormal) = normal.processSample(1.0f, 0f, 0f, dtSeconds = 0.02f, invertY = false)
        assertTrue("Expected negative dy (up), got $dyNormal", dyNormal < 0)

        val inverted = AirMouseProcessor()
        inverted.updateGravity(0f, 0f, 9.81f, filter = false)
        val (_, dyInverted) = inverted.processSample(1.0f, 0f, 0f, dtSeconds = 0.02f, invertY = true)
        assertTrue("Expected positive dy when Y inverted, got $dyInverted", dyInverted > 0)
    }

    @Test
    fun deadzoneSuppressesMicroJitterAndBiasCalibrationCancelsDrift() {
        val processor = AirMouseProcessor()
        processor.updateGravity(0f, 0f, 9.81f, filter = false)
        assertEquals(0 to 0, processor.processSample(0.01f, -0.01f, 0.01f, dtSeconds = 0.02f))

        // Simulate steady +0.25 rad/s sensor drift cancelled out by bias calibration
        processor.setBias(0.25f, 0f, -0.25f)
        assertEquals(0 to 0, processor.processSample(0.25f, 0f, -0.25f, dtSeconds = 0.02f))
    }

    @Test
    fun tvConsumerCodes_fitInsideDescriptorRange() {
        val maxConsumerUsage = 0x03FF
        val codes = listOf(
            HidKeyCodes.AC_BACK,
            HidKeyCodes.AC_HOME,
            HidKeyCodes.AC_SEARCH,
            HidKeyCodes.CHANNEL_UP,
            HidKeyCodes.CHANNEL_DOWN
        )
        codes.forEach { code ->
            assertTrue("Usage $code exceeds descriptor max $maxConsumerUsage", code in 1..maxConsumerUsage)
        }
    }
}
