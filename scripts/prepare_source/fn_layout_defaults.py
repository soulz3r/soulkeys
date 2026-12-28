"""Focused fn layout defaults preparation."""

from .common import *


def prepare_fn_layout_defaults(res_dir: Path) -> None:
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

    full_layout_path = res_dir / "xml/kbd_full.xml"
    if not full_layout_path.is_file():
        fail(f"Required full Terminal layout is missing: {full_layout_path}")
    try:
        full_root = ET.parse(full_layout_path).getroot()
    except ET.ParseError as exc:
        fail(f"Cannot parse {full_layout_path}: {exc}")
    full_rows = [node for node in full_root if node.tag == "Row"]
    try:
        full_layout_rows = int(full_root.get(
            keyboard_attr("layoutRows"), str(len(full_rows))))
    except ValueError:
        fail("Invalid layoutRows value in kbd_full.xml")
    from .mode_line_layout import create_mode_line_row
    full_root.insert(0, create_mode_line_row())
    full_root.set(keyboard_attr("layoutRows"), str(full_layout_rows + 1))
    full_seventh = res_dir / "xml/kbd_full_seventh.xml"
    ET.ElementTree(full_root).write(
        full_seventh, encoding="utf-8", xml_declaration=True)

    def write_mode_line_variant(source_root: ET.Element, source_name: str,
            output_name: str) -> None:
        root = ET.fromstring(ET.tostring(source_root, encoding="utf-8"))
        rows = [node for node in root if node.tag == "Row"]
        if not rows:
            fail(f"Function layout has no rows: {source_name}")
        from .mode_line_layout import create_mode_line_row
        mode_line_row = create_mode_line_row()
        root.insert(0, mode_line_row)
        try:
            original_rows = int(root.get(keyboard_attr("layoutRows"), str(len(rows))))
        except ValueError:
            fail(f"Invalid layoutRows value in {source_name}")
        root.set(keyboard_attr("layoutRows"), str(original_rows + 1))
        output = res_dir / "xml" / output_name
        ET.ElementTree(root).write(output, encoding="utf-8", xml_declaration=True)

    write_mode_line_variant(
        fn_tree.getroot(), "kbd_compact_fn.xml", "kbd_compact_fn_seventh.xml")

    full_fn_path = res_dir / "xml/kbd_full_fn.xml"
    if not full_fn_path.is_file():
        fail(f"Required full function layout is missing: {full_fn_path}")
    try:
        full_fn_root = ET.parse(full_fn_path).getroot()
    except ET.ParseError as exc:
        fail(f"Cannot parse {full_fn_path}: {exc}")
    write_mode_line_variant(
        full_fn_root, "kbd_full_fn.xml", "kbd_full_fn_seventh.xml")
