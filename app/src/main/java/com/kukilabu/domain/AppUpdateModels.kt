package com.kukilabu.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

/**
 * Semantic version parsed from a GitHub release tag or app `versionName`
 * (e.g. `v1.0.2`, `0.1.0`, `1.2.0-rc.1`). Pure Kotlin — zero `android.*` imports.
 */
data class ReleaseVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val prerelease: String? = null,
) : Comparable<ReleaseVersion> {
    init {
        require(major in 0..MAX_MAJOR && minor in 0..MAX_PART && patch in 0..MAX_PART)
        require(prerelease == null || PRERELEASE.matches(prerelease))
    }

    val name: String
        get() = "$major.$minor.$patch" + prerelease?.let { "-$it" }.orEmpty()

    val label: String
        get() = "v$name"

    val isStable: Boolean
        get() = prerelease == null

    override fun compareTo(other: ReleaseVersion): Int {
        compareValues(major, other.major).takeIf { it != 0 }?.let { return it }
        compareValues(minor, other.minor).takeIf { it != 0 }?.let { return it }
        compareValues(patch, other.patch).takeIf { it != 0 }?.let { return it }
        val mine = prerelease ?: return if (other.prerelease == null) 0 else 1
        val theirs = other.prerelease ?: return -1
        val left = mine.split('.')
        val right = theirs.split('.')
        for (i in 0 until minOf(left.size, right.size)) {
            val order = compareIdentifiers(left[i], right[i])
            if (order != 0) return order
        }
        return compareValues(left.size, right.size)
    }

    override fun toString(): String = label

    companion object {
        const val MAX_MAJOR = 999
        const val MAX_PART = 99
        const val MAX_TAG_LENGTH = 64

        private val TAG = Regex(
            """v?(0|[1-9]\d{0,2})\.(0|[1-9]\d?)\.(0|[1-9]\d?)""" +
                """(?:-([0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*))?""",
        )
        private val PRERELEASE = Regex("""[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*""")
        private val NUMERIC = Regex("""\d+""")

        /**
         * "v1.2.3" for a parseable version name, otherwise the raw text (for
         * example "unknown" when the package manager could not report one).
         */
        fun displayLabel(versionName: String): String = parse(versionName)?.label ?: versionName

        fun parse(tag: String): ReleaseVersion? {
            val trimmed = tag.trim()
            if (trimmed.length > MAX_TAG_LENGTH) return null
            val match = TAG.matchEntire(trimmed) ?: return null
            val (major, minor, patch, prerelease) = match.destructured
            return ReleaseVersion(
                major = major.toInt(),
                minor = minor.toInt(),
                patch = patch.toInt(),
                prerelease = prerelease.ifEmpty { null },
            )
        }

        private fun compareIdentifiers(left: String, right: String): Int {
            val leftNumeric = NUMERIC.matches(left)
            val rightNumeric = NUMERIC.matches(right)
            return when {
                leftNumeric && rightNumeric -> {
                    val l = left.trimStart('0')
                    val r = right.trimStart('0')
                    compareValues(l.length, r.length).takeIf { it != 0 } ?: l.compareTo(r)
                }
                leftNumeric -> -1
                rightNumeric -> 1
                else -> left.compareTo(right)
            }
        }
    }
}

/**
 * Parses `sha256sum` output (`SHA256SUMS.txt` or `SHA256SUMS`):
 * `<64-hex>  <filename>` or `<64-hex> *<filename>`, LF or CRLF.
 * Rejects ambiguous/conflicting duplicate lines for the same filename.
 */
object Sha256Sums {
    const val MAX_BYTES = 16L * 1024L

    private val LINE = Regex("""([0-9A-Fa-f]{64})(?: {2}| \*)(\S.*)""")

    fun find(text: String, fileName: String): String? {
        var found: String? = null
        for (raw in text.split('\n')) {
            val match = LINE.matchEntire(raw.removeSuffix("\r")) ?: continue
            val entryName = match.groupValues[2].trim().removePrefix("./")
            if (entryName != fileName) continue
            val hash = match.groupValues[1].uppercase(Locale.ROOT)
            if (found != null && found != hash) return null
            found = hash
        }
        return found
    }
}

/** A verified candidate release found on GitHub Releases. */
data class FoundUpdate(
    val version: ReleaseVersion,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sumsUrl: String?,
    val releasePageUrl: String,
    val notes: String,
    val publishedAt: String?,
)

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val draft: Boolean? = null,
    val prerelease: Boolean? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val body: String? = null,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String? = null,
    val state: String? = null,
    @SerialName("browser_download_url") val browserDownloadUrl: String? = null,
    val size: Long? = null,
)

/**
 * Parses `GET /repos/Alalkipgen/Kuki-Labu/releases` and selects the newest stable
 * release whose semantic version is strictly greater than [installedVersionName].
 */
object GitHubReleaseParser {
    const val REPO_OWNER = "Alalkipgen"
    const val REPO_NAME = "Kuki-Labu"
    const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=10"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    const val DOWNLOAD_PREFIX = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/"
    const val MAX_API_BYTES = 512L * 1024L
    const val MAX_NOTES_CHARS = 8_000

    private const val STATE_UPLOADED = "uploaded"
    private val SUMS_NAMES = setOf("SHA256SUMS.txt", "SHA256SUMS")

    fun findCandidate(
        jsonBody: String,
        installedVersionName: String,
        json: Json = Json { ignoreUnknownKeys = true },
    ): FoundUpdate? {
        val installed = ReleaseVersion.parse(installedVersionName) ?: return null
        val releases = runCatching {
            json.decodeFromString<List<GitHubReleaseDto>>(jsonBody)
        }.getOrNull() ?: return null

        return releases
            .mapNotNull { release -> toCandidate(release, installed) }
            .maxByOrNull { it.version }
    }

    fun isAllowedDownloadUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (!url.startsWith(DOWNLOAD_PREFIX)) return false
        if (url.any { it.isWhitespace() }) return false
        return true
    }

    fun sanitizeNotes(body: String?): String {
        val normalized = body.orEmpty().replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.length <= MAX_NOTES_CHARS) return normalized
        val cut = normalized.lastIndexOf('\n', MAX_NOTES_CHARS).takeIf { it > 0 } ?: MAX_NOTES_CHARS
        return normalized.substring(0, cut).trimEnd()
    }

    private fun toCandidate(release: GitHubReleaseDto, installed: ReleaseVersion): FoundUpdate? {
        if (release.draft != false) return null
        if (release.prerelease != false) return null
        val version = release.tagName?.let(ReleaseVersion::parse) ?: return null
        if (!version.isStable || version <= installed) return null

        val apk = release.assets.firstOrNull { asset ->
            val name = asset.name.orEmpty()
            name.endsWith(".apk", ignoreCase = true) &&
                asset.state == STATE_UPLOADED &&
                (asset.size ?: 0L) > 0L &&
                isAllowedDownloadUrl(asset.browserDownloadUrl)
        } ?: return null

        val sums = release.assets.firstOrNull { asset ->
            asset.name in SUMS_NAMES &&
                asset.state == STATE_UPLOADED &&
                isAllowedDownloadUrl(asset.browserDownloadUrl)
        }

        val releaseUrl = release.htmlUrl
            ?.takeIf { it.startsWith("https://github.com/$REPO_OWNER/$REPO_NAME/releases/") }
            ?: RELEASES_PAGE_URL

        return FoundUpdate(
            version = version,
            apkName = requireNotNull(apk.name),
            apkUrl = requireNotNull(apk.browserDownloadUrl),
            apkSize = requireNotNull(apk.size),
            sumsUrl = sums?.browserDownloadUrl,
            releasePageUrl = releaseUrl,
            notes = sanitizeNotes(release.body),
            publishedAt = release.publishedAt,
        )
    }
}
