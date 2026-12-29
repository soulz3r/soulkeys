package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Rectangular Vim Visual-block selection expressed as per-line grapheme ranges. */
public final class SoulKeysVimVisualBlock {
    public static final class Row {
        public final int line;
        public final int start;
        public final int end;

        private Row(int line, int start, int end) {
            this.line = line;
            this.start = start;
            this.end = end;
        }

        public boolean isEmpty() {
            return start >= end;
        }
    }

    public static final class Selection {
        public final int firstLine;
        public final int lastLine;
        public final int firstColumn;
        public final int lastColumn;

        private Selection(int firstLine, int lastLine, int firstColumn, int lastColumn) {
            this.firstLine = firstLine;
            this.lastLine = lastLine;
            this.firstColumn = firstColumn;
            this.lastColumn = lastColumn;
        }

        public int width() {
            return lastColumn - firstColumn + 1;
        }

        public int height() {
            return lastLine - firstLine + 1;
        }
    }

    private SoulKeysVimVisualBlock() {
    }

    public static Selection fromPoints(String text, int anchor, int active) {
        if (text == null || anchor < 0 || active < 0
                || anchor > text.length() || active > text.length()) return null;
        int firstLine = SoulKeysVimMotion.lineNumber(text, anchor);
        int lastLine = SoulKeysVimMotion.lineNumber(text, active);
        int firstColumn = SoulKeysVimMotion.column(text, anchor);
        int lastColumn = SoulKeysVimMotion.column(text, active);
        return new Selection(Math.min(firstLine, lastLine), Math.max(firstLine, lastLine),
                Math.min(firstColumn, lastColumn), Math.max(firstColumn, lastColumn));
    }

    public static List<Row> rows(String text, Selection selection) {
        if (text == null || selection == null) return Collections.emptyList();
        ArrayList<Row> rows = new ArrayList<Row>();
        for (int line = selection.firstLine; line <= selection.lastLine; line++) {
            int lineStart = SoulKeysVimMotion.lineStartByNumber(text, line);
            int lineEnd = SoulKeysVimMotion.lineEnd(text, lineStart);
            int lineWidth = SoulKeysVimMotion.column(text, lineEnd);
            if (selection.firstColumn >= lineWidth) {
                rows.add(new Row(line, lineEnd, lineEnd));
                continue;
            }
            int first = SoulKeysVimMotion.offsetAtColumn(text, line, selection.firstColumn);
            int actualLastColumn = Math.min(selection.lastColumn, lineWidth - 1);
            int last = SoulKeysVimMotion.offsetAtColumn(text, line, actualLastColumn);
            int end = SoulKeysVimMotion.nextBoundary(text, last);
            rows.add(new Row(line, Math.min(first, lineEnd), Math.min(end, lineEnd)));
        }
        return Collections.unmodifiableList(rows);
    }

    public static String extract(String text, Selection selection, boolean padShortRows) {
        List<Row> rows = rows(text, selection);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) result.append('\n');
            Row row = rows.get(i);
            String value = text.substring(row.start, row.end);
            result.append(value);
            if (padShortRows) {
                int width = SoulKeysVimMotion.graphemeCount(value);
                for (int j = width; j < selection.width(); j++) result.append(' ');
            }
        }
        return result.toString();
    }

    public static List<SoulKeysVimEditor.Edit> deletionEdits(String text,
            Selection selection) {
        ArrayList<SoulKeysVimEditor.Edit> edits = new ArrayList<SoulKeysVimEditor.Edit>();
        for (Row row : rows(text, selection)) {
            if (!row.isEmpty()) edits.add(new SoulKeysVimEditor.Edit(row.start, row.end, ""));
        }
        Collections.sort(edits, (left, right) -> Integer.compare(right.start, left.start));
        return Collections.unmodifiableList(edits);
    }

    public static List<Integer> insertionOffsets(String text,
            Selection selection, boolean atEnd) {
        ArrayList<Integer> offsets = new ArrayList<Integer>();
        for (Row row : rows(text, selection)) {
            offsets.add(atEnd ? row.end : row.start);
        }
        Collections.sort(offsets, Collections.reverseOrder());
        return Collections.unmodifiableList(offsets);
    }
}
