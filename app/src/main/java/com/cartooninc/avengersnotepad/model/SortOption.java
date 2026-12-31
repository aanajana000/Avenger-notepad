package com.cartooninc.avengersnotepad.model;

public enum SortOption {
    UPDATED_DESC("updated_desc", "Recently Updated", "is_pinned DESC, updated_at DESC"),
    CREATED_DESC("created_desc", "Recently Created", "is_pinned DESC, created_at DESC"),
    ALPHA_ASC("alpha_asc", "Alphabetical (A–Z)", "is_pinned DESC, LOWER(CASE WHEN title = '' THEN plain_preview ELSE title END) ASC"),
    FAVORITES_FIRST("favorites_first", "Favorites First", "is_favorite DESC, is_pinned DESC, updated_at DESC"),
    PINNED_FIRST("pinned_first", "Pinned First", "is_pinned DESC, is_favorite DESC, updated_at DESC");

    public final String key;
    public final String label;
    public final String sqlOrderBy;

    SortOption(String key, String label, String sqlOrderBy) {
        this.key = key;
        this.label = label;
        this.sqlOrderBy = sqlOrderBy;
    }

    public static SortOption fromKey(String key) {
        if (key != null) {
            for (SortOption opt : values()) {
                if (opt.key.equals(key)) return opt;
            }
        }
        return UPDATED_DESC;
    }
}
