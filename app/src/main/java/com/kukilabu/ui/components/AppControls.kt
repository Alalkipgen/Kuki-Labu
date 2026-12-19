package com.kukilabu.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kukilabu.ui.theme.LocalAppStyle
import com.kukilabu.ui.theme.restingOutline

/**
 * A text field's colours: the stock outlined field, its resting edge in the
 * style's control outline so an empty field still reads as a box on a
 * dialog or sheet.
 */
@Composable
fun appFieldColors(): TextFieldColors {
    val style = LocalAppStyle.current
    return OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = style.restingOutline(),
    )
}

/**
 * A row's on/off switch. Off, its thumb and rim take the style's control
 * outline and its track the style's off track, so it never fades into a
 * glass sheet; on, it is the stock accent switch. The row it sits in owns
 * the tap.
 */
@Composable
fun AppSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val style = LocalAppStyle.current
    val outline = style.restingOutline()
    val defaults = SwitchDefaults.colors()
    Switch(
        checked = checked,
        onCheckedChange = null,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            uncheckedThumbColor = outline,
            uncheckedBorderColor = outline,
            uncheckedTrackColor = style.switchOffTrack ?: defaults.uncheckedTrackColor,
        ),
    )
}
