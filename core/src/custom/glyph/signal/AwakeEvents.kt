/*
 * SPDX-FileCopyrightText: The halogenOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package custom.glyph.signal

import android.os.PowerManager
import kotlinx.coroutines.channels.Channel

/**
 * Events sent from sensor listeners to one coroutine. Android lets the phone sleep again as soon
 * as the listener for a wakeup sensor returns, so [offer] acquires [wakeLock] in the listener. The
 * lock is released once [handleEach] has handled the event.
 */
class AwakeEvents<T>(private val wakeLock: PowerManager.WakeLock) {

    private val events = Channel<T>(Channel.UNLIMITED, onUndeliveredElement = { wakeLock.release() })

    fun offer(event: T) {
        wakeLock.acquire()
        if (events.trySend(event).isFailure) wakeLock.release()
    }

    /** Runs [handle] for every offered event, one after another, until cancelled. Later offers are dropped. */
    suspend fun handleEach(handle: suspend (T) -> Unit) {
        try {
            for (event in events) {
                try {
                    handle(event)
                } finally {
                    wakeLock.release()
                }
            }
        } finally {
            events.cancel()
        }
    }
}
