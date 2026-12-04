package com.baca.shared.domain

import com.baca.shared.db.BookRow
import com.baca.shared.domain.reader.PositionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class AppSettingsFakeStore : PositionStore {
    val local = mutableMapOf<String, String>()
    override val deviceId = "test"
    override fun loadPosition(bookHash: String): Locator? = null
    override fun savePosition(bookHash: String, locator: Locator) {}
    override fun getLocal(key: String): String? = local[key]
    override fun putLocal(key: String, value: String) { local[key] = value }
}

class AppSettingsTest {

    @Test
    fun `loads defaults and persists app settings`() {
        val store = AppSettingsFakeStore()
        assertEquals(false, store.loadReopenLastBook())
        assertEquals(true, store.loadKeepScreenOn())
        assertEquals(1.0f, store.loadTtsRate())
        assertEquals(1.0f, store.loadTtsPitch())

        store.saveReopenLastBook(true)
        store.saveKeepScreenOn(false)
        store.saveTtsRate(1.44f)
        store.saveTtsPitch(0.3f) // clamped to 0.5

        assertEquals(true, store.loadReopenLastBook())
        assertEquals(false, store.loadKeepScreenOn())
        assertEquals(1.4f, store.loadTtsRate())
        assertEquals(0.5f, store.loadTtsPitch())
        assertEquals("1.4×", formatTtsMultiplier(store.loadTtsRate()))
    }

    @Test
    fun `lastUnfinishedBook picks most recently read unfinished book`() {
        val b1 = BookRow("h1", "Finished", "A", "/1.epub", "epub", null, 0L, 1L, false)
        val b2 = BookRow("h2", "Older", "B", "/2.epub", "epub", null, 0L, 1L, false)
        val b3 = BookRow("h3", "Latest", "C", "/3.epub", "epub", null, 0L, 1L, false)
        val progress = mapOf("h1" to 0.99f, "h2" to 0.25f, "h3" to 0.40f)
        val lastRead = mapOf("h1" to 500L, "h2" to 100L, "h3" to 300L)
        val finished = mapOf("h1" to true, "h2" to false, "h3" to false)

        assertEquals(
            b3,
            lastUnfinishedBook(
                listOf(b1, b2, b3),
                progressOf = { progress[it] },
                lastReadOf = { lastRead[it] },
                isFinishedOf = { finished[it] == true },
            ),
        )
        assertNull(
            lastUnfinishedBook(
                listOf(b1),
                progressOf = { progress[it] },
                lastReadOf = { lastRead[it] },
                isFinishedOf = { finished[it] == true },
            ),
        )
    }
}
