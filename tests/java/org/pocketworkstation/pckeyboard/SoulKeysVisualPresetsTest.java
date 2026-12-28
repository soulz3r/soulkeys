package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysVisualPresetsTest {
    private SoulKeysVisualPresetsTest() { }

    static void run() {
        SoulKeysVisualPresets.KeyAppearance[] keys =
                SoulKeysVisualPresets.keyAppearances();
        SoulKeysVisualPresets.PopupAppearance[] popups =
                SoulKeysVisualPresets.popupAppearances();
        SoulKeysVisualPresets.PressMotion[] presses =
                SoulKeysVisualPresets.pressMotions();
        SoulKeysVisualPresets.PopupMotion[] motions =
                SoulKeysVisualPresets.popupMotions();
        check(keys.length >= 6, "key appearance presets need a useful independent catalog");
        check(popups.length >= 6, "popup appearance presets need a useful independent catalog");
        check(presses.length >= 6, "keypress presets need a useful independent catalog");
        check(motions.length >= 6, "popup motion presets need a useful independent catalog");
        verifyUnique(keys);
        verifyUnique(popups);
        verifyUnique(presses);
        verifyUnique(motions);

        for (SoulKeysVisualPresets.KeyAppearance preset : keys) {
            check(SoulKeysTheme.isValid(preset.theme),
                    "key preset must reference a valid theme: " + preset.id);
            check(preset.fillOpacity >= 0 && preset.fillOpacity <= 100,
                    "key fill opacity must remain normalized");
            check(preset.radius >= 0 && preset.radius <= 24,
                    "key radius must remain bounded");
            check(preset.borderWidth >= 0 && preset.borderWidth <= 4,
                    "key border width must remain bounded");
        }
        for (SoulKeysVisualPresets.PopupAppearance preset : popups) {
            check(preset.opacity >= 20 && preset.opacity <= 100,
                    "popup opacity must remain usable");
            check(preset.borderWidth >= 0 && preset.borderWidth <= 3,
                    "popup border width must remain bounded");
            check(preset.width >= 0 && preset.width <= 96,
                    "popup width must remain bounded");
            check(preset.height >= 32 && preset.height <= 72,
                    "popup height must remain bounded");
        }
        for (SoulKeysVisualPresets.PressMotion preset : presses) {
            check(SoulKeysInteractionMotion.isPressStyle(preset.style),
                    "keypress preset must reference a real motion: " + preset.id);
        }
        for (SoulKeysVisualPresets.PopupMotion preset : motions) {
            check(SoulKeysInteractionMotion.isPopupEntryStyle(preset.entry),
                    "popup preset must reference a real entry motion: " + preset.id);
            check(SoulKeysInteractionMotion.isPopupExitStyle(preset.exit),
                    "popup preset must reference a real exit motion: " + preset.id);
            check(preset.entryDuration >= 60 && preset.entryDuration <= 400
                            && preset.exitDuration >= 60 && preset.exitDuration <= 400,
                    "popup transition durations must be bounded");
            check(SoulKeysInteractionMotion.isEasingStyle(preset.easing),
                    "popup preset must reference a supported easing curve: " + preset.id);
        }
        for (SoulKeysVisualPresets.Complete preset : SoulKeysVisualPresets.complete()) {
            check(SoulKeysVisualPresets.keyAppearance(preset.keyAppearance) != null,
                    "complete preset must select a key appearance");
            check(SoulKeysVisualPresets.pressMotion(preset.pressMotion) != null,
                    "complete preset must select a press motion");
            check(SoulKeysVisualPresets.popupAppearance(preset.popupAppearance) != null,
                    "complete preset must select a popup appearance");
            check(SoulKeysVisualPresets.popupMotion(preset.popupMotion) != null,
                    "complete preset must select a popup motion");
        }
    }

    private static void verifyUnique(SoulKeysVisualPresets.KeyAppearance[] values) {
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (SoulKeysVisualPresets.KeyAppearance value : values)
            check(ids.add(value.id), "duplicate key appearance preset: " + value.id);
    }

    private static void verifyUnique(SoulKeysVisualPresets.PopupAppearance[] values) {
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (SoulKeysVisualPresets.PopupAppearance value : values)
            check(ids.add(value.id), "duplicate popup appearance preset: " + value.id);
    }

    private static void verifyUnique(SoulKeysVisualPresets.PressMotion[] values) {
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (SoulKeysVisualPresets.PressMotion value : values)
            check(ids.add(value.id), "duplicate press motion preset: " + value.id);
    }

    private static void verifyUnique(SoulKeysVisualPresets.PopupMotion[] values) {
        java.util.HashSet<String> ids = new java.util.HashSet<String>();
        for (SoulKeysVisualPresets.PopupMotion value : values)
            check(ids.add(value.id), "duplicate popup motion preset: " + value.id);
    }
}
