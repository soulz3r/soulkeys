package org.pocketworkstation.pckeyboard;

import java.util.ArrayDeque;
import java.util.Deque;

/** Shared deterministic editor fixture and assertions for Emacs executor tests. */
abstract class SoulKeysEmacsCommandExecutorTestSupport {
static final class FakeEditor implements SoulKeysEmacsCommandExecutor.Editor {
        private String text;
        private int selectionStart;
        private int selectionEnd;
        private boolean safe = true;
        private boolean allowSelection = true;
        private boolean allowReplace = true;
        private boolean undoSupported;
        private boolean redoSupported;
        private final Deque<String> undo = new ArrayDeque<String>();
        private final Deque<String> redo = new ArrayDeque<String>();

        FakeEditor(String text, int point) {
            this.text = text;
            selectionStart = point;
            selectionEnd = point;
        }

        @Override
        public boolean isSafeForTextCommands() {
            return safe;
        }

        @Override
        public SoulKeysEmacsCommandExecutor.Snapshot snapshot() {
            return safe ? new SoulKeysEmacsCommandExecutor.Snapshot(
                    text, selectionStart, selectionEnd) : null;
        }

        @Override
        public boolean setSelection(int start, int end) {
            if (!safe || !allowSelection || start < 0 || end < 0
                    || start > text.length() || end > text.length()) {
                return false;
            }
            selectionStart = start;
            selectionEnd = end;
            return true;
        }

        @Override
        public boolean replace(int start, int end, String replacement) {
            if (!safe || !allowReplace || start < 0 || end < start
                    || end > text.length()) return false;
            undo.push(text);
            redo.clear();
            text = text.substring(0, start) + replacement + text.substring(end);
            selectionStart = start + replacement.length();
            selectionEnd = selectionStart;
            return true;
        }

        @Override
        public boolean moveVertical(int direction, int count) {
            if (!safe) return false;
            int point = selectionEnd;
            int column = point - lineStart(text, point);
            for (int i = 0; i < count; i++) {
                int currentStart = lineStart(text, point);
                int targetStart;
                if (direction < 0) {
                    if (currentStart == 0) break;
                    targetStart = lineStart(text, currentStart - 1);
                } else {
                    int currentEnd = lineContentEnd(text, point);
                    if (currentEnd == text.length()) break;
                    targetStart = currentEnd + terminatorLength(text, currentEnd);
                    if (targetStart > text.length()) targetStart = text.length();
                }
                int targetEnd = lineContentEnd(text, targetStart);
                point = Math.min(targetStart + column, targetEnd);
            }
            selectionStart = selectionEnd = point;
            return true;
        }

        @Override
        public boolean movePage(int direction, int count) {
            return moveVertical(direction, count * 10);
        }

        @Override
        public boolean supportsUndo() {
            return undoSupported;
        }

        @Override
        public boolean supportsRedo() {
            return redoSupported;
        }

        @Override
        public boolean undo() {
            if (!undoSupported || undo.isEmpty()) return false;
            redo.push(text);
            text = undo.pop();
            selectionStart = selectionEnd = Math.min(selectionEnd, text.length());
            return true;
        }

        @Override
        public boolean redo() {
            if (!redoSupported || redo.isEmpty()) return false;
            undo.push(text);
            text = redo.pop();
            selectionStart = selectionEnd = Math.min(selectionEnd, text.length());
            return true;
        }

        private static int lineStart(String value, int point) {
            int i = Math.min(point, value.length());
            while (i > 0 && value.charAt(i - 1) != '\n' && value.charAt(i - 1) != '\r') i--;
            return i;
        }

        private static int lineContentEnd(String value, int point) {
            int i = Math.min(point, value.length());
            while (i < value.length() && value.charAt(i) != '\n' && value.charAt(i) != '\r') i++;
            return i;
        }

        private static int terminatorLength(String value, int point) {
            if (point >= value.length()) return 0;
            if (value.charAt(point) == '\r' && point + 1 < value.length()
                    && value.charAt(point + 1) == '\n') return 2;
            return value.charAt(point) == '\n' || value.charAt(point) == '\r' ? 1 : 0;
        }
    }

static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

static void result(SoulKeysCommandResult actual, SoulKeysCommandResult expected,
            String message) {
        check(actual == expected, message + " (expected " + expected + ", got " + actual + ")");
    }
}
