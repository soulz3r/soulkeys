"""Mode-line cursor, section alignment and migration consistency checks."""

import sys

from .common import base


def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing mode-line consistency source: {relative}")
    return path.read_text(encoding="utf-8")


mode_line = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLine.java")
renderer = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineKeyRenderer.java")
preview = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreviewView.java")
profile_store = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java")
settings = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java")
config = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java")
preference_reader = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreferenceReader.java")
keymap = source("app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java")
preview = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePreviewView.java"
)
preset_pages = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
)

if ("static String cursorPosition(" not in mode_line
        or "formatCursorPosition(" not in mode_line
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in renderer):
    sys.exit("SoulKeysModeLine must own the cursor-position formatter and live default.")
if ('RIGHT_POSITION_FORMAT_KEY, "column-only"' not in preview
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in profile_store
        or '"column-only"' not in settings):
    sys.exit("Live cursor, Settings preview, profile capture and Settings choices must share the column-only default.")
capture_block = profile_store.split(
    "private static JSONObject currentModeLineProfile", 1
)[1].split("private static void writeModeLineProfiles", 1)[0]
restore_block = profile_store.split(
    "private static void applyModeLineProfile", 1
)[1].split("private static void deleteModeLineProfile", 1)[0]
if ("alignment, value" not in config
        or "left, center, right, visible, density, alignment" not in restore_block
        or "SoulKeysModeLineConfig.ALIGNMENT_KEY" not in capture_block):
    sys.exit("Mode-line section edits and both profile capture/restore must preserve the saved center alignment.")
capture_schema_guard = (
    "SoulKeysModeLineConfig.SECTION_CONFIG_VERSION" in capture_block
)
restore_schema_guard = (
    "SoulKeysModeLineConfig.SECTION_CONFIG_VERSION" in restore_block
)
if not capture_schema_guard or not restore_schema_guard:
    sys.exit("Named profile capture and restore must accept section schema v2+ independently of config schema v6.")
if ("POSITION_COMPONENT_CONFIG_VERSION" not in preference_reader
        or "!preferences.contains(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY)" not in preference_reader
        or "!preferences.contains(SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY)" not in preference_reader):
    sys.exit("Mode-line migration must preserve explicit visibility, cursor format and language-control choices.")
if "static String availableBindings(" not in keymap:
    sys.exit("SoulKeysKeymap must own the prefix-binding formatter.")

if (': "column-only";' not in preview
        or "RIGHT_POSITION_FORMAT_KEY, \"column-only\"" not in preset_pages):
    sys.exit("Preset previews must show the column-only cursor format that Apply design stores.")
if ('preferences.getString("soulkeys_mode_line_accent", "theme")' not in preview
        or 'colors[5] = Color.parseColor(accentOverride)' not in preview
        or ' : "theme";' not in preview):
    sys.exit("The live preview must honor custom accent while preset previews show the theme-matched accent.")

if ("SoulKeysModeLineConfig.SECTION_CONFIG_VERSION" not in preview
        or "selected == null" not in preview
        or ": selected.gap;" not in preview
        or "gapDp," not in preview):
    sys.exit("Preview must restore v2 section layouts and use the same selected preset gap as Apply design.")
if ("90000L / animationSpeed" not in preview
        or "animationDuration" not in preview):
    sys.exit("Preset preview animation timing must use the same configured speed curve as the live renderer.")
print("[OK] Mode-line defaults, profiles, alignment and migration are consistent.")
