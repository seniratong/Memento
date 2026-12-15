package cn.wuji.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

val categories = listOf("数码", "家居", "穿搭", "出行", "文娱", "其他", "未分类")

data class Item(
    val id: Long = 0,
    val name: String = "",
    val category: String = "未分类",
    val cents: Long? = null,
    val bought: Long? = null,
    val photo: String? = null,
    val note: String = "",
    val place: String = "",
    val created: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
    val accent: Int? = null
)

data class Moment(val id: Long = 0, val itemId: Long, val day: Long, val text: String)

private val pricePattern = Regex("""(?:[0-9]{1,10}(?:\.[0-9]{0,2})?|\.[0-9]{1,2})""")
fun parseCents(input: String): Long? = input.trim().takeIf(pricePattern::matches)
    ?.toBigDecimal()?.movePointRight(2)?.longValueExact()

fun money(cents: Long): String = NumberFormat.getNumberInstance(Locale.US)
    .format(BigDecimal.valueOf(cents, 2))

fun Item.heldDays(today: Long): Long? = bought?.takeIf { it <= today }?.let { today - it + 1 }

fun Item.dailyCents(today: Long): Long? {
    val days = heldDays(today) ?: return null
    return cents?.let { (it + days / 2) / days }
}

private val validDays = LocalDate.of(1, 1, 1).toEpochDay()..LocalDate.of(9999, 12, 31).toEpochDay()
private const val MAX_PHOTO = 8 * 1024 * 1024
private const val MAX_RECORD = 2 * 1024 * 1024
private const val MAX_UNPACKED = 512L * 1024 * 1024
private const val MAX_ITEMS = 10_000
private const val FORMAT = """{"format":"wuji","version":1}"""
private fun randomKey() = UUID.randomUUID().toString()

private fun Item.validate() {
    require(name.isNotBlank() && name.length <= 120 && category in categories)
    require(place.length <= 120 && note.length <= 4000)
    require(bought == null || bought in validDays)
    require(cents == null || cents in 0..999_999_999_999L)
    require(created in 0L..253_402_300_799_999L)
}

private fun Moment.validate() {
    require(day in validDays && text.isNotBlank() && text.length <= 4000)
}

// IDs are local to the phone. The separate immutable keys survive backup and restore.
class Store(context: Context, dbName: String = "wuji.db") :
    SQLiteOpenHelper(context.applicationContext, dbName, null, 1) {
    private val photos = File(context.filesDir, "photos")

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE items (
            id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL UNIQUE,
            name TEXT NOT NULL, category TEXT NOT NULL, cents INTEGER, bought INTEGER,
            photo TEXT, note TEXT NOT NULL, place TEXT NOT NULL, created INTEGER NOT NULL,
            archived INTEGER NOT NULL, accent INTEGER
        )""")
        db.execSQL("""CREATE TABLE moments (
            id INTEGER PRIMARY KEY AUTOINCREMENT, uuid TEXT NOT NULL UNIQUE,
            itemId INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE,
            day INTEGER NOT NULL, body TEXT NOT NULL
        )""")
        db.execSQL("CREATE INDEX moments_by_item ON moments(itemId, day, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("不支持的数据库版本 $oldVersion")
    }

    private fun allItems() = readableDatabase.rawQuery(
        """SELECT id,name,category,cents,bought,photo,note,place,created,archived,accent,uuid
           FROM items ORDER BY created DESC, id DESC""", null
    )

    private fun Cursor.item() = Item(
        id = getLong(0), name = getString(1), category = getString(2),
        cents = if (isNull(3)) null else getLong(3),
        bought = if (isNull(4)) null else getLong(4),
        photo = getString(5), note = getString(6), place = getString(7),
        created = getLong(8), archived = getInt(9) != 0,
        accent = if (isNull(10)) null else getInt(10)
    )

    fun items(): List<Item> = allItems().use { rows ->
        buildList { while (rows.moveToNext()) add(rows.item()) }
    }

    private fun allMoments(id: Long) = readableDatabase.rawQuery(
        "SELECT id,day,body,uuid FROM moments WHERE itemId=? ORDER BY day DESC,id DESC",
        arrayOf(id.toString())
    )

    fun moments(id: Long): List<Moment> = allMoments(id).use { rows ->
        buildList {
            while (rows.moveToNext()) add(Moment(rows.getLong(0), id, rows.getLong(1), rows.getString(2)))
        }
    }

    internal fun recordedDays(): List<Long> = readableDatabase.rawQuery(
        "SELECT DISTINCT day FROM moments", null
    ).use { rows -> buildList { while (rows.moveToNext()) add(rows.getLong(0)) } }

    fun monthMoments(month: YearMonth): List<Moment> = readableDatabase.rawQuery(
        "SELECT id,itemId,day,body FROM moments WHERE day BETWEEN ? AND ?",
        arrayOf(month.atDay(1).toEpochDay().toString(), month.atEndOfMonth().toEpochDay().toString())
    ).use { rows ->
        buildList {
            while (rows.moveToNext()) {
                add(Moment(rows.getLong(0), rows.getLong(1), rows.getLong(2), rows.getString(3)))
            }
        }
    }

    private fun photoOf(id: Long): String? = readableDatabase.rawQuery(
        "SELECT photo FROM items WHERE id=?", arrayOf(id.toString())
    ).use { if (it.moveToFirst()) it.getString(0) else null }

    @Synchronized
    internal fun discardUnused(path: String?) {
        val file = path?.let(::File) ?: return
        if (file.parentFile != photos) return
        val used = readableDatabase.rawQuery(
            "SELECT 1 FROM items WHERE photo=? LIMIT 1", arrayOf(path)
        ).use { it.moveToFirst() }
        if (!used) file.delete()
    }

    @Synchronized
    fun remove(id: Long) {
        val old = photoOf(id)
        writableDatabase.delete("items", "id=?", arrayOf(id.toString()))
        discardUnused(old)
    }

    @Synchronized
    fun save(item: Item): Long {
        val old = if (item.id == 0L) null else photoOf(item.id)
        val id = if (item.id == 0L) writeItem(item) else {
            val db = writableDatabase
            db.beginTransaction()
            try {
                recordMove(item.id, item.place.trim(), LocalDate.now().toEpochDay())
                writeItem(item).also { db.setTransactionSuccessful() }
            } finally {
                db.endTransaction()
            }
        }
        if (old != item.photo) discardUnused(old)
        return id
    }

    @Synchronized
    fun relocate(item: Item, place: String, today: Long) {
        moveItems(setOf(item.id), place.trim(), today, activeOnly = false)
    }

    @Synchronized
    fun relocateActive(ids: Set<Long>, place: String, today: Long): Int {
        require(ids.isNotEmpty() && place.isNotBlank())
        return moveItems(ids, place.trim(), today, activeOnly = true)
    }

    private fun moveItems(ids: Set<Long>, destination: String, today: Long, activeOnly: Boolean): Int {
        require(destination.length <= 120)
        val db = writableDatabase
        val values = ContentValues().apply { put("place", destination) }
        db.beginTransaction()
        try {
            var moved = 0
            for (id in ids) {
                if (!recordMove(id, destination, today, activeOnly)) continue
                check(db.update("items", values, "id=?", arrayOf(id.toString())) == 1)
                moved++
            }
            db.setTransactionSuccessful()
            return moved
        } finally {
            db.endTransaction()
        }
    }

    private fun recordMove(id: Long, destination: String, day: Long, activeOnly: Boolean = false): Boolean {
        val previous = readableDatabase.rawQuery(
            "SELECT place,archived FROM items WHERE id=?", arrayOf(id.toString())
        ).use {
            check(it.moveToFirst() && (!activeOnly || it.getInt(1) == 0))
            it.getString(0)
        }
        if (previous == destination) return false
        val description = when {
            destination.isEmpty() -> "清除存放位置 · $previous"
            previous.isEmpty() -> "放在「$destination」"
            else -> "从「$previous」移到「$destination」"
        }
        writeMoment(Moment(itemId = id, day = day, text = description), randomKey())
        return true
    }

    private fun writeItem(item: Item, key: String = randomKey()): Long {
        item.validate()
        val values = ContentValues().apply {
            put("name", item.name.trim())
            put("category", item.category)
            put("cents", item.cents)
            put("bought", item.bought)
            put("photo", item.photo)
            put("note", item.note)
            put("place", item.place)
            put("created", item.created)
            put("archived", item.archived)
            put("accent", item.accent)
        }
        if (item.id == 0L) {
            values.put("uuid", key)
            return writableDatabase.insertOrThrow("items", null, values)
        }
        check(writableDatabase.update("items", values, "id=?", arrayOf(item.id.toString())) == 1)
        return item.id
    }

    @Synchronized
    fun addMoment(moment: Moment) {
        writeMoment(moment, randomKey())
    }

    private fun writeMoment(moment: Moment, key: String) {
        moment.validate()
        writableDatabase.insertOrThrow("moments", null, ContentValues().apply {
            put("uuid", key)
            put("itemId", moment.itemId)
            put("day", moment.day)
            put("body", moment.text.trim())
        })
    }

    @Synchronized
    fun removeMoment(id: Long) {
        writableDatabase.delete("moments", "id=?", arrayOf(id.toString()))
    }

    // Process one item at a time, so a large photo collection is never loaded into memory.
    @Synchronized
    fun exportTo(output: OutputStream) {
        ZipOutputStream(output.buffered()).use { zip ->
            var total = 0L
            fun entry(path: String, bytes: ByteArray) {
                total += bytes.size
                require(total <= MAX_UNPACKED)
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
            entry("manifest.json", FORMAT.toByteArray())
            allItems().use { rows ->
                require(rows.count <= MAX_ITEMS)
                while (rows.moveToNext()) {
                    val item = rows.item()
                    val index = rows.position
                    val photo = item.photo?.let(::File)
                    val json = record(item, rows.getString(11)).toString().toByteArray()
                    require(json.size <= MAX_RECORD)
                    entry("$index/item.json", json)
                    if (photo != null) {
                        require(photo.canonicalFile.parentFile == photos.canonicalFile)
                        entry("$index/photo", photo.inputStream().use { it.readLimited(MAX_PHOTO) })
                    }
                }
                // Reject interrupted backups even when they stop exactly at an entry boundary.
                entry("count", rows.count.toString().toByteArray())
            }
        }
    }

    private fun record(item: Item, key: String): JSONObject {
        val timeline = JSONArray()
        allMoments(item.id).use { rows ->
            rows.moveToLast()
            while (!rows.isBeforeFirst) {
                timeline.put(JSONObject().apply {
                    put("uuid", rows.getString(3))
                    put("day", rows.getLong(1))
                    put("text", rows.getString(2))
                })
                rows.moveToPrevious()
            }
        }
        return JSONObject().apply {
            put("uuid", key)
            put("name", item.name)
            put("category", item.category)
            put("cents", item.cents)
            put("bought", item.bought)
            put("photo", item.photo != null)
            put("note", item.note)
            put("place", item.place)
            put("created", item.created)
            put("archived", item.archived)
            put("accent", item.accent)
            put("moments", timeline)
        }
    }

    // Keep local edits. A newer backup may have new moments for an already restored item.
    @Synchronized
    fun importFrom(input: InputStream): Int {
        val createdFiles = mutableListOf<File>()
        val db = writableDatabase
        var committed = false
        try {
            db.beginTransaction()
            val count = try {
                val inserted = ZipInputStream(input.buffered()).use { restore(it, createdFiles) }
                db.setTransactionSuccessful()
                inserted
            } finally {
                db.endTransaction()
            }
            committed = true
            return count
        } finally {
            if (!committed) createdFiles.forEach { it.delete() }
        }
    }

    private fun restore(zip: ZipInputStream, createdFiles: MutableList<File>): Int {
        var total = 0L
        fun readEntry(limit: Int): ByteArray = zip.readLimited(limit).also {
            total += it.size
            require(total <= MAX_UNPACKED)
        }
        require(zip.nextEntry?.name == "manifest.json" && readEntry(128).decodeToString() == FORMAT)
        var index = 0
        var added = 0
        val seen = hashSetOf<String>()
        while (true) {
            val path = zip.nextEntry?.name
            if (path == "count") {
                require(readEntry(10).decodeToString() == index.toString() && zip.nextEntry == null)
                return added
            }
            require(index < MAX_ITEMS && path == "$index/item.json")
            val data = JSONObject(readEntry(MAX_RECORD).decodeToString(throwOnInvalidSequence = true))
            val key = data.key()
            require(seen.add(key))
            val item = data.toItem().also { it.validate() }
            val existing = find("items", key)
            val photo = if (data.get("photo") as Boolean) {
                require(zip.nextEntry?.name == "$index/photo")
                val bytes = readEntry(MAX_PHOTO)
                if (existing == null) {
                    val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
                    require(size.outWidth in 1..4096 && size.outHeight in 1..4096)
                    photos.mkdirs()
                    // Never turn a filename from the archive into an output path.
                    File.createTempFile("restored", ".jpg", photos).also {
                        createdFiles.add(it)
                        it.writeBytes(bytes)
                    }.absolutePath
                } else null
            } else null
            val id = existing ?: writeItem(item.copy(photo = photo), key).also { added++ }
            val timeline = data.getJSONArray("moments")
            for (i in 0 until timeline.length()) {
                val event = timeline.getJSONObject(i)
                val eventKey = event.key()
                val moment = Moment(itemId = id, day = event.number("day"), text = event.get("text") as String)
                moment.validate()
                if (find("moments", eventKey) == null) writeMoment(moment, eventKey)
            }
            index++
        }
    }

    private fun find(table: String, key: String): Long? = readableDatabase.rawQuery(
        "SELECT id FROM $table WHERE uuid=?", arrayOf(key)
    ).use { if (it.moveToFirst()) it.getLong(0) else null }
}

private fun JSONObject.key() = (get("uuid") as String).also { require(UUID.fromString(it).toString() == it) }

private fun JSONObject.number(name: String): Long {
    val value = get(name)
    require(value is Long || value is Int)
    return (value as Number).toLong()
}

private fun JSONObject.toItem() = Item(
    name = get("name") as String,
    category = get("category") as String,
    cents = if (has("cents")) number("cents") else null,
    bought = if (has("bought")) number("bought") else null,
    note = get("note") as String,
    place = get("place") as String,
    created = number("created"),
    archived = get("archived") as Boolean,
    accent = if (has("accent")) Math.toIntExact(number("accent")) else null
)

internal fun InputStream.readLimited(limit: Int): ByteArray {
    val data = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = read(buffer)
        if (n < 0) return data.toByteArray()
        require(n <= limit - data.size())
        data.write(buffer, 0, n)
    }
}
