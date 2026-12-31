package com.cartooninc.avengersnotepad.model;

public class Reminder {
    public static final String REPEAT_NONE = "none";
    public static final String REPEAT_DAILY = "daily";
    public static final String REPEAT_WEEKLY = "weekly";
    public static final String REPEAT_MONTHLY = "monthly";

    private long id;
    private long noteId;
    private String noteTitle = "";
    private String title = "";
    private String message = "";
    private long triggerAt;
    private String repeatRule = REPEAT_NONE;
    private boolean active = true;
    private int notificationId;
    private long createdAt;

    public Reminder() {
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getNoteId() { return noteId; }
    public void setNoteId(long noteId) { this.noteId = noteId; }

    public String getNoteTitle() { return noteTitle == null ? "" : noteTitle; }
    public void setNoteTitle(String noteTitle) { this.noteTitle = noteTitle == null ? "" : noteTitle; }

    public String getTitle() { return title == null ? "" : title; }
    public void setTitle(String title) { this.title = title == null ? "" : title; }

    public String getMessage() { return message == null ? "" : message; }
    public void setMessage(String message) { this.message = message == null ? "" : message; }

    public long getTriggerAt() { return triggerAt; }
    public void setTriggerAt(long triggerAt) { this.triggerAt = triggerAt; }

    public String getRepeatRule() { return repeatRule == null || repeatRule.isEmpty() ? REPEAT_NONE : repeatRule; }
    public void setRepeatRule(String repeatRule) { this.repeatRule = repeatRule; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getNotificationId() { return notificationId; }
    public void setNotificationId(int notificationId) { this.notificationId = notificationId; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
