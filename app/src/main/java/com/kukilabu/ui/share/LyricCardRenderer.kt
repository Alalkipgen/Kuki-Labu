package com.kukilabu.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.ReplacementSpan
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.core.graphics.PathParser
import com.kukilabu.app.R
import com.kukilabu.domain.RepeatMarks.GroupPart
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** A card colour; [nameRes] is its name in the sheet (strings.xml). */
enum class LyricCardStyle(
    @StringRes val nameRes: Int,
    val startColor: Int,
    val endColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val glowColor: Int,
) {
    SPOTIFY_OCEAN(
        nameRes = R.string.lyric_card_colour_ocean,
        startColor = 0xFF1B5682.toInt(),
        endColor = 0xFF0C2D48.toInt(),
        textColor = 0xFFFFFFFF.toInt(),
        accentColor = 0xFF7DD3FC.toInt(),
        glowColor = 0x4438BDF8.toInt(),
    ),
    MIDNIGHT(
        nameRes = R.string.lyric_card_colour_midnight,
        startColor = 0xFF1E1B4B.toInt(),
        endColor = 0xFF0F172A.toInt(),
        textColor = 0xFFF8FAFC.toInt(),
        accentColor = 0xFFA5B4FC.toInt(),
        glowColor = 0x446366F1.toInt(),
    ),
    FOREST(
        nameRes = R.string.lyric_card_colour_emerald,
        startColor = 0xFF065F46.toInt(),
        endColor = 0xFF0B221B.toInt(),
        textColor = 0xFFECFDF5.toInt(),
        accentColor = 0xFF34D399.toInt(),
        glowColor = 0x4410B981.toInt(),
    ),
    SUNSET(
        nameRes = R.string.lyric_card_colour_sunset,
        startColor = 0xFF9A3412.toInt(),
        endColor = 0xFFEA580C.toInt(),
        textColor = 0xFFFFF7ED.toInt(),
        accentColor = 0xFFFDE68A.toInt(),
        glowColor = 0x44FB923C.toInt(),
    ),
    SAKURA_ROSE(
        nameRes = R.string.lyric_card_colour_rose,
        startColor = 0xFF9D174D.toInt(),
        endColor = 0xFF4C0519.toInt(),
        textColor = 0xFFFFF1F2.toInt(),
        accentColor = 0xFFFBCFE8.toInt(),
        glowColor = 0x44F472B6.toInt(),
    ),
    ROYAL_GOLD(
        nameRes = R.string.lyric_card_colour_velvet,
        startColor = 0xFF3B1D5A.toInt(),
        endColor = 0xFF160B24.toInt(),
        textColor = 0xFFFEFCE8.toInt(),
        accentColor = 0xFFFACC15.toInt(),
        glowColor = 0x44EAB308.toInt(),
    ),
    PAPER(
        nameRes = R.string.lyric_card_colour_parchment,
        startColor = 0xFFFAF6EE.toInt(),
        endColor = 0xFFEFE6D5.toInt(),
        textColor = 0xFF1F1A14.toInt(),
        accentColor = 0xFF9A3412.toInt(),
        glowColor = 0x33D97706.toInt(),
    ),
    OBSIDIAN_NEON(
        nameRes = R.string.lyric_card_colour_neon,
        startColor = 0xFF090D16.toInt(),
        endColor = 0xFF111827.toInt(),
        textColor = 0xFFF8FAFC.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        glowColor = 0x4422D3EE.toInt(),
    ),
}

enum class LyricCardAspect(val width: Int, val height: Int, val shortLabel: String) {
    STORY(1080, 1920, "9:16"),
    SQUARE(1080, 1080, "1:1"),
    PORTRAIT(1080, 1350, "4:5"),
}

/**
 * The offline lyric card renderer (4:5 Post · 9:16 Story · 1:1 Square,
 * docs/DESIGN.md, Lyric card): the number badge, a title of up to two
 * lines and the book · section line, the lyrics at the biggest size that
 * fits beside an accent bar, then a divider, the sol-fa pill and a small
 * "Kuki Labu" wordmark. The sheet's preview draws through this same code
 * at a smaller [scale], so what the sheet shows is what gets shared
 * (D-48). Shares through FileProvider; no network permission needed.
 */
object LyricCardRenderer {
    /** The Material "music note" glyph (24 × 24 viewport), drawn in the sol-fa pill. */
    private const val NOTE_PATH =
        "M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z"

    /**
     * Draws the card. [subtitle] is the book · section line (upper-cased
     * here), [solfa] the display form ("Doh is C · m") or null for none.
     * [scale] shrinks the whole card for the sheet's preview; 1 is the
     * full 1080-wide image that gets shared. [repeatBadge] labels a repeat
     * mark's badge ("×%1$d", strings.xml).
     */
    fun renderBitmap(
        lyricLines: String,
        hymnTitle: String,
        subtitle: String,
        solfa: String?,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
        repeatBadge: String,
        hymnNumber: Int? = null,
        scale: Float = 1f,
    ): Bitmap {
        val w = aspect.width.toFloat()
        val h = aspect.height.toFloat()
        val bw = (w * scale).roundToInt().coerceAtLeast(1)
        val bh = (h * scale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(bw / w, bh / h)
        draw(canvas, w, h, lyricLines, hymnTitle, subtitle, solfa, style, aspect, repeatBadge, hymnNumber)
        return bitmap
    }

    private fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        lyricLines: String,
        hymnTitle: String,
        subtitle: String,
        solfa: String?,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
        repeatBadge: String,
        hymnNumber: Int?,
    ) {
        val m = LyricCardLayout.metrics(aspect)
        val light = style == LyricCardStyle.PAPER
        val bold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val pad = LyricCardLayout.SIDE_PAD
        val contentRight = w - pad

        drawBackground(canvas, w, h, style)

        // Header: the number badge, then the title (two lines at most) and the book · section line.
        val top = m.padTop
        val badge = RectF(pad, top, pad + LyricCardLayout.BADGE, top + LyricCardLayout.BADGE)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (light) withAlpha(style.accentColor, 0.07f) else withAlpha(Color.WHITE, 0.14f)
        }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2f
            color = if (light) withAlpha(style.accentColor, 0.22f) else withAlpha(Color.WHITE, 0.30f)
        }
        val r = LyricCardLayout.BADGE_RADIUS
        canvas.drawRoundRect(badge, r, r, badgeFill)
        canvas.drawRoundRect(RectF(badge.left + 1f, badge.top + 1f, badge.right - 1f, badge.bottom - 1f), r - 1f, r - 1f, badgeBorder)
        val badgeLabel = hymnNumber?.let { "#$it" } ?: "♪"
        val badgePaint = textPaint(style.textColor, LyricCardLayout.badgeTextPx(badgeLabel), bold, letterSpacingPx = -1f).apply {
            textAlign = Paint.Align.CENTER
        }
        drawCentered(canvas, badgeLabel, badge.centerX(), badge.centerY(), badgePaint)

        val titleX = badge.right + LyricCardLayout.BADGE_GAP
        val titleWidth = (contentRight - titleX).toInt()
        val titlePaint = textPaint(style.textColor, LyricCardLayout.TITLE_PX, bold, letterSpacingPx = -0.5f)
        val titleLines = wrap(hymnTitle.trim(), titlePaint, titleWidth, LyricCardLayout.TITLE_MAX_LINES)
        val titleLineH = LyricCardLayout.TITLE_PX * LyricCardLayout.TITLE_LINE_HEIGHT
        val titleTop = top + 2f
        drawLines(canvas, titleLines, titleX, titleTop, titleLineH, titlePaint)

        val subPaint = textPaint(style.accentColor, LyricCardLayout.SUBTITLE_PX, bold, letterSpacingPx = 4f)
        val subTop = titleTop + titleLines.size * titleLineH + LyricCardLayout.SUBTITLE_GAP
        val subLineH = subPaint.fontSpacing
        val subText = TextUtils.ellipsize(subtitle.uppercase(), subPaint, titleWidth.toFloat(), TextUtils.TruncateAt.END).toString()
        if (subText.isNotEmpty()) drawLines(canvas, listOf(subText), titleX, subTop, subLineH, subPaint)
        val headerBottom = maxOf(badge.bottom, subTop + subLineH)

        // Footer: a divider, the sol-fa pill (when the hymn has one) and the small wordmark.
        val wordPaint = textPaint(withAlpha(style.textColor, LyricCardLayout.WORDMARK_ALPHA), LyricCardLayout.WORDMARK_PX, bold, letterSpacingPx = 1f).apply {
            textAlign = Paint.Align.RIGHT
        }
        val hasPill = !solfa.isNullOrBlank()
        val rowH = if (hasPill) LyricCardLayout.PILL_HEIGHT else wordPaint.fontSpacing
        val footerTop = h - m.padBottom - rowH - LyricCardLayout.FOOTER_TOP
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(style.accentColor, 0.45f) }
        canvas.drawRoundRect(RectF(pad, footerTop, contentRight, footerTop + LyricCardLayout.DIVIDER), 2f, 2f, divider)
        val rowCenter = footerTop + LyricCardLayout.FOOTER_TOP + rowH / 2f
        val wordmark = "Kuki Labu"
        drawCentered(canvas, wordmark, contentRight, rowCenter, wordPaint)
        if (hasPill) {
            val pillPaint = textPaint(style.textColor, LyricCardLayout.PILL_TEXT_PX, bold)
            val iconSize = 44f
            val maxText = (contentRight - pad) - wordPaint.measureText(wordmark) - 24f - (28f + iconSize + 18f + 36f)
            val label = TextUtils.ellipsize(solfa!!.trim(), pillPaint, maxText.coerceAtLeast(0f), TextUtils.TruncateAt.END).toString()
            val pillW = 28f + iconSize + 18f + pillPaint.measureText(label) + 36f
            val pill = RectF(pad, rowCenter - LyricCardLayout.PILL_HEIGHT / 2f, pad + pillW, rowCenter + LyricCardLayout.PILL_HEIGHT / 2f)
            val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (light) withAlpha(style.accentColor, 0.08f) else withAlpha(Color.WHITE, 0.13f)
            }
            canvas.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, pillFill)
            drawNote(canvas, pill.left + 28f, rowCenter - iconSize / 2f, iconSize, style.accentColor)
            drawCentered(canvas, label, pill.left + 28f + iconSize + 18f, rowCenter, pillPaint)
        }

        // Lyrics: the biggest size that fits between header and footer, centred; at the smallest
        // size a section that still does not fit starts at the top and fades out at the bottom.
        // Repeat marks are badges and a repeated group has a bar, as in the reader (D-203).
        val bodyTop = headerBottom + LyricCardLayout.BODY_TOP_GAP
        val bodyBottom = footerTop - LyricCardLayout.BODY_BOTTOM_GAP
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(1f)
        val lyricX = pad + LyricCardLayout.LYRIC_INDENT
        val lyricWidth = (contentRight - lyricX).toInt()
        val text = lyricLines.trim()
        val cardLines = if (text.isEmpty()) emptyList() else LyricCardLayout.cardLines(text.lines()) { repeatBadge.format(it) }
        fun lyricPaint(px: Int) = textPaint(style.textColor, px.toFloat(), bold, letterSpacingPx = -0.3f)
        fun blockHeight(px: Int) = lyricRows(cardLines, lyricPaint(px), lyricWidth).size * px * LyricCardLayout.LYRIC_LINE_HEIGHT
        val px = LyricCardLayout.fitLyricPx(m.startLyricPx) { blockHeight(it) <= bodyH }
        val paint = lyricPaint(px)
        val lines = lyricRows(cardLines, paint, lyricWidth)
        val lineH = px * LyricCardLayout.LYRIC_LINE_HEIGHT
        val blockH = lines.size * lineH
        val fits = blockH <= bodyH
        val blockTop = if (fits) bodyTop + (bodyH - blockH) / 2f else bodyTop
        val shownH = minOf(blockH, bodyH)
        val layer = canvas.saveLayer(0f, bodyTop, w, bodyBottom, null)
        canvas.clipRect(0f, bodyTop, w, bodyBottom)
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(style.accentColor, 0.9f) }
        if (shownH > 20f) {
            canvas.drawRoundRect(RectF(pad, blockTop + 10f, pad + LyricCardLayout.ACCENT_BAR, blockTop + shownH - 10f), 5f, 5f, bar)
        }
        drawLyricRows(canvas, lines, lyricX, blockTop, lineH, paint, style)
        if (!fits) {
            val fadeH = minOf(140f, bodyH / 3f)
            val fade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, bodyBottom - fadeH, 0f, bodyBottom, Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            canvas.drawRect(0f, bodyBottom - fadeH, w, bodyBottom, fade)
        }
        canvas.restoreToCount(layer)
    }

    /** The 160° gradient with a soft glow top-right and bottom-left (the mockup's card background). */
    private fun drawBackground(canvas: Canvas, w: Float, h: Float, style: LyricCardStyle) {
        val angle = Math.toRadians(160.0)
        val dx = sin(angle).toFloat()
        val dy = -cos(angle).toFloat()
        val half = (abs(w * dx) + abs(h * dy)) / 2f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                w / 2f - dx * half, h / 2f - dy * half, w / 2f + dx * half, h / 2f + dy * half,
                style.startColor, style.endColor, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, bg)
        glow(canvas, w, h, 0.88f, 0.06f, 0.46f, style.glowColor)
        glow(canvas, w, h, 0.06f, 0.96f, 0.42f, style.glowColor)
    }

    private fun glow(canvas: Canvas, w: Float, h: Float, fx: Float, fy: Float, reach: Float, color: Int) {
        val cx = w * fx
        val cy = h * fy
        // CSS "circle at x y" reaches the farthest corner; the glow fades out at [reach] of that.
        val far = maxOf(hypot(cx, cy), hypot(w - cx, cy), hypot(cx, h - cy), hypot(w - cx, h - cy))
        val radius = far * reach
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, radius, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawNote(canvas: Canvas, left: Float, top: Float, size: Float, color: Int) {
        val path = PathParser.createPathFromPathData(NOTE_PATH)
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(size / 24f, size / 24f)
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        canvas.restore()
    }

    private fun textPaint(color: Int, px: Float, typeface: Typeface, letterSpacingPx: Float = 0f) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = px
            this.typeface = typeface
            letterSpacing = letterSpacingPx / px
        }

    /** Wraps [text] (its own line breaks kept) to [width]; past [maxLines] the last line ends in "…". */
    private fun wrap(text: String, paint: TextPaint, width: Int, maxLines: Int = Int.MAX_VALUE): List<String> {
        if (text.isEmpty() || width <= 0) return emptyList()
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
        if (maxLines != Int.MAX_VALUE) {
            builder.setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END)
        }
        val layout = builder.build()
        return (0 until layout.lineCount).map { i ->
            val start = layout.getLineStart(i)
            val ellipsis = layout.getEllipsisCount(i)
            if (ellipsis > 0) {
                text.substring(start, start + layout.getEllipsisStart(i)).trimEnd() + "…"
            } else {
                text.substring(start, layout.getLineEnd(i)).trimEnd()
            }
        }
    }

    /** One wrapped row of a lyric line: [line]'s text from [start] to [end], and whether it is the line's first or last row. */
    private class LyricRow(val line: LyricCardLayout.CardLine, val start: Int, val end: Int, val first: Boolean, val last: Boolean)

    /** Holds a badge's room while a line wraps; the badge is drawn with its row. */
    private class BadgeRoom(private val width: Int) : ReplacementSpan() {
        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (fm != null) paint.getFontMetricsInt(fm)
            return width
        }

        override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) = Unit
    }

    /** Wraps each of [lines] to [width] at [paint]'s size, a badge as wide as it is drawn; an empty line is one empty row. */
    private fun lyricRows(lines: List<LyricCardLayout.CardLine>, paint: TextPaint, width: Int): List<LyricRow> {
        if (width <= 0) return emptyList()
        val badgeWidth = (paint.textSize * LyricCardLayout.REPEAT_BADGE_WIDTH).roundToInt()
        return lines.flatMap { line ->
            if (line.text.isBlank()) return@flatMap listOf(LyricRow(line, 0, 0, first = true, last = true))
            val text = SpannableString(line.text)
            line.badges.forEach { text.setSpan(BadgeRoom(badgeWidth), it.first, it.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build()
            (0 until layout.lineCount).map { i ->
                val start = layout.getLineStart(i)
                var end = layout.getLineEnd(i)
                while (end > start && line.text[end - 1].let { it == ' ' || it == '\n' }) end--
                LyricRow(line, start, end, first = i == 0, last = i == layout.lineCount - 1)
            }
        }
    }

    /**
     * Draws the lyric [rows] from [top] like [drawLines], each badge an
     * accent pill with its label, and beside a repeated group's rows a bar
     * in the indent from a little below its first line's top to a little
     * above its last line's bottom.
     */
    private fun drawLyricRows(canvas: Canvas, rows: List<LyricRow>, x: Float, top: Float, lineH: Float, paint: TextPaint, style: LyricCardStyle) {
        val fm = paint.fontMetrics
        val offset = (lineH - (fm.descent - fm.ascent)) / 2f - fm.ascent
        val badgeW = paint.textSize * LyricCardLayout.REPEAT_BADGE_WIDTH
        val badgeH = paint.textSize * LyricCardLayout.REPEAT_BADGE_HEIGHT
        val light = style == LyricCardStyle.PAPER
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(style.accentColor, if (light) 0.12f else 0.18f) }
        val badgeText = textPaint(style.accentColor, paint.textSize * LyricCardLayout.REPEAT_BADGE_TEXT, paint.typeface).apply {
            textAlign = Paint.Align.CENTER
        }
        val groupBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(style.accentColor, 0.6f) }
        val barX = x - LyricCardLayout.GROUP_BAR_GAP - LyricCardLayout.GROUP_BAR
        rows.forEachIndexed { i, row ->
            val rowTop = top + i * lineH
            val baseline = rowTop + offset
            val part = row.line.group
            if (part != GroupPart.NONE) {
                val opens = row.first && (part == GroupPart.START || part == GroupPart.ALONE)
                val closes = row.last && (part == GroupPart.END || part == GroupPart.ALONE)
                val barTop = if (opens) rowTop + lineH * 0.15f else rowTop
                val barBottom = if (closes) rowTop + lineH * 0.85f else rowTop + lineH
                canvas.drawRect(barX, barTop, barX + LyricCardLayout.GROUP_BAR, barBottom, groupBar)
            }
            val text = row.line.text
            var at = row.start
            var cx = x
            row.line.badges.filter { it.first >= row.start && it.last < row.end }.forEach { badge ->
                if (badge.first > at) {
                    canvas.drawText(text, at, badge.first, cx, baseline, paint)
                    cx += paint.measureText(text, at, badge.first)
                }
                val centerY = baseline + (fm.ascent + fm.descent) / 2f
                val pill = RectF(cx, centerY - badgeH / 2f, cx + badgeW, centerY + badgeH / 2f)
                canvas.drawRoundRect(pill, badgeH / 2f, badgeH / 2f, badgeFill)
                drawCentered(canvas, text.substring(badge.first, badge.last + 1), pill.centerX(), centerY, badgeText)
                cx += badgeW
                at = badge.last + 1
            }
            if (row.end > at) canvas.drawText(text, at, row.end, cx, baseline, paint)
        }
    }

    /** Draws [lines] from [top], each [lineH] tall with its glyphs centred in the line (CSS line-height). */
    private fun drawLines(canvas: Canvas, lines: List<String>, x: Float, top: Float, lineH: Float, paint: TextPaint) {
        val fm = paint.fontMetrics
        val offset = (lineH - (fm.descent - fm.ascent)) / 2f - fm.ascent
        lines.forEachIndexed { i, line -> canvas.drawText(line, x, top + i * lineH + offset, paint) }
    }

    private fun drawCentered(canvas: Canvas, text: String, x: Float, centerY: Float, paint: Paint) {
        val fm = paint.fontMetrics
        canvas.drawText(text, x, centerY - (fm.ascent + fm.descent) / 2f, paint)
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        Color.argb((Color.alpha(color) * alpha).roundToInt(), Color.red(color), Color.green(color), Color.blue(color))

    /** Renders the full-size card PNG to app cache (safe to call on Dispatchers.IO). */
    fun renderToCacheFile(
        context: Context,
        lyricLines: String,
        hymnTitle: String,
        subtitle: String,
        solfa: String?,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
        repeatBadge: String,
        hymnNumber: Int? = null,
    ): File {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "kuki_labu_card.png")
        val bitmap = renderBitmap(lyricLines, hymnTitle, subtitle, solfa, style, aspect, repeatBadge, hymnNumber)
        try {
            val written = FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (!written) throw IOException("could not write the card image")
        } finally {
            bitmap.recycle()
        }
        return file
    }

    /** Opens the Android share sheet for a previously rendered card file (call on Main). */
    fun launchShareIntent(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }
}
