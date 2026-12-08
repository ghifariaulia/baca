# Spec: Reader & Library UX Improvements — V1

Status: implemented

## Objective
Make reading and navigating Baca feel immediate and uncluttered by removing unnecessary taps to start reading, decluttering the Reader top bar on phones, and organizing Display settings into scannable tabs.

### User Stories
- As a reader, tapping any book card in **Library** opens the **Reader** immediately instead of going through Book detail first.
- As a reader, pressing **Back** from the **Reader** returns me to where I came from (**Library** if opened from Library/startup, or **Book detail** if opened from Book detail).
- As a reader, I can still reach **Book details** via the book's long-press/right-click menu in Library, or from inside the Reader (**Book details** action).
- As a phone reader, the Reader top bar stays readable and uncluttered: **Back**, **Title**, **Bookmark**, **Contents** (clear list icon), **Display (`Aa`)**, and a **`⋮` overflow menu** containing **Search**, **Read aloud** (when available), and **Book details**. On wide desktop screens, those actions remain directly accessible in the top bar.
- As a reader, opening **Display settings** (`Aa` or Settings → Reading display) shows **Text**, **Layout**, and **More** tabs so font size, font, theme, and brightness are immediately visible without scrolling.

## Tech Stack
- Kotlin 2.4 (Kotlin Multiplatform)
- Compose Multiplatform 1.12 (Material 3)
- SQLDelight 2.4 (`settings_local` via `PositionStore`)

## Commands
```bash
./gradlew :shared:jvmTest                                     # shared domain unit tests
./gradlew :composeApp:desktopTest --tests "com.baca.app.ui.*" # UI tests
./gradlew :composeApp:desktopTest                             # full desktop Compose tests
./gradlew :composeApp:compileAndroidMain                      # Android compilation check
```

## Project Structure
- `composeApp/src/commonMain/kotlin/com/baca/app/App.kt` → Screen navigation (`Screen.Reader` return destination, Library tap → Reader, Reader → Book detail)
- `composeApp/src/commonMain/kotlin/com/baca/app/ui/LibraryScreen.kt` → `BookCell` tap invokes `onResume` (Reader), context menu still offers `Book details` (`onOpen`)
- `composeApp/src/commonMain/kotlin/com/baca/app/reader/ReaderScreen.kt` → Top bar icon (`Icons.AutoMirrored.Filled.List`), narrow-screen `⋮` overflow menu, `onBookDetails` callback
- `composeApp/src/commonMain/kotlin/com/baca/app/reader/DisplayContent.kt` → Tabbed layout (**Text** / **Layout** / **More**)
- `composeApp/src/desktopTest/kotlin/com/baca/app/ui/` & `reader/` → UI & reader tests
- `docs/TECH.md` → Updated Reader, Display settings, and Library flow documentation

## Code Style
- State-hoisted Compose UI in `composeApp/` with `44.dp` minimum touch targets and `MaterialTheme.colorScheme` tokens.
- Keep existing `contentDescription` labels intact where tests rely on them (e.g. `"Contents"`, `"Display settings"`, `"Search"`, `"Read aloud"`, `"More options"`).
- Example:
```kotlin
private enum class DisplayTab(val label: String) { TEXT("Text"), LAYOUT("Layout"), MORE("More") }
```

## Testing Strategy
- **Library & Navigation (`composeApp/src/desktopTest`)**:
  - Verify tapping a book in `LibraryScreen` triggers `onResume` (direct read), while long-press → `Book details` triggers `onOpen`.
  - Verify `Screen.Reader` back navigation returns to `Library` when opened from Library, and `Detail` when opened from Book detail.
- **Reader Top Bar & Display Tabs (`composeApp/src/desktopTest`)**:
  - Verify `DisplayContent` shows **Text**, **Layout**, and **More** tabs and switching tabs reveals each group's controls.
  - Verify existing reader tests (search, read aloud, contents, display settings, top bar title) still pass, updating any narrow-width test that clicks Search/Read aloud to open the `⋮` overflow menu if needed.

## Boundaries
- **Always:**
  - Keep business logic in `shared/domain/` and UI/navigation in `composeApp/`.
  - Maintain `44.dp` minimum touch targets and accessible `contentDescription` on all icon buttons.
  - Update `docs/TECH.md` to reflect the new Library tap flow, phone overflow menu, and tabbed Display settings.
  - Run `:shared:jvmTest`, `:composeApp:desktopTest`, and `:composeApp:compileAndroidMain` before finishing.
- **Ask first:**
  - Changing any `DisplaySettings` persistence keys or defaults.
  - Adding new dependencies.
- **Never:**
  - Break measuring/drawing agreement between `ReflowLayout` and `ReaderScreen`.
  - Remove or weaken existing tests without updating them for the intended behavior change.

## Success Criteria
1. Tapping a book card in **Library** opens the **Reader** directly; long-press/right-click → **Book details** opens **Book detail**.
2. Pressing **Back** in the **Reader** returns to **Library** when opened from Library/startup, and to **Book detail** when opened from Book detail.
3. The Reader top bar uses `Icons.AutoMirrored.Filled.List` for **Contents**; on narrow/phone widths (`< 900.dp`), **Search**, **Read aloud**, and **Book details** live in a `⋮` overflow menu; on wide/desktop widths, they stay directly in the top bar.
4. `DisplayContent` is organized into **Text**, **Layout**, and **More** tabs in both the Reader's Display sheet and Settings → Reading display.
5. `:shared:jvmTest`, `:composeApp:desktopTest` (for all touched UI/reader tests), and `:composeApp:compileAndroidMain` pass.

## Out of Scope (Deferred)
- Sleep timer for Read aloud.
- Text alignment / hyphenation / auto night theme controls.
- Multi-select batch actions in Library.
- CBZ reader top bar overflow menu (can follow in a small delta if needed).

## Open Questions
1. In **Settings → Reading display**, should `DisplayContent` also use the **Text / Layout / More** tabs (recommended, since it shares `DisplayContent`), or keep all sections expanded in one scroll there?
