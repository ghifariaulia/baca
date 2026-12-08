package com.baca.app.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.baca.shared.db.BookRow
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpeningBookOverlayTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `shows book title, author, and invokes cancel`() {
        var cancelled = 0
        val row = BookRow("h1", "Frankenstein", "Mary Shelley", "/books/f.epub", "epub", null, 0L, 1L, false)
        rule.setContent {
            AppTheme {
                OpeningBookOverlay(row = row, onCancel = { cancelled++ })
            }
        }

        rule.onNodeWithText("OPENING BOOK").assertExists()
        assertTrue(rule.onAllNodesWithText("Frankenstein").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithText("Mary Shelley").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
    }
}
