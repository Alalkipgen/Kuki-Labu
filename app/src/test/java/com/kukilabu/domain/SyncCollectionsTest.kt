package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Collections in the sync file and its merge: groups inside Favourites, every hymn in one a favourite. */
class SyncCollectionsTest {

    private fun fav(n: Int) = SyncFile.Favourite("houbungla", n, addedAt = n.toLong())
    private fun e(n: Int) = Backup.Entry("houbungla", n)
    private fun collection(id: String, name: String, vararg hymns: Int, createdAt: Long = 1) =
        SyncFile.Collection(id, name, createdAt = createdAt, entries = hymns.map(::e))

    private fun merge(base: SyncFile.Contents?, phone: SyncFile.Contents, drive: SyncFile.Contents?, now: Long = 1_000) =
        SyncMerge.merge(base, phone, drive, now)

    @Test
    fun addingToACollectionOnOnePhoneOutlivesUnfavouritingOnAnother() {
        val base = SyncFile.of(favourites = listOf(fav(5), fav(12)), collections = listOf(collection("c", "Christmas", 5)))
        // This phone un-favourited 12; another phone added it to Christmas.
        val phone = SyncFile.of(favourites = listOf(fav(5)), collections = listOf(collection("c", "Christmas", 5)))
        val drive = SyncFile.of(favourites = listOf(fav(5), fav(12)), collections = listOf(collection("c", "Christmas", 5, 12)))
        val r = merge(base, phone, drive)
        assertEquals(listOf(5, 12), r.merged.favourites.map { it.number })
        assertEquals(listOf(e(5), e(12)), r.merged.collections.single().entries)
        assertEquals(listOf(EntryKey("houbungla", 12)), r.phone.favouritesAdded.map { it.key() })
        assertEquals(listOf("c"), r.phone.collectionsSaved.map { it.id })
    }

    @Test
    fun unfavouritingTakesTheHymnOutOfItsCollectionsEverywhere() {
        val base = SyncFile.of(favourites = listOf(fav(5), fav(12)), collections = listOf(collection("c", "Christmas", 5, 12)))
        val phone = SyncFile.of(favourites = listOf(fav(5)), collections = listOf(collection("c", "Christmas", 5)))
        val r = merge(base, phone, base)
        assertEquals(listOf(5), r.merged.favourites.map { it.number })
        assertEquals(listOf(e(5)), r.merged.collections.single().entries)
        assertTrue(r.upload)
        assertTrue(r.phone.isEmpty)
        // The other phone then loses both.
        val other = merge(base, base, r.merged)
        assertEquals(listOf(EntryKey("houbungla", 12)), other.phone.favouritesRemoved)
        assertEquals(listOf(e(5)), other.phone.collectionsSaved.single().entries)
    }

    @Test
    fun twoCollectionsWithTheSameNameBecomeTheOlderOne() {
        val base = SyncFile.of()
        val phone = SyncFile.of(favourites = listOf(fav(1)), collections = listOf(collection("b", "Christmas", 1, createdAt = 2)))
        val drive = SyncFile.of(favourites = listOf(fav(2)), collections = listOf(collection("a", "christmas", 2, createdAt = 1)))
        for (b in listOf(base, null)) {
            val r = merge(b, phone, drive)
            val c = r.merged.collections.single()
            assertEquals("a", c.id)
            assertEquals("christmas", c.name)
            assertEquals(listOf(e(1), e(2)), c.entries)
            assertEquals(listOf("b"), r.phone.collectionsRemoved)
            assertEquals(listOf("a"), r.phone.collectionsSaved.map { it.id })
            assertEquals(listOf(1, 2), r.merged.favourites.map { it.number })
        }
    }

    @Test
    fun aCollectionsHymnsHaveNoOrderAndASecondSyncChangesNothing() {
        val drive = SyncFile.of(favourites = listOf(fav(1), fav(3)), collections = listOf(collection("c", "Youth", 1, 3)))
        val phone = SyncFile.of(favourites = listOf(fav(1), fav(3)), collections = listOf(collection("c", "Youth", 3, 1)))
        val r = merge(drive, phone, drive)
        assertFalse(r.upload)
        assertTrue(r.phone.isEmpty)
    }

    @Test
    fun aRenameAndAddedHymnsFromTwoPhonesBothStay() {
        val base = SyncFile.of(favourites = listOf(fav(1)), collections = listOf(collection("c", "Youth", 1)))
        val phone = SyncFile.of(favourites = listOf(fav(1), fav(2)), collections = listOf(collection("c", "Youth", 1, 2)))
        val drive = SyncFile.of(favourites = listOf(fav(1)), collections = listOf(collection("c", "Youth night", 1)))
        val r = merge(base, phone, drive)
        val c = r.merged.collections.single()
        assertEquals("Youth night", c.name)
        assertEquals(listOf(e(1), e(2)), c.entries)
        // The next sync from the same phone, after writing the changes, finds nothing new.
        val again = merge(r.merged, r.merged, r.merged, now = 2_000)
        assertFalse(again.upload)
        assertTrue(again.phone.isEmpty)
    }

    @Test
    fun aFileWithoutCollectionsStaysInTheFormerFormat() {
        assertEquals(1, SyncFile.of(favourites = listOf(fav(1))).format)
        val with = SyncFile.of(favourites = listOf(fav(1)), collections = listOf(collection("c", "Youth", 1)))
        assertEquals(2, with.format)
        val parsed = SyncFile.parse(SyncFile.encode(with)) as SyncFile.Decoded.Ok
        assertEquals(with, parsed.contents)
        assertTrue(SyncFile.of(collections = listOf(collection("c", "Empty"))).hasRows)
        val newer = SyncFile.encode(with).replace("\"format\":2", "\"format\":3")
        assertEquals(SyncFile.Decoded.TooNew, SyncFile.parse(newer))
    }

    private fun SyncFile.Favourite.key() = EntryKey(book, number)
}
