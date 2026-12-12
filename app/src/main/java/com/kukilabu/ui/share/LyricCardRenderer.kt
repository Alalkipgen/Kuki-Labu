package com.kukilabu.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

enum class LyricCardStyle(
    val label: String,
    val startColor: Int,
    val endColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val glowColor: Int,
) {
    MIDNIGHT(
        label = "Midnight",
        startColor = 0xFF0F172A.toInt(),
        endColor = 0xFF312E81.toInt(),
        textColor = 0xFFF8FAFC.toInt(),
        accentColor = 0xFF818CF8.toInt(),
        glowColor = 0x446366F1.toInt(),
    ),
    FOREST(
        label = "Emerald",
        startColor = 0xFF064E3B.toInt(),
        endColor = 0xFF0F1F1A.toInt(),
        textColor = 0xFFECFDF5.toInt(),
        accentColor = 0xFF34D399.toInt(),
        glowColor = 0x4410B981.toInt(),
    ),
    SUNSET(
        label = "Sunset",
        startColor = 0xFF7C2D12.toInt(),
        endColor = 0xFFEA580C.toInt(),
        textColor = 0xFFFFF7ED.toInt(),
        accentColor = 0xFFFDE68A.toInt(),
        glowColor = 0x44FB923C.toInt(),
    ),
    PAPER(
        label = "Parchment",
        startColor = 0xFFFAF6EE.toInt(),
        endColor = 0xFFEFE6D5.toInt(),
        textColor = 0xFF1F1A14.toInt(),
        accentColor = 0xFF9A3412.toInt(),
        glowColor = 0x33D97706.toInt(),
    ),
    FROSTED_GLASS(
        label = "Glass",
        startColor = 0xFFDBEAFE.toInt(),
        endColor = 0xFFE0E7FF.toInt(),
        textColor = 0xFF0F172A.toInt(),
        accentColor = 0xFF2563EB.toInt(),
        glowColor = 0x5538BDF8.toInt(),
    ),
    OBSIDIAN_NEON(
        label = "Neon",
        startColor = 0xFF05080F.toInt(),
        endColor = 0xFF111827.toInt(),
        textColor = 0xFFF8FAFC.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        glowColor = 0x4422D3EE.toInt(),
    ),
}

enum class LyricCardAspect(val width: Int, val height: Int, val shortLabel: String) {
    STORY(1080, 1920, "9:16 Story"),
    SQUARE(1080, 1080, "1:1 Post"),
    PORTRAIT(1080, 1350, "4:5 Portrait"),
}

/**
 * 100% offline Lyric Image Card renderer (9:16 Story / 1:1 Post / 4:5 Portrait).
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

        // Rich diagonal gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                style.startColor, style.endColor, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Ambient radial glow orb for Spotify-grade depth
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.82f, h * 0.18f, w * 0.65f,
                style.glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(w * 0.82f, h * 0.18f, w * 0.65f, glowPaint)

        val padX = 96f
        val contentWidth = (w - padX * 2).toInt()
        val topY = when (aspect) {
            LyricCardAspect.STORY -> 280f
            LyricCardAspect.PORTRAIT -> 180f
            LyricCardAspect.SQUARE -> 125f
        }
        val footerY = h - when (aspect) {
            LyricCardAspect.STORY -> 230f
            LyricCardAspect.PORTRAIT -> 165f
            LyricCardAspect.SQUARE -> 120f
        }

        // Subtle accent bar + opening quote mark
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(padX, topY, padX + 120f, topY, barPaint)

        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(style.accentColor), Color.green(style.accentColor), Color.blue(style.accentColor))
            textSize = 110f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", padX - 6f, topY + 108f, quotePaint)

        // Lyric body: auto-size downward so selected 1–5 lines fit cleanly
        val bodyTopLimit = topY + 112f
        val bodyBottomLimit = footerY - 64f
        val maxBodyHeight = (bodyBottomLimit - bodyTopLimit).coerceAtLeast(120f)
        var bodySize = when {
            lyricLines.length > 260 -> 44f
            lyricLines.length > 160 -> 52f
            else -> 62f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var bodyLayout: StaticLayout
        while (true) {
            bodyPaint.textSize = bodySize
            bodyLayout = StaticLayout.Builder
                .obtain(lyricLines, 0, lyricLines.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(16f, 1.18f)
                .build()
            if (bodyLayout.height <= maxBodyHeight || bodySize <= 26f) break
            bodySize -= 4f
        }

        val centeredTop = bodyTopLimit + (maxBodyHeight - bodyLayout.height) / 2f
        val bodyTop = centeredTop.coerceAtLeast(bodyTopLimit)
        canvas.save()
        canvas.clipRect(0f, bodyTopLimit, w.toFloat(), bodyBottomLimit)
        canvas.translate(padX, bodyTop)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Title & Kuki Labu attribution footer
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, Color.red(style.textColor), Color.green(style.textColor), Color.blue(style.textColor))
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(hymnTitle.take(42), padX, footerY, titlePaint)
        canvas.drawText(footerMeta.take(52), padX, footerY + 46f, metaPaint)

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
