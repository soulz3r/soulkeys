package org.pocketworkstation.pckeyboard;

final class SoulKeysTerminalAppPolicyTest {
    private SoulKeysTerminalAppPolicyTest() {
    }

    static void run() {
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("com.termux", 1),
                "Termux is detected even when it exposes a text input type");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("jackpal.androidterm", 1),
                "Android Terminal is detected");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("com.sonelli.juicessh", 1),
                "SSH terminal apps are detected");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("org.gnu.emacs", 1),
                "Emacs ports are detected");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("com.soulz3r.nvimandroid", 1),
                "Neovim Android packages are detected");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("dev.example.shellclient", 1),
                "Other shell and command-style apps are detected");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("dev.example.unknown", 0),
                "Raw TYPE_NULL fields are detected even when the package is unfamiliar");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isTerminalApp("", 0),
                "TYPE_NULL is recognized without a package name");

        SoulKeysTestSupport.check(
                !SoulKeysTerminalAppPolicy.isTerminalApp(
                        "com.google.android.apps.messaging", 1),
                "ordinary messaging fields are not treated as terminal apps");
        SoulKeysTestSupport.check(
                !SoulKeysTerminalAppPolicy.isTerminalApp("dev.example.notes", 1),
                "ordinary note editors are not treated as terminal apps");

        SoulKeysTestSupport.check(
                !SoulKeysTerminalAppPolicy.isReadlineAllowed(true, false),
                "Readline is disabled in detected terminal apps by default");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isReadlineAllowed(true, true),
                "Readline can be explicitly enabled in terminal apps");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.isReadlineAllowed(false, false),
                "normal apps keep their configured editing engine");

        SoulKeysTestSupport.check(
                !SoulKeysTerminalAppPolicy.areSuggestionsAllowed(true, false),
                "suggestions are disabled in detected terminal apps by default");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.areSuggestionsAllowed(true, true),
                "suggestions can be explicitly enabled in terminal apps");
        SoulKeysTestSupport.check(
                SoulKeysTerminalAppPolicy.areSuggestionsAllowed(false, false),
                "normal apps are not affected by terminal suggestion settings");

        SoulKeysTestSupport.check(
                "default".equals(SoulKeysTerminalAppPolicy.effectiveEditorMode(
                        true, false, "readline")),
                "terminal sessions use Standard editing unless Readline is enabled");
        SoulKeysTestSupport.check(
                "readline".equals(SoulKeysTerminalAppPolicy.effectiveEditorMode(
                        true, true, "default")),
                "terminal Readline opt-in selects Readline even when the global engine is Standard");
        SoulKeysTestSupport.check(
                "default".equals(SoulKeysTerminalAppPolicy.effectiveEditorMode(
                        true, false, "readline")),
                "terminal sessions suppress a globally selected Readline engine by default");
        SoulKeysTestSupport.check(
                "readline".equals(SoulKeysTerminalAppPolicy.effectiveEditorMode(
                        false, true, "readline")),
                "normal sessions retain their selected editing mode");
    }
}
