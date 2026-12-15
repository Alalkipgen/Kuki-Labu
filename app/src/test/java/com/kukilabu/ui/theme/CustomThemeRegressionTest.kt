package com.kukilabu.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.domain.AccentColorVariant
import com.kukilabu.domain.BadgeStyleOverride
import com.kukilabu.domain.CardBorderWeight
import com.kukilabu.domain.CardStyleOverride
import com.kukilabu.domain.UiVariantOverrides
import com.kukilabu.ui.reader.NIGHT_BACKGROUND
import com.kukilabu.ui.reader.ReaderBackgrounds
import com.kukilabu.ui.reader.ReaderPageColors
import com.kukilabu.ui.reader.readerTintChorusFill
import com.kukilabu.ui.reader.resolveReaderTopBarPillColors
import org.junit.Assert.*
import org.junit.Test

class CustomThemeRegressionTest {
    @Test fun accentForegroundAndBaseSurfacesMeetAa() {
        for (preset in UiStyle.entries) for (accent in AccentColorVariant.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent))
            val card = s.cardBg.compositeOver(s.canvasBg)
            assertTrue("$preset $accent foreground", contrastRatio(s.colors.onPrimary, s.colors.primary) >= 4.5f)
            assertTrue("$preset $accent canvas", contrastRatio(s.colors.primary, s.canvasBg) >= 4.5f)
            assertTrue("$preset $accent card", contrastRatio(s.colors.primary, card) >= 4.5f)
        }
    }

    /** Numeric token audit only; actual glass/haze compositing requires device screenshots. */
    @Test fun reportCardAccentTokenContrastMatrix() {
        val failures = mutableListOf<String>()
        var combinations = 0
        for (preset in UiStyle.entries) for (accent in AccentColorVariant.entries) for (cardStyle in CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = cardStyle))
            val card = s.cardBg.compositeOver(s.canvasBg)
            combinations++
            val checks = listOf(
                Triple("body", contrastRatio(s.colors.onSurface, card), 7f),
                Triple("secondary", contrastRatio(s.colors.onSurfaceVariant, card), 4.5f),
                Triple("accent", contrastRatio(s.colors.primary, card), 4.5f),
            )
            checks.filter { it.second < it.third }.forEach { failures.add("$preset/$accent/$cardStyle/${it.first}=%.2f".format(java.util.Locale.US, it.second)) }
        }
        val counts = failures.groupingBy { it.substringAfterLast('/').substringBefore('=') }.eachCount()
        println("TOKEN_MATRIX combinations=$combinations violations=${failures.size} counts=$counts; first=${failures.take(25).joinToString()}")
        assertTrue("card token contrast violations: ${failures.joinToString()}", failures.isEmpty())
    }

    /** Check card overrides without a custom accent separately; actual rendering still needs visual tests. */
    @Test fun reportCardOverridesWithPresetAccent() {
        val failures = mutableListOf<String>()
        var combinations = 0
        for (preset in UiStyle.entries) for (cardStyle in CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = cardStyle))
            val card = s.cardBg.compositeOver(s.canvasBg)
            combinations++
            val checks = listOf(
                Triple("body", contrastRatio(s.colors.onSurface, card), 7f),
                Triple("secondary", contrastRatio(s.colors.onSurfaceVariant, card), 4.5f),
                Triple("accent", contrastRatio(s.colors.primary, card), 4.5f),
            )
            checks.filter { it.second < it.third }.forEach { failures.add("$preset/$cardStyle/${it.first}=%.2f".format(java.util.Locale.US, it.second)) }
        }
        println("PRESET_ACCENT_MATRIX combinations=$combinations violations=${failures.size}; first=${failures.take(30).joinToString()}")
        assertTrue("preset-accent card contrast violations: ${failures.joinToString()}", failures.isEmpty())
    }

    @Test fun darkBlueRetainsBlueHueRatherThanBecomingGray() {
        val s = styleSpecFor(UiStyle.LINEAR_DARK).applyVariantOverrides(UiVariantOverrides(accentColor = AccentColorVariant.BLUE))
        assertTrue(s.colors.primary.blue > s.colors.primary.red)
        assertTrue(s.colors.primary.blue > s.colors.primary.green)
        assertNotEquals(Color(0xFFE2E8F0), s.colors.primary)
    }

    @Test fun gradientUsesSelectedResolvedAccent() {
        val s = styleSpecFor(UiStyle.entries.first()).applyVariantOverrides(UiVariantOverrides(accentColor = AccentColorVariant.CORAL, cardStyle = CardStyleOverride.GRADIENT_GLOW))
        assertEquals(s.colors.primary.copy(alpha = if (s.isDark) 0.16f else 0.08f), s.cardBg)
    }

    @Test fun badgeOverrideDoesNotChangeSharedPills() {
        val base = styleSpecFor(UiStyle.entries.first())
        for (choice in BadgeStyleOverride.entries) {
            val s = base.applyVariantOverrides(UiVariantOverrides(badgeStyle = choice))
            assertEquals(base.badgeBg, s.badgeBg)
            assertEquals(base.badgeText, s.badgeText)
            assertEquals(base.badgeBorder, s.badgeBorder)
            assertEquals(base.badgeRadius, s.badgeRadius)
            val expected = when (choice) {
                BadgeStyleOverride.PILL_FILLED -> BadgeKind.PILL_FILLED
                BadgeStyleOverride.OUTLINE_RING -> BadgeKind.OUTLINE_RING
                BadgeStyleOverride.MONOSPACE_TAG -> BadgeKind.MONOSPACE_TAG
                BadgeStyleOverride.TYPO_ONLY -> BadgeKind.TYPO_ONLY
            }
            assertEquals(expected, s.numberBadgeStyle().badgeKind)
        }
    }

    @Test fun borderChoicesAreRetained() {
        for (weight in CardBorderWeight.entries) {
            val s = styleSpecFor(UiStyle.entries.first()).applyVariantOverrides(UiVariantOverrides(cardBorderWeight = weight))
            assertEquals(weight.widthDp, s.cardBorderWidth.value, 0f)
            if (weight == CardBorderWeight.NONE) assertEquals(Color.Transparent, s.cardBorder)
        }
    }

    @Test fun readerTintChorusRetainsReadableLyrics() {
        ReaderBackgrounds.forEachIndexed { index, bg ->
            if (bg != null) {
                val night = index == NIGHT_BACKGROUND
                val text = if (night) ReaderPageColors.NightText else ReaderPageColors.TintText
                val accent = if (night) ReaderPageColors.NightAccent else ReaderPageColors.TintAccent
                val fill = readerTintChorusFill(accent, night).compositeOver(bg)
                assertTrue("reader $index lyrics", contrastRatio(text, fill) >= 7f)
                assertTrue("reader $index accent", contrastRatio(accent, fill) >= 4.5f)
            }
        }
    }

    @Test fun presetPolarityMatchesCanvasLuminance() {
        for (preset in UiStyle.entries) {
            val spec = styleSpecFor(preset)
            assertEquals(
                "$preset.isDark must match canvas luminance (${spec.canvasBg.luminance()})",
                spec.canvasBg.luminance() < 0.5f,
                spec.isDark,
            )
        }
    }

    @Test fun heroCardContrastHoldsForEveryPresetAndCustomAccent() {
        val failures = mutableListOf<String>()
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            for (accent in AccentColorVariant.entries) {
                val s = base.applyVariantOverrides(UiVariantOverrides(accentColor = accent))
                val startBg = s.heroStart.compositeOver(s.canvasBg)
                val endBg = s.heroEnd.compositeOver(s.canvasBg)
                listOf("heroStart" to startBg, "heroEnd" to endBg).forEach { (endName, bg) ->
                    val titleRatio = contrastRatio(s.heroTitle.compositeOver(bg), bg)
                    val subtitleRatio = contrastRatio(s.heroSubtitle.compositeOver(bg), bg)
                    val arrowBg = s.heroArrowBg.compositeOver(bg)
                    val arrowRatio = contrastRatio(s.heroArrowTint.compositeOver(arrowBg), arrowBg)
                    if (titleRatio < 4.5f) failures.add("$preset/$accent/$endName/title=%.2f".format(titleRatio))
                    if (subtitleRatio < 4.5f) failures.add("$preset/$accent/$endName/sub=%.2f".format(subtitleRatio))
                    if (arrowRatio < 4.5f) failures.add("$preset/$accent/$endName/arrow=%.2f".format(arrowRatio))
                }
            }
        }
        assertTrue("hero contrast violations: ${failures.take(25).joinToString()}", failures.isEmpty())
    }

    @Test fun numberBadgeAndSharedBadgesMeetAaAcrossAllOverrides() {
        val failures = mutableListOf<String>()
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) {
                for (badge in listOf<BadgeStyleOverride?>(null) + BadgeStyleOverride.entries) {
                    val s = base.applyVariantOverrides(
                        UiVariantOverrides(accentColor = accent, badgeStyle = badge),
                    )
                    val card = s.cardBg.compositeOver(s.canvasBg)
                    val sharedBg = s.badgeBg.compositeOver(card)
                    val sharedRatio = contrastRatio(s.badgeText.compositeOver(sharedBg), sharedBg)
                    if (sharedRatio < 4.5f) {
                        failures.add("$preset/$accent/$badge/shared=%.2f".format(sharedRatio))
                    }
                    val num = s.numberBadgeStyle()
                    val numBg = num.badgeBg.compositeOver(card)
                    val numRatio = contrastRatio(num.badgeText.compositeOver(numBg), numBg)
                    if (numRatio < 4.5f) {
                        failures.add("$preset/$accent/$badge/num=%.2f".format(numRatio))
                    }
                }
            }
        }
        assertTrue("badge contrast violations: ${failures.take(25).joinToString()}", failures.isEmpty())
    }

    @Test fun interactiveAccentTokensMeetAaAcrossPresetsAndAccents() {
        val failures = mutableListOf<String>()
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            for (accent in AccentColorVariant.entries) {
                val s = base.applyVariantOverrides(UiVariantOverrides(accentColor = accent))
                val card = s.cardBg.compositeOver(s.canvasBg)
                val dock = s.navBg.compositeOver(s.canvasBg)
                val pillBg = s.pillActiveBg.compositeOver(s.canvasBg)
                val navBg = s.navActiveBg.compositeOver(dock)
                val iconBg = s.iconButtonBg.compositeOver(s.canvasBg)
                val chorus = s.chorusBg.compositeOver(card)
                val primaryContainer = s.colors.primaryContainer.compositeOver(card)
                val checks = listOf(
                    "pillActive" to contrastRatio(s.pillActiveText.compositeOver(pillBg), pillBg),
                    "navActive" to contrastRatio(s.navActiveTint.compositeOver(navBg), navBg),
                    "iconTint" to contrastRatio(s.iconButtonTint.compositeOver(iconBg), iconBg),
                    "chorusAccent" to contrastRatio(s.colors.primary.compositeOver(chorus), chorus),
                    "onPrimaryContainer" to contrastRatio(s.colors.onPrimaryContainer.compositeOver(primaryContainer), primaryContainer),
                )
                checks.filter { it.second < 4.5f }.forEach {
                    failures.add("$preset/$accent/${it.first}=%.2f".format(it.second))
                }
            }
        }
        assertTrue("accent token contrast violations: ${failures.take(25).joinToString()}", failures.isEmpty())
    }

    @Test fun nonZeroBorderWeightAlwaysProducesVisibleBorderColor() {
        for (preset in UiStyle.entries) {
            for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                for (weight in CardBorderWeight.entries.filter { it != CardBorderWeight.NONE }) {
                    val s = styleSpecFor(preset).applyVariantOverrides(
                        UiVariantOverrides(cardStyle = cardStyle, cardBorderWeight = weight),
                    )
                    assertTrue(
                        "$preset/$cardStyle/$weight produced invisible border alpha=${s.cardBorder.alpha}",
                        s.cardBorder.alpha > 0f,
                    )
                }
            }
        }
    }

    @Test fun darkClayHighlightNeverPaintsOpaqueWhite() {
        assertTrue(clayHighlightColor(isDark = true).alpha <= 0.15f)
        assertTrue(clayShadowColor(isDark = true).alpha >= 0.4f)
        assertTrue(clayHighlightColor(isDark = false).alpha >= 0.7f)
    }

    @Test fun readerTopBarCollapsedPillContrastsWithBothPagePolarities() {
        for (preset in UiStyle.entries) {
            val s = styleSpecFor(preset)
            for (textColor in listOf(ReaderPageColors.NightText, ReaderPageColors.TintText)) {
                val (fill, _) = resolveReaderTopBarPillColors(s, textColor)
                val composited = fill.compositeOver(if (textColor == ReaderPageColors.NightText) Color(0xFF0F172A) else Color(0xFFFFFFFF))
                val ratio = contrastRatio(textColor, composited)
                assertTrue(
                    "$preset reader pill contrast=%.2f for text=$textColor".format(ratio),
                    ratio >= 7.0f,
                )
            }
        }
    }
}
