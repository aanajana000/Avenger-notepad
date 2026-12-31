# Avengers Notepad 2.0.0

**Official Redesigned Offline-First Android Notepad Application**  
Developed by **Cartoon.inc 🇮🇳**

- **Package ID:** `com.cartooninc.avengersnotepad`
- **Version:** `2.0.0` (`versionCode: 2` — preserves v1.0.0 data & signing identity!)
- **Website (GitHub Pages):** https://aanajana000.github.io/Avenger-notepad/
  - About: https://aanajana000.github.io/Avenger-notepad/about.html
  - Privacy Policy: https://aanajana000.github.io/Avenger-notepad/privacy-policy.html
  - Terms & Conditions: https://aanajana000.github.io/Avenger-notepad/terms-and-conditions.html
  - Contact: https://aanajana000.github.io/Avenger-notepad/contact.html
- **Stack:** Java 17 target, XML Layouts, Material 3, AndroidX, `SQLiteOpenHelper` (v2 migration), ViewBinding, SAF (`minSdk 24`, `targetSdk 35`)
- **Network:** Zero `INTERNET` permission — 100% offline-first (docs open via external browser intents, no WebView)

## What's New in v2.0.0

- **Complete UI Redesign:** Personalized dark-navy gradient greeting hero card, quick-actions bar (Note, To-Do, Templates, Calendar, Voice, Camera), customizable dashboard visibility, refined stats strip, and modern Material 3 cards.
- **Bulk Multi-Select Mode:** Long-press notes to multi-select, select all, pin, favorite, move to folder, recolor, archive, trash, or selectively export.
- **Productivity Templates:** 8 built-in templates (Daily Journal, Personal Diary, Daily Planner, Meeting Notes, Study Notes, Shopping List, Weekly Goals, Quick Idea Card) + custom user template CRUD.
- **Calendar Notes:** Interactive `CalendarView` screen to browse and create date-linked entries for any date.
- **Camera Photo Capture:** Optional `CAMERA` permission + `TakePicture` with `FileProvider` for instant photo attachments.
- **Duplicate Note & Recently Opened:** One-tap note duplication and `last_opened_at` tracking.
- **Enhanced Search:** Filter by Pinned Only, Favorites Only, and Date Range (Any / Today / 7d / 30d) plus title, content, folder, category, and tags.
- **Auto-Lock Timeout:** Configurable lock timeout (`Immediate`, `1m`, `5m`, `15m`, `30m`) with `ActivityLifecycleCallbacks`.
- **Safe Database v1 → v2 Migration:** Non-destructive `ALTER TABLE` + `templates` table + `PRAGMA integrity_check` in Settings.
- **Duplicate-Safe Backup & SQLite Copy:** Full `.db` database backup + schema-validated JSON restore with duplicate detection (`RestoreResult`).
- **Official Website:** Responsive dark-navy GitHub Pages site (`docs/`) deployed via `.github/workflows/pages.yml`.

## Documentation & Releases

- [BUILD.md](BUILD.md) — build, testing, keystore, and CI/CD guide
- [src/INSTALL-APK.txt](src/INSTALL-APK.txt) — APK verification & installation guide
- [GitHub Releases](https://github.com/aanajana000/Avenger-notepad/releases)
