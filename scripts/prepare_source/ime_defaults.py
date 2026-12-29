"""Focused ime defaults preparation."""

from .common import *


def prepare_ime_defaults(java_dir: Path) -> None:
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    ime_text = ime.read_text(encoding="utf-8")
    
    old_voice = '''        final String voiceMode = sp.getString(PREF_VOICE_MODE,
                getString(R.string.voice_mode_main));'''
    new_voice = '''        final String voiceMode = sp.getString(PREF_VOICE_MODE,
                getString(R.string.voice_mode_off));'''
    if ime_text.count(old_voice) != 1:
        fail("Could not disable default voice input")
    ime_text = ime_text.replace(old_voice, new_voice)
    
    old_quick_fixes = "        mQuickFixes = sp.getBoolean(PREF_QUICK_FIXES, true);"
    new_quick_fixes = (
        "        mQuickFixes = sp.getBoolean(PREF_QUICK_FIXES, "
        "mResources.getBoolean(R.bool.default_quick_fixes));"
    )
    if ime_text.count(old_quick_fixes) != 1:
        fail("Could not set quick-fix default from SoulKeys resources")
    ime_text = ime_text.replace(old_quick_fixes, new_quick_fixes)
    
    old_options = '''    private void onOptionKeyPressed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Input method selector is available as a button in the soft key area, so just launch
            // HK settings directly. This also works around the alert dialog being clipped
            // in Android O.
            startActivity(new Intent(this, LatinIMESettings.class));
        } else {
            // Show an options menu with choices to change input method or open HK settings.
            if (!isShowingOptionDialog()) {
                 showOptionsMenu();
            }
        }
    }'''
    new_options = '''    private void onOptionKeyPressed() {
        // SoulKeys does not expose the upstream preference screens.
        showInputMethodPicker();
    }'''
    if ime_text.count(old_options) != 1:
        fail("Could not remove the legacy in-keyboard options menu")
    ime_text = ime_text.replace(old_options, new_options)
    ime.write_text(ime_text, encoding="utf-8")
