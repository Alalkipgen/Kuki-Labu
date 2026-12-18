package com.kukilabu.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class CardStyleOverride(val label: String) {
    GLASS("Liquid Glass"),
    CLAY("3D Clay"),
    BRUTAL("Neo-Brutal"),
    GRADIENT_GLOW("Gradient Glow"),
    EDITORIAL_FLAT("Editorial Book"),
    CYBER_CUT("Cyber Cut"),
    STANDARD("Classic Card"),
}

@Serializable
enum class CardBorderWeight(val label: String, val widthDp: Float) {
    NONE("Borderless", 0f),
    HAIRLINE("Hairline", 0.75f),
    BOLD("Bold Frame", 2.25f),
}

@Serializable
enum class SliderStyleVariant(val label: String, val subtitle: String) {
    SLIM_MINIMAL("Slim Minimal", "Sleek 4dp line + dot"),
    CAPSULE_FILL("Capsule Fill", "iOS pill-fill bar"),
    STEPPED_TICKS("Stepped Ticks", "Precision ruler scale"),
    NEON_GLOW("Neon Glow", "Luminous gradient bar"),
    CHUNKY_RETRO("Chunky Retro", "Bold framed segments"),
}

@Serializable
enum class CornerRadiusVariant(val label: String, val radiusDp: Int) {
    SHARP("Sharp", 4),
    SOFT("Soft", 16),
    PILL("Pill", 24),
}

@Serializable
enum class AccentColorVariant(val label: String, val hexArgb: Long) {
    BLUE("Ocean Blue", 0xFF1D4ED8L),
    TEAL("Mint Teal", 0xFF0D9488L),
    VIOLET("Royal Violet", 0xFF7C3AEDL),
    CORAL("Sunset Coral", 0xFFEA4C59L),
    GOLD("Warm Amber", 0xFFD97706L),
    EMERALD("Cyber Mint", 0xFF10B981L),
    ROSE("Crimson Rose", 0xFFE11D48L),
    CYAN("Sky Cyan", 0xFF0284C7L),
    MONO("Obsidian", 0xFF18181BL),
}

@Serializable
enum class IconPackVariant(val label: String, val subtitle: String) {
    ROUNDED("Music Studio", "Open book + gear"),
    OUTLINED("Minimal Line", "Reading book + sliders"),
    FILLED("Bold Compass", "Book + compass"),
    SHARP("Tech Grid", "Star + dashboard"),
    WORSHIP_CLASSIC("Sacred Hymn", "Church + caring hands"),
    PLAYFUL_POP("Vinyl Pop", "Disc + artist palette"),
}

@Serializable
enum class BadgeStyleOverride(val label: String) {
    PILL_FILLED("Filled Pill"),
    OUTLINE_RING("Hollow Ring"),
    MONOSPACE_TAG("[01] Mono"),
    TYPO_ONLY("Text Only"),
}

@Serializable
enum class ListDensityVariant(val label: String) {
    COMPACT("Compact"),
    BALANCED("Balanced"),
    COZY("Cozy"),
}

/**
 * How a hymn list is laid out: one panel holding every row with a
 * hairline between them (the default), or each hymn on a card of its
 * own. Editorial themes draw flat rows either way.
 */
@Serializable
enum class HymnListLayout {
    ONE_PANEL,
    SEPARATE_CARDS,
}

/**
 * The book bar's look (the Library's tabs, Go to hymn number, Search and
 * Saved): one track holding every book (the default), or a pill per book
 * with a gap between them.
 */
@Serializable
enum class BookBarStyle {
    BAR,
    PILLS,
}

/**
 * The book bar's segment height. 48 dp is the recommended touch size;
 * 40 dp is the owner's compact choice, shorter than that on purpose.
 * Labels still grow with the phone's font size and the bar with them.
 */
@Serializable
enum class BookBarHeight(val heightDp: Int) {
    REGULAR(48),
    COMPACT(40),
}

@Serializable
enum class DockStyleOverride(val label: String) {
    GLASS_PILL("Glass Pill"),
    STANDARD_PILL("Classic Pill"),
    ICON_ONLY("Icon Only"),
    FLAT_EDITORIAL("Flat Bar"),
}

@Serializable
enum class ReaderLayoutVariant(val label: String, val subtitle: String) {
    CARDED("Editorial Clean", "Frameless header & line"),
    BOOK_PAGE("Hymnbook Page", "Printed book hairlines"),
    CENTERED("Worship Centered", "Centered projection"),
    SPOTIFY_FULL("Spotify Full-Bleed", "Bold lyrics on wash"),
    APPLE_GLOW("Apple Music Glow", "Luminous frosted aura"),
    SPLIT_CARDS("Split Stanza Cards", "Each verse in a card"),
    MINIMAL_ZEN("Minimal Zen", "Distraction-free clean"),
    EDITORIAL_DROP("Editorial Drop-Cap", "Large verse numerals"),
    STAGE_PRO("Stage Choir Pro", "High-contrast live"),
    MANUSCRIPT("Manuscript Paper", "Warm ruled notebook"),
}

/**
 * The top of the lyrics page (D-164). Compact, the default, puts the
 * number in a small chip beside the book and sol-fa, with the title under
 * them; Comfortable (shown as "Card") puts the book, title and sol-fa in
 * a card and leaves the number to the top bar; Classic centres a big
 * number above the title.
 */
@Serializable
enum class LyricsHeaderStyle {
    COMPACT,
    COMFORTABLE,
    CLASSIC,
}

/**
 * How the default lyrics layout marks each verse (see docs/DESIGN.md):
 * Inline, the default, starts the first line with the bold accent
 * number; Drop sets a serif numeral two lines deep beside the verse;
 * Label puts "Verse 1" in italic over it.
 */
@Serializable
enum class LyricsVerseStyle {
    INLINE,
    DROP,
    LABEL,
}

/**
 * How the default lyrics layout sets the chorus: Band, the default, puts
 * it on the accent's light tint with an accent bar and 🔁; Bracket draws
 * a thin [ beside it; Card puts it in the theme's card with ♫. A saved
 * "INDENT" (the old default, no longer offered) reads as Band.
 */
@Serializable
enum class LyricsChorusStyle {
    BAND,
    BRACKET,
    CARD,
}

/** No longer offered: the lyrics header decides the title's look. Kept so stored settings still parse. */
@Serializable
enum class LyricsTitleStyle(val label: String) {
    EDITORIAL_CLEAN("Editorial Clean"),
    GRADIENT_BANNER("Gradient Banner"),
    ACCENT_LEFT_BAR("Accent Left-Bar"),
    CENTERED_CLASSIC("Centered Classic"),
}

@Serializable
enum class LyricsNumberStyle(val label: String) {
    GLASS_PILL("Glass Pill"),
    SOLID_ACCENT("Solid Accent"),
    SWISS_MONO("Swiss Stamp"),
    MINIMAL_SLASH("Minimal Slash"),
}

/** No longer offered: the lyrics header places the sol-fa. Kept so stored settings still parse. */
@Serializable
enum class LyricsSolfaStyle(val label: String) {
    RIGHT_WHISPER("Right Whisper"),
    DARK_MICRO_CHIP("Dark Micro-Chip"),
    CENTERED_QUOTE("Centered Quote"),
    LEFT_MONO_BAR("Left Mono Bar"),
}

@Serializable
enum class LyricsPlayerDockStyle(val label: String) {
    FLOATING_GLASS("Floating Glass"),
    SPLIT_THREE_POD("Split 3-Pod"),
    NEO_BRUTAL("Neo-Brutal"),
    FRAMELESS_MINIMAL("Frameless"),
}

@Serializable
enum class PlayButtonStyle(val label: String) {
    SPOTIFY_CIRCLE("Spotify Circle"),
    APPLE_GLASS_ORB("Apple Glass Orb"),
    SQUIRCLE_STUDIO("Squircle Studio"),
    NEON_VINYL("Neon Vinyl"),
}

/**
 * How the lyrics dock draws ⏮ and ⏭ (and − / + while auto-scroll runs).
 * The names are the saved values; the labels are what the Customizer shows.
 */
@Serializable
enum class NavButtonStyle(val label: String) {
    SOFT_DISC("Soft Disc"),
    GHOST("Glyph"),
    TONAL_SQUIRCLE("Squircle"),
    ACCENT_RING("Connected"),
}

/**
 * The two buttons beside ❚❚ while auto-scroll runs: − / + (the default),
 * or the same two jobs drawn as 10-second skip icons in music player
 * order (⏮ · replay 10 · ❚❚ · forward 10 · ⏭).
 */
@Serializable
enum class AutoScrollButtons(val label: String) {
    PLUS_MINUS("− / +"),
    SKIP("Skip icons"),
}

@Serializable
data class UiVariantOverrides(
    val cardStyle: CardStyleOverride? = null,
    val cardBorderWeight: CardBorderWeight? = null,
    val sliderStyle: SliderStyleVariant = SliderStyleVariant.SLIM_MINIMAL,
    val cornerRadius: CornerRadiusVariant? = null,
    val glassBlurDp: Int? = null,
    val accentColor: AccentColorVariant? = null,
    val iconPack: IconPackVariant = IconPackVariant.ROUNDED,
    val badgeStyle: BadgeStyleOverride? = null,
    val listDensity: ListDensityVariant = ListDensityVariant.BALANCED,
    val dockStyle: DockStyleOverride? = null,
    val readerLayout: ReaderLayoutVariant = ReaderLayoutVariant.CARDED,
    val lyricsHeaderStyle: LyricsHeaderStyle = LyricsHeaderStyle.COMPACT,
    val lyricsVerseStyle: LyricsVerseStyle = LyricsVerseStyle.INLINE,
    val lyricsChorusStyle: LyricsChorusStyle = LyricsChorusStyle.BAND,
    // Title and sol-fa styles are no longer read (the lyrics header
    // decides both); the fields stay so saved overrides still parse.
    val lyricsTitleStyle: LyricsTitleStyle = LyricsTitleStyle.EDITORIAL_CLEAN,
    val lyricsNumberStyle: LyricsNumberStyle = LyricsNumberStyle.GLASS_PILL,
    val lyricsSolfaStyle: LyricsSolfaStyle = LyricsSolfaStyle.RIGHT_WHISPER,
    val lyricsPlayerDockStyle: LyricsPlayerDockStyle = LyricsPlayerDockStyle.FLOATING_GLASS,
    val playButtonStyle: PlayButtonStyle = PlayButtonStyle.SPOTIFY_CIRCLE,
    // Hymn of the day is opt-in since the Home redesign (D-40). A new
    // storage key, so a stored `true` from the old default doesn't
    // carry over; the old key is ignored on read.
    @SerialName("hymnOfDayOnHome")
    val showHymnOfDay: Boolean = false,
    // The Continue card took over the Recently viewed strip's switch,
    // so it keeps that storage key and the owner's earlier choice.
    @SerialName("showRecentlyViewed")
    val showContinueCard: Boolean = true,
    val hymnListLayout: HymnListLayout = HymnListLayout.ONE_PANEL,
    val bookBarStyle: BookBarStyle = BookBarStyle.BAR,
    val bookBarHeight: BookBarHeight = BookBarHeight.REGULAR,
    val navButtonStyle: NavButtonStyle = NavButtonStyle.SOFT_DISC,
    val autoScrollButtons: AutoScrollButtons = AutoScrollButtons.PLUS_MINUS,
) {
    fun hasCustomizations(): Boolean = this != UiVariantOverrides()

    /** Reading and Home preferences are not theme changes. */
    fun hasThemeCustomizations(): Boolean = copy(
        lyricsHeaderStyle = LyricsHeaderStyle.COMPACT,
        lyricsVerseStyle = LyricsVerseStyle.INLINE,
        lyricsChorusStyle = LyricsChorusStyle.BAND,
        showHymnOfDay = false,
        showContinueCard = true,
        // No longer read, so an old saved value changes nothing on screen.
        lyricsTitleStyle = LyricsTitleStyle.EDITORIAL_CLEAN,
        lyricsSolfaStyle = LyricsSolfaStyle.RIGHT_WHISPER,
    ) != UiVariantOverrides()

    /**
     * What survives picking a preset theme: the reading choices made
     * from the lyrics page (its header, verse and chorus), not the theme
     * customizations.
     */
    fun readerChoicesOnly(): UiVariantOverrides = UiVariantOverrides(
        lyricsHeaderStyle = lyricsHeaderStyle,
        lyricsVerseStyle = lyricsVerseStyle,
        lyricsChorusStyle = lyricsChorusStyle,
        showHymnOfDay = showHymnOfDay,
        showContinueCard = showContinueCard,
    )

    /**
     * What survives picking another preset: the reading choices, the list
     * density, the hymn list layout and the book bar's design and height,
     * sizes and layouts the user chose rather than a theme look.
     */
    fun keptAcrossPresets(): UiVariantOverrides = readerChoicesOnly().copy(
        listDensity = listDensity,
        hymnListLayout = hymnListLayout,
        bookBarStyle = bookBarStyle,
        bookBarHeight = bookBarHeight,
    )
}

@Serializable
data class SavedCustomTheme(
    val id: String,
    val name: String,
    val baseStyleName: String,
    val overrides: UiVariantOverrides,
)

object VariantCodec {
    /** The most saved themes kept; the newest come first. */
    const val MAX_SAVED_THEMES = 12

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        // An option value this version does not know (saved by a newer
        // one) falls back to that option's default; the others are kept.
        coerceInputValues = true
    }

    fun parseOverrides(raw: String?): UiVariantOverrides {
        if (raw.isNullOrBlank()) return UiVariantOverrides()
        return runCatching { json.decodeFromString<UiVariantOverrides>(raw) }
            .getOrDefault(UiVariantOverrides())
    }

    fun serializeOverrides(overrides: UiVariantOverrides): String =
        json.encodeToString(overrides)

    fun parseSavedThemes(raw: String?): List<SavedCustomTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<SavedCustomTheme>>(raw) }
            .getOrDefault(emptyList())
    }

    fun serializeSavedThemes(themes: List<SavedCustomTheme>): String =
        json.encodeToString(themes)

    fun addTheme(
        existing: List<SavedCustomTheme>,
        name: String,
        baseStyleName: String,
        overrides: UiVariantOverrides,
        id: String,
    ): List<SavedCustomTheme> {
        val trimmed = name.trim().take(28)
        if (trimmed.isEmpty()) return existing
        val entry = SavedCustomTheme(
            id = id,
            name = trimmed,
            baseStyleName = baseStyleName,
            overrides = overrides,
        )
        return (listOf(entry) + existing.filterNot { it.name.equals(trimmed, ignoreCase = true) })
            .take(MAX_SAVED_THEMES)
    }

    fun deleteTheme(existing: List<SavedCustomTheme>, id: String): List<SavedCustomTheme> =
        existing.filterNot { it.id == id }
}
