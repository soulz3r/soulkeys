"""Focused input method defaults preparation."""

from .common import *


def prepare_input_method_defaults(res_dir: Path) -> None:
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
