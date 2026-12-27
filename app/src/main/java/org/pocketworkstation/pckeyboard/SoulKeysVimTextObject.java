package org.pocketworkstation.pckeyboard;

/** Resolves Vim inner/around text objects to explicit UTF-16 edit ranges. */
public final class SoulKeysVimTextObject {
    public static final class Selection {
        public final boolean supported;
        public final boolean found;
        public final SoulKeysVimMotion.Range range;

        private Selection(boolean supported, boolean found, SoulKeysVimMotion.Range range) {
            this.supported = supported;
            this.found = found;
            this.range = range;
        }
    }

    private static final class Pair {
        final int open;
        final int close;

        Pair(int open, int close) {
            this.open = open;
            this.close = close;
        }
    }

    private SoulKeysVimTextObject() {
    }

    public static Selection select(String text, int cursor, String object, int count) {
        if (text == null || object == null || object.length() < 2
                || cursor < 0 || cursor > text.length()) {
            return unsupported();
        }
        int point = SoulKeysVimMotion.snapToBoundary(text, cursor);
        boolean around = object.charAt(0) == 'a';
        char kind = object.charAt(1);
        int repetitions = Math.max(1, Math.min(9999, count));

        if (kind == 'w' || kind == 'W') {
            return selectWord(text, point, kind == 'W', around, repetitions);
        }
        if (kind == 'p') return selectParagraph(text, point, around, repetitions);
        if (kind == '"' || kind == '\'' || kind == 96) {
            return selectQuote(text, point, kind, around, repetitions);
        }

        char open = opening(kind);
        char close = closing(kind);
        if (open != 0 && close != 0) {
            return selectDelimited(text, point, open, close, around, repetitions);
        }
        return unsupported();
    }

    private static Selection selectWord(String text, int cursor,
            boolean bigWord, boolean around, int count) {
        int[] bounds = SoulKeysVimMotion.graphemeBoundaries(text);
        if (bounds.length < 2) return notFound();
        int index = boundaryIndex(bounds, cursor);
        if (index >= bounds.length - 1) index = bounds.length - 2;
        if (index < 0) return notFound();

        int startIndex = index;
        int endIndex = index + 1;
        if (!isWordCluster(text, bounds[index], bigWord)) return notFound();
        while (startIndex > 0
                && isWordCluster(text, bounds[startIndex - 1], bigWord)) startIndex--;
        while (endIndex < bounds.length - 1
                && isWordCluster(text, bounds[endIndex], bigWord)) endIndex++;

        for (int i = 1; i < count; i++) {
            int next = endIndex;
            while (next < bounds.length - 1
                    && !isWordCluster(text, bounds[next], bigWord)) next++;
            if (next >= bounds.length - 1) break;
            endIndex = next + 1;
            while (endIndex < bounds.length - 1
                    && isWordCluster(text, bounds[endIndex], bigWord)) endIndex++;
        }

        int start = bounds[startIndex];
        int end = bounds[endIndex];
        if (around) {
            int trailing = endIndex;
            while (trailing < bounds.length - 1
                    && isWhitespaceCluster(text, bounds[trailing])) trailing++;
            if (trailing > endIndex) {
                end = bounds[trailing];
            } else {
                int leading = startIndex;
                while (leading > 0
                        && isWhitespaceCluster(text, bounds[leading - 1])) leading--;
                start = bounds[leading];
            }
        }
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectQuote(String text, int cursor,
            char quote, boolean around, int count) {
        int lineStart = SoulKeysVimMotion.lineStart(text, cursor);
        int lineEnd = SoulKeysVimMotion.lineEnd(text, cursor);
        Pair best = null;
        int open = -1;
        int position = lineStart;
        while (position < lineEnd) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            if (text.charAt(position) == quote && !isEscaped(text, position)) {
                if (open < 0) {
                    open = position;
                } else {
                    Pair candidate = new Pair(open, position);
                    if (cursor >= candidate.open && cursor <= candidate.close
                            && (best == null || candidate.close - candidate.open
                                    < best.close - best.open)) {
                        best = candidate;
                    }
                    open = -1;
                }
            }
            position = next;
        }
        if (best == null) return notFound();
        int start = around ? best.open : SoulKeysVimMotion.nextBoundary(text, best.open);
        int end = around ? SoulKeysVimMotion.nextBoundary(text, best.close) : best.close;
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectDelimited(String text, int cursor,
            char open, char close, boolean around, int count) {
        Pair best = null;
        int position = 0;
        while (position < text.length()) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            if (text.charAt(position) == open) {
                int depth = 1;
                int scan = next;
                while (scan < text.length()) {
                    int scanNext = SoulKeysVimMotion.nextBoundary(text, scan);
                    if (text.charAt(scan) == open) depth++;
                    else if (text.charAt(scan) == close) {
                        depth--;
                        if (depth == 0) {
                            if (cursor >= position && cursor <= scan
                                    && (best == null || position > best.open)) {
                                best = new Pair(position, scan);
                            }
                            break;
                        }
                    }
                    if (scanNext <= scan) break;
                    scan = scanNext;
                }
            }
            position = next;
        }
        if (best == null) return notFound();
        int start = around ? best.open : SoulKeysVimMotion.nextBoundary(text, best.open);
        int end = around ? SoulKeysVimMotion.nextBoundary(text, best.close) : best.close;
        return found(start, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
    }

    private static Selection selectParagraph(String text, int cursor,
            boolean around, int count) {
        if (text.isEmpty()) return notFound();
        int line = SoulKeysVimMotion.lineNumber(text, cursor);
        int total = SoulKeysVimMotion.lineCount(text);
        int startLine = line;
        int endLine = line;
        if (isBlankLine(text, line)) {
            int next = line;
            while (next < total - 1 && isBlankLine(text, next)) next++;
            if (isBlankLine(text, next)) {
                next = line;
                while (next > 0 && isBlankLine(text, next)) next--;
            }
            if (isBlankLine(text, next)) return notFound();
            startLine = next;
            endLine = next;
        }
        while (startLine > 0 && !isBlankLine(text, startLine - 1)) startLine--;
        while (endLine + 1 < total && !isBlankLine(text, endLine + 1)) endLine++;

        for (int i = 1; i < count; i++) {
            int candidate = endLine + 1;
            while (candidate < total && isBlankLine(text, candidate)) candidate++;
            if (candidate >= total) break;
            endLine = candidate;
            while (endLine + 1 < total && !isBlankLine(text, endLine + 1)) endLine++;
        }

        int start = SoulKeysVimMotion.lineStartByNumber(text, startLine);
        int lastStart = SoulKeysVimMotion.lineStartByNumber(text, endLine);
        int end = SoulKeysVimMotion.lineEnd(text, lastStart);
        if (around) {
            int nextStart = SoulKeysVimMotion.nextLineStart(text, end);
            if (nextStart >= 0 && isBlankLineAt(text, nextStart)) {
                int lineStart = nextStart;
                while (lineStart >= 0 && isBlankLineAt(text, lineStart)) {
                    int blankEnd = SoulKeysVimMotion.lineEnd(text, lineStart);
                    lineStart = SoulKeysVimMotion.nextLineStart(text, blankEnd);
                }
                if (lineStart >= 0) end = lineStart;
                else end = text.length();
            } else if (startLine > 0 && isBlankLine(text, startLine - 1)) {
                int previous = startLine - 1;
                while (previous > 0 && isBlankLine(text, previous - 1)) previous--;
                start = SoulKeysVimMotion.lineStartByNumber(text, previous);
            }
        }
        return found(start, end, SoulKeysVimMotion.RangeKind.LINEWISE);
    }

    private static boolean isWordCluster(String text, int offset, boolean bigWord) {
        if (offset < 0 || offset >= text.length()) return false;
        int codePoint = text.codePointAt(offset);
        if (bigWord) return !Character.isWhitespace(codePoint);
        int type = Character.getType(codePoint);
        return Character.isLetterOrDigit(codePoint) || codePoint == '_'
                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }

    private static boolean isWhitespaceCluster(String text, int offset) {
        return offset < text.length() && Character.isWhitespace(text.codePointAt(offset));
    }

    private static boolean isBlankLine(String text, int line) {
        int start = SoulKeysVimMotion.lineStartByNumber(text, line);
        int end = SoulKeysVimMotion.lineEnd(text, start);
        for (int i = start; i < end; i++) {
            if (!Character.isWhitespace(text.charAt(i))) return false;
        }
        return true;
    }

    private static boolean isBlankLineAt(String text, int start) {
        int end = SoulKeysVimMotion.lineEnd(text, start);
        for (int i = start; i < end; i++) {
            if (!Character.isWhitespace(text.charAt(i))) return false;
        }
        return true;
    }

    private static boolean isEscaped(String text, int position) {
        int backslashes = 0;
        for (int i = position - 1; i >= 0 && text.charAt(i) == '\\'; i--) backslashes++;
        return backslashes % 2 == 1;
    }

    private static int boundaryIndex(int[] boundaries, int offset) {
        for (int i = 0; i < boundaries.length; i++) {
            if (boundaries[i] == offset) return i;
            if (boundaries[i] > offset) return Math.max(0, i - 1);
        }
        return boundaries.length - 1;
    }

    private static char opening(char kind) {
        if (kind == '(' || kind == ')') return '(';
        if (kind == '[' || kind == ']') return '[';
        if (kind == '{' || kind == '}') return '{';
        return 0;
    }

    private static char closing(char kind) {
        if (kind == '(' || kind == ')') return ')';
        if (kind == '[' || kind == ']') return ']';
        if (kind == '{' || kind == '}') return '}';
        return 0;
    }

    private static Selection found(int start, int end, SoulKeysVimMotion.RangeKind kind) {
        if (start < 0 || end < start) return notFound();
        return new Selection(true, true, SoulKeysVimMotion.createRange(start, end, kind));
    }

    private static Selection notFound() {
        return new Selection(true, false, null);
    }

    private static Selection unsupported() {
        return new Selection(false, false, null);
    }
}
