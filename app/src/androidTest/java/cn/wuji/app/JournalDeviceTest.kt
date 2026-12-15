package cn.wuji.app

import androidx.test.platform.app.InstrumentationRegistry
import java.time.YearMonth
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalDeviceTest {
    @Test fun monthIncludesBothEndpointsAndMovesWithoutLeakingAdjacentMonths() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = "journal-test-${UUID.randomUUID()}.db"
        val month = YearMonth.of(2024, 12)
        val start = month.atDay(1).toEpochDay()
        val end = month.atEndOfMonth().toEpochDay()
        try {
            Store(context, database).use { store ->
                val camera = store.save(Item(name = "相机", place = "书桌"))
                val watch = store.save(Item(name = "腕表", archived = true))
                store.addMoment(Moment(itemId = camera, day = start - 1, text = "上月"))
                store.addMoment(Moment(itemId = watch, day = start, text = "更换表带"))
                store.relocate(store.items().first { it.id == camera }, "展示柜", end)
                store.addMoment(Moment(itemId = camera, day = end + 1, text = "次年"))
                val moments = store.monthMoments(month).sortedBy { it.day }
                assertEquals(setOf(start - 1, start, end, end + 1), store.recordedDays().toSet())
                assertEquals(listOf(watch, camera), moments.map { it.itemId })
                assertEquals(listOf("更换表带", "从「书桌」移到「展示柜」"), moments.map { it.text })
                store.remove(camera)
                assertEquals(listOf(start), store.recordedDays())
                assertEquals(listOf(moments.first()), store.monthMoments(month))
            }
        } finally {
            context.deleteDatabase(database)
        }
    }
}
