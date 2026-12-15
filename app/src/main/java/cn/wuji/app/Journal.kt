package cn.wuji.app

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Journal(model: Museum, today: Long, open: (Item) -> Unit) {
    val current = YearMonth.from(LocalDate.ofEpochDay(today))
    var selected by rememberSaveable { mutableStateOf(current.toString()) }
    val month = YearMonth.parse(selected)
    var picking by rememberSaveable { mutableStateOf(false) }
    val pieces = model.items
    val preview = pieces.isEmpty()
    var retry by remember { mutableIntStateOf(0) }
    // Load the month index independently. Failure here must not hide readable entries.
    val recorded by key(model.revision, today, retry) {
        produceState<Set<YearMonth>>(emptySet()) {
            value = if (preview) setOf(current) else withContext(Dispatchers.IO) {
                try {
                    journalMonths(pieces, model.store.recordedDays())
                } catch (_: SQLiteException) {
                    emptySet()
                }
            }
        }
    }
    var failed by remember(month, model.revision, today, retry) { mutableStateOf(false) }
    val entries by key(month, model.revision, today, retry) {
        produceState<List<JournalEntry>?>(null) {
            try {
                value = withContext(Dispatchers.IO) {
                    if (preview) {
                        val examples = samples(today)
                        journalEntries(month, examples, examples.flatMap { sampleMoments(it, today) })
                    } else {
                        journalEntries(month, pieces, model.store.monthMoments(month))
                    }
                }
            } catch (_: SQLiteException) {
                failed = true
            }
        }
    }
    val events = entries.orEmpty()
    val film = remember(events, preview, today) {
        if (preview && events.isNotEmpty()) {
            val examples = samples(today).associateBy { it.id }
            listOf(-1L, -6L, -10L).mapNotNull { examples[it] }
        } else events.map { it.item }.distinctBy { it.id }
    }
    // Keep the same header through quick taps. Loading must not clamp the restored scroll position.
    val state = key(month) { rememberLazyListState() }
    val loading = entries == null && !failed
    val loadingState = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize(), state = if (loading) loadingState else state,
        contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            MonthHeader(month, preview, { picking = true }) { selected = it.toString() }
        }
        when {
            loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            failed -> item {
                Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                    TextButton({ retry++ }) { Text("足迹读取失败，点击重试") }
                }
            }
            events.isEmpty() -> item {
                val nearest = remember(month, recorded) { closestMonth(month, recorded) }
                Column(Modifier.fillMaxWidth().padding(top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("这个月还没有足迹", color = quiet, fontFamily = AlbumSerif, fontSize = 19.sp)
                    if (nearest != null && nearest != month) {
                        TextButton({ selected = nearest.toString() }) {
                            Text(if (nearest == current) "回到本月" else "查看 ${nearest.year} 年 ${nearest.monthValue} 月")
                        }
                    }
                    if (month != current && nearest != current)
                        TextButton({ selected = current.toString() }) { Text("回到本月") }
                }
            }
            else -> {
                item {
                    FilmStrip(film, open, Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 13.dp))
                }
                itemsIndexed(events) { index, event ->
                    JournalRow(event, index == 0 || events[index - 1].day != event.day, open)
                }
            }
        }
    }
    if (picking) {
        MonthPicker(month, current, recorded, { picking = false }) {
            selected = it.toString()
            picking = false
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, preview: Boolean, pick: () -> Unit, change: (YearMonth) -> Unit) {
    val compact = windowDp.width < 360.dp || LocalDensity.current.fontScale > 1.2f
    Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp)) {
        Row(Modifier.heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("时光回看", Modifier.weight(1f), fontFamily = AlbumSerif, fontWeight = FontWeight.Black,
                fontSize = if (compact) 29.sp else 36.sp, lineHeight = 44.sp)
            if (preview) Text("示例", color = palette.primary, fontSize = 14.sp)
            CalendarKey(pick)
        }
        HorizontalDivider(color = quiet.copy(alpha = .56f), thickness = .7.dp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            JournalArrow(false, "上个月", month > YearMonth.of(1, 1)) { change(month.minusMonths(1)) }
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = "选择月份", onClick = pick),
                contentAlignment = Alignment.Center) {
                Text("${month.year} 年 ${month.monthValue} 月", fontFamily = AlbumSerif,
                    fontWeight = FontWeight.SemiBold, fontSize = if (compact) 20.sp else 23.sp,
                    textAlign = TextAlign.Center)
            }
            JournalArrow(true, "下个月", month < YearMonth.of(9999, 12)) { change(month.plusMonths(1)) }
            if (!compact) {
                val label = month.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ROOT)
                Text("$label.", Modifier.width(66.dp), textAlign = TextAlign.End, fontFamily = AlbumSerif,
                    fontStyle = FontStyle.Italic, color = palette.primary, fontSize = 16.sp)
            }
        }
        HorizontalDivider(color = quiet.copy(alpha = .56f), thickness = .7.dp)
    }
}

@Composable
private fun JournalRow(event: JournalEntry, showDay: Boolean, open: (Item) -> Unit) {
    val compact = windowDp.width < 360.dp || LocalDensity.current.fontScale > 1.2f
    val dayWidth = (if (compact) 32.dp else 39.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val color = quiet
    val background = palette.background
    val day = LocalDate.ofEpochDay(event.day).dayOfMonth
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "查看${event.item.name}的档案") { open(event.item) }
        .padding(horizontal = 14.dp).drawBehind {
            val x = (dayWidth + 10.dp).toPx()
            drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 2.dp.toPx())))
            drawCircle(background, 7.dp.toPx(), Offset(x, center.y))
            drawCircle(color, 3.6.dp.toPx(), Offset(x, center.y))
        }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (showDay) day.toString().padStart(2, '0') else "",
            Modifier.width(dayWidth).semantics { contentDescription = "${day}日" },
            fontFamily = AlbumSerif, fontStyle = FontStyle.Italic, fontSize = if (compact) 22.sp else 29.sp)
        Spacer(Modifier.width(28.dp))
        Column(Modifier.weight(1f).padding(end = 9.dp)) {
            Text(event.title, fontFamily = AlbumSerif, fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 16.sp else 18.sp, lineHeight = 24.sp,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (event.item.id > 0 && event.momentId != null) {
                Text(event.item.name, Modifier.padding(top = 3.dp), color = quiet, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.weight(if (compact) .78f else 1.07f).aspectRatio(1.54f)
            .shadow(3.dp, RoundedCornerShape(1.dp)).background(paper).padding(4.dp)) {
            PieceArt(event.item, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MonthPicker(month: YearMonth, current: YearMonth, recorded: Set<YearMonth>,
                        dismiss: () -> Unit, choose: (YearMonth) -> Unit) {
    var year by rememberSaveable { mutableIntStateOf(month.year) }
    AlertDialog(onDismissRequest = dismiss, containerColor = paper, shape = RoundedCornerShape(12.dp),
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                JournalArrow(false, "上一年", year > 1) { year-- }
                Text("$year 年", Modifier.weight(1f), fontFamily = AlbumSerif,
                    textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                JournalArrow(true, "下一年", year < 9999) { year++ }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val cutout = paper
                repeat(4) { row ->
                    Row {
                        repeat(3) { col ->
                            val date = YearMonth.of(year, row * 3 + col + 1)
                            val active = date == month
                            val marked = date in recorded
                            val ink = if (active) palette.onPrimary else palette.onSurface
                            val face = if (active) palette.primary else palette.surfaceContainer
                            Box(Modifier.weight(1f).heightIn(min = 50.dp)
                                .semantics {
                                    selected = active
                                    if (marked) contentDescription = "${date.monthValue} 月，有足迹"
                                }
                                .clickable(role = Role.Button) { choose(date) }
                                .padding(3.dp).clip(RoundedCornerShape(4.dp))
                                .background(face).drawBehind {
                                    drawCircle(cutout, 3.dp.toPx(), Offset(0f, center.y))
                                    drawCircle(cutout, 3.dp.toPx(), Offset(size.width, center.y))
                                    if (marked) drawCircle(ink, 2.dp.toPx(),
                                        Offset(center.x, size.height - 6.dp.toPx()))
                                }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center) {
                                Text("${date.monthValue} 月", fontSize = 16.sp, lineHeight = 24.sp,
                                    fontFamily = AlbumSerif, fontWeight = FontWeight.SemiBold, color = ink)
                            }
                        }
                    }
                }
                if (recorded.any { it.year == year }) {
                    Text("●  有足迹的月份", color = quiet, fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                }
            }
        },
        dismissButton = { TextButton(dismiss) { Text("取消") } },
        confirmButton = {
            Button({ choose(current) }, shape = RoundedCornerShape(5.dp)) {
                Text("回到本月", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold)
            }
        }
    )
}
