package com.kukilabu.domain

import com.kukilabu.domain.model.EntryKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeTest {

    private fun fav(n: Int) = SyncFile.Favourite("houbungla", n, addedAt = n.toLong())
    private fun e(n: Int) = Backup.Entry("houbungla", n)
    private fun setlist(id: String, name: String, vararg hymns: Int, nameAt: Long = 0, entriesAt: Long = 0) =
        SyncFile.Setlist(id, name, createdAt = 1, entries = hymns.map(::e), nameAt = nameAt, entriesAt = entriesAt)
    private fun chords(n: Int, text: String, at: Long) = SyncFile.Chords("houbungla", n, text, at)
    private fun time(n: Int, sec: Int, at: Long = 0) = SyncFile.AutoScroll("houbungla", n, sec, at)

    private fun merge(base: SyncFile.Contents?, phone: SyncFile.Contents, drive: SyncFile.Contents?, now: Long = 1_000) =
        SyncMerge.merge(base, phone, drive, now)

    @Test
    fun theFirstSyncAddsBothSidesUp() {
        val r = merge(null, SyncFile.of(favourites = listOf(fav(1))), SyncFile.of(favourites = listOf(fav(2))))
        assertEquals(listOf(1, 2), r.merged.favourites.map { it.number })
        assertTrue(r.upload)
        assertEquals(listOf(fav(2)), r.phone.favouritesAdded)
        assertTrue(r.phone.favouritesRemoved.isEmpty())
    }

    @Test
    fun aRemovalOnOnePhoneIsARemovalOnAll() {
        val both = SyncFile.of(favourites = listOf(fav(1), fav(2)))
        val one = SyncFile.of(favourites = listOf(fav(1)))
        // Removed here: Drive loses it too.
        val here = merge(both, one, both)
        assertEquals(one, here.merged)
        assertTrue(here.upload)
        assertTrue(here.phone.isEmpty)
        // Removed on another phone, however long ago: this phone loses it.
        val there = merge(both, both, one)
        assertFalse(there.upload)
        assertEquals(listOf(EntryKey("houbungla", 2)), there.phone.favouritesRemoved)
    }

    @Test
    fun aMissingDriveFileRemovesNothing() {
        val both = SyncFile.of(favourites = listOf(fav(1), fav(2)))
        val r = merge(both, both, null)
        assertEquals(both, r.merged)
        assertTrue(r.upload)
        assertTrue(r.phone.isEmpty)
    }

    @Test
    fun anEditOutlivesARemovalOnTheOtherSide() {
        val base = SyncFile.of(chords = listOf(chords(2, "[G]Amen", 10)), setlists = listOf(setlist("s", "Sunday", 1)))
        val removed = SyncFile.of()
        val edited = SyncFile.of(chords = listOf(chords(2, "[C]Amen", 20)), setlists = listOf(setlist("s", "Sunday AM", 1)))
        // Edited on another phone, removed here: the edit comes back.
        val r = merge(base, removed, edited)
        assertEquals(edited.chords, r.merged.chords)
        assertEquals(listOf("Sunday AM"), r.merged.setlists.map { it.name })
        assertEquals(listOf("s"), r.phone.setlistsSaved.map { it.id })
        // Edited here, removed on another phone: the edit stays.
        val back = merge(base, edited, removed)
        assertEquals(listOf("[C]Amen"), back.merged.chords.map { it.chordPro })
        assertEquals(listOf("Sunday AM"), back.merged.setlists.map { it.name })
        assertTrue(back.upload)
    }

    @Test
    fun whenBothPhonesChangedATimeTheLaterChangeWins() {
        val base = SyncFile.of(autoScroll = listOf(time(2, 150, at = 100)))
        val phone = SyncFile.of(autoScroll = listOf(time(2, 300)))
        val drive = SyncFile.of(autoScroll = listOf(time(2, 200, at = 500)))
        assertEquals(200, merge(base, phone, drive, now = 400).merged.autoScroll.single().seconds)
        val later = merge(base, phone, drive, now = 600)
        assertEquals(time(2, 300, at = 600), later.merged.autoScroll.single())
        assertTrue(later.phone.isEmpty)
    }

    @Test
    fun aPhonesChangeComesAfterEverythingItHadSeen() {
        // The base was written by a phone whose clock runs fast.
        val base = SyncFile.of(autoScroll = listOf(time(2, 150, at = 10_000)))
        val r = merge(base, SyncFile.of(autoScroll = listOf(time(2, 300))), base, now = 5_000)
        assertEquals(time(2, 300, at = 10_001), r.merged.autoScroll.single())
    }

    @Test
    fun aSetlistsNameAndHymnsAreSeparateChanges() {
        val base = SyncFile.of(setlists = listOf(setlist("s", "Sunday", 1, 2, nameAt = 10, entriesAt = 10)))
        val phone = SyncFile.of(setlists = listOf(setlist("s", "Sunday AM", 1, 2)))
        val drive = SyncFile.of(setlists = listOf(setlist("s", "Sunday", 1, 2, 3, nameAt = 10, entriesAt = 900)))
        val s = merge(base, phone, drive).merged.setlists.single()
        assertEquals("Sunday AM", s.name)
        assertEquals(listOf(e(1), e(2), e(3)), s.entries)
    }

    @Test
    fun hymnsAddedOnTwoPhonesBothStayAndARemovalHolds() {
        val base = SyncFile.of(setlists = listOf(setlist("s", "Sunday", 1, 2, entriesAt = 10)))
        val phone = SyncFile.of(setlists = listOf(setlist("s", "Sunday", 2, 4)))
        val drive = SyncFile.of(setlists = listOf(setlist("s", "Sunday", 1, 2, 3, entriesAt = 2_000)))
        val r = merge(base, phone, drive, now = 1_000)
        // Drive's change is later, so its order leads; the phone's 4 joins and its removal of 1 holds.
        assertEquals(listOf(e(2), e(3), e(4)), r.merged.setlists.single().entries)
        assertEquals(2_001, r.merged.setlists.single().entriesAt)
        assertEquals(listOf(e(2), e(3), e(4)), r.phone.setlistsSaved.single().entries)
    }

    @Test
    fun onTheFirstSyncTheSameSetlistIsOneAndDisagreementsLoseNothing() {
        val phone = SyncFile.of(
            setlists = listOf(setlist("p1", "Sunday", 1, 2), setlist("p2", "Youth", 5)),
            chords = listOf(chords(2, "phone", 50)),
            autoScroll = listOf(time(2, 300)),
        )
        val drive = SyncFile.of(
            setlists = listOf(setlist("d1", "Sunday", 1, 2, nameAt = 9, entriesAt = 9), setlist("p2", "Youth night", 6, nameAt = 9, entriesAt = 9)),
            chords = listOf(chords(2, "drive", 40)),
            autoScroll = listOf(time(2, 200, at = 9)),
        )
        val r = merge(null, phone, drive)
        assertEquals(listOf("d1", "p2"), r.merged.setlists.map { it.id })
        assertEquals("Youth night", r.merged.setlists[1].name)
        assertEquals(listOf(e(6), e(5)), r.merged.setlists[1].entries)
        assertEquals("phone", r.merged.chords.single().chordPro)
        assertEquals(200, r.merged.autoScroll.single().seconds)
        assertEquals(listOf("p1"), r.phone.setlistsRemoved)
        assertEquals(listOf("d1", "p2"), r.phone.setlistsSaved.map { it.id })
    }

    @Test
    fun rowsTheFileCannotCarryAreLeftOnThePhone() {
        val huge = chords(3, "x".repeat(Backup.MAX_CHORD_CHARS + 1), 5)
        val phone = SyncFile.of(chords = listOf(huge))
        val r = merge(SyncFile.of(), phone, SyncFile.of())
        assertTrue(r.merged.chords.isEmpty())
        assertTrue(r.phone.isEmpty)
        assertFalse(r.upload)
    }

    @Test
    fun thePhonesOwnRowsAsTheBaseTakeDrivesCopy() {
        val phone = SyncFile.of(favourites = listOf(fav(1)), setlists = listOf(setlist("p", "Mine", 1)))
        val drive = SyncFile.of(favourites = listOf(fav(2)), autoScroll = listOf(time(4, 200, at = 3)))
        val r = merge(phone, phone, drive)
        assertEquals(drive, r.merged)
        assertFalse(r.upload)
        assertEquals(listOf(EntryKey("houbungla", 1)), r.phone.favouritesRemoved)
        assertEquals(listOf("p"), r.phone.setlistsRemoved)
    }

    @Test
    fun aSecondSyncRightAfterChangesNothing() {
        val base = SyncFile.of(favourites = listOf(fav(1)), setlists = listOf(setlist("s", "Sunday", 1, 2, nameAt = 5, entriesAt = 5)))
        val phone = SyncFile.of(
            favourites = listOf(fav(1), fav(3)),
            setlists = listOf(setlist("s", "Sunday", 2, 1)),
            chords = listOf(chords(2, "[G]Amen", 700)),
            autoScroll = listOf(time(2, 200)),
        )
        val drive = SyncFile.of(favourites = listOf(fav(1), fav(4)), setlists = listOf(setlist("s", "Evening", 1, 2, nameAt = 800, entriesAt = 5)))
        val first = merge(base, phone, drive).merged
        // The phone now holds what was merged (without stamps), and so does Drive.
        val applied = first.copy(
            setlists = first.setlists.map { it.copy(nameAt = 0, entriesAt = 0) },
            autoScroll = first.autoScroll.map { it.copy(at = 0) },
        )
        val again = merge(first, applied, first, now = 5_000)
        assertEquals(first, again.merged)
        assertFalse(again.upload)
        assertTrue(again.phone.isEmpty)
    }

    @Test
    fun aSyncsTimesKeepTheirPlaceAndNewOnesGoInFirst() {
        val phone = linkedMapOf("houbungla:1" to 100, "houbungla:2" to 200, "houbungla:3" to 300)
        val changes = SyncMerge.PhoneChanges(
            autoScrollSaved = listOf(time(2, 250), time(9, 90)),
            autoScrollRemoved = listOf(EntryKey("houbungla", 1)),
        )
        val after = SyncMerge.perSongAfter(phone, changes)
        assertEquals(listOf("houbungla:9" to 90, "houbungla:2" to 250, "houbungla:3" to 300), after.toList())
    }
}
