package com.kukilabu.ui.share

/**
 * The lyric card's layout numbers, in pixels on the 1080-wide image
 * (docs/DESIGN.md, Lyric card). Plain Kotlin so the JVM tests can pin
 * them; [LyricCardRenderer] draws with exactly these values, and the
 * sheet's preview is the same renderer scaled down (WYSIWYG, D-48).
 */
object LyricCardLayout {
    const val SIDE_PAD = 96f
    const val BADGE = 132f
    const val BADGE_RADIUS = 32f
    const val BADGE_GAP = 36f
    const val TITLE_PX = 54f
    const val TITLE_LINE_HEIGHT = 1.16f
    const val TITLE_MAX_LINES = 2
    const val SUBTITLE_PX = 30f
    const val SUBTITLE_GAP = 16f
    const val BODY_TOP_GAP = 64f
    const val BODY_BOTTOM_GAP = 56f
    const val LYRIC_LINE_HEIGHT = 1.24f
    const val LYRIC_INDENT = 52f
    const val LYRIC_MIN_PX = 34
    const val LYRIC_STEP_PX = 2
    const val ACCENT_BAR = 9f
    const val FOOTER_TOP = 50f
    const val DIVIDER = 3f
    const val PILL_HEIGHT = 88f
    const val PILL_TEXT_PX = 36f
    const val WORDMARK_PX = 28f
    const val WORDMARK_ALPHA = 0.55f

    /** Top padding, bottom padding and the first lyric size tried, per size. */
    data class Metrics(val padTop: Float, val padBottom: Float, val startLyricPx: Int)

    fun metrics(aspect: LyricCardAspect): Metrics = when (aspect) {
        LyricCardAspect.PORTRAIT -> Metrics(padTop = 130f, padBottom = 110f, startLyricPx = 66)
        LyricCardAspect.STORY -> Metrics(padTop = 230f, padBottom = 190f, startLyricPx = 76)
        LyricCardAspect.SQUARE -> Metrics(padTop = 96f, padBottom = 88f, startLyricPx = 58)
    }

    /** The number badge's text size: smaller for three digits and more, so "#247" fits the badge. */
    fun badgeTextPx(label: String): Float = if (label.length > 3) 42f else 50f

    /**
     * The biggest lyric size from [start] down to [LYRIC_MIN_PX], in
     * [LYRIC_STEP_PX] steps, for which [fits] holds; [LYRIC_MIN_PX] when
     * none does (the renderer then fades the bottom instead of cutting).
     */
    fun fitLyricPx(start: Int, fits: (Int) -> Boolean): Int {
        var px = start
        while (px > LYRIC_MIN_PX && !fits(px)) px -= LYRIC_STEP_PX
        return px.coerceAtLeast(LYRIC_MIN_PX)
    }

    /** The line under the title: "HOUBUNGLA · VERSE 1" (book, then section), upper-cased. */
    fun subtitle(bookTitle: String?, sectionLabel: String): String =
        listOfNotNull(bookTitle?.takeIf { it.isNotBlank() }, sectionLabel.takeIf { it.isNotBlank() })
            .joinToString(" · ")
            .uppercase()

    /** The style stored by name in settings, or Ocean when the name is missing or unknown. */
    fun storedStyle(name: String?): LyricCardStyle =
        LyricCardStyle.entries.firstOrNull { it.name == name } ?: LyricCardStyle.SPOTIFY_OCEAN

    /** The size stored by name in settings, or 4:5 Post when the name is missing or unknown. */
    fun storedAspect(name: String?): LyricCardAspect =
        LyricCardAspect.entries.firstOrNull { it.name == name } ?: LyricCardAspect.PORTRAIT
}
