/*
 * SPDX-FileCopyrightText: The halogenOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package custom.glyph.features.flip

import android.content.Context
import android.hardware.SensorManager
import custom.glyph.device.GlyphDevice
import custom.glyph.glyph
import custom.glyph.signal.requestTrigger

private const val PICK_UP = "pickUp"

internal val GlyphDevice.hasPickUpSensor: Boolean get() = PICK_UP in sensors

/**
 * Runs [onPickUp] inside the sensor listener the next time the phone is picked up, unless the
 * returned request is closed first. Null on a device without a pick-up sensor.
 */
internal fun Context.requestPickUp(onPickUp: () -> Unit): AutoCloseable? {
    val sensor = glyph.device.sensors[PICK_UP] ?: return null
    return getSystemService(SensorManager::class.java).requestTrigger(sensor, onPickUp)
}
