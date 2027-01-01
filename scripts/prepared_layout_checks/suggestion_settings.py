"""Regression checks proving the experimental mode-line Suggestions feature is absent."""
from .common import *

def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing suggestion-removal source: {relative}")
    return path.read_text(encoding="utf-8")

layout_source = source("scripts/prepare_source/mode_line_layout.py")
config_source = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java")
sections_source = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSections.java")
editor_modes_source = source("scripts/prepare_source/editor_modes.py")
editor_pipeline_source = source("scripts/prepare_source/editor_mode_pipeline.py")
mode_line_template = source(
    "scripts/prepare_source/templates/editor_mode/31_update_soul_keys_mode_line.javafrag"
)
language_template = source(
    "scripts/prepare_source/templates/editor_mode/30_is_soul_keys_language_control_hit.javafrag"
)
accessibility_template = source(
    "scripts/prepare_source/templates/editor_mode/31a_suggestion_interaction.javafrag"
)
renderer_source = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java"
)
settings_activity_source = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
)
settings_pages_source = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
)

component_tuple = layout_source.split("COMPONENTS = (", 1)[1].split(")", 1)[0]
if '"suggestions"' in component_tuple:
    sys.exit("Generated mode-line layouts must not contain a Suggestions key.")
if '"suggestions"' in config_source:
    sys.exit("Stored mode-line component configuration must not expose Suggestions.")
center_defaults = sections_source.split("CENTER_DEFAULTS =", 1)[1].split("};", 1)[0]
if "ComponentId.SUGGESTIONS" in center_defaults:
    sys.exit("Default center components must not contain Suggestions.")

if "prepare_suggestions" in editor_modes_source or "prepare_suggestion_presentation" in editor_modes_source:
    sys.exit("The Android APK must not prepare the experimental word/command suggestion integration.")
for marker in ("mSoulKeysWordSuggestionSlots", "mSoulKeysSuggestionHistory",
               "updateSoulKeysModeLineWordSuggestions", "getSoulKeysModeLineSuggestionIndex",
               "executeSoulKeysModeLineSuggestion", "isSoulKeysModeLineSuggestionsEnabled",
               "mSoulKeysSuggestionPresses"):
    if marker in editor_pipeline_source:
        sys.exit("The IME source generator still injects the removed Suggestions feature: " + marker)

if "ComponentId.SUGGESTIONS" in mode_line_template or "availableBindings" in mode_line_template:
    sys.exit("The generated mode line must not contain command-prefix suggestion output.")
if "pendingPrefix" in mode_line_template or "animateSoulKeysSuggestionAcceptance" in mode_line_template:
    sys.exit("The mode-line refresh template must not contain suggestion/prefix UI logic.")
if language_template.strip():
    sys.exit("The old custom suggestion hit-test/action template must be empty.")
if ("ComponentId.SUGGESTIONS" in accessibility_template
        or "Suggestion" in accessibility_template):
    sys.exit("The generated IME must not contain custom suggestion accessibility or touch handlers.")
for marker in (
    "public void onKeyPressPosition(int pointerId, int primaryCode, int x, int y)",
    "public void onKeyReleaseSnapshot(int pointerId, int primaryCode)",
    "public void onKeyReleasePosition(int pointerId, int primaryCode)",
):
    if marker not in accessibility_template:
        sys.exit("The generic pointer-listener contract is missing: " + marker)
if ("ComponentId.SUGGESTIONS" in renderer_source
        or "drawSuggestions(" in renderer_source
        or "SoulKeysModeLineSuggestionRenderer" in renderer_source):
    sys.exit("The keyboard APK renderer must not include custom Suggestions drawing code.")

if "PAGE_KEYBOARD_MODE_LINE_SUGGESTIONS" in settings_activity_source:
    sys.exit("The Suggestions deep-settings route must not exist.")
if ("addSuggestionsSettings" in settings_pages_source
        or "suggestionColorInput" in settings_pages_source
        or "ComponentId.SUGGESTIONS" in settings_pages_source):
    sys.exit("The Suggestions page and its styling controls must not ship.")

candidate_hook = editor_pipeline_source.split("private void updateSuggestions()", 1)[0]
if "updateSoulKeysModeLineWordSuggestions" in candidate_hook:
    sys.exit("Upstream word candidates must not be forwarded into a custom mode-line panel.")
