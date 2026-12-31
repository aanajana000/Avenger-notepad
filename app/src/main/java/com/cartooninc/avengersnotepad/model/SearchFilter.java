package com.cartooninc.avengersnotepad.model;

public class SearchFilter {
    public String query = "";
    public boolean inTitle = true;
    public boolean inContent = true;
    public boolean inFolder = true;
    public boolean inCategory = true;
    public boolean inTags = true;
    public boolean pinnedOnly = false;
    public boolean favoritesOnly = false;
    public boolean includeArchived = false;
    public long dateFromMs = 0L;
    public long dateToMs = 0L;
    public String noteType = "";
    public SortOption sortOption = SortOption.UPDATED_DESC;
}
