package com.kukilabu.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.AppSwitch
import com.kukilabu.ui.components.appFieldColors
import com.kukilabu.ui.components.fadeBottom
import com.kukilabu.ui.components.LocalDockInset
import com.kukilabu.data.prefs.SettingsSnapshot
import com.kukilabu.ui.components.UndoSnackbar
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kukilabu.app.R
import com.kukilabu.data.prefs.FontPreset
import com.kukilabu.data.prefs.ThemeChoice
import com.kukilabu.data.prefs.UiStyle
import com.kukilabu.data.prefs.PresetUndo
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.AutoScrollMath
import com.kukilabu.domain.Backup
import com.kukilabu.domain.ReadingFormat
import com.kukilabu.domain.ReleaseVersion
import com.kukilabu.ui.components.CollapsedTitleBar
import com.kukilabu.ui.components.ScreenTitle
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.theme.AmbientStyleBackdrop
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.HymnUpdatesIcon
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ReaderLineHeights
import com.kukilabu.ui.theme.ReaderTextSizes
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.fontFamilyFor
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.shapes
import com.kukilabu.ui.theme.styleCardShape
import com.kukilabu.ui.theme.styleSpecFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Where a row's text starts inside its card: 14 dp margin, a 40 dp icon tile, a 14 dp gap. */
internal val RowTextInset = 68.dp

/** How far the big title scrolls before the small title bar fades in. */
private val CollapseAfter = 56.dp

/** The sheet or dialog open on top of Settings (one at a time). */
private enum class SettingsPopup { FONT, TEXT_SPACING, APP_TEXT_SIZE, AUTO_SCROLL, SHOW_HIDE, APP_ICON, UPDATES, HYMN_UPDATES, ABOUT, LICENCES, RESET }

/**
 * Settings: the Sync group's one row, Sync with Google (Drive sync, its
 * own sheet), a live Preview
 * of the reading text, then Appearance (Theme ·
 * Font), Reading (Text & spacing › · App text size › · Auto-scroll › ·
 * Show & hide ›) and App (App icon › · Check for updates › ·
 * Hymn updates › · About ›) groups, and
 * "Reset to default" as a red text button at the very bottom behind a
 * confirm sheet. Every › opens a bottom sheet (D-49).
 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: UserSettings,
    onOpenTheme: () -> Unit = {},
    onOpenBook: (bookId: String) -> Unit = {},
    onOpenCustomizer: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val store = container.settingsStore
    val icons = LocalAppIcons.current
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
            ?: "unknown"
    }
    // Never invent a version: a build without one shows "unknown" (see docs/DECISIONS.md).
    val versionLabel = ReleaseVersion.displayLabel(versionName)

    val scroll = rememberScrollState()
    val collapseAfterPx = with(LocalDensity.current) { CollapseAfter.toPx() }
    val collapsed by remember(collapseAfterPx) { derivedStateOf { scroll.value > collapseAfterPx } }

    val sizeSp = settings.effectiveReaderTextSizeSp(ReaderTextSizes).roundToInt()
        .coerceIn(TextSizeRange.first, TextSizeRange.last)
    val lineStep = settings.readerLineHeightStep.coerceIn(0, ReaderLineHeights.lastIndex)
    val delaySec = settings.autoScrollDelaySec
    val appIcon by container.appIcon.chosen.collectAsStateWithLifecycle()
    var popup by remember { mutableStateOf<SettingsPopup?>(null) }
    // What Reset to default cleared, while its snackbar can still undo it (D-52).
    var resetUndo by remember { mutableStateOf<Pair<SettingsSnapshot, Long>?>(null) }
    // The backup file: what saving or restoring said, and a picked file waiting for "Restore this backup?".
    var backupNote by remember { mutableStateOf<Pair<BackupNote, Long>?>(null) }
    var pendingRestore by remember { mutableStateOf<Backup.Contents?>(null) }
    fun note(n: BackupNote) {
        resetUndo = null
        backupNote = n to System.nanoTime()
    }
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        container.write {
            val saved = runCatching {
                val text = container.backup.write()
                withContext(Dispatchers.IO) { BackupFiles.write(context, uri, text) }
            }.getOrElse { if (it is CancellationException) throw it else false }
            note(if (saved) BackupNote.Saved else BackupNote.SaveFailed)
        }
    }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val read = withContext(Dispatchers.IO) { BackupFiles.read(context, uri) }) {
                BackupFiles.Read.Unreadable -> note(BackupNote.Unreadable)
                BackupFiles.Read.TooLarge -> note(BackupNote.TooLarge)
                is BackupFiles.Read.Ok -> when (val decoded = withContext(Dispatchers.Default) { Backup.parse(read.text) }) {
                    Backup.Decoded.NotABackup -> note(BackupNote.NotABackup)
                    Backup.Decoded.TooNew -> note(BackupNote.TooNew)
                    Backup.Decoded.TooLarge -> note(BackupNote.TooLarge)
                    is Backup.Decoded.Ok -> {
                        val counts = Backup.countsOf(decoded.contents)
                        if (counts.noRows && counts.settings == 0) {
                            note(BackupNote.Restored(Backup.Restored()))
                        } else {
                            pendingRestore = decoded.contents
                        }
                    }
                }
            }
        }
    }
    val dock = LocalDockInset.current

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .fadeBottom(dock + 46.dp)
                .verticalScroll(scroll)
                .padding(bottom = dock + 26.dp),
        ) {
            ScreenTitle(stringResource(R.string.settings_title))
            Column(Modifier.padding(horizontal = 14.dp)) {
                GroupLabel(stringResource(R.string.settings_group_sync))
                SyncRow(container, onNote = { note(BackupNote.Message(it)) })

                GroupLabel(stringResource(R.string.settings_group_appearance))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        value = settings.uiStyle.label,
                        onClick = onOpenTheme,
                        leading = { IconTile(Symbols.Palette) },
                    )
                    RowDivider()
                    // The one way into the Style Customizer (see docs/DECISIONS.md).
                    SettingsRow(
                        title = stringResource(R.string.settings_customize_theme),
                        onClick = onOpenCustomizer,
                        leading = { IconTile(icons.tune) },
                        trailing = if (settings.variantOverrides.hasThemeCustomizations()) {
                            { StyledValuePill(stringResource(R.string.settings_custom_badge)) }
                        } else {
                            null
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_font),
                        value = settings.fontPreset.label,
                        onClick = { popup = SettingsPopup.FONT },
                        leading = {
                            Tile {
                                Text(
                                    text = "Aa",
                                    fontFamily = fontFamilyFor(settings.fontPreset),
                                    fontSize = with(LocalDensity.current) { AaTileGlyphSize.toSp() },
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                    RowDivider()
                    ToggleRow(
                        icon = Symbols.Vibration,
                        title = stringResource(R.string.settings_haptics),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { on -> container.write { store.setHapticsEnabled(on) } },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_reading))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_text_spacing),
                        value = stringResource(R.string.settings_text_spacing_value, sizeSp, lineSpacingLabel(lineStep)),
                        onClick = { popup = SettingsPopup.TEXT_SPACING },
                        leading = { IconTile(Symbols.FormatLineSpacing) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_app_text_size),
                        value = stringResource(R.string.settings_app_text_size_value, settings.appTextScalePercent),
                        onClick = { popup = SettingsPopup.APP_TEXT_SIZE },
                        leading = { IconTile(Symbols.FormatSize) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_autoscroll),
                        value = if (delaySec == 0) {
                            stringResource(
                                R.string.settings_autoscroll_value_no_delay,
                                AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                            )
                        } else {
                            stringResource(
                                R.string.settings_autoscroll_value_delay,
                                AutoScrollMath.formatDuration(settings.autoScrollDurationSec),
                                delaySec,
                            )
                        },
                        onClick = { popup = SettingsPopup.AUTO_SCROLL },
                        leading = { IconTile(Symbols.Schedule) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_show_hide),
                        onClick = { popup = SettingsPopup.SHOW_HIDE },
                        leading = { IconTile(Symbols.Visibility) },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_backup))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_backup_save),
                        onClick = { saveBackup.launch(BackupFiles.fileName()) },
                        leading = { IconTile(Symbols.DownloadFilled) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_backup_restore),
                        // Any file: a backup sent by chat or mail often arrives untyped.
                        onClick = { pickBackup.launch(arrayOf("*/*")) },
                        leading = { IconTile(Symbols.UploadFilled) },
                    )
                }

                GroupLabel(stringResource(R.string.settings_group_app))
                StyledCard {
                    SettingsRow(
                        title = stringResource(R.string.settings_app_icon),
                        onClick = { popup = SettingsPopup.APP_ICON },
                        leading = {
                            AppIconImage(
                                icon = appIcon,
                                shape = LocalAppStyle.current.shapes.settingsTile(),
                                modifier = Modifier.size(40.dp),
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_check_updates),
                        value = versionLabel,
                        onClick = { popup = SettingsPopup.UPDATES },
                        leading = { IconTile(Symbols.SystemUpdate) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_hymn_updates),
                        value = stringResource(R.string.settings_hymn_updates_value, settings.importedDataVersion),
                        onClick = { popup = SettingsPopup.HYMN_UPDATES },
                        leading = { IconTile(HymnUpdatesIcon) },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_about),
                        onClick = { popup = SettingsPopup.ABOUT },
                        leading = { IconTile(Symbols.Info) },
                    )
                }

                ResetRow(onClick = { popup = SettingsPopup.RESET })
            }
        }
        CollapsedTitleBar(
            text = stringResource(R.string.settings_title),
            visible = collapsed,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        backupNote?.let { (n, id) ->
            UndoSnackbar(
                message = backupNoteText(n),
                actionLabel = null,
                onAction = {},
                onTimeout = { backupNote = null },
                key = id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dock),
            )
        }
        resetUndo?.let { (snapshot, id) ->
            UndoSnackbar(
                message = stringResource(R.string.settings_reset_done),
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    container.write { store.restoreSettings(snapshot) }
                    resetUndo = null
                },
                onTimeout = { resetUndo = null },
                key = id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dock),
            )
        }
    }

    val dismiss = { popup = null }
    when (popup) {
        SettingsPopup.FONT -> FontSheet(
            selected = settings.fontPreset,
            onSelect = { preset -> container.write { store.setFontPreset(preset) } },
            onDismiss = dismiss,
        )
        SettingsPopup.TEXT_SPACING -> TextSpacingSheet(
            font = settings.fontPreset,
            sizeSp = sizeSp,
            lineStep = lineStep,
            showSolfa = settings.showSolfa,
            onSize = { sp -> container.write { store.setCustomTextSizeSp(sp) } },
            onLineStep = { step -> container.write { store.setLineHeightStep(step) } },
            onDismiss = dismiss,
        )
        SettingsPopup.APP_TEXT_SIZE -> AppTextSizeSheet(
            percent = settings.appTextScalePercent,
            onSelect = { percent -> container.write { store.setAppTextScalePercent(percent) } },
            onDismiss = dismiss,
        )
        SettingsPopup.AUTO_SCROLL -> AutoScrollSheet(
            durationSec = settings.autoScrollDurationSec,
            delaySec = delaySec,
            setlistAutoAdvance = settings.setlistAutoAdvance,
            onDuration = { sec -> container.write { store.setAutoScrollDurationSec(sec) } },
            onDelay = { sec -> container.write { store.setAutoScrollDelaySec(sec) } },
            onSetlistAutoAdvance = { on -> container.write { store.setSetlistAutoAdvance(on) } },
            onDismiss = dismiss,
        )
        SettingsPopup.SHOW_HIDE -> ShowHideSheet(
            settings = settings,
            onKeepScreenOn = { on -> container.write { store.setKeepScreenOn(on) } },
            onShowSolfa = { on -> container.write { store.setShowSolfa(on) } },
            onShowChords = { on -> container.write { store.setShowChords(on) } },
            onFullChorus = { on -> container.write { store.setRepeatChorusFull(on) } },
            onShowHymnOfDay = { on -> container.write { store.updateVariantOverrides { it.copy(showHymnOfDay = on) } } },
            onShowContinueCard = { on -> container.write { store.updateVariantOverrides { it.copy(showContinueCard = on) } } },
            onDismiss = dismiss,
        )
        SettingsPopup.APP_ICON -> AppIconSheet(
            chosen = appIcon,
            onSelect = { icon -> container.appIcon.choose(icon) },
            onDismiss = dismiss,
        )
        SettingsPopup.UPDATES -> AppUpdateSheet(
            updater = container.appUpdater,
            currentVersionName = versionName,
            onDismiss = dismiss,
        )
        SettingsPopup.HYMN_UPDATES -> HymnDataSheet(
            container = container,
            dataVersion = settings.importedDataVersion,
            onDismiss = dismiss,
        )
        SettingsPopup.ABOUT -> {
            val booksFlow = remember { container.repository.books() }
            val books by booksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            AboutSheet(
                appIcon = appIcon,
                books = books,
                versionLabel = versionLabel,
                dataVersion = settings.importedDataVersion,
                importError = container.importError,
                onOpenBook = { id ->
                    popup = null
                    onOpenBook(id)
                },
                onOpenLicences = { popup = SettingsPopup.LICENCES },
                onDismiss = dismiss,
            )
        }
        SettingsPopup.LICENCES -> LicencesSheet(
            onBackToAbout = { popup = SettingsPopup.ABOUT },
            onDismiss = dismiss,
        )
        SettingsPopup.RESET -> ResetDialog(
            onReset = {
                popup = null
                backupNote = null
                scope.launch { resetUndo = store.resetAllToDefaults() to System.nanoTime() }
            },
            onDismiss = dismiss,
        )
        null -> Unit
    }
    pendingRestore?.let { contents ->
        RestoreBackupDialog(
            counts = Backup.countsOf(contents),
            onRestore = {
                pendingRestore = null
                container.write {
                    val restored = runCatching { container.backup.restore(contents) }
                        .getOrElse { if (it is CancellationException) throw it else null }
                    note(restored?.let { BackupNote.Restored(it) } ?: BackupNote.RestoreFailed)
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }
}

/** What saving or restoring a backup file, or Sync with Google, said, shown in a snackbar. */
private sealed interface BackupNote {
    data class Message(val text: String) : BackupNote
    data object Saved : BackupNote
    data object SaveFailed : BackupNote
    data class Restored(val restored: Backup.Restored) : BackupNote
    data object RestoreFailed : BackupNote
    data object NotABackup : BackupNote
    data object TooNew : BackupNote
    data object TooLarge : BackupNote
    data object Unreadable : BackupNote
}

@Composable
private fun backupNoteText(note: BackupNote): String = when (note) {
    is BackupNote.Message -> note.text
    BackupNote.Saved -> stringResource(R.string.backup_saved)
    BackupNote.SaveFailed -> stringResource(R.string.backup_save_failed)
    BackupNote.RestoreFailed -> stringResource(R.string.backup_restore_failed)
    BackupNote.NotABackup -> stringResource(R.string.backup_not_a_backup)
    BackupNote.TooNew -> stringResource(R.string.backup_too_new)
    BackupNote.TooLarge -> stringResource(R.string.backup_too_large)
    BackupNote.Unreadable -> stringResource(R.string.backup_unreadable)
    is BackupNote.Restored -> {
        val r = note.restored
        when {
            !r.noRows -> stringResource(R.string.backup_restored, backupRowCounts(r))
            r.settings > 0 -> stringResource(R.string.backup_restored_settings)
            else -> stringResource(R.string.backup_restored_nothing)
        }
    }
}

/** "3 favourites, 1 collection, 1 setlist, 2 chord sheets": the lists that are not empty. */
@Composable
private fun backupRowCounts(r: Backup.Restored): String = buildList {
    if (r.favourites > 0) add(pluralStringResource(R.plurals.backup_favourites, r.favourites, r.favourites))
    if (r.collections > 0) add(pluralStringResource(R.plurals.backup_collections, r.collections, r.collections))
    if (r.setlists > 0) add(pluralStringResource(R.plurals.backup_setlists, r.setlists, r.setlists))
    if (r.chords > 0) add(pluralStringResource(R.plurals.backup_chords, r.chords, r.chords))
    if (r.history > 0) add(pluralStringResource(R.plurals.backup_history, r.history, r.history))
}.joinToString(", ")

/**
 * "Restore this backup?": what the file holds, that a restore only adds,
 * and — when it holds settings — that looks and reading become the
 * backup's. Cancel · Restore.
 */
@Composable
private fun RestoreBackupDialog(counts: Backup.Restored, onRestore: () -> Unit, onDismiss: () -> Unit) {
    val rows = backupRowCounts(counts)
    val settingsPart = stringResource(R.string.backup_holds_settings)
    val holds = listOfNotNull(rows.ifEmpty { null }, settingsPart.takeIf { counts.settings > 0 }).joinToString(", ")
    AppDialog(
        title = stringResource(R.string.backup_restore_title),
        body = stringResource(
            if (counts.settings > 0) R.string.backup_restore_body_settings else R.string.backup_restore_body,
            holds,
        ),
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.backup_restore_action),
        onConfirm = onRestore,
        onDismiss = onDismiss,
    )
}

/** A group label above a card ("APPEARANCE"): the spaced capitals role, muted. */
@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = AppType.caps,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 8.dp, top = 24.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

/** The 40 dp soft accent tile at the start of a row. */
@Composable
internal fun Tile(content: @Composable () -> Unit) {
    val shape = LocalAppStyle.current.shapes.settingsTile()
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
internal fun IconTile(icon: ImageVector) {
    Tile {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * One settings row: icon tile, title, an optional muted value and a
 * chevron when the row opens something; [trailing] replaces value and
 * chevron (the size pill).
 */
@Composable
internal fun SettingsRow(
    title: String,
    onClick: (() -> Unit)?,
    leading: @Composable () -> Unit,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 62.dp)
            .padding(start = 14.dp, end = if (onClick != null) 12.dp else 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(14.dp))
        SettingsRowText(title = title, value = value, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = LocalAppIcons.current.chevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * A row's title and value (see docs/DECISIONS.md), measured rather than squeezed: when
 * "title + 12 dp + value" fits the width they share one line, value at
 * the end; when not, the value moves under the title (14 sp) and the
 * title wraps at word breaks, so no word is ever cut in the middle
 * ("Auto-sc | roll") at a large font size.
 */
@Composable
private fun SettingsRowText(title: String, value: String?, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val titleStyle = AppType.rowTitle
    if (value == null) {
        Text(text = title, style = titleStyle, color = onSurface, modifier = modifier)
        return
    }
    val valueStyle = AppType.rowTitle
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val gap = with(density) { RowValueGap.roundToPx() }
        val titleWidth = remember(title, titleStyle, density) {
            measurer.measure(title, titleStyle, maxLines = 1, softWrap = false).size.width
        }
        val valueWidth = remember(value, valueStyle, density) {
            measurer.measure(value, valueStyle, maxLines = 1, softWrap = false).size.width
        }
        if (titleWidth + gap + valueWidth <= constraints.maxWidth) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, style = titleStyle, color = onSurface, maxLines = 1, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(RowValueGap))
                Text(text = value, style = valueStyle, color = muted, maxLines = 1)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = titleStyle, color = onSurface)
                Text(text = value, style = AppType.supporting, color = muted)
            }
        }
    }
}

private val RowValueGap = 12.dp

/** The Font row's "Aa": fixed like the other rows' icons, so it stays inside its tile at any font size. */
private val AaTileGlyphSize = 17.dp

/** A switch row; the whole row toggles, and TalkBack reads it as one switch. */
@Composable
internal fun ToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { on ->
                    haptics.toggle(on)
                    onCheckedChange(on)
                },
            )
            .heightIn(min = 62.dp)
            .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = AppType.rowTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        )
        AppSwitch(checked = checked)
    }
}

/** The hairline between rows, from the text start to the card's inner edge. */
@Composable
private fun RowDivider() {
    val style = LocalAppStyle.current
    HorizontalDivider(
        modifier = Modifier.padding(start = RowTextInset, end = 14.dp),
        thickness = style.panelDividerWidth(),
        color = style.panelDividerColor(),
    )
}

/**
 * "Reset to default" as a card row at the very bottom: a red icon tile
 * and the red title; no chevron, it opens a confirm that says what is
 * reset. It has the other rows' height, tile and title size, so it reads
 * as one of them (see docs/DESIGN.md).
 */
@Composable
private fun ResetRow(onClick: () -> Unit) {
    val danger = dangerColor()
    StyledCard(modifier = Modifier.padding(top = 28.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 62.dp)
                .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(LocalAppStyle.current.shapes.settingsTile())
                    .background(danger.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Symbols.RestartAlt,
                    contentDescription = null,
                    tint = danger,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.settings_reset),
                style = AppType.rowTitle,
                color = danger,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The Font sheet: every font, each name written in its own font; picking one saves and closes. */
@Composable
private fun FontSheet(
    selected: FontPreset,
    onSelect: (FontPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = styleCardShape(style)
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_font)), onDismiss = onDismiss) { close ->
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .clip(shape)
                .background(style.cardBg)
                .border(style.cardBorderWidth, style.cardBorder, shape)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            FontPreset.entries.forEachIndexed { index, preset ->
                val isSelected = preset == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = {
                                onSelect(preset)
                                close()
                            },
                        )
                        .heightIn(min = 54.dp)
                        .padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = preset.label,
                        fontFamily = fontFamilyFor(preset),
                        style = AppType.rowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(selected = isSelected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                }
                if (index < FontPreset.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        thickness = style.panelDividerWidth(),
                        color = style.panelDividerColor(),
                    )
                }
            }
        }
    }
}

/**
 * "Reset to default?" as a dialog (D-52): what goes back to default and
 * what stays, then Cancel · Reset (red). Reset comes with an Undo snackbar.
 */
@Composable
private fun ResetDialog(onReset: () -> Unit, onDismiss: () -> Unit) {
    AppDialog(
        title = stringResource(R.string.settings_reset_confirm_title),
        body = stringResource(R.string.settings_reset_confirm_body),
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.settings_reset_action),
        danger = true,
        onConfirm = onReset,
        onDismiss = onDismiss,
    )
}

/** Type any reader text size inside the allowed range. */
@Composable
internal fun CustomTextSizeDialog(
    initial: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val style = LocalAppStyle.current
    // The size starts selected, so the first digit typed replaces it: with
    // the cursor before "22" a digit made three and the field ignored it.
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val text = initial.toString()
        mutableStateOf(TextFieldValue(text, selection = TextRange(0, text.length)))
    }
    val parsed = ReadingFormat.parseTextSize(input.text, TextSizeRange)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AppDialog(
        title = stringResource(R.string.settings_custom_size_title),
        body = stringResource(R.string.settings_custom_size_body, TextSizeRange.first, TextSizeRange.last),
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.settings_apply),
        confirmEnabled = parsed != null,
        onConfirm = { parsed?.let(onApply) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { next -> if (ReadingFormat.acceptsTextSizeInput(next.text)) input = next },
            label = { Text(stringResource(R.string.settings_custom_size_label, TextSizeRange.first, TextSizeRange.last)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { parsed?.let(onApply) }),
            shape = styleCardShape(style, 14.dp),
            colors = appFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
        )
    }
}

/** A Theme thumbnail's Hymn of the Day stands for the app's, about this tall; its corners scale against it. */
private val ThumbnailHeroFullHeight = 80.dp

/** Theme: every style as a live preview card. Customize lives in Settings only. */
@Composable
fun UiStyleStudioScreen(
    container: AppContainer,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // What the last pick reset, while "Customizations reset · Undo" shows.
    var resetUndo by remember { mutableStateOf<PresetResetUndo?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .navigationBarsPadding(),
        ) {
            StudioTopBar(
                title = stringResource(R.string.settings_theme),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UiStyle.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { preset ->
                            UiStylePreviewCard(
                                preset = preset,
                                selected = settings.uiStyle == preset && settings.theme != ThemeChoice.DYNAMIC,
                                onClick = {
                                    scope.launch {
                                        val wasDynamic = settings.theme == ThemeChoice.DYNAMIC
                                        val undo = container.settingsStore.selectPresetStyle(preset)
                                        if (wasDynamic) {
                                            container.settingsStore.setTheme(ThemeChoice.SYSTEM)
                                        }
                                        if (undo != null) resetUndo = PresetResetUndo(undo, wasDynamic, System.nanoTime())
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        resetUndo?.let { pick ->
            UndoSnackbar(
                message = stringResource(R.string.theme_customizations_reset),
                actionLabel = stringResource(R.string.undo),
                onAction = {
                    scope.launch {
                        container.settingsStore.undoPresetPick(pick.undo)
                        if (pick.wasDynamic) container.settingsStore.setTheme(ThemeChoice.DYNAMIC)
                    }
                    resetUndo = null
                },
                onTimeout = { resetUndo = null },
                key = pick.id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
            )
        }
    }
}

/** A preset pick's Undo: what the store replaced, and whether the theme followed the wallpaper before. */
private class PresetResetUndo(val undo: PresetUndo, val wasDynamic: Boolean, val id: Long)

@Composable
private fun StudioTopBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StyledCircleIconButton(
            icon = Symbols.ArrowBack,
            contentDescription = stringResource(R.string.reader_back),
            onClick = onBack,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = AppType.title,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


@Composable
private fun UiStylePreviewCard(
    preset: UiStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = styleSpecFor(preset)
    val shape = styleCardShape(preview, 16.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = preview.canvasBg,
        border = BorderStroke(
            width = if (selected) 2.25.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else preview.cardBorder,
        ),
    ) {
        Box {
            // The theme's own backdrop, Hymn of the Day and two hymn rows,
            // drawn the way the app draws them, only smaller.
            AmbientStyleBackdrop(preview, Modifier.matchParentSize())
            Column(modifier = Modifier.padding(10.dp)) {
                val heroHeight = 20.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(styleCardShape(preview, miniRadius(preview.heroRadius, heroHeight, ThumbnailHeroFullHeight)))
                        .background(Brush.horizontalGradient(listOf(preview.heroStart, preview.heroEnd)))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(preview.heroTitle.copy(alpha = 0.85f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(preview.heroArrowBg),
                    )
                }
                Spacer(Modifier.height(6.dp))
                val rowHeight = 13.dp
                repeat(2) { index ->
                    val rowContent: @Composable RowScope.() -> Unit = {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(styleCardShape(preview, miniRadius(preview.badgeRadius, rowHeight)))
                                .background(preview.badgeBg.takeIf { it != Color.Transparent } ?: preview.badgeText),
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(preview.colors.onSurface.copy(alpha = 0.45f)),
                        )
                    }
                    if (preview.surfaceKind == SurfaceKind.EDITORIAL_FLAT) {
                        // Editorial rows have no card: a hairline between them.
                        if (index > 0) HorizontalDivider(thickness = preview.cardBorderWidth, color = preview.cardBorder)
                        Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically, content = rowContent)
                    } else {
                        MiniCard(preview, rowHeight, Modifier.fillMaxWidth(), content = rowContent)
                    }
                    Spacer(Modifier.height(3.dp))
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.label,
                            style = AppType.smallLabel,
                            color = preview.colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = preset.subtitle,
                            style = AppType.caption,
                            color = preview.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(preview.pillActiveBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Symbols.Check,
                                contentDescription = null,
                                tint = preview.pillActiveText,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
