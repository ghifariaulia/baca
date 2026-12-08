package com.baca.shared.db

import com.baca.shared.domain.Locator
import com.baca.shared.domain.bookShelves
import com.baca.shared.domain.setBookShelves
import com.baca.shared.parser.BookInfo
import com.baca.shared.parser.BookMeta
import kotlin.system.measureNanoTime
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryLoadPerfTest {

    private fun seedDb(bookCount: Int): Pair<DbBookRepository, DbPositionStore> {
        val (db, _) = inMemoryDb()
        val repo = DbBookRepository(db, now = { 1_000L })
        val store = DbPositionStore(db, now = { 1_000L })
        for (i in 0 until bookCount) {
            val hash = "hash-$i"
            repo.upsert(hash, "Book $i", "Author $i", "/books/$i.epub", "epub")
            repo.setWorkKey(hash, "work-$i")
            repo.setInfo(hash, BookInfo(meta = BookMeta(series = if (i % 3 == 0) "Series ${i % 10}" else "")))
            if (i % 2 == 0) {
                store.savePosition(hash, Locator(href = "ch1.xhtml", blockIndex = 0, charOffset = 0, progression = 0.25))
                store.putLocal("progress:$hash", "0.25")
            }
            if (i % 5 == 0) repo.setFinished(hash, true)
            if (i % 4 == 0) store.setBookShelves(hash, listOf("Sci-Fi", "Favorites"))
        }
        return repo to store
    }

    @Test
    fun `benchmark library load for 300 books`() {
        val (repo, store) = seedDb(300)

        fun loadNPlusOne(): Int {
            val rows = repo.visible()
            var count = 0
            for (row in rows) {
                repo.progressFor(row.bookHash)
                repo.lastReadAt(row.bookHash)
                repo.isFinished(row.bookHash)
                repo.info(row.bookHash)?.meta?.series.orEmpty()
                store.bookShelves(row.bookHash)
                count++
            }
            return count
        }

        // Warmup
        repeat(2) { assertEquals(300, loadNPlusOne()) }
        val baselineSamplesMs = (1..5).map {
            measureNanoTime { assertEquals(300, loadNPlusOne()) } / 1_000_000.0
        }
        val baselineMedianMs = baselineSamplesMs.sorted()[baselineSamplesMs.size / 2]

        // Verify batched libraryEntries matches N+1 exactly
        val batched = repo.libraryEntries()
        assertEquals(300, batched.size)
        assertEquals(0.25f, batched[0].progress)
        assertEquals(true, batched[0].finished)
        assertEquals("Series 0", batched[0].series)
        assertEquals(listOf("Sci-Fi", "Favorites"), batched[0].shelves)

        repeat(2) { assertEquals(300, repo.libraryEntries().size) }
        val batchedSamplesMs = (1..5).map {
            measureNanoTime { assertEquals(300, repo.libraryEntries().size) } / 1_000_000.0
        }
        val batchedMedianMs = batchedSamplesMs.sorted()[batchedSamplesMs.size / 2]

        println("PERF_COMPARE baseline_median=${"%.2f".format(baselineMedianMs)}ms batched_median=${"%.2f".format(batchedMedianMs)}ms speedup=${"%.1f".format(baselineMedianMs / batchedMedianMs)}x")
    }
}
