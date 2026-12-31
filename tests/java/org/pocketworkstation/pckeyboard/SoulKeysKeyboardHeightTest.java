package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysKeyboardHeightTest {
    private SoulKeysKeyboardHeightTest() {
    }

    static void run() {
        check(SoulKeysKeyboardHeight.forOrientation(false, "30", "42") == 30,
                "portrait uses the portrait keyboard-height preference");
        check(SoulKeysKeyboardHeight.forOrientation(true, "30", "42") == 42,
                "landscape uses the independent landscape keyboard-height preference");
        check(SoulKeysKeyboardHeight.forOrientation(true, "42", "38%") == 38,
                "height resolution accepts legacy percent-suffixed profile values");
        check(SoulKeysKeyboardHeight.forOrientation(false, "10", "45") == 20
                        && SoulKeysKeyboardHeight.forOrientation(true, "30", "80") == 45,
                "keyboard height remains inside the Settings slider's 20 to 45 percent range");
        check(SoulKeysKeyboardHeight.forOrientation(false, null, "42") == 30
                        && SoulKeysKeyboardHeight.forOrientation(true, "30", null) == 30
                        && SoulKeysKeyboardHeight.normalize("invalid") == 30,
                "missing or malformed height values fall back to the visible 30 percent default");
    }
}
