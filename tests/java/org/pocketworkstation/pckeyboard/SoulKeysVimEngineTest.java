package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Behavioral tests for the independent Vim parser and modal state machine. */
final class SoulKeysVimEngineTest {
    private SoulKeysVimEngineTest() {
    }

    private static SoulKeysVimEngine.Result key(SoulKeysVimEngine engine, String key, long time) {
        return engine.dispatch(key, time);
    }

    static void run() {
        testModesAndInsertRouting();
        testCountsAndOperators();
        testTextObjectsAndRegisters();
        testFindReplaceAndSearch();
        testGraphemeAwareSearchEditing();
        testVisualAndCancellation();
        testEscapeIsAlwaysConsumed();
        testStalePrefixGeneration();
        testPrefixesAndTimeout();
    }

    private static void testModesAndInsertRouting() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        SoulKeysVimEngine.Result result = key(engine, "i", 1L);
        check(result.status == SoulKeysVimEngine.Status.MODE_CHANGED
                        && result.mode == SoulKeysVimEngine.Mode.INSERT
                        && "insert-before".equals(result.command.name),
                "i enters Insert mode before the cursor");
        result = key(engine, "x", 2L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "insert-input".equals(result.command.name)
                        && "x".equals(result.command.target),
                "printable keys in Insert mode are text input, not Normal commands");
        result = key(engine, "Esc", 3L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && result.mode == SoulKeysVimEngine.Mode.NORMAL,
                "Escape closes an Insert transaction and returns to Normal");

        result = key(engine, "R", 4L);
        check(result.mode == SoulKeysVimEngine.Mode.REPLACE
                        && "replace-mode".equals(result.command.name),
                "R enters Replace mode");
        result = key(engine, "a", 5L);
        check("replace-input".equals(result.command.name),
                "printable keys in Replace mode remain text input");
        key(engine, "Esc", 6L);
        check(engine.mode() == SoulKeysVimEngine.Mode.NORMAL,
                "Escape leaves Replace mode");

        result = key(engine, "A", 7L);
        check(result.mode == SoulKeysVimEngine.Mode.INSERT
                        && "insert-line-end".equals(result.command.name),
                "capital A enters Insert at line end");
    }

    private static void testCountsAndOperators() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        key(engine, "2", 1L);
        SoulKeysVimEngine.Result result = key(engine, "d", 2L);
        check(result.mode == SoulKeysVimEngine.Mode.OPERATOR_PENDING,
                "operator key enters Operator-pending mode");
        key(engine, "3", 3L);
        result = key(engine, "w", 4L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "operator".equals(result.command.name)
                        && "d".equals(result.command.operator)
                        && "w".equals(result.command.motion)
                        && result.command.count == 6
                        && result.mode == SoulKeysVimEngine.Mode.NORMAL,
                "operator and motion counts multiply: 2d3w means six words");

        engine.reset();
        key(engine, "d", 10L);
        result = key(engine, "d", 11L);
        check(result.command.count == 1 && "line".equals(result.command.motion),
                "dd is a linewise delete operator");

        engine.reset();
        key(engine, "4", 20L);
        key(engine, "d", 21L);
        result = key(engine, "d", 22L);
        check(result.command.count == 4 && "line".equals(result.command.motion),
                "4dd deletes four lines");

        engine.reset();
        key(engine, "g", 29L);
        result = key(engine, "o", 29L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "go".equals(result.command.motion),
                "go is parsed as a complete g-prefixed byte-position motion");

        engine.reset();
        result = key(engine, "0", 30L);
        check("0".equals(result.command.motion) && result.command.count == 1,
                "zero without a count is the start-of-line motion");

        engine.reset();
        key(engine, "d", 31L);
        result = key(engine, "0", 32L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "operator".equals(result.command.name)
                        && "d".equals(result.command.operator)
                        && "0".equals(result.command.motion)
                        && result.mode == SoulKeysVimEngine.Mode.NORMAL,
                "d0 completes the pending operator with the start-of-line motion");

        engine.reset();
        result = key(engine, "G", 33L);
        check("G".equals(result.command.motion) && !result.command.explicitCount,
                "G without a count retains its special last-line meaning");

        engine.reset();
        key(engine, "2", 32L);
        result = key(engine, "G", 33L);
        check("G".equals(result.command.motion) && result.command.explicitCount
                        && result.command.count == 2,
                "an explicit count on G is distinguishable from the default count");

        engine.reset();
        key(engine, "1", 34L);
        result = key(engine, "G", 35L);
        check(result.command.explicitCount && result.command.count == 1,
                "an explicit count of one on G is not confused with the default");

        engine.reset();
        key(engine, "9", 40L);
        key(engine, "9", 41L);
        key(engine, "9", 42L);
        key(engine, "9", 43L);
        key(engine, "9", 44L);
        result = key(engine, "w", 45L);
        check(result.command.count == SoulKeysVimKeymap.MAX_COUNT,
                "motion counts saturate at the documented safe maximum");

        engine.reset();
        key(engine, "g", 50L);
        key(engine, "u", 51L);
        result = key(engine, "u", 52L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "gu".equals(result.command.operator)
                        && "line".equals(result.command.motion)
                        && result.mode == SoulKeysVimEngine.Mode.NORMAL,
                "guu parses as a linewise lowercase operator");

        engine.reset();
        key(engine, "g", 60L);
        key(engine, "U", 61L);
        result = key(engine, "U", 62L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "gU".equals(result.command.operator)
                        && "line".equals(result.command.motion),
                "gUU parses as a linewise uppercase operator");

        engine.reset();
        key(engine, "g", 70L);
        key(engine, "~", 71L);
        result = key(engine, "~", 72L);
        check(result.status == SoulKeysVimEngine.Status.COMMAND
                        && "g~".equals(result.command.operator)
                        && "line".equals(result.command.motion),
                "g~~ parses as a linewise case-toggle operator");
    }

    private static void testTextObjectsAndRegisters() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        key(engine, "d", 1L);
        key(engine, "i", 2L);
        SoulKeysVimEngine.Result result = key(engine, "w", 3L);
        check("operator".equals(result.command.name)
                        && "d".equals(result.command.operator)
                        && "iw".equals(result.command.textObject),
                "diw resolves an inner-word text object under the delete operator");

        engine.reset();
        key(engine, "d", 10L);
        key(engine, "a", 11L);
        result = key(engine, "(", 12L);
        check("a(".equals(result.command.textObject),
                "da( resolves an around-parentheses text object");

        engine.reset();
        key(engine, String.valueOf((char) 34), 20L);
        result = key(engine, "a", 21L);
        check(result.status == SoulKeysVimEngine.Status.PENDING,
                "register prefix waits for a register name");
        key(engine, "y", 22L);
        result = key(engine, "y", 23L);
        check("operator".equals(result.command.name)
                        && "y".equals(result.command.operator)
                        && "line".equals(result.command.motion)
                        && "a".equals(result.command.register),
                "named register prefix applies to the following yank command");

        engine.reset();
        key(engine, "m", 30L);
        result = key(engine, "z", 31L);
        check("set-mark".equals(result.command.name) && "z".equals(result.command.target),
                "mz sets named mark z");
        key(engine, "'", 32L);
        result = key(engine, "z", 33L);
        check("jump-mark-line".equals(result.command.name),
                "apostrophe mark motion jumps to the marked line");
        key(engine, String.valueOf((char) 96), 34L);
        result = key(engine, "z", 35L);
        check("jump-mark-exact".equals(result.command.name),
                "backtick mark motion jumps to the exact marked position");
    }

    private static void testFindReplaceAndSearch() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        key(engine, "f", 1L);
        SoulKeysVimEngine.Result result = key(engine, "x", 2L);
        check("find-character".equals(result.command.name)
                        && "fx".equals(result.command.target),
                "f waits for a target grapheme and emits a find command");

        engine.reset();
        key(engine, "2", 10L);
        key(engine, "r", 11L);
        result = key(engine, "x", 12L);
        check("replace-character".equals(result.command.name)
                        && "x".equals(result.command.target)
                        && result.command.count == 2,
                "2rx replaces two graphemes with the target");

        engine.reset();
        key(engine, "/", 20L);
        key(engine, "h", 21L);
        key(engine, "e", 22L);
        key(engine, "y", 23L);
        result = key(engine, "Enter", 24L);
        check("search-accept-forward".equals(result.command.name)
                        && "hey".equals(result.command.target),
                "/hey Enter accepts a forward search for hey");

        engine.reset();
        key(engine, "?", 30L);
        key(engine, "o", 31L);
        key(engine, "k", 32L);
        key(engine, "Enter", 33L);
        result = engine.dispatch("Enter", 34L);
        check(result.status == SoulKeysVimEngine.Status.INVALID
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL
                        && !engine.hasPending()
                        && engine.pendingSequence().isEmpty(),
                "search acceptance clears its prompt and returns to a clean Normal state");
    }

    private static void testGraphemeAwareSearchEditing() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        engine.dispatch("/", 1L);
        engine.dispatch("e\u0301", 2L);
        check("/e\u0301".equals(engine.pendingSequence()),
                "search appends a complete combining grapheme");
        engine.dispatch("Backspace", 3L);
        check("/".equals(engine.pendingSequence()),
                "search Backspace removes an entire combining grapheme");
        engine.dispatch("👩‍💻", 4L);
        check("/👩‍💻".equals(engine.pendingSequence()),
                "search appends a joined emoji as one grapheme");
        engine.dispatch("Backspace", 5L);
        check("/".equals(engine.pendingSequence()),
                "search Backspace removes a joined emoji as one grapheme");
    }

    private static void testVisualAndCancellation() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        SoulKeysVimEngine.Result result = key(engine, "v", 1L);
        check(result.mode == SoulKeysVimEngine.Mode.VISUAL_CHARACTER,
                "v enters characterwise Visual mode");
        key(engine, "2", 2L);
        result = key(engine, "d", 3L);
        check("operator".equals(result.command.name)
                        && "visual-selection".equals(result.command.motion)
                        && result.command.count == 2
                        && result.command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_CHARACTER,
                "Visual operators receive the typed selection and active count");

        engine.reset();
        key(engine, "V", 10L);
        check(engine.mode() == SoulKeysVimEngine.Mode.VISUAL_LINE,
                "V enters linewise Visual mode");
        result = key(engine, "Esc", 11L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL,
                "Escape exits Visual mode without issuing an edit");

        engine.reset();
        key(engine, "d", 20L);
        result = key(engine, "Esc", 21L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL
                        && !engine.hasPending(),
                "Escape cancels an incomplete operator without executing it");

        engine.reset();
        key(engine, "g", 30L);
        result = key(engine, "z", 31L);
        check(result.status == SoulKeysVimEngine.Status.INVALID
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL,
                "invalid multi-key commands clear pending parser state safely");
    }

    private static void testEscapeIsAlwaysConsumed() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        SoulKeysVimEngine.Result result = key(engine, "Esc", 1L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && result.consumed()
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL,
                "Escape is consumed in idle Normal mode and cannot fall through to LatinIME");

        key(engine, "g", 2L);
        result = key(engine, "Esc", 3L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL
                        && !engine.hasPending(),
                "Escape cancels an incomplete prefix and remains owned by Vim");

        key(engine, "i", 4L);
        result = key(engine, "Esc", 5L);
        check(result.status == SoulKeysVimEngine.Status.CANCELLED
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL,
                "Escape exits Insert mode through the same consumed path");
    }

    private static void testStalePrefixGeneration() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        SoulKeysVimEngine.Result first = key(engine, "g", 10L);
        long oldGeneration = first.pendingGeneration;
        key(engine, "z", 11L);
        SoulKeysVimEngine.Result replacement = key(engine, "g", 12L);
        check("g".equals(replacement.pendingSequence)
                        && replacement.pendingGeneration != oldGeneration
                        && replacement.pendingGeneration == engine.pendingGeneration(),
                "a replacement pending prefix receives a distinct timeout generation");
    }

    private static void testPrefixesAndTimeout() {
        SoulKeysVimEngine engine = new SoulKeysVimEngine();
        key(engine, "g", 1L);
        SoulKeysVimEngine.Result result = key(engine, "g", 2L);
        check("gg".equals(result.command.motion),
                "gg is parsed as one complete document motion");

        engine.reset();
        key(engine, "g", 10L);
        key(engine, "u", 11L);
        result = key(engine, "w", 12L);
        check("gu".equals(result.command.operator)
                        && "w".equals(result.command.motion),
                "guw parses the lowercase case operator through the independent grammar");

        engine.reset();
        key(engine, "d", 20L);
        check(!engine.expire(100L, SoulKeysVimKeymap.PREFIX_TIMEOUT_MS),
                "operator state does not expire before the configured timeout");
        check(engine.expire(2000L, SoulKeysVimKeymap.PREFIX_TIMEOUT_MS)
                        && engine.mode() == SoulKeysVimEngine.Mode.NORMAL
                        && !engine.hasPending(),
                "an abandoned operator expires without applying a command");

        engine.reset();
        key(engine, "2", 30L);
        key(engine, "g", 31L);
        result = key(engine, "j", 32L);
        check("gj".equals(result.command.motion) && result.command.count == 2,
                "2gj preserves the count across a g-prefixed motion");

        engine.reset();
        key(engine, "g", 40L);
        key(engine, "U", 41L);
        result = key(engine, "e", 42L);
        check("gU".equals(result.command.operator) && "e".equals(result.command.motion),
                "gU composes as an independent operator followed by its motion");

        engine.reset();
        key(engine, "d", 43L);
        key(engine, "g", 44L);
        result = key(engine, "u", 45L);
        check(result.status == SoulKeysVimEngine.Status.INVALID,
                "an operator cannot be nested inside a second g-prefixed operator");

        for (String sequence : new String[] {
                "[(", "[{", "])", "]}", "[m", "[M", "]m", "]M"
        }) {
            engine.reset();
            key(engine, sequence.substring(0, 1), 48L);
            SoulKeysVimEngine.Result blockMotion =
                    key(engine, sequence.substring(1), 49L);
            check(blockMotion.command != null && "motion".equals(blockMotion.command.name)
                            && sequence.equals(blockMotion.command.motion),
                    sequence + " is parsed as a complete unmatched-block motion");
        }

        engine.reset();
        key(engine, "g", 50L);
        result = key(engine, "*", 51L);
        check("search-word-forward-partial".equals(result.command.name),
                "g* parses as a partial-word search command");
        engine.reset();
        key(engine, "g", 52L);
        result = key(engine, "#", 53L);
        check("search-word-backward-partial".equals(result.command.name),
                "g# parses as a backward partial-word search command");

        engine.reset();
        key(engine, "g", 54L);
        result = key(engine, "n", 55L);
        check("search-match-select-forward".equals(result.command.name),
                "gn parses as a Visual match-selection command");
        engine.reset();
        key(engine, "v", 56L);
        key(engine, "g", 57L);
        result = key(engine, "N", 58L);
        check("search-match-extend-backward".equals(result.command.name)
                        && result.command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_CHARACTER,
                "gN in Visual mode parses as a backward selection extension");
        engine.reset();
        key(engine, "d", 59L);
        key(engine, "g", 60L);
        result = key(engine, "n", 61L);
        check("d".equals(result.command.operator) && "gn".equals(result.command.motion),
                "dgn parses as an operator applied to the next search match");
    }
}
