# Spec: Manage Shelves and Library in Settings — V1

Status: implemented

## Objective
Give users a dedicated **Library & shelves** page inside **Settings** to manage custom shelves (create, rename, reorder, delete, assign books, and view book counts) and library configuration (library folder, rescan, default sort order, group by series, and library summary) in one place.

### User Stories
- As a reader, I can open **Settings → Library & shelves** to see a summary of my library, manage my library folder, and configure default sort order and series grouping.
- As a reader, I can view all custom shelves with their book counts, create new shelves, rename or delete shelves (with confirmation), and reorder shelves (↑ / ↓).
- As a reader, I can tap a shelf in Settings to open a checklist of all books in my library and assign/unassign multiple books to that shelf at once.
- As a reader, when creating or renaming a shelf with a blank or duplicate name, I see an inline validation error instead of it failing silently.

## Tech Stack
- Kotlin 2.4 (Kotlin Multiplatform)
- Compose Multiplatform 1.12 (Material 3)
- SQLDelight 2.4 (`settings_local` via `PositionStore` / `DbPositionStore`)
- Okio, kotlinx.serialization

## Commands
```bash
./gradlew :shared:jvmTest                  # shared domain unit tests
./gradlew :composeApp:desktopTest          # Compose UI tests (headless)
./gradlew :composeApp:compileAndroidMain   # Android compilation check
```

## Project Structure
- `shared/src/commonMain/kotlin/com/baca/shared/domain/Shelves.kt` → Pure shelf helpers (`moveShelf`, `shelfBookCounts`, `shelfValidationError`, etc.) & `PositionStore` extensions
- `shared/src/jvmTest/kotlin/com/baca/shared/domain/ShelvesTest.kt` → Domain unit tests for shelf operations
- `composeApp/src/commonMain/kotlin/com/baca/app/ui/BookDetailScreen.kt` → Shared `NewShelfDialog` with inline validation
- `composeApp/src/commonMain/kotlin/com/baca/app/ui/SettingsScreen.kt` → `SettingsPage.LIBRARY` ("Library & shelves"), shelf management rows, book assignment dialog, library defaults & folder
- `composeApp/src/commonMain/kotlin/com/baca/app/App.kt` → Wires shelves, books, sort/series defaults, and `libraryTick` into `SettingsScreen`
- `composeApp/src/desktopTest/kotlin/com/baca/app/ui/SettingsScreenTest.kt` → UI tests for Library & shelves in Settings
- `docs/TECH.md` → Updated Settings & Library documentation

## Code Style
- Pure domain functions in `shared/domain/` (no Compose, no IO, no wall clock reads).
- State-hoisted composables in `composeApp/ui/` with `44.dp` minimum touch targets and `MaterialTheme.colorScheme` tokens.

## Testing Strategy
- **Domain (`shared/src/jvmTest`)**: Unit tests in `ShelvesTest.kt` for `moveShelf`, `shelfBookCounts`, and `validateShelfName`.
- **UI (`composeApp/src/desktopTest`)**: Compose UI tests in `SettingsScreenTest.kt` for navigating to **Library & shelves**, creating/renaming/reordering/deleting shelves, inline duplicate validation, assigning books to a shelf, and toggling library defaults/folder.

## Boundaries
- **Always:**
  - Keep business logic in `shared/domain/` and UI state/rendering in `composeApp/`.
  - Update `docs/TECH.md` when Settings structure or shelf behavior changes.
  - Run `:shared:jvmTest`, `:composeApp:desktopTest`, and `:composeApp:compileAndroidMain` before finishing.
  - Use `44.dp` minimum touch targets and `MaterialTheme.colorScheme.error` for destructive actions.
- **Ask first:**
  - Any SQLDelight schema changes to existing tables.
  - Adding new dependencies.
- **Never:**
  - Modify book files on disk when managing shelves or library settings.
  - Delete user books when deleting a shelf.

## Success Criteria
1. **Settings** has a **Library & shelves** row (`SettingsPage.LIBRARY`), while **App** holds **App theme**.
2. **Library & shelves** shows a library summary (book count + storage), **Library folder** (choose/change/rescan), **Default sort**, and **Group by series** toggle.
3. **Shelves** section lists all shelves with book counts, `+ New shelf`, and per-shelf **Move up/down**, **Rename**, **Delete** (with confirmation), and **Assign books** (tap shelf row → multi-select book checklist dialog).
4. `NewShelfDialog` (shared across Library, Book detail, and Settings) displays an inline error for blank or duplicate shelf names.
5. `:shared:jvmTest`, `:composeApp:desktopTest`, and `:composeApp:compileAndroidMain` pass.

## Out of Scope (Deferred)
- Drag-and-drop shelf reordering.
- Deleting book files from disk via Settings.
