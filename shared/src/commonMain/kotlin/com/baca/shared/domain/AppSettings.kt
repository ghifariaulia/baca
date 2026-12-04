package com.baca.shared.domain

import com.baca.shared.db.BookRow
import com.baca.shared.domain.reader.PositionStore
import kotlin.math.roundToInt

const val KEY_REOPEN_LAST_BOOK = "reopen_last_book"
const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
const val KEY_TTS_RATE = "tts_rate"
const val KEY_TTS_PITCH = "tts_pitch"

const val TTS_MIN = 0.5f
const val TTS_MAX = 2.0f
const val TTS_STEP = 0.1f

fun PositionStore.loadReopenLastBook(): Boolean =
    getLocal(KEY_REOPEN_LAST_BOOK) == "1"

fun PositionStore.saveReopenLastBook(enabled: Boolean) {
    putLocal(KEY_REOPEN_LAST_BOOK, if (enabled) "1" else "0")
}

fun PositionStore.loadKeepScreenOn(): Boolean =
    getLocal(KEY_KEEP_SCREEN_ON) != "0"

fun PositionStore.saveKeepScreenOn(enabled: Boolean) {
    putLocal(KEY_KEEP_SCREEN_ON, if (enabled) "1" else "0")
}

fun PositionStore.loadTtsRate(): Float =
    clampTtsMultiplier(getLocal(KEY_TTS_RATE)?.toFloatOrNull() ?: 1.0f)

fun PositionStore.saveTtsRate(rate: Float) {
    putLocal(KEY_TTS_RATE, clampTtsMultiplier(rate).toString())
}

fun PositionStore.loadTtsPitch(): Float =
    clampTtsMultiplier(getLocal(KEY_TTS_PITCH)?.toFloatOrNull() ?: 1.0f)

fun PositionStore.saveTtsPitch(pitch: Float) {
    putLocal(KEY_TTS_PITCH, clampTtsMultiplier(pitch).toString())
}

fun clampTtsMultiplier(value: Float): Float =
    ((value.coerceIn(TTS_MIN, TTS_MAX) * 10f).roundToInt() / 10f)

fun formatTtsMultiplier(value: Float): String {
    val tenths = (clampTtsMultiplier(value) * 10f).roundToInt()
    return "${tenths / 10}.${tenths % 10}×"
}

/** Most recently read unfinished book for startup auto-resume, or null if none. */
fun lastUnfinishedBook(
    books: List<BookRow>,
    progressOf: (String) -> Float?,
    lastReadOf: (String) -> Long?,
    isFinishedOf: (String) -> Boolean,
): BookRow? =
    books.filter { row ->
        val progress = progressOf(row.bookHash)
        progress != null && progress >= 0.001f && !isFinished(isFinishedOf(row.bookHash), progress)
    }.maxByOrNull { row -> lastReadOf(row.bookHash) ?: 0L }
