package cn.wuji.app

import org.junit.Assert.*
import org.junit.Test

class CollectionTest {
    private val inventory = listOf(
        Item(1, "AirPods", "数码", 10000, 200, place="书桌", note="蓝色外壳"),
        Item(2, "旧耳机", "数码", 50000, 180, place="书桌", archived=true),
        Item(3, "铅笔", "文娱", place="书桌"),
        Item(4, "台灯", "家居", 0, 170, place="卧室"),
        Item(5, "耳机盒", "数码", 17000)
    )

    @Test fun findByMultipleFieldsAndIgnoreCase() {
        val found = inventory.findPieces(query="  蓝色　pods 书桌 ")
        assertEquals(listOf(1L),found.map { it.id })
    }

    @Test fun exactLocationKeepsUnplacedDistinctFromAll() {
        assertEquals(4, inventory.findPieces().size)
        assertEquals(5L, inventory.findPieces(place="").single().id)
        assertEquals(1L, inventory.findPieces(category="数码",place="书桌").single().id)
        assertEquals(2L, inventory.findPieces(archive=true,place="书桌").single().id)
    }

    @Test fun sortingKeepsUnknownLast() {
        assertEquals(listOf(5L,1L,4L,3L), inventory.findPieces(sort=PieceOrder.Price).map {it.id})
        assertEquals(listOf(4L,1L,3L,5L), inventory.findPieces(sort=PieceOrder.Oldest).map {it.id})
    }
}
