package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

private val stampFormat = DateTimeFormatter.ofPattern("yy MM dd",Locale.ROOT)

@Composable
fun Gallery(
    active: List<Item>, demo: List<Item>, today: Long,
    open: (Item) -> Unit, search: () -> Unit, collection: (String?) -> Unit,
    add: (String) -> Unit, camera: () -> Unit, hasItems: Boolean, coverId:Long
) {
    val preview = active.isEmpty()
    val slides = remember(active,demo,coverId) {
        if (preview) demo.filter { it.id != -9L }
        else albumOrder(active,coverId).take(12)
    }
    val places = remember(active) { active.locations() }
    var locationSheet by rememberSaveable {mutableStateOf(false)}
    val width = windowDp.width.coerceAtMost(760.dp)
    val coverHeight = (width*.94f).coerceAtMost((windowDp.height*.465f).coerceIn(255.dp,450.dp))
    val recent = remember(active,demo) {
        if (preview) listOf(-2L,-6L,-10L,-3L,-4L,-5L,-7L,-8L).map { id->demo.first{it.id==id} }
        else active.take(20)
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=24.dp)) {
        item {
            Column(Modifier.background(Brush.radialGradient(listOf(Color(0xff513223),Espresso)))
                .fiber(.65f).padding(bottom=12.dp)) {
                CompositionLocalProvider(LocalContentColor provides Print) {
                    Row(Modifier.fillMaxWidth().padding(start=18.dp,end=7.dp).heightIn(min=65.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Brand() }
                        IconButton(search){ Icon(Icons.Outlined.Search,"搜索物品",Modifier.size(27.dp)) }
                        VerticalDivider(Modifier.height(21.dp),color=Print.copy(.55f))
                        IconButton(camera) { CameraGlyph() }
                    }
                    key(slides.first().id) {
                        val pager = rememberPagerState { slides.size }
                        HorizontalPager(pager,Modifier.fillMaxWidth().height(coverHeight),
                            key={slides[it].id}) { index ->
                            val item=slides[index]
                            val behind = slides.getOrNull((index+1)%slides.size)
                            AlbumCover(item,behind,today,open)
                        }
                    }
                    val rule=Print.copy(.6f)
                    Column(Modifier.padding(horizontal=18.dp)) {
                        HorizontalDivider(color=rule,thickness=.65.dp)
                        Row(Modifier.fillMaxWidth().clickable {
                            if (preview) add("") else locationSheet=true
                        }.heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                            Icon(if(preview) Icons.Outlined.Add else Icons.Outlined.LocationOn,
                                null,Modifier.size(23.dp),tint=Amber)
                            Text(if(preview) "收录第一件物品" else "收纳位置",
                                Modifier.weight(1f).padding(start=8.dp),fontFamily=AlbumSerif,fontSize=17.sp)
                            if(!preview) Text(places.count{it.key.isNotBlank()}.toString()+" 处",fontFamily=AlbumSerif,fontSize=16.sp)
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null)
                        }
                        HorizontalDivider(color=rule,thickness=.65.dp)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(start=18.dp,end=10.dp).heightIn(min=56.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text(if(preview) "相册选样" else "最近收录",Modifier.weight(1f),
                    fontFamily=AlbumSerif,fontWeight=FontWeight.Black,fontSize=24.sp)
                TextButton({if(preview && !hasItems) add("") else collection(null)}) {
                    Text(if(preview) { if(hasItems) "已归档" else "快速收录" } else "全部 ${active.size} 件",
                        fontFamily=AlbumSerif,fontSize=15.sp,color=palette.onBackground)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,Modifier.size(18.dp))
                }
            }
            FilmStrip(recent,open,Modifier.padding(horizontal=12.dp))
        }
        item {
            Text(if(preview) "轻点名称，快速收录" else "常用位置",
                Modifier.padding(start=18.dp,top=22.dp,bottom=8.dp),fontSize=18.sp,fontFamily=AlbumSerif)
        }
        if(preview) {
            items(demo.chunked(3)) { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal=12.dp)) {
                    row.forEach { piece ->
                        TextButton({add(piece.name)},Modifier.weight(1f),contentPadding=PaddingValues(3.dp)) {
                            Text(piece.name,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                    }
                    if(row.size<3) Spacer(Modifier.weight((3-row.size).toFloat()))
                }
            }
        } else items(places.take(4),key={it.key}) { entry ->
            PlaceLine(entry.key,entry.value) {collection(entry.key)}
        }
    }
    if (locationSheet) {
        androidx.compose.ui.window.Dialog({locationSheet=false}) {
            Surface(shape=RoundedCornerShape(8.dp),color=paper) {
                Column(Modifier.fillMaxWidth().heightIn(max=windowDp.height*.75f)) {
                    Row(Modifier.fillMaxWidth().padding(start=18.dp,end=5.dp).heightIn(min=64.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Text("收纳位置",Modifier.weight(1f),fontFamily=AlbumSerif,fontSize=23.sp)
                        IconButton({locationSheet=false}) {Icon(Icons.Outlined.Close,"关闭")}
                    }
                    LazyColumn(Modifier.weight(1f,fill=false)) {
                        items(places,key={it.key}) { entry ->
                            PlaceLine(entry.key,entry.value) {locationSheet=false;collection(entry.key)}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceLine(place:String,count:Int,go:()->Unit) {
    HorizontalDivider(Modifier.padding(horizontal=18.dp),color=palette.outlineVariant)
    Row(Modifier.clickable(onClick=go).heightIn(min=56.dp).padding(horizontal=18.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Outlined.LocationOn,null,tint=palette.primary,modifier=Modifier.size(20.dp))
        Text(place.ifBlank{"未设置位置"},Modifier.weight(1f).padding(horizontal=8.dp),
            fontFamily=AlbumSerif,maxLines=2,overflow=TextOverflow.Ellipsis)
        Text("$count 件",color=quiet)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=quiet)
    }
}

@Composable
private fun AlbumCover(item:Item,behind:Item?,today:Long,open:(Item)->Unit) {
    val date = if (item.id<0) LocalDate.ofEpochDay(today-11)
        else Instant.ofEpochMilli(item.created).atZone(ZoneId.systemDefault()).toLocalDate()
    BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
        val w = minOf(maxWidth*.80f,maxHeight*.99f)
        val h = maxHeight*.894f
        if (behind!=null && behind!=item) {
            Box(Modifier.offset(x=-w*.07f,y=4.dp).rotate(-10f).size(w*.95f,h*.84f)
                .shadow(8.dp).background(Color(0xffe5d1b8)).padding(10.dp)) {
                PieceArt(behind,Modifier.fillMaxSize())
            }
        }
        Column(Modifier.size(w,h).rotate(-4f).shadow(9.dp,RoundedCornerShape(3.dp))
            .background(Print).clickable(onClickLabel="打开物品档案"){open(item)}.fiber(.45f)
            .padding(start=13.dp,end=13.dp,top=14.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                PieceArt(item,Modifier.matchParentSize(),hero=true)
                Text("’"+date.format(stampFormat),Modifier.align(Alignment.BottomEnd).padding(9.dp),
                    color=Color(0xffff9936),fontFamily=AlbumMono,fontSize=14.sp,fontWeight=FontWeight.Bold,
                    style=LocalTextStyle.current.copy(shadow=Shadow(Color.Black,Offset(1f,1f),4f)))
            }
            Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(item.name,Modifier.weight(1f).padding(end=6.dp),fontFamily=AlbumSerif,
                    fontWeight=FontWeight.Black,fontSize=21.sp,lineHeight=27.sp,color=Espresso,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(if(item.id<0)"示例  "+item.frameNumber() else "NO. "+item.frameNumber(),
                    color=Espresso,fontFamily=AlbumMono,fontSize=12.sp,maxLines=1)
            }
        }
        Box(Modifier.align(Alignment.TopCenter).offset(y=maxHeight*.025f).rotate(-11f)
            .size(w*.27f,21.dp).background(Color(0xc5ce9145)).fiber(1f)
            .border(.6.dp,Color(0x55ffe2ac)))
    }
}

@Composable
private fun CameraGlyph() {
    Canvas(Modifier.size(26.dp).semantics {contentDescription="拍照收录"}) {
        val w=size.width
        val pen=Stroke(1.6.dp.toPx(),join=StrokeJoin.Round)
        val body=Path().apply {
            moveTo(.07f*w,.27f*w);lineTo(.31f*w,.27f*w);lineTo(.38f*w,.13f*w)
            lineTo(.62f*w,.13f*w);lineTo(.69f*w,.27f*w);lineTo(.93f*w,.27f*w)
            lineTo(.93f*w,.86f*w);lineTo(.07f*w,.86f*w);close()
        }
        drawPath(body,Print,style=pen)
        drawCircle(Print,.18f*w,Offset(.5f*w,.55f*w),style=pen)
    }
}
