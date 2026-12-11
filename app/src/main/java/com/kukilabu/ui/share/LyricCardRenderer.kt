package com.kukilabu.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

enum class LyricCardStyle(
    val startColor: Int,
    val endColor: Int,
    val textColor: Int,
    val accentColor: Int,
) {
    MIDNIGHT(0xFF0F172A.toInt(), 0xFF1E1B4B.toInt(), 0xFFF8FAFC.toInt(), 0xFF818CF8.toInt()),
    FOREST(0xFF0F1F1A.toInt(), 0xFF1B3A2F.toInt(), 0xFFECFDF5.toInt(), 0xFF6EE7B7.toInt()),
    SUNSET(0xFFFFF7ED.toInt(), 0xFFFED7AA.toInt(), 0xFF291810.toInt(), 0xFFC2410C.toInt()),
    PAPER(0xFFFCFCF7.toInt(), 0xFFF3F2EA.toInt(), 0xFF1A1A1A.toInt(), 0xFF315C2B.toInt()),
}

enum class LyricCardAspect(val width: Int, val height: Int) {
    STORY(1080, 1920),
    SQUARE(1080, 1080),
}

/**
 * 100% offline Lyric Image Card renderer (9:16 Story / 1:1 Square).
 * Renders crisp PNGs directly to app cache and opens the Android share sheet
 * via FileProvider — zero network permissions required.
 */
object LyricCardRenderer {
    fun renderBitmap(
        lyricLines: String,
        hymnTitle: String,
        footerMeta: String,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
    ): Bitmap {
        val w = aspect.width
        val h = aspect.height
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                style.startColor, style.endColor, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val padX = 96f
        val contentWidth = (w - padX * 2).toInt()

        // Subtle accent bar at top
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
        }
        val topY = if (aspect == LyricCardAspect.STORY) 300f else 130f
        val footerY = h - if (aspect == LyricCardAspect.STORY) 220f else 120f
        canvas.drawLine(padX, topY, padX + 120f, topY, barPaint)

        // Lyric body: auto-size downward so long stanzas fit above the footer
        val bodyTopLimit = topY + 60f
        val bodyBottomLimit = footerY - 56f
        val maxBodyHeight = (bodyBottomLimit - bodyTopLimit).coerceAtLeast(120f)
        var bodySize = when {
            lyricLines.length > 260 -> 42f
            lyricLines.length > 160 -> 50f
            else -> 58f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        var bodyLayout: StaticLayout
        while (true) {
            bodyPaint.textSize = bodySize
            bodyLayout = StaticLayout.Builder
                .obtain(lyricLines, 0, lyricLines.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(14f, 1.15f)
                .build()
            if (bodyLayout.height <= maxBodyHeight || bodySize <= 24f) break
            bodySize -= 4f
        }

        val centeredTop = bodyTopLimit + (maxBodyHeight - bodyLayout.height) / 2f
        val bodyTop = centeredTop.coerceAtLeast(bodyTopLimit)
        canvas.save()
        canvas.clipRect(0f, bodyTopLimit, w.toFloat(), bodyBottomLimit)
        canvas.translate(padX, bodyTop)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Title & Kuki-Labu attribution footer
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, Color.red(style.textColor), Color.green(style.textColor), Color.blue(style.textColor))
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(hymnTitle.take(42), padX, footerY, titlePaint)
        canvas.drawText(footerMeta.take(48), padX, footerY + 46f, metaPaint)

        return bitmap
    }

    /** Renders the card PNG to app cache (safe to call on Dispatchers.IO). */
    fun renderToCacheFile(
        context: Context,
        lyricLines: String,
        hymnTitle: String,
        footerMeta: String,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
    ): File {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "kuki_labu_card.png")
        val bitmap = renderBitmap(lyricLines, hymnTitle, footerMeta, style, aspect)
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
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

    fun shareCard(
        context: Context,
        lyricLines: String,
        hymnTitle: String,
        footerMeta: String,
        style: LyricCardStyle,
        aspect: LyricCardAspect,
    ) {
        val file = renderToCacheFile(context, lyricLines, hymnTitle, footerMeta, style, aspect)
        launchShareIntent(context, file)
    }
}
