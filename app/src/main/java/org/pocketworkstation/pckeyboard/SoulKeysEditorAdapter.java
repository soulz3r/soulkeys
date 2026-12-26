package org.pocketworkstation.pckeyboard;

import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;

/** Android host adapter. It is the only SoulKeys layer that inspects InputConnection capabilities. */
public final class SoulKeysEditorAdapter {
    public static final String EXTRA_SUPPORTS_UNDO =
            "com.soulz3r.soulkeys.extra.SUPPORTS_UNDO";
    public static final String EXTRA_SUPPORTS_REDO =
            "com.soulz3r.soulkeys.extra.SUPPORTS_REDO";

    private final InputConnection connection;
    private final EditorInfo editorInfo;

    public SoulKeysEditorAdapter(InputConnection connection, EditorInfo editorInfo) {
        this.connection = connection;
        this.editorInfo = editorInfo;
    }

    public boolean isTerminalOwned() {
        return editorInfo != null && editorInfo.inputType == InputType.TYPE_NULL;
    }

    /** Password fields are a hard no-command boundary. */
    public boolean isPasswordField() {
        if (editorInfo == null) return false;
        int inputClass = editorInfo.inputType & InputType.TYPE_MASK_CLASS;
        int variation = editorInfo.inputType & InputType.TYPE_MASK_VARIATION;
        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        }
        return inputClass == InputType.TYPE_CLASS_NUMBER
                && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }

    /** A no-personalized-learning field is editable, but its text must never be read. */
    public boolean isSensitive() {
        return isPasswordField() || (editorInfo != null
                && (editorInfo.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0);
    }

    public boolean mayReadText() {
        return connection != null && editorInfo != null
                && SoulKeysEditorCapabilities.allowsSurroundingText(
                        true, isTerminalOwned(), isSensitive());
    }

    public String textBeforeCursor(int maximumCharacters) {
        if (!mayReadText() || maximumCharacters <= 0) return "";
        CharSequence value = connection.getTextBeforeCursor(maximumCharacters, 0);
        return value == null ? "" : value.toString();
    }

    public String textAfterCursor(int maximumCharacters) {
        if (!mayReadText() || maximumCharacters <= 0) return "";
        CharSequence value = connection.getTextAfterCursor(maximumCharacters, 0);
        return value == null ? "" : value.toString();
    }

    /** Returns text only when the host supplies the complete buffer, never a partial window. */
    public ExtractedText completeText(int maximumCharacters) {
        if (!mayReadText() || maximumCharacters <= 0) return null;
        ExtractedTextRequest request = new ExtractedTextRequest();
        request.hintMaxChars = maximumCharacters;
        request.hintMaxLines = 10000;
        ExtractedText extracted = connection.getExtractedText(request, 0);
        boolean complete = extracted != null && extracted.text != null
                && extracted.startOffset == 0
                && extracted.partialStartOffset == -1
                && extracted.partialEndOffset == -1
                && extracted.text.length() <= maximumCharacters;
        return SoulKeysEditorCapabilities.supportsIncrementalSearch(
                isTerminalOwned(), isSensitive(), complete) ? extracted : null;
    }

    /** Host opt-in: generic undo shortcuts are sent only when explicitly advertised. */
    public boolean supportsUndo() {
        return editorInfo != null && mayReadText() && editorInfo.extras != null
                && SoulKeysEditorCapabilities.supportsUndoRedo(
                        editorInfo.extras.getBoolean(EXTRA_SUPPORTS_UNDO, false));
    }

    /** Host opt-in: generic redo shortcuts are sent only when explicitly advertised. */
    public boolean supportsRedo() {
        return editorInfo != null && mayReadText() && editorInfo.extras != null
                && SoulKeysEditorCapabilities.supportsUndoRedo(
                        editorInfo.extras.getBoolean(EXTRA_SUPPORTS_REDO, false));
    }

    public boolean performUndo() {
        return supportsUndo() && sendControlKey(KeyEvent.KEYCODE_Z, false);
    }

    public boolean performRedo() {
        return supportsRedo() && sendControlKey(KeyEvent.KEYCODE_Z, true);
    }

    private boolean sendControlKey(int keyCode, boolean shift) {
        long now = SystemClock.uptimeMillis();
        int metaState = KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        if (shift) metaState |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState);
        boolean downSent = connection.sendKeyEvent(down);
        long upTime = Math.max(now, SystemClock.uptimeMillis());
        KeyEvent up = new KeyEvent(now, upTime, KeyEvent.ACTION_UP, keyCode, 0, metaState);
        boolean upSent = connection.sendKeyEvent(up);
        return downSent && upSent;
    }

    /** Forwards only supported Ctrl/Meta sequences to a terminal-owned line editor. */
    public boolean forwardTerminalChord(boolean control, boolean meta, String keyName) {
        if (connection == null || !isTerminalOwned()) return false;
        String sequence = SoulKeysTerminalForwarder.encode(control, meta, keyName);
        return sequence != null && connection.commitText(sequence, 1);
    }
}
