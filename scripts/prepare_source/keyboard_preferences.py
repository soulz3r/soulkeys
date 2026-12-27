"""Focused keyboard preferences preparation."""

from .common import *


def prepare_keyboard_preferences(res_dir: Path) -> None:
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
