package com.kukilabu.data.prefs

import com.kukilabu.ui.theme.ReaderTextSizes
import org.junit.Assert.assertEquals
import org.junit.Test

/** The lyrics open at 16 sp until a size is chosen; a chosen step or custom size is kept. */
class ReaderTextDefaultTest {

    @Test fun lyricsOpenAtSixteenSp() {
        assertEquals(0, UserSettings.DEFAULT_READER_TEXT_STEP)
        assertEquals(16f, UserSettings().effectiveReaderTextSizeSp(ReaderTextSizes))
    }

    @Test fun theScaleIsUnchanged() {
        assertEquals(listOf(16f, 19f, 22f, 26f, 30f, 34f), ReaderTextSizes)
    }

    @Test fun aChosenSizeIsKept() {
        assertEquals(22f, UserSettings(readerTextStep = 2).effectiveReaderTextSizeSp(ReaderTextSizes))
        assertEquals(24f, UserSettings(customTextSizeSp = 24).effectiveReaderTextSizeSp(ReaderTextSizes))
    }
}
