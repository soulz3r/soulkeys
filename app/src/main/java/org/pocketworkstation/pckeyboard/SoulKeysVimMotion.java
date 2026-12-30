package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Vim motion and range calculations. All returned offsets are UTF-16
 * indices snapped to extended-grapheme boundaries.
 */
public final class SoulKeysVimMotion {
    public enum RangeKind { CHARACTERWISE, LINEWISE }

    public static final class Move {
        public final boolean supported;
        public final boolean found;
        public final int target;
        public final int goalColumn;
        /** Exact editor-local X for visual-row vertical motions; NaN otherwise. */
        public final float goalX;
        public final boolean inclusive;
        public final boolean linewise;

        private Move(boolean supported, boolean found, int target, int goalColumn,
                boolean inclusive, boolean linewise) {
            this(supported, found, target, goalColumn, Float.NaN, inclusive, linewise);
        }

        private Move(boolean supported, boolean found, int target, int goalColumn,
                float goalX, boolean inclusive, boolean linewise) {
            this.supported = supported;
            this.found = found;
            this.target = target;
            this.goalColumn = goalColumn;
            this.goalX = goalX;
            this.inclusive = inclusive;
            this.linewise = linewise;
        }
    }

    public static final class Range {
        public final int start;
        public final int end;
        public final RangeKind kind;

        private Range(int start, int end, RangeKind kind) {
            this.start = start;
            this.end = end;
            this.kind = kind;
        }

        public boolean isEmpty() {
            return start >= end;
        }
    }

    private static final int MAX_MOTION_REPETITIONS = 10000;

    private SoulKeysVimMotion() {
    }

    public static Move move(String text, int point, String motion,
            int count, int goalColumn, boolean explicitCount) {
        if (text == null || motion == null || point < 0 || point > text.length()) {
            return unsupported(point, goalColumn);
        }
        int repetitions = Math.max(1, Math.min(MAX_MOTION_REPETITIONS, count));
        int cursor = snapToBoundary(text, point);
        boolean inclusive = false;
        boolean linewise = false;
        int nextGoal = goalColumn;

        if ("h".equals(motion) || "l".equals(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                int lineStart = lineStart(text, target);
                int lineEnd = lineEnd(text, target);
                int candidate = "h".equals(motion)
                        ? previousBoundary(text, target) : nextBoundary(text, target);
                if (candidate < lineStart || candidate > lineEnd) break;
                if ("l".equals(motion) && candidate == lineEnd && lineEnd > lineStart) {
                    target = previousBoundary(text, lineEnd);
                } else {
                    target = candidate;
                }
                if (target < lineStart) target = lineStart;
            }
            return supported(target, column(text, target), false, false);
        }

        if ("0".equals(motion)) {
            return supported(lineStart(text, cursor), 0, false, false);
        }
        if ("^".equals(motion)) {
            int target = firstNonBlank(text, lineStart(text, cursor), lineEnd(text, cursor));
            return supported(target, column(text, target), false, false);
        }
        if ("g_".equals(motion)) {
            int line = lineNumber(text, cursor);
            int targetLine = Math.min(lineCount(text) - 1, line + repetitions - 1);
            int start = lineStartByNumber(text, targetLine);
            int target = lastNonBlank(text, start, lineEnd(text, start));
            return supported(target, column(text, target), true, false);
        }
        if ("$".equals(motion)) {
            if (explicitCount && repetitions > 1
                    && lineNumber(text, cursor) == lineCount(text) - 1) {
                return new Move(true, false, cursor, column(text, cursor), true, false);
            }
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                int end = lineEnd(text, target);
                target = lastGraphemeStart(text, lineStart(text, target), end);
                if (i + 1 < repetitions) {
                    int next = nextLineStart(text, end);
                    if (next < 0) break;
                    target = next;
                }
            }
            return supported(target, column(text, target), true, false);
        }

        if ("j".equals(motion) || "k".equals(motion)
                || "gj".equals(motion) || "gk".equals(motion)) {
            if (motion.startsWith("g")) return unsupported(cursor, goalColumn);
            int desired = goalColumn >= 0 ? goalColumn : column(text, cursor);
            int direction = "j".equals(motion) ? 1 : -1;
            int line = lineNumber(text, cursor);
            int targetLine = Math.max(0, Math.min(lineCount(text) - 1,
                    line + direction * repetitions));
            int target = offsetAtColumn(text, targetLine, desired);
            return supported(target, desired, false, true);
        }

        if ("+".equals(motion) || "-".equals(motion) || "_".equals(motion)) {
            int direction = "-".equals(motion) ? -1 : 1;
            int line = lineNumber(text, cursor);
            int steps = "_".equals(motion) ? repetitions - 1 : repetitions;
            int targetLine = Math.max(0, Math.min(lineCount(text) - 1,
                    line + direction * steps));
            int start = lineStartByNumber(text, targetLine);
            int target = firstNonBlank(text, start, lineEnd(text, start));
            return supported(target, column(text, target), false, true);
        }

        if ("gM".equals(motion)) {
            int start = lineStart(text, cursor);
            int end = lineEnd(text, cursor);
            if (end == start) return supported(start, 0, false, false);
            int totalCells = column(text, end);
            int percent = explicitCount ? Math.max(1, Math.min(100, repetitions)) : 50;
            int targetCell = Math.min(totalCells,
                    Math.max(0, (percent * totalCells + 50) / 100));
            int target = offsetAtColumn(text, lineNumber(text, cursor), targetCell);
            return supported(target, column(text, target), false, false);
        }

        if ("|".equals(motion)) {
            int target = offsetAtColumn(text, lineNumber(text, cursor), repetitions - 1);
            return supported(target, repetitions - 1, false, false);
        }

        if ("gg".equals(motion) || "G".equals(motion)) {
            int targetLine;
            if ("gg".equals(motion)) targetLine = explicitCount ? repetitions - 1 : 0;
            else targetLine = explicitCount ? repetitions - 1 : lineCount(text) - 1;
            targetLine = Math.max(0, Math.min(lineCount(text) - 1, targetLine));
            int start = lineStartByNumber(text, targetLine);
            return supported(firstNonBlank(text, start, lineEnd(text, start)),
                    0, false, true);
        }

        if ("go".equals(motion)) {
            int target = utf8ByteOffset(text, repetitions);
            return supported(target, column(text, target), false, false);
        }

        if (isWordMotion(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                target = wordStep(text, target, motion);
            }
            inclusive = "e".equals(motion) || "E".equals(motion)
                    || "ge".equals(motion) || "gE".equals(motion);
            return supported(target, column(text, target), inclusive, false);
        }

        if (motion.length() > 1 && oneOf(motion.substring(0, 1), "f", "F", "t", "T")) {
            String targetText = motion.substring(1);
            if (targetText.isEmpty() || graphemeCount(targetText) != 1) {
                return unsupported(cursor, goalColumn);
            }
            int target = cursor;
            int searchCursor = cursor;
            for (int i = 0; i < repetitions; i++) {
                int found = findOnLine(text, searchCursor, targetText,
                        "F".equals(motion.substring(0, 1)) || "T".equals(motion.substring(0, 1)));
                if (found < 0) return new Move(true, false, cursor, column(text, cursor), false, false);
                String prefix = motion.substring(0, 1);
                if ("t".equals(prefix)) target = previousBoundary(text, found);
                else if ("T".equals(prefix)) target = nextBoundary(text, found);
                else target = found;
                searchCursor = found;
            }
            // f/t include their destination; F/T exclude the far end of the motion.
            String prefix = motion.substring(0, 1);
            boolean inclusiveFind = "f".equals(prefix) || "t".equals(prefix);
            return supported(target, column(text, target), inclusiveFind, false);
        }

        if ("[[".equals(motion) || "]]".equals(motion)
                || "][".equals(motion) || "[]".equals(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                int next = sectionTarget(text, target, motion);
                if (next < 0) {
                    if (i == 0) return new Move(true, false, cursor,
                            column(text, cursor), false, false);
                    break;
                }
                target = next;
            }
            return supported(target, column(text, target), false, false);
        }

        if (isUnmatchedBlockMotion(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                int next = unmatchedBlockTarget(text, target, motion);
                if (next < 0) {
                    if (i == 0) return new Move(true, false, cursor,
                            column(text, cursor), false, false);
                    break;
                }
                target = next;
            }
            return supported(target, column(text, target), false, false);
        }

        if ("{".equals(motion) || "}".equals(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                target = paragraphTarget(text, target, "{".equals(motion));
            }
            return supported(target, column(text, target), false, false);
        }

        if ("(".equals(motion) || ")".equals(motion)) {
            int target = cursor;
            for (int i = 0; i < repetitions; i++) {
                target = sentenceTarget(text, target, "(".equals(motion));
            }
            return supported(target, column(text, target), false, false);
        }

        if ("%".equals(motion)) {
            if (explicitCount) {
                int percent = Math.max(1, Math.min(100, repetitions));
                int targetLine = Math.max(0,
                        Math.min(lineCount(text) - 1,
                                (percent * lineCount(text) + 99) / 100 - 1));
                int start = lineStartByNumber(text, targetLine);
                int target = firstNonBlank(text, start, lineEnd(text, start));
                return supported(target, column(text, target), false, true);
            }
            int target = matchingDelimiter(text, cursor);
            return target < 0 ? new Move(true, false, cursor, column(text, cursor), false, false)
                    : supported(target, column(text, target), true, false);
        }

        return unsupported(cursor, goalColumn);
    }

    /** Creates a motion result resolved by an editor-owned visual layout map. */
    public static Move supportedMove(int target,int goalColumn,
            boolean inclusive,boolean linewise) {
        return supported(target,goalColumn,inclusive,linewise);
    }

    /** Creates a visual-row vertical move retaining its full horizontal coordinate. */
    public static Move supportedViewportMove(int target,float goalX,
            boolean inclusive,boolean linewise) {
        return new Move(true,true,target,Math.round(goalX),goalX,inclusive,linewise);
    }

    /** Explicit unsupported result for an optional editor capability. */
    public static Move unsupportedMove(int target,int goalColumn) {
        return unsupported(target,goalColumn);
    }

    /** A supported motion whose search/provider found no destination. */
    public static Move notFoundMove(int target,int goalColumn) {
        return new Move(true,false,target,goalColumn,false,false);
    }

    public static Range createRange(int start, int end, RangeKind kind) {
        int safeStart = Math.max(0, start);
        int safeEnd = Math.max(safeStart, end);
        return new Range(safeStart, safeEnd, kind == null ? RangeKind.CHARACTERWISE : kind);
    }

    public static Range operatorRange(String text, int point, Move move) {
        return operatorRange(text, point, move, null);
    }

    public static Range operatorRange(String text, int point, Move move, String motion) {
        if (text == null || move == null || !move.supported || !move.found
                || point < 0 || point > text.length()) return null;
        int cursor = snapToBoundary(text, point);
        int target = snapToBoundary(text, move.target);
        if (move.linewise) {
            int firstLine = Math.min(lineNumber(text, cursor), lineNumber(text, target));
            int lastLine = Math.max(lineNumber(text, cursor), lineNumber(text, target));
            int start = lineStartByNumber(text, firstLine);
            int end = lineEnd(text, lineStartByNumber(text, lastLine));
            int afterEnd = nextLineStart(text, end);
            if (afterEnd >= 0) end = afterEnd;
            return new Range(start, end, RangeKind.LINEWISE);
        }
        if (!SoulKeysVimMotionRegistry.requiresSemanticProvider(motion)
                && !move.inclusive && target > cursor
                && target == lineStart(text, target)
                && lineNumber(text, target) > lineNumber(text, cursor)) {
            int firstLine = lineNumber(text, cursor);
            int targetLine = lineNumber(text, target);
            int firstLineStart = lineStartByNumber(text, firstLine);
            int firstLineEnd = lineEnd(text, firstLineStart);
            int firstNonBlank = firstNonBlankOffset(text, firstLineStart, firstLineEnd);
            int blankSeparator = firstBlankLineBetween(text, firstLine, targetLine);
            if (blankSeparator >= 0 && cursor <= firstNonBlank) {
                return new Range(firstLineStart, blankSeparator, RangeKind.LINEWISE);
            }
            int rangeStart = cursor <= firstNonBlank ? firstLineStart : cursor;
            return new Range(rangeStart, firstLineEnd, RangeKind.CHARACTERWISE);
        }
        int start = Math.min(cursor, target);
        int end = Math.max(cursor, target);
        if (move.inclusive) {
            int inclusiveOffset = target >= cursor ? target : cursor;
            end = nextBoundary(text, inclusiveOffset);
        }
        return new Range(start, end, RangeKind.CHARACTERWISE);
    }

    public static int[] graphemeBoundaries(String text) {
        if (text == null || text.isEmpty()) return new int[] {0};
        ArrayList<Integer> positions = new ArrayList<Integer>();
        positions.add(0);
        int previous = text.codePointAt(0);
        int previousOffset = 0;
        int offset = Character.charCount(previous);
        int regionalRun = isRegionalIndicator(previous) ? 1 : 0;
        while (offset < text.length()) {
            int current = text.codePointAt(offset);
            boolean boundary = shouldBreak(text, previousOffset, previous, offset, current,
                    regionalRun);
            if (boundary) positions.add(offset);
            if (isRegionalIndicator(current)) {
                regionalRun = boundary ? 1 : regionalRun + 1;
            } else if (!isExtend(current) && current != 0x200D) {
                regionalRun = 0;
            }
            previous = current;
            previousOffset = offset;
            offset += Character.charCount(current);
        }
        positions.add(text.length());
        int[] result = new int[positions.size()];
        for (int i = 0; i < positions.size(); i++) result[i] = positions.get(i);
        return result;
    }

    public static boolean isNonBlankAt(String text, int offset) {
        return text != null && offset >= 0 && offset < text.length()
                && !isVimWhitespace(text.codePointAt(offset));
    }

    /** Converts Vim's one-based UTF-8 byte position into a safe UTF-16 cursor. */
    public static int utf8ByteOffset(String text, int oneBasedByte) {
        if (text == null || text.isEmpty()) return 0;
        int wanted = Math.max(1, oneBasedByte) - 1;
        int byteOffset = 0;
        for (int offset = 0; offset < text.length();) {
            if (byteOffset >= wanted) return snapToBoundary(text, offset);
            int codePoint = text.codePointAt(offset);
            int charCount = Character.charCount(codePoint);
            int byteCount = codePoint <= 0x7F ? 1
                    : codePoint <= 0x7FF ? 2
                    : codePoint <= 0xFFFF ? 3 : 4;
            if (wanted < byteOffset + byteCount) return snapToBoundary(text, offset);
            byteOffset += byteCount;
            offset += charCount;
        }
        return text.length();
    }

    public static int graphemeCount(String text) {
        int[] boundaries = graphemeBoundaries(text);
        return Math.max(0, boundaries.length - 1);
    }

    public static boolean isGraphemeBoundary(String text, int offset) {
        if (text == null || offset < 0 || offset > text.length()) return false;
        int[] boundaries = graphemeBoundaries(text);
        return binarySearch(boundaries, offset) >= 0;
    }

    public static int snapToBoundary(String text, int offset) {
        int[] boundaries = graphemeBoundaries(text);
        int target = Math.max(0, Math.min(text == null ? 0 : text.length(), offset));
        int index = binarySearch(boundaries, target);
        if (index >= 0) return boundaries[index];
        int insertion = -index - 1;
        return boundaries[Math.max(0, insertion - 1)];
    }

    public static int previousBoundary(String text, int offset) {
        int[] boundaries = graphemeBoundaries(text);
        int target = Math.max(0, Math.min(text == null ? 0 : text.length(), offset));
        int index = binarySearch(boundaries, target);
        if (index >= 0) return boundaries[Math.max(0, index - 1)];
        int insertion = -index - 1;
        return boundaries[Math.max(0, insertion - 1)];
    }

    public static int nextBoundary(String text, int offset) {
        int[] boundaries = graphemeBoundaries(text);
        int target = Math.max(0, Math.min(text == null ? 0 : text.length(), offset));
        int index = binarySearch(boundaries, target);
        if (index >= 0) return boundaries[Math.min(boundaries.length - 1, index + 1)];
        int insertion = -index - 1;
        return boundaries[Math.min(boundaries.length - 1, insertion)];
    }

    public static int lineStart(String text, int offset) {
        int target = Math.max(0, Math.min(text.length(), offset));
        int index = target;
        while (index > 0 && text.charAt(index - 1) != '\n' && text.charAt(index - 1) != '\r') index--;
        return index;
    }

    public static int lineEnd(String text, int offset) {
        int target = Math.max(0, Math.min(text.length(), offset));
        int index = target;
        while (index < text.length() && text.charAt(index) != '\n' && text.charAt(index) != '\r') index++;
        return index;
    }

    public static int nextLineStart(String text, int currentLineEnd) {
        if (currentLineEnd < 0 || currentLineEnd >= text.length()) return -1;
        int next = currentLineEnd;
        if (text.charAt(next) == '\r' && next + 1 < text.length()
                && text.charAt(next + 1) == '\n') next += 2;
        else next++;
        return next <= text.length() ? next : -1;
    }

    public static int lineCount(String text) {
        if (text == null || text.isEmpty()) return 1;
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\r') {
                lines++;
                if (i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
            } else if (ch == '\n') {
                lines++;
            }
        }
        return lines;
    }

    public static int lineNumber(String text, int offset) {
        int target = Math.max(0, Math.min(text.length(), offset));
        int lines = 0;
        for (int i = 0; i < target; i++) {
            char ch = text.charAt(i);
            if (ch == '\r') {
                lines++;
                if (i + 1 < target && text.charAt(i + 1) == '\n') i++;
            } else if (ch == '\n') {
                lines++;
            }
        }
        return lines;
    }

    public static int lineStartByNumber(String text, int lineNumber) {
        int wanted = Math.max(0, lineNumber);
        int current = 0;
        int offset = 0;
        while (offset < text.length() && current < wanted) {
            char ch = text.charAt(offset++);
            if (ch == '\r') {
                if (offset < text.length() && text.charAt(offset) == '\n') offset++;
                current++;
            } else if (ch == '\n') {
                current++;
            }
        }
        return offset;
    }

    private static final int DEFAULT_TABSTOP = 8;

    /** Returns the Vim display-cell column, not a UTF-16 or grapheme count. */
    public static int column(String text, int offset) {
        int start = lineStart(text, offset);
        int cursor = snapToBoundary(text, Math.max(start, offset));
        int column = 0;
        int position = start;
        while (position < cursor) {
            int next = nextBoundary(text, position);
            if (next <= position || next > cursor || isLineTerminatorAt(text, position)) break;
            column += graphemeCellWidth(text, position, next, column);
            position = next;
        }
        return column;
    }

    /**
     * Resolves a zero-based display-cell column to a grapheme boundary.
     * A target inside a tab or wide grapheme resolves to that grapheme's start.
     */
    public static int offsetAtColumn(String text, int line, int zeroBasedColumn) {
        int start = lineStartByNumber(text, line);
        int end = lineEnd(text, start);
        int wanted = Math.max(0, zeroBasedColumn);
        int position = start;
        int column = 0;
        while (position < end) {
            if (column >= wanted) return position;
            int next = nextBoundary(text, position);
            if (next <= position || next > end) break;
            int width = graphemeCellWidth(text, position, next, column);
            if (wanted < column + width) return position;
            column += width;
            position = next;
        }
        if (position >= end && end > start) return previousBoundary(text, end);
        return start == end ? start : previousBoundary(text, end);
    }

    private static int graphemeCellWidth(String text, int start, int end, int column) {
        int first = text.codePointAt(start);
        if (first == '\t') {
            return DEFAULT_TABSTOP - (column % DEFAULT_TABSTOP);
        }
        boolean visible = false;
        boolean wide = false;
        for (int offset = start; offset < end;) {
            int cp = text.codePointAt(offset);
            if (isWideDisplayCodePoint(cp)
                    || cp == 0xFE0F || cp == 0x20E3
                    || isRegionalIndicator(cp)) wide = true;
            int type = Character.getType(cp);
            if (cp != 0x200D && !isExtend(cp) && !isSpacingMark(cp)
                    && type != Character.FORMAT && type != Character.CONTROL) {
                visible = true;
            }
            offset += Character.charCount(cp);
        }
        if (wide) return 2;
        return visible ? 1 : 0;
    }

    private static boolean isWideDisplayCodePoint(int cp) {
        return (cp >= 0x1100 && cp <= 0x115F)
                || cp == 0x2329 || cp == 0x232A
                || (cp >= 0x2E80 && cp <= 0xA4CF)
                || (cp >= 0xAC00 && cp <= 0xD7A3)
                || (cp >= 0xF900 && cp <= 0xFAFF)
                || (cp >= 0xFE10 && cp <= 0xFE19)
                || (cp >= 0xFE30 && cp <= 0xFE6F)
                || (cp >= 0xFF00 && cp <= 0xFF60)
                || (cp >= 0xFFE0 && cp <= 0xFFE6)
                || (cp >= 0x1F000 && cp <= 0x1FAFF)
                || (cp >= 0x20000 && cp <= 0x3FFFD);
    }

    private static int firstBlankLineBetween(
            String text, int firstLine, int targetLine) {
        for (int line = firstLine + 1; line < targetLine; line++) {
            int start = lineStartByNumber(text, line);
            if (isBlankLine(text, start)) return start;
        }
        return -1;
    }

    private static int firstNonBlankOffset(String text, int start, int end) {
        int position = Math.max(0, Math.min(text.length(), start));
        int limit = Math.max(position, Math.min(text.length(), end));
        while (position < limit) {
            int codePoint = text.codePointAt(position);
            if (!isVimWhitespace(codePoint)) return position;
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return position;
    }

    private static int firstNonBlank(String text, int start, int end) {
        int position = Math.max(0, Math.min(text.length(), start));
        int limit = Math.max(position, Math.min(text.length(), end));
        while (position < limit) {
            int codePoint = text.codePointAt(position);
            if (!isVimWhitespace(codePoint)) return position;
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return position;
    }

    private static int lastGraphemeStart(String text, int lineStart, int lineEnd) {
        if (lineEnd <= lineStart) return lineStart;
        return previousBoundary(text, lineEnd);
    }

    private static Move supported(int target, int goal, boolean inclusive, boolean linewise) {
        return new Move(true, true, target, goal, inclusive, linewise);
    }

    private static Move unsupported(int target, int goal) {
        return new Move(false, false, target, goal, false, false);
    }

    private static boolean isVimWhitespace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint);
    }

    private static boolean isEmptyLogicalLineAt(String text, int offset) {
        return offset >= 0 && offset <= text.length()
                && lineStart(text, offset) == offset
                && lineEnd(text, offset) == offset;
    }

    /**
     * Small words distinguish keyword runs from punctuation runs. WORDs use
     * one class for every non-whitespace grapheme. Empty logical lines are
     * represented as zero-width word positions, matching Vim's word rules.
     */
    public static int wordClassAt(String text, int offset, boolean bigWord) {
        if (text == null || offset < 0 || offset > text.length()) return 0;
        if (isEmptyLogicalLineAt(text, offset)) return 3;
        if (offset == text.length()) return 0;
        int boundary = snapToBoundary(text, offset);
        if (boundary >= text.length()) return 0;
        int codePoint = text.codePointAt(boundary);
        if (isVimWhitespace(codePoint)) return 0;
        if (bigWord) return 1;
        if (isEmojiGrapheme(text, boundary)) return 0x40000;
        return smallWordClass(codePoint);
    }

    public static boolean isWhitespaceAt(String text, int offset) {
        return text != null && offset >= 0 && offset < text.length()
                && isVimWhitespace(text.codePointAt(offset));
    }

    /**
     * Mirrors Vim's utf_class() groupings for the ranges that change word
     * boundaries. ASCII uses the current default iskeyword subset; most other
     * Unicode characters share the general word class.
     */
    private static int smallWordClass(int codePoint) {
        if (codePoint <= 0xFF) {
            return Character.isLetterOrDigit(codePoint) || codePoint == '_' ? 1 : 2;
        }
        if (codePoint >= 0x2070 && codePoint <= 0x207F) return 0x2070;
        if (codePoint >= 0x2080 && codePoint <= 0x2094) return 0x2080;
        if (codePoint >= 0x2800 && codePoint <= 0x28FF) return 0x2800;
        if (codePoint >= 0x3040 && codePoint <= 0x309F) return 0x3040;
        if (codePoint >= 0x30A0 && codePoint <= 0x30FF) return 0x30A0;
        if ((codePoint >= 0x3300 && codePoint <= 0x9FFF)
                || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                || (codePoint >= 0x20000 && codePoint <= 0x2FA1F)) return 0x4E00;
        if (codePoint >= 0xAC00 && codePoint <= 0xD7A3) return 0xAC00;

        int type = Character.getType(codePoint);
        if (isUnicodePunctuationOrSymbol(type, codePoint)) return 2;
        return 1;
    }

    private static boolean isUnicodePunctuationOrSymbol(int type, int codePoint) {
        if (type >= Character.DASH_PUNCTUATION
                && type <= Character.OTHER_PUNCTUATION) return true;
        if (type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION) return true;
        if (type >= Character.MATH_SYMBOL && type <= Character.OTHER_SYMBOL) return true;
        if (type == Character.FORMAT) return true;
        return (codePoint >= 0x037E && codePoint <= 0x037E)
                || codePoint == 0x0387
                || (codePoint >= 0x055A && codePoint <= 0x055F)
                || codePoint == 0x0589
                || (codePoint >= 0x05BE && codePoint <= 0x05C3)
                || (codePoint >= 0x05F3 && codePoint <= 0x05F4)
                || codePoint == 0x060C || codePoint == 0x061B || codePoint == 0x061F
                || (codePoint >= 0x066A && codePoint <= 0x066D)
                || codePoint == 0x06D4
                || (codePoint >= 0x0700 && codePoint <= 0x070D)
                || (codePoint >= 0x0964 && codePoint <= 0x0965)
                || codePoint == 0x0970 || codePoint == 0x0DF4
                || codePoint == 0x0E4F || (codePoint >= 0x0E5A && codePoint <= 0x0E5B)
                || (codePoint >= 0x0F04 && codePoint <= 0x0F12)
                || (codePoint >= 0x0F3A && codePoint <= 0x0F3D)
                || codePoint == 0x0F85
                || (codePoint >= 0x104A && codePoint <= 0x104F)
                || codePoint == 0x10FB
                || (codePoint >= 0x1361 && codePoint <= 0x1368)
                || (codePoint >= 0x166D && codePoint <= 0x166E)
                || (codePoint >= 0x169B && codePoint <= 0x169C)
                || (codePoint >= 0x16EB && codePoint <= 0x16ED)
                || (codePoint >= 0x1735 && codePoint <= 0x1736)
                || (codePoint >= 0x17D4 && codePoint <= 0x17DC)
                || (codePoint >= 0x1800 && codePoint <= 0x180A)
                || (codePoint >= 0x200C && codePoint <= 0x2027)
                || (codePoint >= 0x202A && codePoint <= 0x202E)
                || (codePoint >= 0x2030 && codePoint <= 0x205E)
                || (codePoint >= 0x2060 && codePoint <= 0x206F)
                || (codePoint >= 0x20A0 && codePoint <= 0x27FF)
                || (codePoint >= 0x2900 && codePoint <= 0x2998)
                || (codePoint >= 0x29D8 && codePoint <= 0x29DB)
                || (codePoint >= 0x29FC && codePoint <= 0x29FD)
                || (codePoint >= 0x2E00 && codePoint <= 0x2E7F)
                || codePoint == 0x3001
                || (codePoint >= 0x3002 && codePoint <= 0x3020)
                || codePoint == 0x3030 || codePoint == 0x303D
                || (codePoint >= 0xFD3E && codePoint <= 0xFD3F)
                || (codePoint >= 0xFE30 && codePoint <= 0xFE6B)
                || (codePoint >= 0xFF00 && codePoint <= 0xFF0F)
                || (codePoint >= 0xFF1A && codePoint <= 0xFF20)
                || (codePoint >= 0xFF3B && codePoint <= 0xFF40)
                || (codePoint >= 0xFF5B && codePoint <= 0xFF65)
                || (codePoint >= 0x1D000 && codePoint <= 0x1D24F)
                || (codePoint >= 0x1D400 && codePoint <= 0x1D7FF);
    }

    private static boolean isEmojiGrapheme(String text, int start) {
        int end = nextBoundary(text, start);
        boolean variationEmoji = false;
        for (int offset = start; offset < end;) {
            int codePoint = text.codePointAt(offset);
            if (codePoint == 0xFE0F || codePoint == 0x20E3) variationEmoji = true;
            if (isRegionalIndicator(codePoint)
                    || (codePoint >= 0x1F000 && codePoint <= 0x1FAFF)
                    || isExtendedPictographic(codePoint)) return true;
            offset += Character.charCount(codePoint);
        }
        return variationEmoji;
    }

    private static int wordRunStart(String text, int point, boolean bigWord) {
        int wordClass = wordClassAt(text, point, bigWord);
        if (wordClass == 0 || wordClass == 3) return point;
        int position = point;
        while (position > 0) {
            int previous = previousBoundary(text, position);
            if (wordClassAt(text, previous, bigWord) != wordClass) break;
            position = previous;
        }
        return position;
    }

    private static int wordRunEnd(String text, int point, boolean bigWord) {
        int wordClass = wordClassAt(text, point, bigWord);
        if (wordClass == 0 || wordClass == 3) return point;
        int position = point;
        while (true) {
            int next = nextBoundary(text, position);
            if (next <= position || wordClassAt(text, next, bigWord) != wordClass) break;
            position = next;
        }
        return position;
    }

    private static int wordRunEndBoundary(String text, int point, boolean bigWord) {
        int wordClass = wordClassAt(text, point, bigWord);
        if (wordClass == 3) {
            int next = nextLineStart(text, lineEnd(text, point));
            return next < 0 ? text.length() : next;
        }
        int end = wordRunEnd(text, point, bigWord);
        int next = nextBoundary(text, end);
        return next < 0 ? text.length() : next;
    }

    private static int nextWordStart(String text, int point, boolean bigWord) {
        int position = point;
        int currentClass = wordClassAt(text, position, bigWord);
        if (currentClass == 3) {
            int nextLine = nextLineStart(text, lineEnd(text, position));
            position = nextLine < 0 ? text.length() : nextLine;
        } else if (currentClass != 0) {
            position = wordRunEndBoundary(text, position, bigWord);
        }
        while (position <= text.length()) {
            int wordClass = wordClassAt(text, position, bigWord);
            if (wordClass != 0) return position;
            if (position >= text.length()) return text.length();
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return text.length();
    }

    private static int previousWordStart(String text, int point, boolean bigWord) {
        int position = point;
        int currentClass = wordClassAt(text, position, bigWord);
        if (currentClass == 3) {
            if (position == 0) return 0;
            position = previousBoundary(text, position);
        } else if (currentClass != 0) {
            int start = wordRunStart(text, position, bigWord);
            if (start < position) return start;
            if (start == 0) return 0;
            position = previousBoundary(text, start);
        } else {
            if (position == 0) return 0;
            position = previousBoundary(text, position);
        }
        while (position >= 0) {
            int wordClass = wordClassAt(text, position, bigWord);
            if (wordClass == 3) return position;
            if (wordClass != 0) return wordRunStart(text, position, bigWord);
            if (position == 0) return 0;
            position = previousBoundary(text, position);
        }
        return 0;
    }

    private static int previousWordEnd(String text, int point, boolean bigWord) {
        int position = point;
        int currentClass = wordClassAt(text, position, bigWord);
        if (currentClass != 0) {
            if (currentClass == 3) {
                if (position == 0) return 0;
                position = previousBoundary(text, position);
            } else {
                position = wordRunStart(text, position, bigWord);
                if (position == 0) return 0;
                position = previousBoundary(text, position);
            }
        } else if (position > 0) {
            position = previousBoundary(text, position);
        }
        while (position >= 0) {
            int wordClass = wordClassAt(text, position, bigWord);
            if (wordClass == 3) return position;
            if (wordClass != 0) return wordRunEnd(text, position, bigWord);
            if (position == 0) return 0;
            position = previousBoundary(text, position);
        }
        return 0;
    }

    private static int nextWordEnd(String text, int point, boolean bigWord) {
        int currentClass = wordClassAt(text, point, bigWord);
        if (currentClass != 0 && currentClass != 3) {
            int end = wordRunEnd(text, point, bigWord);
            if (point < end) return end;
        }
        int next = nextWordStart(text, point, bigWord);
        while (next < text.length() && wordClassAt(text, next, bigWord) == 3) {
            next = nextWordStart(text, next, bigWord);
        }
        if (next >= text.length()) return currentClass == 0 ? text.length() : point;
        return wordRunEnd(text, next, bigWord);
    }

    private static int wordStep(String text, int point, String motion) {
        boolean bigWord = motion.endsWith("W") || "W".equals(motion)
                || "E".equals(motion) || "B".equals(motion) || "gE".equals(motion);
        boolean backward = "b".equals(motion) || "B".equals(motion)
                || "ge".equals(motion) || "gE".equals(motion);
        boolean toEnd = "e".equals(motion) || "E".equals(motion)
                || "ge".equals(motion) || "gE".equals(motion);
        if (backward) {
            return toEnd ? previousWordEnd(text, point, bigWord)
                    : previousWordStart(text, point, bigWord);
        }
        if (!toEnd) return nextWordStart(text, point, bigWord);
        return nextWordEnd(text, point, bigWord);
    }

    private static int findOnLine(String text, int point, String target, boolean backwards) {
        int start = lineStart(text, point);
        int end = lineEnd(text, point);
        if (backwards) {
            if (point <= start) return -1;
            int position = previousBoundary(text, point);
            while (position >= start) {
                int next = nextBoundary(text, position);
                if (text.substring(position, next).equals(target)) return position;
                if (position == start) break;
                position = previousBoundary(text, position);
            }
        } else {
            int position = nextBoundary(text, point);
            while (position < end) {
                int next = nextBoundary(text, position);
                if (text.substring(position, next).equals(target)) return position;
                position = next;
            }
        }
        return -1;
    }

    private static int paragraphTarget(String text, int point, boolean backwards) {
        int currentLine = lineStart(text, point);
        if (backwards) {
            int candidate = previousLineStart(text, currentLine);
            while (candidate >= 0) {
                if (isSectionStart(text, candidate) || isParagraphMacro(text, candidate)) {
                    return firstNonBlank(text, candidate, lineEnd(text, candidate));
                }
                if (isBlankLine(text, candidate)) {
                    do {
                        candidate = previousLineStart(text, candidate);
                    } while (candidate >= 0 && isBlankLine(text, candidate));
                    if (candidate < 0) {
                        int firstLine = lineStartByNumber(text, 0);
                        return firstNonBlank(text, firstLine, lineEnd(text, firstLine));
                    }
                    while (true) {
                        int previous = previousLineStart(text, candidate);
                        if (previous < 0 || isParagraphBoundaryLine(text, previous)) break;
                        candidate = previous;
                    }
                    return firstNonBlank(text, candidate, lineEnd(text, candidate));
                }
                candidate = previousLineStart(text, candidate);
            }
            int firstLine = lineStartByNumber(text, 0);
            return firstNonBlank(text, firstLine, lineEnd(text, firstLine));
        }

        int candidate = nextLineStart(text, lineEnd(text, currentLine));
        while (candidate >= 0) {
            if (isSectionStart(text, candidate) || isParagraphMacro(text, candidate)) {
                return firstNonBlank(text, candidate, lineEnd(text, candidate));
            }
            if (isBlankLine(text, candidate)) {
                do {
                    candidate = nextLineStart(text, lineEnd(text, candidate));
                } while (candidate >= 0 && isBlankLine(text, candidate));
                if (candidate < 0) return text.length();
                return firstNonBlank(text, candidate, lineEnd(text, candidate));
            }
            candidate = nextLineStart(text, lineEnd(text, candidate));
        }
        return text.length();
    }

    private static int lastNonBlank(String text, int start, int end) {
        if (end <= start) return start;
        int position = previousBoundary(text, end);
        while (position >= start) {
            if (!isVimWhitespace(text.codePointAt(position))) return position;
            if (position == start) break;
            position = previousBoundary(text, position);
        }
        return start;
    }

    private static boolean isUnmatchedBlockMotion(String motion) {
        return "[(".equals(motion) || "[{".equals(motion)
                || "])".equals(motion) || "]}".equals(motion);
    }

    private static int unmatchedBlockTarget(String text, int point, String motion) {
        boolean backwards = motion.charAt(0) == '[';
        char opening = motion.charAt(1) == '(' || motion.charAt(1) == ')' ? '(' : '{';
        char closing = opening == '(' ? ')' : '}';
        int depth = 0;
        if (backwards && point <= 0) return -1;
        int position = backwards ? previousBoundary(text, point) : nextBoundary(text, point);

        while (position >= 0 && position < text.length()) {
            int codePoint = text.codePointAt(position);
            if (backwards) {
                if (codePoint == closing) {
                    depth++;
                } else if (codePoint == opening) {
                    if (depth == 0) return position;
                    depth--;
                }
                if (position == 0) break;
                int previous = previousBoundary(text, position);
                if (previous >= position) break;
                position = previous;
            } else {
                if (codePoint == opening) {
                    depth++;
                } else if (codePoint == closing) {
                    if (depth == 0) return position;
                    depth--;
                }
                int next = nextBoundary(text, position);
                if (next <= position) break;
                position = next;
            }
        }
        return -1;
    }

    private static int sectionTarget(String text, int point, String motion) {
        boolean forward = motion.charAt(0) == ']';
        char brace = ("[[".equals(motion) || "]]".equals(motion)) ? '{' : '}';
        int currentLine = lineStart(text, point);
        int candidate = forward
                ? nextLineStart(text, lineEnd(text, currentLine))
                : previousLineStart(text, currentLine);
        while (candidate >= 0) {
            int end = lineEnd(text, candidate);
            boolean sectionMotion = "[[".equals(motion) || "]]".equals(motion);
            if ((sectionMotion && isSectionStart(text, candidate))
                    || (candidate < end && text.charAt(candidate) == brace)) {
                return candidate;
            }
            candidate = forward
                    ? nextLineStart(text, end)
                    : previousLineStart(text, candidate);
        }
        return -1;
    }

    private static boolean isSectionStart(String text, int start) {
        int end = lineEnd(text, start);
        if (start < end && text.charAt(start) == '\f') return true;
        String line = text.substring(start, end);
        String[] macros = {".SH", ".NH", ".H", ".HU", ".nh", ".sh"};
        for (String macro : macros) {
            if (line.startsWith(macro)
                    && (line.length() == macro.length()
                        || Character.isWhitespace(line.charAt(macro.length())))) {
                return true;
            }
        }
        return false;
    }

    private static int previousLineStart(String text, int currentLineStart) {
        if (currentLineStart <= 0) return -1;
        int separator = currentLineStart - 1;
        if (text.charAt(separator) == '\n' && separator > 0
                && text.charAt(separator - 1) == '\r') {
            separator--;
        }
        return lineStart(text, separator);
    }

    private static boolean isBlankLine(String text, int lineStart) {
        return lineEnd(text, lineStart) == lineStart;
    }

    private static boolean isParagraphMacro(String text, int lineStart) {
        int end = lineEnd(text, lineStart);
        if (lineStart >= end || text.charAt(lineStart) != '.') return false;
        String line = text.substring(lineStart, end);
        String[] macros = {
            ".IP", ".LP", ".PP", ".QP", ".TP", ".HP", ".LI",
            ".Pp", ".Lp", ".It", ".pp", ".lp", ".ip", ".bp"
        };
        for (String macro : macros) {
            if (line.startsWith(macro)
                    && (line.length() == macro.length()
                        || Character.isWhitespace(line.charAt(macro.length())))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isParagraphBoundaryLine(String text, int lineStart) {
        return isBlankLine(text, lineStart)
                || isSectionStart(text, lineStart)
                || isParagraphMacro(text, lineStart);
    }

    public static boolean isParagraphBoundaryAt(
            String text, int lineStart, boolean whitespaceOnlyIsBlank) {
        if (text == null || lineStart < 0 || lineStart > text.length()
                || SoulKeysVimMotion.lineStart(text, lineStart) != lineStart) return false;
        int end = lineEnd(text, lineStart);
        if (end == lineStart) return true;
        if (whitespaceOnlyIsBlank) {
            boolean whitespace = true;
            for (int offset = lineStart; offset < end;) {
                int codePoint = text.codePointAt(offset);
                if (!isVimWhitespace(codePoint)) {
                    whitespace = false;
                    break;
                }
                offset += Character.charCount(codePoint);
            }
            if (whitespace) return true;
        }
        return isSectionStart(text, lineStart) || isParagraphMacro(text, lineStart);
    }

    public static boolean isSectionBoundaryAt(String text, int lineStart) {
        return text != null && lineStart >= 0 && lineStart <= text.length()
                && SoulKeysVimMotion.lineStart(text, lineStart) == lineStart
                && isSectionStart(text, lineStart);
    }

    public static Range sentenceRange(
            String text, int cursor, int count, boolean around) {
        if (text == null || cursor < 0 || cursor > text.length()) return null;
        ArrayList<Integer> starts = sentenceStarts(text);
        if (starts.isEmpty()) return null;
        int point = snapToBoundary(text, cursor);
        int index = -1;
        for (int i = 0; i < starts.size(); i++) {
            if (starts.get(i) <= point) index = i;
            else break;
        }
        if (index < 0) index = 0;
        int last = Math.min(starts.size() - 1, index + Math.max(1, count) - 1);
        int start = starts.get(index);
        int nextStart = last + 1 < starts.size()
                ? starts.get(last + 1) : text.length();
        int end = trimSentenceEnd(text, nextStart, start);
        if (around) {
            if (nextStart > end) {
                end = nextStart;
            } else if (index > 0) {
                int previousEnd = sentenceEndBefore(text, start);
                if (previousEnd < start) start = previousEnd;
            }
            if (end == text.length() && start == end && !text.isEmpty()) {
                start = previousBoundary(text, end);
            }
        }
        return createRange(start, Math.max(start, end), RangeKind.CHARACTERWISE);
    }

    private static int trimSentenceEnd(String text, int end, int floor) {
        int position = Math.min(text.length(), Math.max(floor, end));
        while (position > floor) {
            int previous = previousBoundary(text, position);
            if (previous < floor || !isVimWhitespace(text.codePointAt(previous))) break;
            position = previous;
        }
        return position;
    }

    private static int sentenceEndBefore(String text, int start) {
        int position = start;
        while (position > 0) {
            int previous = previousBoundary(text, position);
            if (!isVimWhitespace(text.codePointAt(previous))) return position;
            position = previous;
        }
        return 0;
    }

    private static boolean isSentenceCloser(int codePoint) {
        return codePoint == ')' || codePoint == ']'
                || codePoint == '\'' || codePoint == '"';
    }

    private static int skipSentenceWhitespace(String text, int offset) {
        int position = offset;
        while (position < text.length()) {
            int codePoint = text.codePointAt(position);
            if (!isVimWhitespace(codePoint)) break;
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        while (position < text.length() && isEmptyLogicalLineAt(text, position)) {
            int next = nextLineStart(text, position);
            if (next < 0 || next == position) break;
            position = next;
            while (position < text.length()
                    && isVimWhitespace(text.codePointAt(position))
                    && !isEmptyLogicalLineAt(text, position)) {
                int nextWhitespace = nextBoundary(text, position);
                if (nextWhitespace <= position) break;
                position = nextWhitespace;
            }
        }
        return position;
    }

    private static ArrayList<Integer> sentenceStarts(String text) {
        ArrayList<Integer> starts = new ArrayList<Integer>();
        if (text.isEmpty()) {
            starts.add(0);
            return starts;
        }
        int firstLineEnd = lineEnd(text, 0);
        starts.add(firstNonBlank(text, 0, firstLineEnd));
        for (int position = 0; position < text.length();) {
            int line = lineStart(text, position);
            if (position == line && isEmptyLogicalLineAt(text, line)) {
                int nextLine = nextLineStart(text, lineEnd(text, line));
                if (nextLine >= 0) {
                    while (nextLine >= 0 && isEmptyLogicalLineAt(text, nextLine)) {
                        nextLine = nextLineStart(text, lineEnd(text, nextLine));
                    }
                    if (nextLine >= 0) {
                        int paragraphStart = firstNonBlank(
                                text, nextLine, lineEnd(text, nextLine));
                        if (paragraphStart < text.length() && !starts.contains(paragraphStart)) {
                            starts.add(paragraphStart);
                        }
                    }
                }
            }
            if (position == line && line > 0
                    && (isSectionStart(text, line) || isParagraphMacro(text, line))) {
                int boundaryStart = firstNonBlank(text, line, lineEnd(text, line));
                if (boundaryStart < text.length() && !starts.contains(boundaryStart)) {
                    starts.add(boundaryStart);
                }
            }
            int codePoint = text.codePointAt(position);
            if (codePoint == '.' || codePoint == '!' || codePoint == '?') {
                int after = nextBoundary(text, position);
                while (after < text.length()
                        && isSentenceCloser(text.codePointAt(after))) {
                    int nextCloser = nextBoundary(text, after);
                    if (nextCloser <= after) break;
                    after = nextCloser;
                }
                boolean boundary = after >= text.length()
                        || isLineTerminatorAt(text, after)
                        || (after < text.length()
                            && isVimWhitespace(text.codePointAt(after)));
                if (boundary) {
                    int nextStart = skipSentenceWhitespace(text, after);
                    if (nextStart < text.length() && !starts.contains(nextStart)) {
                        starts.add(nextStart);
                    }
                }
            }
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return starts;
    }

    private static int sentenceTarget(String text, int point, boolean backwards) {
        ArrayList<Integer> starts = sentenceStarts(text);
        if (backwards) {
            int current = -1;
            for (int i = 0; i < starts.size(); i++) {
                if (starts.get(i) <= point) current = i;
                else break;
            }
            if (current <= 0) return starts.isEmpty() ? 0 : starts.get(0);
            return starts.get(current - 1);
        }
        for (int start : starts) {
            if (start > point) return start;
        }
        return point;
    }

    private static int matchingDelimiter(String text, int point) {
        if (text.isEmpty() || point < 0 || point >= text.length()) return -1;
        int lineEnd = lineEnd(text, point);
        int offset = snapToBoundary(text, Math.max(0, point));
        while (offset < lineEnd
                && (!isOpen(text.codePointAt(offset))
                    && !isClose(text.codePointAt(offset))
                    || isEscapedDelimiter(text, offset)
                    || isInsideQuoteOnLine(text, offset))) {
            int next = nextBoundary(text, offset);
            if (next <= offset) return -1;
            offset = next;
        }
        if (offset >= lineEnd) return -1;
        int cp = text.codePointAt(offset);
        int direction = isOpen(cp) ? 1 : -1;
        int depth = 0;
        int cursor = offset;
        while (cursor >= 0 && cursor < text.length()) {
            int current = text.codePointAt(cursor);
            if (!isEscapedDelimiter(text, cursor)
                    && !isInsideQuoteOnLine(text, cursor)) {
                if (direction > 0) {
                    if (current == cp) depth++;
                    else if (current == matchingClose(cp)) {
                        depth--;
                        if (depth == 0) return cursor;
                    }
                } else {
                    if (current == cp) depth++;
                    else if (current == matchingOpen(cp)) {
                        depth--;
                        if (depth == 0) return cursor;
                    }
                }
            }
            cursor = direction > 0
                    ? nextBoundary(text, cursor) : previousBoundary(text, cursor);
        }
        return -1;
    }

    private static boolean isInsideQuoteOnLine(String text, int offset) {
        int start = lineStart(text, offset);
        char quote = 0;
        for (int position = start; position < offset;) {
            int codePoint = text.codePointAt(position);
            if (quote == 0) {
                if (codePoint == '"' || codePoint == '\'') quote = (char) codePoint;
            } else if (codePoint == quote && !isEscapedDelimiter(text, position)) {
                quote = 0;
            }
            int next = nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return quote != 0;
    }

    private static boolean isEscapedDelimiter(String text, int offset) {
        int slashes = 0;
        for (int i = offset - 1; i >= 0 && text.charAt(i) == '\\'; i--) slashes++;
        return (slashes & 1) != 0;
    }

    private static int matchingClose(int cp) {
        if (cp == '(') return ')';
        if (cp == '[') return ']';
        if (cp == '{') return '}';
        return -1;
    }

    private static int matchingOpen(int cp) {
        if (cp == ')') return '(';
        if (cp == ']') return '[';
        if (cp == '}') return '{';
        return -1;
    }

    private static boolean isOpen(int cp) {
        return cp == '(' || cp == '[' || cp == '{';
    }

    private static boolean isClose(int cp) {
        return cp == ')' || cp == ']' || cp == '}';
    }

    private static boolean isLineTerminatorAt(String text, int offset) {
        return offset >= 0 && offset < text.length()
                && (text.charAt(offset) == '\n' || text.charAt(offset) == '\r');
    }

    private static boolean isWordMotion(String motion) {
        return oneOf(motion, "w", "W", "e", "E", "b", "B", "ge", "gE");
    }

    private static boolean oneOf(String value, String... choices) {
        for (String choice : choices) if (choice.equals(value)) return true;
        return false;
    }

    private static boolean oneOf(int value, int... choices) {
        for (int choice : choices) if (choice == value) return true;
        return false;
    }

    private static boolean shouldBreak(String text, int previousOffset, int previous,
            int currentOffset, int current, int regionalRun) {
        if (previous == 0x000D && current == 0x000A) return false;
        if (isGraphemeControl(previous) || isGraphemeControl(current)) return true;
        if (hangulNoBreak(previous, current)) return false;
        if (indicConjunctNoBreak(text, previousOffset, current)) return false;
        if (isExtend(current) || current == 0x200D || isSpacingMark(current)) return false;
        if (isPrepend(previous)) return false;
        if (previous == 0x200D && isExtendedPictographic(current)) {
            int look = previousOffset;
            if (look > 0) {
                look -= Character.charCount(text.codePointBefore(look));
                while (look >= 0 && isExtend(text.codePointAt(look))) {
                    if (look == 0) break;
                    look -= Character.charCount(text.codePointBefore(look));
                }
                if (look >= 0 && isExtendedPictographic(text.codePointAt(look))) return false;
            }
        }
        if (isRegionalIndicator(previous) && isRegionalIndicator(current)) {
            return regionalRun % 2 == 0;
        }
        return true;
    }

    private static boolean indicConjunctNoBreak(
            String text, int previousOffset, int current) {
        if (!isIndicConsonant(current)) return false;
        int position = previousOffset;
        boolean sawLinker = false;
        while (position >= 0) {
            int codePoint = text.codePointAt(position);
            if (isIndicLinker(codePoint)) {
                sawLinker = true;
            } else if (codePoint != 0x200D
                    && !isExtend(codePoint) && !isSpacingMark(codePoint)) {
                return sawLinker && isIndicConsonant(codePoint);
            }
            if (position == 0) return false;
            position -= Character.charCount(text.codePointBefore(position));
        }
        return false;
    }

    private static boolean isIndicConsonant(int codePoint) {
        if (!Character.isLetter(codePoint)) return false;
        String script = Character.UnicodeScript.of(codePoint).name();
        switch (script) {
            case "BENGALI":
            case "DEVANAGARI":
            case "GUJARATI":
            case "GURMUKHI":
            case "KANNADA":
            case "MALAYALAM":
            case "ORIYA":
            case "SINHALA":
            case "TAMIL":
            case "TELUGU":
            case "MYANMAR":
            case "KHMER":
            case "BALINESE":
            case "JAVANESE":
            case "SUNDANESE":
            case "BRAHMI":
            case "KAITHI":
            case "CHAKMA":
            case "SHARADA":
            case "TAKRI":
            case "TIRHUTA":
            case "SIDDHAM":
            case "MODI":
            case "AHOM":
            case "DOGRA":
            case "NANDINAGARI":
            case "MASARAM_GONDI":
            case "GUNJALA_GONDI":
            case "SOYOMBO":
            case "ZANABAZAR_SQUARE":
            case "MEETEI_MAYEK":
            case "TAI_THAM":
            case "NEW_TAI_LUE":
            case "TAI_LE":
                return true;
            default:
                return false;
        }
    }

    private static boolean isIndicLinker(int codePoint) {
        switch (codePoint) {
            case 0x094D: case 0x09CD: case 0x0A4D: case 0x0ACD:
            case 0x0B4D: case 0x0BCD: case 0x0C4D: case 0x0CCD:
            case 0x0D4D: case 0x0DCA: case 0x1039: case 0x103A:
            case 0x17D2: case 0x1A60: case 0x1B44: case 0x1BAA:
            case 0x1BAB: case 0x1BF2: case 0x1BF3: case 0x2D7F:
            case 0xA806: case 0xA8C4: case 0xA953: case 0xA9C0:
            case 0xAAF6: case 0xABED: case 0x10A3F: case 0x11046:
            case 0x11070: case 0x1107F: case 0x110B9: case 0x11133:
            case 0x11134: case 0x111C0: case 0x11235: case 0x112EA:
            case 0x1134D: case 0x11442: case 0x114C2: case 0x115BF:
            case 0x1163F: case 0x116B6: case 0x1172B: case 0x11839:
            case 0x1193D: case 0x1193E: case 0x119E0: case 0x11A34:
            case 0x11A47: case 0x11A99: case 0x11C3F: case 0x11D44:
            case 0x11D45: case 0x11D97: case 0x11F41: case 0x11F42:
                return true;
            default:
                return false;
        }
    }

    private static boolean isGraphemeControl(int cp) {
        if (cp == 0x200D || isExtend(cp) || isSpacingMark(cp) || isPrepend(cp)) return false;
        int type = Character.getType(cp);
        return cp == 0x000D || cp == 0x000A
                || type == Character.CONTROL
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }

    private static boolean isExtend(int cp) {
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || cp == 0x200C
                || (cp >= 0xFE00 && cp <= 0xFE0F)
                || (cp >= 0xE0100 && cp <= 0xE01EF)
                || (cp >= 0x1F3FB && cp <= 0x1F3FF)
                || (cp >= 0xE0020 && cp <= 0xE007F)
                || cp == 0x20E3;
    }

    private static boolean isSpacingMark(int cp) {
        return Character.getType(cp) == Character.COMBINING_SPACING_MARK;
    }

    private static boolean isPrepend(int cp) {
        return (cp >= 0x0600 && cp <= 0x0605) || cp == 0x06DD || cp == 0x070F
                || cp == 0x08E2 || cp == 0x110BD || cp == 0x110CD
                || (cp >= 0x111C2 && cp <= 0x111C3)
                || (cp >= 0x11A3A && cp <= 0x11A3E)
                || (cp >= 0x11A84 && cp <= 0x11A89);
    }

    private static boolean isRegionalIndicator(int cp) {
        return cp >= 0x1F1E6 && cp <= 0x1F1FF;
    }

    private static boolean isExtendedPictographic(int cp) {
        return (cp >= 0x1F000 && cp <= 0x1FAFF)
                || (cp >= 0x2300 && cp <= 0x23FF)
                || (cp >= 0x2600 && cp <= 0x27BF)
                || cp == 0x203C || cp == 0x2049 || cp == 0x2122 || cp == 0x2139;
    }

    private static boolean hangulNoBreak(int left, int right) {
        int leftType = hangulType(left);
        int rightType = hangulType(right);
        return (leftType == 1 && oneOf(rightType, 1, 2, 4, 5))
                || (oneOf(leftType, 2, 4) && oneOf(rightType, 2, 3))
                || (oneOf(leftType, 3, 5) && rightType == 3);
    }

    private static int hangulType(int cp) {
        if ((cp >= 0x1100 && cp <= 0x115F) || (cp >= 0xA960 && cp <= 0xA97C)) return 1;
        if ((cp >= 0x1160 && cp <= 0x11A7) || (cp >= 0xD7B0 && cp <= 0xD7C6)) return 2;
        if ((cp >= 0x11A8 && cp <= 0x11FF) || (cp >= 0xD7CB && cp <= 0xD7FB)) return 3;
        if (cp >= 0xAC00 && cp <= 0xD7A3) return ((cp - 0xAC00) % 28 == 0) ? 4 : 5;
        return 0;
    }

    private static int binarySearch(int[] values, int wanted) {
        int low = 0;
        int high = values.length - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (values[mid] < wanted) low = mid + 1;
            else if (values[mid] > wanted) high = mid - 1;
            else return mid;
        }
        return -low - 1;
    }
}
