"""Suggestion component Settings, reset and persistence checks."""

from .common import *

settings_mode_line = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
).read_text(encoding="utf-8")
settings_activity = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")
settings_controls = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsControls.java"
).read_text(encoding="utf-8")
profile_store = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
).read_text(encoding="utf-8")
backup = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
).read_text(encoding="utf-8")
presets = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePresets.java"
).read_text(encoding="utf-8")
suggestion_presentation = (
    base / "scripts/prepare_source/suggestion_presentation.py"
).read_text(encoding="utf-8")

for marker in (
        "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS",
        "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)",
        "addSuggestionsSettings(root)",
        "SUGGESTIONS_ENABLED_KEY",
        "SUGGESTIONS_SOURCE_KEY",
        "SUGGESTIONS_LEARN_KEY",
        "Learn from typing",
        "Button shape",
        "Button surface",
        "Horizontal inset",
        "Inactive slot opacity",
        "Save custom button colors"):
    if marker not in settings_mode_line:
        sys.exit("Suggestion customization page is incomplete: " + marker)

if "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS.equals(page)" not in settings_activity:
    sys.exit("Suggestion settings page is not registered with mode-line navigation.")

if ("learning_anchor =" not in suggestion_presentation
        or "SUGGESTIONS_LEARN_KEY, false" not in suggestion_presentation
        or "Could not gate Hacker's Keyboard automatic word and bigram learning" not in suggestion_presentation):
    sys.exit("The Learn from typing setting must guard upstream AutoDictionary and bigram writes.")

mode_line_reset = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLineReset.java"
).read_text(encoding="utf-8")
for marker in (
        'key.startsWith("soulkeys_mode_line_")',
        "SoulKeysModeLineConfig.PROFILE_MAP_KEY.equals(key)",
        "SoulKeysProfileStore.captureModeLineProfile(preferences, profileId)"):
    if marker not in mode_line_reset:
        sys.exit("Mode-line reset must clear settings, preserve named profiles and update the active profile.")
if "SoulKeysSettingsModeLineReset.reset(host.prefs)" not in settings_controls:
    sys.exit("Settings controls must delegate mode-line reset to its focused owner.")

for key in ("SUGGESTIONS_ENABLED_KEY", "SUGGESTIONS_SOURCE_KEY",
            "SUGGESTIONS_LEARN_KEY"):
    if key not in presets or key not in profile_store or key not in backup:
        sys.exit("Suggestion source preferences must persist through profiles and backups: " + key)

for setting in (
        '"shape"', '"fill"', '"radius"', '"gap"', '"border"', '"borderColor"',
        '"fillColor"', '"textColor"', '"borderColorValue"', '"inactiveOpacity"'):
    if setting not in settings_mode_line or setting not in profile_store or setting not in backup:
        sys.exit("Suggestion button appearance must persist through all settings paths: " + setting)

for marker in (
        "addComponentStepper(appearance, \"Button spacing\"",
        "addComponentStepper(appearance, \"Button corner radius\"",
        "suggestionColorInput(customFillColorKey",
        "suggestionColorInput(customTextColorKey",
        "suggestionColorInput(customBorderColorKey",
        "isValidColor(borderValue)"):
    if marker not in settings_mode_line:
        sys.exit("Suggestion styling control is missing: " + marker)
