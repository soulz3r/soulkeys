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
seventh_path = root.parent / "kbd_compact_seventh.xml"
seventh = ET.parse(seventh_path).getroot()

modes_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java"
modes_source = modes_path.read_text(encoding="utf-8")
keycodes_path = base / "app/src/main/res/values/soulkeys_keycodes.xml"
keycodes_source = keycodes_path.read_text(encoding="utf-8")

view_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
view_source = view_path.read_text(encoding="utf-8")
renderer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
renderer_source = renderer_path.read_text(encoding="utf-8")

manifest_path = base / "build/work/AndroidManifest.xml"
manifest = ET.parse(manifest_path).getroot()
application = manifest.find("application")

activity_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
activity = activity_path.read_text(encoding="utf-8")

keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
keymap_source = keymap_path.read_text(encoding="utf-8")
readline_keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java"
readline_keymap_source = readline_keymap_path.read_text(encoding="utf-8")
keymap_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
keymap_store = keymap_store_path.read_text(encoding="utf-8")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
ime_source = ime_path.read_text(encoding="utf-8")
hardware_start = ime_source.find("private boolean handleSoulKeysHardwareKeyDown")
hardware_end = ime_source.find("private boolean handleSoulKeysHardwareKeyUp", hardware_start + 1)

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
sound_manager_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
sound_manager = sound_manager_path.read_text(encoding="utf-8")

switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
switcher_source = switcher_path.read_text(encoding="utf-8")

soft_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java"
soft_adapter_source = soft_adapter_path.read_text(encoding="utf-8")
