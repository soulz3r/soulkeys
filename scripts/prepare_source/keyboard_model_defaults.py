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
                                && SoulKeysModes.isModeLineComponentKeyCode(key.codes[0])) {
                            key.soulKeysModeLineComponentId =
                                    SoulKeysModes.modeLineComponentForKeyCode(key.codes[0]);
                            key.modifier = false;
                            key.sticky = false;
                            key.repeatable = false;
                            if (!modeLineRowHeightApplied) {
                                android.content.SharedPreferences modeLinePrefs =
                                        android.preference.PreferenceManager.getDefaultSharedPreferences(context);
                                int heightScale = Math.max(100, Math.min(180,
                                        modeLinePrefs.getInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY, 100)));
                                // mKeyboardHeight belongs to the ordinary typing rows.
                                // Give the appended mode-line row its own average-row
                                // baseline, then grow it outside that fixed height budget.
                                int baseRowExtent = Math.max(1, Math.round(
                                        mKeyboardHeight / (float) Math.max(1, mLayoutRows)));
                                currentRow.defaultHeight = Math.max(1, Math.round(
                                        baseRowExtent * heightScale / 100.0f));
                                mSoulKeysModeLineRowHeight = Math.max(1,
                                        Math.round(currentRow.defaultHeight - mVerticalPad));
                                mSoulKeysModeLineRowExtent = currentRow.defaultHeight;
                                mSoulKeysModeLineDensity = res.getDisplayMetrics().density;
                                modeLineRowHeightApplied = true;
                            }
                            key.height = mSoulKeysModeLineRowHeight;
                        }
                        key.realX = x;"""
    if model_text.count(mode_line_key_anchor) != 1:
        fail("Could not locate mode-line key creation for configurable row height")
    model_text = model_text.replace(mode_line_key_anchor, mode_line_key_replacement)

    keyboard_state_anchor = "        boolean skipRow = false;\n        mRowCount = 0;"
    keyboard_state_replacement = (
        "        boolean skipRow = false;\n"
        "        boolean modeLineRowHeightApplied = false;\n"
        "        mRowCount = 0;"
    )
    if model_text.count(keyboard_state_anchor) != 1:
        fail("Could not locate Keyboard row parser state for mode-line sizing")
    model_text = model_text.replace(keyboard_state_anchor, keyboard_state_replacement)

    row_start_anchor = (
        "                        x = 0;\n"
        "                        currentRow = createRowFromXml(res, parser);"
    )
    row_start_replacement = (
        "                        x = 0;\n"
        "                        modeLineRowHeightApplied = false;\n"
        "                        currentRow = createRowFromXml(res, parser);"
    )
    if model_text.count(row_start_anchor) != 1:
        fail("Could not reset mode-line sizing at each keyboard row")
    model_text = model_text.replace(row_start_anchor, row_start_replacement)

    keyboard_metrics_anchor = "    private int mTotalHeight;"
    keyboard_metrics_replacement = (
        keyboard_metrics_anchor + "\n"
        "    private int mSoulKeysModeLineRowHeight;\n"
        "    private int mSoulKeysModeLineRowExtent;\n"
        "    private float mSoulKeysModeLineDensity = 1.0f;"
    )
    if model_text.count(keyboard_metrics_anchor) != 1:
        fail("Could not add component row metrics to Keyboard")
    model_text = model_text.replace(keyboard_metrics_anchor, keyboard_metrics_replacement)

    mode_line_layout_method = """    public void applySoulKeysModeLineLayout(
            SoulKeysModeLine.Display display,
            android.content.SharedPreferences preferences) {
        if (display == null || preferences == null || mKeys == null) return;
        SoulKeysModeLineConfig config =
                SoulKeysModeLinePreferenceReader.fromPreferences(preferences);
        int horizontalInset = Math.max(0, Math.round(mHorizontalPad * 0.5f));
        int componentViewportWidth = Math.max(1, mDisplayWidth - horizontalInset * 2);
        SoulKeysModeLineLayout.Result layout = SoulKeysModeLineLayout.arrange(
                display, config, componentViewportWidth, mSoulKeysModeLineDensity,
                preferences.getInt(SoulKeysModeLinePresets.WIDTH_KEY, 100),
                preferences.getInt(SoulKeysModeLinePresets.GAP_KEY, 0),
                preferences.getInt(SoulKeysModeLinePresets.RIGHT_GAP_KEY, 0),
                preferences.getInt(SoulKeysModeLinePresets.RIGHT_INSET_KEY, 0));
        java.util.EnumMap<SoulKeysModeLine.ComponentId, SoulKeysModeLineLayout.Entry>
                componentEntries =
                new java.util.EnumMap<SoulKeysModeLine.ComponentId, SoulKeysModeLineLayout.Entry>(
                        SoulKeysModeLine.ComponentId.class);
        for (SoulKeysModeLineLayout.Entry entry : layout.entries()) {
            componentEntries.put(entry.componentId, entry);
        }
        boolean geometryChanged = false;
        for (Key key : mKeys) {
            SoulKeysModeLine.ComponentId componentId = key.soulKeysModeLineComponentId;
            if (componentId == null) continue;
            SoulKeysModeLineLayout.Entry entry = componentEntries.get(componentId);
            int targetX = entry == null ? -10000 : entry.x + horizontalInset;
            int targetWidth = entry == null ? 0 : entry.width;
            int targetGap = entry == null ? 0 : entry.gap;
            int targetHeight = entry == null ? 0
                    : (mSoulKeysModeLineRowHeight > 0
                            ? mSoulKeysModeLineRowHeight : key.height);
            float targetRealGap = targetGap;
            if (key.x != targetX || key.realX != targetX
                    || key.width != targetWidth || key.realWidth != targetWidth
                    || key.gap != targetGap || key.realGap != targetRealGap
                    || key.height != targetHeight) {
                geometryChanged = true;
                key.x = targetX;
                key.realX = targetX;
                key.width = targetWidth;
                key.realWidth = targetWidth;
                key.gap = targetGap;
                key.realGap = targetRealGap;
                key.height = targetHeight;
            }
        }
        if (geometryChanged) {
            // The spatial proximity grid is lazy-cached by Keyboard. Drop it only
            // when the actual component-key geometry changes, not on status refreshes.
            mGridNeighbors = null;
        }
    }

"""
    layout_method_anchor = "    public void setKeyboardWidth(int newWidth) {"
    if model_text.count(layout_method_anchor) != 1:
        fail("Could not add live individual-key layout to Keyboard")
    model_text = model_text.replace(
        layout_method_anchor, mode_line_layout_method + layout_method_anchor
    )

    old_total_height = "        mTotalHeight = y - mDefaultVerticalGap;"
    new_total_height = """        int actualHeight = y - mDefaultVerticalGap;
        int lastRowY = -1;
        boolean lastRowIsModeLine = false;
        for (Key candidate : mKeys) {
            if (candidate.y > lastRowY) {
                lastRowY = candidate.y;
                lastRowIsModeLine = candidate.codes != null
                        && candidate.codes.length > 0
                        && SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0]);
            } else if (candidate.y == lastRowY
                    && candidate.codes != null && candidate.codes.length > 0
                    && SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0])) {
                lastRowIsModeLine = true;
            }
        }
        if (lastRowIsModeLine && mSoulKeysModeLineRowExtent > 0) {
            int lastTypingRowY = -1;
            for (Key candidate : mKeys) {
                boolean modeLineKey = candidate.codes != null && candidate.codes.length > 0
                        && SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0]);
                if (!modeLineKey && candidate.y > lastTypingRowY) {
                    lastTypingRowY = candidate.y;
                }
            }
            int targetLastTypingRowHeight = mKeyboardHeight - lastTypingRowY;
            if (mKeyboardHeight > 0 && lastTypingRowY >= 0
                    && targetLastTypingRowHeight > 0) {
                for (Key candidate : mKeys) {
                    boolean modeLineKey = candidate.codes != null && candidate.codes.length > 0
                            && SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0]);
                    if (!modeLineKey && candidate.y == lastTypingRowY) {
                        candidate.height = targetLastTypingRowHeight;
                    }
                }
            }

            ArrayList<Key> modeLineKeys = new ArrayList<Key>();
            ArrayList<Key> typingKeys = new ArrayList<Key>();
            for (Key candidate : mKeys) {
                boolean modeLineKey = candidate.codes != null && candidate.codes.length > 0
                        && SoulKeysModes.isModeLineComponentKeyCode(candidate.codes[0]);
                if (modeLineKey) {
                    candidate.y = Math.round(mVerticalPad * 0.5f);
                    modeLineKeys.add(candidate);
                } else {
                    candidate.y += mSoulKeysModeLineRowExtent;
                    typingKeys.add(candidate);
                }
            }
            mKeys.clear();
            mKeys.addAll(modeLineKeys);
            mKeys.addAll(typingKeys);
            if (mShiftKey != null) {
                mShiftKeyIndex = mKeys.indexOf(mShiftKey);
            }
            // XML order is chosen for sizing; the runtime key order and coordinates
            // put the independent mode-line panel above the full-height typing area.
            mLayoutRows++;
            mTotalHeight = mKeyboardHeight > 0
                    ? mKeyboardHeight + mSoulKeysModeLineRowExtent : actualHeight;
        } else if (mKeyboardHeight > 0 && mLayoutRows >= 5 && !mKeys.isEmpty()) {
            int targetLastRowHeight = mKeyboardHeight - lastRowY;
            if (targetLastRowHeight > 0) {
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
