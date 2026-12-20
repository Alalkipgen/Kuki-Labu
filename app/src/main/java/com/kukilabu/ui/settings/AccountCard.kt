package com.kukilabu.ui.settings

import android.app.PendingIntent
import android.content.res.Resources
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.shapes
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * Settings' Sync group (see docs/DECISIONS.md): one row, the Google "G"
 * and "Sync with Google", with a small badge on the G once signed in.
 * The row opens the Sync with Google sheet — signing in, the sync's
 * state, Sync now, Sign out and Delete cloud backup; it asks Merge or
 * Replace when the phone holds another account's rows. [onNote] shows
 * what happened in a snackbar, after the sheet slides away.
 */
@Composable
internal fun SyncRow(container: AppContainer, onNote: (String) -> Unit) {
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
    var open by rememberSaveable { mutableStateOf(false) }
    // A note waits for the sheet to slide away: the snackbar sits under it.
    var closing by remember { mutableStateOf(false) }
    // Kept across a rotation: the Merge or Replace question stays open.
    var choosing by rememberSaveable(stateSaver = SyncAccountSaver) { mutableStateOf<SyncAccount?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val note: (String) -> Unit = { text ->
        if (open) closing = true
        onNote(text)
    }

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
            note(signInErrorText(resources, e))
        } catch (e: IOException) {
            note(resources.getString(R.string.sync_error_offline))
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
    val status = AccountStatus.of(current, activity, playServices)
    val now = System.currentTimeMillis()

    StyledCard {
        SyncRowContent(status = status, now = now, onClick = { open = true })
    }

    if (open) {
        SettingsSheet(
            header = SheetHeader(stringResource(R.string.sync_row_title)),
            onDismiss = {
                open = false
                closing = false
            },
        ) { close ->
            if (closing) LaunchedEffect(Unit) { close() }
            SyncSheetContent(
                status = status,
                now = now,
                busy = busy,
                onSignIn = signIn,
                onSyncNow = container.syncTriggers::syncNow,
                onSignOut = {
                    busy = true
                    scope.launch {
                        try {
                            container.syncSignIn.signOut()
                            container.syncTriggers.signedOut()
                        } finally {
                            busy = false
                        }
                        note(resources.getString(R.string.sync_signed_out))
                    }
                },
                onDeleteCloud = { confirmDelete = true },
            )
        }
    }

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
                busy = true
                // In the app's scope: leaving Settings mid-delete must not stop
                // it between marking the Drive copy deleted and signing out.
                container.write {
                    val deleted = try {
                        container.driveSync.deleteCloudCopy() == DriveSync.Outcome.Synced
                    } finally {
                        busy = false
                    }
                    if (deleted) container.syncTriggers.signedOut()
                    note(resources.getString(if (deleted) R.string.sync_deleted else R.string.sync_delete_failed))
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** The account a Merge or Replace question is about, as saved state (three strings). */
internal val SyncAccountSaver: Saver<SyncAccount?, Any> = listSaver(
    save = { account -> if (account == null) emptyList() else listOf(account.permissionId, account.email, account.name) },
    restore = { saved -> if (saved.size == 3) SyncAccount(saved[0], saved[1], saved[2]) else null },
)

/** What a failed sign-in says; Google's own code is shown when it gave one, so a report can name it. */
internal fun signInErrorText(resources: Resources, e: SignInException): String = when (e) {
    is SignInException.Offline -> resources.getString(R.string.sync_error_offline)
    is SignInException.NoDriveAccess -> resources.getString(R.string.sync_error_no_drive)
    is SignInException.NotSetUp -> resources.getString(R.string.sync_error_not_set_up)
    is SignInException.Unavailable -> resources.getString(R.string.sync_no_play_services)
    is SignInException.Failed -> resources.getString(R.string.sync_error_failed_code, e.code)
    else -> resources.getString(R.string.sync_error_failed)
}

/** The Settings row, from [status] alone: a Settings row like the others, the G in its tile. */
@Composable
internal fun SyncRowContent(status: AccountStatus, now: Long, onClick: () -> Unit) {
    SettingsRow(
        title = stringResource(R.string.sync_row_title),
        onClick = onClick,
        leading = { GoogleTile(status, now) },
    )
}

/**
 * The G on white in the row's 40 dp tile (Google's mark keeps its own
 * colours) and, once signed in, a small badge at its corner: a green ✓
 * when synced, the accent's sync symbol while syncing or waiting, a red
 * ! when sync needs the reader. The badge says the same to TalkBack.
 */
@Composable
private fun GoogleTile(status: AccountStatus, now: Long) {
    val shape = LocalAppStyle.current.shapes.settingsTile()
    Box(Modifier.size(40.dp)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(Color.White)
                .border(1.dp, GoogleTileRim, shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(GoogleG, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        if (status is AccountStatus.SignedIn) {
            val kind = badgeKind(status.line)
            val fill = when (kind) {
                BadgeKind.OK -> syncedColor()
                BadgeKind.BUSY -> MaterialTheme.colorScheme.primary
                BadgeKind.TROUBLE -> dangerColor()
            }
            val description = lineText(status, now)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (kind) {
                        BadgeKind.OK -> Symbols.Check
                        BadgeKind.BUSY -> Symbols.Sync
                        BadgeKind.TROUBLE -> Symbols.PriorityHigh
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

private enum class BadgeKind { OK, BUSY, TROUBLE }

private fun badgeKind(line: AccountStatus.Line): BadgeKind = when (line) {
    AccountStatus.Line.SYNCED -> BadgeKind.OK
    in Troubles -> BadgeKind.TROUBLE
    else -> BadgeKind.BUSY
}

/**
 * The Sync with Google sheet's body, from [status] alone. Signed out:
 * a card with the pitch, then Google's own "Sign in with Google" button.
 * Signed in: the account card, the sync's state, Sync now (Reconnect
 * when Google needs the reader again) beside Sign out, and the red
 * Delete cloud backup under them.
 */
@Composable
internal fun SyncSheetContent(
    status: AccountStatus,
    now: Long,
    busy: Boolean,
    onSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (status) {
            AccountStatus.NoPlayServices, is AccountStatus.SignedOut -> {
                StyledCard {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        IconTile(Symbols.Sync)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.sync_title), style = AppType.section)
                            Text(
                                stringResource(
                                    if (status is AccountStatus.SignedOut) R.string.sync_pitch else R.string.sync_no_play_services,
                                ),
                                style = AppType.supporting,
                                color = muted,
                            )
                        }
                    }
                }
                if (status is AccountStatus.SignedOut && status.deletedElsewhere) {
                    Text(
                        stringResource(R.string.sync_deleted_elsewhere),
                        style = AppType.supporting,
                        color = muted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                if (status is AccountStatus.SignedOut) {
                    GoogleSignInButton(onClick = onSignIn, enabled = !busy, modifier = Modifier.padding(top = 4.dp))
                }
            }
            is AccountStatus.SignedIn -> {
                AccountRow(status.account)
                StyledCard {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = lineIcon(status.line),
                            contentDescription = null,
                            tint = when (status.line) {
                                AccountStatus.Line.SYNCED -> syncedColor()
                                in Troubles -> dangerColor()
                                else -> muted
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(lineText(status, now), style = AppType.rowTitle)
                            Text(stringResource(R.string.sync_what), style = AppType.supporting, color = muted)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SheetButton(
                        text = stringResource(if (status.reconnect) R.string.sync_reconnect else R.string.sync_now),
                        filled = true,
                        onClick = if (status.reconnect) onSignIn else onSyncNow,
                        icon = Symbols.Sync,
                        enabled = !busy && status.line != AccountStatus.Line.SYNCING,
                        modifier = Modifier.weight(1f),
                    )
                    SheetButton(
                        text = stringResource(R.string.sync_sign_out),
                        filled = false,
                        onClick = onSignOut,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    )
                }
                DeleteCloudButton(onClick = onDeleteCloud, enabled = !busy)
            }
        }
    }
}

/** The account: its initial in an accent circle, name and email, and a small G — the account is Google's. */
@Composable
private fun AccountRow(account: SyncAccount) {
    val primary = MaterialTheme.colorScheme.primary
    StyledCard {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(primary.copy(alpha = 0.72f), primary))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (account.name.ifBlank { account.email }.firstOrNull() ?: '?').uppercase(),
                    style = AppType.section,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(Modifier.width(12.dp))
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
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, GoogleTileRim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(GoogleG, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Google's "Sign in with Google" button as its branding asks: white, a
 * 1 dp #747775 rim, the full-colour G, "Sign in with Google" in Roboto
 * Medium (the system font) in #1F1F1F, a pill — as tall as the sheet's
 * other buttons.
 */
@Composable
internal fun GoogleSignInButton(onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(if (enabled) Color.White else GoogleDisabledFill)
            .border(1.dp, if (enabled) GoogleRim else GoogleDisabledRim, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            GoogleG,
            contentDescription = null,
            modifier = Modifier
                .size(20.dp)
                .alpha(if (enabled) 1f else 0.38f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.sync_sign_in),
            style = AppType.button.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium),
            color = GoogleText.copy(alpha = if (enabled) 1f else 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Delete cloud backup: red text with the bin, centred under the buttons, a 48 dp target. */
@Composable
private fun DeleteCloudButton(onClick: () -> Unit, enabled: Boolean) {
    val red = dangerColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Symbols.Delete, contentDescription = null, tint = red, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.sync_delete_cloud), style = AppType.button, color = red)
    }
}

/** The green of "synced": a fixed green on light styles, a lighter one on dark ones. */
@Composable
private fun syncedColor(): Color = if (LocalAppStyle.current.isDark) Color(0xFF4ADE80) else Color(0xFF15803D)

private val GoogleRim = Color(0xFF747775)
private val GoogleText = Color(0xFF1F1F1F)
private val GoogleDisabledFill = Color(0x61FFFFFF)
private val GoogleDisabledRim = Color(0x1F1F1F1F)
private val GoogleTileRim = Color(0xFFDADCE0)

/** Google's four-colour "G", drawn from its 48-unit paths. */
private val GoogleG: ImageVector by lazy {
    ImageVector.Builder(
        name = "GoogleG",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 48f,
        viewportHeight = 48f,
    )
        .addPath(PathParser().parsePathString(G_RED).toNodes(), fill = SolidColor(Color(0xFFEA4335)))
        .addPath(PathParser().parsePathString(G_BLUE).toNodes(), fill = SolidColor(Color(0xFF4285F4)))
        .addPath(PathParser().parsePathString(G_YELLOW).toNodes(), fill = SolidColor(Color(0xFFFBBC05)))
        .addPath(PathParser().parsePathString(G_GREEN).toNodes(), fill = SolidColor(Color(0xFF34A853)))
        .build()
}

private const val G_RED =
    "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19" +
        "C12.43 13.72 17.74 9.5 24 9.5z"
private const val G_BLUE =
    "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6" +
        "c4.51-4.18 7.09-10.36 7.09-17.65z"
private const val G_YELLOW =
    "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24" +
        "c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
private const val G_GREEN =
    "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91" +
        "l-7.98 6.19C6.51 42.62 14.62 48 24 48z"

private val Troubles = setOf(
    AccountStatus.Line.RECONNECT,
    AccountStatus.Line.UPDATE_APP,
    AccountStatus.Line.STORAGE_FULL,
    AccountStatus.Line.FAILED,
)

private fun lineIcon(line: AccountStatus.Line): ImageVector = when (line) {
    AccountStatus.Line.SYNCED -> Symbols.CloudDoneFilled
    AccountStatus.Line.SYNCING, AccountStatus.Line.NOT_YET -> Symbols.Sync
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
