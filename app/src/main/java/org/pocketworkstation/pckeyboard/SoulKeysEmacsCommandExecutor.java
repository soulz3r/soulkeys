package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Platform-independent executor for the documented SoulKeys Emacs command
 * contract. Android-specific behavior is supplied by Editor.
 */
public final class SoulKeysEmacsCommandExecutor {
    public static final int KILL_RING_CAPACITY = 16;
    public static final int MAX_ARGUMENT = 10000;
    public static final int MAX_REPETITIONS = 100;

    /** Immutable complete document snapshot. Offsets are UTF-16 positions. */
    public static final class Snapshot {
        public final String text;
        public final int selectionStart;
        public final int selectionEnd;

        public Snapshot(String text, int selectionStart, int selectionEnd) {
            this.text = text == null ? "" : text;
            this.selectionStart = selectionStart;
            this.selectionEnd = selectionEnd;
        }

        public int point() {
            return Math.max(0, Math.min(text.length(), selectionEnd));
        }

        public int selectionLow() {
            return Math.min(selectionStart, selectionEnd);
        }

        public int selectionHigh() {
            return Math.max(selectionStart, selectionEnd);
        }
    }

    /**
     * Minimal host surface. snapshot() must return the complete safe document,
     * never a partial surrounding-text window. replace() replaces [start,end).
     */
    public interface Editor {
        boolean isSafeForTextCommands();
        Snapshot snapshot();
        boolean setSelection(int start, int end);
        boolean replace(int start, int end, String replacement);
        boolean moveVertical(int direction, int count);
        boolean movePage(int direction, int count);
        boolean supportsUndo();
        boolean supportsRedo();
        boolean undo();
        boolean redo();
    }

    private final String[] killRing = new String[KILL_RING_CAPACITY];
    private int killRingIndex = -1;
    private int mark = -1;
    private int lastYankStart = -1;
    private int lastYankEnd = -1;
    private boolean canRotateYank;

    private boolean searchActive;
    private boolean searchBackward;
    private String searchQuery = "";
    private int searchOriginStart = -1;
    private int searchOriginEnd = -1;
    private int searchMatchStart = -1;

    public SoulKeysCommandResult execute(String command, int argument, Editor editor) {
        return execute(command, argument, true, editor);
    }

    public SoulKeysCommandResult execute(
            String command, int argument, boolean hasNumericArgument, Editor editor) {
        if (command == null || editor == null) return SoulKeysCommandResult.NOT_HANDLED;
        if ("isearch-forward".equals(command)) return beginSearch(editor, false);
        if ("isearch-backward".equals(command)) return beginSearch(editor, true);
        if ("quoted-insert".equals(command)) return SoulKeysCommandResult.PENDING;
        if ("goto-line".equals(command) && !hasNumericArgument) {
            if (!editor.isSafeForTextCommands() || !valid(editor.snapshot())) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            return SoulKeysCommandResult.PENDING;
        }
        if ("keyboard-quit".equals(command)) return cancel(editor);
        if ("undo".equals(command)) {
            invalidateYank();
            if (!editor.isSafeForTextCommands() || !editor.supportsUndo()) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            return editor.undo() ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("redo".equals(command)) {
            invalidateYank();
            if (!editor.isSafeForTextCommands() || !editor.supportsRedo()) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            return editor.redo() ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("describe-bindings".equals(command) || "disabled".equals(command)
                || "unix-word-rubout".equals(command)
                || "universal-argument".equals(command) || "digit-argument".equals(command)
                || "negative-argument".equals(command)) {
            return SoulKeysCommandResult.NOT_HANDLED;
        }

        if (!isSupported(command)) return SoulKeysCommandResult.NOT_HANDLED;
        if (!editor.isSafeForTextCommands()) return SoulKeysCommandResult.UNSUPPORTED;
        Snapshot snapshot = editor.snapshot();
        if (!valid(snapshot)) return SoulKeysCommandResult.UNSUPPORTED;
        if (!"yank".equals(command) && !"rotate-yank".equals(command)) invalidateYank();

        final String text = snapshot.text;
        final int point = snapshot.point();
        final int count = boundedCount(argument);

        if ("set-mark".equals(command)) {
            mark = point;
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("exchange-point-and-mark".equals(command)) {
            if (!validOffset(mark, text.length())) return SoulKeysCommandResult.NO_OP;
            if (!editor.setSelection(point, mark)) return SoulKeysCommandResult.FAILED;
            mark = point;
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)) {
            int target = "beginning-of-buffer".equals(command) ? 0 : text.length();
            return setPoint(editor, snapshot, target);
        }
        if ("beginning-of-line".equals(command) || "end-of-line".equals(command)) {
            boolean toStart = "beginning-of-line".equals(command);
            int target = lineNavigationTarget(text, point, toStart, count);
            return setPoint(editor, snapshot, target);
        }
        if ("backward-char".equals(command) || "forward-char".equals(command)) {
            int delta = "backward-char".equals(command) ? -count : count;
            int target = moveCodePoints(text, point, delta);
            return setPoint(editor, snapshot, target);
        }
        if ("previous-line".equals(command) || "next-line".equals(command)) {
            int direction = "previous-line".equals(command) ? -1 : 1;
            if (count < 0) direction = -direction;
            int repetitions = Math.abs(count);
            if (repetitions == 0) return SoulKeysCommandResult.NO_OP;
            return editor.moveVertical(direction, repetitions)
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("scroll-up".equals(command) || "scroll-down".equals(command)) {
            int direction = "scroll-up".equals(command) ? 1 : -1;
            if (count < 0) direction = -direction;
            int repetitions = Math.abs(count);
            if (repetitions == 0) return SoulKeysCommandResult.NO_OP;
            return editor.movePage(direction, repetitions)
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("backward-word".equals(command) || "forward-word".equals(command)) {
            boolean backwards = "backward-word".equals(command);
            if (count < 0) backwards = !backwards;
            int target = point;
            String remaining = text;
            for (int i = 0; i < Math.abs(count); i++) {
                if (backwards) {
                    String before = remaining.substring(0, target);
                    target = SoulKeysReadline.previousWordStart(before);
                } else {
                    String after = remaining.substring(target);
                    int step = SoulKeysReadline.nextWordEnd(after);
                    target = Math.min(remaining.length(), target + step);
                }
            }
            return setPoint(editor, snapshot, target);
        }
        if ("beginning-of-sentence".equals(command) || "end-of-sentence".equals(command)) {
            int target = point;
            boolean backwards = "beginning-of-sentence".equals(command);
            if (count < 0) backwards = !backwards;
            for (int i = 0; i < Math.abs(count); i++) {
                if (backwards) {
                    String before = text.substring(0, target);
                    target = SoulKeysReadline.beginningOfSentence(before);
                } else {
                    String after = text.substring(target);
                    int step = SoulKeysReadline.endOfSentence(after);
                    if (step < 0) break;
                    target += step;
                }
            }
            return setPoint(editor, snapshot, target);
        }
        if ("backward-paragraph".equals(command) || "forward-paragraph".equals(command)) {
            boolean backwards = "backward-paragraph".equals(command);
            if (count < 0) backwards = !backwards;
            int target = point;
            for (int i = 0; i < Math.abs(count); i++) {
                target = backwards ? SoulKeysReadline.paragraphStart(text, target)
                        : SoulKeysReadline.paragraphEnd(text, target);
            }
            return setPoint(editor, snapshot, target);
        }
        if ("goto-line".equals(command)) {
            if (!hasNumericArgument) return SoulKeysCommandResult.NOT_HANDLED;
            if (argument <= 0) return SoulKeysCommandResult.NO_OP;
            int target = lineNumberStart(text, Math.min(argument, 10000));
            return setPoint(editor, snapshot, target);
        }
        if ("select-buffer".equals(command)) {
            if (!editor.setSelection(0, text.length())) return SoulKeysCommandResult.FAILED;
            mark = 0;
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("mark-word".equals(command)) {
            int start = point;
            int end = point;
            if (start < text.length() && !SoulKeysReadline.isWordCharacter(text.codePointAt(start))) {
                while (start < text.length()
                        && !SoulKeysReadline.isWordCharacter(text.codePointAt(start))) {
                    start += Character.charCount(text.codePointAt(start));
                }
                end = start;
            }
            while (start > 0 && SoulKeysReadline.isWordCharacter(text.codePointBefore(start))) {
                start -= Character.charCount(text.codePointBefore(start));
            }
            while (end < text.length() && SoulKeysReadline.isWordCharacter(text.codePointAt(end))) {
                end += Character.charCount(text.codePointAt(end));
            }
            if (start == end) return SoulKeysCommandResult.NO_OP;
            if (!editor.setSelection(start, end)) return SoulKeysCommandResult.FAILED;
            mark = start;
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("mark-paragraph".equals(command)) {
            SoulKeysReadline.Region region = SoulKeysReadline.paragraphRegion(text, point);
            if (region == null) return SoulKeysCommandResult.NO_OP;
            if (!editor.setSelection(region.start, region.end)) return SoulKeysCommandResult.FAILED;
            mark = region.start;
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("kill-region".equals(command) || "copy-region".equals(command)
                || "upcase-region".equals(command) || "downcase-region".equals(command)) {
            int start = snapshot.selectionLow();
            int end = snapshot.selectionHigh();
            if (start == end) {
                if (!validOffset(mark, text.length()) || mark == point) return SoulKeysCommandResult.NO_OP;
                start = Math.min(mark, point);
                end = Math.max(mark, point);
            }
            String selected = text.substring(start, end);
            if (selected.isEmpty()) return SoulKeysCommandResult.NO_OP;
            if ("copy-region".equals(command)) {
                pushKill(selected);
                return SoulKeysCommandResult.EXECUTED;
            }
            if ("kill-region".equals(command)) {
                if (!editor.replace(start, end, "")) return SoulKeysCommandResult.FAILED;
                if (!editor.setSelection(start, start)) return SoulKeysCommandResult.FAILED;
                mark = -1;
                return SoulKeysCommandResult.EXECUTED;
            }
            String converted = "upcase-region".equals(command)
                    ? selected.toUpperCase(Locale.ROOT) : selected.toLowerCase(Locale.ROOT);
            return replaceAndSelect(editor, start, end, converted, start + converted.length());
        }
        if ("kill-line".equals(command) || "backward-kill-line".equals(command)
                || "kill-word".equals(command) || "backward-kill-word".equals(command)) {
            SoulKeysReadline.Edit edit;
            if ("kill-line".equals(command)) {
                edit = count >= 0
                        ? SoulKeysReadline.killLineAfter(text.substring(point), count, text.length() + 1)
                        : SoulKeysReadline.killLineBefore(text.substring(0, point), count, text.length() + 1);
            } else if ("backward-kill-line".equals(command)) {
                edit = SoulKeysReadline.killToLineStart(text.substring(0, point), text.length() + 1);
            } else if ("kill-word".equals(command)) {
                edit = count >= 0
                        ? SoulKeysReadline.deleteWordsAfter(text.substring(point), count, text.length() + 1)
                        : SoulKeysReadline.deleteWordsBefore(text.substring(0, point), -count, text.length() + 1);
            } else {
                edit = count >= 0
                        ? SoulKeysReadline.deleteWordsBefore(text.substring(0, point), count, text.length() + 1)
                        : SoulKeysReadline.deleteWordsAfter(text.substring(point), -count, text.length() + 1);
            }
            return applyEdit(editor, snapshot, edit, true);
        }
        if ("delete-char".equals(command) || "backward-delete-char".equals(command)) {
            int direction = "delete-char".equals(command) ? 1 : -1;
            if (count < 0) direction = -direction;
            int repetitions = Math.abs(count);
            SoulKeysReadline.Edit edit = direction >= 0
                    ? SoulKeysReadline.deleteCodePointsAfter(text.substring(point), repetitions)
                    : SoulKeysReadline.deleteCodePointsBefore(text.substring(0, point), repetitions);
            return applyEdit(editor, snapshot, edit, false);
        }
        if ("yank".equals(command)) return yank(editor, snapshot, count);
        if ("rotate-yank".equals(command)) return rotateYank(editor, snapshot, count);
        if ("transpose-chars".equals(command)) {
            return applyEdit(editor, snapshot,
                    SoulKeysReadline.transposeCharacters(text.substring(0, point), text.substring(point)), false);
        }
        if ("transpose-words".equals(command)) {
            return applyEdit(editor, snapshot,
                    SoulKeysReadline.transposeWords(text.substring(0, point), text.substring(point)), false);
        }
        if ("upcase-word".equals(command) || "downcase-word".equals(command)
                || "capitalize-word".equals(command)) {
            return transformWords(editor, snapshot, command, count);
        }
        if ("open-line".equals(command)) {
            if (count <= 0) return SoulKeysCommandResult.NO_OP;
            String newlines = repeat("\n", Math.min(count, MAX_REPETITIONS));
            return replaceAndSelect(editor, point, point, newlines, point);
        }
        if ("newline".equals(command)) {
            if (count <= 0) return SoulKeysCommandResult.NO_OP;
            String newlines = repeat("\n", Math.min(count, MAX_REPETITIONS));
            return replaceAndSelect(editor, point, point, newlines, point + newlines.length());
        }
        if ("newline-and-indent".equals(command)) {
            int lineStart = lineStart(text, point);
            int indentEnd = lineStart;
            while (indentEnd < text.length()
                    && (text.charAt(indentEnd) == ' ' || text.charAt(indentEnd) == '\t')) indentEnd++;
            String indent = text.substring(lineStart, indentEnd);
            String insertion = "\n" + indent;
            return replaceAndSelect(editor, point, point, insertion, point + insertion.length());
        }
        if ("indent-tab".equals(command)) {
            if (count <= 0) return SoulKeysCommandResult.NO_OP;
            String tabs = repeat("\t", Math.min(count, MAX_REPETITIONS));
            return replaceAndSelect(editor, point, point, tabs, point + tabs.length());
        }
        if ("delete-horizontal-space".equals(command)) {
            int start = point;
            while (start > 0 && isHorizontalSpace(text.charAt(start - 1))) start--;
            int end = point;
            while (end < text.length() && isHorizontalSpace(text.charAt(end))) end++;
            if (start == end) return SoulKeysCommandResult.NO_OP;
            return replaceAndSelect(editor, start, end, "", start);
        }
        if ("delete-indentation".equals(command)) {
            String before = text.substring(0, point);
            String after = text.substring(point);
            return applyEdit(editor, snapshot,
                    SoulKeysReadline.deleteIndentation(before, after, text.length() + 1), false);
        }
        if ("delete-blank-lines".equals(command)) return deleteBlankLines(editor, snapshot);
        if ("transpose-lines".equals(command)) return transposeLines(editor, snapshot);
        return SoulKeysCommandResult.NOT_HANDLED;
    }

    private static boolean isSupported(String command) {
        return "beginning-of-line".equals(command) || "end-of-line".equals(command)
                || "backward-char".equals(command) || "forward-char".equals(command)
                || "previous-line".equals(command) || "next-line".equals(command)
                || "scroll-up".equals(command) || "scroll-down".equals(command)
                || "backward-word".equals(command) || "forward-word".equals(command)
                || "beginning-of-sentence".equals(command) || "end-of-sentence".equals(command)
                || "backward-paragraph".equals(command) || "forward-paragraph".equals(command)
                || "beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)
                || "goto-line".equals(command) || "select-buffer".equals(command)
                || "set-mark".equals(command) || "exchange-point-and-mark".equals(command)
                || "mark-word".equals(command) || "mark-paragraph".equals(command)
                || "kill-region".equals(command) || "copy-region".equals(command)
                || "upcase-region".equals(command) || "downcase-region".equals(command)
                || "kill-line".equals(command) || "backward-kill-line".equals(command)
                || "kill-word".equals(command) || "backward-kill-word".equals(command)
                || "delete-char".equals(command) || "backward-delete-char".equals(command)
                || "yank".equals(command) || "rotate-yank".equals(command)
                || "transpose-chars".equals(command) || "transpose-words".equals(command)
                || "upcase-word".equals(command) || "downcase-word".equals(command)
                || "capitalize-word".equals(command) || "open-line".equals(command)
                || "newline".equals(command) || "newline-and-indent".equals(command)
                || "indent-tab".equals(command) || "delete-horizontal-space".equals(command)
                || "delete-indentation".equals(command) || "delete-blank-lines".equals(command)
                || "transpose-lines".equals(command);
    }

    private SoulKeysCommandResult beginSearch(Editor editor, boolean backwards) {
        if (!editor.isSafeForTextCommands()) return SoulKeysCommandResult.UNSUPPORTED;
        Snapshot snapshot = editor.snapshot();
        if (!valid(snapshot)) return SoulKeysCommandResult.UNSUPPORTED;
        searchActive = true;
        searchBackward = backwards;
        searchQuery = "";
        searchOriginStart = snapshot.selectionStart;
        searchOriginEnd = snapshot.selectionEnd;
        searchMatchStart = -1;
        return SoulKeysCommandResult.PENDING;
    }

    public boolean isSearching() {
        return searchActive;
    }

    public SoulKeysCommandResult searchInput(int codePoint, Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        if (!Character.isValidCodePoint(codePoint) || Character.isISOControl(codePoint)
                || (codePoint <= Character.MAX_VALUE
                        && Character.isSurrogate((char) codePoint))) return SoulKeysCommandResult.NO_OP;
        if (searchQuery.codePointCount(0, searchQuery.length()) >= 128) {
            return SoulKeysCommandResult.NO_OP;
        }
        searchQuery += new String(Character.toChars(codePoint));
        return updateSearch(editor, false);
    }

    public SoulKeysCommandResult searchBackspace(Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        if (!searchQuery.isEmpty()) searchQuery = SoulKeysReadline.removeLastCodePoint(searchQuery);
        return updateSearch(editor, false);
    }

    public SoulKeysCommandResult searchRepeat(boolean backwards, Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        searchBackward = backwards;
        return updateSearch(editor, true);
    }

    public SoulKeysCommandResult acceptSearch(Editor editor) {
        if (!searchActive) return SoulKeysCommandResult.NOT_HANDLED;
        boolean changed = searchMatchStart >= 0
                ? editor.setSelection(searchMatchStart + searchQuery.length(),
                        searchMatchStart + searchQuery.length())
                : editor.setSelection(searchOriginStart, searchOriginEnd);
        clearSearch();
        return changed ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    public SoulKeysCommandResult cancel(Editor editor) {
        invalidateYank();
        if (!searchActive) return SoulKeysCommandResult.NO_OP;
        boolean restored = editor.setSelection(searchOriginStart, searchOriginEnd);
        clearSearch();
        return restored ? SoulKeysCommandResult.CANCELLED : SoulKeysCommandResult.FAILED;
    }

    private SoulKeysCommandResult updateSearch(Editor editor, boolean advance) {
        Snapshot snapshot = editor.snapshot();
        if (!valid(snapshot)) {
            clearSearch();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        if (searchQuery.isEmpty()) {
            boolean restored = editor.setSelection(searchOriginStart, searchOriginEnd);
            searchMatchStart = -1;
            return restored ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
        }
        int from;
        if (advance && searchMatchStart >= 0) {
            from = searchBackward ? searchMatchStart : searchMatchStart + searchQuery.length();
        } else {
            from = searchBackward ? searchOriginStart : searchOriginEnd;
        }
        int match = SoulKeysReadline.findMatch(snapshot.text, searchQuery, from, searchBackward);
        if (match < 0) return SoulKeysCommandResult.PENDING;
        searchMatchStart = match;
        boolean selected = editor.setSelection(match, match + searchQuery.length());
        return selected ? SoulKeysCommandResult.PENDING : SoulKeysCommandResult.FAILED;
    }

    private void clearSearch() {
        searchActive = false;
        searchBackward = false;
        searchQuery = "";
        searchOriginStart = -1;
        searchOriginEnd = -1;
        searchMatchStart = -1;
    }

    private SoulKeysCommandResult yank(Editor editor, Snapshot snapshot, int count) {
        String value = newestKill();
        if (value == null || value.isEmpty()) return SoulKeysCommandResult.NO_OP;
        int start = snapshot.selectionLow();
        int end = snapshot.selectionHigh();
        String insertion = repeat(value, Math.min(Math.max(1, count), MAX_REPETITIONS));
        if (!editor.replace(start, end, insertion)) return SoulKeysCommandResult.FAILED;
        int cursor = start + insertion.length();
        if (!editor.setSelection(cursor, cursor)) return SoulKeysCommandResult.FAILED;
        lastYankStart = start;
        lastYankEnd = cursor;
        canRotateYank = true;
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult rotateYank(Editor editor, Snapshot snapshot, int count) {
        if (!canRotateYank || lastYankStart < 0 || lastYankEnd > snapshot.text.length()
                || snapshot.point() != lastYankEnd
                || !snapshot.text.substring(lastYankStart, lastYankEnd).equals(newestKill())) {
            return SoulKeysCommandResult.NO_OP;
        }
        String next = nextKill(newestKill());
        if (next == null) return SoulKeysCommandResult.NO_OP;
        int repetitions = Math.max(1, Math.min(Math.abs(count), MAX_REPETITIONS));
        String replacement = next;
        for (int i = 1; i < repetitions; i++) {
            String candidate = nextKill(replacement);
            if (candidate == null) break;
            replacement = candidate;
        }
        if (!editor.replace(lastYankStart, lastYankEnd, replacement)) return SoulKeysCommandResult.FAILED;
        lastYankEnd = lastYankStart + replacement.length();
        if (!editor.setSelection(lastYankEnd, lastYankEnd)) return SoulKeysCommandResult.FAILED;
        canRotateYank = true;
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult transformWords(
            Editor editor, Snapshot snapshot, String command, int argument) {
        String working = snapshot.text;
        int cursor = snapshot.point();
        int rangeStart = cursor;
        int rangeEnd = cursor;
        int repetitions = countFor(argument);
        if (repetitions == 0) return SoulKeysCommandResult.NO_OP;
        boolean backwards = argument < 0;
        boolean changed = false;
        for (int i = 0; i < repetitions; i++) {
            int start;
            int end;
            if (backwards) {
                String before = working.substring(0, cursor);
                end = SoulKeysReadline.previousWordEnd(before);
                start = SoulKeysReadline.previousWordStart(before);
            } else {
                String after = working.substring(cursor);
                start = cursor + SoulKeysReadline.nextWordStart(after);
                end = cursor + SoulKeysReadline.nextWordEnd(after);
            }
            if (start >= end) break;
            String word = working.substring(start, end);
            String converted;
            if ("upcase-word".equals(command)) {
                converted = word.toUpperCase(Locale.ROOT);
            } else if ("downcase-word".equals(command)) {
                converted = word.toLowerCase(Locale.ROOT);
            } else {
                int first = Character.charCount(word.codePointAt(0));
                converted = word.substring(0, first).toUpperCase(Locale.ROOT)
                        + word.substring(first).toLowerCase(Locale.ROOT);
            }
            working = working.substring(0, start) + converted + working.substring(end);
            int delta = converted.length() - (end - start);
            if (!changed) {
                rangeStart = start;
                rangeEnd = end + delta;
            } else if (backwards) {
                rangeStart = start;
                rangeEnd += delta;
            } else {
                rangeEnd += delta;
            }
            cursor = backwards ? start : start + converted.length();
            changed = true;
        }
        if (!changed) return SoulKeysCommandResult.NO_OP;
        String result = working.substring(rangeStart, rangeEnd);
        String original = snapshot.text.substring(rangeStart,
                Math.min(snapshot.text.length(), rangeEnd - (working.length() - snapshot.text.length())));
        if (result.equals(original)) return SoulKeysCommandResult.NO_OP;
        int newPoint = backwards ? rangeStart : cursor;
        return replaceAndSelect(editor, rangeStart,
                Math.min(snapshot.text.length(), rangeEnd - (working.length() - snapshot.text.length())),
                result, newPoint);
    }

    private SoulKeysCommandResult deleteBlankLines(Editor editor, Snapshot snapshot) {
        String text = snapshot.text;
        int point = snapshot.point();
        int start = lineStart(text, point);
        int end = lineEndAfterTerminator(text, point);
        int contentEnd = lineContentEnd(text, point);
        boolean blank = text.substring(start, contentEnd).trim().isEmpty();
        if (blank) {
            while (start > 0) {
                int previousEnd = previousLineContentEnd(text, start);
                int previousStart = lineStart(text, Math.max(0, start - 1));
                if (!text.substring(previousStart, previousEnd).trim().isEmpty()) break;
                start = previousStart;
            }
            while (end < text.length()) {
                int nextContentEnd = lineContentEnd(text, end);
                int nextStart = end;
                if (!text.substring(nextStart, nextContentEnd).trim().isEmpty()) break;
                end = lineEndAfterTerminator(text, end);
            }
        } else {
            start = end;
            while (end < text.length()) {
                int nextContentEnd = lineContentEnd(text, end);
                if (!text.substring(end, nextContentEnd).trim().isEmpty()) break;
                end = lineEndAfterTerminator(text, end);
            }
        }
        if (start >= end) return SoulKeysCommandResult.NO_OP;
        return replaceAndSelect(editor, start, end, "", start);
    }

    private SoulKeysCommandResult transposeLines(Editor editor, Snapshot snapshot) {
        String text = snapshot.text;
        int point = snapshot.point();
        int currentStart = lineStart(text, point);
        if (currentStart == 0) return SoulKeysCommandResult.NO_OP;
        int previousStart = lineStart(text, currentStart - 1);
        int previousContentEnd = lineContentEnd(text, previousStart);
        int currentContentEnd = lineContentEnd(text, currentStart);
        int currentEnd = lineEndAfterTerminator(text, currentStart);
        int previousEnd = currentStart;
        String previous = text.substring(previousStart, previousContentEnd);
        String current = text.substring(currentStart, currentContentEnd);
        String previousTerminator = text.substring(previousContentEnd, previousEnd);
        String currentTerminator = text.substring(currentContentEnd, currentEnd);
        String replacement = current + currentTerminator + previous + previousTerminator;
        int column = point - currentStart;
        int newPoint = currentStart + Math.min(column, current.length());
        return replaceAndSelect(editor, previousStart, currentEnd, replacement, newPoint);
    }

    private SoulKeysCommandResult applyEdit(
            Editor editor, Snapshot snapshot, SoulKeysReadline.Edit edit, boolean rememberKill) {
        if (edit == null) return SoulKeysCommandResult.NO_OP;
        int point = snapshot.point();
        int start = point - edit.deleteBefore;
        int end = point + edit.deleteAfter;
        if (start < 0 || end > snapshot.text.length() || start > end) {
            return SoulKeysCommandResult.FAILED;
        }
        if (!editor.replace(start, end, edit.replacement)) return SoulKeysCommandResult.FAILED;
        if (rememberKill && edit.deletedText.length() > 0) pushKill(edit.deletedText);
        int target = start + edit.replacement.length();
        return editor.setSelection(target, target)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    private static SoulKeysCommandResult replaceAndSelect(
            Editor editor, int start, int end, String replacement, int point) {
        if (!editor.replace(start, end, replacement)) return SoulKeysCommandResult.FAILED;
        return editor.setSelection(point, point)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    private static SoulKeysCommandResult setPoint(Editor editor, Snapshot snapshot, int point) {
        if (point < 0 || point > snapshot.text.length()) return SoulKeysCommandResult.FAILED;
        if (point == snapshot.point() && snapshot.selectionStart == snapshot.selectionEnd) {
            return SoulKeysCommandResult.NO_OP;
        }
        return editor.setSelection(point, point)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    private void pushKill(String text) {
        if (text == null || text.isEmpty()) return;
        killRingIndex = (killRingIndex + 1) % KILL_RING_CAPACITY;
        killRing[killRingIndex] = text;
    }

    private String newestKill() {
        return killRingIndex < 0 ? null : killRing[killRingIndex];
    }

    private String nextKill(String current) {
        if (killRingIndex < 0) return null;
        for (int i = 1; i < KILL_RING_CAPACITY; i++) {
            String candidate = killRing[(killRingIndex - i + KILL_RING_CAPACITY) % KILL_RING_CAPACITY];
            if (candidate != null && !candidate.equals(current)) return candidate;
        }
        return null;
    }

    private void invalidateYank() {
        canRotateYank = false;
        lastYankStart = -1;
        lastYankEnd = -1;
    }

    public int mark() {
        return mark;
    }

    public List<String> killRingNewestFirst() {
        ArrayList<String> values = new ArrayList<String>();
        for (int i = 0; i < KILL_RING_CAPACITY; i++) {
            int index = killRingIndex - i;
            while (index < 0) index += KILL_RING_CAPACITY;
            String value = killRing[index];
            if (value != null) values.add(value);
        }
        return Collections.unmodifiableList(values);
    }

    public String searchQuery() {
        return searchQuery;
    }

    public void noteOtherInput() {
        invalidateYank();
    }

    public void reset() {
        mark = -1;
        for (int i = 0; i < killRing.length; i++) killRing[i] = null;
        killRingIndex = -1;
        invalidateYank();
        clearSearch();
    }

    private static boolean valid(Snapshot snapshot) {
        return snapshot != null && snapshot.text != null
                && validOffset(snapshot.selectionStart, snapshot.text.length())
                && validOffset(snapshot.selectionEnd, snapshot.text.length());
    }

    private static boolean validOffset(int offset, int length) {
        return offset >= 0 && offset <= length;
    }

    private static int boundedCount(int argument) {
        return Math.max(-MAX_ARGUMENT, Math.min(MAX_ARGUMENT, argument));
    }

    private static int countFor(int argument) {
        return Math.min(Math.abs(argument), MAX_REPETITIONS);
    }

    private static int moveCodePoints(String text, int point, int count) {
        int target = point;
        if (count < 0) {
            for (int i = 0; i < Math.abs(count); i++) {
                if (target == 0) break;
                target -= Character.charCount(text.codePointBefore(target));
            }
        } else {
            for (int i = 0; i < count; i++) {
                if (target == text.length()) break;
                target += Character.charCount(text.codePointAt(target));
            }
        }
        return target;
    }

    private static int lineNavigationTarget(
            String text, int point, boolean toStart, int argument) {
        if (argument == 0) return point;
        int repetitions = Math.min(Math.abs(argument), MAX_REPETITIONS);
        boolean towardLaterLines = toStart ? argument < 0 : argument > 0;
        int target;
        if (toStart) {
            target = towardLaterLines
                    ? lineEndAfterTerminator(text, point) : lineStart(text, point);
        } else {
            if (towardLaterLines) {
                target = lineContentEnd(text, point);
            } else {
                int currentStart = lineStart(text, point);
                target = currentStart == 0 ? 0 : previousLineContentEnd(text, currentStart);
            }
        }
        for (int i = 1; i < repetitions; i++) {
            if (toStart) {
                if (towardLaterLines) {
                    if (target >= text.length()) break;
                    target = lineEndAfterTerminator(text, target);
                } else {
                    if (target <= 0) break;
                    target = lineStart(text, target - 1);
                }
            } else if (towardLaterLines) {
                if (target >= text.length()) break;
                int nextStart = lineEndAfterTerminator(text, target);
                target = lineContentEnd(text, nextStart);
            } else {
                if (target <= 0) break;
                int previousStart = lineStart(text, target - 1);
                target = previousLineContentEnd(text, previousStart);
            }
        }
        return target;
    }

    private static int lineNumberStart(String text, int lineNumber) {
        int target = 0;
        for (int line = 1; line < lineNumber && target < text.length(); line++) {
            int end = lineContentEnd(text, target);
            target = Math.min(text.length(), end + lineTerminatorLength(text, end));
        }
        return target;
    }

    private static int lineStart(String text, int point) {
        int target = Math.max(0, Math.min(point, text.length()));
        while (target > 0) {
            char c = text.charAt(target - 1);
            if (c == '\n' || c == '\r') break;
            target--;
        }
        return target;
    }

    private static int lineContentEnd(String text, int point) {
        int target = Math.max(0, Math.min(point, text.length()));
        while (target < text.length() && text.charAt(target) != '\n' && text.charAt(target) != '\r') target++;
        return target;
    }

    private static int lineTerminatorLength(String text, int offset) {
        if (offset < 0 || offset >= text.length()) return 0;
        if (text.charAt(offset) == '\r' && offset + 1 < text.length()
                && text.charAt(offset + 1) == '\n') return 2;
        return text.charAt(offset) == '\r' || text.charAt(offset) == '\n' ? 1 : 0;
    }

    private static int lineEndAfterTerminator(String text, int point) {
        int end = lineContentEnd(text, point);
        return Math.min(text.length(), end + lineTerminatorLength(text, end));
    }

    private static int previousLineContentEnd(String text, int lineStart) {
        int end = Math.max(0, lineStart - 1);
        if (end > 0 && text.charAt(end - 1) == '\r' && text.charAt(end) == '\n') end--;
        return end;
    }

    private static boolean isHorizontalSpace(char c) {
        return c == ' ' || c == '\t';
    }

    private static String repeat(String value, int count) {
        StringBuilder result = new StringBuilder(value.length() * count);
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }
}
