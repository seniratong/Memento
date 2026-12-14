package cn.wuji.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
import kotlin.math.abs
import kotlin.math.roundToInt

/** Build a shareable card off the main thread. Only selected public fields are drawn. */
fun renderCard(item: Item, today: Long, nocturne: Boolean = false): Bitmap {
    val result = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val paper = 0xFFFAF8F1.toInt()
    val ink = 0xFF193E34.toInt()
    val quiet = 0xFF5F7269.toInt()
    val highlight = item.accent?.or(0xff000000.toInt()) ?: when (item.objectKind()) {
        "lamp" -> 0xFFD46C38.toInt()
        "headphones" -> 0xFF998672.toInt()
        "bag" -> 0xFF79805B.toInt()
        "book" -> 0xFF3D6B63.toInt()
        else -> 0xFF587761.toInt()
    }
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val roman = Typeface.create("serif", Typeface.NORMAL)
    val sans = Typeface.DEFAULT
    fun label(
        text: String, x: Float, baseline: Float, size: Float, type: Typeface,
        color: Int = ink, align: Paint.Align = Paint.Align.LEFT, tracking: Float = 0f
    ) {
        paint.shader = null
        paint.color = color
        paint.typeface = type
        paint.textSize = size
        paint.textAlign = align
        paint.letterSpacing = tracking
        canvas.drawText(text, x, baseline, paint)
    }
    val date = item.bought?.let { LocalDate.ofEpochDay(it).format(cardDate) } ?: "未记录"
    val days = item.heldDays(today)
    val serial = abs(item.id).toString().padStart(4, '0')
    val title = item.name.replace(Regex("\\s+"), " ").trim()
    fun titleAt(x: Float, y: Float, width: Float, size: Float, center: Boolean) {
        paint.typeface = medium
        paint.letterSpacing = 0f
        paint.textSize = size
        val fittedSize = (size * width / paint.measureText(title).coerceAtLeast(1f)).coerceIn(50f, size)
        paint.textSize = fittedSize
        val fitted = TextUtils.ellipsize(title, paint, width, TextUtils.TruncateAt.END)
        label(fitted.toString(), x, y, fittedSize, medium, if (center) paper else ink,
            if (center) Paint.Align.CENTER else Paint.Align.LEFT)
    }
    if (nocturne) {
        // Engraved orbits behind the object, set into an alpine-green print.
        val copper = 0xFFEBA66B.toInt()
        val forest = 0xFF0A2824.toInt()
        val mint = 0xFFC3D9CA.toInt()
        paint.shader = RadialGradient(540f, 615f, 785f,
            mixCardInk(0xFF345A4A.toInt(), highlight, .32f), forest, Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        repeat(10) { index ->
            paint.color = 0x44F2DBAA
            canvas.save()
            canvas.rotate(-12f - 2.5f * index, 540f, 616f)
            canvas.drawOval(RectF(31f - index * 10f, 264f, 1049f + index * 10f, 968f), paint)
            canvas.restore()
        }
        paint.style = Paint.Style.FILL
        val center = Paint.Align.CENTER
        label("M E M E N T O", 540f, 82f, 28f, medium, copper, center, .08f)
        titleAt(540f, 190f, 940f, 77f, true)
        drawCardArt(canvas, item, RectF(108f, 270f, 972f, 934f))
        label("${item.category}    /    Nº $serial", 540f, 1055f, 32f, medium, mint, center, .1f)
        paint.color = copper
        canvas.drawRect(75f, 1120f, 509f, 1122f, paint)
        canvas.drawRect(571f, 1120f, 1005f, 1122f, paint)
        canvas.save()
        canvas.rotate(45f, 540f, 1121f)
        canvas.drawRect(530f, 1111f, 550f, 1131f, paint)
        canvas.restore()
        label(days?.let { "$it 天" } ?: "物迹", 540f, 1272f, 95f, roman, paper, center)
        label(if (days != null) "自 $date 陪伴至今" else "个人收藏", 540f, 1359f, 30f, sans, mint, center, .1f)
        return result
    }
    canvas.drawColor(paper)
    label("Memento", 70f, 114f, 64f, Typeface.create(roman, Typeface.ITALIC))
    val brandEnd = 70f + paint.measureText("Memento")
    paint.color = 0xFFD56339.toInt()
    canvas.drawCircle(brandEnd + 27f, 98f, 5f, paint)
    label("物迹", brandEnd + 49f, 112f, 36f, medium, tracking = .1f)
    label("No. $serial", 1008f, 111f, 29f, Typeface.MONOSPACE, quiet, Paint.Align.RIGHT)

    val stage = RectF(72f, 166f, 1008f, 932f)
    paint.shader = LinearGradient(stage.left, stage.top, stage.right, stage.bottom,
        mixCardInk(paper, highlight, .08f), mixCardInk(paper, highlight, .22f), Shader.TileMode.CLAMP)
    canvas.drawRoundRect(stage, 28f, 28f, paint)
    paint.shader = null
    drawCardArt(canvas, item, stage)
    label("COLLECTION", 72f, 1015f, 26f, medium, quiet, tracking = .15f)
    val end = 72f + paint.measureText("COLLECTION")
    label("/   ${item.category}", end + 26f, 1016f, 30f, sans, quiet)
    val swatches = listOf(.25f, .50f, .75f, 1f)
    swatches.forEachIndexed { index, weight ->
        paint.color = mixCardInk(paper, highlight, weight)
        val left = 780f + index * 59f
        canvas.drawRect(left, 991f, left + 51f, 1015f, paint)
    }
    titleAt(70f, 1132f, stage.width(), 77f, false)
    paint.color = mixCardInk(paper, ink, .26f)
    canvas.drawRect(72f, 1195f, 1008f, 1197f, paint)
    label("获得日期", 72f, 1263f, 29f, sans, quiet, tracking = .08f)
    label("陪伴天数", 1008f, 1263f, 29f, sans, quiet, Paint.Align.RIGHT, .08f)
    label(date, 70f, 1352f, if (item.bought != null) 62f else 46f, roman)
    label(days?.toString() ?: "—", 1008f, 1352f, 72f, roman, align = Paint.Align.RIGHT)
    return result
}

private fun drawCardArt(canvas: Canvas, item: Item, stage: RectF) {
    val photo = item.photo?.let(::readCardPhoto)
    canvas.save()
    if (photo == null) {
        canvas.translate(stage.left + 26f, stage.top + 12f)
        drawObject(canvas, item.objectKind(), stage.width() - 52f, stage.height() - 24f)
    } else {
        val scale = minOf(stage.width() / photo.width, stage.height() / photo.height)
        val halfWidth = scale * photo.width / 2f
        val halfHeight = scale * photo.height / 2f
        val bounds = RectF(-halfWidth, -halfHeight, halfWidth, halfHeight)
        bounds.offset(stage.centerX(), stage.centerY())
        canvas.clipPath(Path().apply { addRoundRect(bounds, 28f, 28f, Path.Direction.CW) })
        canvas.drawBitmap(photo, null, bounds, Paint(Paint.FILTER_BITMAP_FLAG))
        photo.recycle()
    }
    canvas.restore()
}

private val cardDate = DateTimeFormatter.ofPattern("uuuu.MM.dd", Locale.ROOT)

private fun mixCardInk(paper: Int, ink: Int, amount: Float): Int {
    fun channel(shift: Int): Int {
        val a = (paper ushr shift) and 255
        val b = (ink ushr shift) and 255
        return (a + (b - a) * amount).roundToInt()
    }
    return android.graphics.Color.rgb(channel(16), channel(8), channel(0))
}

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
