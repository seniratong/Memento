package cn.wuji.app

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun sampleMoments(item: Item, today: Long): List<Moment> {
    if (item.id >= 0) return emptyList()
    val first = LocalDate.ofEpochDay(today).withDayOfMonth(1).toEpochDay()
    return when (item.objectKind()) {
        "camera" -> listOf(
            Moment(-1, item.id, maxOf(first, today - 4), "移到书房展示柜"),
            Moment(-3, item.id, maxOf(first, today - 11), "换了新电池")
        )
        "watch" -> listOf(Moment(-2, item.id, maxOf(first, today - 8), "收录复古腕表"))
        else -> emptyList()
    }
}

@Composable
fun Detail(model: Museum, item: Item, today: Long, back: () -> Unit, edit: () -> Unit) {
    val demo = item.id < 0
    var action by rememberSaveable(item.id) { mutableStateOf("") }
    var draft by rememberSaveable(item.id) { mutableStateOf("") }
    var recordDay by rememberSaveable(item.id) { mutableLongStateOf(today) }
    var deleting by remember(item.id) { mutableStateOf<Moment?>(null) }
    var location by rememberSaveable(item.id, item.place) { mutableStateOf(item.place) }
    val moments by produceState(emptyList<Moment>(), item.id, model.revision, today) {
        value = if (demo) sampleMoments(item, today)
        else withContext(Dispatchers.IO) { model.store.moments(item.id) }
    }
    val entries = remember(item, moments) {
        val origin = buildList {
            if (!demo) {
                val day = Instant.ofEpochMilli(item.created).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                add(Moment(id = 0L, itemId = item.id, day = day, text = "收录到物迹"))
            }
            item.bought?.let { add(Moment(id = Long.MIN_VALUE, itemId = item.id, day = it, text = "购入这件物品")) }
        }
        // A memory can predate the day the item was entered into the album.
        (moments + origin).sortedByDescending { it.day }
    }
    val rule = palette.onSurface.copy(alpha = .48f)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 66.dp), contentAlignment = Alignment.Center) {
            IconButton(back, Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", Modifier.size(26.dp))
            }
            Text(if (item.archived) "已归档" else "物品档案", Modifier.padding(horizontal = 64.dp),
                fontFamily = AlbumSerif, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            if (demo) {
                Text("示例", Modifier.align(Alignment.CenterEnd), fontFamily = AlbumSerif, color = quiet)
            } else {
                TextButton(edit, Modifier.align(Alignment.CenterEnd), contentPadding = PaddingValues(4.dp)) {
                    Text("编辑", fontFamily = AlbumSerif, fontSize = 17.sp, color = palette.onSurface)
                }
            }
        }
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                val frameHeight = ((windowDp.width - 32.dp) / 1.46f)
                    .coerceIn(140.dp, if (windowDp.height < 530.dp) 230.dp else 420.dp)
                FilmFrame(item, Modifier.fillMaxWidth().height(frameHeight)
                    .clickable(enabled = item.photo != null || demo,
                        onClickLabel = "查看完整照片") { action = "photo" })
                val titleSize = when {
                    item.name.length <= 7 -> 43
                    item.name.length <= 12 -> 33
                    else -> 26
                }
                Text(item.name, Modifier.padding(top = 16.dp, bottom = 14.dp),
                    fontFamily = AlbumSerif, fontWeight = FontWeight.Black,
                    fontSize = titleSize.sp, lineHeight = (titleSize + 8).sp)
                HorizontalDivider(color = rule)
                ItemCosts(item, today)
                HorizontalDivider(color = rule)
                if (!demo && (item.cents == null || item.heldDays(today) == null)) {
                    TextButton(edit) {
                        val missing = when {
                            item.cents == null && item.heldDays(today) == null -> "价格和日期"
                            item.cents == null -> "价格"
                            else -> "购入日期"
                        }
                        Text("补充$missing，查看日均成本")
                    }
                } else Spacer(Modifier.height(16.dp))

                HorizontalDivider(color = rule)
                Row(Modifier.fillMaxWidth().clickable(enabled = !demo) {
                    location = item.place
                    action = "move"
                }.heightIn(min = 70.dp).padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, null, Modifier.size(28.dp), tint = palette.primary)
                    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                        Text("存放位置", fontFamily = AlbumSerif, fontSize = 14.sp)
                        Text(item.place.ifBlank { "未设置位置" }, fontFamily = AlbumSerif,
                            fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    if (!demo) Text(if (item.place.isBlank()) "设置" else "移动",
                        color = palette.primary, fontFamily = AlbumSerif, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp)
                }
                HorizontalDivider(color = rule)
                Row(Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 50.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("物品足迹", Modifier.weight(1f), fontFamily = AlbumSerif,
                        fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    if (!demo) TextButton({
                        if (draft.isBlank()) recordDay = today
                        action = "record"
                    }, contentPadding = PaddingValues(horizontal = 2.dp)) {
                        Icon(Icons.Outlined.Add, null)
                        Text("记一笔", fontFamily = AlbumSerif, fontSize = 16.sp)
                    }
                }
                HorizontalDivider(color = rule)
            }
            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                DetailMomentRow(entry, today, index == 0, index == entries.lastIndex,
                    if (entry.id > 0) ({ deleting = entry }) else null)
            }
            item {
                HorizontalDivider(color = rule)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(item.category, Modifier.weight(1f), fontFamily = AlbumSerif, color = quiet)
                    if (!demo && !item.archived) {
                        val isCover = model.coverId == item.id
                        TextButton({ model.setCover(if (isCover) 0L else item.id) }) {
                            Text(if (isCover) "取消封面" else "设为封面", fontFamily = AlbumSerif)
                        }
                    }
                    Text("NO. ${item.frameNumber()}", fontFamily = AlbumMono, color = quiet)
                }
                if (item.note.isNotBlank()) Text(item.note, fontFamily = AlbumSerif,
                    fontSize = 16.sp, lineHeight = 26.sp)
                Button({ action = "card" }, Modifier.fillMaxWidth().padding(top = 16.dp)
                    .heightIn(min = 52.dp), shape = RoundedCornerShape(6.dp)) {
                    Text("生成收藏卡", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                if (demo) Text("示例仅供体验，不计入个人收藏和统计",
                    Modifier.fillMaxWidth().padding(top = 16.dp), textAlign = TextAlign.Center,
                    fontSize = 13.sp, color = quiet)
                else Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    TextButton({ model.update({ back() }) { save(item.copy(archived = !item.archived)) } }) {
                        Text(if (item.archived) "恢复到藏品" else "移至归档")
                    }
                    Spacer(Modifier.weight(1f))
                    if (item.archived) TextButton({ action = "delete" }) {
                        Text("永久删除", color = palette.error)
                    }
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
    if (action == "photo") Dialog(onDismissRequest = { action = "" }) {
        Box {
            PieceArt(item, Modifier.fillMaxWidth().fillMaxHeight(.8f)
                .clickable { action = "" }, fullPhoto = true)
            FilledIconButton({ action = "" }, Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Icon(Icons.Outlined.Close, "关闭照片")
            }
        }
    }
    if (action == "card") CardPreview(item, today, model) { action = "" }
    if (action == "record") {
        var calendar by rememberSaveable { mutableStateOf(false) }
        if (calendar) {
            val context = LocalContext.current
            DisposableEffect(context, today) {
                val initial = LocalDate.ofEpochDay(recordDay.coerceAtMost(today))
                val picker = DatePickerDialog(context, { _, year, month, day ->
                    recordDay = LocalDate.of(year, month + 1, day).toEpochDay()
                }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
                    datePicker.maxDate = LocalDate.ofEpochDay(today).atStartOfDay(ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                    setOnDismissListener { calendar = false }
                    show()
                }
                onDispose {
                    picker.setOnDismissListener(null)
                    picker.dismiss()
                }
            }
        }
        AlertDialog(
            onDismissRequest = { action = "" },
            title = { Text("记一笔", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton({ calendar = true }) {
                        Icon(Icons.Outlined.DateRange, "选择日期")
                        Spacer(Modifier.width(8.dp))
                        Text(LocalDate.ofEpochDay(recordDay).toString(), fontFamily = AlbumMono)
                        Icon(Icons.Outlined.ArrowDropDown, null)
                    }
                    OutlinedTextField(draft, { if (it.length <= 4000) draft = it },
                        placeholder = { Text("换了新电池，或写下一段回忆…") },
                        minLines = 3, maxLines = 7)
                }
            },
            confirmButton = {
                TextButton({
                    val entry = Moment(itemId = item.id, day = recordDay, text = draft.trim())
                    model.update({ draft = ""; action = "" }) { addMoment(entry) }
                }, enabled = draft.isNotBlank() && recordDay <= today && !model.busy) { Text("保存") }
            },
            dismissButton = { TextButton({ action = "" }) { Text("取消") } }
        )
    }
    if(action=="delete" || deleting!=null) AlertDialog(onDismissRequest={action="";deleting=null},
        title={Text(if(deleting!=null)"删除这条足迹？" else "永久删除物品？")},
        text={Text(if(deleting!=null)"删除后无法恢复。" else "照片和足迹也会删除。想保留回忆，可以移至归档。")},
        confirmButton={TextButton({
            val m=deleting
            if(m==null)model.update({back()}){remove(item.id)} else model.update({deleting=null}){removeMoment(m.id)}
        }){Text("确认删除",color=palette.error)}},dismissButton={TextButton({action="";deleting=null}){Text("取消")}})
}

@Composable
private fun ItemCosts(item: Item, today: Long) {
    val cost = item.dailyCents(today)
    val price = item.cents?.let { "¥" + money(it) } ?: "—"
    val daily = when {
        cost == null -> "—"
        cost == 0L && item.cents != 0L -> "< ¥0.01"
        else -> "¥" + money(cost)
    }
    val days = item.heldDays(today)?.let { "$it 天" } ?: "—"
    val compact = windowDp.width < 365.dp || LocalDensity.current.fontScale > 1.2f ||
        maxOf(price.length, daily.length) > 8
    @Composable fun Stat(label: String, value: String, modifier: Modifier) {
        Column(modifier.padding(horizontal = 8.dp)) {
            Text(label, fontFamily = AlbumSerif, fontSize = 14.sp)
            Text(value, fontFamily = AlbumSerif, fontWeight = FontWeight.SemiBold,
                fontSize = if (value.length > 9) 16.sp else 20.sp, lineHeight = 26.sp)
        }
    }
    val rule = palette.onSurface.copy(alpha = .48f)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 10.dp)) {
        Stat("购入价格", price, Modifier.weight(1.1f))
        VerticalDivider(color = rule)
        Stat("陪伴天数", days, Modifier.weight(1f))
        if (!compact) {
            VerticalDivider(color = rule)
            Stat("日均成本", daily, Modifier.weight(1f))
        }
    }
    if (compact) Text("日均成本   $daily", Modifier.padding(start = 8.dp, bottom = 10.dp),
        fontFamily = AlbumSerif, fontSize = 15.sp, color = quiet)
}

private val monthDay = DateTimeFormatter.ofPattern("MM.dd", Locale.ROOT)

@Composable
private fun DetailMomentRow(
    entry: Moment, today: Long, first: Boolean, last: Boolean, remove: (() -> Unit)?
) {
    val date = LocalDate.ofEpochDay(entry.day)
    val showYear = date.year != LocalDate.ofEpochDay(today).year
    val ink = palette.primary
    val line = palette.onSurface.copy(alpha = .5f)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min = 44.dp)) {
        Column(Modifier.padding(top = 11.dp).width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date.format(monthDay), fontFamily = AlbumSerif, fontStyle = FontStyle.Italic,
                fontSize = 18.sp, lineHeight = 22.sp)
            if (showYear) Text(date.year.toString(), Modifier.padding(bottom = 8.dp),
                fontSize = 12.sp, fontFamily = AlbumMono, color = quiet)
        }
        Spacer(Modifier.width(30.dp).fillMaxHeight().drawBehind {
            val y = 22.dp.toPx()
            val r = 4.dp.toPx()
            val x = size.width / 2
            if (!first) drawLine(line, Offset(x, 0f), Offset(x, y - r))
            if (!last) drawLine(line, Offset(x, y + r), Offset(x, size.height))
            if (first) drawCircle(ink, r, Offset(x, y))
            else drawCircle(line, r, Offset(x, y), style = Stroke(1.dp.toPx()))
        })
        Text(entry.text, Modifier.weight(1f).padding(vertical = 11.dp), fontFamily = AlbumSerif,
            fontSize = 16.sp, lineHeight = 23.sp)
        if (remove != null) IconButton(remove) {
            Icon(Icons.Outlined.Delete, "删除这条足迹", tint = quiet, modifier = Modifier.size(18.dp))
        }
    }
}
