package com.cartooninc.avengersnotepad.model;

public class Tag {
    private long id;
    private String name = "";
    private String colorHex = "#3B82F6";
    private long createdAt;

    public Tag() {
        this.createdAt = System.currentTimeMillis();
    }

    public Tag(long id, String name, String colorHex) {
        this.id = id;
        this.name = name;
        this.colorHex = colorHex;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name == null ? "" : name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public String getColorHex() { return colorHex == null || colorHex.isEmpty() ? "#3B82F6" : colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
