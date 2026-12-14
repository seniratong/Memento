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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import android.graphics.BitmapFactory
import kotlinx.coroutines.*
import kotlin.math.abs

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
    Item(-5,"设计手记","文娱",5600,today-26)
)

fun Item.objectKind():String {
    fun has(vararg s:String) = s.any { name.contains(it,true) }
    return when {
        has("相机","单反","镜头","camera","摄影机") -> "camera"
        has("耳机","headphone","airpods") -> "headphones"
        has("灯","lamp") -> "lamp"
        has("挎包","背包","书包","提包","手袋","帆布包","bag") -> "bag"
        has("书","日记","手记","绘本","杂志","小说","book") -> "book"
        else -> "box"
    }
}

fun Item.tint() = accent?.let { Color(it).copy(alpha=1f) } ?: when(objectKind()){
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
    val image by produceState<ImageBitmap?>(null,path,fullPhoto) {
        value = null
        if(path!=null) value=withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(path,BitmapFactory.Options().apply { inSampleSize = if(fullPhoto) 1 else if(hero) 2 else 4 })?.asImageBitmap()
        }
    }
    val tint=item.tint()
    val base=if (darkMode) Color(0xff29312f) else Color(0xfff9f7f0)
    Box(modifier.background(Brush.linearGradient(listOf(lerp(base,tint,.14f),lerp(base,tint,.42f))))) {
        val bmp=image
        if(bmp!=null) Image(bmp,null,Modifier.fillMaxSize(),contentScale=if(fullPhoto) ContentScale.Fit else ContentScale.Crop)
        else Canvas(Modifier.fillMaxSize().then(
            if (hero && windowDp.height < 530.dp) Modifier.padding(start=170.dp,end=86.dp,top=10.dp,bottom=10.dp)
            else if (hero) Modifier.padding(start=12.dp,end=12.dp,top=38.dp,bottom=68.dp)
            else Modifier.padding(5.dp)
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
    Row(Modifier.fillMaxWidth().heightIn(min=74.dp).padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        labels.forEachIndexed { i,label ->
            if(i==2) Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                FilledIconButton(add,Modifier.size(52.dp),shape=RoundedCornerShape(18.dp)) {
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

@Composable
fun Gallery(active:List<Item>, demo:List<Item>,today:Long,open:(Item)->Unit,search:()->Unit,all:()->Unit,add:()->Unit,hasArchive:Boolean) {
    val empty=active.isEmpty()
    val pieces=if(empty)demo else active
    val slides=pieces.take(5)
    val pager=rememberPagerState(pageCount={ slides.size })
    val short = windowDp.height < 530.dp
    val height = if (short) 194.dp else (windowDp.width - 55.dp).coerceIn(264.dp,380.dp)
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start=21.dp,end=14.dp).height(if(short) 56.dp else 78.dp),verticalAlignment=Alignment.CenterVertically) {
                Brand()
                Spacer(Modifier.weight(1f))
                IconButton(search,Modifier.background(paper,CircleShape)) {Icon(Icons.Outlined.Search,"搜索藏品")}
            }
            HorizontalPager(pager, contentPadding=PaddingValues(horizontal=20.dp),pageSpacing=18.dp) { index ->
                val item=slides[index]
                val date=item.heldDays(today)
                val ink=if(darkMode)Color(0xffedf3eb) else Color(0xff233b30)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).clickable {open(item)}) {
                    PieceArt(item,Modifier.fillMaxWidth().height(height),hero=true)
                    if(item.photo!=null) Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                        0f to Color.Black.copy(.58f),.34f to Color.Transparent,.52f to Color.Transparent,1f to Color.Black.copy(.80f))))
                    val fg=if(item.photo==null)ink else Color.White
                    Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(20.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(Color(0xffcc7240),CircleShape))
                        Text(if(empty)"  示例展品" else "  我的展品",color=fg,fontSize=12.sp,fontWeight=FontWeight.Medium)
                        Spacer(Modifier.weight(1f))
                        Text("Nº "+abs(item.id).toString().padStart(4,'0'),fontFamily=FontFamily.Serif,fontSize=14.sp,color=fg)
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name,color=fg,fontWeight=FontWeight.Bold,fontSize=23.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Text(if (date!=null)"${item.category}   /   已陪伴 $date 天" else item.place.ifEmpty {item.category},
                                color=fg.copy(.88f),fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        Box(Modifier.size(40.dp).background(Color.White.copy(.76f),CircleShape),contentAlignment=Alignment.Center){
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward,null,tint=Color(0xff1d3c30),modifier=Modifier.size(20.dp))
                        }
                    }
                }
            }
            if (slides.size>1) Row(Modifier.fillMaxWidth().padding(top=14.dp), horizontalArrangement=Arrangement.spacedBy(5.dp,Alignment.CenterHorizontally)) {
                slides.indices.forEach { i ->
                    val current=i==pager.currentPage
                    Box(Modifier.height(4.dp).width(if(current) 17.dp else 4.dp).background(if(current) palette.primary else quiet.copy(.25f),CircleShape))
                }
            }
            if(empty) {
                Button(add,Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,top=20.dp).heightIn(min=54.dp),shape=RoundedCornerShape(17.dp)){
                    Icon(Icons.Outlined.Add,null,Modifier.size(21.dp))
                    Text(if(hasArchive)"  收录新物品" else "  收录第一件物品",fontSize=16.sp,fontWeight=FontWeight.SemiBold)
                }
            }
            Row(Modifier.padding(start=21.dp,end=12.dp,top=12.dp).heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(if(empty)"示例馆" else if(active.size==1)"收纳概览" else "最近收录",fontWeight=FontWeight.Bold,fontSize=20.sp)
                Spacer(Modifier.weight(1f))
                if(empty) Text("点开展品了解物迹  ",color=quiet,fontSize=12.sp)
                else TextButton(all) { Text("全部 ${active.size} 件"); Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,Modifier.size(18.dp)) }
            }
            if(active.size==1) {
                val item=active.single()
                Row(Modifier.padding(horizontal=20.dp).fillMaxWidth().background(paper,RoundedCornerShape(20.dp)).padding(18.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("存放位置",fontSize=13.sp,color=quiet)
                        Spacer(Modifier.height(4.dp))
                        Text(item.place.ifBlank {"暂未记录"},maxLines=2,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium)
                    }
                    OutlinedButton(add){Text("再收一件")}
                }
            }
        }
        val recent=if(empty)pieces.drop(1) else pieces.drop(1).take(6)
        recent.chunked(2).forEach { pair ->
            item {
                Row(Modifier.padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    pair.forEach { item -> Tile(item,today,Modifier.weight(1f),open) }
                    if(pair.size==1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Tile(item:Item,today:Long,modifier:Modifier,open:(Item)->Unit) {
    Column(modifier.padding(bottom=16.dp).clip(RoundedCornerShape(18.dp)).clickable {open(item)}) {
        PieceArt(item,Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(18.dp)))
        Text(item.name,Modifier.padding(start=4.dp,top=9.dp,end=4.dp),fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
        val sub=item.place.ifBlank { item.heldDays(today)?.let{"陪伴 $it 天"} ?: item.category }
        Text(sub,Modifier.padding(start=4.dp,end=4.dp,bottom=2.dp),fontSize=13.sp,color=quiet,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
fun Library(list:List<Item>,today:Long,open:(Item)->Unit,add:()->Unit,search:Boolean=false,exit:()->Unit={}) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("全部") }
    var archive by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val focus=remember {FocusRequester()}
    val shown=remember(list,category,query,archive,sort) {
        val filtered=list.filter { it.archived==archive && (category=="全部" || it.category==category) &&
            listOf(it.name,it.place,it.category,it.note).any { s -> s.contains(query.trim(),true) } }
        when(sort){
            1 -> filtered.sortedByDescending {it.cents}
            2 -> filtered.sortedBy {it.bought?:Long.MAX_VALUE}
            else -> filtered
        }
    }
    if(search) LaunchedEffect(Unit) {focus.requestFocus()}
    Column(Modifier.padding(horizontal=20.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min=76.dp),verticalAlignment=Alignment.CenterVertically) {
            if(search) IconButton(exit){Icon(Icons.AutoMirrored.Outlined.ArrowBack,"返回")}
            Text(if(search)"搜索" else "藏品",fontWeight=FontWeight.Bold,fontSize=30.sp)
            Spacer(Modifier.weight(1f))
            TextButton({archive=!archive;category="全部"}) {
                Text(if(archive)"返回在用" else "已归档  "+list.count{it.archived})
            }
        }
        TextField(query,{ query=it },Modifier.fillMaxWidth().focusRequester(focus),placeholder={ Text("搜索物品、位置或备注") },
            leadingIcon={Icon(Icons.Outlined.Search,null)}, singleLine=true, shape=RoundedCornerShape(18.dp),
            colors=TextFieldDefaults.colors(focusedContainerColor=paper,unfocusedContainerColor=paper,
                focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent),
            trailingIcon={if(query.isNotEmpty())IconButton({query=""}){Icon(Icons.Outlined.Close,"清空")}})
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            (listOf("全部")+categories).forEach { label ->
                FilterChip(category==label, {category=label},label={Text(label)},shape=CircleShape,
                    colors=FilterChipDefaults.filterChipColors(selectedContainerColor=palette.primary,selectedLabelColor=palette.onPrimary))
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text((if(archive)"已归档" else "在用")+" · ${shown.size} 件",fontSize=14.sp,color=quiet)
            Spacer(Modifier.weight(1f))
            TextButton({ sort=(sort+1)%3 }) {Text(listOf("最近收录","价格从高到低","持有最久")[sort]+"  ↓")}
        }
        if(shown.isEmpty()) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=22.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text(when{
                    query.isNotBlank() || category!="全部" -> "没有匹配的物品"
                    archive -> "还没有归档物品"
                    else -> "还没有收录物品"
                },color=quiet)
                if(query.isNotEmpty() || category!="全部") TextButton({query="";category="全部"}){Text("清除筛选")}
                else if(!archive) TextButton(add){Text("添加物品")}
            }
        } else key(category,archive,query,sort) {
            LazyVerticalGrid(GridCells.Adaptive(145.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                items(shown,key={it.id}) { item->Tile(item,today,Modifier.fillMaxWidth(),open) }
            }
        }
    }
}
