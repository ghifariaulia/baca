# Spec: App Settings — V1

Status: implemented

## Objective
Expand **Settings → App** beyond just **App theme** to hold all device-local, app-wide preferences: startup behavior, keep-screen-on while reading, read-aloud (TTS) rate & pitch defaults, and automatic update checks.

## Stored Keys (`settings_local`)
- `app_theme`: `"system"` | `"light"` | `"dark"` (existing)
- `reopen_last_book`: `"1"` | `"0"` (default `false` — open Library)
- `keep_screen_on`: `"1"` | `"0"` (default `true` — keep screen awake while reading)
- `tts_rate`: Float string in `0.5f..2.0f` (default `1.0f`, 0.1× steps)
- `tts_pitch`: Float string in `0.5f..2.0f` (default `1.0f`, 0.1× steps)
- `auto_update_enabled`: `"1"` | `"0"` (existing, moved UI control from About Baca to App)

## Success Criteria
1. **Settings → App** provides controls for App theme, Startup (Open Library vs. Reopen last book), Keep screen on while reading, Read aloud (Speech rate & Pitch steppers), and Updates (Auto-check On/Off).
2. **About Baca** keeps the manual **Check for updates** button, source, acknowledgements, and fonts, without the duplicate auto-check toggle.
3. On startup (when no `initialBookPath` is passed and `reopen_last_book` is enabled), Baca opens the most recently read unfinished book.
4. `ReaderScreen` and `CbzScreen` keep the screen on on Android (`FLAG_KEEP_SCREEN_ON`) when `keep_screen_on` is enabled and clear it on exit.
5. `rememberSpeech` applies `tts_rate` on Android and macOS (`say -r`), and `tts_pitch` on Android.
6. `:shared:jvmTest`, `:composeApp:desktopTest`, and `:composeApp:compileAndroidMain` pass.
