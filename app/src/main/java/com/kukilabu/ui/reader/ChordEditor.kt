package com.kukilabu.ui.reader

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kukilabu.app.R
import com.kukilabu.domain.ChordPalette
import com.kukilabu.domain.ChordPro
import com.kukilabu.domain.ChordSheet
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
    chordColor: androidx.compose.ui.graphics.Color,
    onChange: (key: String, chords: ChordPro.Hymn) -> Unit,
    onDone: () -> Unit,
) {
    var chords by remember { mutableStateOf(initial) }
    var key by remember { mutableStateOf(initialKey) }
    var target by remember { mutableStateOf<ChordTarget?>(null) }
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
                EditorBar(onDone)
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
                        Text(
                            text = if (verse < 0) {
                                stringResource(R.string.reader_chorus)
                            } else {
                                stringResource(R.string.reader_verse, verse + 1)
                            }.uppercase() + " · " + stringResource(R.string.chords_key, key),
                            style = AppType.caps,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                onKey = { next ->
                    key = next
                    onChange(key, chords)
                },
                onChord = ::put,
                onDismiss = { target = null },
            )
        }
    }
}

/** The editor's top bar: "Editing chords" in an accent pill, with Done. */
@Composable
private fun EditorBar(onDone: () -> Unit) {
    val style = LocalAppStyle.current
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(style.pillActiveBg)
            .padding(start = 20.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.chords_editing),
            style = AppType.rowTitleStrong,
            color = style.pillActiveText,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClick = onDone)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.reader_setlist_done), style = AppType.button, color = style.pillActiveText, fontWeight = FontWeight.Bold)
        }
    }
}

/** One lyric line in the editor: each word a button with its chord (if any) above it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorLine(
    line: ChordPro.Line,
    text: LyricTextStyle,
    chordColor: androidx.compose.ui.graphics.Color,
    selected: ChordSheet.Word?,
    onWord: (ChordSheet.Word) -> Unit,
) {
    val words = remember(line.text) { ChordSheet.words(line.text) }
    val chordSize = text.fontSize * 0.72f
    val primary = MaterialTheme.colorScheme.primary
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        words.forEach { word ->
            val chord = ChordSheet.chordOver(line, word)
            val spoken = if (chord != null) {
                stringResource(R.string.chords_word_with, word.text, chord)
            } else {
                stringResource(R.string.chords_word_none, word.text)
            }
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (word == selected) primary.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(role = Role.Button) { onWord(word) }
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        role = Role.Button
                        onClick { onWord(word); true }
                    }
                    .padding(horizontal = 3.dp, vertical = 2.dp),
            ) {
                Text(
                    // A no-break space keeps the chord row's height over unchorded words.
                    text = chord ?: "\u00A0",
                    fontSize = chordSize,
                    lineHeight = chordSize * 1.15f,
                    fontWeight = FontWeight.Bold,
                    color = chordColor,
                    maxLines = 1,
                )
                Text(word.text, fontSize = text.fontSize, lineHeight = text.lineHeight, color = text.color, fontWeight = text.fontWeight)
            }
        }
    }
}

/**
 * The palette for one word: the key's seven chords, endings and a bass
 * note for the word's chord, the last chords used, and Remove. The key
 * chip changes the key the palette (and the sheet) is in.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChordPaletteSheet(
    target: ChordTarget,
    key: String,
    recent: List<String>,
    onKey: (String) -> Unit,
    onChord: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var bassFor by remember { mutableStateOf(false) }
    ReaderSheet(title = stringResource(R.string.chords_for_word, target.word.text), onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            KeyChip(key, onKey)
            PaletteLabel(stringResource(R.string.chords_in_key))
            PaletteRow(ChordPalette.inKey(key), selected = target.chord, onPick = onChord)
            PaletteLabel(stringResource(R.string.chords_add))
            val current = target.chord?.substringBefore(' ')
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChordPalette.endings.forEach { ending ->
                    PaletteChip(ending, enabled = current != null) { current?.let { ChordPalette.withEnding(it, ending) }?.let(onChord) }
                }
                PaletteChip(stringResource(R.string.chords_bass), selected = bassFor, enabled = current != null) { bassFor = !bassFor }
            }
            if (bassFor && current != null) {
                PaletteLabel(stringResource(R.string.chords_bass_note))
                PaletteRow(ChordPalette.scale(key).orEmpty(), selected = null) { bass -> onChord(ChordPalette.withBass(current, bass)) }
            }
            if (recent.isNotEmpty()) {
                PaletteLabel(stringResource(R.string.chords_recent))
                PaletteRow(recent, selected = target.chord, onPick = onChord)
            }
            if (target.chord != null) {
                Row(
                    modifier = Modifier
                        .padding(top = 16.dp)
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
        }
    }
}

/** "Key Bb" with a menu of the twenty-four keys. */
@Composable
private fun KeyChip(key: String, onKey: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        PaletteChip(
            label = stringResource(R.string.chords_key, key),
            description = stringResource(R.string.chords_change_key, key),
        ) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            CHORD_KEYS.forEach { k ->
                DropdownMenuItem(
                    text = { Text(k, fontWeight = if (k == key) FontWeight.Bold else FontWeight.Normal) },
                    onClick = {
                        open = false
                        onKey(k)
                    },
                )
            }
        }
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
private fun PaletteRow(chords: List<String>, selected: String?, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chords.forEach { chord -> PaletteChip(chord, selected = chord == selected) { onPick(chord) } }
    }
}

/** A palette button, 48 dp tall: soft accent tint, or the active pill colours when [selected]. */
@Composable
private fun PaletteChip(
    label: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    description: String = label,
    onClick: () -> Unit,
) {
    val style = LocalAppStyle.current
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) style.pillActiveBg else MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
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
