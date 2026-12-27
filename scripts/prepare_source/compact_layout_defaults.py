"""Focused compact layout defaults preparation."""

from .common import *


def prepare_compact_layout_defaults(res_dir: Path) -> None:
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
    
    # The dedicated seventh row is the only supported mode-line surface.
    # The six-row base remains a generation input, never an alternate mode-line layout.
    seventh_root = ET.fromstring(ET.tostring(compact_root, encoding="utf-8"))
    mode_line_row = ET.Element("Row", {
        keyboard_attr("keyHeight"): "44dp",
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
    # Terminal symbol pages get the same dedicated status row as the main layout.
    for source_name, output_name in (
        ("kbd_symbols.xml", "kbd_symbols_seventh.xml"),
        ("kbd_symbols_shift.xml", "kbd_symbols_shift_seventh.xml"),
    ):
        symbol_path = res_dir / "xml" / source_name
        if not symbol_path.is_file():
            fail(f"Required Terminal symbol keyboard resource is missing: {symbol_path}")
        try:
            symbol_root = ET.parse(symbol_path).getroot()
        except ET.ParseError as exc:
            fail(f"Cannot parse {symbol_path}: {exc}")
        original_rows = symbol_root.get(keyboard_attr("layoutRows"), "4")
        try:
            row_count = int(original_rows)
        except ValueError:
            fail(f"Invalid layoutRows value in {symbol_path}: {original_rows}")
        symbol_mode_row = ET.Element("Row", {
            keyboard_attr("keyHeight"): "44dp",
            keyboard_attr("verticalGap"): "0px",
        })
        symbol_mode_row.append(ET.Element("Key", {
            keyboard_attr("codes"): "@integer/soulkeys_keycode_mode_line",
            keyboard_attr("keyWidth"): "100%p",
            keyboard_attr("isModifier"): "true",
        }))
        symbol_root.insert(0, symbol_mode_row)
        symbol_root.set(keyboard_attr("layoutRows"), str(row_count + 1))
        output_path = res_dir / "xml" / output_name
        ET.ElementTree(symbol_root).write(
            output_path, encoding="utf-8", xml_declaration=True)
