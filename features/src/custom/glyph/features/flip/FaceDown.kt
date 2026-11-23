/*
 * SPDX-License-Identifier: Apache-2.0
 * SPDX-FileCopyrightText: 2026 The halogenOS Project
 */
package custom.glyph.features.flip

import android.content.Context
import android.hardware.SensorManager
import custom.glyph.glyph
import custom.glyph.signal.SensorRate
import custom.glyph.signal.listen
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

private const val SCREEN_FACING = "screenFacing"

/** The rate at which the stock firmware registers the screen facing sensor. */
private val SCREEN_FACING_RATE = SensorRate.GAME

/**
 * A position sent by the screen facing sensor, with its value. The sensor sends 0 while it cannot
 * tell, such as while the phone moves. Like the stock firmware, every value other than 1 and 2
 * counts as [UNKNOWN], so only [DOWN] means face down.
 */
internal enum class ScreenFacing(val value: Float) {
    UNKNOWN(0f),
    UP(1f),
    DOWN(2f);

    companion object {
        fun of(values: FloatArray): ScreenFacing = entries.firstOrNull { it.value == values.firstOrNull() } ?: UNKNOWN
    }
}

/** Whether the phone lies face down, from its screen facing sensor. A device without one yields an empty flow. */
internal fun Context.faceDown(): Flow<Boolean> = callbackFlow {
    val registration = listenScreenFacing { trySend(it == ScreenFacing.DOWN) }
    if (registration == null) close() else awaitClose(registration::close)
}.distinctUntilChanged()

/**
 * Runs [onFacing] inside the sensor listener for every position, until the returned registration
 * is closed. Null on a device without the sensor.
 */
internal fun Context.listenScreenFacing(onFacing: (ScreenFacing) -> Unit): AutoCloseable? {
    val sensor = glyph.device.sensors[SCREEN_FACING] ?: return null
    return getSystemService(SensorManager::class.java).listen(sensor, SCREEN_FACING_RATE) { values ->
        onFacing(ScreenFacing.of(values))
    }
}
