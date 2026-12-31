"""Focused keyboard switcher preparation."""

from .common import *


def prepare_keyboard_switcher(java_dir: Path) -> None:
    switcher = java_dir / "org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
    text = switcher.read_text(encoding="utf-8")
    
    theme_pattern = re.compile(
        r"    private static final int\[\] THEMES = new int\[\] \{.*?\n    \};",
        re.DOTALL,
    )
    text, count = theme_pattern.subn(
        "    // SoulKeys uses the Gingerbread keycap renderer with SoulKeys-owned sizing and feedback.\n"
        "    private static final int[] THEMES = new int[] { R.layout.input_gingerbread };",
        text,
    )
    if count != 1:
        fail("Could not reduce KeyboardSwitcher to the single SoulKeys renderer")
    
    text, count = re.subn(
        r"private void updateSettingsKeyState\(SharedPreferences prefs\) \{.*?\n    \}",
        "private void updateSettingsKeyState(SharedPreferences prefs) {\n"
        "        // Settings are managed by the SoulKeys app, not an in-keyboard key.\n"
        "        mHasSettingsKey = false;\n"
        "    }",
        text,
        count=1,
        flags=re.DOTALL,
    )
    if count != 1:
        fail("Could not disable the legacy in-keyboard settings key")
    
    compact_constant = "    private static final int KBD_COMPACT_FN = R.xml.kbd_compact_fn;\n"
    if text.count(compact_constant) != 1:
        fail("Could not locate compact Fn resource constant")
    compact_selector = """    private int compactKeyboardXml() {
        return R.xml.kbd_compact_seventh;
    }

    private int fullTerminalKeyboardXml() {
        return R.xml.kbd_full_seventh;
    }

    """
    text = text.replace(compact_constant, compact_constant + "\n" + compact_selector)
    old_compact_choice = "return new KeyboardId(mFullMode == 1 ? KBD_COMPACT : KBD_FULL,"
    if text.count(old_compact_choice) != 1:
        fail("Could not locate compact keyboard resource selection")
    text = text.replace(old_compact_choice,
            "return new KeyboardId(mFullMode == 1 ? compactKeyboardXml() : fullTerminalKeyboardXml(),")
    
    old_listener = """        } else if (LatinIMESettings.PREF_SETTINGS_KEY.equals(key)) {
            updateSettingsKeyState(sharedPreferences);
            recreateInputView();
        }"""
    new_listener = """        } else if ("settings_height_portrait".equals(key)
                || "settings_height_landscape".equals(key)
                || "soulkeys_mode_line_height".equals(key)
                || SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY.equals(key)) {
            mKeyboards.clear();
            setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);
            mInputMethodService.updateSoulKeysModeLine();
        } else if (key != null && (key.startsWith("soulkeys_mode_line_")
                || "soulkeys_reduce_motion".equals(key)
                || "soulkeys_motion_speed".equals(key))) {
            mInputMethodService.updateSoulKeysModeLine();
        } else if (SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)) {
            mKeyboards.clear();
            setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);
            mInputMethodService.updateSoulKeysModeLine();
        } else if (LatinIMESettings.PREF_SETTINGS_KEY.equals(key)) {
            updateSettingsKeyState(sharedPreferences);
            recreateInputView();
        }"""
    if text.count(old_listener) != 1:
        fail("Could not add live mode-line layout switching")
    text = text.replace(old_listener, new_listener)
    switcher.write_text(text, encoding="utf-8")
