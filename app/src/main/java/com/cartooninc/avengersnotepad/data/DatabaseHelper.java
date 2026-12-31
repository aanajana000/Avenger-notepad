package com.cartooninc.avengersnotepad.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLiteOpenHelper database schema for Avengers Notepad (v2.0.0).
 * Tables: notes, folders, categories, tags, note_tags, attachments,
 * reminders, checklist_items, note_history, user_settings, templates.
 *
 * Safe migration v1 -> v2 preserves ALL existing notes and records.
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "avengers_notepad.db";
    public static final int DB_VERSION = 2;

    public static final String T_NOTES = "notes";
    public static final String T_FOLDERS = "folders";
    public static final String T_CATEGORIES = "categories";
    public static final String T_TAGS = "tags";
    public static final String T_NOTE_TAGS = "note_tags";
    public static final String T_ATTACHMENTS = "attachments";
    public static final String T_REMINDERS = "reminders";
    public static final String T_CHECKLIST_ITEMS = "checklist_items";
    public static final String T_NOTE_HISTORY = "note_history";
    public static final String T_USER_SETTINGS = "user_settings";
    public static final String T_TEMPLATES = "templates";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            db.execSQL("CREATE TABLE " + T_FOLDERS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "parent_id INTEGER, "
                    + "color_hex TEXT DEFAULT '#7C3AED', "
                    + "icon_name TEXT DEFAULT 'folder', "
                    + "sort_order INTEGER DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "updated_at INTEGER NOT NULL, "
                    + "FOREIGN KEY(parent_id) REFERENCES " + T_FOLDERS + "(id) ON DELETE SET NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_CATEGORIES + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL UNIQUE, "
                    + "color_hex TEXT DEFAULT '#7C3AED', "
                    + "icon_name TEXT DEFAULT 'category', "
                    + "is_default INTEGER DEFAULT 0, "
                    + "created_at INTEGER NOT NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_NOTES + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "title TEXT NOT NULL DEFAULT '', "
                    + "content TEXT NOT NULL DEFAULT '', "
                    + "content_html TEXT NOT NULL DEFAULT '', "
                    + "plain_preview TEXT NOT NULL DEFAULT '', "
                    + "folder_id INTEGER, "
                    + "category_id INTEGER, "
                    + "color_key TEXT NOT NULL DEFAULT 'default', "
                    + "accent_color TEXT NOT NULL DEFAULT '#7C3AED', "
                    + "is_pinned INTEGER NOT NULL DEFAULT 0, "
                    + "is_favorite INTEGER NOT NULL DEFAULT 0, "
                    + "is_archived INTEGER NOT NULL DEFAULT 0, "
                    + "is_trashed INTEGER NOT NULL DEFAULT 0, "
                    + "is_locked INTEGER NOT NULL DEFAULT 0, "
                    + "is_encrypted INTEGER NOT NULL DEFAULT 0, "
                    + "is_checklist INTEGER NOT NULL DEFAULT 0, "
                    + "sort_order INTEGER NOT NULL DEFAULT 0, "
                    + "word_count INTEGER NOT NULL DEFAULT 0, "
                    + "char_count INTEGER NOT NULL DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "updated_at INTEGER NOT NULL, "
                    + "trashed_at INTEGER NOT NULL DEFAULT 0, "
                    + "note_type TEXT NOT NULL DEFAULT 'note', "
                    + "note_date INTEGER NOT NULL DEFAULT 0, "
                    + "last_opened_at INTEGER NOT NULL DEFAULT 0, "
                    + "FOREIGN KEY(folder_id) REFERENCES " + T_FOLDERS + "(id) ON DELETE SET NULL, "
                    + "FOREIGN KEY(category_id) REFERENCES " + T_CATEGORIES + "(id) ON DELETE SET NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_TAGS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + "color_hex TEXT DEFAULT '#8B5CF6', "
                    + "created_at INTEGER NOT NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_NOTE_TAGS + " ("
                    + "note_id INTEGER NOT NULL, "
                    + "tag_id INTEGER NOT NULL, "
                    + "PRIMARY KEY(note_id, tag_id), "
                    + "FOREIGN KEY(note_id) REFERENCES " + T_NOTES + "(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY(tag_id) REFERENCES " + T_TAGS + "(id) ON DELETE CASCADE"
                    + ")");

            db.execSQL("CREATE TABLE " + T_ATTACHMENTS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "note_id INTEGER NOT NULL, "
                    + "type TEXT NOT NULL DEFAULT 'file', "
                    + "display_name TEXT NOT NULL, "
                    + "uri_or_path TEXT NOT NULL, "
                    + "mime_type TEXT DEFAULT '', "
                    + "file_size INTEGER NOT NULL DEFAULT 0, "
                    + "duration_ms INTEGER NOT NULL DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "FOREIGN KEY(note_id) REFERENCES " + T_NOTES + "(id) ON DELETE CASCADE"
                    + ")");

            db.execSQL("CREATE TABLE " + T_REMINDERS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "note_id INTEGER NOT NULL, "
                    + "title TEXT NOT NULL DEFAULT '', "
                    + "message TEXT NOT NULL DEFAULT '', "
                    + "trigger_at INTEGER NOT NULL, "
                    + "repeat_rule TEXT NOT NULL DEFAULT 'none', "
                    + "is_active INTEGER NOT NULL DEFAULT 1, "
                    + "notification_id INTEGER NOT NULL DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "FOREIGN KEY(note_id) REFERENCES " + T_NOTES + "(id) ON DELETE CASCADE"
                    + ")");

            db.execSQL("CREATE TABLE " + T_CHECKLIST_ITEMS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "note_id INTEGER NOT NULL, "
                    + "text TEXT NOT NULL DEFAULT '', "
                    + "is_checked INTEGER NOT NULL DEFAULT 0, "
                    + "sort_order INTEGER NOT NULL DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "updated_at INTEGER NOT NULL, "
                    + "FOREIGN KEY(note_id) REFERENCES " + T_NOTES + "(id) ON DELETE CASCADE"
                    + ")");

            db.execSQL("CREATE TABLE " + T_NOTE_HISTORY + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "note_id INTEGER NOT NULL, "
                    + "title TEXT NOT NULL DEFAULT '', "
                    + "content_html TEXT NOT NULL DEFAULT '', "
                    + "plain_content TEXT NOT NULL DEFAULT '', "
                    + "saved_at INTEGER NOT NULL, "
                    + "reason TEXT NOT NULL DEFAULT 'autosave', "
                    + "FOREIGN KEY(note_id) REFERENCES " + T_NOTES + "(id) ON DELETE CASCADE"
                    + ")");

            db.execSQL("CREATE TABLE " + T_USER_SETTINGS + " ("
                    + "key TEXT PRIMARY KEY, "
                    + "value TEXT NOT NULL DEFAULT '', "
                    + "updated_at INTEGER NOT NULL"
                    + ")");

            createTemplatesTableAndSeed(db);
            createIndexes(db);
            seedDefaultCategories(db);
            seedWelcomeContent(db);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_updated ON " + T_NOTES + "(updated_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_flags ON " + T_NOTES + "(is_trashed, is_archived, is_pinned, is_favorite)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_folder ON " + T_NOTES + "(folder_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_category ON " + T_NOTES + "(category_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_type ON " + T_NOTES + "(note_type)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_date ON " + T_NOTES + "(note_date DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_opened ON " + T_NOTES + "(last_opened_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_attachments_note ON " + T_ATTACHMENTS + "(note_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reminders_trigger ON " + T_REMINDERS + "(is_active, trigger_at)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_checklist_note ON " + T_CHECKLIST_ITEMS + "(note_id, sort_order)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_history_note ON " + T_NOTE_HISTORY + "(note_id, saved_at DESC)");
    }

    private void createTemplatesTableAndSeed(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + T_TEMPLATES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "description TEXT DEFAULT '', "
                + "note_type TEXT NOT NULL DEFAULT 'note', "
                + "title_template TEXT NOT NULL DEFAULT '', "
                + "body_template TEXT NOT NULL DEFAULT '', "
                + "color_key TEXT NOT NULL DEFAULT 'default', "
                + "is_custom INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL"
                + ")");

        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + T_TEMPLATES + " WHERE is_custom = 0", null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) return;
        }

        long now = System.currentTimeMillis();
        String[][] builtIn = {
                {"Daily Journal", "Reflect on your day, wins, and gratitude.", "journal", "Daily Journal",
                        "Mood: \n\nTop 3 Highlights Today:\n• \n• \n• \n\nWhat I Learned:\n\nGrateful For:\n• \n\nTomorrow's Focus:\n• ", "sky"},
                {"Personal Diary", "Private thoughts and reflections.", "diary", "Diary Entry",
                        "Dear Diary,\n\nToday felt…\n\nMoments worth remembering:\n• \n\nThoughts on my mind:\n", "violet"},
                {"Daily Planner", "Time-blocked schedule and top priorities.", "planner", "Daily Planner",
                        "Top 3 Priorities:\n1. \n2. \n3. \n\nSchedule:\n• 08:00 — \n• 10:00 — \n• 13:00 — \n• 16:00 — \n• 19:00 — \n\nNotes & Reminders:\n", "indigo"},
                {"Meeting Notes", "Agenda, discussion points, and action items.", "meeting", "Meeting Notes",
                        "Attendees: \nDate / Time: \nLocation / Link: \n\nAgenda:\n1. \n2. \n\nKey Decisions:\n• \n\nAction Items:\n• [Owner] — \n", "teal"},
                {"Study Notes", "Structured learning notes with summary.", "study", "Study Notes",
                        "Subject / Topic: \nSource / Chapter: \n\nKey Concepts:\n• \n• \n\nDefinitions / Formulas:\n\nQuestions to Review:\n• \n\nSummary:\n", "amber"},
                {"Shopping List", "Quick categorized items list.", "shopping", "Shopping List",
                        "Essentials:\n• \n\nGroceries:\n• \n\nHousehold:\n• \n\nBudget Note: ", "mint"},
                {"Weekly Goals", "Track weekly targets across life & work.", "planner", "Weekly Goals",
                        "This Week's Main Goal:\n\nWork / Study:\n• \n\nPersonal / Health:\n• \n\nHabits to Maintain:\n• \n\nWeekend Review:\n", "sky"},
                {"Quick Idea Card", "Capture concepts before they fade.", "note", "New Idea",
                        "Core Idea:\n\nWhy It Matters:\n\nFirst Step:\n\nReferences / Links:\n", "rose"}
        };
        for (String[] t : builtIn) {
            ContentValues cv = new ContentValues();
            cv.put("name", t[0]);
            cv.put("description", t[1]);
            cv.put("note_type", t[2]);
            cv.put("title_template", t[3]);
            cv.put("body_template", t[4]);
            cv.put("color_key", t[5]);
            cv.put("is_custom", 0);
            cv.put("created_at", now);
            db.insert(T_TEMPLATES, null, cv);
        }
    }

    private void seedDefaultCategories(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        String[][] defaults = {
                {"Personal", "#7C3AED", "person"},
                {"Work", "#0D9488", "work"},
                {"Study", "#4F46E5", "school"},
                {"Ideas", "#D97706", "lightbulb"},
                {"Important", "#DC2626", "priority"},
                {"Shopping", "#059669", "shopping"},
                {"Travel", "#0284C7", "flight"},
                {"Other", "#475569", "category"}
        };
        for (String[] row : defaults) {
            ContentValues cv = new ContentValues();
            cv.put("name", row[0]);
            cv.put("color_hex", row[1]);
            cv.put("icon_name", row[2]);
            cv.put("is_default", 1);
            cv.put("created_at", now);
            db.insertWithOnConflict(T_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    private void seedWelcomeContent(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        ContentValues folder = new ContentValues();
        folder.put("name", "Getting Started");
        folder.put("color_hex", "#7C3AED");
        folder.put("icon_name", "folder");
        folder.put("sort_order", 0);
        folder.put("created_at", now);
        folder.put("updated_at", now);
        long folderId = db.insert(T_FOLDERS, null, folder);

        String body = "Welcome to Avengers Notepad 2.1 by Cartoon.inc 🇮🇳!\n\n"
                + "Your notes stay 100% offline on your device with a redesigned dashboard, "
                + "rich formatting, automatic saving, templates, calendar notes, daily journal, "
                + "checklists, voice memos, camera & document attachments, reminders, "
                + "PIN/biometric lock with auto-lock timeout, and safe backup/restore.\n\n"
                + "Quick tips:\n"
                + "• Long-press notes on the dashboard for bulk selection & batch actions.\n"
                + "• Explore Templates for Daily Journal, Planner, Meeting & Study notes.\n"
                + "• Use Calendar Notes to browse or create entries for any date.\n"
                + "• Back up your entire SQLite database or JSON anytime from Settings.";
        ContentValues note = new ContentValues();
        note.put("title", "Welcome to Avengers Notepad");
        note.put("content", body);
        note.put("content_html", body.replace("\n", "<br>"));
        note.put("plain_preview", "Your notes stay 100% offline with a redesigned dashboard, templates, calendar notes, voice memos, camera attachments & AES-256-GCM lock…");
        note.put("folder_id", folderId > 0 ? folderId : null);
        note.put("category_id", 1);
        note.put("color_key", "sky");
        note.put("accent_color", "#0284C7");
        note.put("is_pinned", 1);
        note.put("is_favorite", 1);
        note.put("word_count", 88);
        note.put("char_count", body.length());
        note.put("created_at", now);
        note.put("updated_at", now);
        note.put("note_type", "note");
        note.put("note_date", now);
        note.put("last_opened_at", now);
        long noteId = db.insert(T_NOTES, null, note);

        if (noteId > 0) {
            String[] tasks = {
                    "Try a template (Daily Journal, Planner, Meeting)",
                    "Explore Calendar Notes and create today's entry",
                    "Customize your dashboard greeting in Settings",
                    "Set up a PIN lock & auto-lock timeout"
            };
            for (int i = 0; i < tasks.length; i++) {
                ContentValues item = new ContentValues();
                item.put("note_id", noteId);
                item.put("text", tasks[i]);
                item.put("is_checked", 0);
                item.put("sort_order", i);
                item.put("created_at", now);
                item.put("updated_at", now);
                db.insert(T_CHECKLIST_ITEMS, null, item);
            }
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.beginTransaction();
        try {
            if (oldVersion < 2) {
                addColumnIfMissing(db, T_NOTES, "note_type", "TEXT NOT NULL DEFAULT 'note'");
                addColumnIfMissing(db, T_NOTES, "note_date", "INTEGER NOT NULL DEFAULT 0");
                addColumnIfMissing(db, T_NOTES, "last_opened_at", "INTEGER NOT NULL DEFAULT 0");
                // Backfill note_date from created_at for v1 notes without modifying text or timestamps
                db.execSQL("UPDATE " + T_NOTES + " SET note_date = created_at WHERE note_date = 0");
                db.execSQL("UPDATE " + T_NOTES + " SET last_opened_at = updated_at WHERE last_opened_at = 0");
                createTemplatesTableAndSeed(db);
                createIndexes(db);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void addColumnIfMissing(SQLiteDatabase db, String table, String column, String definition) {
        boolean exists = false;
        try (Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null)) {
            while (c.moveToNext()) {
                if (column.equalsIgnoreCase(c.getString(1))) {
                    exists = true;
                    break;
                }
            }
        }
        if (!exists) {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    public String runIntegrityCheck() {
        try (Cursor c = getReadableDatabase().rawQuery("PRAGMA integrity_check", null)) {
            if (c.moveToFirst()) return c.getString(0);
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
        return "unknown";
    }
}
