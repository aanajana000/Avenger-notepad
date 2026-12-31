package com.cartooninc.avengersnotepad;

import com.cartooninc.avengersnotepad.model.ChecklistItem;
import com.cartooninc.avengersnotepad.model.Note;
import com.cartooninc.avengersnotepad.model.Reminder;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.util.DateUtils;
import com.cartooninc.avengersnotepad.util.ExportImportManager;
import com.cartooninc.avengersnotepad.util.ReminderScheduler;
import com.cartooninc.avengersnotepad.util.SecurityManager;
import com.cartooninc.avengersnotepad.util.TextStatsUtil;
import com.cartooninc.avengersnotepad.util.UndoRedoHelper;
import com.cartooninc.avengersnotepad.util.ValidationUtil;

import org.junit.Test;

import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class AvengersNotepadUnitTest {

    @Test
    public void testWordAndCharCounts() {
        assertEquals(0, TextStatsUtil.countWords(""));
        assertEquals(0, TextStatsUtil.countWords("   \n\t "));
        assertEquals(4, TextStatsUtil.countWords("Hello Avengers Notepad world"));
        assertEquals(5, TextStatsUtil.countWords("One\ntwo\tthree   four\r\nfive"));
        assertEquals(11, TextStatsUtil.countChars("Hello World"));
    }

    @Test
    public void testStripHtmlAndPreview() {
        assertEquals("Bold text\nSecond line", TextStatsUtil.stripHtml("<p><b>Bold</b> text</p>Second &amp; line".replace("&amp; ", "")));
        assertTrue(TextStatsUtil.stripHtml("<p>Hello &amp; welcome</p>").contains("Hello & welcome"));
        String preview = TextStatsUtil.makePreview("This is a very long note body that should be truncated cleanly.", 25);
        assertTrue(preview.length() <= 25);
        assertTrue(preview.endsWith("…"));
    }

    @Test
    public void testPinAndFolderValidation() {
        assertTrue(ValidationUtil.isValidPin("1234"));
        assertTrue(ValidationUtil.isValidPin("123456"));
        assertFalse(ValidationUtil.isValidPin("123"));
        assertFalse(ValidationUtil.isValidPin("1234567"));
        assertFalse(ValidationUtil.isValidPin("12ab"));
        assertFalse(ValidationUtil.isValidPin(null));

        assertTrue(ValidationUtil.isValidFolderName("Work Projects"));
        assertFalse(ValidationUtil.isValidFolderName("   "));
        assertTrue(ValidationUtil.isValidHexColor("#2563EB"));
        assertFalse(ValidationUtil.isValidHexColor("blue"));
    }

    @Test
    public void testBackupJsonValidation() {
        String valid = "{\"app\":\"Avengers Notepad\",\"schemaVersion\":1,\"notes\":[{\"title\":\"Test\",\"content\":\"Body\"}]}";
        assertTrue(ValidationUtil.isValidBackupJson(valid));
        assertFalse(ValidationUtil.isValidBackupJson(""));
        assertFalse(ValidationUtil.isValidBackupJson("not json"));
        assertFalse(ValidationUtil.isValidBackupJson("{\"app\":\"OtherApp\",\"schemaVersion\":1,\"notes\":[]}"));
        assertFalse(ValidationUtil.isValidBackupJson("{\"app\":\"Avengers Notepad\",\"schemaVersion\":1}"));
        assertFalse(ValidationUtil.isValidBackupJson("{\"app\":\"Avengers Notepad\",\"schemaVersion\":99,\"notes\":[]}"));
    }

    @Test
    public void testFilenameAndUrlNormalization() {
        assertEquals("My_Note_2026", ValidationUtil.sanitizeFilename("My/Note:2026"));
        assertEquals("avengers_note", ValidationUtil.sanitizeFilename("   "));
        assertEquals("https://example.com", ValidationUtil.normalizeUrl("example.com"));
        assertEquals("https://cartoon.inc", ValidationUtil.normalizeUrl("https://cartoon.inc"));
    }

    @Test
    public void testUndoRedoStack() {
        UndoRedoHelper ur = new UndoRedoHelper(20);
        ur.reset("v1", 2);
        assertFalse(ur.canUndo());
        ur.record("v2", 2);
        ur.record("v3", 2);
        assertTrue(ur.canUndo());
        UndoRedoHelper.Snapshot u1 = ur.undo();
        assertNotNull(u1);
        assertEquals("v2", u1.html);
        UndoRedoHelper.Snapshot u2 = ur.undo();
        assertNotNull(u2);
        assertEquals("v1", u2.html);
        assertFalse(ur.canUndo());
        assertTrue(ur.canRedo());
        UndoRedoHelper.Snapshot r1 = ur.redo();
        assertNotNull(r1);
        assertEquals("v2", r1.html);
        ur.record("v2-branch", 9);
        assertFalse(ur.canRedo());
    }

    @Test
    public void testPbkdf2HashingIsSaltedAndDeterministic() throws Exception {
        byte[] salt1 = SecurityManager.generateSalt();
        byte[] salt2 = SecurityManager.generateSalt();
        byte[] h1a = SecurityManager.deriveKeyBytes("4829", salt1);
        byte[] h1b = SecurityManager.deriveKeyBytes("4829", salt1);
        byte[] h2 = SecurityManager.deriveKeyBytes("4829", salt2);
        byte[] hWrong = SecurityManager.deriveKeyBytes("9999", salt1);

        assertEquals(32, h1a.length);
        assertTrue(MessageDigest.isEqual(h1a, h1b));
        assertFalse(MessageDigest.isEqual(h1a, h2));
        assertFalse(MessageDigest.isEqual(h1a, hWrong));
    }

    @Test
    public void testExportPlainTextAndMarkdown() {
        Note n = new Note();
        n.setTitle("Project Plan");
        n.setContent("Ship v1.0.0 with verified signed APK.");
        n.setFolderName("Work");
        n.setCategoryName("Important");
        ChecklistItem item = new ChecklistItem(1, "Verify signature", true, 0);

        String txt = ExportImportManager.noteToPlainText(n, Collections.singletonList(item));
        assertTrue(txt.contains("Project Plan"));
        assertTrue(txt.contains("[x] Verify signature"));
        assertTrue(txt.contains("Cartoon.inc"));

        String md = ExportImportManager.noteToMarkdown(n, Arrays.asList(item, new ChecklistItem(1, "Upload release", false, 1)));
        assertTrue(md.contains("# Project Plan"));
        assertTrue(md.contains("- [x] Verify signature"));
        assertTrue(md.contains("- [ ] Upload release"));
    }

    @Test
    public void testReminderRepeatCalculation() {
        long base = 1_700_000_000_000L;
        assertEquals(base + 86_400_000L, ReminderScheduler.computeNextTrigger(base, Reminder.REPEAT_DAILY));
        assertEquals(base + 7L * 86_400_000L, ReminderScheduler.computeNextTrigger(base, Reminder.REPEAT_WEEKLY));
        assertEquals(base + 30L * 86_400_000L, ReminderScheduler.computeNextTrigger(base, Reminder.REPEAT_MONTHLY));
        assertEquals(-1L, ReminderScheduler.computeNextTrigger(base, Reminder.REPEAT_NONE));
    }

    @Test
    public void testDateAndSizeFormatting() {
        assertEquals("00:05", DateUtils.formatDuration(5000));
        assertEquals("02:15", DateUtils.formatDuration(135000));
        assertEquals("512 B", DateUtils.formatFileSize(512));
        assertEquals("1.0 KB", DateUtils.formatFileSize(1024));
    }

    @Test
    public void testSortOptionFallback() {
        assertEquals(SortOption.ALPHA_ASC, SortOption.fromKey("alpha_asc"));
        assertEquals(SortOption.UPDATED_DESC, SortOption.fromKey("unknown_key"));
    }

    @Test
    public void testBackupJsonSchemaV2AndTemplateDefaults() {
        String validV2 = "{\"app\":\"Avengers Notepad\",\"appVersion\":\"2.0.0\",\"schemaVersion\":2,\"notes\":[{\"title\":\"Journal\",\"content\":\"Today was great\",\"noteType\":\"journal\"}]}";
        assertTrue(ValidationUtil.isValidBackupJson(validV2));
        com.cartooninc.avengersnotepad.model.NoteTemplate tpl =
                new com.cartooninc.avengersnotepad.model.NoteTemplate("Daily Journal", "Reflect", "journal", "Daily Journal", "Body", "sky", false);
        assertEquals("Daily Journal", tpl.getName());
        assertEquals("journal", tpl.getNoteType());
        assertFalse(tpl.isCustom());
        com.cartooninc.avengersnotepad.util.ExportImportManager.RestoreResult rr =
                new com.cartooninc.avengersnotepad.util.ExportImportManager.RestoreResult(3, 1, 0);
        assertEquals(3, rr.imported);
        assertEquals(1, rr.skippedDuplicates);
        assertEquals(0, rr.failed);
    }
}
