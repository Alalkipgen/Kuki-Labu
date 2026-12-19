package com.kukilabu.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconTest {

    @Test
    fun aNewInstallShowsTheLyre() {
        assertEquals(AppIcon.LYRE, AppIcon.DEFAULT)
        assertEquals(AppIcon.LYRE, AppIcon.fromKey(null))
    }

    @Test
    fun theKeptKeysAreStableAndReadBack() {
        // What phones already keep: renaming a key would reset their pick.
        assertEquals(listOf("lyre", "book_music"), AppIcon.entries.map { it.key })
        for (icon in AppIcon.entries) assertEquals(icon, AppIcon.fromKey(icon.key))
    }

    @Test
    fun anUnknownKeyFallsBackToTheLyre() {
        assertEquals(AppIcon.LYRE, AppIcon.fromKey("harp"))
        assertEquals(AppIcon.LYRE, AppIcon.fromKey(""))
    }
}
