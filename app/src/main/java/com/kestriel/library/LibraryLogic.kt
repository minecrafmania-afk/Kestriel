package com.kestriel.library

/** Pure sort/filter — JVM unit tested, no Android types. */

data class MediaRow(
    val id: String,
    val name: String,
    val kind: String,
    val size: Long,
    val addedAt: Long,
    val lastPlayedAt: Long,
    val favorite: Boolean,
)

enum class SortKey { NAME, SIZE, ADDED, PLAYED }
enum class SortDir { ASC, DESC }
enum class LibraryFilter { ALL, VIDEO, AUDIO, FAVORITES }

fun filterItems(
    items: List<MediaRow>,
    filter: LibraryFilter,
    query: String,
): List<MediaRow> {
    val q = query.trim().lowercase()
    return items.filter { row ->
        val kindOk = when (filter) {
            LibraryFilter.ALL -> true
            LibraryFilter.VIDEO -> row.kind == "video"
            LibraryFilter.AUDIO -> row.kind == "audio"
            LibraryFilter.FAVORITES -> row.favorite
        }
        val queryOk = q.isEmpty() || row.name.lowercase().contains(q)
        kindOk && queryOk
    }
}

fun sortItems(
    items: List<MediaRow>,
    key: SortKey,
    dir: SortDir,
): List<MediaRow> {
    val sorted = when (key) {
        SortKey.NAME -> items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        SortKey.SIZE -> items.sortedBy { it.size }
        SortKey.ADDED -> items.sortedBy { it.addedAt }
        SortKey.PLAYED -> items.sortedBy { it.lastPlayedAt }
    }
    return if (dir == SortDir.DESC) sorted.reversed() else sorted
}
