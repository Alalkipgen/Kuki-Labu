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
import com.kukilabu.ui.components.sliderDotColor
import com.kukilabu.ui.reader.NIGHT_BACKGROUND
import com.kukilabu.ui.reader.ReaderBackgrounds
import com.kukilabu.ui.reader.ReaderPageColors
import com.kukilabu.ui.reader.readerTintChorusFill
import com.kukilabu.ui.reader.ReaderTopBarPill
import com.kukilabu.ui.reader.resolveReaderTopBarPill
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

    /**
     * The Hymn of the Day card as LibraryScreen paints it. On glass the blur
     * shows the frosted tint, not the hero gradient, so its text is measured
     * there on every preset, accent and card style (a chosen card style can
     * turn any theme into glass). The gradient keeps its custom-accent check.
     */
    @Test fun heroCardContrastHoldsForEveryPresetAccentAndCardStyle() {
        val failures = mutableListOf<String>()
        val inkChanged = mutableSetOf<String>()
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                val s = base.applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = cardStyle))
                val glass = s.surfaceKind == SurfaceKind.GLASS
                if (!glass && accent == null) continue
                val ink = if (glass) s.heroInkOnGlass() else s.heroInk()
                if (glass && ink != s.heroInk()) inkChanged.add("$preset/$cardStyle")
                val surfaces = if (glass) paintedSurface(s, s.heroStart) else listOf(s.heroStart, s.heroEnd).map { it.compositeOver(s.canvasBg) }
                surfaces.forEachIndexed { i, bg ->
                    val titleRatio = contrastRatio(ink.title.compositeOver(bg), bg)
                    val subtitleRatio = contrastRatio(ink.subtitle.compositeOver(bg), bg)
                    val arrowBg = ink.arrowBg.compositeOver(bg)
                    val arrowRatio = contrastRatio(ink.arrowTint.compositeOver(arrowBg), arrowBg)
                    val where = "$preset/$accent/$cardStyle/${if (glass) "glass" else "gradient"}$i"
                    if (titleRatio < 4.5f) failures.add("$where/title=%.2f".format(java.util.Locale.US, titleRatio))
                    if (subtitleRatio < 4.5f) failures.add("$where/sub=%.2f".format(java.util.Locale.US, subtitleRatio))
                    if (arrowRatio < 4.5f) failures.add("$where/arrow=%.2f".format(java.util.Locale.US, arrowRatio))
                }
            }
        }
        println("HERO_INK_ON_GLASS changed for ${inkChanged.sorted().joinToString()}")
        assertTrue("hero contrast violations: ${failures.take(25).joinToString()}", failures.isEmpty())
    }

    /** The fallback must not touch the default look: Liquid Glass's hero keeps its own colours. */
    @Test fun liquidGlassHeroKeepsItsOwnColours() {
        val lg = styleSpecFor(UiStyle.LIQUID_GLASS)
        assertEquals(lg.heroInk(), lg.heroInkOnGlass())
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

    /** A chosen frame is drawn on the card fill (on glass, also the frosted tint) and must read there and on the canvas. */
    @Test fun chosenBorderWeightReadsOnCanvasAndCard() {
        val failures = mutableListOf<String>()
        var lowest = Float.MAX_VALUE
        for (preset in UiStyle.entries) {
            for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) {
                    for (weight in CardBorderWeight.entries.filter { it != CardBorderWeight.NONE }) {
                        val s = styleSpecFor(preset).applyVariantOverrides(
                            UiVariantOverrides(cardStyle = cardStyle, accentColor = accent, cardBorderWeight = weight),
                        )
                        for (fill in s.cardFills()) {
                            val surface = fill.compositeOver(s.canvasBg)
                            val stroke = s.cardBorder.compositeOver(surface)
                            val ratio = minOf(contrastRatio(stroke, surface), contrastRatio(stroke, s.canvasBg))
                            lowest = minOf(lowest, ratio)
                            if (ratio < BOUNDARY_CONTRAST) {
                                failures.add("$preset/$cardStyle/$accent/$weight=%.2f".format(java.util.Locale.US, ratio))
                            }
                        }
                    }
                }
            }
        }
        println("CHOSEN_BORDER lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("chosen borders below 3:1: ${failures.take(25).joinToString()}", failures.isEmpty())
    }

    @Test fun borderlessWeightClearsTheBorder() {
        for (preset in UiStyle.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(
                UiVariantOverrides(cardStyle = cardStyle, cardBorderWeight = CardBorderWeight.NONE),
            )
            assertEquals("$preset/$cardStyle", Color.Transparent, s.cardBorder)
            assertEquals("$preset/$cardStyle", 0f, s.cardBorderWidth.value, 0f)
        }
    }

    @Test fun presetBorderIsUntouchedWithoutAChosenWeight() {
        for (preset in UiStyle.entries) {
            val base = styleSpecFor(preset)
            val s = base.applyVariantOverrides(UiVariantOverrides(accentColor = AccentColorVariant.entries.first()))
            assertEquals("$preset", base.cardBorder, s.cardBorder)
            assertEquals("$preset", base.cardBorderWidth, s.cardBorderWidth)
        }
    }

    /** Glass draws its decorative rim only until the owner picks a frame; then the border keeps its own colour. */
    @Test fun glassScrimIsSolidWhereTheBlurIsOff() {
        // Glass tints are see-through: without a solid scrim, glass on
        // Android 7–11 (no blur) showed what scrolled under it.
        assertTrue(UiStyle.entries.all { styleSpecFor(it).glassTint.alpha < 1f })
        for (preset in UiStyle.entries) for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries)
            for (card in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
                val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = card))
                val scrim = s.glassFrostedColor()
                assertEquals("$preset/$accent/$card scrim alpha", 1f, scrim.alpha, 0.001f)
                // The contrast tests measure glass on this same colour.
                assertEquals("$preset/$accent/$card", scrim, s.frostedGlassColors().first())
            }
    }

    @Test fun glassDrawsTheChosenFrameInsteadOfTheRim() {
        val glass = styleSpecFor(UiStyle.LIQUID_GLASS)
        assertFalse(glassBorderIsChosen(UiVariantOverrides(), glass, glass.cardBorder))
        val framed = glass.applyVariantOverrides(UiVariantOverrides(cardBorderWeight = CardBorderWeight.BOLD))
        val variant = UiVariantOverrides(cardBorderWeight = CardBorderWeight.BOLD)
        assertTrue(glassBorderIsChosen(variant, framed, framed.cardBorder))
        // The dock and pills pass their own border; they keep the rim.
        assertFalse(glassBorderIsChosen(variant, framed, Color(0x12345678)))
    }

    /** The Customizer's Reset outline and the accent-swatch ring must read on light glass too. */
    @Test fun customizerBoundariesReadOnEveryPreset() {
        var lowest = Float.MAX_VALUE
        for (preset in UiStyle.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = cardStyle))
            val resetFill = s.pillInactiveBg.compositeOver(s.canvasBg)
            val reset = s.visibleBoundaryColor(preferred = s.cardBorder, fills = listOf(s.pillInactiveBg))
                .compositeOver(resetFill)
            lowest = minOf(lowest, contrastRatio(reset, resetFill), contrastRatio(reset, s.canvasBg))
            assertTrue("$preset/$cardStyle reset on fill", contrastRatio(reset, resetFill) >= BOUNDARY_CONTRAST)
            assertTrue("$preset/$cardStyle reset on canvas", contrastRatio(reset, s.canvasBg) >= BOUNDARY_CONTRAST)
            val ring = s.visibleBoundaryColor(preferred = s.colors.outlineVariant)
            for (fill in s.cardFills()) {
                val card = fill.compositeOver(s.canvasBg)
                lowest = minOf(lowest, contrastRatio(ring.compositeOver(card), card))
                assertTrue("$preset/$cardStyle swatch ring", contrastRatio(ring.compositeOver(card), card) >= BOUNDARY_CONTRAST)
            }
        }
        println("CUSTOMIZER_OUTLINES lowest=%.2f".format(java.util.Locale.US, lowest))
    }

    /** An unselected Customizer tile keeps a readable outline on its card, Borderless included. */
    @Test fun customizerTileOutlineReadsOnEveryCardAndWeight() {
        var lowest = Float.MAX_VALUE
        val weights = listOf<CardBorderWeight?>(null) + CardBorderWeight.entries
        for (preset in UiStyle.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) for (weight in weights) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = cardStyle, cardBorderWeight = weight))
            val outline = s.optionTileBorder()
            for (fill in s.cardFills()) {
                val card = fill.compositeOver(s.canvasBg)
                val tile = s.cardBg.compositeOver(card)
                for (surface in listOf(card, tile)) {
                    val ratio = contrastRatio(outline.compositeOver(surface), surface)
                    lowest = minOf(lowest, ratio)
                    assertTrue("$preset/$cardStyle/$weight tile outline %.2f".format(java.util.Locale.US, ratio), ratio >= BOUNDARY_CONTRAST)
                }
            }
        }
        println("CUSTOMIZER_TILE_OUTLINE lowest=%.2f".format(java.util.Locale.US, lowest))
    }

    /** A chosen accent tints the chorus band and the companion colours; text and the accent still read on the chorus. */
    @Test fun chosenAccentReachesChorusAndCompanionColours() {
        var lowestBody = Float.MAX_VALUE
        var lowestAccent = Float.MAX_VALUE
        var untinted = 0
        for (preset in UiStyle.entries) for (accent in AccentColorVariant.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
            val base = styleSpecFor(preset)
            val s = base.applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = cardStyle))
            val card = s.cardBg.compositeOver(s.canvasBg)
            val label = "$preset/$accent/$cardStyle"
            // On the lyrics page, and as a chosen tile on a Customizer card.
            for (backdrop in listOf(s.canvasBg, card)) {
                val chorus = s.chorusBg.compositeOver(backdrop)
                val body = contrastRatio(s.colors.onSurface, chorus)
                val onChorus = contrastRatio(s.colors.primary, chorus)
                lowestBody = minOf(lowestBody, body)
                lowestAccent = minOf(lowestAccent, onChorus)
                assertTrue("$label chorus body %.2f".format(java.util.Locale.US, body), body >= 7f)
                assertTrue("$label chorus accent %.2f".format(java.util.Locale.US, onChorus), onChorus >= 4.5f)
            }
            if (s.chorusBg.compositeOver(s.canvasBg) == card) untinted++
            assertEquals("$label surfaceTint", s.colors.primary, s.colors.surfaceTint)
            assertNotEquals("$label secondary", base.colors.secondary, s.colors.secondary)
            assertTrue("$label inversePrimary", contrastRatio(s.colors.inversePrimary, s.colors.inverseSurface) >= 4.5f)
        }
        println("ACCENT_CHORUS lowestBody=%.2f lowestAccent=%.2f untinted=%d".format(java.util.Locale.US, lowestBody, lowestAccent, untinted))
    }

    @Test fun presetChorusAndSecondaryStayWithoutAChosenAccent() {
        for (preset in UiStyle.entries) for (cardStyle in CardStyleOverride.entries) {
            val base = styleSpecFor(preset)
            val s = base.applyVariantOverrides(UiVariantOverrides(cardStyle = cardStyle))
            assertEquals("$preset/$cardStyle", base.chorusBg, s.chorusBg)
            assertEquals("$preset/$cardStyle", base.colors.secondary, s.colors.secondary)
        }
    }

    /** Light presets whose icons wear the accent follow a new accent; ink-drawn icons stay ink. */
    @Test fun accentColouredIconsFollowTheChosenAccent() {
        for (accent in AccentColorVariant.entries) {
            val clay = styleSpecFor(UiStyle.SOFT_CLAY)
            val s = clay.applyVariantOverrides(UiVariantOverrides(accentColor = accent))
            val surface = s.iconButtonBg.compositeOver(s.canvasBg)
            if (Color(accent.hexArgb) != clay.colors.primary) assertNotEquals("$accent", clay.iconButtonTint, s.iconButtonTint)
            assertTrue("$accent icon", contrastRatio(s.iconButtonTint, surface) >= 4.5f)
            for (ink in listOf(UiStyle.NEO_BRUTAL, UiStyle.MINIMAL_MONO, UiStyle.KINDLE_EINK)) {
                val base = styleSpecFor(ink)
                assertEquals("$ink/$accent", base.iconButtonTint, base.applyVariantOverrides(UiVariantOverrides(accentColor = accent)).iconButtonTint)
            }
        }
    }

    /** Choosing only an accent keeps the clay and linear-sheen rims; the sheen's top light takes the accent. */
    @Test fun anAccentAloneKeepsThePresetFrame() {
        val accentOnly = UiVariantOverrides(accentColor = AccentColorVariant.entries.first())
        assertFalse(cardFrameIsChosen(accentOnly))
        assertTrue(cardFrameIsChosen(UiVariantOverrides(cardStyle = CardStyleOverride.entries.first())))
        assertTrue(cardFrameIsChosen(UiVariantOverrides(cardBorderWeight = CardBorderWeight.BOLD)))
        val linear = styleSpecFor(UiStyle.LINEAR_DARK)
        assertEquals(Color(0x66818CF8), linearSheenTop(linear, UiVariantOverrides()))
        val tinted = linear.applyVariantOverrides(accentOnly)
        assertEquals(tinted.colors.primary.copy(alpha = 0.4f), linearSheenTop(tinted, accentOnly))
    }

    /** The slider's thumb and fill dots read (3:1) on every preset's and accent's fill. */
    @Test fun sliderDotsReadOnEveryAccent() {
        for (preset in UiStyle.entries) for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent))
            for (t in listOf(0f, 0.5f, 1f)) {
                val fill = androidx.compose.ui.graphics.lerp(s.colors.primary, s.colors.secondary, t)
                assertTrue("$preset/$accent/$t", contrastRatio(sliderDotColor(fill), fill) >= 3f)
            }
        }
    }

    /** Bento's selected tab label reads on its whole gradient, also when a card style shades the accent. */
    @Test fun bentoSelectedTabReadsWithEveryCardStyleAndAccent() {
        val bento = UiStyle.entries.filter { styleSpecFor(it).surfaceKind == SurfaceKind.BENTO }
        assertTrue(bento.isNotEmpty())
        for (preset in bento) for (accent in listOf<AccentColorVariant?>(null) + AccentColorVariant.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(accentColor = accent, cardStyle = cardStyle))
            val dock = s.navBg.compositeOver(s.canvasBg)
            val (colors, label) = bentoActiveTab(s, customAccent = accent != null)
            for (c in colors) {
                val ratio = contrastRatio(label, c.compositeOver(dock))
                assertTrue("$preset/$accent/$cardStyle %.2f".format(java.util.Locale.US, ratio), ratio >= 4.5f)
            }
        }
    }

    @Test fun visibleBoundaryKeepsAReadableColourAsIs() {
        val swiss = styleSpecFor(UiStyle.NOTHING_SWISS)
        assertEquals(swiss.cardBorder, swiss.visibleBoundaryColor())
    }

    @Test fun darkClayHighlightNeverPaintsOpaqueWhite() {
        assertTrue(clayHighlightColor(isDark = true).alpha <= 0.15f)
        assertTrue(clayShadowColor(isDark = true).alpha >= 0.4f)
        assertTrue(clayHighlightColor(isDark = false).alpha >= 0.7f)
    }

    /**
     * The collapsed pill as it is painted: one that follows a glass theme
     * shows the frosted tint over the canvas (the blur ignores the fill) and
     * the sheen on top; any other pill shows its fill over the page.
     */
    private fun paintedPill(style: AppStyleSpec, pill: ReaderTopBarPill, page: Color): List<Color> =
        paintedSurface(style, pill.fill, under = page, glass = pill.followsTheme && style.surfaceKind == SurfaceKind.GLASS)

    @Test fun readerTopBarPillReadsOnEveryPageAndTheme() {
        val failures = mutableListOf<String>()
        var lowest = Float.MAX_VALUE
        for (preset in UiStyle.entries) for (cardStyle in listOf<CardStyleOverride?>(null) + CardStyleOverride.entries) {
            val s = styleSpecFor(preset).applyVariantOverrides(UiVariantOverrides(cardStyle = cardStyle))
            // (page, lyric text) pairs as ReaderScreen picks them.
            val pages = buildList {
                ReaderBackgrounds.forEachIndexed { index, bg ->
                    if (bg != null) add(bg to if (index == NIGHT_BACKGROUND) ReaderPageColors.NightText else ReaderPageColors.TintText)
                }
                add(s.canvasBg to s.colors.onSurface)
                add(Color(0xFF1E3A8A) to Color(0xFFF8FAFC)) // Spotify full, lightest stop
                add(Color(0xFF070B12) to Color(0xFFF8FAFC)) // Stage Pro
                add(Color(0xFFFAF3E3) to Color(0xFF2B2118)) // Manuscript paper
            }
            for ((page, text) in pages) {
                val pill = resolveReaderTopBarPill(s, text)
                for (surface in paintedPill(s, pill, page)) {
                    val ratio = contrastRatio(text, surface)
                    lowest = minOf(lowest, ratio)
                    if (ratio < 4.5f) failures.add("$preset/$cardStyle page=$page followsTheme=${pill.followsTheme} %.2f".format(java.util.Locale.US, ratio))
                }
            }
        }
        println("READER_PILL lowest=%.2f".format(java.util.Locale.US, lowest))
        assertTrue("reader pill below 4.5:1: ${failures.take(20).joinToString()}", failures.isEmpty())
    }

    @Test fun readerTopBarPillLeavesGlassWhenThePageFlipsPolarity() {
        for (preset in UiStyle.entries) {
            val s = styleSpecFor(preset)
            val flipped = if (s.isDark) ReaderPageColors.TintText else ReaderPageColors.NightText
            assertFalse("$preset", resolveReaderTopBarPill(s, flipped).followsTheme)
            assertTrue("$preset", resolveReaderTopBarPill(s, s.colors.onSurface).followsTheme)
        }
    }
}
