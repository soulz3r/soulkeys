package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;
import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.repeat;

final class SoulKeysEditorOperationsTest {
    private static final class AppliedEdit {
        final String text;
        final int cursor;

        AppliedEdit(String text, int cursor) {
            this.text = text;
            this.cursor = cursor;
        }
    }

    private static AppliedEdit applyEdit(String text, int cursor, SoulKeysReadline.Edit edit) {
        check(edit != null, "an expected edit plan must exist");
        check(cursor >= edit.deleteBefore
                        && cursor + edit.deleteAfter <= text.length(),
                "edit plan must stay inside the editor buffer");
        int start = cursor - edit.deleteBefore;
        int end = cursor + edit.deleteAfter;
        String result = text.substring(0, start) + edit.replacement + text.substring(end);
        return new AppliedEdit(result, start + edit.replacement.length());
    }

    private static void testEditorOperations() {
        String value = "one two three";
        int cursor = 7;
        AppliedEdit result = applyEdit(value, cursor,
                SoulKeysReadline.deleteWhitespaceWordsBefore(
                        value.substring(0, cursor), 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Readline C-w removes the previous whitespace-delimited token at the cursor");

        result = applyEdit("one two", 7,
                SoulKeysReadline.deleteWhitespaceWordsBefore("one two", 1, 2048));
        check("one ".equals(result.text) && result.cursor == 4,
                "Readline C-w preserves the whitespace boundary before the deleted word");
        result = applyEdit("one two", 4,
                SoulKeysReadline.deleteWhitespaceWordsBefore("one ", 1, 2048));
        check("two".equals(result.text) && result.cursor == 0,
                "Readline C-w also removes trailing whitespace when the cursor is after it");

        result = applyEdit("one two three", 7,
                SoulKeysReadline.deleteWordsBefore("one two", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Emacs backward-kill-word removes the previous word without consuming the following separator");
        result = applyEdit("one two three", 4,
                SoulKeysReadline.deleteWordsAfter("two three", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "Emacs kill-word removes the next word while leaving both surrounding separators intact");

        result = applyEdit("one two three", 4,
                SoulKeysReadline.deleteWhitespaceWordsAfter("two three", 1, 2048));
        check("one  three".equals(result.text) && result.cursor == 4,
                "negative Readline word-rubout arguments remove the next whitespace-delimited token");

        result = applyEdit("alpha\nbeta", 10,
                SoulKeysReadline.killToLineStart("alpha\nbeta", 2048));
        check("alpha\n".equals(result.text) && result.cursor == 6,
                "Readline C-u removes to the current line start without deleting its newline");

        result = applyEdit("alpha\nbeta", 6,
                SoulKeysReadline.killLineAfter("beta", 1, 2048));
        check("alpha\n".equals(result.text) && result.cursor == 6,
                "C-k at the end of a line deletes the line content only");
        result = applyEdit("alpha\nbeta", 5,
                SoulKeysReadline.killLineAfter("\nbeta", 1, 2048));
        check("alphabeta".equals(result.text) && result.cursor == 5,
                "C-k at the start of a line removes the line terminator");

        result = applyEdit("a😀b", 3,
                SoulKeysReadline.deleteCodePointsBefore("a😀", 1));
        check("ab".equals(result.text) && result.cursor == 1,
                "backward deletion removes a supplementary Unicode code point atomically");
        result = applyEdit("a😀b", 1,
                SoulKeysReadline.deleteCodePointsAfter("😀b", 1));
        check("ab".equals(result.text) && result.cursor == 1,
                "forward deletion removes a supplementary Unicode code point atomically");

        result = applyEdit("first line\n    second line", 18,
                SoulKeysReadline.deleteIndentation(
                        "first line\n    sec", "ond line", 2048));
        check("first line second line".equals(result.text) && result.cursor == 14,
                "Emacs delete-indentation joins lines while preserving text before point");
        result = applyEdit("first line\r\n    second", 22,
                SoulKeysReadline.deleteIndentation(
                        "first line\r\n    second", "", 2048));
        check("first line second".equals(result.text) && result.cursor == 17,
                "Emacs delete-indentation handles CRLF without leaving a carriage return");

        String paragraphText = "Intro\n\nFirst paragraph.\nMore text.\n\nFooter";
        SoulKeysReadline.Region paragraph = SoulKeysReadline.paragraphRegion(
                paragraphText, paragraphText.indexOf("paragraph") + 4);
        check(paragraph != null
                        && paragraphText.substring(paragraph.start, paragraph.end)
                                .equals("First paragraph.\nMore text."),
                "mark-paragraph resolves the entire containing paragraph, not only the suffix after point");

        check(SoulKeysReadline.beginningOfSentence("First sentence.") == 0,
                "beginning-of-sentence at a sentence end moves back to that sentence start");
        check(SoulKeysReadline.beginningOfSentence("First sentence. ") == 16,
                "beginning-of-sentence after sentence-ending whitespace starts at the next sentence position");
        String sentenceBefore = "😀 First sentence.  Second sentence.";
        int sentenceStart = SoulKeysReadline.beginningOfSentence(sentenceBefore);
        check(sentenceBefore.substring(sentenceStart).startsWith("Second sentence."),
                "beginning-of-sentence locates the next sentence after an earlier supplementary code point");
        check(sentenceBefore.codePointCount(sentenceStart, sentenceBefore.length())
                        == 16,
                "sentence-start cursor movement counts Unicode code points rather than UTF-16 units");

        String sentenceAfter = "😀 Second sentence! trailing";
        int sentenceEnd = SoulKeysReadline.endOfSentence(sentenceAfter);
        check(sentenceEnd >= 0
                        && sentenceAfter.substring(0, sentenceEnd).equals("😀 Second sentence!"),
                "end-of-sentence stops immediately after punctuation and preserves following whitespace");
        check(sentenceAfter.codePointCount(0, sentenceEnd) == 18,
                "sentence-end cursor movement counts Unicode code points rather than UTF-16 units");

        String truncated = repeat('x', 2048);
        check(SoulKeysReadline.deleteWordsBefore(truncated, 1, 2048) == null
                        && SoulKeysReadline.deleteWhitespaceWordsBefore(truncated, 1, 2048) == null,
                "word deletion must not edit a potentially truncated word window");
    }

    static void run() {
        testEditorOperations();
    }
}
