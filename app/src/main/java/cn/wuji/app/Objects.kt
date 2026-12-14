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
        "phone" -> phoneArt
        "laptop" -> laptopArt
        "watch" -> watchArt
        "shoes" -> shoesArt
        "cassette" -> cassetteArt
        "keys" -> keysArt
        "mug" -> mugArt
        "wallet" -> walletArt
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
private val phoneArt by study(312, 390) { phone() }
private val laptopArt by study(432, 306) { laptop() }
private val watchArt by study(306, 390) { watch() }
private val shoesArt by study(428, 266) { shoes() }
private val cassetteArt by study(416, 340) { cassette() }
private val keysArt by study(364, 356) { keys() }
private val mugArt by study(378, 328) { mug() }
private val walletArt by study(402, 324) { wallet() }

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

private fun Studio.phone() {
    shadow(150, 352, 124, 24, 52)
    shadow(169, 350, 65, 11, 91)
    c.save()
    c.rotate(15f, 156f, 195f)
    // The thin right edge catches the light from above the brushed blue back.
    round(72, 42, 170, 306, 31, vertical(42, 348,
        0x7e9db8, 0x16304c, 0x0b1929, 0x436582, 0x142534, 0x7491a8, 0x102033))
    round(238, 129, 6, 41, 3, horizontal(238, 244, 0x061528, 0x7392aa, 0x1b334e))
    for (y in listOf(117, 152)) round(67, y, 6, 29, 2, vertical(y, y+29, 0x879cae, 0x20314c))
    round(68, 38, 168, 307, 30, shade(68, 39, 232, 332,
        0xe2f2fc, 0x718daa, 0x23384a, 0x758eaa, 0x132139, 0x617890))
    round(70, 40, 164, 303, 29, solid(0x12283f))
    round(71, 41, 162, 301, 28, shade(79, 49, 201, 316,
        0x55799c, 0x345471, 0x243f61, 0x1c3552, 0x11263d))
    // A subdued broad reflection at the bevel.
    path(solid(0xe8f6ff, 15)) {
        moveTo(232f, 74f)
        lineTo(232f, 202f)
        lineTo(88f, 340f)
        quadTo(72f, 332f, 72f, 311f)
        lineTo(72f, 241f)
    }
    round(81, 54, 83, 105, 23, solid(0x071327, 95))
    round(79, 50, 82, 105, 22, shade(85, 52, 153, 148, 0x96b0cb, 0x375473, 0x112a43))
    round(81, 52, 78, 101, 21, shade(87, 55, 157, 152, 0x50708e, 0x2f4e71, 0x243a58))
    disk(142, 93, 10, solid(0x172a43))
    disk(142, 93, 9, vertical(84, 102, 0xfffdf4, 0xf4daaa, 0xfff2d3))
    for (i in -1..1) ellipse(142+i*4, 93, 1, 5, solid(0xfffbed, 128))
    disk(142, 118, 4, solid(0x7e92a7))
    disk(142, 118, 3, solid(0x0c1924))
    for (y in listOf(77, 126)) {
        disk(107, y+2, 24, solid(0x0b1927))
        disk(106, y, 24, shade(88, y-17, 124, y+16, 0x4a6886, 0xe9f1f7, 0x274467, 0x0e1e2e, 0x879eb2))
        disk(106, y, 21, solid(0x060e19))
        disk(106, y, 16, vertical(y-16, y+16, 0x243049, 0x0b1016, 0x3f617f))
        disk(106, y, 13, solid(0x040a15))
        disk(106, y, 9, shade(100, y-7, 112, y+8, 0x718d9f, 0x182e39, 0x0b1829, 0x635e90))
        disk(106, y, 6, solid(0x060b17))
        ellipse(100, y-9, 5, 3, solid(0xb2e0ff, 153))
        disk(110, y+5, 2, solid(0xb6dce7, 159))
    }
    c.restore()
}

private fun Studio.laptop() {
    shadow(216, 269, 211, 27, 86)
    shadow(216, 270, 194, 12, 115)
    round(52, 31, 328, 197, 13, shade(65, 32, 358, 230,
        0x838683, 0xfcfcfc, 0xb7b9b8, 0x555652, 0xcdcfcd))
    round(54, 33, 324, 193, 11, solid(0x131516))
    disk(216, 38, 2, solid(0x485e64))
    // Original landscape. Successive ridgelines go from warm haze to deep evergreen.
    round(62, 43, 308, 167, 5, vertical(43, 188, 0x7fadb2, 0xb8cac3, 0xf3dbc0, 0xffb27b, 0xed946d))
    disk(284, 97, 26, solid(0xffecbd, 50))
    disk(284, 97, 19, solid(0xfff1c8))
    polygon(vertical(87, 152, 0x998b8a, 0xf5b893),
        62, 130, 102, 113, 112, 115, 171, 87, 200, 109, 214, 108, 246, 131,
        272, 124, 281, 125, 318, 106, 330, 110, 370, 97, 370, 190, 62, 190)
    polygon(solid(0xffdfc3), 137, 104, 171, 87, 196, 107, 173, 98, 178, 104, 166, 97, 153, 106, 157, 99)
    polygon(vertical(110, 181, 0x617973, 0xf4bf93),
        62, 114, 118, 133, 143, 123, 166, 132, 196, 125, 250, 151, 287, 130,
        293, 131, 334, 118, 359, 126, 370, 123, 370, 180, 62, 180)
    polygon(vertical(132, 191, 0x31565c, 0x8c9e90),
        62, 132, 120, 143, 135, 150, 152, 152, 192, 170, 239, 161,
        270, 157, 318, 141, 370, 134, 370, 207, 62, 207)
    round(62, 169, 308, 40, 0, vertical(169, 209, 0xffd598, 0x88ac9e, 0x5d877e))
    for (i in 0..7) ellipse(277+i%3*5, 170+i*4, 17-i, 1, solid(0xffdf9b, 170-i*14))
    polygon(vertical(144, 210, 0x214348, 0x244f4e),
        62, 143, 98, 152, 139, 170, 160, 174, 179, 181, 218, 187,
        181, 189, 234, 199, 285, 210, 62, 210)
    polygon(vertical(151, 211, 0x29534e, 0x123038),
        370, 144, 353, 151, 343, 162, 299, 179, 320, 181, 307, 187,
        264, 199, 239, 201, 249, 203, 204, 210, 370, 210)
    for (i in 0..9) {
        val y = 150 + i*3
        val x = 65 + i*7
        polygon(solid(0x224649), x-3, y+5, x, y-13+i, x+4, y+6)
    }
    polygon(solid(0xffffff, 12), 62, 43, 276, 43, 119, 210, 62, 210)
    round(71, 219, 290, 7, 3, vertical(219, 226, 0x0b0b0a, 0x555654, 0x151514))
    // Anodised deck and rows of low-profile keys receding towards the hinge.
    polygon(vertical(225, 263, 0x797f7d, 0xb6b8b4, 0xdee0dc, 0xc5c9c5),
        54, 225, 378, 225, 406, 262, 26, 262)
    for (row in 0..4) {
        val keyWidth = 18f + .45f * row
        val start = 216f - keyWidth * 7f
        for (col in 0..13) {
            if (row == 4 && col in 5..9) continue
            val x = start + keyWidth * col
            val y = 229f + row * 4.3f
            val span = if (row == 4 && col == 4) 6 else 1
            c.drawRoundRect(x, y, x+keyWidth*span-1.7f, y+3.3f, 1f, 1f, solid(0x272827))
        }
    }
    polygon(stroke(solid(0x929490), .9f), 170, 252, 262, 252, 264, 261, 168, 261)
    path(horizontal(26, 406, 0x777a78, 0xcacbc7, 0xa0a3a2, 0xdadbd6, 0x999d9e, 0x666a69)) {
        moveTo(26f, 262f)
        lineTo(406f, 262f)
        quadTo(404f, 274f, 386f, 274f)
        lineTo(46f, 274f)
        quadTo(28f, 274f, 26f, 262f)
    }
    round(27, 262, 378, 2, 1, solid(0xf8f9f7))
    path(vertical(262, 268, 0x585d5d, 0x969b99)) {
        moveTo(179f, 262f)
        lineTo(253f, 262f)
        quadTo(251f, 268f, 245f, 268f)
        lineTo(187f, 268f)
        quadTo(181f, 268f, 179f, 262f)
    }
}

private fun Studio.watch() {
    shadow(176, 355, 88, 19, 69)
    c.save()
    c.rotate(-13f, 153f, 195f)
    shadow(159, 203, 117, 110, 78)
    val metal = intArrayOf(0x7e8481, 0xfffdfa, 0x8d9394, 0x484e4e, 0xe2e3de, 0x707675)
    // Mirrored stitched leather straps and tapered steel lugs.
    repeat(2) { bottom ->
        c.save()
        if (bottom == 1) c.rotate(180f, 153f, 195f)
        round(105, 32, 96, 99, 12, solid(0x492919))
        round(107, 29, 92, 103, 11, horizontal(107, 199,
            0x552e1b, 0xb57141, 0x96522b, 0x9e5833, 0x723818, 0x49291b))
        round(112, 34, 82, 96, 8, stroke(solid(0x34180c, 130), 1.1f))
        for (x in listOf(117, 189)) {
            for (y in 41..100 step 10) {
                round(x-1, y, 3, 8, 1, solid(0x371908, 134))
                round(x, y, 2, 6, 1, solid(0xe7c39d))
            }
        }
        for (x in listOf(90, 197)) {
            round(x, 77, 19, 72, 5, horizontal(x, x+19, *metal))
        }
        c.restore()
    }
    for (y in 333 downTo 310 step 20) {
        disk(153, y+1, 5, solid(0xc28454))
        disk(153, y, 5, solid(0x371e0b))
    }
    round(245, 182, 20, 26, 4, vertical(182, 208, *metal))
    for (x in 252..262 step 3) round(x, 182, 1, 26, 0, solid(0x242923, 148))
    disk(153, 198, 100, vertical(98, 298, *metal))
    disk(153, 195, 100, shade(78, 132, 227, 252, *metal))
    disk(153, 195, 94, solid(0x3c4442))
    disk(153, 195, 92, shade(87, 130, 219, 260, 0xbcc0b9, 0x636865, 0xb6b9b2, 0xf3f0e8))
    disk(153, 195, 87, solid(0x0b1b19))
    disk(153, 195, 84, shade(100, 117, 200, 270, 0x132924, 0x366158, 0x163b35, 0x0d201f))
    c.save()
    c.translate(153f, 195f)
    repeat(60) { i ->
        if (i % 5 == 0) {
            round(-3, -79, 6, if (i == 0) 20 else 15, 2, horizontal(-3, 3, 0x9a9e94, 0xfffae8, 0xc4bea9))
        } else {
            round(-1, -79, 2, 6, 1, solid(0xe0dac7, 206))
        }
        c.rotate(6f)
    }
    // Seconds subdial and hands, set to ten past ten.
    disk(0, 37, 21, stroke(solid(0xbfbfa0), 1f))
    disk(0, 37, 19, vertical(18, 56, 0x16352a, 0x245145))
    c.save()
    c.translate(0f, 37f)
    repeat(12) {
        round(-1, -18, 2, 4, 1, solid(0xf7e9c9, 184))
        c.rotate(30f)
    }
    c.drawLine(-10f, 12f, 3f, -4f, stroke(solid(0xff783e), 2f))
    disk(0, 0, 3, solid(0xebe1c8))
    c.restore()
    for ((angle, length) in listOf(-55f to 47, 60f to 64)) {
        c.save()
        c.rotate(angle)
        polygon(solid(0x0e1c18, 155), 2, 8, -4, -length+9, 2, -length+1, 7, -length+9)
        polygon(horizontal(-5, 5, 0xcfccb8, 0xfffbee, 0x9c9a90), 0, 7, -5, -length+8, 0, -length, 5, -length+8)
        c.restore()
    }
    disk(0, 0, 7, horizontal(-7, 7, *metal))
    disk(0, 0, 3, solid(0xdc652f))
    c.restore()
    c.drawArc(RectF(70f, 112f, 236f, 278f), 177f, 126f, false, solid(0xffffff, 16))
    c.restore()
}

private fun Studio.shoes() {
    shadow(219, 224, 193, 26, 74)
    shadow(221, 224, 162, 11, 112)
    // Staggered pair, with a muted far shoe behind the near one.
    c.save()
    c.translate(21f, -24f)
    c.rotate(-8f, 213f, 150f)
    c.scale(.96f, .92f, 213f, 150f)
    runner(0x36544b, 0x1a302a)
    c.restore()
    runner(0x568477, 0x214139)
}

private fun Studio.runner(teal: Int, dark: Int) {
    path(vertical(184, 224, 0x86582e, 0xc58945, 0x815026)) {
        moveTo(35f, 173f)
        lineTo(346f, 159f)
        quadTo(401f, 162f, 398f, 196f)
        quadTo(386f, 220f, 307f, 224f)
        lineTo(153f, 223f)
        lineTo(126f, 219f)
        lineTo(54f, 222f)
        quadTo(31f, 220f, 35f, 173f)
    }
    for (x in 49..326 step 8) {
        round(x, 214, 3, if (x in 113..151) 5 else 8, 1, solid(0x50391e, 129))
    }
    path(vertical(154, 216, 0xbda98a, 0xfff7e7, 0xe9dbbf, 0xbda889)) {
        moveTo(36f, 159f)
        lineTo(324f, 150f)
        quadTo(400f, 144f, 399f, 193f)
        quadTo(371f, 217f, 283f, 215f)
        lineTo(167f, 215f)
        quadTo(120f, 207f, 58f, 214f)
        quadTo(24f, 218f, 36f, 159f)
    }
    // Padded tongue, rolled collar, mesh and suede overlays.
    path(vertical(55, 113, 0xede1cb, 0xb7a281)) {
        moveTo(151f, 112f)
        lineTo(146f, 73f)
        quadTo(165f, 49f, 185f, 65f)
        lineTo(254f, 130f)
    }
    polygon(solid(0xd46936), 160, 69, 177, 66, 194, 81, 177, 93)
    path(shade(65, 71, 270, 182, 0xeeeadf, 0xcabca5, 0xfff9e9, 0xece4d1)) {
        moveTo(43f, 174f)
        quadTo(33f, 138f, 50f, 83f)
        quadTo(52f, 70f, 65f, 79f)
        cubicTo(122f, 132f, 143f, 78f, 177f, 80f)
        quadTo(202f, 83f, 283f, 133f)
        cubicTo(311f, 150f, 375f, 132f, 393f, 174f)
        cubicTo(351f, 192f, 244f, 189f, 187f, 181f)
        quadTo(116f, 169f, 43f, 174f)
    }
    path(vertical(74, 125, teal, dark)) {
        moveTo(45f, 103f)
        quadTo(49f, 66f, 66f, 78f)
        quadTo(92f, 103f, 117f, 100f)
        lineTo(96f, 127f)
        lineTo(41f, 121f)
    }
    path(vertical(106, 174, 0xd4c3ad, 0x9f8b72)) {
        moveTo(37f, 174f)
        lineTo(39f, 111f)
        quadTo(100f, 111f, 127f, 174f)
    }
    path(stroke(solid(0xf6efde), 1.4f)) {
        moveTo(43f, 117f)
        quadTo(86f, 117f, 118f, 173f)
    }
    path(vertical(146, 186, 0xd5c6af, 0x9d8971)) {
        moveTo(260f, 187f)
        quadTo(279f, 158f, 312f, 154f)
        quadTo(372f, 140f, 395f, 174f)
        quadTo(358f, 189f, 260f, 187f)
    }
    path(stroke(solid(0xfff7e5), 1.6f)) {
        moveTo(272f, 183f)
        quadTo(312f, 143f, 378f, 166f)
    }
    for (row in 0..3) for (col in 0..7) {
        disk(127+col*8+row*2, 125+row*8, 1, solid(0x8b7b65, 142))
    }
    path(horizontal(106, 261, dark, teal, dark)) {
        moveTo(108f, 173f)
        quadTo(149f, 173f, 191f, 125f)
        lineTo(222f, 137f)
        quadTo(197f, 154f, 195f, 182f)
        lineTo(174f, 179f)
        lineTo(184f, 156f)
        lineTo(143f, 175f)
    }
    polygon(solid(0xd56935), 206, 183, 218, 157, 235, 163, 226, 185)
    path(vertical(81, 160, 0xd3c5a9, 0xb1a087)) {
        moveTo(134f, 109f)
        quadTo(149f, 83f, 170f, 81f)
        quadTo(191f, 79f, 296f, 142f)
        lineTo(265f, 161f)
        quadTo(203f, 112f, 134f, 109f)
    }
    repeat(6) { i ->
        val x = 164 + i*19
        val y = 100 + i*6 + i*i/2
        disk(x, y, 6, solid(0x8b7960))
        disk(x, y, 4, solid(0x635748))
        val lace: Path.() -> Unit = {
            moveTo(x.toFloat(), y.toFloat())
            quadTo(x+5f, y-22f, x+21f, y-17f)
        }
        path(stroke(solid(0x756142, 110), 9f), lace)
        path(stroke(solid(0xfff9ef), 6f), lace)
    }
    path(stroke(solid(0x927e65), 1.3f)) {
        moveTo(38f, 179f)
        cubicTo(187f, 176f, 274f, 212f, 394f, 179f)
    }
    round(48, 186, 61, 11, 5, vertical(186, 197, dark, teal))
    round(53, 188, 45, 2, 1, solid(0xf4ffef, 99))
}

private fun Studio.mug() {
    shadow(181, 273, 171, 44, 81)
    shadow(155, 274, 121, 28, 127)
    val handle: Path.() -> Unit = {
        moveTo(249f, 119f)
        cubicTo(360f, 68f, 378f, 219f, 248f, 233f)
    }
    path(stroke(solid(0x8f806a), 29f), handle)
    path(stroke(horizontal(257, 353, 0x8b7961, 0xece1c6, 0xfffcee, 0xb3a992), 26f), handle)
    c.save()
    c.translate(0f, -7f)
    path(stroke(solid(0xffffff, 160), 4f), handle)
    c.restore()
    val navy = intArrayOf(0x0d2330, 0x3e6270, 0x183b4a, 0x091824, 0x273e4c)
    ellipse(154, 259, 109, 34, horizontal(45, 263, *navy))
    path(horizontal(34, 274, 0xb5a789, 0xf8f1da, 0xfffeef, 0xfff9e6, 0xe7dbc0, 0xb7aa90, 0xd5c9ae)) {
        moveTo(34f, 77f)
        lineTo(274f, 77f)
        lineTo(266f, 255f)
        cubicTo(261f, 298f, 47f, 298f, 42f, 255f)
        close()
    }
    path(solid(0xffffff, 127)) {
        moveTo(61f, 106f)
        lineTo(74f, 110f)
        lineTo(77f, 249f)
        quadTo(72f, 252f, 66f, 243f)
    }
    // A screen-printed sunset with two layers of mountains.
    disk(152, 191, 47, solid(0xd86837))
    for (y in 181..212 step 9) round(104, y, 96, 3, 0, solid(0xfff6e2))
    polygon(solid(0x57736e), 83, 222, 126, 175, 153, 202, 167, 188, 216, 227)
    polygon(solid(0xfff7dd), 108, 195, 126, 175, 142, 191, 129, 187, 124, 192, 122, 187)
    polygon(solid(0x1a454a), 82, 227, 109, 206, 134, 216, 180, 181, 224, 227)
    polygon(solid(0xfff7dd), 161, 196, 180, 181, 197, 199, 183, 193, 178, 197, 175, 192)
    for (x in listOf(93, 206, 217)) {
        val y = if (x == 206) 186 else 194
        for (i in 0..2) polygon(solid(0x163c41), x, y+i*9, x-8-i, y+15+i*9, x+8+i, y+15+i*9)
    }
    c.drawArc(RectF(54f, 200f, 254f, 247f), 28f, 124f, false, stroke(solid(0x244c4d), 3f))
    ellipse(154, 79, 124, 49, horizontal(30, 278, *navy))
    ellipse(154, 75, 122, 46, stroke(solid(0x56717a), 3f))
    ellipse(154, 75, 114, 39, horizontal(42, 266, 0x8a7e65, 0xcabca0, 0xfff7e1))
    c.save()
    c.clipPath(Path().apply { addOval(RectF(40f, 36f, 268f, 114f), Path.Direction.CW) })
    ellipse(154, 95, 113, 37, vertical(58, 118, 0x9b5726, 0x482510, 0x231711, 0x65301c))
    c.drawArc(RectF(48f, 61f, 260f, 122f), 196f, 60f, false, stroke(solid(0xf3c384, 158), 2f))
    ellipse(106, 76, 19, 3, solid(0xffe3ae, 75))
    c.restore()
}

private fun Studio.wallet() {
    c.save()
    c.rotate(-12f, 201f, 162f)
    shadow(207, 251, 180, 36, 101)
    shadow(205, 263, 152, 16, 128)
    // Folded layers, card edges and waxed saddle stitching.
    round(42, 60, 317, 207, 24, vertical(60, 267, 0x5c2f17, 0x9a4c25, 0x51200f))
    round(63, 62, 291, 199, 19, solid(0x32150c))
    round(89, 49, 224, 61, 9, horizontal(89, 313, 0xe6d3a2, 0xfff6d9, 0xb9a172))
    round(110, 56, 225, 52, 8, horizontal(110, 335, 0x365a52, 0x648176, 0x24433a))
    round(54, 69, 299, 186, 16, vertical(226, 255, 0xa9562a, 0x47200f, 0xae6131, 0x512612))
    round(41, 66, 315, 181, 20, solid(0x441a0c))
    round(40, 63, 43, 197, 19, horizontal(40, 83, 0x622710, 0xb46736, 0xcb7d46, 0x9f4f23))
    round(58, 62, 297, 180, 17, shade(82, 55, 249, 259,
        0x97471e, 0xc27742, 0xad5928, 0x8f3c18, 0x723114))
    val random = kotlin.random.Random(81)
    repeat(2) { layer ->
        val grain = FloatArray(6800) {
            if (it % 2 == 0) 52f + 289*random.nextFloat() else 72f + 159*random.nextFloat()
        }
        c.drawPoints(grain, stroke(solid(if (layer == 0) 0xffdeb0 else 0x371406, 37), 1.3f))
    }
    round(52, 73, 292, 158, 12, stroke(solid(0x511e0c, 175), 2f))
    for (y in listOf(73, 231)) for (x in 64..327 step 10) {
        round(x-1, y-2, 9, 4, 2, solid(0x421e0f, 174))
        round(x, y-1, 7, 2, 1, solid(0xf7bf7f))
    }
    for (x in listOf(52, 344)) for (y in 86..215 step 10) {
        round(x-1, y, 2, 7, 1, solid(0xe9ad72))
    }
    shadow(303, 173, 80, 41, 127)
    round(252, 122, 113, 68, 30, solid(0x4a200c))
    round(251, 117, 114, 68, 30, vertical(117, 185, 0xd1834b, 0xa95322, 0x7d3514))
    round(258, 124, 100, 54, 25, stroke(solid(0xe79d63, 175), 1.5f))
    disk(286, 153, 22, solid(0x552109))
    disk(285, 150, 21, shade(272, 134, 300, 169, 0x915426, 0xffecae, 0x96531c, 0xf2c778))
    disk(285, 150, 17, vertical(133, 167, 0xc08b43, 0xffdb8a, 0x966129))
    ellipse(281, 141, 8, 3, solid(0xfff4cf, 145))
    c.restore()
}

private fun Studio.keys() {
    val silver = intArrayOf(0x555654, 0xcccac0, 0xfefef7, 0x8d8f8b, 0x545451, 0xe0ded4)
    val brass = intArrayOf(0x88501e, 0xffdb8f, 0xffefbc, 0xc4893e, 0xa56b21, 0xffdfa0)
    shadow(180, 96, 78, 50, 52)
    disk(176, 81, 49, stroke(solid(0x4d463d), 12f))
    disk(176, 78, 49, stroke(shade(140, 27, 199, 130, *silver), 11f))
    disk(176, 78, 46, stroke(solid(0xfffdee, 148), 1.5f))
    c.save()
    c.translate(132f, 100f)
    c.rotate(28f)
    shadow(9, 91, 57, 111, 92)
    round(-42, -15, 84, 187, 40, solid(0x42200f))
    round(-42, -21, 84, 187, 40, shade(-33, 9, 35, 156, 0xd08b50, 0x904022, 0x673016))
    round(-35, -14, 70, 173, 35, stroke(solid(0x491d0e), 2f))
    round(-34, -13, 68, 171, 34, stroke(solid(0xf0c18a, 143), 1.5f))
    disk(0, 0, 15, shade(-11, -10, 11, 10, *brass))
    disk(0, 0, 10, solid(0x2b1911))
    disk(0, 115, 11, shade(-6, 106, 6, 124, *brass))
    disk(0, 115, 8, stroke(solid(0x5e3116, 140), 1.3f))
    c.restore()
    fun key(x: Int, y: Int, angle: Float, metal: IntArray, dark: Int) {
        c.save()
        c.translate(x.toFloat(), y.toFloat())
        c.rotate(angle)
        shadow(3, 31, 56, 54, 105)
        shadow(4, 127, 29, 98, 90)
        val blade = intArrayOf(-18, 45, 18, 45, 18, 83, 10, 83, 10, 102, 4, 109,
            11, 117, 11, 132, 2, 141, 10, 149, 10, 161, 4, 167, 10, 176,
            10, 185, -2, 198, -14, 188, -14, 83, -18, 83)
        c.save()
        c.translate(3f, 3f)
        polygon(solid(dark), *blade)
        c.restore()
        polygon(horizontal(-15, 15, *metal), *blade)
        round(-8, 76, 5, 109, 2, solid(dark, 161))
        round(-9, 76, 2, 109, 1, solid(0xfff8da, 197))
        round(-21, 67, 42, 10, 2, vertical(67, 77, *metal))
        round(-41, -16, 86, 81, 34, solid(dark))
        round(-43, -20, 86, 81, 34, shade(-26, -12, 36, 67, *metal))
        round(-36, -14, 72, 68, 29, stroke(solid(dark, 136), 1.7f))
        disk(0, 0, 11, vertical(-11, 11, dark, 0xfffaeb))
        disk(0, 0, 9, solid(0x312920))
        for (i in -2..2) round(-21+i*i, 29+i*5, 42-i*i*2, 2, 1, solid(dark, 158))
        c.restore()
    }
    key(213, 110, -34f, silver, 0x565856)
    key(177, 127, -3f, brass, 0x70441a)
    // Only the front spans of the split ring cross the eyelets.
    for ((start, sweep) in listOf(8f to 33f, 57f to 32f, 154f to 35f)) {
        val ring = RectF(127f, 29f, 225f, 127f)
        c.drawArc(ring, start, sweep, false, stroke(solid(0x534c40), 12f))
        c.drawArc(ring, start, sweep, false, stroke(vertical(48, 130, *silver), 10f))
        c.drawArc(ring, start, sweep, false, stroke(solid(0xfffdf5, 183), 2f))
    }
}

private fun Studio.cassette() {
    // The leads curve behind the case and return to the earbuds in the foreground.
    val leads: Path.() -> Unit = {
        moveTo(80f, 117f)
        cubicTo(81f, 37f, 382f, 20f, 393f, 137f)
        cubicTo(405f, 257f, 290f, 205f, 235f, 293f)
        moveTo(318f, 80f)
        cubicTo(363f, 107f, 409f, 227f, 343f, 249f)
        quadTo(306f, 262f, 294f, 301f)
    }
    c.save()
    c.translate(2f, 5f)
    path(stroke(solid(0x462612, 48), 7f), leads)
    c.restore()
    path(stroke(solid(0x9a8873), 6f), leads)
    path(stroke(solid(0xfff7e7), 4f), leads)

    c.save()
    c.rotate(-13f, 190f, 156f)
    shadow(198, 240, 176, 33, 105)
    shadow(193, 246, 154, 14, 119)
    val steel = intArrayOf(0x716e67, 0xd9d7cf, 0xfffdf3, 0xbab8af, 0x74716b)
    for (x in listOf(95, 137, 194, 230)) {
        round(x, 51, 31, 21, 4, vertical(51, 72, 0x716f6b, 0x272826, 0x100f0e))
        round(x+2, 52, 27, 3, 1, solid(0x96958c))
    }
    round(269, 56, 23, 13, 3, vertical(56, 69, 0xff9757, 0xe24920, 0x913419))
    round(42, 77, 298, 172, 12, horizontal(42, 340, 0x26231f, 0x575550, 0x21201e, 0x454441, 0x171615))
    round(58, 228, 264, 16, 3, stroke(solid(0x111111), 1.4f))
    for (x in 267..310 step 5) round(x, 233, 3, 8, 1, solid(0x10100e))
    round(40, 64, 299, 167, 11, horizontal(40, 339, *steel))
    round(40, 63, 297, 160, 10, vertical(63, 223, *steel))
    round(42, 65, 293, 155, 8, shade(48, 88, 322, 175,
        0xd1cfc5, 0xaaa8a1, 0xdad8cd, 0xf9f6ed, 0xb0afa9))
    val random = kotlin.random.Random(96)
    repeat(340) {
        val x = 46 + random.nextInt(218)
        round(x, 69 + random.nextInt(146), random.nextInt(10, 66), 1, 0,
            solid(if (it % 2 == 0) 0x514637 else 0xffffff, 18))
    }
    for (x in listOf(50, 327)) {
        round(x, 66, 2, 153, 1, solid(0x524f49, 103))
        round(x+2, 66, 1, 153, 0, solid(0xffffff, 193))
    }
    // Tinted acrylic over two unequal tape packs.
    round(118, 108, 186, 58, 6, vertical(108, 166, 0x565450, 0xfffcf3))
    round(120, 110, 182, 54, 5, solid(0x201e1a))
    c.save()
    c.clipRect(122f, 112f, 300f, 162f)
    round(122, 112, 178, 50, 0, vertical(112, 162, 0x302d28, 0x6e614d))
    for (x in listOf(151, 271)) {
        val pack = if (x == 151) 46 else 31
        disk(x, 145, pack, vertical(104, 170, 0x171311, 0x39271b))
        for (r in 21 until pack step 4) disk(x, 145, r, stroke(solid(0xac855f, 58), .7f))
        disk(x, 145, 17, vertical(128, 162, *steel))
        disk(x, 145, 13, solid(0x171713))
        repeat(6) {
            round(x-2, 131, 4, 6, 1, solid(0xd6d0bc))
            c.rotate(60f, x.toFloat(), 145f)
        }
    }
    for (x in 201..231 step 5) round(x, 130, 1, if (x % 10 == 1) 8 else 4, 0, solid(0xeae0cc, 180))
    polygon(solid(0xfdf9ed, 35), 122, 112, 235, 112, 194, 162, 122, 162)
    polygon(solid(0xfff6e2, 46), 266, 112, 300, 112, 300, 162, 230, 162)
    c.restore()
    for (i in 0..6) round(67+i*5, 177, 2, 24, 1, solid(0x56544c))
    round(267, 189, 32, 5, 2, solid(0x484641))
    round(267, 189, 10, 5, 2, solid(0xe45828))
    c.restore()

    for ((x, y) in listOf(230 to 293, 290 to 302)) {
        shadow(x, y+14, 34, 12, 83)
        c.save()
        c.translate(x.toFloat(), y.toFloat())
        c.rotate(if (x == 230) 41f else 24f)
        round(-7, -41, 14, 44, 6, horizontal(-7, 7, 0xc2b49c, 0xfffef4, 0xa39480))
        ellipse(0, 0, 21, 18, shade(-10, -14, 7, 18, 0xfffcf3, 0xeee6d4, 0x938674))
        ellipse(-5, -5, 10, 4, solid(0xffffff, 174))
        for (i in -2..2) disk(i*3, 6-i*i/2, 1, solid(0x564d42))
        c.restore()
    }
}
