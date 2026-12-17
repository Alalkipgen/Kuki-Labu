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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPalette
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.Symbols

/** The keys the palette's key menu offers: the twelve major keys, then the twelve minor ones. */
internal val CHORD_KEYS = listOf("C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B") +
    listOf("Cm", "C#m", "Dm", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "Bbm", "Bm")

/** How many chords the palette's Recent row keeps. */
private const val RECENT_MAX = 4

/** The word a tap chose: where its line is (verse, or −1 for the chorus) and the word itself. */
private data class ChordTarget(val verse: Int, val line: Int, val word: ChordSheet.Word, val chord: String?)

/**
 * Writing chords over a hymn (DESIGN.md, chords): a full-screen page of
 * its verses and chorus where every word is a button; a tap opens the
 * palette for that word. Each change goes to [onChange] at once, so Done
 * (and Back) only close.
 */
@Composable
internal fun ChordEditor(
    initial: ChordPro.Hymn,
    initialKey: String,
    text: LyricTextStyle,
    chordColor: Color,
    onChange: (key: String, chords: ChordPro.Hymn) -> Unit,
    onDone: () -> Unit,
) {
    var chords by remember { mutableStateOf(initial) }
    var key by remember { mutableStateOf(initialKey) }
    var target by remember { mutableStateOf<ChordTarget?>(null) }
    var choosingKey by remember { mutableStateOf(false) }
    val recent = remember { mutableStateListOf<String>() }
    fun put(chord: String?) {
        val t = target ?: return
        chords = ChordSheet.withChord(chords, t.verse, t.line, t.word, chord)
        if (chord != null) {
            recent.remove(chord)
            recent.add(0, chord)
            while (recent.size > RECENT_MAX) recent.removeAt(recent.lastIndex)
        }
        onChange(key, chords)
        target = null
    }
    Dialog(
        onDismissRequest = onDone,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = LocalAppStyle.current.canvasBg) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                EditorBar(key, onKey = { choosingKey = true }, onDone = onDone)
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
                        // The key is named once, in the bar; a stanza is only labelled.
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
                        lines.forEachIndexed { lineIndex, line ->
                            EditorLine(line, text, chordColor, selected = target?.takeIf { it.verse == verse && it.line == lineIndex }?.word) { word ->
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
                onKey = { choosingKey = true },
                onChord = ::put,
                onDismiss = { target = null },
            )
        }
        if (choosingKey) {
            KeySheet(
                key = key,
                onKey = { next ->
                    key = next
                    onChange(key, chords)
                },
                onDismiss = { choosingKey = false },
            )
        }
    }
}

/** The editor's top bar: "Editing chords" in an accent pill, the hymn's Key chip, and Done. */
@Composable
private fun EditorBar(key: String, onKey: () -> Unit, onDone: () -> Unit) {
    val style = LocalAppStyle.current
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The pill keeps its own width; a narrow phone or a large font gives it two lines.
        Box(Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(style.pillActiveBg)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.chords_editing),
                    style = AppType.button,
                    fontWeight = FontWeight.Bold,
                    color = style.pillActiveText,
                    maxLines = 2,
                )
            }
        }
        KeyChip(key, solid = false, onClick = onKey)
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
    onWord: (ChordSheet.Word) -> Unit,
) {
    val words = remember(line.text) { ChordSheet.words(line.text) }
    val chordSize = text.fontSize * 0.72f
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        words.forEach { word ->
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
        }
    }
}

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
 * The palette for one word: the word with its chord and the hymn's Key
 * chip, the key's seven chords with their numerals and None, endings
 * and a bass note for the word's chord, the last chords used, and Remove.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordPaletteSheet(
    target: ChordTarget,
    key: String,
    recent: List<String>,
    chordColor: Color,
    onKey: () -> Unit,
    onChord: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var bassFor by remember { mutableStateOf(false) }
    ReaderSheet(title = stringResource(R.string.chords_for_word, target.word.text), onDismiss = onDismiss) {
        // Scrolls on a short screen, so Remove and Recent stay in reach.
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            WordPreview(target, chordColor, key, onKey)
            PaletteLabel(stringResource(R.string.chords_in_key))
            ChordGrid(ChordPalette.inKey(key), ChordPalette.numerals(key), selected = target.chord, columns = 4, onPick = onChord, onNone = { onChord(null) })
            val current = target.chord?.substringBefore(' ')
            PaletteLabel(current?.let { stringResource(R.string.chords_add_to, it) } ?: stringResource(R.string.chords_add))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChordPalette.endings.forEach { ending ->
                    PaletteChip(ending, enabled = current != null) { current?.let { ChordPalette.withEnding(it, ending) }?.let(onChord) }
                }
                PaletteChip(stringResource(R.string.chords_bass), selected = bassFor, enabled = current != null, outlined = true) { bassFor = !bassFor }
            }
            if (bassFor && current != null) {
                PaletteLabel(stringResource(R.string.chords_bass_note))
                PaletteRow(ChordPalette.scale(key).orEmpty(), selected = null) { bass -> onChord(ChordPalette.withBass(current, bass)) }
            }
            if (recent.isNotEmpty()) {
                PaletteLabel(stringResource(R.string.chords_recent))
                PaletteRow(recent, selected = target.chord, outlined = true, onPick = onChord)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (target.chord != null) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(role = Role.Button) { onChord(null) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Symbols.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.chords_remove), style = AppType.button, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.chords_tap_saves),
                    style = AppType.supporting,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }
}

/** The word being given a chord, with its chord over it, beside the hymn's Key chip. */
@Composable
private fun WordPreview(target: ChordTarget, chordColor: Color, key: String, onKey: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).clearAndSetSemantics {}) {
            Text(
                text = target.chord ?: "+",
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (target.chord != null) chordColor else chordColor.copy(alpha = 0.28f),
                maxLines = 1,
            )
            Text(target.word.text, fontSize = 20.sp, lineHeight = 25.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        KeyChip(key, solid = true, onClick = onKey)
    }
}

/** "Key G ▾": opens the Key sheet. Solid in the palette, a soft tint in the editor's bar. */
@Composable
private fun KeyChip(key: String, solid: Boolean, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    val ink = if (solid) style.pillActiveText else primary
    val name = ChordPalette.display(key)
    val description = stringResource(R.string.chords_change_key, name)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (solid) style.pillActiveBg else primary.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            }
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.chords_key, name), style = AppType.button, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        Icon(Symbols.ArrowDropDown, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
    }
}

/**
 * The Key sheet: Major or Minor, the twelve keys of that kind in a 4 × 3
 * grid with their sharps or flats, and the chords of the hymn's key. A
 * tap on a key sets it and closes the sheet.
 */
@Composable
private fun KeySheet(key: String, onKey: (String) -> Unit, onDismiss: () -> Unit) {
    var minor by remember { mutableStateOf(key.endsWith("m")) }
    ReaderSheet(title = stringResource(R.string.chords_key_title), onDismiss = onDismiss) { close ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            StyledSegmentedTrack(
                options = listOf(false, true),
                selected = minor,
                labelOf = { stringResource(if (it) R.string.chords_minor else R.string.chords_major) },
                onSelect = { minor = it },
                large = true,
            )
            Spacer(Modifier.height(12.dp))
            val keys = if (minor) CHORD_KEYS.drop(12) else CHORD_KEYS.take(12)
            keys.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { k ->
                        KeyCell(k, selected = k == key, modifier = Modifier.weight(1f)) {
                            onKey(k)
                            close {}
                        }
                    }
                }
            }
            PaletteLabel(stringResource(R.string.chords_in_named_key, ChordPalette.display(key)))
            ChordGrid(ChordPalette.inKey(key).take(6), ChordPalette.numerals(key), selected = null, columns = 6, compact = true)
        }
    }
}

/** One key in the Key sheet: its name and, under it, its sharps or flats (– for none). */
@Composable
private fun KeyCell(key: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val style = LocalAppStyle.current
    val signature = ChordPalette.signature(key)
    val name = ChordPalette.display(key)
    val minor = key.endsWith("m")
    val description = stringResource(
        if (minor) R.string.chords_key_minor else R.string.chords_key_major,
        ChordPalette.display(key.removeSuffix("m")),
    )
    val ink = if (selected) style.pillActiveText else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) style.pillActiveBg else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (selected) style.pillActiveBg else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
                onClick { onClick(); true }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(name, style = AppType.button, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = ink, maxLines = 1)
        Text(
            text = when {
                signature > 0 -> "$signature♯"
                signature < 0 -> "${-signature}♭"
                else -> "–"
            },
            style = AppType.supporting,
            fontSize = 10.5.sp,
            color = ink.copy(alpha = 0.7f),
            maxLines = 1,
        )
    }
}

/**
 * The key's chords in a grid of [columns], each with its Roman numeral;
 * [onNone] adds a None cell that clears the word's chord. Without
 * [onPick] the cells only show the chords (the Key sheet's preview).
 */
@Composable
private fun ChordGrid(
    chords: List<String>,
    numerals: List<String>,
    selected: String?,
    columns: Int,
    compact: Boolean = false,
    onPick: ((String) -> Unit)? = null,
    onNone: (() -> Unit)? = null,
) {
    // null is the None cell, after the chords.
    val cells: List<Pair<String, String>?> = chords.mapIndexed { i, c -> c to numerals.getOrElse(i) { "" } } +
        if (onNone != null) listOf(null) else emptyList()
    cells.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
            row.forEach { cell ->
                if (cell == null) {
                    NoneCell(Modifier.weight(1f)) { onNone?.invoke() }
                } else {
                    ChordCell(cell.first, cell.second, cell.first == selected, compact, Modifier.weight(1f), onPick?.let { pick -> { pick(cell.first) } })
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ChordCell(chord: String, numeral: String, selected: Boolean, compact: Boolean, modifier: Modifier, onClick: (() -> Unit)?) {
    val style = LocalAppStyle.current
    val ink = if (selected) style.pillActiveText else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .heightIn(min = if (compact) 44.dp else 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) style.pillActiveBg else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(role = Role.Button, onClick = onClick)
                        .clearAndSetSemantics {
                            contentDescription = chord
                            role = Role.Button
                            this.selected = selected
                            onClick { onClick(); true }
                        }
                } else {
                    Modifier.clearAndSetSemantics { contentDescription = chord }
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(chord, style = AppType.button, fontWeight = FontWeight.Bold, fontSize = if (compact) 14.sp else 16.sp, color = ink, maxLines = 1)
        Text(numeral, style = AppType.supporting, fontSize = 10.5.sp, color = ink.copy(alpha = 0.7f), maxLines = 1)
    }
}

/** The grid's None cell: a dashed outline; it clears the word's chord. */
@Composable
private fun NoneCell(modifier: Modifier, onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.outline
    val label = stringResource(R.string.chords_none)
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val stroke = 1.25.dp.toPx()
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick { onClick(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
    val shape = RoundedCornerShape(24.dp)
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
