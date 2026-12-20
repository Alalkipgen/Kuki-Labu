package com.kukilabu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Settings › App text size, as a factor (1.0 = 100 %). It multiplies the
 * phone's own font size for every label, title and button; the lyrics
 * keep the size chosen in Text & spacing (see [lyricsSp]).
 */
val LocalAppTextScale = staticCompositionLocalOf { 1f }

/**
 * The largest font size App text size takes the app to, as a factor of
 * the standard size: Android's own largest font size. Above it Compose
 * grows text in a straight line, so a heading would fill the screen.
 */
internal const val MAX_TEXT_SCALE = 2f

/**
 * The App text size factor actually applied on a phone whose own font
 * size is [phoneFontScale]: [scale], lowered so the two together stay
 * within [MAX_TEXT_SCALE] (never below 100 %, so a phone already above
 * 200 % keeps its own size). Sizes below 100 % always apply.
 */
internal fun cappedAppTextScale(phoneFontScale: Float, scale: Float): Float {
    if (scale <= 1f || phoneFontScale <= 0f) return scale
    return minOf(scale, maxOf(1f, MAX_TEXT_SCALE / phoneFontScale))
}

/**
 * Draws [content] as if the phone's font size were [LocalAppTextScale]
 * times larger, along the same curve the phone uses for a large font
 * size (Android 14's non-linear scaling: small text grows by the full
 * step, big text less), up to twice the standard size in all (see
 * [cappedAppTextScale]). A window of its own (a dialog, a sheet, a
 * menu) starts from the phone's density again, so each one calls this
 * inside it; calling it twice never scales twice. The density is always
 * provided, even at 100 %, so changing the size keeps every screen,
 * sheet and scroll position where it is.
 */
@Composable
fun ProvideAppTextScale(content: @Composable () -> Unit) {
    val scale = LocalAppTextScale.current
    val current = LocalDensity.current
    val density = remember(current, scale) {
        val applied = cappedAppTextScale(current.fontScale, scale)
        if (applied == 1f || current is AppTextDensity) current else AppTextDensity(current, applied)
    }
    CompositionLocalProvider(LocalDensity provides density, content = content)
}

/**
 * Opens a window of its own (a sheet, a dialog) from the phone's density
 * rather than the app's text size. Compose and Material keep such a
 * window for as long as the density it is opened with stays the same;
 * opened at the app's text size, a new size closed the window and opened
 * another, and the whole screen flashed as the App text size sheet saved
 * each choice. Inside, the window starts from the phone's density anyway
 * and [ProvideAppTextScale] applies the size again, so its text still
 * follows App text size.
 */
@Composable
fun OpenWindowAtPhoneDensity(content: @Composable () -> Unit) {
    val current = LocalDensity.current
    val phone = if (current is AppTextDensity) current.phone else current
    CompositionLocalProvider(LocalDensity provides phone, content = content)
}

/**
 * A full [Dialog] window that follows App text size like every other
 * window: opened at the phone's density ([OpenWindowAtPhoneDensity]),
 * with the size applied again inside it. A plain [Dialog] drew its own
 * labels at the phone's size, whatever App text size was chosen.
 */
@Composable
fun DialogAtAppTextSize(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    OpenWindowAtPhoneDensity {
        Dialog(onDismissRequest = onDismissRequest, properties = properties) {
            ProvideAppTextScale(content)
        }
    }
}

/**
 * A lyric size in sp that ignores App text size: the lyrics page and
 * its preview keep the size the reader chose in Text & spacing, still
 * following the phone's own font size. It is the size that draws, at
 * the app's text size, as large as [sp] draws at the phone's.
 */
@Composable
@ReadOnlyComposable
fun lyricsSp(sp: Float): TextUnit {
    val density = LocalDensity.current
    if (density !is AppTextDensity) return sp.sp
    val drawn = with(density.phone) { sp.sp.toDp() }
    return with(density) { drawn.toSp() }
}

/**
 * A lyric line height, [multiplier] times its [lyricsSp] font size. Where
 * the font size scales non-linearly (Android 14's curve, and App text
 * size above 100 %), Compose sets an sp line height in proportion to the
 * font size it was written for, so a [lyricsSp] line height would open
 * up as App text size grows. In em it is the same proportion of the
 * lyric size whatever the scale: exactly what the sp line height draws
 * at 100 %.
 */
fun lyricsLineHeight(multiplier: Float): TextUnit = multiplier.em

/**
 * The [phone]'s density with its font size [scale] times larger: what
 * the phone would give at that font size, conversions included.
 */
internal class AppTextDensity(val phone: Density, val scale: Float) : Density {
    private val scaled: Density = Density(phone.density, phone.fontScale * scale)

    override val density: Float get() = scaled.density
    override val fontScale: Float get() = scaled.fontScale

    override fun TextUnit.toDp(): Dp {
        val unit = this
        return with(scaled) { unit.toDp() }
    }

    override fun Dp.toSp(): TextUnit {
        val dp = this
        return with(scaled) { dp.toSp() }
    }

    override fun equals(other: Any?): Boolean =
        other is AppTextDensity && other.phone == phone && other.scale == scale

    override fun hashCode(): Int = 31 * phone.hashCode() + scale.hashCode()
}
