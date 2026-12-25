#!/usr/bin/env python3
"""Create a disposable, branded build tree from the pinned Hacker's Keyboard source."""

from __future__ import annotations

import base64
import binascii
import copy
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

from soulkeys_motion import prepare_motion
from soulkeys_sound import prepare_sound

UPSTREAM_PACKAGE = "org.pocketworkstation.pckeyboard"
ANDROID_NS = "http://schemas.android.com/apk/res/android"
KEYBOARD_NS = "http://schemas.android.com/apk/res-auto"
ET.register_namespace("android", ANDROID_NS)
ET.register_namespace("app", KEYBOARD_NS)


def fail(message: str) -> None:
    raise SystemExit(f"[ERROR] {message}")


def copy_required(source: Path, destination: Path) -> None:
    if not source.exists():
        fail(f"Required upstream path is missing: {source}")
    if source.is_dir():
        shutil.copytree(source, destination)
    else:
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)


def overlay_project_resources(res_dir: Path) -> None:
    """Overlay SoulKeys-owned Android resources after copying upstream resources."""
    project_root = Path(__file__).resolve().parents[1]
    source_res = project_root / "app/src/main/res"
    if not source_res.is_dir():
        fail(f"SoulKeys-owned Android resources are missing: {source_res}")

    for source in sorted(source_res.rglob("*")):
        if not source.is_file():
            continue
        destination = res_dir / source.relative_to(source_res)
        destination.parent.mkdir(parents=True, exist_ok=True)

        # Values files are overlays, not replacements: keep upstream resources
        # that SoulKeys does not explicitly override (for example key-repeat
        # timing and candidate-strip dimensions).
        if source.parent.name.startswith("values") and destination.is_file() and source.suffix == ".xml":
            try:
                overlay_tree = ET.parse(source)
                base_tree = ET.parse(destination)
            except ET.ParseError as exc:
                fail(f"Cannot merge Android values resource {source}: {exc}")
            overlay_root = overlay_tree.getroot()
            base_root = base_tree.getroot()
            if overlay_root.tag != base_root.tag:
                fail(f"Android values root mismatch while merging {source}")
            for item in list(overlay_root):
                name = item.get("name")
                if name is None:
                    fail(f"Unnamed top-level Android value in {source}")
                resource_type = item.get("type")
                for existing in list(base_root):
                    if (existing.tag, existing.get("name"), existing.get("type")) == (
                        item.tag, name, resource_type
                    ):
                        base_root.remove(existing)
                base_root.append(copy.deepcopy(item))
            base_tree.write(destination, encoding="utf-8", xml_declaration=True)
        else:
            shutil.copy2(source, destination)




def overlay_project_assets(assets_dir: Path) -> None:
    """Copy SoulKeys-owned packaged assets into the disposable Android tree."""
    project_root = Path(__file__).resolve().parents[1]
    source_assets = project_root / "app/src/main/assets"
    if not source_assets.is_dir():
        return
    for source in sorted(source_assets.rglob("*")):
        if not source.is_file():
            continue
        destination = assets_dir / source.relative_to(source_assets)
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)


def prepare_monkeytype_sound_assets(assets_dir: Path) -> None:
    """Decode the original base64 WAV bundles into byte-identical APK assets."""
    project_root = Path(__file__).resolve().parents[1]
    bundle_root = project_root / "third_party/monkeytype-sounds/packs"
    pack_map = {
        "click": "click1",
        "beep": "click2",
        "pop": "click3",
        "nk-creams": "click4",
        "typewriter": "click5",
        "osu": "click6",
        "hitmarker": "click7",
        "fist-fight": "click14",
        "rubber-keys": "click15",
        "fart": "click16",
        "akko-lavenders": "click17",
        "cherrymx-black-abs": "click18",
        "cherrymx-black-pbt": "click19",
        "cherrymx-blue-abs": "click20",
        "cherrymx-blue-pbt": "click21",
        "cherrymx-brown-pbt": "click22",
        "kailh-box-white": "click23",
        "razer-green": "click24",
        "tealios-v2": "click25",
        "trust-gxt-865": "click26",
    }
    written = 0
    for pack, upstream_directory in pack_map.items():
        bundle_path = bundle_root / (pack + ".json")
        if not bundle_path.is_file():
            fail(f"Missing Monkeytype sound bundle: {bundle_path}")
        try:
            bundle = json.loads(bundle_path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            fail(f"Cannot read Monkeytype sound bundle {bundle_path}: {exc}")
        if (bundle.get("format") != "soulkeys-monkeytype-wav-pack-v1"
                or bundle.get("upstream_directory") != upstream_directory):
            fail(f"Unexpected Monkeytype bundle metadata: {bundle_path}")
        files = bundle.get("files")
        expected_count = int(bundle.get("variant_count", 10))
        if expected_count < 1 or expected_count > 10:
            fail(f"Invalid Monkeytype variant count for {pack}: {expected_count}")
        expected_names = {f"{index}.wav" for index in range(1, expected_count + 1)}
        if not isinstance(files, dict) or set(files) != expected_names:
            fail(f"Monkeytype pack {pack} must contain exactly {expected_count} WAV variants")

        output_dir = assets_dir / "soulkeys/monkeytype-sounds" / pack
        output_dir.mkdir(parents=True, exist_ok=True)
        for name in sorted(expected_names, key=lambda value: int(value.split(".")[0])):
            encoded = files[name]
            if not isinstance(encoded, str):
                fail(f"Invalid encoded WAV in {bundle_path}: {name}")
            # GitHub's base64 file endpoint wraps long payloads with newlines.
            # Whitespace is transport formatting, not part of the original WAV.
            encoded = "".join(encoded.split())
            try:
                data = base64.b64decode(encoded, validate=True)
            except (ValueError, binascii.Error) as exc:
                fail(f"Invalid base64 WAV in {bundle_path}: {name}: {exc}")
            if len(data) < 44 or data[:4] != b"RIFF" or data[8:12] != b"WAVE":
                fail(f"Invalid RIFF/WAVE data in {bundle_path}: {name}")
            (output_dir / name).write_bytes(data)
            written += 1

    if written != 148:
        fail(f"Expected 148 original Monkeytype WAVs, generated {written}")
    print("[INFO] Prepared 20 Monkeytype sound packs (148 original WAV recordings).")

def overlay_project_java(java_dir: Path) -> None:
    """Copy SoulKeys-owned Java sources into the disposable build tree."""
    project_root = Path(__file__).resolve().parents[1]
    source_java = project_root / "app/src/main/java"
    if not source_java.is_dir():
        fail(f"SoulKeys-owned Java sources are missing: {source_java}")
    for source in sorted(source_java.rglob("*.java")):
        destination = java_dir / source.relative_to(source_java)
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)


def android_attr(name: str) -> str:
    return f"{{{ANDROID_NS}}}{name}"


def keyboard_attr(name: str) -> str:
    return f"{{{KEYBOARD_NS}}}{name}"


def prepare_manifest(path: Path, application_id: str) -> None:
    """Expose only the SoulKeys launcher and the upstream IME service."""
    manifest = f"""<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="{application_id}">
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.READ_USER_DICTIONARY" />
    <uses-permission android:name="android.permission.WRITE_USER_DICTIONARY" />
    <uses-feature android:name="android.hardware.microphone" android:required="false" />
    <uses-feature android:name="android.hardware.faketouch" android:required="false" />
    <uses-feature android:name="android.hardware.touchscreen" android:required="false" />
    <application
        android:allowBackup="false"
        android:hardwareAccelerated="true"
        android:label="@string/english_ime_name"
        android:icon="@mipmap/ic_launcher"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <service
            android:name="{UPSTREAM_PACKAGE}.LatinIME"
            android:exported="true"
            android:label="@string/english_ime_name"
            android:permission="android.permission.BIND_INPUT_METHOD">
            <intent-filter>
                <action android:name="android.view.InputMethod" />
            </intent-filter>
            <meta-data android:name="android.view.im" android:resource="@xml/method" />
        </service>
        <activity
            android:name="{UPSTREAM_PACKAGE}.Main"
            android:exported="true"
            android:label="@string/english_ime_name">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity
            android:name="{UPSTREAM_PACKAGE}.SoulKeysSettingsActivity"
            android:exported="false"
            android:label="SoulKeys settings" />
    </application>
</manifest>
"""
    path.write_text(manifest, encoding="utf-8")


def prepare_strings(res_dir: Path) -> None:
    string_files = list(res_dir.glob("values*/strings.xml"))
    if not string_files:
        fail("No values*/strings.xml resources were found")

    for path in string_files:
        try:
            tree = ET.parse(path)
        except ET.ParseError as exc:
            fail(f"Cannot parse {path}: {exc}")
        root = tree.getroot()
        changed = False
        popup_default_count = 0
        swipe_up_default_count = 0
        ctrl_a_default_count = 0
        for item in root.findall("string"):
            name = item.get("name")
            if name == "english_ime_name":
                item.text = "SoulKeys"
                changed = True
            elif name == "english_ime_settings":
                item.text = "SoulKeys settings"
                changed = True
            elif name == "default_ctrl_a_override":
                # Ctrl+A is Readline beginning-of-line, not Select All.
                item.text = "2"
                ctrl_a_default_count += 1
                changed = True
            elif name == "default_popup_content":
                # POPUP_DISABLE (256) | POPUP_AUTOREPEAT (512).
                # SoulKeys repeats marked keys and never opens alternate-key popups.
                item.text = "768"
                popup_default_count += 1
                changed = True
            elif name == "default_swipe_up":
                # The extension row is part of the permanent six-row layout.
                item.text = "none"
                swipe_up_default_count += 1
                changed = True

        if path.parent.name == "values" and swipe_up_default_count != 1:
            fail(
                "Expected exactly one default_swipe_up in base strings.xml "
                f"but found {swipe_up_default_count}"
            )

        if path.parent.name == "values" and ctrl_a_default_count != 1:
            fail(
                "Expected exactly one default_ctrl_a_override in base strings.xml "
                f"but found {ctrl_a_default_count}"
            )

        if path.parent.name == "values" and popup_default_count != 1:
            fail(
                "Expected exactly one default_popup_content in base strings.xml "
                f"but found {popup_default_count}"
            )

        if changed:
            tree.write(path, encoding="utf-8", xml_declaration=True)

    for path in res_dir.rglob("size-defaults.xml"):
        text = path.read_text(encoding="utf-8-sig")
        text, pcount = re.subn(
            r'(<string\s+name="default_keyboard_mode_portrait">)\s*[^<]*(</string>)',
            r'\g<1>1\g<2>', text)
        text, lcount = re.subn(
            r'(<string\s+name="default_keyboard_mode_landscape">)\s*[^<]*(</string>)',
            r'\g<1>1\g<2>', text)
        text, portrait_count = re.subn(
            r'(<string\s+name="default_height_portrait">)\s*[^<]*(</string>)',
            r'\g<1>30%\g<2>', text)
        text, landscape_count = re.subn(
            r'(<string\s+name="default_height_landscape">)\s*[^<]*(</string>)',
            r'\g<1>30%\g<2>', text)
        if pcount > 1 or lcount > 1 or portrait_count > 1 or landscape_count > 1:
            fail(f"Duplicate compact defaults found in {path}")
        if path.parent.name == "values" and (
            pcount != 1 or lcount != 1 or portrait_count != 1 or landscape_count != 1
        ):
            fail(f"Base compact defaults are incomplete in {path}")
        if pcount or lcount or portrait_count or landscape_count:
            path.write_text(text, encoding="utf-8")


def prepare_keyboard_defaults(java_dir: Path, res_dir: Path) -> None:
    """Pin the app to one compact keyboard renderer and hide legacy settings keys."""
    switcher = java_dir / "org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
    text = switcher.read_text(encoding="utf-8")

    # KeyboardSwitcher posts a deferred setInputView() after recreating the
    # keyboard. Route that reattachment through LatinIME so a view is detached
    # from any previous wrapper before a new wrapper is attached.
    set_input_anchor = "                    mInputMethodService.setInputView(mInputView);"
    if text.count(set_input_anchor) != 1:
        fail("Could not locate KeyboardSwitcher input-view attachment")
    text = text.replace(
        set_input_anchor,
        "                    mInputMethodService.setSoulKeysInputView(mInputView);",
    )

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

    # Backslash has no useful shifted hint in the compact utility row.
    # Keep the forward-slash key and its shifted question-mark hint unchanged.
    backslash_keys = [
        key for key in compact_root.iter("Key")
        if key.get(keyboard_attr("keyLabel")) == "\\\\"
    ]
    if len(backslash_keys) != 1:
        fail(f"Expected exactly one backslash key in the compact layout, found {len(backslash_keys)}")
    backslash_keys[0].attrib.pop(keyboard_attr("shiftLabel"), None)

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

    # With Tab moved, divide its former width equally between Ctrl and Alt.
    # Space stays the same size. The bottom row still totals exactly 100%.
    bottom_row_keys = list(bottom_row.findall("Key"))
    bottom_row_widths = {
        "Ctrl": "13.43636364%p",
        "Alt": "13.43636364%p",
        "Space": "34.87272727%p",
    }
    found_bottom_keys = set()
    for key in bottom_row_keys:
        label = key.get(keyboard_attr("keyLabel"))
        codes = key.get(keyboard_attr("codes"))
        if label in ("Ctrl", "Alt"):
            key.set(keyboard_attr("keyWidth"), bottom_row_widths[label])
            found_bottom_keys.add(label)
        elif codes == "@integer/key_space":
            key.set(keyboard_attr("keyWidth"), bottom_row_widths["Space"])
            found_bottom_keys.add("Space")
        elif codes == "@integer/key_tab":
            fail("Tab must be removed from the bottom row")
    if found_bottom_keys != {"Ctrl", "Alt", "Space"}:
        fail("Could not find exactly one Ctrl, Alt and Space key in the bottom row")
    if len(bottom_row_keys) != 8:
        fail(f"Expected 8 bottom-row keys after moving Tab, found {len(bottom_row_keys)}")
    try:
        bottom_row_total = sum(
            float(key.get(keyboard_attr("keyWidth")).removesuffix("%p"))
            for key in bottom_row_keys
        )
    except (AttributeError, TypeError, ValueError):
        fail("Bottom-row key widths must all be explicit percentage values")
    if abs(bottom_row_total - 100.0) > 0.001:
        fail(f"Bottom-row key widths must total 100%, found {bottom_row_total:.4f}%")

    del extension_rows[0].attrib[keyboard_attr("extension")]
    compact_root.set(keyboard_attr("layoutRows"), "6")
    compact_tree.write(compact, encoding="utf-8", xml_declaration=True)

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


def prepare_main_activity(java_dir: Path) -> None:
    """Create the fullscreen SoulKeys setup screen and keyboard-height controls."""
    path = java_dir / "org/pocketworkstation/pckeyboard/Main.java"
    source = r'''/*
 * SoulKeys launcher and IME setup screen.
 *
 * The upstream Apache-2.0 keyboard engine remains in this package. This
 * application entry point is a SoulKeys-owned UI component.
 */
package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.text.InputType;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

public final class Main extends Activity {
    private static final int MIN_HEIGHT_PERCENT = 20;
    private static final int MAX_HEIGHT_PERCENT = 45;
    private static final String HEIGHT_MIGRATION_KEY = "soulkeys_height_30_migrated";

    private SharedPreferences keyboardPrefs;
    private SignalView signalView;

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String themeId() {
        return keyboardPrefs == null ? "phosphor"
                : keyboardPrefs.getString("soulkeys_theme", "phosphor");
    }

    private int background() {
        return SoulKeysTheme.keyboardBackground(themeId());
    }

    private int panelColor() {
        return SoulKeysTheme.background(themeId());
    }

    private int accent() {
        return SoulKeysTheme.accent(themeId());
    }

    private int foreground() {
        return SoulKeysTheme.text(themeId(), Color.rgb(198, 202, 216));
    }

    private int muted() {
        return SoulKeysTheme.hint(themeId(), Color.rgb(119, 125, 153));
    }

    private GradientDrawable surface(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView label(String value, float size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(size);
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout section(LinearLayout parent, String title, String detail) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(surface(panelColor(), 18));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(14);
        parent.addView(card, params);

        TextView heading = label(title, 17, foreground());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(heading);

        TextView description = label(detail, 13, muted());
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(5);
        card.addView(description, descriptionParams);
        return card;
    }

    private Button action(String title, boolean primary, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(title);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(primary ? background() : foreground());
        button.setPadding(dp(14), dp(10), dp(14), dp(10));
        button.setBackground(surface(primary ? accent() : panelColor(), 13));
        if (listener != null) button.setOnClickListener(listener);
        return button;
    }

    private int readHeight(String key) {
        try {
            String value = keyboardPrefs.getString(key, "30").replace("%", "").trim();
            return Math.max(MIN_HEIGHT_PERCENT,
                    Math.min(MAX_HEIGHT_PERCENT, Integer.parseInt(value)));
        } catch (RuntimeException ignored) {
            return 30;
        }
    }

    private void migrateLegacyDefaultHeights() {
        if (keyboardPrefs.getBoolean(HEIGHT_MIGRATION_KEY, false)) return;
        SharedPreferences.Editor editor = keyboardPrefs.edit();
        String portrait = keyboardPrefs.getString("settings_height_portrait", "35");
        String landscape = keyboardPrefs.getString("settings_height_landscape", "55");
        if ("35".equals(portrait) || "35%".equals(portrait)) {
            editor.putString("settings_height_portrait", "30");
        }
        if ("55".equals(landscape) || "55%".equals(landscape)) {
            editor.putString("settings_height_landscape", "30");
        }
        editor.putBoolean(HEIGHT_MIGRATION_KEY, true).apply();
    }

    private void addHeightControl(LinearLayout parent, String title, String key) {
        LinearLayout valueRow = new LinearLayout(this);
        valueRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = label(title, 13, foreground());
        valueRow.addView(name, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        final int initial = readHeight(key);
        TextView value = label(initial + "%", 18, accent());
        value.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valueRow.addView(value);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(12);
        parent.addView(valueRow, rowParams);

        SeekBar slider = new SeekBar(this);
        slider.setMax(MAX_HEIGHT_PERCENT - MIN_HEIGHT_PERCENT);
        slider.setProgress(initial - MIN_HEIGHT_PERCENT);
        slider.setProgressTintList(ColorStateList.valueOf(accent()));
        slider.setThumbTintList(ColorStateList.valueOf(accent()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText((progress + MIN_HEIGHT_PERCENT) + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                keyboardPrefs.edit().putString(key,
                        Integer.toString(bar.getProgress() + MIN_HEIGHT_PERCENT)).apply();
            }
        });
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sliderParams.topMargin = dp(2);
        parent.addView(slider, sliderParams);
    }

    private void addModeChoice(LinearLayout parent, String title, String value,
            String selected, SoulKeysModes.EditorEngine engine) {
        boolean active = value.equals(selected);
        Button choice = action(title + (active ? "  ✓" : ""), active, view -> {
            SoulKeysPreferences.setEditorEngine(keyboardPrefs, engine);
            rebuild();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(7);
        parent.addView(choice, params);
    }

    private void rebuild() {
        if (signalView != null) signalView.stop();
        createHome();
    }

    private void openSettingsPage(String page) {
        Intent intent = new Intent(Main.this, SoulKeysSettingsActivity.class);
        intent.putExtra("soulkeys.settings.page", page);
        startActivity(intent);
    }

    private void addModuleTile(LinearLayout row, String index, String title,
            String detail, String summary, String page) {
        LinearLayout tile = column();
        tile.setPadding(dp(14), dp(13), dp(14), dp(13));
        tile.setBackground(surface(panelColor(), 18));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(title + ". " + detail + ". " + summary);

        TextView code = label(index + "  /  MODULE", 9, accent());
        code.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        tile.addView(code);

        TextView name = label(title, 17, foreground());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = dp(8);
        tile.addView(name, nameParams);

        TextView description = label(detail, 11, muted());
        description.setMaxLines(2);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(3);
        tile.addView(description, detailParams);

        TextView state = label(summary, 10, accent());
        state.setSingleLine(true);
        state.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stateParams.topMargin = dp(8);
        tile.addView(state, stateParams);

        tile.setOnClickListener(view -> openSettingsPage(page));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                0, dp(128), 1.0f);
        tileParams.leftMargin = dp(4);
        tileParams.rightMargin = dp(4);
        row.addView(tile, tileParams);
    }

    private void addQuickToggle(LinearLayout parent, String title,
            String preference, boolean fallback) {
        boolean enabled = keyboardPrefs.getBoolean(preference, fallback);
        Button toggle = action(title + "  ·  " + (enabled ? "ON" : "OFF"),
                enabled, view -> {
                    keyboardPrefs.edit().putBoolean(preference,
                            !keyboardPrefs.getBoolean(preference, fallback)).apply();
                    rebuild();
                });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, dp(44), 1.0f);
        params.leftMargin = dp(3);
        params.rightMargin = dp(3);
        parent.addView(toggle, params);
    }

    private String moduleName(String page) {
        if ("keyboard".equals(page)) return "Keyboard";
        if ("appearance".equals(page)) return "Appearance";
        if ("motion".equals(page)) return "Motion lab";
        if ("sound".equals(page)) return "Sound library";
        if ("feedback".equals(page)) return "Touch response";
        if ("profiles".equals(page)) return "Profiles";
        if ("productivity".equals(page)) return "Productivity";
        if ("accessibility".equals(page)) return "Accessibility";
        return "System";
    }

    private void addKeyboardStatus(LinearLayout parent) {
        String defaultIme = null;
        String enabledImes = null;
        try {
            defaultIme = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.DEFAULT_INPUT_METHOD);
            enabledImes = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_INPUT_METHODS);
        } catch (SecurityException ignored) {
            // Android may restrict secure settings reads; the setup actions remain available.
        }
        boolean selected = defaultIme != null && defaultIme.contains(getPackageName());
        boolean enabled = enabledImes != null && enabledImes.contains(getPackageName());

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(12), dp(12));
        card.setBackground(surface(panelColor(), 17));

        TextView indicator = label(selected ? "●" : "○", 19,
                selected ? accent() : muted());
        card.addView(indicator, new LinearLayout.LayoutParams(dp(30),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout labels = column();
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        labelParams.leftMargin = dp(7);
        labelParams.rightMargin = dp(8);
        card.addView(labels, labelParams);

        TextView state = label(selected ? "ACTIVE  /  CURRENT INPUT"
                : (enabled ? "READY  /  NOT SELECTED" : "SETUP REQUIRED"),
                10, selected ? accent() : foreground());
        state.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        labels.addView(state);
        TextView explanation = label(selected
                ? "SoulKeys is handling your text input."
                : (enabled ? "Choose SoulKeys from Android's keyboard switcher."
                        : "Enable SoulKeys before using it to type."),
                11, muted());
        LinearLayout.LayoutParams explanationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        explanationParams.topMargin = dp(3);
        labels.addView(explanation, explanationParams);

        String buttonLabel = selected ? "Keyboard" : (enabled ? "Choose" : "Enable");
        Button manage = action(buttonLabel, false, view -> {
            if (selected) {
                openSettingsPage("keyboard");
            } else if (enabled) {
                InputMethodManager manager = (InputMethodManager)
                        getSystemService(Context.INPUT_METHOD_SERVICE);
                if (manager != null) manager.showInputMethodPicker();
            } else {
                try {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (android.content.ActivityNotFoundException error) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            }
        });
        card.addView(manage, new LinearLayout.LayoutParams(dp(92), dp(44)));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(12);
        parent.addView(card, cardParams);
    }

    private void createHome() {
        LinearLayout content = column();
        content.setGravity(Gravity.TOP);
        content.setPadding(0, dp(6), 0, dp(20));
        content.setBackgroundColor(background());

        LinearLayout hero = column();
        hero.setPadding(dp(18), dp(17), dp(18), dp(15));
        GradientDrawable heroSurface = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {panelColor(), background(), panelColor()});
        heroSurface.setCornerRadius(dp(23));
        hero.setBackground(heroSurface);

        LinearLayout identity = new LinearLayout(this);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("SOULKEYS  /  FIELD CONSOLE", 10, accent());
        brand.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        identity.addView(brand, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView version = label("0.0.5", 10, muted());
        version.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        identity.addView(version);
        hero.addView(identity);

        TextView headline = label("Input, with\nintention.", 31, foreground());
        headline.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headline.setLineSpacing(dp(1), 1.0f);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headlineParams.topMargin = dp(14);
        hero.addView(headline, headlineParams);

        TextView subtitle = label(
                "A keyboard is an instrument. This is where you tune it.",
                12, muted());
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(5);
        hero.addView(subtitle, subtitleParams);

        signalView = new SignalView(this);
        LinearLayout.LayoutParams signalParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(154));
        signalParams.topMargin = dp(15);
        hero.addView(signalView, signalParams);

        SoulKeysPreferences.migrate(keyboardPrefs);
        String editor = SoulKeysPreferences.getLegacyEditorMode(keyboardPrefs);
        String engine = "emacs".equals(editor) ? "READLINE"
                : ("vim".equals(editor) ? "VIM" : "STANDARD");
        String theme = themeId().startsWith("custom:") ? "CUSTOM PALETTE" : themeId().toUpperCase();
        TextView summary = label("PALETTE  /  " + theme + "        ENGINE  /  " + engine,
                9, accent());
        summary.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = dp(11);
        hero.addView(summary, summaryParams);

        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        content.addView(hero, heroParams);

        addKeyboardStatus(content);

        Button settings = action("Open Field Console  ↗", true, view ->
                openSettingsPage("home"));
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        settingsParams.topMargin = dp(14);
        content.addView(settings, settingsParams);

        Button search = action("⌕   Search settings", false,
                view -> openSettingsPage("search"));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        searchParams.topMargin = dp(7);
        content.addView(search, searchParams);

        TextView modules = label("THE INSTRUMENT  /  EIGHT MODULES", 10, muted());
        modules.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams modulesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(28));
        modulesParams.topMargin = dp(17);
        content.addView(modules, modulesParams);

        String[][] moduleData = {
            {"01", "Keyboard", "Layout, editing engine and screen height.", "TERMINAL", "keyboard"},
            {"02", "Appearance", "Palette, shape, borders and label size.", theme, "appearance"},
            {"03", "Motion lab", "Four independent animation systems.", "MOTION", "motion"},
            {"04", "Sound library", "Packs, samples and output level.",
                    keyboardPrefs.getString("soulkeys_sound_pack", "gboard").toUpperCase(), "sound"},
            {"05", "Touch response", "Haptics and character-preview tuning.",
                    keyboardPrefs.getBoolean("vibrate_on", false) ? "HAPTICS ON" : "HAPTICS OFF", "feedback"},
            {"06", "Profiles", "Save and switch named configurations.",
                    Integer.toString(SoulKeysProfileStore.list(keyboardPrefs).size()) + " SAVED", "profiles"},
            {"07", "Productivity", "Snippets, text macros and clipboard shelf.",
                    "LOCAL  /  PRIVATE", "productivity"},
            {"08", "System", "Accessibility, backup and diagnostics.",
                    "DEVICE  /  CONFIG", "system"}
        };
        for (int i = 0; i < moduleData.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) rowParams.topMargin = dp(8);
            String[] left = moduleData[i];
            addModuleTile(row, left[0], left[1], left[2], left[3], left[4]);
            String[] right = moduleData[i + 1];
            addModuleTile(row, right[0], right[1], right[2], right[3], right[4]);
            content.addView(row, rowParams);
        }

        String pinned = keyboardPrefs.getString("soulkeys_pinned_pages", "");
        if (pinned != null && !pinned.trim().isEmpty()) {
            LinearLayout shortcuts = section(content, "PINNED SETTINGS",
                    "Your starred settings, available without opening the full console.");
            for (String page : pinned.split(",")) {
                if (page.trim().isEmpty() || "home".equals(page) || "search".equals(page)) continue;
                Button shortcut = action(moduleName(page) + "  ↗", false,
                        view -> openSettingsPage(page));
                LinearLayout.LayoutParams shortcutParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
                shortcutParams.topMargin = dp(6);
                shortcuts.addView(shortcut, shortcutParams);
            }
        }

        LinearLayout quick = section(content, "QUICK CONTROLS",
                "One-tap switches for the settings you change most often.");
        LinearLayout quickFirst = new LinearLayout(this);
        quickFirst.setOrientation(LinearLayout.HORIZONTAL);
        addQuickToggle(quickFirst, "Key sounds", "sound_on", false);
        addQuickToggle(quickFirst, "Haptics", "vibrate_on", false);
        quick.addView(quickFirst);
        LinearLayout quickSecond = new LinearLayout(this);
        quickSecond.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams quickSecondParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        quickSecondParams.topMargin = dp(7);
        addQuickToggle(quickSecond, "Character preview", "soulkeys_preview_enabled", true);
        addQuickToggle(quickSecond, "Reduce motion", "soulkeys_reduce_motion", false);
        quick.addView(quickSecond, quickSecondParams);

        LinearLayout footer = section(content, "FIELD NOTES  /  FEEDBACK",
                "Found a fault or have a sharp idea? Send it straight to the project.");
        footer.addView(action("Report a bug  ↗", true, view ->
                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                        "https://github.com/soulz3r/soulkeys/issues/new?template=bug_report.yml&title=%5BBug%5D%20")))),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        LinearLayout.LayoutParams feedbackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        feedbackParams.topMargin = dp(7);
        footer.addView(action("Share an idea or feedback  ↗", false, view ->
                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                        "https://github.com/soulz3r/soulkeys/issues/new?template=feature_request.yml&title=%5BFeedback%5D%20")))),
                feedbackParams);
        TextView signature = label("MADE FOR PEOPLE WHO CARE ABOUT INPUT.", 9, muted());
        signature.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        signature.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams signatureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        signatureParams.topMargin = dp(12);
        content.addView(signature, signatureParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(background());
        scroll.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int[] bars = SoulKeysWindow.systemBarInsets(insets);
            scroll.setPadding(dp(16) + bars[0], dp(12) + bars[1],
                    dp(16) + bars[2], dp(18) + bars[3]);
            return insets;
        });
        setContentView(scroll);
        scroll.requestApplyInsets();
        SoulKeysWindow.applyFullscreen(this);
        if (signalView != null) signalView.start();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        keyboardPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        migrateLegacyDefaultHeights();
        SoulKeysPreferences.migrate(keyboardPrefs);
        createHome();
    }

    @Override protected void onResume() {
        super.onResume();
        if (signalView != null) signalView.start();
    }

    @Override protected void onPause() {
        if (signalView != null) signalView.stop();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (signalView != null) signalView.stop();
        super.onDestroy();
    }

    private final class SignalView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private float phase;

        SignalView(Context context) {
            super(context);
            setContentDescription("Animated phosphor signal trace and keyboard key preview.");
        }

        void start() {
            if (animator != null || !isAttachedToWindow()) return;
            animator = ValueAnimator.ofFloat(0.0f, 1.0f);
            animator.setDuration(5200L);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(value -> {
                phase = (Float) value.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        void stop() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            start();
        }

        @Override protected void onDetachedFromWindow() {
            stop();
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = themeId();
            float width = getWidth();
            float height = getHeight();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int function = SoulKeysTheme.functionBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, Color.rgb(198, 202, 216));
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(0.6f));
            paint.setColor(SoulKeysTheme.hint(theme, Color.rgb(119, 125, 153)));
            paint.setAlpha(28);
            for (int i = 1; i < 8; i++) {
                float x = width * i / 8.0f;
                canvas.drawLine(x, dp(20), x, height - dp(8), paint);
            }
            for (int i = 1; i < 4; i++) {
                float y = height * i / 4.0f;
                canvas.drawLine(dp(5), y, width - dp(5), y, paint);
            }

            Path waveform = new Path();
            float baseline = height * 0.34f;
            float amplitude = height * 0.095f;
            for (int step = 0; step <= 96; step++) {
                float x = width * step / 96.0f;
                float normalized = step / 96.0f;
                float oscillation = (float) Math.sin(
                        (normalized * 4.0f + phase * 2.0f) * Math.PI * 2.0);
                float envelope = 0.42f + 0.58f
                        * (float) Math.pow(Math.sin(normalized * Math.PI), 2.0);
                float y = baseline + oscillation * amplitude * envelope;
                if (step == 0) waveform.moveTo(x, y);
                else waveform.lineTo(x, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(accent);
            paint.setAlpha(205);
            canvas.drawPath(waveform, paint);

            float scanX = phase * width;
            paint.setStrokeWidth(dp(1.0f));
            paint.setColor(accent);
            paint.setAlpha(90);
            canvas.drawLine(scanX, dp(10), scanX, height - dp(8), paint);

            float gap = dp(7);
            float keyHeight = height * 0.30f;
            float keyWidth = (width - gap * 6.0f) / 5.0f;
            float keyY = height * 0.70f;
            String[] labels = {"Esc", "A", "S", "D", "↵"};
            for (int i = 0; i < labels.length; i++) {
                float centerX = gap + keyWidth * 0.5f + i * (keyWidth + gap);
                float distance = Math.abs(phase * 4.0f - i);
                float pulse = (float) Math.exp(-distance * distance * 2.4f);
                float scale = 1.0f - 0.025f * pulse;
                int surface = i == 0 || i == 4 ? function : key;
                surface = blend(surface, SoulKeysTheme.pressedBackground(theme), pulse * 0.34f);
                canvas.save();
                canvas.translate(centerX, keyY);
                canvas.scale(scale, scale);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(surface);
                paint.setAlpha(255);
                canvas.drawRoundRect(-keyWidth * 0.5f, -keyHeight * 0.5f,
                        keyWidth * 0.5f, keyHeight * 0.5f, dp(8), dp(8), paint);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                paint.setTextSize(dp(14));
                paint.setColor(foreground);
                canvas.drawText(labels[i], 0.0f, dp(5), paint);
                canvas.restore();
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            paint.setAlpha(220);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(dp(8));
            paint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText("SIGNAL TRACE  /  001", dp(9), dp(13), paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(accent);
            paint.setAlpha(100);
            canvas.drawRoundRect(dp(1), dp(1), width - dp(1), height - dp(1),
                    dp(11), dp(11), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }

        private int blend(int from, int to, float amount) {
            float p = Math.max(0.0f, Math.min(1.0f, amount));
            int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p);
            int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p);
            int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p);
            return Color.rgb(red, green, blue);
        }
    }
}
'''
    path.write_text(source, encoding="utf-8")



def prepare_editor_modes(java_dir: Path) -> None:
    """Add persistent editor-mode selection and SoulKeys-owned Emacs commands."""
    main = java_dir / "org/pocketworkstation/pckeyboard/Main.java"
    main_text = main.read_text(encoding="utf-8")
    if 'SoulKeysPreferences.getLegacyEditorMode(keyboardPrefs)' not in main_text:
        fail("SoulKeys editor engine selector was not generated")
    main.write_text(main_text, encoding="utf-8")

    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")
    field_anchor = '    private static final String PREF_VOICE_MODE = "voice_mode";'
    field_add = field_anchor + '''
    // SoulKeys editor mode is stored by the SoulKeys launcher/settings screen.
    private String mSoulKeysEditorMode = "default";
    private String mSoulKeysKillBuffer = "";
'''
    if text.count(field_anchor) != 1:
        fail("Could not locate LatinIME preference field anchor")
    text = text.replace(field_anchor, field_add)

    start_anchor = '        sKeyboardSettings.editorPackageName = attribute.packageName;'
    start_add = '''        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(soulKeysPreferences);
        mSoulKeysEditorMode = SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences);
        mSoulKeysKillBuffer = "";
        sKeyboardSettings.editorPackageName = attribute.packageName;'''
    if text.count(start_anchor) != 1:
        fail("Could not locate LatinIME input-view start anchor")
    text = text.replace(start_anchor, start_add)

    method = r'''
    /**
     * Handle Emacs/Readline editing inside SoulKeys. These commands deliberately
     * use InputConnection cursor/deletion APIs instead of forwarding Alt/Ctrl
     * combinations, which Android widgets may reinterpret as selection actions.
     */
    private boolean isSoulKeysSensitiveEditor() {
        EditorInfo editor = getCurrentInputEditorInfo();
        if (editor == null) return false;
        if ((editor.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0) {
            return true;
        }
        int inputClass = editor.inputType & android.text.InputType.TYPE_MASK_CLASS;
        int variation = editor.inputType & android.text.InputType.TYPE_MASK_VARIATION;
        if (inputClass == android.text.InputType.TYPE_CLASS_TEXT) {
            return variation == android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        }
        return inputClass == android.text.InputType.TYPE_CLASS_NUMBER
                && variation == android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }

    private boolean handleSoulKeysEditorCommand(int primaryCode) {
        if (!"emacs".equals(mSoulKeysEditorMode) || (!mModCtrl && !mModAlt)
                || isSoulKeysSensitiveEditor()) {
            return false;
        }
        final InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;

        final int key = Character.toLowerCase(primaryCode);
        final CharSequence beforeValue = ic.getTextBeforeCursor(2048, 0);
        final CharSequence afterValue = ic.getTextAfterCursor(2048, 0);
        final String before = beforeValue == null ? "" : beforeValue.toString();
        final String after = afterValue == null ? "" : afterValue.toString();

        // Raw terminal editors do not expose surrounding text through
        // InputConnection. Send canonical Readline control/Meta bytes so the
        // terminal's line editor handles history, kill-ring and cursor state.
        EditorInfo editor = getCurrentInputEditorInfo();
        if (editor != null && editor.inputType == 0) {
            if (mModCtrl && key >= 'a' && key <= 'z') {
                ic.commitText(Character.toString((char) (key & 0x1f)), 1);
                return true;
            }
            if (mModAlt && key >= 'a' && key <= 'z') {
                ic.commitText(Character.toString((char) 27) + (char) key, 1);
                return true;
            }
            if (mModAlt && primaryCode == Keyboard.KEYCODE_DELETE) {
                ic.commitText(Character.toString((char) 27) + (char) 127, 1);
                return true;
            }
        }

        if (mModCtrl) {
            switch (key) {
            case 'a':
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, charsToLineBoundary(before, true));
                return true;
            case 'e':
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, charsToLineBoundary(after, false));
                return true;
            case 'b':
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, 1);
                return true;
            case 'f':
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, 1);
                return true;
            case 'd':
                ic.deleteSurroundingText(0, SoulKeysReadline.codePointLengthAtStart(after));
                return true;
            case 'h':
                ic.deleteSurroundingText(SoulKeysReadline.codePointLengthBeforeEnd(before), 0);
                return true;
            case 'k': {
                int count = charsToLineBoundary(after, false);
                if (count > 0) {
                    mSoulKeysKillBuffer = after.substring(0, count);
                    ic.deleteSurroundingText(0, count);
                }
                return true;
            }
            case 'u': {
                int count = charsToLineBoundary(before, true);
                if (count > 0) {
                    mSoulKeysKillBuffer = before.substring(before.length() - count);
                    ic.deleteSurroundingText(count, 0);
                }
                return true;
            }
            case 'w': {
                int count = previousWordLength(before);
                if (count > 0) {
                    mSoulKeysKillBuffer = before.substring(before.length() - count);
                    ic.deleteSurroundingText(count, 0);
                }
                return true;
            }
            case 'y':
                if (!mSoulKeysKillBuffer.isEmpty()) ic.commitText(mSoulKeysKillBuffer, 1);
                return true;
            default:
                return false;
            }
        }

        if (mModAlt) {
            if (key == 'b') {
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, previousWordLength(before));
                return true;
            }
            if (key == 'f') {
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, nextWordLength(after));
                return true;
            }
            if (key == 'd') {
                int count = nextWordLength(after);
                if (count > 0) {
                    mSoulKeysKillBuffer = after.substring(0, count);
                    ic.deleteSurroundingText(0, count);
                }
                return true;
            }
            if (primaryCode == Keyboard.KEYCODE_DELETE) {
                int count = previousWordLength(before);
                if (count > 0) {
                    mSoulKeysKillBuffer = before.substring(before.length() - count);
                    ic.deleteSurroundingText(count, 0);
                }
                return true;
            }
        }
        return false;
    }

    private int charsToLineBoundary(String value, boolean backwards) {
        return SoulKeysReadline.charsToLineBoundary(value, backwards);
    }

    private int previousWordLength(String value) {
        return SoulKeysReadline.previousWordLength(value);
    }

    private int nextWordLength(String value) {
        return SoulKeysReadline.nextWordLength(value);
    }

    private void moveSoulKeysCursor(int keyCode, int count) {
        int bounded = Math.min(Math.max(count, 0), 2048);
        for (int i = 0; i < bounded; i++) sendDownUpKeyEvents(keyCode);
    }

'''
    onkey_anchor = '    public void onKey(int primaryCode, int[] keyCodes, int x, int y) {'
    if text.count(onkey_anchor) != 1:
        fail("Could not locate LatinIME onKey method")
    text = text.replace(onkey_anchor, method + onkey_anchor)
    onkey_body_anchor = '''        mLastKeyTime = when;
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    onkey_body_new = '''        mLastKeyTime = when;
        if (handleSoulKeysEditorCommand(primaryCode)) {
            // Match the normal modified-key path: release one-shot modifiers
            // so a consumed Emacs command cannot leave Ctrl/Alt latched.
            handleModifierKeysUp(false, false);
            mKeyboardSwitcher.onKey(primaryCode);
            mEnteredText = null;
            return;
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    if text.count(onkey_body_anchor) != 1:
        fail("Could not hook SoulKeys editor commands into LatinIME.onKey")
    text = text.replace(onkey_body_anchor, onkey_body_new)
    ime.write_text(text, encoding="utf-8")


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


def prepare_keyboard_view(java_dir: Path) -> None:
    view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardView.java"
    text = view.read_text(encoding="utf-8")
    anchor = "        final Resources res = getResources();"
    replacement = (
        "        // SoulKeys keeps the animated key preview but never opens the "
        "legacy alternate-character mini keyboard.\n"
        "        previewLayout = R.layout.key_preview;\n"
        "        mPopupLayout = 0;\n"
        "        a.recycle();\n\n"
        + anchor
    )
    if text.count(anchor) != 1:
        fail("LatinKeyboardView constructor anchor changed upstream")
    text = text.replace(anchor, replacement)
    preview_parent_anchor = "        if (previewLayout != 0) {"
    if text.count(preview_parent_anchor) != 1:
        fail("Could not locate preview popup initialization in LatinKeyboardView")
    text = text.replace(
        preview_parent_anchor,
        preview_parent_anchor + "\n            // The preview popup needs a valid attached window anchor even "
        "when alternate-key popups are disabled.\n"
        "            mMiniKeyboardParent = this;"
    )
    # Persist the keyboard-view constructor changes before editing the base preview renderer.
    view.write_text(text, encoding="utf-8")

    # LatinKeyboardBaseView replaces the preview layout background at runtime.
    # Pin that runtime assignment to the SoulKeys preview surface as well.
    base_view = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    base_text = base_view.read_text(encoding="utf-8")
    import_anchor = "import android.graphics.PorterDuff;\n"
    if base_text.count(import_anchor) != 1:
        fail("Could not locate graphics imports for key settings")
    base_text = base_text.replace(
        import_anchor,
        import_anchor + "import android.graphics.Path;\nimport android.graphics.RectF;\n"
        + "import android.content.SharedPreferences;\n"
        + "import android.preference.PreferenceManager;\n",
    )

    hint_padding_anchor = "        final Rect padding = mPadding;\n"
    if base_text.count(hint_padding_anchor) != 1:
        fail("Could not locate the key-hint drawing padding")
    base_text = base_text.replace(
        hint_padding_anchor,
        hint_padding_anchor
        + "        // Keep faded shift/alternate labels clear of the rounded keycap corner.\n"
        + "        final int hintEdgeInset = Math.round(10.0f * getResources().getDisplayMetrics().density);\n",
    )

    hint_position_anchor = "int x = key.width - padding.right;"
    if base_text.count(hint_position_anchor) != 2:
        fail("Expected exactly two upper-right hint-label positions")
    base_text = base_text.replace(
        hint_position_anchor,
        "int x = key.width - padding.right - hintEdgeInset;",
    )

    draw_anchor = "        final int keyCount = keys.length;\n"
    if base_text.count(draw_anchor) != 1:
        fail("Could not locate the key drawing loop for content clipping")
    base_text = base_text.replace(
        draw_anchor,
        draw_anchor
        + "        // Read visual preferences once per redraw, never once per key.\n"
        + "        final SharedPreferences soulPrefs = PreferenceManager.getDefaultSharedPreferences(getContext());\n"
        + "        final float soulDensity = getResources().getDisplayMetrics().density;\n"
        + "        final float soulLabelScale = Math.max(0.80f, Math.min(1.20f, soulPrefs.getInt(\"soulkeys_key_label_scale\", 100) / 100.0f));\n"
        + "        final String soulKeyFont = soulPrefs.getString(\"soulkeys_key_font\", \"system\");\n"
        + "        final int soulKeyBorderWidth = Math.max(0, Math.min(3, soulPrefs.getInt(\"soulkeys_key_border_width\", 0)));\n"
        + "        final float soulFunctionKeyTint = Math.max(0, Math.min(100, soulPrefs.getInt(\"soulkeys_function_key_tint\", 100))) / 100.0f;\n"
        + "        final float keyCapInset = soulDensity * Math.max(0, soulPrefs.getInt(\"soulkeys_key_gap\", 2)) * 0.5f;\n"
        + "        final float keyCapRadius = soulDensity * Math.max(4, Math.min(20, soulPrefs.getInt(\"soulkeys_key_radius\", 10)));\n"
        + "        final String soulPressAnimation = soulPrefs.getString(\"soulkeys_press_animation\", soulPrefs.getBoolean(\"soulkeys_press_scale\", true) ? \"spring\" : \"off\");\n"
        + "        final String soulTheme = soulPrefs.getString(\"soulkeys_theme\", \"phosphor\");\n"
        + "        canvas.drawColor(SoulKeysTheme.keyboardBackground(soulTheme));\n"
        + "        final int soulTextColor = SoulKeysTheme.text(soulTheme, mKeyTextColor);\n"
        + "        final int soulHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);\n"
        + "        final int soulAccentColor = SoulKeysTheme.accent(soulTheme);\n"
        + "        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n"
        + "        paintHint.setColor(soulHintColor);\n"
        + "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        final Paint soulKeyBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        soulKeyBorderPaint.setStyle(Paint.Style.STROKE);\n"
        + "        final Paint soulKeyPulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        + "        soulKeyPulsePaint.setStyle(Paint.Style.STROKE);\n"
        + "        final Path keyContentClip = new Path();\n"
        + "        final RectF keyContentBounds = new RectF();\n"
        + "        final RectF soulKeyPulseBounds = new RectF();\n",
    )

    paint_color_anchor = "            paint.setColor(key.isCursor ? mKeyCursorColor : mKeyTextColor);"
    if base_text.count(paint_color_anchor) != 1:
        fail("Could not locate the key label color assignment")
    base_text = base_text.replace(
        paint_color_anchor,
        "            paint.setColor(key.isCursor ? soulCursorColor : soulTextColor);",
    )

    background_draw_anchor = """            float yscale = 1.0f;
            final Rect bounds = keyBackground.getBounds();
            if (key.width != bounds.right || key.height != bounds.bottom) {
                int minHeight = keyBackground.getMinimumHeight();
                if (minHeight > key.height) {
                    yscale = (float) key.height / minHeight;
                    keyBackground.setBounds(0, 0, key.width, minHeight);
                } else {
                    keyBackground.setBounds(0, 0, key.width, key.height);
                }
            }
            canvas.translate(key.x + kbdPaddingLeft, key.y + kbdPaddingTop);
            if (yscale != 1.0f) {
                canvas.save();
                canvas.scale(1.0f, yscale);
            }
            if (mBackgroundAlpha != 255) {
                keyBackground.setAlpha(mBackgroundAlpha);
            }
            keyBackground.draw(canvas);
            if (yscale != 1.0f)  canvas.restore();"""
    background_draw_replacement = """            canvas.save();
            canvas.translate(key.x + kbdPaddingLeft, key.y + kbdPaddingTop);
            boolean soulKeyPressed = false;
            boolean soulKeyChecked = false;
            boolean soulKeyFunction = false;
            for (int state : drawableState) {
                if (state == android.R.attr.state_pressed) soulKeyPressed = true;
                else if (state == android.R.attr.state_checked) soulKeyChecked = true;
                else if (state == android.R.attr.state_single) soulKeyFunction = true;
            }
            float soulPressRaw = getSoulPressProgress(key);
            float soulPressLimit = "spring".equals(soulPressAnimation) ? 1.12f : 1.0f;
            float soulPressVisual = "off".equals(soulPressAnimation)
                    ? (soulKeyPressed ? 1.0f : 0.0f)
                    : Math.max(0.0f, Math.min(soulPressLimit, soulPressRaw));
            float soulPressStrength = "impact".equals(soulPressAnimation) ? 0.075f
                    : ("bounce".equals(soulPressAnimation) ? 0.085f
                    : ("glow".equals(soulPressAnimation) ? 0.025f
                    : ("pulse".equals(soulPressAnimation) ? 0.06f
                    : ("squish".equals(soulPressAnimation) ? 0.09f
                    : ("tilt".equals(soulPressAnimation) ? 0.035f
                    : ("soft".equals(soulPressAnimation) ? 0.032f : 0.055f))))));
            if (!"off".equals(soulPressAnimation)) {
                float pressProgress = Math.max(0.0f,
                        Math.min(soulPressLimit, soulPressRaw));
                float pressScaleX = 1.0f - pressProgress * soulPressStrength;
                float pressScaleY = pressScaleX;
                if ("squish".equals(soulPressAnimation)) {
                    pressScaleX = 1.0f + 0.025f * pressProgress;
                    pressScaleY = 1.0f - 0.09f * pressProgress;
                } else if ("tilt".equals(soulPressAnimation)) {
                    float direction = key.x + key.width * 0.5f
                            < mKeyboard.getMinWidth() * 0.5f ? 1.0f : -1.0f;
                    canvas.rotate(direction * 1.35f * pressProgress,
                            key.width * 0.5f, key.height * 0.5f);
                    pressScaleX = 1.0f - 0.02f * pressProgress;
                    pressScaleY = pressScaleX;
                }
                canvas.scale(pressScaleX, pressScaleY,
                        key.width * 0.5f, key.height * 0.5f);
            }
            float soulLayerProgress = getSoulLayerFrameProgress(key);
            if (mSoulLayerAnimator != null && soulLayerProgress < 1.0f) {
                float layerFold = Math.abs(2.0f * soulLayerProgress - 1.0f);
                float layerWave = (float) Math.sin(Math.PI * soulLayerProgress);
                float layerScaleX = 0.84f + 0.16f * layerFold;
                float layerScaleY = 0.94f + 0.06f * layerFold;
                float layerDirection = key.x + key.width * 0.5f
                        < mKeyboard.getMinWidth() * 0.5f ? -1.0f : 1.0f;
                canvas.rotate(layerDirection * 2.6f * layerWave,
                        key.width * 0.5f, key.height * 0.5f);
                canvas.scale(layerScaleX, layerScaleY,
                        key.width * 0.5f, key.height * 0.5f);
            }
            float soulShiftProgress = getSoulShiftFrameProgress(key);
            if (mSoulShiftAnimator != null && soulShiftProgress < 1.0f) {
                float shiftWave = (float) Math.sin(Math.PI * soulShiftProgress);
                boolean soulShiftKey = key.codes != null && key.codes.length > 0
                        && key.codes[0] == Keyboard.KEYCODE_SHIFT;
                float shiftStrength = soulShiftKey ? 1.8f : 1.0f;
                canvas.rotate(shiftWave * shiftStrength,
                        key.width * 0.5f, key.height * 0.5f);
                float shiftScale = 1.0f - 0.025f * shiftWave;
                canvas.scale(shiftScale, shiftScale,
                        key.width * 0.5f, key.height * 0.5f);
            }
            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));
            int soulKeyRestColor = soulKeyChecked ? SoulKeysTheme.pressedBackground(soulTheme)
                    : (soulKeyFunction
                            ? blendSoulMotionColor(SoulKeysTheme.background(soulTheme),
                                    SoulKeysTheme.functionBackground(soulTheme), soulFunctionKeyTint)
                            : SoulKeysTheme.background(soulTheme));
            int soulKeyBackgroundColor = blendSoulMotionColor(
                    soulKeyRestColor, SoulKeysTheme.pressedBackground(soulTheme), soulPressVisual);
            if (mSoulLayerAnimator != null && soulLayerProgress < 1.0f) {
                float transitionPulse = 0.18f
                        * (float) Math.sin(Math.PI * soulLayerProgress);
                soulKeyBackgroundColor = blendSoulMotionColor(
                        soulKeyBackgroundColor, soulAccentColor, transitionPulse);
            }
            if (mSoulShiftAnimator != null && soulShiftProgress < 1.0f) {
                float shiftPulse = 0.13f
                        * (float) Math.sin(Math.PI * soulShiftProgress);
                soulKeyBackgroundColor = blendSoulMotionColor(
                        soulKeyBackgroundColor, soulAccentColor, shiftPulse);
            }
            if (soulPressVisual > 0.001f && !"off".equals(soulPressAnimation)) {
                soulKeyPulsePaint.setColor(soulAccentColor);
                int glowPasses = "glow".equals(soulPressAnimation) ? 3 : 1;
                for (int glowPass = 0; glowPass < glowPasses; glowPass++) {
                    soulKeyPulseBounds.set(keyContentBounds);
                    float spread = "glow".equals(soulPressAnimation)
                            ? (0.8f + glowPass * 1.7f) * soulDensity
                            : ("pulse".equals(soulPressAnimation)
                                    ? (1.0f - Math.min(1.0f, soulPressVisual)) * 2.5f * soulDensity
                                    : 0.0f);
                    soulKeyPulseBounds.inset(-soulDensity - spread, -soulDensity - spread);
                    int pulseAlpha = "impact".equals(soulPressAnimation) ? 82
                            : ("glow".equals(soulPressAnimation) ? 76 - glowPass * 18
                                    : ("pulse".equals(soulPressAnimation) ? 132 : 60));
                    soulKeyPulsePaint.setAlpha(Math.max(0, Math.min(255,
                            Math.round(pulseAlpha * Math.min(1.0f, soulPressVisual)
                                    * (mBackgroundAlpha / 255.0f)))));
                    float stroke = "impact".equals(soulPressAnimation) ? 1.1f
                            : ("glow".equals(soulPressAnimation) ? 1.5f - glowPass * 0.3f
                                    : ("pulse".equals(soulPressAnimation) ? 1.35f : 0.75f));
                    soulKeyPulsePaint.setStrokeWidth(soulDensity * stroke);
                    canvas.drawRoundRect(soulKeyPulseBounds,
                            keyCapRadius + soulDensity + spread,
                            keyCapRadius + soulDensity + spread, soulKeyPulsePaint);
                }
            }
            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);
            soulKeyBackgroundPaint.setAlpha(mBackgroundAlpha);
            canvas.drawRoundRect(keyContentBounds, keyCapRadius, keyCapRadius,
                    soulKeyBackgroundPaint);
            if (soulKeyBorderWidth > 0) {
                soulKeyBorderPaint.setColor(SoulKeysTheme.functionBackground(soulTheme));
                soulKeyBorderPaint.setAlpha(Math.max(0, Math.min(255, mBackgroundAlpha)));
                soulKeyBorderPaint.setStrokeWidth(soulDensity * soulKeyBorderWidth);
                float borderInset = soulDensity * soulKeyBorderWidth * 0.5f;
                RectF borderBounds = new RectF(keyContentBounds);
                borderBounds.inset(borderInset, borderInset);
                canvas.drawRoundRect(borderBounds, Math.max(0.0f, keyCapRadius - borderInset),
                        Math.max(0.0f, keyCapRadius - borderInset), soulKeyBorderPaint);
            }
            keyContentClip.reset();
            keyContentClip.addRoundRect(keyContentBounds, keyCapRadius,
                    keyCapRadius, Path.Direction.CW);
            canvas.clipPath(keyContentClip);"""
    if base_text.count(background_draw_anchor) != 1:
        fail("Could not locate the upstream key-background drawing block")
    base_text = base_text.replace(background_draw_anchor, background_draw_replacement)


    # Scale primary labels and corner hints from SoulKeys appearance preferences.
    label_scales = (
        ("labelSize = (int)(mLabelTextSize * mLabelScale);",
         "labelSize = (int)(mLabelTextSize * mLabelScale * soulLabelScale);", 1),
        ("labelSize = (int)(mKeyTextSize * mLabelScale);",
         "labelSize = (int)(mKeyTextSize * mLabelScale * soulLabelScale);", 1),
        ("int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale);",
         "int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale * soulLabelScale);", 2),
    )
    for old_label, new_label, expected_count in label_scales:
        if base_text.count(old_label) != expected_count:
            fail("Could not locate all upstream key-label size calculations")
        base_text = base_text.replace(old_label, new_label)

    font_anchor = "                paint.setFakeBoldText(key.isCursor);\n"
    if base_text.count(font_anchor) != 1:
        fail("Could not locate the key label typeface assignment")
    font_replacement = """                if ("monospace".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.MONOSPACE);
                } else if ("sans".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.SANS_SERIF);
                } else if ("serif".equals(soulKeyFont)) {
                    paint.setTypeface(Typeface.SERIF);
                }
    """ + font_anchor
    base_text = base_text.replace(font_anchor, font_replacement)

    key_restore_anchor = "            canvas.translate(-key.x - kbdPaddingLeft, -key.y - kbdPaddingTop);\n"
    if base_text.count(key_restore_anchor) != 1:
        fail("Could not locate the per-key canvas restore")
    base_text = base_text.replace(key_restore_anchor, "            canvas.restore();\n")


    preview_time_anchor = "    protected int mPopupPreviewDisplayedY;"
    if base_text.count(preview_time_anchor) != 1:
        fail("Could not locate the preview timestamp field anchor")
    base_text = base_text.replace(
        preview_time_anchor,
        preview_time_anchor + "\n"
        "    private long mSoulKeysPreviewShownAt;",
    )

    dismiss_preview_anchor = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), delay);
            }
        }"""
    dismiss_preview_replacement = """        public void dismissPreview(long delay) {
            if (mPreviewPopup.isShowing()) {
                long elapsed = SystemClock.uptimeMillis() - mSoulKeysPreviewShownAt;
                SharedPreferences previewPrefs =
                        PreferenceManager.getDefaultSharedPreferences(getContext());
                long minimumVisible = Math.max(120L, Math.min(360L,
                        previewPrefs.getInt("soulkeys_preview_duration", 180)));
                long remaining = Math.max(0L, minimumVisible - elapsed);
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW),
                        Math.max(delay, remaining));
            }
        }"""
    if base_text.count(dismiss_preview_anchor) != 1:
        fail("Could not locate the preview dismissal timer")
    base_text = base_text.replace(dismiss_preview_anchor, dismiss_preview_replacement)

    preview_typeface_anchor = "mPreviewText.setTypeface(mKeyTextStyle);"
    if base_text.count(preview_typeface_anchor) != 1:
        fail("Could not locate the preview typeface assignment")
    base_text = base_text.replace(
        preview_typeface_anchor,
        'mPreviewText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));\n'
        '        mPreviewText.setTextSize(Math.max(20, Math.min(34, soulPreviewPrefs.getInt("soulkeys_preview_size", 26))));',
    )
    # The pinned upstream showKey() method lives in LatinKeyboardBaseView.
    # Hide all non-printable previews before any label/icon rendering.
    preview_key_anchor = """        if (key == null)
            return;
        //Log.i(TAG, "showKey() for " + this);"""
    preview_key_replacement = """        if (key == null)
            return;
        SharedPreferences soulPreviewPrefs =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        if (!soulPreviewPrefs.getBoolean("soulkeys_preview_enabled", true)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        // SoulKeys previews only printable single-character keys.
        if (key.modifier || key.icon != null || key.codes == null
                || key.codes.length == 0 || key.codes[0] <= 0
                || key.label == null || key.label.length() != 1
                || Character.isWhitespace(key.label.charAt(0))
                || Character.isISOControl(key.label.charAt(0))) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        mSoulKeysPreviewShownAt = SystemClock.uptimeMillis();
        //Log.i(TAG, "showKey() for " + this);"""
    if base_text.count(preview_key_anchor) != 1:
        fail("Could not locate the upstream showKey preview method in LatinKeyboardBaseView")
    base_text = base_text.replace(preview_key_anchor, preview_key_replacement)
    old_background = """        // Set the preview background state.
        // Retrieve and cache the popup keyboard if any.
        boolean hasPopup = (getLongPressKeyboard(key) != null);
        // Set background manually, the StateListDrawable doesn't work.
        mPreviewText.setBackgroundDrawable(getResources().getDrawable(hasPopup ? R.drawable.keyboard_key_feedback_more_background : R.drawable.keyboard_key_feedback_background));"""
    new_background = """        // Termux-style feedback is one accent glyph above the key, not a second keycap.
        mPreviewText.setBackgroundDrawable(null);"""
    if base_text.count(old_background) != 1:
        fail("LatinKeyboardBaseView preview-background anchor changed upstream")
    base_text = base_text.replace(old_background, new_background)

    # Animate the preview glyph itself so all six popup styles behave consistently.
    # The motion helpers own popup entry, label handoff and delayed exit animation.
    base_view.write_text(base_text, encoding="utf-8")



def prepare_ime_navigation_bar(java_dir: Path) -> None:
    """Hide Android's IME navigation bar and supply a switcher only when requested."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")

    window_import = "import android.view.Window;\n"
    if text.count(window_import) != 1:
        fail("Could not locate the LatinIME Window import")
    text = text.replace(
        window_import,
        window_import
        + "import android.view.WindowInsets;\n"
        + "import android.view.WindowInsetsController;\n",
    )

    field_anchor = "    private static final int NOTIFICATION_ONGOING_ID = 1001;\n"
    if text.count(field_anchor) != 1:
        fail("Could not locate LatinIME service fields for the IME switcher")
    text = text.replace(
        field_anchor,
        field_anchor
        + "    private boolean mSoulKeysSwitcherButtonRequestedVisible;\n"
        + "    private android.widget.FrameLayout mSoulKeysSwitcherBar;\n",
    )

    input_view_anchor = """    @Override
    public View onCreateInputView() {"""
    input_view_code = """    private int soulKeysDp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private View createSoulKeysInputRoot(LatinKeyboardView keyboardView) {
        android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);

        android.widget.FrameLayout switcherBar = new android.widget.FrameLayout(this);
        switcherBar.setBackgroundColor(getResources().getColor(R.color.soulkeys_keyboard_bg));

        android.widget.TextView switcherButton = new android.widget.TextView(this);
        switcherButton.setText("\\u2328");
        switcherButton.setTextSize(20.0f);
        switcherButton.setTextColor(getResources().getColor(R.color.soulkeys_key_accent));
        switcherButton.setGravity(android.view.Gravity.CENTER);
        switcherButton.setContentDescription("Switch input method");
        switcherButton.setFocusable(true);
        switcherButton.setClickable(true);

        android.graphics.drawable.GradientDrawable buttonBackground =
                new android.graphics.drawable.GradientDrawable();
        buttonBackground.setColor(getResources().getColor(R.color.soulkeys_key_function_bg));
        buttonBackground.setCornerRadius(soulKeysDp(10.0f));
        switcherButton.setBackground(buttonBackground);
        switcherButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showInputMethodPicker();
            }
        });

        android.widget.FrameLayout.LayoutParams buttonParams =
                new android.widget.FrameLayout.LayoutParams(
                        soulKeysDp(40.0f), soulKeysDp(40.0f),
                        android.view.Gravity.RIGHT | android.view.Gravity.CENTER_VERTICAL);
        buttonParams.rightMargin = soulKeysDp(4.0f);
        switcherBar.addView(switcherButton, buttonParams);
        switcherBar.setVisibility(
                mSoulKeysSwitcherButtonRequestedVisible ? View.VISIBLE : View.GONE);

        root.addView(switcherBar, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, soulKeysDp(44.0f)));
        root.addView(keyboardView, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        mSoulKeysSwitcherBar = switcherBar;
        return root;
    }

    public void setSoulKeysInputView(LatinKeyboardView keyboardView) {
        if (keyboardView == null) {
            return;
        }
        android.view.ViewParent parent = keyboardView.getParent();
        if (parent instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) parent).removeView(keyboardView);
        }
        setInputView(createSoulKeysInputRoot(keyboardView));
    }

    private void updateSoulKeysSwitcherButtonVisibility(boolean visible) {
        mSoulKeysSwitcherButtonRequestedVisible = visible;
        if (mSoulKeysSwitcherBar != null) {
            mSoulKeysSwitcherBar.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    public void onCustomImeSwitcherButtonRequestedVisible(final boolean visible) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            updateSoulKeysSwitcherButtonVisibility(visible);
        } else {
            mHandler.post(new Runnable() {
                @Override
                public void run() {
                    updateSoulKeysSwitcherButtonVisibility(visible);
                }
            });
        }
    }

    private void hideSoulKeysImeNavigationBar() {
        // Android 16 exposes the matching custom-switcher callback.
        if (Build.VERSION.SDK_INT < 36) {
            return;
        }
        final Window imeWindow = getWindow() != null ? getWindow().getWindow() : null;
        if (imeWindow == null) {
            return;
        }
        final WindowInsetsController controller = imeWindow.getInsetsController();
        if (controller != null) {
            controller.hide(WindowInsets.Type.captionBar());
        }
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        hideSoulKeysImeNavigationBar();
    }

    @Override
    public View onCreateInputView() {"""
    if text.count(input_view_anchor) != 1:
        fail("Could not locate LatinIME.onCreateInputView")
    text = text.replace(input_view_anchor, input_view_code)

    old_return = "        return mKeyboardSwitcher.getInputView();"
    if text.count(old_return) != 1:
        fail("Could not wrap the SoulKeys keyboard input view")
    text = text.replace(
        old_return,
        "        return createSoulKeysInputRoot(mKeyboardSwitcher.getInputView());",
    )

    # The suggestion-strip transition can reattach the raw keyboard view.
    # Re-wrap it so the optional input-method switcher remains available.
    old_set_input_view = "                    setInputView(mKeyboardSwitcher.getInputView());"
    if text.count(old_set_input_view) != 1:
        fail("Could not preserve the SoulKeys input root when restoring the keyboard")
    text = text.replace(
        old_set_input_view,
        "                    setInputView(createSoulKeysInputRoot(mKeyboardSwitcher.getInputView()));",
    )

    start_input_anchor = "    public void onStartInputView(EditorInfo attribute, boolean restarting) {\n"
    if text.count(start_input_anchor) != 1:
        fail("Could not locate LatinIME.onStartInputView")
    text = text.replace(
        start_input_anchor,
        start_input_anchor + "        hideSoulKeysImeNavigationBar();\n",
    )

    ime.write_text(text, encoding="utf-8")



def prepare_haptics(java_dir: Path) -> None:
    """Apply configurable duration and amplitude to initial keypress haptics."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    source = ime.read_text(encoding="utf-8")
    vibrator_import = "import android.os.Vibrator;\n"
    if source.count(vibrator_import) != 1:
        fail("Could not locate the LatinIME Vibrator import")
    source = source.replace(
        vibrator_import,
        vibrator_import + "import android.os.VibrationEffect;\n",
    )
    old = """    private void vibrate() {
        if (!mVibrateOn) {
            return;
        }
        vibrate(mVibrateLen);
    }"""
    new = """    private void vibrate() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (!prefs.getBoolean("vibrate_on", mVibrateOn)) return;
        int duration = Math.max(8, Math.min(50,
                prefs.getInt("soulkeys_haptic_duration", 18)));
        int strength = Math.max(10, Math.min(100,
                prefs.getInt("soulkeys_haptic_strength", 65)));
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            int amplitude = Math.max(1, Math.min(255, Math.round(strength * 2.55f)));
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude));
            } else {
                vibrator.vibrate(duration);
            }
            return;
        }
        vibrate(duration);
    }"""
    if source.count(old) != 1:
        fail("Could not locate the LatinIME haptic feedback method")
    source = source.replace(old, new)
    ime.write_text(source, encoding="utf-8")


def prepare_notification_receiver(java_dir: Path) -> None:
    """Keep notification actions inside the SoulKeys application."""
    path = java_dir / "org/pocketworkstation/pckeyboard/NotificationReceiver.java"
    text = path.read_text(encoding="utf-8")

    old = "            context.startActivity(new Intent(mIME, LatinIMESettings.class));"
    new = (
        '            Intent settingsIntent = new Intent(mIME, Main.class);\n'
        '            settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);\n'
        '            context.startActivity(settingsIntent);'
    )
    if text.count(old) != 1:
        fail("Could not redirect the notification settings action to SoulKeys Main")
    path.write_text(text.replace(old, new), encoding="utf-8")



def prepare_platform_notifications(java_dir: Path) -> None:
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")
    text = text.replace("import android.support.v4.app.NotificationCompat;\n", "")
    text = text.replace("import android.support.v4.app.NotificationManagerCompat;\n", "")
    if "import android.app.Notification;\n" not in text:
        anchor = "import android.app.NotificationChannel;\n"
        if text.count(anchor) != 1:
            fail("Could not locate NotificationChannel import")
        text = text.replace(anchor, anchor + "import android.app.Notification;\n")

    old_intents = '''            Intent notificationIntent = new Intent(NotificationReceiver.ACTION_SHOW);
            PendingIntent contentIntent = PendingIntent.getBroadcast(getApplicationContext(), 1, notificationIntent, 0);
            //PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, 0);

            Intent configIntent = new Intent(NotificationReceiver.ACTION_SETTINGS);
            PendingIntent configPendingIntent =
                    PendingIntent.getBroadcast(getApplicationContext(), 2, configIntent, 0);

            String title = "Show Hacker's Keyboard";
            String body = "Select this to open the keyboard. Disable in settings.";
'''
    new_intents = '''            Intent notificationIntent = new Intent(NotificationReceiver.ACTION_SHOW);
            notificationIntent.setPackage(getPackageName());
            Intent configIntent = new Intent(NotificationReceiver.ACTION_SETTINGS);
            configIntent.setPackage(getPackageName());

            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pendingIntentFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent contentIntent = PendingIntent.getBroadcast(
                    getApplicationContext(), 1, notificationIntent, pendingIntentFlags);
            PendingIntent configPendingIntent = PendingIntent.getBroadcast(
                    getApplicationContext(), 2, configIntent, pendingIntentFlags);

            String title = "Show SoulKeys";
            String body = "Tap to switch back to SoulKeys.";
'''
    if text.count(old_intents) != 1:
        fail("Could not update the legacy keyboard notification intents")
    text = text.replace(old_intents, new_intents)

    old_builder = '''            NotificationCompat.Builder mBuilder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false) //Make this notification automatically dismissed when the user touches it -> false.
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification, getString(R.string.notification_action_settings),
                            configPendingIntent)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);
'''
    new_builder = '''            Notification.Builder mBuilder;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mBuilder = new Notification.Builder(this, NOTIFICATION_CHANNEL_ID);
            } else {
                mBuilder = new Notification.Builder(this);
            }
            mBuilder.setSmallIcon(R.drawable.icon_hk_notification)
                    .setColor(0xff220044)
                    .setAutoCancel(false)
                    .setTicker(text)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .addAction(R.drawable.icon_hk_notification,
                            getString(R.string.notification_action_settings), configPendingIntent)
                    .setPriority(Notification.PRIORITY_DEFAULT);
'''
    if text.count(old_builder) != 1:
        fail("LatinIME notification builder anchor changed upstream")
    text = text.replace(old_builder, new_builder)

    old_manager = '''            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);

            // notificationId is a unique int for each notification that you must define
            notificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    new_manager = '''            // Use the Android framework notification manager; no support-library runtime is needed.
            mNotificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());
'''
    if text.count(old_manager) != 1:
        fail("LatinIME notification manager anchor changed upstream")
    text = text.replace(old_manager, new_manager)
    ime.write_text(text, encoding="utf-8")




def validate_java_braces(path: Path) -> None:
    """Reject generated Java with unbalanced braces before invoking javac."""
    source = path.read_text(encoding="utf-8")
    stack: list[int] = []
    state = "code"
    escaped = False
    line = 1
    last_closed_opening = None
    last_close_line = None
    i = 0

    while i < len(source):
        ch = source[i]
        nxt = source[i + 1] if i + 1 < len(source) else ""

        if state == "line_comment":
            if ch == "\n":
                state = "code"
                line += 1
        elif state == "block_comment":
            if ch == "*" and nxt == "/":
                state = "code"
                i += 1
            elif ch == "\n":
                line += 1
        elif state in ("string", "char"):
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif state == "string" and ch == '"':
                state = "code"
            elif state == "char" and ch == "'":
                state = "code"
            elif ch == "\n":
                line += 1
        else:
            if ch == "/" and nxt == "/":
                state = "line_comment"
                i += 1
            elif ch == "/" and nxt == "*":
                state = "block_comment"
                i += 1
            elif ch == '"':
                state = "string"
            elif ch == "'":
                state = "char"
            elif ch == "{":
                stack.append(line)
            elif ch == "}":
                if not stack:
                    fail(f"Generated Java has an unexpected closing brace at {path}:{line}")
                last_closed_opening = stack.pop()
                last_close_line = line
            elif ch == "\n":
                line += 1
        i += 1

    if state in ("string", "char", "block_comment"):
        fail(
            f"Generated Java has an unterminated {state} in {path}; "
            f"started before end of file near line {line}"
        )
    if stack:
        locations = ", ".join(str(value) for value in stack[-8:])
        lines = source.splitlines()
        context = []
        for opening_line in stack[-8:]:
            first = max(1, opening_line - 2)
            last = min(len(lines), opening_line + 3)
            context.extend(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        detail = "\n".join(context)
        closing_context = ""
        if last_closed_opening is not None:
            first = max(1, last_closed_opening - 2)
            last = min(len(lines), last_closed_opening + 3)
            closing_context = "\n".join(
                f"{number}: {lines[number - 1]}"
                for number in range(first, last + 1)
            )
        fail(
            f"Generated Java has unclosed block(s) in {path}; "
            f"opening line(s): {locations}. "
            f"The final closing brace at line {last_close_line} "
            f"matched the opening at line {last_closed_opening}.\n"
            f"Unclosed context:\n{detail}\n"
            f"Last-matched context:\n{closing_context}"
        )

def main() -> None:
    if len(sys.argv) != 4:
        fail("Usage: prepare-source.py UPSTREAM_DIR WORK_DIR APPLICATION_ID")

    upstream = Path(sys.argv[1]).resolve()
    work = Path(sys.argv[2]).resolve()
    application_id = sys.argv[3]

    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+", application_id):
        fail(f"Invalid Android application ID: {application_id}")

    main_source = upstream / "app/src/main"
    work.mkdir(parents=True, exist_ok=True)

    for name in ("AndroidManifest.xml", "java", "res", "cpp", "assets"):
        source = main_source / name
        destination = work / name
        if source.exists():
            copy_required(source, destination)
        elif name == "assets":
            destination.mkdir(parents=True, exist_ok=True)
        else:
            fail(f"Required upstream application source is missing: {source}")

    copy_required(upstream / "app/libs/voiceimeutils.jar", work / "libs/voiceimeutils.jar")
    notices = work / "assets/third-party"
    notices.mkdir(parents=True, exist_ok=True)
    copy_required(upstream / "LICENSE", notices / "HACKERS-KEYBOARD-LICENSE.txt")

    overlay_project_resources(work / "res")
    overlay_project_java(work / "java")
    overlay_project_assets(work / "assets")
    prepare_monkeytype_sound_assets(work / "assets")
    prepare_manifest(work / "AndroidManifest.xml", application_id)
    prepare_strings(work / "res")
    prepare_keyboard_defaults(work / "java", work / "res")
    prepare_repeatable_character_keys(work / "res")
    prepare_main_activity(work / "java")
    prepare_editor_modes(work / "java")
    prepare_keyboard_view(work / "java")
    prepare_motion(work / "java")
    prepare_sound(work / "java")
    prepare_haptics(work / "java")
    prepare_ime_navigation_bar(work / "java")
    prepare_notification_receiver(work / "java")
    prepare_platform_notifications(work / "java")
    validate_java_braces(work / "java/org/pocketworkstation/pckeyboard/LatinIME.java")

    print("[OK] Prepared SoulKeys application sources.")
    print("[INFO] Package: " + application_id)
    print("[INFO] Default layout: SoulKeys six-row compact (portrait and landscape)")
    print("[INFO] Former swipe-up extension row: permanently visible at the top")
    print("[INFO] Printable character keys: hold-to-repeat; modifiers excluded")
    print("[INFO] Ampersand: Shift+7; no dedicated ampersand key")
    print("[INFO] Ctrl+A: Readline beginning-of-line enabled by default")
    print("[INFO] Renderer: Gingerbread keycaps with compact SoulKeys dimensions")
    print("[INFO] Fn layer: phone-focused Esc, F1-F12, Tab, modifiers, arrows, navigation and programming symbols")
    print("[INFO] Shift transitions: configurable morph, flip and cascade animations")
    print("[INFO] Key presses: configurable spring and soft press/release animation")
    print("[INFO] Character-only animated previews: printable keys only; alternate-character mini keyboards: disabled")
    print("[INFO] Character-key hold repeat: enabled (400 ms start, 50 ms interval)")


if __name__ == "__main__":
    main()
