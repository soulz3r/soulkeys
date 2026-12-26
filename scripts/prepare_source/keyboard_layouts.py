"""keyboard layouts source transformations."""

from .common import *


def prepare_keyboard_defaults(java_dir: Path, res_dir: Path) -> None:
    """Pin the app to one compact keyboard renderer and hide legacy settings keys."""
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
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(mInputMethodService);
        return "seventh".equals(prefs.getString("soulkeys_mode_line_layout", "seventh"))
                ? R.xml.kbd_compact_seventh : R.xml.kbd_compact;
    }

"""
    text = text.replace(compact_constant, compact_constant + "\n" + compact_selector)
    old_compact_choice = "return new KeyboardId(mFullMode == 1 ? KBD_COMPACT : KBD_FULL,"
    if text.count(old_compact_choice) != 1:
        fail("Could not locate compact keyboard resource selection")
    text = text.replace(old_compact_choice,
            "return new KeyboardId(mFullMode == 1 ? compactKeyboardXml() : KBD_FULL,")

    old_listener = """        } else if (LatinIMESettings.PREF_SETTINGS_KEY.equals(key)) {
            updateSettingsKeyState(sharedPreferences);
            recreateInputView();
        }"""
    new_listener = """        } else if ("soulkeys_mode_line_layout".equals(key)) {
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
    switcher.write_text(text, encoding="utf-8")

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

    # The fixed renderer is not user-selectable. Remove the upstream theme selector.
    prefs = res_dir / "xml/prefs_view.xml"
    try:
        prefs_tree = ET.parse(prefs)
    except ET.ParseError as exc:
        fail(f"Cannot parse {prefs}: {exc}")
    parent_map = {child: parent for parent in prefs_tree.iter() for child in parent}
    removed = 0
    for item in list(prefs_tree.getroot().iter()):
        if item.get(android_attr("key")) == "pref_keyboard_layout":
            parent = parent_map.get(item)
            if parent is not None:
                parent.remove(item)
                removed += 1
    if removed != 1:
        fail("Could not remove exactly one legacy theme selector")
    prefs_tree.write(prefs, encoding="utf-8", xml_declaration=True)

    # The six-row compact layout and its Fn layer remain independent of the theme.
    gingerbread_layout = res_dir / "layout/input_gingerbread.xml"
    if not gingerbread_layout.is_file():
        fail("The pinned upstream Gingerbread keyboard renderer is missing")

    # The former swipe-up extension row is now the permanent first row.
    compact = res_dir / "xml/kbd_compact.xml"
    try:
        compact_tree = ET.parse(compact)
    except ET.ParseError as exc:
        fail(f"Cannot parse {compact}: {exc}")
    compact_root = compact_tree.getroot()

    # Shift+Backslash must produce a pipe for shell pipelines and logical OR.
    # Keep the forward-slash key and its shifted question-mark hint unchanged.
    backslash_label = chr(92)
    backslash_keys = [
        key for key in compact_root.iter("Key")
        if key.get(keyboard_attr("keyLabel")) in (backslash_label, backslash_label * 2)
    ]
    if len(backslash_keys) != 1:
        fail(f"Expected exactly one backslash key in the compact layout, found {len(backslash_keys)}")
    backslash_keys[0].set(keyboard_attr("shiftLabel"), "|")

    # The forward-slash key keeps only its shifted question-mark hint.
    slash_keys = [
        key for key in compact_root.iter("Key")
        if key.get(keyboard_attr("keyLabel")) == "/"
    ]
    if len(slash_keys) != 1:
        fail(f"Expected exactly one forward-slash key in the compact layout, found {len(slash_keys)}")
    slash_keys[0].attrib.pop(keyboard_attr("popupCharacters"), None)

    compact_rows = [node for node in compact_root if node.tag == "Row"]
    extension_rows = [
        node for node in compact_rows
        if node.get(keyboard_attr("extension")) == "true"
    ]
    if len(compact_rows) != 6 or len(extension_rows) != 1:
        fail(
            "Expected six compact rows with exactly one extension row; "
            f"found {len(compact_rows)} rows and {len(extension_rows)} extension rows"
        )
    # Replace the old Home/End/Del group with the existing Tab key.
    # Escape stays at the left edge; Tab moves to the right-hand end of this row.
    extension_keys = list(extension_rows[0].findall("Key"))
    if len(extension_keys) != 11:
        fail(f"Expected 11 upstream utility keys, found {len(extension_keys)}")

    if any(key.get(keyboard_attr("keyLabel")) == "&" for key in extension_keys):
        fail("The compact utility row must not contain a dedicated ampersand key")

    remove_labels = {"Home", "End", "Del"}
    remove_keys = [
        key for key in extension_keys
        if key.get(keyboard_attr("keyLabel")) in remove_labels
    ]
    if {key.get(keyboard_attr("keyLabel")) for key in remove_keys} != remove_labels:
        fail("Could not find exactly one Home, End and Del key in the utility row")
    if len(remove_keys) != 3:
        fail("Expected exactly one Home, End and Del key in the utility row")

    bottom_row = compact_rows[-1]
    bottom_row_keys = list(bottom_row.findall("Key"))
    tab_keys = [
        key for key in bottom_row_keys
        if key.get(keyboard_attr("codes")) == "@integer/key_tab"
    ]
    if len(tab_keys) != 1:
        fail(f"Expected exactly one Tab key in the bottom row, found {len(tab_keys)}")
    tab_key = tab_keys[0]

    for key in remove_keys:
        extension_rows[0].remove(key)
    bottom_row.remove(tab_key)

    # Use a clear text label in its new, wider position.
    tab_key.set(keyboard_attr("keyLabel"), "Tab")
    tab_key.attrib.pop(keyboard_attr("keyIcon"), None)
    tab_key.attrib.pop(keyboard_attr("iconPreview"), None)
    extension_rows[0].append(tab_key)

    utility_keys = list(extension_rows[0].findall("Key"))
    if len(utility_keys) != 9:
        fail(f"Expected 9 utility keys after moving Tab, found {len(utility_keys)}")

    # Escape gets a small width increase. Tab occupies the three old navigation
    # key positions. The punctuation keys share the remaining width evenly.
    utility_widths = {
        "Esc": "18.635%p",
        "`": "8.96%p",
        "-": "8.96%p",
        "\\\\": "8.96%p",
        ";": "8.96%p",
        "=": "8.96%p",
        "[": "8.96%p",
        "]": "8.97%p",
        "Tab": "18.635%p",
    }
    for key in utility_keys:
        label = key.get(keyboard_attr("keyLabel"))
        if label in utility_widths:
            key.set(keyboard_attr("keyWidth"), utility_widths[label])
    if {key.get(keyboard_attr("keyLabel")) for key in utility_keys} != set(utility_widths):
        fail("Utility row must contain Esc, seven punctuation keys and Tab")
    try:
        utility_total = sum(
            float(key.get(keyboard_attr("keyWidth")).removesuffix("%p"))
            for key in utility_keys
        )
    except (AttributeError, TypeError, ValueError):
        fail("Utility-row key widths must all be explicit percentage values")
    if abs(utility_total - 100.0) > 0.001:
        fail(f"Utility-row key widths must total 100%, found {utility_total:.4f}%")

    # The main layer is editor-first: Ctrl, Space and Alt only.
    cursor_codes = {
        "@integer/key_dpad_left", "@integer/key_dpad_down",
        "@integer/key_dpad_up", "@integer/key_dpad_right",
    }
    removed_fn = []
    removed_arrows = []
    for key in list(bottom_row.findall("Key")):
        code = key.get(keyboard_attr("codes"))
        if code == "@integer/key_fn":
            removed_fn.append(key)
            bottom_row.remove(key)
        elif code in cursor_codes:
            removed_arrows.append(key)
            bottom_row.remove(key)
        elif code == "@integer/soulkeys_keycode_mode_line":
            bottom_row.remove(key)

    if len(removed_fn) != 1:
        fail(f"Expected exactly one permanent Fn key, found {len(removed_fn)}")
    if {key.get(keyboard_attr("codes")) for key in removed_arrows} != cursor_codes:
        fail("The main layer must remove exactly four dedicated arrow keys")
    if len(removed_arrows) != 4:
        fail("The main layer contains duplicate cursor arrow keys")

    bottom_by_label = {}
    for key in bottom_row.findall("Key"):
        label = key.get(keyboard_attr("keyLabel"))
        code = key.get(keyboard_attr("codes"))
        if label in ("Ctrl", "Alt"):
            bottom_by_label[label] = key
        elif code == "@integer/key_space":
            bottom_by_label["Space"] = key
        elif code == "@integer/key_tab":
            fail("Tab must be removed from the bottom row")
    if set(bottom_by_label) != {"Ctrl", "Space", "Alt"}:
        fail("The main bottom row must contain exactly Ctrl, Space and Alt")

    for key in list(bottom_row.findall("Key")):
        bottom_row.remove(key)
    widths = {"Ctrl": "18.635%p", "Space": "62.73%p", "Alt": "18.635%p"}
    for label in ("Ctrl", "Space", "Alt"):
        key = bottom_by_label[label]
        key.set(keyboard_attr("keyWidth"), widths[label])
        bottom_row.append(key)

    bottom_total = sum(
        float(key.get(keyboard_attr("keyWidth")).removesuffix("%p"))
        for key in bottom_row.findall("Key")
    )
    if abs(bottom_total - 100.0) > 0.001:
        fail(f"Main bottom-row widths must total 100%, found {bottom_total:.4f}%")

    del extension_rows[0].attrib[keyboard_attr("extension")]
    compact_root.set(keyboard_attr("layoutRows"), "6")
    compact_tree.write(compact, encoding="utf-8", xml_declaration=True)

    # The full mode-line option is the default separate layout resource.
    # Space-key compact mode remains available as an alternate.
    seventh_root = ET.fromstring(ET.tostring(compact_root, encoding="utf-8"))
    mode_line_row = ET.Element("Row", {
        keyboard_attr("keyHeight"): "30dp",
        keyboard_attr("verticalGap"): "0px",
    })
    mode_line_row.append(ET.Element("Key", {
        keyboard_attr("codes"): "@integer/soulkeys_keycode_mode_line",
        keyboard_attr("keyWidth"): "100%p",
        keyboard_attr("isModifier"): "true",
    }))
    seventh_root.insert(0, mode_line_row)
    seventh_root.set(keyboard_attr("layoutRows"), "7")
    seventh_layout = res_dir / "xml/kbd_compact_seventh.xml"
    ET.ElementTree(seventh_root).write(
        seventh_layout, encoding="utf-8", xml_declaration=True)

    # Keep only keys that are useful on a phone for terminal and Neovim work.
    # Remove desktop locks, SysRq/Break, Insert, Meta, duplicate cursor select,
    # the legacy language switch and browser/domain shortcuts.
    fn_layout = res_dir / "xml/kbd_compact_fn.xml"
    try:
        fn_tree = ET.parse(fn_layout)
    except ET.ParseError as exc:
        fail(f"Cannot parse {fn_layout}: {exc}")
    fn_rows = [node for node in fn_tree.getroot() if node.tag == "Row"]
    if len(fn_rows) != 5:
        fail(f"Expected five Fn rows, found {len(fn_rows)}")

    removed_codes = {
        "@integer/key_f1", "@integer/key_break", "@integer/key_sysrq",
        "@integer/key_settings", "@integer/key_insert",
        "@integer/key_scroll_lock", "@integer/key_num_lock",
        "@integer/key_meta_left", "@integer/key_dpad_center",
    }
    removed_labels = {".com", ":-)"}
    removed = []
    for row in fn_rows:
        for key in list(row.findall("Key")):
            label = key.get(keyboard_attr("keyLabel"))
            code = key.get(keyboard_attr("codes"))
            if code in removed_codes or label in removed_labels:
                removed.append(code or label)
                row.remove(key)

    if set(removed) != removed_codes | removed_labels:
        fail(f"Unexpected phone Fn keys removed: {removed}")

    def set_row_widths(row: ET.Element, widths: dict[str, str], description: str) -> None:
        seen = set()
        for key in row.findall("Key"):
            code = key.get(keyboard_attr("codes"))
            label = key.get(keyboard_attr("keyLabel"))
            identity = code or label
            if identity in widths:
                key.set(keyboard_attr("keyWidth"), widths[identity])
                seen.add(identity)
        if seen != set(widths):
            fail(f"{description} keys do not match: expected {sorted(widths)}, found {sorted(seen)}")
        total = sum(
            float(key.get(keyboard_attr("keyWidth")).removesuffix("%p"))
            for key in row.findall("Key")
        )
        if abs(total - 100.0) > 0.001:
            fail(f"{description} widths must total 100%, found {total:.4f}%")

    first_fn_row = fn_rows[0]
    first_widths = {
        "@integer/key_escape": "14%p",
        "@integer/key_fkey_f1": "12%p",
        "@integer/key_fkey_f2": "12%p",
        "@integer/key_fkey_f3": "12%p",
        "@integer/key_fkey_f4": "12%p",
        "@integer/key_fkey_f5": "12%p",
        "@integer/key_fkey_f6": "12%p",
        "@integer/key_delete": "14%p",
    }
    if len(first_fn_row.findall("Key")) != 8:
        fail("Phone Fn top row must contain Esc, F1-F6 and Backspace")
    set_row_widths(first_fn_row, first_widths, "Phone Fn top row")

    second_fn_row = fn_rows[1]
    second_widths = {
        "@integer/key_fkey_f7": "14%p",
        "@integer/key_fkey_f8": "14%p",
        "@integer/key_fkey_f9": "14%p",
        "@integer/key_fkey_f10": "14%p",
        "@integer/key_fkey_f11": "14%p",
        "@integer/key_fkey_f12": "14%p",
        "@integer/key_page_up": "16%p",
    }
    if len(second_fn_row.findall("Key")) != 7:
        fail("Phone Fn second row must contain F7-F12 and Page Up")
    set_row_widths(second_fn_row, second_widths, "Phone Fn function row")

    for row_index, description in ((2, "Phone Fn symbol row"), (3, "Phone Fn navigation row")):
        row = fn_rows[row_index]
        if len(row.findall("Key")) != 9:
            fail(f"{description} must contain nine keys")
        set_row_widths(
            row,
            {
                (key.get(keyboard_attr("codes")) or key.get(keyboard_attr("keyLabel"))): "11.11111111%p"
                for key in row.findall("Key")
            },
            description,
        )

    bottom_fn_row = fn_rows[-1]
    tab_key = ET.Element("Key", {
        keyboard_attr("codes"): "@integer/key_tab",
        keyboard_attr("keyLabel"): "Tab",
        keyboard_attr("keyWidth"): "12%p",
        keyboard_attr("isModifier"): "true",
    })
    bottom_fn_row.insert(3, tab_key)

    bottom_widths = {
        "@integer/key_fn": "12%p",
        "@integer/key_ctrl_left": "12%p",
        "@integer/key_alt_left": "12%p",
        "@integer/key_tab": "12%p",
        "@integer/key_shift": "12%p",
        "@integer/key_dpad_left": "10%p",
        "@integer/key_dpad_down": "10%p",
        "@integer/key_dpad_up": "10%p",
        "@integer/key_dpad_right": "10%p",
    }
    if len(bottom_fn_row.findall("Key")) != 9:
        fail("Phone Fn bottom row must contain Fn, Ctrl, Alt, Tab, Shift and four arrows")
    set_row_widths(bottom_fn_row, bottom_widths, "Phone Fn modifier/navigation row")

    for row in fn_rows:
        for key in row.findall("Key"):
            code = key.get(keyboard_attr("codes"))
            if code in {
                "@integer/key_dpad_left", "@integer/key_dpad_down",
                "@integer/key_dpad_up", "@integer/key_dpad_right",
            }:
                key.set(keyboard_attr("isRepeatable"), "true")

    fn_tree.write(fn_layout, encoding="utf-8", xml_declaration=True)

    # Normal and Fn layouts have different row counts (six and five). Their
    # independently rounded row scales can otherwise produce different total
    # heights. Adjust only the final row so both layouts end at the same exact
    # screen-relative keyboard height.
    keyboard_model = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    model_text = keyboard_model.read_text(encoding="utf-8")
    old_total_height = "        mTotalHeight = y - mDefaultVerticalGap;"
    new_total_height = """        int actualHeight = y - mDefaultVerticalGap;
        if (mKeyboardHeight > 0 && mLayoutRows >= 5 && !mKeys.isEmpty()) {
            int lastRowY = -1;
            for (Key candidate : mKeys) {
                if (candidate.y > lastRowY) {
                    lastRowY = candidate.y;
                }
            }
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

    # Suggestions and voice input are not part of the base terminal keyboard.
    bools = res_dir / "values/bools.xml"
    try:
        bools_tree = ET.parse(bools)
    except ET.ParseError as exc:
        fail(f"Cannot parse {bools}: {exc}")
    defaults = {
        "voice_input_default": "false",
        "default_suggestions": "false",
        "default_quick_fixes": "false",
        "default_popup_preview": "true",
        "enable_autocorrect": "false",
    }
    for name, value in defaults.items():
        matches = [node for node in bools_tree.getroot().findall("bool") if node.get("name") == name]
        if len(matches) != 1:
            fail(f"Expected exactly one bool {name} in {bools}")
        matches[0].text = value
    bools_tree.write(bools, encoding="utf-8", xml_declaration=True)

    method = res_dir / "xml/method.xml"
    method_text = method.read_text(encoding="utf-8")
    method_text = method_text.replace(
        'android:settingsActivity="org.pocketworkstation.pckeyboard.LatinIMESettings"',
        'android:settingsActivity="org.pocketworkstation.pckeyboard.Main"',
    )
    if 'android:settingsActivity="org.pocketworkstation.pckeyboard.Main"' not in method_text:
        fail("Could not direct Android IME settings to the SoulKeys app screen")
    method.write_text(method_text, encoding="utf-8")

def prepare_standard_layouts(java_dir: Path, res_dir: Path) -> None:
    """Prepare an independent Standard QWERTY layout and its symbol pages."""
    xml_dir = res_dir / "xml"
    qwerty_path = xml_dir / "kbd_qwerty.xml"
    symbols_path = xml_dir / "kbd_symbols.xml"
    shifted_symbols_path = xml_dir / "kbd_symbols_shift.xml"
    for required in (qwerty_path, symbols_path, shifted_symbols_path):
        if not required.is_file():
            fail(f"Required upstream Standard keyboard resource is missing: {required}")

    qwerty_root = ET.parse(qwerty_path).getroot()
    qwerty_rows = [node for node in qwerty_root if node.tag == "Row"]
    if len(qwerty_rows) != 14:
        fail(f"Expected 14 upstream QWERTY row definitions, found {len(qwerty_rows)}")

    number_row = qwerty_rows[0]
    if number_row.get(keyboard_attr("extension")) != "true":
        fail("The upstream QWERTY number row is no longer identified as its extension row")
    number_row.attrib.pop(keyboard_attr("extension"), None)
    number_keys = number_row.findall("Key")
    number_labels = [key.get(keyboard_attr("keyLabel")) for key in number_keys]
    if number_labels != list("1234567890"):
        fail(f"Unexpected QWERTY number-row order: {number_labels}")
    shifted_digits = ["!", r"\@", r"\#", "$", "%", "^", "&", "*", "(", ")"]
    for key, label in zip(number_keys, shifted_digits):
        key.set(keyboard_attr("shiftLabel"), label)

    for row, expected, description in (
        (qwerty_rows[1], list("qwertyuiop"), "QWERTY row"),
        (qwerty_rows[2], list("asdfghjkl"), "Home row"),
    ):
        actual = [key.get(keyboard_attr("keyLabel")) for key in row.findall("Key")]
        if actual != expected:
            fail(f"{description} keys do not match: expected {expected}, found {actual}")

    letter_keys = qwerty_rows[3].findall("Key")
    if (len(letter_keys) != 9
            or letter_keys[0].get(keyboard_attr("codes")) != "@integer/key_shift"
            or [key.get(keyboard_attr("keyLabel")) for key in letter_keys[1:8]] != list("zxcvbnm")
            or letter_keys[-1].get(keyboard_attr("codes")) != "@integer/key_delete"):
        fail("Standard QWERTY third row must contain Shift, Z through M and Backspace")

    function_keys = [
        key for key in qwerty_root.iter("Key")
        if key.get(keyboard_attr("codes")) == "@integer/key_f1"
    ]
    if len(function_keys) != 10:
        fail(f"Expected 10 upstream QWERTY F1 placeholder keys, found {len(function_keys)}")
    for key in function_keys:
        key.attrib.pop(keyboard_attr("codes"), None)
        key.attrib.pop(keyboard_attr("keyIcon"), None)
        key.attrib.pop(keyboard_attr("iconPreview"), None)
        key.attrib.pop(keyboard_attr("isModifier"), None)
        key.attrib.pop(keyboard_attr("isSticky"), None)
        key.attrib.pop(keyboard_attr("isRepeatable"), None)
        key.set(keyboard_attr("keyLabel"), ",")
        key.set(keyboard_attr("shiftLabel"), "<")
        key.set(keyboard_attr("keyWidth"), "10%p")
        key.set(keyboard_attr("popupKeyboard"), "@xml/popup_punctuation")
        key.set(keyboard_attr("popupCharacters"), ";")

    def normalize_bottom_rows(root: ET.Element, description: str) -> None:
        bottom_rows = [
            row for row in root.findall("Row")
            if row.get(keyboard_attr("rowEdgeFlags")) == "bottom"
            or row.get(keyboard_attr("keyboardMode")) is not None
        ]
        for row in bottom_rows:
            row_keys = row.findall("Key")
            by_code = {
                key.get(keyboard_attr("codes")): key
                for key in row_keys
                if key.get(keyboard_attr("codes")) is not None
            }
            comma = next(
                (key for key in row_keys if key.get(keyboard_attr("keyLabel")) == ","),
                None,
            )
            if comma is None:
                continue
            if "@integer/key_symbol" not in by_code or "@integer/key_space" not in by_code:
                fail(f"{description} bottom row is missing Symbol or Space")
            mode = row.get(keyboard_attr("keyboardMode")) or ""
            has_settings_key = "with_settings_key" in mode
            is_web_row = "webentry" in mode
            by_code["@integer/key_symbol"].set(
                keyboard_attr("keyWidth"), "15%p" if has_settings_key else "20%p"
            )
            by_code["@integer/key_space"].set(
                keyboard_attr("keyWidth"), "30%p" if has_settings_key or is_web_row else "40%p"
            )
            comma.set(keyboard_attr("keyWidth"), "10%p")
            period = next(
                (key for key in row_keys if key.get(keyboard_attr("keyLabel")) == "."),
                None,
            )
            if period is None:
                fail(f"{description} bottom row is missing its period key")
            # Period is printable punctuation, not a modifier/function key.
            # Remove the upstream modifier state and popup glyph so it receives
            # the same normal keycap surface as letters and other characters.
            for attribute in ("isModifier", "isSticky", "isRepeatable", "keyIcon", "iconPreview"):
                period.attrib.pop(keyboard_attr(attribute), None)
            period.set(keyboard_attr("shiftLabel"), ">")
            if "@integer/key_tab" in by_code:
                by_code["@integer/key_tab"].set(keyboard_attr("keyWidth"), "10%p")
            if "@integer/key_return" in by_code:
                by_code["@integer/key_return"].set(
                    keyboard_attr("keyWidth"),
                    "15%p" if has_settings_key and is_web_row
                    else "25%p" if has_settings_key else "20%p",
                )
            for key in row_keys:
                label = key.get(keyboard_attr("keyLabel"))
                if label == ".":
                    key.set(keyboard_attr("keyWidth"), "10%p")
                elif label == ":-)":
                    key.set(keyboard_attr("keyWidth"), "25%p" if has_settings_key else "20%p")

            widths = [
                float(key.get(keyboard_attr("keyWidth"), "10%p").removesuffix("%p"))
                for key in row_keys
            ]
            if abs(sum(widths) - 100.0) > 0.001:
                fail(
                    f"{description} bottom-row widths must total 100%; "
                    f"found {sum(widths):.4f}% in {mode}"
                )

    normalize_bottom_rows(qwerty_root, "Standard QWERTY")
    if any(
        key.get(keyboard_attr("codes")) == "@integer/key_f1"
        for key in qwerty_root.iter("Key")
    ):
        fail("Standard QWERTY must not retain upstream F1 placeholder keys")
    qwerty_root.set(keyboard_attr("layoutRows"), "5")

    def write_layout(path: Path, root: ET.Element) -> None:
        path.parent.mkdir(parents=True, exist_ok=True)
        ET.ElementTree(root).write(path, encoding="utf-8", xml_declaration=True)

    def with_mode_line(root: ET.Element, row_count: int) -> ET.Element:
        clone = ET.fromstring(ET.tostring(root, encoding="utf-8"))
        mode_row = ET.Element("Row", {
            keyboard_attr("keyHeight"): "30dp",
            keyboard_attr("verticalGap"): "0px",
        })
        mode_row.append(ET.Element("Key", {
            keyboard_attr("codes"): "@integer/soulkeys_keycode_mode_line",
            keyboard_attr("keyWidth"): "100%p",
            keyboard_attr("isModifier"): "true",
        }))
        clone.insert(0, mode_row)
        clone.set(keyboard_attr("layoutRows"), str(row_count + 1))
        return clone

    write_layout(xml_dir / "soulkeys_standard.xml", qwerty_root)
    write_layout(
        xml_dir / "soulkeys_standard_seventh.xml",
        with_mode_line(qwerty_root, 5),
    )

    for source_path, output_name in (
        (symbols_path, "soulkeys_standard_symbols.xml"),
        (shifted_symbols_path, "soulkeys_standard_symbols_shift.xml"),
    ):
        symbol_root = ET.parse(source_path).getroot()
        symbol_rows = [node for node in symbol_root if node.tag == "Row"]
        if len(symbol_rows) != 5:
            fail(f"Expected five upstream symbol row definitions in {source_path}")
        if not any(
            row.get(keyboard_attr("keyboardMode")) == "@+id/mode_symbols"
            for row in symbol_rows
        ):
            fail(f"Symbol resource has no normal symbol keyboard mode: {source_path}")
        symbol_root.set(keyboard_attr("layoutRows"), "4")
        symbol_rows_for_picker = [
            row for row in symbol_rows
            if row.get(keyboard_attr("keyboardMode")) == "@+id/mode_symbols"
        ]
        if len(symbol_rows_for_picker) != 1:
            fail(f"Expected one Standard symbol input row in {source_path}")
        symbol_bottom = symbol_rows_for_picker[0]
        if output_name == "soulkeys_standard_symbols.xml":
            picker_candidates = [
                key for key in symbol_bottom.findall("Key")
                if key.get(keyboard_attr("codes")) == "@integer/key_f1"
            ]
        else:
            picker_candidates = [
                key for key in symbol_bottom.findall("Key")
                if key.get(keyboard_attr("keyLabel")) == "„"
            ]
        if len(picker_candidates) != 1:
            fail(f"Could not find the Standard character-picker key slot in {source_path}")
        picker_key = picker_candidates[0]
        picker_key.set(keyboard_attr("codes"), "@integer/soulkeys_keycode_character_panel")
        picker_key.set(keyboard_attr("keyLabel"), "Ω")
        picker_key.set(keyboard_attr("keyWidth"), "10%p")
        picker_key.attrib.pop(keyboard_attr("keyIcon"), None)
        picker_key.attrib.pop(keyboard_attr("iconPreview"), None)
        picker_key.attrib.pop(keyboard_attr("popupKeyboard"), None)
        picker_key.attrib.pop(keyboard_attr("popupCharacters"), None)
        write_layout(xml_dir / output_name, symbol_root)
        write_layout(
            xml_dir / output_name.replace(".xml", "_seventh.xml"),
            with_mode_line(symbol_root, 4),
        )

    switcher = java_dir / "org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
    source = switcher.read_text(encoding="utf-8")
    source = replace_once(
        source,
        """    private KeyboardId makeSymbolsId(boolean hasVoice) {
        if (mFullMode == 1) {""",
        """    private KeyboardId makeSymbolsId(boolean hasVoice) {
        if (isStandardLayout()) {
            return new KeyboardId(standardSymbolsXml(false), KEYBOARDMODE_SYMBOLS, false, hasVoice);
        }
        if (mFullMode == 1) {""",
        "Standard symbol page routing",
    )
    source = replace_once(
        source,
        """    private KeyboardId makeSymbolsShiftedId(boolean hasVoice) {
        if (mFullMode > 0)""",
        """    private KeyboardId makeSymbolsShiftedId(boolean hasVoice) {
        if (isStandardLayout()) {
            return new KeyboardId(standardSymbolsXml(true), KEYBOARDMODE_SYMBOLS, false, hasVoice);
        }
        if (mFullMode > 0)""",
        "Standard shifted symbol page routing",
    )
    source = replace_once(
        source,
        """        if (mFullMode > 0) {
            switch (mode) {""",
        """        if (mFullMode > 0 && !isStandardLayout()) {
            switch (mode) {""",
        "Terminal layout selection",
    )
    source = replace_once(
        source,
        "        int keyboardRowsResId = KBD_QWERTY;",
        "        int keyboardRowsResId = isStandardLayout() ? standardKeyboardXml() : KBD_QWERTY;",
        "Standard QWERTY resource selection",
    )
    source = replace_once(
        source,
        """                        KBD_SYMBOLS,
                        mHasSettingsKey ? KEYBOARDMODE_SYMBOLS_WITH_SETTINGS_KEY
                                : KEYBOARDMODE_SYMBOLS, false, hasVoice);""",
        """                        isStandardLayout() ? standardSymbolsXml(false) : KBD_SYMBOLS,
                        mHasSettingsKey ? KEYBOARDMODE_SYMBOLS_WITH_SETTINGS_KEY
                                : KEYBOARDMODE_SYMBOLS, false, hasVoice);""",
        "Standard symbols resource selection",
    )
    source = replace_once(
        source,
        "keyboard.setVoiceMode(hasVoiceButton(id.mXml == R.xml.kbd_symbols), mHasVoice);",
        """boolean standardSymbols = id.mXml == R.xml.soulkeys_standard_symbols
                    || id.mXml == R.xml.soulkeys_standard_symbols_seventh
                    || id.mXml == R.xml.soulkeys_standard_symbols_shift
                    || id.mXml == R.xml.soulkeys_standard_symbols_shift_seventh;
            keyboard.setVoiceMode(
                    hasVoiceButton(id.mXml == R.xml.kbd_symbols || standardSymbols), mHasVoice);""",
        "Standard symbols voice key routing",
    )
    source = replace_once(
        source,
        """        if (mFullMode > 0) {
            boolean shifted = mInputView.isShiftAll();""",
        """        if (mFullMode > 0 && !isStandardLayout()) {
            boolean shifted = mInputView.isShiftAll();""",
        "Standard symbol Shift-page behavior",
    )
    source = replace_once(
        source,
        """        } else if ("soulkeys_mode_line_layout".equals(key)) {
            mKeyboards.clear();""",
        """        } else if ("soulkeys_mode_line_layout".equals(key)
                || SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)) {
            mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary);
            mSymbolsShiftedId = makeSymbolsShiftedId(mHasVoice && !mVoiceOnPrimary);
            mKeyboards.clear();""",
        "Keyboard layout and mode-line preference listener",
    )

    helper = """    private boolean isStandardLayout() {
        return SoulKeysPreferences.getKeyboardLayout(
                PreferenceManager.getDefaultSharedPreferences(mInputMethodService))
                == SoulKeysModes.KeyboardLayout.STANDARD;
    }

    private int standardKeyboardXml() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(mInputMethodService);
        return "seventh".equals(prefs.getString("soulkeys_mode_line_layout", "seventh"))
                ? R.xml.soulkeys_standard_seventh : R.xml.soulkeys_standard;
    }

    private int standardSymbolsXml(boolean shifted) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(mInputMethodService);
        boolean seventh = "seventh".equals(prefs.getString("soulkeys_mode_line_layout", "seventh"));
        if (shifted) {
            return seventh ? R.xml.soulkeys_standard_symbols_shift_seventh
                    : R.xml.soulkeys_standard_symbols_shift;
        }
        return seventh ? R.xml.soulkeys_standard_symbols_seventh
                : R.xml.soulkeys_standard_symbols;
    }

"""
    source = replace_once(
        source,
        "    public boolean isFullMode() {",
        helper + "    public boolean isFullMode() {",
        "KeyboardSwitcher Standard layout helpers",
    )
    for marker in (
        "private boolean isStandardLayout()",
        "standardKeyboardXml()",
        "standardSymbolsXml(boolean shifted)",
        "SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)",
        "R.xml.soulkeys_standard_seventh",
        "R.xml.soulkeys_standard_symbols_shift_seventh",
        "mFullMode > 0 && !isStandardLayout()",
        "mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary)",
    ):
        if marker not in source:
            fail(f"Standard QWERTY runtime routing is incomplete: {marker}")
    switcher.write_text(source, encoding="utf-8")

    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    ime_source = ime.read_text(encoding="utf-8")
    ime_source = replace_once(
        ime_source,
        "        switch (primaryCode) {\n        case Keyboard.KEYCODE_DELETE:",
        """        switch (primaryCode) {
        case SoulKeysModes.KEYCODE_CHARACTER_PANEL:
            showSoulKeysCharacterPanel();
            break;
        case Keyboard.KEYCODE_DELETE:""",
        "Standard character-picker key dispatch",
    )
    picker_method = '''    private void showSoulKeysCharacterPanel() {
        if (mKeyboardSwitcher == null || mKeyboardSwitcher.getInputView() == null
                || mKeyboardSwitcher.getInputView().getWindowToken() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Characters");
        builder.setCancelable(true);
        builder.setItems(SoulKeysCharacterPanel.labels(),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        String character = SoulKeysCharacterPanel.characterAt(which);
                        if (character.isEmpty()) return;
                        InputConnection connection = getCurrentInputConnection();
                        if (connection != null && connection.commitText(character, 1)) {
                            updateShiftKeyState(getCurrentInputEditorInfo());
                        }
                    }
                });
        builder.setNegativeButton(android.R.string.cancel, null);
        AlertDialog dialog = builder.create();
        Window window = dialog.getWindow();
        if (window == null) return;
        WindowManager.LayoutParams params = window.getAttributes();
        params.token = mKeyboardSwitcher.getInputView().getWindowToken();
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG;
        window.setAttributes(params);
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        dialog.show();
    }

'''
    ime_source = replace_once(
        ime_source,
        "    public void onText(CharSequence text) {",
        picker_method + "    public void onText(CharSequence text) {",
        "Standard character-picker dialog method",
    )
    ime.write_text(ime_source, encoding="utf-8")
