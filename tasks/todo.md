# Tasks: Reader & Library UX Improvements

- [x] Task 1: Direct reading from Library & smart Back navigation
  - Acceptance: Tapping a book in `LibraryScreen` calls `onResume`; long-press → `Book details` calls `onOpen`; Back from Reader returns to Library (or Book detail when opened from Book detail).
  - Verify: `./gradlew :composeApp:desktopTest --tests "com.baca.app.ui.*"`
  - Files: `composeApp/src/commonMain/kotlin/com/baca/app/ui/LibraryScreen.kt`, `composeApp/src/commonMain/kotlin/com/baca/app/App.kt`, `composeApp/src/desktopTest/kotlin/com/baca/app/ui/LibraryScreenTest.kt`

- [x] Task 2: Cleaner Reader top bar with Contents list icon & phone `⋮` overflow menu
  - Acceptance: Contents uses `Icons.AutoMirrored.Filled.List`; narrow widths group Search, Read aloud, and Book details in `⋮` overflow menu; desktop keeps them directly in the top bar.
  - Verify: `./gradlew :composeApp:desktopTest --tests "com.baca.app.reader.SearchTest" --tests "com.baca.app.reader.ReadAloudTest" --tests "com.baca.app.reader.TopBarTitleTest"`
  - Files: `composeApp/src/commonMain/kotlin/com/baca/app/reader/ReaderScreen.kt`, `composeApp/src/desktopTest/kotlin/com/baca/app/reader/SearchTest.kt`, `composeApp/src/desktopTest/kotlin/com/baca/app/reader/ReadAloudTest.kt`

- [x] Task 3: Organize `DisplayContent` into Text / Layout / More tabs
  - Acceptance: `DisplayContent` shows Text, Layout, and More tabs; switching tabs reveals the right sections in both Reader Display sheet and Settings → Reading display.
  - Verify: `./gradlew :composeApp:desktopTest --tests "com.baca.app.ui.*"`
  - Files: `composeApp/src/commonMain/kotlin/com/baca/app/reader/DisplayContent.kt`, `composeApp/src/desktopTest/kotlin/com/baca/app/ui/SettingsScreenTest.kt`

- [x] Task 4: Update `docs/TECH.md`, mark spec implemented, and run full verification
  - Acceptance: `docs/TECH.md` reflects direct Library open, phone overflow menu, and tabbed Display settings; `:shared:jvmTest`, `:composeApp:desktopTest` (UI & touched reader tests), and `:composeApp:compileAndroidMain` pass.
  - Verify: `./gradlew :shared:jvmTest :composeApp:desktopTest --tests "com.baca.app.ui.*" --tests "com.baca.app.reader.SearchTest" --tests "com.baca.app.reader.ReadAloudTest" --tests "com.baca.app.reader.TopBarTitleTest" :composeApp:compileAndroidMain`
  - Files: `docs/TECH.md`, `SPEC-reader-library-ux.md`
