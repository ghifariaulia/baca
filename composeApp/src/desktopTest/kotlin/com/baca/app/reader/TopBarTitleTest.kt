package com.baca.app.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.baca.app.ui.AppTheme
import com.baca.shared.domain.Locator
import com.baca.shared.domain.reader.PositionStore
import com.baca.shared.parser.parseEpub
import okio.FileSystem
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertTrue

/** Reader top-bar title layout and phone overflow actions. */
@OptIn(ExperimentalTestApi::class)
class TopBarTitleTest {

    @get:Rule
    val rule = createComposeRule()

    private fun frankensteinBook(): Pair<com.baca.shared.parser.ParsedEpub, okio.Path> {
        val bytes = javaClass.classLoader.getResourceAsStream("books/frankenstein.epub")!!.readBytes()
        val path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "title-test.epub"
        FileSystem.SYSTEM.write(path) { write(bytes) }
        return parseEpub(path) to path
    }

    @Test
    fun `the title is centred on desktop and sits clear of buttons on phone`() {
        val (book, path) = frankensteinBook()
        val width = androidx.compose.runtime.mutableStateOf(1000)
        rule.setContent {
            AppTheme {
                Box(Modifier.size(width.value.dp, 700.dp)) {
                    ReaderScreen(book, path.toString(), "hash", TitleStore(), onBack = {}, onBookDetails = {})
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithText(book.title.take(10), substring = true).fetchSemanticsNodes().isNotEmpty() }

        // Desktop: centred on the full bar
        rule.waitForIdle()
        val desktopTitle = rule.onNodeWithText(book.title, substring = true).fetchSemanticsNode()
        val desktopCenter = desktopTitle.positionInRoot.x + desktopTitle.size.width / 2f
        assertTrue(abs(desktopCenter - 500f) <= 2f, "title centre $desktopCenter should be the bar's 500 at desktop width")

        // Phone: sits between the left and right action buttons without overlapping them
        width.value = 420
        rule.waitForIdle()
        val titleBounds = rule.onNodeWithText(book.title, substring = true).fetchSemanticsNode().boundsInRoot
        val bookmark = rule.onNodeWithContentDescription("Add bookmark").fetchSemanticsNode().boundsInRoot
        val contents = rule.onNodeWithContentDescription("Contents").fetchSemanticsNode().boundsInRoot
        assertTrue(titleBounds.left >= bookmark.right, "title left ${titleBounds.left} should clear bookmark right ${bookmark.right}")
        assertTrue(titleBounds.right <= contents.left, "title right ${titleBounds.right} should clear contents left ${contents.left}")
    }

    @Test
    fun `phone top bar shows read aloud on the left and keeps search and book details in overflow`() {
        val (book, path) = frankensteinBook()
        val fakeSpeech = object : Speech {
            override suspend fun say(text: String) {}
        }
        rule.setContent {
            AppTheme {
                Box(Modifier.size(420.dp, 700.dp)) {
                    ReaderScreen(
                        book = book,
                        bookPath = path.toString(),
                        bookHash = "hash",
                        store = TitleStore(),
                        onBack = {},
                        onBookDetails = {},
                        speech = fakeSpeech,
                    )
                }
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithText(book.title.take(10), substring = true).fetchSemanticsNodes().isNotEmpty() }

        val readAloud = rule.onNodeWithContentDescription("Read aloud").fetchSemanticsNode()
        val title = rule.onNodeWithText(book.title, substring = true).fetchSemanticsNode()
        assertTrue(readAloud.positionInRoot.x + readAloud.size.width <= title.positionInRoot.x, "Read aloud button should sit to the left of the title")

        rule.onNodeWithContentDescription("More options").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Search").assertIsDisplayed()
        rule.onNodeWithText("Book details").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("Read aloud").fetchSemanticsNodes().isEmpty(), "Read aloud should not be duplicated in overflow")
    }
}

private class TitleStore : PositionStore {
    override val deviceId = "t"
    override fun loadPosition(bookHash: String): Locator? = null
    override fun savePosition(bookHash: String, locator: Locator) {}
    override fun getLocal(key: String): String? = null
    override fun putLocal(key: String, value: String) {}
}
