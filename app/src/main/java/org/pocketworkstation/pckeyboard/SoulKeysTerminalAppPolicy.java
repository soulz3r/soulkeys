package org.pocketworkstation.pckeyboard;

import java.util.Locale;

/**
 * Conservative per-input-session policy for terminal and command-style applications.
 *
 * A raw TYPE_NULL input field is a strong terminal signal. Package markers cover
 * terminal apps whose editors expose a regular text input type.
 */
public final class SoulKeysTerminalAppPolicy {
    public static final String ALLOW_READLINE_KEY =
            "soulkeys_terminal_apps_allow_readline";
    public static final String ALLOW_SUGGESTIONS_KEY =
            "soulkeys_terminal_apps_allow_suggestions";

    private static final String[] PACKAGE_MARKERS = {
        "termux", "terminal", "androidterm", "connectbot", "juicessh",
        "termone", "terminus", "termius", "shell", "commandline",
        "emacs", "neovim", "nvim"
    };

    private SoulKeysTerminalAppPolicy() {
    }

    public static boolean isTerminalApp(String packageName, int inputType) {
        if (inputType == 0) return true;
        if (packageName == null || packageName.trim().isEmpty()) return false;

        String normalized = packageName.trim().toLowerCase(Locale.ROOT);
        for (String marker : PACKAGE_MARKERS) {
            if (normalized.contains(marker)) return true;
        }
        return normalized.contains(".vim") || normalized.endsWith("vim");
    }

    public static boolean isReadlineAllowed(
            boolean terminalApp, boolean allowInTerminalApps) {
        return !terminalApp || allowInTerminalApps;
    }

    public static boolean areSuggestionsAllowed(
            boolean terminalApp, boolean allowInTerminalApps) {
        return !terminalApp || allowInTerminalApps;
    }

    public static String effectiveEditorMode(
            boolean terminalApp, boolean readlineAllowed, String configuredMode) {
        if (terminalApp) return readlineAllowed ? "readline" : "default";
        return configuredMode == null || configuredMode.trim().isEmpty()
                ? "default" : configuredMode;
    }
}
