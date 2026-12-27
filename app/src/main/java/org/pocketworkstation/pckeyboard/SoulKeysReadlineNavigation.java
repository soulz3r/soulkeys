package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysReadline.Edit;
import org.pocketworkstation.pckeyboard.SoulKeysReadline.Region;
import static org.pocketworkstation.pckeyboard.SoulKeysReadline.*;

/** Cursor, word, line, sentence and paragraph calculations. */
final class SoulKeysReadlineNavigation {
    private SoulKeysReadlineNavigation() { }

        static Region resolveRegion(
                int bufferStart, int textLength, int mark, int selectionStart, int selectionEnd) {
            if (bufferStart < 0 || textLength < 0) return null;
            long bufferEndLong = (long) bufferStart + textLength;
            if (bufferEndLong > Integer.MAX_VALUE) return null;
            int bufferEnd = (int) bufferEndLong;
    
            int anchor;
            int point;
            if (mark >= bufferStart && mark <= bufferEnd
                    && selectionEnd >= 0 && selectionEnd <= textLength) {
                anchor = mark;
                point = bufferStart + selectionEnd;
            } else {
                if (selectionStart < 0 || selectionStart > textLength
                        || selectionEnd < 0 || selectionEnd > textLength) return null;
                anchor = bufferStart + selectionStart;
                point = bufferStart + selectionEnd;
            }
    
            int start = Math.min(anchor, point) - bufferStart;
            int end = Math.max(anchor, point) - bufferStart;
            return start < end ? new Region(start, end) : null;
        }

        static Region resolveAbsoluteRegion(int mark, int point) {
            if (mark < 0 || point < 0 || mark == point) return null;
            return new Region(Math.min(mark, point), Math.max(mark, point));
        }

        static int paragraphStart(String value, int cursor) {
            if (value == null || value.isEmpty()) return 0;
            int point = Math.max(0, Math.min(cursor, value.length()));
            int before = point;
            while (before > 0 && Character.isWhitespace(value.charAt(before - 1))) before--;
            int boundary = value.lastIndexOf("\n\n", before - 1);
            int target = boundary < 0 ? 0 : boundary + 2;
            if (target >= before && boundary >= 0) {
                int previous = value.lastIndexOf("\n\n", boundary - 1);
                target = previous < 0 ? 0 : previous + 2;
            }
            while (target < value.length() && Character.isWhitespace(value.charAt(target))) target++;
            return Math.min(target, value.length());
        }

        static int paragraphEnd(String value, int cursor) {
            if (value == null || value.isEmpty()) return 0;
            int point = Math.max(0, Math.min(cursor, value.length()));
            int boundary = value.indexOf("\n\n", point);
            int target = boundary < 0 ? value.length() : boundary + 2;
            while (target < value.length() && Character.isWhitespace(value.charAt(target))) target++;
            return Math.min(target, value.length());
        }

        static int charsToLineBoundary(String value, boolean backwards) {
            if (value == null || value.isEmpty()) return 0;
            if (backwards) {
                int i = value.length();
                while (i > 0) {
                    int codePoint = value.codePointBefore(i);
                    if (codePoint == 0x0A || codePoint == 0x0D) break;
                    i -= Character.charCount(codePoint);
                }
                return value.length() - i;
            }
            int i = 0;
            while (i < value.length()) {
                int codePoint = value.codePointAt(i);
                if (codePoint == 0x0A || codePoint == 0x0D) break;
                i += Character.charCount(codePoint);
            }
            return i;
        }

        static int horizontalMoveTarget(
                int cursor, CharSequence surrounding, boolean backwards, int count) {
            if (cursor < 0 || surrounding == null || count < 0) return -1;
            int offset = backwards ? surrounding.length() : 0;
            int moved = 0;
            for (int i = 0; i < count; i++) {
                if (backwards) {
                    if (offset <= 0) break;
                    int width = Character.charCount(Character.codePointBefore(surrounding, offset));
                    offset -= width;
                    moved += width;
                } else {
                    if (offset >= surrounding.length()) break;
                    int width = Character.charCount(Character.codePointAt(surrounding, offset));
                    offset += width;
                    moved += width;
                }
            }
            int target = cursor + (backwards ? -moved : moved);
            return target < 0 ? -1 : target;
        }

        static int lineTerminatorWidthAfter(CharSequence value, int offset) {
            if (value == null || offset < 0 || offset >= value.length()) return 0;
            char first = value.charAt(offset);
            if (first == '\r') {
                return offset + 1 < value.length() && value.charAt(offset + 1) == '\n' ? 2 : 1;
            }
            return first == '\n' ? 1 : 0;
        }

        static int lineTerminatorWidthBefore(CharSequence value) {
            if (value == null || value.length() == 0) return 0;
            int last = value.length() - 1;
            char valueLast = value.charAt(last);
            if (valueLast == '\n') {
                return last > 0 && value.charAt(last - 1) == '\r' ? 2 : 1;
            }
            return valueLast == '\r' ? 1 : 0;
        }

        static int charsToKillLineAfter(
                String value, int lineCount, int maximumCharacters) {
            if (value == null || value.isEmpty() || lineCount <= 0 || maximumCharacters <= 0) return 0;
            int remaining = value.length();
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            int repetitions = Math.min(100, lineCount);
            for (int i = 0; i < repetitions; i++) {
                String tail = value.substring(value.length() - remaining);
                if (!hasCompleteLineAfter(tail, remainingWindow)) break;
                int lineLength = charsToLineBoundary(tail, false);
                int terminator = lineTerminatorWidthAfter(tail, lineLength);
                int step = lineLength;
                if (step == 0) step = terminator;
                else if (i + 1 < repetitions) step += terminator;
                if (step <= 0 || step > remaining) break;
                deleted += step;
                remaining -= step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted;
        }

        static int charsToKillLineBefore(
                String value, int lineCount, int maximumCharacters) {
            if (value == null || value.isEmpty() || lineCount >= 0 || maximumCharacters <= 0) return 0;
            int remaining = value.length();
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            int repetitions = Math.min(100, -lineCount);
            for (int i = 0; i < repetitions; i++) {
                String head = value.substring(0, remaining);
                if (!hasCompleteLineBefore(head, remainingWindow)) break;
                int lineLength = charsToLineBoundary(head, true);
                int step = lineLength;
                if (step == 0) {
                    step = lineTerminatorWidthBefore(head);
                } else if (i + 1 < repetitions) {
                    String prefix = head.substring(0, head.length() - lineLength);
                    step += lineTerminatorWidthBefore(prefix);
                }
                if (step <= 0 || step > remaining) break;
                deleted += step;
                remaining -= step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted;
        }

        static int charsToKillLine(String value) {
            if (value == null || value.isEmpty()) return 0;
            int length = charsToLineBoundary(value, false);
            if (length != 0) return length;
            if (value.startsWith("\r\n")) return 2;
            int first = value.codePointAt(0);
            return first == 0x0A || first == 0x0D ? Character.charCount(first) : 0;
        }

        static boolean hasCompleteLineBefore(String value, int maximumCharacters) {
            if (value == null || maximumCharacters <= 0) return false;
            return value.length() < maximumCharacters
                    || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        }

        static boolean hasCompleteLineAfter(String value, int maximumCharacters) {
            return hasCompleteLineBefore(value, maximumCharacters);
        }

        static boolean hasCompleteWordBefore(String value, int maximumCharacters) {
            if (value == null || maximumCharacters <= 0) return false;
            return value.length() < maximumCharacters || previousWordStart(value) > 0;
        }

        static boolean hasCompleteWordAfter(String value, int maximumCharacters) {
            if (value == null || maximumCharacters <= 0) return false;
            return value.length() < maximumCharacters || nextWordEnd(value) < value.length();
        }

        static boolean isWordCharacter(char value) {
            return isWordCharacter((int) value);
        }

        static boolean isWordCharacter(int codePoint) {
            int type = Character.getType(codePoint);
            return Character.isLetterOrDigit(codePoint)
                    || codePoint == 0x5F
                    || codePoint == 0x24
                    || type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK
                    || type == Character.CONNECTOR_PUNCTUATION;
        }

        static int previousWordStart(String value) {
            if (value == null || value.isEmpty()) return 0;
            int i = value.length();
            while (i > 0) {
                int codePoint = value.codePointBefore(i);
                if (isWordCharacter(codePoint)) break;
                i -= Character.charCount(codePoint);
            }
            while (i > 0) {
                int codePoint = value.codePointBefore(i);
                if (!isWordCharacter(codePoint)) break;
                i -= Character.charCount(codePoint);
            }
            return i;
        }

        static int previousWordEnd(String value) {
            if (value == null || value.isEmpty()) return 0;
            int i = value.length();
            while (i > 0) {
                int codePoint = value.codePointBefore(i);
                if (isWordCharacter(codePoint)) break;
                i -= Character.charCount(codePoint);
            }
            return i;
        }

        static int previousWordLength(String value) {
            if (value == null || value.isEmpty()) return 0;
            return value.length() - previousWordStart(value);
        }

        static int nextWordStart(String value) {
            if (value == null || value.isEmpty()) return 0;
            int i = 0;
            while (i < value.length()) {
                int codePoint = value.codePointAt(i);
                if (isWordCharacter(codePoint)) break;
                i += Character.charCount(codePoint);
            }
            return i;
        }

        static int nextWordEnd(String value) {
            if (value == null || value.isEmpty()) return 0;
            int i = nextWordStart(value);
            while (i < value.length()) {
                int codePoint = value.codePointAt(i);
                if (!isWordCharacter(codePoint)) break;
                i += Character.charCount(codePoint);
            }
            return i;
        }

        static int nextWordLength(String value) {
            if (value == null || value.isEmpty()) return 0;
            int i = nextWordEnd(value);
            while (i < value.length()) {
                int codePoint = value.codePointAt(i);
                if (isWordCharacter(codePoint)) break;
                i += Character.charCount(codePoint);
            }
            return i;
        }

        static int previousWhitespaceWordLength(String value) {
            if (value == null || value.isEmpty()) return 0;
            int index = value.length();
            while (index > 0) {
                int codePoint = value.codePointBefore(index);
                if (!Character.isWhitespace(codePoint)) break;
                index -= Character.charCount(codePoint);
            }
            while (index > 0) {
                int codePoint = value.codePointBefore(index);
                if (Character.isWhitespace(codePoint)) break;
                index -= Character.charCount(codePoint);
            }
            return value.length() - index;
        }

        static int nextWhitespaceWordLength(String value) {
            if (value == null || value.isEmpty()) return 0;
            int index = 0;
            while (index < value.length()) {
                int codePoint = value.codePointAt(index);
                if (!Character.isWhitespace(codePoint)) break;
                index += Character.charCount(codePoint);
            }
            while (index < value.length()) {
                int codePoint = value.codePointAt(index);
                if (Character.isWhitespace(codePoint)) break;
                index += Character.charCount(codePoint);
            }
            return index;
        }

        static boolean hasCompleteWhitespaceWordBefore(
                String value, int maximumCharacters) {
            if (value == null || maximumCharacters <= 0) return false;
            if (value.length() < maximumCharacters) return true;
            for (int index = 0; index < value.length();) {
                int codePoint = value.codePointAt(index);
                if (Character.isWhitespace(codePoint)) return true;
                index += Character.charCount(codePoint);
            }
            return false;
        }

        static boolean hasCompleteWhitespaceWordAfter(
                String value, int maximumCharacters) {
            return hasCompleteWhitespaceWordBefore(value, maximumCharacters);
        }

        static int beginningOfSentence(String value) {
            if (value == null) return 0;
            int end = value.length();
            while (end > 0) {
                int codePoint = value.codePointBefore(end);
                if (!Character.isWhitespace(codePoint)) break;
                end -= Character.charCount(codePoint);
            }
            boolean cursorAfterSentenceWhitespace = end < value.length();
            int searchLimit = end - 1;
            if (!cursorAfterSentenceWhitespace && searchLimit >= 0) {
                char last = value.charAt(searchLimit);
                if (last == '.' || last == '!' || last == '?') searchLimit--;
            }
            int boundary = Math.max(value.lastIndexOf('.', searchLimit),
                    Math.max(value.lastIndexOf('!', searchLimit),
                            value.lastIndexOf('?', searchLimit)));
            int target = boundary + 1;
            while (target < value.length()
                    && Character.isWhitespace(value.codePointAt(target))) {
                target += Character.charCount(value.codePointAt(target));
            }
            return target;
        }

        static int endOfSentence(String value) {
            if (value == null) return -1;
            int boundary = -1;
            for (char punctuation : new char[] {'.', '!', '?'}) {
                int candidate = value.indexOf(punctuation);
                if (candidate >= 0 && (boundary < 0 || candidate < boundary)) {
                    boundary = candidate;
                }
            }
            return boundary < 0 ? -1 : boundary + 1;
        }

        static Region paragraphRegion(String value, int point) {
            if (value == null || point < 0 || point > value.length()) return null;
            int start = value.lastIndexOf("\n\n", Math.max(0, point - 1));
            start = start < 0 ? 0 : start + 2;
            int end = value.indexOf("\n\n", point);
            if (end < 0) end = value.length();
            return start < end ? new Region(start, end) : null;
        }
}
