"""Printable key repeat behavior preparation."""

from .common import *


def prepare_repeatable_character_keys(res_dir: Path) -> None:
    """Make printable keys repeat while held, without repeating modifier keys."""
    for filename in ("kbd_compact.xml", "kbd_compact_fn.xml"):
        path = res_dir / "xml" / filename
        try:
            tree = ET.parse(path)
        except ET.ParseError as exc:
            fail(f"Cannot parse {path}: {exc}")

        changed = 0
        for key in tree.getroot().iter("Key"):
            label = key.get(keyboard_attr("keyLabel"))
            codes = key.get(keyboard_attr("codes"))
            is_modifier = key.get(keyboard_attr("isModifier")) == "true"
            is_space = codes == "@integer/key_space"
            if (label is not None and codes is None and not is_modifier) or is_space:
                key.set(keyboard_attr("isRepeatable"), "true")
                changed += 1

        if changed == 0:
            fail(f"No printable character keys were made repeatable in {path}")
        tree.write(path, encoding="utf-8", xml_declaration=True)
        print(f"[INFO] Repeatable printable keys: {filename} ({changed})")
