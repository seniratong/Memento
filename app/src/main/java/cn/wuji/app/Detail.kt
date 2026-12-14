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

import android.content.ContentValues
import android.content.ContentResolver
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.ui.platform.LocalContext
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
            if (item.place.isNotBlank()) Row(verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn,null,Modifier.size(17.dp),tint=quiet)
                Text("  "+item.place,color=quiet,fontSize=15.sp)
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
                @Composable fun Event(date:Long,text:String,remove:(()->Unit)?=null){
                    Row(Modifier.padding(vertical=8.dp)){
                        Box(Modifier.padding(top=6.dp).size(8.dp).background(palette.primary,CircleShape))
                        Column(Modifier.padding(horizontal=12.dp).weight(1f)){
                            Text(LocalDate.ofEpochDay(date).toString(),fontSize=13.sp,color=quiet)
                            Text(text,Modifier.padding(top=4.dp))
                        }
                        if(remove!=null) IconButton(remove){Icon(Icons.Outlined.Delete,"删除这条足迹",tint=quiet,modifier=Modifier.size(19.dp))}
                    }
                }
                moments.forEach {m->Event(m.day,m.text){deleting=m}}
                if(item.bought!=null) Event(item.bought,"获得这件物品")
                else Event(java.time.Instant.ofEpochMilli(item.created).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay(),"收录到物迹")
                HorizontalDivider(Modifier.padding(top=16.dp),color=palette.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(top=10.dp)){
                    TextButton({model.update({back()}){save(item.copy(archived=!item.archived))}}){
                        Text(if(item.archived)"恢复到展馆" else "移至归档")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton({action="delete"}){Text("删除物品",color=palette.error)}
                }
            }
        }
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

private fun saveCard(resolver:ContentResolver,bitmap:Bitmap){
    val values=ContentValues().apply{
        put(MediaStore.Images.Media.DISPLAY_NAME,"Memento-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE,"image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Memento")
        put(MediaStore.Images.Media.IS_PENDING,1)
    }
    val uri=checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
    try {
        checkNotNull(resolver.openOutputStream(uri)).use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING,0)
        check(resolver.update(uri,values,null,null)>0)
    }catch(e:Exception){
        resolver.delete(uri,null,null)
        throw e
    }
}

@Composable
private fun CardPreview(item:Item,today:Long,model:Museum,close:()->Unit){
    val context=LocalContext.current.applicationContext
    val card by produceState<Bitmap?>(null,item,today) {
        try { value=withContext(Dispatchers.Default){renderCard(item,today)} }
        catch(e:CancellationException){throw e}
        catch(e:Exception){model.notifyUser("无法生成收藏卡");close()}
    }
    Dialog(onDismissRequest={if(!model.busy)close()}) {
        Column(Modifier.background(paper,RoundedCornerShape(22.dp)).padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally){
            val image=card
            if(image==null) CircularProgressIndicator()
            else {
                Image(image.asImageBitmap(),"收藏卡预览",Modifier.weight(1f,fill=false).aspectRatio(.75f).clip(RoundedCornerShape(12.dp)))
                Row(Modifier.fillMaxWidth().padding(top=10.dp),verticalAlignment=Alignment.CenterVertically){
                    TextButton(close,enabled=!model.busy){Text("关闭")}
                    Spacer(Modifier.weight(1f))
                    Button({model.update({model.notifyUser("已保存到相册");close()}){saveCard(context.contentResolver,image)}},enabled=!model.busy){Text("保存到相册")}
                }
            }
        }
    }
}
