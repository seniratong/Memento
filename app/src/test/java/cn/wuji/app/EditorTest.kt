package cn.wuji.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorTest {
    @Test fun templatesAndCompoundNamesMatchTheirPreview() {
        samples(20500).forEach { assertEquals(it.name, it.category, suggestedCategory(it.name)) }
        assertEquals("box", Item(name = "书桌").objectKind())
        assertEquals("box", Item(name = "鞋柜").objectKind())
        assertEquals("bag", Item(name = "相机包").objectKind())
    }

    @Test fun nameSuggestionsRespectCompoundWords() {
        assertEquals("家居", suggestedCategory("宿舍衣柜"))
        assertEquals("家居", suggestedCategory("木质鞋柜"))
        assertEquals("出行", suggestedCategory("黑色电脑包"))
        assertEquals("穿搭", suggestedCategory("充电保暖外套"))
        assertEquals("数码", suggestedCategory("AirPods Pro"))
        assertEquals("数码", suggestedCategory("Sony Camera"))
        assertNull(suggestedCategory("clamp"))
        assertNull(suggestedCategory("我的纪念品"))
    }

    @Test fun placesExcludeRetiredItemsAndBlankValues() {
        val items = listOf(
            Item(place = "宿舍"), Item(place = " 书桌 "), Item(place = "书桌"),
            Item(place = "旧家", archived = true), Item(place = " ")
        )
        assertEquals(listOf("书桌", "宿舍"), commonPlaces(items))
    }

    @Test fun receiptAmountsUseTheSameValidationAsTheStore() {
        assertEquals(129900L, parseCents(cleanPrice("￥1,299.00")))
        assertEquals(1050L, parseCents(cleanPrice("１０．５０元")))
        assertNull(parseCents(cleanPrice("105.004")))
        assertNull(parseCents(cleanPrice("-3")))
    }
}
