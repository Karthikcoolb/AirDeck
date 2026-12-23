package com.airdeck.remote.hid

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Wraps Android's hardware gyroscope + gravity/accelerometer sensors and emits smoothed
 * HID relative mouse deltas via [AirMouseProcessor].
 */
class AirMouseController(
    context: Context,
    private val onMove: (dx: Int, dy: Int) -> Unit,
    private val onCalibrationDone: () -> Unit = {}
) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val gyroSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val gravitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelSensor: Sensor? =
        if (gravitySensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    val isSupported: Boolean = gyroSensor != null && sensorManager != null

    private val processor = AirMouseProcessor()
    private var running = false
    private var lastTimestampNs = 0L

    @Volatile
    var sensitivity: Float = 1.6f

    @Volatile
    var invertY: Boolean = false

    @Volatile
    var isPointing: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value) {
                    processor.reset()
                    lastTimestampNs = 0L
                }
            }
        }

    private var calibrating = false
    private var calCount = 0
    private var calSumX = 0f
    private var calSumY = 0f
    private var calSumZ = 0f

    fun start() {
        if (running || !isSupported) return
        val sm = sensorManager ?: return
        processor.reset()
        lastTimestampNs = 0L
        sm.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
        gravitySensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        accelSensor?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        running = true
    }

    fun stop() {
        if (!running) return
        sensorManager?.unregisterListener(this)
        running = false
        isPointing = false
        calibrating = false
        lastTimestampNs = 0L
        processor.reset()
    }

    fun startCalibration() {
        if (!isSupported) return
        calibrating = true
        calCount = 0
        calSumX = 0f
        calSumY = 0f
        calSumZ = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        when (ev.sensor.type) {
            Sensor.TYPE_GRAVITY -> {
                processor.updateGravity(ev.values[0], ev.values[1], ev.values[2], filter = false)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                processor.updateGravity(ev.values[0], ev.values[1], ev.values[2], filter = true)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val wx = ev.values[0]
                val wy = ev.values[1]
                val wz = ev.values[2]

                if (calibrating) {
                    calSumX += wx
                    calSumY += wy
                    calSumZ += wz
                    calCount++
                    if (calCount >= CALIBRATION_SAMPLES) {
                        processor.setBias(
                            calSumX / calCount,
                            calSumY / calCount,
                            calSumZ / calCount
                        )
                        calibrating = false
                        processor.reset()
                        onCalibrationDone()
                    }
                    lastTimestampNs = ev.timestamp
                    return
                }

                if (!isPointing) {
                    lastTimestampNs = ev.timestamp
                    return
                }

                val prev = lastTimestampNs
                lastTimestampNs = ev.timestamp
                if (prev == 0L) return

                val dtSec = (ev.timestamp - prev) / 1_000_000_000f
                val (dx, dy) = processor.processSample(
                    wx = wx,
                    wy = wy,
                    wz = wz,
                    dtSeconds = dtSec,
                    sensitivity = sensitivity,
                    invertY = invertY
                )
                if (dx != 0 || dy != 0) {
                    onMove(dx, dy)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val CALIBRATION_SAMPLES = 15
    }
}
