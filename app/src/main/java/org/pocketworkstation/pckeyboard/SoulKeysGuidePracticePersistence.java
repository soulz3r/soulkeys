package org.pocketworkstation.pckeyboard;

/** Saves practice text, cursor state and command trace across page-cache eviction. */
final class SoulKeysGuidePracticePersistence {
    private final SoulKeysSettingsActivity host;

    SoulKeysGuidePracticePersistence(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    private String key(boolean emacs, String command) {
        String normalized = SoulKeysKeymap.normalizeCommand(command);
        return "soulkeys_guide_practice_v1_"
                + (emacs ? "emacs_" : "readline_")
                + (normalized == null ? "unknown" : normalized);
    }

    void restore(boolean emacs, String command, SoulKeysGuidePractice.Scenario scenario,
            SoulKeysGuidePracticeEditText input, SoulKeysGuidePractice.Trace trace) {
        String base = key(emacs, command);
        String savedText = host.prefs.getString(base + "_text", null);
        if (savedText == null || savedText.length() > 8192) {
            input.resetPracticeState(scenario.before);
            return;
        }
        input.restorePracticeState(savedText,
                host.prefs.getInt(base + "_selection_start", scenario.before.selectionStart),
                host.prefs.getInt(base + "_selection_end", scenario.before.selectionEnd),
                host.prefs.getString(base + "_trace", ""));
    }

    void save(boolean emacs, String command,
            SoulKeysGuidePracticeEditText input, SoulKeysGuidePractice.Trace trace) {
        String text = input.getText() == null ? "" : input.getText().toString();
        if (text.length() > 8192) return;
        String base = key(emacs, command);
        host.prefs.edit()
                .putString(base + "_text", text)
                .putInt(base + "_selection_start", Math.max(0, input.getSelectionStart()))
                .putInt(base + "_selection_end", Math.max(0, input.getSelectionEnd()))
                .putString(base + "_trace", trace.snapshot())
                .apply();
    }

    void clear(boolean emacs, String command) {
        String base = key(emacs, command);
        host.prefs.edit().remove(base + "_text")
                .remove(base + "_selection_start")
                .remove(base + "_selection_end")
                .remove(base + "_trace")
                .apply();
    }
}
