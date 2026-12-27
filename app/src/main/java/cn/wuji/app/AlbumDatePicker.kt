package cn.wuji.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.YearMonth

// Keep the preferred day separate so a trip through February doesn't lose the 31st.
internal fun albumDay(month: YearMonth, preferredDay: Int, today: LocalDate): LocalDate =
    month.atDay(minOf(preferredDay, month.lengthOfMonth())).coerceAtMost(today)

@Composable
internal fun YearStepper(year: Int, maxYear: Int, change: (Int) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton({ change(year - 1) }, enabled = year > 1, contentPadding = PaddingValues(4.dp)) {
            Text("上一年", fontFamily = AlbumSerif)
        }
        TextButton({ expanded = true }, Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
            Text("$year 年", color = palette.onSurface, fontFamily = AlbumSerif,
                fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp)
            Icon(Icons.Outlined.ArrowDropDown, "选择年份")
        }
        TextButton({ change(year + 1) }, enabled = year < maxYear, contentPadding = PaddingValues(4.dp)) {
            Text("下一年", fontFamily = AlbumSerif)
        }
    }
    if (expanded) {
        AlertDialog(onDismissRequest = { expanded = false }, containerColor = paper,
            shape = RoundedCornerShape(12.dp),
            title = { Text("选择年份", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold) },
            text = {
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.heightIn(max = 300.dp),
                    state = rememberLazyGridState((maxYear - year - 6).coerceAtLeast(0))) {
                    items(maxYear) { index ->
                        val option = maxYear - index
                        val active = year == option
                        Box(Modifier.heightIn(min = 48.dp).padding(2.dp).clip(RoundedCornerShape(5.dp))
                            .background(if (active) palette.primary else palette.surfaceContainer)
                            .selectable(active) {
                                change(option)
                                expanded = false
                            }, contentAlignment = Alignment.Center) {
                            Text(option.toString(), fontFamily = AlbumSerif, fontSize = 17.sp,
                                color = if (active) palette.onPrimary else palette.onSurface)
                        }
                    }
                }
            },
            confirmButton = { TextButton({ expanded = false }) { Text("取消") } })
    }
}

@Composable
internal fun AlbumDatePicker(initialDay: Long?, today: Long, dismiss: () -> Unit, confirm: (Long) -> Unit) {
    val now = LocalDate.ofEpochDay(today)
    val initial = LocalDate.ofEpochDay(initialDay ?: today).coerceIn(LocalDate.of(1, 1, 1), now)
    var month by rememberSaveable { mutableStateOf(YearMonth.from(initial)) }
    var preferredDay by rememberSaveable { mutableIntStateOf(initial.dayOfMonth) }
    val selected = albumDay(month, preferredDay, now)
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.safeDrawingPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 392.dp).fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = paper) {
            Column(Modifier.fiber(.25f).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    YearStepper(month.year, now.year) { year ->
                        month = month.withYear(year).coerceAtMost(YearMonth.from(now))
                    }
                    HorizontalDivider(color = palette.outline.copy(alpha = .5f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        JournalArrow(false, "上个月", month > YearMonth.of(1, 1)) { month = month.minusMonths(1) }
                        Text("${month.monthValue} 月", fontFamily = AlbumSerif,
                            fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        JournalArrow(true, "下个月", month < YearMonth.from(now)) { month = month.plusMonths(1) }
                    }
                    Row(Modifier.padding(vertical = 6.dp)) {
                        "一二三四五六日".forEach {
                            Text(it.toString(), Modifier.weight(1f), color = quiet,
                                fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                    val offset = month.atDay(1).dayOfWeek.value - 1
                    val weeks = (offset + month.lengthOfMonth() + 6) / 7
                    repeat(weeks) { week ->
                        Row {
                            repeat(7) { weekday ->
                                val day = week * 7 + weekday - offset + 1
                                val cell = Modifier.weight(1f).heightIn(min = 48.dp)
                                if (month.isValidDay(day)) {
                                    val date = month.atDay(day)
                                    DayCell(cell, date, selected, now) { preferredDay = day }
                                } else Spacer(cell)
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.outline.copy(alpha = .5f))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton({
                        month = YearMonth.from(now)
                        preferredDay = now.dayOfMonth
                    }) { Text("今天") }
                    Spacer(Modifier.weight(1f))
                    TextButton(dismiss) { Text("取消") }
                    Button({ confirm(selected.toEpochDay()) }, shape = RoundedCornerShape(5.dp)) {
                        Text("确定", fontFamily = AlbumSerif, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(modifier: Modifier, date: LocalDate, selected: LocalDate, today: LocalDate, pick: () -> Unit) {
    val active = date == selected
    val ink = when {
        active -> palette.onPrimary
        date > today -> palette.onSurface.copy(alpha = .32f)
        date == today -> palette.primary
        else -> palette.onSurface
    }
    val marker = when {
        active -> Modifier.background(palette.primary, CircleShape)
        date == today -> Modifier.border(1.dp, palette.primary, CircleShape)
        else -> Modifier
    }
    Box(modifier.semantics {
        contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }.selectable(active, enabled = date <= today, onClick = pick), contentAlignment = Alignment.Center) {
        Box(Modifier.sizeIn(minWidth = 38.dp, minHeight = 38.dp).then(marker),
            contentAlignment = Alignment.Center) {
            Text(date.dayOfMonth.toString(), fontFamily = AlbumSerif, fontSize = 17.sp,
                color = ink, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
