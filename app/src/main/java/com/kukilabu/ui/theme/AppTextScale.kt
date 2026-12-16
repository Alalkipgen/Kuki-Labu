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
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.sp

/**
 * Settings › App text size, as a factor (1.0 = 100 %). It multiplies the
 * phone's own font size for every label, title and button; the lyrics
 * keep the size chosen in Text & spacing (see [lyricsSp]).
 */
val LocalAppTextScale = staticCompositionLocalOf { 1f }

/**
 * Draws [content] with text [scale] times the phone's font size: a
 * density whose sp converts through the phone's own (non-linear on
 * Android 14+) curve at the larger size, so 130 % of a large phone font
 * still grows the way the phone would grow it. A window of its own (a
 * dialog, a sheet, a menu) starts from the phone's density again, so
 * each one calls this inside it; calling it twice never scales twice.
 */
@Composable
fun ProvideAppTextScale(content: @Composable () -> Unit) {
    val scale = LocalAppTextScale.current
    val base = LocalDensity.current
    if (scale == 1f || base is AppTextDensity) {
        content()
        return
    }
    val scaled = remember(base, scale) { AppTextDensity(base, scale) }
    CompositionLocalProvider(LocalDensity provides scaled, content = content)
}

/**
 * A lyric size in sp that ignores App text size: the lyrics page and
 * its preview keep the size the reader chose in Text & spacing, still
 * following the phone's own font size.
 */
@Composable
@ReadOnlyComposable
fun lyricsSp(sp: Float): TextUnit = (sp / LocalAppTextScale.current).sp

/** The phone's density with text [scale] times larger. */
internal class AppTextDensity(private val base: Density, val scale: Float) : Density {
    override val density: Float get() = base.density
    override val fontScale: Float get() = base.fontScale * scale

    override fun TextUnit.toDp(): Dp {
        val unit = this
        if (unit.type != TextUnitType.Sp) return with(base) { unit.toDp() }
        val larger = (unit.value * scale).sp
        return with(base) { larger.toDp() }
    }

    override fun Dp.toSp(): TextUnit {
        val dp = this
        val phoneSp = with(base) { dp.toSp() }
        return (phoneSp.value / scale).sp
    }

    override fun equals(other: Any?): Boolean =
        other is AppTextDensity && other.base == base && other.scale == scale

    override fun hashCode(): Int = 31 * base.hashCode() + scale.hashCode()
}
