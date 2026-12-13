package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.model.Setlist
import com.kukilabu.ui.share.LyricCardStyle
import com.kukilabu.ui.theme.LocalAppIcons

/** The four card colours the lyric card sheet offers, in swatch order. */
internal val LyricCardSwatches = listOf(
    LyricCardStyle.SPOTIFY_OCEAN,
    LyricCardStyle.MIDNIGHT,
    LyricCardStyle.SUNSET,
    LyricCardStyle.FOREST,
)

/** A labelled part of the hymn for the verse and lyric card sheets: "Verse 2" or "Chorus". */
internal data class LyricSection(val label: String, val lines: List<String>)

/**
 * The ⋮ › Add to setlist sheet: each setlist with its size and a ⊕,
 * then "+ New setlist", which opens a name field and Create in place.
 */
@Composable
internal fun AddToSetlistSheet(
    setlists: List<Setlist>,
    onAdd: (Setlist) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val icons = LocalAppIcons.current
    val primary = MaterialTheme.colorScheme.primary
    var naming by rememberSaveable { mutableStateOf(setlists.isEmpty()) }
    var name by rememberSaveable { mutableStateOf("") }
    ReaderSheet(title = stringResource(R.string.reader_add_to_setlist), onDismiss = onDismiss) { close ->
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            if (setlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.setlists_empty_title),
                    fontSize = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, top = 4.dp, bottom = 12.dp),
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    setlists.forEachIndexed { index, setlist ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                        val count = pluralStringResource(R.plurals.setlist_hymn_count, setlist.entryCount, setlist.entryCount)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button) { close { onAdd(setlist) } }
                                .padding(vertical = 10.dp)
                                .semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icons.setlists, contentDescription = null, tint = primary, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = setlist.name,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(text = count, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(
                                imageVector = Icons.Outlined.AddCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            if (naming) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.setlists_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) close { onCreate(name.trim()) } }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                SheetButton(
                    text = stringResource(R.string.setlists_create),
                    filled = true,
                    enabled = name.isNotBlank(),
                    onClick = { close { onCreate(name.trim()) } },
                )
            } else {
                SheetButton(
                    text = "+ " + stringResource(R.string.setlists_new),
                    filled = false,
                    onClick = { naming = true },
                )
            }
        }
    }
}

/**
 * The long-press sheet for one verse or the chorus: its lines, then
 * Lyric card · Share text · Copy for just that section.
 */
@Composable
internal fun VerseSheet(
    section: LyricSection,
    onLyricCard: () -> Unit,
    onShareText: () -> Unit,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val icons = LocalAppIcons.current
    ReaderSheet(title = section.label, onDismiss = onDismiss) { close ->
        Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, bottom = 20.dp)) {
            section.lines.forEach { line ->
                Text(
                    text = line,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(
                    icon = Icons.Rounded.Image,
                    label = stringResource(R.string.reader_lyric_card),
                    description = stringResource(R.string.reader_lyric_card),
                    onClick = { close(onLyricCard) },
                )
                ActionTile(
                    icon = icons.share,
                    label = stringResource(R.string.reader_share_text),
                    description = stringResource(R.string.reader_share_section),
                    onClick = { close(onShareText) },
                )
                ActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(R.string.reader_copy_short),
                    description = stringResource(R.string.reader_copy),
                    onClick = { close(onCopy) },
                )
            }
        }
    }
}

/**
 * The lyric card sheet: a live preview of the image, a chip per
 * section (Verse 1 · Chorus · Verse 2 …), four colours and Share image.
 */
@Composable
internal fun LyricCardSheet(
    number: Int,
    title: String,
    bookTitle: String?,
    sections: List<LyricSection>,
    initialSection: Int,
    onShare: (section: LyricSection, style: LyricCardStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    if (sections.isEmpty()) return
    var selected by rememberSaveable { mutableIntStateOf(initialSection.coerceIn(0, sections.lastIndex)) }
    var swatch by rememberSaveable { mutableIntStateOf(0) }
    val primary = MaterialTheme.colorScheme.primary
    val style = LyricCardSwatches[swatch]
    val section = sections[selected.coerceIn(0, sections.lastIndex)]
    ReaderSheet(title = stringResource(R.string.reader_lyric_card), onDismiss = onDismiss) { close ->
        Column(
            Modifier.fillMaxWidth().padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val cardShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .padding(horizontal = 56.dp)
                    .fillMaxWidth()
                    .shadow(14.dp, cardShape, ambientColor = Color(style.startColor), spotColor = Color(style.startColor))
                    .clip(cardShape)
                    .background(Brush.linearGradient(listOf(Color(style.startColor), Color(style.endColor))))
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .semantics(mergeDescendants = true) {},
            ) {
                section.lines.take(8).forEach { line ->
                    Text(
                        text = line,
                        fontSize = 16.5.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(style.textColor),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = buildString {
                        append("#").append(number).append(' ').append(title)
                        if (!bookTitle.isNullOrBlank()) append(" · ").append(bookTitle)
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(style.textColor).copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sections.forEachIndexed { index, part ->
                    val on = index == selected
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (on) {
                                    Brush.verticalGradient(listOf(primary.copy(alpha = 0.88f), primary))
                                } else {
                                    Brush.linearGradient(listOf(primary.copy(alpha = 0.10f), primary.copy(alpha = 0.10f)))
                                },
                            )
                            .selectable(selected = on, role = Role.RadioButton) { selected = index }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = part.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LyricCardSwatches.forEachIndexed { index, option ->
                    val on = index == swatch
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .then(if (on) Modifier.border(2.5.dp, primary, CircleShape) else Modifier)
                            .selectable(selected = on, role = Role.RadioButton) { swatch = index }
                            .semantics { contentDescription = option.label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(if (on) 36.dp else 40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(option.startColor), Color(option.endColor)))),
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.padding(horizontal = 20.dp)) {
                SheetButton(
                    text = stringResource(R.string.reader_share_image),
                    filled = true,
                    icon = LocalAppIcons.current.share,
                    onClick = { close { onShare(section, style) } },
                )
            }
        }
    }
}

/** A full-width sheet button: the accent gradient when [filled], a soft accent pill otherwise. */
@Composable
private fun SheetButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (filled) {
                    Brush.verticalGradient(listOf(primary.copy(alpha = 0.88f), primary))
                } else {
                    Brush.linearGradient(listOf(primary.copy(alpha = 0.12f), primary.copy(alpha = 0.12f)))
                },
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = text },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}
