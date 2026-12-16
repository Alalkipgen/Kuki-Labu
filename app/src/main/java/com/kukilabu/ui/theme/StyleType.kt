package com.kukilabu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * A theme's typography character: the only type choices its look may make.
 * Size and line height always come from the [AppType] role. Only display
 * titles may take a heavier weight; rows, labels, chips, tabs, small text
 * and badges always keep their role's weight. A null weight keeps the
 * role's weight; a null family keeps the font picked in Settings. A display
 * title that would be cut short at its theme's weight drops back to the
 * role's weight ([rememberDisplayWeight]). See docs/DESIGN.md.
 */
@Immutable
data class StyleType(
    /** The big screen title ("Search", "Saved", "Settings"). */
    val screenTitleWeight: FontWeight? = null,
    /** The hymn title on the Library hero card. */
    val heroTitleWeight: FontWeight? = null,
    /** The hymn title on the Library Continue card. */
    val continueTitleWeight: FontWeight? = null,
    /** Numbers drawn as plain text: hero label, keypad display, verse numbers, value pills. */
    val numberFamily: FontFamily? = null,
)

private val StandardType = StyleType()
private val StandardMonoType = StyleType(numberFamily = FontFamily.Monospace)

// Neo-Brutal keeps its heavier titles; see docs/DECISIONS.md.
private val BrutalType = StyleType(
    screenTitleWeight = FontWeight.Bold,
    heroTitleWeight = FontWeight.Black,
    continueTitleWeight = FontWeight.Black,
)
private val BrutalMonoType = BrutalType.copy(numberFamily = FontFamily.Monospace)

/** This spec's typography character, after any Card style override. */
val AppStyleSpec.styleType: StyleType
    get() = when {
        surfaceKind == SurfaceKind.BRUTAL -> if (badgeMonospace) BrutalMonoType else BrutalType
        badgeMonospace -> StandardMonoType
        else -> StandardType
    }

/**
 * A display title's weight: the theme's [weight] while the title fits its
 * lines, else the role's own weight (null), so a heavier title is never cut
 * short where the role's weight would fit. Pass [onLayout] to the Text.
 */
@Stable
class DisplayWeight internal constructor(private val weight: FontWeight?) {
    private var fits by mutableStateOf(true)

    val current: FontWeight? get() = if (fits) weight else null

    fun onLayout(result: TextLayoutResult) {
        if (fits && weight != null && result.hasVisualOverflow) fits = false
    }
}

/** A [DisplayWeight] for one title; it starts over when the [text] or [weight] changes. */
@Composable
fun rememberDisplayWeight(weight: FontWeight?, text: String): DisplayWeight =
    remember(weight, text) { DisplayWeight(weight) }
