package com.kukilabu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.SurfaceKind

/** The touch size of a sheet header's × and ←. */
val SheetIconTouchSize = 48.dp

/**
 * The one header every bottom sheet uses: the title centred in the
 * sheet, 26 sp Bold, wrapping onto more lines rather than being cut,
 * and a × at the end. The start holds a ← when [onBack] is set, else
 * an empty space as wide as the × so the title stays truly centred.
 */
@Composable
fun SheetTitleBar(
    title: String,
    closeDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null && backDescription != null) {
            SheetIconButton(Icons.AutoMirrored.Rounded.ArrowBack, backDescription, onBack)
        } else {
            Spacer(Modifier.size(SheetIconTouchSize))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 26.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Spacer(Modifier.width(8.dp))
        SheetIconButton(Icons.Rounded.Close, closeDescription, onClose)
    }
}

/**
 * A sheet header's × or ←: a 40 dp shape filled with the text colour
 * at 10 % and a 24 dp icon in the text colour, inside a 48 dp touch
 * target. The shape follows the style — round, or square in Swiss,
 * softly squared in Brutal, cut in Cyber.
 */
@Composable
fun SheetIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = LocalAppStyle.current
    val shape: Shape = when (style.surfaceKind) {
        SurfaceKind.SWISS_GRID -> RoundedCornerShape(4.dp)
        SurfaceKind.BRUTAL -> RoundedCornerShape(8.dp)
        SurfaceKind.CYBER_CUT -> CutCornerShape(8.dp)
        else -> CircleShape
    }
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .size(SheetIconTouchSize)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(shape)
                .background(ink.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
        }
    }
}
