package com.cartooninc.avengersnotepad.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLiteOpenHelper database schema for Avengers Notepad.
 * Tables: notes, folders, categories, tags, note_tags, attachments,
 * reminders, checklist_items, note_history, user_settings.
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "avengers_notepad.db";
    public static final int DB_VERSION = 1;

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
                    + "color_hex TEXT DEFAULT '#2563EB', "
                    + "icon_name TEXT DEFAULT 'folder', "
                    + "sort_order INTEGER DEFAULT 0, "
                    + "created_at INTEGER NOT NULL, "
                    + "updated_at INTEGER NOT NULL, "
                    + "FOREIGN KEY(parent_id) REFERENCES " + T_FOLDERS + "(id) ON DELETE SET NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_CATEGORIES + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL UNIQUE, "
                    + "color_hex TEXT DEFAULT '#2563EB', "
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
                    + "accent_color TEXT NOT NULL DEFAULT '#2563EB', "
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
                    + "FOREIGN KEY(folder_id) REFERENCES " + T_FOLDERS + "(id) ON DELETE SET NULL, "
                    + "FOREIGN KEY(category_id) REFERENCES " + T_CATEGORIES + "(id) ON DELETE SET NULL"
                    + ")");

            db.execSQL("CREATE TABLE " + T_TAGS + " ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    + "color_hex TEXT DEFAULT '#3B82F6', "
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

            // Performance indexes
            db.execSQL("CREATE INDEX idx_notes_updated ON " + T_NOTES + "(updated_at DESC)");
            db.execSQL("CREATE INDEX idx_notes_flags ON " + T_NOTES + "(is_trashed, is_archived, is_pinned, is_favorite)");
            db.execSQL("CREATE INDEX idx_notes_folder ON " + T_NOTES + "(folder_id)");
            db.execSQL("CREATE INDEX idx_notes_category ON " + T_NOTES + "(category_id)");
            db.execSQL("CREATE INDEX idx_attachments_note ON " + T_ATTACHMENTS + "(note_id)");
            db.execSQL("CREATE INDEX idx_reminders_trigger ON " + T_REMINDERS + "(is_active, trigger_at)");
            db.execSQL("CREATE INDEX idx_checklist_note ON " + T_CHECKLIST_ITEMS + "(note_id, sort_order)");
            db.execSQL("CREATE INDEX idx_history_note ON " + T_NOTE_HISTORY + "(note_id, saved_at DESC)");

            seedDefaultCategories(db);
            seedWelcomeContent(db);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void seedDefaultCategories(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        String[][] defaults = {
                {"Personal", "#2563EB", "person"},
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
        folder.put("color_hex", "#2563EB");
        folder.put("icon_name", "folder");
        folder.put("sort_order", 0);
        folder.put("created_at", now);
        folder.put("updated_at", now);
        long folderId = db.insert(T_FOLDERS, null, folder);

        String body = "Welcome to Avengers Notepad by Cartoon.inc 🇮🇳!\n\n"
                + "Your notes stay 100% offline on your device with fast search, rich formatting, "
                + "automatic saving, checklists, voice memos, reminders, file attachments, "
                + "PIN/biometric lock, and JSON/TXT/Markdown/PDF export.\n\n"
                + "Tips:\n"
                + "• Tap any toolbar icon in the editor to format text, add links, quotes, or code.\n"
                + "• Lock sensitive notes with AES-256-GCM encryption via Android Keystore.\n"
                + "• Use Folders and Categories to organize everything cleanly.\n"
                + "• Back up your entire workspace anytime from Settings → Backup & Restore.";
        ContentValues note = new ContentValues();
        note.put("title", "Welcome to Avengers Notepad");
        note.put("content", body);
        note.put("content_html", body.replace("\n", "<br>"));
        note.put("plain_preview", "Your notes stay 100% offline on your device with fast search, rich formatting, autosave, checklists, voice memos, reminders…");
        note.put("folder_id", folderId > 0 ? folderId : null);
        note.put("category_id", 1);
        note.put("color_key", "sky");
        note.put("accent_color", "#0284C7");
        note.put("is_pinned", 1);
        note.put("is_favorite", 1);
        note.put("word_count", 78);
        note.put("char_count", body.length());
        note.put("created_at", now);
        note.put("updated_at", now);
        long noteId = db.insert(T_NOTES, null, note);

        if (noteId > 0) {
            String[] tasks = {
                    "Create your first personal note",
                    "Try formatting text (Bold, Highlight, Lists)",
                    "Organize notes into Folders & Categories",
                    "Set up a PIN lock for private notes"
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
        // Future schema migrations go here cleanly using ALTER TABLE inside transactions.
        // Never silently drop user notes.
    }
}
