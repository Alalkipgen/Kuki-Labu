package com.kukilabu.ui.favourites

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.domain.model.FavouriteCollection
import com.kukilabu.ui.components.AppDialog
import com.kukilabu.ui.components.DialogTextField
import com.kukilabu.ui.components.SheetControlHeight
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.sheetChosenText
import com.kukilabu.ui.components.sheetControlLabel
import com.kukilabu.ui.components.sheetControlSurface
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.Symbols
import com.kukilabu.ui.theme.shapes

/**
 * All favourites · Christmas · Youth night: the collection chips over Favourites,
 * shown once there is a collection. A long press on a collection opens
 * Rename · Delete.
 */
@Composable
internal fun CollectionChips(
    collections: List<FavouriteCollection>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
    onRename: (FavouriteCollection) -> Unit,
    onDelete: (FavouriteCollection) -> Unit,
) {
    val label = stringResource(R.string.collections_filter)
    LazyRow(
        modifier = Modifier
            .padding(top = 10.dp)
            .semantics { contentDescription = label },
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "all") {
            CollectionChip(
                text = stringResource(R.string.collections_all),
                spoken = stringResource(R.string.collections_all),
                chosen = selected == null,
                onClick = { onSelect(null) },
            )
        }
        items(collections, key = { it.id }) { collection ->
            var menuOpen by rememberSaveable { mutableStateOf(false) }
            Box {
                CollectionChip(
                    text = collection.name,
                    spoken = collection.name + ", " +
                        pluralStringResource(R.plurals.setlist_hymn_count, collection.entryCount, collection.entryCount),
                    chosen = selected == collection.id,
                    onClick = { onSelect(collection.id) },
                    onLongClick = { menuOpen = true },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    // A menu is a window of its own: App text size applies again inside it.
                    ProvideAppTextScale {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.setlist_rename)) },
                            leadingIcon = { Icon(Symbols.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename(collection)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.collection_delete)) },
                            leadingIcon = { Icon(Symbols.Delete, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete(collection)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionChip(
    text: String,
    spoken: String,
    chosen: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val style = LocalAppStyle.current
    val haptics = rememberAppHaptics()
    val optionsLabel = stringResource(R.string.collection_options)
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .heightIn(min = SheetControlHeight)
            .sheetControlSurface(style, style.shapes.track(), chosen = chosen)
            .combinedClickable(
                role = Role.Tab,
                onClick = onClick,
                onLongClickLabel = onLongClick?.let { optionsLabel },
                onLongClick = onLongClick?.let { longClick ->
                    {
                        haptics.toggle(true)
                        longClick()
                    }
                },
            )
            .semantics {
                selected = chosen
                contentDescription = spoken
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = sheetControlLabel(chosen = chosen),
            color = if (chosen) style.sheetChosenText else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Rename collection: the name field, Save only for a name no other collection has (in any case). */
@Composable
internal fun RenameCollectionDialog(
    collection: FavouriteCollection,
    others: List<FavouriteCollection>,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(collection.id) { mutableStateOf(collection.name) }
    val taken = others.any { it.id != collection.id && it.name.equals(name.trim(), ignoreCase = true) }
    AppDialog(
        title = stringResource(R.string.collection_rename),
        body = if (taken) stringResource(R.string.collection_name_taken) else null,
        dismissLabel = stringResource(R.string.jump_cancel),
        confirmLabel = stringResource(R.string.setlist_save),
        confirmEnabled = name.isNotBlank() && !taken,
        onConfirm = { onRename(name.trim()) },
        onDismiss = onDismiss,
    ) {
        DialogTextField(value = name, onValueChange = { name = it }, label = stringResource(R.string.setlists_name_label))
    }
}
