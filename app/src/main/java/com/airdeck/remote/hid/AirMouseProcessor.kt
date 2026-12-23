package com.airdeck.remote.hid

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.math.truncate

/**
 * Pure Kotlin air-mouse gyroscope math (LG Magic Remote style).
 *
 * Projects the device's angular velocity vector (rad/s from TYPE_GYROSCOPE) onto the unit
 * gravity vector (from TYPE_GRAVITY or low-pass filtered TYPE_ACCELEROMETER) so left/right
 * cursor steering always follows the room's true vertical axis regardless of whether the phone
 * is held flat, tilted at ~35 degrees, or upright.
 */
class AirMouseProcessor {
    private var gravX = 0f
    private var gravY = 0f
    private var gravZ = -9.81f
    private var hasGravity = false

    private var smoothX = 0f
    private var smoothY = 0f
    private var accumX = 0f
    private var accumY = 0f

    // Simple stationary bias offsets (rad/s) updated via recalibrate/drift estimation
    private var biasX = 0f
    private var biasY = 0f
    private var biasZ = 0f

    fun reset() {
        smoothX = 0f
        smoothY = 0f
        accumX = 0f
        accumY = 0f
    }

    fun setBias(bx: Float, by: Float, bz: Float) {
        biasX = bx
        biasY = by
        biasZ = bz
    }

    fun clearBias() {
        biasX = 0f
        biasY = 0f
        biasZ = 0f
    }

    /**
     * Updates the gravity direction estimate. For raw accelerometer input, set [filter] = true
     * so linear hand motion is damped out via a low-pass filter.
     */
    fun updateGravity(gx: Float, gy: Float, gz: Float, filter: Boolean = false) {
        if (!hasGravity || !filter) {
            gravX = gx
            gravY = gy
            gravZ = gz
            hasGravity = true
        } else {
            val alpha = 0.85f
            gravX = gravX * alpha + gx * (1f - alpha)
            gravY = gravY * alpha + gy * (1f - alpha)
            gravZ = gravZ * alpha + gz * (1f - alpha)
        }
    }

    /**
     * Converts a single gyroscope sample into integer HID relative mouse deltas `(dx, dy)`.
     *
     * @param wx, wy, wz Angular velocity in rad/s in Android device portrait coordinates.
     * @param dtSeconds Time delta since previous sample in seconds.
     * @param sensitivity User air-mouse speed multiplier (0.5f..3.5f).
     * @param deadzoneRadPerSec Ignore micro hand tremor below this magnitude (rad/s).
     * @param invertY Invert vertical cursor movement if desired.
     */
    fun processSample(
        wx: Float,
        wy: Float,
        wz: Float,
        dtSeconds: Float,
        sensitivity: Float = 1.6f,
        deadzoneRadPerSec: Float = 0.035f,
        invertY: Boolean = false
    ): Pair<Int, Int> {
        val dt = dtSeconds.coerceIn(0.001f, 0.08f)

        val cx = wx - biasX
        val cy = wy - biasY
        val cz = wz - biasZ

        // Unit gravity vector pointing straight DOWN in the room (matches Android SensorManager convention:
        // flat face-up reads (0, 0, +9.81) on accelerometer/gravity sensor because of upward normal force!
        // Negate sensor reading to get true downward gravity vector.)
        val gMag = sqrt(gravX * gravX + gravY * gravY + gravZ * gravZ)
        val yawRateRad = if (hasGravity && gMag > 1.0f) {
            val downX = -gravX / gMag
            val downY = -gravY / gMag
            val downZ = -gravZ / gMag
            // Right-hand thumb pointing DOWN curls clockwise (turning pointer RIGHT).
            cx * downX + cy * downY + cz * downZ
        } else {
            // Default fallback assumes flat face-up grip
            -cz
        }

        // Pitch: right-hand rule around +X (right) curls from +Y (top) toward +Z (face).
        // Tilting top edge UP produces positive cx -> cursor moves UP (-dy in screen coords).
        val pitchRateRad = -cx

        val mag = hypot(yawRateRad, pitchRateRad)
        if (mag < deadzoneRadPerSec) {
            // Gently decay smoothing while holding steady so pointer stops crisply
            smoothX *= 0.4f
            smoothY *= 0.4f
            return 0 to 0
        }

        // Remove deadzone smoothly so movement starts without a sudden jump
        val activeScale = (mag - deadzoneRadPerSec) / mag
        val effectiveYaw = yawRateRad * activeScale
        val effectivePitch = (if (invertY) -pitchRateRad else pitchRateRad) * activeScale

        // Dynamic velocity curve: steady for small buttons, snappy for sweeping across a big TV
        val accel = 1f + (mag / 2.2f).coerceIn(0f, 1.4f)
        val pxPerRad = 620f * sensitivity.coerceIn(0.5f, 3.5f) * accel

        val rawDx = effectiveYaw * dt * pxPerRad
        val rawDy = effectivePitch * dt * pxPerRad

        // Adaptive smoothing: calm at small angles, instant on fast swings
        val alpha = 0.35f * (1f - (mag / 2.5f).coerceIn(0f, 0.72f))
        smoothX = smoothX * alpha + rawDx * (1f - alpha)
        smoothY = smoothY * alpha + rawDy * (1f - alpha)

        // Guard against any sensor spike
        if (abs(smoothX) > 250f || abs(smoothY) > 250f) {
            return 0 to 0
        }

        accumX += smoothX
        accumY += smoothY
        val outX = truncate(accumX).toInt()
        val outY = truncate(accumY).toInt()
        accumX -= outX
        accumY -= outY
        return outX to outY
    }
}
