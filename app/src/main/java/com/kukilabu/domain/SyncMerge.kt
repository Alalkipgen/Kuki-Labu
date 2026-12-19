package com.kukilabu.domain

import com.kukilabu.domain.SyncFile.AutoScroll
import com.kukilabu.domain.SyncFile.Chords
import com.kukilabu.domain.SyncFile.Contents
import com.kukilabu.domain.SyncFile.Favourite
import com.kukilabu.domain.SyncFile.Setlist
import com.kukilabu.domain.SyncFile.key
import com.kukilabu.domain.model.EntryKey

/**
 * One Drive sync as a three-way merge (see docs/DECISIONS.md): what this
 * phone holds now, the file on Drive, and the base — the copy this phone
 * and Drive last agreed on. A change is whatever differs from the base,
 * so a removal on one phone is a removal on all of them without keeping
 * deleted rows, and a phone that was away for a year still knows what it
 * missed.
 *
 * - Only one side changed something: that side's version.
 * - Both changed it the same way: that version.
 * - One side removed it, the other edited it: the edit stays.
 * - Both edited it differently: the later change wins. A setlist's name
 *   and its hymns are separate changes, and hymns either side added stay.
 * - No base (the first sync with this account, or the Drive file is gone):
 *   nothing counts as removed, both sides add up. Where they disagree, a
 *   chord sheet goes by its own edit time, a setlist's hymns add up
 *   (Drive's order first), and Drive's name or auto-scroll time stays. A
 *   setlist the phone made with the same name and hymns as one on Drive
 *   is that setlist.
 * - Collections merge like setlists, by ID, but their hymns have no
 *   order, and two with the same name (in any case) are one: the older
 *   keeps its ID and gets the other's hymns. Every hymn in a collection
 *   is a favourite: one a collection still holds after the merge is
 *   favourited again, so adding a hymn to a collection on one phone wins
 *   over un-favouriting it on another.
 *
 * The phone's own changes are stamped `max(now, latest stamp in the base
 * + 1)`: they came after everything the phone had seen, so a phone whose
 * clock runs fast cannot outvote changes made after its own, and one
 * whose clock runs slow still beats what it already saw.
 */
object SyncMerge {

    /** What changes on the phone. Only these are written, so a row the file cannot carry is left alone. */
    data class PhoneChanges(
        val favouritesAdded: List<Favourite> = emptyList(),
        val favouritesRemoved: List<EntryKey> = emptyList(),
        /** Created or changed, by ID. */
        val setlistsSaved: List<Setlist> = emptyList(),
        val setlistsRemoved: List<String> = emptyList(),
        val chordsSaved: List<Chords> = emptyList(),
        val chordsRemoved: List<EntryKey> = emptyList(),
        val autoScrollSaved: List<AutoScroll> = emptyList(),
        val autoScrollRemoved: List<EntryKey> = emptyList(),
        /** Created or changed, by ID. */
        val collectionsSaved: List<SyncFile.Collection> = emptyList(),
        val collectionsRemoved: List<String> = emptyList(),
    ) {
        val isEmpty: Boolean
            get() = favouritesAdded.isEmpty() && favouritesRemoved.isEmpty() &&
                collectionsSaved.isEmpty() && collectionsRemoved.isEmpty() &&
                setlistsSaved.isEmpty() && setlistsRemoved.isEmpty() &&
                chordsSaved.isEmpty() && chordsRemoved.isEmpty() &&
                autoScrollSaved.isEmpty() && autoScrollRemoved.isEmpty()
    }

    data class Result(
        /** The copy everyone agrees on now: written to Drive, and this phone's next base. */
        val merged: Contents,
        /** Drive has no file, or one that differs from [merged]. */
        val upload: Boolean,
        val phone: PhoneChanges,
    )

    /**
     * [base] is null when this phone never synced with this account. [drive]
     * is null when Drive has no file; a wiped one is the caller's to stop on
     * (or to pass as null when the reader signs in again). Passing the
     * phone's own rows as [base] takes Drive's copy as it is — the "replace
     * this phone's data" choice after switching account.
     */
    fun merge(base: Contents?, phone: Contents, drive: Contents?, now: Long): Result {
        val d = drive?.let(SyncFile::clean)
        // No Drive file: nothing was removed anywhere, so start over from the phone.
        val b = if (d == null) null else base?.let(SyncFile::clean)
        val p = SyncFile.clean(phone)
        val theirs = d ?: SyncFile.of()
        val seen = latest(b)
        val own = maxOf(now, seen + 1)
        val merging = maxOf(own, latest(theirs) + 1)
        val phoneSetlists = if (b == null) asDriveSetlists(p.setlists, theirs.setlists) else p.setlists
        val collections = setlists(
            b?.collections?.map { it.asSetlist() }, p.collections.map { it.asSetlist() },
            theirs.collections.map { it.asSetlist() }, own, merging,
        ).map { it.asCollection() }.let { oneByName(it, merging) }
        val merged = SyncFile.clean(
            SyncFile.of(
                favourites = threeWay(
                    b?.favourites?.associateBy { it.key }, p.favourites.associateBy { it.key },
                    theirs.favourites.associateBy { it.key },
                    same = { _, _ -> true }, own = { it }, conflict = { _, drives -> drives },
                ),
                setlists = setlists(b?.setlists, phoneSetlists, theirs.setlists, own, merging),
                chords = threeWay(
                    b?.chords?.associateBy { it.key }, p.chords.associateBy { it.key },
                    theirs.chords.associateBy { it.key },
                    same = { x, y -> x.chordPro == y.chordPro },
                    own = { it.copy(updatedAt = maxOf(it.updatedAt, seen + 1)) },
                    conflict = { phones, drives -> if (phones.updatedAt > drives.updatedAt) phones else drives },
                ),
                autoScroll = threeWay(
                    b?.autoScroll?.associateBy { it.key }, p.autoScroll.associateBy { it.key },
                    theirs.autoScroll.associateBy { it.key },
                    same = { x, y -> x.seconds == y.seconds },
                    own = { it.copy(at = own) },
                    conflict = { phones, drives -> if (b != null && phones.at > drives.at) phones else drives },
                ),
                collections = collections,
            ).let { favouritingCollected(it, own) },
        )
        return Result(merged, upload = merged != d, phone = changes(p, merged))
    }

    /**
     * Per-hymn auto-scroll times (`book:number` → seconds, oldest first)
     * after a sync's [changes]: a changed time keeps its place, removed
     * ones go, and new ones go in ahead of the phone's, so the phone's own
     * count as the most recent.
     */
    fun perSongAfter(perSong: Map<String, Int>, changes: PhoneChanges): Map<String, Int> {
        val removed = changes.autoScrollRemoved.map { AutoScrollMath.songKey(it.bookId, it.number) }.toSet()
        val saved = changes.autoScrollSaved.associate { AutoScrollMath.songKey(it.book, it.number) to it.seconds }
        val out = LinkedHashMap<String, Int>()
        saved.forEach { (song, seconds) -> if (song !in perSong) out[song] = seconds }
        perSong.forEach { (song, seconds) -> if (song !in removed) out[song] = saved[song] ?: seconds }
        return out
    }

    /** Per key: the side that changed it, or [conflict] when both did differently. [own] stamps the phone's change. */
    private fun <K, V : Any> threeWay(
        base: Map<K, V>?,
        phone: Map<K, V>,
        drive: Map<K, V>,
        same: (V, V) -> Boolean,
        own: (V) -> V,
        conflict: (phones: V, drives: V) -> V,
    ): List<V> {
        val keys = LinkedHashSet<K>().apply {
            base?.let { addAll(it.keys) }
            addAll(phone.keys)
            addAll(drive.keys)
        }
        return keys.mapNotNull { k ->
            val b = base?.get(k)
            val p = phone[k]
            val d = drive[k]
            when {
                equal(b, p, same) -> d
                equal(b, d, same) -> p?.let(own)
                p == null -> d
                d == null -> own(p)
                same(p, d) -> d
                else -> conflict(own(p), d)
            }
        }
    }

    private fun <V : Any> equal(x: V?, y: V?, same: (V, V) -> Boolean) =
        if (x == null || y == null) x == null && y == null else same(x, y)

    private fun setlists(base: List<Setlist>?, phone: List<Setlist>, drive: List<Setlist>, own: Long, merging: Long): List<Setlist> {
        val bm = base?.associateBy { it.id }
        val pm = phone.associateBy { it.id }
        val dm = drive.associateBy { it.id }
        val ids = LinkedHashSet<String>().apply {
            bm?.let { addAll(it.keys) }
            addAll(pm.keys)
            addAll(dm.keys)
        }
        return ids.mapNotNull { id ->
            val b = bm?.get(id)
            val p = pm[id]
            val d = dm[id]
            when {
                p == null && d == null -> null
                // Removed on this phone: gone, unless Drive's copy changed since.
                p == null -> if (b != null && sameSetlist(b, d!!)) null else d
                // Removed on another phone: gone, unless this phone changed it since.
                d == null -> if (b != null && sameSetlist(b, p)) null else stamped(b, p, own)
                else -> both(b, p, d, own, merging)
            }
        }
    }

    private fun sameSetlist(x: Setlist, y: Setlist) = x.name == y.name && x.entries == y.entries

    /** The phone's setlist with the base's stamps where it did not change. */
    private fun stamped(b: Setlist?, p: Setlist, own: Long) = p.copy(
        createdAt = b?.createdAt ?: p.createdAt,
        nameAt = if (b != null && b.name == p.name) b.nameAt else own,
        entriesAt = if (b != null && b.entries == p.entries) b.entriesAt else own,
    )

    private fun both(b: Setlist?, p: Setlist, d: Setlist, own: Long, merging: Long): Setlist {
        val (name, nameAt) = when {
            b != null && p.name == b.name -> d.name to d.nameAt
            b != null && d.name == b.name -> p.name to own
            p.name == d.name -> d.name to d.nameAt
            b != null && own > d.nameAt -> p.name to own
            else -> d.name to d.nameAt
        }
        val (entries, entriesAt) = when {
            b != null && p.entries == b.entries -> d.entries to d.entriesAt
            b != null && d.entries == b.entries -> p.entries to own
            p.entries == d.entries -> d.entries to d.entriesAt
            else -> {
                val m = mergedEntries(b?.entries, p.entries, d.entries, phoneFirst = b != null && own > d.entriesAt)
                if (m == d.entries) d.entries to d.entriesAt else m to merging
            }
        }
        return d.copy(name = name, nameAt = nameAt, entries = entries, entriesAt = entriesAt)
    }

    /** Hymns either side added stay and hymns either side removed go; [phoneFirst] says whose order leads. */
    private fun mergedEntries(
        base: List<Backup.Entry>?,
        phone: List<Backup.Entry>,
        drive: List<Backup.Entry>,
        phoneFirst: Boolean,
    ): List<Backup.Entry> {
        val inBase = base.orEmpty().toSet()
        val inPhone = phone.toSet()
        val inDrive = drive.toSet()
        fun stays(e: Backup.Entry): Boolean {
            val wasThere = e in inBase
            val onPhone = e in inPhone
            return if (onPhone == wasThere) e in inDrive else onPhone
        }
        return (if (phoneFirst) phone + drive else drive + phone).distinct().filter(::stays)
    }

    /** First sync: a setlist the phone made with the same name and hymns as one on Drive takes that one's ID. */
    private fun asDriveSetlists(phone: List<Setlist>, drive: List<Setlist>): List<Setlist> {
        val driveIds = drive.map { it.id }.toSet()
        val phoneIds = phone.map { it.id }.toSet()
        val free = drive.filter { it.id !in phoneIds }.toMutableList()
        return phone.map { s ->
            if (s.id in driveIds) return@map s
            val twin = free.firstOrNull { sameSetlist(it, s) } ?: return@map s
            free.remove(twin)
            s.copy(id = twin.id)
        }
    }

    /** A collection merges like a setlist whose order does not count (SyncFile.clean sorts its hymns). */
    private fun SyncFile.Collection.asSetlist() = Setlist(id, name, createdAt, entries, nameAt, entriesAt)

    private fun Setlist.asCollection() =
        SyncFile.Collection(id, name, createdAt, entries.sortedWith(compareBy({ it.book }, { it.number })), nameAt, entriesAt)

    /**
     * Collections with the same name (ignoring case) as one: the oldest
     * keeps its ID and name and gets all their hymns. Two phones that each
     * made "Christmas" then end up with one.
     */
    private fun oneByName(collections: List<SyncFile.Collection>, merging: Long): List<SyncFile.Collection> {
        val groups = collections.sortedWith(compareBy({ it.createdAt }, { it.id }))
            .groupBy { it.name.trim().lowercase() }
        return groups.values.map { same ->
            val keep = same.first()
            if (same.size == 1) return@map keep
            val entries = same.flatMap { it.entries }.distinct().sortedWith(compareBy({ it.book }, { it.number }))
            if (entries == keep.entries) keep else keep.copy(entries = entries, entriesAt = merging)
        }
    }

    /** Every hymn in a collection is a favourite: the missing ones are added, stamped [at]. */
    private fun favouritingCollected(c: Contents, at: Long): Contents {
        val have = c.favourites.map { it.key }.toSet()
        val missing = c.collections.flatMap { it.entries }.distinct()
            .filter { EntryKey(it.book, it.number) !in have }
        if (missing.isEmpty()) return c
        return c.copy(favourites = c.favourites + missing.map { Favourite(it.book, it.number, at) })
    }

    private fun latest(c: Contents?): Long {
        if (c == null) return 0
        return maxOf(
            c.collections.maxOfOrNull { maxOf(it.nameAt, it.entriesAt) } ?: 0,
            c.setlists.maxOfOrNull { maxOf(it.nameAt, it.entriesAt) } ?: 0,
            c.chords.maxOfOrNull { it.updatedAt } ?: 0,
            c.autoScroll.maxOfOrNull { it.at } ?: 0,
        )
    }

    private fun changes(phone: Contents, merged: Contents): PhoneChanges {
        val favourites = phone.favourites.map { it.key }.toSet()
        val mergedFavourites = merged.favourites.map { it.key }.toSet()
        val setlists = phone.setlists.associateBy { it.id }
        val mergedSetlists = merged.setlists.map { it.id }.toSet()
        val chords = phone.chords.associateBy { it.key }
        val mergedChords = merged.chords.map { it.key }.toSet()
        val times = phone.autoScroll.associateBy { it.key }
        val mergedTimes = merged.autoScroll.map { it.key }.toSet()
        val collections = phone.collections.associateBy { it.id }
        val mergedCollections = merged.collections.map { it.id }.toSet()
        return PhoneChanges(
            favouritesAdded = merged.favourites.filter { it.key !in favourites },
            favouritesRemoved = favourites.filter { it !in mergedFavourites },
            setlistsSaved = merged.setlists.filter { s -> setlists[s.id]?.let { sameSetlist(it, s) } != true },
            setlistsRemoved = setlists.keys.filter { it !in mergedSetlists },
            chordsSaved = merged.chords.filter { c -> chords[c.key]?.chordPro != c.chordPro },
            chordsRemoved = chords.keys.filter { it !in mergedChords },
            autoScrollSaved = merged.autoScroll.filter { a -> times[a.key]?.seconds != a.seconds },
            autoScrollRemoved = times.keys.filter { it !in mergedTimes },
            collectionsSaved = merged.collections.filter { c ->
                collections[c.id]?.let { it.name == c.name && it.entries == c.entries } != true
            },
            collectionsRemoved = collections.keys.filter { it !in mergedCollections },
        )
    }
}