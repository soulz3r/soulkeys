"""Regression checks proving the experimental mode-line suggestion feature is disabled."""
from .common import *

mode_line_layout_source = (
    base / "scripts/prepare_source/mode_line_layout.py"
).read_text(encoding="utf-8")
mode_line_config_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java"
).read_text(encoding="utf-8")
mode_line_sections_source = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSections.java"
).read_text(encoding="utf-8")
mode_line_template = (
    base / "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
).read_text(encoding="utf-8")
suggestion_template = (
    base / "scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag"
).read_text(encoding="utf-8")
editor_pipeline = (
    base / "scripts/prepare_source/editor_mode_pipeline.py"
).read_text(encoding="utf-8")
settings_activity = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
).read_text(encoding="utf-8")
settings_pages = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
).read_text(encoding="utf-8")

component_tuple = mode_line_layout_source.split("COMPONENTS = (", 1)[1].split(")", 1)[0]
if '"suggestions"' in component_tuple:
    sys.exit("The generated keyboard must not contain a Suggestions component key.")

if ('"suggestions"' in mode_line_config_source
        or "ComponentId.SUGGESTIONS" in mode_line_sections_source.split(
            "private static final SoulKeysModeLine.ComponentId[] CENTER_DEFAULTS", 1
        )[1].split("};", 1)[0]):
    sys.exit("Default or persisted mode-line configuration still exposes Suggestions.")

for marker in (
    'availableBindings = "";',
    'display = display.with(SoulKeysModeLine.ComponentId.SUGGESTIONS, "");',
    'suggestionConfig = suggestionConfig.withVisibility(',
    'SoulKeysModeLine.ComponentId.SUGGESTIONS, false);',
    'display = display.with(SoulKeysModeLine.ComponentId.PREFIX, "");',
):
    if marker not in mode_line_template:
        sys.exit("The active mode-line does not fully suppress suggestions and prefix hints: " + marker)

for marker in (
    "return new String[0];",
    "return -1;",
    "return false;",
):
    if marker not in suggestion_template:
        sys.exit("The retired mode-line suggestion provider or action is not inert: " + marker)

for marker in (
    "getSoulKeysModeLineSuggestionIndex(x)",
    "executeSoulKeysModeLineSuggestion(suggestionIndex)",
    "updateSoulKeysModeLineWordSuggestions(suggestions)",
):
    if marker in editor_pipeline:
        sys.exit("The active IME input pipeline still routes the removed Suggestions feature: " + marker)

if "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS" in settings_activity:
    sys.exit("The retired Suggestions page remains registered in Settings.")
if "addSuggestionsSettings(root)" in settings_pages:
    sys.exit("The retired Suggestions settings page remains reachable.")

# The normal upstream CandidateView is intentionally independent of the removed
# mode-line component. Do not replace or suppress the ordinary keyboard candidate UI.
