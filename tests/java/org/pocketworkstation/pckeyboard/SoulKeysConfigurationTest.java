package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysConfigurationTest {
    private static void testEditorModeDefaults() {
        check(SoulKeysModes.EditorEngine.defaultEngine()
                        == SoulKeysModes.EditorEngine.READLINE,
                "Readline must be the default editing engine");
        check(SoulKeysModes.EditorEngine.fromStorage("readline")
                        == SoulKeysModes.EditorEngine.READLINE,
                "saved Readline mode must remain Readline");
        check(SoulKeysModes.EditorEngine.fromStorage("default")
                        == SoulKeysModes.EditorEngine.STANDARD,
                "an explicitly saved legacy Standard choice must remain Standard");
        check(SoulKeysModes.EditorEngine.fromStorage("emacs")
                        == SoulKeysModes.EditorEngine.READLINE,
                "legacy Emacs selections must fall back to Readline");
        check(SoulKeysModes.EditorEngine.fromStorage("vim")
                        == SoulKeysModes.EditorEngine.READLINE,
                "legacy Vim selections must fall back to Readline");
        check(!SoulKeysModes.EditorEngine.EMACS.isAvailable()
                        && !SoulKeysModes.EditorEngine.VIM.isAvailable()
                        && SoulKeysModes.EditorEngine.normalizeForApplication(
                                SoulKeysModes.EditorEngine.EMACS)
                                == SoulKeysModes.EditorEngine.READLINE
                        && SoulKeysModes.EditorEngine.normalizeForApplication(
                                SoulKeysModes.EditorEngine.VIM)
                                == SoulKeysModes.EditorEngine.READLINE,
                "deferred engine identifiers remain in source but are unavailable to the app");
        java.util.HashMap<String, String> oldEmacsProfile =
                new java.util.HashMap<String, String>();
        oldEmacsProfile.put("editor_engine", "emacs");
        java.util.HashMap<String, String> oldVimProfile =
                new java.util.HashMap<String, String>();
        oldVimProfile.put("editor_engine", "vim");
        check(SoulKeysProfile.fromMap(oldEmacsProfile).getEditorEngine()
                        == SoulKeysModes.EditorEngine.READLINE
                        && SoulKeysProfile.fromMap(oldVimProfile).getEditorEngine()
                                == SoulKeysModes.EditorEngine.READLINE,
                "imported profiles cannot reactivate deferred engines");
        check(SoulKeysProfile.fromMap(new java.util.HashMap<String, String>())
                        .getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                "a profile without an editor mode must inherit the Readline default");
    }

    private static void testKeyboardLayoutSeparation() {
        check(SoulKeysModes.KeyboardLayout.fromStorage("standard")
                        == SoulKeysModes.KeyboardLayout.STANDARD,
                "Standard QWERTY layout preference must resolve independently");
        check(SoulKeysModes.KeyboardLayout.fromStorage("terminal")
                        == SoulKeysModes.KeyboardLayout.TERMINAL,
                "Terminal layout preference must remain independently selectable");
        check(SoulKeysModes.KeyboardLayout.fromStorage(null)
                        == SoulKeysModes.KeyboardLayout.TERMINAL,
                "Existing installs without a saved layout must retain the Terminal layout");
        check(SoulKeysModes.EditorEngine.defaultEngine()
                        == SoulKeysModes.EditorEngine.READLINE,
                "Changing the keyboard layout must not change the default editing engine");
        check(SoulKeysModes.EditorEngine.fromStorage("vim")
                        == SoulKeysModes.EditorEngine.READLINE,
                "The dormant Vim identifier must not be restored as an active setting");
    }

    private static void testBackupIntegerValidation() {
        check(SoulKeysBackupIntegerValidator.isValid(Integer.valueOf(0)),
                "JSON integer zero must be accepted");
        check(SoulKeysBackupIntegerValidator.isValid(Long.valueOf(Integer.MAX_VALUE)),
                "the largest signed 32-bit integer must be accepted");
        check(SoulKeysBackupIntegerValidator.isValid(Long.valueOf(Integer.MIN_VALUE)),
                "the smallest signed 32-bit integer must be accepted");
        check(SoulKeysBackupIntegerValidator.isValid(Double.valueOf(42.0)),
                "an exactly integral JSON number must be accepted");
        check(!SoulKeysBackupIntegerValidator.isValid(Double.valueOf(42.5)),
                "fractional JSON numbers must not be silently truncated");
        check(!SoulKeysBackupIntegerValidator.isValid(Double.valueOf(Double.NaN)),
                "NaN must not be accepted as an integer preference");
        check(!SoulKeysBackupIntegerValidator.isValid(Double.valueOf(Double.POSITIVE_INFINITY)),
                "positive infinity must not be accepted as an integer preference");
        check(!SoulKeysBackupIntegerValidator.isValid(Double.valueOf(Double.NEGATIVE_INFINITY)),
                "negative infinity must not be accepted as an integer preference");
        check(!SoulKeysBackupIntegerValidator.isValid(Long.valueOf((long) Integer.MAX_VALUE + 1L)),
                "values above signed 32-bit range must be rejected");
        check(!SoulKeysBackupIntegerValidator.isValid(Long.valueOf((long) Integer.MIN_VALUE - 1L)),
                "values below signed 32-bit range must be rejected");
        check(!SoulKeysBackupIntegerValidator.isValid(null),
                "missing JSON numeric values must not be accepted");
    }

    private static void testCharacterPanelCatalog() {
        check(SoulKeysCharacterPanel.size() >= 32,
                "the Standard character picker must contain a useful range of characters");
        String[] labels = SoulKeysCharacterPanel.labels();
        check(labels.length == SoulKeysCharacterPanel.size(),
                "every character choice must have a matching readable label");
        java.util.HashSet<String> unique = new java.util.HashSet<String>();
        for (int i = 0; i < labels.length; i++) {
            String character = SoulKeysCharacterPanel.characterAt(i);
            check(labels[i] != null && !labels[i].trim().isEmpty(),
                    "every character choice must have a visible label");
            check(character != null && !character.isEmpty()
                            && character.codePointCount(0, character.length()) == 1,
                    "every picker item must insert exactly one Unicode code point");
            check(unique.add(character),
                    "the character picker must not contain duplicate entries");
        }
        check("Ω".equals(SoulKeysCharacterPanel.characterAt(24))
                        && "₹".equals(SoulKeysCharacterPanel.characterAt(37)),
                "the character picker must include Greek and currency symbols");
        check("".equals(SoulKeysCharacterPanel.characterAt(-1))
                        && "".equals(SoulKeysCharacterPanel.characterAt(labels.length)),
                "invalid character-picker indices must be safe no-ops");
        String[] copy = SoulKeysCharacterPanel.labels();
        copy[0] = "corrupted";
        check("©  Copyright".equals(SoulKeysCharacterPanel.labels()[0]),
                "callers must not be able to mutate the shared character labels");
        check(SoulKeysModes.KEYCODE_CHARACTER_PANEL == -29002,
                "character-picker keycode must be stable and distinct from the mode line");
    }

    static void run() {
        testEditorModeDefaults();
        testKeyboardLayoutSeparation();
        testBackupIntegerValidation();
        testCharacterPanelCatalog();
    }
}
