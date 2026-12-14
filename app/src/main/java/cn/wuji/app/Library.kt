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
import androidx.compose.ui.window.Dialog

import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Library(
    model: Museum, today:Long, open:(Item)->Unit, add:()->Unit,
    search:Boolean=false, exit:()->Unit={}, place:String?=null, setPlace:(String?)->Unit={}
) {
    val list = model.items
    val focus = remember {FocusRequester()}
    val manager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("全部") }
    var archived by rememberSaveable {
        mutableStateOf(!search && list.isNotEmpty() && list.all { it.archived })
    }
    var order by rememberSaveable { mutableStateOf(PieceOrder.Recent) }
    var menu by remember { mutableStateOf("") }
    var searchPlace by rememberSaveable { mutableStateOf<String?>(null) }
    val spot = if(search) searchPlace else place
    fun filterLocation(value:String?) {
        if(search) searchPlace = value else setPlace(value)
    }
    val groups = remember(list,archived) {list.filter { it.archived==archived }.locations()}
    val shown = remember(list,query,category,spot,archived,order) {
        list.findPieces(query,category,spot,archived,order)
    }
    val grid = model.grid && !search
    var first by rememberSaveable {mutableStateOf(true)}
    if(search) LaunchedEffect(Unit) {
        if(first) {first=false; focus.requestFocus()}
    }
    val keyboard = WindowInsets.isImeVisible
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp)) {
        if (!keyboard || windowDp.height >= 550.dp) Row(Modifier.fillMaxWidth().heightIn(min=70.dp),verticalAlignment=Alignment.CenterVertically) {
            if(search) IconButton(exit){Icon(Icons.AutoMirrored.Outlined.ArrowBack,"返回")}
            Text(if(search)"搜索" else if(archived)"已归档" else "藏品",fontSize=28.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton({
                archived=!archived
                filterLocation(null)
                category="全部"
                manager.clearFocus()
            }) {Text(if(archived)"返回在用" else "已归档  "+list.count {it.archived})}
        }
        TextField(query,{query=it},Modifier.fillMaxWidth().focusRequester(focus),
            placeholder={Text("搜索名称、位置或备注",fontSize=15.sp)},
            leadingIcon={Icon(Icons.Outlined.Search,null)}, singleLine=true, shape=RoundedCornerShape(17.dp),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={manager.clearFocus()}),
            colors=TextFieldDefaults.colors(focusedContainerColor=paper,unfocusedContainerColor=paper,
                focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent),
            trailingIcon={if(query.isNotEmpty()) IconButton({query=""}){Icon(Icons.Outlined.Close,"清空")}})
        if (!keyboard || spot!=null || category!="全部") {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top=10.dp),
                horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Box {
                    FilterChip(spot!=null,{manager.clearFocus();menu="place"},shape=CircleShape,
                        label={Text(spot?.ifBlank{"未设置位置"}?:"位置",Modifier.widthIn(max=128.dp),maxLines=1,overflow=TextOverflow.Ellipsis)},
                        leadingIcon={Icon(Icons.Outlined.LocationOn,null,Modifier.size(17.dp))},
                        trailingIcon={Icon(Icons.Outlined.KeyboardArrowDown,null,Modifier.size(16.dp))})
                    if(menu=="place") Dialog(onDismissRequest={menu=""}) {
                        Surface(shape=RoundedCornerShape(24.dp),color=paper) {
                            LazyColumn(Modifier.fillMaxWidth().heightIn(max=windowDp.height*.7f),
                                contentPadding=PaddingValues(vertical=12.dp)) {
                                item {
                                    DropdownMenuItem(text={Text("全部位置")},onClick={filterLocation(null);menu=""})
                                }
                                items(groups,key={it.key}) { (where,count) ->
                                    DropdownMenuItem(text={Text(where.ifBlank{"未设置位置"},maxLines=2,overflow=TextOverflow.Ellipsis)},
                                        leadingIcon={if(spot==where) Icon(Icons.Outlined.Check,"已选中") else Icon(Icons.Outlined.LocationOn,null)},
                                        trailingIcon={Text("$count 件")},onClick={filterLocation(where);menu=""})
                                }
                            }
                        }
                    }
                }
                (listOf("全部")+categories).forEach { label ->
                    FilterChip(category==label,{category=label;manager.clearFocus()},label={Text(label)},shape=CircleShape,
                        colors=FilterChipDefaults.filterChipColors(selectedContainerColor=palette.primary,selectedLabelColor=palette.onPrimary))
                }
            }
        }
        if (!keyboard || windowDp.height >= 550.dp) Row(verticalAlignment=Alignment.CenterVertically) {
            Text("共 ${shown.size} 件",fontSize=14.sp,color=quiet)
            Spacer(Modifier.weight(1f))
            Box {
                TextButton({menu="sort"}) {
                    Text(order.label)
                    Icon(Icons.Outlined.KeyboardArrowDown,null,Modifier.size(18.dp))
                }
                DropdownMenu(menu=="sort",{menu=""}) {
                    PieceOrder.entries.forEach { option ->
                        DropdownMenuItem(text={Text(option.label)},trailingIcon={
                            if(option==order) Icon(Icons.Outlined.Check,null)
                        },onClick={order=option;menu=""})
                    }
                }
            }
            if(!search) IconButton({model.changeView()}) {
                if (grid) Icon(Icons.Outlined.Menu,"切换列表") else {
                    val ink = palette.primary
                    Canvas(Modifier.size(19.dp).semantics {contentDescription="切换网格"}) {
                        val unit = size.width*.43f
                        for (x in listOf(0f,size.width-unit)) for (y in listOf(0f,size.width-unit))
                            drawRoundRect(ink, androidx.compose.ui.geometry.Offset(x,y),
                                androidx.compose.ui.geometry.Size(unit,unit), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            val filtered = query.isNotBlank() || category!="全部" || spot!=null
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=20.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                if(!keyboard) PieceArt(Item(),Modifier.size(143.dp,108.dp).clip(RoundedCornerShape(22.dp)))
                Text(when {
                    filtered -> "没有匹配的物品"
                    archived -> "暂无归档物品"
                    else -> "还没收录物品"
                },Modifier.padding(top=14.dp),fontWeight=FontWeight.SemiBold,fontSize=18.sp)
                if(filtered) TextButton({query="";category="全部";filterLocation(null);manager.clearFocus()}){Text("清除筛选")}
                else if(!archived) TextButton(add){Text("添加第一件物品")}
            }
        } else key(category,archived,query,order,spot,grid) {
            LazyVerticalGrid(
                columns=if(grid) GridCells.Adaptive(144.dp) else GridCells.Fixed(1),
                horizontalArrangement=Arrangement.spacedBy(13.dp),contentPadding=PaddingValues(bottom=18.dp)
            ) {
                items(shown,key={it.id}) { item ->
                    val select = {manager.clearFocus();open(item)}
                    if(grid) PieceTile(item,today,Modifier.fillMaxWidth(),click=select)
                    else Row(Modifier.padding(bottom=9.dp).clip(RoundedCornerShape(18.dp)).background(paper)
                        .clickable(onClick=select).padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                        PieceArt(item,Modifier.size(65.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f).padding(horizontal=14.dp)) {
                            Text(item.name,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
                            Text(item.place.ifBlank{"未设置位置"},color=quiet,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                            if(query.isNotBlank() && item.note.isNotBlank()) Text(item.note,color=quiet,
                                fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        Text(item.category,color=palette.primary,fontSize=12.sp)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=quiet,modifier=Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
