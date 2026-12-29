package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysReadline.Edit;
import org.pocketworkstation.pckeyboard.SoulKeysReadline.Region;
import static org.pocketworkstation.pckeyboard.SoulKeysReadline.*;

/** Immutable text-edit descriptions for Readline editing commands. */
final class SoulKeysReadlineEditing {
    private SoulKeysReadlineEditing() { }

        static Edit deleteCodePointsBefore(String value, int count) {
            if (value == null || count <= 0) return null;
            int offset = value.length();
            int deleted = 0;
            for (int i = 0; i < Math.min(100, count) && offset > 0; i++) {
                int width = Character.charCount(value.codePointBefore(offset));
                offset -= width;
                deleted += width;
            }
            return deleted == 0 ? null
                    : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
        }

        static Edit deleteCodePointsAfter(String value, int count) {
            if (value == null || count <= 0) return null;
            int offset = 0;
            for (int i = 0; i < Math.min(100, count) && offset < value.length(); i++) {
                offset += Character.charCount(value.codePointAt(offset));
            }
            return offset == 0 ? null : new Edit(0, offset, "", value.substring(0, offset));
        }

        static Edit deleteWhitespaceWordsBefore(
                String value, int count, int maximumCharacters) {
            if (value == null || count <= 0 || maximumCharacters <= 0) return null;
            int remainingLength = value.length();
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            for (int i = 0; i < Math.min(100, count); i++) {
                String remaining = value.substring(0, remainingLength);
                if (!hasCompleteWhitespaceWordBefore(remaining, remainingWindow)) break;
                int step = previousWhitespaceWordLength(remaining);
                if (step <= 0 || step > remainingLength) break;
                deleted += step;
                remainingLength -= step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted == 0 ? null
                    : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
        }

        static Edit deleteWhitespaceWordsAfter(
                String value, int count, int maximumCharacters) {
            if (value == null || count <= 0 || maximumCharacters <= 0) return null;
            int offset = 0;
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            for (int i = 0; i < Math.min(100, count); i++) {
                String remaining = value.substring(offset);
                if (!hasCompleteWhitespaceWordAfter(remaining, remainingWindow)) break;
                int step = nextWhitespaceWordLength(remaining);
                if (step <= 0 || step > remaining.length()) break;
                offset += step;
                deleted += step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted == 0 ? null : new Edit(0, deleted, "", value.substring(0, deleted));
        }

        static Edit deleteWordsBefore(
                String value, int count, int maximumCharacters) {
            if (value == null || count <= 0 || maximumCharacters <= 0) return null;
            int remainingLength = value.length();
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            for (int i = 0; i < Math.min(100, count); i++) {
                String remaining = value.substring(0, remainingLength);
                if (!hasCompleteWordBefore(remaining, remainingWindow)) break;
                int step = previousWordLength(remaining);
                if (step <= 0 || step > remainingLength) break;
                deleted += step;
                remainingLength -= step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted == 0 ? null
                    : new Edit(deleted, 0, "", value.substring(value.length() - deleted));
        }

        static Edit deleteWordsAfter(
                String value, int count, int maximumCharacters) {
            if (value == null || count <= 0 || maximumCharacters <= 0) return null;
            int offset = 0;
            int remainingWindow = maximumCharacters;
            int deleted = 0;
            for (int i = 0; i < Math.min(100, count); i++) {
                String remaining = value.substring(offset);
                if (!hasCompleteWordAfter(remaining, remainingWindow)) break;
                int step = nextWordEnd(remaining);
                if (step <= 0 || step > remaining.length()) break;
                offset += step;
                deleted += step;
                remainingWindow = Math.max(0, remainingWindow - step);
            }
            return deleted == 0 ? null : new Edit(0, deleted, "", value.substring(0, deleted));
        }

        static Edit killLineAfter(String value, int lineCount, int maximumCharacters) {
            if (lineCount <= 0) return null;
            int deleted = charsToKillLineAfter(value, lineCount, maximumCharacters);
            if (deleted <= 0) return null;
            return new Edit(0, deleted, "", value.substring(0, deleted));
        }

        static Edit killLineBefore(String value, int lineCount, int maximumCharacters) {
            if (lineCount >= 0) return null;
            int deleted = charsToKillLineBefore(value, lineCount, maximumCharacters);
            if (deleted <= 0) return null;
            return new Edit(deleted, 0, "", value.substring(value.length() - deleted));
        }

        static Edit killToLineStart(String value, int maximumCharacters) {
            if (!hasCompleteLineBefore(value, maximumCharacters)) return null;
            int deleted = charsToLineBoundary(value, true);
            if (deleted <= 0) return null;
            return new Edit(deleted, 0, "", value.substring(value.length() - deleted));
        }

        static Edit deleteIndentation(
                String before, String after, int maximumCharacters) {
            if (before == null || after == null
                    || !hasCompleteLineBefore(before, maximumCharacters)) return null;
            int newline = Math.max(before.lastIndexOf('\n'), before.lastIndexOf('\r'));
            if (newline < 0) return null;
            int lineBreakStart = newline;
            if (before.charAt(newline) == '\n' && newline > 0
                    && before.charAt(newline - 1) == '\r') {
                lineBreakStart--;
            }
            String prefix = before.substring(newline + 1);
            String currentLine = prefix + after;
            if (!hasCompleteLineAfter(currentLine, maximumCharacters)) return null;
    
            int indentation = 0;
            while (indentation < currentLine.length()
                    && (currentLine.charAt(indentation) == ' '
                            || currentLine.charAt(indentation) == '\t')) {
                indentation++;
            }
            int indentationBeforePoint = 0;
            while (indentationBeforePoint < prefix.length()
                    && indentationBeforePoint < indentation
                    && (prefix.charAt(indentationBeforePoint) == ' '
                            || prefix.charAt(indentationBeforePoint) == '\t')) {
                indentationBeforePoint++;
            }
            String contentPrefix = prefix.substring(indentationBeforePoint);
            String previousLine = before.substring(0, lineBreakStart);
            boolean needSpace = !previousLine.isEmpty()
                    && indentation < currentLine.length()
                    && !Character.isWhitespace(previousLine.charAt(previousLine.length() - 1))
                    && !Character.isWhitespace(currentLine.charAt(indentation));
            int deleteBefore = before.length() - lineBreakStart;
            int deleteAfter = indentation - indentationBeforePoint;
            String replacement = (needSpace ? " " : "") + contentPrefix;
            return new Edit(deleteBefore, deleteAfter, replacement);
        }

        static int codePointLengthBeforeEnd(String value) {
            if (value == null || value.isEmpty()) return 0;
            return Character.charCount(value.codePointBefore(value.length()));
        }

        static int codePointLengthAtStart(String value) {
            if (value == null || value.isEmpty()) return 0;
            return Character.charCount(value.codePointAt(0));
        }

        static String removeLastCodePoint(String value) {
            if (value == null || value.isEmpty()) return "";
            return value.substring(0, value.length() - codePointLengthBeforeEnd(value));
        }

        static Edit transposeCharacters(String before, String after) {
            String leftSide = before == null ? "" : before;
            String rightSide = after == null ? "" : after;
            int leftLength = codePointLengthBeforeEnd(leftSide);
            int rightLength = codePointLengthAtStart(rightSide);
    
            if (leftLength > 0 && rightLength > 0) {
                String left = leftSide.substring(leftSide.length() - leftLength);
                String right = rightSide.substring(0, rightLength);
                return new Edit(leftLength, rightLength, right + left);
            }
            if (leftLength > 0) {
                String remaining = leftSide.substring(0, leftSide.length() - leftLength);
                int previousLength = codePointLengthBeforeEnd(remaining);
                if (previousLength > 0) {
                    String previous = remaining.substring(remaining.length() - previousLength);
                    String current = leftSide.substring(leftSide.length() - leftLength);
                    return new Edit(leftLength + previousLength, 0, current + previous);
                }
                return null;
            }
            if (rightLength > 0) {
                String remaining = rightSide.substring(rightLength);
                int nextLength = codePointLengthAtStart(remaining);
                if (nextLength > 0) {
                    String current = rightSide.substring(0, rightLength);
                    String next = remaining.substring(0, nextLength);
                    return new Edit(0, rightLength + nextLength, next + current);
                }
            }
            return null;
        }

        static Edit transposeWords(String before, String after) {
            String leftSide = before == null ? "" : before;
            String rightSide = after == null ? "" : after;
            boolean splitWordAtCursor = !leftSide.isEmpty() && !rightSide.isEmpty()
                    && isWordCharacter(leftSide.codePointBefore(leftSide.length()))
                    && isWordCharacter(rightSide.codePointAt(0));
    
            if (splitWordAtCursor) {
                int currentStart = previousWordStart(leftSide);
                int currentSuffixEnd = nextWordEnd(rightSide);
                String prefix = leftSide.substring(0, currentStart);
                String currentWord = leftSide.substring(currentStart)
                        + rightSide.substring(0, currentSuffixEnd);
                int previousStart = previousWordStart(prefix);
                int previousEnd = previousWordEnd(prefix);
                if (previousStart < previousEnd) {
                    String previousWord = prefix.substring(previousStart, previousEnd);
                    String separator = prefix.substring(previousEnd);
                    return new Edit(leftSide.length() - previousStart, currentSuffixEnd,
                            currentWord + separator + previousWord);
                }
    
                String remainder = rightSide.substring(currentSuffixEnd);
                int nextStart = nextWordStart(remainder);
                int nextEnd = nextWordEnd(remainder);
                if (nextStart < nextEnd) {
                    String nextWord = remainder.substring(nextStart, nextEnd);
                    String separator = remainder.substring(0, nextStart);
                    return new Edit(leftSide.length() - currentStart,
                            currentSuffixEnd + nextEnd, nextWord + separator + currentWord);
                }
                return null;
            }
    
            int leftEnd = previousWordEnd(leftSide);
            int leftStart = previousWordStart(leftSide);
            int rightStart = nextWordStart(rightSide);
            int rightEnd = nextWordEnd(rightSide);
            if (leftStart < leftEnd && rightStart < rightEnd) {
                String leftWord = leftSide.substring(leftStart, leftEnd);
                String rightWord = rightSide.substring(rightStart, rightEnd);
                String separator = leftSide.substring(leftEnd) + rightSide.substring(0, rightStart);
                return new Edit(leftSide.length() - leftStart, rightEnd,
                        rightWord + separator + leftWord);
            }
    
            if (leftStart < leftEnd) {
                String prefix = leftSide.substring(0, leftStart);
                int previousStart = previousWordStart(prefix);
                int previousEnd = previousWordEnd(prefix);
                if (previousStart < previousEnd) {
                    String previousWord = prefix.substring(previousStart, previousEnd);
                    String currentWord = leftSide.substring(leftStart, leftEnd);
                    String separator = prefix.substring(previousEnd);
                    String trailing = leftSide.substring(leftEnd);
                    return new Edit(leftSide.length() - previousStart, 0,
                            currentWord + separator + previousWord + trailing);
                }
            }
    
            if (rightStart < rightEnd) {
                String remainder = rightSide.substring(rightEnd);
                int nextStart = nextWordStart(remainder);
                int nextEnd = nextWordEnd(remainder);
                if (nextStart < nextEnd) {
                    String nextWord = remainder.substring(nextStart, nextEnd);
                    String currentWord = rightSide.substring(rightStart, rightEnd);
                    String leading = rightSide.substring(0, rightStart);
                    String separator = remainder.substring(0, nextStart);
                    return new Edit(0, rightEnd + nextEnd,
                            leading + nextWord + separator + currentWord);
                }
            }
            return null;
        }
}
