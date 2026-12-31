# Avengers Notepad

**Professional Offline-First Android Notepad Application**  
Developed by **Cartoon.inc 🇮🇳**

- **Package ID:** `com.cartooninc.avengersnotepad`
- **Language:** Java (100% native Android)
- **UI:** XML Layouts + Material Components (Material 3)
- **Database:** SQLiteOpenHelper (10 normalized tables, foreign keys, indexes, transactions)
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** Android 15 (API 35)
- **Network:** Zero `INTERNET` permission — 100% offline-first

## Features

- **Home Dashboard:** List/Grid views, live statistics strip, filter chips (All, Pinned, Favorites, Checklists, Voice, Locked), sorting, navigation drawer, speed-dial FAB, Archive & Trash.
- **Advanced Rich-Text Note Editor:** Bold, italic, underline, strikethrough, headings & font sizes, text & highlight colors, alignment (left/center/right), bulleted & numbered lists, interactive checklists, hyperlinks, quotes, monospace code, undo/redo, live word & character counts, debounced autosave, manual save, revision history, and state preservation on rotation.
- **Quick Notes & Share Target:** Fast note creation and `ACTION_SEND` (`text/plain`) support from other apps.
- **Folders, Categories & Tags:** Custom colored folders (with nested `parent_id` support), safe folder deletion (never deletes notes), 8 default categories + custom categories, and note tagging.
- **Instant Local Search:** Search titles, content, folders, categories, and tags with highlighted matches, filter chips, and persistent search history.
- **Checklists & To-Do Screen:** In-note checklists with progress bar, reorder up/down, plus a dedicated cross-note To-Do dashboard.
- **Real Reminders & Notifications:** `AlarmManager` scheduling with repeat rules (One-time, Daily, Weekly, Monthly), `BootReceiver` rescheduling, and proper Android 13+ notification permission handling.
- **Voice Notes:** Genuine AAC/M4A recording via `MediaRecorder` with pause/resume, playback speed control (0.75x–2.0x), rename, share, and delete.
- **Attachments (SAF):** Multiple images, PDFs, TXT, DOCX, and documents via Android Storage Access Framework with preview, open, rename, share, and remove.
- **Privacy & Security:** Salted PBKDF2-HMAC-SHA256 PIN hashing (never plain text), `BiometricPrompt` unlock, optional `FLAG_SECURE`, recovery Q&A, and genuine **AES-256-GCM** encryption via Android Keystore for locked note content.
- **Import, Export & Backup:** Plain text (`.txt`), Markdown (`.md`), PDF (`.pdf` via `PdfDocument`), validated full JSON backup & restore, and native Android Sharesheet.
- **Settings (All Persistent):** Theme (Light/Dark/System), default color, font size, sorting, autosave interval, reminders, privacy, app lock, backup/restore, storage stats, accessibility, onboarding replay, and Reset to Defaults.

## Original Branding

All icons, logos, themes, and graphics are original geometric vector artwork created for **Avengers Notepad** by **Cartoon.inc 🇮🇳**. No copyrighted third-party logos or characters are used.

## Project Structure

```
Avengers-Notepad/
├── app/
│   ├── src/main/java/com/cartooninc/avengersnotepad/
│   ├── src/main/res/
│   ├── src/test/
│   ├── AndroidManifest.xml
│   └── build.gradle
├── src/
│   ├── Avengers-Notepad-release.apk
│   └── INSTALL-APK.txt
├── .github/workflows/android-release.yml
├── gradle/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── README.md
└── BUILD.md
```

## Build & Release

See [BUILD.md](BUILD.md) for local build instructions, unit testing, secure keystore setup, and GitHub Actions automated releases.
