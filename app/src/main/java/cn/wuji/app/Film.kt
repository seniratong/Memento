package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.random.Random

private val grain by lazy {
    val random = Random(1996)
    val pixels = IntArray(128*128) {
        val n = random.nextInt(24)
        (n shl 24) or if (random.nextBoolean()) 0xffefcd else 0x361704
    }
    android.graphics.Bitmap.createBitmap(pixels,128,128,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

fun Modifier.fiber(strength:Float=.5f) = drawWithCache {
    val shader=ShaderBrush(ImageShader(grain,TileMode.Repeated,TileMode.Repeated))
    onDrawWithContent {
        drawContent()
        drawRect(shader,alpha=strength)
    }
}

private val FilmInk=Color(0xff241611)

@Composable
private fun Edge(number:String, top:Boolean) {
    Box(Modifier.fillMaxWidth().height(17.dp).clearAndSetSemantics { },contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val n=(size.width/17.dp.toPx()).toInt().coerceAtLeast(3)
            val step=size.width/n
            for (i in 0 until n) {
                val x=(i+.5f)*step
                if (kotlin.math.abs(x-center.x)<17.dp.toPx()) continue
                drawRoundRect(Color(0xffd9bf9e),Offset(x-3.3.dp.toPx(),center.y-4.dp.toPx()),
                    Size(6.6.dp.toPx(),8.dp.toPx()),CornerRadius(1.3.dp.toPx()))
            }
        }
        Text(if(top) number else "▶", color=Amber,fontFamily=AlbumMono,
            fontSize=9.sp,lineHeight=11.sp,maxLines=1)
    }
}

@Composable
fun FilmFrame(item:Item,modifier:Modifier=Modifier,fullPhoto:Boolean=false) {
    Column(modifier.background(FilmInk).fiber(.56f).padding(horizontal=5.dp)) {
        Edge(item.frameNumber(),true)
        PieceArt(item,Modifier.weight(1f).fillMaxWidth(),hero=true,fullPhoto=fullPhoto)
        Edge(item.frameNumber(),false)
    }
}

@Composable
fun FilmStrip(pieces:List<Item>,open:(Item)->Unit,modifier:Modifier=Modifier) {
    if (pieces.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth().background(FilmInk).fiber(.55f)) {
        val slots=pieces.size.coerceIn(1,if(maxWidth>540.dp) 5 else 3)
        val cell=(maxWidth-5.dp)/slots
        val h=((maxWidth-5.dp)/3).coerceIn(82.dp,142.dp)
        if (pieces.size==1) {
            val item=pieces.single()
            Column(Modifier.fillMaxWidth().clickable(onClickLabel = "查看${item.name}的档案") {open(item)}.padding(horizontal=5.dp)) {
                Edge(item.frameNumber(),true)
                Row(Modifier.height(h),verticalAlignment=Alignment.CenterVertically) {
                    PieceArt(item,Modifier.fillMaxHeight().fillMaxWidth(.45f))
                    Column(Modifier.weight(1f).padding(horizontal=16.dp)) {
                        Text("NO. "+item.frameNumber(),color=Amber,fontSize=11.sp,fontFamily=AlbumMono)
                        Text(item.name,color=Print,fontSize=20.sp,fontFamily=AlbumSerif,
                            maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(item.place.ifBlank {item.category},color=Print.copy(.8f),fontSize=13.sp,
                            maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
                Edge(item.frameNumber(),false)
            }
        } else LazyRow(contentPadding=PaddingValues(start=5.dp)) {
            items(pieces,key={it.id}) { item ->
                Column(Modifier.width(cell).clickable(onClickLabel="查看${item.name}") {open(item)}
                    .padding(end=5.dp)) {
                    Edge(item.frameNumber(),true)
                    PieceArt(item,Modifier.fillMaxWidth().height(h)
                        .semantics { contentDescription=item.name })
                    Edge(item.frameNumber(),false)
                }
            }
        }
    }
}
