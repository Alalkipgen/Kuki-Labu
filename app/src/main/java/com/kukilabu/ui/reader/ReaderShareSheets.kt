package com.kukilabu.ui.reader

import androidx.compose.foundation.Image
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.domain.model.FavouriteCollection
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.domain.model.Setlist
import com.kukilabu.ui.components.FitRow
import com.kukilabu.ui.components.appFieldColors
import com.kukilabu.ui.share.LyricCardAspect
import com.kukilabu.ui.share.LyricCardLayout
import com.kukilabu.ui.share.LyricCardRenderer
import com.kukilabu.ui.share.LyricCardStyle
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.disabledContent
import com.kukilabu.ui.theme.disabledFill
import com.kukilabu.ui.theme.LocalAppIcons
import com.kukilabu.ui.theme.Symbols
import kotlin.math.absoluteValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kukilabu.domain.RepeatMarks

/**
 * A labelled part of the hymn for the verse and lyric card sheets:
 * "Verse 2" or "Chorus". [short] is what its lyric card chip shows
 * while another part is chosen ("2"; the chorus keeps its name).
 */
internal data class LyricSection(val label: String, val lines: List<String>, val short: String = label) {
    /** The chip's text: the whole label once chosen, else the short one. */
    fun chipText(chosen: Boolean): String = if (chosen) label else short
}

/**
 * The ⋮ › Add to setlist sheet: each setlist with its size and a ⊕ — or
 * ✓ Added, not tappable, when the hymn is already in it ([memberOf]) —
 * then "+ New setlist", which opens a name field and Create in place.
 */
@Composable
internal fun AddToSetlistSheet(
    setlists: List<Setlist>,
    onAdd: (Setlist) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
    memberOf: Set<Long> = emptySet(),
) {
    val icons = LocalAppIcons.current
    val primary = MaterialTheme.colorScheme.primary
    var naming by rememberSaveable { mutableStateOf(setlists.isEmpty()) }
    var name by rememberSaveable { mutableStateOf("") }
    ReaderSheet(title = stringResource(R.string.reader_add_to_setlist), onDismiss = onDismiss) { close ->
        // Scrolls when large text makes it taller than the screen.
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            if (setlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.setlists_empty_title),
                    style = AppType.body,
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
                        val added = setlist.id in memberOf
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (added) {
                                        Modifier
                                    } else {
                                        Modifier.clickable(role = Role.Button) { close { onAdd(setlist) } }
                                    },
                                )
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
                                // Two lines, so ✓ Added never cuts the name short at large font sizes.
                                Text(
                                    text = setlist.name,
                                    style = AppType.rowTitleStrong,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(text = count, style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (added) {
                                Icon(
                                    imageVector = Symbols.CheckCircleFilled,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.reader_in_setlist),
                                    style = AppType.rowTitleStrong,
                                    color = primary,
                                    maxLines = 1,
                                )
                            } else {
                                Icon(
                                    imageVector = Symbols.AddCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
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
                    colors = appFieldColors(),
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
 * The ⋮ › Add to collection sheet: each collection with a checkbox that
 * puts the hymn in it or takes it out at once (the sheet stays open),
 * then "+ New collection" with a name field and Create. A hymn in a
 * collection is a favourite too, so the reader's heart fills.
 */
@Composable
internal fun AddToCollectionSheet(
    collections: List<FavouriteCollection>,
    memberOf: Set<Long>,
    onToggle: (FavouriteCollection, Boolean) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberAppHaptics()
    var naming by rememberSaveable { mutableStateOf(collections.isEmpty()) }
    var name by rememberSaveable { mutableStateOf("") }
    val taken = collections.any { it.name.equals(name.trim(), ignoreCase = true) }
    ReaderSheet(title = stringResource(R.string.reader_add_to_collection), onDismiss = onDismiss) { close ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            if (collections.isEmpty()) {
                Text(
                    text = stringResource(R.string.collections_hint),
                    style = AppType.body,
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
                    collections.forEachIndexed { index, collection ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 52.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                        val checked = collection.id in memberOf
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .toggleable(value = checked, role = Role.Checkbox) { on ->
                                    haptics.toggle(on)
                                    onToggle(collection, on)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(horizontal = 4.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = collection.name,
                                    style = AppType.rowTitleStrong,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = pluralStringResource(R.plurals.setlist_hymn_count, collection.entryCount, collection.entryCount),
                                    style = AppType.supporting,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                    supportingText = if (taken) {
                        { Text(stringResource(R.string.collection_name_taken)) }
                    } else {
                        null
                    },
                    isError = taken,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = appFieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank() && !taken) close { onCreate(name.trim()) } }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                SheetButton(
                    text = stringResource(R.string.setlists_create),
                    filled = true,
                    enabled = name.isNotBlank() && !taken,
                    onClick = { close { onCreate(name.trim()) } },
                )
            } else {
                SheetButton(
                    text = "+ " + stringResource(R.string.collections_new),
                    filled = false,
                    onClick = { naming = true },
                )
            }
        }
    }
}

/**
 * The long-press sheet for one verse or the chorus: its lines, then
 * Lyric card · Share text · Copy for just that section, as rows like
 * More options'.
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
        // Scrolls when large text makes it taller than the screen.
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 20.dp, bottom = 20.dp),
        ) {
            // Repeat marks as the lyrics page draws them (D-202); the shared text keeps "(n)".
            val accent = MaterialTheme.colorScheme.primary
            val groupParts = remember(section.lines) { RepeatMarks.groupParts(section.lines) }
            section.lines.forEachIndexed { i, line ->
                val shown = repeatLine(line, AppType.body.fontSize, accent)
                Text(
                    text = shown.text,
                    inlineContent = shown.inlineContent,
                    style = AppType.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.repeatGroupBar(groupParts[i], accent).repeatSemantics(shown),
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            ActionRow(
                icon = Symbols.Image,
                label = stringResource(R.string.reader_lyric_card),
                description = stringResource(R.string.reader_lyric_card),
                onClick = { close(onLyricCard) },
            )
            ActionRowDivider()
            ActionRow(
                icon = icons.share,
                label = stringResource(R.string.reader_share_text),
                description = stringResource(R.string.reader_share_section),
                onClick = { close(onShareText) },
            )
            ActionRowDivider()
            ActionRow(
                icon = Symbols.ContentCopy,
                label = stringResource(R.string.reader_copy_short),
                description = stringResource(R.string.reader_copy),
                onClick = { close(onCopy) },
            )
        }
    }
}

/**
 * The lyric card sheet (D-48): the preview is the shared image itself,
 * drawn by [LyricCardRenderer] at the preview's size, so what it shows
 * is what gets shared. The eight colours are cards side by side: swipe
 * to one and it is chosen; the dots below show where you are and jump
 * on a tap. Then a chip per section (Verse 1 · Chorus …), the three
 * sizes (4:5 Post · 9:16 Story · 1:1 Square) and Share image. The sheet
 * opens on the colour and size of the last shared card; [onShare]
 * stores them.
 */
@Composable
internal fun LyricCardSheet(
    number: Int,
    title: String,
    bookTitle: String?,
    solfa: String?,
    sections: List<LyricSection>,
    initialSection: Int,
    initialStyle: LyricCardStyle,
    initialAspect: LyricCardAspect,
    onShare: (section: LyricSection, style: LyricCardStyle, aspect: LyricCardAspect) -> Unit,
    onDismiss: () -> Unit,
) {
    if (sections.isEmpty()) return
    var selected by rememberSaveable { mutableIntStateOf(initialSection.coerceIn(0, sections.lastIndex)) }
    var aspect by rememberSaveable { mutableStateOf(initialAspect) }
    val styles = LyricCardStyle.entries
    val pager = rememberPagerState(initialPage = styles.indexOf(initialStyle).coerceAtLeast(0)) { styles.size }
    val style = styles[pager.settledPage]
    val scope = rememberCoroutineScope()
    val section = sections[selected.coerceIn(0, sections.lastIndex)]
    ReaderSheet(title = stringResource(R.string.reader_lyric_card), onDismiss = onDismiss) { close ->
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Each card as large as fits 298 dp tall with 40 dp beside it, the neighbours peeking in.
                val fit = minOf((maxWidth - 80.dp) / aspect.width, 298.dp / aspect.height)
                val cardW = fit * aspect.width
                val cardH = fit * aspect.height
                HorizontalPager(
                    state = pager,
                    pageSize = PageSize.Fixed(cardW),
                    contentPadding = PaddingValues(horizontal = (maxWidth - cardW) / 2),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth().height(318.dp),
                ) { page ->
                    val option = styles[page]
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LyricCardPreview(
                            number = number,
                            title = title,
                            subtitle = LyricCardLayout.subtitle(bookTitle, section.label),
                            solfa = solfa,
                            lines = section.lines,
                            style = option,
                            aspect = aspect,
                            width = cardW,
                            height = cardH,
                            description = if (page == pager.settledPage) {
                                stringResource(R.string.lyric_card_preview, section.label, stringResource(option.nameRes), aspect.shortLabel)
                            } else {
                                null
                            },
                            modifier = Modifier.graphicsLayer {
                                val away = (pager.currentPage - page + pager.currentPageOffsetFraction).absoluteValue.coerceAtMost(1f)
                                scaleX = 1f - 0.08f * away
                                scaleY = 1f - 0.08f * away
                                alpha = 1f - 0.4f * away
                            },
                        )
                    }
                }
            }
            ColourDots(current = pager.currentPage, onPick = { scope.launch { pager.animateScrollToPage(it) } })
            Text(
                text = stringResource(style.nameRes),
                style = AppType.label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            )
            CardLabel(stringResource(R.string.lyric_card_section))
            SectionChips(sections = sections, selected = selected, onSelect = { selected = it })
            CardLabel(stringResource(R.string.lyric_card_size), value = stringResource(aspect.nameRes))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LyricCardAspect.entries.sortedBy { it.order }.forEach { option ->
                    val name = stringResource(option.nameRes)
                    val sizeDescription = stringResource(R.string.lyric_card_size_option, option.shortLabel, name)
                    CardChip(
                        on = option == aspect,
                        onClick = { aspect = option },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = sizeDescription },
                    ) { color ->
                        // Large text: the name goes first, then the outline; 4:5 always stays.
                        FitRow(dropOrder = listOf(2, 0), gap = 5.dp, modifier = Modifier.padding(horizontal = 8.dp)) {
                            AspectGlyph(option, color)
                            Text(option.shortLabel, style = AppType.label, color = color, maxLines = 1, softWrap = false)
                            Text(name, style = AppType.caption, color = color.copy(alpha = 0.8f), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Box(Modifier.padding(horizontal = 20.dp)) {
                SheetButton(
                    text = stringResource(R.string.reader_share_image),
                    filled = true,
                    icon = LocalAppIcons.current.share,
                    onClick = { close { onShare(section, style, aspect) } },
                )
            }
        }
    }
}

/** The order of the size chips: 4:5 Post (the default) · 9:16 Story · 1:1 Square. */
private val LyricCardAspect.order: Int
    get() = when (this) {
        LyricCardAspect.PORTRAIT -> 0
        LyricCardAspect.STORY -> 1
        LyricCardAspect.SQUARE -> 2
    }

private val LyricCardAspect.nameRes: Int
    get() = when (this) {
        LyricCardAspect.PORTRAIT -> R.string.lyric_card_post
        LyricCardAspect.STORY -> R.string.lyric_card_story
        LyricCardAspect.SQUARE -> R.string.lyric_card_square
    }

/**
 * One colour's card exactly as it will be shared, at [width] × [height]:
 * drawn off the main thread at that pixel size, the last image staying
 * up while the next one draws. Only the chosen card is described; the
 * neighbours peeking beside it are left to the dots.
 */
@Composable
private fun LyricCardPreview(
    number: Int,
    title: String,
    subtitle: String,
    solfa: String?,
    lines: List<String>,
    style: LyricCardStyle,
    aspect: LyricCardAspect,
    width: Dp,
    height: Dp,
    description: String?,
    modifier: Modifier = Modifier,
) {
    val scale = minOf(with(LocalDensity.current) { width.toPx() } / aspect.width, 1f)
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    val text = lines.joinToString("\n")
    val repeatBadge = stringResource(R.string.reader_repeat_badge)
    LaunchedEffect(text, title, subtitle, solfa, style, aspect, repeatBadge, number, scale) {
        image = withContext(Dispatchers.Default) {
            LyricCardRenderer.renderBitmap(text, title, subtitle, solfa, style, aspect, repeatBadge, number, scale).asImageBitmap()
        }
    }
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .size(width, height)
            .shadow(14.dp, shape, ambientColor = Color(style.startColor), spotColor = Color(style.startColor))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(style.startColor), Color(style.endColor))))
            .then(
                if (description != null) {
                    Modifier.testTag("lyric_card_preview").clearAndSetSemantics { contentDescription = description }
                } else {
                    Modifier.clearAndSetSemantics {}
                },
            ),
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun CardLabel(text: String, value: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(text, style = AppType.section, color = MaterialTheme.colorScheme.onSurface)
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = AppType.supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A selectable pill: the accent gradient when [on], a soft accent tint otherwise. */
/**
 * A chip per section: the chosen one says "Verse 2", the others only
 * their number, so a hymn's parts fit across the sheet; TalkBack reads
 * every chip's whole label. When they still do not fit, the row keeps
 * the chosen chip in view and fades the edge where more chips wait.
 */
@Composable
private fun SectionChips(sections: List<LyricSection>, selected: Int, onSelect: (Int) -> Unit) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    // Where the row and each chip sit, to scroll the row alone (not the sheet).
    val viewport = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val chips = remember(sections.size) { arrayOfNulls<LayoutCoordinates>(sections.size) }
    LaunchedEffect(selected) {
        // A frame first, so the chosen chip has its whole label's width.
        withFrameNanos { }
        val view = viewport[0]?.takeIf { it.isAttached } ?: return@LaunchedEffect
        val chip = chips.getOrNull(selected)?.takeIf { it.isAttached } ?: return@LaunchedEffect
        val box = view.localBoundingBoxOf(chip, clipBounds = false)
        val edge = with(density) { (ChipFadeWidth + 4.dp).toPx() }
        val delta = when {
            box.left < edge -> box.left - edge
            box.right > view.size.width - edge -> box.right - (view.size.width - edge)
            else -> 0f
        }
        if (delta != 0f) scroll.animateScrollBy(delta)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { viewport[0] = it }
            .fadeScrollEdges(scroll)
            .horizontalScroll(scroll)
            .padding(horizontal = 20.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEachIndexed { index, part ->
            CardChip(
                on = index == selected,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .onGloballyPositioned { chips[index] = it }
                    .semantics { contentDescription = part.label }
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .padding(horizontal = 16.dp),
            ) { color ->
                Text(
                    text = part.chipText(index == selected),
                    style = AppType.label,
                    color = color,
                    maxLines = 1,
                )
            }
        }
    }
}

private val ChipFadeWidth = 24.dp

/** Fades the row's start or end where it can scroll further that way. */
private fun Modifier.fadeScrollEdges(scroll: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = ChipFadeWidth.toPx().coerceAtMost(size.width / 2)
            if (scroll.canScrollBackward) {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = fade),
                    size = Size(fade, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (scroll.canScrollForward) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Black, Color.Transparent),
                        startX = size.width - fade,
                        endX = size.width,
                    ),
                    topLeft = Offset(size.width - fade, 0f),
                    size = Size(fade, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

@Composable
private fun CardChip(
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (on) {
                    Brush.verticalGradient(listOf(primary.copy(alpha = 0.88f), primary))
                } else {
                    Brush.linearGradient(listOf(primary.copy(alpha = 0.10f), primary.copy(alpha = 0.10f)))
                },
            )
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick)
            .then(modifier),
        contentAlignment = Alignment.Center,
    ) {
        content(if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * The eight colours as dots under the cards, each in its own gradient:
 * the chosen one wider with an accent ring. A tap jumps to that card;
 * TalkBack reads them as radio buttons named by colour.
 */
@Composable
private fun ColumnScope.ColourDots(current: Int, onPick: (Int) -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .selectableGroup(),
    ) {
        LyricCardStyle.entries.forEachIndexed { index, option ->
            val on = index == current
            val name = stringResource(option.nameRes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(index) })
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) {
                val dot = if (on) RoundedCornerShape(7.dp) else CircleShape
                Box(
                    Modifier
                        .size(width = if (on) 26.dp else 12.dp, height = if (on) 14.dp else 12.dp)
                        .then(if (on) Modifier.border(2.dp, primary, dot).padding(3.dp) else Modifier)
                        .clip(dot)
                        .background(Brush.linearGradient(listOf(Color(option.startColor), Color(option.endColor))))
                        .then(
                            if (option == LyricCardStyle.PAPER) {
                                Modifier.border(1.dp, Color(option.accentColor).copy(alpha = 0.35f), dot)
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
    }
}

/** The outline of a size: a tall, taller or square rounded rectangle. */
@Composable
private fun AspectGlyph(aspect: LyricCardAspect, color: Color) {
    val (w, h) = when (aspect) {
        LyricCardAspect.PORTRAIT -> 14.dp to 17.dp
        LyricCardAspect.STORY -> 11.dp to 19.dp
        LyricCardAspect.SQUARE -> 16.dp to 16.dp
    }
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(w, h).border(2.dp, color, RoundedCornerShape(3.dp)))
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
    val style = LocalAppStyle.current
    val primary = MaterialTheme.colorScheme.primary
    // A filled button that cannot be pressed yet turns a quiet grey pill.
    val asleep = filled && !enabled
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .alpha(if (enabled || filled) 1f else 0.45f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (asleep) {
                    SolidColor(style.disabledFill())
                } else if (filled) {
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
        val foreground = when {
            asleep -> style.disabledContent()
            filled -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
        }
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = AppType.button,
            color = foreground,
        )
    }
}
