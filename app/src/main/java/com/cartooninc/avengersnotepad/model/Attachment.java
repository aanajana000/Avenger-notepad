package com.cartooninc.avengersnotepad.model;

public class Attachment {
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_AUDIO = "audio";
    public static final String TYPE_PDF = "pdf";
    public static final String TYPE_TXT = "txt";
    public static final String TYPE_DOCX = "docx";
    public static final String TYPE_FILE = "file";

    private long id;
    private long noteId;
    private String noteTitle = "";
    private String type = TYPE_FILE;
    private String displayName = "";
    private String uriOrPath = "";
    private String mimeType = "";
    private long fileSize;
    private long durationMs;
    private long createdAt;

    public Attachment() {
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getNoteId() { return noteId; }
    public void setNoteId(long noteId) { this.noteId = noteId; }

    public String getNoteTitle() { return noteTitle == null ? "" : noteTitle; }
    public void setNoteTitle(String noteTitle) { this.noteTitle = noteTitle == null ? "" : noteTitle; }

    public String getType() { return type == null ? TYPE_FILE : type; }
    public void setType(String type) { this.type = type; }

    public String getDisplayName() { return displayName == null ? "" : displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName == null ? "" : displayName; }

    public String getUriOrPath() { return uriOrPath == null ? "" : uriOrPath; }
    public void setUriOrPath(String uriOrPath) { this.uriOrPath = uriOrPath == null ? "" : uriOrPath; }

    public String getMimeType() { return mimeType == null ? "" : mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType == null ? "" : mimeType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isAudio() { return TYPE_AUDIO.equals(type); }
    public boolean isImage() { return TYPE_IMAGE.equals(type); }
}
