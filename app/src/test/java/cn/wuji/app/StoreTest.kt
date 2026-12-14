package cn.wuji.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class StoreTest {
    @Test fun exactCentsIncludingFreeItems() {
        assertEquals(0L, parseCents("0"))
        assertEquals(1L, parseCents(" 0.01 "))
        assertEquals(80L, parseCents(".8"))
        assertEquals(199900L, parseCents("1999"))
        assertEquals(199920L, parseCents("1999.2"))
        assertEquals(999999999999L, parseCents("9999999999.99"))
    }

    @Test fun noSilentRoundingOrOverflow() {
        listOf("", " ", ".", "-1", "0.001", "1.2.3", "+123", "一元", "1e3", "NaN",
            "10000000000", "9".repeat(250)).forEach { assertNull(it, parseCents(it)) }
    }

    @Test fun amountLabelsDoNotLosePrecision() {
        assertEquals("0", money(0))
        assertEquals("0.01", money(1))
        assertEquals("1,999.2", money(199920))
        assertEquals("9,999,999,999.99", money(999999999999))
    }

    @Test fun dateAndPriceReallyAreOptional() {
        assertNull(Item().heldDays(10))
        assertNull(Item(bought = 10).dailyCents(10))
        assertNull(Item(cents = 50).dailyCents(10))
        assertNull(Item(bought = 11, cents = 50).dailyCents(10))
        assertEquals(0L, Item(bought = 10, cents = 0).dailyCents(10))
    }

    @Test fun holdingPeriodIncludesFirstDayAndLeapDay() {
        val start = LocalDate.of(2024, 2, 28)
        val item = Item(bought = start.toEpochDay(), cents = 5)
        assertEquals(1L, item.heldDays(start.toEpochDay()))
        assertEquals(3L, item.heldDays(LocalDate.of(2024, 3, 1).toEpochDay()))
        assertEquals(5L, item.dailyCents(start.toEpochDay()))
        assertEquals(3L, item.dailyCents(start.plusDays(1).toEpochDay()))
        assertEquals(2L, item.dailyCents(start.plusDays(2).toEpochDay()))
    }

    @Test fun backupLimitIsPerEntryAndCountsUncompressedBytes() {
        val bytes = ByteArrayOutputStream()
        val block = ByteArray(16_384)
        ZipOutputStream(bytes).use { zip ->
            for (i in 1..2) {
                zip.putNextEntry(ZipEntry(i.toString()))
                zip.write(block)
                zip.closeEntry()
            }
        }
        ZipInputStream(bytes.toByteArray().inputStream()).use { zip ->
            assertEquals("1", zip.nextEntry.name)
            assertArrayEquals(block, zip.readLimited(block.size))
            assertEquals("2", zip.nextEntry.name)
            assertThrows(IllegalArgumentException::class.java) { zip.readLimited(block.size - 1) }
        }
    }
}
