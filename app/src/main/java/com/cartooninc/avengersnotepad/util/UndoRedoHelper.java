package com.cartooninc.avengersnotepad.util;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Bounded Undo/Redo stack storing HTML snapshots + cursor positions.
 * Pure Java so it can be unit-tested thoroughly.
 */
public class UndoRedoHelper {
    public static class Snapshot {
        public final String html;
        public final int cursor;

        public Snapshot(String html, int cursor) {
            this.html = html == null ? "" : html;
            this.cursor = Math.max(0, cursor);
        }
    }

    private final int maxEntries;
    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private Snapshot current;
    private boolean applying = false;

    public UndoRedoHelper(int maxEntries) {
        this.maxEntries = Math.max(10, maxEntries);
    }

    public void reset(String initialHtml, int cursor) {
        undoStack.clear();
        redoStack.clear();
        current = new Snapshot(initialHtml, cursor);
    }

    public void record(String html, int cursor) {
        if (applying) return;
        String safe = html == null ? "" : html;
        if (current != null && current.html.equals(safe)) return;
        if (current != null) {
            undoStack.push(current);
            while (undoStack.size() > maxEntries) {
                undoStack.removeLast();
            }
        }
        current = new Snapshot(safe, cursor);
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public Snapshot undo() {
        if (undoStack.isEmpty()) return null;
        if (current != null) redoStack.push(current);
        current = undoStack.pop();
        return current;
    }

    public Snapshot redo() {
        if (redoStack.isEmpty()) return null;
        if (current != null) undoStack.push(current);
        current = redoStack.pop();
        return current;
    }

    public void setApplying(boolean applying) {
        this.applying = applying;
    }

    public boolean isApplying() {
        return applying;
    }
}
