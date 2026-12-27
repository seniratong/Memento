package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.*

val palette @Composable get() = MaterialTheme.colorScheme
val quiet @Composable get() = palette.onSurfaceVariant
val paper @Composable get() = palette.surface
val darkMode @Composable get() = palette.background.luminance() < 0.4f
val windowDp @Composable get() = with(LocalDensity.current) {
    val size = LocalWindowInfo.current.containerSize
    DpSize(size.width.toDp(),size.height.toDp())
}

fun samples(today: Long) = listOf(
    Item(-1,"胶片相机","数码",168000,today-364,place="书房 · 展示柜",note="用它拍下每次旅行的第一张照片。"),
    Item(-2,"降噪耳机","数码",129900,today-237,place="书桌"),
    Item(-3,"落日台灯","家居",32900,today-72,place="卧室 · 床头"),
    Item(-4,"帆布挎包","出行",21500,today-120),
    Item(-5,"设计手记","文娱",5600,today-26),
    Item(-6,"复古腕表","穿搭",76900,today-220),
    Item(-7,"轻薄笔记本电脑","数码",569900,today-497),
    Item(-8,"复古跑鞋","穿搭",42000,today-87),
    Item(-9,"深蓝手机","数码",399900,today-165),
    Item(-10,"磁带随身听","数码",36900,today-118,place="卧室 · 书架")
)

fun Item.objectKind():String {
    fun has(vararg s:String) = s.any { name.contains(it,true) }
    return when {
        has("鞋柜","鞋架","书柜","书桌","衣柜") -> "box"
        has("挎包","背包","书包","提包","手袋","帆布包","电脑包","相机包","旅行包","bag") -> "bag"
        has("钱包","wallet") -> "wallet"
        has("钥匙","keychain","keys") -> "keys"
        has("搪瓷杯","水杯","茶杯","马克杯","咖啡杯","mug") -> "mug"
        has("随身听","磁带","cassette","walkman") -> "cassette"
        has("手机","iphone","pixel","smartphone") -> "phone"
        has("笔记本电脑","笔电","电脑","macbook","laptop") -> "laptop"
        has("手表","腕表","watch") -> "watch"
        has("鞋","球靴","sneaker","shoe") -> "shoes"
        has("相机","单反","镜头","camera","摄影机") -> "camera"
        has("耳机","headphone","airpods") -> "headphones"
        has("灯","lamp") -> "lamp"
        has("书","日记","手记","绘本","杂志","小说","book") -> "book"
        else -> "box"
    }
}

fun Item.tint() = accent?.let { Color(it).copy(alpha=1f) } ?: when(objectKind()){
    "keys" -> Color(0xffb78646)
    "wallet" -> Color(0xff946146)
    "mug" -> Color(0xff78838b)
    "cassette" -> Color(0xff947048)
    "laptop" -> Color(0xff86a5bc)
    "phone" -> Color(0xff8e9db0)
    "shoes" -> Color(0xffbf935d)
    "watch" -> Color(0xffb38664)
    "camera" -> Color(0xff82a18d)
    "headphones" -> Color(0xff98a3b2)
    "lamp" -> Color(0xffd7a073)
    "bag" -> Color(0xffa2a57f)
    "book" -> Color(0xffb2886a)
    else -> when(category) {
        "数码" -> Color(0xff8b9fb4)
        "穿搭" -> Color(0xffbe8c91)
        "出行" -> Color(0xff97a987)
        "家居" -> Color(0xffc39e6e)
        "文娱" -> Color(0xffa694b5)
        else -> Color(0xffbca78e)
    }
}


val AlbumSerif = FontFamily(Font(R.font.album_serif, FontWeight.Bold))
val AlbumMono = FontFamily.Monospace
val Espresso = Color(0xff291a15)
val Print = Color(0xfffff1df)
val Amber = Color(0xffffac4d)

fun Item.frameNumber() = (if(id < 0) 25L + id else id).toString().padStart(3, '0')

fun albumOrder(pieces:List<Item>, coverId:Long):List<Item> {
    val chosen = pieces.indexOfFirst { it.id == coverId }
    if (chosen <= 0) return pieces
    return pieces.toMutableList().apply { add(0, removeAt(chosen)) }
}

// Nine separate frames, always read-only. Real records never inherit a sample image.
private val albumAtlas by lazy { android.util.LruCache<Int, Bitmap>(1) }

fun samplePhoto(context:Context, item:Item): Bitmap? {
    val index = when (item.id) {
        in -8L..-1L -> -item.id.toInt() - 1
        -10L -> 8
        else -> return null
    }
    val image = synchronized(albumAtlas) {
        albumAtlas.get(0) ?: BitmapFactory.decodeResource(context.resources,R.drawable.album_samples)
            ?.also { albumAtlas.put(0,it) }
    } ?: return null
    val side = image.width / 3
    return Bitmap.createBitmap(image, index % 3 * side + 2, index / 3 * side + 2, side - 4, side - 4)
}

// Only sample images are shared across screens. User photos stay scoped to their composition.
private val previewFrames by lazy { android.util.LruCache<Long, ImageBitmap>(9) }

@Composable
fun PieceArt(item:Item, modifier:Modifier, hero:Boolean=false, fullPhoto:Boolean=false) {
    val context = LocalContext.current
    val path = item.photo
    val sample = if (fullPhoto || hero) 1 else 3
    val demo = path == null && item.id < 0L
    val image by key(item.id, path, sample) {
        produceState<ImageBitmap?>(if (demo) previewFrames.get(item.id) else null) {
            if (value == null && (path != null || demo)) value = withContext(Dispatchers.IO) {
                if (path != null) BitmapFactory.decodeFile(path,BitmapFactory.Options().apply {
                    inSampleSize=sample
                })?.asImageBitmap()
                else samplePhoto(context,item)?.asImageBitmap()?.also { previewFrames.put(item.id,it) }
            }
        }
    }
    val tint = item.tint()
    val shaded = if (darkMode) lerp(Espresso,tint,.48f) else lerp(Color(0xffc69663),tint,.73f)
    val light = if (darkMode) lerp(Color(0xffecbc80),tint,.58f) else lerp(Print,tint,.25f)
    Box(modifier.background(shaded)) {
        val bmp = image
        if (bmp != null) Image(bmp,item.name, Modifier.fillMaxSize(),
            contentScale=if(fullPhoto) ContentScale.Fit else ContentScale.Crop)
        else if (!demo || item.id == -9L) Canvas(Modifier.fillMaxSize().fiber(.5f)) {
            val w = size.width
            val h = size.height
            if (w <= 0 || h <= 0) return@Canvas
            drawRect(Brush.radialGradient(listOf(light,shaded),Offset(w*.3f,h*.28f),size.maxDimension*.92f))
            // Broad shafts of window light across the still life, kept behind the drawing.
            val shade = Espresso.copy(alpha=.105f)
            val gold = Print.copy(alpha=.29f)
            drawRect(Brush.linearGradient(
                .0f to shade, .14f to shade, .19f to gold, .30f to gold, .33f to shade,
                .37f to shade, .405f to gold, .58f to gold, .62f to shade, 1f to Espresso.copy(.22f),
                start=Offset.Zero,end=Offset(w*.91f,h*.54f)))
            val inset = size.minDimension * if(hero) .075f else .08f
            translate(inset,inset) {
                drawObject(drawContext.canvas.nativeCanvas,item.objectKind(),w-2*inset,h-2*inset)
            }
        }
    }
}

@Composable
fun Brand() {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("物迹",fontFamily=AlbumSerif,fontSize=36.sp,lineHeight=46.sp,fontWeight=FontWeight.Black,
            letterSpacing=(-1.5).sp,maxLines=1)
        Text("Memento",Modifier.padding(start=9.dp,top=7.dp).weight(1f,fill=false),fontFamily=FontFamily.Serif,
            fontStyle=FontStyle.Italic,fontSize=23.sp,lineHeight=30.sp,letterSpacing=(-.7).sp,maxLines=1,
            overflow=TextOverflow.Ellipsis)
    }
}

@Composable
fun Dock(tab:Int, go:(Int)->Unit, add:()->Unit) {
    val labels=listOf("相册","藏品","回看","我的")
    Row(Modifier.fillMaxWidth().background(Espresso).selectableGroup().heightIn(min=65.dp).padding(vertical=3.dp),
        verticalAlignment=Alignment.CenterVertically) {
        labels.forEachIndexed { i,label ->
            if(i==2) Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                ShutterKey(add)
            }
            val active = i==tab
            val ink = if(active) Amber else Print.copy(alpha=.84f)
            Column(Modifier.weight(1f).selectable(selected=active, role=Role.Tab) {go(i)}
                .heightIn(min=52.dp).padding(vertical=3.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                Box(Modifier.size(44.dp,28.dp).background(
                    if(active) Amber.copy(alpha=.13f) else Color.Transparent,CircleShape
                ),contentAlignment=Alignment.Center) {
                    Canvas(Modifier.size(22.dp)) {
                        scale(size.width/24,size.height/24,Offset.Zero) {
                            val pen=Stroke(if(active)1.8f else 1.55f,cap=StrokeCap.Round,join=StrokeJoin.Round)
                            fun line(x:Float,y:Float,x2:Float,y2:Float) =
                                drawLine(ink,Offset(x,y),Offset(x2,y2),pen.width,StrokeCap.Round)
                            when(i) {
                                0 -> {
                                    drawRoundRect(ink,Offset(2f,3f),Size(20f,17.5f),CornerRadius(1.8f),style=pen)
                                    drawCircle(ink,1.7f,Offset(8f,8f))
                                    drawPath(Path().apply { moveTo(2f,18f);lineTo(8f,13f);lineTo(11f,15.5f);lineTo(16f,10f);lineTo(22f,16f) },ink,style=pen)
                                }
                                1 -> {
                                    drawRoundRect(ink,Offset(2f,8f),Size(20f,13f),CornerRadius(2f),style=pen)
                                    line(4f,5f,20f,5f);line(6f,2f,18f,2f);line(9f,12f,15f,12f)
                                }
                                2 -> {
                                    drawArc(ink,193f,310f,false,Offset(2.5f,2.5f),Size(19f,19f),style=pen)
                                    line(2f,5f,2f,10f);line(2f,10f,7f,10f);line(12f,6f,12f,12f);line(12f,12f,16f,14f)
                                }
                                3 -> {
                                    drawCircle(ink,4.5f,Offset(12f,6.8f),style=pen)
                                    drawArc(ink,180f,180f,false,Offset(3f,13f),Size(18f,16f),style=pen)
                                    line(3f,21f,21f,21f)
                                }
                            }
                        }
                    }
                }
                Text(label,fontSize=12.sp,lineHeight=18.sp,color=ink,fontWeight=if(active)FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
