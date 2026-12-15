package com.kukilabu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * SAMPLES ONLY (type scale, never merge): which proposal the pictures
 * show. "A" today's roles; "B" Material 3 exactly (sizes, line heights,
 * weights and letter spacing of the Material type scale); "C" Material 3
 * sizes and line heights with today's weights and spacing. The
 * screenshot tour sets it from the `tourVariant` argument.
 */
object TypeScaleSample {
    @Volatile
    var variant: String = "A"
    val b: Boolean get() = variant == "B"
    val c: Boolean get() = variant == "C"
}

/**
 * The app's text roles (D-78, Material 3 sizes and weights): titles
 * SemiBold, buttons Medium, body Regular. Every role carries the font
 * the user picked, so a font change reaches the titles too; every font
 * family bundles Regular, Medium, SemiBold and Bold.
 */
object AppType {
    /** Search, Saved, Settings. */
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.headlineMedium else role(28f, 36f, FontWeight.SemiBold)

    /** Sheets, dialogs and sub-screens (Theme, a setlist). */
    val title: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.titleLarge else role(22f, 28f, FontWeight.SemiBold)

    /** Section headers ("All hymns", "Recent") and labels over a control ("Text size"). */
    val section: TextStyle
        @Composable @ReadOnlyComposable
        get() = when {
            TypeScaleSample.b -> MaterialTheme.typography.titleMedium
            TypeScaleSample.c -> role(16f, 24f, FontWeight.SemiBold)
            else -> role(18f, 24f, FontWeight.SemiBold)
        }

    /** Spaced capitals over a group ("PREVIEW", "LOOK"). */
    val caps: TextStyle
        @Composable @ReadOnlyComposable
        get() = when {
            TypeScaleSample.b -> MaterialTheme.typography.labelMedium
            TypeScaleSample.c -> role(12f, 16f, FontWeight.SemiBold).copy(letterSpacing = 1.sp)
            else -> role(12.5f, 16f, FontWeight.SemiBold).copy(letterSpacing = 1.sp)
        }

    /** Every button label. */
    val button: TextStyle
        @Composable @ReadOnlyComposable
        get() = when {
            TypeScaleSample.b -> MaterialTheme.typography.labelLarge
            TypeScaleSample.c -> role(14f, 20f, FontWeight.Medium)
            else -> role(16f, 22f, FontWeight.Medium)
        }

    /** A row's main line. */
    val rowTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = when {
            TypeScaleSample.b -> MaterialTheme.typography.bodyLarge
            TypeScaleSample.c -> role(16f, 24f, FontWeight.Normal)
            else -> role(16f, 22f, FontWeight.Normal)
        }

    /** A row's main line that names a thing you open (a setlist, a link). */
    val rowTitleStrong: TextStyle
        @Composable @ReadOnlyComposable
        get() = when {
            TypeScaleSample.b -> MaterialTheme.typography.titleMedium
            TypeScaleSample.c -> role(16f, 24f, FontWeight.Medium)
            else -> role(16f, 22f, FontWeight.Medium)
        }

    /** Paragraphs and messages: an empty state's text, "No matches…". */
    val body: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.bodyLarge else role(16f, 24f, FontWeight.Normal)

    /** A row's second line, a note, a tip, a caption under a control. */
    val supporting: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.bodyMedium else role(14f, 20f, FontWeight.Normal)

    /** Chips, small buttons, value bubbles, counts, a card's label. */
    val label: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.labelLarge else role(14f, 20f, FontWeight.Medium)

    /** Small print: a footnote, the ends of a slider. */
    val caption: TextStyle
        @Composable @ReadOnlyComposable
        get() = if (TypeScaleSample.b) MaterialTheme.typography.bodySmall else role(12f, 16f, FontWeight.Normal)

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
