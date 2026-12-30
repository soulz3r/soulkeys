package org.pocketworkstation.pckeyboard;

import android.os.Build;
import android.os.IBinder;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Android InputConnection adapter for the independent SoulKeys Vim engine.
 *
 * This adapter only exposes document text when a full extracted snapshot is
 * available from a normal, non-sensitive editor. It never reads terminal,
 * password, or no-personalized-learning fields.
 */
public final class SoulKeysVimAndroidEditor implements SoulKeysVimEditor {
    private static final int MAX_EXTRACTED_CHARS = 1024 * 1024;
    private static final AtomicLong NEXT_SESSION = new AtomicLong(1L);
    private static final Map<InputConnection, Session> SESSIONS =
            new WeakHashMap<InputConnection, Session>();

    private static final class Session {
        final long id;
        final AtomicLong revision = new AtomicLong();

        Session(long id) {
            this.id = id;
        }
    }

    private final InputConnection connection;
    private final EditorInfo editorInfo;
    private final boolean terminalOwned;
    private final String identity;
    private final Session session;
    private final long sessionId;

    public SoulKeysVimAndroidEditor(InputConnection connection, EditorInfo editorInfo,
            boolean terminalOwned) {
        this.connection = connection;
        this.editorInfo = editorInfo;
        this.terminalOwned = terminalOwned;
        this.session = sessionFor(connection);
        this.sessionId = session.id;
        String packageName = editorInfo == null ? "" : safe(editorInfo.packageName);
        int fieldId = editorInfo == null ? -1 : editorInfo.fieldId;
        this.identity = packageName + ":" + fieldId + ":" + sessionId;
    }

    private static synchronized Session sessionFor(InputConnection connection) {
        if (connection == null) return new Session(NEXT_SESSION.getAndIncrement());
        Session current = SESSIONS.get(connection);
        if (current == null) {
            current = new Session(NEXT_SESSION.getAndIncrement());
            SESSIONS.put(connection, current);
        }
        return current;
    }

    private IBinder optionalExtraBinder(String key) {
        if (editorInfo == null || editorInfo.extras == null || key == null) return null;
        try {
            return editorInfo.extras.getBinder(key);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public boolean isTerminalOwned() {
        return terminalOwned;
    }

    @Override
    public boolean isSafeForTextCommands() {
        if (connection == null || editorInfo == null || terminalOwned) return false;
        if (editorInfo.inputType == InputType.TYPE_NULL) return false;
        if ((editorInfo.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) {
            return false;
        }
        int inputClass = editorInfo.inputType & InputType.TYPE_MASK_CLASS;
        int variation = editorInfo.inputType & InputType.TYPE_MASK_VARIATION;
        if (inputClass == InputType.TYPE_CLASS_TEXT
                && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) {
            return false;
        }
        return inputClass != InputType.TYPE_CLASS_NUMBER
                || variation != InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }

    @Override
    public SoulKeysVimViewport viewport(Snapshot snapshot) {
        if (!isSafeForTextCommands() || terminalOwned
                || !SoulKeysVimEditor.isValid(snapshot)
                || editorInfo == null || editorInfo.extras == null) return null;
        return SoulKeysVimViewportBridge.query(
                optionalExtraBinder(SoulKeysVimViewportBridge.EXTRA_KEY), snapshot);
    }

    @Override
    public SoulKeysVimMotion.Move semanticMotion(
            Snapshot snapshot, String motion, int count) {
        if (!isSafeForTextCommands() || terminalOwned
                || !SoulKeysVimEditor.isValid(snapshot)
                || editorInfo == null || editorInfo.extras == null) {
            return SoulKeysVimMotion.unsupportedMove(
                    snapshot == null ? 0 : snapshot.point(), -1);
        }
        return SoulKeysVimSemanticBridge.query(
                optionalExtraBinder(SoulKeysVimSemanticBridge.EXTRA_KEY),
                snapshot, motion, count);
    }

    @Override
    public boolean isWritable() {
        return connection != null;
    }

    @Override
    public boolean supportsAtomicMultiEdit() {
        return isSafeForTextCommands() && isWritable();
    }

    @Override
    public Snapshot snapshot() {
        if (!isSafeForTextCommands()) return null;
        ExtractedTextRequest request = new ExtractedTextRequest();
        request.token = (int) (sessionId & 0x7fffffff);
        request.hintMaxChars = MAX_EXTRACTED_CHARS;
        request.hintMaxLines = Integer.MAX_VALUE;
        ExtractedText extracted;
        try {
            extracted = connection.getExtractedText(request, 0);
        } catch (RuntimeException error) {
            return null;
        }
        if (extracted == null || extracted.text == null
                || extracted.startOffset != 0
                || extracted.partialStartOffset != -1
                || extracted.partialEndOffset != -1
                || extracted.text.length() >= MAX_EXTRACTED_CHARS) {
            return null;
        }
        int start = extracted.selectionStart;
        int end = extracted.selectionEnd;
        if (start < 0 || end < 0 || start > extracted.text.length()
                || end > extracted.text.length()) return null;
        return new Snapshot(extracted.text.toString(), start, end,
                true, session.revision.get(), identity);
    }

    @Override
    public boolean setSelection(int anchor, int active) {
        Snapshot current = snapshot();
        if (!SoulKeysVimEditor.isValid(current) || anchor < 0 || active < 0
                || anchor > current.text.length() || active > current.text.length()) return false;
        try {
            return connection.setSelection(anchor, active);
        } catch (RuntimeException error) {
            return false;
        }
    }

    @Override
    public boolean replace(int start, int end, String replacement) {
        Snapshot current = snapshot();
        if (!SoulKeysVimEditor.isValid(current) || replacement == null || start < 0 || end < start
                || end > current.text.length()) return false;
        String updated = current.text.substring(0, start)
                + replacement + current.text.substring(end);
        int cursor = start + replacement.length();
        return replaceDocument(current.text, updated, cursor, cursor);
    }

    @Override
    public boolean replaceDocument(String expectedText, String replacement,
            int selectionStart, int selectionEnd) {
        if (!isSafeForTextCommands() || !isWritable()
                || expectedText == null || replacement == null) return false;
        Snapshot current = snapshot();
        if (!SoulKeysVimEditor.isValid(current) || !expectedText.equals(current.text)
                || selectionStart < 0 || selectionEnd < 0
                || selectionStart > replacement.length()
                || selectionEnd > replacement.length()) return false;
        boolean batch = false;
        boolean selectionChanged = false;
        boolean textCommitted = false;
        try {
            // Batch editing is an optional grouping capability, not a prerequisite
            // for InputConnection edits. Some valid hosts return false here.
            batch = connection.beginBatchEdit();
            if (!expectedText.equals(snapshotText())) return false;
            // commitText replaces an active composing region before it replaces the
            // selection. Finish composition first so the full-buffer replacement
            // cannot accidentally replace only the IME's current composing word.
            if (!connection.finishComposingText()) return false;
            if (!connection.setSelection(0, current.text.length())) return false;
            selectionChanged = true;
            if (!connection.commitText(replacement, 1)) {
                restoreSelection(current);
                return false;
            }
            textCommitted = true;
            session.revision.incrementAndGet();
            if (!connection.setSelection(selectionStart, selectionEnd)) {
                rollbackDocument(current, replacement);
                return false;
            }
            return true;
        } catch (RuntimeException error) {
            if (textCommitted) rollbackDocument(current, replacement);
            else if (selectionChanged) restoreSelection(current);
            return false;
        } finally {
            if (batch) {
                try {
                    connection.endBatchEdit();
                } catch (RuntimeException ignored) {
                    // The host has already received the edit; batch cleanup is best effort.
                }
            }
        }
    }

    private String snapshotText() {
        Snapshot latest = snapshot();
        return SoulKeysVimEditor.isValid(latest) ? latest.text : null;
    }

    private void restoreSelection(Snapshot snapshot) {
        try {
            connection.setSelection(snapshot.selectionStart, snapshot.selectionEnd);
        } catch (RuntimeException ignored) {
            // Selection restoration is best effort when the host has failed.
        }
    }

    private void rollbackDocument(Snapshot original, String replacement) {
        try {
            Snapshot current = snapshot();
            if (!SoulKeysVimEditor.isValid(current) || !replacement.equals(current.text)) return;
            if (!connection.finishComposingText()) return;
            if (!connection.setSelection(0, current.text.length())) return;
            if (!connection.commitText(original.text, 1)) return;
            session.revision.incrementAndGet();
            restoreSelection(original);
        } catch (RuntimeException ignored) {
            // Never overwrite a document that no longer matches our committed replacement.
        }
    }

    @Override
    public boolean replaceRanges(List<Edit> edits) {
        Snapshot current = snapshot();
        if (!SoulKeysVimEditor.isValid(current) || edits == null || edits.isEmpty()
                || !supportsAtomicMultiEdit()) return false;
        ArrayList<Edit> ordered = new ArrayList<Edit>(edits.size());
        for (Edit edit : edits) {
            if (edit == null) return false;
            ordered.add(edit);
        }
        Collections.sort(ordered, (left, right) -> Integer.compare(right.start, left.start));
        StringBuilder updated = new StringBuilder(current.text);
        int previousStart = current.text.length() + 1;
        boolean first = true;
        for (Edit edit : ordered) {
            if (edit == null || edit.start < 0 || edit.end < edit.start
                    || edit.end > current.text.length() || edit.end > previousStart
                    || (!first && edit.start >= previousStart)) return false;
            if (!isGraphemeBoundary(current.text, edit.start)
                    || !isGraphemeBoundary(current.text, edit.end)) return false;
            updated.replace(edit.start, edit.end, edit.replacement);
            previousStart = edit.start;
            first = false;
        }
        return replaceDocument(current.text, updated.toString(),
                Math.min(current.selectionStart, updated.length()),
                Math.min(current.selectionEnd, updated.length()));
    }

    @Override
    public boolean commitText(String text) {
        if (!isSafeForTextCommands() || text == null) return false;
        try {
            boolean accepted = connection.commitText(text, 1);
            if (accepted) session.revision.incrementAndGet();
            return accepted;
        } catch (RuntimeException error) {
            return false;
        }
    }

    @Override
    public boolean sendDelete(boolean backwards) {
        if (!isSafeForTextCommands()) return false;
        int keyCode = backwards ? KeyEvent.KEYCODE_DEL : KeyEvent.KEYCODE_FORWARD_DEL;
        return sendKeyCode(keyCode);
    }

    @Override
    public boolean sendKey(String normalizedKey) {
        if (normalizedKey == null) return false;
        if ("Left".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_DPAD_LEFT);
        if ("Right".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT);
        if ("Up".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_DPAD_UP);
        if ("Down".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_DPAD_DOWN);
        if ("Home".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_MOVE_HOME);
        if ("End".equals(normalizedKey)) return sendKeyCode(KeyEvent.KEYCODE_MOVE_END);
        return false;
    }

    @Override
    public boolean beginBatchEdit() {
        if (connection == null) return false;
        try {
            return connection.beginBatchEdit();
        } catch (RuntimeException error) {
            return false;
        }
    }

    @Override
    public boolean endBatchEdit() {
        if (connection == null) return false;
        try {
            return connection.endBatchEdit();
        } catch (RuntimeException error) {
            return false;
        }
    }

    private boolean sendKeyCode(int keyCode) {
        if (connection == null) return false;
        try {
            boolean down = connection.sendKeyEvent(
                    new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            boolean up = connection.sendKeyEvent(
                    new KeyEvent(KeyEvent.ACTION_UP, keyCode));
            return down && up;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static boolean isGraphemeBoundary(String text, int offset) {
        return SoulKeysVimMotion.isGraphemeBoundary(text, offset);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
