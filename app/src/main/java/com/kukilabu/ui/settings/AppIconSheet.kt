package com.kukilabu.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kukilabu.app.R
import com.kukilabu.domain.AppIcon
import com.kukilabu.ui.components.rememberAppHaptics
import com.kukilabu.ui.components.sheetControlSurface
import com.kukilabu.ui.components.sheetTileSurface
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.styleCardShape

/**
 * Settings › App icon (see docs/DECISIONS.md): the two launcher icons as
 * picture tiles side by side, the chosen one in the accent like the
 * sheets' other picture tiles (Neo-Brutal: its yellow). No captions —
 * TalkBack says each icon's name. A pick saves at once; the launcher
 * takes it when the reader leaves the app (see AppIconStore).
 */
@Composable
internal fun AppIconSheet(chosen: AppIcon, onSelect: (AppIcon) -> Unit, onDismiss: () -> Unit) {
    SettingsSheet(header = SheetHeader(stringResource(R.string.settings_app_icon)), onDismiss = onDismiss) {
        AppIconTiles(
            chosen = chosen,
            onSelect = onSelect,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun AppIconTiles(chosen: AppIcon, onSelect: (AppIcon) -> Unit, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val haptics = rememberAppHaptics()
    val shape = styleCardShape(style, 16.dp)
    val iconShape = styleCardShape(style, SheetIconCorner)
    val brutal = style.brutalShadow != null
    Row(
        modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon.entries.forEach { icon ->
            val selected = icon == chosen
            val name = stringResource(icon.label)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (brutal) Modifier.sheetControlSurface(style, shape, selected)
                        else Modifier.sheetTileSurface(style, shape, selected),
                    )
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = {
                            if (!selected) haptics.segment()
                            onSelect(icon)
                        },
                    )
                    .semantics { contentDescription = name }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppIconImage(icon = icon, shape = iconShape, modifier = Modifier.size(SheetIconSize))
            }
        }
    }
}

/**
 * [icon] as a launcher draws it: its 108 dp background and foreground
 * layers, of which the middle 72 dp show, clipped to [shape]. Decorative:
 * the row or tile around it says what it is.
 */
@Composable
internal fun AppIconImage(icon: AppIcon, shape: Shape, modifier: Modifier = Modifier) {
    val layers = when (icon) {
        AppIcon.LYRE -> listOf(R.drawable.ic_launcher_lyre_background, R.drawable.ic_launcher_lyre_foreground)
        AppIcon.BOOK_MUSIC -> listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground)
    }
    Box(modifier.clip(shape)) {
        layers.forEach { layer ->
            Image(
                painter = painterResource(layer),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(LAYER_SCALE),
            )
        }
    }
}

/** Each icon's name, said by TalkBack. */
@get:StringRes
private val AppIcon.label: Int
    get() = when (this) {
        AppIcon.LYRE -> R.string.app_icon_lyre
        AppIcon.BOOK_MUSIC -> R.string.app_icon_book_music
    }

/** An adaptive icon's layers are 108 dp, and the middle 72 dp show. */
private const val LAYER_SCALE = 108f / 72f

private val SheetIconSize = 88.dp

/** About a launcher's rounded square at [SheetIconSize]. */
private val SheetIconCorner = 22.dp
