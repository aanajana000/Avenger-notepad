package com.cartooninc.avengersnotepad.model;

public class ChecklistItem {
    private long id;
    private long noteId;
    private String noteTitle = "";
    private String text = "";
    private boolean checked;
    private int sortOrder;
    private long createdAt;
    private long updatedAt;

    public ChecklistItem() {
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public ChecklistItem(long noteId, String text, boolean checked, int sortOrder) {
        this();
        this.noteId = noteId;
        this.text = text;
        this.checked = checked;
        this.sortOrder = sortOrder;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getNoteId() { return noteId; }
    public void setNoteId(long noteId) { this.noteId = noteId; }

    public String getNoteTitle() { return noteTitle == null ? "" : noteTitle; }
    public void setNoteTitle(String noteTitle) { this.noteTitle = noteTitle == null ? "" : noteTitle; }

    public String getText() { return text == null ? "" : text; }
    public void setText(String text) { this.text = text == null ? "" : text; }

    public boolean isChecked() { return checked; }
    public void setChecked(boolean checked) { this.checked = checked; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
