package com.kukilabu.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * A theme's typography character: the only type choices its look may make.
 * Size and line height always come from the [AppType] role. A null weight
 * keeps the role's weight; a null family keeps the font picked in Settings.
 * See docs/DESIGN.md.
 */
@Immutable
data class StyleType(
    /** The big screen title ("Search", "Saved", "Settings"). */
    val screenTitleWeight: FontWeight? = null,
    /** The hymn title on the Library hero card. */
    val heroTitleWeight: FontWeight? = null,
    /** The hymn title on the Library Continue card. */
    val continueTitleWeight: FontWeight? = null,
    /** A hymn title in a panel row. */
    val rowTitleWeight: FontWeight? = null,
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
    rowTitleWeight = FontWeight.SemiBold,
)
private val BrutalMonoType = BrutalType.copy(numberFamily = FontFamily.Monospace)

/** This spec's typography character, after any Card style override. */
val AppStyleSpec.styleType: StyleType
    get() = when {
        surfaceKind == SurfaceKind.BRUTAL -> if (badgeMonospace) BrutalMonoType else BrutalType
        badgeMonospace -> StandardMonoType
        else -> StandardType
    }
