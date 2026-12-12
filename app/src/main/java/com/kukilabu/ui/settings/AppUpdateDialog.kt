package com.kukilabu.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.data.update.AppUpdater
import com.kukilabu.data.update.UpdateCheckResult
import com.kukilabu.data.update.UpdateDownloadResult
import com.kukilabu.domain.FoundUpdate
import com.kukilabu.domain.GitHubReleaseParser
import com.kukilabu.domain.ReleaseVersion
import com.kukilabu.ui.components.StyledDialogSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private sealed interface UpdateUiState {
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

@Composable
fun AppUpdateDialog(
    updater: AppUpdater,
    currentVersionName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val btnShape = RoundedCornerShape(50)

    var uiState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Checking) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var checkNonce by remember { mutableIntStateOf(0) }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun launchInstaller(update: FoundUpdate, apkFile: File) {
        if (!updater.canRequestPackageInstalls()) {
            uiState = UpdateUiState.NeedsPermission(update, apkFile)
            runCatching { context.startActivity(updater.createUnknownSourcesIntent()) }
            return
        }
        runCatching {
            context.startActivity(updater.createInstallIntent(apkFile))
        }.onFailure { err ->
            uiState = UpdateUiState.DownloadError(
                update,
                err.message ?: "Could not open Android package installer.",
            )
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
                UpdateDownloadResult.MissingChecksum -> {
                    uiState = UpdateUiState.DownloadError(
                        update,
                        "SHA256SUMS.txt is missing on this release. Open GitHub Releases to download manually.",
                    )
                }
                UpdateDownloadResult.Corrupted -> {
                    uiState = UpdateUiState.DownloadError(
                        update,
                        "SHA-256 verification failed. The downloaded file was deleted for safety.",
                    )
                }
                UpdateDownloadResult.Offline -> {
                    uiState = UpdateUiState.DownloadError(
                        update,
                        "Connection interrupted while downloading. Please check your internet and try again.",
                    )
                }
                is UpdateDownloadResult.Failed -> {
                    uiState = UpdateUiState.DownloadError(update, result.message)
                }
            }
        }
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

    StyledDialogSurface(
        onDismissRequest = {
            if (uiState !is UpdateUiState.Downloading) {
                activeJob?.cancel()
                onDismiss()
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "App Updates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Installed: ${ReleaseVersion.displayLabel(currentVersionName)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(Modifier.height(14.dp))

        when (val state = uiState) {
            UpdateUiState.Checking -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = "Checking GitHub Releases…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            UpdateUiState.UpToDate -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "You're up to date (${ReleaseVersion.displayLabel(currentVersionName)}).",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { checkNonce += 1 },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Check Again")
                    }
                    Button(
                        onClick = onDismiss,
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }

            UpdateUiState.Offline -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "No internet connection. Connect to check for updates.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = { checkNonce += 1 },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }

            is UpdateUiState.Error -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = { openUrl(GitHubReleaseParser.RELEASES_PAGE_URL) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("GitHub")
                    }
                    Button(
                        onClick = { checkNonce += 1 },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }

            is UpdateUiState.Available -> {
                UpdateReleaseSummary(state.update)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { startDownload(state.update) },
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Download & Install", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = { openUrl(state.update.releasePageUrl) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("View on GitHub")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Later")
                    }
                }
            }

            is UpdateUiState.Downloading -> {
                Text(
                    text = "Downloading ${state.update.version.label}… ${state.percent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (state.percent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Verifying SHA-256 checksum automatically…",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        activeJob?.cancel()
                        updater.discardCachedApk()
                        uiState = UpdateUiState.Available(state.update)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Cancel")
                }
            }

            is UpdateUiState.NeedsPermission -> {
                Text(
                    text = "Allow \"Install unknown apps\" for Kuki Labu in Android Settings, then tap Install APK.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(updater.createUnknownSourcesIntent()) }
                        },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Settings")
                    }
                    Button(
                        onClick = { launchInstaller(state.update, state.apkFile) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Install APK", fontWeight = FontWeight.Bold)
                    }
                }
            }

            is UpdateUiState.ReadyToInstall -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "${state.update.version.label} verified with SHA-256 and ready to install.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = { launchInstaller(state.update, state.apkFile) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Install APK", fontWeight = FontWeight.Bold)
                    }
                }
            }

            is UpdateUiState.DownloadError -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { openUrl(state.update.releasePageUrl) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("GitHub")
                    }
                    Button(
                        onClick = { startDownload(state.update) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateReleaseSummary(update: FoundUpdate) {
    val sizeMb = String.format(Locale.ROOT, "%.2f MB", update.apkSize / (1024.0 * 1024.0))
    Text(
        text = "New version ${update.version.label} available ($sizeMb)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
    if (update.notes.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 160.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = update.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
