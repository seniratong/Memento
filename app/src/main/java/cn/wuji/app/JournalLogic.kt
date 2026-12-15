package cn.wuji.app

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

internal fun journalMonths(
    items: List<Item>, days: List<Long>, zone: ZoneId = ZoneId.systemDefault()
) = buildSet {
    for (day in days) add(YearMonth.from(LocalDate.ofEpochDay(day)))
    for (item in items) {
        if (item.id <= 0) continue
        val created = YearMonth.from(Instant.ofEpochMilli(item.created).atZone(zone))
        if (created.year in 1..9999) add(created)
        item.bought?.let { add(YearMonth.from(LocalDate.ofEpochDay(it))) }
    }
}

internal fun closestMonth(month: YearMonth, recorded: Set<YearMonth>): YearMonth? =
    recorded.minWithOrNull(compareBy<YearMonth> { abs(ChronoUnit.MONTHS.between(month, it)) }.thenBy { it })

internal data class JournalEntry(
    val day: Long,
    val item: Item,
    val title: String,
    val momentId: Long? = null
)

internal fun journalEntries(
    month: YearMonth,
    items: List<Item>,
    moments: List<Moment>,
    zone: ZoneId = ZoneId.systemDefault()
): List<JournalEntry> {
    val days = month.atDay(1).toEpochDay()..month.atEndOfMonth().toEpochDay()
    val byId = items.associateBy { it.id }
    val entries = mutableListOf<JournalEntry>()
    for (moment in moments) {
        if (moment.day !in days) continue
        val piece = byId[moment.itemId] ?: continue
        entries.add(JournalEntry(moment.day, piece, moment.text, moment.id))
    }
    // Only the curated moments belong to the preview. Sample creation timestamps are synthetic.
    for (piece in items) {
        if (piece.id < 0) continue
        val created = Instant.ofEpochMilli(piece.created).atZone(zone).toLocalDate().toEpochDay()
        if (created in days) entries.add(JournalEntry(created, piece, "收录${piece.name}"))
        val bought = piece.bought
        if (bought != null && bought in days) entries.add(JournalEntry(bought, piece, "购入${piece.name}"))
    }
    return entries.sortedWith(compareByDescending<JournalEntry> { it.day }.thenByDescending { it.momentId })
}
