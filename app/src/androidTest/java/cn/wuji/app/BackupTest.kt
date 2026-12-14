package cn.wuji.app

import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class BackupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun discardedDraftCannotRemoveASavedPhoto() {
        val db = "test-${UUID.randomUUID()}.db"
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val saved = File.createTempFile("test-", ".jpg", dir)
        val draft = File.createTempFile("test-", ".jpg", dir)
        try {
            Store(context, db).use { store ->
                store.save(Item(name = "照片", photo = saved.absolutePath))
                store.discardUnused(saved.absolutePath)
                store.discardUnused(draft.absolutePath)
                assertTrue(saved.exists())
                assertFalse(draft.exists())
            }
        } finally {
            saved.delete()
            draft.delete()
            context.deleteDatabase(db)
        }
    }

    @Test fun bothCardStylesRenderAllIllustrationsWithoutPrivateDetails() {
        val all = samples(20500) + listOf("钥匙","搪瓷杯","皮钱包","其他物件").map { Item(name=it) }
        assertEquals(14, all.map { it.objectKind() }.distinct().count())
        for (piece in all) {
            val day = renderCard(piece, 20500)
            val night = renderCard(piece, 20500, true)
            assertEquals(1080, day.width)
            assertEquals(1440, night.height)
            assertNotEquals(day.getPixel(0,0), night.getPixel(0,0))
            val altered = renderCard(piece.copy(place="另一个位置",note="个人备注",cents=420),20500,true)
            assertTrue(night.sameAs(altered))
            day.recycle()
            night.recycle()
            altered.recycle()
        }
    }

    @Test fun movesAreAtomicAndPreserveTheTimeline() {
        val db = "test-${UUID.randomUUID()}.db"
        try {
            Store(context, db).use { store ->
                val id = store.save(Item(name="手表",place="抽屉"))
                val original = store.items().single()
                store.relocate(original,"  衣柜  ",20450)
                val moved = store.items().single()
                assertEquals("衣柜",moved.place)
                store.relocate(moved,"衣柜",20450)
                val move = store.moments(id).single()
                assertTrue(move.text.contains("衣柜") && move.text.contains("抽屉"))
                assertTrue(runCatching { store.relocate(moved,"阳台",Long.MAX_VALUE) }.isFailure)
                assertEquals(moved,store.items().single())
                assertEquals(listOf(move),store.moments(id))
            }
        } finally { context.deleteDatabase(db) }
    }

    @Test fun roundTripWithPhotoTimelineAndLocalEdits() {
        val db = "test-${UUID.randomUUID()}.db"
        val dir = File(context.filesDir,"photos").apply { mkdirs() }
        val photo = File.createTempFile("test-", ".jpg",dir)
        val bitmap = Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888)
        photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG,90,it) }
        val bytes = photo.readBytes()
        try {
            val data = ByteArrayOutputStream()
            Store(context, db).use { store ->
                val id = store.save(Item(name="相机",cents=119900,photo=photo.absolutePath,accent=-432101,archived=true))
                store.addMoment(Moment(itemId=id,day=20500,text="换镜头"))
                store.save(Item(name="只有名称"))
                store.exportTo(data)
                store.items().forEach { store.remove(it.id) }
                assertTrue(store.moments(id).isEmpty())
                assertFalse(photo.exists())
            }
            Store(context, db).use { store ->
                val backup = data.toByteArray()
                val count = runCatching { store.importFrom(backup.copyOf(backup.size/2).inputStream()) }
                assertTrue(count.isFailure)
                assertTrue(store.items().isEmpty())
                assertEquals(2,store.importFrom(backup.inputStream()))
                val item = store.items().first { it.archived }
                assertEquals(119900L,item.cents)
                assertEquals(-432101,item.accent)
                assertArrayEquals(bytes,File(item.photo!!).readBytes())
                store.save(item.copy(name="改过的名字"))
                assertEquals(0,store.importFrom(backup.inputStream()))
                assertEquals("改过的名字",store.items().first { it.archived }.name)
                assertEquals("换镜头",store.moments(item.id).single().text)
                store.items().forEach { store.remove(it.id) }
            }
        } finally {
            photo.delete()
            context.deleteDatabase(db)
        }
    }

    @Test fun backupWithoutMoments() {
        val db = "test-${UUID.randomUUID()}.db"
        try {
            Store(context,db).use { store ->
                val stream = ByteArrayOutputStream()
                store.save(Item(name="入门物品"))
                store.exportTo(stream)
                assertEquals(0,store.importFrom(stream.toByteArray().inputStream()))
                assertNull(store.items().single().cents)
            }
        } finally { context.deleteDatabase(db) }
    }
}
