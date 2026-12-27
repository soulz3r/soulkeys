package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.List;

/** Behavioral tests for rectangular Visual-block row ranges. */
final class SoulKeysVimVisualBlockTest {
    private SoulKeysVimVisualBlockTest() {
    }

    static void run() {
        testRectangleRanges();
        testShortAndEmptyRows();
        testAtomicDeletion();
    }

    private static void testRectangleRanges() {
        String text = "abcd\nxy\nabcdef";
        SoulKeysVimVisualBlock.Selection selection =
                SoulKeysVimVisualBlock.fromPoints(text, 1, 10);
        check(selection != null && selection.firstLine == 0 && selection.lastLine == 2
                        && selection.firstColumn == 1 && selection.lastColumn == 2
                        && selection.width() == 2 && selection.height() == 3,
                "block metadata stores inclusive line and grapheme-column bounds");

        List<SoulKeysVimVisualBlock.Row> rows = SoulKeysVimVisualBlock.rows(text, selection);
        check(rows.size() == 3
                        && text.substring(rows.get(0).start, rows.get(0).end).equals("bc")
                        && text.substring(rows.get(1).start, rows.get(1).end).equals("y")
                        && text.substring(rows.get(2).start, rows.get(2).end).equals("bc"),
                "block rows select the same columns independently on each logical line");
        check("bc\ny\nbc".equals(SoulKeysVimVisualBlock.extract(text, selection, false)),
                "block register extraction preserves row boundaries without flattening columns");
        check("bc\ny \nbc".equals(SoulKeysVimVisualBlock.extract(text, selection, true)),
                "padded block extraction preserves the selected rectangle width");
    }

    private static void testShortAndEmptyRows() {
        String text = "abcdef\n\nabcdef";
        SoulKeysVimVisualBlock.Selection selection =
                SoulKeysVimVisualBlock.fromPoints(text, 1, 12);
        List<SoulKeysVimVisualBlock.Row> rows = SoulKeysVimVisualBlock.rows(text, selection);
        check(rows.size() == 3 && !rows.get(0).isEmpty()
                        && rows.get(1).isEmpty() && !rows.get(2).isEmpty()
                        && "bcde".equals(text.substring(rows.get(2).start, rows.get(2).end)),
                "a block selection beyond short or empty lines does not select their final character");
        check("bcde\n    \nbcde".equals(SoulKeysVimVisualBlock.extract(text, selection, true)),
                "short and empty block rows are padded to the selected width");
    }

    private static void testAtomicDeletion() {
        String text = "abcd\nxy\nabcdef";
        SoulKeysVimVisualBlock.Selection selection =
                SoulKeysVimVisualBlock.fromPoints(text, 1, 10);
        List<SoulKeysVimEditor.Edit> edits =
                SoulKeysVimVisualBlock.deletionEdits(text, selection);
        check(edits.size() == 3 && edits.get(0).start > edits.get(1).start
                        && edits.get(1).start > edits.get(2).start,
                "block edit plans are ordered from the end of the document backward");
        SoulKeysVimFakeEditor editor = new SoulKeysVimFakeEditor(text, 1);
        check(editor.replaceRanges(edits) && "ad\nx\nadef".equals(editor.text()),
                "all block rows are deleted as one atomic multi-range edit");
        editor = new SoulKeysVimFakeEditor(text, 1);
        editor.setAtomicMultiEdit(false);
        check(!editor.replaceRanges(edits) && text.equals(editor.text()),
                "a host without atomic multi-range support leaves block text untouched");
    }
}
