package com.kukilabu.ui.favourites

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kukilabu.app.R
import com.kukilabu.data.prefs.UserSettings
import com.kukilabu.di.AppContainer
import com.kukilabu.domain.model.BookInfo
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.domain.model.EntryRow
import com.kukilabu.ui.components.AppEmptyState
import com.kukilabu.ui.components.HymnListRow
import com.kukilabu.ui.components.StyledCircleIconButton
import com.kukilabu.ui.components.StyledDialogSurface
import com.kukilabu.ui.components.StyledSegmentedTrack
import com.kukilabu.ui.components.StyledValuePill
import com.kukilabu.ui.setlists.SetlistsScreen
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.applyGlassOrStyleSurface
import com.kukilabu.ui.theme.styleCardShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavouritesViewModel(private val container: AppContainer) : ViewModel() {

    val favouriteKeys: StateFlow<List<EntryKey>> = container.repository.favouriteKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyKeys: StateFlow<List<EntryKey>> = container.repository.historyKeys()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val books: StateFlow<List<BookInfo>> = container.repository.books()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<UserSettings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _rows = MutableStateFlow<List<EntryRow>>(emptyList())
    val rows: StateFlow<List<EntryRow>> = _rows

    suspend fun loadRows(keys: List<EntryKey>) {
        _rows.value = container.repository.entryRows(keys)
    }

    fun clearHistory() {
        viewModelScope.launch { container.repository.clearHistory() }
    }

    fun removeFavourite(key: EntryKey) {
        viewModelScope.launch { container.repository.setFavourite(key, false) }
    }

    fun removeHistoryEntry(key: EntryKey) {
        viewModelScope.launch { container.repository.removeFromHistory(key) }
    }
}

/**
 * The Saved tab (D-40): Favourites | Setlists | Collections | History.
 * Route and deep link keep the old "favourites" name.
 */
@Composable
fun FavouritesScreen(
    container: AppContainer,
    onOpenHymn: (String, Int) -> Unit,
    onOpenSetlist: (Long) -> Unit = {},
) {
    val vm: FavouritesViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return FavouritesViewModel(container) as T
        }
    })
    // 0 favourites, 1 collections, 2 history, 3 setlists (shown in the order 0, 3, 1, 2)
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var activeCollectionId by remember { mutableStateOf<String?>(null) }
    var selectedBookFilter by remember { mutableStateOf<String?>(null) }
    var newCollectionDialog by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    val favKeys by vm.favouriteKeys.collectAsStateWithLifecycle()
    val histKeys by vm.historyKeys.collectAsStateWithLifecycle()
    val books by vm.books.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val bookTitles = remember(books) { books.associate { it.id to it.title } }
    val activeCollection = settings.collections.firstOrNull { it.id == activeCollectionId }
    val keys = when (segment) {
        0 -> favKeys
        1 -> activeCollection?.entries ?: emptyList()
        2 -> histKeys
        else -> emptyList()
    }
    LaunchedEffect(keys) { vm.loadRows(keys) }

    val style = LocalAppStyle.current
    val cardShape = styleCardShape(style)
    val buttonShape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(6.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> RoundedCornerShape(50)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Non-truncated full-width 3-tab segmented track across all 12 styles
        StyledSegmentedTrack(
            options = listOf(0, 3, 1, 2),
            selected = segment,
            labelOf = { idx ->
                when (idx) {
                    0 -> stringResource(R.string.favourites_title)
                    1 -> stringResource(R.string.collections_title)
                    3 -> stringResource(R.string.setlists_title)
                    else -> stringResource(R.string.history_title)
                }
            },
            onSelect = { idx ->
                segment = idx
                if (idx != 1) activeCollectionId = null
            },
            compact = true,
            modifier = Modifier.padding(horizontal = 10.dp),
        )

        if (segment == 3) {
            SetlistsScreen(
                container = container,
                onOpenSetlist = onOpenSetlist,
                modifier = Modifier.weight(1f).padding(top = 10.dp),
            )
        } else if (segment == 1 && activeCollection == null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${settings.collections.size} COLLECTIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp),
                )
                Row(
                    modifier = Modifier
                        .clip(buttonShape)
                        .background(style.pillActiveBg)
                        .clickable { newCollectionDialog = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = style.pillActiveText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.collections_new),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.pillActiveText,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (settings.collections.isEmpty()) {
                AppEmptyState(stringResource(R.string.collections_empty))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(settings.collections, key = { it.id }) { col ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (style.brutalShadow != null) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(x = 3.5.dp, y = 3.5.dp)
                                        .clip(cardShape)
                                        .background(style.brutalShadow),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .applyGlassOrStyleSurface(
                                        style = style,
                                        shape = cardShape,
                                        fillColor = style.cardBg,
                                        borderWidth = style.cardBorderWidth,
                                        borderColor = style.cardBorder,
                                    )
                                    .clickable { activeCollectionId = col.id }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(style.badgeBg.takeIf { it != Color.Transparent } ?: style.chorusBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FolderSpecial,
                                        contentDescription = null,
                                        tint = style.badgeText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    StyledValuePill(stringResource(R.string.setlists_count, col.entries.size))
                                }
                                IconButton(
                                    onClick = { scope.launch { container.settingsStore.deleteCollection(col.id) } },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.collections_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (segment == 1 && activeCollection != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StyledCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.collections_back),
                        onClick = { activeCollectionId = null },
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = activeCollection.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    StyledValuePill(stringResource(R.string.setlists_count, activeCollection.entries.size))
                }
            }
            if (segment == 2 && rows.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${rows.size} RECENT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                    TextButton(onClick = { vm.clearHistory() }) {
                        Text(
                            text = stringResource(R.string.history_clear),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (segment == 0 && rows.isNotEmpty() && books.size > 1) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val filterOptions = listOf<Pair<String?, String>>(null to "All") + books.map { it.id to it.title }
                    filterOptions.forEach { (id, label) ->
                        val picked = selectedBookFilter == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (picked) style.pillActiveBg else style.pillInactiveBg)
                                .border(
                                    width = 1.dp,
                                    color = if (picked) style.pillActiveBg else style.cardBorder,
                                    shape = RoundedCornerShape(50),
                                )
                                .clickable { selectedBookFilter = id }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                color = if (picked) style.pillActiveText else style.pillInactiveText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            val displayedRows = remember(rows, segment, selectedBookFilter) {
                if (segment == 0 && selectedBookFilter != null) {
                    rows.filter { it.key.bookId == selectedBookFilter }
                } else {
                    rows
                }
            }
            if (rows.isEmpty()) {
                AppEmptyState(
                    when (segment) {
                        0 -> stringResource(R.string.favourites_empty)
                        1 -> stringResource(R.string.collections_items_empty)
                        else -> stringResource(R.string.history_empty)
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(
                        if (segment == 0 || style.surfaceKind == SurfaceKind.EDITORIAL_FLAT) 0.dp else 5.dp,
                    ),
                ) {
                    items(displayedRows, key = { "${it.key.bookId}/${it.key.number}" }) { row ->
                        val hymn = row.summary
                        val bookTitle = bookTitles[row.key.bookId] ?: row.key.bookId
                        if (hymn != null) {
                            HymnListRow(
                                hymn = hymn,
                                bookTag = bookTitle,
                                compactClean = segment == 0,
                                trailingContent = when (segment) {
                                    0 -> {
                                        {
                                            Icon(
                                                imageVector = Icons.Filled.Favorite,
                                                contentDescription = null,
                                                tint = style.heartColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    2 -> {
                                        {
                                            Icon(
                                                imageVector = Icons.Filled.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    else -> null
                                },
                                onClick = { onOpenHymn(hymn.bookId, hymn.number) },
                            )
                        } else {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .applyGlassOrStyleSurface(
                                        style = style,
                                        shape = cardShape,
                                        fillColor = style.cardBg,
                                        borderWidth = style.cardBorderWidth,
                                        borderColor = style.cardBorder,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    row.key.number.toString(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 14.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(bookTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(stringResource(R.string.entry_withdrawn), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    when (segment) {
                                        0 -> vm.removeFavourite(row.key)
                                        1 -> activeCollection?.let { col ->
                                            scope.launch { container.settingsStore.toggleCollectionEntry(col.id, row.key) }
                                        }
                                        else -> vm.removeHistoryEntry(row.key)
                                    }
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.entry_remove))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (newCollectionDialog) {
        StyledDialogSurface(onDismissRequest = { newCollectionDialog = false }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(style.pillActiveBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderSpecial,
                        contentDescription = null,
                        tint = style.pillActiveText,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.collections_new),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it },
                    label = { Text(stringResource(R.string.collections_name_hint)) },
                    singleLine = true,
                    shape = styleCardShape(style, 14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = style.pillActiveBg,
                        unfocusedBorderColor = style.cardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        onClick = { newCollectionDialog = false },
                        shape = buttonShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .border(1.dp, style.cardBorder, buttonShape),
                    ) {
                        Text(
                            text = stringResource(R.string.jump_cancel),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        enabled = newCollectionName.isNotBlank(),
                        onClick = {
                            val name = newCollectionName.trim()
                            newCollectionName = ""
                            newCollectionDialog = false
                            scope.launch { container.settingsStore.createCollection(name) }
                        },
                        shape = buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.pillActiveBg,
                            contentColor = style.pillActiveText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.setlists_create),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
