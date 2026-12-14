package cn.wuji.app

enum class PieceOrder(val label: String) {
    Recent("最近收录"), Price("价格从高到低"), Oldest("持有最久"), Name("名称排序")
}

internal enum class PhotoFilter(val label: String) {
    All("不限照片"), WithPhoto("有照片"), WithoutPhoto("无照片");

    fun applyTo(items: List<Item>): List<Item> = when (this) {
        All -> items
        WithPhoto -> items.filterNot { it.photo.isNullOrBlank() }
        WithoutPhoto -> items.filter { it.photo.isNullOrBlank() }
    }
}

private val separators = Regex("""[\s　]+""")

/** A null place selects everything, an empty place selects unassigned items. */
fun List<Item>.findPieces(
    query: String = "", category: String = "全部", place: String? = null,
    archive: Boolean = false, sort: PieceOrder = PieceOrder.Recent
): List<Item> {
    val terms = query.trim().split(separators).filter { it.isNotEmpty() }
    val results = filter { piece ->
        piece.archived == archive && (category == "全部" || piece.category == category) &&
            (place == null || piece.place == place) && terms.all { term ->
                piece.name.contains(term, true) || piece.place.contains(term, true) ||
                    piece.note.contains(term, true) || piece.category.contains(term, true)
            }
    }
    return when (sort) {
        PieceOrder.Price -> results.sortedByDescending { it.cents }
        PieceOrder.Oldest -> results.sortedBy { it.bought ?: Long.MAX_VALUE }
        PieceOrder.Name -> {
            val collator = java.text.Collator.getInstance(java.util.Locale.SIMPLIFIED_CHINESE)
            results.sortedWith { a,b -> collator.compare(a.name,b.name) }
        }
        PieceOrder.Recent -> results
    }
}

fun List<Item>.locations() = groupingBy { it.place }.eachCount().entries
    .sortedWith(compareBy<Map.Entry<String,Int>> { it.key.isBlank() }.thenByDescending { it.value })
