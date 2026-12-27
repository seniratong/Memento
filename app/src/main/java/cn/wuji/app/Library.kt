package cn.wuji.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun Library(
    model: Museum, today:Long, open:(Item)->Unit, add:()->Unit,
    search:Boolean=false, exit:()->Unit={}, place:String?=null, setPlace:(String?)->Unit={}
) {
    val list = model.items
    val focus = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("全部") }
    var archived by rememberSaveable {
        mutableStateOf(!search && list.isNotEmpty() && list.all { it.archived })
    }
    var order by rememberSaveable { mutableStateOf(PieceOrder.Recent) }
    var photos by rememberSaveable { mutableStateOf(PhotoFilter.All) }
    var colorFilter by rememberSaveable { mutableStateOf("全部颜色") }
    var searchPlace by rememberSaveable { mutableStateOf<String?>(null) }
    val spot = if (search) searchPlace else place
    fun filterLocation(value: String?) {
        if (search) searchPlace = value else setPlace(value)
    }
    fun resetFilters() {
        filterLocation(null)
        category = "全部"
        photos = PhotoFilter.All
        colorFilter = "全部颜色"
        manager.clearFocus()
    }
    val archivedCount = remember(list) { list.count { it.archived } }
    val hasPhotoColors = remember(list, archived) {
        list.any { it.archived == archived && it.photo != null && it.accent != null }
    }
    val searchTerms = remember(query) { query.trim().split(Regex("[\\s　]+")).filter { it.isNotBlank() }.distinct() }
    val results = remember(list, query, category, spot, archived, order) {
        list.findPieces(query, category, spot, archived, order)
    }
    val shown = remember(results, photos, colorFilter) {
        photos.applyTo(results).filter { colorFilter == "全部颜色" || photoColorGroup(it) == colorFilter }
    }
    // Keep the selection scoped to this visit and this exact set of results.
    var selection by remember(shown) { mutableStateOf<Set<Long>?>(null) }
    val selectedIds = selection
    var moving by remember(selectedIds) { mutableStateOf(false) }
    BackHandler(enabled = selectedIds != null && !moving) { selection = null }
    if (moving && selectedIds != null) {
        val pieces = remember(selectedIds, shown) { shown.filter { it.id in selectedIds } }
        MoveDialog(model, pieces, close = { moving = false }) { destination ->
            model.update({ count ->
                selection = null
                model.notifyUser("已移动 $count 件藏品")
            }) { relocateActive(selectedIds, destination, today) }
        }
    }
    val grid = model.grid && !search
    var first by rememberSaveable { mutableStateOf(true) }
    if (search) LaunchedEffect(Unit) {
        if (first) {
            first = false
            focus.requestFocus()
        }
    }
    val keyboard = WindowInsets.isImeVisible
    val compact = keyboard && windowDp.height < 550.dp
    val filtered = query.isNotBlank() || category != "全部" || spot != null || photos != PhotoFilter.All || colorFilter != "全部颜色"
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // In a short landscape window keep enough room to browse the results.
        val headerScroll = rememberScrollState()
        val shortWindow = windowDp.height < 470.dp && !compact
        val header = if (shortWindow) Modifier.heightIn(max = windowDp.height * .40f)
            .verticalScroll(headerScroll) else Modifier
        if (selectedIds != null) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ selection = null }) { Text("取消") }
                Text("已选 ${selectedIds.size} 件", Modifier.weight(1f), fontFamily = AlbumSerif,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val all = selectedIds.size == shown.size
                TextButton({ selection = if (all) emptySet() else shown.mapTo(mutableSetOf()) { it.id } }) {
                    Text(if (all) "清空" else "全选")
                }
                Button({ moving = true }, enabled = selectedIds.isNotEmpty() && !model.busy,
                    contentPadding = PaddingValues(horizontal = 14.dp), shape = RoundedCornerShape(4.dp)) {
                    Text("移动")
                }
            }
            HorizontalDivider(thickness = .7.dp, color = palette.outline)
        } else Column(header) {
            if (!compact) Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                if (search) IconButton(exit) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回") }
                Text(if (archived) "已归档" else if (search) "搜索" else "藏品",
                    fontFamily = AlbumSerif, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
                Text(if (search && windowDp.width < 360.dp) "" else "${shown.size} 件",
                    Modifier.weight(1f).padding(start = 8.dp, top = 8.dp),
                    fontFamily = AlbumMono, fontSize = 13.sp, color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!archived && shown.isNotEmpty()) TextButton({
                    manager.clearFocus()
                    selection = emptySet()
                }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("选择", fontFamily = AlbumSerif, fontSize = 15.sp)
                }
                TextButton({
                    archived = !archived
                    resetFilters()
                }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(if (archived) "返回在用" else "已归档  $archivedCount", fontFamily = AlbumSerif, fontSize = 15.sp)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp))
                }
            }
            HorizontalDivider(thickness = .7.dp, color = palette.outline)
            TextField(query, { query = it }, Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text("搜名称、位置、备注或编号", fontSize = 15.sp) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true, shape = RectangleShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { manager.clearFocus() }),
                colors = TextFieldDefaults.colors(focusedContainerColor = paper, unfocusedContainerColor = paper,
                    unfocusedIndicatorColor = palette.outlineVariant),
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Outlined.Close, "清空") } })
            if (!keyboard || (!compact && category != "全部")) {
                CategoryTabs(category) { category = it; manager.clearFocus() }
                HorizontalDivider(thickness = .5.dp, color = palette.outlineVariant)
                if (hasPhotoColors || colorFilter != "全部颜色") {
                    ColorFilterStrip(colorFilter) { colorFilter = it; manager.clearFocus() }
                }
            }
            if (!compact) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    var places by remember { mutableStateOf(false) }
                    MenuLabel(spot?.ifBlank { "未设置位置" } ?: "位置", spot != null, Modifier.weight(1f)) {
                        manager.clearFocus()
                        places = true
                    }
                    if (places) LocationDialog(list, archived, spot, { places = false }) {
                        filterLocation(it)
                        places = false
                    }
                    ChoiceMenu(photos, PhotoFilter.entries, { it.label },
                        if (photos == PhotoFilter.All) "照片" else photos.label,
                        photos != PhotoFilter.All, Modifier.weight(.95f)) { photos = it }
                    ChoiceMenu(order, PieceOrder.entries, { it.label }, order.label,
                        order != PieceOrder.Recent, Modifier.weight(1.25f)) { order = it }
                    if (!search) IconButton({ model.changeView() }) {
                        if (grid) Icon(Icons.Outlined.Menu, "切换列表", tint = palette.primary)
                        else {
                            val ink = palette.primary
                            Canvas(Modifier.size(19.dp).semantics { contentDescription = "切换网格" }) {
                                val unit = size.width * .43f
                                for (x in listOf(0f, size.width-unit)) for (y in listOf(0f, size.width-unit))
                                    drawRect(ink, Offset(x,y), Size(unit,unit))
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = .7.dp, color = palette.outline)
            }
        }
        if (shown.isEmpty()) {
            val other = remember(list, query, category, spot, archived, photos, colorFilter) {
                photos.applyTo(list.findPieces(query, category, spot, !archived))
                    .count { colorFilter == "全部颜色" || photoColorGroup(it) == colorFilter }
            }
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (!keyboard && !filtered) PieceArt(Item(), Modifier.size(106.dp).printFrame(6.dp))
                if (!keyboard && filtered) Icon(Icons.Outlined.Search, null, Modifier.size(36.dp), tint = quiet)
                Text(when {
                    filtered -> "没有匹配的物品"
                    archived -> "暂无归档物品"
                    other > 0 -> "藏品都已归档"
                    else -> "还没收录物品"
                }, Modifier.padding(top = 14.dp), fontFamily = AlbumSerif, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                if (other > 0) {
                    TextButton({ manager.clearFocus(); archived = !archived }) {
                        Text(if (archived) "查看在用 · $other 件" else "查看归档 · $other 件",
                            fontFamily = AlbumSerif, fontSize = 16.sp)
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp))
                    }
                }
                if (filtered) OutlinedButton({ query = ""; resetFilters() }, Modifier.padding(top = 10.dp),
                    shape = RoundedCornerShape(4.dp)) { Text("清除搜索和筛选") }
                else if (!archived && other == 0) Button(add, Modifier.padding(top = 10.dp),
                    shape = RoundedCornerShape(4.dp)) { Text("添加第一件物品") }
                else if (!archived) TextButton(add) { Text("收录新物品") }
            }
        } else key(category, archived, query, order, spot, photos, colorFilter, grid) {
            LazyVerticalGrid(
                columns = if (grid) GridCells.Adaptive(132.dp) else GridCells.Fixed(1),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(if (grid) 14.dp else 0.dp),
                contentPadding = PaddingValues(top = if (grid) 14.dp else 0.dp, bottom = 18.dp)
            ) {
                items(shown, key = { it.id }) { item ->
                    val checked = selectedIds?.contains(item.id)
                    val tap = { manager.clearFocus(); open(item) }
                    val target = when {
                        selectedIds != null -> Modifier.toggleable(checked == true, role = Role.Checkbox) {
                            selection = if (it) selectedIds + item.id else selectedIds - item.id
                        }
                        archived -> Modifier.clickable(onClick = tap)
                        else -> Modifier.combinedClickable(onClick = tap, onLongClickLabel = "选择藏品",
                            onLongClick = { manager.clearFocus(); selection = setOf(item.id) })
                    }
                    if (grid) CatalogPrint(item, today, target, checked)
                    else CatalogLine(item, searchTerms, target, checked)
                }
            }
        }
    }
}

@Composable
private fun CategoryTabs(current: String, choose: (String) -> Unit) {
    val labels = listOf("全部") + categories
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val extraWidth = 52.dp * scale + 24.dp
        val menuWidth = minOf(extraWidth, maxWidth * .56f)
        val minTab = maxOf(48.dp, 38.dp * scale)
        val visible = if (maxWidth >= minTab * 7 + 56.dp * scale) labels.size
            else ((maxWidth - extraWidth) / minTab).toInt().coerceIn(1, labels.size - 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (name in labels.take(visible)) {
                val active = current == name
                Column(Modifier.weight(if (name.length == 3) 1.24f else 1f)
                    .selectable(active, role = Role.Tab) { choose(name) }.heightIn(min = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(name, fontFamily = AlbumSerif, fontSize = 15.sp, lineHeight = 26.sp,
                        color = if (active) palette.primary else palette.onSurface,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                    Spacer(Modifier.width(24.dp).height(2.dp)
                        .background(if (active) palette.primary else Color.Transparent))
                }
            }
            if (visible < labels.size) {
                val rest = labels.drop(visible)
                val active = current in rest
                ChoiceMenu(current, rest, { it }, if (active) current else "更多", active,
                    Modifier.width(menuWidth), choose)
            }
        }
    }
}

@Composable
private fun MenuLabel(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ink = if (active) palette.primary else palette.onSurface
    Row(modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f, fill = false), fontSize = 14.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, color = ink, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
        Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(17.dp), tint = ink)
    }
}

@Composable
private fun <T> ChoiceMenu(
    current: T, options: List<T>, label: (T) -> String, title: String,
    active: Boolean, modifier: Modifier, choose: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val manager = LocalFocusManager.current
    Box(modifier) {
        MenuLabel(title, active, Modifier.fillMaxWidth()) { manager.clearFocus(); expanded = true }
        DropdownMenu(expanded, { expanded = false }, containerColor = paper) {
            for (option in options) {
                DropdownMenuItem(text = { Text(label(option)) },
                    trailingIcon = { if (current == option) Icon(Icons.Outlined.Check, "已选中", tint = palette.primary) },
                    onClick = { choose(option); expanded = false })
            }
        }
    }
}

@Composable
private fun LocationDialog(
    items: List<Item>, archived: Boolean, current: String?, close: () -> Unit, select: (String?) -> Unit
) {
    val groups = remember(items, archived) { items.filter { it.archived == archived }.locations() }
    Dialog(onDismissRequest = close) {
        Surface(shape = RoundedCornerShape(4.dp), color = paper) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = windowDp.height * .7f),
                contentPadding = PaddingValues(vertical = 12.dp)) {
                item {
                    DropdownMenuItem(text = { Text("全部位置", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold) },
                        leadingIcon = { if (current == null) Icon(Icons.Outlined.Check, "已选中") },
                        onClick = { select(null) })
                }
                items(groups, key = { it.key }) { (where, count) ->
                    DropdownMenuItem(text = { Text(where.ifBlank { "未设置位置" }, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { if (current == where) Icon(Icons.Outlined.Check, "已选中") else Icon(Icons.Outlined.LocationOn, null) },
                        trailingIcon = { Text("$count 件", color = quiet) }, onClick = { select(where) })
                }
            }
        }
    }
}

@Composable
private fun Modifier.printFrame(margin: Dp) = shadow(2.dp, RectangleShape)
    .background(paper).border(.5.dp, palette.outlineVariant).padding(margin)

@Composable
private fun SelectionMark(checked: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(24.dp).background(if (checked) palette.primary else paper, CircleShape)
        .border(1.dp, if (checked) paper else quiet, CircleShape), contentAlignment = Alignment.Center) {
        if (checked) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = palette.onPrimary)
    }
}

@Composable
private fun CatalogPrint(item: Item, today: Long, modifier: Modifier, checked: Boolean?) {
    Column(modifier.fillMaxWidth().printFrame(7.dp)) {
        Box {
            PieceArt(item, Modifier.fillMaxWidth().aspectRatio(1f))
            if (checked != null) SelectionMark(checked, Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
        Text(item.name, Modifier.padding(start = 2.dp, top = 7.dp), fontFamily = AlbumSerif,
            fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 23.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.padding(horizontal = 2.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(item.place.ifBlank { item.heldDays(today)?.let { "陪伴 $it 天" } ?: item.category },
                Modifier.weight(1f), fontSize = 12.sp, lineHeight = 18.sp, color = quiet,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("NO. ${item.frameNumber()}", Modifier.padding(start = 4.dp), color = palette.primary,
                fontFamily = AlbumMono, fontSize = 11.sp, lineHeight = 16.sp, maxLines = 1)
        }
    }
}

@Composable
private fun CatalogLine(item: Item, terms: List<String>, modifier: Modifier, checked: Boolean?) {
    val matchStyle = SpanStyle(color = palette.primary, fontWeight = FontWeight.Bold)
    fun marked(value: String) = buildAnnotatedString {
        append(value)
        for (term in terms) {
            var start = value.indexOf(term, ignoreCase = true)
            while (start >= 0) {
                addStyle(matchStyle, start, start + term.length)
                start = value.indexOf(term, start + term.length, ignoreCase = true)
            }
        }
    }
    Column {
        Row(modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            PieceArt(item, Modifier.size(68.dp).printFrame(4.dp))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(marked(item.name), maxLines = 2, lineHeight = 24.sp, overflow = TextOverflow.Ellipsis, fontFamily = AlbumSerif,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(marked(item.place.ifBlank { "未设置位置" }), color = quiet, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (terms.isNotEmpty() && item.note.isNotBlank()) {
                    val firstMatch = terms.map { item.note.indexOf(it, ignoreCase = true) }.filter { it >= 0 }.minOrNull() ?: 0
                    val start = (firstMatch - 5).coerceAtLeast(0)
                    val excerpt = (if (start > 0) "…" else "") + item.note.substring(start).replace('\n', ' ')
                    Text(marked(excerpt), color = quiet, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (checked != null) SelectionMark(checked)
            else {
                Text(item.category, color = palette.primary, fontSize = 13.sp)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = quiet, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(thickness = .5.dp, color = palette.outlineVariant)
    }
}
