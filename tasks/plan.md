# Plan: Manage Shelves and Library in Settings

## Architecture & Components

1. **Domain (`shared/src/commonMain/kotlin/com/baca/shared/domain/Shelves.kt`)**
   - `moveShelf(existing: List<String>, name: String, delta: Int): List<String>` — moves a shelf up (`-1`) or down (`+1`), clamped to bounds.
   - `validateShelfName(existing: List<String>, candidate: String, excluding: String? = null): String?` — returns an error message if blank or duplicate (case-insensitive, excluding `excluding`), or `null` if valid.
   - `shelfBookCounts(shelves: List<String>, bookMemberships: List<List<String>>): Map<String, Int>` — counts how many books belong to each shelf (case-insensitive match).

2. **Shared Dialog Validation (`composeApp/src/commonMain/kotlin/com/baca/app/ui/BookDetailScreen.kt`)**
   - Update `NewShelfDialog` to accept `existingShelves: List<String> = emptyList()` and `excludingName: String? = null`, displaying inline `supportingText` / `isError` via `validateShelfName(...)` instead of silently ignoring invalid/duplicate names.

3. **Settings UI (`composeApp/src/commonMain/kotlin/com/baca/app/ui/SettingsScreen.kt`)**
   - Add `SettingsPage.LIBRARY("Library & shelves", "Shelves, folder, defaults", Icons.Outlined.AutoStories)` between `APP` and `DISPLAY`.
   - Move `LIBRARY FOLDER` from `SettingsPage.APP` to `SettingsPage.LIBRARY`.
   - Add `LIBRARY SUMMARY` (book count + storage label), `DEFAULTS` (sort order selector + Group by series switch/chip), and `SHELVES` (list of shelves with book count, ↑/↓ reorder buttons, Rename, Delete with confirmation, `+ New shelf`, and tap-to-assign-books checklist dialog).

4. **App Wiring (`composeApp/src/commonMain/kotlin/com/baca/app/App.kt`)**
   - Pass library books, shelves, book memberships, `librarySort` / `onSortChange`, `groupBySeries` / `onToggleGroupBySeries`, and shelf CRUD/reorder/toggle callbacks into `SettingsScreen`.

5. **Docs & Tests**
   - Unit tests in `ShelvesTest.kt`.
   - Compose UI tests in `SettingsScreenTest.kt` (update `App` → `Library & shelves` for library folder test, plus add tests for shelf CRUD, reorder, inline validation, book assignment, and defaults).
   - Update `docs/TECH.md` Settings section.

## Verification Checkpoints
- Checkpoint 1: `./gradlew :shared:jvmTest` passes after Task 1.
- Checkpoint 2: `./gradlew :shared:jvmTest :composeApp:desktopTest :composeApp:compileAndroidMain` passes after Tasks 2–5.
