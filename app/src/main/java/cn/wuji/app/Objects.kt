package cn.wuji.app

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Picture
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader

/** Vector product studies. The same transparent drawing works in a thumbnail or on an exported card. */
fun drawObject(canvas: Canvas, kind: String, width: Float, height: Float) {
    if (width <= 0f || height <= 0f) return
    val drawing = when (kind) {
        "camera" -> cameraArt
        "headphones" -> headphoneArt
        "lamp" -> lampArt
        "bag" -> bagArt
        "book" -> bookArt
        else -> boxArt
    }
    val scale = minOf(width / drawing.width, height / drawing.height)
    val checkpoint = canvas.save()
    try {
        canvas.translate((width - drawing.width * scale) / 2, (height - drawing.height * scale) / 2)
        canvas.scale(scale, scale)
        // An export can replay this same native Picture while the UI redraws its thumbnail.
        synchronized(drawing) { canvas.drawPicture(drawing) }
    } finally {
        canvas.restoreToCount(checkpoint)
    }
}

// Record once at design size. Replaying the paths avoids allocating gradients on each scroll frame.
private fun study(w: Int, h: Int, paint: Studio.() -> Unit) = lazy {
    Picture().apply {
        Studio(beginRecording(w, h)).paint()
        endRecording()
    }
}

private val cameraArt by study(400, 276) { camera() }
private val headphoneArt by study(340, 370) { headphones() }
private val lampArt by study(340, 360) { lamp() }
private val bagArt by study(390, 326) { bag() }
private val bookArt by study(340, 360) { book() }
private val boxArt by study(380, 328) { box() }

private class Studio(val c: Canvas) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private fun rgb(color: Int) = color or (0xff shl 24)
    fun solid(color: Int, alpha: Int = 255) = p.apply {
        shader = null
        this.color = rgb(color)
        this.alpha = alpha
        style = Paint.Style.FILL
    }

    fun shade(x: Int, y: Int, u: Int, v: Int, vararg colors: Int) = solid(0xffffff).apply {
        shader = LinearGradient(x.toFloat(), y.toFloat(), u.toFloat(), v.toFloat(),
            colors.map(::rgb).toIntArray(), null, Shader.TileMode.CLAMP)
    }
    fun horizontal(x: Int, end: Int, vararg colors: Int) = shade(x, 0, end, 0, *colors)
    fun vertical(y: Int, end: Int, vararg colors: Int) = shade(0, y, 0, end, *colors)
    fun round(x: Int, y: Int, w: Int, h: Int, r: Int, brush: Paint) =
        c.drawRoundRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), r.toFloat(), r.toFloat(), brush)
    fun ellipse(x: Int, y: Int, rx: Int, ry: Int, brush: Paint) =
        c.drawOval((x-rx).toFloat(), (y-ry).toFloat(), (x+rx).toFloat(), (y+ry).toFloat(), brush)
    fun disk(x: Int, y: Int, r: Int, brush: Paint) = c.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), brush)
    fun path(brush: Paint, trace: Path.() -> Unit) = c.drawPath(Path().apply(trace), brush)
    fun polygon(brush: Paint, vararg xy: Int) = path(brush) {
        moveTo(xy[0].toFloat(), xy[1].toFloat())
        for (i in 2 until xy.size step 2) lineTo(xy[i].toFloat(), xy[i + 1].toFloat())
        close()
    }
    fun stroke(brush: Paint, size: Float) = brush.apply {
        style = Paint.Style.STROKE
        strokeWidth = size
        strokeCap = Paint.Cap.ROUND
    }
    fun shadow(x: Int, y: Int, rx: Int, ry: Int, opacity: Int) {
        c.save()
        c.translate(x.toFloat(), y.toFloat())
        c.scale(rx.toFloat(), ry.toFloat())
        c.drawCircle(0f, 0f, 1f, solid(0xffffff).apply {
            val ink = 0x281a0a
            shader = RadialGradient(0f, 0f, 1f, intArrayOf(
                ink or (opacity shl 24), ink or ((opacity / 2) shl 24), ink
            ), floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP)
        })
        c.restore()
    }

    fun camera() {
        shadow(202, 243, 194, 30, 78)
        shadow(201, 239, 170, 13, 110)
        val chrome = intArrayOf(0x7d807c, 0xfcfcf7, 0xc4c5c0, 0x858582, 0x545652)
        for (x in listOf(29, 371)) {
            disk(x, 117, 10, stroke(horizontal(x-10, x+10, *chrome), 4f))
            round(x - 5, 110, 10, 14, 4, solid(0x393c39))
        }
        // Knurled dials, shutter release and hot shoe.
        for (x in listOf(81, 319)) {
            round(x-26, 31, 52, 21, 5, horizontal(x-26, x+26, *chrome))
            for (i in -23..23 step 3) round(x+i, 34, 1, 14, 0, solid(0x30302e, 104))
            ellipse(x, 31, 25, 4, vertical(27, 35, 0xf8f8f5, 0x999990))
            ellipse(x, 30, 19, 2, solid(0xe5e4dc))
        }
        round(112, 36, 23, 13, 4, horizontal(112, 135, *chrome))
        round(108, 42, 32, 8, 2, horizontal(108, 140, *chrome))
        round(169, 37, 59, 10, 2, vertical(37, 47, *chrome))
        round(180, 37, 38, 6, 1, solid(0x363734))
        round(31, 46, 338, 195, 17, solid(0x393a38))
        round(32, 43, 336, 195, 15, horizontal(32, 368,
            0xb2b2ad, 0xeeeeed, 0xe5e4de, 0xdad9d3, 0xc6c6bf, 0x9c9b96))
        round(35, 44, 330, 12, 7, vertical(44, 56, 0xefeee7, 0xc9c9c2, 0xffffff))
        round(32, 53, 336, 180, 13, horizontal(32, 368, 0xffffff, 0xe6e6dd, 0xd7d7cf, 0xb5b5ad))
        round(32, 97, 336, 128, 3, horizontal(32, 368, 0x141718, 0x3d4142, 0x27292a, 0x232322, 0x11110f))
        round(33, 99, 334, 2, 0, solid(0x8d8c86, 90))
        round(33, 224, 334, 2, 0, solid(0x0c0b09))
        round(35, 227, 330, 3, 1, solid(0xffffff, 155))
        // Fine, slightly irregular leather grain.
        val grain = FloatArray(2 * 2500)
        val random = kotlin.random.Random(33)
        repeat(2) { layer ->
            for (i in grain.indices step 2) {
                grain[i] = 35f + random.nextFloat() * 330
                grain[i + 1] = 102f + random.nextFloat() * 120
            }
            c.drawPoints(grain, stroke(solid(if (layer == 0) 0xffffff else 0x000000, 30), 1.2f))
        }
        round(276, 59, 69, 32, 5, solid(0xf4f3ea))
        round(276, 58, 69, 31, 5, solid(0x31312f))
        round(280, 61, 61, 25, 4, shade(280, 59, 318, 91, 0x111612, 0x42524e, 0x1c201e, 0x0e100f))
        round(286, 64, 11, 16, 2, solid(0xb7cba9, 85))
        round(236, 59, 29, 29, 3, solid(0xafafaa))
        round(238, 61, 25, 25, 2, vertical(61, 86, 0xe2e2da, 0xffffff, 0xcecec6))
        for (i in 0..6) round(240+i*3, 62, 1, 23, 0, solid(0x78766d, 72))
        round(63, 62, 43, 20, 3, solid(0x65665f))
        round(65, 64, 39, 16, 2, horizontal(65, 104, 0x1c1e1e, 0x4b544b, 0x121212))
        disk(158, 76, 12, shade(151, 67, 164, 86, 0xfa6037, 0xe33113, 0xb8220c))
        disk(89, 147, 13, shade(83, 137, 96, 155, *chrome))
        disk(89, 147, 9, solid(0x171719))
        disk(89, 147, 6, shade(83, 137, 96, 155, *chrome))
        // Deep barrel: alternating milled metal, rubber grip, concentric baffles and coated glass.
        shadow(226, 179, 119, 84, 190)
        disk(214, 159, 86, solid(0x181915))
        disk(214, 158, 84, shade(166, 87, 256, 235, *chrome))
        disk(214, 158, 81, solid(0x171819))
        disk(211, 160, 78, shade(181, 92, 254, 224, 0x717675, 0x151613, 0x292829, 0x0e0d0c))
        c.save()
        c.translate(211f, 160f)
        repeat(120) {
            c.drawLine(0f, 74f, 0f, 78f, stroke(solid(0x000000, 175), 1.6f))
            c.rotate(3f)
        }
        c.restore()
        disk(211, 160, 74, shade(160, 102, 244, 215, *chrome))
        disk(211, 160, 72, solid(0x090b0e))
        disk(211, 160, 69, vertical(91, 230, 0x252525, 0x0f0f10, 0x343434))
        for (r in listOf(67, 54, 50, 46, 42)) {
            disk(211, 160, r, stroke(solid(0x060707), 2.6f))
            disk(211, 160, r-1, stroke(solid(0x636364), .7f))
        }
        c.save()
        c.translate(211f, 160f)
        repeat(40) {
            if (it !in 6..14 && it !in 26..34) {
                val tint = if (it % 5 == 0) 0xd1cabe else 0x888882
                c.drawLine(0f, 59f, 0f, if (it % 5 == 0) 64f else 61f, stroke(solid(tint), 1.6f))
            }
            c.rotate(9f)
        }
        c.restore()
        disk(211, 160, 39, shade(193, 125, 228, 190, 0x465d53, 0x172528, 0x0b1019, 0x275546))
        disk(211, 160, 31, shade(190, 132, 234, 188, 0x153124, 0x070811, 0x090d17, 0x1a3131))
        disk(211, 160, 22, solid(0x060709))
        c.drawArc(RectF(179f, 128f, 243f, 192f), 20f, 81f, false, stroke(solid(0x80d4b2, 128), 2.2f))
        c.save()
        c.rotate(-36f, 195f, 139f)
        ellipse(195, 139, 15, 6, solid(0xc4e9db, 135))
        ellipse(191, 137, 7, 2, solid(0xfefef2, 200))
        c.restore()
        disk(222, 172, 6, solid(0x9797d2, 67))
        disk(204, 150, 3, solid(0xcce9df, 104))
    }

    fun headphones() {
        shadow(171, 325, 148, 23, 68)
        c.save()
        c.rotate(-9f, 170f, 185f)
        fun arch(brush: Paint, thickness: Float) = path(stroke(brush, thickness)) {
            moveTo(50f, 217f)
            cubicTo(24f, 113f, 79f, 49f, 170f, 49f)
            cubicTo(261f, 49f, 316f, 113f, 290f, 217f)
        }
        arch(vertical(49, 180, 0xb2a68f, 0x726754, 0x47423e), 23f)
        arch(horizontal(39, 301, 0xc1b8a8, 0xffffff, 0x928b7e, 0xe8e4d8, 0x8b8479), 15f)
        c.clipRect(10f, 0f, 330f, 150f)
        arch(vertical(46, 151, 0xa89a87, 0x979082, 0x635d55), 44f)
        c.translate(0f, -6f)
        arch(shade(70, 35, 265, 129, 0xece5d5, 0xfffdf6, 0xe1d8c8, 0xc9c2b4), 35f)
        c.restore()
        c.save()
        c.rotate(-9f, 170f, 185f)
        repeat(2) { side ->
            c.save()
            if (side == 1) {
                c.translate(340f, 0f)
                c.scale(-1f, 1f)
            }
            c.rotate(-17f, 90f, 250f)
            round(79, 179, 63, 150, 32, horizontal(79, 142, 0x6c6459, 0xc5bbaa, 0xfaf4e7, 0xbfb6a7))
            round(75, 187, 55, 134, 29, stroke(solid(0x8a7b68, 98), 1f))
            round(38, 174, 62, 159, 31, horizontal(38, 100, 0xd7cdbc, 0xfdfbf2, 0xe4dccd, 0x999285))
            round(50, 179, 41, 147, 23, stroke(solid(0x70665b, 75), 1f))
            round(48, 180, 40, 143, 22, vertical(180, 320, 0xfffef9, 0xe5ddcc, 0xc3b9a9))
            disk(68, 251, 13, horizontal(55, 81, 0xa69e91, 0xfffefb, 0xb9b5ac))
            round(61, 147, 15, 106, 7, horizontal(61, 76, 0x999384, 0xfffef8, 0xc1b5a5, 0x938779))
            disk(68, 251, 7, vertical(244, 258, 0xf9f7ef, 0xb4aea2))
            c.restore()
        }
        c.restore()
    }

    fun lamp() {
        shadow(178, 323, 142, 26, 62)
        shadow(170, 318, 96, 16, 98)
        val enamel = intArrayOf(0xb23b15, 0xe86627, 0xffab58, 0xfd7b29, 0xe34b12, 0xa73715)
        ellipse(170, 162, 144, 29, vertical(133, 192, 0x893519, 0xffcd7c, 0xffe6b8))
        ellipse(170, 173, 69, 13, solid(0xfff4ca))
        path(horizontal(104, 236, *enamel)) {
            moveTo(136f, 157f)
            lineTo(204f, 157f)
            cubicTo(200f, 279f, 221f, 287f, 242f, 310f)
            lineTo(242f, 316f)
            cubicTo(230f, 333f, 110f, 333f, 98f, 316f)
            lineTo(98f, 310f)
            cubicTo(119f, 287f, 140f, 279f, 136f, 157f)
        }
        path(stroke(solid(0x7d200c, 127), 2f)) {
            moveTo(100f, 316f)
            cubicTo(120f, 330f, 220f, 330f, 240f, 316f)
        }
        path(solid(0xffffff).apply {
            shader = RadialGradient(119f, 66f, 188f,
                intArrayOf(rgb(0xffb268), rgb(0xff812f), rgb(0xed4d0e), rgb(0xb73512)),
                floatArrayOf(0f, .38f, .79f, 1f), Shader.TileMode.CLAMP)
        }) {
            moveTo(26f, 162f)
            cubicTo(26f, -8f, 314f, -8f, 314f, 162f)
            cubicTo(296f, 178f, 44f, 178f, 26f, 162f)
        }
        path(solid(0xfff3d5, 111)) {
            moveTo(58f, 119f)
            quadTo(64f, 76f, 120f, 55f)
            quadTo(91f, 76f, 83f, 121f)
        }
        path(stroke(solid(0xffcc91, 180), 2f)) {
            moveTo(29f, 161f)
            cubicTo(63f, 177f, 277f, 177f, 311f, 161f)
        }
    }

    fun bag() {
        shadow(196, 291, 178, 24, 95)
        fun strap(brush: Paint, size: Float) = path(stroke(brush, size)) {
            moveTo(53f, 143f)
            cubicTo(60f, 76f, 114f, 48f, 192f, 48f)
            cubicTo(270f, 48f, 333f, 81f, 337f, 147f)
        }
        strap(solid(0x3a3828), 33f)
        strap(vertical(32, 123, 0x878369, 0x676548, 0x474732), 28f)
        strap(solid(0xe2dbb6, 78), 1.6f)
        round(192, 28, 33, 42, 6, stroke(vertical(28, 70, 0xcda568, 0x644a28, 0xb58348), 4f))
        round(31, 125, 328, 135, 20, horizontal(31, 359, 0x857d5c, 0x1d2118, 0x817d5b))
        round(46, 105, 298, 187, 28, vertical(113, 292, 0x9e9b79, 0x3b3c29, 0x58583c, 0x343527))
        repeat(2) {
            val x = 63 + 135 * it
            round(x, 179, 129, 101, 15, vertical(190, 280, 0x2b2b22, 0x717052, 0x626348, 0x42442e))
            round(x+5, 187, 118, 85, 11, stroke(solid(0xc4c59a, 80), 1f))
        }
        round(40, 101, 310, 107, 24, solid(0x24261a))
        round(40, 101, 310, 102, 24, vertical(101, 203, 0xa5a483, 0x848360, 0x72754f, 0x616446))
        round(47, 107, 296, 89, 19, stroke(solid(0xb8b892, 142), 1.6f))
        round(158, 125, 74, 36, 5, vertical(125, 161, 0xb68958, 0x87542e))
        round(163, 130, 64, 26, 4, stroke(solid(0xffdfae, 100), 1f))
        for (x in listOf(107, 283)) {
            round(x-14, 108, 28, 139, 12, horizontal(x-14, x+14, 0x503021, 0x9b6943, 0x714528, 0x483022))
            round(x-18, 189, 36, 28, 6, stroke(vertical(189, 217, 0xe8c593, 0x815e34, 0xd9a668), 5f))
            disk(x, 231, 4, solid(0xcfab76))
        }
    }

    fun book() {
        shadow(175, 307, 142, 34, 58)
        c.save()
        c.rotate(-12f, 170f, 180f)
        round(65, 54, 215, 261, 11, solid(0x283632))
        round(62, 55, 215, 255, 8, vertical(282, 310, 0x81765a, 0xeee4ce, 0xfff7e0, 0xbfb395))
        for (i in 0..4) round(100, 288+i*4, 173, 1, 0, solid(0x7b6b50, 65))
        polygon(solid(0xc45033), 211, 295, 233, 295, 233, 329, 222, 320, 211, 329)
        round(58, 39, 222, 253, 9, shade(76, 45, 280, 267, 0x63857b, 0x46655c, 0x30574d))
        round(58, 39, 30, 274, 12, horizontal(58, 88, 0x28342e, 0x56776c, 0x35564f, 0x243d37))
        round(103, 56, 160, 217, 3, stroke(solid(0xdcc89e), 1.4f))
        for (i in 0..6) ellipse(183, 163, 52, 33+i*6, stroke(solid(0xe2c893), 1.5f))
        disk(183, 163, 19, vertical(144, 182, 0xf4dbab, 0xb38f66))
        c.restore()
    }

    fun box() {
        shadow(190, 286, 176, 37, 71)
        polygon(shade(33, 114, 221, 283, 0xf6e9cb, 0xd3b487), 37, 110, 223, 153, 223, 299, 37, 243)
        polygon(horizontal(221, 344, 0xae875c, 0xcba774), 223, 153, 344, 96, 344, 232, 223, 299)
        polygon(solid(0x684525, 90), 37, 110, 221, 153, 344, 96, 344, 132, 223, 197, 37, 146)
        polygon(shade(48, 44, 319, 138, 0xfff5da, 0xe2c9a2), 29, 99, 156, 35, 351, 84, 222, 151)
        polygon(solid(0xe8cda2), 29, 99, 222, 151, 222, 186, 29, 135)
        polygon(solid(0xb38c5e), 222, 151, 351, 84, 351, 119, 222, 186)
        c.save()
        c.translate(76f, 172f)
        c.skew(0f, .27f)
        round(0, 0, 98, 45, 4, vertical(0, 45, 0xf8f4e7, 0x978975, 0x5c5143, 0xe5e0d4))
        round(5, 5, 88, 35, 1, solid(0xfbf5e5))
        round(17, 16, 53, 3, 1, solid(0x928779))
        round(17, 25, 37, 2, 1, solid(0xb6a791))
        c.restore()
    }
}
