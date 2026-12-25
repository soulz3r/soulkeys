package org.pocketworkstation.pckeyboard;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;

/** Android host adapter. It is the only SoulKeys layer that inspects InputConnection capabilities. */
public final class SoulKeysEditorAdapter {
    private final InputConnection connection;
    private final EditorInfo editorInfo;

    public SoulKeysEditorAdapter(InputConnection connection, EditorInfo editorInfo) {
        this.connection = connection;
        this.editorInfo = editorInfo;
    }

    public boolean isTerminalOwned() {
        return editorInfo != null && editorInfo.inputType == InputType.TYPE_NULL;
    }

    public boolean isSensitive() {
        if (editorInfo == null) return false;
        if ((editorInfo.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) {
            return true;
        }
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

    public boolean mayReadText() {
        return connection != null && SoulKeysEditorCapabilities.allowsSurroundingText(
                isTerminalOwned(), isSensitive());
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

    /** Forwards only supported Ctrl/Meta sequences to a terminal-owned line editor. */
    public boolean forwardTerminalChord(boolean control, boolean meta, String keyName) {
        if (connection == null || !isTerminalOwned()) return false;
        String sequence = SoulKeysTerminalForwarder.encode(control, meta, keyName);
        return sequence != null && connection.commitText(sequence, 1);
    }
}
