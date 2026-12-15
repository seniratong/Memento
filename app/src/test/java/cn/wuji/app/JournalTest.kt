package cn.wuji.app

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalTest {
    private val february = YearMonth.of(2024, 2)
    private val zone = ZoneId.of("Asia/Shanghai")
    private val leapDay = february.atEndOfMonth().toEpochDay()

    @Test fun markedMonthsUseTheSameDatesAsTimelineAndSkipDemoItems() {
        val watch = Item(id = 7, name = "腕表", bought = leapDay, archived = true,
            created = Instant.parse("2024-02-29T16:00:00Z").toEpochMilli())
        val months = journalMonths(listOf(watch, Item(id = -1, created = 0L)),
            listOf(leapDay - 40, leapDay - 40, leapDay), zone)
        assertEquals(setOf(february.minusMonths(1), february, february.plusMonths(1)), months)
    }

    @Test fun closestMonthPrefersAnEarlierTieAcrossYears() {
        val january = YearMonth.of(2025, 1)
        val dates = setOf(january.plusMonths(1), january.minusMonths(1), january.minusMonths(12))
        assertEquals(january.minusMonths(1), closestMonth(january, dates))
        assertEquals(january.plusMonths(1), closestMonth(january.plusMonths(2), dates))
        assertEquals(null, closestMonth(january, emptySet()))
    }

    @Test fun collectionUsesLocalDayAndPurchaseKeepsItsCalendarDay() {
        val item = Item(id = 18, name = "胶片", bought = leapDay,
            created = Instant.parse("2024-02-29T16:00:00Z").toEpochMilli())
        fun month(offset: Long) = journalEntries(february.plusMonths(offset), listOf(item), emptyList(), zone)
        assertEquals("购入胶片", month(0).single().title)
        assertEquals("收录胶片", month(1).single().title)
        assertEquals(leapDay + 1, month(1).single().day)
        assertTrue(month(-1).isEmpty())
    }

    @Test fun archivedPiecesKeepTheirHistoryAndSameDayEventsResolveById() {
        val watch = Item(id = 7, name = "腕表", bought = leapDay - 1, archived = true, created = 0L)
        val other = watch.copy(id = 8, bought = null, archived = false)
        val moments = listOf(
            Moment(1, 7, leapDay, "换电池"),
            Moment(2, 8, leapDay, "换表带"),
            Moment(3, 11, leapDay, "已删除物品的记录")
        )
        val entries = journalEntries(february, listOf(watch, other), moments, zone)
        assertEquals(listOf("换表带", "换电池", "购入腕表"), entries.map { it.title })
        assertEquals(listOf(other, watch, watch), entries.map { it.item })
    }
}
