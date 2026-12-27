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

    private final SoulKeysEmacsKillRing killRing = new SoulKeysEmacsKillRing();
    private final SoulKeysEmacsIncrementalSearch search = new SoulKeysEmacsIncrementalSearch();
    private int mark = -1;

    public SoulKeysCommandResult execute(String command, int argument, Editor editor) {
        return execute(command, argument, true, editor);
    }

    public SoulKeysCommandResult execute(
            String command, int argument, boolean hasNumericArgument, Editor editor) {
        if (command == null || editor == null) return SoulKeysCommandResult.NOT_HANDLED;
        if ("isearch-forward".equals(command)) return search.beginSearch(editor, false);
        if ("isearch-backward".equals(command)) return search.beginSearch(editor, true);
        if ("quoted-insert".equals(command)) return SoulKeysCommandResult.PENDING;
        if ("goto-line".equals(command) && !hasNumericArgument) {
            if (!editor.isSafeForTextCommands() || !valid(editor.snapshot())) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            return SoulKeysCommandResult.PENDING;
        }
        if ("keyboard-quit".equals(command)) return cancel(editor);
        if ("undo".equals(command)) {
            killRing.invalidateYank();
            if (!editor.isSafeForTextCommands() || !editor.supportsUndo()) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            return editor.undo() ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("redo".equals(command)) {
            killRing.invalidateYank();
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
        if (!"yank".equals(command) && !"rotate-yank".equals(command)) killRing.invalidateYank();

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
            int target = SoulKeysEmacsLineNavigation.lineNavigationTarget(text, point, toStart, count);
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
            int target = SoulKeysEmacsLineNavigation.lineNumberStart(text, Math.min(argument, 10000));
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
                killRing.pushKill(selected);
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
        if ("yank".equals(command)) return killRing.yank(editor, snapshot, count);
        if ("rotate-yank".equals(command)) return killRing.rotateYank(editor, snapshot, count);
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
            int lineStart = SoulKeysEmacsLineNavigation.lineStart(text, point);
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
            while (start > 0 && SoulKeysEmacsLineNavigation.isHorizontalSpace(text.charAt(start - 1))) start--;
            int end = point;
            while (end < text.length() && SoulKeysEmacsLineNavigation.isHorizontalSpace(text.charAt(end))) end++;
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

    public boolean isSearching() { return search.isSearching(); }
    public SoulKeysCommandResult searchInput(int codePoint, Editor editor) { return search.searchInput(codePoint, editor); }
    public SoulKeysCommandResult searchBackspace(Editor editor) { return search.searchBackspace(editor); }
    public SoulKeysCommandResult searchRepeat(boolean backwards, Editor editor) { return search.searchRepeat(backwards, editor); }
    public SoulKeysCommandResult acceptSearch(Editor editor) { return search.acceptSearch(editor); }
    public List<String> killRingNewestFirst() { return killRing.newestFirst(); }



















    public SoulKeysCommandResult cancel(Editor editor) {
        killRing.invalidateYank();
        return search.cancel(editor);
    }























    private static SoulKeysCommandResult setPoint(Editor editor, Snapshot snapshot, int point) {
        if (point < 0 || point > snapshot.text.length()) return SoulKeysCommandResult.FAILED;
        if (point == snapshot.point() && snapshot.selectionStart == snapshot.selectionEnd) {
            return SoulKeysCommandResult.NO_OP;
        }
        return editor.setSelection(point, point)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }













    public int mark() {
        return mark;
    }




    public String searchQuery() {
        return search.query();
    }

    public void noteOtherInput() {
        killRing.invalidateYank();
    }

    public void reset() {
        mark = -1;
        killRing.reset();
        search.reset();
    }

    private SoulKeysCommandResult transformWords(
            Editor editor, Snapshot snapshot, String command, int argument) {
        return SoulKeysEmacsTextOperations.transformWords(editor, snapshot, command, argument);
    }

    private SoulKeysCommandResult deleteBlankLines(Editor editor, Snapshot snapshot) {
        return SoulKeysEmacsTextOperations.deleteBlankLines(editor, snapshot);
    }

    private SoulKeysCommandResult transposeLines(Editor editor, Snapshot snapshot) {
        return SoulKeysEmacsTextOperations.transposeLines(editor, snapshot);
    }

    private SoulKeysCommandResult applyEdit(
            Editor editor, Snapshot snapshot, SoulKeysReadline.Edit edit, boolean rememberKill) {
        return SoulKeysEmacsTextOperations.applyEdit(
                editor, snapshot, edit, rememberKill, killRing);
    }

    private static SoulKeysCommandResult replaceAndSelect(
            Editor editor, int start, int end, String replacement, int point) {
        return SoulKeysEmacsTextOperations.replaceAndSelect(editor, start, end, replacement, point);
    }

    static boolean valid(Snapshot snapshot) {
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

























    private static String repeat(String value, int count) {
        StringBuilder result = new StringBuilder(value.length() * count);
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }
}
