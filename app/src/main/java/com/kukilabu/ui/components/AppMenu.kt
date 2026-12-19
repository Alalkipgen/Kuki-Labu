package com.kukilabu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kukilabu.ui.theme.AppStyleSpec
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.ProvideAppTextScale
import com.kukilabu.ui.theme.SurfaceKind
import com.kukilabu.ui.theme.panelDividerColor
import com.kukilabu.ui.theme.panelDividerWidth
import com.kukilabu.ui.theme.styleCardShape

/**
 * A pop-up menu in the active style (a setlist row's Move up · Move down ·
 * Remove, a collection's Rename · Delete collection): an opaque card in the
 * style's corners with a soft shadow and a hairline rim, so the rows and
 * handles behind it never show through.
 */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = LocalAppStyle.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = styleCardShape(style, 16.dp),
        containerColor = menuFill(style),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, menuRim(style)),
    ) {
        // A menu is a window of its own: App text size applies again inside it.
        ProvideAppTextScale { content() }
    }
}

/** One menu row: an icon and a label; [danger] draws both in the style's red (Delete collection). */
@Composable
fun AppMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val red = dangerColor()
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        enabled = enabled,
        colors = if (danger) {
            MenuDefaults.itemColors(textColor = red, leadingIconColor = red)
        } else {
            MenuDefaults.itemColors(
                textColor = MaterialTheme.colorScheme.onSurface,
                leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

/** The hairline that sets a menu's last, destructive row apart (Remove, Delete collection). */
@Composable
fun AppMenuDivider() {
    val style = LocalAppStyle.current
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        thickness = style.panelDividerWidth(),
        color = style.panelDividerColor(),
    )
}

/**
 * A menu's fill, always opaque: a glass style's sheet colour, otherwise
 * its container colour laid over the page.
 */
internal fun menuFill(style: AppStyleSpec): Color =
    if (style.surfaceKind == SurfaceKind.GLASS) {
        style.decor.sheetBg.compositeOver(style.canvasBg)
    } else {
        style.colors.surfaceContainer.compositeOver(style.canvasBg.copy(alpha = 1f))
    }

/** A menu's rim: the card border where the style draws one, else a faint line in the text colour. */
internal fun menuRim(style: AppStyleSpec): Color =
    if (style.surfaceKind != SurfaceKind.GLASS && style.cardBorder.alpha > 0f) {
        style.cardBorder
    } else {
        style.colors.onSurface.copy(alpha = if (style.isDark) 0.16f else 0.12f)
    }
