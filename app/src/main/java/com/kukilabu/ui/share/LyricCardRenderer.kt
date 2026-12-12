package com.kukilabu.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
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
    SPOTIFY_OCEAN(
        label = "Ocean",
        startColor = 0xFF1B5682.toInt(),
        endColor = 0xFF0C2D48.toInt(),
        textColor = 0xFFFFFFFF.toInt(),
        accentColor = 0xFF7DD3FC.toInt(),
        glowColor = 0x4438BDF8.toInt(),
    ),
    MIDNIGHT(
        label = "Midnight",
        startColor = 0xFF1E1B4B.toInt(),
        endColor = 0xFF0F172A.toInt(),
        textColor = 0xFFF8FAFC.toInt(),
        accentColor = 0xFFA5B4FC.toInt(),
        glowColor = 0x446366F1.toInt(),
    ),
    FOREST(
        label = "Emerald",
        startColor = 0xFF065F46.toInt(),
        endColor = 0xFF0B221B.toInt(),
        textColor = 0xFFECFDF5.toInt(),
        accentColor = 0xFF34D399.toInt(),
        glowColor = 0x4410B981.toInt(),
    ),
    SUNSET(
        label = "Sunset",
        startColor = 0xFF9A3412.toInt(),
        endColor = 0xFFEA580C.toInt(),
        textColor = 0xFFFFF7ED.toInt(),
        accentColor = 0xFFFDE68A.toInt(),
        glowColor = 0x44FB923C.toInt(),
    ),
    SAKURA_ROSE(
        label = "Rose",
        startColor = 0xFF9D174D.toInt(),
        endColor = 0xFF4C0519.toInt(),
        textColor = 0xFFFFF1F2.toInt(),
        accentColor = 0xFFFBCFE8.toInt(),
        glowColor = 0x44F472B6.toInt(),
    ),
    ROYAL_GOLD(
        label = "Velvet",
        startColor = 0xFF3B1D5A.toInt(),
        endColor = 0xFF160B24.toInt(),
        textColor = 0xFFFEFCE8.toInt(),
        accentColor = 0xFFFACC15.toInt(),
        glowColor = 0x44EAB308.toInt(),
    ),
    PAPER(
        label = "Parchment",
        startColor = 0xFFFAF6EE.toInt(),
        endColor = 0xFFEFE6D5.toInt(),
        textColor = 0xFF1F1A14.toInt(),
        accentColor = 0xFF9A3412.toInt(),
        glowColor = 0x33D97706.toInt(),
    ),
    OBSIDIAN_NEON(
        label = "Neon",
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
 * 100% offline Spotify-style Lyric Image Card renderer (9:16 / 1:1 / 4:5).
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
        hymnNumber: Int? = null,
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

        // Subtle ambient radial glow orb
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.84f, h * 0.16f, w * 0.65f,
                style.glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(w * 0.84f, h * 0.16f, w * 0.65f, glowPaint)

        val padX = 88f
        val contentWidth = (w - padX * 2).toInt()
        val headerY = when (aspect) {
            LyricCardAspect.STORY -> 220f
            LyricCardAspect.PORTRAIT -> 130f
            LyricCardAspect.SQUARE -> 96f
        }
        val brandY = h - when (aspect) {
            LyricCardAspect.STORY -> 170f
            LyricCardAspect.PORTRAIT -> 110f
            LyricCardAspect.SQUARE -> 88f
        }

        // Top Spotify-style header: mini rounded-square hymn badge + Title + Subtitle
        val badgeSize = 104f
        val badgeRect = RectF(padX, headerY, padX + badgeSize, headerY + badgeSize)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                48,
                Color.red(style.accentColor),
                Color.green(style.accentColor),
                Color.blue(style.accentColor),
            )
        }
        val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(
                140,
                Color.red(style.accentColor),
                Color.green(style.accentColor),
                Color.blue(style.accentColor),
            )
        }
        canvas.drawRoundRect(badgeRect, 22f, 22f, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 22f, 22f, badgeBorderPaint)

        val badgeLabel = hymnNumber?.let { "#$it" } ?: "♪"
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
            textSize = if (badgeLabel.length > 3) 34f else 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = badgeTextPaint.fontMetrics
        val badgeCenterY = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(badgeLabel, badgeRect.centerX(), badgeCenterY, badgeTextPaint)

        val headerTextX = padX + badgeSize + 28f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, Color.red(style.textColor), Color.green(style.textColor), Color.blue(style.textColor))
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(hymnTitle.take(30), headerTextX, headerY + 46f, titlePaint)
        canvas.drawText(footerMeta.take(40), headerTextX, headerY + 90f, subPaint)

        // Center Spotify-style BIG bold lyric lines
        val bodyTopLimit = headerY + badgeSize + 72f
        val bodyBottomLimit = brandY - 90f
        val maxBodyHeight = (bodyBottomLimit - bodyTopLimit).coerceAtLeast(140f)
        var bodySize = when {
            lyricLines.length > 260 -> 46f
            lyricLines.length > 160 -> 56f
            else -> 68f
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
                .setLineSpacing(18f, 1.15f)
                .build()
            if (bodyLayout.height <= maxBodyHeight || bodySize <= 28f) break
            bodySize -= 4f
        }

        val centeredTop = bodyTopLimit + (maxBodyHeight - bodyLayout.height) / 2f
        val bodyTop = centeredTop.coerceAtLeast(bodyTopLimit)
        canvas.save()
        canvas.clipRect(0f, bodyTopLimit, w.toFloat(), bodyBottomLimit)
        canvas.translate(padX, bodyTop)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Bottom-left Spotify-style branding badge: circle + music note + "Kuki Labu"
        val dotRadius = 24f
        val dotCenterX = padX + dotRadius
        val dotCenterY = brandY
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
        }
        canvas.drawCircle(dotCenterX, dotCenterY, dotRadius, dotPaint)

        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.endColor
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val nfm = notePaint.fontMetrics
        canvas.drawText("♪", dotCenterX, dotCenterY - (nfm.ascent + nfm.descent) / 2f, notePaint)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bfm = brandPaint.fontMetrics
        canvas.drawText(
            "Kuki Labu",
            padX + dotRadius * 2f + 18f,
            dotCenterY - (bfm.ascent + bfm.descent) / 2f,
            brandPaint,
        )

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
        hymnNumber: Int? = null,
    ): File {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "kuki_labu_card.png")
        val bitmap = renderBitmap(lyricLines, hymnTitle, footerMeta, style, aspect, hymnNumber)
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
        hymnNumber: Int? = null,
    ) {
        val file = renderToCacheFile(context, lyricLines, hymnTitle, footerMeta, style, aspect, hymnNumber)
        launchShareIntent(context, file)
    }
}
