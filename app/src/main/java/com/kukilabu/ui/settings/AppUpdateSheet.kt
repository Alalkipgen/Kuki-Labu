package com.kukilabu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kukilabu.app.R
import com.kukilabu.data.update.AppUpdater
import com.kukilabu.data.update.UpdateCheckResult
import com.kukilabu.data.update.UpdateDownloadResult
import com.kukilabu.domain.FoundUpdate
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.ReleaseVersion
import com.kukilabu.domain.UpdateFormat
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.components.DesignSample
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

internal sealed interface UpdateUiState {
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data object Offline : UpdateUiState
    data class Error(val message: String) : UpdateUiState
    data class Available(val update: FoundUpdate) : UpdateUiState
    data class Downloading(val update: FoundUpdate, val percent: Int) : UpdateUiState
    data class ReadyToInstall(val update: FoundUpdate, val apkFile: File) : UpdateUiState
    data class NeedsPermission(val update: FoundUpdate, val apkFile: File) : UpdateUiState
    data class DownloadError(val update: FoundUpdate, val message: String) : UpdateUiState
}

/** How a state card is tinted: plain, all well (green badge) or needs attention (amber badge). */
private enum class CardTone { PLAIN, OK, WARN }

/**
 * App updates (D-49): a bottom sheet with the installed version at the
 * top, one state card (checking · up to date · offline · couldn't check ·
 * new version · downloading · ready · needs permission · download
 * failed) and its buttons. While a download runs a swipe or Back does
 * not close the sheet; ✕ or Cancel download stops it and deletes the
 * part-file.
 */
@Composable
fun AppUpdateSheet(
    updater: AppUpdater,
    currentVersionName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val installed = ReleaseVersion.displayLabel(currentVersionName)

    var uiState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Checking) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var checkNonce by remember { mutableIntStateOf(0) }

    fun launchInstaller(update: FoundUpdate, apkFile: File) {
        if (!updater.canRequestPackageInstalls()) {
            uiState = UpdateUiState.NeedsPermission(update, apkFile)
            runCatching { context.startActivity(updater.createUnknownSourcesIntent()) }
            return
        }
        runCatching {
            context.startActivity(updater.createInstallIntent(apkFile))
        }.onFailure { err ->
            uiState = UpdateUiState.DownloadError(update, err.message ?: resources.getString(R.string.update_err_installer))
        }
    }

    fun startDownload(update: FoundUpdate) {
        activeJob?.cancel()
        uiState = UpdateUiState.Downloading(update, 0)
        activeJob = scope.launch {
            val result = updater.downloadAndVerify(update) { percent ->
                uiState = UpdateUiState.Downloading(update, percent)
            }
            when (result) {
                is UpdateDownloadResult.Ready -> {
                    uiState = UpdateUiState.ReadyToInstall(update, result.apkFile)
                    launchInstaller(update, result.apkFile)
                }
                UpdateDownloadResult.MissingChecksum ->
                    uiState = UpdateUiState.DownloadError(update, resources.getString(R.string.update_err_missing_sums))
                UpdateDownloadResult.Corrupted ->
                    uiState = UpdateUiState.DownloadError(update, resources.getString(R.string.update_err_corrupted))
                UpdateDownloadResult.Offline ->
                    uiState = UpdateUiState.DownloadError(update, resources.getString(R.string.update_err_interrupted))
                is UpdateDownloadResult.Failed -> uiState = UpdateUiState.DownloadError(update, result.message)
            }
        }
    }

    fun cancelDownload() {
        activeJob?.cancel()
        activeJob = null
        updater.discardCachedApk()
    }

    LaunchedEffect(checkNonce) {
        uiState = UpdateUiState.Checking
        uiState = when (val res = updater.checkForUpdate(currentVersionName)) {
            UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
            is UpdateCheckResult.Available -> UpdateUiState.Available(res.update)
            UpdateCheckResult.Offline -> UpdateUiState.Offline
            is UpdateCheckResult.Error -> UpdateUiState.Error(res.message)
        }
    }

    // Back from Android's "Install unknown apps" page with the switch on: ready to install.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val state = uiState
        if (state is UpdateUiState.NeedsPermission && updater.canRequestPackageInstalls()) {
            uiState = UpdateUiState.ReadyToInstall(state.update, state.apkFile)
        }
    }

    // Leaving mid-download (✕) stops it and drops the part-file.
    val latestState by rememberUpdatedState(uiState)
    DisposableEffect(Unit) {
        onDispose { if (latestState is UpdateUiState.Downloading) cancelDownload() }
    }

    SettingsSheet(
        header = SheetHeader(title = if (DesignSample.sharedSheets) stringResource(R.string.update_title) else null),
        onDismiss = onDismiss,
        canDismiss = uiState !is UpdateUiState.Downloading,
    ) { close ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        ) {
            UpdateSheetBody(
                state = uiState,
                installed = installed,
                actions = UpdateActions(
                    close = close,
                    recheck = { checkNonce += 1 },
                    download = { update -> startDownload(update) },
                    cancelDownload = { update ->
                        cancelDownload()
                        uiState = UpdateUiState.Available(update)
                    },
                    install = { update, apk -> launchInstaller(update, apk) },
                    openInstallSettings = { update, apk ->
                        if (updater.canRequestPackageInstalls()) {
                            launchInstaller(update, apk)
                        } else {
                            runCatching { context.startActivity(updater.createUnknownSourcesIntent()) }
                        }
                    },
                    openUrl = { url -> openWebPage(context, url) },
                ),
            )
        }
    }
}

/** What the App updates sheet's buttons do; the sheet's state lives in [AppUpdateSheet]. */
internal class UpdateActions(
    val close: () -> Unit,
    val recheck: () -> Unit,
    val download: (FoundUpdate) -> Unit,
    val cancelDownload: (FoundUpdate) -> Unit,
    val install: (FoundUpdate, File) -> Unit,
    val openInstallSettings: (FoundUpdate, File) -> Unit,
    val openUrl: (String) -> Unit,
)

/** The App updates sheet's content for one [state]: the hero, the state card and its buttons. */
@Composable
internal fun UpdateSheetBody(state: UpdateUiState, installed: String, actions: UpdateActions) {
    if (DesignSample.sharedSheets) {
        Text(
            text = stringResource(R.string.update_installed, installed),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
    } else {
        UpdateHeader(installed)
        Spacer(Modifier.height(16.dp))
    }
        when (state) {
            UpdateUiState.Checking -> {
                StateCard(
                    tone = CardTone.PLAIN,
                    title = stringResource(R.string.update_checking),
                    body = stringResource(R.string.update_checking_body),
                    leading = {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            strokeWidth = 4.dp,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        )
                    },
                )
                SheetButton(
                    text = stringResource(R.string.update_cancel),
                    filled = false,
                    onClick = actions.close,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                )
            }

            UpdateUiState.UpToDate -> {
                StateCard(
                    tone = CardTone.OK,
                    icon = Icons.Rounded.Check,
                    title = stringResource(R.string.update_up_to_date),
                    body = stringResource(R.string.update_up_to_date_body, installed),
                )
                InfoRow(GitHubIcon, stringResource(R.string.update_source))
                if (!DesignSample.closeButtons) {
                    SheetButton(
                        text = stringResource(R.string.update_check_again),
                        filled = false,
                        icon = Icons.Rounded.Refresh,
                        onClick = actions.recheck,
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    )
                } else SheetButtonRow(
                    secondary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_check_again),
                            filled = false,
                            icon = Icons.Rounded.Refresh,
                            onClick = actions.recheck,
                            modifier = m,
                        )
                    },
                    primary = { m -> SheetButton(stringResource(R.string.settings_done), true, actions.close, m) },
                )
            }

            UpdateUiState.Offline -> {
                StateCard(
                    tone = CardTone.WARN,
                    icon = Icons.Rounded.CloudOff,
                    title = stringResource(R.string.update_offline),
                    body = stringResource(R.string.update_offline_body),
                )
                TryAgainRow(onDone = actions.close, onTryAgain = actions.recheck)
            }

            is UpdateUiState.Error -> {
                StateCard(
                    tone = CardTone.WARN,
                    icon = Icons.Rounded.Warning,
                    title = stringResource(R.string.update_error),
                    body = state.message.ifBlank { stringResource(R.string.update_error_body) },
                )
                UpdateLink(stringResource(R.string.update_open_releases)) {
                    actions.openUrl(GitHubReleaseParser.RELEASES_PAGE_URL)
                }
                TryAgainRow(onDone = actions.close, onTryAgain = actions.recheck)
            }

            is UpdateUiState.Available -> {
                NewVersionCard(state.update)
                val lines = UpdateFormat.whatsNew(state.update.notes)
                if (lines.isNotEmpty()) {
                    SheetCaps(
                        stringResource(R.string.update_whats_new),
                        Modifier.padding(start = 6.dp, top = 18.dp, bottom = 4.dp),
                    )
                    lines.forEach { line -> NoteLine(line) }
                }
                UpdateLink(stringResource(R.string.update_view_release)) {
                    actions.openUrl(state.update.releasePageUrl)
                }
                SheetButtonRow(
                    secondary = { m -> SheetButton(stringResource(R.string.update_later), false, actions.close, m) },
                    primary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_download_install),
                            filled = true,
                            icon = Icons.Rounded.Download,
                            onClick = { actions.download(state.update) },
                            modifier = m,
                        )
                    },
                )
            }

            is UpdateUiState.Downloading -> {
                DownloadCard(state.update, state.percent)
                InfoRow(Icons.Rounded.VerifiedUser, stringResource(R.string.update_sha_note))
                SheetButton(
                    text = stringResource(R.string.update_cancel_download),
                    filled = false,
                    onClick = { actions.cancelDownload(state.update) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                )
            }

            is UpdateUiState.ReadyToInstall -> {
                StateCard(
                    tone = CardTone.OK,
                    icon = Icons.Rounded.Check,
                    title = stringResource(R.string.update_ready),
                    body = stringResource(R.string.update_ready_body, state.update.version.label),
                )
                SheetButtonRow(
                    secondary = { m -> SheetButton(stringResource(R.string.update_later), false, actions.close, m) },
                    primary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_install),
                            filled = true,
                            onClick = { actions.install(state.update, state.apkFile) },
                            modifier = m,
                        )
                    },
                )
            }

            is UpdateUiState.NeedsPermission -> {
                StateCard(
                    tone = CardTone.WARN,
                    icon = Icons.Rounded.VerifiedUser,
                    title = stringResource(R.string.update_permission),
                    body = stringResource(R.string.update_permission_body),
                )
                SheetButtonRow(
                    secondary = { m -> SheetButton(stringResource(R.string.update_later), false, actions.close, m) },
                    primary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_open_settings),
                            filled = true,
                            onClick = { actions.openInstallSettings(state.update, state.apkFile) },
                            modifier = m,
                        )
                    },
                )
            }

            is UpdateUiState.DownloadError -> {
                StateCard(
                    tone = CardTone.WARN,
                    icon = Icons.Rounded.Warning,
                    title = stringResource(R.string.update_download_failed),
                    body = state.message,
                )
                SheetButtonRow(
                    secondary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_open_github),
                            filled = false,
                            onClick = { actions.openUrl(state.update.releasePageUrl) },
                            modifier = m,
                        )
                    },
                    primary = { m ->
                        SheetButton(
                            text = stringResource(R.string.update_try_again),
                            filled = true,
                            icon = Icons.Rounded.Refresh,
                            onClick = { actions.download(state.update) },
                            modifier = m,
                        )
                    },
                )
            }
        }
}

/** The sheet's hero: a 56 dp phone-download tile, "App updates" and "Installed v0.1.0". */
@Composable
private fun UpdateHeader(installed: String) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.padding(top = 2.dp, end = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = primary, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                text = stringResource(R.string.update_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.update_installed, installed),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val OkGreen = listOf(Color(0xFF22C55E), Color(0xFF16A34A))
private val WarnAmber = listOf(Color(0xFFF59E0B), Color(0xFFD97706))

@Composable
private fun toneBackground(tone: CardTone): Brush? {
    val dark = LocalAppStyle.current.isDark
    return when (tone) {
        CardTone.PLAIN -> null
        CardTone.OK -> if (dark) {
            Brush.linearGradient(listOf(Color(0x2E22C55E), Color(0x1F38BDF8)))
        } else {
            Brush.linearGradient(listOf(Color(0xEBD6FAE9), Color(0xD1E2F4FF)))
        }
        CardTone.WARN -> if (dark) {
            Brush.linearGradient(listOf(Color(0x33F59E0B), Color(0x1FF59E0B)))
        } else {
            Brush.linearGradient(listOf(Color(0xF0FFF0D6), Color(0xDBFFF8EC)))
        }
    }
}

/** One state card: a 52 dp badge (or [leading]), a bold title and a muted line. */
@Composable
private fun StateCard(
    tone: CardTone,
    title: String,
    body: String,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    SheetCard(background = toneBackground(tone)) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(14.dp))
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(if (tone == CardTone.WARN) WarnAmber else OkGreen)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = body,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** "New" · the version, big · "6.8 MB · Released 10 Dec 2026". */
@Composable
private fun NewVersionCard(update: FoundUpdate) {
    val primary = MaterialTheme.colorScheme.primary
    val size = UpdateFormat.megabytes(update.apkSize)
    val date = UpdateFormat.releaseDate(update.publishedAt)
    SheetCard {
        Column(Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(primary.copy(alpha = 0.86f), primary)))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.update_new), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Text(
                text = update.version.label,
                fontSize = 40.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = if (date != null) stringResource(R.string.update_size_date, size, date) else size,
                fontSize = 14.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Downloading v0.2.0", the bar and "42% · 2.9 of 6.8 MB". */
@Composable
private fun DownloadCard(update: FoundUpdate, percent: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val (p, done, total) = UpdateFormat.progress(percent, update.apkSize)
    SheetCard {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.update_downloading, update.version.label),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
                Modifier
                    .padding(top = 14.dp, bottom = 4.dp)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(p / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(primary.copy(alpha = 0.86f), primary))),
                )
            }
            Text(
                text = stringResource(R.string.update_progress, p, done, total),
                fontSize = 14.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A What's new line with a soft check. */
@Composable
private fun NoteLine(text: String) {
    val primary = MaterialTheme.colorScheme.primary
    Row(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = primary, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 16.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** A quiet note under the card ("Updates come from GitHub Releases"). */
@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    val style = LocalAppStyle.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(style.cardBg.copy(alpha = style.cardBg.alpha * 0.8f))
            .border(1.dp, style.cardBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 14.5.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** An accent link with an open-in-new icon ("View release on GitHub"). */
@Composable
private fun UpdateLink(text: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = primary)
    }
}

/** Done | ↻ Try again. */
@Composable
private fun TryAgainRow(onDone: () -> Unit, onTryAgain: () -> Unit) {
    if (!DesignSample.closeButtons) {
        SheetButton(
            text = stringResource(R.string.update_try_again),
            filled = true,
            icon = Icons.Rounded.Refresh,
            onClick = onTryAgain,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        )
        return
    }
    SheetButtonRow(
        secondary = { m -> SheetButton(stringResource(R.string.settings_done), false, onDone, m) },
        primary = { m ->
            SheetButton(
                text = stringResource(R.string.update_try_again),
                filled = true,
                icon = Icons.Rounded.Refresh,
                onClick = onTryAgain,
                modifier = m,
            )
        },
    )
}
