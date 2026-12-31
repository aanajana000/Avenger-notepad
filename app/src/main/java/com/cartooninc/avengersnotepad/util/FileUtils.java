package com.cartooninc.avengersnotepad.util;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import com.cartooninc.avengersnotepad.model.Attachment;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

public final class FileUtils {
    private FileUtils() {}

    public static String getDisplayName(Context ctx, Uri uri) {
        String name = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = ctx.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) name = cursor.getString(idx);
                }
            } catch (Exception ignored) {}
        }
        if (name == null || name.isEmpty()) {
            name = uri.getLastPathSegment();
            if (name != null) {
                int cut = name.lastIndexOf('/');
                if (cut != -1) name = name.substring(cut + 1);
            }
        }
        return (name == null || name.isEmpty()) ? "Attachment" : name;
    }

    public static long getFileSize(Context ctx, Uri uri) {
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = ctx.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (idx >= 0 && !cursor.isNull(idx)) return cursor.getLong(idx);
                }
            } catch (Exception ignored) {}
        } else if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
            return new File(uri.getPath()).length();
        }
        return 0;
    }

    public static String getMimeType(Context ctx, Uri uri, String displayName) {
        ContentResolver cr = ctx.getContentResolver();
        String mime = cr.getType(uri);
        if (mime != null && !mime.isEmpty()) return mime;
        if (displayName != null && displayName.contains(".")) {
            String ext = displayName.substring(displayName.lastIndexOf('.') + 1).toLowerCase();
            String guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (guessed != null) return guessed;
        }
        return "application/octet-stream";
    }

    public static String resolveAttachmentType(String mimeType, String displayName) {
        String m = mimeType == null ? "" : mimeType.toLowerCase();
        String n = displayName == null ? "" : displayName.toLowerCase();
        if (m.startsWith("image/") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp")) {
            return Attachment.TYPE_IMAGE;
        }
        if (m.startsWith("audio/") || n.endsWith(".m4a") || n.endsWith(".mp3") || n.endsWith(".wav") || n.endsWith(".3gp")) {
            return Attachment.TYPE_AUDIO;
        }
        if (m.equals("application/pdf") || n.endsWith(".pdf")) {
            return Attachment.TYPE_PDF;
        }
        if (m.equals("text/plain") || n.endsWith(".txt") || n.endsWith(".md")) {
            return Attachment.TYPE_TXT;
        }
        if (m.contains("wordprocessingml") || n.endsWith(".docx") || n.endsWith(".doc")) {
            return Attachment.TYPE_DOCX;
        }
        return Attachment.TYPE_FILE;
    }

    public static String readTextFromUri(Context ctx, Uri uri) throws Exception {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return "";
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int len;
            while ((len = is.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        }
    }

    public static void writeTextToUri(Context ctx, Uri uri, String text) throws Exception {
        try (OutputStream os = ctx.getContentResolver().openOutputStream(uri, "wt")) {
            if (os == null) throw new IllegalStateException("Cannot open destination URI");
            os.write(text.getBytes(StandardCharsets.UTF_8));
            os.flush();
        }
    }

    public static long folderSize(File dir) {
        if (dir == null || !dir.exists()) return 0;
        if (dir.isFile()) return dir.length();
        long sum = 0;
        File[] children = dir.listFiles();
        if (children != null) {
            for (File f : children) sum += folderSize(f);
        }
        return sum;
    }
}
