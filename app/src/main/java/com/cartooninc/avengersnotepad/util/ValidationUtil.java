package com.cartooninc.avengersnotepad.util;

import org.json.JSONArray;
import org.json.JSONObject;

public final class ValidationUtil {
    private ValidationUtil() {}

    public static boolean isValidPin(String pin) {
        if (pin == null) return false;
        return pin.matches("^\\d{4,6}$");
    }

    public static boolean isValidFolderName(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        return !trimmed.isEmpty() && trimmed.length() <= 60;
    }

    public static boolean isValidHexColor(String color) {
        return color != null && color.matches("^#[0-9A-Fa-f]{6}$");
    }

    public static boolean isValidBackupJson(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) return false;
        try {
            JSONObject root = new JSONObject(rawJson);
            if (!root.has("app") || !root.has("schemaVersion") || !root.has("notes")) return false;
            String app = root.optString("app", "");
            if (!"Avengers Notepad".equals(app)) return false;
            int version = root.optInt("schemaVersion", -1);
            if (version < 1 || version > 10) return false;
            JSONArray notes = root.optJSONArray("notes");
            if (notes == null) return false;
            for (int i = 0; i < notes.length(); i++) {
                if (!(notes.get(i) instanceof JSONObject)) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String sanitizeFilename(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "avengers_note";
        String cleaned = raw.trim().replaceAll("[^a-zA-Z0-9._\\- ]+", "_").replaceAll("\\s+", "_");
        if (cleaned.length() > 60) cleaned = cleaned.substring(0, 60);
        return cleaned.isEmpty() ? "avengers_note" : cleaned;
    }

    public static String normalizeUrl(String raw) {
        if (raw == null) return "";
        String url = raw.trim();
        if (url.isEmpty()) return "";
        if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("mailto:")) {
            url = "https://" + url;
        }
        return url;
    }
}
