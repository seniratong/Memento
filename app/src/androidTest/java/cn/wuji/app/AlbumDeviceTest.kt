package cn.wuji.app

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class AlbumDeviceTest {
    @Test fun sampleNegativesAreIndependentAndNeverUsedForPersonalItems() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val camera = samples(20500).first()
        assertNull(samplePhoto(context, camera.copy(id = 1)))
        assertNull(samplePhoto(context, camera.copy(id = 0)))
        val preview = checkNotNull(samplePhoto(context, camera))
        assertTrue(preview.width > 300 && preview.width == preview.height)
        val card = renderCard(camera, 20500, true, context)
        assertFalse(preview.isRecycled)
        assertEquals(Bitmap.Config.ARGB_8888, card.config)
        assertEquals(1440, card.height)
        assertTrue(preview.sameAs(samplePhoto(context, camera)))
        assertFalse(preview.sameAs(samplePhoto(context, samples(20500)[1])))
        preview.recycle()
        card.recycle()
    }
}
