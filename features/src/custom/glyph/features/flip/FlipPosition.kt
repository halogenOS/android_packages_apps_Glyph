/*
 * SPDX-FileCopyrightText: The halogenOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package custom.glyph.features.flip

/** What Flip to Glyph learns: a position from the screen facing sensor, a pick-up, or a change of the pick-up switch. */
internal sealed interface FlipSignal {
    data class Facing(val facing: ScreenFacing) : FlipSignal
    data object PickedUp : FlipSignal
    data class WaitForPickUp(val on: Boolean) : FlipSignal
}

/** What Flip to Glyph does with the ringer after a signal. */
internal enum class FlipAction { NONE, APPLY_RINGER, APPLY_RINGER_AND_ANIMATE, RESTORE_RINGER }

internal data class FlipStep(val position: FlipPosition, val action: FlipAction)

/**
 * Where the phone lies as far as Flip to Glyph knows, and the step each signal leads to. While the
 * phone lies face down, a pick-up is watched for, so one that comes before the sensor becomes
 * unsure is not lost.
 */
internal enum class FlipPosition(val watchesPickUp: Boolean) {
    /** No position seen since the start, so the first lay-down plays no animation. */
    UNSEEN(watchesPickUp = false),
    FACE_DOWN(watchesPickUp = true),

    /** Face down, picked up since, and the sensor has not noticed yet. */
    FACE_DOWN_PICKED_UP(watchesPickUp = false),

    /** Face down until the sensor became unsure. The ringer stays until a pick-up or face up. */
    AWAITING_PICK_UP(watchesPickUp = true),
    NOT_FACE_DOWN(watchesPickUp = false);

    fun next(signal: FlipSignal, waitForPickUp: Boolean): FlipStep = when (signal) {
        is FlipSignal.WaitForPickUp -> if (this == AWAITING_PICK_UP && !waitForPickUp) leave() else stay()
        FlipSignal.PickedUp -> when (this) {
            FACE_DOWN -> FlipStep(FACE_DOWN_PICKED_UP, FlipAction.NONE)
            AWAITING_PICK_UP -> leave()
            UNSEEN, FACE_DOWN_PICKED_UP, NOT_FACE_DOWN -> stay()
        }
        is FlipSignal.Facing -> when (signal.facing) {
            ScreenFacing.DOWN -> when (this) {
                UNSEEN -> FlipStep(FACE_DOWN, FlipAction.APPLY_RINGER)
                NOT_FACE_DOWN -> FlipStep(FACE_DOWN, FlipAction.APPLY_RINGER_AND_ANIMATE)
                FACE_DOWN, FACE_DOWN_PICKED_UP, AWAITING_PICK_UP -> FlipStep(FACE_DOWN, FlipAction.NONE)
            }
            ScreenFacing.UP -> leave()
            ScreenFacing.UNKNOWN -> when (this) {
                FACE_DOWN, AWAITING_PICK_UP -> if (waitForPickUp) FlipStep(AWAITING_PICK_UP, FlipAction.NONE) else leave()
                UNSEEN, FACE_DOWN_PICKED_UP, NOT_FACE_DOWN -> leave()
            }
        }
    }

    private fun leave() = if (this == NOT_FACE_DOWN) stay() else FlipStep(NOT_FACE_DOWN, FlipAction.RESTORE_RINGER)

    private fun stay() = FlipStep(this, FlipAction.NONE)
}
