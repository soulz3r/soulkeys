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
                || "settings_height_landscape".equals(key)) {
            // The resolver clears the cache only when the selected percentage changes.
            setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);
            mInputMethodService.updateSoulKeysModeLine();
        } else if ("soulkeys_mode_line_height".equals(key)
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

    height_helper_anchor = "    public void setKeyboardMode(int mode, int imeOptions, boolean enableVoice) {"
    height_helper = """    private void updateSoulKeysKeyboardHeightPercent() {
        if (mInputMethodService == null || LatinIME.sKeyboardSettings == null) return;
        android.content.SharedPreferences heightPreferences =
                android.preference.PreferenceManager.getDefaultSharedPreferences(
                        mInputMethodService);
        boolean landscape = mInputMethodService.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        int nextHeightPercent = SoulKeysKeyboardHeight.forOrientation(
                landscape,
                heightPreferences.getString("settings_height_portrait", "30"),
                heightPreferences.getString("settings_height_landscape", "30"));
        if (Math.abs(LatinIME.sKeyboardSettings.keyboardHeightPercent
                - nextHeightPercent) < 0.01f) return;

        LatinIME.sKeyboardSettings.keyboardHeightPercent = nextHeightPercent;
        mKeyboards.clear();
        if (mSymbolsId != null) {
            KeyboardId previous = mSymbolsId;
            mSymbolsId = new KeyboardId(previous.mXml, previous.mKeyboardMode,
                    previous.mEnableShiftLock, previous.mHasVoice);
        }
        if (mSymbolsShiftedId != null) {
            KeyboardId previous = mSymbolsShiftedId;
            mSymbolsShiftedId = new KeyboardId(previous.mXml, previous.mKeyboardMode,
                    previous.mEnableShiftLock, previous.mHasVoice);
        }
    }

"""
    if text.count(height_helper_anchor) != 1:
        fail("Could not locate KeyboardSwitcher.setKeyboardMode for SoulKeys height integration")
    text = text.replace(height_helper_anchor, height_helper + height_helper_anchor)

    private_mode_anchor = """    private void setKeyboardMode(int mode, int imeOptions, boolean enableVoice,
            boolean isSymbols) {
        if (mInputView == null)"""
    private_mode_replacement = """    private void setKeyboardMode(int mode, int imeOptions, boolean enableVoice,
            boolean isSymbols) {
        updateSoulKeysKeyboardHeightPercent();
        if (mInputView == null)"""
    if text.count(private_mode_anchor) != 1:
        fail("Could not apply the orientation-specific keyboard height before keyboard construction")
    text = text.replace(private_mode_anchor, private_mode_replacement)

    switcher.write_text(text, encoding="utf-8")
