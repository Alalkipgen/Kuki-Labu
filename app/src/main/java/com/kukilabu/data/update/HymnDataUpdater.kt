package com.kukilabu.data.update

import com.kukilabu.data.pack.HymnPack
import com.kukilabu.data.pack.PackCipher
import com.kukilabu.data.pack.PackFormatException
import com.kukilabu.domain.HymnDataManifest
import com.kukilabu.domain.HymnDataPolicy
import com.kukilabu.domain.ManifestVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import kotlin.coroutines.cancellation.CancellationException

/** Why a hymn update was refused: shown as one sentence, logged with detail. */
enum class HymnDataProblem {
    /** The manifest's signature is missing or not made with this channel's key. */
    NOT_SIGNED,

    /** Signed, but not a manifest this app takes (another channel or key, bad fields). */
    INVALID,

    /** The pack is not the one the manifest describes (size, digest, header, books). */
    CORRUPTED,
}

sealed interface HymnDataCheck {
    /** This build gets no hymn updates (debug builds). */
    data object Unavailable : HymnDataCheck
    data object UpToDate : HymnDataCheck
    data class Available(val manifest: HymnDataManifest, val packUrl: String) : HymnDataCheck
    data class NeedsAppUpdate(val manifest: HymnDataManifest) : HymnDataCheck
    data object Offline : HymnDataCheck
    data class Refused(val problem: HymnDataProblem, val detail: String) : HymnDataCheck
    data class Error(val message: String?) : HymnDataCheck
}

/** A downloaded, verified and opened update, ready for the import. */
class DownloadedUpdate(
    val manifest: HymnDataManifest,
    val pack: HymnPack,
    val part: File,
    val meta: StoredPackMeta,
)

sealed interface HymnDataDownload {
    data class Ready(val update: DownloadedUpdate) : HymnDataDownload
    data object Offline : HymnDataDownload

    /** The pack could not be saved on the phone (most often a full disk). */
    data object NoSpace : HymnDataDownload
    data class Refused(val problem: HymnDataProblem, val detail: String) : HymnDataDownload
    data class Error(val message: String?) : HymnDataDownload
}

/**
 * Hymn updates (see docs/DATA.md, "Hymn updates"): only when the reader
 * asks, from the channel this build was made for. A manifest counts only
 * with a valid signature from the channel's key; the pack must then match
 * the manifest's size and SHA-256, open with this build's pack key, and
 * hold exactly what the manifest lists. Nothing here touches the hymn
 * database: [DownloadedUpdate] goes to the app container's import.
 * [packKey] returns a fresh key copy on each call; it is wiped after use.
 */
class HymnDataUpdater(
    private val store: HymnDataStore,
    private val fetcher: HymnDataFetcher,
    private val json: Json,
    private val channel: String,
    private val keyId: String,
    private val packKey: () -> ByteArray,
    private val signingPublicKey: String,
) {
    /** False for builds without an update channel; the sheet then says so. */
    val enabled: Boolean
        get() = HymnDataPolicy.manifestUrl(channel) != null && signingPublicKey.isNotBlank()

    suspend fun check(
        installedDataVersion: Int,
        installedContentHash: String?,
        appVersionCode: Long,
    ): HymnDataCheck = withContext(Dispatchers.IO) {
        val manifestUrl = HymnDataPolicy.manifestUrl(channel)
        val signatureUrl = HymnDataPolicy.signatureUrl(channel)
        if (!enabled || manifestUrl == null || signatureUrl == null) return@withContext HymnDataCheck.Unavailable
        try {
            val bytes = fetcher.fetchBytes(manifestUrl, HymnDataPolicy.MAX_MANIFEST_BYTES)
            // A manifest without its signature is refused, not taken for
            // "no update": the reader is told the update isn't signed.
            val signature = try {
                fetcher.fetchBytes(signatureUrl, HymnDataPolicy.MAX_SIGNATURE_BYTES)
            } catch (e: HttpStatusException) {
                if (e.code != HttpURLConnection.HTTP_NOT_FOUND) throw e
                return@withContext HymnDataCheck.Refused(HymnDataProblem.NOT_SIGNED, "manifest has no signature")
            }
            if (!ManifestSignature.verify(bytes, signature.toString(Charsets.US_ASCII), signingPublicKey)) {
                return@withContext HymnDataCheck.Refused(HymnDataProblem.NOT_SIGNED, "manifest signature does not verify")
            }
            val manifest = HymnDataPolicy.parse(bytes.toString(Charsets.UTF_8), json)
                ?: return@withContext HymnDataCheck.Refused(HymnDataProblem.INVALID, "manifest is not readable")
            when (
                val verdict = HymnDataPolicy.check(
                    manifest, channel, keyId, installedDataVersion, installedContentHash, appVersionCode,
                )
            ) {
                is ManifestVerdict.Invalid -> HymnDataCheck.Refused(HymnDataProblem.INVALID, verdict.reason)
                ManifestVerdict.UpToDate -> HymnDataCheck.UpToDate
                is ManifestVerdict.NeedsAppUpdate -> HymnDataCheck.NeedsAppUpdate(verdict.manifest)
                is ManifestVerdict.Available -> HymnDataCheck.Available(verdict.manifest, verdict.packUrl)
            }
        } catch (e: HttpStatusException) {
            // No manifest on the channel yet: nothing newer than what the phone has.
            if (e.code == HttpURLConnection.HTTP_NOT_FOUND) HymnDataCheck.UpToDate else HymnDataCheck.Error(e.message)
        } catch (_: IOException) {
            HymnDataCheck.Offline
        } catch (e: CancellationException) {
            throw e // a closed sheet cancels the check; never report it as an error
        } catch (e: Exception) {
            HymnDataCheck.Error(e.message)
        }
    }

    /**
     * Downloads the pack of an [HymnDataCheck.Available] update into the
     * store's part-file and verifies it. Anything but [HymnDataDownload.Ready]
     * deletes the part-file; so does a cancelled download.
     */
    suspend fun download(
        manifest: HymnDataManifest,
        packUrl: String,
        onProgress: (Int) -> Unit,
    ): HymnDataDownload = withContext(Dispatchers.IO) {
        val part = store.partFile
        var ready = false
        try {
            part.parentFile?.mkdirs()
            part.delete()
            val sha256 = fetcher.download(packUrl, part, manifest.size, onProgress)
            if (sha256 != manifest.sha256) {
                return@withContext HymnDataDownload.Refused(HymnDataProblem.CORRUPTED, "pack SHA-256 differs from the manifest")
            }
            val key = packKey()
            val (header, pack) = try {
                PackCipher.readPack(part.readBytes(), key, keyId, json)
            } finally {
                key.fill(0)
            }
            if (header.dataVersion != manifest.dataVersion || header.contentHash != manifest.contentHash ||
                header.packMode != manifest.packMode
            ) {
                return@withContext HymnDataDownload.Refused(HymnDataProblem.CORRUPTED, "pack header differs from the manifest")
            }
            HymnDataPolicy.packProblem(
                manifest,
                books = pack.books.map { it.id to it.entries.size },
                rights = pack.books.map { it.rightsStatus },
                songCount = pack.songs.size,
            )?.let { return@withContext HymnDataDownload.Refused(HymnDataProblem.CORRUPTED, it) }
            val meta = StoredPackMeta(
                keyId = header.keyId,
                channel = channel,
                dataVersion = header.dataVersion,
                contentHash = header.contentHash,
                packMode = header.packMode,
                normalization = pack.normalization,
                songCount = pack.songs.size,
            )
            ready = true
            HymnDataDownload.Ready(DownloadedUpdate(manifest, pack, part, meta))
        } catch (e: DownloadSizeException) {
            HymnDataDownload.Refused(HymnDataProblem.CORRUPTED, e.message ?: "wrong size")
        } catch (e: PackFormatException) {
            HymnDataDownload.Refused(HymnDataProblem.CORRUPTED, e.message ?: "unreadable pack")
        } catch (e: HttpStatusException) {
            HymnDataDownload.Error(e.message)
        } catch (_: StorageException) {
            HymnDataDownload.NoSpace
        } catch (_: IOException) {
            HymnDataDownload.Offline
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HymnDataDownload.Error(e.message)
        } finally {
            if (!ready) part.delete()
        }
    }

    /** Drops a download the reader cancelled or that failed to import. */
    fun discard(update: DownloadedUpdate) {
        update.part.delete()
    }
}
