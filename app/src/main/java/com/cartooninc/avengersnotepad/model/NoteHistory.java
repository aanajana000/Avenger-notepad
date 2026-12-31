package com.cartooninc.avengersnotepad.model;

public class NoteHistory {
    private long id;
    private long noteId;
    private String title = "";
    private String contentHtml = "";
    private String plainContent = "";
    private long savedAt;
    private String reason = "autosave";

    public NoteHistory() {
        this.savedAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getNoteId() { return noteId; }
    public void setNoteId(long noteId) { this.noteId = noteId; }

    public String getTitle() { return title == null ? "" : title; }
    public void setTitle(String title) { this.title = title == null ? "" : title; }

    public String getContentHtml() { return contentHtml == null ? "" : contentHtml; }
    public void setContentHtml(String contentHtml) { this.contentHtml = contentHtml == null ? "" : contentHtml; }

    public String getPlainContent() { return plainContent == null ? "" : plainContent; }
    public void setPlainContent(String plainContent) { this.plainContent = plainContent == null ? "" : plainContent; }

    public long getSavedAt() { return savedAt; }
    public void setSavedAt(long savedAt) { this.savedAt = savedAt; }

    public String getReason() { return reason == null ? "autosave" : reason; }
    public void setReason(String reason) { this.reason = reason; }
}
