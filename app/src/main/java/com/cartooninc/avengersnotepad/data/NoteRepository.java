package com.cartooninc.avengersnotepad.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.cartooninc.avengersnotepad.model.Attachment;
import com.cartooninc.avengersnotepad.model.Category;
import com.cartooninc.avengersnotepad.model.ChecklistItem;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.NoteHistory;
import com.cartooninc.avengersnotepad.model.NoteStats;
import com.cartooninc.avengersnotepad.model.NoteTemplate;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.model.SearchFilter;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.model.Tag;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.TextStatsUtil;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

/**
 * Single data-access repository wrapping SQLiteOpenHelper (v2) with parameterized queries,
 * safe transactions, revision history, templates, calendar queries, bulk actions, and AES-GCM encryption.
 */
public class NoteRepository {
    public static final int FILTER_ALL = 0;
    public static final int FILTER_PINNED = 1;
    public static final int FILTER_FAVORITES = 2;
    public static final int FILTER_ARCHIVE = 3;
    public static final int FILTER_TRASH = 4;
    public static final int FILTER_CHECKLISTS = 5;
    public static final int FILTER_LOCKED = 6;
    public static final int FILTER_VOICE = 7;
    public static final int FILTER_RECENT_OPENED = 8;
    public static final int FILTER_JOURNAL = 9;

    private final Context appContext;
    private final DatabaseHelper dbHelper;
    private final SecurityManager security;

    public NoteRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.dbHelper = DatabaseHelper.getInstance(appContext);
        this.security = new SecurityManager(appContext);
    }

    // ====================== NOTES ======================

    public long saveNote(Note note, boolean recordHistory, String historyReason) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        if (note.getCreatedAt() <= 0) note.setCreatedAt(now);
        if (note.getNoteDate() <= 0) note.setNoteDate(note.getCreatedAt());
        if (note.getLastOpenedAt() <= 0) note.setLastOpenedAt(now);
        note.setUpdatedAt(now);

        String plain = note.getContent();
        String html = note.getContentHtml();
        if (plain.isEmpty() && !html.isEmpty()) plain = TextStatsUtil.stripHtml(html);

        int wc = TextStatsUtil.countWords(plain);
        int cc = TextStatsUtil.countChars(plain);
        note.setWordCount(wc);
        note.setCharCount(cc);

        String storedContent = plain;
        String storedHtml = html;
        String storedPreview = note.isLocked() ? "" : TextStatsUtil.makePreview(plain, 180);
        boolean isEncrypted = false;

        if (note.isLocked()) {
            storedContent = security.encryptText(plain);
            storedHtml = security.encryptText(html);
            isEncrypted = security.isEncryptedPayload(storedContent) || security.isEncryptedPayload(storedHtml);
        }

        ContentValues cv = new ContentValues();
        cv.put("title", note.getTitle());
        cv.put("content", storedContent);
        cv.put("content_html", storedHtml);
        cv.put("plain_preview", storedPreview);
        if (note.getFolderId() != null && note.getFolderId() > 0) cv.put("folder_id", note.getFolderId());
        else cv.putNull("folder_id");
        if (note.getCategoryId() != null && note.getCategoryId() > 0) cv.put("category_id", note.getCategoryId());
        else cv.putNull("category_id");
        cv.put("color_key", note.getColorKey());
        cv.put("accent_color", NoteColorPalette.find(note.getColorKey()).accentHex);
        cv.put("is_pinned", note.isPinned() ? 1 : 0);
        cv.put("is_favorite", note.isFavorite() ? 1 : 0);
        cv.put("is_archived", note.isArchived() ? 1 : 0);
        cv.put("is_trashed", note.isTrashed() ? 1 : 0);
        cv.put("is_locked", note.isLocked() ? 1 : 0);
        cv.put("is_encrypted", isEncrypted ? 1 : 0);
        cv.put("is_checklist", note.isChecklist() ? 1 : 0);
        cv.put("sort_order", note.getSortOrder());
        cv.put("word_count", wc);
        cv.put("char_count", cc);
        cv.put("created_at", note.getCreatedAt());
        cv.put("updated_at", note.getUpdatedAt());
        cv.put("trashed_at", note.getTrashedAt());
        cv.put("note_type", note.getNoteType());
        cv.put("note_date", note.getNoteDate());
        cv.put("last_opened_at", note.getLastOpenedAt());

        long id = note.getId();
        db.beginTransaction();
        try {
            if (id <= 0) {
                id = db.insert(DatabaseHelper.T_NOTES, null, cv);
                note.setId(id);
            } else {
                db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
            }

            if (recordHistory && id > 0 && !note.isLocked()) {
                insertHistoryInternal(db, id, note.getTitle(), html, plain, historyReason, now);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return id;
    }

    public long duplicateNote(long sourceId) {
        Note src = getNoteById(sourceId, true);
        if (src == null) return -1;
        Note copy = new Note();
        copy.setTitle((src.getTitle().isEmpty() ? "Untitled Note" : src.getTitle()) + " (Copy)");
        copy.setContent(src.getContent());
        copy.setContentHtml(src.getContentHtml());
        copy.setFolderId(src.getFolderId());
        copy.setCategoryId(src.getCategoryId());
        copy.setColorKey(src.getColorKey());
        copy.setChecklist(src.isChecklist());
        copy.setNoteType(src.getNoteType());
        copy.setNoteDate(System.currentTimeMillis());
        long newId = saveNote(copy, false, "duplicate");
        if (newId > 0) {
            List<String> tagNames = new ArrayList<>();
            for (Tag t : src.getTags()) tagNames.add(t.getName());
            if (!tagNames.isEmpty()) setTagsForNote(newId, tagNames);
            List<ChecklistItem> items = getChecklistForNote(sourceId);
            for (ChecklistItem ci : items) {
                saveChecklistItem(new ChecklistItem(newId, ci.getText(), ci.isChecked(), ci.getSortOrder()));
            }
        }
        return newId;
    }

    public void markNoteOpened(long noteId) {
        if (noteId <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put("last_opened_at", System.currentTimeMillis());
        dbHelper.getWritableDatabase().update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(noteId)});
    }

    public Note getNoteById(long id, boolean decryptIfLocked) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = noteSelectBase() + " WHERE n.id = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) {
                Note n = mapNote(c, decryptIfLocked);
                n.setTags(getTagsForNote(n.getId()));
                return n;
            }
        }
        return null;
    }

    public List<Note> getNotes(int filter, SortOption sort, Long folderId, Long categoryId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder where = new StringBuilder(" WHERE ");
        List<String> args = new ArrayList<>();

        switch (filter) {
            case FILTER_TRASH:
                where.append("n.is_trashed = 1");
                break;
            case FILTER_ARCHIVE:
                where.append("n.is_trashed = 0 AND n.is_archived = 1");
                break;
            case FILTER_PINNED:
                where.append("n.is_trashed = 0 AND n.is_archived = 0 AND n.is_pinned = 1");
                break;
            case FILTER_FAVORITES:
                where.append("n.is_trashed = 0 AND n.is_archived = 0 AND n.is_favorite = 1");
                break;
            case FILTER_CHECKLISTS:
                where.append("n.is_trashed = 0 AND n.is_archived = 0 AND (n.is_checklist = 1 OR (SELECT COUNT(*) FROM checklist_items ci WHERE ci.note_id = n.id) > 0)");
                break;
            case FILTER_LOCKED:
                where.append("n.is_trashed = 0 AND n.is_locked = 1");
                break;
            case FILTER_VOICE:
                where.append("n.is_trashed = 0 AND (SELECT COUNT(*) FROM attachments a WHERE a.note_id = n.id AND a.type = 'audio') > 0");
                break;
            case FILTER_RECENT_OPENED:
                where.append("n.is_trashed = 0 AND n.is_archived = 0");
                break;
            case FILTER_JOURNAL:
                where.append("n.is_trashed = 0 AND n.note_type IN ('journal','diary','planner')");
                break;
            default:
                where.append("n.is_trashed = 0 AND n.is_archived = 0");
                break;
        }

        if (folderId != null && folderId > 0) {
            where.append(" AND n.folder_id = ?");
            args.add(String.valueOf(folderId));
        }
        if (categoryId != null && categoryId > 0) {
            where.append(" AND n.category_id = ?");
            args.add(String.valueOf(categoryId));
        }

        String order = filter == FILTER_RECENT_OPENED
                ? "n.last_opened_at DESC, n.updated_at DESC"
                : (sort == null ? SortOption.UPDATED_DESC : sort).sqlOrderBy;
        String sql = noteSelectBase() + where + " ORDER BY " + order;
        List<Note> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                list.add(mapNote(c, false));
            }
        }
        return list;
    }

    public List<Note> getRecentlyOpenedNotes(int limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = noteSelectBase()
                + " WHERE n.is_trashed = 0 AND n.is_archived = 0 ORDER BY n.last_opened_at DESC, n.updated_at DESC LIMIT ?";
        List<Note> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(Math.max(1, limit))})) {
            while (c.moveToNext()) list.add(mapNote(c, false));
        }
        return list;
    }

    public List<Note> getNotesForDate(int year, int monthZeroBased, int day) {
        Calendar start = Calendar.getInstance();
        start.set(year, monthZeroBased, day, 0, 0, 0);
        start.set(Calendar.MILLISECOND, 0);
        long startMs = start.getTimeInMillis();
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 1);
        long endMs = end.getTimeInMillis();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = noteSelectBase()
                + " WHERE n.is_trashed = 0 AND ((n.note_date >= ? AND n.note_date < ?) OR (n.created_at >= ? AND n.created_at < ?))"
                + " ORDER BY n.updated_at DESC";
        String s = String.valueOf(startMs);
        String e = String.valueOf(endMs);
        List<Note> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, new String[]{s, e, s, e})) {
            while (c.moveToNext()) list.add(mapNote(c, false));
        }
        return list;
    }

    public List<Note> getAllNotesForBackup() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = noteSelectBase() + " ORDER BY n.id ASC";
        List<Note> list = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                Note n = mapNote(c, true);
                n.setTags(getTagsForNote(n.getId()));
                list.add(n);
            }
        }
        return list;
    }

    public List<Note> searchNotes(SearchFilter filter) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String q = filter.query == null ? "" : filter.query.trim();
        StringBuilder sql = new StringBuilder(noteSelectBase());
        sql.append(" WHERE n.is_trashed = 0");
        if (!filter.includeArchived) sql.append(" AND n.is_archived = 0");
        if (filter.pinnedOnly) sql.append(" AND n.is_pinned = 1");
        if (filter.favoritesOnly) sql.append(" AND n.is_favorite = 1");

        List<String> args = new ArrayList<>();
        if (filter.dateFromMs > 0) {
            sql.append(" AND n.updated_at >= ?");
            args.add(String.valueOf(filter.dateFromMs));
        }
        if (filter.dateToMs > 0) {
            sql.append(" AND n.updated_at <= ?");
            args.add(String.valueOf(filter.dateToMs));
        }
        if (filter.noteType != null && !filter.noteType.trim().isEmpty()) {
            sql.append(" AND n.note_type = ?");
            args.add(filter.noteType.trim());
        }

        if (!q.isEmpty()) {
            String like = "%" + q + "%";
            List<String> clauses = new ArrayList<>();
            if (filter.inTitle) { clauses.add("n.title LIKE ?"); args.add(like); }
            if (filter.inContent) { clauses.add("(n.is_locked = 0 AND n.content LIKE ?)"); args.add(like); }
            if (filter.inFolder) { clauses.add("IFNULL(f.name,'') LIKE ?"); args.add(like); }
            if (filter.inCategory) { clauses.add("IFNULL(c.name,'') LIKE ?"); args.add(like); }
            if (filter.inTags) {
                clauses.add("EXISTS (SELECT 1 FROM note_tags nt JOIN tags t ON t.id = nt.tag_id WHERE nt.note_id = n.id AND t.name LIKE ?)");
                args.add(like);
            }
            if (!clauses.isEmpty()) {
                sql.append(" AND (").append(String.join(" OR ", clauses)).append(")");
            }
        }
        sql.append(" ORDER BY ").append((filter.sortOption == null ? SortOption.UPDATED_DESC : filter.sortOption).sqlOrderBy);

        List<Note> results = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                Note n = mapNote(c, false);
                n.setTags(getTagsForNote(n.getId()));
                results.add(n);
            }
        }
        return results;
    }

    // ---- Bulk Operations ----

    public void bulkUpdateFlag(Set<Long> noteIds, String column, int value) {
        if (noteIds == null || noteIds.isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            for (Long id : noteIds) {
                ContentValues cv = new ContentValues();
                cv.put(column, value);
                cv.put("updated_at", now);
                if ("is_trashed".equals(column)) {
                    cv.put("trashed_at", value == 1 ? now : 0);
                    if (value == 1) cv.put("is_pinned", 0);
                }
                db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void bulkMoveToFolder(Set<Long> noteIds, Long folderId) {
        if (noteIds == null || noteIds.isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            for (Long id : noteIds) {
                ContentValues cv = new ContentValues();
                if (folderId != null && folderId > 0) cv.put("folder_id", folderId);
                else cv.putNull("folder_id");
                cv.put("updated_at", now);
                db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void bulkUpdateColor(Set<Long> noteIds, String colorKey) {
        if (noteIds == null || noteIds.isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        String accent = NoteColorPalette.find(colorKey).accentHex;
        db.beginTransaction();
        try {
            for (Long id : noteIds) {
                ContentValues cv = new ContentValues();
                cv.put("color_key", colorKey);
                cv.put("accent_color", accent);
                cv.put("updated_at", now);
                db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private String noteSelectBase() {
        return "SELECT n.*, "
                + "IFNULL(f.name, '') AS folder_name, "
                + "IFNULL(c.name, '') AS category_name, "
                + "(SELECT COUNT(*) FROM checklist_items ci WHERE ci.note_id = n.id) AS cl_total, "
                + "(SELECT COUNT(*) FROM checklist_items ci WHERE ci.note_id = n.id AND ci.is_checked = 1) AS cl_done, "
                + "(SELECT COUNT(*) FROM attachments a WHERE a.note_id = n.id AND a.type != 'audio') AS att_count, "
                + "(SELECT COUNT(*) FROM attachments a WHERE a.note_id = n.id AND a.type = 'audio') AS audio_count, "
                + "(SELECT MIN(r.trigger_at) FROM reminders r WHERE r.note_id = n.id AND r.is_active = 1 AND r.trigger_at > 0) AS next_rem "
                + "FROM notes n "
                + "LEFT JOIN folders f ON f.id = n.folder_id "
                + "LEFT JOIN categories c ON c.id = n.category_id";
    }

    private Note mapNote(Cursor c, boolean decrypt) {
        Note n = new Note();
        n.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        n.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        String rawContent = c.getString(c.getColumnIndexOrThrow("content"));
        String rawHtml = c.getString(c.getColumnIndexOrThrow("content_html"));
        boolean locked = c.getInt(c.getColumnIndexOrThrow("is_locked")) == 1;
        boolean encrypted = c.getInt(c.getColumnIndexOrThrow("is_encrypted")) == 1;
        n.setLocked(locked);
        n.setEncrypted(encrypted);
        if (locked && decrypt) {
            n.setContent(security.decryptText(rawContent));
            n.setContentHtml(security.decryptText(rawHtml));
        } else if (locked) {
            n.setContent("");
            n.setContentHtml("");
        } else {
            n.setContent(rawContent);
            n.setContentHtml(rawHtml);
        }
        n.setPlainPreview(c.getString(c.getColumnIndexOrThrow("plain_preview")));
        int fi = c.getColumnIndexOrThrow("folder_id");
        n.setFolderId(c.isNull(fi) ? null : c.getLong(fi));
        n.setFolderName(c.getString(c.getColumnIndexOrThrow("folder_name")));
        int ci = c.getColumnIndexOrThrow("category_id");
        n.setCategoryId(c.isNull(ci) ? null : c.getLong(ci));
        n.setCategoryName(c.getString(c.getColumnIndexOrThrow("category_name")));
        n.setColorKey(c.getString(c.getColumnIndexOrThrow("color_key")));
        n.setAccentColor(c.getString(c.getColumnIndexOrThrow("accent_color")));
        n.setPinned(c.getInt(c.getColumnIndexOrThrow("is_pinned")) == 1);
        n.setFavorite(c.getInt(c.getColumnIndexOrThrow("is_favorite")) == 1);
        n.setArchived(c.getInt(c.getColumnIndexOrThrow("is_archived")) == 1);
        n.setTrashed(c.getInt(c.getColumnIndexOrThrow("is_trashed")) == 1);
        n.setChecklist(c.getInt(c.getColumnIndexOrThrow("is_checklist")) == 1);
        n.setSortOrder(c.getInt(c.getColumnIndexOrThrow("sort_order")));
        n.setWordCount(c.getInt(c.getColumnIndexOrThrow("word_count")));
        n.setCharCount(c.getInt(c.getColumnIndexOrThrow("char_count")));
        n.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        n.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        n.setTrashedAt(c.getLong(c.getColumnIndexOrThrow("trashed_at")));
        int typeIdx = c.getColumnIndex("note_type");
        if (typeIdx >= 0 && !c.isNull(typeIdx)) n.setNoteType(c.getString(typeIdx));
        int dateIdx = c.getColumnIndex("note_date");
        if (dateIdx >= 0 && !c.isNull(dateIdx)) n.setNoteDate(c.getLong(dateIdx));
        int openIdx = c.getColumnIndex("last_opened_at");
        if (openIdx >= 0 && !c.isNull(openIdx)) n.setLastOpenedAt(c.getLong(openIdx));

        n.setChecklistTotal(c.getInt(c.getColumnIndexOrThrow("cl_total")));
        n.setChecklistDone(c.getInt(c.getColumnIndexOrThrow("cl_done")));
        n.setAttachmentCount(c.getInt(c.getColumnIndexOrThrow("att_count")));
        n.setAudioCount(c.getInt(c.getColumnIndexOrThrow("audio_count")));
        int remIdx = c.getColumnIndexOrThrow("next_rem");
        if (!c.isNull(remIdx)) {
            n.setHasActiveReminder(true);
            n.setNextReminderAt(c.getLong(remIdx));
        }
        return n;
    }

    public boolean hasPotentialDuplicate(String title, String content, long createdAt) {
        String t = title == null ? "" : title.trim();
        String cText = content == null ? "" : content.trim();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT id FROM notes WHERE is_trashed = 0 AND LOWER(title) = LOWER(?) AND (created_at = ? OR content = ?) LIMIT 1",
                new String[]{t, String.valueOf(createdAt), cText})) {
            return c.moveToFirst();
        }
    }

    public void updateNoteFlag(long id, String column, int value) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(column, value);
        cv.put("updated_at", System.currentTimeMillis());
        if ("is_trashed".equals(column)) {
            cv.put("trashed_at", value == 1 ? System.currentTimeMillis() : 0);
            if (value == 1) cv.put("is_pinned", 0);
        }
        db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void updateNoteColor(long id, String colorKey) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("color_key", colorKey);
        cv.put("accent_color", NoteColorPalette.find(colorKey).accentHex);
        cv.put("updated_at", System.currentTimeMillis());
        db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void moveNoteToFolder(long noteId, Long folderId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        if (folderId != null && folderId > 0) cv.put("folder_id", folderId);
        else cv.putNull("folder_id");
        cv.put("updated_at", System.currentTimeMillis());
        db.update(DatabaseHelper.T_NOTES, cv, "id = ?", new String[]{String.valueOf(noteId)});
    }

    public void deleteNotePermanently(long id) {
        dbHelper.getWritableDatabase().delete(DatabaseHelper.T_NOTES, "id = ?", new String[]{String.valueOf(id)});
    }

    public int emptyTrash() {
        return dbHelper.getWritableDatabase().delete(DatabaseHelper.T_NOTES, "is_trashed = 1", null);
    }

    // ====================== TEMPLATES ======================

    public long saveTemplate(NoteTemplate t) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", t.getName().trim());
        cv.put("description", t.getDescription().trim());
        cv.put("note_type", t.getNoteType());
        cv.put("title_template", t.getTitleTemplate());
        cv.put("body_template", t.getBodyTemplate());
        cv.put("color_key", t.getColorKey());
        cv.put("is_custom", t.isCustom() ? 1 : 0);
        if (t.getId() <= 0) {
            cv.put("created_at", System.currentTimeMillis());
            long id = db.insert(DatabaseHelper.T_TEMPLATES, null, cv);
            t.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_TEMPLATES, cv, "id = ?", new String[]{String.valueOf(t.getId())});
        return t.getId();
    }

    public List<NoteTemplate> getAllTemplates() {
        List<NoteTemplate> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM templates ORDER BY is_custom DESC, LOWER(name) ASC", null)) {
            while (c.moveToNext()) {
                NoteTemplate t = new NoteTemplate();
                t.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                t.setName(c.getString(c.getColumnIndexOrThrow("name")));
                t.setDescription(c.getString(c.getColumnIndexOrThrow("description")));
                t.setNoteType(c.getString(c.getColumnIndexOrThrow("note_type")));
                t.setTitleTemplate(c.getString(c.getColumnIndexOrThrow("title_template")));
                t.setBodyTemplate(c.getString(c.getColumnIndexOrThrow("body_template")));
                t.setColorKey(c.getString(c.getColumnIndexOrThrow("color_key")));
                t.setCustom(c.getInt(c.getColumnIndexOrThrow("is_custom")) == 1);
                t.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                list.add(t);
            }
        }
        return list;
    }

    public void deleteCustomTemplate(long id) {
        dbHelper.getWritableDatabase().delete(DatabaseHelper.T_TEMPLATES, "id = ? AND is_custom = 1", new String[]{String.valueOf(id)});
    }

    // ====================== HISTORY ======================

    private void insertHistoryInternal(SQLiteDatabase db, long noteId, String title, String html, String plain, String reason, long ts) {
        try (Cursor c = db.rawQuery("SELECT title, plain_content FROM note_history WHERE note_id = ? ORDER BY saved_at DESC LIMIT 1",
                new String[]{String.valueOf(noteId)})) {
            if (c.moveToFirst()) {
                if (title.equals(c.getString(0)) && plain.equals(c.getString(1))) return;
            }
        }
        ContentValues cv = new ContentValues();
        cv.put("note_id", noteId);
        cv.put("title", title == null ? "" : title);
        cv.put("content_html", html == null ? "" : html);
        cv.put("plain_content", plain == null ? "" : plain);
        cv.put("saved_at", ts);
        cv.put("reason", reason == null ? "autosave" : reason);
        db.insert(DatabaseHelper.T_NOTE_HISTORY, null, cv);

        db.execSQL("DELETE FROM note_history WHERE note_id = ? AND id NOT IN "
                + "(SELECT id FROM note_history WHERE note_id = ? ORDER BY saved_at DESC LIMIT 25)",
                new Object[]{noteId, noteId});
    }

    public List<NoteHistory> getHistoryForNote(long noteId) {
        List<NoteHistory> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM note_history WHERE note_id = ? ORDER BY saved_at DESC",
                new String[]{String.valueOf(noteId)})) {
            while (c.moveToNext()) {
                NoteHistory h = new NoteHistory();
                h.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                h.setNoteId(c.getLong(c.getColumnIndexOrThrow("note_id")));
                h.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
                h.setContentHtml(c.getString(c.getColumnIndexOrThrow("content_html")));
                h.setPlainContent(c.getString(c.getColumnIndexOrThrow("plain_content")));
                h.setSavedAt(c.getLong(c.getColumnIndexOrThrow("saved_at")));
                h.setReason(c.getString(c.getColumnIndexOrThrow("reason")));
                list.add(h);
            }
        }
        return list;
    }

    public int clearAllHistory() {
        return dbHelper.getWritableDatabase().delete(DatabaseHelper.T_NOTE_HISTORY, null, null);
    }

    // ====================== FOLDERS ======================

    public long saveFolder(Folder f) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("name", f.getName().trim());
        if (f.getParentId() != null && f.getParentId() > 0 && f.getParentId() != f.getId()) {
            cv.put("parent_id", f.getParentId());
        } else {
            cv.putNull("parent_id");
        }
        cv.put("color_hex", f.getColorHex());
        cv.put("icon_name", f.getIconName());
        cv.put("sort_order", f.getSortOrder());
        cv.put("updated_at", now);
        if (f.getId() <= 0) {
            cv.put("created_at", now);
            long id = db.insert(DatabaseHelper.T_FOLDERS, null, cv);
            f.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_FOLDERS, cv, "id = ?", new String[]{String.valueOf(f.getId())});
        return f.getId();
    }

    public List<Folder> getAllFolders(String search, boolean sortAlpha) {
        List<Folder> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder("SELECT f.*, (SELECT COUNT(*) FROM notes n WHERE n.folder_id = f.id AND n.is_trashed = 0) AS note_cnt FROM folders f");
        List<String> args = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append(" WHERE f.name LIKE ?");
            args.add("%" + search.trim() + "%");
        }
        sql.append(sortAlpha ? " ORDER BY LOWER(f.name) ASC" : " ORDER BY f.sort_order ASC, f.updated_at DESC");
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                Folder f = new Folder();
                f.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                f.setName(c.getString(c.getColumnIndexOrThrow("name")));
                int pi = c.getColumnIndexOrThrow("parent_id");
                f.setParentId(c.isNull(pi) ? null : c.getLong(pi));
                f.setColorHex(c.getString(c.getColumnIndexOrThrow("color_hex")));
                f.setIconName(c.getString(c.getColumnIndexOrThrow("icon_name")));
                f.setSortOrder(c.getInt(c.getColumnIndexOrThrow("sort_order")));
                f.setNoteCount(c.getInt(c.getColumnIndexOrThrow("note_cnt")));
                f.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                f.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
                list.add(f);
            }
        }
        return list;
    }

    public void deleteFolderKeepNotes(long folderId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.putNull("folder_id");
            db.update(DatabaseHelper.T_NOTES, cv, "folder_id = ?", new String[]{String.valueOf(folderId)});
            ContentValues subCv = new ContentValues();
            subCv.putNull("parent_id");
            db.update(DatabaseHelper.T_FOLDERS, subCv, "parent_id = ?", new String[]{String.valueOf(folderId)});
            db.delete(DatabaseHelper.T_FOLDERS, "id = ?", new String[]{String.valueOf(folderId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ====================== CATEGORIES ======================

    public long saveCategory(Category cat) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", cat.getName().trim());
        cv.put("color_hex", cat.getColorHex());
        cv.put("icon_name", cat.getIconName());
        cv.put("is_default", cat.isDefault() ? 1 : 0);
        if (cat.getId() <= 0) {
            cv.put("created_at", System.currentTimeMillis());
            long id = db.insertWithOnConflict(DatabaseHelper.T_CATEGORIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            cat.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_CATEGORIES, cv, "id = ?", new String[]{String.valueOf(cat.getId())});
        return cat.getId();
    }

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT c.*, (SELECT COUNT(*) FROM notes n WHERE n.category_id = c.id AND n.is_trashed = 0) AS note_cnt "
                + "FROM categories c ORDER BY c.is_default DESC, LOWER(c.name) ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                Category cat = new Category();
                cat.setId(c.getLong(c.getColumnIndexOrThrow("id")));
                cat.setName(c.getString(c.getColumnIndexOrThrow("name")));
                cat.setColorHex(c.getString(c.getColumnIndexOrThrow("color_hex")));
                cat.setIconName(c.getString(c.getColumnIndexOrThrow("icon_name")));
                cat.setDefault(c.getInt(c.getColumnIndexOrThrow("is_default")) == 1);
                cat.setNoteCount(c.getInt(c.getColumnIndexOrThrow("note_cnt")));
                cat.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                list.add(cat);
            }
        }
        return list;
    }

    public void deleteCategory(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.putNull("category_id");
        db.update(DatabaseHelper.T_NOTES, cv, "category_id = ?", new String[]{String.valueOf(id)});
        db.delete(DatabaseHelper.T_CATEGORIES, "id = ? AND is_default = 0", new String[]{String.valueOf(id)});
    }

    // ====================== TAGS ======================

    public long getOrCreateTag(String name) {
        String clean = name == null ? "" : name.trim().replace("#", "");
        if (clean.isEmpty()) return -1;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM tags WHERE name = ? COLLATE NOCASE", new String[]{clean})) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        ContentValues cv = new ContentValues();
        cv.put("name", clean);
        cv.put("color_hex", "#8B5CF6");
        cv.put("created_at", System.currentTimeMillis());
        return db.insert(DatabaseHelper.T_TAGS, null, cv);
    }

    public void setTagsForNote(long noteId, List<String> tagNames) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.T_NOTE_TAGS, "note_id = ?", new String[]{String.valueOf(noteId)});
            for (String raw : tagNames) {
                long tagId = getOrCreateTag(raw);
                if (tagId > 0) {
                    ContentValues cv = new ContentValues();
                    cv.put("note_id", noteId);
                    cv.put("tag_id", tagId);
                    db.insertWithOnConflict(DatabaseHelper.T_NOTE_TAGS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Tag> getTagsForNote(long noteId) {
        List<Tag> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT t.* FROM tags t JOIN note_tags nt ON nt.tag_id = t.id WHERE nt.note_id = ? ORDER BY LOWER(t.name) ASC";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(noteId)})) {
            while (c.moveToNext()) {
                list.add(new Tag(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("color_hex"))
                ));
            }
        }
        return list;
    }

    // ====================== CHECKLIST ======================

    public long saveChecklistItem(ChecklistItem item) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("note_id", item.getNoteId());
        cv.put("text", item.getText());
        cv.put("is_checked", item.isChecked() ? 1 : 0);
        cv.put("sort_order", item.getSortOrder());
        cv.put("updated_at", now);
        if (item.getId() <= 0) {
            cv.put("created_at", now);
            long id = db.insert(DatabaseHelper.T_CHECKLIST_ITEMS, null, cv);
            item.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_CHECKLIST_ITEMS, cv, "id = ?", new String[]{String.valueOf(item.getId())});
        return item.getId();
    }

    public List<ChecklistItem> getChecklistForNote(long noteId) {
        List<ChecklistItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM checklist_items WHERE note_id = ? ORDER BY is_checked ASC, sort_order ASC, id ASC",
                new String[]{String.valueOf(noteId)})) {
            while (c.moveToNext()) list.add(mapChecklist(c, null));
        }
        return list;
    }

    public List<ChecklistItem> getAllChecklistItems() {
        List<ChecklistItem> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT ci.*, n.title AS note_title FROM checklist_items ci "
                + "JOIN notes n ON n.id = ci.note_id "
                + "WHERE n.is_trashed = 0 AND n.is_locked = 0 "
                + "ORDER BY ci.is_checked ASC, ci.updated_at DESC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) list.add(mapChecklist(c, c.getString(c.getColumnIndexOrThrow("note_title"))));
        }
        return list;
    }

    private ChecklistItem mapChecklist(Cursor c, String noteTitle) {
        ChecklistItem item = new ChecklistItem();
        item.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        item.setNoteId(c.getLong(c.getColumnIndexOrThrow("note_id")));
        item.setText(c.getString(c.getColumnIndexOrThrow("text")));
        item.setChecked(c.getInt(c.getColumnIndexOrThrow("is_checked")) == 1);
        item.setSortOrder(c.getInt(c.getColumnIndexOrThrow("sort_order")));
        item.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        item.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
        if (noteTitle != null) item.setNoteTitle(noteTitle);
        return item;
    }

    public void deleteChecklistItem(long id) {
        dbHelper.getWritableDatabase().delete(DatabaseHelper.T_CHECKLIST_ITEMS, "id = ?", new String[]{String.valueOf(id)});
    }

    public void updateChecklistOrder(List<ChecklistItem> items) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (int i = 0; i < items.size(); i++) {
                ContentValues cv = new ContentValues();
                cv.put("sort_order", i);
                db.update(DatabaseHelper.T_CHECKLIST_ITEMS, cv, "id = ?", new String[]{String.valueOf(items.get(i).getId())});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ====================== ATTACHMENTS & VOICE ======================

    public long saveAttachment(Attachment att) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("note_id", att.getNoteId());
        cv.put("type", att.getType());
        cv.put("display_name", att.getDisplayName());
        cv.put("uri_or_path", att.getUriOrPath());
        cv.put("mime_type", att.getMimeType());
        cv.put("file_size", att.getFileSize());
        cv.put("duration_ms", att.getDurationMs());
        cv.put("created_at", att.getCreatedAt() <= 0 ? System.currentTimeMillis() : att.getCreatedAt());
        if (att.getId() <= 0) {
            long id = db.insert(DatabaseHelper.T_ATTACHMENTS, null, cv);
            att.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_ATTACHMENTS, cv, "id = ?", new String[]{String.valueOf(att.getId())});
        return att.getId();
    }

    public List<Attachment> getAttachmentsForNote(long noteId) {
        List<Attachment> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT * FROM attachments WHERE note_id = ? ORDER BY created_at DESC",
                new String[]{String.valueOf(noteId)})) {
            while (c.moveToNext()) list.add(mapAttachment(c, null));
        }
        return list;
    }

    public List<Attachment> getAllVoiceNotes() {
        List<Attachment> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT a.*, n.title AS note_title FROM attachments a "
                + "JOIN notes n ON n.id = a.note_id "
                + "WHERE a.type = 'audio' AND n.is_trashed = 0 "
                + "ORDER BY a.created_at DESC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) list.add(mapAttachment(c, c.getString(c.getColumnIndexOrThrow("note_title"))));
        }
        return list;
    }

    private Attachment mapAttachment(Cursor c, String noteTitle) {
        Attachment a = new Attachment();
        a.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        a.setNoteId(c.getLong(c.getColumnIndexOrThrow("note_id")));
        a.setType(c.getString(c.getColumnIndexOrThrow("type")));
        a.setDisplayName(c.getString(c.getColumnIndexOrThrow("display_name")));
        a.setUriOrPath(c.getString(c.getColumnIndexOrThrow("uri_or_path")));
        a.setMimeType(c.getString(c.getColumnIndexOrThrow("mime_type")));
        a.setFileSize(c.getLong(c.getColumnIndexOrThrow("file_size")));
        a.setDurationMs(c.getLong(c.getColumnIndexOrThrow("duration_ms")));
        a.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        if (noteTitle != null) a.setNoteTitle(noteTitle);
        return a;
    }

    public void deleteAttachment(long id) {
        dbHelper.getWritableDatabase().delete(DatabaseHelper.T_ATTACHMENTS, "id = ?", new String[]{String.valueOf(id)});
    }

    // ====================== REMINDERS ======================

    public long saveReminder(Reminder r) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (r.getNotificationId() <= 0) r.setNotificationId((int) (System.currentTimeMillis() & 0x7FFFFFFF));
        ContentValues cv = new ContentValues();
        cv.put("note_id", r.getNoteId());
        cv.put("title", r.getTitle());
        cv.put("message", r.getMessage());
        cv.put("trigger_at", r.getTriggerAt());
        cv.put("repeat_rule", r.getRepeatRule());
        cv.put("is_active", r.isActive() ? 1 : 0);
        cv.put("notification_id", r.getNotificationId());
        cv.put("created_at", r.getCreatedAt() <= 0 ? System.currentTimeMillis() : r.getCreatedAt());
        if (r.getId() <= 0) {
            long id = db.insert(DatabaseHelper.T_REMINDERS, null, cv);
            r.setId(id);
            return id;
        }
        db.update(DatabaseHelper.T_REMINDERS, cv, "id = ?", new String[]{String.valueOf(r.getId())});
        return r.getId();
    }

    public List<Reminder> getAllReminders(boolean activeOnly) {
        List<Reminder> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT r.*, n.title AS note_title FROM reminders r JOIN notes n ON n.id = r.note_id "
                + "WHERE n.is_trashed = 0" + (activeOnly ? " AND r.is_active = 1" : "")
                + " ORDER BY r.is_active DESC, r.trigger_at ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) list.add(mapReminder(c));
        }
        return list;
    }

    public Reminder getReminderById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT r.*, n.title AS note_title FROM reminders r JOIN notes n ON n.id = r.note_id WHERE r.id = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) return mapReminder(c);
        }
        return null;
    }

    private Reminder mapReminder(Cursor c) {
        Reminder r = new Reminder();
        r.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        r.setNoteId(c.getLong(c.getColumnIndexOrThrow("note_id")));
        r.setNoteTitle(c.getString(c.getColumnIndexOrThrow("note_title")));
        r.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        r.setMessage(c.getString(c.getColumnIndexOrThrow("message")));
        r.setTriggerAt(c.getLong(c.getColumnIndexOrThrow("trigger_at")));
        r.setRepeatRule(c.getString(c.getColumnIndexOrThrow("repeat_rule")));
        r.setActive(c.getInt(c.getColumnIndexOrThrow("is_active")) == 1);
        r.setNotificationId(c.getInt(c.getColumnIndexOrThrow("notification_id")));
        r.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        return r;
    }

    public void deleteReminder(long id) {
        dbHelper.getWritableDatabase().delete(DatabaseHelper.T_REMINDERS, "id = ?", new String[]{String.valueOf(id)});
    }

    // ====================== STATS & INTEGRITY ======================

    public NoteStats getStats() {
        NoteStats s = new NoteStats();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        s.totalActive = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_archived=0");
        s.pinned = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_archived=0 AND is_pinned=1");
        s.favorites = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_archived=0 AND is_favorite=1");
        s.archived = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_archived=1");
        s.trashed = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=1");
        s.locked = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_locked=1");
        s.checklists = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND is_archived=0 AND (is_checklist=1 OR (SELECT COUNT(*) FROM checklist_items ci WHERE ci.note_id=notes.id)>0)");
        s.totalWords = queryInt(db, "SELECT IFNULL(SUM(word_count),0) FROM notes WHERE is_trashed=0");
        s.activeReminders = queryInt(db, "SELECT COUNT(*) FROM reminders r JOIN notes n ON n.id=r.note_id WHERE n.is_trashed=0 AND r.is_active=1");
        s.voiceNotes = queryInt(db, "SELECT COUNT(*) FROM attachments a JOIN notes n ON n.id=a.note_id WHERE n.is_trashed=0 AND a.type='audio'");
        s.attachments = queryInt(db, "SELECT COUNT(*) FROM attachments a JOIN notes n ON n.id=a.note_id WHERE n.is_trashed=0 AND a.type!='audio'");
        s.folders = queryInt(db, "SELECT COUNT(*) FROM folders");
        s.tags = queryInt(db, "SELECT COUNT(*) FROM tags");
        s.templates = queryInt(db, "SELECT COUNT(*) FROM templates");
        s.journals = queryInt(db, "SELECT COUNT(*) FROM notes WHERE is_trashed=0 AND note_type IN ('journal','diary','planner')");
        return s;
    }

    public String checkDatabaseIntegrity() {
        return dbHelper.runIntegrityCheck();
    }

    private int queryInt(SQLiteDatabase db, String sql) {
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
