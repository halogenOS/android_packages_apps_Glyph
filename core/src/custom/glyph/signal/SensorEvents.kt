/*
 * SPDX-License-Identifier: Apache-2.0
 * SPDX-FileCopyrightText: 2026 The halogenOS Project
 */
package custom.glyph.signal

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.TriggerEvent
import android.hardware.TriggerEventListener
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val TAG = "SensorEvents"

/**
 * The values of every event from the sensor with this string type, for as long as the flow is
 * collected. Sensors are found by name because vendors reuse the numeric types beyond the
 * Android ones. A device without the sensor, or a sensor that cannot be registered, yields an
 * empty flow.
 */
fun SensorManager.events(stringType: String, rate: SensorRate = SensorRate.NORMAL): Flow<FloatArray> = callbackFlow {
    val registration = listen(stringType, rate) { trySend(it) }
    if (registration == null) close() else awaitClose(registration::close)
}

/**
 * Runs [onValues] inside the listener for every event from the sensor with this string type, until
 * the returned registration is closed. Null on a device without the sensor, or when the sensor
 * cannot be registered.
 */
fun SensorManager.listen(stringType: String, rate: SensorRate, onValues: (FloatArray) -> Unit): AutoCloseable? {
    val sensor = sensorOfType(stringType) ?: return null
    val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) = onValues(event.values.copyOf())

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    if (!registerListener(listener, sensor, rate.delay)) {
        Log.w(TAG, "Cannot register $stringType")
        return null
    }
    return AutoCloseable { unregisterListener(listener) }
}

/**
 * Runs [onFired] inside the listener once the one-shot sensor with this string type fires, unless
 * the returned request is closed first. Null on a device without the sensor, or when the sensor
 * cannot be requested.
 */
fun SensorManager.requestTrigger(stringType: String, onFired: () -> Unit): AutoCloseable? {
    val sensor = sensorOfType(stringType) ?: return null
    val listener = object : TriggerEventListener() {
        override fun onTrigger(event: TriggerEvent) = onFired()
    }
    if (!requestTriggerSensor(listener, sensor)) {
        Log.w(TAG, "Cannot request $stringType")
        return null
    }
    return AutoCloseable { cancelTriggerSensor(listener, sensor) }
}

private fun SensorManager.sensorOfType(stringType: String): Sensor? {
    val sensor = getSensorList(Sensor.TYPE_ALL).firstOrNull { it.stringType == stringType }
    if (sensor == null) Log.w(TAG, "No sensor $stringType")
    return sensor
}
