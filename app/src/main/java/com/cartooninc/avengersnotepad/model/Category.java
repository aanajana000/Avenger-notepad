package com.cartooninc.avengersnotepad.model;

public class Category {
    private long id;
    private String name = "";
    private String colorHex = "#2563EB";
    private String iconName = "category";
    private boolean isDefault;
    private int noteCount;
    private long createdAt;

    public Category() {
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name == null ? "" : name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public String getColorHex() { return colorHex == null || colorHex.isEmpty() ? "#2563EB" : colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public String getIconName() { return iconName == null || iconName.isEmpty() ? "category" : iconName; }
    public void setIconName(String iconName) { this.iconName = iconName; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    public int getNoteCount() { return noteCount; }
    public void setNoteCount(int noteCount) { this.noteCount = noteCount; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
