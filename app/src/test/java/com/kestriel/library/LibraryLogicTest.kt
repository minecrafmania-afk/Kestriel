package com.kestriel.library

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LibraryLogicTest {
    private val sample = listOf(
        MediaRow("1", "Alpha", "video", 100, 10, 1, false),
        MediaRow("2", "beta", "audio", 50, 20, 5, true),
        MediaRow("3", "Gamma", "video", 200, 5, 0, false),
    )

    @Test
    fun filterFavoritesAndQuery() {
        val fav = filterItems(sample, LibraryFilter.FAVORITES, "")
        assertThat(fav).hasSize(1)
        assertThat(fav[0].id).isEqualTo("2")
        val q = filterItems(sample, LibraryFilter.ALL, "ga")
        assertThat(q.map { it.id }).containsExactly("3")
    }

    @Test
    fun sortByNameAndSize() {
        val byName = sortItems(sample, SortKey.NAME, SortDir.ASC)
        assertThat(byName.map { it.name }).containsExactly("Alpha", "beta", "Gamma").inOrder()
        val bySize = sortItems(sample, SortKey.SIZE, SortDir.DESC)
        assertThat(bySize.map { it.id }).containsExactly("3", "1", "2").inOrder()
    }
}
