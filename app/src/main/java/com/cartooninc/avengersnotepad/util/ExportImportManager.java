package com.cartooninc.avengersnotepad.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import androidx.core.content.FileProvider;

import com.cartooninc.avengersnotepad.BuildConfig;
import com.cartooninc.avengersnotepad.data.NoteRepository;
import com.cartooninc.avengersnotepad.model.Category;
import com.cartooninc.avengersnotepad.model.ChecklistItem;
import com.cartooninc.avengersnotepad.model.Folder;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.Tag;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles genuine TXT, Markdown, PDF (via PdfDocument), and validated JSON Backup/Restore.
 */
public final class ExportImportManager {
    private ExportImportManager() {}

    public static String noteToPlainText(Note note, List<ChecklistItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append(note.getDisplayTitle()).append("\n");
        sb.append("Created: ").append(DateUtils.formatFull(note.getCreatedAt())).append("\n");
        sb.append("Updated: ").append(DateUtils.formatFull(note.getUpdatedAt())).append("\n");
        if (!note.getFolderName().isEmpty()) sb.append("Folder: ").append(note.getFolderName()).append("\n");
        if (!note.getCategoryName().isEmpty()) sb.append("Category: ").append(note.getCategoryName()).append("\n");
        sb.append("----------------------------------------\n\n");
        sb.append(note.getContent()).append("\n");
        if (items != null && !items.isEmpty()) {
            sb.append("\nChecklist:\n");
            for (ChecklistItem item : items) {
                sb.append(item.isChecked() ? "[x] " : "[ ] ").append(item.getText()).append("\n");
            }
        }
        sb.append("\n— Exported from Avengers Notepad by Cartoon.inc 🇮🇳\n");
        return sb.toString();
    }

    public static String noteToMarkdown(Note note, List<ChecklistItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(note.getDisplayTitle()).append("\n\n");
        if (!note.getCategoryName().isEmpty() || !note.getFolderName().isEmpty()) {
            sb.append("> **Category:** ").append(note.getCategoryName().isEmpty() ? "—" : note.getCategoryName())
                    .append(" | **Folder:** ").append(note.getFolderName().isEmpty() ? "—" : note.getFolderName())
                    .append("\n> **Updated:** ").append(DateUtils.formatFull(note.getUpdatedAt())).append("\n\n");
        }
        sb.append(note.getContent()).append("\n");
        if (items != null && !items.isEmpty()) {
            sb.append("\n## Checklist\n\n");
            for (ChecklistItem item : items) {
                sb.append(item.isChecked() ? "- [x] " : "- [ ] ").append(item.getText()).append("\n");
            }
        }
        if (note.getTags() != null && !note.getTags().isEmpty()) {
            sb.append("\n---\nTags: ");
            for (int i = 0; i < note.getTags().size(); i++) {
                if (i > 0) sb.append(" ");
                sb.append("`#").append(note.getTags().get(i).getName()).append("`");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    public static File exportNoteToCacheFile(Context ctx, Note note, List<ChecklistItem> items, String format) throws Exception {
        File dir = new File(ctx.getCacheDir(), "exports");
        if (!dir.exists()) dir.mkdirs();
        String base = ValidationUtil.sanitizeFilename(note.getDisplayTitle());
        if ("pdf".equalsIgnoreCase(format)) {
            File out = new File(dir, base + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                writePdf(note, items, fos);
            }
            return out;
        } else if ("md".equalsIgnoreCase(format)) {
            File out = new File(dir, base + ".md");
            writeString(out, noteToMarkdown(note, items));
            return out;
        } else {
            File out = new File(dir, base + ".txt");
            writeString(out, noteToPlainText(note, items));
            return out;
        }
    }

    public static void writePdf(Note note, List<ChecklistItem> items, OutputStream os) throws Exception {
        PdfDocument doc = new PdfDocument();
        int pageWidth = 595; // A4 pt
        int pageHeight = 842;
        int margin = 40;
        int contentWidth = pageWidth - margin * 2;

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#0D1B2A"));
        titlePaint.setTextSize(18f);
        titlePaint.setFakeBoldText(true);

        Paint metaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        metaPaint.setColor(Color.parseColor("#64748B"));
        metaPaint.setTextSize(10f);

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#0F172A"));
        bodyPaint.setTextSize(12f);

        List<String> lines = new ArrayList<>();
        String body = note.getContent();
        if (items != null && !items.isEmpty()) {
            StringBuilder b = new StringBuilder(body).append("\n\nChecklist:");
            for (ChecklistItem item : items) {
                b.append("\n").append(item.isChecked() ? "☑ " : "☐ ").append(item.getText());
            }
            body = b.toString();
        }
        for (String paragraph : body.split("\n", -1)) {
            wrapLine(paragraph, bodyPaint, contentWidth, lines);
        }

        int pageNum = 1;
        int idx = 0;
        while (idx < lines.size() || pageNum == 1) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas canvas = page.getCanvas();
            int y = margin + 16;

            if (pageNum == 1) {
                canvas.drawText(note.getDisplayTitle(), margin, y, titlePaint);
                y += 18;
                String meta = "Avengers Notepad • Cartoon.inc • Updated " + DateUtils.formatFull(note.getUpdatedAt());
                canvas.drawText(meta, margin, y, metaPaint);
                y += 12;
                Paint rule = new Paint();
                rule.setColor(Color.parseColor("#2563EB"));
                rule.setStrokeWidth(1.5f);
                canvas.drawLine(margin, y, pageWidth - margin, y, rule);
                y += 22;
            }

            while (idx < lines.size() && y < pageHeight - margin - 20) {
                canvas.drawText(lines.get(idx), margin, y, bodyPaint);
                y += 17;
                idx++;
            }

            canvas.drawText("Page " + pageNum, pageWidth - margin - 40, pageHeight - 20, metaPaint);
            doc.finishPage(page);
            pageNum++;
            if (idx >= lines.size()) break;
        }
        doc.writeTo(os);
        doc.close();
    }

    private static void wrapLine(String text, Paint paint, float maxWidth, List<String> out) {
        if (text.isEmpty()) {
            out.add("");
            return;
        }
        int start = 0;
        while (start < text.length()) {
            int count = paint.breakText(text, start, text.length(), true, maxWidth, null);
            if (count <= 0) count = 1;
            int end = start + count;
            if (end < text.length()) {
                int space = text.lastIndexOf(' ', end);
                if (space > start) end = space + 1;
            }
            out.add(text.substring(start, end).trim());
            start = end;
        }
    }

    public static String createFullBackupJson(NoteRepository repo) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Avengers Notepad");
        root.put("developer", "Cartoon.inc");
        root.put("schemaVersion", 1);
        root.put("exportedAt", System.currentTimeMillis());

        JSONArray foldersArr = new JSONArray();
        for (Folder f : repo.getAllFolders(null, true)) {
            JSONObject obj = new JSONObject();
            obj.put("id", f.getId());
            obj.put("name", f.getName());
            obj.put("colorHex", f.getColorHex());
            obj.put("iconName", f.getIconName());
            foldersArr.put(obj);
        }
        root.put("folders", foldersArr);

        JSONArray catsArr = new JSONArray();
        for (Category c : repo.getAllCategories()) {
            JSONObject obj = new JSONObject();
            obj.put("id", c.getId());
            obj.put("name", c.getName());
            obj.put("colorHex", c.getColorHex());
            obj.put("iconName", c.getIconName());
            obj.put("isDefault", c.isDefault());
            catsArr.put(obj);
        }
        root.put("categories", catsArr);

        JSONArray notesArr = new JSONArray();
        for (Note n : repo.getAllNotesForBackup()) {
            JSONObject obj = new JSONObject();
            obj.put("title", n.getTitle());
            obj.put("content", n.getContent());
            obj.put("contentHtml", n.getContentHtml());
            obj.put("folderName", n.getFolderName());
            obj.put("categoryName", n.getCategoryName());
            obj.put("colorKey", n.getColorKey());
            obj.put("isPinned", n.isPinned());
            obj.put("isFavorite", n.isFavorite());
            obj.put("isArchived", n.isArchived());
            obj.put("isTrashed", n.isTrashed());
            obj.put("isChecklist", n.isChecklist());
            obj.put("createdAt", n.getCreatedAt());
            obj.put("updatedAt", n.getUpdatedAt());

            JSONArray tagsArr = new JSONArray();
            for (Tag t : n.getTags()) tagsArr.put(t.getName());
            obj.put("tags", tagsArr);

            JSONArray clArr = new JSONArray();
            for (ChecklistItem ci : repo.getChecklistForNote(n.getId())) {
                JSONObject cObj = new JSONObject();
                cObj.put("text", ci.getText());
                cObj.put("checked", ci.isChecked());
                cObj.put("sortOrder", ci.getSortOrder());
                clArr.put(cObj);
            }
            obj.put("checklist", clArr);
            notesArr.put(obj);
        }
        root.put("notes", notesArr);
        return root.toString(2);
    }

    public static int restoreFromBackupJson(NoteRepository repo, String rawJson) throws Exception {
        if (!ValidationUtil.isValidBackupJson(rawJson)) {
            throw new IllegalArgumentException("Invalid Avengers Notepad backup JSON format.");
        }
        JSONObject root = new JSONObject(rawJson);

        Map<String, Long> folderMap = new HashMap<>();
        for (Folder f : repo.getAllFolders(null, true)) folderMap.put(f.getName().toLowerCase(), f.getId());
        JSONArray folders = root.optJSONArray("folders");
        if (folders != null) {
            for (int i = 0; i < folders.length(); i++) {
                JSONObject fo = folders.getJSONObject(i);
                String name = fo.optString("name", "").trim();
                if (!name.isEmpty() && !folderMap.containsKey(name.toLowerCase())) {
                    Folder f = new Folder();
                    f.setName(name);
                    f.setColorHex(fo.optString("colorHex", "#2563EB"));
                    f.setIconName(fo.optString("iconName", "folder"));
                    long id = repo.saveFolder(f);
                    if (id > 0) folderMap.put(name.toLowerCase(), id);
                }
            }
        }

        Map<String, Long> catMap = new HashMap<>();
        for (Category c : repo.getAllCategories()) catMap.put(c.getName().toLowerCase(), c.getId());
        JSONArray cats = root.optJSONArray("categories");
        if (cats != null) {
            for (int i = 0; i < cats.length(); i++) {
                JSONObject co = cats.getJSONObject(i);
                String name = co.optString("name", "").trim();
                if (!name.isEmpty() && !catMap.containsKey(name.toLowerCase())) {
                    Category c = new Category();
                    c.setName(name);
                    c.setColorHex(co.optString("colorHex", "#2563EB"));
                    c.setDefault(false);
                    long id = repo.saveCategory(c);
                    if (id > 0) catMap.put(name.toLowerCase(), id);
                }
            }
        }

        int restoredCount = 0;
        JSONArray notes = root.getJSONArray("notes");
        for (int i = 0; i < notes.length(); i++) {
            JSONObject no = notes.getJSONObject(i);
            Note n = new Note();
            n.setTitle(no.optString("title", ""));
            n.setContent(no.optString("content", ""));
            n.setContentHtml(no.optString("contentHtml", ""));
            String fn = no.optString("folderName", "").trim().toLowerCase();
            if (!fn.isEmpty() && folderMap.containsKey(fn)) n.setFolderId(folderMap.get(fn));
            String cn = no.optString("categoryName", "").trim().toLowerCase();
            if (!cn.isEmpty() && catMap.containsKey(cn)) n.setCategoryId(catMap.get(cn));
            n.setColorKey(no.optString("colorKey", "default"));
            n.setPinned(no.optBoolean("isPinned", false));
            n.setFavorite(no.optBoolean("isFavorite", false));
            n.setArchived(no.optBoolean("isArchived", false));
            n.setTrashed(no.optBoolean("isTrashed", false));
            n.setChecklist(no.optBoolean("isChecklist", false));
            long createdAt = no.optLong("createdAt", System.currentTimeMillis());
            n.setCreatedAt(createdAt);

            long noteId = repo.saveNote(n, false, "restore");
            if (noteId > 0) {
                JSONArray tags = no.optJSONArray("tags");
                if (tags != null && tags.length() > 0) {
                    List<String> tagNames = new ArrayList<>();
                    for (int t = 0; t < tags.length(); t++) tagNames.add(tags.optString(t));
                    repo.setTagsForNote(noteId, tagNames);
                }
                JSONArray cl = no.optJSONArray("checklist");
                if (cl != null) {
                    for (int j = 0; j < cl.length(); j++) {
                        JSONObject item = cl.getJSONObject(j);
                        ChecklistItem ci = new ChecklistItem(noteId, item.optString("text", ""),
                                item.optBoolean("checked", false), item.optInt("sortOrder", j));
                        repo.saveChecklistItem(ci);
                    }
                }
                restoredCount++;
            }
        }
        return restoredCount;
    }

    public static void shareText(Context ctx, String title, String body) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.putExtra(Intent.EXTRA_TEXT, body);
        ctx.startActivity(Intent.createChooser(send, "Share note via"));
    }

    public static void shareFile(Context ctx, File file, String mimeType, String chooserTitle) {
        Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType(mimeType);
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ctx.startActivity(Intent.createChooser(send, chooserTitle));
    }

    private static void writeString(File out, String data) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(data.getBytes(StandardCharsets.UTF_8));
        }
    }
}
