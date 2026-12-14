package com.kukilabu.ui.components

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Haptic feedback (D-56): each kind maps to one feedback, and off means none. */
class AppHapticsTest {

    private class Recorder : HapticFeedback {
        val performed = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            performed += hapticFeedbackType
        }
    }

    private fun AppHaptics.everyKind() {
        key()
        press()
        toggle(true)
        toggle(false)
        segment()
        step()
        longPress()
    }

    @Test
    fun onGivesEachKindItsFeedback() {
        val recorder = Recorder()
        AppHaptics(recorder, enabled = true).everyKind()
        assertEquals(
            listOf(
                HapticFeedbackType.KeyboardTap,
                HapticFeedbackType.VirtualKey,
                HapticFeedbackType.ToggleOn,
                HapticFeedbackType.ToggleOff,
                HapticFeedbackType.SegmentTick,
                HapticFeedbackType.SegmentFrequentTick,
                HapticFeedbackType.LongPress,
            ),
            recorder.performed,
        )
    }

    @Test
    fun offNeverVibrates() {
        val recorder = Recorder()
        AppHaptics(recorder, enabled = false).everyKind()
        assertTrue(recorder.performed.isEmpty())
    }
}
