package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.Toast;
import android.graphics.Typeface;

/** Lesson-aware custom binding actions shared by the Emacs guide and Settings. */
final class SoulKeysSettingsKeybindingActions {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsKeybindingActions(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void promptForCommand(String command, String currentShortcut) {
        EditText shortcut = new EditText(host);
        shortcut.setSingleLine(true);
        shortcut.setText(currentShortcut == null ? "" : currentShortcut);
        shortcut.setSelection(shortcut.getText().length());
        shortcut.setTextColor(host.textColor());
        shortcut.setHintTextColor(host.mutedColor());
        shortcut.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        shortcut.setHint("C-b, M-f, or C-x C-x");
        new AlertDialog.Builder(host)
                .setTitle("Shortcut for " + command.replace('-', ' '))
                .setMessage("This adds or updates a custom shortcut for the selected command. Existing shortcuts remain available unless you disable or remove them.")
                .setView(shortcut)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save shortcut", (dialog, which) -> {
                    String normalized = SoulKeysKeymap.normalizeShortcut(
                            shortcut.getText().toString());
                    if (normalized == null) {
                        Toast.makeText(host, "Use a shortcut such as C-b or C-x C-x.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String conflict = SoulKeysKeymap.bindingConflict(
                            SoulKeysKeymapStore.customBindings(host.prefs), normalized);
                    if (conflict != null || !SoulKeysKeymap.isValidBinding(normalized, command)) {
                        Toast.makeText(host, conflict == null
                                ? "That command or shortcut is not supported."
                                : conflict, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!SoulKeysKeymapStore.setBinding(host.prefs, normalized, command)) {
                        Toast.makeText(host, "Could not save the shortcut.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    host.renderPage(host.currentPage);
                }).show();
    }

    void disable(String shortcut) {
        new AlertDialog.Builder(host)
                .setTitle("Disable " + shortcut + "?")
                .setMessage("This creates a disabled override for this exact shortcut. The command remains documented and can be restored later.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Disable", (dialog, which) -> {
                    if (!SoulKeysKeymapStore.setBinding(
                            host.prefs, shortcut, SoulKeysKeymap.DISABLED)) {
                        Toast.makeText(host, "Could not disable this shortcut.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    host.renderPage(host.currentPage);
                }).show();
    }

    void restore(String shortcut) {
        SoulKeysKeymapStore.removeBinding(host.prefs, shortcut);
        host.renderPage(host.currentPage);
    }

    void restoreCommand(String command) {
        String normalizedCommand = SoulKeysKeymap.normalizeCommand(command);
        if (normalizedCommand == null) return;

        java.util.Map<String, String> defaults = SoulKeysKeymap.defaultBindings();
        java.util.Map<String, String> custom =
                SoulKeysKeymapStore.customBindings(host.prefs);
        java.util.LinkedHashSet<String> shortcuts = new java.util.LinkedHashSet<String>();

        for (java.util.Map.Entry<String, String> entry : defaults.entrySet()) {
            if (normalizedCommand.equals(
                    SoulKeysKeymap.normalizeCommand(entry.getValue()))
                    && custom.containsKey(entry.getKey())) {
                shortcuts.add(entry.getKey());
            }
        }
        for (java.util.Map.Entry<String, String> entry : custom.entrySet()) {
            if (normalizedCommand.equals(
                    SoulKeysKeymap.normalizeCommand(entry.getValue()))) {
                shortcuts.add(entry.getKey());
            }
        }
        for (String shortcut : shortcuts) {
            SoulKeysKeymapStore.removeBinding(host.prefs, shortcut);
        }
        host.renderPage(host.currentPage);
    }
}
