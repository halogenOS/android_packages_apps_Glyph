/*
 * SPDX-FileCopyrightText: The halogenOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package custom.glyph.signal

import android.hardware.SensorManager

/** How often a sensor is asked for events, as the `SENSOR_DELAY_*` value of [SensorManager]. */
enum class SensorRate(val delay: Int) {
    NORMAL(SensorManager.SENSOR_DELAY_NORMAL),
    GAME(SensorManager.SENSOR_DELAY_GAME),
}
