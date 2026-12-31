package com.cartooninc.avengersnotepad.model;

public class Folder {
    private long id;
    private String name = "";
    private Long parentId;
    private String colorHex = "#7C3AED";
    private String iconName = "folder";
    private int sortOrder;
    private int noteCount;
    private long createdAt;
    private long updatedAt;

    public Folder() {
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name == null ? "" : name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getColorHex() { return colorHex == null || colorHex.isEmpty() ? "#7C3AED" : colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public String getIconName() { return iconName == null || iconName.isEmpty() ? "folder" : iconName; }
    public void setIconName(String iconName) { this.iconName = iconName; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public int getNoteCount() { return noteCount; }
    public void setNoteCount(int noteCount) { this.noteCount = noteCount; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
