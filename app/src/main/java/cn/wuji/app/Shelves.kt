package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal data class Shelf(val place:String, val pieces:List<Item>) {
    val label get() = place.ifBlank { "未设置位置" }
    fun matches(query:String) = label.contains(query,true) || pieces.any { it.name.contains(query,true) }
}

internal fun shelves(items:List<Item>) = items.asSequence().filterNot { it.archived }
    .groupBy { it.place }.map { Shelf(it.key,it.value) }
    .sortedWith(compareBy<Shelf>{it.place.isBlank()}.thenByDescending{it.pieces.size})

@Composable
internal fun ShelfRow(shelf:Shelf, open:()->Unit, add:(()->Unit)?=null) {
    val pieces=shelf.pieces
    Row(Modifier.fillMaxWidth().padding(horizontal=17.dp),verticalAlignment=Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clickable(role=Role.Button, onClickLabel="查看此处藏品", onClick=open).padding(vertical=12.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.width(78.dp).height(62.dp),contentAlignment=Alignment.CenterStart) {
                for(i in minOf(2,pieces.lastIndex) downTo 0) {
                    Box(Modifier.offset(x=(i*9+3).dp).rotate(i*7f-5f).size(52.dp,56.dp)
                        .shadow(2.dp).background(Print).padding(3.dp).padding(bottom=4.dp)) {
                        PieceArt(pieces[i],Modifier.fillMaxSize().clearAndSetSemantics {})
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start=10.dp,end=6.dp)) {
                Text(shelf.label,fontFamily=AlbumSerif,fontSize=18.sp,lineHeight=24.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(pieces.take(3).joinToString(" · "){it.name},Modifier.padding(top=3.dp),
                    color=quiet,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Text("${pieces.size} 件",fontSize=14.sp,color=quiet)
            if(add==null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=quiet)
        }
        if(add!=null) IconButton(add) { Icon(Icons.Outlined.Add,"添加到${shelf.label}",tint=palette.primary) }
    }
    HorizontalDivider(Modifier.padding(horizontal=18.dp),thickness=.6.dp,color=palette.outlineVariant)
}

@Composable
internal fun ShelfSheet(groups:List<Shelf>,close:()->Unit,open:(String)->Unit,add:(String)->Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(groups,query) { groups.filter { it.matches(query.trim()) } }
    AlbumSheet(close) {
        val focus = LocalFocusManager.current
        Column(Modifier.fillMaxWidth().heightIn(max=windowDp.height*.8f).imePadding()) {
            Row(Modifier.padding(start=18.dp,end=8.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("收纳位置",Modifier.weight(1f),fontFamily=AlbumSerif,fontSize=26.sp)
                IconButton(close) {Icon(Icons.Outlined.Close,"关闭")}
            }
            TextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=10.dp),
                placeholder={Text("搜索位置或物品名称")},leadingIcon={Icon(Icons.Outlined.Search,null)},
                trailingIcon={if(query.isNotEmpty())IconButton({query=""}) { Icon(Icons.Outlined.Close,"清空搜索") }},
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                keyboardActions=KeyboardActions(onSearch={focus.clearFocus()}),
                singleLine=true,colors=TextFieldDefaults.colors(focusedContainerColor=paper,unfocusedContainerColor=paper))
            if (shown.isEmpty()) Text("没有找到对应的位置",Modifier.padding(24.dp),color=quiet)
            LazyColumn(Modifier.weight(1f,fill=false),contentPadding=PaddingValues(bottom=18.dp)) {
                items(shown,key={it.place}) { shelf ->
                    ShelfRow(shelf,{close();open(shelf.place)},{close();add(shelf.place)})
                }
            }
        }
    }
}
