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
        val active = model.items.filterNot {it.archived}
        Column(Modifier.fillMaxWidth().background(Espresso).fiber().padding(16.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Memento",fontSize=27.sp,fontStyle=androidx.compose.ui.text.font.FontStyle.Italic,
                    fontFamily=androidx.compose.ui.text.font.FontFamily.Serif,color=Print,modifier=Modifier.weight(1f))
                Text("35 mm",fontFamily=AlbumMono,color=Amber)
            }
            HorizontalDivider(Modifier.padding(vertical=12.dp),color=Print.copy(.42f))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable(onClick=library).heightIn(min=54.dp)) {
                    Text("${active.size} 件藏品",fontSize=21.sp,fontFamily=AlbumSerif,color=Print)
                    Text("已归档 ${model.items.size-active.size} 件",fontSize=13.sp,color=Print)
                }
                TextButton(stats) { Text("费用与统计  ›",fontFamily=AlbumSerif,fontSize=16.sp,color=Amber) }
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("外观",fontSize=18.sp,fontFamily=AlbumSerif,fontWeight=FontWeight.SemiBold)
        Row(Modifier.padding(top=14.dp).fillMaxWidth().background(palette.surfaceVariant,RoundedCornerShape(6.dp)).padding(4.dp)){
            listOf("跟随系统","浅色","深色").forEachIndexed { i,label ->
                val selected=i==model.theme
                Box(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(if(selected) paper else Color.Transparent)
                    .clickable {model.applyTheme(i)}.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    Text(label,fontSize=14.sp,color=if(selected)palette.primary else quiet,fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        Text("数据与备份",fontSize=18.sp,fontFamily=AlbumSerif,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=32.dp,bottom=12.dp))
        @Composable fun entry(title:String,hint:String,click:()->Unit){
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(paper).clickable(enabled=!model.busy,onClick=click).padding(18.dp),
                verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(title,fontWeight=FontWeight.Medium)
                    Text(hint,color=quiet,fontSize=13.sp,lineHeight=20.sp,modifier=Modifier.padding(top=4.dp))
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,tint=quiet)
            }
            Spacer(Modifier.height(10.dp))
        }
        entry("导出备份","包含 ${model.items.size} 件物品、照片和足迹"){out.launch("Memento-${LocalDate.now()}.zip")}
        entry("从备份恢复","合并物品和足迹，已有物品保留本地修改"){input.launch(arrayOf("application/zip","application/x-zip-compressed","application/octet-stream"))}
        Text("数据只存在本机。卸载前请先备份，备份文件未加密，请妥善保管。",color=quiet,fontSize=13.sp,lineHeight=21.sp,modifier=Modifier.padding(horizontal=6.dp))
        Spacer(Modifier.height(28.dp))
        entry("关于物迹","Memento   ·   1.2"){info=true}
    }
    if(info) AlertDialog(onDismissRequest={info=false},title={Brand()},text={
        Text("记录物品的去处、花费与故事。\n\n持有天数从购入当日算起。日均成本为购入价除以持有天数，四舍五入到分。缺失价格或日期时不估算。\n\n物迹使用 AndroidX、Jetpack Compose、Material 3 和 Kotlin 等开源组件（Apache 2.0）。参考 HomeBox 的收纳方式和 Asset Daily Cost 的成本展示。无图插画由代码绘制，示例照片由图像生成工具制作。标题使用 Noto Serif SC 字体子集（SIL OFL 1.1）。")
    },confirmButton={TextButton({info=false}){Text("知道了")}})
}
