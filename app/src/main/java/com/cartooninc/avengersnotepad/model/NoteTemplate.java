package com.cartooninc.avengersnotepad.model;

public class NoteTemplate {
    public static final String TYPE_NOTE = "note";
    public static final String TYPE_JOURNAL = "journal";
    public static final String TYPE_DIARY = "diary";
    public static final String TYPE_PLANNER = "planner";
    public static final String TYPE_MEETING = "meeting";
    public static final String TYPE_STUDY = "study";
    public static final String TYPE_SHOPPING = "shopping";
    public static final String TYPE_CHECKLIST = "checklist";

    private long id;
    private String name = "";
    private String description = "";
    private String noteType = TYPE_NOTE;
    private String titleTemplate = "";
    private String bodyTemplate = "";
    private String colorKey = NoteColorPalette.DEFAULT_KEY;
    private boolean custom;
    private long createdAt;

    public NoteTemplate() {
        this.createdAt = System.currentTimeMillis();
    }

    public NoteTemplate(String name, String description, String noteType, String titleTemplate,
                        String bodyTemplate, String colorKey, boolean custom) {
        this();
        this.name = name;
        this.description = description;
        this.noteType = noteType;
        this.titleTemplate = titleTemplate;
        this.bodyTemplate = bodyTemplate;
        this.colorKey = colorKey;
        this.custom = custom;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name == null ? "" : name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public String getDescription() { return description == null ? "" : description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }

    public String getNoteType() { return noteType == null || noteType.isEmpty() ? TYPE_NOTE : noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public String getTitleTemplate() { return titleTemplate == null ? "" : titleTemplate; }
    public void setTitleTemplate(String titleTemplate) { this.titleTemplate = titleTemplate == null ? "" : titleTemplate; }

    public String getBodyTemplate() { return bodyTemplate == null ? "" : bodyTemplate; }
    public void setBodyTemplate(String bodyTemplate) { this.bodyTemplate = bodyTemplate == null ? "" : bodyTemplate; }

    public String getColorKey() { return colorKey == null || colorKey.isEmpty() ? NoteColorPalette.DEFAULT_KEY : colorKey; }
    public void setColorKey(String colorKey) { this.colorKey = colorKey; }

    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
