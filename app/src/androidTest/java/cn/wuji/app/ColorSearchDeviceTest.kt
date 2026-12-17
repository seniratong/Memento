package cn.wuji.app

import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ColorSearchDeviceTest {
    @Test fun groupsPhotoColorsAndIgnoresMissingPhotos() {
        fun item(color: Int) = Item(photo = "photo.jpg", accent = color)
        assertEquals("红", photoColorGroup(item(Color.RED)))
        assertEquals("绿", photoColorGroup(item(Color.GREEN)))
        assertEquals("蓝", photoColorGroup(item(Color.BLUE)))
        assertEquals("浅色", photoColorGroup(item(Color.WHITE)))
        assertEquals("深色", photoColorGroup(item(Color.BLACK)))
        assertNull(photoColorGroup(Item(accent = Color.RED)))
        assertNull(photoColorGroup(Item(photo = "photo.jpg")))
    }
}
