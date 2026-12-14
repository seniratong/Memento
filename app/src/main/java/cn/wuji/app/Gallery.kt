package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import android.graphics.BitmapFactory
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
    Item(-1,"胶片相机","数码",168000,today-365,place="书房 · 展示柜",note="用它拍下每次旅行的第一张照片。"),
    Item(-2,"降噪耳机","数码",129900,today-237,place="书桌"),
    Item(-3,"落日台灯","家居",32900,today-72,place="卧室 · 床头"),
    Item(-4,"帆布挎包","出行",21500,today-120),
    Item(-5,"设计手记","文娱",5600,today-26),
    Item(-6,"复古腕表","穿搭",76900,today-220),
    Item(-7,"轻薄笔记本电脑","数码",569900,today-497),
    Item(-8,"复古跑鞋","穿搭",42000,today-87),
    Item(-9,"深蓝手机","数码",399900,today-165)
)

fun Item.objectKind():String {
    fun has(vararg s:String) = s.any { name.contains(it,true) }
    return when {
        has("鞋柜","鞋架","书柜","书桌","衣柜") -> "box"
        has("挎包","背包","书包","提包","手袋","帆布包","电脑包","相机包","旅行包","bag") -> "bag"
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

@Composable
fun PieceArt(item: Item, modifier: Modifier, hero: Boolean = false, fullPhoto: Boolean = false) {
    val path = item.photo
    val sample = if(fullPhoto) 1 else if(hero) 2 else 4
    val image by key(path, sample) {
        produceState<ImageBitmap?>(null) {
            if (path != null) value = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }
        }
    }
    val tint=item.tint()
    val base=if (darkMode) Color(0xff29312f) else Color(0xfff9f7f0)
    val background = Brush.linearGradient(listOf(lerp(base,tint,.12f),lerp(base,tint,.45f)))
    Box(if (hero) modifier else modifier.background(background)) {
        val bmp=image
        if(bmp!=null) Image(bmp,null,Modifier.fillMaxSize(),contentScale=if(fullPhoto) ContentScale.Fit else ContentScale.Crop)
        else Canvas(Modifier.fillMaxSize().then(
            if (hero && windowDp.height < 530.dp) Modifier.padding(start=170.dp,end=75.dp,top=12.dp,bottom=12.dp)
            else if (hero) Modifier.padding(start=19.dp,end=19.dp,top=32.dp,bottom=68.dp)
            else Modifier.padding(8.dp)
        )){
            drawObject(drawContext.canvas.nativeCanvas,item.objectKind(),size.width,size.height)
        }
    }
}

@Composable
private fun Emblem() {
    val color=palette.primary
    Canvas(Modifier.size(30.dp)) {
        scale(size.width/32, size.height/32, Offset.Zero){
            fun face(vararg points:Float) {
                val p=Path().apply{
                    moveTo(points[0],points[1])
                    for(i in 2 until points.size step 2) lineTo(points[i],points[i+1])
                    close()
                }
                drawPath(p,color)
            }
            face(1f,9f,14f,2f,27f,9f,14f,16f)
            face(1f,12f,12.5f,18.5f,12.5f,31f,1f,24f)
            face(15.5f,18.5f,27f,12f,27f,24f,15.5f,31f)
            drawCircle(Color(0xffd57c44),3f,Offset(27f,3f))
        }
    }
}

@Composable
fun Brand() {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Emblem()
        Spacer(Modifier.width(8.dp))
        Text("物迹",fontSize=26.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
        Spacer(Modifier.width(9.dp))
        Text("MEMENTO",fontSize=10.sp,letterSpacing=1.8.sp,fontWeight=FontWeight.SemiBold,color=quiet)
    }
}

@Composable
fun Dock(tab:Int, go:(Int)->Unit, add:()->Unit) {
    val labels=listOf("展馆","藏品","洞察","设置")
    HorizontalDivider(color=palette.outlineVariant.copy(.65f))
    Row(Modifier.fillMaxWidth().background(paper).heightIn(min=70.dp).padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
        labels.forEachIndexed { i,label ->
            if(i==2) Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                FilledIconButton(add,Modifier.size(52.dp),shape=CircleShape) {
                    Icon(Icons.Outlined.Add,"添加物品",Modifier.size(30.dp))
                }
            }
            val active=i==tab
            val ink=if(active) palette.primary else quiet.copy(alpha=.85f)
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable {go(i)}
                .semantics {selected=active}.padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Canvas(Modifier.size(24.dp)){
                    scale(size.width/24,size.height/24, Offset.Zero){
                        val stroke=Stroke(if(active)2.1f else 1.65f,cap=StrokeCap.Round,join=StrokeJoin.Round)
                        when (i) {
                            0 -> {
                                val home=Path().apply{moveTo(2.8f,10f);lineTo(12f,2.6f);lineTo(21.2f,10f);lineTo(21.2f,20.5f);lineTo(2.8f,20.5f);close()}
                                if(active)drawPath(home,ink.copy(.15f))
                                drawPath(home,ink,style=stroke)
                                drawLine(ink,Offset(9.7f,16.4f),Offset(14.3f,16.4f),2f,StrokeCap.Round)
                            }
                            1 -> for (x in listOf(3f,13.5f)) for(y in listOf(3f,13.5f))
                                drawRoundRect(ink,Offset(x,y),Size(7.5f,7.5f),CornerRadius(2f),style=stroke)
                            2 -> {
                                drawArc(ink,0f,270f,true,Offset(3f,5f),Size(16f,16f),style=stroke)
                                drawArc(ink,270f,90f,true,Offset(5f,2f),Size(17f,17f),style=stroke)
                            }
                            3 -> for ((idx,y) in listOf(5f,12f,19f).withIndex()) {
                                val x=if(idx==1) 15.5f else 8f
                                drawLine(ink,Offset(3f,y),Offset(x-2.5f,y),stroke.width,StrokeCap.Round)
                                drawLine(ink,Offset(x+2.5f,y),Offset(21f,y),stroke.width,StrokeCap.Round)
                                drawCircle(ink,2.3f,Offset(x,y),style=stroke)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(label,fontSize=11.sp,color=ink,fontWeight=if(active)FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
