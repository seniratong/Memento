package cn.wuji.app

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumDateTest {
    private val today = LocalDate.of(2026, 5, 9)

    @Test fun leapDayReturnsWhenNavigatingBack() {
        val leap = YearMonth.of(2024, 2)
        assertEquals(LocalDate.of(2025, 2, 28), albumDay(leap.plusYears(1), 29, today))
        assertEquals(LocalDate.of(2024, 2, 29), albumDay(leap, 29, today))
    }

    @Test fun monthEndClampsWithoutLosingThePreferredDay() {
        val march = YearMonth.of(2025, 3)
        assertEquals(30, albumDay(march.plusMonths(1), 31, today).dayOfMonth)
        assertEquals(31, albumDay(march.plusMonths(2), 31, today).dayOfMonth)
    }

    @Test fun returningToCurrentYearStopsAtToday() {
        assertEquals(today, albumDay(YearMonth.of(2026, 12), 3, today))
        assertEquals(today, albumDay(YearMonth.of(2026, 5), 31, today))
    }

    @Test fun yearChangePreservesValidMonthAndDay() {
        assertEquals(LocalDate.of(1998, 11, 10), albumDay(YearMonth.of(1998, 11), 10, today))
    }
}
