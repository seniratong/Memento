package cn.wuji.app

import org.junit.Assert.*
import org.junit.Test

class AlbumTest {
    @Test fun frameNumbersStayUniqueInsideEachAlbum() {
        val demo = samples(20400)
        assertEquals("024", demo.first().frameNumber())
        assertEquals(demo.size, demo.map { it.frameNumber() }.distinct().size)
        assertEquals("001", Item(id=1).frameNumber())
        assertEquals("1219", Item(id=1219).frameNumber())
    }

    @Test fun coverKeepsChosenPieceUntilRemoved() {
        val pieces = listOf(Item(id=6),Item(id=5),Item(id=4))
        assertEquals(listOf(4L,6L,5L),albumOrder(pieces,4).map { it.id })
        assertEquals(pieces,albumOrder(pieces,7))
        assertTrue(albumOrder(emptyList(),1).isEmpty())
    }
}
