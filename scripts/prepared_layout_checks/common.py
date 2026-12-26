"""Shared read-only context for prepared-source architecture checks."""

from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

base = Path(__file__).resolve().parents[2]
prepare_source_package = base / "scripts/prepare_source"
prepare_source = (base / "scripts/prepare-source.py").read_text(encoding="utf-8")
for prepare_path in sorted(prepare_source_package.rglob("*.py")):
    prepare_source += "\n" + prepare_path.read_text(encoding="utf-8")
for template_path in sorted(
        (prepare_source_package / "templates" / "editor_mode").glob("*.javafrag")):
    prepare_source += "\n" + template_path.read_text(encoding="utf-8")

ns = "{http://schemas.android.com/apk/res-auto}"
root = base / "build/work/res/xml/kbd_compact.xml"
layout = ET.parse(root).getroot()
keys = list(layout.iter("Key"))
rows = [node for node in layout if node.tag == "Row"]

view_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
view_source = view_path.read_text(encoding="utf-8")
renderer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
renderer_source = renderer_path.read_text(encoding="utf-8")
manifest_path = base / "build/work/AndroidManifest.xml"
manifest = ET.parse(manifest_path).getroot()
application = manifest.find("application")
activity = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java").read_text(encoding="utf-8")
ime_source = (base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java").read_text(encoding="utf-8")
keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java").read_text(encoding="utf-8")
readline_keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java").read_text(encoding="utf-8")
