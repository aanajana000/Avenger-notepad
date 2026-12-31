package com.cartooninc.avengersnotepad.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {
    private DateUtils() {}

    public static String formatRelativeOrDate(long timestampMs) {
        if (timestampMs <= 0) return "";
        long now = System.currentTimeMillis();
        long diff = now - timestampMs;
        if (diff >= 0 && diff < 60_000L) return "Just now";
        if (diff >= 0 && diff < 3_600_000L) return (diff / 60_000L) + "m ago";

        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestampMs);
        Calendar today = Calendar.getInstance();

        if (sameDay(target, today)) {
            return "Today, " + new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(timestampMs));
        }
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(target, yesterday)) {
            return "Yesterday, " + new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(timestampMs));
        }
        if (target.get(Calendar.YEAR) == today.get(Calendar.YEAR)) {
            return new SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(new Date(timestampMs));
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(new Date(timestampMs));
    }

    public static String formatFull(long timestampMs) {
        if (timestampMs <= 0) return "—";
        return new SimpleDateFormat("EEE, MMM d, yyyy • hh:mm a", Locale.getDefault()).format(new Date(timestampMs));
    }

    public static String formatTime(long timestampMs) {
        return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(timestampMs));
    }

    public static String formatDuration(long durationMs) {
        long totalSec = Math.max(0, durationMs / 1000L);
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return String.format(Locale.getDefault(), "%02d:%02d", min, sec);
    }

    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0);
        return String.format(Locale.getDefault(), "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    public static String formatFileStamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
