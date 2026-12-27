package org.pocketworkstation.pckeyboard;

/** Runs the focused Emacs command-executor behavioral suites. */
public final class SoulKeysEmacsCommandExecutorTest {
    public static void main(String[] args) {
        SoulKeysEmacsNavigationTest.run();
        SoulKeysEmacsRegionTest.run();
        SoulKeysEmacsEditingTest.run();
        SoulKeysEmacsSearchTest.run();
        System.out.println("SoulKeys Emacs executor tests passed.");
    }

    private SoulKeysEmacsCommandExecutorTest() {
    }
}
