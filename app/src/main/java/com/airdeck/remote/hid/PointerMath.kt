package com.airdeck.remote.hid

import kotlin.math.hypot
import kotlin.math.truncate

/**
 * Pure Kotlin trackpad pointer & scroll math.
 * Combines sensitivity scaling, precision mode, velocity-aware acceleration, light EMA smoothing,
 * and sub-pixel fractional remainder accumulation so slow movements stay crisp and fast swipes
 * cover the screen effortlessly.
 */
class PointerProcessor {
    private var accumX = 0f
    private var accumY = 0f
    private var smoothX = 0f
    private var smoothY = 0f
    private var accumScrollV = 0f
    private var accumScrollH = 0f

    fun reset() {
        accumX = 0f
        accumY = 0f
        smoothX = 0f
        smoothY = 0f
        accumScrollV = 0f
        accumScrollH = 0f
    }

    fun processMove(
        rawDx: Float,
        rawDy: Float,
        sensitivity: Float,
        precisionMode: Boolean = false
    ): Pair<Int, Int> {
        val mag = hypot(rawDx, rawDy)
        val accel = 1f + (mag / 180f).coerceIn(0f, 1f) * 0.55f
        val modeFactor = if (precisionMode) 0.42f else 1f
        val gain = sensitivity * 0.85f * accel * modeFactor

        val scaledX = rawDx * gain
        val scaledY = rawDy * gain

        // Light adaptive smoothing: steadier at slow speeds, snappy on fast flicks
        val alpha = 0.28f * (1f - (mag / 180f).coerceIn(0f, 1f) * 0.7f)
        smoothX = smoothX * alpha + scaledX * (1f - alpha)
        smoothY = smoothY * alpha + scaledY * (1f - alpha)

        accumX += smoothX
        accumY += smoothY
        val outX = truncate(accumX).toInt()
        val outY = truncate(accumY).toInt()
        accumX -= outX
        accumY -= outY
        return outX to outY
    }

    fun processScroll(
        rawDx: Float,
        rawDy: Float,
        scrollSpeed: Float
    ): Pair<Int, Int> {
        val pxPerStep = (54f - ((scrollSpeed.coerceIn(0.5f, 3.0f) - 0.5f) / 2.5f) * 38f)
            .coerceIn(14f, 54f)
        accumScrollV += rawDy / pxPerStep
        accumScrollH += rawDx / pxPerStep

        val outV = truncate(accumScrollV).toInt()
        val outH = truncate(accumScrollH).toInt()
        accumScrollV -= outV
        accumScrollH -= outH
        return outV to outH
    }
}
