package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.ReplayRank
import com.example.data.ReplaySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class VibeMintCardType(val label: String) {
    SUMMARY("Resumen anual"),
    TOP_ARTIST("Artista #1"),
    TOP_SONG("Canción #1"),
    TOP_ALBUM("Álbum #1"),
    TOP_5("Top 5"),
    PERSONALITY("Personalidad")
}

object VibeMintShareCard {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    suspend fun exportAndShare(
        context: Context,
        type: VibeMintCardType,
        year: Int,
        summary: ReplaySummary,
        albums: List<ReplayRank>,
        artistAvatars: Map<String, String>
    ): Boolean {
        val shareFile = withContext(Dispatchers.IO) {
            runCatching {
                val artUrl = when (type) {
                    VibeMintCardType.TOP_ARTIST -> summary.artists.firstOrNull()?.let {
                        artistAvatars[it.name.lowercase()] ?: it.track.thumbnailUrl
                    }
                    VibeMintCardType.TOP_SONG -> summary.songs.firstOrNull()?.track?.thumbnailUrl
                    VibeMintCardType.TOP_ALBUM -> albums.firstOrNull()?.track?.thumbnailUrl
                    VibeMintCardType.SUMMARY -> summary.songs.firstOrNull()?.track?.thumbnailUrl
                    else -> null
                }
                val artwork = artUrl?.let { fetchBitmap(it) }
                val bmp = renderCard(type, year, summary, albums, artwork)
                val dir = File(context.cacheDir, "vibemint_cards").apply { mkdirs() }
                dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
                val outFile = File(dir, "vibemint_${year}_${type.name.lowercase()}.png")
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
                }
                bmp.recycle()
                artwork?.recycle()
                outFile
            }.getOrNull()
        } ?: return false

        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )
            val shareText = "Mi VIBEATS VibeMint $year · ${type.label}"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                this.type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Compartir ${type.label}"))
            true
        }.getOrDefault(false)
    }

    private fun fetchBitmap(urlStr: String): Bitmap? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun renderCard(
        type: VibeMintCardType,
        year: Int,
        summary: ReplaySummary,
        albums: List<ReplayRank>,
        artwork: Bitmap?
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val (cTop, cMid, cBot, glowA, glowB) = when (type) {
            VibeMintCardType.SUMMARY -> listOf(0xFF2B1059, 0xFF7B1554, 0xFF090712, 0xFFFF4D8D, 0xFF00E5FF)
            VibeMintCardType.TOP_ARTIST -> listOf(0xFF0B3F66, 0xFF0E6872, 0xFF061019, 0xFF00E5FF, 0xFF2979FF)
            VibeMintCardType.TOP_SONG -> listOf(0xFF82192E, 0xFFB24916, 0xFF10070B, 0xFFFFB300, 0xFFFF2E63)
            VibeMintCardType.TOP_ALBUM -> listOf(0xFF102A68, 0xFF135C52, 0xFF070D16, 0xFF40C4FF, 0xFF69F0AE)
            VibeMintCardType.TOP_5 -> listOf(0xFF33146E, 0xFF6B1E9C, 0xFF090616, 0xFFD500F9, 0xFF651FFF)
            VibeMintCardType.PERSONALITY -> listOf(0xFF7C1C38, 0xFFB43D18, 0xFF0F080E, 0xFFFF6D3B, 0xFFE91E63)
        }.map { it.toInt() }

        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), intArrayOf(cTop, cMid, cBot), floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val orbPaintA = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(WIDTH * 0.22f, HEIGHT * 0.22f, WIDTH * 0.85f, intArrayOf(glowA and 0x00FFFFFF or 0x66000000, 0x00000000), null, Shader.TileMode.CLAMP)
        }
        val orbPaintB = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(WIDTH * 0.82f, HEIGHT * 0.78f, WIDTH * 0.85f, intArrayOf(glowB and 0x00FFFFFF or 0x55000000, 0x00000000), null, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(WIDTH * 0.22f, HEIGHT * 0.22f, WIDTH * 0.85f, orbPaintA)
        canvas.drawCircle(WIDTH * 0.82f, HEIGHT * 0.78f, WIDTH * 0.85f, orbPaintB)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteRegular = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        // Brand Header
        whiteBold.textSize = 44f
        canvas.drawText("VIBEATS", 88f, 150f, whiteBold)
        whiteRegular.textSize = 34f
        canvas.drawText("VIBEMINT $year  ·  ${type.label.uppercase()}", 88f, 206f, whiteRegular)

        when (type) {
            VibeMintCardType.TOP_ARTIST -> {
                val top = summary.artists.firstOrNull()
                drawArtFrame(canvas, artwork, 240f, 320f, 600f, 300f, glowA)
                whiteRegular.textSize = 38f
                canvas.drawText("MI ARTISTA #1", 88f, 1070f, whiteRegular)
                whiteBold.textSize = 96f
                canvas.drawText(ellipsize(top?.name ?: "Sin datos", 18), 88f, 1185f, whiteBold)
                whiteRegular.textSize = 44f
                canvas.drawText("${top?.count ?: 0} reproducciones · ${top?.sharePercent ?: 0}% de mi año", 88f, 1265f, whiteRegular)
            }
            VibeMintCardType.TOP_SONG -> {
                val top = summary.songs.firstOrNull()
                drawArtFrame(canvas, artwork, 220f, 310f, 640f, 56f, glowA)
                whiteRegular.textSize = 38f
                canvas.drawText("MI HIMNO #1", 88f, 1090f, whiteRegular)
                whiteBold.textSize = 86f
                canvas.drawText(ellipsize(top?.name ?: "Sin datos", 20), 88f, 1200f, whiteBold)
                whiteRegular.textSize = 46f
                canvas.drawText(ellipsize(top?.subtitle ?: "", 28), 88f, 1275f, whiteRegular)
                canvas.drawText("${top?.count ?: 0} reproducciones", 88f, 1345f, whiteRegular)
            }
            VibeMintCardType.TOP_ALBUM -> {
                val top = albums.firstOrNull()
                drawArtFrame(canvas, artwork, 220f, 310f, 640f, 52f, glowA)
                whiteRegular.textSize = 38f
                canvas.drawText("ÁLBUM MÁS ESCUCHADO", 88f, 1090f, whiteRegular)
                whiteBold.textSize = 80f
                canvas.drawText(ellipsize(top?.name ?: "Por descubrir", 22), 88f, 1200f, whiteBold)
                whiteRegular.textSize = 46f
                canvas.drawText(ellipsize(top?.subtitle ?: "", 28), 88f, 1275f, whiteRegular)
                canvas.drawText("${top?.count ?: 0} reproducciones verificadas", 88f, 1345f, whiteRegular)
            }
            VibeMintCardType.TOP_5 -> {
                whiteBold.textSize = 68f
                canvas.drawText("Mi Top 5 de $year", 88f, 340f, whiteBold)
                val rows = summary.songs.take(5)
                var y = 460f
                if (rows.isEmpty()) {
                    whiteRegular.textSize = 44f
                    canvas.drawText("Aún sin canciones registradas.", 88f, y, whiteRegular)
                } else {
                    rows.forEachIndexed { idx, r ->
                        val rect = RectF(84f, y - 62f, WIDTH - 84f, y + 66f)
                        canvas.drawRoundRect(rect, 34f, 34f, cardFill)
                        canvas.drawRoundRect(rect, 34f, 34f, cardStroke)
                        whiteBold.textSize = 54f
                        canvas.drawText("${idx + 1}", 126f, y + 18f, whiteBold)
                        whiteBold.textSize = 44f
                        canvas.drawText(ellipsize(r.name, 26), 205f, y - 4f, whiteBold)
                        whiteRegular.textSize = 34f
                        canvas.drawText("${ellipsize(r.subtitle, 28)} · ${r.count} plays", 205f, y + 40f, whiteRegular)
                        y += 162f
                    }
                }
            }
            VibeMintCardType.PERSONALITY -> {
                whiteRegular.textSize = 38f
                canvas.drawText("MI PERSONALIDAD MUSICAL", 88f, 460f, whiteRegular)
                whiteBold.textSize = 92f
                canvas.drawText(ellipsize(summary.personality.archetype, 18), 88f, 590f, whiteBold)
                drawWrappedText(canvas, summary.personality.description, 88f, 700f, WIDTH - 176f, whiteRegular.apply { textSize = 44f }, 64f)
                var chipY = 1090f
                summary.personality.traits.take(4).forEach { tr ->
                    val rect = RectF(88f, chipY, WIDTH - 88f, chipY + 96f)
                    canvas.drawRoundRect(rect, 48f, 48f, cardFill)
                    canvas.drawRoundRect(rect, 48f, 48f, cardStroke)
                    whiteBold.textSize = 40f
                    canvas.drawText(tr, 136f, chipY + 62f, whiteBold)
                    chipY += 126f
                }
            }
            VibeMintCardType.SUMMARY -> {
                drawArtFrame(canvas, artwork, 88f, 290f, 300f, 44f, glowA)
                whiteBold.textSize = 68f
                canvas.drawText(ellipsize(summary.personality.archetype, 16), 426f, 410f, whiteBold)
                whiteRegular.textSize = 38f
                canvas.drawText("${summary.total} plays · ${summary.unique} temas", 426f, 476f, whiteRegular)
                canvas.drawText("${summary.estimatedMinutes} min · ${summary.activeDays} días activos", 426f, 534f, whiteRegular)

                val items = listOf(
                    "ARTISTA #1" to (summary.artists.firstOrNull()?.name ?: "Sin datos"),
                    "CANCIÓN #1" to (summary.songs.firstOrNull()?.let { "${it.name} · ${it.subtitle}" } ?: "Sin datos"),
                    "ÁLBUM #1" to (albums.firstOrNull()?.name ?: "Por descubrir"),
                    "GÉNERO #1" to (summary.genres.firstOrNull()?.name ?: "Sin datos"),
                    "HORARIO PICO" to (summary.peakDayPart ?: "Sin datos")
                )
                var y = 700f
                items.forEach { (lbl, value) ->
                    val rect = RectF(88f, y, WIDTH - 88f, y + 148f)
                    canvas.drawRoundRect(rect, 36f, 36f, cardFill)
                    canvas.drawRoundRect(rect, 36f, 36f, cardStroke)
                    whiteRegular.textSize = 30f
                    canvas.drawText(lbl, 134f, y + 54f, whiteRegular)
                    whiteBold.textSize = 48f
                    canvas.drawText(ellipsize(value, 28), 134f, y + 114f, whiteBold)
                    y += 180f
                }
            }
        }

        // Footer watermark
        val footLine = Paint().apply { color = 0x44FFFFFF; strokeWidth = 2f }
        canvas.drawLine(88f, HEIGHT - 160f, WIDTH - 88f, HEIGHT - 160f, footLine)
        whiteBold.textSize = 36f
        canvas.drawText("VIBEATS · Tu año en música", 88f, HEIGHT - 96f, whiteBold)
        whiteRegular.textSize = 34f
        canvas.drawText("$year", WIDTH - 170f, HEIGHT - 96f, whiteRegular)

        return bitmap
    }

    private fun drawArtFrame(canvas: Canvas, artwork: Bitmap?, x: Float, y: Float, size: Float, radius: Float, glow: Int) {
        val rect = RectF(x, y, x + size, y + size)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glow or 0xCC000000.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        if (artwork != null) {
            val side = minOf(artwork.width, artwork.height)
            val srcX = (artwork.width - side) / 2
            val srcY = (artwork.height - side) / 2
            val src = android.graphics.Rect(srcX, srcY, srcX + side, srcY + side)
            canvas.drawBitmap(artwork, src, rect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        } else {
            canvas.drawRect(rect, Paint().apply { color = 0x44FFFFFF })
        }
        canvas.restore()
        canvas.drawRoundRect(rect, radius, radius, border)
    }

    private fun drawWrappedText(canvas: Canvas, text: String, x: Float, startY: Float, maxWidth: Float, paint: Paint, lineHeight: Float) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        words.forEach { w ->
            val candidate = if (line.isEmpty()) w else "$line $w"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                line = w
                y += lineHeight
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) canvas.drawText(line, x, y, paint)
    }

    private fun ellipsize(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1).trimEnd() + "…"
}
