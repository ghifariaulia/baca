package com.baca.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baca.app.reader.DisplayContent
import com.baca.app.reader.PlatformBackHandler
import com.baca.app.reader.SegmentedRow
import com.baca.app.reader.ChoiceChip
import com.baca.app.reader.deleteUserFontFile
import com.baca.app.reader.fetchLatestReleaseJson
import com.baca.app.reader.importUserFontFile
import com.baca.app.reader.rememberBookStoreDir
import com.baca.app.reader.rememberFontPicker
import com.baca.shared.db.BookRow
import com.baca.shared.domain.LibrarySort
import com.baca.shared.domain.TTS_MAX
import com.baca.shared.domain.TTS_MIN
import com.baca.shared.domain.TTS_STEP
import com.baca.shared.domain.USER_FONT_PREFIX
import com.baca.shared.domain.UpdateStatus
import com.baca.shared.domain.checkForUpdate
import com.baca.shared.domain.clampTtsMultiplier
import com.baca.shared.domain.formatTtsMultiplier
import com.baca.shared.domain.loadAutoUpdateEnabled
import com.baca.shared.domain.loadDisplay
import com.baca.shared.domain.loadKeepScreenOn
import com.baca.shared.domain.loadReopenLastBook
import com.baca.shared.domain.loadTtsPitch
import com.baca.shared.domain.loadTtsRate
import com.baca.shared.domain.loadUserFonts
import com.baca.shared.domain.reader.PositionStore
import com.baca.shared.domain.resolveDisplayFont
import com.baca.shared.domain.saveAutoUpdateEnabled
import com.baca.shared.domain.saveDisplay
import com.baca.shared.domain.saveKeepScreenOn
import com.baca.shared.domain.saveReopenLastBook
import com.baca.shared.domain.saveTtsPitch
import com.baca.shared.domain.saveTtsRate
import com.baca.shared.domain.shelfBookCounts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The pages behind the settings menu. */
private enum class SettingsPage(val title: String, val caption: String, val icon: ImageVector) {
    APP("App", "Theme, startup, read aloud, updates", Icons.Outlined.ColorLens),
    LIBRARY("Library", "Shelves, folder, defaults", Icons.Outlined.AutoStories),
    DISPLAY("Reading display", "Font, theme, spacing", Icons.Outlined.TextFields),
    BACKUP("Backup and restore", "Move to another device", Icons.Outlined.Backup),
    ABOUT("About Baca", "Version $APP_VERSION, updates", Icons.Outlined.Info),
}

/**
 * App settings (TECH 10.4): a menu of pages, each opened with a tap. The reading
 * display page edits the same store as the reader's Display sheet, so there is
 * one source of truth; the reader picks changes up on its next open.
 */
@Composable
internal fun SettingsScreen(
    store: PositionStore,
    onBack: () -> Unit,
    appTheme: AppThemeChoice = AppThemeChoice.SYSTEM,
    onAppThemeChange: (AppThemeChoice) -> Unit = {},
    /** shown name of the library folder, null when books live inside Baca */
    libraryFolderLabel: String? = null,
    scanning: Boolean = false,
    scanError: String? = null,
    onChooseLibraryFolder: () -> Unit = {},
    onRescan: () -> Unit = {},
    books: List<LibraryBook> = emptyList(),
    shelves: List<String> = emptyList(),
    librarySort: LibrarySort = LibrarySort.ADDED,
    onLibrarySortChange: (LibrarySort) -> Unit = {},
    groupBySeries: Boolean = false,
    onToggleGroupBySeries: () -> Unit = {},
    onCreateShelf: (String) -> Unit = {},
    onRenameShelf: (String, String) -> Unit = { _, _ -> },
    onDeleteShelf: (String) -> Unit = {},
    onMoveShelf: (String, Int) -> Unit = { _, _ -> },
    onToggleBookShelf: (BookRow, String) -> Unit = { _, _ -> },
    backupBusy: Boolean = false,
    /** result of the last backup or restore, shown under the buttons */
    backupMessage: String? = null,
    onCreateBackup: () -> Unit = {},
    onRestoreBackup: () -> Unit = {},
    checkForUpdate: suspend () -> UpdateStatus = {
        withContext(Dispatchers.IO) { checkForUpdate(APP_VERSION) { fetchLatestReleaseJson() } }
    },
) {
    var display by remember { mutableStateOf(store.loadDisplay()) }
    var page by remember { mutableStateOf<SettingsPage?>(null) }
    LaunchedEffect(display) { store.saveDisplay(display) }
    val storeDir = rememberBookStoreDir()
    val scope = rememberCoroutineScope()
    var userFonts by remember(store) { mutableStateOf(store.loadUserFonts()) }
    val pickFont = rememberFontPicker { path ->
        if (path != null) {
            scope.launch {
                val updated = withContext(Dispatchers.IO) { importUserFontFile(path, storeDir, store) }
                userFonts = updated
                updated.lastOrNull()?.let { display = display.copy(font = "$USER_FONT_PREFIX${it.id}") }
            }
        }
    }
    val deleteFont: (String) -> Unit = { id ->
        scope.launch {
            val updated = withContext(Dispatchers.IO) { deleteUserFontFile(id, storeDir, store) }
            userFonts = updated
            display = resolveDisplayFont(display, updated)
        }
    }
    // back from a page returns to the menu, not to the library
    PlatformBackHandler(enabled = page != null) { page = null }
    val open = page
    SettingsFrame(
        title = open?.title ?: "Settings",
        onBack = if (open == null) onBack else ({ page = null }),
    ) {
        when (open) {
            null -> SettingsPage.entries.forEach { entry -> MenuRow(entry) { page = entry } }
            SettingsPage.APP -> {
                var reopenLastBook by remember(store) { mutableStateOf(store.loadReopenLastBook()) }
                var keepScreenOn by remember(store) { mutableStateOf(store.loadKeepScreenOn()) }
                var ttsRate by remember(store) { mutableStateOf(store.loadTtsRate()) }
                var ttsPitch by remember(store) { mutableStateOf(store.loadTtsPitch()) }
                var autoCheck by remember(store) { mutableStateOf(store.loadAutoUpdateEnabled()) }

                SettingsSection("APP THEME") {
                    SegmentedRow(
                        options = AppThemeChoice.entries.map { it.key to it.label },
                        selected = appTheme.key,
                    ) { key -> onAppThemeChange(AppThemeChoice.of(key)) }
                }
                SettingsSection("STARTUP") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Open Library", !reopenLastBook) {
                            reopenLastBook = false
                            store.saveReopenLastBook(false)
                        }
                        ChoiceChip("Reopen last book", reopenLastBook) {
                            reopenLastBook = true
                            store.saveReopenLastBook(true)
                        }
                    }
                }
                SettingsSection("READING") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Keep screen on: On", keepScreenOn) {
                            keepScreenOn = true
                            store.saveKeepScreenOn(true)
                        }
                        ChoiceChip("Off", !keepScreenOn) {
                            keepScreenOn = false
                            store.saveKeepScreenOn(false)
                        }
                    }
                }
                SettingsSection("READ ALOUD") {
                    TtsStepperRow(
                        label = "Speech rate",
                        value = ttsRate,
                        onDecrease = {
                            ttsRate = clampTtsMultiplier(ttsRate - TTS_STEP)
                            store.saveTtsRate(ttsRate)
                        },
                        onIncrease = {
                            ttsRate = clampTtsMultiplier(ttsRate + TTS_STEP)
                            store.saveTtsRate(ttsRate)
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    TtsStepperRow(
                        label = "Pitch",
                        value = ttsPitch,
                        onDecrease = {
                            ttsPitch = clampTtsMultiplier(ttsPitch - TTS_STEP)
                            store.saveTtsPitch(ttsPitch)
                        },
                        onIncrease = {
                            ttsPitch = clampTtsMultiplier(ttsPitch + TTS_STEP)
                            store.saveTtsPitch(ttsPitch)
                        },
                    )
                }
                SettingsSection("UPDATES") {
                    Text("Check for updates on startup", style = Type.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Auto-check: On", autoCheck) {
                            autoCheck = true
                            store.saveAutoUpdateEnabled(true)
                        }
                        ChoiceChip("Off", !autoCheck) {
                            autoCheck = false
                            store.saveAutoUpdateEnabled(false)
                        }
                    }
                }
            }
            SettingsPage.LIBRARY -> {
                LibrarySettingsContent(
                    libraryFolderLabel = libraryFolderLabel,
                    scanning = scanning,
                    scanError = scanError,
                    onChooseLibraryFolder = onChooseLibraryFolder,
                    onRescan = onRescan,
                    books = books,
                    shelves = shelves,
                    librarySort = librarySort,
                    onLibrarySortChange = onLibrarySortChange,
                    groupBySeries = groupBySeries,
                    onToggleGroupBySeries = onToggleGroupBySeries,
                    onCreateShelf = onCreateShelf,
                    onRenameShelf = onRenameShelf,
                    onDeleteShelf = onDeleteShelf,
                    onMoveShelf = onMoveShelf,
                    onToggleBookShelf = onToggleBookShelf,
                )
            }
            SettingsPage.DISPLAY -> {
                DisplayContent(
                    display = display,
                    scrollable = false,
                    userFonts = userFonts,
                    onImportFont = pickFont,
                    onDeleteFont = deleteFont,
                ) { display = it }
            }
            SettingsPage.BACKUP -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoiceChip("Create backup", !backupBusy, onCreateBackup)
                    ChoiceChip("Restore…", false, onRestoreBackup)
                }
                (if (backupBusy) "Working…" else backupMessage)?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Text(message, style = Type.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Restoring replaces this device's data, after saving the old as before-restore.zip.",
                    style = Type.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SettingsPage.ABOUT -> AboutContent(checkForUpdate)
        }
    }
}

/** Back arrow beside the page title, then a scrolling body, centred and capped in width so desktop windows stay readable. */
@Composable
private fun SettingsFrame(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 24.dp)) {
            Row(
                Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
                Text(title, style = Type.screenTitle)
            }
            Spacer(Modifier.height(20.dp))
            content()
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** A labelled group of controls: small muted label, then the controls, no box. */
@Composable
private fun SettingsSection(label: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(label, style = Type.sectionLabel, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** One line of the menu: tinted icon, the page and what it holds. */
@Composable
private fun MenuRow(page: SettingsPage, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(page.title, style = Type.cardTitle)
            Text(page.caption, style = Type.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TtsStepperRow(
    label: String,
    value: Float,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Type.body)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(
                onClick = onDecrease,
                enabled = value > TTS_MIN + 0.01f,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("−", fontWeight = FontWeight.Bold)
            }
            Text(formatTtsMultiplier(value), style = Type.body, fontWeight = FontWeight.Medium)
            TextButton(
                onClick = onIncrease,
                enabled = value < TTS_MAX - 0.01f,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("+", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibrarySettingsContent(
    libraryFolderLabel: String?,
    scanning: Boolean,
    scanError: String?,
    onChooseLibraryFolder: () -> Unit,
    onRescan: () -> Unit,
    books: List<LibraryBook>,
    shelves: List<String>,
    librarySort: LibrarySort,
    onLibrarySortChange: (LibrarySort) -> Unit,
    groupBySeries: Boolean,
    onToggleGroupBySeries: () -> Unit,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (String, String) -> Unit,
    onDeleteShelf: (String) -> Unit,
    onMoveShelf: (String, Int) -> Unit,
    onToggleBookShelf: (BookRow, String) -> Unit,
) {
    var newShelfOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var assignTarget by remember { mutableStateOf<String?>(null) }
    val counts = remember(shelves, books) { shelfBookCounts(shelves, books.map { it.shelves }) }

    SettingsSection("LIBRARY SUMMARY") {
        val countLabel = "${books.size} ${if (books.size == 1) "book" else "books"}"
        val storageLabel = if (libraryFolderLabel != null) "Folder: $libraryFolderLabel" else "Stored in Baca"
        Text(
            "$countLabel · $storageLabel",
            style = Type.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    SettingsSection("LIBRARY FOLDER") {
        Text(
            when {
                scanning -> "Scanning…"
                scanError != null -> "Can't read $libraryFolderLabel: $scanError"
                else -> libraryFolderLabel ?: "Not set"
            },
            style = Type.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceChip(if (libraryFolderLabel == null) "Choose folder" else "Change folder", true, onChooseLibraryFolder)
            if (libraryFolderLabel != null) ChoiceChip("Rescan", false, onRescan)
        }
    }

    SettingsSection("DEFAULTS") {
        Text("Default sort order", style = Type.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibrarySort.entries.forEach { option ->
                ChoiceChip(option.label, option == librarySort) { onLibrarySortChange(option) }
            }
        }
        Spacer(Modifier.height(12.dp))
        ChoiceChip("Group by series", groupBySeries, onToggleGroupBySeries)
    }

    SettingsSection("SHELVES") {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (shelves.isEmpty()) "No shelves yet." else "${shelves.size} ${if (shelves.size == 1) "shelf" else "shelves"}",
                style = Type.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = { newShelfOpen = true },
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text("+ New shelf", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        if (shelves.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                shelves.forEachIndexed { index, shelf ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    val bookCount = counts[shelf] ?: 0
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { assignTarget = shelf }
                            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(shelf, style = Type.body, fontWeight = FontWeight.Medium)
                            Text(
                                "$bookCount ${if (bookCount == 1) "book" else "books"} · Tap to assign",
                                style = Type.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onMoveShelf(shelf, -1) },
                            enabled = index > 0,
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move $shelf up")
                        }
                        IconButton(
                            onClick = { onMoveShelf(shelf, 1) },
                            enabled = index < shelves.lastIndex,
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move $shelf down")
                        }
                        IconButton(onClick = { renameTarget = shelf }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Rename $shelf")
                        }
                        IconButton(onClick = { deleteTarget = shelf }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Delete $shelf",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (newShelfOpen) {
        NewShelfDialog(
            existingShelves = shelves,
            onDismiss = { newShelfOpen = false },
            onCreate = { name ->
                onCreateShelf(name)
                newShelfOpen = false
            },
        )
    }

    renameTarget?.let { oldName ->
        NewShelfDialog(
            initialName = oldName,
            title = "Rename shelf",
            confirmLabel = "Save",
            existingShelves = shelves,
            excludingName = oldName,
            onDismiss = { renameTarget = null },
            onCreate = { newName ->
                onRenameShelf(oldName, newName)
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete shelf?") },
            text = { Text("Delete \"$target\"? Books in this shelf stay in your library.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteShelf(target)
                    deleteTarget = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }

    assignTarget?.let { shelf ->
        AssignShelfBooksDialog(
            shelf = shelf,
            books = books,
            onToggleBook = { row -> onToggleBookShelf(row, shelf) },
            onDismiss = { assignTarget = null },
        )
    }
}

@Composable
private fun AssignShelfBooksDialog(
    shelf: String,
    books: List<LibraryBook>,
    onToggleBook: (BookRow) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Books in $shelf") },
        text = {
            if (books.isEmpty()) {
                Text(
                    "Your library has no books yet.",
                    style = Type.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    books.forEach { lib ->
                        val inShelf = lib.shelves.any { it.equals(shelf, ignoreCase = true) }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleBook(lib.row) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = inShelf,
                                onCheckedChange = { onToggleBook(lib.row) },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    lib.row.title,
                                    style = Type.body,
                                    fontWeight = if (inShelf) FontWeight.Bold else FontWeight.Normal,
                                )
                                if (lib.row.author.isNotBlank()) {
                                    Text(
                                        lib.row.author,
                                        style = Type.caption,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
