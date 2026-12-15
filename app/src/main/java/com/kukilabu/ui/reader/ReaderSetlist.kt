package com.kukilabu.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.app.R
import com.kukilabu.domain.model.EntryKey
import com.kukilabu.ui.theme.AppType
import com.kukilabu.ui.theme.LocalAppIcons

/**
 * The strip above the header while a setlist runs:
 * "2 of 5 · Sunday Service" (the place first, so a long name never hides it) and Exit, which leaves the run on this hymn.
 */
@Composable
internal fun SetlistBanner(
    name: String,
    position: Int,
    total: Int,
    accentColor: Color,
    textColor: Color,
    dark: Boolean,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icons = LocalAppIcons.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(accentColor.copy(alpha = if (dark) 0.18f else 0.10f))
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icons.setlists, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.reader_setlist_position, name, position, total),
            style = AppType.label,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f))
                .clickable(role = Role.Button, onClick = onExit)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.reader_setlist_exit),
                style = AppType.label,
                color = textColor,
            )
        }
    }
}

/**
 * The hand-off for setlist auto-advance (D-62): the hymn that should start
 * auto-scrolling when it opens. Set just before the next hymn is opened,
 * taken once by that hymn's lyrics page.
 */
internal object SetlistAutoAdvance {
    @Volatile
    var pending: EntryKey? = null

    fun consume(key: EntryKey): Boolean {
        if (pending != key) return false
        pending = null
        return true
    }
}

/**
 * The card at the end of the lyrics in a setlist run: "Next in setlist"
 * with the next hymn and Next ›, or "Setlist finished" and Done on the last one.
 */
@Composable
internal fun SetlistNextCard(
    overline: String?,
    number: Int?,
    title: String,
    meta: String,
    action: String,
    showChevron: Boolean,
    accentColor: Color,
    textColor: Color,
    metaColor: Color,
    fillColor: Color,
    borderColor: Color,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    // White on the usual blues; dark on a light accent (Stage's yellow, Night's pale blue).
    val onAccent = if (accentColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
    // Large system text: Next › goes under the hymn so the title keeps the full width.
    val stacked = LocalDensity.current.fontScale >= 1.5f
    val info: @Composable (Modifier) -> Unit = { infoModifier ->
        Column(infoModifier.semantics(mergeDescendants = true) { heading() }) {
            if (overline != null) {
                Text(
                    text = overline.uppercase(),
                    style = AppType.caps,
                    color = metaColor,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (number != null) {
                    Text(
                        text = number.toString(),
                        style = AppType.section,
                        color = accentColor,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    style = AppType.section,
                    color = textColor,
                    maxLines = if (stacked) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (meta.isNotEmpty()) {
                Text(text = meta, style = AppType.supporting, color = metaColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val button: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.88f), accentColor)))
                .clickable(role = Role.Button, onClick = onAction)
                .padding(start = 20.dp, end = if (showChevron) 12.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = action, style = AppType.button, color = onAccent)
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = onAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(fillColor)
        .border(1.dp, borderColor, shape)
        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
    if (stacked) {
        Column(cardModifier, verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.End) {
            info(Modifier.fillMaxWidth())
            button()
        }
    } else {
        Row(cardModifier, verticalAlignment = Alignment.CenterVertically) {
            info(Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            button()
        }
    }
}
