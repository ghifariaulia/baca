# Plan: Reader & Library UX Improvements

## Architecture & Components

1. **Direct Reading from Library & Smart Back Navigation (`LibraryScreen.kt`, `App.kt`)**
   - `BookCell` tap invokes `onResume(lib.row)` (opens Reader directly), while long-press/right-click menu keeps `Book details` (`onOpen(lib.row)`).
   - `Screen.Reader` carries `returnToDetail: Boolean = false` (set `true` only when opened from `Screen.Detail`).
   - `ReaderScreen` and `CbzScreen` `onBack` returns to `Screen.Detail(row)` if `returnToDetail`, else `Screen.Library`.
   - `ReaderScreen` accepts `onBookDetails: (() -> Unit)? = null` so users can open Book details directly from inside the Reader.

2. **Cleaner Reader Top Bar (`ReaderScreen.kt`)**
   - Replace `Icons.Filled.FormatAlignJustify` with `Icons.AutoMirrored.Filled.List` for Contents.
   - Use `isDesktop` (`maxWidth >= 900.dp`) to decide top bar density:
     - Wide (`isDesktop`): Back, Bookmark, Read aloud (if `speech != null`) on left; Title centered; Search, Contents, Display (`Aa`), and Book details (if `onBookDetails != null`) on right.
     - Narrow (`!isDesktop`): Back, Bookmark on left; Title centered; Contents, Display (`Aa`), and `⋮` (`Icons.Filled.MoreVert`, `"More options"`) overflow menu on right containing Search, Read aloud / Stop reading aloud (if `speech != null`), and Book details (if `onBookDetails != null`).

3. **Tabbed Display Settings (`DisplayContent.kt`)**
   - Add `DisplayTab`: `TEXT("Text")`, `LAYOUT("Layout")`, `MORE("More")` using `SegmentedRow` at the top of `DisplayContent`.
   - **Text**: Font size, Font (including custom fonts), Reading theme, Brightness (when supported).
   - **Layout**: Line spacing, Side/Top/Bottom margins, Columns, Flow, Page animation.
   - **More**: Direction, Page turn & Full screen (when supported), Tap zones, Volume keys (when supported), Advanced (Custom CSS, Find and replace), and footer caption.

4. **Tests & Docs**
   - Update `LibraryScreenTest.kt`, `SearchTest.kt`, `ReadAloudTest.kt` (if narrow-width), and add new tests for tabbed `DisplayContent`, Reader overflow menu, and Library direct-open.
   - Update `docs/TECH.md`.
