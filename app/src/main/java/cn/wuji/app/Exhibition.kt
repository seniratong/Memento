package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily

@Composable
fun Gallery(
    active: List<Item>, demo: List<Item>, today: Long,
    open: (Item) -> Unit, search: () -> Unit, collection: (String?) -> Unit,
    add: (String) -> Unit, camera: () -> Unit, hasItems: Boolean
) {
    val preview = active.isEmpty()
    val slides = if (preview) demo.take(5) else active.take(5)
    val short = windowDp.height < 530.dp
    val cols = if(windowDp.width>=610.dp) 3 else 2
    val height = if (short) 192.dp else (windowDp.width * .835f).coerceIn(266.dp,385.dp)
    val places = remember(active) { active.locations() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom=22.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start=21.dp,end=14.dp)
                .height(if (short) 58.dp else 76.dp), verticalAlignment=Alignment.CenterVertically) {
                Brand()
                Spacer(Modifier.weight(1f))
                IconButton(search,Modifier.background(paper,CircleShape)) {
                    Icon(Icons.Outlined.Search,"搜索物品")
                }
            }
            key(slides.first().id) {
                val pager = rememberPagerState { slides.size }
                HorizontalPager(pager, contentPadding=PaddingValues(horizontal=18.dp),pageSpacing=18.dp) { index ->
                    val piece = slides[index]
                    Exhibit(piece,today,height,index,slides.size) { open(piece) }
                }
                if (slides.size>1) Row(Modifier.fillMaxWidth().padding(top=12.dp),
                    horizontalArrangement=Arrangement.spacedBy(5.dp,Alignment.CenterHorizontally)) {
                    slides.indices.forEach { i ->
                        val selected = i==pager.currentPage
                        val width by animateDpAsState(if (selected) 18.dp else 5.dp,label="展品页码")
                        Box(Modifier.height(4.dp).width(width).background(
                            if(selected) palette.primary else quiet.copy(.24f), CircleShape
                        ))
                    }
                }
            }
            Row(Modifier.padding(horizontal=18.dp).padding(top=16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Button({add("")},Modifier.weight(1f).heightIn(min=52.dp),shape=RoundedCornerShape(16.dp),
                    contentPadding=PaddingValues(horizontal=6.dp)) {
                    Icon(Icons.Outlined.Add,null,Modifier.size(22.dp))
                    Text("  快速收录",fontSize=16.sp,fontWeight=FontWeight.SemiBold)
                }
                FilledTonalButton(camera,Modifier.weight(1f).heightIn(min=52.dp),shape=RoundedCornerShape(16.dp),
                    contentPadding=PaddingValues(horizontal=6.dp)) {
                    CameraGlyph()
                    Text("  拍照收录",fontSize=16.sp,fontWeight=FontWeight.SemiBold)
                }
            }
        }
        if (!preview) {
            item {
                Row(Modifier.padding(start=20.dp,end=12.dp,top=15.dp).fillMaxWidth(),
                    verticalAlignment=Alignment.CenterVertically) {
                    Text("收纳位置",fontWeight=FontWeight.Bold,fontSize=20.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton({collection(null)}) {
                        Text("全部 ${active.size} 件")
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,Modifier.size(18.dp))
                    }
                }
                LazyRow(contentPadding=PaddingValues(horizontal=18.dp),
                    horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    items(places,key={it.key}) { (place,count) ->
                        Row(Modifier.clip(RoundedCornerShape(16.dp)).background(paper)
                            .clickable {collection(place)}.padding(horizontal=15.dp,vertical=14.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn,null,Modifier.size(19.dp),tint=palette.primary)
                            Text(place.ifBlank {"未设置位置"},Modifier.padding(horizontal=7.dp).widthIn(max=158.dp),
                                maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=15.sp)
                            Text(count.toString(),color=quiet,fontSize=14.sp)
                        }
                    }
                }
            }
        }
        if (preview || active.size>1) item {
            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(top=23.dp,bottom=14.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text(if(preview)"常用物品" else "近期收录",fontSize=20.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (preview) Text("轻点预填名称",color=quiet,fontSize=13.sp)
            }
        }
        val recent = if (preview) demo.drop(1) else active.drop(1).take(6)
        recent.chunked(cols).forEach { row ->
            item {
                Row(Modifier.padding(horizontal=18.dp),horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                    row.forEach { piece ->
                        PieceTile(piece,today,Modifier.weight(1f),preview) {
                            if(preview) add(piece.name) else open(piece)
                        }
                    }
                    repeat(cols-row.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
        if(preview && hasItems) item {
            TextButton({collection(null)},Modifier.padding(horizontal=16.dp)) {Text("前往藏品查看已归档物品")}
        }
    }
}

@Composable
private fun Exhibit(item:Item,today:Long,height:Dp,index:Int,count:Int,click:()->Unit) {
    val glow = item.tint()
    val warm = Color(0xfff4d4ac)
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(26.dp))
        .background(Color(0xff14372f)).clickable(onClick=click)) {
        Canvas(Modifier.matchParentSize()) {
            val center=Offset(size.width*.56f,size.height*.44f)
            drawRect(Brush.radialGradient(listOf(
                lerp(Color(0xff315347),glow,.57f),lerp(Color(0xff163b31),glow,.15f),Color(0xff122c27)
            ),center,size.maxDimension*.74f))
            repeat(6) { i ->
                drawCircle(warm.copy(alpha=.105f-i*.012f),size.minDimension*(.33f+i*.055f),
                    center,style=Stroke(.75.dp.toPx()))
            }
        }
        PieceArt(item,Modifier.matchParentSize(),hero=true)
        if (item.photo!=null) Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(.66f),.3f to Color.Transparent,.5f to Color.Transparent,1f to Color.Black.copy(.83f))))
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=16.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(Color(0xffffae69),CircleShape))
            Text(if(item.id<0)"  示例展品" else "  我的展品",color=Color.White,fontSize=13.sp)
            Spacer(Modifier.weight(1f))
            Text("0${index+1} / 0$count",color=Color.White.copy(.83f),fontSize=12.sp,fontFamily=FontFamily.Monospace)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal=20.dp,vertical=16.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end=12.dp)) {
                Text(item.name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=24.sp,lineHeight=30.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                val detail = item.heldDays(today)?.let {"已陪伴 $it 天"} ?: item.place
                Text(listOf(item.category,detail).filter(String::isNotBlank).joinToString("   /   "),
                    color=Color.White.copy(.84f),fontSize=13.sp,lineHeight=19.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Box(Modifier.size(41.dp).background(Color.White.copy(.14f),CircleShape)
                .border(1.dp,Color.White.copy(.3f),CircleShape),contentAlignment=Alignment.Center){
                Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,tint=Color.White,modifier=Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun CameraGlyph() {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(21.dp)) {
        val pen = Stroke(1.65.dp.toPx())
        val w = size.width
        drawRoundRect(ink,Offset(.05f*w,.22f*w),Size(.9f*w,.64f*w),CornerRadius(w*.13f),style=pen)
        drawCircle(ink,w*.155f,Offset(w*.5f,w*.54f),style=pen)
        drawLine(ink,Offset(w*.35f,.08f*w),Offset(w*.65f,.08f*w),1.65.dp.toPx())
    }
}

@Composable
fun PieceTile(item:Item,today:Long,modifier:Modifier,template:Boolean=false,click:()->Unit) {
    Column(modifier.padding(bottom=17.dp).clip(RoundedCornerShape(17.dp)).clickable(onClick=click)) {
        Box {
            PieceArt(item,Modifier.fillMaxWidth().aspectRatio(1.26f).clip(RoundedCornerShape(18.dp)))
            if(template) Icon(Icons.Outlined.Add,null,Modifier.align(Alignment.TopEnd).padding(8.dp)
                .background(paper.copy(.9f),CircleShape).padding(5.dp).size(16.dp),tint=palette.primary)
        }
        Text(item.name,Modifier.padding(start=4.dp,top=9.dp,end=4.dp),fontSize=16.sp,
            fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        if(!template) Text(item.place.ifBlank {item.heldDays(today)?.let{"陪伴 $it 天"} ?: item.category},
            Modifier.padding(start=4.dp,end=4.dp),fontSize=13.sp,color=quiet,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
