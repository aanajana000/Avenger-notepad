package com.cartooninc.avengersnotepad.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.cartooninc.avengersnotepad.model.NoteColorPalette;
import com.cartooninc.avengersnotepad.model.SortOption;
import com.cartooninc.avengersnotepad.util.ThemeHelper;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * Persists all user preferences inside SQLite user_settings table so settings
 * stay unified, offline, and easily resettable.
 */
public class SettingsManager {
    public static final String KEY_THEME = "theme_mode";
    public static final String KEY_VIEW_MODE = "view_mode";
    public static final String KEY_SORT_OPTION = "sort_option";
    public static final String KEY_DEFAULT_COLOR = "default_note_color";
    public static final String KEY_FONT_SIZE = "editor_font_size";
    public static final String KEY_AUTOSAVE_MS = "autosave_interval_ms";
    public static final String KEY_SPELLCHECK = "spellcheck_enabled";
    public static final String KEY_CONFIRM_DELETE = "confirm_delete";
    public static final String KEY_HIDE_LOCKED_PREVIEW = "hide_locked_preview";
    public static final String KEY_FLAG_SECURE = "flag_secure_enabled";
    public static final String KEY_REMINDERS_ENABLED = "reminders_enabled";
    public static final String KEY_REMINDER_VIBRATE = "reminder_vibrate";
    public static final String KEY_HIGH_CONTRAST = "high_contrast_cards";
    public static final String KEY_LARGE_TOUCH = "large_touch_targets";
    public static final String KEY_ONBOARDING_DONE = "onboarding_done";
    public static final String KEY_SEARCH_HISTORY = "search_history_json";
    public static final String KEY_USER_NAME = "user_display_name";
    public static final String KEY_ACCENT_COLOR = "accent_color_key";
    public static final String KEY_SHOW_GREETING = "dash_show_greeting";
    public static final String KEY_SHOW_STATS = "dash_show_stats";
    public static final String KEY_SHOW_QUICK_ACTIONS = "dash_show_quick_actions";
    public static final String KEY_SHOW_RECENT = "dash_show_recent";
    public static final String KEY_ANIMATIONS_ENABLED = "animations_enabled";

    public static final String VIEW_LIST = "list";
    public static final String VIEW_GRID = "grid";

    private final DatabaseHelper dbHelper;

    public SettingsManager(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    public String getString(String key, String defaultVal) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.query(DatabaseHelper.T_USER_SETTINGS,
                new String[]{"value"}, "key = ?", new String[]{key}, null, null, null)) {
            if (c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return defaultVal;
    }

    public void putString(String key, String value) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value == null ? "" : value);
        cv.put("updated_at", System.currentTimeMillis());
        db.insertWithOnConflict(DatabaseHelper.T_USER_SETTINGS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean getBoolean(String key, boolean defaultVal) {
        return Boolean.parseBoolean(getString(key, String.valueOf(defaultVal)));
    }

    public void putBoolean(String key, boolean val) {
        putString(key, String.valueOf(val));
    }

    public int getInt(String key, int defaultVal) {
        try { return Integer.parseInt(getString(key, String.valueOf(defaultVal))); }
        catch (Exception e) { return defaultVal; }
    }

    public void putInt(String key, int val) {
        putString(key, String.valueOf(val));
    }

    public String getThemeMode() { return getString(KEY_THEME, ThemeHelper.THEME_SYSTEM); }
    public void setThemeMode(String mode) { putString(KEY_THEME, mode); }

    public String getViewMode() { return getString(KEY_VIEW_MODE, VIEW_LIST); }
    public void setViewMode(String mode) { putString(KEY_VIEW_MODE, mode); }

    public SortOption getSortOption() { return SortOption.fromKey(getString(KEY_SORT_OPTION, SortOption.UPDATED_DESC.key)); }
    public void setSortOption(SortOption opt) { putString(KEY_SORT_OPTION, opt.key); }

    public String getDefaultNoteColor() { return getString(KEY_DEFAULT_COLOR, NoteColorPalette.DEFAULT_KEY); }
    public void setDefaultNoteColor(String colorKey) { putString(KEY_DEFAULT_COLOR, colorKey); }

    public int getFontSizeSp() { return getInt(KEY_FONT_SIZE, 16); }
    public void setFontSizeSp(int sp) { putInt(KEY_FONT_SIZE, Math.max(12, Math.min(26, sp))); }

    public int getAutosaveIntervalMs() { return getInt(KEY_AUTOSAVE_MS, 1500); }
    public void setAutosaveIntervalMs(int ms) { putInt(KEY_AUTOSAVE_MS, Math.max(500, ms)); }

    public boolean isSpellcheckEnabled() { return getBoolean(KEY_SPELLCHECK, true); }
    public void setSpellcheckEnabled(boolean v) { putBoolean(KEY_SPELLCHECK, v); }

    public boolean isConfirmDeleteEnabled() { return getBoolean(KEY_CONFIRM_DELETE, true); }
    public void setConfirmDeleteEnabled(boolean v) { putBoolean(KEY_CONFIRM_DELETE, v); }

    public boolean isHideLockedPreview() { return getBoolean(KEY_HIDE_LOCKED_PREVIEW, true); }
    public void setHideLockedPreview(boolean v) { putBoolean(KEY_HIDE_LOCKED_PREVIEW, v); }

    public boolean isFlagSecureEnabled() { return getBoolean(KEY_FLAG_SECURE, false); }
    public void setFlagSecureEnabled(boolean v) { putBoolean(KEY_FLAG_SECURE, v); }

    public boolean isRemindersEnabled() { return getBoolean(KEY_REMINDERS_ENABLED, true); }
    public void setRemindersEnabled(boolean v) { putBoolean(KEY_REMINDERS_ENABLED, v); }

    public boolean isReminderVibrate() { return getBoolean(KEY_REMINDER_VIBRATE, true); }
    public void setReminderVibrate(boolean v) { putBoolean(KEY_REMINDER_VIBRATE, v); }

    public boolean isHighContrastCards() { return getBoolean(KEY_HIGH_CONTRAST, false); }
    public void setHighContrastCards(boolean v) { putBoolean(KEY_HIGH_CONTRAST, v); }

    public boolean isLargeTouchTargets() { return getBoolean(KEY_LARGE_TOUCH, false); }
    public void setLargeTouchTargets(boolean v) { putBoolean(KEY_LARGE_TOUCH, v); }

    public boolean isOnboardingDone() { return getBoolean(KEY_ONBOARDING_DONE, false); }
    public void setOnboardingDone(boolean done) { putBoolean(KEY_ONBOARDING_DONE, done); }

    public String getUserDisplayName() { return getString(KEY_USER_NAME, ""); }
    public void setUserDisplayName(String name) { putString(KEY_USER_NAME, name == null ? "" : name.trim()); }

    public String getAccentColorKey() { return getString(KEY_ACCENT_COLOR, "blue"); }
    public void setAccentColorKey(String key) { putString(KEY_ACCENT_COLOR, key); }

    public boolean isShowGreeting() { return getBoolean(KEY_SHOW_GREETING, true); }
    public void setShowGreeting(boolean v) { putBoolean(KEY_SHOW_GREETING, v); }

    public boolean isShowStats() { return getBoolean(KEY_SHOW_STATS, true); }
    public void setShowStats(boolean v) { putBoolean(KEY_SHOW_STATS, v); }

    public boolean isShowQuickActions() { return getBoolean(KEY_SHOW_QUICK_ACTIONS, true); }
    public void setShowQuickActions(boolean v) { putBoolean(KEY_SHOW_QUICK_ACTIONS, v); }

    public boolean isShowRecent() { return getBoolean(KEY_SHOW_RECENT, true); }
    public void setShowRecent(boolean v) { putBoolean(KEY_SHOW_RECENT, v); }

    public boolean isAnimationsEnabled() { return getBoolean(KEY_ANIMATIONS_ENABLED, true); }
    public void setAnimationsEnabled(boolean v) { putBoolean(KEY_ANIMATIONS_ENABLED, v); }

    public List<String> getSearchHistory() {
        List<String> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(getString(KEY_SEARCH_HISTORY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String q = arr.optString(i, "").trim();
                if (!q.isEmpty()) list.add(q);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void addSearchHistory(String query) {
        if (query == null) return;
        String q = query.trim();
        if (q.length() < 2) return;
        List<String> current = getSearchHistory();
        current.removeIf(item -> item.equalsIgnoreCase(q));
        current.add(0, q);
        while (current.size() > 15) current.remove(current.size() - 1);
        JSONArray arr = new JSONArray();
        for (String s : current) arr.put(s);
        putString(KEY_SEARCH_HISTORY, arr.toString());
    }

    public void clearSearchHistory() {
        putString(KEY_SEARCH_HISTORY, "[]");
    }

    public void resetToDefaults() {
        boolean onboarding = isOnboardingDone();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.T_USER_SETTINGS, null, null);
        setOnboardingDone(onboarding);
    }
}
