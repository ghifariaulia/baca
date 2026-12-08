package com.baca.shared.domain

import com.baca.shared.domain.reader.PositionStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

const val KEY_SHELVES = "library_shelves"
const val SHELF_BOOK_PREFIX = "shelves:"

private val shelvesJson = Json { ignoreUnknownKeys = true }

fun PositionStore.loadShelves(): List<String> =
    getLocal(KEY_SHELVES)?.let { runCatching { shelvesJson.decodeFromString<List<String>>(it) }.getOrNull() }.orEmpty()

fun PositionStore.saveShelves(shelves: List<String>) {
    putLocal(KEY_SHELVES, shelvesJson.encodeToString(shelves))
}

fun decodeBookShelves(raw: String?): List<String> =
    raw?.let { runCatching { shelvesJson.decodeFromString<List<String>>(it) }.getOrNull() }.orEmpty()

fun PositionStore.bookShelves(bookHash: String): List<String> =
    decodeBookShelves(getLocal(SHELF_BOOK_PREFIX + bookHash))

fun PositionStore.setBookShelves(bookHash: String, shelves: List<String>) {
    putLocal(SHELF_BOOK_PREFIX + bookHash, shelvesJson.encodeToString(shelves))
}

fun addShelf(existing: List<String>, name: String): List<String> {
    val clean = name.trim()
    if (clean.isEmpty()) return existing
    if (existing.any { it.equals(clean, ignoreCase = true) }) return existing
    return existing + clean
}

fun toggleBookShelf(current: List<String>, shelf: String): List<String> =
    if (current.any { it.equals(shelf, ignoreCase = true) }) {
        current.filterNot { it.equals(shelf, ignoreCase = true) }
    } else {
        current + shelf
    }

fun renameShelf(existing: List<String>, oldName: String, newName: String): List<String> {
    val clean = newName.trim()
    if (clean.isEmpty()) return existing
    if (existing.any { !it.equals(oldName, ignoreCase = true) && it.equals(clean, ignoreCase = true) }) {
        return existing
    }
    return existing.map { if (it.equals(oldName, ignoreCase = true)) clean else it }
}

fun deleteShelf(existing: List<String>, name: String): List<String> =
    existing.filterNot { it.equals(name, ignoreCase = true) }

fun PositionStore.renameShelfEverywhere(oldName: String, newName: String, bookHashes: List<String>) {
    val current = loadShelves()
    val updated = renameShelf(current, oldName, newName)
    if (updated == current) return
    saveShelves(updated)
    val clean = newName.trim()
    for (hash in bookHashes) {
        val memberships = bookShelves(hash)
        if (memberships.any { it.equals(oldName, ignoreCase = true) }) {
            setBookShelves(hash, memberships.map { if (it.equals(oldName, ignoreCase = true)) clean else it })
        }
    }
}

fun PositionStore.deleteShelfEverywhere(name: String, bookHashes: List<String>) {
    saveShelves(deleteShelf(loadShelves(), name))
    for (hash in bookHashes) {
        val memberships = bookShelves(hash)
        if (memberships.any { it.equals(name, ignoreCase = true) }) {
            setBookShelves(hash, memberships.filterNot { it.equals(name, ignoreCase = true) })
        }
    }
}

fun moveShelf(existing: List<String>, name: String, delta: Int): List<String> {
    val index = existing.indexOfFirst { it.equals(name, ignoreCase = true) }
    if (index < 0 || delta == 0) return existing
    val target = (index + delta).coerceIn(0, existing.lastIndex)
    if (target == index) return existing
    val mutable = existing.toMutableList()
    val item = mutable.removeAt(index)
    mutable.add(target, item)
    return mutable
}

fun validateShelfName(existing: List<String>, candidate: String, excluding: String? = null): String? {
    val clean = candidate.trim()
    if (clean.isEmpty()) return "Enter a shelf name"
    val duplicate = existing.any {
        (excluding == null || !it.equals(excluding, ignoreCase = true)) && it.equals(clean, ignoreCase = true)
    }
    if (duplicate) return "A shelf with that name already exists"
    return null
}

fun shelfBookCounts(shelves: List<String>, bookMemberships: List<List<String>>): Map<String, Int> =
    shelves.associateWith { shelf ->
        bookMemberships.count { memberships -> memberships.any { it.equals(shelf, ignoreCase = true) } }
    }
