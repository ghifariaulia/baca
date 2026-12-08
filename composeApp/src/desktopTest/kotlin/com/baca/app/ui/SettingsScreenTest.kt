package com.baca.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.baca.app.App
import com.baca.shared.domain.Locator
import com.baca.shared.domain.loadAutoUpdateEnabled
import com.baca.shared.domain.loadKeepScreenOn
import com.baca.shared.domain.loadReopenLastBook
import com.baca.shared.domain.loadTtsPitch
import com.baca.shared.domain.loadTtsRate
import com.baca.shared.domain.reader.PositionStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The Settings screen edits the same display store the reader reads. */
class SettingsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun newDb(): com.baca.shared.db.Baca {
        val driver = JdbcSqliteDriver("jdbc:sqlite:")
        com.baca.shared.db.Baca.Schema.create(driver)
        return com.baca.shared.db.Baca(driver)
    }

    private fun store() = object : PositionStore {
        val local = mutableMapOf<String, String>()
        val positions = mutableMapOf<String, Locator>()
        override val deviceId = "test"
        override fun loadPosition(bookHash: String) = positions[bookHash]
        override fun savePosition(bookHash: String, locator: Locator) { positions[bookHash] = locator }
        override fun getLocal(key: String) = local[key]
        override fun putLocal(key: String, value: String) { local[key] = value }
    }

    @Test
    fun `sidebar settings row navigates to the settings screen`() {
        rule.setContent { App(newDb()) }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Settings", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Settings").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Reading display").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `app theme choice overrides the system theme and is remembered`() {
        val db = newDb()
        rule.setContent { App(db) }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Settings", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Settings").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Reading display").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("App").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("APP THEME").fetchSemanticsNodes().isNotEmpty() }

        // the test host is in light mode; Dark must win over it
        rule.onNodeWithText("Dark").performClick()
        rule.waitForIdle()
        assertEquals("dark", db.settings_localQueries.getLocal(AppThemeChoice.STORE_KEY).executeAsOneOrNull()?.value_)
        // (5,5) is inside the sidebar: dark surface vs white light surface
        assertEquals(Color(0xFF1A1E26).toArgb(), pixelAt(5, 5), "sidebar should use the dark theme")

        rule.onNodeWithText("Light").performClick()
        rule.waitForIdle()
        assertEquals(Tokens.Surface.toArgb(), pixelAt(5, 5))
    }

    private fun pixelAt(x: Int, y: Int): Int {
        val image = rule.onRoot().captureToImage()
        val pixel = IntArray(1)
        image.readPixels(pixel, x, y, 1, 1)
        return pixel[0]
    }

    @Test
    fun `library folder section offers choose and rescan`() {
        var chosen = 0
        var rescans = 0
        var label by mutableStateOf<String?>(null)
        rule.setContent {
            AppTheme {
                SettingsScreen(
                    store = store(), onBack = {}, libraryFolderLabel = label,
                    onChooseLibraryFolder = { chosen++ }, onRescan = { rescans++ },
                )
            }
        }
        rule.onNodeWithText("Library").performClick()
        rule.onNodeWithText("Choose folder").performClick()
        assertTrue(rule.onAllNodesWithText("Rescan").fetchSemanticsNodes().isEmpty(), "nothing to rescan without a folder")

        label = "Books"
        rule.waitForIdle()
        rule.onNodeWithText("Change folder").performClick()
        rule.onNodeWithText("Rescan").performClick()
        rule.waitForIdle()
        assertEquals(2, chosen)
        assertEquals(1, rescans)
    }

    @Test
    fun `settings edits reading display`() {
        val store = store()
        var back = false
        rule.setContent {
            AppTheme {
                SettingsScreen(store = store, onBack = { back = true })
            }
        }
        rule.onNodeWithText("Reading display").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("FONT SIZE", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Layout").performClick()
        rule.onNodeWithText("LINE SPACING").assertExists()
        rule.onNodeWithText("More").performClick()
        rule.onNodeWithText("DIRECTION").assertExists()
        rule.onNodeWithText("Text").performClick()
        assertTrue(rule.onAllNodesWithText("THEME", substring = true).fetchSemanticsNodes().isNotEmpty())

        rule.onNodeWithText("Black").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            store.local["reader_display"].orEmpty().contains("\"theme\":\"black\"")
        }
        assertEquals(true, store.local["reader_display"].orEmpty().contains("\"theme\":\"black\""))

        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Backup and restore").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitUntil(5_000) { back }
    }

    @Test
    fun `settings is a menu whose rows open their pages`() {
        rule.setContent {
            AppTheme {
                SettingsScreen(store = store(), onBack = {})
            }
        }
        listOf("App", "Reading display", "Backup and restore", "About Baca").forEach {
            rule.onNodeWithText(it).assertExists()
        }
        // the pages' own settings are not on the menu
        assertTrue(rule.onAllNodesWithText("FONT SIZE").fetchSemanticsNodes().isEmpty())

        rule.onNodeWithText("About Baca").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("VERSION").assertExists()
        rule.onNodeWithText("Baca $APP_VERSION").assertExists()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Reading display").assertExists()
    }

    @Test
    fun `settings offers backup and restore`() {
        var created = 0
        var restored = 0
        var message by mutableStateOf<String?>(null)
        rule.setContent {
            AppTheme {
                SettingsScreen(
                    store = store(), onBack = {}, backupMessage = message,
                    onCreateBackup = { created++ }, onRestoreBackup = { restored++ },
                )
            }
        }
        rule.onNodeWithText("Backup and restore").performClick()
        rule.onNodeWithText("Create backup").performScrollTo().performClick()
        rule.onNodeWithText("Restore…").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(1, created)
        assertEquals(1, restored)

        message = "Backup saved."
        rule.waitForIdle()
        rule.onNodeWithText("Backup saved.").performScrollTo().assertExists()
    }

    @Test
    fun `about checks for an update only when asked and offers the download`() {
        var checks = 0
        rule.setContent {
            AppTheme {
                SettingsScreen(
                    store = store(), onBack = {},
                    checkForUpdate = { checks++; com.baca.shared.domain.UpdateStatus.Available("9.9.9", "https://example.test/r") },
                )
            }
        }
        rule.onNodeWithText("About Baca").performClick()
        rule.waitForIdle()
        assertEquals(0, checks, "opening About must not touch the network")

        rule.onNodeWithText("Check for updates").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Version 9.9.9 is available.").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Download 9.9.9").assertExists()
        assertEquals(1, checks)
    }

    @Test
    fun `about reports a failed update check`() {
        rule.setContent {
            AppTheme {
                SettingsScreen(
                    store = store(), onBack = {},
                    checkForUpdate = { com.baca.shared.domain.UpdateStatus.Failed("no network") },
                )
            }
        }
        rule.onNodeWithText("About Baca").performClick()
        rule.onNodeWithText("Check for updates").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Couldn't check: no network").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `app settings toggles startup, keep screen on, tts defaults, and auto-update`() {
        val s = store()
        rule.setContent {
            AppTheme {
                SettingsScreen(store = s, onBack = {})
            }
        }
        rule.onNodeWithText("App").performClick()

        rule.onNodeWithText("Reopen last book").performScrollTo().performClick()
        assertEquals(true, s.loadReopenLastBook())

        rule.onAllNodesWithText("Off")[0].performScrollTo().performClick()
        assertEquals(false, s.loadKeepScreenOn())

        rule.onAllNodesWithText("+")[0].performScrollTo().performClick()
        assertEquals(1.1f, s.loadTtsRate())

        rule.onAllNodesWithText("−")[1].performScrollTo().performClick()
        assertEquals(0.9f, s.loadTtsPitch())

        rule.onAllNodesWithText("Off")[1].performScrollTo().performClick()
        assertEquals(false, s.loadAutoUpdateEnabled())
    }

    @Test
    fun `library and shelves page manages shelves, validation, reorder, and book assignment`() {
        val book1 = com.baca.shared.db.BookRow("h1", "Dune", "Frank Herbert", "/b/1.epub", "epub", null, 0L, 1L, false)
        val book2 = com.baca.shared.db.BookRow("h2", "Dracula", "Bram Stoker", "/b/2.epub", "epub", null, 0L, 1L, false)
        var shelves by mutableStateOf(listOf("Sci-Fi", "Classics"))
        var books by mutableStateOf(
            listOf(
                LibraryBook(book1, null, shelves = listOf("Sci-Fi")),
                LibraryBook(book2, null, shelves = emptyList()),
            ),
        )
        rule.setContent {
            AppTheme {
                SettingsScreen(
                    store = store(),
                    onBack = {},
                    books = books,
                    shelves = shelves,
                    onCreateShelf = { name -> shelves = shelves + name },
                    onRenameShelf = { old, new -> shelves = shelves.map { if (it == old) new else it } },
                    onDeleteShelf = { name -> shelves = shelves - name },
                    onMoveShelf = { name, delta -> shelves = com.baca.shared.domain.moveShelf(shelves, name, delta) },
                    onToggleBookShelf = { row, shelf ->
                        books = books.map { lib ->
                            if (lib.row.bookHash == row.bookHash) {
                                lib.copy(shelves = com.baca.shared.domain.toggleBookShelf(lib.shelves, shelf))
                            } else lib
                        }
                    },
                )
            }
        }

        rule.onNodeWithText("Library").performClick()
        rule.onNodeWithText("2 books · Stored in Baca").assertExists()

        // Blank & duplicate validation errors, then create new shelf
        rule.onNodeWithText("+ New shelf").performScrollTo().performClick()
        rule.onNodeWithText("Create").performClick()
        rule.onNodeWithText("Enter a shelf name").assertExists()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("sci-fi")
        rule.onNodeWithText("Create").performClick()
        rule.onNodeWithText("A shelf with that name already exists").assertExists()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextClearance()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction()).performTextInput("Favorites")
        rule.onNodeWithText("Create").performClick()
        assertEquals(listOf("Sci-Fi", "Classics", "Favorites"), shelves)

        // Assign book to shelf via row tap
        rule.onNodeWithText("Sci-Fi").performScrollTo().performClick()
        rule.onNodeWithText("Books in Sci-Fi").assertExists()
        rule.onNodeWithText("Dracula").performClick()
        rule.onNodeWithText("Done").performClick()
        assertEquals(listOf("Sci-Fi"), books[1].shelves)

        // Reorder Classics up
        rule.onNodeWithContentDescription("Move Classics up").performScrollTo().performClick()
        assertEquals(listOf("Classics", "Sci-Fi", "Favorites"), shelves)

        // Delete Classics with confirmation
        rule.onNodeWithContentDescription("Delete Classics").performScrollTo().performClick()
        rule.onNodeWithText("Delete").performClick()
        assertEquals(listOf("Sci-Fi", "Favorites"), shelves)
    }
}
