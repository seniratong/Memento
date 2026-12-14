package cn.wuji.app

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
    "数码" to listOf("耳机", "电脑", "平板", "键盘", "手机", "鼠标", "相机", "镜头", "充电", "屏幕", "显示器", "音箱", "手柄", "ipad", "iphone", "macbook", "airpods", "camera", "headphone", "laptop"),
    "家居" to listOf("椅", "桌", "灯", "床", "枕", "杯", "锅", "沙发", "柜", "冰箱", "吸尘器", "lamp"),
    "穿搭" to listOf("外套", "鞋", "衬衫", "衣", "裤", "裙", "帽", "手表", "手链", "项链", "耳环", "戒指", "围巾", "眼镜"),
    "出行" to listOf("单车", "自行车", "头盔", "行李箱", "双肩包", "背包", "挎包", "雨伞", "帐篷"),
    "文娱" to listOf("小说", "教材", "绘本", "书籍", "吉他", "钢琴", "积木", "玩具", "球拍", "滑板", "篮球")
)

private fun guessCategory(name: String): String? =
    hints.entries.firstOrNull { entry -> entry.value.any { name.contains(it, ignoreCase = true) } }?.key

// Allow prices pasted from a receipt (￥1,299.00) as well as decimal-comma keyboards.
private val groupedAmount = Regex("""\d{1,3}(,\d{3})+(\.\d{0,2})?""")
private fun cleanPrice(raw: String): String {
    val text = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        .trim().removePrefix("¥").trim().removeSuffix("元").trim().replace('。', '.')
    return if (groupedAmount.matches(text)) text.replace(",", "") else text.replace(',', '.')
}

@Composable
fun Editor(initial: Item, items: List<Item>, onBack: () -> Unit, onSave: (Item) -> Unit) {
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
    val frequentPlaces = remember(items) {
        items.map { it.place }.filter { it.isNotBlank() }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(6).map { it.key }
    }
    val category = categoryOverride ?: guessCategory(name) ?: "未分类"
    var more by rememberSaveable { mutableStateOf(place.isNotEmpty() || note.isNotEmpty()) }
    var photo by rememberSaveable { mutableStateOf(initial.photo) }
    var accent by rememberSaveable { mutableStateOf(initial.accent) }
    var cameraFile by rememberSaveable { mutableStateOf<String?>(null) }
    var importUri by rememberSaveable { mutableStateOf<String?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val busy = importUri != null
    val cents = parseCents(price)
    val priceError = price.isNotBlank() && cents == null
    val nameFocus = remember { FocusRequester() }
    val ready = !busy && name.isNotBlank() && !priceError
    val changed = name != initial.name || price != amount || bought != initial.bought ||
        place != initial.place || note != initial.note || photo != initial.photo ||
        category != initial.category

    fun accepts(value: String, limit: Int): Boolean {
        if (value.length <= limit) return true
        Toast.makeText(ctx, "最多可填写 ${limit} 个字符", Toast.LENGTH_SHORT).show()
        return false
    }
    fun clearDraftPhoto() {
        photo?.takeIf { it != initial.photo }?.let { File(it).delete() }
    }
    fun exit() {
        focus.clearFocus()
        if (changed || busy) discard = true else onBack()
    }
    fun save() {
        if (!ready) return
        focus.clearFocus()
        onSave(initial.copy(name = name.trim(), category = category, cents = cents,
            bought = bought, photo = photo, accent = accent, place = place.trim(), note = note.trim()))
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
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(start = 8.dp, end = 20.dp).heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { exit() }) { Icon(Icons.Outlined.Close, "取消") }
            Text(if (new) "添加物品" else "编辑物品", Modifier.weight(1f),
                fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = { save() }, enabled = ready, contentPadding = PaddingValues(horizontal = 23.dp, vertical = 10.dp)) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        }
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val inputColors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                errorContainerColor = colors.surface, focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent
            )
            val shape = RoundedCornerShape(18.dp)
            TextField(
                value = name, onValueChange = { if (accepts(it, 120)) name = it },
                modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                singleLine = true, label = { Text("物品名称") },
                placeholder = { Text("例如，降噪耳机") },
                textStyle = LocalTextStyle.current.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
                shape = shape, colors = inputColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (ready) save() else focus.clearFocus() })
            )
            if (new) Text("只填名称即可保存，其余信息随时补充。",
                Modifier.padding(start = 4.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
            PhotoRow(
                path = photo, busy = busy,
                pick = {
                    focus.clearFocus()
                    try {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } catch (_: Exception) {
                        Toast.makeText(ctx, "相册暂不可用", Toast.LENGTH_SHORT).show()
                    }
                },
                capture = {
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
                },
                remove = {
                    clearDraftPhoto()
                    photo = null
                    accent = null
                }
            )
            Column(Modifier.fillMaxWidth().clip(shape).background(colors.surface).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("分类", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    if (categoryOverride == null && category != "未分类") {
                        Text("已根据名称推荐", Modifier.padding(start = 10.dp),
                            fontSize = 12.sp, color = colors.primary)
                    }
                }
                for (line in categories.chunked(4)) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (entry in line) {
                            val active = category == entry
                            Box(Modifier.weight(1f).heightIn(min = 48.dp)
                                .semantics { selected = active }
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (active) colors.secondaryContainer else colors.background)
                                .clickable(role = Role.RadioButton) { categoryOverride = entry }
                                .padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                Text(entry, fontSize = 14.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant)
                            }
                        }
                        repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            TextField(
                value = price, onValueChange = { if (accepts(it, 32)) price = cleanPrice(it) },
                modifier = Modifier.fillMaxWidth(), label = { Text("购入价格") },
                placeholder = { Text("选填") }, prefix = { Text("¥  ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                singleLine = true, isError = priceError,
                supportingText = if (priceError) { { Text("请输入有效金额，最多 10 位整数和 2 位小数") } } else null,
                shape = shape, colors = inputColors
            )
            Row(Modifier.fillMaxWidth().clip(shape).background(colors.surface).padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("购入日期", fontSize = 15.sp, modifier = Modifier.weight(1f))
                val selectedDate = bought?.let(LocalDate::ofEpochDay)
                if (selectedDate == null) {
                    TextButton(onClick = { focus.clearFocus(); bought = LocalDate.now().toEpochDay() }) { Text("今天") }
                }
                TextButton(onClick = {
                    focus.clearFocus()
                    showDate = true
                }, modifier = Modifier.heightIn(min = 58.dp)) {
                    Text(selectedDate?.format(DateTimeFormatter.ofPattern("yyyy.MM.dd")) ?: "选择日期")
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp))
                }
                if (selectedDate != null) {
                    IconButton(onClick = { bought = null }) { Icon(Icons.Outlined.Clear, "清除日期", Modifier.size(18.dp)) }
                }
            }
            Column(Modifier.fillMaxWidth().clip(shape).background(colors.surface)) {
                Row(Modifier.fillMaxWidth().clickable { more = !more }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("存放位置与备注", Modifier.weight(1f), fontSize = 15.sp)
                    Icon(if (more) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        if (more) "收起" else "展开", tint = colors.onSurfaceVariant)
                }
                AnimatedVisibility(more) {
                    Column {
                        if (frequentPlaces.isNotEmpty()) {
                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=16.dp),
                                horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                frequentPlaces.forEach { spot ->
                                    FilterChip(selected=place==spot, onClick={place=spot; focus.clearFocus()},
                                        label={Text(spot, Modifier.widthIn(max=180.dp), maxLines=1,
                                            overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)})
                                }
                            }
                        }
                        TextField(value = place, onValueChange = { if (accepts(it, 120)) place = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("存放位置") },
                            placeholder = { Text("例如，书桌左侧抽屉") }, colors = inputColors,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
                        TextField(value = note, onValueChange = { if (accepts(it, 4000)) note = it },
                            modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 6, label = { Text("备注") },
                            placeholder = { Text("品牌、型号，或它背后的故事") }, colors = inputColors)
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (new && name.isEmpty() && photo == null && !busy && cameraFile == null) nameFocus.requestFocus()
    }
}

@Composable
private fun PhotoRow(path: String?, busy: Boolean, pick: () -> Unit, capture: () -> Unit, remove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val preview by produceState<Bitmap?>(null, path) {
        value = null
        if (path != null) value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 4 })
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surface).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(76.dp).clip(RoundedCornerShape(13.dp)).background(colors.secondaryContainer)
            .clickable(enabled = !busy, onClickLabel = "从相册选择", onClick = pick),
            contentAlignment = Alignment.Center) {
            val bitmap = preview
            if (busy) {
                CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
            } else if (bitmap != null) {
                Image(bitmap.asImageBitmap(), "物品照片", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                val ink = colors.onSecondaryContainer
                Canvas(Modifier.size(30.dp)) {
                    val stroke = 1.6.dp.toPx()
                    val w = size.width
                    drawRoundRect(ink, cornerRadius = CornerRadius(6.dp.toPx()), style = Stroke(stroke))
                    drawCircle(ink, radius = w * .085f, center = Offset(w * .7f, w * .3f))
                    drawLine(ink, Offset(0f, w * .71f), Offset(w * .32f, w * .42f), stroke)
                    drawLine(ink, Offset(w * .32f, w * .42f), Offset(w * .9f, w * .97f), stroke)
                }
            }
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(if (path == null) "添加照片" else "更换照片", fontSize = 15.sp,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp), fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = pick, enabled = !busy) { Text("相册") }
                TextButton(onClick = capture, enabled = !busy) { Text("拍照") }
                if (path != null) {
                    IconButton(onClick = remove, enabled = !busy) {
                        Icon(Icons.Outlined.Delete, "移除照片", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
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
