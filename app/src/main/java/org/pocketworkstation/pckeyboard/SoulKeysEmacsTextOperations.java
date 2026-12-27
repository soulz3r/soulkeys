package org.pocketworkstation.pckeyboard;

import java.util.Locale;

/** Stateless text transformations shared by the Emacs command dispatcher. */
final class SoulKeysEmacsTextOperations {
    static SoulKeysCommandResult transformWords(
            SoulKeysEmacsCommandExecutor.Editor editor, SoulKeysEmacsCommandExecutor.Snapshot snapshot, String command, int argument) {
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

    static SoulKeysCommandResult deleteBlankLines(SoulKeysEmacsCommandExecutor.Editor editor, SoulKeysEmacsCommandExecutor.Snapshot snapshot) {
        String text = snapshot.text;
        int point = snapshot.point();
        int start = SoulKeysEmacsLineNavigation.lineStart(text, point);
        int end = SoulKeysEmacsLineNavigation.lineEndAfterTerminator(text, point);
        int contentEnd = SoulKeysEmacsLineNavigation.lineContentEnd(text, point);
        boolean blank = text.substring(start, contentEnd).trim().isEmpty();
        if (blank) {
            while (start > 0) {
                int previousEnd = SoulKeysEmacsLineNavigation.previousLineContentEnd(text, start);
                int previousStart = SoulKeysEmacsLineNavigation.lineStart(text, Math.max(0, start - 1));
                if (!text.substring(previousStart, previousEnd).trim().isEmpty()) break;
                start = previousStart;
            }
            while (end < text.length()) {
                int nextContentEnd = SoulKeysEmacsLineNavigation.lineContentEnd(text, end);
                int nextStart = end;
                if (!text.substring(nextStart, nextContentEnd).trim().isEmpty()) break;
                end = SoulKeysEmacsLineNavigation.lineEndAfterTerminator(text, end);
            }
        } else {
            start = end;
            while (end < text.length()) {
                int nextContentEnd = SoulKeysEmacsLineNavigation.lineContentEnd(text, end);
                if (!text.substring(end, nextContentEnd).trim().isEmpty()) break;
                end = SoulKeysEmacsLineNavigation.lineEndAfterTerminator(text, end);
            }
        }
        if (start >= end) return SoulKeysCommandResult.NO_OP;
        return replaceAndSelect(editor, start, end, "", start);
    }

    static SoulKeysCommandResult transposeLines(SoulKeysEmacsCommandExecutor.Editor editor, SoulKeysEmacsCommandExecutor.Snapshot snapshot) {
        String text = snapshot.text;
        int point = snapshot.point();
        int currentStart = SoulKeysEmacsLineNavigation.lineStart(text, point);
        if (currentStart == 0) return SoulKeysCommandResult.NO_OP;
        int previousStart = SoulKeysEmacsLineNavigation.lineStart(text, currentStart - 1);
        int previousContentEnd = SoulKeysEmacsLineNavigation.lineContentEnd(text, previousStart);
        int currentContentEnd = SoulKeysEmacsLineNavigation.lineContentEnd(text, currentStart);
        int currentEnd = SoulKeysEmacsLineNavigation.lineEndAfterTerminator(text, currentStart);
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

    static SoulKeysCommandResult applyEdit(
            SoulKeysEmacsCommandExecutor.Editor editor, SoulKeysEmacsCommandExecutor.Snapshot snapshot, SoulKeysReadline.Edit edit, boolean rememberKill, SoulKeysEmacsKillRing killRing) {
        if (edit == null) return SoulKeysCommandResult.NO_OP;
        int point = snapshot.point();
        int start = point - edit.deleteBefore;
        int end = point + edit.deleteAfter;
        if (start < 0 || end > snapshot.text.length() || start > end) {
            return SoulKeysCommandResult.FAILED;
        }
        if (!editor.replace(start, end, edit.replacement)) return SoulKeysCommandResult.FAILED;
        if (rememberKill && edit.deletedText.length() > 0) killRing.pushKill(edit.deletedText);
        int target = start + edit.replacement.length();
        return editor.setSelection(target, target)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    static SoulKeysCommandResult replaceAndSelect(
            SoulKeysEmacsCommandExecutor.Editor editor, int start, int end, String replacement, int point) {
        if (!editor.replace(start, end, replacement)) return SoulKeysCommandResult.FAILED;
        return editor.setSelection(point, point)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    static int countFor(int argument) {
        return Math.min(Math.abs(argument), SoulKeysEmacsCommandExecutor.MAX_REPETITIONS);
    }

    private SoulKeysEmacsTextOperations() {
    }
}
