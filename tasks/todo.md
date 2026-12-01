# Tasks: Manage Shelves and Library in Settings

- [x] Task 1: Add pure shelf helpers (`moveShelf`, `validateShelfName`, `shelfBookCounts`) and unit tests
  - Acceptance: `Shelves.kt` implements `moveShelf`, `validateShelfName`, and `shelfBookCounts`; `ShelvesTest.kt` covers reordering bounds, duplicate/blank validation, and case-insensitive book counts.
  - Verify: `./gradlew :shared:jvmTest`
  - Files: `shared/src/commonMain/kotlin/com/baca/shared/domain/Shelves.kt`, `shared/src/jvmTest/kotlin/com/baca/shared/domain/ShelvesTest.kt`

- [x] Task 2: Add inline validation to `NewShelfDialog` and pass `existingShelves` from Library & BookDetail
  - Acceptance: `NewShelfDialog` shows an inline error for blank or duplicate shelf names and keeps the dialog open until valid or cancelled.
  - Verify: Compiles and passes `LibraryOrganizationTest`
  - Files: `composeApp/src/commonMain/kotlin/com/baca/app/ui/BookDetailScreen.kt`, `composeApp/src/commonMain/kotlin/com/baca/app/ui/LibraryScreen.kt`

- [x] Task 3: Add `SettingsPage.LIBRARY` ("Library & shelves") to `SettingsScreen.kt` and wire in `App.kt`
  - Acceptance: Settings has **Library & shelves** with library summary, library folder controls, default sort & group-by-series toggles, and full shelf management (create, rename, reorder ↑/↓, delete with confirmation, and tap-to-assign-books checklist dialog).
  - Verify: `./gradlew :composeApp:compileKotlinDesktop :composeApp:compileAndroidMain`
  - Files: `composeApp/src/commonMain/kotlin/com/baca/app/ui/SettingsScreen.kt`, `composeApp/src/commonMain/kotlin/com/baca/app/App.kt`

- [x] Task 4: Update `SettingsScreenTest.kt` and `docs/TECH.md`, and run full verification
  - Acceptance: `SettingsScreenTest.kt` covers Library & shelves navigation, folder controls, shelf CRUD/reorder, duplicate validation, and book assignment; `docs/TECH.md` reflects the updated Settings pages.
  - Verify: `./gradlew :shared:jvmTest :composeApp:desktopTest :composeApp:compileAndroidMain`
  - Files: `composeApp/src/desktopTest/kotlin/com/baca/app/ui/SettingsScreenTest.kt`, `docs/TECH.md`
