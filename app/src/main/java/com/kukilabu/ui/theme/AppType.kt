package com.kukilabu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The app's text roles: the sizes and line heights of the Material 3
 * type scale, titles SemiBold, buttons Medium, body Regular, and no
 * added letter spacing except the spaced capitals (see
 * docs/DECISIONS.md). Every role carries the font the user picked, so
 * a font change reaches the titles too; every font family bundles
 * Regular, Medium, SemiBold and Bold.
 */
object AppType {
    /** A big number that is the point of its screen: the Auto-scroll time, the typed hymn number, a new version. */
    val display: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(45f, 52f, FontWeight.SemiBold)

    /** Search, Saved, Settings. */
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(28f, 36f, FontWeight.SemiBold)

    /** A large digit or short number on a key or a tile: the keypad's keys, the number in More options. */
    val headline: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(24f, 32f, FontWeight.SemiBold)

    /** Sheets, dialogs and sub-screens (Theme, a setlist). */
    val title: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(22f, 28f, FontWeight.SemiBold)

    /** Section headers ("All hymns", "Recent") and labels over a control ("Text size"). */
    val section: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 24f, FontWeight.SemiBold)

    /** Spaced capitals over a group ("PREVIEW", "LOOK"). */
    val caps: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(12f, 16f, FontWeight.SemiBold).copy(letterSpacing = 1.sp)

    /** Every button label. */
    val button: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(14f, 20f, FontWeight.Medium)

    /** A row's main line. */
    val rowTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 24f, FontWeight.Normal)

    /** A row's main line that names a thing you open (a setlist, a link). */
    val rowTitleStrong: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 24f, FontWeight.Medium)

    /** Paragraphs and messages: an empty state's text, "No matches…". */
    val body: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(16f, 24f, FontWeight.Normal)

    /** A row's second line, a note, a tip, a caption under a control. */
    val supporting: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(14f, 20f, FontWeight.Normal)

    /** Chips, small buttons, value bubbles, counts, a card's label. */
    val label: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(14f, 20f, FontWeight.Medium)

    /** Small labels: the bottom bar's tabs, a pill's word, a theme card's name, a count in a badge. */
    val smallLabel: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(12f, 16f, FontWeight.Medium)

    /** Small print: a footnote, the ends of a slider. */
    val caption: TextStyle
        @Composable @ReadOnlyComposable
        get() = role(12f, 16f, FontWeight.Normal)

    /** The Hymn of the Day card's spaced label over the title ("HYMN OF THE DAY · 12"). */
    val heroLabel: TextStyle
        @Composable @ReadOnlyComposable
        get() = heroLabelOf(MaterialTheme.typography.bodyLarge)

    /** The Hymn of the Day card's title. */
    val heroTitle: TextStyle
        @Composable @ReadOnlyComposable
        get() = heroTitleOf(MaterialTheme.typography.bodyLarge)

    /** A hymn's small book tag. */
    val tagLabel: TextStyle
        @Composable @ReadOnlyComposable
        get() = tagLabelOf(MaterialTheme.typography.bodyLarge)

    // The three small roles above keep the sizes they were drawn at by
    // hand, over the body style's line height and tracking: Liquid Glass
    // does not move. [base] is the body style with the chosen font.
    internal fun heroLabelOf(base: TextStyle): TextStyle =
        base.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.9.sp)

    internal fun heroTitleOf(base: TextStyle): TextStyle =
        base.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)

    internal fun tagLabelOf(base: TextStyle): TextStyle =
        base.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)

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
