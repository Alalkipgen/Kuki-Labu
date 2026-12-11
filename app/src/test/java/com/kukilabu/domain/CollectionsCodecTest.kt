package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionsCodecTest {
    @Test
    fun createToggleDeleteAndRoundTrip() {
        var list = CollectionsCodec.create(emptyList(), "Youth Night", "c1")
        list = CollectionsCodec.create(list, "Acoustic", "c2")
        // Duplicate name (case-insensitive) is ignored.
        list = CollectionsCodec.create(list, "youth night", "c3")
        assertEquals(2, list.size)

        val k1 = EntryKey("houbungla", 12)
        val k2 = EntryKey("ladeilhen", 7)
        list = CollectionsCodec.toggleEntry(list, "c1", k1)
        list = CollectionsCodec.toggleEntry(list, "c1", k2)
        assertEquals(listOf(k1, k2), list.first().entries)

        val encoded = CollectionsCodec.serialize(list)
        val decoded = CollectionsCodec.parse(encoded)
        assertEquals(list, decoded)

        list = CollectionsCodec.toggleEntry(list, "c1", k1)
        assertEquals(listOf(k2), list.first().entries)

        list = CollectionsCodec.delete(list, "c2")
        assertEquals(1, list.size)
        assertTrue(list.all { it.id == "c1" })
    }
}
