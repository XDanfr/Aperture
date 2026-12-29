package me.xdan.aperture.mobile.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * semantic haptic feedback helpers for the phone companion, replacing generic
 * `TextHandleMove` calls with distinct tactile cues per interaction type.
 */
@Immutable
class CompanionHaptics(private val haptic: HapticFeedback) {
    /** subtle tick for scrubbers, sliders, tab switches, and reorder steps */
    fun tick() = haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)

    /** crisp virtual key press for primary, transport, and action buttons */
    fun press() = haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)

    /** distinct toggle feel for switches, chips, and favourites */
    fun toggle(on: Boolean) = haptic.performHapticFeedback(
        if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
    )

    /** confirmation cue for pairing success, resets, or completed actions */
    fun confirm() = haptic.performHapticFeedback(HapticFeedbackType.Confirm)

    /** gentle rejection cue for errors or blocked actions */
    fun reject() = haptic.performHapticFeedback(HapticFeedbackType.Reject)

    /** contextual activation for drag starts, long-presses, and sheet triggers */
    fun contextClick() = haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
}

@Composable
fun rememberCompanionHaptics(): CompanionHaptics {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { CompanionHaptics(haptic) }
}
