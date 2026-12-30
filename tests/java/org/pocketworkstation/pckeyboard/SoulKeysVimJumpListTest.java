package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

/** Behavioral tests for bounded Vim jump-list navigation and edit adjustment. */
final class SoulKeysVimJumpListTest {
    private SoulKeysVimJumpListTest() {
    }

    static void run() {
        testBackwardAndForwardNavigation();
        testBranchAfterBackwardJump();
        testEditAdjustment();
        testBoundedHistory();
    }

    private static void testBackwardAndForwardNavigation() {
        SoulKeysVimJumpList jumps = new SoulKeysVimJumpList();
        jumps.recordJump(10, 20);
        check(jumps.size() == 2 && jumps.older() == 10,
                "Ctrl-O traverses from the jump destination to its origin");
        check(jumps.newer() == 20,
                "Ctrl-I traverses forward to the jump destination");
        check(jumps.newer() == null && jumps.older() == 10,
                "jump-list boundaries return no location rather than wrapping");
    }

    private static void testBranchAfterBackwardJump() {
        SoulKeysVimJumpList jumps = new SoulKeysVimJumpList();
        jumps.recordJump(10, 20);
        jumps.recordJump(20, 30);
        check(jumps.older() == 20 && jumps.older() == 10,
                "multiple jumps retain chronological locations");
        jumps.recordJump(10, 40);
        check(jumps.snapshot().equals(java.util.Arrays.asList(10, 40)),
                "a new jump after Ctrl-O discards the obsolete forward branch");
        check(jumps.older() == 10 && jumps.newer() == 40,
                "the new branch remains traversable in both directions");
    }

    private static void testEditAdjustment() {
        SoulKeysVimJumpList jumps = new SoulKeysVimJumpList();
        jumps.recordJump(2, 8);
        jumps.recordJump(8, 12);
        jumps.adjustEdit(4, 9, 2);
        check(jumps.snapshot().equals(java.util.Arrays.asList(2, 4, 9)),
                "locations inside deleted text collapse and later offsets shift");
    }

    private static void testBoundedHistory() {
        SoulKeysVimJumpList jumps = new SoulKeysVimJumpList();
        for (int i = 0; i < SoulKeysVimJumpList.MAX_ENTRIES + 10; i++) {
            jumps.recordJump(i * 2, i * 2 + 1);
        }
        check(jumps.size() == SoulKeysVimJumpList.MAX_ENTRIES,
                "the jump list enforces its memory-bounded entry limit");
        check(jumps.newer() == null && jumps.older() != null,
                "the newest retained location remains the current list position");
    }
}
