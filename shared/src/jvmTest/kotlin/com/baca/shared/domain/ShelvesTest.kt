package com.baca.shared.domain

import com.baca.shared.domain.reader.PositionStore
import kotlin.test.Test
import kotlin.test.assertEquals

private class ShelfFakeStore : PositionStore {
    val local = mutableMapOf<String, String>()
    override val deviceId = "test"
    override fun loadPosition(bookHash: String): Locator? = null
    override fun savePosition(bookHash: String, locator: Locator) {}
    override fun getLocal(key: String): String? = local[key]
    override fun putLocal(key: String, value: String) { local[key] = value }
}

class ShelvesTest {

    @Test
    fun `creates, dedupes, and persists shelves and book memberships`() {
        val store = ShelfFakeStore()
        assertEquals(emptyList(), store.loadShelves())

        var shelves = addShelf(store.loadShelves(), "  Sci-Fi  ")
        shelves = addShelf(shelves, "sci-fi") // case-insensitive dedupe
        shelves = addShelf(shelves, "") // blank ignored
        shelves = addShelf(shelves, "Favorites")
        store.saveShelves(shelves)
        assertEquals(listOf("Sci-Fi", "Favorites"), store.loadShelves())

        var book1 = toggleBookShelf(store.bookShelves("h1"), "Sci-Fi")
        book1 = toggleBookShelf(book1, "Favorites")
        store.setBookShelves("h1", book1)
        assertEquals(listOf("Sci-Fi", "Favorites"), store.bookShelves("h1"))

        book1 = toggleBookShelf(store.bookShelves("h1"), "Sci-Fi")
        store.setBookShelves("h1", book1)
        assertEquals(listOf("Favorites"), store.bookShelves("h1"))
    }

    @Test
    fun `renames and deletes shelves across library and books`() {
        val store = ShelfFakeStore()
        store.saveShelves(listOf("Sci-Fi", "Favorites"))
        store.setBookShelves("h1", listOf("Sci-Fi", "Favorites"))
        store.setBookShelves("h2", listOf("Favorites"))

        store.renameShelfEverywhere("Sci-Fi", "Speculative", listOf("h1", "h2"))
        assertEquals(listOf("Speculative", "Favorites"), store.loadShelves())
        assertEquals(listOf("Speculative", "Favorites"), store.bookShelves("h1"))
        assertEquals(listOf("Favorites"), store.bookShelves("h2"))

        // Duplicate rename is ignored
        store.renameShelfEverywhere("Speculative", "favorites", listOf("h1", "h2"))
        assertEquals(listOf("Speculative", "Favorites"), store.loadShelves())

        store.deleteShelfEverywhere("Favorites", listOf("h1", "h2"))
        assertEquals(listOf("Speculative"), store.loadShelves())
        assertEquals(listOf("Speculative"), store.bookShelves("h1"))
        assertEquals(emptyList(), store.bookShelves("h2"))
    }

    @Test
    fun `reorders, validates names, and counts books per shelf`() {
        val shelves = listOf("Sci-Fi", "Favorites", "Classics")
        assertEquals(listOf("Favorites", "Sci-Fi", "Classics"), moveShelf(shelves, "Favorites", -1))
        assertEquals(shelves, moveShelf(shelves, "Sci-Fi", -1))
        assertEquals(listOf("Sci-Fi", "Classics", "Favorites"), moveShelf(shelves, "Favorites", 1))

        assertEquals("Enter a shelf name", validateShelfName(shelves, "   "))
        assertEquals("A shelf with that name already exists", validateShelfName(shelves, "sci-fi"))
        assertEquals(null, validateShelfName(shelves, "Sci-Fi", excluding = "Sci-Fi"))
        assertEquals(null, validateShelfName(shelves, "History"))

        val counts = shelfBookCounts(
            shelves,
            listOf(
                listOf("sci-fi", "Favorites"),
                listOf("Favorites"),
                emptyList(),
            ),
        )
        assertEquals(mapOf("Sci-Fi" to 1, "Favorites" to 2, "Classics" to 0), counts)
    }
}
