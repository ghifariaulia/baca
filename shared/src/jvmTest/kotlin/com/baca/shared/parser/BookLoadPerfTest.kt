package com.baca.shared.parser

import okio.FileSystem
import kotlin.system.measureNanoTime
import kotlin.test.Test
import kotlin.test.assertTrue

class BookLoadPerfTest {

    @Test
    fun `benchmark parseEpub on frankenstein`() {
        val bytes = javaClass.classLoader.getResourceAsStream("books/frankenstein.epub")!!.readBytes()
        val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "perf-frankenstein.epub"
        FileSystem.SYSTEM.write(path) { write(bytes) }

        // Warmup
        repeat(2) { assertTrue(parseEpub(path).chapters.isNotEmpty()) }
        val samplesMs = (1..5).map {
            measureNanoTime { assertTrue(parseEpub(path).chapters.isNotEmpty()) } / 1_000_000.0
        }
        val medianMs = samplesMs.sorted()[samplesMs.size / 2]
        println("PERF_EPUB frankenstein median=${"%.2f".format(medianMs)}ms samples=${samplesMs.map { "%.2f".format(it) }}")
    }
}
