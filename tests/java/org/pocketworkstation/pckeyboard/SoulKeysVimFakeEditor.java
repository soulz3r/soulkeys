package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Deterministic fake Android editor for Vim engine and executor tests. */
final class SoulKeysVimFakeEditor implements SoulKeysVimEditor {
    private String text;
    private int selectionStart;
    private int selectionEnd;
    private long revision;
    private final String identity;
    private boolean safe = true;
    private boolean writable = true;
    private boolean atomicMultiEdit = true;
    private SoulKeysVimViewport viewport;
    private final Map<String, SoulKeysVimMotion.Move> semanticMotions =
            new HashMap<String, SoulKeysVimMotion.Move>();
    int snapshotCalls;

    SoulKeysVimFakeEditor(String text, int cursor) {
        this(text, cursor, "fake-editor");
    }

    SoulKeysVimFakeEditor(String text, int cursor, String identity) {
        this.text = text == null ? "" : text;
        this.selectionStart = Math.max(0, Math.min(this.text.length(), cursor));
        this.selectionEnd = this.selectionStart;
        this.identity = identity;
    }

    String text() { return text; }
    int cursor() { return selectionEnd; }

    void setSafe(boolean value) { safe = value; }
    void setWritable(boolean value) { writable = value; }
    void setAtomicMultiEdit(boolean value) { atomicMultiEdit = value; }
    void setViewport(SoulKeysVimViewport value) { viewport = value; }
    void setSemanticMotion(String motion, SoulKeysVimMotion.Move result) {
        semanticMotions.put(motion, result);
    }

    @Override public SoulKeysVimMotion.Move semanticMotion(
            Snapshot snapshot, String motion, int count) {
        SoulKeysVimMotion.Move result = semanticMotions.get(motion);
        return result == null
                ? SoulKeysVimMotion.unsupportedMove(
                        snapshot == null ? 0 : snapshot.point(), -1)
                : result;
    }

    @Override public SoulKeysVimViewport viewport(Snapshot snapshot) {
        return viewport != null && viewport.isValidFor(snapshot) ? viewport : null;
    }

    @Override public boolean isSafeForTextCommands() { return safe; }
    @Override public boolean isWritable() { return writable; }
    @Override public boolean supportsAtomicMultiEdit() { return atomicMultiEdit; }

    @Override
    public Snapshot snapshot() {
        snapshotCalls++;
        return new Snapshot(text, selectionStart, selectionEnd, safe, revision, identity);
    }

    @Override
    public boolean setSelection(int anchor, int active) {
        if (anchor < 0 || active < 0 || anchor > text.length() || active > text.length()) return false;
        selectionStart = anchor;
        selectionEnd = active;
        return true;
    }

    @Override
    public boolean replace(int start, int end, String replacement) {
        if (!writable || start < 0 || end < start || end > text.length() || replacement == null) return false;
        text = text.substring(0, start) + replacement + text.substring(end);
        selectionStart = start + replacement.length();
        selectionEnd = selectionStart;
        revision++;
        return true;
    }

    @Override
    public boolean replaceDocument(String expectedText, String replacement,
            int start, int end) {
        if (!writable || expectedText == null || !expectedText.equals(text)
                || replacement == null || start < 0 || end < 0
                || start > replacement.length() || end > replacement.length()) return false;
        text = replacement;
        selectionStart = start;
        selectionEnd = end;
        revision++;
        return true;
    }

    @Override
    public boolean replaceRanges(List<Edit> edits) {
        if (!writable || !atomicMultiEdit || edits == null) return false;
        ArrayList<Edit> ordered = new ArrayList<Edit>(edits);
        Collections.sort(ordered, (left, right) -> Integer.compare(right.start, left.start));
        int previousStart = text.length() + 1;
        StringBuilder result = new StringBuilder(text);
        for (Edit edit : ordered) {
            if (edit.start < 0 || edit.end < edit.start || edit.end > text.length()
                    || edit.end > previousStart) return false;
            result.replace(edit.start, edit.end, edit.replacement);
            previousStart = edit.start;
        }
        text = result.toString();
        revision++;
        selectionStart = Math.min(selectionStart, text.length());
        selectionEnd = selectionStart;
        return true;
    }

    @Override
    public boolean commitText(String value) {
        if (!writable || value == null) return false;
        int start = Math.min(selectionStart, selectionEnd);
        int end = Math.max(selectionStart, selectionEnd);
        return replace(start, end, value);
    }

    @Override
    public boolean sendDelete(boolean backwards) {
        if (!writable) return false;
        int start = Math.min(selectionStart, selectionEnd);
        int end = Math.max(selectionStart, selectionEnd);
        if (start != end) return replace(start, end, "");
        if (backwards) start = SoulKeysVimMotion.previousBoundary(text, start);
        else end = SoulKeysVimMotion.nextBoundary(text, end);
        if (start == end) return true;
        return replace(start, end, "");
    }

    @Override
    public boolean sendKey(String key) {
        if ("Left".equals(key)) return setSelection(
                SoulKeysVimMotion.previousBoundary(text, selectionEnd),
                SoulKeysVimMotion.previousBoundary(text, selectionEnd));
        if ("Right".equals(key)) return setSelection(
                SoulKeysVimMotion.nextBoundary(text, selectionEnd),
                SoulKeysVimMotion.nextBoundary(text, selectionEnd));
        if ("Home".equals(key)) return setSelection(
                SoulKeysVimMotion.lineStart(text, selectionEnd),
                SoulKeysVimMotion.lineStart(text, selectionEnd));
        if ("End".equals(key)) return setSelection(
                SoulKeysVimMotion.lineEnd(text, selectionEnd),
                SoulKeysVimMotion.lineEnd(text, selectionEnd));
        return false;
    }

    @Override public boolean beginBatchEdit() { return true; }
    @Override public boolean endBatchEdit() { return true; }
}
