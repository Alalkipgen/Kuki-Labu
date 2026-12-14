package com.kukilabu.data.pack

import kotlinx.serialization.Serializable

/** On-disk pack format: output of tool/pack_data.py (docs/PLAN.md §4.2). */
@Serializable
data class HymnPack(
    val dataVersion: Int,
    /** SHA-256 of the canonical content (tool/pack_data.py); null in packs built before content hashes. */
    val contentHash: String? = null,
    /** "release" (settled books only) or "dev" (every book); null in packs built before content hashes. */
    val packMode: String? = null,
    val normalization: Map<String, String> = emptyMap(),
    val books: List<PackBook> = emptyList(),
    val songs: List<PackSong> = emptyList(),
)

/**
 * The pack's sidecar, assets/hymns-pack.meta.json (see docs/DECISIONS.md): written by
 * tool/pack_data.py from the same values as the pack, so the launch-time
 * "already imported?" check can skip parsing the full pack.
 */
@Serializable
data class HymnPackMeta(
    val dataVersion: Int,
    val contentHash: String,
    val packMode: String? = null,
    val normalization: Map<String, String> = emptyMap(),
    val songCount: Int,
)

@Serializable
data class PackBook(
    val id: String,
    val title: String,
    val edition: String? = null,
    val rightsStatus: String,
    val entries: List<PackEntry> = emptyList(),
)

@Serializable
data class PackEntry(val number: Int, val songId: String)

@Serializable
data class PackPerson(
    val name: String,
    val alsoKnownAs: List<String> = emptyList(),
)

@Serializable
data class PackWork(
    val title: String,
    val tune: String? = null,
    val meter: String? = null,
    val scripture: String? = null,
    val topics: List<String> = emptyList(),
    val writer: PackPerson? = null,
    val composer: PackPerson? = null,
)

@Serializable
data class PackSong(
    val id: String,
    val work: PackWork,
    val language: String,
    val title: String,
    val firstLine: String,
    val verses: List<List<String>>,
    val chorus: List<String>? = null,
    val chorusAfterEachVerse: Boolean = false,
    val solfa: String? = null,
    val source: String,
    val proofread: Int = 0,
    val rights: String? = null,
    val status: String = "active",
    /** Optional song key for musicians, e.g. "G" (D-64). */
    val key: String? = null,
    /** Optional guitar chords: ChordPro lines parallel to [verses] (domain/ChordPro, D-64). */
    val chords: List<List<String>>? = null,
    /** Optional ChordPro lines parallel to [chorus]. */
    val chorusChords: List<String>? = null,
)
