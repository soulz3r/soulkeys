package org.pocketworkstation.pckeyboard;

import android.os.SystemClock;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;

/** Android host adapter. It is the only SoulKeys layer that inspects InputConnection capabilities. */
public final class SoulKeysEditorAdapter implements SoulKeysEmacsCommandExecutor.Editor {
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

    @Override
    public boolean isSafeForTextCommands() {
        return mayReadText();
    }

    @Override
    public SoulKeysEmacsCommandExecutor.Snapshot snapshot() {
        ExtractedText extracted = completeText(65536);
        if (extracted == null || extracted.selectionStart < 0 || extracted.selectionEnd < 0) {
            return null;
        }
        return new SoulKeysEmacsCommandExecutor.Snapshot(
                extracted.text.toString(), extracted.selectionStart, extracted.selectionEnd);
    }

    @Override
    public boolean setSelection(int start, int end) {
        if (!mayReadText() || start < 0 || end < 0) return false;
        try {
            return connection.setSelection(start, end);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    @Override
    public boolean replace(int start, int end, String replacement) {
        if (!mayReadText() || start < 0 || end < start || replacement == null) return false;
        try {
            if (!connection.setSelection(start, end)) return false;
            return connection.commitText(replacement, 1);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    @Override
    public boolean moveVertical(int direction, int count) {
        return sendNavigationKey(direction < 0 ? KeyEvent.KEYCODE_DPAD_UP
                : KeyEvent.KEYCODE_DPAD_DOWN, count);
    }

    @Override
    public boolean movePage(int direction, int count) {
        return sendNavigationKey(direction < 0 ? KeyEvent.KEYCODE_PAGE_UP
                : KeyEvent.KEYCODE_PAGE_DOWN, count);
    }

    private boolean sendNavigationKey(int keyCode, int count) {
        if (connection == null || count <= 0) return false;
        int repetitions = Math.min(count, SoulKeysEmacsCommandExecutor.MAX_REPETITIONS);
        try {
            for (int i = 0; i < repetitions; i++) {
                long now = SystemClock.uptimeMillis();
                KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, 0);
                boolean downSent = connection.sendKeyEvent(down);
                long upTime = Math.max(now, SystemClock.uptimeMillis());
                KeyEvent up = new KeyEvent(now, upTime, KeyEvent.ACTION_UP, keyCode, 0, 0);
                boolean upSent = connection.sendKeyEvent(up);
                if (!downSent || !upSent) return false;
            }
            return true;
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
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
        try {
            CharSequence value = connection.getTextBeforeCursor(maximumCharacters, 0);
            return value == null ? "" : value.toString();
        } catch (RuntimeException | AbstractMethodError ignored) {
            return "";
        }
    }

    public String textAfterCursor(int maximumCharacters) {
        if (!mayReadText() || maximumCharacters <= 0) return "";
        try {
            CharSequence value = connection.getTextAfterCursor(maximumCharacters, 0);
            return value == null ? "" : value.toString();
        } catch (RuntimeException | AbstractMethodError ignored) {
            return "";
        }
    }

    /** Returns text only when the host supplies the complete buffer, never a partial window. */
    public ExtractedText completeText(int maximumCharacters) {
        if (!mayReadText() || maximumCharacters <= 0) return null;
        try {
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
        } catch (RuntimeException | AbstractMethodError ignored) {
            return null;
        }
    }

    /** Safe editor mutation that does not inspect surrounding text. */
    public boolean deleteSurroundingText(int beforeLength, int afterLength) {
        if (connection == null || beforeLength < 0 || afterLength < 0) return false;
        try {
            return connection.deleteSurroundingText(beforeLength, afterLength);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    /** Safe editor commit for text already authorized by the caller. */
    public boolean commitText(CharSequence text, int newCursorPosition) {
        if (connection == null || text == null) return false;
        try {
            return connection.commitText(text, newCursorPosition);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    /** Selection is a mutation, not a text read; callers must validate their offsets. */
    public boolean setSelectionForEditing(int start, int end) {
        if (connection == null || start < 0 || end < 0) return false;
        try {
            return connection.setSelection(start, end);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    /** Reads the currently selected text only when the editor privacy policy permits it. */
    public String selectedText() {
        if (!mayReadText()) return null;
        try {
            CharSequence selected = connection.getSelectedText(0);
            return selected == null ? null : selected.toString();
        } catch (RuntimeException | AbstractMethodError ignored) {
            return null;
        }
    }

    /** Reads an editor-provided extracted-text window without assuming it is complete. */
    public ExtractedText extractedText() {
        if (!mayReadText()) return null;
        try {
            ExtractedTextRequest request = new ExtractedTextRequest();
            request.hintMaxChars = 65536;
            request.hintMaxLines = 10000;
            return connection.getExtractedText(request, 0);
        } catch (RuntimeException | AbstractMethodError ignored) {
            return null;
        }
    }

    /** Host opt-in: generic undo shortcuts are sent only when explicitly advertised. */
    @Override
    public boolean supportsUndo() {
        if (editorInfo == null || !mayReadText() || editorInfo.extras == null) return false;
        try {
            return SoulKeysEditorCapabilities.supportsUndoRedo(
                    editorInfo.extras.getBoolean(EXTRA_SUPPORTS_UNDO, false));
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    /** Host opt-in: generic redo shortcuts are sent only when explicitly advertised. */
    @Override
    public boolean supportsRedo() {
        if (editorInfo == null || !mayReadText() || editorInfo.extras == null) return false;
        try {
            return SoulKeysEditorCapabilities.supportsUndoRedo(
                    editorInfo.extras.getBoolean(EXTRA_SUPPORTS_REDO, false));
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    @Override
    public boolean undo() {
        return supportsUndo() && sendControlKey(KeyEvent.KEYCODE_Z, false);
    }

    public boolean performUndo() {
        return undo();
    }

    @Override
    public boolean redo() {
        return supportsRedo() && sendControlKey(KeyEvent.KEYCODE_Z, true);
    }

    public boolean performRedo() {
        return redo();
    }

    private boolean sendControlKey(int keyCode, boolean shift) {
        try {
            long now = SystemClock.uptimeMillis();
            int metaState = KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
            if (shift) metaState |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
            KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState);
            boolean downSent = connection.sendKeyEvent(down);
            long upTime = Math.max(now, SystemClock.uptimeMillis());
            KeyEvent up = new KeyEvent(now, upTime, KeyEvent.ACTION_UP, keyCode, 0, metaState);
            boolean upSent = connection.sendKeyEvent(up);
            return downSent && upSent;
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }

    /**
     * Forwards terminal chords without reading the host editor buffer.
     * TYPE_NULL terminals receive canonical control bytes; detected terminal apps
     * with normal text fields receive Android key events carrying Ctrl/Alt meta state.
     */
    public boolean forwardTerminalChord(
            boolean control, boolean meta, String keyName, boolean terminalAppPassThrough) {
        if (connection == null) return false;
        String sequence = SoulKeysTerminalForwarder.encode(control, meta, keyName);
        if (sequence == null) return false;
        if (!terminalAppPassThrough) return false;
        if (isTerminalOwned()) {
            try {
                return connection.commitText(sequence, 1);
            } catch (RuntimeException | AbstractMethodError ignored) {
                return false;
            }
        }
        TerminalKeyEventSpec key = terminalKeyEventSpec(keyName);
        return key != null
                && sendModifiedTerminalKeyEvent(key.keyCode, control, meta, key.shift);
    }

    private static final class TerminalKeyEventSpec {
        final int keyCode;
        final boolean shift;

        TerminalKeyEventSpec(int keyCode, boolean shift) {
            this.keyCode = keyCode;
            this.shift = shift;
        }
    }

    private static TerminalKeyEventSpec terminalKeyEventSpec(String keyName) {
        if (keyName == null || keyName.isEmpty()) return null;
        if (keyName.length() == 1) {
            char value = keyName.charAt(0);
            if (value >= 'a' && value <= 'z') {
                return new TerminalKeyEventSpec(KeyEvent.KEYCODE_A + value - 'a', false);
            }
            if (value >= 'A' && value <= 'Z') {
                return new TerminalKeyEventSpec(KeyEvent.KEYCODE_A + value - 'A', true);
            }
            if (value >= '0' && value <= '9') {
                return new TerminalKeyEventSpec(KeyEvent.KEYCODE_0 + value - '0', false);
            }
            switch (value) {
            case '!': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_1, true);
            case '@': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_2, true);
            case '#': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_3, true);
            case '$': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_4, true);
            case '%': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_5, true);
            case '^': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_6, true);
            case '&': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_7, true);
            case '*': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_8, true);
            case '(': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_9, true);
            case ')': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_0, true);
            case '-': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_MINUS, false);
            case '_': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_MINUS, true);
            case '=': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_EQUALS, false);
            case '+': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_EQUALS, true);
            case '[': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_LEFT_BRACKET, false);
            case '{': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_LEFT_BRACKET, true);
            case ']': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_RIGHT_BRACKET, false);
            case '}': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_RIGHT_BRACKET, true);
            case 92: return new TerminalKeyEventSpec(KeyEvent.KEYCODE_BACKSLASH, false);
            case '|': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_BACKSLASH, true);
            case ';': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SEMICOLON, false);
            case ':': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SEMICOLON, true);
            case 39: return new TerminalKeyEventSpec(KeyEvent.KEYCODE_APOSTROPHE, false);
            case 34: return new TerminalKeyEventSpec(KeyEvent.KEYCODE_APOSTROPHE, true);
            case ',': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_COMMA, false);
            case '<': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_COMMA, true);
            case '.': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_PERIOD, false);
            case '>': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_PERIOD, true);
            case '/': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SLASH, false);
            case '?': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SLASH, true);
            case 96: return new TerminalKeyEventSpec(KeyEvent.KEYCODE_GRAVE, false);
            case '~': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_GRAVE, true);
            case ' ': return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SPACE, false);
            default: return null;
            }
        }
        if ("Backspace".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_DEL, false);
        if ("Delete".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_FORWARD_DEL, false);
        if ("Enter".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_ENTER, false);
        if ("Tab".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_TAB, false);
        if ("Esc".equalsIgnoreCase(keyName) || "Escape".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_ESCAPE, false);
        if ("Space".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_SPACE, false);
        if ("Left".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_DPAD_LEFT, false);
        if ("Right".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_DPAD_RIGHT, false);
        if ("Up".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_DPAD_UP, false);
        if ("Down".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_DPAD_DOWN, false);
        if ("Home".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_MOVE_HOME, false);
        if ("End".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_MOVE_END, false);
        if ("PageUp".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_PAGE_UP, false);
        if ("PageDown".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_PAGE_DOWN, false);
        if ("Insert".equalsIgnoreCase(keyName)) return new TerminalKeyEventSpec(KeyEvent.KEYCODE_INSERT, false);
        if (keyName.length() >= 2 && (keyName.charAt(0) == 'F' || keyName.charAt(0) == 'f')) {
            try {
                int functionNumber = Integer.parseInt(keyName.substring(1));
                if (functionNumber >= 1 && functionNumber <= 12) {
                    return new TerminalKeyEventSpec(
                            KeyEvent.KEYCODE_F1 + functionNumber - 1, false);
                }
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private boolean sendModifiedTerminalKeyEvent(
            int keyCode, boolean control, boolean meta, boolean shift) {
        try {
            long downTime = SystemClock.uptimeMillis();
            int metaState = 0;
            if (control) metaState |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
            if (meta) metaState |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
            if (shift) metaState |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
            KeyEvent down = new KeyEvent(
                    downTime, downTime, KeyEvent.ACTION_DOWN, keyCode, 0, metaState);
            boolean downSent = connection.sendKeyEvent(down);
            long upTime = Math.max(downTime, SystemClock.uptimeMillis());
            KeyEvent up = new KeyEvent(
                    downTime, upTime, KeyEvent.ACTION_UP, keyCode, 0, metaState);
            boolean upSent = connection.sendKeyEvent(up);
            return downSent && upSent;
        } catch (RuntimeException | AbstractMethodError ignored) {
            return false;
        }
    }
}
