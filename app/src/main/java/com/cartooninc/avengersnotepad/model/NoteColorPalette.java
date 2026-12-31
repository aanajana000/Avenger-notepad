package com.cartooninc.avengersnotepad.model;

import android.content.Context;
import androidx.core.content.ContextCompat;
import com.cartooninc.avengersnotepad.R;

public class NoteColorPalette {
    public static final String DEFAULT_KEY = "default";

    public static class PaletteItem {
        public final String key;
        public final String label;
        public final int bgColorRes;
        public final int accentColorRes;
        public final String accentHex;

        public PaletteItem(String key, String label, int bgColorRes, int accentColorRes, String accentHex) {
            this.key = key;
            this.label = label;
            this.bgColorRes = bgColorRes;
            this.accentColorRes = accentColorRes;
            this.accentHex = accentHex;
        }
    }

    public static final PaletteItem[] ITEMS = new PaletteItem[]{
            new PaletteItem("default", "Lavender Crisp", R.color.note_default_bg, R.color.accent_default, "#7C3AED"),
            new PaletteItem("sky", "Sky Blue", R.color.note_sky_bg, R.color.accent_sky, "#0284C7"),
            new PaletteItem("indigo", "Indigo", R.color.note_indigo_bg, R.color.accent_indigo, "#4F46E5"),
            new PaletteItem("teal", "Teal", R.color.note_teal_bg, R.color.accent_teal, "#0D9488"),
            new PaletteItem("mint", "Mint", R.color.note_mint_bg, R.color.accent_mint, "#059669"),
            new PaletteItem("amber", "Amber", R.color.note_amber_bg, R.color.accent_amber, "#D97706"),
            new PaletteItem("sand", "Warm Sand", R.color.note_sand_bg, R.color.accent_sand, "#B45309"),
            new PaletteItem("rose", "Rose", R.color.note_rose_bg, R.color.accent_rose, "#E11D48"),
            new PaletteItem("violet", "Violet", R.color.note_violet_bg, R.color.accent_violet, "#7C3AED"),
            new PaletteItem("slate", "Slate", R.color.note_slate_bg, R.color.accent_slate, "#475569")
    };

    public static PaletteItem find(String key) {
        if (key != null) {
            for (PaletteItem item : ITEMS) {
                if (item.key.equalsIgnoreCase(key)) return item;
            }
        }
        return ITEMS[0];
    }

    public static int getBgColor(Context ctx, String key) {
        return ContextCompat.getColor(ctx, find(key).bgColorRes);
    }

    public static int getAccentColor(Context ctx, String key) {
        return ContextCompat.getColor(ctx, find(key).accentColorRes);
    }
}
