package cn.wuji.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** The preview and exported PNG share the same bitmap. Keep private fields out of the drawing. */
fun renderCard(item: Item, today: Long, film: Boolean = false, context: Context? = null): Bitmap {
    val result = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paper = 0xFFFFEDD6.toInt()
    val dark = 0xFF24140E.toInt()
    val amber = 0xFFFFAB42.toInt()
    val ink = if (film) paper else dark
    val accent = if (film) amber else 0xFF973812.toInt()
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val roman = Typeface.SERIF
    val bold = context?.resources?.getFont(R.font.album_serif) ?: Typeface.create(roman, Typeface.BOLD)
    val mono = Typeface.MONOSPACE
    val serial = item.frameNumber()

    fun label(
        text: String, x: Float, baseline: Float, size: Float, type: Typeface,
        color: Int = ink, align: Paint.Align = Paint.Align.LEFT
    ) {
        paint.color = color
        paint.typeface = type
        paint.textSize = size
        paint.textAlign = align
        canvas.drawText(text, x, baseline, paint)
    }

    paint.shader = LinearGradient(0f, 0f, 1080f, 1440f,
        if (film) dark else 0xFFFFF6E8.toInt(),
        if (film) 0xFF40251B.toInt() else 0xFFF0DABF.toInt(), Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    paint.shader = null

    val stage = if (film) RectF(30f, 100f, 1050f, 868f) else RectF(54f, 54f, 1026f, 966f)
    if (film) {
        fun sprockets(y: Float) {
            paint.color = 0xFFE6C6A6.toInt()
            repeat(15) { index ->
                val left = 36f + index * 70f
                canvas.drawRoundRect(left, y, left + 28f, y + 36f, 5f, 5f, paint)
            }
        }
        sprockets(46f)
        sprockets(886f)
        label("▸  $serial", 56f, 34f, 25f, mono, amber)
        label("MEMENTO  400", 540f, 34f, 25f, mono, amber, Paint.Align.CENTER)
        label(serial, 1024f, 34f, 25f, mono, amber, Paint.Align.RIGHT)
        label("35 MM", 56f, 958f, 25f, mono, amber)
        label("$serial  ▸", 1024f, 958f, 25f, mono, amber, Paint.Align.RIGHT)
    }
    drawCardArt(canvas, item, stage, context)

    val date = item.bought?.let { LocalDate.ofEpochDay(it) }
    if (date != null) {
        paint.setShadowLayer(6f, 1f, 2f, dark)
        label("'" + date.format(printDate), stage.right - 27f, stage.bottom - 28f,
            41f, mono, amber, Paint.Align.RIGHT)
        paint.clearShadowLayer()
    }

    val title = item.name.replace(Regex("\\s+"), " ").trim()
    paint.typeface = bold
    paint.textSize = 82f
    paint.textSize = (82f * 968f / paint.measureText(title).coerceAtLeast(1f)).coerceIn(48f, 82f)
    val fitted = TextUtils.ellipsize(title, paint, 968f, TextUtils.TruncateAt.END)
    label(fitted.toString(), 54f, 1080f, paint.textSize, bold)
    label(item.category, 56f, 1152f, 36f, roman)
    label("NO. $serial", 1024f, 1152f, 34f, mono, accent, Paint.Align.RIGHT)
    paint.color = ink
    paint.alpha = 124
    canvas.drawRect(54f, 1195f, 1026f, 1197f, paint)
    label("物迹", 54f, 1320f, 64f, bold)
    label("Memento", 206f, 1320f, 55f, Typeface.create(roman, Typeface.ITALIC))
    label(date?.format(cardDate) ?: "个人收藏", 1026f, 1280f, 36f, mono, accent, Paint.Align.RIGHT)
    label(item.heldDays(today)?.let { "陪伴 $it 天" } ?: "获得日期未记录",
        1026f, 1352f, 42f, roman, ink, Paint.Align.RIGHT)
    return result
}

private fun drawCardArt(canvas: Canvas, item: Item, stage: RectF, context: Context?) {
    val photo = item.photo?.let(::readCardPhoto)
        ?: if (item.id < 0 && context != null) samplePhoto(context, item) else null
    canvas.save()
    canvas.clipRect(stage)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    paint.shader = LinearGradient(stage.left, stage.top, stage.right, stage.bottom,
        0xFFF3DEC2.toInt(), 0xFFB4855F.toInt(), Shader.TileMode.CLAMP)
    canvas.drawRect(stage, paint)
    paint.shader = null
    if (photo == null) {
        canvas.translate(stage.left + 26f, stage.top + 12f)
        drawObject(canvas, item.objectKind(), stage.width() - 52f, stage.height() - 24f)
    } else {
        // Fill from the demo atlas. Keep every edge of a user's own photo visible.
        val sx = stage.width() / photo.width
        val sy = stage.height() / photo.height
        val scale = if (item.id < 0) maxOf(sx, sy) else minOf(sx, sy)
        val halfWidth = scale * photo.width / 2f
        val halfHeight = scale * photo.height / 2f
        val bounds = RectF(-halfWidth, -halfHeight, halfWidth, halfHeight)
        bounds.offset(stage.centerX(), stage.centerY())
        canvas.drawBitmap(photo, null, bounds, paint)
        photo.recycle()
    }
    canvas.restore()
}

private val printDate = DateTimeFormatter.ofPattern("uu MM dd", Locale.ROOT)
private val cardDate = DateTimeFormatter.ofPattern("uuuu.MM.dd", Locale.ROOT)

private fun readCardPhoto(path: String): Bitmap? = try {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val size = info.size
        val ratio = minOf(1f, 1200f / size.width, 1200f / size.height)
        decoder.setTargetSize((size.width * ratio).roundToInt().coerceAtLeast(1),
            (size.height * ratio).roundToInt().coerceAtLeast(1))
    }
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
} catch (_: IllegalArgumentException) {
    null
}
