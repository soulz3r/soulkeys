"""Orientation-specific keyboard height and generated mode-line row checks."""

import sys

from .common import base

keyboard_switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
keyboard_model_path = base / "build/work/java/org/pocketworkstation/pckeyboard/Keyboard.java"
if not keyboard_switcher_path.is_file() or not keyboard_model_path.is_file():
    sys.exit("Prepared keyboard sources are missing for height integration checks.")
switcher_source = keyboard_switcher_path.read_text(encoding="utf-8")
keyboard_model_source = keyboard_model_path.read_text(encoding="utf-8")
keyboard_preview_model_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardPreviewModel.java"
keyboard_preview_model_source = keyboard_preview_model_path.read_text(encoding="utf-8")
keyboard_height_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardHeight.java"
keyboard_height_source = keyboard_height_path.read_text(encoding="utf-8")

for marker in (
    "SoulKeysModeLine.Display soulKeysModeLineDisplay",
    "modeLineRowHeightApplied",
    "SoulKeysModeLineGeometry.sharedRowExtent(mKeyboardHeight)",
    "mSoulKeysModeLineRowHeight",
    "SoulKeysModeLineGeometry.contentHeight(",
    "mSoulKeysModeLineRowExtent",
    "mSoulKeysModeLineDensity",
    "SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0])",
    "SoulKeysModeLineLayout.arrange(",
    "SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY",
    "if (geometryChanged)",
    "mGridNeighbors = null;",
    "boolean hasModeLine = false;",
    "int lastTypingRowY = -1;",
    "candidate.height = targetLastTypingRowHeight;",
    "candidate.y = SoulKeysModeLineGeometry.topRowTop(mVerticalPad);",
    "candidate.y += mSoulKeysModeLineRowExtent;",
    "int lastTypingRowY = -1;",
    "mLayoutRows++;",
    "? mKeyboardHeight + mSoulKeysModeLineRowExtent : actualHeight",
):
    if marker not in keyboard_model_source:
        sys.exit("Keyboard model is missing mode-line geometry: " + marker)

if ("SoulKeysKeyboardHeight.forOrientation(" not in switcher_source
        or "SoulKeysKeyboardHeight.forOrientation(" not in keyboard_preview_model_source
        or "MIN_PERCENT = 20" not in keyboard_height_source
        or "MAX_PERCENT = 45" not in keyboard_height_source
        or "DEFAULT_PERCENT = 30" not in keyboard_height_source):
    sys.exit("Live keyboard and Settings preview must share the same validated orientation-specific height resolver.")

keyboard_mode_start = switcher_source.find(
    "private void setKeyboardMode(int mode, int imeOptions, boolean enableVoice,"
)
keyboard_mode_end = switcher_source.find(
    "private KeyboardId getKeyboardId(", keyboard_mode_start
)
keyboard_mode_body = switcher_source[keyboard_mode_start:keyboard_mode_end]
height_update_index = keyboard_mode_body.find("updateSoulKeysKeyboardHeightPercent();")
height_listener_start = switcher_source.find(
    'else if ("settings_height_portrait".equals(key)'
)
height_listener_end = switcher_source.find(
    'else if ("soulkeys_mode_line_height".equals(key)', height_listener_start
)
height_listener = switcher_source[height_listener_start:height_listener_end]
if (height_listener_start < 0 or height_listener_end <= height_listener_start
        or "setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);" not in height_listener
        or "mKeyboards.clear();" in height_listener):
    sys.exit("Orientation height changes must use the resolver's single effective-height cache invalidation.")
row_height_start = height_listener_end
row_height_end = switcher_source.find(
    'else if (key != null && (key.startsWith("soulkeys_mode_line_")', row_height_start
)
row_height_listener = switcher_source[row_height_start:row_height_end]
if (row_height_end <= row_height_start
        or "mKeyboards.clear();" not in row_height_listener):
    sys.exit("Mode-line row-height changes must still rebuild keyboard geometry.")
keyboard_id_index = keyboard_mode_body.find("KeyboardId id = getKeyboardId(")
if (keyboard_mode_start < 0 or keyboard_mode_end <= keyboard_mode_start
        or height_update_index < 0 or keyboard_id_index < 0
        or height_update_index > keyboard_id_index):
    sys.exit("The orientation-specific height must be applied before KeyboardId snapshots it.")

for marker in (
    "this.mKeyboardHeightPercent = LatinIME.sKeyboardSettings.keyboardHeightPercent;",
    "id.mKeyboardHeightPercent",
    "LatinIME.sKeyboardSettings.keyboardHeightPercent = nextHeightPercent;",
):
    if marker not in switcher_source:
        sys.exit("The selected keyboard height must reach the real Keyboard constructor: " + marker)

if ("this.y += parent.parent.mVerticalPad / 2;" not in keyboard_model_source
        or "realHeight -= parent.parent.mVerticalPad;" not in keyboard_model_source
        or "verticalPadding) * 0.5f" not in (
            base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineGeometry.java"
        ).read_text(encoding="utf-8")):
    sys.exit("Mode-line row geometry must match the pinned keyboard's vertical padding inset and height subtraction.")

if "mKeyboardHeight / (float) Math.max(1, mLayoutRows)" in keyboard_model_source:
    sys.exit("Mode-line height must not depend on the Standard/Terminal layout row count.")

print("[OK] Keyboard row geometry and orientation-specific height integration are consistent.")
