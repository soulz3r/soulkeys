package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;
import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.repeat;

final class SoulKeysModeAndReadlineTest {
    static void runBody() {
            check(SoulKeysShiftState.nextTapState(
                            SoulKeysShiftState.SHIFT_OFF, true, false)
                            == SoulKeysShiftState.SHIFT_ON,
                    "one Shift tap must enable one-shot Shift and reveal shifted labels");
            check(SoulKeysShiftState.nextTapState(
                            SoulKeysShiftState.SHIFT_ON, true, true)
                            == SoulKeysShiftState.SHIFT_CAPS_LOCKED,
                    "a double-tap must lock Caps Lock");
            check(SoulKeysShiftState.nextTapState(
                            SoulKeysShiftState.SHIFT_ON, true, false)
                            == SoulKeysShiftState.SHIFT_OFF,
                    "a slow second tap must cancel one-shot Shift, not lock it");
            check(SoulKeysShiftState.nextTapState(
                            SoulKeysShiftState.SHIFT_CAPS_LOCKED, true, false)
                            == SoulKeysShiftState.SHIFT_OFF,
                    "tapping locked Shift must unlock it");
            check(SoulKeysShiftState.nextTapState(
                            SoulKeysShiftState.SHIFT_OFF, false, false)
                            == SoulKeysShiftState.SHIFT_ON
                            && SoulKeysShiftState.nextTapState(
                                    SoulKeysShiftState.SHIFT_ON, false, true)
                                    == SoulKeysShiftState.SHIFT_LOCKED,
                    "double-tap must respect the configured Shift-lock style");
            check(SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_OFF)
                            == SoulKeysShiftState.SHIFT_ON
                            && SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_LOCKED)
                                    == SoulKeysShiftState.SHIFT_CAPS
                            && SoulKeysShiftState.stateWhilePressed(SoulKeysShiftState.SHIFT_CAPS_LOCKED)
                                    == SoulKeysShiftState.SHIFT_CAPS,
                    "holding Shift must show the shifted key labels in both lock styles");
            check(SoulKeysShiftState.afterEditorUpdate(
                            SoulKeysShiftState.SHIFT_ON, false, SoulKeysShiftState.SHIFT_OFF,
                            false, true) == SoulKeysShiftState.SHIFT_OFF,
                    "typing one character must consume one-shot Shift");
            check(SoulKeysShiftState.afterEditorUpdate(
                            SoulKeysShiftState.SHIFT_CAPS_LOCKED, false, SoulKeysShiftState.SHIFT_OFF,
                            false, true) == SoulKeysShiftState.SHIFT_CAPS_LOCKED,
                    "typing must preserve Caps Lock");
            check(SoulKeysShiftState.afterEditorUpdate(
                            SoulKeysShiftState.SHIFT_CAPS_LOCKED, true,
                            SoulKeysShiftState.SHIFT_CAPS_LOCKED, false, true)
                            == SoulKeysShiftState.SHIFT_CAPS,
                    "Shift chords must preserve Caps Lock's letter-only state");
            check(SoulKeysShiftState.afterEditorUpdate(
                            SoulKeysShiftState.SHIFT_OFF, false, SoulKeysShiftState.SHIFT_OFF,
                            true, true) == SoulKeysShiftState.SHIFT_CAPS,
                    "Android cursor capitalization must remain temporary, not locked");
    
            check(SoulKeysModes.EditorEngine.fromStorage("emacs") == SoulKeysModes.EditorEngine.READLINE,
                    "legacy Emacs settings must migrate to Readline");
            check(SoulKeysModes.EditorEngine.fromStorage("readline") == SoulKeysModes.EditorEngine.READLINE,
                    "Readline setting must round-trip");
            check(SoulKeysModes.EditorEngine.fromStorage("vim") == SoulKeysModes.EditorEngine.READLINE,
                    "legacy Vim settings must migrate to Readline");
            check(SoulKeysModes.EditorEngine.fromStorage("unknown") == SoulKeysModes.EditorEngine.STANDARD,
                    "unknown editor engine must fall back safely");
    
            SoulKeysModeLine.Display modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "", false, false, "", false, false, false);
            check("⌘".equals(modeLine.label) && modeLine.hint.isEmpty()
                            && modeLine.detail.isEmpty(),
                    "Readline mode line starts without an idle status label");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "C-x", false, false, "", false, false, false);
            check("⌘".equals(modeLine.label) && "C-X".equals(modeLine.hint)
                            && modeLine.detail.isEmpty(),
                    "mode line promotes a pending Emacs prefix to the primary state chip");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "C-x", false, false, "", false, false, false,
                    "Ln 8 · Col 14", "C-x C-x  ·  C-x h  ·  C-x u");
            check(modeLine.position.isEmpty()
                            && "C-x C-x  ·  C-x h  ·  C-x u".equals(modeLine.suggestions),
                    "pending-prefix hints take priority over cursor position");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "", false, false, "", false, false, false,
                    "Ln 8 · Col 14", "");
            check("Ln 8 · Col 14".equals(modeLine.position),
                    "normal status state retains the live cursor position");
            check("Ln 2 · Col 4".equals(SoulKeysModeLine.cursorPosition("one\n😀x", 7))
                            && "Ln 1 · Col 9".equals(SoulKeysModeLine.cursorPosition("a\tx", 2))
                            && "Ln 1 · Col 2".equals(SoulKeysModeLine.cursorPosition("e\u0301x", 2))
                            && "".equals(SoulKeysModeLine.cursorPosition("one", 4)),
                    "cursor position follows visual tab, wide-codepoint and combining-mark columns");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "", true, true, "find", false, false, false);
            check("REVERSE".equals(modeLine.hint) && "find".equals(modeLine.detail),
                    "mode line shows reverse incremental-search state and query");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, true, "", false, false, "", false, false, false);
            check("PRIVATE".equals(modeLine.hint) && "PROTECTED".equals(modeLine.detail),
                    "mode line communicates that private fields are protected");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", true, false, "", false, false, "", false, false, false);
            check("HOST".equals(modeLine.hint) && "TERMINAL".equals(modeLine.detail),
                    "mode line makes terminal-owned editing visible without claiming its state");
            modeLine = SoulKeysModeLine.describe(
                    "emacs", false, false, "", false, false, "", true, false, false);
            check("⌘".equals(modeLine.label) && modeLine.hint.isEmpty(),
                    "stale Emacs mark state cannot expose the deferred mode line");
            modeLine = SoulKeysModeLine.vim("VISUAL", "");
            check("V".equals(modeLine.label) && "VISUAL".equals(modeLine.hint),
                    "shared mode-line model supports Vim modal states");
            modeLine = SoulKeysModeLine.describe(
                    "readline", false, false, "", false, false, "", false, false, false);
            check("⌘".equals(modeLine.label) && modeLine.hint.isEmpty(),
                    "Readline must have a distinct mode-line identity");
            modeLine = SoulKeysModeLine.describe(
                    "vim", false, false, "", false, false, "", false, false, false);
            check("⌘".equals(modeLine.label) && modeLine.hint.isEmpty(),
                    "mode line never exposes a deferred engine selected by stale state");
            check(SoulKeysModes.KEYCODE_MODE_LINE == -29001,
                    "mode-line display key uses its reserved non-text keycode");
            check(SoulKeysModes.KeyboardLayout.fromStorage("standard") == SoulKeysModes.KeyboardLayout.STANDARD,
                    "Standard layout identifier must be recognized");
            check(SoulKeysModes.KeyboardLayout.fromStorage("unknown") == SoulKeysModes.KeyboardLayout.TERMINAL,
                    "unknown layout must preserve the current Terminal default");
    
            check(SoulKeysReadline.horizontalMoveTarget(10, "a😀", true, 1) == 8
                            && SoulKeysReadline.horizontalMoveTarget(10, "a😀", true, 2) == 7
                            && SoulKeysReadline.horizontalMoveTarget(10, "😀a", false, 1) == 12
                            && SoulKeysReadline.horizontalMoveTarget(10, "😀a", false, 2) == 13
                            && SoulKeysReadline.horizontalMoveTarget(1, "a", true, 8) == 0
                            && SoulKeysReadline.horizontalMoveTarget(-1, "a", true, 1) == -1,
                    "horizontal cursor movement uses absolute offsets without splitting Unicode code points");
            check(SoulKeysReadline.charsToLineBoundary("alpha\nbeta", true) == 4,
                    "backward line boundary");
            check(SoulKeysReadline.charsToLineBoundary("alpha\nbeta", false) == 5,
                    "forward line boundary");
            check(SoulKeysReadline.charsToLineBoundary(null, true) == 0,
                    "null line input");
            check(SoulKeysReadline.previousWordLength("hello world") == 5,
                    "previous word length");
            check(SoulKeysReadline.previousWhitespaceWordLength("hello world") == 5
                            && SoulKeysReadline.previousWhitespaceWordLength("hello ") == 6
                            && SoulKeysReadline.previousWhitespaceWordLength("hello.world") == 11
                            && SoulKeysReadline.previousWhitespaceWordLength("😀 hello") == 5
                            && SoulKeysReadline.previousWhitespaceWordLength("😀world") == 7,
                    "Readline C-w uses whitespace boundaries and Unicode-safe offsets");
            check(SoulKeysReadline.previousWordLength("hello ") == 6,
                    "previous word includes separating whitespace");
            check(SoulKeysReadline.nextWordLength("world hello") == 6,
                    "next word includes separating whitespace");
            check(SoulKeysReadline.previousWordLength("") == 0, "empty previous word");
            check(SoulKeysReadline.nextWordLength(null) == 0, "null next word");
            check(SoulKeysReadline.codePointLengthBeforeEnd("a\uD83D\uDE00") == 2,
                    "backspace must delete a full supplementary code point");
            check(SoulKeysReadline.codePointLengthAtStart("\uD83D\uDE00a") == 2,
                    "delete must remove a full supplementary code point");
            check(SoulKeysReadline.codePointLengthBeforeEnd("a") == 1, "single BMP code point");
            check(SoulKeysReadline.codePointLengthAtStart("") == 0, "empty forward deletion");
            check(SoulKeysReadline.nextWordStart("  alpha beta") == 2,
                    "forward word movement skips leading separators");
            check(SoulKeysReadline.nextWordEnd("  alpha beta") == 7,
                    "forward word boundary finds the end of the first word");
            check(SoulKeysReadline.nextWordEnd("world hello") == 5,
                    "forward-word stops at the end of the word, before trailing whitespace");
            check(SoulKeysReadline.nextWordLength("  alpha beta") == 8,
                    "kill-word boundary can include the following separator");
            check(SoulKeysReadline.nextWordLength("world hello") == 6,
                    "next-word length helper includes the following separator");
            check(SoulKeysReadline.isWordCharacter('_') && SoulKeysReadline.isWordCharacter('7')
                            && !SoulKeysReadline.isWordCharacter('-'),
                    "word classification handles identifiers and punctuation");
            check(SoulKeysReadline.nextWordStart("\uD83D\uDE00alpha") == 2,
                    "word scanning skips supplementary punctuation without splitting it");
            check(SoulKeysReadline.previousWordStart("go \uD801\uDC00x") == 3,
                    "backward word scanning recognizes supplementary Unicode letters");
            check(SoulKeysReadline.previousWordLength("go \uD801\uDC00x") == 3,
                    "backward word length preserves supplementary code points");
            check(SoulKeysReadline.previousWordStart("e\u0301 ") == 0,
                    "word scanning keeps combining marks attached to their base letter");
            check(SoulKeysReadline.charsToKillLine("\nnext") == 1,
                    "kill-line includes the newline when already at end of line");
            check(SoulKeysReadline.charsToKillLine("line\nnext") == 4,
                    "kill-line stops before the line terminator when text remains");
            check(SoulKeysReadline.charsToLineBoundary("line\r\nnext", false) == 4,
                    "end-of-line stops before a CRLF terminator");
            check(SoulKeysReadline.charsToKillLine("\r\nnext") == 2,
                    "kill-line removes both characters of a CRLF terminator at EOL");
    
            StringBuilder longWordBuilder = new StringBuilder();
            for (int i = 0; i < 2048; i++) longWordBuilder.append('a');
            String fullWindowWord = longWordBuilder.toString();
            check(!SoulKeysReadline.hasCompleteLineBefore(fullWindowWord, 2048)
                            && !SoulKeysReadline.hasCompleteLineAfter(fullWindowWord, 2048),
                    "a full surrounding-text window without a line break is treated as truncated");
            check(SoulKeysReadline.hasCompleteLineBefore(fullWindowWord.substring(0, 2047), 2048)
                            && SoulKeysReadline.hasCompleteLineAfter(fullWindowWord.substring(0, 2047), 2048),
                    "a shorter surrounding-text window is considered complete");
            check(SoulKeysReadline.hasCompleteLineBefore("x\n" + fullWindowWord.substring(0, 2046), 2048)
                            && SoulKeysReadline.hasCompleteLineAfter("x\r" + fullWindowWord.substring(0, 2046), 2048),
                    "a line separator proves the active line boundary is inside the window");
    
            String paragraphs = "one\n\ntwo\n\nthree";
            check(SoulKeysReadline.paragraphStart(paragraphs, 6) == 5
                            && SoulKeysReadline.paragraphStart(paragraphs, 5) == 0
                            && SoulKeysReadline.paragraphEnd(paragraphs, 6) == 10,
                    "Emacs paragraph movement crosses separators in both directions, including paragraph starts");
            check(SoulKeysReadline.lineTerminatorWidthAfter("one\r\ntwo", 3) == 2
                            && SoulKeysReadline.lineTerminatorWidthAfter("one\ntwo", 3) == 1
                            && SoulKeysReadline.lineTerminatorWidthBefore("one\r\n") == 2
                            && SoulKeysReadline.lineTerminatorWidthBefore("one\n") == 1,
                    "numeric kill-line counts CRLF as one line boundary");
            check(SoulKeysReadline.charsToKillLineAfter("current\nnext\nlast", 1, 2048) == 7
                            && SoulKeysReadline.charsToKillLineAfter("current\nnext\nlast", 2, 2048) == 12
                            && SoulKeysReadline.charsToKillLineAfter("curr\r\nnext", 2, 2048) == 10
                            && SoulKeysReadline.charsToKillLineAfter("\nnext", 1, 2048) == 1,
                    "positive numeric C-k counts lines and handles LF and CRLF");
            check(SoulKeysReadline.charsToKillLineBefore("prev\ncurrent", -1, 2048) == 7
                            && SoulKeysReadline.charsToKillLineBefore("prev\ncurrent", -2, 2048) == 12
                            && SoulKeysReadline.charsToKillLineBefore("prev\r\ncurrent", -2, 2048) == 13
                            && SoulKeysReadline.charsToKillLineBefore("prev\n", -1, 2048) == 1,
                    "negative numeric C-k counts previous lines and handles LF and CRLF");
            String longTail = "a\n" + repeat('b', 2046);
            String longHead = repeat('a', 2046) + "\nb";
            check(SoulKeysReadline.charsToKillLineAfter(longTail, 2, 2048) == 2
                            && SoulKeysReadline.charsToKillLineBefore(longHead, -2, 2048) == 2,
                    "numeric C-k stops at a truncated second line instead of deleting the partial window");
            check(!SoulKeysReadline.hasCompleteWordBefore(fullWindowWord, 2048)
                            && !SoulKeysReadline.hasCompleteWordAfter(fullWindowWord, 2048),
                    "a word reaching the edge of a full window is treated as truncated");
            check(SoulKeysReadline.hasCompleteWordBefore("!" + fullWindowWord.substring(0, 2047), 2048)
                            && SoulKeysReadline.hasCompleteWordAfter(
                                    fullWindowWord.substring(0, 2047) + " ", 2048),
                    "a word with a visible boundary inside the full window is complete");
            check("a".equals(SoulKeysReadline.removeLastCodePoint("a\uD83D\uDE00")),
                    "incremental-search backspace removes one complete code point");
            check(SoulKeysReadline.findMatch("one Two two", "TWO", 0, false) == 4,
                    "incremental search finds a case-insensitive forward match");
            check(SoulKeysReadline.findMatch("one Two two", "two", 11, true) == 8,
                    "incremental search finds the previous case-insensitive match");
            check(SoulKeysReadline.findMatch("one Two", "missing", 0, false) == -1,
                    "incremental search reports a missing match");
    
            SoulKeysReadline.Edit transposeChars =
                    SoulKeysReadline.transposeCharacters("a", "b");
            check(transposeChars != null && transposeChars.deleteBefore == 1
                            && transposeChars.deleteAfter == 1
                            && "ba".equals(transposeChars.replacement),
                    "transpose characters swaps the pair around the cursor");
            transposeChars = SoulKeysReadline.transposeCharacters("ab", "");
            check(transposeChars != null && transposeChars.deleteBefore == 2
                            && transposeChars.deleteAfter == 0
                            && "ba".equals(transposeChars.replacement),
                    "transpose characters works at end of buffer");
            transposeChars = SoulKeysReadline.transposeCharacters("", "ab");
            check(transposeChars != null && transposeChars.deleteBefore == 0
                            && transposeChars.deleteAfter == 2
                            && "ba".equals(transposeChars.replacement),
                    "transpose characters works at start of buffer");
            transposeChars = SoulKeysReadline.transposeCharacters("\uD83D\uDE00", "x");
            check(transposeChars != null && transposeChars.deleteBefore == 2
                            && transposeChars.deleteAfter == 1
                            && "x\uD83D\uDE00".equals(transposeChars.replacement),
                    "transpose characters preserves supplementary code points");
            check(SoulKeysReadline.transposeCharacters("a", "") == null,
                    "transpose characters is a no-op with fewer than two code points");
    
            SoulKeysReadline.Edit transposeWords = SoulKeysReadline.transposeWords("one ", "two");
            check(transposeWords != null && transposeWords.deleteBefore == 4
                            && transposeWords.deleteAfter == 3
                            && "two one".equals(transposeWords.replacement),
                    "transpose words swaps adjacent words across the cursor");
            transposeWords = SoulKeysReadline.transposeWords("one two", "");
            check(transposeWords != null && transposeWords.deleteBefore == 7
                            && transposeWords.deleteAfter == 0
                            && "two one".equals(transposeWords.replacement),
                    "transpose words works at end of buffer");
            transposeWords = SoulKeysReadline.transposeWords("", "one two");
            check(transposeWords != null && transposeWords.deleteBefore == 0
                            && transposeWords.deleteAfter == 7
                            && "two one".equals(transposeWords.replacement),
                    "transpose words works at start of buffer");
            transposeWords = SoulKeysReadline.transposeWords("one t", "wo three");
            check(transposeWords != null && transposeWords.deleteBefore == 5
                            && transposeWords.deleteAfter == 2
                            && "two one".equals(transposeWords.replacement),
                    "transpose words handles a cursor inside a word");
            transposeWords = SoulKeysReadline.transposeWords("one, ", "two!");
            check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                    "transpose words preserves separators and punctuation");
            check(SoulKeysReadline.transposeWords("onet", "wo") == null,
                    "transpose words does not split a single unseparated word");
            transposeWords = SoulKeysReadline.transposeWords("fo", "o bar");
            check(transposeWords != null && transposeWords.deleteBefore == 2
                            && transposeWords.deleteAfter == 5
                            && "bar foo".equals(transposeWords.replacement),
                    "transpose words swaps a word split at the cursor with its successor");
            transposeWords = SoulKeysReadline.transposeWords("one, two", "");
            check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                    "transpose words preserves punctuation when moving backward at buffer end");
            transposeWords = SoulKeysReadline.transposeWords("", "one, two");
            check(transposeWords != null && "two, one".equals(transposeWords.replacement),
                    "transpose words preserves punctuation when moving forward at buffer start");
            check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uD801\uDC00", 0, false) == 0,
                    "incremental search folds supplementary Unicode letters");
            check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uDC28", 0, false) == -1,
                    "incremental search never starts inside a surrogate pair");
            check(SoulKeysReadline.findMatch("\uD801\uDC28", "\uD801\uDC00", 2, true) == 0,
                    "reverse search compares supplementary code points");
    
            check("\u0001".equals(SoulKeysTerminalForwarder.encode(true, false, "a")),
                    "terminal Ctrl-letter becomes its canonical control byte");
            check("\u001ba".equals(SoulKeysTerminalForwarder.encode(false, true, "a")),
                    "terminal Meta-letter uses an Escape prefix");
            check("\u001b\u0001".equals(SoulKeysTerminalForwarder.encode(true, true, "a")),
                    "terminal Ctrl-Meta preserves both modifiers");
            for (char letter = 'a'; letter <= 'z'; letter++) {
                check(String.valueOf((char) (letter & 0x1f)).equals(
                                SoulKeysTerminalForwarder.encode(true, false, String.valueOf(letter))),
                        "every Ctrl-letter maps to its control byte");
                check(("\u001b" + letter).equals(
                                SoulKeysTerminalForwarder.encode(false, true, String.valueOf(letter))),
                        "every Alt-letter uses an Escape prefix");
            }
            for (char printable = 0x21; printable <= 0x7e; printable++) {
                String key = String.valueOf(printable);
                String controlByte = String.valueOf((char) (printable & 0x1f));
                check(controlByte.equals(SoulKeysTerminalForwarder.encode(true, false, key)),
                        "Ctrl plus printable ASCII maps to a control byte");
                check(("\u001b" + key).equals(SoulKeysTerminalForwarder.encode(false, true, key)),
                        "Alt plus printable ASCII uses an Escape prefix");
                check(("\u001b" + controlByte).equals(
                                SoulKeysTerminalForwarder.encode(true, true, key)),
                        "Ctrl-Alt plus printable ASCII preserves both modifiers");
            }
            check("\r".equals(SoulKeysTerminalForwarder.encode(true, false, "Enter")),
                    "Ctrl-Enter sends carriage return");
            check("\u001b\t".equals(SoulKeysTerminalForwarder.encode(false, true, "Tab")),
                    "Alt-Tab uses an Escape-prefixed Tab");
            check("\u007f".equals(SoulKeysTerminalForwarder.encode(true, false, "Backspace")),
                    "Ctrl-Backspace sends DEL");
            check("\u001b[1;5D".equals(SoulKeysTerminalForwarder.encode(true, false, "Left")),
                    "Ctrl-Left uses a modified cursor sequence");
            check("\u001b[1;3C".equals(SoulKeysTerminalForwarder.encode(false, true, "Right")),
                    "Alt-Right uses a modified cursor sequence");
            check("\u001b[1;7A".equals(SoulKeysTerminalForwarder.encode(true, true, "Up")),
                    "Ctrl-Alt-Up preserves both modifiers");
            check("\u001b[3;5~".equals(SoulKeysTerminalForwarder.encode(true, false, "Delete")),
                    "Ctrl-Delete uses a modified delete sequence");
            check("\u001b[1;3H".equals(SoulKeysTerminalForwarder.encode(false, true, "Home")),
                    "Alt-Home uses a modified home sequence");
            check("\u001b[2;3~".equals(SoulKeysTerminalForwarder.encode(false, true, "Insert")),
                    "Alt-Insert uses a modified insert sequence");
            check("\u001b[5;5~".equals(SoulKeysTerminalForwarder.encode(true, false, "PageUp")),
                    "Ctrl-PageUp uses a modified page sequence");
            check("\u001b[1;5P".equals(SoulKeysTerminalForwarder.encode(true, false, "F1")),
                    "Ctrl-F1 uses a modified function-key sequence");
            check("\u001b[15;3~".equals(SoulKeysTerminalForwarder.encode(false, true, "F5")),
                    "Alt-F5 uses a modified function-key sequence");
            check(SoulKeysTerminalForwarder.encode(true, false, "Unmapped") == null,
                    "unknown key names are not fabricated into terminal bytes");
            check("\u0018".equals(SoulKeysTerminalForwarder.encode(true, false, "x")),
                    "terminal Ctrl-X is encoded as the canonical control byte");
            check("\u001bx".equals(SoulKeysTerminalForwarder.encode(false, true, "x")),
                    "terminal Alt-X is encoded as an Escape-prefixed Meta key");
            check("\u0000".equals(SoulKeysTerminalForwarder.encode(true, false, "Space")),
                    "terminal Ctrl-Space becomes NUL");
            check("\u001b\u007f".equals(SoulKeysTerminalForwarder.encode(false, true, "Backspace")),
                    "terminal Meta-Backspace becomes Escape-DEL");
            check(SoulKeysTerminalForwarder.encode(true, false, "Unmapped") == null
                            && SoulKeysTerminalForwarder.encode(false, false, "a") == null,
                    "unknown keys and unmodified keys remain on Android's normal event path");
            check("\u0000".equals(SoulKeysTerminalForwarder.encode(true, false, "@")),
                    "terminal Ctrl-@ also produces NUL");
            check("\u001b".equals(SoulKeysTerminalForwarder.encode(true, false, "[")),
                    "terminal Ctrl-[ produces Escape");
            check("\u001c".equals(SoulKeysTerminalForwarder.encode(true, false, "\\")),
                    "terminal Ctrl-backslash produces FS");
            check(SoulKeysEditorCapabilities.supportsIncrementalSearch(false, false, true)
                            && !SoulKeysEditorCapabilities.supportsIncrementalSearch(true, false, true)
                            && !SoulKeysEditorCapabilities.supportsIncrementalSearch(false, true, true)
                            && !SoulKeysEditorCapabilities.supportsIncrementalSearch(false, false, false),
                    "incremental search is enabled only for complete non-sensitive text editors");
            check(SoulKeysEditorCapabilities.forwardsHistoryToHost(true)
                            && !SoulKeysEditorCapabilities.forwardsHistoryToHost(false),
                    "history commands remain terminal-owned");
            check(!SoulKeysEditorCapabilities.allowsSurroundingText(true, false)
                            && !SoulKeysEditorCapabilities.allowsSurroundingText(false, true)
                            && SoulKeysEditorCapabilities.allowsSurroundingText(false, false),
                    "surrounding-text access is denied to terminal and sensitive hosts");
            check(!SoulKeysEditorCapabilities.allowsSurroundingText(false, false, false)
                            && SoulKeysEditorCapabilities.allowsSurroundingText(true, false, false),
                    "surrounding-text access fails closed when EditorInfo is unavailable");
            check(!SoulKeysEditorCapabilities.supportsUndoRedo(false)
                            && SoulKeysEditorCapabilities.supportsUndoRedo(true),
                    "undo and redo require an explicit safe host capability");
    
            SoulKeysReadline.Region region =
                    SoulKeysReadline.resolveRegion(0, 20, 5, 10, 10);
            check(region != null && region.start == 5 && region.end == 10,
                    "copy and kill region use the stored mark after cursor movement collapses selection");
            region = SoulKeysReadline.resolveRegion(100, 20, 115, 10, 10);
            check(region != null && region.start == 10 && region.end == 15,
                    "region offsets account for extracted-text start offsets");
            region = SoulKeysReadline.resolveRegion(0, 20, -1, 10, 5);
            check(region != null && region.start == 5 && region.end == 10,
                    "region resolution handles reversed Android selections");
            region = SoulKeysReadline.resolveRegion(0, 20, -1, 7, 7);
            check(region == null,
                    "a collapsed selection without a stored mark is not a region");
            region = SoulKeysReadline.resolveRegion(0, 20, 25, 7, 7);
            check(region == null,
                    "stale marks outside the extracted buffer are rejected");
            region = SoulKeysReadline.resolveAbsoluteRegion(25, 10);
            check(region != null && region.start == 10 && region.end == 25,
                    "region editing can use absolute Android cursor offsets without a full extracted buffer");
            check(SoulKeysReadline.resolveAbsoluteRegion(-1, 10) == null
                            && SoulKeysReadline.resolveAbsoluteRegion(10, 10) == null,
                    "absolute region ranges reject missing marks and collapsed selections");
    
            check("C-M-k".equals(SoulKeysKeymap.normalizeShortcut("M-C-K")),
                    "keymap shortcuts normalize modifier order and case");
            check("M-Backspace".equals(SoulKeysKeymap.normalizeShortcut("Alt-Backspace")),
                    "Alt and Meta aliases normalize consistently");
            check("C-Home".equals(SoulKeysKeymap.normalizeShortcut("Ctrl-Home"))
                            && "M-End".equals(SoulKeysKeymap.normalizeShortcut("Meta-End"))
                            && "C-PageUp".equals(SoulKeysKeymap.normalizeShortcut("C-Page-Up"))
                            && "M-PageDown".equals(SoulKeysKeymap.normalizeShortcut("M-PageDown"))
                            && "C-Insert".equals(SoulKeysKeymap.normalizeShortcut("C-Ins")),
                    "hardware navigation key names normalize through the shared keymap");
    
    }

    static void run() {
        runBody();
    }
}
