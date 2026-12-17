package com.kukilabu.ui.settings

import android.app.PendingIntent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.sync.DriveSync
import com.kukilabu.data.sync.SignInException
import com.kukilabu.data.sync.SyncAccount
import com.kukilabu.data.sync.SyncActivity
import com.kukilabu.data.sync.SyncSignIn
import com.kukilabu.di.AppContainer
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.PillKind
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.Symbols
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * Settings' Account card for Drive sync (see docs/DECISIONS.md): signing
 * in with Google, the sync's state, Sync now, and the ⋮ menu's Sign out
 * and Delete cloud backup; asks Merge or Replace when the phone holds
 * another account's rows. [onNote] shows what happened in a snackbar.
 */
@Composable
internal fun AccountCard(container: AppContainer, onNote: (String) -> Unit) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val state by container.syncAccounts.state.collectAsStateWithLifecycle(initialValue = null)
    val current = state ?: return
    val signedIn = current.account != null
    // WorkManager is asked only once someone signed in.
    val activityFlow = remember(signedIn) {
        if (signedIn) container.syncScheduler.activity else flowOf(SyncActivity.IDLE)
    }
    val activity by activityFlow.collectAsStateWithLifecycle(initialValue = SyncActivity.IDLE)
    val playServices = remember { container.syncSignIn.available() }
    var choosing by remember { mutableStateOf<SyncAccount?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    suspend fun attempt(step: suspend () -> SyncSignIn.Step, showGoogle: (PendingIntent) -> Unit) {
        busy = true
        try {
            when (val next = step()) {
                is SyncSignIn.Step.ShowGoogle -> showGoogle(next.intent)
                is SyncSignIn.Step.Choose -> choosing = next.account
                is SyncSignIn.Step.SignedIn -> container.syncTriggers.signedIn()
            }
        } catch (e: SignInException.Cancelled) {
            // The reader closed Google's screen: nothing to say.
        } catch (e: SignInException) {
            onNote(resources.getString(signInErrorText(e)))
        } catch (e: IOException) {
            onNote(resources.getString(R.string.sync_error_offline))
        } finally {
            busy = false
        }
    }
    val googleScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        scope.launch { attempt({ container.syncSignIn.finish(result.resultCode, result.data) }) {} }
    }
    val signIn: () -> Unit = {
        scope.launch {
            attempt({ container.syncSignIn.start() }) { googleScreen.launch(IntentSenderRequest.Builder(it).build()) }
        }
    }

    AccountCardContent(
        status = AccountStatus.of(current, activity, playServices),
        now = System.currentTimeMillis(),
        busy = busy,
        onSignIn = signIn,
        onSyncNow = container.syncTriggers::syncNow,
        onSignOut = {
            scope.launch {
                container.syncSignIn.signOut()
                container.syncTriggers.signedOut()
                onNote(resources.getString(R.string.sync_signed_out))
            }
        },
        onDeleteCloud = { confirmDelete = true },
    )

    choosing?.let { account ->
        SwitchAccountDialog(
            email = account.email,
            onChoose = { replace ->
                choosing = null
                scope.launch {
                    container.syncSignIn.choose(account, replace)
                    container.syncTriggers.signedIn()
                }
            },
            onDismiss = { choosing = null },
        )
    }
    if (confirmDelete) {
        AppDialog(
            title = stringResource(R.string.sync_delete_title),
            body = stringResource(R.string.sync_delete_body),
            dismissLabel = stringResource(R.string.jump_cancel),
            confirmLabel = stringResource(R.string.sync_delete_action),
            danger = true,
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    busy = true
                    val deleted = container.driveSync.deleteCloudCopy() == DriveSync.Outcome.Synced
                    busy = false
                    if (deleted) container.syncTriggers.signedOut()
                    onNote(resources.getString(if (deleted) R.string.sync_deleted else R.string.sync_delete_failed))
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

private fun signInErrorText(e: SignInException): Int = when (e) {
    is SignInException.Offline -> R.string.sync_error_offline
    is SignInException.NoDriveAccess -> R.string.sync_error_no_drive
    is SignInException.NotSetUp -> R.string.sync_error_not_set_up
    is SignInException.Unavailable -> R.string.sync_no_play_services
    else -> R.string.sync_error_failed
}

/** The card itself, from [status] alone. */
@Composable
internal fun AccountCardContent(
    status: AccountStatus,
    now: Long,
    busy: Boolean,
    onSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    StyledCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (status) {
                AccountStatus.NoPlayServices, is AccountStatus.SignedOut -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge { Icon(Symbols.Refresh, null, tint = MaterialTheme.colorScheme.primary) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.sync_title), style = AppType.rowTitle)
                            Text(
                                stringResource(
                                    if (status is AccountStatus.SignedOut) R.string.sync_pitch else R.string.sync_no_play_services,
                                ),
                                style = AppType.supporting,
                                color = muted,
                            )
                        }
                    }
                    if (status is AccountStatus.SignedOut && status.deletedElsewhere) {
                        Text(stringResource(R.string.sync_deleted_elsewhere), style = AppType.supporting, color = muted)
                    }
                    if (status is AccountStatus.SignedOut) {
                        ActionPill(
                            text = stringResource(R.string.sync_sign_in),
                            onClick = onSignIn,
                            kind = PillKind.PRIMARY,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                is AccountStatus.SignedIn -> {
                    SignedInHeader(status.account, onSignOut, onDeleteCloud)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = lineIcon(status.line),
                            contentDescription = null,
                            tint = if (status.line in Troubles) dangerColor() else muted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = lineText(status, now),
                            style = AppType.supporting,
                            color = muted,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        ActionPill(
                            text = stringResource(if (status.reconnect) R.string.sync_reconnect else R.string.sync_now),
                            onClick = if (status.reconnect) onSignIn else onSyncNow,
                            icon = Symbols.Refresh,
                            kind = if (status.reconnect) PillKind.PRIMARY else PillKind.SECONDARY,
                            enabled = !busy && status.line != AccountStatus.Line.SYNCING,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignedInHeader(account: SyncAccount, onSignOut: () -> Unit, onDeleteCloud: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Badge {
            Text(
                text = (account.name.ifBlank { account.email }.firstOrNull() ?: '?').uppercase(),
                style = AppType.rowTitle,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(account.name, style = AppType.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                account.email,
                style = AppType.supporting,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    imageVector = Symbols.MoreVert,
                    contentDescription = stringResource(R.string.sync_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                // A menu is a window of its own: App text size applies again inside it.
                ProvideAppTextScale {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sync_sign_out)) },
                        leadingIcon = { Icon(Symbols.Close, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onSignOut()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.sync_delete_cloud), color = dangerColor()) },
                        leadingIcon = { Icon(Symbols.Delete, contentDescription = null, tint = dangerColor()) },
                        onClick = {
                            menuOpen = false
                            onDeleteCloud()
                        },
                    )
                }
            }
        }
    }
}

/** A 40 dp soft accent circle: the sync symbol, or the account's initial. */
@Composable
private fun Badge(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val Troubles = setOf(
    AccountStatus.Line.RECONNECT,
    AccountStatus.Line.UPDATE_APP,
    AccountStatus.Line.STORAGE_FULL,
    AccountStatus.Line.FAILED,
)

private fun lineIcon(line: AccountStatus.Line): ImageVector = when (line) {
    AccountStatus.Line.SYNCED -> Symbols.Check
    AccountStatus.Line.SYNCING, AccountStatus.Line.NOT_YET -> Symbols.Refresh
    AccountStatus.Line.WAITING -> Symbols.CloudOff
    else -> Symbols.Warning
}

@Composable
private fun lineText(status: AccountStatus.SignedIn, now: Long): String = when (status.line) {
    AccountStatus.Line.SYNCED -> {
        val at = status.lastSyncAt ?: now
        if (now - at < DateUtils.MINUTE_IN_MILLIS) {
            stringResource(R.string.sync_status_synced_now)
        } else {
            stringResource(
                R.string.sync_status_synced,
                DateUtils.getRelativeTimeSpanString(at, now, DateUtils.MINUTE_IN_MILLIS).toString(),
            )
        }
    }
    AccountStatus.Line.NOT_YET -> stringResource(R.string.sync_status_not_yet)
    AccountStatus.Line.SYNCING -> stringResource(R.string.sync_status_syncing)
    AccountStatus.Line.WAITING -> stringResource(R.string.sync_status_waiting)
    AccountStatus.Line.RECONNECT -> stringResource(R.string.sync_status_reconnect)
    AccountStatus.Line.UPDATE_APP -> stringResource(R.string.sync_status_update_app)
    AccountStatus.Line.STORAGE_FULL -> stringResource(R.string.sync_status_storage_full)
    AccountStatus.Line.FAILED -> stringResource(R.string.sync_status_failed)
}

/**
 * "Use lal@… on this phone?": the phone holds another account's rows.
 * Merge (chosen first) keeps them and adds them to this account; Replace
 * makes the phone a copy of this account's. Cancel signs nobody in.
 */
@Composable
internal fun SwitchAccountDialog(email: String, onChoose: (replace: Boolean) -> Unit, onDismiss: () -> Unit) {
    var replace by remember { mutableStateOf(false) }
    AppDialog(
        title = stringResource(R.string.sync_switch_title, email),
        body = stringResource(R.string.sync_switch_body),
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.sync_switch_continue),
        onConfirm = { onChoose(replace) },
        onDismiss = onDismiss,
    ) {
        Column(Modifier.selectableGroup().padding(top = 8.dp)) {
            SwitchOption(stringResource(R.string.sync_switch_merge), stringResource(R.string.sync_switch_merge_hint), !replace) {
                replace = false
            }
            SwitchOption(stringResource(R.string.sync_switch_replace), stringResource(R.string.sync_switch_replace_hint), replace) {
                replace = true
            }
        }
    }
}

@Composable
private fun SwitchOption(title: String, hint: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = AppType.rowTitle, color = MaterialTheme.colorScheme.onSurface)
            Text(hint, style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
