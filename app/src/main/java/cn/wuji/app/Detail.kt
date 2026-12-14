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
import java.time.LocalDate

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.*

@Composable
fun Detail(model:Museum,item:Item,today:Long,back:()->Unit,edit:()->Unit) {
    val demo=item.id<0
    var action by rememberSaveable(item.id){ mutableStateOf("") }
    var draft by rememberSaveable(item.id){ mutableStateOf("") }
    var deleting by remember {mutableStateOf<Moment?>(null)}
    val moments by produceState(emptyList<Moment>(),item.id,model.revision) {
        value=if(demo) emptyList() else withContext(Dispatchers.IO){model.store.moments(item.id)}
    }
    var location by rememberSaveable(item.id,item.place){ mutableStateOf(item.place) }
    val held=item.heldDays(today)
    val daily=item.dailyCents(today)
    Column(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
        Row(Modifier.heightIn(min=64.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(back){Icon(Icons.AutoMirrored.Outlined.ArrowBack,"返回")}
            Text(if(demo)"示例展品" else if(item.archived)"已归档" else "物品档案",fontSize=17.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if(!demo) TextButton(edit){Text("编辑",fontSize=16.sp)}
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=32.dp)) {
            val artHeight = ((windowDp.width-40.dp)/1.32f).coerceIn(190.dp,if(windowDp.height<530.dp) 200.dp else 340.dp)
            PieceArt(item,Modifier.fillMaxWidth().height(artHeight).clip(RoundedCornerShape(24.dp))
                .clickable(enabled=item.photo!=null, onClickLabel="查看完整照片"){action="photo"}, fullPhoto=true)
            Row(Modifier.padding(top=18.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(10.dp).background(item.tint(),CircleShape))
                Text("  "+item.category+"    /    Nº "+kotlin.math.abs(item.id).toString().padStart(4,'0'),color=quiet,fontSize=13.sp)
            }
            Text(item.name,fontWeight=FontWeight.Bold,fontSize=28.sp,lineHeight=35.sp,modifier=Modifier.padding(vertical=6.dp))
            if (!demo || item.place.isNotBlank()) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable(enabled=!demo) { location=item.place; action="move" }.heightIn(min=48.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.LocationOn,null,Modifier.size(18.dp),tint=palette.primary)
                Text(item.place.ifBlank { "未设置位置" },Modifier.weight(1f).padding(horizontal=6.dp),
                    color=quiet,fontSize=15.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                if(!demo) Text(if(item.place.isBlank()) "设置位置" else "移动",color=palette.primary,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().background(paper,RoundedCornerShape(18.dp)).padding(16.dp)) {
                @Composable fun RowScope.stat(title:String,value:String) {
                    Column(Modifier.weight(1f)) {
                        Text(title,color=quiet,fontSize=12.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(value,fontWeight=FontWeight.SemiBold,fontSize=if(value.length>10) 14.sp else 17.sp)
                    }
                }
                stat("购入价格",item.cents?.let{"¥"+money(it)}?:"—")
                stat("持有天数",held?.let{"$it 天"}?:"—")
                stat("日均成本",daily?.let{ if(it==0L && item.cents!=0L)"< ¥0.01" else "¥"+money(it) }?:"—")
            }
            if(!demo && (item.cents==null||held==null)) TextButton(edit){
                Text("补充${if(item.cents==null && held==null)"价格和日期" else if(held==null)"购入日期" else "价格"}，查看日均成本")
            }
            if(item.note.isNotBlank())Text(item.note,Modifier.padding(top=14.dp),color=quiet,fontSize=15.sp,lineHeight=23.sp)
            Button({action="card"},Modifier.fillMaxWidth().padding(top=18.dp).heightIn(min=52.dp),shape=RoundedCornerShape(16.dp)){
                Text("生成收藏卡",fontWeight=FontWeight.Medium,fontSize=16.sp)
            }
            if(demo) Text("示例仅供体验，不计入个人收藏和统计",Modifier.fillMaxWidth().padding(top=16.dp),textAlign=TextAlign.Center,fontSize=13.sp,color=quiet)
            else {
                Row(Modifier.fillMaxWidth().padding(top=16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text("物品足迹",fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    TextButton({action="record"}){Text("＋ 记一笔")}
                }
                val lineColor=palette.outlineVariant
                @Composable fun Event(date:Long,text:String,first:Boolean,remove:(()->Unit)?=null){
                    Row(Modifier.drawBehind {
                        val x=5.dp.toPx()
                        val top=if(first) 18.dp.toPx() else 0f
                        val bottom=if(remove!=null) size.height else 18.dp.toPx()
                        drawLine(lineColor,Offset(x,top),Offset(x,bottom),1.3.dp.toPx())
                    }.padding(vertical=8.dp)){
                        Box(Modifier.padding(top=5.dp).size(10.dp).background(
                            if(remove==null) Color(0xffcd8250) else palette.primary,CircleShape))
                        Column(Modifier.padding(horizontal=12.dp).weight(1f)){
                            Text(LocalDate.ofEpochDay(date).toString(),fontSize=13.sp,color=quiet)
                            Text(text,Modifier.padding(top=4.dp))
                        }
                        if(remove!=null) IconButton(remove){Icon(Icons.Outlined.Delete,"删除这条足迹",tint=quiet,modifier=Modifier.size(19.dp))}
                    }
                }
                moments.forEachIndexed { index,m -> Event(m.day,m.text,index==0){deleting=m} }
                val startDay = item.bought ?: java.time.Instant.ofEpochMilli(item.created)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
                Event(startDay,if(item.bought!=null) "获得这件物品" else "收录到物迹",moments.isEmpty())
                HorizontalDivider(Modifier.padding(top=16.dp),color=palette.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(top=10.dp)){
                    TextButton({model.update({back()}){save(item.copy(archived=!item.archived))}}){
                        Text(if(item.archived)"恢复到展馆" else "移至归档")
                    }
                    Spacer(Modifier.weight(1f))
                    if(item.archived) TextButton({action="delete"}){Text("永久删除",color=palette.error)}
                }
            }
        }
    }
    if(action=="move") {
        val places = remember(model.items) { commonPlaces(model.items).filter {it!=item.place} }
        AlertDialog(
            onDismissRequest={action=""},
            title={Text(if(item.place.isBlank()) "设置存放位置" else "移动物品")},
            text={
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if(item.place.isNotBlank()) Text("原位置 · ${item.place}",Modifier.padding(bottom=10.dp),color=quiet)
                    OutlinedTextField(location,{if(it.length<=120)location=it},singleLine=true,
                        label={Text("新位置")},placeholder={Text("例如，书桌左侧抽屉")},trailingIcon={
                            if(location.isNotEmpty()) IconButton({location=""}){Icon(Icons.Outlined.Close,"清空位置")}
                        })
                    if (places.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        places.forEach { option ->
                            FilterChip(location==option,{location=option},label={
                                Text(option,Modifier.widthIn(max=165.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
                            })
                        }
                    }
                    Text("位置变更会自动记入足迹",Modifier.padding(top=12.dp),fontSize=13.sp,color=quiet)
                }
            },
            confirmButton={TextButton({
                val destination=location.trim()
                model.update({action="";model.notifyUser("位置已更新")}){relocate(item,destination,today)}
            },enabled=location.trim()!=item.place && !model.busy) {
                Text(if(location.isBlank()) "移除位置" else "保存位置")
            }},dismissButton={TextButton({action=""}){Text("取消")}}
        )
    }
    if(action=="photo") Dialog(onDismissRequest={action=""}) {
        Box {
            PieceArt(item,Modifier.fillMaxWidth().fillMaxHeight(.8f).clip(RoundedCornerShape(18.dp))
                .clickable {action=""},fullPhoto=true)
            FilledIconButton({action=""},Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Icon(Icons.Outlined.Close,"关闭照片")
            }
        }
    }
    if(action=="card") CardPreview(item,today,model){action=""}
    if(action=="record") AlertDialog(onDismissRequest={action=""}, title={Text("记下今天的足迹")},
        text={ OutlinedTextField(draft,{if(it.length<=4000)draft=it},placeholder={Text("维修、借出，或一段故事…")},minLines=3,maxLines=7) },
        confirmButton={TextButton({
            model.update({draft="";action=""}){addMoment(Moment(itemId=item.id,day=today,text=draft.trim()))}
        },enabled=draft.isNotBlank()&&!model.busy){Text("保存")}},dismissButton={TextButton({action=""}){Text("取消")}})
    if(action=="delete" || deleting!=null) AlertDialog(onDismissRequest={action="";deleting=null},
        title={Text(if(deleting!=null)"删除这条足迹？" else "永久删除物品？")},
        text={Text(if(deleting!=null)"删除后无法恢复。" else "照片和足迹也会删除。想保留回忆，可以移至归档。")},
        confirmButton={TextButton({
            val m=deleting
            if(m==null)model.update({back()}){remove(item.id)} else model.update({deleting=null}){removeMoment(m.id)}
        }){Text("确认删除",color=palette.error)}},dismissButton={TextButton({action="";deleting=null}){Text("取消")}})
}
