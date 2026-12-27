package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.util.lerp
import kotlin.math.absoluteValue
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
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
    add: (String,String) -> Unit, camera: () -> Unit, hasItems: Boolean, coverId:Long
) {
    val preview = active.isEmpty()
    val allArchived = preview && hasItems
    val slides = remember(active,demo,coverId) {
        if (preview) demo.filter { it.id != -9L }
        else albumOrder(active,coverId).take(12)
    }
    val places = remember(active) { shelves(active) }
    var templates by rememberSaveable { mutableStateOf(false) }
    var locationSheet by rememberSaveable {mutableStateOf(false)}
    val width = windowDp.width.coerceAtMost(760.dp)
    val coverHeight = (width*.91f).coerceAtMost((windowDp.height*.465f).coerceIn(255.dp,450.dp))
    val recent = remember(active,demo,slides,allArchived) {
        if (allArchived) emptyList()
        else if (preview) listOf(-2L,-6L,-10L,-3L,-4L,-5L,-7L,-8L).map { id->demo.first{it.id==id} }
        else active.filterNot { it.id == slides.first().id }.take(20)
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=24.dp)) {
        item {
            Column(Modifier.background(Brush.radialGradient(listOf(Color(0xff513223),Espresso)))
                .fiber(.65f).padding(bottom=12.dp)) {
                CompositionLocalProvider(LocalContentColor provides Print) {
                    Row(Modifier.fillMaxWidth().padding(start=18.dp,end=7.dp).heightIn(min=60.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Brand() }
                        IconButton(search){ Icon(Icons.Outlined.Search,"搜索物品",Modifier.size(27.dp)) }
                        VerticalDivider(Modifier.height(21.dp),color=Print.copy(.55f))
                        IconButton(camera) { CameraGlyph() }
                    }
                    if (allArchived) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            PieceArt(Item(), Modifier.rotate(-4f).widthIn(max = 300.dp)
                                .fillMaxWidth(.74f).aspectRatio(1.4f).shadow(6.dp)
                                .background(Print).padding(9.dp).padding(bottom = 10.dp))
                            Text("藏品都已归档", Modifier.padding(top = 24.dp), fontFamily = AlbumSerif,
                                fontSize = 23.sp)
                            TextButton({ collection(null) }) {
                                Text("查看归档物品", color = Amber, fontFamily = AlbumSerif, fontSize = 16.sp)
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Amber)
                            }
                        }
                    } else key(slides.first().id) {
                        val pager = rememberPagerState { slides.size }
                        HorizontalPager(pager,Modifier.fillMaxWidth().height(coverHeight),
                            key={slides[it].id}) { index ->
                            val item=slides[index]
                            val behind = slides.getOrNull((index+1)%slides.size)
                            Box(Modifier.graphicsLayer {
                                val d = ((pager.currentPage - index) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f,1f)
                                scaleX = lerp(1f,.91f,d)
                                scaleY = scaleX
                                rotationZ = (if(index < pager.currentPage) -3f else 3f) * d
                                alpha = lerp(1f,.55f,d)
                            }) { AlbumCover(item,behind,today,open) }
                        }
                        if (slides.size>1) Row(Modifier.fillMaxWidth().padding(start=18.dp,end=18.dp,bottom=8.dp)
                            .clearAndSetSemantics { contentDescription="相纸，第 ${pager.currentPage+1} 张，共 ${slides.size} 张" },
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            slides.indices.forEach { i ->
                                val selected = i==pager.currentPage
                                val length by animateDpAsState(if(selected) 17.dp else 4.dp,label="当前相纸")
                                Box(Modifier.width(length).height(3.dp).background(if(selected) Amber else Print.copy(.38f),CircleShape))
                            }
                            Spacer(Modifier.weight(1f))
                            Text("${(pager.currentPage+1).toString().padStart(2,'0')} / ${slides.size.toString().padStart(2,'0')}",
                                fontFamily=AlbumMono,fontSize=12.sp,color=Print.copy(alpha=.85f))
                        }
                    }
                    val rule=Print.copy(.6f)
                    Column(Modifier.padding(horizontal=18.dp)) {
                        HorizontalDivider(color=rule,thickness=.65.dp)
                        Row(Modifier.fillMaxWidth().clickable {
                            if (preview) add("","") else locationSheet=true
                        }.heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                            Icon(if(preview) Icons.Outlined.Add else Icons.Outlined.LocationOn,
                                null,Modifier.size(23.dp),tint=Amber)
                            Text(if(preview) (if(hasItems) "收录新物品" else "收录第一件物品") else "收纳位置",
                                Modifier.weight(1f).padding(start=8.dp),fontFamily=AlbumSerif,fontSize=17.sp)
                            if(!preview) Text(places.count{it.place.isNotBlank()}.let { if(it==0) "待整理" else "$it 处" },fontFamily=AlbumSerif,fontSize=16.sp)
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null)
                        }
                        HorizontalDivider(color=rule,thickness=.65.dp)
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item {
                SectionTitle(if(preview) "相册选样" else "最近收录",
                    if(preview) "按名称收录" else "全部 ${active.size} 件") {
                    if(preview) templates=true else collection(null)
                }
                FilmStrip(recent,open,Modifier.padding(horizontal=12.dp))
            }
        }
        if (allArchived) {
            item {
                SectionTitle("快速收录", "更多名称") { templates = true }
                Box(Modifier.padding(horizontal = 16.dp)) {
                    TemplateRow(starterNames) { add(it, "") }
                }
            }
        } else if(!preview) {
            item {
                SectionTitle("常用位置","快速收录") { templates=true }
            }
            items(places.take(4),key={it.place}) { shelf ->
                ShelfRow(shelf,{collection(shelf.place)})
            }
        }
    }
    if (locationSheet) ShelfSheet(places,{locationSheet=false}, {collection(it)},{add("",it)})
    if (templates) TemplateSheet(demo,{templates=false}) { add(it,"") }
}

@Composable
private fun SectionTitle(title:String,action:String,click:()->Unit) {
    Row(Modifier.fillMaxWidth().padding(start=18.dp,end=10.dp).heightIn(min=53.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Text(title,Modifier.weight(1f).padding(end=4.dp),fontFamily=AlbumSerif,fontWeight=FontWeight.Black,fontSize=23.sp,lineHeight=29.sp)
        TextButton(click) {
            Text(action,fontFamily=AlbumSerif,fontSize=15.sp,color=palette.primary)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AlbumSheet(close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest=close,containerColor=palette.background,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        shape=RoundedCornerShape(topStart=16.dp,topEnd=16.dp)) {
        // The status bar overlays the dark album. Only the navigation bar sits on the sheet.
        val view = LocalView.current
        val lightSheet = palette.background.luminance() > .5f
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                val bars = WindowCompat.getInsetsController(window, view)
                bars.isAppearanceLightStatusBars = false
                bars.isAppearanceLightNavigationBars = lightSheet
            }
        }
        content()
    }
}

private val starterNames = listOf("钥匙","搪瓷杯","皮钱包")

@Composable
private fun TemplateRow(namesRow: List<String>, choose: (String) -> Unit) {
    Row(Modifier.padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        for(name in namesRow) {
            Column(Modifier.weight(1f).shadow(2.dp).background(paper)
                .clickable(role = Role.Button, onClickLabel = "按名称收录") {choose(name)}.padding(5.dp)) {
                PieceArt(Item(name=name),Modifier.fillMaxWidth().aspectRatio(1.12f))
                Text(name,fontFamily=AlbumSerif,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
                    modifier=Modifier.padding(horizontal=3.dp,vertical=6.dp))
            }
        }
        repeat(3-namesRow.size){Spacer(Modifier.weight(1f))}
    }
}

@Composable
private fun TemplateSheet(demo:List<Item>,close:()->Unit,choose:(String)->Unit) {
    val names=remember(demo) {
        starterNames + demo.map{it.name}
    }
    AlbumSheet(close) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max=windowDp.height*.82f),
            contentPadding=PaddingValues(horizontal=15.dp,vertical=6.dp)) {
            item {
                SectionTitle("快速收录","自填名称") { close();choose("") }
                Text("选一个名称，进入档案后可以修改。",color=quiet,fontSize=14.sp,
                    modifier=Modifier.padding(start=5.dp,bottom=18.dp))
            }
            items(names.chunked(3)) { namesRow ->
                TemplateRow(namesRow) { close(); choose(it) }
            }
        }
    }
}

@Composable
private fun AlbumCover(item:Item,behind:Item?,today:Long,open:(Item)->Unit) {
    val date = if (item.id<0) LocalDate.ofEpochDay(today-minOf(11L,LocalDate.ofEpochDay(today).dayOfMonth-1L))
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
                Text("’"+date.format(stampFormat),Modifier.align(Alignment.BottomEnd).padding(7.dp)
                    .background(Espresso.copy(alpha=.73f),RoundedCornerShape(3.dp))
                    .padding(horizontal=5.dp,vertical=1.dp),
                    color=Color(0xffffa44e),fontFamily=AlbumMono,fontSize=14.sp,fontWeight=FontWeight.Bold,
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
