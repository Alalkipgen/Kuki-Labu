package com.kukilabu.ui.components

/**
 * SAMPLE BRANCH ONLY (samples/step2, never merged into main).
 *
 * Switches that the DesignSamples instrumented class flips before each
 * launch, so the options of the owner's Step 2 decisions are drawn by
 * the real app: its fonts, glass and fitting. Every default is the app
 * as it is today.
 */
object DesignSample {
    /** Q1: how a book is chosen. */
    enum class Selector { TODAY, BAR_EVERYWHERE, PILLS_EVERYWHERE, BY_ROLE }

    /** Q3: book chips at a large font size. */
    enum class LargeText { TODAY, CAPPED, GROW_SHORT, GROW_SCROLL }

    /** Q4: sheet headers and bottom buttons. */
    enum class Sheets { TODAY, SHARED_WITH_BUTTON, SHARED_NO_CLOSE_BUTTON }

    /** Q5: dialogs. */
    enum class Dialogs { TODAY, PLAIN_M3, FROSTED_TEXT_BUTTONS, FROSTED_PILL_BUTTONS }

    /** Q4 extras: the sheets' close button. */
    enum class CloseStyle { TODAY, STRONG_ROUND, CLOSE_CHIP }

    var selector = Selector.TODAY

    /** Q2: book chip and bar segment height in dp; null = today (pills 34, bar 40). */
    var chipHeightDp: Float? = null
    var largeText = LargeText.TODAY
    var sheets = Sheets.TODAY
    var dialogs = Dialogs.TODAY
    var closeStyle = CloseStyle.TODAY

    /** Q4/Q5 extras: centred sheet and dialog titles, "Hymn number", dialog titles at 21 sp. */
    var centredTitles = false

    val sharedSheets: Boolean get() = sheets != Sheets.TODAY
    val closeButtons: Boolean get() = sheets != Sheets.SHARED_NO_CLOSE_BUTTON
    val growText: Boolean get() = largeText == LargeText.GROW_SHORT || largeText == LargeText.GROW_SCROLL

    fun reset() {
        selector = Selector.TODAY
        chipHeightDp = null
        largeText = LargeText.TODAY
        sheets = Sheets.TODAY
        dialogs = Dialogs.TODAY
        closeStyle = CloseStyle.TODAY
        centredTitles = false
    }

    private val ShortNames = mapOf("Houbungla" to "HBL", "Ladeilhen" to "LDL", "Lachom" to "LCM")

    fun shortName(label: String): String = ShortNames[label] ?: label

    /**
     * The labels to draw under GROW_SHORT: every full name if they fit,
     * else the selected one full and the rest short, else all short (the
     * row scrolls if even that does not fit). Other modes: the full names.
     */
    fun labelsToDraw(full: List<String>, selectedIndex: Int, fits: (List<String>) -> Boolean): List<String> {
        if (largeText != LargeText.GROW_SHORT || fits(full)) return full
        val mixed = full.mapIndexed { i, label -> if (i == selectedIndex) label else shortName(label) }
        return if (fits(mixed)) mixed else full.map(::shortName)
    }
}
