package cn.wuji.app

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class ItemPhotoProvider : FileProvider()

private val hints = mapOf(
    "数码" to "随身听 耳机 电脑 平板 键盘 手机 鼠标 相机 镜头 充电 屏幕 显示器 音箱 手柄 投影仪 硬盘 路由器 麦克风 读卡器 主机 数据线 音响 ipad iphone macbook airpods camera headphone headphones laptop keyboard mouse cassette walkman 磁带",
    "家居" to "钥匙 搪瓷杯 椅 桌 灯 床 枕 杯 锅 沙发 柜 衣柜 衣架 鞋柜 鞋架 书柜 书桌 冰箱 吸尘器 风扇 台灯 衣帽架 洗衣机 烤箱 水壶 lamp chair mug keys keychain",
    "穿搭" to "外套 鞋 衬衫 衣 裤 裙 帽 手表 腕表 手链 项链 耳环 戒指 围巾 眼镜 卫衣 皮带 运动鞋 watch sneakers",
    "出行" to "钱包 皮钱包 单车 自行车 头盔 行李箱 双肩包 背包 挎包 电脑包 相机包 书包 旅行包 雨伞 帐篷 backpack bike suitcase wallet",
    "文娱" to "小说 手记 教材 绘本 书籍 吉他 钢琴 积木 玩具 球拍 滑板 篮球 足球 瑜伽垫 唱片 乐高 手办 guitar book"
).flatMap { (category, words) -> words.split(' ').map { it to category } }

// Prefer a specific compound such as 电脑包 over 电脑. For ties prefer the final noun.
internal fun suggestedCategory(name: String): String? {
    val input = name.lowercase()
    var bestLength = 0
    var bestIndex = -1
    var choice: String? = null
    for ((word, category) in hints) {
        val index = input.lastIndexOf(word)
        if (index < 0 || word.length < bestLength) continue
        if (word.first() in 'a'..'z' &&
            (input.getOrNull(index - 1)?.isLatin() == true || input.getOrNull(index + word.length)?.isLatin() == true)) continue
        if (word.length > bestLength || index > bestIndex) {
            bestLength = word.length
            bestIndex = index
            choice = category
        }
    }
    return choice
}

private fun Char.isLatin() = this in 'a'..'z'

internal fun commonPlaces(items: List<Item>): List<String> =
    items.asSequence().filterNot { it.archived }.map { it.place.trim() }.filter { it.isNotEmpty() }
        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(6).map { it.key }

// Allow prices pasted from a receipt (￥1,299.00) as well as decimal-comma keyboards.
private val groupedAmount = Regex("""\d{1,3}(,\d{3})+(\.\d{0,2})?""")
internal fun cleanPrice(raw: String): String {
    val text = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        .trim().removePrefix("¥").trim().removeSuffix("元").trim().replace('。', '.')
    return if (groupedAmount.matches(text)) text.replace(",", "") else text.replace(',', '.')
}

@Composable
fun Editor(initial: Item, items: List<Item>, onBack: () -> Unit, startCamera: Boolean,
           saving: Boolean, discardPhoto: (String) -> Unit, onSave: (Item, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val new = initial.id == 0L
    val colors = MaterialTheme.colorScheme
    val amount = initial.cents?.let { java.math.BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() }.orEmpty()
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var price by rememberSaveable { mutableStateOf(amount) }
    var bought by rememberSaveable { mutableStateOf(initial.bought) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var place by rememberSaveable { mutableStateOf(initial.place) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    var categoryOverride by rememberSaveable { mutableStateOf(if (new) null else initial.category) }
    val frequentPlaces = remember(items) { commonPlaces(items) }
    val byName = remember(items, initial.id) {
        items.asSequence().filter { !it.archived && it.id != initial.id }
            .groupBy { it.name.trim().lowercase() }
    }
    val matches = if (new || !name.trim().equals(initial.name.trim(), ignoreCase = true))
        byName[name.trim().lowercase()].orEmpty() else emptyList()
    val suggestion = remember(name) { suggestedCategory(name) }
    val category = categoryOverride ?: suggestion ?: "未分类"
    var chooseCategory by rememberSaveable { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(!new || amount.isNotBlank() || bought != null || note.isNotBlank()) }
    var photo by rememberSaveable { mutableStateOf(initial.photo) }
    var accent by rememberSaveable { mutableStateOf(initial.accent) }
    var cameraFile by rememberSaveable { mutableStateOf<String?>(null) }
    var importUri by rememberSaveable { mutableStateOf<String?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val busy = importUri != null || saving
    val cents = parseCents(price)
    val priceError = price.isNotBlank() && cents == null
    val nameFocus = remember { FocusRequester() }
    val ready = !busy && name.isNotBlank() && !priceError
    val changed = name != initial.name || price != amount || bought != initial.bought ||
        place != initial.place || note != initial.note || photo != initial.photo ||
        (if (new) categoryOverride != null else category != initial.category)

    fun accepts(value: String, limit: Int): Boolean {
        if (value.length <= limit) return true
        Toast.makeText(ctx, "最多可填写 ${limit} 个字符", Toast.LENGTH_SHORT).show()
        return false
    }
    fun clearDraftPhoto() {
        photo?.takeIf { it != initial.photo }?.let(discardPhoto)
    }
    fun exit() {
        if (saving) return
        focus.clearFocus()
        if (changed || busy) discard = true else onBack()
    }
    fun save(again: Boolean = false) {
        if (!ready) return
        focus.clearFocus()
        onSave(initial.copy(name = name.trim(), category = category, cents = cents,
            bought = bought, photo = photo, accent = accent, place = place.trim(), note = note.trim()), new && again)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri?.scheme == "content") importUri = uri.toString()
        else if (uri != null) Toast.makeText(ctx, "无法访问这张照片，请重新选择", Toast.LENGTH_SHORT).show()
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = cameraFile?.let(::File)
        if (ok && file != null && file.length() > 0) {
            importUri = Uri.fromFile(file).toString()
        } else {
            file?.delete()
            cameraFile = null
            if (ok) Toast.makeText(ctx, "没有收到照片，请从相册选择", Toast.LENGTH_SHORT).show()
        }
    }
    fun takePhoto() {
        focus.clearFocus()
        try {
            val folder = File(ctx.cacheDir, "captures").apply { mkdirs() }
            val file = File.createTempFile("item-", ".jpg", folder)
            cameraFile = file.absolutePath
            camera.launch(FileProvider.getUriForFile(ctx, "${ctx.packageName}.itemphoto", file))
        } catch (_: Exception) {
            cameraFile?.let { File(it).delete() }
            cameraFile = null
            Toast.makeText(ctx, "相机暂不可用，请从相册选择", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(importUri) {
        val source = importUri ?: return@LaunchedEffect
        val output = File(ctx.filesDir, "photos/${UUID.randomUUID()}.jpg")
        try {
            val color = withContext(Dispatchers.IO) { importPhoto(ctx, Uri.parse(source), output) }
            clearDraftPhoto()
            photo = output.absolutePath
            accent = color
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            Toast.makeText(ctx, "照片读取失败，请重新选择", Toast.LENGTH_SHORT).show()
        } finally {
            if (photo != output.absolutePath) output.delete()
        }
        cameraFile?.let { File(it).delete() }
        cameraFile = null
        importUri = null
    }

    BackHandler { exit() }
    if (showDate) {
        DisposableEffect(ctx) {
            val today = LocalDate.now()
            val date = bought?.let(LocalDate::ofEpochDay) ?: today
            val dialog = DatePickerDialog(ctx, { _, year, month, day ->
                bought = LocalDate.of(year, month + 1, day).toEpochDay()
            }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                datePicker.maxDate = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                setOnDismissListener { showDate = false }
                show()
            }
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text("放弃这次编辑？") },
            text = { Text("未保存的内容将丢失。") },
            confirmButton = {
                TextButton(onClick = {
                    clearDraftPhoto()
                    cameraFile?.let { File(it).delete() }
                    onBack()
                }) { Text("放弃", color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { discard = false }) { Text("继续编辑") } }
        )
    }
    Column(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(start = 4.dp, end = 16.dp).heightIn(min = 62.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { exit() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回") }
            Text(if (new) "添加物品" else "编辑物品", Modifier.weight(1f),
                fontFamily = AlbumSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (new) {
                TextButton(onClick = { save(again = true) }, enabled = ready) {
                    Text("保存并继续", fontFamily = AlbumSerif, fontSize = 14.sp)
                }
                Spacer(Modifier.width(6.dp))
            }
            Button(onClick = { save() }, enabled = ready, shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                Text("保存", fontFamily = AlbumSerif, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 36.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                PhotoTile(
                    preview = initial.copy(name = name.ifBlank { "胶片相机" }, category = category,
                        photo = photo, accent = accent), busy = busy,
                    pick = {
                        focus.clearFocus()
                        try {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } catch (_: Exception) {
                            Toast.makeText(ctx, "相册暂不可用", Toast.LENGTH_SHORT).show()
                        }
                    },
                    capture = { takePhoto() },
                    remove = {
                        clearDraftPhoto()
                        photo = null
                        accent = null
                    }
                )
                Column(Modifier.weight(1f)) {
                    Text("物品名称", color = colors.primary, fontSize = 14.sp, lineHeight = 20.sp,
                        fontFamily = AlbumSerif, fontWeight = FontWeight.Bold)
                    EntryInput(
                        name, { if (accepts(it, 120)) name = it }, "物品名称", "比如胶片相机",
                        modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                        prominent = true, done = { if (ready) save() else focus.clearFocus() }
                    )
                    EditorSeparator()
                    Text(if (new) "只填名称即可保存" else "# ${initial.frameNumber()}",
                        Modifier.padding(top = 6.dp), color = colors.onSurfaceVariant, fontSize = 12.sp,
                        fontFamily = if (new) AlbumSerif else AlbumMono, lineHeight = 18.sp)
                }
            }
            if (matches.isNotEmpty()) SameNameHint(matches, place)
            HorizontalDivider(thickness = .7.dp, color = colors.outline)
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EditorLabel("存放位置")
                    EntryInput(place, { if (accepts(it, 120)) place = it }, "存放位置", "比如书桌抽屉",
                        modifier = Modifier.weight(1f), done = { if (ready) save() else focus.clearFocus() })
                    if (place.isNotEmpty()) {
                        IconButton(onClick = { place = "" }) {
                            Icon(Icons.Outlined.Clear, "清空位置", Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                        }
                    }
                }
                if (frequentPlaces.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("常用", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        for (spot in frequentPlaces) {
                            val selected = place == spot
                            FilterChip(
                                selected = selected,
                                onClick = { place = if (selected) "" else spot; focus.clearFocus() },
                                shape = RoundedCornerShape(3.dp),
                                colors = FilterChipDefaults.filterChipColors(containerColor = colors.surface,
                                    selectedContainerColor = colors.primary, selectedLabelColor = colors.onPrimary),
                                label = { Text(spot, Modifier.widthIn(max = 180.dp), maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, fontSize = 13.sp) })
                        }
                    }
                }
                EditorSeparator()
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable {
                    focus.clearFocus()
                    chooseCategory = !chooseCategory
                }, verticalAlignment = Alignment.CenterVertically) {
                    EditorLabel("分类")
                    Text(category, fontSize = 15.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                    if (categoryOverride == null) {
                        Text("自动",
                            Modifier.padding(start = 10.dp), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(if (chooseCategory) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        if (chooseCategory) "收起分类" else "选择分类", tint = colors.onSurfaceVariant)
                }
                AnimatedVisibility(chooseCategory) {
                    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (line in (categories + "自动").chunked(4)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (entry in line) {
                                    val value = entry.takeUnless { it == "自动" }
                                    val active = categoryOverride == value
                                    Box(Modifier.weight(1f).heightIn(min = 48.dp)
                                        .semantics { selected = active }
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (active) colors.primary else colors.surface)
                                        .clickable(role = Role.RadioButton) {
                                            categoryOverride = value
                                            chooseCategory = false
                                        }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(entry, fontSize = 14.sp, fontFamily = AlbumSerif,
                                            color = if (active) colors.onPrimary else colors.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
                EditorSeparator()
                val selectedDate = bought?.let(LocalDate::ofEpochDay)?.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
                val summary = listOfNotNull(
                    cents?.let { "¥${money(it)}" }, selectedDate, note.trim().ifEmpty { null }
                ).joinToString(" · ")
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(role = Role.Button) {
                    focus.clearFocus()
                    more = !more
                }, verticalAlignment = Alignment.CenterVertically) {
                    EditorLabel("选填")
                    Text(when {
                        !more && priceError -> "金额格式有误，请修改"
                        !more && summary.isNotEmpty() -> summary
                        else -> "价格、日期、备注"
                    }, Modifier.weight(1f), fontSize = 14.sp,
                        color = if (!more && priceError) colors.error else colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(if (more) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        if (more) "收起选填项" else "展开选填项", tint = colors.onSurfaceVariant)
                }
                AnimatedVisibility(more) {
                    Column {
                        EditorSeparator()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EditorLabel("购入价格")
                            Text("¥", color = colors.onSurfaceVariant, fontSize = 16.sp, modifier = Modifier.padding(end = 6.dp))
                            EntryInput(price, { if (accepts(it, 32)) price = cleanPrice(it) }, "购入价格", "输入金额",
                                modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal,
                                done = { if (ready) save() else focus.clearFocus() })
                        }
                        if (priceError) Text("请输入有效金额，最多 10 位整数和 2 位小数",
                            Modifier.padding(bottom = 10.dp), fontSize = 12.sp, color = colors.error)
                        EditorSeparator()
                        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                            EditorLabel("购入日期")
                            Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable {
                                focus.clearFocus()
                                showDate = true
                            }, verticalAlignment = Alignment.CenterVertically) {
                                Text(selectedDate ?: "选择日期",
                                    fontSize = 15.sp, fontFamily = if (selectedDate == null) AlbumSerif else AlbumMono,
                                    color = if (selectedDate == null) colors.onSurfaceVariant else colors.onSurface)
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                            }
                            if (selectedDate == null) {
                                TextButton(onClick = { focus.clearFocus(); bought = LocalDate.now().toEpochDay() }) { Text("今天") }
                            } else {
                                IconButton(onClick = { bought = null }) {
                                    Icon(Icons.Outlined.Clear, "清除日期", Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                        EditorSeparator()
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp)) {
                            Box(Modifier.padding(top = 14.dp)) { EditorLabel("备注") }
                            TextField(value = note, onValueChange = { if (accepts(it, 4000)) note = it },
                                modifier = Modifier.weight(1f).semantics { contentDescription = "备注" },
                                minLines = 2, maxLines = 6, placeholder = { Text("品牌、型号或故事") },
                                shape = RectangleShape, colors = TextFieldDefaults.colors(
                                    focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                                    unfocusedIndicatorColor = Color.Transparent))
                        }
                    }
                }
                HorizontalDivider(thickness = .7.dp, color = colors.outline)
            }
        }
    }
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (opened) return@LaunchedEffect
        opened = true
        if (startCamera) takePhoto() else if (new && name.isEmpty()) nameFocus.requestFocus()
    }
}

@Composable
private fun EditorLabel(text: String) {
    Text(text, Modifier.width(90.dp), fontFamily = AlbumSerif, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun EditorSeparator() {
    HorizontalDivider(thickness = .5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun EntryInput(
    value: String, change: (String) -> Unit, label: String, hint: String,
    modifier: Modifier, prominent: Boolean = false, keyboardType: KeyboardType = KeyboardType.Text,
    done: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val style = LocalTextStyle.current.copy(
        fontSize = if (prominent) 23.sp else 16.sp,
        lineHeight = if (prominent) 31.sp else 23.sp,
        fontFamily = if (prominent) AlbumSerif else LocalTextStyle.current.fontFamily,
        fontWeight = if (prominent) FontWeight.Bold else FontWeight.Normal,
        color = colors.onSurface
    )
    BasicTextField(
        value, onValueChange = change, modifier = modifier.semantics { contentDescription = label },
        singleLine = true, textStyle = style, cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { done() }),
        decorationBox = { field ->
            Box(Modifier.fillMaxWidth().heightIn(min = if (prominent) 48.dp else 54.dp),
                contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = style.copy(fontSize = if (prominent) 18.sp else 15.sp,
                    fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant), maxLines = 1, overflow = TextOverflow.Ellipsis)
                field()
            }
        }
    )
}

@Composable
private fun SameNameHint(matches: List<Item>, place: String) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    var show by rememberSaveable { mutableStateOf(false) }
    val sameSpot = remember(matches, place) {
        val key = place.trim()
        if (key.isBlank()) null else matches.firstOrNull { it.place.trim().equals(key, ignoreCase = true) }
    }
    val location = (sameSpot ?: matches.first()).place.ifBlank { "未填位置" }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = "核对同名物品") {
        focus.clearFocus()
        show = true
    }, verticalAlignment = Alignment.CenterVertically) {
        Text("已有 ${matches.size} 件同名物品 · $location", Modifier.weight(1f),
            color = colors.primary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.primary)
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("同名物品", fontFamily = AlbumSerif) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(matches, key = { it.id }) { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PieceArt(item, Modifier.size(56.dp))
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(item.place.ifBlank { "未填位置" }, color = colors.onSurface, fontSize = 16.sp)
                                Text("#${item.frameNumber()} · ${item.category}", fontSize = 13.sp)
                                if (item.note.isNotBlank()) Text(item.note, fontSize = 13.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { show = false }) { Text("返回编辑") } }
        )
    }
}

@Composable
private fun PhotoTile(preview: Item, busy: Boolean, pick: () -> Unit, capture: () -> Unit, remove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(Modifier.width(108.dp).rotate(-3f).shadow(3.dp, RectangleShape).background(colors.surface)
            .fiber(.4f).border(.5.dp, colors.outlineVariant)
            .clickable(enabled = !busy, role = Role.Button, onClickLabel = "选择照片") { menu = true }
            .padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(colors.surfaceVariant),
                contentAlignment = Alignment.Center) {
                if (busy) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
                else PieceArt(preview, Modifier.fillMaxSize())
            }
            Text(if (preview.photo == null) "添加照片" else "更换照片",
                Modifier.padding(top = 5.dp), color = colors.primary,
                fontFamily = AlbumSerif, fontSize = 13.sp, lineHeight = 18.sp)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("拍照") }, onClick = { menu = false; capture() })
            DropdownMenuItem(text = { Text("从相册选择") }, onClick = { menu = false; pick() })
            if (preview.photo != null) DropdownMenuItem(text = { Text("移除照片", color = colors.error) },
                onClick = { menu = false; remove() })
        }
    }
}

/** ImageDecoder applies EXIF rotation. Decode into software memory for local sampling. */
private fun importPhoto(context: Context, uri: Uri, output: File): Int {
    val source = if (uri.scheme == "file") {
        ImageDecoder.createSource(File(requireNotNull(uri.path)))
    } else {
        ImageDecoder.createSource(context.contentResolver, uri)
    }
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val size = info.size
        val ratio = 1600.0 / maxOf(size.width, size.height)
        if (ratio < 1) decoder.setTargetSize(
            (size.width * ratio).toInt().coerceAtLeast(1), (size.height * ratio).toInt().coerceAtLeast(1)
        )
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
    }
    try {
        output.parentFile?.mkdirs()
        output.outputStream().buffered().use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream))
        }
        return representativeColor(bitmap)
    } finally {
        bitmap.recycle()
    }
}

/** Cluster RGB samples into 16 bins per channel. Give more weight to central, colorful pixels. */
private fun representativeColor(bitmap: Bitmap): Int {
    val count = IntArray(4096)
    val red = IntArray(count.size)
    val green = IntArray(count.size)
    val blue = IntArray(count.size)
    val step = (maxOf(bitmap.width, bitmap.height) / 96).coerceAtLeast(1)
    for (y in 0 until bitmap.height step step) for (x in 0 until bitmap.width step step) {
        val pixel = bitmap.getPixel(x, y)
        if ((pixel ushr 24) < 128) continue
        val r = (pixel shr 16) and 255
        val g = (pixel shr 8) and 255
        val b = pixel and 255
        val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
        val center = x in bitmap.width / 4..bitmap.width * 3 / 4 &&
            y in bitmap.height / 4..bitmap.height * 3 / 4
        val weight = (1 + (maxOf(r,g,b) - minOf(r,g,b)) / 12) * (if (center) 3 else 1)
        count[key] += weight
        red[key] += r * weight
        green[key] += g * weight
        blue[key] += b * weight
    }
    val key = count.indices.maxBy { count[it] }
    val n = count[key]
    return if (n == 0) 0xff52685a.toInt()
    else android.graphics.Color.rgb(red[key] / n, green[key] / n, blue[key] / n)
}
