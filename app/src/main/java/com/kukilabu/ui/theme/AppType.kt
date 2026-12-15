package com.kukilabu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * SAMPLES ONLY (text round): which proposal the pictures show, "A" or
 * "B". The screenshot tour sets it from the `tourVariant` argument.
 */
object TextRoundSample {
    @Volatile
    var variant: String = "A"
}

/**
 * The app's text roles (text round, Material 3 pattern): titles
 * SemiBold, buttons Medium, body Regular. A is the Material sizes, B a
 * step larger for the titles. Every role carries the app's font family.
 */
object AppType {
    private val b get() = TextRoundSample.variant == "B"

    /** Search, Saved, Settings. */
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (b) role(32f, 40f, FontWeight.SemiBold) else role(28f, 36f, FontWeight.SemiBold)

    /** Sheets, dialogs and sub-screens (Theme, a setlist). */
    val title: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (b) role(24f, 32f, FontWeight.SemiBold) else role(22f, 28f, FontWeight.SemiBold)

    /** Section headers ("All hymns", "Recent") and labels over a control ("Text size"). */
    val section: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (b) role(20f, 26f, FontWeight.SemiBold) else role(18f, 24f, FontWeight.SemiBold)

    /** Spaced capitals over a group ("PREVIEW", "LOOK"). */
    val caps: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(12.5f, 16f, FontWeight.SemiBold).copy(letterSpacing = 1.sp)

    /** Every button label. */
    val button: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 22f, FontWeight.Medium)

    /** A row's main line. */
    val rowTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 22f, FontWeight.Normal)

    /** A row's main line that names a thing you open (a setlist, a link). */
    val rowTitleStrong: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 22f, FontWeight.Medium)

    @Composable
    @ReadOnlyComposable
    private fun role(size: Float, line: Float, weight: FontWeight): TextStyle =
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = weight,
            letterSpacing = 0.sp,
        )
}
