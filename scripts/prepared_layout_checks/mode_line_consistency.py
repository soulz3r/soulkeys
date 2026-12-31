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

if ("static String cursorPosition(" not in mode_line
        or "formatCursorPosition(" not in mode_line
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in renderer):
    sys.exit("SoulKeysModeLine must own the cursor-position formatter and live default.")
if ('RIGHT_POSITION_FORMAT_KEY, "column-only"' not in preview
        or 'RIGHT_POSITION_FORMAT_KEY, "column-only"' not in profile_store
        or '"column-only"' not in settings):
    sys.exit("Live cursor, Settings preview, profile capture and Settings choices must share the column-only default.")
if ("alignment, value" not in config
        or "left, center, right, visible, density, alignment" not in profile_store):
    sys.exit("Mode-line section edits and profile restore must preserve the saved center alignment.")
if ("POSITION_COMPONENT_CONFIG_VERSION" not in preference_reader
        or "!preferences.contains(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY)" not in preference_reader
        or "!preferences.contains(SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY)" not in preference_reader):
    sys.exit("Mode-line migration must preserve explicit visibility, cursor format and language-control choices.")
if "static String availableBindings(" not in keymap:
    sys.exit("SoulKeysKeymap must own the prefix-binding formatter.")

print("[OK] Mode-line defaults, profiles, alignment and migration are consistent.")
