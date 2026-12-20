package com.kukilabu.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.kukilabu.app.R
import com.kukilabu.data.update.DownloadedUpdate
import com.kukilabu.data.update.HymnDataCheck
import com.kukilabu.data.update.HymnDataDownload
import com.kukilabu.data.update.HymnDataProblem
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.HymnDataManifest
import com.kukilabu.domain.UpdateFormat
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.Symbols
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

internal sealed interface HymnDataUiState {
    data object Checking : HymnDataUiState
    data object Unavailable : HymnDataUiState
    data object UpToDate : HymnDataUiState
    data object Offline : HymnDataUiState
    data class Error(val message: String?) : HymnDataUiState
    data class Refused(val problem: HymnDataProblem) : HymnDataUiState
    data class NeedsAppUpdate(val manifest: HymnDataManifest) : HymnDataUiState
    data class Available(val manifest: HymnDataManifest, val packUrl: String) : HymnDataUiState
    data class Downloading(val manifest: HymnDataManifest, val packUrl: String, val percent: Int) : HymnDataUiState
    data class DownloadFailed(val manifest: HymnDataManifest, val packUrl: String, val noSpace: Boolean = false) : HymnDataUiState
    data class Installing(val manifest: HymnDataManifest) : HymnDataUiState
    data class InstallFailed(val manifest: HymnDataManifest, val packUrl: String) : HymnDataUiState
    data class Done(val manifest: HymnDataManifest) : HymnDataUiState
}

/** What the Hymn updates sheet's buttons do; its state lives in [HymnDataSheet]. */
internal class HymnDataActions(
    val close: () -> Unit,
    val recheck: () -> Unit,
    val download: (HymnDataManifest, String) -> Unit,
    val cancelDownload: (HymnDataManifest, String) -> Unit,
)

/**
 * Settings › Hymn updates (see docs/DATA.md, "Hymn updates"): checks the
 * channel this build reads when the sheet opens, and downloads only on
 * Download. The installed data version sits at the top, one state card
 * below it. While a download or the import runs, a swipe or Back does not
 * close the sheet; ✕ or Cancel download stops a download and deletes it.
 * The import itself always finishes, even when the sheet closes.
 */
@Composable
fun HymnDataSheet(
    container: AppContainer,
    dataVersion: Int,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updater = container.hymnUpdater
    val appVersionCode = remember(context) {
        runCatching {
            PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        }.getOrDefault(0L)
    }
    var uiState by remember { mutableStateOf<HymnDataUiState>(HymnDataUiState.Checking) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var checkNonce by remember { mutableIntStateOf(0) }

    fun install(update: DownloadedUpdate, packUrl: String) {
        uiState = HymnDataUiState.Installing(update.manifest)
        activeJob = scope.launch {
            uiState = try {
                withContext(NonCancellable) { container.installHymnUpdate(update) }
                HymnDataUiState.Done(update.manifest)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                HymnDataUiState.InstallFailed(update.manifest, packUrl)
            }
        }
    }

    fun startDownload(manifest: HymnDataManifest, packUrl: String) {
        activeJob?.cancel()
        uiState = HymnDataUiState.Downloading(manifest, packUrl, 0)
        activeJob = scope.launch {
            val progress = progressWhileActive(scope, coroutineContext.job) { percent ->
                uiState = HymnDataUiState.Downloading(manifest, packUrl, percent)
            }
            val result = updater.download(manifest, packUrl, progress)
            uiState = when (result) {
                is HymnDataDownload.Ready -> {
                    install(result.update, packUrl)
                    return@launch
                }
                is HymnDataDownload.Refused -> HymnDataUiState.Refused(result.problem)
                HymnDataDownload.Offline -> HymnDataUiState.DownloadFailed(manifest, packUrl)
                HymnDataDownload.NoSpace -> HymnDataUiState.DownloadFailed(manifest, packUrl, noSpace = true)
                is HymnDataDownload.Error -> HymnDataUiState.DownloadFailed(manifest, packUrl)
            }
        }
    }

    LaunchedEffect(checkNonce) {
        uiState = HymnDataUiState.Checking
        uiState = when (val res = container.checkHymnUpdate(appVersionCode)) {
            HymnDataCheck.Unavailable -> HymnDataUiState.Unavailable
            HymnDataCheck.UpToDate -> HymnDataUiState.UpToDate
            HymnDataCheck.Offline -> HymnDataUiState.Offline
            is HymnDataCheck.Error -> HymnDataUiState.Error(res.message)
            is HymnDataCheck.Refused -> HymnDataUiState.Refused(res.problem)
            is HymnDataCheck.NeedsAppUpdate -> HymnDataUiState.NeedsAppUpdate(res.manifest)
            is HymnDataCheck.Available -> HymnDataUiState.Available(res.manifest, res.packUrl)
        }
    }

    // Leaving mid-download (✕) stops it; the updater deletes the part-file.
    val latestState by rememberUpdatedState(uiState)
    DisposableEffect(Unit) {
        onDispose { if (latestState is HymnDataUiState.Downloading) activeJob?.cancel() }
    }

    val busy = uiState is HymnDataUiState.Downloading || uiState is HymnDataUiState.Installing
    SettingsSheet(
        header = SheetHeader(stringResource(R.string.hymns_title)),
        onDismiss = onDismiss,
        canDismiss = !busy,
    ) { close ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            HymnDataSheetBody(
                state = uiState,
                dataVersion = dataVersion,
                actions = HymnDataActions(
                    close = close,
                    recheck = { checkNonce += 1 },
                    download = { manifest, url -> startDownload(manifest, url) },
                    cancelDownload = { manifest, url ->
                        activeJob?.cancel()
                        activeJob = null
                        uiState = HymnDataUiState.Available(manifest, url)
                    },
                ),
            )
        }
    }
}

/** The Hymn updates sheet's content for one [state]. */
@Composable
internal fun HymnDataSheetBody(state: HymnDataUiState, dataVersion: Int, actions: HymnDataActions) {
    Text(
        text = stringResource(R.string.hymns_installed, dataVersion),
        style = AppType.supporting,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
    Spacer(Modifier.height(12.dp))
    when (state) {
        HymnDataUiState.Checking -> {
            StateCard(
                tone = CardTone.PLAIN,
                title = stringResource(R.string.hymns_checking),
                body = stringResource(R.string.update_checking_body),
                leading = { Spinner() },
            )
            WideButton(stringResource(R.string.update_cancel), filled = false, onClick = actions.close)
        }
        HymnDataUiState.Unavailable -> {
            StateCard(
                tone = CardTone.PLAIN,
                icon = Symbols.Info,
                title = stringResource(R.string.hymns_unavailable),
                body = stringResource(R.string.hymns_unavailable_body),
            )
        }
        HymnDataUiState.UpToDate -> {
            StateCard(
                tone = CardTone.OK,
                icon = Symbols.Check,
                title = stringResource(R.string.hymns_up_to_date),
                body = stringResource(R.string.hymns_up_to_date_body, dataVersion),
            )
            InfoRow(Symbols.VerifiedUser, stringResource(R.string.hymns_source))
            WideButton(stringResource(R.string.update_check_again), filled = false, onClick = actions.recheck, icon = Symbols.Refresh)
        }
        HymnDataUiState.Offline -> {
            StateCard(
                tone = CardTone.WARN,
                icon = Symbols.CloudOff,
                title = stringResource(R.string.update_offline),
                body = stringResource(R.string.update_offline_body),
            )
            TryAgainButton(actions.recheck)
        }
        is HymnDataUiState.Error -> {
            StateCard(
                tone = CardTone.WARN,
                icon = Symbols.Warning,
                title = stringResource(R.string.hymns_error),
                body = state.message?.takeIf { it.isNotBlank() } ?: stringResource(R.string.update_error_body),
            )
            TryAgainButton(actions.recheck)
        }
        is HymnDataUiState.Refused -> {
            val (title, body) = when (state.problem) {
                HymnDataProblem.NOT_SIGNED -> R.string.hymns_refused_signature to R.string.hymns_refused_signature_body
                HymnDataProblem.INVALID -> R.string.hymns_refused_invalid to R.string.hymns_refused_invalid_body
                HymnDataProblem.CORRUPTED -> R.string.hymns_refused_corrupted to R.string.hymns_refused_corrupted_body
            }
            StateCard(tone = CardTone.WARN, icon = Symbols.Warning, title = stringResource(title), body = stringResource(body))
            TryAgainButton(actions.recheck)
        }
        is HymnDataUiState.NeedsAppUpdate -> {
            StateCard(
                tone = CardTone.WARN,
                icon = Symbols.SystemUpdate,
                title = stringResource(R.string.hymns_needs_app),
                body = stringResource(R.string.hymns_needs_app_body, state.manifest.dataVersion),
            )
        }
        is HymnDataUiState.Available -> {
            NewHymnsCard(state.manifest)
            InfoRow(Symbols.VerifiedUser, stringResource(R.string.hymns_check_note))
            SheetButtonRow(
                secondary = { m -> SheetButton(stringResource(R.string.update_later), false, actions.close, m) },
                primary = { m ->
                    SheetButton(
                        text = stringResource(R.string.hymns_download),
                        filled = true,
                        icon = Symbols.Download,
                        onClick = { actions.download(state.manifest, state.packUrl) },
                        modifier = m,
                    )
                },
            )
        }
        is HymnDataUiState.Downloading -> {
            ProgressCard(
                stringResource(R.string.hymns_downloading, state.manifest.dataVersion),
                state.percent,
                state.manifest.size,
            )
            InfoRow(Symbols.VerifiedUser, stringResource(R.string.hymns_check_note))
            WideButton(
                stringResource(R.string.update_cancel_download),
                filled = false,
                onClick = { actions.cancelDownload(state.manifest, state.packUrl) },
            )
        }
        is HymnDataUiState.DownloadFailed -> {
            StateCard(
                tone = CardTone.WARN,
                icon = Symbols.Warning,
                title = stringResource(R.string.update_download_failed),
                body = stringResource(if (state.noSpace) R.string.update_err_storage else R.string.update_err_interrupted),
            )
            WideButton(
                stringResource(R.string.update_try_again),
                filled = true,
                onClick = { actions.download(state.manifest, state.packUrl) },
                icon = Symbols.Refresh,
            )
        }
        is HymnDataUiState.Installing -> {
            StateCard(
                tone = CardTone.PLAIN,
                title = stringResource(R.string.hymns_installing),
                body = stringResource(R.string.hymns_installing_body),
                leading = { Spinner() },
            )
        }
        is HymnDataUiState.InstallFailed -> {
            StateCard(
                tone = CardTone.WARN,
                icon = Symbols.Warning,
                title = stringResource(R.string.hymns_install_failed),
                body = stringResource(R.string.hymns_install_failed_body),
            )
            WideButton(
                stringResource(R.string.update_try_again),
                filled = true,
                onClick = { actions.download(state.manifest, state.packUrl) },
                icon = Symbols.Refresh,
            )
        }
        is HymnDataUiState.Done -> {
            StateCard(
                tone = CardTone.OK,
                icon = Symbols.Check,
                title = stringResource(R.string.hymns_done),
                body = stringResource(R.string.hymns_done_body, state.manifest.dataVersion, hymnCount(state.manifest)),
            )
            WideButton(stringResource(R.string.hymns_done_close), filled = true, onClick = actions.close)
        }
    }
}

/** "New" · "Hymn data v3" · "755 hymns in 3 books · 0.2 MB · Released 19 Dec 2026". */
@Composable
private fun NewHymnsCard(manifest: HymnDataManifest) {
    val books = pluralStringResource(R.plurals.hymns_books, manifest.books.size, manifest.books.size)
    val summary = stringResource(R.string.hymns_summary, hymnCount(manifest), books, UpdateFormat.megabytes(manifest.size))
    val date = UpdateFormat.releaseDate(manifest.publishedAt)
    StateCard(
        tone = CardTone.OK,
        icon = Symbols.LibraryMusic,
        title = stringResource(R.string.hymns_new, manifest.dataVersion),
        body = if (date != null) stringResource(R.string.update_size_date, summary, date) else summary,
    )
}

@Composable
private fun hymnCount(manifest: HymnDataManifest): String =
    pluralStringResource(R.plurals.hymns_hymns, manifest.songCount, manifest.songCount)

@Composable
private fun Spinner() {
    CircularProgressIndicator(
        modifier = Modifier.size(44.dp),
        strokeWidth = 4.dp,
        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
    )
}

@Composable
private fun WideButton(text: String, filled: Boolean, onClick: () -> Unit, icon: ImageVector? = null) {
    SheetButton(
        text = text,
        filled = filled,
        icon = icon,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
    )
}
