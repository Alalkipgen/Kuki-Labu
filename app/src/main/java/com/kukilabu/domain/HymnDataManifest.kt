package com.kukilabu.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One book of a hymn data update, as its manifest lists it. */
@Serializable
data class HymnDataBook(val id: String, val title: String, val hymns: Int)

/**
 * The signed manifest of a hymn data update (see docs/DATA.md, "Hymn
 * updates"): what the sealed pack beside it holds and where to fetch it.
 * Written by tool/publish_pack.py in the Kuki-Labu-hymns release workflow.
 */
@Serializable
data class HymnDataManifest(
    val schema: Int,
    val channel: String,
    val packFormat: Int,
    val keyId: String,
    val dataVersion: Int,
    val contentHash: String,
    val packMode: String,
    val songCount: Int,
    val books: List<HymnDataBook> = emptyList(),
    val tag: String,
    val file: String,
    val size: Long,
    val sha256: String,
    val minAppVersionCode: Long = 0,
    val publishedAt: String? = null,
)

/** What a checked manifest means for this phone. */
sealed interface ManifestVerdict {
    /** The manifest is malformed or not for this app; [reason] is for the log and the sheet. */
    data class Invalid(val reason: String) : ManifestVerdict

    /** The phone already has this data or newer. */
    data object UpToDate : ManifestVerdict

    /** Newer hymns, but this app is too old to read them. */
    data class NeedsAppUpdate(val manifest: HymnDataManifest) : ManifestVerdict

    /** Newer hymns this app can install from [packUrl]. */
    data class Available(val manifest: HymnDataManifest, val packUrl: String) : ManifestVerdict
}

/**
 * Where hymn data updates live and which ones this app takes. Pure rules,
 * no I/O: the updater fetches, this decides.
 *
 * Updates are releases of the public Kuki-Labu-hymns repository: the
 * production channel is its latest release (tag data-v<N>), the staging
 * channel (test APKs) the prerelease tagged "staging". Each release
 * carries manifest.json, its signature manifest.json.sig and one sealed
 * pack, hymns-v<N>-<hash>.klp.
 */
object HymnDataPolicy {
    const val REPO = "Alalkipgen/Kuki-Labu-hymns"
    private const val RELEASES = "https://github.com/$REPO/releases"
    const val MANIFEST_FILE = "manifest.json"
    const val SIGNATURE_FILE = "manifest.json.sig"

    const val PROD = "prod"
    const val STAGING = "staging"

    /** The manifest, its signature: small JSON and base64 text. */
    const val MAX_MANIFEST_BYTES = 64L * 1024
    const val MAX_SIGNATURE_BYTES = 1024L

    /** A sealed pack is about 200 KB today; anything past this is refused unread. */
    const val MAX_PACK_BYTES = 8L * 1024 * 1024

    private val TAG = Regex("data-v[1-9][0-9]{0,8}|staging")
    private val FILE = Regex("hymns-v[1-9][0-9]{0,8}-[0-9a-f]{8}\\.klp")
    private val HEX64 = Regex("[0-9a-f]{64}")
    private val KEY_ID = Regex("[a-z0-9][a-z0-9-]{0,31}")
    private val BOOK_ID = Regex("[a-z0-9][a-z0-9-]{0,63}")
    private val SETTLED = setOf("permission", "public-domain", "owner-decision")

    /** The manifest URL of [channel], or null when the channel gets no updates (debug builds). */
    fun manifestUrl(channel: String): String? = releaseBase(channel)?.let { "$it/$MANIFEST_FILE" }

    /** The signature URL of [channel]'s manifest. */
    fun signatureUrl(channel: String): String? = releaseBase(channel)?.let { "$it/$SIGNATURE_FILE" }

    private fun releaseBase(channel: String): String? = when (channel) {
        PROD -> "$RELEASES/latest/download"
        STAGING -> "$RELEASES/download/staging"
        else -> null
    }

    /** Parses manifest JSON; null when it is not a manifest. */
    fun parse(text: String, json: Json): HymnDataManifest? = try {
        json.decodeFromString(HymnDataManifest.serializer(), text)
    } catch (_: IllegalArgumentException) {
        null
    }

    /**
     * Decides what a manifest that passed its signature check means here:
     * it must be for [channel] and [keyId], name a well-formed pack, and be
     * newer than [installedDataVersion] / [installedContentHash].
     */
    fun check(
        manifest: HymnDataManifest,
        channel: String,
        keyId: String,
        installedDataVersion: Int,
        installedContentHash: String?,
        appVersionCode: Long,
    ): ManifestVerdict {
        problem(manifest, channel, keyId)?.let { return ManifestVerdict.Invalid(it) }
        if (manifest.dataVersion <= installedDataVersion || manifest.contentHash == installedContentHash) {
            return ManifestVerdict.UpToDate
        }
        if (manifest.minAppVersionCode > appVersionCode) return ManifestVerdict.NeedsAppUpdate(manifest)
        return ManifestVerdict.Available(manifest, "$RELEASES/download/${manifest.tag}/${manifest.file}")
    }

    private fun problem(m: HymnDataManifest, channel: String, keyId: String): String? = when {
        m.schema != 1 -> "unknown manifest schema ${m.schema}"
        m.channel != channel -> "manifest is for the ${m.channel} channel"
        m.packFormat != 2 -> "unknown pack format ${m.packFormat}"
        !KEY_ID.matches(m.keyId) || m.keyId != keyId -> "pack sealed for key ${m.keyId}"
        m.dataVersion < 1 -> "bad data version"
        !HEX64.matches(m.contentHash) || !HEX64.matches(m.sha256) -> "bad digest"
        m.packMode !in setOf("release", "dev") -> "bad pack mode"
        channel == PROD && m.packMode != "release" -> "a production update must be a release pack"
        !TAG.matches(m.tag) || (channel == STAGING) != (m.tag == "staging") -> "bad release tag"
        channel == PROD && m.tag != "data-v${m.dataVersion}" -> "release tag does not match the data version"
        !FILE.matches(m.file) || !m.file.startsWith("hymns-v${m.dataVersion}-${m.contentHash.take(8)}") ->
            "bad pack file name"
        m.size < 1 || m.size > MAX_PACK_BYTES -> "bad pack size"
        m.songCount < 1 || m.books.isEmpty() -> "the update holds no hymns"
        m.books.any { !BOOK_ID.matches(it.id) || it.title.isBlank() || it.hymns < 0 } -> "bad book list"
        m.books.map { it.id }.toSet().size != m.books.size -> "a book is listed twice"
        else -> null
    }

    /**
     * Checks the opened pack against its manifest: the same books ([books]:
     * id and entry count), in order, and the listed song count. A
     * production pack must hold settled books only (the release rule).
     */
    fun packProblem(
        manifest: HymnDataManifest,
        books: List<Pair<String, Int>>,
        rights: List<String>,
        songCount: Int,
    ): String? = when {
        books.map { it.first } != manifest.books.map { it.id } -> "the pack's books differ from its manifest"
        books.map { it.second } != manifest.books.map { it.hymns } -> "the pack's hymn counts differ from its manifest"
        songCount != manifest.songCount -> "the pack's song count differs from its manifest"
        manifest.channel == PROD && rights.any { it !in SETTLED } -> "a production update holds a book whose rights are not settled"
        else -> null
    }
}
