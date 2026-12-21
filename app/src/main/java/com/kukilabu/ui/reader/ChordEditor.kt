package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPalette
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.ui.components.ActionPill
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.StyledCard
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.dangerColor
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.DialogAtAppTextSize
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.shapes
import androidx.compose.ui.platform.LocalDensity
import com.kukilabu.domain.RepeatMarks

/** The keys the palette offers: the twelve major keys, then the twelve minor ones from A minor. */
internal val CHORD_KEYS = listOf("C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B") +
    listOf("Am", "Bbm", "Bm", "Cm", "C#m", "Dm", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m")

/** The editor bar's Delete, for tests: the confirmation dialog has a Delete of its own. */
internal const val CHORD_DELETE_TEST_TAG = "chord-editor-delete"

/** How many chords the palette's Recent row keeps. */
private const val RECENT_MAX = 4

/** The word a tap chose: where its line is (verse, or −1 for the chorus) and the word itself. */
private data class ChordTarget(val verse: Int, val line: Int, val word: ChordSheet.Word, val chord: String?)

/**
 * Writing chords over a hymn (DESIGN.md, chords): a full-screen page of
 * its verses and chorus where every word is a button; a tap opens the
 * chord sheet for that word, and its OK hands the chord (and the key it
 * was picked in) to [onChange] at once, so Done (and Back) only close.
 * Delete, in the bar, removes every chord the reader added to the hymn
 * after a confirmation ([onDeleteAll]); it is grey while the hymn has
 * none of the reader's own ([hasOwnChords]). [bookHasChords] says the
 * book's chords show again afterwards. [initialKey] is null when no key
 * is known: the sheet then starts at Major / Minor.
 */
@Composable
internal fun ChordEditor(
    initial: ChordPro.Hymn,
    initialKey: String?,
    hasOwnChords: Boolean,
    bookHasChords: Boolean,
    text: LyricTextStyle,
    chordColor: Color,
    onChange: (key: String?, chords: ChordPro.Hymn) -> Unit,
    onDeleteAll: () -> Unit,
    onDone: () -> Unit,
) {
    var chords by remember { mutableStateOf(initial) }
    var key by remember { mutableStateOf(initialKey) }
    var target by remember { mutableStateOf<ChordTarget?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<String>() }
    fun apply(t: ChordTarget, chord: String?, newKey: String?) {
        chords = ChordSheet.withChord(chords, t.verse, t.line, t.word, chord)
        if (newKey != null) key = newKey
        if (chord != null) {
            recent.remove(chord)
            recent.add(0, chord)
            while (recent.size > RECENT_MAX) recent.removeAt(recent.lastIndex)
        }
        onChange(key, chords)
    }
    // A window of its own: App text size applies again inside it.
    DialogAtAppTextSize(
        onDismissRequest = onDone,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = LocalAppStyle.current.canvasBg) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                EditorBar(canDelete = hasOwnChords, onDelete = { confirmDelete = true }, onDone = onDone)
                Text(
                    text = stringResource(R.string.chords_editor_hint),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                val stanzas = chords.verses.mapIndexed { i, lines -> i to lines } + listOfNotNull(chords.chorus?.let { -1 to it })
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                ) {
                    itemsIndexed(stanzas, key = { _, (verse, _) -> verse }) { _, (verse, lines) ->
                        // The key is chosen in the chord sheet; a stanza is only labelled.
                        Text(
                            text = if (verse < 0) {
                                stringResource(R.string.reader_chorus)
                            } else {
                                stringResource(R.string.reader_verse, verse + 1)
                            }.uppercase(),
                            style = AppType.caps,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                        )
                        val groupParts = remember(lines) { RepeatMarks.groupParts(lines.map { it.text }) }
                        lines.forEachIndexed { lineIndex, line ->
                            EditorLine(
                                line,
                                text,
                                chordColor,
                                selected = target?.takeIf { it.verse == verse && it.line == lineIndex }?.word,
                                groupPart = groupParts[lineIndex],
                            ) { word ->
                                target = ChordTarget(verse, lineIndex, word, ChordSheet.chordOver(line, word))
                            }
                        }
                    }
                }
            }
        }
        target?.let { t ->
            ChordPaletteSheet(
                target = t,
                key = key,
                recent = recent,
                chordColor = chordColor,
                onApply = { chord, newKey -> apply(t, chord, newKey) },
                onDismiss = { target = null },
            )
        }
        if (confirmDelete) {
            AppDialog(
                title = stringResource(R.string.chords_delete_title),
                body = stringResource(if (bookHasChords) R.string.chords_delete_body_book else R.string.chords_delete_body),
                dismissLabel = stringResource(R.string.jump_cancel),
                confirmLabel = stringResource(R.string.chords_delete),
                danger = true,
                onConfirm = {
                    confirmDelete = false
                    onDeleteAll()
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}

/**
 * Asked before the chord editor opens on a hymn whose words changed since
 * the reader's own chords were saved (D-201): those chords are hidden but
 * kept. Share old chords sends them as they were saved, in a .cho file;
 * Replace (red) opens the editor, whose first chord replaces them; Cancel
 * keeps them and opens nothing.
 */
@Composable
internal fun ChordsOutOfDateDialog(onShareOld: () -> Unit, onReplace: () -> Unit, onDismiss: () -> Unit) {
    AppDialog(
        title = stringResource(R.string.chords_out_of_date_title),
        body = stringResource(R.string.chords_out_of_date_body),
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.chords_out_of_date_replace),
        danger = true,
        onConfirm = onReplace,
        onDismiss = onDismiss,
    ) {
        ActionPill(
            text = stringResource(R.string.chords_out_of_date_share),
            onClick = onShareOld,
            icon = LocalAppIcons.current.share,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2,
        )
    }
}

/**
 * The editor's top bar: Delete (every chord the reader added to this
 * hymn; a soft red pill, grey while there are none) and Done.
 */
@Composable
private fun EditorBar(canDelete: Boolean, onDelete: () -> Unit, onDone: () -> Unit) {
    val style = LocalAppStyle.current
    val red = dangerColor()
    val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val shape = style.shapes.chip()
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(if (canDelete) red.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .then(if (canDelete) Modifier.border(1.dp, red.copy(alpha = 0.28f), shape) else Modifier)
                .clickable(enabled = canDelete, role = Role.Button, onClick = onDelete)
                .testTag(CHORD_DELETE_TEST_TAG)
                .padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Symbols.Delete, contentDescription = null, tint = if (canDelete) red else muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.chords_delete),
                style = AppType.button,
                fontWeight = FontWeight.Bold,
                color = if (canDelete) red else muted,
                maxLines = 1,
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(role = Role.Button, onClick = onDone)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.reader_setlist_done), style = AppType.button, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * One lyric line in the editor: each word a button with its chord above
 * it. A word without a chord shows a faint "+" over a dotted underline,
 * so every place a chord can go is visible; the chosen word is a solid
 * accent pill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorLine(
    line: ChordPro.Line,
    text: LyricTextStyle,
    chordColor: Color,
    selected: ChordSheet.Word?,
    groupPart: RepeatMarks.GroupPart,
    onWord: (ChordSheet.Word) -> Unit,
) {
    val words = remember(line.text) { ChordSheet.words(line.text) }
    val chordSize = text.fontSize * 0.72f
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val repeatWords = rememberRepeatWords()
    val badgeWidth = with(LocalDensity.current) { (text.fontSize * REPEAT_BADGE_WIDTH).toDp() }
    val badgeHeight = with(LocalDensity.current) { (text.fontSize * REPEAT_BADGE_HEIGHT).toDp() }
    // The repeat marks between a word and the next ("Amen (2)", "kihetna.} (2)") as ×n pills, no chord over them (D-202).
    val marksAfter = remember(line.text, words) {
        words.mapIndexed { i, word ->
            val until = words.getOrNull(i + 1)?.at ?: line.text.length
            EDITOR_MARK.findAll(line.text.substring(word.at + word.text.length, until)).map { it.groupValues[1].toInt() }.toList()
        }
    }
    FlowRow(Modifier.fillMaxWidth().repeatGroupBar(groupPart, chordColor).padding(vertical = 2.dp)) {
        words.forEachIndexed { i, word ->
            val chord = ChordSheet.chordOver(line, word)
            val spoken = if (chord != null) {
                stringResource(R.string.chords_word_with, word.text, chord)
            } else {
                stringResource(R.string.chords_word_none, word.text)
            }
            val chosen = word == selected
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (chosen) primary else Color.Transparent)
                    .clickable(role = Role.Button) { onWord(word) }
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        role = Role.Button
                        onClick { onWord(word); true }
                    }
                    .padding(horizontal = 3.dp, vertical = 2.dp),
            ) {
                Text(
                    text = chord ?: "+",
                    fontSize = chordSize,
                    lineHeight = 1.15.em,
                    fontWeight = if (chord != null) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        chosen -> onPrimary
                        chord != null -> chordColor
                        else -> chordColor.copy(alpha = 0.28f)
                    },
                    maxLines = 1,
                )
                Text(
                    text = word.text,
                    fontSize = text.fontSize,
                    lineHeight = 1.25.em,
                    color = if (chosen) onPrimary else text.color,
                    fontWeight = text.fontWeight,
                    modifier = if (chosen) Modifier else Modifier.dottedUnderline(primary.copy(alpha = 0.35f)),
                )
            }
            marksAfter[i].forEach { n ->
                val spokenMark = repeatWords.times(n)
                Column(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .clearAndSetSemantics { contentDescription = spokenMark },
                ) {
                    Text(text = "\u00A0", fontSize = chordSize, lineHeight = 1.15.em, maxLines = 1)
                    Box(Modifier.height(with(LocalDensity.current) { (text.fontSize * 1.25f).toDp() }), contentAlignment = Alignment.Center) {
                        RepeatBadge(repeatWords.badge(n), text.fontSize, chordColor, Modifier.size(badgeWidth, badgeHeight))
                    }
                }
            }
        }
    }
}

/** A repeat mark between two words of a line: "(2)" in " (2) ", "} (2)". */
private val EDITOR_MARK = Regex("""\(([2-9])\)""")

/** A 1.5 dp dotted line under the word: a place a chord can go. */
private fun Modifier.dottedUnderline(color: Color): Modifier = drawBehind {
    val stroke = 1.5.dp.toPx()
    val y = size.height - stroke / 2
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = stroke,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke, stroke * 1.5f)),
    )
}

/**
 * The chord sheet for one word (DESIGN.md, chords). Nothing is saved
 * until OK: the word with the chord picked so far over it; Major / Minor
 * (the big segmented track, Bar or Pills as Customize sets it); the
 * twelve keys of that kind; the key's chords with their numerals and
 * None; once a chord is picked, its endings and a bass note; the last
 * chords used. A known key is picked already, so a word opens at "In
 * this key"; without one the sheet starts at Major / Minor and OK stays
 * grey until a key is picked. A key alone means its I chord. The ×, a
 * swipe down or Back cancel; Remove clears the word's chord and closes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordPaletteSheet(
    target: ChordTarget,
    key: String?,
    recent: List<String>,
    chordColor: Color,
    onApply: (chord: String?, key: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var minor by remember { mutableStateOf(key?.endsWith("m")) }
    var draftKey by remember { mutableStateOf(key) }
    var base by remember { mutableStateOf(target.chord) }
    var ending by remember { mutableStateOf<String?>(null) }
    var bass by remember { mutableStateOf<String?>(null) }
    var none by remember { mutableStateOf(false) }
    var bassOpen by remember { mutableStateOf(false) }
    fun clearChord() {
        base = null
        ending = null
        bass = null
        none = false
        bassOpen = false
    }
    val chord: String? = when {
        none -> null
        base != null -> base?.let { b ->
            val withEnding = ending?.let { ChordPalette.withEnding(b, it) } ?: b
            bass?.let { ChordPalette.withBass(withEnding, it) } ?: withEnding
        }
        else -> draftKey?.let(ChordPalette::tonic)
    }
    ReaderSheet(title = stringResource(R.string.chords_for_word, target.word.text), onDismiss = onDismiss) { close ->
        // Scrolls on a short screen; Remove and OK stay in reach under it.
        Column(
            Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp),
        ) {
            WordPreview(target.word.text, chord, chordColor)
            Spacer(Modifier.height(14.dp))
            StyledSegmentedTrack(
                options = listOf(false, true),
                selected = minor,
                labelOf = { stringResource(if (it == true) R.string.chords_minor else R.string.chords_major) },
                onSelect = { picked ->
                    if (picked != minor) {
                        minor = picked
                        if (draftKey?.endsWith("m") != picked) {
                            draftKey = null
                            clearChord()
                        }
                    }
                },
                sheet = true,
            )
            val mode = minor
            if (mode == null) {
                Row(Modifier.padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Symbols.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chords_pick_mode), style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                PaletteLabel(stringResource(R.string.chords_key_title))
                val keys = if (mode) CHORD_KEYS.drop(12) else CHORD_KEYS.take(12)
                keys.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { k ->
                            KeyCell(k, selected = k == draftKey, modifier = Modifier.weight(1f)) {
                                if (k != draftKey) {
                                    draftKey = k
                                    clearChord()
                                }
                            }
                        }
                    }
                }
            }
            val inKey = draftKey
            if (inKey != null) {
                PaletteLabel(stringResource(R.string.chords_in_key))
                ChordGrid(
                    chords = ChordPalette.inKey(inKey),
                    numerals = ChordPalette.numerals(inKey),
                    selected = base.takeIf { !none },
                    noneSelected = none,
                    columns = 4,
                    onPick = { picked ->
                        clearChord()
                        base = picked
                    },
                    onNone = {
                        clearChord()
                        none = true
                    },
                )
            }
            val picked = base
            if (picked != null && !none) {
                PaletteLabel(stringResource(R.string.chords_add_to, ChordPalette.display(picked)))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChordPalette.endings.forEach { e ->
                        PaletteChip(e, selected = ending == e) { ending = if (ending == e) null else e }
                    }
                    if (inKey != null) {
                        PaletteChip(stringResource(R.string.chords_bass), selected = bassOpen || bass != null, outlined = true) { bassOpen = !bassOpen }
                    }
                }
                if (bassOpen && inKey != null) {
                    PaletteLabel(stringResource(R.string.chords_bass_note))
                    PaletteRow(ChordPalette.scale(inKey).orEmpty(), selected = bass) { note -> bass = if (bass == note) null else note }
                }
            }
            if (recent.isNotEmpty()) {
                PaletteLabel(stringResource(R.string.chords_recent))
                PaletteRow(recent, selected = base.takeIf { ending == null && bass == null && !none }, outlined = true) { r ->
                    clearChord()
                    base = r
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (target.chord != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(LocalAppStyle.current.shapes.chip())
                        .clickable(role = Role.Button) { close { onApply(null, null) } }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Symbols.Delete, contentDescription = null, tint = dangerColor(), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.chords_remove), style = AppType.button, color = dangerColor())
                }
            }
            Spacer(Modifier.weight(1f))
            OkButton(enabled = draftKey != null) { close { onApply(chord, draftKey) } }
        }
    }
}

/** The word in a card, with the chord picked so far over it (a faint "+" while there is none). */
@Composable
private fun WordPreview(word: String, chord: String?, chordColor: Color) {
    StyledCard {
        Column(
            Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clearAndSetSemantics {},
        ) {
            Text(
                text = chord ?: "+",
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (chord != null) chordColor else chordColor.copy(alpha = 0.28f),
                maxLines = 1,
            )
            Text(word, fontSize = 22.sp, lineHeight = 27.sp, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** OK at the sheet's end: the accent pill, or grey and still while no key is picked. */
@Composable
private fun OkButton(enabled: Boolean, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val shape = style.shapes.chip()
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 104.dp)
            .clip(shape)
            .background(if (enabled) style.pillActiveBg else onSurface.copy(alpha = 0.10f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.chords_ok),
            style = AppType.button,
            fontWeight = FontWeight.Bold,
            color = if (enabled) style.pillActiveText else onSurface.copy(alpha = 0.38f),
            maxLines = 1,
        )
    }
}

/** One key in the sheet's 2 × 6 grid: its name; TalkBack hears "G major". */
@Composable
private fun KeyCell(key: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val minor = key.endsWith("m")
    val description = stringResource(
        if (minor) R.string.chords_key_minor else R.string.chords_key_major,
        ChordPalette.display(key.removeSuffix("m")),
    )
    val shape = style.shapes.key(12.dp)
    val ink = if (selected) style.pillActiveText else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) style.pillActiveBg else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) style.pillActiveBg else MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(ChordPalette.display(key), style = AppType.button, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
    }
}

/**
 * The key's chords in a grid of [columns], each with its Roman numeral,
 * then a None cell: no chord over the word.
 */
@Composable
private fun ChordGrid(
    chords: List<String>,
    numerals: List<String>,
    selected: String?,
    noneSelected: Boolean,
    columns: Int,
    onPick: (String) -> Unit,
    onNone: () -> Unit,
) {
    // null is the None cell, after the chords.
    val cells: List<Pair<String, String>?> = chords.mapIndexed { i, c -> c to numerals.getOrElse(i) { "" } } + listOf(null)
    cells.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { cell ->
                if (cell == null) {
                    NoneCell(noneSelected, Modifier.weight(1f), onNone)
                } else {
                    ChordCell(cell.first, cell.second, cell.first == selected, Modifier.weight(1f)) { onPick(cell.first) }
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ChordCell(chord: String, numeral: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val ink = if (selected) style.pillActiveText else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(style.shapes.key(14.dp))
            .background(if (selected) style.pillActiveBg else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = chord
                role = Role.Button
                this.selected = selected
                onClick { onClick(); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(chord, style = AppType.button, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ink, maxLines = 1)
        Text(numeral, style = AppType.supporting, fontSize = 10.5.sp, color = ink.copy(alpha = 0.7f), maxLines = 1)
    }
}

/** The grid's None cell: a dashed outline, the accent's when picked; no chord over the word. */
@Composable
private fun NoneCell(selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val outline = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val label = stringResource(R.string.chords_none)
    val radius = style.shapes.keyRadius(14.dp)
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(style.shapes.key(14.dp))
            .drawBehind {
                val stroke = (if (selected) 2.dp else 1.25.dp).toPx()
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                this.selected = selected
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AppType.supporting,
            fontWeight = if (selected) FontWeight.Bold else null,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun PaletteLabel(text: String) {
    Text(
        text = text,
        style = AppType.supporting,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteRow(chords: List<String>, selected: String?, outlined: Boolean = false, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chords.forEach { chord -> PaletteChip(chord, selected = chord == selected, outlined = outlined) { onPick(chord) } }
    }
}

/** A palette chip, 48 dp tall: a soft accent tint (or an outline), the active pill colours when [selected]. */
@Composable
private fun PaletteChip(
    label: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    outlined: Boolean = false,
    description: String = label,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    val shape = style.shapes.chip()
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(shape)
            .background(
                when {
                    selected -> style.pillActiveBg
                    outlined -> MaterialTheme.colorScheme.surface
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                },
            )
            .then(if (outlined && !selected) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
                if (enabled) onClick { onClick(); true } else disabled()
            }
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = AppType.button,
            color = if (selected) style.pillActiveText else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
