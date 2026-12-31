package com.cartooninc.avengersnotepad.model;

import java.util.ArrayList;
import java.util.List;

public class Note {
    private long id;
    private String title = "";
    private String content = "";
    private String contentHtml = "";
    private String plainPreview = "";
    private Long folderId;
    private String folderName = "";
    private Long categoryId;
    private String categoryName = "";
    private String colorKey = NoteColorPalette.DEFAULT_KEY;
    private String accentColor = "#2563EB";
    private boolean pinned;
    private boolean favorite;
    private boolean archived;
    private boolean trashed;
    private boolean locked;
    private boolean encrypted;
    private boolean checklist;
    private int sortOrder;
    private int wordCount;
    private int charCount;
    private long createdAt;
    private long updatedAt;
    private long trashedAt;
    private String noteType = NoteTemplate.TYPE_NOTE;
    private long noteDate;
    private long lastOpenedAt;

    private List<Tag> tags = new ArrayList<>();
    private int checklistTotal;
    private int checklistDone;
    private int attachmentCount;
    private int audioCount;
    private boolean hasActiveReminder;
    private long nextReminderAt;

    public Note() {
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title == null ? "" : title; }
    public void setTitle(String title) { this.title = title == null ? "" : title; }

    public String getContent() { return content == null ? "" : content; }
    public void setContent(String content) { this.content = content == null ? "" : content; }

    public String getContentHtml() { return contentHtml == null ? "" : contentHtml; }
    public void setContentHtml(String contentHtml) { this.contentHtml = contentHtml == null ? "" : contentHtml; }

    public String getPlainPreview() { return plainPreview == null ? "" : plainPreview; }
    public void setPlainPreview(String plainPreview) { this.plainPreview = plainPreview == null ? "" : plainPreview; }

    public Long getFolderId() { return folderId; }
    public void setFolderId(Long folderId) { this.folderId = folderId; }

    public String getFolderName() { return folderName == null ? "" : folderName; }
    public void setFolderName(String folderName) { this.folderName = folderName == null ? "" : folderName; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName == null ? "" : categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName == null ? "" : categoryName; }

    public String getColorKey() { return colorKey == null || colorKey.isEmpty() ? NoteColorPalette.DEFAULT_KEY : colorKey; }
    public void setColorKey(String colorKey) { this.colorKey = colorKey; }

    public String getAccentColor() { return accentColor == null || accentColor.isEmpty() ? "#2563EB" : accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public boolean isPinned() { return pinned; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }

    public boolean isTrashed() { return trashed; }
    public void setTrashed(boolean trashed) { this.trashed = trashed; }

    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }

    public boolean isEncrypted() { return encrypted; }
    public void setEncrypted(boolean encrypted) { this.encrypted = encrypted; }

    public boolean isChecklist() { return checklist; }
    public void setChecklist(boolean checklist) { this.checklist = checklist; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public int getWordCount() { return wordCount; }
    public void setWordCount(int wordCount) { this.wordCount = wordCount; }

    public int getCharCount() { return charCount; }
    public void setCharCount(int charCount) { this.charCount = charCount; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public long getTrashedAt() { return trashedAt; }
    public void setTrashedAt(long trashedAt) { this.trashedAt = trashedAt; }

    public String getNoteType() { return noteType == null || noteType.isEmpty() ? NoteTemplate.TYPE_NOTE : noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public long getNoteDate() { return noteDate; }
    public void setNoteDate(long noteDate) { this.noteDate = noteDate; }

    public long getLastOpenedAt() { return lastOpenedAt; }
    public void setLastOpenedAt(long lastOpenedAt) { this.lastOpenedAt = lastOpenedAt; }

    public List<Tag> getTags() { return tags; }
    public void setTags(List<Tag> tags) { this.tags = tags == null ? new ArrayList<>() : tags; }

    public int getChecklistTotal() { return checklistTotal; }
    public void setChecklistTotal(int checklistTotal) { this.checklistTotal = checklistTotal; }

    public int getChecklistDone() { return checklistDone; }
    public void setChecklistDone(int checklistDone) { this.checklistDone = checklistDone; }

    public int getAttachmentCount() { return attachmentCount; }
    public void setAttachmentCount(int attachmentCount) { this.attachmentCount = attachmentCount; }

    public int getAudioCount() { return audioCount; }
    public void setAudioCount(int audioCount) { this.audioCount = audioCount; }

    public boolean isHasActiveReminder() { return hasActiveReminder; }
    public void setHasActiveReminder(boolean hasActiveReminder) { this.hasActiveReminder = hasActiveReminder; }

    public long getNextReminderAt() { return nextReminderAt; }
    public void setNextReminderAt(long nextReminderAt) { this.nextReminderAt = nextReminderAt; }

    public String getDisplayTitle() {
        String t = getTitle().trim();
        if (!t.isEmpty()) return t;
        String c = getPlainPreview().trim();
        if (!c.isEmpty()) {
            int nl = c.indexOf('\n');
            String first = nl > 0 ? c.substring(0, nl) : c;
            return first.length() > 42 ? first.substring(0, 42) + "…" : first;
        }
        return "Untitled Note";
    }
}
