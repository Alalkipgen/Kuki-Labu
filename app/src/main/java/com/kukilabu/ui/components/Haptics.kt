package com.kukilabu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Settings › Haptic feedback (D-56), read from the root of the app. A
 * local of its own because bottom sheets and dialogs run in windows that
 * provide [LocalHapticFeedback] afresh; this one reaches them unchanged.
 */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** Feedback that does nothing: Haptic feedback is off. */
private object NoHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

/**
 * Provides Haptic feedback on or off to [content]. Off also silences the
 * framework's own feedback in the main window (text handles), which reads
 * [LocalHapticFeedback]. The phone's Touch feedback setting still applies
 * when on: the view-based feedback honours it.
 */
@Composable
fun ProvideAppHaptics(enabled: Boolean, content: @Composable () -> Unit) {
    val platform = LocalHapticFeedback.current
    CompositionLocalProvider(
        LocalHapticsEnabled provides enabled,
        LocalHapticFeedback provides if (enabled) platform else NoHapticFeedback,
        content = content,
    )
}

/** The app's few kinds of haptic feedback (D-56); each does nothing while Haptic feedback is off. */
@Stable
class AppHaptics internal constructor(private val platform: HapticFeedback, val enabled: Boolean) {
    private fun perform(type: HapticFeedbackType) {
        if (enabled) platform.performHapticFeedback(type)
    }

    /** A keypad digit, letter or ⌫. */
    fun key() = perform(HapticFeedbackType.KeyboardTap)

    /** A firm tap: Open, the auto-scroll buttons, the previous or next hymn. */
    fun press() = perform(HapticFeedbackType.VirtualKey)

    /** A switch, or a favourite, turned on or off. */
    fun toggle(on: Boolean) = perform(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    /** Another tab or chip picked. */
    fun segment() = perform(HapticFeedbackType.SegmentTick)

    /** Each step a slider passes under the finger. */
    fun step() = perform(HapticFeedbackType.SegmentFrequentTick)

    /** A long press that opened something. */
    fun longPress() = perform(HapticFeedbackType.LongPress)
}

/** The haptics for this place in the UI, honouring Settings › Haptic feedback. */
@Composable
fun rememberAppHaptics(): AppHaptics {
    val platform = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return remember(platform, enabled) { AppHaptics(platform, enabled) }
}
