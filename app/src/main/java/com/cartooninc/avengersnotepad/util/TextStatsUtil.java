package com.cartooninc.avengersnotepad.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextStatsUtil {
    private static final Pattern WORD_PATTERN = Pattern.compile("\\S+");

    private TextStatsUtil() {}

    public static int countWords(String text) {
        if (text == null || text.trim().isEmpty()) return 0;
        Matcher m = WORD_PATTERN.matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    public static int countChars(String text) {
        return text == null ? 0 : text.length();
    }

    public static String makePreview(String plainText, int maxChars) {
        if (plainText == null) return "";
        String cleaned = plainText.replace('\r', ' ').replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
        if (cleaned.length() <= maxChars) return cleaned;
        return cleaned.substring(0, Math.max(0, maxChars - 1)).trim() + "…";
    }

    public static String stripHtml(String html) {
        if (html == null || html.isEmpty()) return "";
        return html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n")
                .replaceAll("(?i)</li>", "\n")
                .replaceAll("(?i)</div>", "\n")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .trim();
    }
}
