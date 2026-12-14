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
