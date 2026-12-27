package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Behavioral tests for Vim registers, marks and search collaborators. */
final class SoulKeysVimStateTest {
    private SoulKeysVimStateTest() {
    }

    static void run() {
        testRegisters();
        testMarks();
        testSearch();
    }

    private static void testRegisters() {
        SoulKeysVimRegisters registers = new SoulKeysVimRegisters();
        registers.yank("first", SoulKeysVimRegisters.Kind.CHARACTERWISE, "a");
        check("first".equals(registers.get("a").text)
                        && "first".equals(registers.get("A").text)
                        && "first".equals(registers.get("0").text)
                        && "first".equals(registers.get(null).text),
                "yank updates the named, yank-zero and unnamed registers");

        registers.yank("-second", SoulKeysVimRegisters.Kind.CHARACTERWISE, "A");
        check("first-second".equals(registers.get("a").text)
                        && "first-second".equals(registers.get("A").text),
                "uppercase named registers append to their lowercase register");

        registers.delete("small", SoulKeysVimRegisters.Kind.CHARACTERWISE, null);
        check("small".equals(registers.get("-").text)
                        && "small".equals(registers.get(null).text)
                        && "-second".equals(registers.get("0").text),
                "small deletes update the small-delete and unnamed registers, preserving the latest yank");

        registers.delete("line one\n", SoulKeysVimRegisters.Kind.LINEWISE, null);
        registers.delete("line two\n", SoulKeysVimRegisters.Kind.LINEWISE, null);
        check("line two\n".equals(registers.get("1").text)
                        && "line one\n".equals(registers.get("2").text),
                "linewise deletes rotate the numbered delete history");

        String unnamed = registers.get(null).text;
        String yankZero = registers.get("0").text;
        registers.delete("discard", SoulKeysVimRegisters.Kind.CHARACTERWISE, "_");
        check(unnamed.equals(registers.get(null).text)
                        && yankZero.equals(registers.get("0").text),
                "the black-hole register does not alter unnamed or yank registers");

        registers.yank("new", SoulKeysVimRegisters.Kind.CHARACTERWISE, "b");
        check("new".equals(registers.get("b").text)
                        && "new".equals(registers.get(null).text),
                "a new yank replaces the named and unnamed register values");

        registers.yankBlock("bc\ny\nbc", 2, "c");
        check(registers.get("c").kind == SoulKeysVimRegisters.Kind.BLOCKWISE
                        && registers.get("c").width == 2
                        && "bc\ny\nbc".equals(registers.get("c").text),
                "blockwise yanks preserve rectangular width and row contents");
        registers.yankBlock("z\nz", 1, "C");
        check(registers.get("c").kind == SoulKeysVimRegisters.Kind.BLOCKWISE
                        && registers.get("c").width == 2
                        && "bc\ny\nbcz\nz".equals(registers.get("c").text),
                "uppercase block registers append while retaining blockwise type");
    }

    private static void testMarks() {
        SoulKeysVimMarks marks = new SoulKeysVimMarks();
        marks.set('a', 10);
        marks.set('b', 3);
        marks.set('c', 4);
        marks.setPreviousContext(8);
        marks.adjustEdit(2, 4, 3);
        check(marks.get('a') == 11,
                "marks after an edit shift by the replacement delta");
        check(marks.get('b') == 2,
                "marks inside replaced text move to the replacement start");
        check(marks.get('c') == 5,
                "a mark at the replaced range end moves after the replacement");
        check(marks.previousContext() == 9,
                "the previous-context mark follows edits");
        marks.clear();
        check(marks.get('a') == null && marks.previousContext() == null,
                "clearing an editor session removes all marks");
    }

    private static void testSearch() {
        SoulKeysVimSearch search = new SoulKeysVimSearch();
        String text = "one two one two";
        SoulKeysVimSearch.Match match = search.accept(text, "two", false, 0, 1);
        check(match.found && match.offset == 4,
                "forward search starts after the cursor");
        match = search.repeat(text, 4, false, 1);
        check(match.found && match.offset == 12,
                "n repeats the last search in the same direction");
        match = search.repeat(text, 12, true, 1);
        check(match.found && match.offset == 4,
                "N repeats the last search in the opposite direction");
        match = search.accept(text, "one", false, 12, 1);
        check(match.found && match.offset == 0,
                "forward search wraps once at the end of the document");
        match = search.accept(text, "two", true, 0, 1);
        check(match.found && match.offset == 12,
                "backward search wraps once at the beginning of the document");

        match = search.accept("only", "only", false, 0, 1);
        check(!match.found,
                "forward search does not wrap back onto its starting match");
        match = search.accept("only", "only", true, 0, 1);
        check(!match.found,
                "backward search does not wrap back onto its starting match");
        match = search.accept("x only", "only", false, 2, 1);
        check(!match.found,
                "forward search at the only occurrence does not return that same occurrence");
        match = search.accept("only x", "only", true, 0, 1);
        check(!match.found,
                "backward search at the only occurrence does not return that same occurrence");

        match = search.accept(text, "TWO", false, 0, 1);
        check(!match.found && "two".equals(search.lastQuery()),
                "a failed search does not replace the last accepted search");

        String emojiText = "x\uD83D\uDE00y";
        match = search.accept(emojiText, "\uD83D\uDE00", false, 0, 1);
        check(match.found && match.offset == 1,
                "search finds a complete supplementary grapheme");
        match = search.accept(emojiText, "\uDE00", false, 0, 1);
        check(!match.found,
                "search never matches inside a surrogate-pair grapheme");

        check("one_two".equals(SoulKeysVimSearch.wordUnderCursor("one_two, next", 3)),
                "star/hash word lookup includes underscore");
        check("next".equals(SoulKeysVimSearch.wordUnderCursor("one, next", 3)),
                "star/hash falls forward to the next keyword when over punctuation");
        check(",".equals(SoulKeysVimSearch.wordUnderCursor("one, !!!", 3)),
                "star/hash falls back to the non-blank word under the cursor");
        check("漢字".equals(SoulKeysVimSearch.wordUnderCursor("latin漢字, next", 5)),
                "star/hash treats a CJK word class as a separate keyword");
        check("かな".equals(SoulKeysVimSearch.wordUnderCursor("latinかな, next", 5)),
                "star/hash recognizes Hiragana as a distinct word class");
        check("한글".equals(SoulKeysVimSearch.wordUnderCursor("latin한글, next", 5)),
                "star/hash recognizes Hangul as a distinct word class");
        check("next".equals(SoulKeysVimSearch.wordUnderCursor("one\\n\\n next", 4)),
                "star/hash on an empty logical line skips to the next searchable word");
        check("😀".equals(SoulKeysVimSearch.wordUnderCursor("x😀, next", 1)),
                "star/hash recognizes emoji's distinct Vim word class");
        SoulKeysVimSearch partial = new SoulKeysVimSearch();
        match = partial.searchWord("cat scatter cat", 0, false, 1, false);
        check(match.found && match.offset == 5,
                "g* finds a partial keyword match in the middle of a WORD");
        match = partial.repeat("cat scatter cat", match.offset, false, 1);
        check(match.found && match.offset == 12 && !partial.lastBackwards(),
                "n preserves g* partial-match behavior and wraps");
        match = partial.searchWord("cat scatter cat", 12, true, 1, false);
        check(match.found && match.offset == 5,
                "g# finds a partial keyword match backward");
        match = partial.repeat("cat scatter cat", match.offset, false, 1);
        check(match.found && match.offset == 0 && partial.lastBackwards(),
                "n continues the original backward g# direction before wrapping");
        match = partial.repeat("cat scatter cat", match.offset, false, 1);
        check(match.found && match.offset == 12,
                "a second backward n wraps to the final partial-word match");
        match = search.searchWord("one two one", 1, false, 1);
        check(match.found && match.offset == 8,
                "word-under-cursor search starts at the next occurrence");
    }
}
