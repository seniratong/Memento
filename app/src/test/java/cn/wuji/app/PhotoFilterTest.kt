package cn.wuji.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PhotoFilterTest {
    private val items = listOf(
        Item(1, "胶片相机", "数码", 100L, photo = "camera.jpg", place = "书房"),
        Item(2, "旧相机", "数码", 200L, place = "书房"),
        Item(3, "相机包", "出行", place = "衣柜"),
        Item(4, "即拍相机", "数码", 300L, photo = "instant.jpg", place = "书房"),
        Item(5, "拍立得", "数码", place = "书房", archived = true)
    )

    @Test fun photoFilterPreservesSearchAndSortOrder() {
        val results = items.findPieces("相机", "数码", "书房", sort = PieceOrder.Price)
        assertSame(results, PhotoFilter.All.applyTo(results))
        assertEquals(listOf(4L, 1L), PhotoFilter.WithPhoto.applyTo(results).map { it.id })
        assertEquals(listOf(2L), PhotoFilter.WithoutPhoto.applyTo(results).map { it.id })
    }

    @Test fun missingPhotoFilterRespectsArchiveAndEmptyPaths() {
        val archived = items.findPieces(archive = true)
        assertEquals(archived, PhotoFilter.WithoutPhoto.applyTo(archived))
        assertEquals(emptyList<Item>(), PhotoFilter.WithPhoto.applyTo(archived))
        val blank = listOf(Item(photo = " "))
        assertEquals(blank, PhotoFilter.WithoutPhoto.applyTo(blank))
    }
}
