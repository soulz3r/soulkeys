package org.pocketworkstation.pckeyboard;

import java.util.List;

/**
 * Platform-neutral host boundary for the SoulKeys Vim engine.
 * Text snapshots must be complete and privacy-safe; offsets are UTF-16 indices.
 */
public interface SoulKeysVimEditor {
    final class Snapshot {
        public final String text;
        public final int selectionStart;
        public final int selectionEnd;
        public final boolean complete;
        public final long revision;
        public final String identity;

        public Snapshot(String text, int selectionStart, int selectionEnd,
                boolean complete, long revision, String identity) {
            this.text = text == null ? "" : text;
            this.selectionStart = selectionStart;
            this.selectionEnd = selectionEnd;
            this.complete = complete;
            this.revision = revision;
            this.identity = identity == null ? "" : identity;
        }

        public int point() {
            return Math.max(0, Math.min(text.length(), selectionEnd));
        }

        public int anchor() {
            return Math.max(0, Math.min(text.length(), selectionStart));
        }

        public int selectionLow() {
            return Math.min(anchor(), point());
        }

        public int selectionHigh() {
            return Math.max(anchor(), point());
        }

        public boolean hasSelection() {
            return selectionStart != selectionEnd;
        }
    }

    final class Edit {
        public final int start;
        public final int end;
        public final String replacement;

        public Edit(int start, int end, String replacement) {
            this.start = start;
            this.end = end;
            this.replacement = replacement == null ? "" : replacement;
        }
    }

    boolean isSafeForTextCommands();
    boolean isWritable();
    boolean supportsAtomicMultiEdit();
    Snapshot snapshot();
    boolean setSelection(int anchor, int active);
    boolean replace(int start, int end, String replacement);
    boolean replaceDocument(String expectedText, String replacement,
            int selectionStart, int selectionEnd);
    boolean replaceRanges(List<Edit> edits);
    boolean commitText(String text);
    boolean sendDelete(boolean backwards);
    boolean sendKey(String normalizedKey);
    boolean beginBatchEdit();
    boolean endBatchEdit();

    /** Optional editor-owned resolver for syntax-aware motions such as ]m and [M. */
    default SoulKeysVimMotion.Move semanticMotion(
            Snapshot snapshot, String motion, int count) {
        return SoulKeysVimMotion.unsupportedMove(
                snapshot == null ? 0 : snapshot.point(), -1);
    }

    /** Optional exact visual-layout map. Null keeps viewport motions unsupported. */
    default SoulKeysVimViewport viewport(Snapshot snapshot) { return null; }

    static boolean isValid(Snapshot snapshot) {
        return snapshot != null && snapshot.complete && snapshot.text != null
                && snapshot.selectionStart >= 0
                && snapshot.selectionStart <= snapshot.text.length()
                && snapshot.selectionEnd >= 0
                && snapshot.selectionEnd <= snapshot.text.length();
    }
}
