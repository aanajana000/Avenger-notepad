package com.cartooninc.avengersnotepad.util;

import android.graphics.Typeface;
import android.text.Editable;
import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.style.AlignmentSpan;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.QuoteSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.text.style.URLSpan;
import android.text.style.UnderlineSpan;
import android.widget.EditText;
import androidx.core.text.HtmlCompat;

/**
 * Applies rich-text formatting spans cleanly to EditText and serializes/deserializes HTML.
 */
public final class RichTextHelper {
    private RichTextHelper() {}

    public static String toHtml(Spanned text) {
        if (text == null || text.length() == 0) return "";
        return HtmlCompat.toHtml(text, HtmlCompat.TO_HTML_PARAGRAPH_LINES_INDIVIDUAL);
    }

    public static Spanned fromHtml(String html) {
        if (html == null || html.isEmpty()) return HtmlCompat.fromHtml("", HtmlCompat.FROM_HTML_MODE_COMPACT);
        Spanned s = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT);
        // Trim trailing extra newlines added by HtmlCompat
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '\n') end--;
        if (end < s.length()) {
            return (Spanned) s.subSequence(0, end);
        }
        return s;
    }

    public static void toggleStyle(EditText editText, int typefaceStyle) {
        Editable ed = editText.getText();
        int start = Math.max(0, editText.getSelectionStart());
        int end = Math.max(0, editText.getSelectionEnd());
        if (start == end) return;
        if (start > end) { int t = start; start = end; end = t; }

        StyleSpan[] spans = ed.getSpans(start, end, StyleSpan.class);
        boolean exists = false;
        for (StyleSpan span : spans) {
            if (span.getStyle() == typefaceStyle) {
                ed.removeSpan(span);
                exists = true;
            }
        }
        if (!exists) {
            ed.setSpan(new StyleSpan(typefaceStyle), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void toggleUnderline(EditText editText) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) return;
        UnderlineSpan[] spans = ed.getSpans(range[0], range[1], UnderlineSpan.class);
        if (spans.length > 0) {
            for (UnderlineSpan s : spans) ed.removeSpan(s);
        } else {
            ed.setSpan(new UnderlineSpan(), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void toggleStrikethrough(EditText editText) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) return;
        StrikethroughSpan[] spans = ed.getSpans(range[0], range[1], StrikethroughSpan.class);
        if (spans.length > 0) {
            for (StrikethroughSpan s : spans) ed.removeSpan(s);
        } else {
            ed.setSpan(new StrikethroughSpan(), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void applyTextColor(EditText editText, int color) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) return;
        for (ForegroundColorSpan s : ed.getSpans(range[0], range[1], ForegroundColorSpan.class)) {
            ed.removeSpan(s);
        }
        if (color != 0) {
            ed.setSpan(new ForegroundColorSpan(color), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void applyHighlight(EditText editText, int color) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) return;
        for (BackgroundColorSpan s : ed.getSpans(range[0], range[1], BackgroundColorSpan.class)) {
            ed.removeSpan(s);
        }
        if (color != 0) {
            ed.setSpan(new BackgroundColorSpan(color), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void applyRelativeSize(EditText editText, float factor, boolean makeBold) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) range = currentLineRange(editText);
        if (range == null) return;
        for (RelativeSizeSpan s : ed.getSpans(range[0], range[1], RelativeSizeSpan.class)) {
            ed.removeSpan(s);
        }
        if (Math.abs(factor - 1.0f) > 0.01f) {
            ed.setSpan(new RelativeSizeSpan(factor), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (makeBold) {
            ed.setSpan(new StyleSpan(Typeface.BOLD), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void applyAlignment(EditText editText, Layout.Alignment alignment) {
        Editable ed = editText.getText();
        int[] line = currentLineRange(editText);
        if (line == null) return;
        for (AlignmentSpan s : ed.getSpans(line[0], line[1], AlignmentSpan.class)) {
            ed.removeSpan(s);
        }
        ed.setSpan(new AlignmentSpan.Standard(alignment), line[0], line[1], Spannable.SPAN_INCLUSIVE_INCLUSIVE);
    }

    public static void toggleCode(EditText editText) {
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range == null) return;
        TypefaceSpan[] spans = ed.getSpans(range[0], range[1], TypefaceSpan.class);
        if (spans.length > 0) {
            for (TypefaceSpan s : spans) ed.removeSpan(s);
        } else {
            ed.setSpan(new TypefaceSpan("monospace"), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ed.setSpan(new BackgroundColorSpan(0x283B82F6), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void toggleQuote(EditText editText, int accentColor) {
        Editable ed = editText.getText();
        int[] line = currentLineRange(editText);
        if (line == null) return;
        QuoteSpan[] spans = ed.getSpans(line[0], line[1], QuoteSpan.class);
        if (spans.length > 0) {
            for (QuoteSpan s : spans) ed.removeSpan(s);
        } else {
            ed.setSpan(new QuoteSpan(accentColor), line[0], line[1], Spannable.SPAN_INCLUSIVE_INCLUSIVE);
        }
    }

    public static void applyHyperlink(EditText editText, String rawUrl) {
        String url = ValidationUtil.normalizeUrl(rawUrl);
        if (url.isEmpty()) return;
        Editable ed = editText.getText();
        int[] range = selectionRange(editText);
        if (range != null) {
            for (URLSpan s : ed.getSpans(range[0], range[1], URLSpan.class)) {
                ed.removeSpan(s);
            }
            ed.setSpan(new URLSpan(url), range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
            int pos = Math.max(0, editText.getSelectionStart());
            ed.insert(pos, url);
            ed.setSpan(new URLSpan(url), pos, pos + url.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void toggleBulletPrefix(EditText editText) {
        toggleLinePrefix(editText, "• ", false);
    }

    public static void toggleNumberedList(EditText editText) {
        toggleLinePrefix(editText, "1. ", true);
    }

    private static void toggleLinePrefix(EditText editText, String prefix, boolean numbered) {
        Editable ed = editText.getText();
        int start = Math.max(0, editText.getSelectionStart());
        int end = Math.max(0, editText.getSelectionEnd());
        if (start > end) { int t = start; start = end; end = t; }
        String full = ed.toString();
        int blockStart = full.lastIndexOf('\n', Math.max(0, start - 1)) + 1;
        int blockEnd = full.indexOf('\n', end);
        if (blockEnd == -1) blockEnd = full.length();

        String block = full.substring(blockStart, blockEnd);
        String[] lines = block.split("\n", -1);
        StringBuilder out = new StringBuilder();
        boolean allHave = true;
        for (String l : lines) {
            if (numbered) {
                if (!l.matches("^\\d+\\.\\s.*")) { allHave = false; break; }
            } else {
                if (!l.startsWith(prefix)) { allHave = false; break; }
            }
        }
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i];
            if (i > 0) out.append('\n');
            if (allHave) {
                if (numbered) out.append(l.replaceFirst("^\\d+\\.\\s", ""));
                else out.append(l.startsWith(prefix) ? l.substring(prefix.length()) : l);
            } else {
                if (numbered) out.append(i + 1).append(". ").append(l.replaceFirst("^\\d+\\.\\s", ""));
                else out.append(l.startsWith(prefix) ? l : prefix + l);
            }
        }
        ed.replace(blockStart, blockEnd, out.toString());
    }

    public static void insertInlineCheckbox(EditText editText) {
        Editable ed = editText.getText();
        int pos = Math.max(0, editText.getSelectionStart());
        String insert = (pos > 0 && ed.charAt(pos - 1) != '\n') ? "\n☐ " : "☐ ";
        ed.insert(pos, insert);
    }

    private static int[] selectionRange(EditText editText) {
        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        if (start < 0 || end < 0 || start == end) return null;
        if (start > end) { int t = start; start = end; end = t; }
        return new int[]{start, end};
    }

    private static int[] currentLineRange(EditText editText) {
        Editable ed = editText.getText();
        int pos = Math.max(0, editText.getSelectionStart());
        if (ed.length() == 0) return null;
        String text = ed.toString();
        int lineStart = text.lastIndexOf('\n', Math.max(0, pos - 1)) + 1;
        int lineEnd = text.indexOf('\n', pos);
        if (lineEnd == -1) lineEnd = ed.length();
        if (lineStart >= lineEnd) return null;
        return new int[]{lineStart, lineEnd};
    }
}
