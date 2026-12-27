"""Focused keyboard model defaults preparation."""

from .common import *


def prepare_keyboard_model_defaults(java_dir: Path, res_dir: Path) -> None:
    # Normal and Fn layouts have different row counts (six and five). Their
    # independently rounded row scales can otherwise produce different total
    # heights. Adjust only the final row so both layouts end at the same exact
    # screen-relative keyboard height.
    keyboard_model = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    model_text = keyboard_model.read_text(encoding="utf-8")
    mode_line_key_anchor = (
        "                        key = createKeyFromXml(res, currentRow, Math.round(x), y, parser);\n"
        "                        key.realX = x;"
    )
    mode_line_key_replacement = """                        key = createKeyFromXml(res, currentRow, Math.round(x), y, parser);
                        if (key.codes != null && key.codes.length > 0
                                && key.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE) {
                            android.content.SharedPreferences modeLinePrefs =
                                    android.preference.PreferenceManager.getDefaultSharedPreferences(context);
                            int modeLineHeightDp = Math.max(16, Math.min(42,
                                    modeLinePrefs.getInt("soulkeys_mode_line_height", 32)));
                            int modeLineHeightPx = Math.round(modeLineHeightDp
                                    * res.getDisplayMetrics().density);
                            currentRow.defaultHeight = modeLineHeightPx;
                            // The configured value is the actual visible key height.
                            // Do not subtract keyboard-wide padding a second time.
                            key.height = Math.max(1, modeLineHeightPx);
                        }
                        key.realX = x;"""
    if model_text.count(mode_line_key_anchor) != 1:
        fail("Could not locate mode-line key creation for configurable row height")
    model_text = model_text.replace(mode_line_key_anchor, mode_line_key_replacement)

    old_total_height = "        mTotalHeight = y - mDefaultVerticalGap;"
    new_total_height = """        int actualHeight = y - mDefaultVerticalGap;
        if (mKeyboardHeight > 0 && mLayoutRows >= 5 && !mKeys.isEmpty()) {
            int lastRowY = -1;
            boolean lastRowIsModeLine = false;
            for (Key candidate : mKeys) {
                if (candidate.y > lastRowY) {
                    lastRowY = candidate.y;
                    lastRowIsModeLine = candidate.codes != null
                            && candidate.codes.length > 0
                            && candidate.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE;
                } else if (candidate.y == lastRowY
                        && candidate.codes != null && candidate.codes.length > 0
                        && candidate.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE) {
                    lastRowIsModeLine = true;
                }
            }
            // The dedicated mode-line row owns its configured height. The normal
            // keyboard rows may fill the remaining viewport, but must never resize it.
            int targetLastRowHeight = mKeyboardHeight - lastRowY;
            if (!lastRowIsModeLine && targetLastRowHeight > 0) {
                for (Key candidate : mKeys) {
                    if (candidate.y == lastRowY) {
                        candidate.height = targetLastRowHeight;
                    }
                }
                mTotalHeight = mKeyboardHeight;
            } else {
                mTotalHeight = actualHeight;
            }
        } else {
            mTotalHeight = actualHeight;
        }"""
    if model_text.count(old_total_height) != 1:
        fail("Could not locate the keyboard total-height calculation")
    keyboard_model.write_text(
        model_text.replace(old_total_height, new_total_height), encoding="utf-8"
    )
    
    # Remove theme variants that are no longer selectable.
    unused_layouts = (
        "input_ics.xml",
        "input_stone_bold.xml",
        "input_trans_neon.xml",
        "input_material_light.xml",
        "input_ics_darker.xml",
        "input_material_black.xml",
        "input_material_dark.xml",
        "input_popup_ics.xml",
        "input_popup_gingerbread.xml",
        "input_popup_stone_bold.xml",
        "input_popup_trans_neon.xml",
        "input_popup_material_light.xml",
        "input_popup_ics_darker.xml",
        "input_popup_material_black.xml",
        "input_popup_material_dark.xml",
    )
    for name in unused_layouts:
        candidate = res_dir / "layout" / name
        if candidate.exists():
            candidate.unlink()
