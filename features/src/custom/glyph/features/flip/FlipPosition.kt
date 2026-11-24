/*
 * SPDX-FileCopyrightText: The halogenOS Project
 * SPDX-License-Identifier: Apache-2.0
 */
package custom.glyph.features.flip

/** What Flip to Glyph does with the ringer after a signal. */
internal enum class FlipAction { NONE, APPLY_RINGER, APPLY_RINGER_AND_ANIMATE, RESTORE_RINGER }

internal data class FlipStep(val position: FlipPosition, val action: FlipAction)

/** Where the phone lies as far as Flip to Glyph knows, and the step each position from the sensor leads to. */
internal enum class FlipPosition {
    /** No position seen since the start, so the first lay-down plays no animation. */
    UNSEEN,
    FACE_DOWN,
    NOT_FACE_DOWN;

    fun next(facing: ScreenFacing): FlipStep = when (facing) {
        ScreenFacing.DOWN -> when (this) {
            UNSEEN -> FlipStep(FACE_DOWN, FlipAction.APPLY_RINGER)
            NOT_FACE_DOWN -> FlipStep(FACE_DOWN, FlipAction.APPLY_RINGER_AND_ANIMATE)
            FACE_DOWN -> stay()
        }
        ScreenFacing.UP, ScreenFacing.UNKNOWN -> leave()
    }

    private fun leave() = if (this == NOT_FACE_DOWN) stay() else FlipStep(NOT_FACE_DOWN, FlipAction.RESTORE_RINGER)

    private fun stay() = FlipStep(this, FlipAction.NONE)
}
