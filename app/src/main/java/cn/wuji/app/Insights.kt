package cn.wuji.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val chartColors = listOf(
    Color(0xffab4b20), Color(0xffdaa77b), Color(0xff8099b1), Color(0xffa58452),
    Color(0xffab87a2), Color(0xffc58065), Color(0xffaaa79a)
)

private data class Share(val name: String, val count: Int, val amount: Long) {
    fun value(byPrice: Boolean) = if (byPrice) amount else count.toLong()
    val color get() = chartColors.getOrElse(categories.indexOf(name)) { chartColors.last() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Insights(items: List<Item>, today: Long, open: (Item) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val active = remember(items) { items.filterNot { it.archived } }
    val total = active.sumOf { it.cents ?: 0L }
    val priced = active.count { it.cents != null }
    val shares = remember(active) {
        active.groupBy { it.category }.map { (name, group) ->
            Share(name, group.size, group.sumOf { it.cents ?: 0L })
        }
    }
    var priceChart by rememberSaveable { mutableStateOf(false) }
    var byCost by rememberSaveable { mutableStateOf(true) }
    var ascending by rememberSaveable { mutableStateOf(true) }
    var drill by rememberSaveable { mutableStateOf<String?>(null) }
    val ranked = remember(active, today, byCost, ascending) {
        active.mapNotNull { item ->
            val value = if (byCost) item.dailyCents(today) else item.heldDays(today)
            value?.let { item to it }
        }.sortedBy { if (ascending) it.second else -it.second }
    }
    val missingPrice = "未填价格"
    val missingRank = if (byCost) "待补充价格或日期" else "待补充日期"
    val sheet = drill
    if (sheet != null) {
        val group = when (sheet) {
            missingPrice -> active.filter { it.cents == null }
            missingRank -> active.filter { it.heldDays(today) == null || (byCost && it.cents == null) }
            else -> active.filter { it.category == sheet }
        }
        ModalBottomSheet(onDismissRequest = { drill = null }, containerColor = colors.background) {
            Text("$sheet · ${group.size} 件", Modifier.padding(horizontal = 20.dp),
                fontFamily = AlbumSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            LazyColumn(contentPadding = PaddingValues(20.dp)) {
                items(group, key = { it.id }) { item ->
                    val hint = listOfNotNull(
                        if (item.cents == null) "未填价格" else null,
                        if (item.bought == null) "未填日期" else null
                    ).joinToString(" · ").ifEmpty { item.category }
                    InsightRow(item, hint, item.cents?.let { "¥${money(it)}" }.orEmpty()) {
                        drill = null
                        open(item)
                    }
                }
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(
        start = 20.dp, end = 20.dp, top = 18.dp, bottom = 32.dp
    )) {
        item {
            Text("费用与统计", fontFamily=AlbumSerif,fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Summary(active.size, priced, total) { drill = missingPrice }
        }
        if (active.isEmpty()) {
            item {
                Text("还没有在用物品", Modifier.padding(top = 36.dp),
                    fontFamily = AlbumSerif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("添加物品后就能查看分类占比。填上价格和购入日期，还能比较日均成本。归档物品不计入统计。",
                    Modifier.padding(top = 10.dp), color = colors.onSurfaceVariant, lineHeight = 24.sp)
            }
            return@LazyColumn
        }
        item {
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("分类构成", Modifier.weight(1f), fontFamily = AlbumSerif, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Choice("件数", !priceChart) { priceChart = false }
                Choice("金额", priceChart) { priceChart = true }
            }
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(colors.surface)) {
                val sum = if (priceChart) total else active.size.toLong()
                if (sum == 0L) {
                    Text(if (priced == 0) "还没有记录价格。为藏品补上购入价后，这里会显示各分类的金额占比。"
                         else "已记录的购入价合计为零，暂无金额占比。", Modifier.padding(18.dp),
                        color = colors.onSurfaceVariant, fontSize = 14.sp)
                } else {
                    val sorted = shares.sortedByDescending { it.value(priceChart) }
                    Distribution(sorted, sum, priceChart)
                    sorted.forEach { share ->
                        val value = share.value(priceChart)
                        val percent = value.toDouble() * 100 / sum
                        val amount = if (priceChart) "¥${money(value)}" else "$value 件"
                        Row(
                            Modifier.fillMaxWidth().clickable { drill = share.name }
                                .heightIn(min = 48.dp).padding(start = 18.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(10.dp).background(share.color, CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Text(share.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                            Text(amount, Modifier.weight(1f).padding(horizontal = 12.dp),
                                fontSize = 13.sp, color = colors.onSurfaceVariant)
                            Text(if (percent > 0 && percent < 1) "<1%" else "${percent.roundToInt()}%",
                                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp),
                                tint = colors.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Choice("日均成本", byCost) { byCost = true }
                Choice("持有天数", !byCost) { byCost = false }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.clip(CircleShape).clickable { ascending = !ascending }
                        .heightIn(min = 48.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (ascending) "升序" else "降序", fontSize = 14.sp)
                    Icon(if (ascending) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        null, Modifier.size(18.dp))
                }
            }
            Text(if (byCost) "购入价格 ÷ 持有天数，购入当天计为 1 天。" else "从购入当天算起，含今天。",
                Modifier.padding(vertical = 6.dp), color = colors.onSurfaceVariant, fontSize = 13.sp)
            if (ranked.size < active.size) {
                TextButton(onClick = { drill = missingRank }, contentPadding = PaddingValues(0.dp)) {
                    Text("${active.size - ranked.size} 件$missingRank")
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp))
                }
            }
        }
        items(ranked, key = { it.first.id }) { (item, value) ->
            val detail = if (byCost) "已持有 ${item.heldDays(today)} 天" else item.category
            val headline = when {
                !byCost -> "$value 天"
                value == 0L && item.cents != 0L -> "< ¥0.01"
                else -> "¥${money(value)}"
            }
            InsightRow(item, detail, headline) { open(item) }
        }
    }
}

@Composable
private fun Summary(count: Int, priced: Int, total: Long, onMissing: () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val amount = if (priced > 0) "¥ ${money(total)}" else "—"
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
            .background(if (dark) Color(0xff452c1e) else Espresso)
            .drawBehind {
                repeat(6) { i ->
                    drawCircle(Color.White.copy(alpha = 0.12f),
                        54.dp.toPx() + i * 5.dp.toPx(),
                        Offset(size.width - 2.dp.toPx() * i, -12.dp.toPx() + 1.dp.toPx() * i),
                        style = Stroke(0.8.dp.toPx()))
                }
            }.padding(horizontal = 22.dp).padding(top = 22.dp, bottom = if (priced < count) 8.dp else 22.dp)
    ) {
        Text("在用物品购入总额", fontSize = 14.sp, color = Color(0xffffd7af))
        Text(amount, Modifier.padding(vertical = 8.dp), color = Print,
            fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp,
            fontSize = when {
                amount.length <= 11 -> 34.sp
                amount.length <= 15 -> 26.sp
                else -> 20.sp
            })
        Text("在用 $count 件  ·  已记录价格 $priced 件", fontSize = 13.sp, color = Color(0xfff9ddc3))
        if (priced < count) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onMissing).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${count - priced} 件未填价格，查看物品", Modifier.weight(1f),
                    fontSize = 13.sp, color = Color(0xfff5d2ac))
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Color(0xfff5d2ac))
            }
        }
    }
}

@Composable
private fun Distribution(shares: List<Share>, sum: Long, byPrice: Boolean) {
    // The same category keeps its color when the user switches metrics.
    val proportions = shares.map { share ->
        key(share.name) {
            val fraction by animateFloatAsState(share.value(byPrice).toFloat() / sum, label = share.name)
            fraction
        }
    }
    Canvas(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 10.dp)
        .height(20.dp).clip(CircleShape)) {
        var x = 0f
        shares.forEachIndexed { index, share ->
            val segment = proportions[index] * size.width
            val gap = if (index == shares.lastIndex) 0f else minOf(segment / 4, 3.dp.toPx())
            drawRoundRect(share.color, Offset(x, 0f), Size(segment - gap, size.height),
                CornerRadius(2.dp.toPx()))
            x += segment
        }
    }
}

@Composable
private fun Choice(label: String, active: Boolean, click: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.clip(CircleShape).selectable(selected = active, role = Role.Tab, onClick = click)
        .heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Text(label, Modifier.background(if (active) colors.surfaceVariant else Color.Transparent, CircleShape)
            .padding(horizontal = 13.dp, vertical = 8.dp),
            color = if (active) colors.primary else colors.onSurfaceVariant, fontSize = 14.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun InsightRow(item: Item, detail: String, value: String, click: () -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = click)
            .padding(vertical = 10.dp)) {
            val stackValue = maxWidth / fontScale < 280.dp || value.length > 11
            Row(verticalAlignment = Alignment.CenterVertically) {
                PieceArt(item, Modifier.size(50.dp).clip(RoundedCornerShape(5.dp)))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(detail, color = quiet, fontSize = 13.sp)
                    if (stackValue && value.isNotEmpty()) Text(value, color = palette.primary,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (!stackValue && value.isNotEmpty()) Text(value, color = palette.primary,
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,null,Modifier.size(18.dp),tint=quiet)
            }
        }
        HorizontalDivider(color = palette.outlineVariant)
    }
}
