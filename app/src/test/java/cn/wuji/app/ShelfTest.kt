package cn.wuji.app

import org.junit.Assert.*
import org.junit.Test

class ShelfTest {
    @Test fun shelvesGroupAndFilterWithoutDuplicatingUnplacedItems() {
        val items = listOf(Item(1,"书本",place="床头"),Item(2,"钥匙",place="Desk"),
            Item(3,"手记",place="床头"),Item(4,"充电器"),Item(5,"鞋",place="Desk",archived=true))
        val groups = shelves(items)
        assertEquals(listOf("床头","Desk",""),groups.map { it.place })
        assertEquals(listOf(1L,3L),groups.first().pieces.map { it.id })
        assertTrue(groups[1].matches("desk"))
        assertTrue(groups.first().matches("手记"))
        assertTrue(groups.last().matches("未设置"))
        assertFalse(groups.last().matches("床头"))
    }

    @Test fun englishNamesMatchTheirIllustrationsWithoutMatchingSubstrings() {
        assertEquals("出行",suggestedCategory("Wallet"))
        assertEquals("家居",suggestedCategory("Brass keys"))
        assertEquals("数码",suggestedCategory("Walkman"))
        assertNull(suggestedCategory("monkeys"))
    }

    @Test fun templatesPickTheRightIllustrationAndCategory() {
        val kinds = mapOf("钥匙" to "keys","皮钱包" to "wallet","搪瓷杯" to "mug","磁带随身听" to "cassette")
        for ((name,kind) in kinds) {
            assertEquals(kind,Item(name=name).objectKind())
            assertNotNull(suggestedCategory(name))
        }
        assertEquals("box",Item(name="keyboard").objectKind())
        assertEquals("box",Item(name="杯架").objectKind())
    }
}
