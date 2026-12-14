package cn.wuji.app

import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class BatchMoveDeviceTest {
    private fun withStore(test: Store.() -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "test-${UUID.randomUUID()}.db"
        try {
            Store(context, name).use(test)
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun onlyChangedPiecesGetANewMoment() = withStore {
        val camera = save(Item(name = "相机", place = "抽屉", note = "纪念"))
        val watch = save(Item(name = "手表"))
        val book = save(Item(name = "画册", place = "书架"))
        val bag = save(Item(name = "背包", place = "衣柜"))
        val selected = setOf(camera, watch, book)
        assertEquals(2, relocateActive(selected, "  书架  ", 20500))
        assertEquals(0, relocateActive(selected, "书架", 20501))

        val pieces = items().associateBy { it.id }
        assertTrue(selected.all { pieces.getValue(it).place == "书架" })
        assertEquals("纪念", pieces.getValue(camera).note)
        assertEquals("衣柜", pieces.getValue(bag).place)
        val move = moments(camera).single()
        assertEquals(20500L, move.day)
        assertTrue(move.text.contains("抽屉") && move.text.contains("书架"))
        assertTrue(moments(watch).single().text.contains("书架"))
        assertTrue(moments(book).isEmpty() && moments(bag).isEmpty())
    }

    @Test fun staleSelectionRollsBackEarlierUpdatesAndMoments() = withStore {
        val active = save(Item(name = "钢笔", place = "抽屉"))
        val archived = save(Item(name = "手表", archived = true, place = "书架"))
        val before = items()
        for (stale in listOf(archived, Long.MAX_VALUE)) {
            assertThrows(IllegalStateException::class.java) {
                relocateActive(linkedSetOf(active, stale), "书架", 20500)
            }
            assertEquals(before, items())
            assertTrue(moments(active).isEmpty() && moments(archived).isEmpty())
        }
    }

    @Test fun blankAndOversizedDestinationsCannotClearLocations() = withStore {
        val id = save(Item(name = "钢笔", place = "抽屉"))
        for (invalid in listOf("   ", "柜".repeat(121))) {
            assertThrows(IllegalArgumentException::class.java) {
                relocateActive(setOf(id), invalid, 20500)
            }
        }
        assertEquals("抽屉", items().single().place)
        assertTrue(moments(id).isEmpty())
    }
}
