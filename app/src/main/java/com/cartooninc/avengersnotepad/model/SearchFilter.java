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
    public SortOption sortOption = SortOption.UPDATED_DESC;
}
