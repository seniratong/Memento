package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.LocalDate

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight

@Composable
fun Settings(model:Museum,stats:()->Unit,library:()->Unit) {
    val resolver=LocalContext.current.applicationContext.contentResolver
    val out=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->
        if(uri!=null) model.update({model.notifyUser("备份已保存")}) {
            checkNotNull(resolver.openOutputStream(uri,"wt")).use { exportTo(it) }
        }
    }
    val input=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null) model.update({count->model.notifyUser("已合并备份，新增 $count 件物品")}) {
            checkNotNull(resolver.openInputStream(uri)).use { importFrom(it) }
        }
    }
    var info by rememberSaveable {mutableStateOf(false)}
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=30.dp)) {
        Text("我的相册",fontSize=34.sp,fontFamily=AlbumSerif,fontWeight=FontWeight.Black,modifier=Modifier.padding(vertical=18.dp))
        val active = remember(model.items) { model.items.filterNot {it.archived} }
        val covers = remember(active,model.coverId) { albumOrder(active,model.coverId).take(2) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(Color(0xff503323), Espresso)))
            .fiber(.8f).padding(horizontal=18.dp)) {
            Row(Modifier.fillMaxWidth().clickable(role=Role.Button,onClickLabel="查看藏品",onClick=library).padding(vertical=17.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Memento",fontSize=27.sp,fontStyle=FontStyle.Italic,
                        fontFamily=FontFamily.Serif,color=Print)
                    Spacer(Modifier.height(12.dp))
                    Text("${active.size} 件藏品",fontSize=23.sp,fontFamily=AlbumSerif,color=Print)
                    Text("已归档 ${model.items.size-active.size} 件",fontSize=13.sp,color=Color(0xffe7caae))
                }
                Box(Modifier.size(114.dp,102.dp).clearAndSetSemantics {},
                    contentAlignment=Alignment.CenterEnd) {
                    if(covers.isEmpty()) {
                        Box(Modifier.rotate(6f).size(76.dp,88.dp).background(Print)
                            .padding(5.dp).padding(bottom=10.dp)
                            .border(1.dp,Espresso.copy(alpha=.28f)),contentAlignment=Alignment.Center) {
                            Text("物迹",fontFamily=AlbumSerif,fontSize=20.sp,color=Espresso.copy(alpha=.55f))
                        }
                    }
                    for (i in covers.indices.reversed()) {
                        Box(Modifier.offset(x=if(i==0) (-6).dp else (-26).dp)
                            .rotate(if(i==0) 8f else -11f).size(78.dp,90.dp)
                            .shadow(5.dp).background(Print).padding(5.dp).padding(bottom=9.dp)) {
                            PieceArt(covers[i],Modifier.fillMaxSize())
                        }
                    }
                }
            }
            HorizontalDivider(color=Print.copy(.38f))
            Row(Modifier.fillMaxWidth().clickable(onClick=stats).heightIn(min=53.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text("费用与统计",fontFamily=AlbumSerif,fontSize=16.sp,color=Print,modifier=Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=Amber)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("外观",fontSize=18.sp,fontFamily=AlbumSerif,fontWeight=FontWeight.SemiBold)
        Row(Modifier.padding(top=12.dp).fillMaxWidth().selectableGroup().background(palette.surfaceVariant,RoundedCornerShape(6.dp)).padding(4.dp)){
            listOf("跟随系统","浅色","深色").forEachIndexed { i,label ->
                val selected=i==model.theme
                Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(if(selected) paper else Color.Transparent)
                    .selectable(selected=selected,role=Role.RadioButton) {model.applyTheme(i)}.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    Text(label,fontSize=14.sp,color=if(selected)palette.primary else quiet,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        Text("数据与备份",fontSize=18.sp,fontFamily=AlbumSerif,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=32.dp,bottom=12.dp))
        @Composable fun entry(title:String,hint:String,click:()->Unit){
            HorizontalDivider(color=palette.outlineVariant)
            Row(Modifier.fillMaxWidth().clickable(enabled=!model.busy,onClick=click).padding(vertical=17.dp),
                verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(title,fontFamily=AlbumSerif,fontSize=17.sp)
                    Text(hint,color=quiet,fontSize=13.sp,lineHeight=20.sp,modifier=Modifier.padding(top=4.dp))
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=quiet)
            }

        }
        entry("导出备份","包含 ${model.items.size} 件物品、照片和足迹"){out.launch("Memento-${LocalDate.now()}.zip")}
        entry("从备份恢复","合并物品和足迹，已有物品保留本地修改"){input.launch(arrayOf("application/zip","application/x-zip-compressed","application/octet-stream"))}
        Text("数据只存在本机。卸载前请先备份，备份文件未加密，请妥善保管。",color=quiet,fontSize=13.sp,lineHeight=21.sp,modifier=Modifier.padding(horizontal=6.dp))
        Spacer(Modifier.height(28.dp))
        entry("关于物迹","Memento   ·   ${BuildConfig.VERSION_NAME}"){info=true}
    }
    if(info) AlertDialog(onDismissRequest={info=false},title={Brand()},text={
        Text("记录物品的去处、花费与故事。\n\n持有天数从购入当日算起。日均成本为购入价除以持有天数，四舍五入到分。缺失价格或日期时不估算。\n\n物迹使用 AndroidX、Jetpack Compose、Material 3 和 Kotlin 等开源组件（Apache 2.0）。参考 HomeBox 的收纳方式和 Asset Daily Cost 的成本展示。无图插画由代码绘制，示例照片由图像生成工具制作。标题使用 Noto Serif SC 字体子集（SIL OFL 1.1）。",Modifier.verticalScroll(rememberScrollState()))
    },confirmButton={TextButton({info=false}){Text("知道了")}})
}
