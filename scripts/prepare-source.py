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


def replace_once(source: str, before: str, after: str, label: str) -> str:
    count = source.count(before)
    if count != 1:
        fail(f"{label}: expected exactly one source marker, found {count}")
    return source.replace(before, after, 1)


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


def prepare_launcher_icon(res_dir: Path) -> None:
    """Build legacy and adaptive launcher icons from the single repository icon asset."""
    project_root = Path(__file__).resolve().parents[1]
    source_icon = project_root / "assets/icons/app_icon.jpg"
    if not source_icon.is_file():
        fail(f"SoulKeys launcher icon source is missing: {source_icon}")
    icon_data = source_icon.read_bytes()
    if len(icon_data) >= 8 and icon_data[:8] == b"\x89PNG\r\n\x1a\n":
        image_extension = "png"
    elif len(icon_data) >= 3 and icon_data[:3] == b"\xff\xd8\xff":
        image_extension = "jpg"
        print("[INFO] Launcher artwork uses JPEG encoding; preserving it as a JPEG Android resource.")
    else:
        fail(f"SoulKeys launcher icon must be a valid PNG or JPEG image: {source_icon}")

    # Remove upstream and earlier launcher resources so no density can select
    # an obsolete icon instead of the SoulKeys source artwork.
    for existing in list(res_dir.rglob("ic_launcher.*")):
        if existing.is_file() and existing.parent.name.startswith("mipmap-"):
            existing.unlink()

    old_foreground = res_dir / "drawable/ic_launcher_foreground.xml"
    if old_foreground.exists():
        old_foreground.unlink()

    foreground_dir = res_dir / "drawable-nodpi"
    foreground_dir.mkdir(parents=True, exist_ok=True)
    for stale in foreground_dir.glob("soulkeys_launcher.*"):
        stale.unlink()
    (foreground_dir / ("soulkeys_launcher." + image_extension)).write_bytes(icon_data)

    legacy_dir = res_dir / "mipmap-nodpi"
    legacy_dir.mkdir(parents=True, exist_ok=True)
    for stale in legacy_dir.glob("ic_launcher.*"):
        stale.unlink()
    (legacy_dir / ("ic_launcher." + image_extension)).write_bytes(icon_data)

    adaptive_dir = res_dir / "mipmap-anydpi-v26"
    adaptive_dir.mkdir(parents=True, exist_ok=True)
    adaptive = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/soulkeys_icon_background" />
    <foreground android:drawable="@drawable/soulkeys_launcher" />
</adaptive-icon>
"""
    (adaptive_dir / "ic_launcher.xml").write_text(adaptive, encoding="utf-8")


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
        <activity
            android:name="{UPSTREAM_PACKAGE}.InputLanguageSelection"
            android:exported="false"
            android:label="Input languages" />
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


def prepare_main_activity(java_dir: Path) -> None:
    """Route the launcher to the single canonical SoulKeys Home screen."""
    path = java_dir / "org/pocketworkstation/pckeyboard/Main.java"
    source = r'''package org.pocketworkstation.pckeyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

/**
 * Single launcher entry point for SoulKeys.
 *
 * The launcher and Android IME settings both open the same settings Home.
 * Keeping this activity as a tiny router prevents a second dashboard from
 * drifting away from the canonical settings experience.
 */
public final class Main extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences keyboardPrefs =
                PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(keyboardPrefs);
        SoulKeysPreferences.getLegacyEditorMode(keyboardPrefs);

        Intent home = new Intent(this, SoulKeysSettingsActivity.class);
        home.putExtra("soulkeys.settings.page", "home");
        startActivity(home);
        finish();
    }
}
'''
    path.write_text(source, encoding="utf-8")



def prepare_editor_modes(java_dir: Path) -> None:
    """Add persistent editor-mode selection and the shared SoulKeys Emacs dispatcher."""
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
    private final SoulKeysEmacsEngine mSoulKeysEmacsEngine = new SoulKeysEmacsEngine();
    private final SoulKeysInputController mSoulKeysInputController =
            new SoulKeysInputController();
    private final SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter =
            new SoulKeysSoftInputAdapter(mSoulKeysInputController,
                    LatinKeyboardView.KEYCODE_CTRL_LEFT, LatinKeyboardView.KEYCODE_ALT_LEFT);
    private int mSoulKeysMark = -1;
    private final String[] mSoulKeysKillRing = new String[16];
    private int mSoulKeysKillRingIndex = -1;
    private int mSoulKeysLastYankLength;
    private boolean mSoulKeysCanRotateYank;
    private boolean mSoulKeysSearchActive;
    private boolean mSoulKeysSearchBackward;
    private String mSoulKeysSearchQuery = "";
    private int mSoulKeysSearchOriginStart = -1;
    private int mSoulKeysSearchOriginEnd = -1;
    private int mSoulKeysSearchMatchStart = -1;
    private boolean mSoulKeysSearchNoMatchShown;
    private boolean mSoulKeysArgumentActive;
    private boolean mSoulKeysArgumentHasDigits;
    private boolean mSoulKeysArgumentNegative;
    private int mSoulKeysArgumentValue = 1;
    private boolean mSoulKeysQuotedInsertActive;
    private boolean mSoulKeysGotoLinePromptActive;
    private final java.util.HashSet<Integer> mSoulKeysConsumedHardwareKeys =
            new java.util.HashSet<Integer>();
'''
    if text.count(field_anchor) != 1:
        fail("Could not locate LatinIME preference field anchor")
    text = text.replace(field_anchor, field_add)

    start_anchor = '        sKeyboardSettings.editorPackageName = attribute.packageName;'
    start_add = '''        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(soulKeysPreferences);
        mSoulKeysEditorMode = SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences);
        mSoulKeysKillBuffer = "";
        mSoulKeysEmacsEngine.clear();
        mSoulKeysInputController.resetSession();
        mSoulKeysMark = -1;
        java.util.Arrays.fill(mSoulKeysKillRing, null);
        mSoulKeysKillRingIndex = -1;
        mSoulKeysLastYankLength = 0;
        mSoulKeysCanRotateYank = false;
        mSoulKeysSearchActive = false;
        mSoulKeysSearchBackward = false;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = -1;
        mSoulKeysSearchOriginEnd = -1;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;
        mSoulKeysQuotedInsertActive = false;
        mSoulKeysGotoLinePromptActive = false;
        mSoulKeysConsumedHardwareKeys.clear();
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
    private void rememberSoulKeysKill(String value) {
        if (value == null || value.isEmpty()) return;
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        mSoulKeysKillRingIndex = (mSoulKeysKillRingIndex + 1) % mSoulKeysKillRing.length;
        mSoulKeysKillRing[mSoulKeysKillRingIndex] = value;
        mSoulKeysKillBuffer = value;
    }

    /** Apply the pure edit plan shared with host-JVM editor-operation tests. */
    private boolean applySoulKeysEdit(
            InputConnection ic, SoulKeysReadline.Edit edit, boolean rememberKill) {
        if (ic == null || edit == null) return false;
        if ((edit.deleteBefore > 0 || edit.deleteAfter > 0)
                && !ic.deleteSurroundingText(edit.deleteBefore, edit.deleteAfter)) {
            return false;
        }
        if (!edit.replacement.isEmpty() && !ic.commitText(edit.replacement, 1)) {
            return false;
        }
        if (rememberKill && !edit.deletedText.isEmpty()) {
            rememberSoulKeysKill(edit.deletedText);
        }
        return true;
    }

    private android.view.inputmethod.ExtractedText getSoulKeysCompleteExtractedText(
            InputConnection ic) {
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        return adapter.completeText(65536);
    }

    /**
     * Get the absolute cursor position without requiring the host to expose its
     * entire document. ExtractedText is often only a window on mobile editors.
     */
    private int getSoulKeysCursorOffset(InputConnection ic) {
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (!adapter.mayReadText()) {
            return mLastSelectionEnd >= 0 ? mLastSelectionEnd : -1;
        }
        if (ic != null) {
            android.view.inputmethod.ExtractedTextRequest request =
                    new android.view.inputmethod.ExtractedTextRequest();
            android.view.inputmethod.ExtractedText extracted =
                    ic.getExtractedText(request, 0);
            if (extracted != null && extracted.text != null && extracted.startOffset >= 0
                    && extracted.selectionEnd >= 0
                    && extracted.selectionEnd <= extracted.text.length()) {
                return extracted.startOffset + extracted.selectionEnd;
            }
        }
        return mLastSelectionEnd >= 0 ? mLastSelectionEnd : -1;
    }

    private SoulKeysReadline.Region getSoulKeysActiveRegion(int point) {
        if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                && mLastSelectionStart != mLastSelectionEnd) {
            return SoulKeysReadline.resolveAbsoluteRegion(
                    mLastSelectionStart, mLastSelectionEnd);
        }
        return SoulKeysReadline.resolveAbsoluteRegion(mSoulKeysMark, point);
    }

    /** Read just the marked range, rather than requiring a complete document snapshot. */
    private String getSoulKeysMarkedText(
            InputConnection ic, SoulKeysReadline.Region region, int point) {
        if (ic == null || region == null || point < region.start || point > region.end) return null;
        int before = point - region.start;
        int after = region.end - point;
        CharSequence left = before == 0 ? "" : ic.getTextBeforeCursor(before, 0);
        CharSequence right = after == 0 ? "" : ic.getTextAfterCursor(after, 0);
        if (left == null || right == null || left.length() != before || right.length() != after) {
            return null;
        }
        return left.toString() + right.toString();
    }

    /**
     * Apply C-w/M-w to either Android's native selection or the stored Emacs
     * mark. This avoids getExtractedText's complete-buffer requirement, which
     * varies between EditText, WebView and third-party editor implementations.
     */
    private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill) {
        if (ic == null) return SoulKeysCommandResult.UNSUPPORTED;
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());

        // Restricted fields are never read. C-w may delete an explicitly reported
        // selection, but M-w cannot copy text without violating the privacy boundary.
        if (!adapter.mayReadText()) {
            if (!kill) return SoulKeysCommandResult.UNSUPPORTED;
            if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                    && mLastSelectionStart != mLastSelectionEnd) {
                int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
                int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
                if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                    return SoulKeysCommandResult.FAILED;
                }
                mSoulKeysMark = -1;
                return SoulKeysCommandResult.EXECUTED;
            }
            int point = mLastSelectionEnd;
            SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
            if (region == null) return SoulKeysCommandResult.NO_OP;
            if (!ic.setSelection(region.start, region.end) || !ic.commitText("", 1)) {
                return SoulKeysCommandResult.FAILED;
            }
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            String value = selected.toString();
            if (!kill) {
                rememberSoulKeysKill(value);
                return SoulKeysCommandResult.EXECUTED;
            }
            if (!ic.commitText("", 1)) {
                if (mLastSelectionStart < 0 || mLastSelectionEnd < 0
                        || mLastSelectionStart == mLastSelectionEnd) {
                    return SoulKeysCommandResult.FAILED;
                }
                int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
                int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
                if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                    return SoulKeysCommandResult.FAILED;
                }
            }
            rememberSoulKeysKill(value);
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        // Some hosts report selection offsets but return null from getSelectedText().
        if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                && mLastSelectionStart != mLastSelectionEnd) {
            if (!kill) return SoulKeysCommandResult.UNSUPPORTED;
            int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
            int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
            if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                return SoulKeysCommandResult.FAILED;
            }
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        int point = getSoulKeysCursorOffset(ic);
        SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
        if (region == null) return SoulKeysCommandResult.NO_OP;
        if (region.end - region.start > 65536) return SoulKeysCommandResult.UNSUPPORTED;

        String value = getSoulKeysMarkedText(ic, region, point);
        if (value == null) return SoulKeysCommandResult.UNSUPPORTED;
        if (value.isEmpty()) return SoulKeysCommandResult.NO_OP;
        if (!kill) {
            rememberSoulKeysKill(value);
            return SoulKeysCommandResult.EXECUTED;
        }

        if (!ic.setSelection(region.start, region.end) || !ic.commitText("", 1)) {
            return SoulKeysCommandResult.FAILED;
        }
        rememberSoulKeysKill(value);
        mSoulKeysMark = -1;
        return SoulKeysCommandResult.EXECUTED;
    }

    private void reportSoulKeysRegionResult(SoulKeysCommandResult result, boolean kill) {
        if (result == SoulKeysCommandResult.FAILED) {
            android.widget.Toast.makeText(this,
                    "The editor rejected the " + (kill ? "kill" : "copy")
                            + " region operation.",
                    android.widget.Toast.LENGTH_SHORT).show();
        } else if (result == SoulKeysCommandResult.UNSUPPORTED) {
            android.widget.Toast.makeText(this,
                    "This editor does not expose the text required for this operation.",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }
    private boolean handleSoulKeysRegionCase(InputConnection ic, boolean uppercase) {
        if (ic == null) return true;
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (!adapter.mayReadText()) return true;
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            String value = selected.toString();
            String converted = uppercase
                    ? value.toUpperCase(java.util.Locale.ROOT)
                    : value.toLowerCase(java.util.Locale.ROOT);
            if (ic.commitText(converted, 1)) mSoulKeysMark = -1;
            return true;
        }

        int point = getSoulKeysCursorOffset(ic);
        SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
        if (region == null || region.end - region.start > 65536) return true;
        String value = getSoulKeysMarkedText(ic, region, point);
        if (value == null || value.isEmpty()) return true;
        String converted = uppercase
                ? value.toUpperCase(java.util.Locale.ROOT)
                : value.toLowerCase(java.util.Locale.ROOT);
        if (ic.setSelection(region.start, region.end)
                && ic.commitText(converted, 1)) {
            mSoulKeysMark = -1;
        }
        return true;
    }

    private void clearSoulKeysSearch(InputConnection ic, boolean restoreOrigin) {
        if (ic != null && mSoulKeysSearchActive) {
            if (restoreOrigin && mSoulKeysSearchOriginStart >= 0
                    && mSoulKeysSearchOriginEnd >= 0) {
                ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginEnd);
            } else if (mSoulKeysSearchMatchStart >= 0) {
                int matchEnd = mSoulKeysSearchMatchStart + mSoulKeysSearchQuery.length();
                ic.setSelection(matchEnd, matchEnd);
            } else if (restoreOrigin && mSoulKeysSearchOriginStart >= 0) {
                ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginStart);
            }
        }
        mSoulKeysSearchActive = false;
        mSoulKeysSearchBackward = false;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = -1;
        mSoulKeysSearchOriginEnd = -1;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
    }

    private boolean beginSoulKeysSearch(InputConnection ic, boolean backwards) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) return false;
        int start = extracted.selectionStart;
        int end = extracted.selectionEnd;
        if (start < 0 || end < 0 || start > extracted.text.length()
                || end > extracted.text.length()) return false;
        mSoulKeysSearchActive = true;
        mSoulKeysSearchBackward = backwards;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = start;
        mSoulKeysSearchOriginEnd = end;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
        return true;
    }

    private boolean updateSoulKeysSearch(InputConnection ic, boolean advance) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) {
            clearSoulKeysSearch(ic, true);
            return false;
        }
        if (mSoulKeysSearchQuery.isEmpty()) {
            ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginEnd);
            mSoulKeysSearchMatchStart = -1;
            mSoulKeysSearchNoMatchShown = false;
            return true;
        }
        int from;
        if (advance && mSoulKeysSearchMatchStart >= 0) {
            from = mSoulKeysSearchBackward
                    ? mSoulKeysSearchMatchStart
                    : mSoulKeysSearchMatchStart + mSoulKeysSearchQuery.length();
        } else {
            from = mSoulKeysSearchBackward
                    ? mSoulKeysSearchOriginStart : mSoulKeysSearchOriginEnd;
        }
        int match = SoulKeysReadline.findMatch(
                extracted.text.toString(), mSoulKeysSearchQuery, from,
                mSoulKeysSearchBackward);
        if (match >= 0) {
            mSoulKeysSearchMatchStart = match;
            mSoulKeysSearchNoMatchShown = false;
            ic.setSelection(match, match + mSoulKeysSearchQuery.length());
        } else if (!mSoulKeysSearchNoMatchShown) {
            android.widget.Toast.makeText(this, "No match", android.widget.Toast.LENGTH_SHORT).show();
            mSoulKeysSearchNoMatchShown = true;
        }
        return true;
    }

    private boolean handleSoulKeysIncrementalSearch(int primaryCode, InputConnection ic) {
        final boolean controlActive = mSoulKeysInputController.isControlActive();
        final boolean metaActive = mSoulKeysInputController.isMetaActive();
        int key = Character.toLowerCase(primaryCode);
        if ((controlActive && key == 'g') || primaryCode == 27) {
            clearSoulKeysSearch(ic, true);
            return true;
        }
        if (primaryCode == 10) {
            clearSoulKeysSearch(ic, false);
            return true;
        }
        if (controlActive && key == 'r') {
            mSoulKeysSearchBackward = true;
            updateSoulKeysSearch(ic, true);
            return true;
        }
        if (controlActive && key == 's') {
            mSoulKeysSearchBackward = false;
            updateSoulKeysSearch(ic, true);
            return true;
        }
        if (primaryCode == Keyboard.KEYCODE_DELETE) {
            mSoulKeysSearchQuery = SoulKeysReadline.removeLastCodePoint(mSoulKeysSearchQuery);
            updateSoulKeysSearch(ic, false);
            return true;
        }
        if (!controlActive && !metaActive && primaryCode >= 32
                && Character.isValidCodePoint(primaryCode)
                && !(primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode))
                && !Character.isISOControl(primaryCode)) {
            if (mSoulKeysSearchQuery.codePointCount(
                    0, mSoulKeysSearchQuery.length()) >= 128) return true;
            mSoulKeysSearchQuery += new String(Character.toChars(primaryCode));
            updateSoulKeysSearch(ic, false);
            return true;
        }
        clearSoulKeysSearch(ic, false);
        return false;
    }

    private boolean isSoulKeysSoftModifier(int primaryCode) {
        return primaryCode == LatinKeyboardView.KEYCODE_CTRL_LEFT
                || primaryCode == LatinKeyboardView.KEYCODE_ALT_LEFT;
    }

    private void syncSoulKeysModifiers() {
        boolean control = mSoulKeysInputController.isControlActive();
        boolean meta = mSoulKeysInputController.isMetaActive();
        if (mModCtrl != control) setModCtrl(control);
        if (mModAlt != meta) setModAlt(meta);
    }

    private boolean handleSoulKeysEditorCommand(int primaryCode) {
        return handleSoulKeysEditorCommand(primaryCode, null);
    }

    private boolean handleSoulKeysEditorCommand(
            int primaryCode, String hardwareKeyName) {
        final boolean controlActive = mSoulKeysInputController.isControlActive();
        final boolean metaActive = mSoulKeysInputController.isMetaActive();
        final InputConnection ic = getCurrentInputConnection();
        final SoulKeysEditorAdapter editorAdapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        boolean terminalOwned = editorAdapter.isTerminalOwned();
        if (editorAdapter.isPasswordField() && !terminalOwned) {
            mSoulKeysEmacsEngine.clear();
            if (mSoulKeysSearchActive) clearSoulKeysSearch(null, false);
            return false;
        }
        boolean textRestricted = !terminalOwned && !editorAdapter.mayReadText();
        if (textRestricted && mSoulKeysSearchActive) {
            clearSoulKeysSearch(null, false);
        }
        if (mSoulKeysSearchActive) {
            InputConnection searchConnection = getCurrentInputConnection();
            if (searchConnection == null) {
                clearSoulKeysSearch(null, false);
                return false;
            }
            return handleSoulKeysIncrementalSearch(primaryCode, searchConnection);
        }
        long sequenceNow = android.os.SystemClock.uptimeMillis();
        mSoulKeysEmacsEngine.expire(sequenceNow, SoulKeysKeymap.PREFIX_TIMEOUT_MS);
        if (!controlActive && !metaActive && !mSoulKeysEmacsEngine.hasPending()
                && !mSoulKeysArgumentActive && !mSoulKeysQuotedInsertActive
                && !mSoulKeysGotoLinePromptActive) {
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
            return false;
        }
        if (ic == null) return false;

        String keyName = hardwareKeyName;
        if (keyName == null && primaryCode == Keyboard.KEYCODE_DELETE) keyName = "Backspace";
        else if (keyName == null && primaryCode == ' ') keyName = "Space";
        else if (keyName == null && primaryCode == 10) keyName = "Enter";
        else if (keyName == null && (primaryCode == 9 || primaryCode == KeyEvent.KEYCODE_TAB)) keyName = "Tab";
        else if (keyName == null && primaryCode == 27) keyName = "Esc";
        else if (keyName == null && primaryCode >= 0 && Character.isValidCodePoint(primaryCode)
                && !(primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode))
                && !Character.isISOControl(primaryCode)) {
            keyName = new String(Character.toChars(primaryCode));
        }
        if (keyName == null) {
            mSoulKeysEmacsEngine.clear();
            return false;
        }

        // Terminal InputConnections do not expose an editor buffer to SoulKeys.
        // Forward bytes before requesting any surrounding or extracted text.
        if (terminalOwned) {
            if (editorAdapter.forwardTerminalChord(controlActive, metaActive, keyName)) return true;
            mSoulKeysEmacsEngine.clear();
            return false;
        }
        if (mSoulKeysQuotedInsertActive) {
            mSoulKeysQuotedInsertActive = false;
            String literal = null;
            if ("Enter".equals(keyName)) literal = "\n";
            else if ("Tab".equals(keyName)) literal = "\t";
            else if (primaryCode >= 0 && Character.isValidCodePoint(primaryCode)
                    && !Character.isISOControl(primaryCode)
                    && !(primaryCode <= Character.MAX_VALUE
                            && Character.isSurrogate((char) primaryCode))) {
                literal = new String(Character.toChars(primaryCode));
            }
            if (literal != null) ic.commitText(literal, 1);
            return true;
        }

        if (mSoulKeysGotoLinePromptActive && !controlActive && !metaActive) {
            if ("Enter".equals(keyName)) {
                int requestedLine = mSoulKeysArgumentHasDigits
                        ? Math.max(1, mSoulKeysArgumentValue) : 1;
                mSoulKeysGotoLinePromptActive = false;
                mSoulKeysArgumentActive = false;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 1;
                return goToSoulKeysLine(ic, requestedLine);
            }
            if ("Backspace".equals(keyName)) {
                if (mSoulKeysArgumentHasDigits) {
                    mSoulKeysArgumentValue /= 10;
                    if (mSoulKeysArgumentValue == 0) {
                        mSoulKeysArgumentHasDigits = false;
                    }
                }
                return true;
            }
            boolean isDigit = keyName.length() == 1
                    && keyName.charAt(0) >= '0' && keyName.charAt(0) <= '9';
            if (!isDigit) {
                mSoulKeysGotoLinePromptActive = false;
                mSoulKeysArgumentActive = false;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 1;
            }
        }

        if (mSoulKeysGotoLinePromptActive && (controlActive || metaActive)
                && !(controlActive && "g".equalsIgnoreCase(keyName))) {
            mSoulKeysGotoLinePromptActive = false;
            mSoulKeysArgumentActive = false;
            mSoulKeysArgumentHasDigits = false;
            mSoulKeysArgumentNegative = false;
            mSoulKeysArgumentValue = 1;
        }

        if (mSoulKeysArgumentActive && !controlActive && !metaActive
                && keyName.length() == 1 && keyName.charAt(0) >= '0'
                && keyName.charAt(0) <= '9') {
            int digit = keyName.charAt(0) - '0';
            if (!mSoulKeysArgumentHasDigits) {
                mSoulKeysArgumentValue = 0;
                mSoulKeysArgumentHasDigits = true;
            }
            mSoulKeysArgumentValue = Math.min(10000,
                    mSoulKeysArgumentValue * 10 + digit);
            return true;
        }

        if (controlActive && "g".equalsIgnoreCase(keyName)) {
            mSoulKeysEmacsEngine.cancel();
            mSoulKeysArgumentActive = false;
            mSoulKeysArgumentHasDigits = false;
            mSoulKeysArgumentNegative = false;
            mSoulKeysArgumentValue = 1;
            mSoulKeysQuotedInsertActive = false;
            mSoulKeysGotoLinePromptActive = false;
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
            if (mSoulKeysSearchActive) clearSoulKeysSearch(ic, true);
            return true;
        }
        SharedPreferences keymapPreferences =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean emacsEnabled = "emacs".equals(mSoulKeysEditorMode);
        boolean readlineEnabled = "readline".equals(mSoulKeysEditorMode);
        java.util.Map<String, String> presetBindings = emacsEnabled
                ? SoulKeysKeymap.defaultBindings()
                : (readlineEnabled ? SoulKeysReadlineKeymap.defaultBindings()
                        : java.util.Collections.<String, String>emptyMap());
        java.util.Map<String, String> customBindings = emacsEnabled
                ? SoulKeysKeymapStore.customBindings(keymapPreferences)
                : java.util.Collections.<String, String>emptyMap();
        SoulKeysEmacsEngine.Dispatch dispatch = mSoulKeysEmacsEngine.dispatch(
                presetBindings, customBindings, controlActive, metaActive, keyName, sequenceNow);
        if (dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING) {
            scheduleSoulKeysPrefixExpiry(dispatch.pendingPrefix);
            return true;
        }
        if (dispatch.status == SoulKeysEmacsEngine.Status.UNBOUND_SEQUENCE
                || dispatch.status == SoulKeysEmacsEngine.Status.DISABLED) {
            return true;
        }
        if (dispatch.status == SoulKeysEmacsEngine.Status.NOT_HANDLED) return false;
        String command = dispatch.command;
        if (!"yank".equals(command) && !"rotate-yank".equals(command)) {
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
        }
        if ("universal-argument".equals(command)) {
            if (mSoulKeysArgumentActive) {
                mSoulKeysArgumentValue = Math.min(10000,
                        Math.max(1, mSoulKeysArgumentValue) * 4);
            } else {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 4;
            }
            mSoulKeysArgumentHasDigits = false;
            return true;
        }
        if ("digit-argument".equals(command)) {
            int digit = keyName.charAt(0) - '0';
            if (!mSoulKeysArgumentActive) {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 0;
                mSoulKeysArgumentNegative = false;
            } else if (!mSoulKeysArgumentHasDigits) {
                mSoulKeysArgumentValue = 0;
            }
            mSoulKeysArgumentHasDigits = true;
            mSoulKeysArgumentValue = Math.min(10000,
                    mSoulKeysArgumentValue * 10 + digit);
            return true;
        }
        if ("negative-argument".equals(command)) {
            if (!mSoulKeysArgumentActive) {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 1;
                mSoulKeysArgumentHasDigits = false;
            }
            mSoulKeysArgumentNegative = !mSoulKeysArgumentNegative;
            return true;
        }

        boolean hasNumericArgument = mSoulKeysArgumentActive;
        int argument = mSoulKeysArgumentActive
                ? (mSoulKeysArgumentHasDigits ? mSoulKeysArgumentValue
                        : Math.max(1, mSoulKeysArgumentValue)) : 1;
        if (mSoulKeysArgumentNegative) argument = -argument;
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;

        if ("describe-bindings".equals(command)) {
            showSoulKeysBindings();
            return true;
        }
        if ("isearch-backward".equals(command)) {
            if (!textRestricted) beginSoulKeysSearch(ic, true);
            return true;
        }
        if ("isearch-forward".equals(command)) {
            if (!textRestricted) beginSoulKeysSearch(ic, false);
            return true;
        }
        if ("undo".equals(command)) {
            if (editorAdapter.supportsUndo()) editorAdapter.performUndo();
            return true;
        }
        if ("redo".equals(command)) {
            if (editorAdapter.supportsRedo()) editorAdapter.performRedo();
            return true;
        }
        if (textRestricted && ("yank".equals(command) || "rotate-yank".equals(command))) {
            return true;
        }

        final String before = textRestricted ? "" : editorAdapter.textBeforeCursor(2048);
        final String after = textRestricted ? "" : editorAdapter.textAfterCursor(2048);
        if ("scroll-up".equals(command) || "scroll-down".equals(command)) {
            moveSoulKeysCursor("scroll-up".equals(command)
                    ? KeyEvent.KEYCODE_PAGE_DOWN : KeyEvent.KEYCODE_PAGE_UP, argument);
            return true;
        }
        if ("open-line".equals(command)) {
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) {
                ic.commitText("\n", 1);
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, 1);
            }
            return true;
        }
        if ("newline".equals(command)) {
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) ic.commitText("\n", 1);
            return true;
        }
        if ("quoted-insert".equals(command)) {
            mSoulKeysQuotedInsertActive = true;
            return true;
        }
        if ("newline-and-indent".equals(command)) {
            int lineStart = Math.max(before.lastIndexOf('\n'), before.lastIndexOf('\r')) + 1;
            int indentEnd = lineStart;
            while (indentEnd < before.length()
                    && (before.charAt(indentEnd) == ' ' || before.charAt(indentEnd) == '\t')) {
                indentEnd++;
            }
            String indent = before.substring(lineStart, indentEnd);
            ic.commitText("\n" + indent, 1);
            return true;
        }
        if ("indent-tab".equals(command)) {
            ic.commitText("\t", 1);
            return true;
        }
        if ("delete-horizontal-space".equals(command)) {
            int left = 0;
            for (int i = before.length() - 1; i >= 0; i--) {
                char c = before.charAt(i);
                if (c != ' ' && c != '\t') break;
                left++;
            }
            int right = 0;
            while (right < after.length()
                    && (after.charAt(right) == ' ' || after.charAt(right) == '\t')) right++;
            if (left + right > 0) ic.deleteSurroundingText(left, right);
            return true;
        }
        if ("delete-indentation".equals(command)) {
            SoulKeysReadline.Edit edit =
                    SoulKeysReadline.deleteIndentation(before, after, 2048);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("backward-paragraph".equals(command) || "forward-paragraph".equals(command)) {
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0
                    ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > value.length()) return false;
            boolean backwards = "backward-paragraph".equals(command);
            if (argument < 0) backwards = !backwards;
            int target = point;
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) {
                target = backwards
                        ? SoulKeysReadline.paragraphStart(value, target)
                        : SoulKeysReadline.paragraphEnd(value, target);
            }
            ic.setSelection(extracted.startOffset + target, extracted.startOffset + target);
            return true;
        }
        if ("beginning-of-sentence".equals(command)) {
            int target = SoulKeysReadline.beginningOfSentence(before);
            int movement = before.codePointCount(target, before.length());
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, movement);
            return true;
        }
        if ("end-of-sentence".equals(command)) {
            int boundary = SoulKeysReadline.endOfSentence(after);
            if (boundary >= 0) {
                int movement = after.codePointCount(0, boundary);
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, movement);
            }
            return true;
        }
        if ("goto-line".equals(command)) {
            if (textRestricted) return true;
            if (!hasNumericArgument) {
                if (getSoulKeysCompleteExtractedText(ic) == null) return true;
                mSoulKeysGotoLinePromptActive = true;
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 0;
                return true;
            }
            goToSoulKeysLine(ic, Math.max(1, Math.abs(argument)));
            return true;
        }
        if ("beginning-of-line".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(KeyEvent.KEYCODE_MOVE_HOME, argument);
                return true;
            }
            if (!SoulKeysReadline.hasCompleteLineBefore(before, 2048)) return true;
            int chars = charsToLineBoundary(before, true);
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                    before.codePointCount(before.length() - chars, before.length()));
            return true;
        }
        if ("end-of-line".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(KeyEvent.KEYCODE_MOVE_END, argument);
                return true;
            }
            if (!SoulKeysReadline.hasCompleteLineAfter(after, 2048)) return true;
            int chars = charsToLineBoundary(after, false);
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                    after.codePointCount(0, chars));
            return true;
        }
        if ("backward-char".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, argument);
            return true;
        }
        if ("forward-char".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, argument);
            return true;
        }
        if ("previous-line".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_UP, argument);
            return true;
        }
        if ("next-line".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_DOWN, argument);
            return true;
        }
        if ("delete-char".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(argument < 0
                        ? KeyEvent.KEYCODE_DEL : KeyEvent.KEYCODE_FORWARD_DEL, argument);
                return true;
            }
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteCodePointsAfter(after, argument)
                    : SoulKeysReadline.deleteCodePointsBefore(before, -argument);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("backward-delete-char".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(argument < 0
                        ? KeyEvent.KEYCODE_FORWARD_DEL : KeyEvent.KEYCODE_DEL, argument);
                return true;
            }
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteCodePointsBefore(before, argument)
                    : SoulKeysReadline.deleteCodePointsAfter(after, -argument);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("kill-line".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.killLineAfter(after, argument, 2048)
                    : SoulKeysReadline.killLineBefore(before, argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("backward-kill-line".equals(command)) {
            SoulKeysReadline.Edit edit = SoulKeysReadline.killToLineStart(before, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("unix-word-rubout".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWhitespaceWordsBefore(before, argument, 2048)
                    : SoulKeysReadline.deleteWhitespaceWordsAfter(after, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("backward-kill-word".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWordsBefore(before, argument, 2048)
                    : SoulKeysReadline.deleteWordsAfter(after, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("kill-word".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWordsAfter(after, argument, 2048)
                    : SoulKeysReadline.deleteWordsBefore(before, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("yank".equals(command)) {
            if (!mSoulKeysKillBuffer.isEmpty()) {
                ic.commitText(mSoulKeysKillBuffer, 1);
                mSoulKeysLastYankLength = mSoulKeysKillBuffer.length();
                mSoulKeysCanRotateYank = true;
            }
            return true;
        }
        if ("rotate-yank".equals(command)) {
            if (mSoulKeysCanRotateYank && mSoulKeysLastYankLength > 0
                    && mSoulKeysKillRingIndex >= 0) {
                int availableEntries = 0;
                for (String entry : mSoulKeysKillRing) {
                    if (entry != null) availableEntries++;
                }
                if (availableEntries > 1) {
                    for (int i = 1; i < mSoulKeysKillRing.length; i++) {
                        int ringCandidate = (mSoulKeysKillRingIndex + i)
                                % mSoulKeysKillRing.length;
                        if (mSoulKeysKillRing[ringCandidate] != null) {
                            String replacement = mSoulKeysKillRing[ringCandidate];
                            if (!replacement.equals(mSoulKeysKillBuffer)) {
                                mSoulKeysKillRingIndex = ringCandidate;
                                mSoulKeysKillBuffer = replacement;
                                ic.deleteSurroundingText(mSoulKeysLastYankLength, 0);
                                ic.commitText(mSoulKeysKillBuffer, 1);
                                mSoulKeysLastYankLength = mSoulKeysKillBuffer.length();
                                break;
                            }
                        }
                    }
                }
            }
            return true;
        }
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        if ("backward-word".equals(command)) {
            int chars = 0;
            if (argument >= 0) {
                String remaining = before;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordBefore(remaining, remainingWindow)) break;
                    int step = previousWordLength(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(0, remaining.length() - step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                        before.codePointCount(before.length() - chars, before.length()));
            } else {
                String remaining = after;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, -argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordAfter(remaining, remainingWindow)) break;
                    int step = SoulKeysReadline.nextWordEnd(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                        after.codePointCount(0, chars));
            }
            return true;
        }
        if ("forward-word".equals(command)) {
            int chars = 0;
            if (argument >= 0) {
                String remaining = after;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordAfter(remaining, remainingWindow)) break;
                    int step = SoulKeysReadline.nextWordEnd(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                        after.codePointCount(0, chars));
            } else {
                String remaining = before;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, -argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordBefore(remaining, remainingWindow)) break;
                    int step = previousWordLength(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(0, remaining.length() - step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                        before.codePointCount(before.length() - chars, before.length()));
            }
            return true;
        }
        if ("transpose-chars".equals(command)) {
            SoulKeysReadline.Edit edit = SoulKeysReadline.transposeCharacters(before, after);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("transpose-words".equals(command)) {
            if (!SoulKeysReadline.hasCompleteWordBefore(before, 2048)
                    || !SoulKeysReadline.hasCompleteWordAfter(after, 2048)) return true;
            SoulKeysReadline.Edit edit = SoulKeysReadline.transposeWords(before, after);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("upcase-word".equals(command) || "downcase-word".equals(command)
                || "capitalize-word".equals(command)) {
            if (!SoulKeysReadline.hasCompleteWordAfter(after, 2048)) return true;
            int wordStart = SoulKeysReadline.nextWordStart(after);
            int wordEnd = SoulKeysReadline.nextWordEnd(after);
            if (wordStart < wordEnd) {
                String word = after.substring(wordStart, wordEnd);
                String converted;
                if ("upcase-word".equals(command)) {
                    converted = word.toUpperCase(java.util.Locale.ROOT);
                } else if ("downcase-word".equals(command)) {
                    converted = word.toLowerCase(java.util.Locale.ROOT);
                } else {
                    int firstLength = Character.charCount(word.codePointAt(0));
                    converted = word.substring(0, firstLength).toUpperCase(java.util.Locale.ROOT)
                            + word.substring(firstLength).toLowerCase(java.util.Locale.ROOT);
                }
                ic.deleteSurroundingText(0, wordEnd);
                ic.commitText(after.substring(0, wordStart) + converted, 1);
            }
            return true;
        }
        if ("beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)) {
            if (textRestricted) return true;
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return true;
            int target = "beginning-of-buffer".equals(command)
                    ? extracted.startOffset
                    : extracted.startOffset + extracted.text.length();
            ic.setSelection(target, target);
            return true;
        }
        if ("keyboard-quit".equals(command)) {
            mSoulKeysEmacsEngine.clear();
            return true;
        }
        if ("set-mark".equals(command)) {
            int point = getSoulKeysCursorOffset(ic);
            if (point >= 0) mSoulKeysMark = point;
            return true;
        }
        if ("exchange-point-and-mark".equals(command)) {
            int point = getSoulKeysCursorOffset(ic);
            if (point >= 0 && mSoulKeysMark >= 0 && ic.setSelection(point, mSoulKeysMark)) {
                mSoulKeysMark = point;
            }
            return true;
        }
        if ("select-buffer".equals(command)) {
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            mSoulKeysMark = extracted.startOffset;
            ic.setSelection(extracted.startOffset,
                    extracted.startOffset + extracted.text.length());
            return true;
        }
        if ("delete-blank-lines".equals(command)) {
            android.view.inputmethod.ExtractedText extracted = getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0 ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > value.length()) return false;
            int lineStart = value.lastIndexOf('\n', point - 1) + 1;
            int lineEnd = value.indexOf('\n', point);
            if (lineEnd < 0) lineEnd = value.length();
            int start = lineStart;
            int end = lineEnd < value.length() ? lineEnd + 1 : lineEnd;
            boolean blank = value.substring(lineStart, lineEnd).trim().isEmpty();
            if (blank) {
                while (start > 0) {
                    int previousEnd = start - 1;
                    int previousStart = value.lastIndexOf('\n', previousEnd - 1) + 1;
                    if (!value.substring(previousStart, previousEnd).trim().isEmpty()) break;
                    start = previousStart;
                }
                while (end < value.length()) {
                    int nextEnd = value.indexOf('\n', end);
                    if (nextEnd < 0) nextEnd = value.length();
                    if (!value.substring(end, nextEnd).trim().isEmpty()) {
                        end = nextEnd < value.length() ? nextEnd + 1 : nextEnd;
                    } else break;
                }
            } else {
                start = end;
                while (end < value.length()) {
                    int nextEnd = value.indexOf('\n', end);
                    if (nextEnd < 0) nextEnd = value.length();
                    if (!value.substring(end, nextEnd).trim().isEmpty()) {
                        end = nextEnd < value.length() ? nextEnd + 1 : nextEnd;
                    } else break;
                }
            }
            if (end > start) {
                ic.setSelection(extracted.startOffset + start, extracted.startOffset + end);
                ic.commitText("", 1);
            }
            return true;
        }
        if ("transpose-lines".equals(command)) {
            android.view.inputmethod.ExtractedText extracted = getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0 ? extracted.selectionEnd : extracted.selectionStart;
            int lineStart = value.lastIndexOf('\n', point - 1) + 1;
            if (lineStart > 0 && point >= 0 && point <= value.length()) {
                int previousStart = value.lastIndexOf('\n', lineStart - 2) + 1;
                int previousEnd = lineStart - 1;
                int currentEnd = value.indexOf('\n', lineStart);
                if (currentEnd < 0) currentEnd = value.length();
                boolean hasTrailingNewline = currentEnd < value.length();
                String previousLine = value.substring(previousStart, previousEnd);
                String currentLine = value.substring(lineStart, currentEnd);
                String replacement = currentLine + "\n" + previousLine
                        + (hasTrailingNewline ? "\n" : "");
                int newPoint = previousStart + Math.max(0, point - lineStart);
                ic.setSelection(extracted.startOffset + previousStart,
                        extracted.startOffset + currentEnd + (hasTrailingNewline ? 1 : 0));
                ic.commitText(replacement, 1);
                ic.setSelection(extracted.startOffset + newPoint,
                        extracted.startOffset + newPoint);
            }
            return true;
        }
        if ("upcase-region".equals(command) || "downcase-region".equals(command)) {
            return handleSoulKeysRegionCase(
                    ic, "upcase-region".equals(command));
        }
        if ("mark-word".equals(command) || "mark-paragraph".equals(command)) {
            if (textRestricted) return true;
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return true;
            int point = extracted.selectionEnd >= 0
                    ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > extracted.text.length()) return false;
            String value = extracted.text.toString();
            int start = point;
            int end = point;
            if ("mark-word".equals(command)) {
                while (start > 0 && !SoulKeysReadline.isWordCharacter(value.codePointBefore(start))) {
                    start -= Character.charCount(value.codePointBefore(start));
                }
                while (start > 0 && SoulKeysReadline.isWordCharacter(value.codePointBefore(start))) {
                    start -= Character.charCount(value.codePointBefore(start));
                }
                while (end < value.length()
                        && !SoulKeysReadline.isWordCharacter(value.codePointAt(end))) {
                    end += Character.charCount(value.codePointAt(end));
                }
                while (end < value.length()
                        && SoulKeysReadline.isWordCharacter(value.codePointAt(end))) {
                    end += Character.charCount(value.codePointAt(end));
                }
            } else {
                SoulKeysReadline.Region region =
                        SoulKeysReadline.paragraphRegion(value, point);
                if (region == null) return true;
                start = region.start;
                end = region.end;
            }
            if (start < end) {
                int anchor = "mark-paragraph".equals(command) ? start : point;
                mSoulKeysMark = extracted.startOffset + anchor;
                ic.setSelection(extracted.startOffset + anchor, extracted.startOffset + end);
            }
            return true;
        }
        if ("copy-region".equals(command) || "kill-region".equals(command)) {
            boolean kill = "kill-region".equals(command);
            SoulKeysCommandResult result = handleSoulKeysRegion(ic, kill);
            reportSoulKeysRegionResult(result, kill);
            return true;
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

    private boolean moveSoulKeysCursorWithSelection(int keyCode, int count) {
        if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT
                && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        InputConnection ic = getCurrentInputConnection();
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (ic == null || !adapter.mayReadText()) return false;
        int cursor = getSoulKeysCursorOffset(ic);
        if (cursor < 0) return false;
        boolean backwards = keyCode == KeyEvent.KEYCODE_DPAD_LEFT;
        if (count < 0) backwards = !backwards;
        int bounded = count == Integer.MIN_VALUE
                ? 2048 : Math.min(Math.abs(count), 2048);
        CharSequence surrounding = backwards
                ? ic.getTextBeforeCursor(Math.max(1, bounded * 2), 0)
                : ic.getTextAfterCursor(Math.max(1, bounded * 2), 0);
        if (surrounding == null) return false;
        int target = SoulKeysReadline.horizontalMoveTarget(
                cursor, surrounding, backwards, bounded);
        return target >= 0 && ic.setSelection(target, target);
    }

    private void moveSoulKeysCursor(int keyCode, int count) {
        if (moveSoulKeysCursorWithSelection(keyCode, count)) return;
        int bounded = count == Integer.MIN_VALUE
                ? 2048 : Math.min(Math.abs(count), 2048);
        int actualCode = keyCode;
        if (count < 0) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) actualCode = KeyEvent.KEYCODE_DPAD_RIGHT;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) actualCode = KeyEvent.KEYCODE_DPAD_LEFT;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_UP) actualCode = KeyEvent.KEYCODE_DPAD_DOWN;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) actualCode = KeyEvent.KEYCODE_DPAD_UP;
            else if (keyCode == KeyEvent.KEYCODE_PAGE_UP) actualCode = KeyEvent.KEYCODE_PAGE_DOWN;
            else if (keyCode == KeyEvent.KEYCODE_PAGE_DOWN) actualCode = KeyEvent.KEYCODE_PAGE_UP;
        }
        for (int i = 0; i < bounded; i++) sendDownUpKeyEvents(actualCode);
    }

    private boolean goToSoulKeysLine(
            InputConnection ic, int requestedLine) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) return false;
        CharSequence text = extracted.text;
        int offset = 0;
        int wantedLine = Math.max(1, requestedLine);
        for (int line = 1; line < wantedLine && offset < text.length(); line++) {
            int next = text.toString().indexOf('\n', offset);
            if (next < 0) {
                offset = text.length();
                break;
            }
            offset = next + 1;
        }
        return ic.setSelection(extracted.startOffset + offset,
                extracted.startOffset + offset);
    }

    private void showSoulKeysBindings() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        java.util.Map<String, String> bindings = SoulKeysKeymapStore.effectiveBindings(
                preferences, "emacs".equals(mSoulKeysEditorMode));
        StringBuilder content = new StringBuilder();
        for (java.util.Map.Entry<String, String> entry : bindings.entrySet()) {
            String command = entry.getValue();
            if (SoulKeysKeymap.DISABLED.equals(command)) continue;
            content.append(entry.getKey())
                    .append("    ")
                    .append(SoulKeysKeymap.bindingLabel(command))
                    .append('\n');
        }
        if (content.length() == 0) content.append("No active Emacs bindings.");
        float density = getResources().getDisplayMetrics().density;
        android.widget.TextView text = new android.widget.TextView(this);
        text.setText(content.toString());
        text.setTextSize(14.0f);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setTextIsSelectable(true);
        int padding = Math.round(16.0f * density);
        text.setPadding(padding, padding, padding, padding);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(text, new android.widget.ScrollView.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        new android.app.AlertDialog.Builder(this)
                .setTitle("Emacs key bindings")
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private boolean isSoulKeysLanguageControlHit(int x) {
        LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null) return false;
        Keyboard keyboard = view.getKeyboard();
        if (keyboard == null) return false;
        boolean compact = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        int expectedCode = compact ? ' ' : SoulKeysModes.KEYCODE_MODE_LINE;
        int hitWidth = Math.round(36.0f * getResources().getDisplayMetrics().density);
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes == null || key.codes.length == 0
                    || key.codes[0] != expectedCode) continue;
            return x >= key.x && x <= key.x + hitWidth;
        }
        return false;
    }

    public void updateSoulKeysModeLine() {
        LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null) return;
        Keyboard keyboard = view.getKeyboard();
        if (keyboard == null) return;

        SoulKeysEditorAdapter adapter = new SoulKeysEditorAdapter(
                getCurrentInputConnection(), getCurrentInputEditorInfo());
        boolean terminalOwned = adapter.isTerminalOwned();
        boolean restricted = adapter.isSensitive()
                || (!terminalOwned && !adapter.mayReadText());
        android.content.SharedPreferences modeLinePreferences =
                android.preference.PreferenceManager.getDefaultSharedPreferences(this);
        boolean emacsMode = "emacs".equals(mSoulKeysEditorMode);
        String cursorPosition = "";
        if (!terminalOwned && !restricted) {
            android.view.inputmethod.ExtractedText snapshot = adapter.completeText(65536);
            if (snapshot != null && snapshot.text != null) {
                int cursor = snapshot.selectionEnd >= 0
                        ? snapshot.selectionEnd : snapshot.selectionStart;
                cursorPosition = SoulKeysModeLine.cursorPosition(snapshot.text, cursor);
            }
        }
        String pendingPrefix = mSoulKeysGotoLinePromptActive
                ? (mSoulKeysArgumentHasDigits
                        ? "GOTO " + mSoulKeysArgumentValue : "GOTO LINE")
                : (mSoulKeysQuotedInsertActive ? "QUOTE"
                        : (mSoulKeysArgumentActive
                                ? "ARG " + (mSoulKeysArgumentNegative ? "-" : "")
                                        + Math.max(1, mSoulKeysArgumentValue)
                                : mSoulKeysEmacsEngine.pending()));
        String availableBindings = pendingPrefix == null || pendingPrefix.isEmpty()
                || mSoulKeysQuotedInsertActive || mSoulKeysArgumentActive
                || mSoulKeysGotoLinePromptActive
                ? "" : SoulKeysKeymap.availableBindings(emacsMode,
                        SoulKeysKeymapStore.customBindings(modeLinePreferences), pendingPrefix);
        SoulKeysModeLine.Display display = SoulKeysModeLine.describe(
                mSoulKeysEditorMode, terminalOwned, restricted,
                pendingPrefix, mSoulKeysSearchActive, mSoulKeysSearchBackward,
                mSoulKeysSearchQuery, mSoulKeysMark >= 0, mModCtrl, mModAlt,
                cursorPosition, availableBindings);
        java.util.Locale activeLanguage = mLanguageSwitcher == null
                ? null : mLanguageSwitcher.getInputLocale();
        String languageCode = activeLanguage == null ? "??"
                : activeLanguage.getLanguage().toUpperCase(java.util.Locale.ROOT);
        int languageCount = mLanguageSwitcher == null
                ? 0 : mLanguageSwitcher.getLocaleCount();

        boolean compactModeLine = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes == null || key.codes.length == 0) continue;
            int code = key.codes[0];
            if ((compactModeLine && code == ' ')
                    || (!compactModeLine && code == SoulKeysModes.KEYCODE_MODE_LINE)) {
                key.soulKeysModeLineEngine = display.label;
                if (code == SoulKeysModes.KEYCODE_MODE_LINE) {
                    key.label = "Editor status";
                }
                key.hint = display.hint;
                key.altHint = display.detail;
                key.soulKeysModeLinePosition = display.position;
                key.soulKeysModeLineSuggestions = display.suggestions;
                key.soulKeysModeLineLanguage = languageCode;
                key.soulKeysModeLineLanguageCount = languageCount;
                view.invalidateKey(key);
            }
        }
    }

    private int normalizeSoulKeysHardwareMetaState(
            int metaState, int keyCode, boolean keyDown) {
        int normalized = 0;
        if ((metaState & (KeyEvent.META_CTRL_ON
                | KeyEvent.META_CTRL_LEFT_ON | KeyEvent.META_CTRL_RIGHT_ON)) != 0) {
            normalized |= SoulKeysInputController.META_CONTROL;
        }
        if ((metaState & (KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON
                | KeyEvent.META_ALT_RIGHT_ON | KeyEvent.META_META_ON
                | KeyEvent.META_META_LEFT_ON | KeyEvent.META_META_RIGHT_ON)) != 0) {
            normalized |= SoulKeysInputController.META_ALT;
        }
        if (keyCode == KeyEvent.KEYCODE_CTRL_LEFT || keyCode == KeyEvent.KEYCODE_CTRL_RIGHT) {
            boolean otherControlHeld = keyCode == KeyEvent.KEYCODE_CTRL_LEFT
                    ? (metaState & KeyEvent.META_CTRL_RIGHT_ON) != 0
                    : (metaState & KeyEvent.META_CTRL_LEFT_ON) != 0;
            if (keyDown || otherControlHeld) normalized |= SoulKeysInputController.META_CONTROL;
            else normalized &= ~SoulKeysInputController.META_CONTROL;
        }
        if (keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT
                || keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT) {
            boolean otherAltHeld = (keyCode != KeyEvent.KEYCODE_ALT_LEFT
                    && (metaState & KeyEvent.META_ALT_LEFT_ON) != 0)
                    || (keyCode != KeyEvent.KEYCODE_ALT_RIGHT
                    && (metaState & KeyEvent.META_ALT_RIGHT_ON) != 0)
                    || (keyCode != KeyEvent.KEYCODE_META_LEFT
                    && (metaState & KeyEvent.META_META_LEFT_ON) != 0)
                    || (keyCode != KeyEvent.KEYCODE_META_RIGHT
                    && (metaState & KeyEvent.META_META_RIGHT_ON) != 0);
            if (keyDown || otherAltHeld) normalized |= SoulKeysInputController.META_ALT;
            else normalized &= ~SoulKeysInputController.META_ALT;
        }
        return normalized;
    }

    /**
     * Normalize Android hardware-key events through the same command resolver
     * used by the touch keyboard. Some Android builds deliver physical Ctrl/
     * Alt chords to InputMethodService instead of the soft-key listener.
     */
    private boolean handleSoulKeysHardwareKeyDown(int keyCode, KeyEvent event) {
        if (event == null || event.getAction() != KeyEvent.ACTION_DOWN) return false;
        boolean alreadyConsumed = mSoulKeysConsumedHardwareKeys.contains(keyCode);
        if (alreadyConsumed && event.getRepeatCount() == 0) return true;

        boolean control = mSoulKeysInputController.isControlActive();
        boolean alt = mSoulKeysInputController.isMetaActive();
        boolean waiting = mSoulKeysEmacsEngine.hasPending()
                || mSoulKeysArgumentActive || mSoulKeysQuotedInsertActive
                || mSoulKeysGotoLinePromptActive;
        boolean softModifierActive = mSoulKeysInputController.isControlActive()
                || mSoulKeysInputController.isMetaActive();
        if (!control && !alt && !waiting && !softModifierActive) {
            return alreadyConsumed;
        }

        String hardwareKeyName = null;
        int primaryCode = 0;
        switch (keyCode) {
        case KeyEvent.KEYCODE_DEL:
            hardwareKeyName = "Backspace";
            primaryCode = Keyboard.KEYCODE_DELETE;
            break;
        case KeyEvent.KEYCODE_FORWARD_DEL:
            hardwareKeyName = "Delete";
            break;
        case KeyEvent.KEYCODE_ENTER:
            hardwareKeyName = "Enter";
            primaryCode = 10;
            break;
        case KeyEvent.KEYCODE_TAB:
            hardwareKeyName = "Tab";
            primaryCode = 9;
            break;
        case KeyEvent.KEYCODE_ESCAPE:
            hardwareKeyName = "Esc";
            primaryCode = 27;
            break;
        case KeyEvent.KEYCODE_SPACE:
            hardwareKeyName = "Space";
            primaryCode = ' ';
            break;
        case KeyEvent.KEYCODE_DPAD_LEFT:
            hardwareKeyName = "Left";
            break;
        case KeyEvent.KEYCODE_DPAD_RIGHT:
            hardwareKeyName = "Right";
            break;
        case KeyEvent.KEYCODE_DPAD_UP:
            hardwareKeyName = "Up";
            break;
        case KeyEvent.KEYCODE_DPAD_DOWN:
            hardwareKeyName = "Down";
            break;
        case KeyEvent.KEYCODE_MOVE_HOME:
            hardwareKeyName = "Home";
            break;
        case KeyEvent.KEYCODE_MOVE_END:
            hardwareKeyName = "End";
            break;
        case KeyEvent.KEYCODE_PAGE_UP:
            hardwareKeyName = "PageUp";
            break;
        case KeyEvent.KEYCODE_PAGE_DOWN:
            hardwareKeyName = "PageDown";
            break;
        case KeyEvent.KEYCODE_INSERT:
            hardwareKeyName = "Insert";
            break;
        default:
            int characterMeta = metaState & ~(KeyEvent.META_CTRL_ON
                    | KeyEvent.META_CTRL_LEFT_ON | KeyEvent.META_CTRL_RIGHT_ON
                    | KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON
                    | KeyEvent.META_ALT_RIGHT_ON | KeyEvent.META_META_ON
                    | KeyEvent.META_META_LEFT_ON | KeyEvent.META_META_RIGHT_ON);
            primaryCode = event.getUnicodeChar(characterMeta);
            if (primaryCode == 0) primaryCode = event.getDisplayLabel();
            break;
        }

        if (hardwareKeyName == null && (primaryCode <= 0
                || !Character.isValidCodePoint(primaryCode)
                || (primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode)))) {
            return alreadyConsumed;
        }

        mSoulKeysInputController.noteOtherKeyPressed();
        syncSoulKeysModifiers();
        boolean handled;
        try {
            handled = handleSoulKeysEditorCommand(primaryCode, hardwareKeyName);
            mSoulKeysInputController.consumeLatchedModifiers();
        } finally {
            syncSoulKeysModifiers();
        }
        if (!handled) return alreadyConsumed;
        mSoulKeysConsumedHardwareKeys.add(keyCode);
        if (mKeyboardSwitcher != null) updateSoulKeysModeLine();
        return true;
    }

    private boolean handleSoulKeysHardwareKeyUp(int keyCode) {
        return mSoulKeysConsumedHardwareKeys.remove(keyCode);
    }

    private void scheduleSoulKeysPrefixExpiry(final String prefix) {
        final LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null || prefix == null || prefix.isEmpty()) return;
        view.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (prefix.equals(mSoulKeysEmacsEngine.pending())
                        && mSoulKeysEmacsEngine.expire(
                                SystemClock.uptimeMillis(), SoulKeysKeymap.PREFIX_TIMEOUT_MS)) {
                    updateSoulKeysModeLine();
                }
            }
        }, SoulKeysKeymap.PREFIX_TIMEOUT_MS + 25L);
    }

'''
    soft_press_anchor = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    soft_press_new = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        mSoulKeysSoftInputAdapter.onPress(primaryCode, Integer.toString(primaryCode),
                android.os.SystemClock.uptimeMillis(),
                android.view.ViewConfiguration.getDoubleTapTimeout());
        if (isSoulKeysSoftModifier(primaryCode)) {
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            return;
        }
        syncSoulKeysModifiers();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    if text.count(soft_press_anchor) != 1:
        fail("Could not normalize on-screen Ctrl/Alt press events")
    text = text.replace(soft_press_anchor, soft_press_new)

    soft_release_anchor = """        ((LatinKeyboard) mKeyboardSwitcher.getInputView().getKeyboard())
                .keyReleased();
        // vibrate();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();
        InputConnection ic = getCurrentInputConnection();"""
    soft_release_new = """        ((LatinKeyboard) mKeyboardSwitcher.getInputView().getKeyboard())
                .keyReleased();
        mSoulKeysSoftInputAdapter.onRelease(primaryCode, Integer.toString(primaryCode),
                android.os.SystemClock.uptimeMillis(),
                android.view.ViewConfiguration.getDoubleTapTimeout());
        if (isSoulKeysSoftModifier(primaryCode)) {
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            return;
        }
        // vibrate();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();
        InputConnection ic = getCurrentInputConnection();"""
    if text.count(soft_release_anchor) != 1:
        fail("Could not normalize on-screen Ctrl/Alt release events")
    text = text.replace(soft_release_anchor, soft_release_new)

    soft_cancel_anchor = """    public void onCancel() {
        // User released a finger outside any key
        mKeyboardSwitcher.onCancelInput();
    }"""
    soft_cancel_new = """    public void onCancel() {
        // User released a finger outside any key.
        InputConnection current = getCurrentInputConnection();
        if (mSoulKeysSearchActive) clearSoulKeysSearch(current, true);
        mSoulKeysSoftInputAdapter.cancel();
        syncSoulKeysModifiers();
        mSoulKeysEmacsEngine.cancel();
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;
        mSoulKeysQuotedInsertActive = false;
        mSoulKeysGotoLinePromptActive = false;
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        updateSoulKeysModeLine();
        mKeyboardSwitcher.onCancelInput();
    }"""
    if text.count(soft_cancel_anchor) != 1:
        fail("Could not reset SoulKeys modifier state on input cancellation")
    text = text.replace(soft_cancel_anchor, soft_cancel_new)

    on_text_start = text.find("    public void onText(CharSequence text) {")
    on_text_end = text.find("\n    public void onCancel()", on_text_start + 1)
    if on_text_start < 0 or on_text_end < 0:
        fail("Could not locate LatinIME.onText callback")
    on_text_source = text[on_text_start:on_text_end]
    on_text_start_anchor = """        InputConnection ic = getCurrentInputConnection();
        if (ic == null)
            return;"""
    if on_text_source.count(on_text_start_anchor) != 1:
        fail("Could not locate text-backed key input lifecycle")
    on_text_source = on_text_source.replace(
        on_text_start_anchor,
        on_text_start_anchor + """
        mSoulKeysInputController.noteOtherKeyPressed();
        syncSoulKeysModifiers();
        if ((mModCtrl || mModAlt)
                && Character.codePointCount(text, 0, text.length()) == 1) {
            int primaryCode = Character.codePointAt(text, 0);
            if (handleSoulKeysEditorCommand(primaryCode)) {
                mSoulKeysInputController.consumeLatchedModifiers();
                syncSoulKeysModifiers();
                updateSoulKeysModeLine();
                mKeyboardSwitcher.onKey(primaryCode);
                mEnteredText = null;
                return;
            }
        }""",
    )
    text_key_anchor = """                handleCharacter(c, codes);
                return;"""
    if on_text_source.count(text_key_anchor) != 1:
        fail("Could not locate predictive text-backed key completion")
    on_text_source = on_text_source.replace(
        text_key_anchor,
        """                handleCharacter(c, codes);
                mSoulKeysInputController.consumeLatchedModifiers();
                syncSoulKeysModifiers();
                updateSoulKeysModeLine();
                return;""",
    )
    text_commit_anchor = "        mEnteredText = text;"
    if on_text_source.count(text_commit_anchor) != 1:
        fail("Could not locate committed text-backed key completion")
    on_text_source = on_text_source.replace(
        text_commit_anchor,
        text_commit_anchor + """
        mSoulKeysInputController.consumeLatchedModifiers();
        syncSoulKeysModifiers();
        updateSoulKeysModeLine();""",
    )
    text = text[:on_text_start] + on_text_source + text[on_text_end:]

    onkey_anchor = '    public void onKey(int primaryCode, int[] keyCodes, int x, int y) {'
    if text.count(onkey_anchor) != 1:
        fail("Could not locate LatinIME onKey method")
    text = text.replace(onkey_anchor, method + onkey_anchor)
    onkey_body_anchor = '''        mLastKeyTime = when;
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    onkey_body_new = '''        mLastKeyTime = when;
        boolean compactLanguageModeLine = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        if (primaryCode == SoulKeysModes.KEYCODE_MODE_LINE
                || (primaryCode == ' ' && compactLanguageModeLine
                        && isSoulKeysLanguageControlHit(x))) {
            if (isSoulKeysLanguageControlHit(x)) {
                if (mLanguageSwitcher != null
                        && mLanguageSwitcher.getLocaleCount() > 1) {
                    toggleLanguage(false, true);
                } else {
                    Intent languages = new Intent(this, InputLanguageSelection.class);
                    languages.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(languages);
                }
            }
            updateSoulKeysModeLine();
            return;
        }
        if (isSoulKeysSoftModifier(primaryCode)) {
            updateSoulKeysModeLine();
            mKeyboardSwitcher.onKey(primaryCode);
            mEnteredText = null;
            return;
        }
        syncSoulKeysModifiers();
        boolean soulKeysCommandHandled = handleSoulKeysEditorCommand(primaryCode);
        mSoulKeysInputController.consumeLatchedModifiers();
        syncSoulKeysModifiers();
        if (soulKeysCommandHandled) {
            updateSoulKeysModeLine();
            mKeyboardSwitcher.onKey(primaryCode);
            mEnteredText = null;
            return;
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    if text.count(onkey_body_anchor) != 1:
        fail("Could not hook SoulKeys editor commands into LatinIME.onKey")
    text = text.replace(onkey_body_anchor, onkey_body_new)

    hardware_down_anchor = '''    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {'''
    if text.count(hardware_down_anchor) != 1:
        fail("Could not locate LatinIME hardware onKeyDown callback")
    text = text.replace(
        hardware_down_anchor,
        '''    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        mSoulKeysInputController.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                keyCode, KeyEvent.keyCodeToString(keyCode), event.getRepeatCount(),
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


def replace_once(source: str, before: str, after: str, label: str) -> str:
    count = source.count(before)
    if count != 1:
        fail(f"{label}: expected exactly one source marker, found {count}")
    return source.replace(before, after, 1)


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


def prepare_launcher_icon(res_dir: Path) -> None:
    """Build legacy and adaptive launcher icons from the single repository icon asset."""
    project_root = Path(__file__).resolve().parents[1]
    source_icon = project_root / "assets/icons/app_icon.jpg"
    if not source_icon.is_file():
        fail(f"SoulKeys launcher icon source is missing: {source_icon}")
    icon_data = source_icon.read_bytes()
    if len(icon_data) >= 8 and icon_data[:8] == b"\x89PNG\r\n\x1a\n":
        image_extension = "png"
    elif len(icon_data) >= 3 and icon_data[:3] == b"\xff\xd8\xff":
        image_extension = "jpg"
        print("[INFO] Launcher artwork uses JPEG encoding; preserving it as a JPEG Android resource.")
    else:
        fail(f"SoulKeys launcher icon must be a valid PNG or JPEG image: {source_icon}")

    # Remove upstream and earlier launcher resources so no density can select
    # an obsolete icon instead of the SoulKeys source artwork.
    for existing in list(res_dir.rglob("ic_launcher.*")):
        if existing.is_file() and existing.parent.name.startswith("mipmap-"):
            existing.unlink()

    old_foreground = res_dir / "drawable/ic_launcher_foreground.xml"
    if old_foreground.exists():
        old_foreground.unlink()

    foreground_dir = res_dir / "drawable-nodpi"
    foreground_dir.mkdir(parents=True, exist_ok=True)
    for stale in foreground_dir.glob("soulkeys_launcher.*"):
        stale.unlink()
    (foreground_dir / ("soulkeys_launcher." + image_extension)).write_bytes(icon_data)

    legacy_dir = res_dir / "mipmap-nodpi"
    legacy_dir.mkdir(parents=True, exist_ok=True)
    for stale in legacy_dir.glob("ic_launcher.*"):
        stale.unlink()
    (legacy_dir / ("ic_launcher." + image_extension)).write_bytes(icon_data)

    adaptive_dir = res_dir / "mipmap-anydpi-v26"
    adaptive_dir.mkdir(parents=True, exist_ok=True)
    adaptive = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/soulkeys_icon_background" />
    <foreground android:drawable="@drawable/soulkeys_launcher" />
</adaptive-icon>
"""
    (adaptive_dir / "ic_launcher.xml").write_text(adaptive, encoding="utf-8")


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
        <activity
            android:name="{UPSTREAM_PACKAGE}.InputLanguageSelection"
            android:exported="false"
            android:label="Input languages" />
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


def prepare_main_activity(java_dir: Path) -> None:
    """Route the launcher to the single canonical SoulKeys Home screen."""
    path = java_dir / "org/pocketworkstation/pckeyboard/Main.java"
    source = r'''package org.pocketworkstation.pckeyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

/**
 * Single launcher entry point for SoulKeys.
 *
 * The launcher and Android IME settings both open the same settings Home.
 * Keeping this activity as a tiny router prevents a second dashboard from
 * drifting away from the canonical settings experience.
 */
public final class Main extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences keyboardPrefs =
                PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(keyboardPrefs);
        SoulKeysPreferences.getLegacyEditorMode(keyboardPrefs);

        Intent home = new Intent(this, SoulKeysSettingsActivity.class);
        home.putExtra("soulkeys.settings.page", "home");
        startActivity(home);
        finish();
    }
}
'''
    path.write_text(source, encoding="utf-8")



def prepare_editor_modes(java_dir: Path) -> None:
    """Add persistent editor-mode selection and the shared SoulKeys Emacs dispatcher."""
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
    private final SoulKeysEmacsEngine mSoulKeysEmacsEngine = new SoulKeysEmacsEngine();
    private final SoulKeysInputController mSoulKeysInputController =
            new SoulKeysInputController();
    private final SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter =
            new SoulKeysSoftInputAdapter(mSoulKeysInputController,
                    LatinKeyboardView.KEYCODE_CTRL_LEFT, LatinKeyboardView.KEYCODE_ALT_LEFT);
    private int mSoulKeysMark = -1;
    private final String[] mSoulKeysKillRing = new String[16];
    private int mSoulKeysKillRingIndex = -1;
    private int mSoulKeysLastYankLength;
    private boolean mSoulKeysCanRotateYank;
    private boolean mSoulKeysSearchActive;
    private boolean mSoulKeysSearchBackward;
    private String mSoulKeysSearchQuery = "";
    private int mSoulKeysSearchOriginStart = -1;
    private int mSoulKeysSearchOriginEnd = -1;
    private int mSoulKeysSearchMatchStart = -1;
    private boolean mSoulKeysSearchNoMatchShown;
    private boolean mSoulKeysArgumentActive;
    private boolean mSoulKeysArgumentHasDigits;
    private boolean mSoulKeysArgumentNegative;
    private int mSoulKeysArgumentValue = 1;
    private boolean mSoulKeysQuotedInsertActive;
    private boolean mSoulKeysGotoLinePromptActive;
    private final java.util.HashSet<Integer> mSoulKeysConsumedHardwareKeys =
            new java.util.HashSet<Integer>();
'''
    if text.count(field_anchor) != 1:
        fail("Could not locate LatinIME preference field anchor")
    text = text.replace(field_anchor, field_add)

    start_anchor = '        sKeyboardSettings.editorPackageName = attribute.packageName;'
    start_add = '''        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(soulKeysPreferences);
        mSoulKeysEditorMode = SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences);
        mSoulKeysKillBuffer = "";
        mSoulKeysEmacsEngine.clear();
        mSoulKeysInputController.resetSession();
        mSoulKeysMark = -1;
        java.util.Arrays.fill(mSoulKeysKillRing, null);
        mSoulKeysKillRingIndex = -1;
        mSoulKeysLastYankLength = 0;
        mSoulKeysCanRotateYank = false;
        mSoulKeysSearchActive = false;
        mSoulKeysSearchBackward = false;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = -1;
        mSoulKeysSearchOriginEnd = -1;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;
        mSoulKeysQuotedInsertActive = false;
        mSoulKeysGotoLinePromptActive = false;
        mSoulKeysConsumedHardwareKeys.clear();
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
    private void rememberSoulKeysKill(String value) {
        if (value == null || value.isEmpty()) return;
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        mSoulKeysKillRingIndex = (mSoulKeysKillRingIndex + 1) % mSoulKeysKillRing.length;
        mSoulKeysKillRing[mSoulKeysKillRingIndex] = value;
        mSoulKeysKillBuffer = value;
    }

    /** Apply the pure edit plan shared with host-JVM editor-operation tests. */
    private boolean applySoulKeysEdit(
            InputConnection ic, SoulKeysReadline.Edit edit, boolean rememberKill) {
        if (ic == null || edit == null) return false;
        if ((edit.deleteBefore > 0 || edit.deleteAfter > 0)
                && !ic.deleteSurroundingText(edit.deleteBefore, edit.deleteAfter)) {
            return false;
        }
        if (!edit.replacement.isEmpty() && !ic.commitText(edit.replacement, 1)) {
            return false;
        }
        if (rememberKill && !edit.deletedText.isEmpty()) {
            rememberSoulKeysKill(edit.deletedText);
        }
        return true;
    }

    private android.view.inputmethod.ExtractedText getSoulKeysCompleteExtractedText(
            InputConnection ic) {
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        return adapter.completeText(65536);
    }

    /**
     * Get the absolute cursor position without requiring the host to expose its
     * entire document. ExtractedText is often only a window on mobile editors.
     */
    private int getSoulKeysCursorOffset(InputConnection ic) {
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (!adapter.mayReadText()) {
            return mLastSelectionEnd >= 0 ? mLastSelectionEnd : -1;
        }
        if (ic != null) {
            android.view.inputmethod.ExtractedTextRequest request =
                    new android.view.inputmethod.ExtractedTextRequest();
            android.view.inputmethod.ExtractedText extracted =
                    ic.getExtractedText(request, 0);
            if (extracted != null && extracted.text != null && extracted.startOffset >= 0
                    && extracted.selectionEnd >= 0
                    && extracted.selectionEnd <= extracted.text.length()) {
                return extracted.startOffset + extracted.selectionEnd;
            }
        }
        return mLastSelectionEnd >= 0 ? mLastSelectionEnd : -1;
    }

    private SoulKeysReadline.Region getSoulKeysActiveRegion(int point) {
        if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                && mLastSelectionStart != mLastSelectionEnd) {
            return SoulKeysReadline.resolveAbsoluteRegion(
                    mLastSelectionStart, mLastSelectionEnd);
        }
        return SoulKeysReadline.resolveAbsoluteRegion(mSoulKeysMark, point);
    }

    /** Read just the marked range, rather than requiring a complete document snapshot. */
    private String getSoulKeysMarkedText(
            InputConnection ic, SoulKeysReadline.Region region, int point) {
        if (ic == null || region == null || point < region.start || point > region.end) return null;
        int before = point - region.start;
        int after = region.end - point;
        CharSequence left = before == 0 ? "" : ic.getTextBeforeCursor(before, 0);
        CharSequence right = after == 0 ? "" : ic.getTextAfterCursor(after, 0);
        if (left == null || right == null || left.length() != before || right.length() != after) {
            return null;
        }
        return left.toString() + right.toString();
    }

    /**
     * Apply C-w/M-w to either Android's native selection or the stored Emacs
     * mark. This avoids getExtractedText's complete-buffer requirement, which
     * varies between EditText, WebView and third-party editor implementations.
     */
    private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill) {
        if (ic == null) return SoulKeysCommandResult.UNSUPPORTED;
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());

        // Restricted fields are never read. C-w may delete an explicitly reported
        // selection, but M-w cannot copy text without violating the privacy boundary.
        if (!adapter.mayReadText()) {
            if (!kill) return SoulKeysCommandResult.UNSUPPORTED;
            if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                    && mLastSelectionStart != mLastSelectionEnd) {
                int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
                int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
                if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                    return SoulKeysCommandResult.FAILED;
                }
                mSoulKeysMark = -1;
                return SoulKeysCommandResult.EXECUTED;
            }
            int point = mLastSelectionEnd;
            SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
            if (region == null) return SoulKeysCommandResult.NO_OP;
            if (!ic.setSelection(region.start, region.end) || !ic.commitText("", 1)) {
                return SoulKeysCommandResult.FAILED;
            }
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            String value = selected.toString();
            if (!kill) {
                rememberSoulKeysKill(value);
                return SoulKeysCommandResult.EXECUTED;
            }
            if (!ic.commitText("", 1)) {
                if (mLastSelectionStart < 0 || mLastSelectionEnd < 0
                        || mLastSelectionStart == mLastSelectionEnd) {
                    return SoulKeysCommandResult.FAILED;
                }
                int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
                int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
                if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                    return SoulKeysCommandResult.FAILED;
                }
            }
            rememberSoulKeysKill(value);
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        // Some hosts report selection offsets but return null from getSelectedText().
        if (mLastSelectionStart >= 0 && mLastSelectionEnd >= 0
                && mLastSelectionStart != mLastSelectionEnd) {
            if (!kill) return SoulKeysCommandResult.UNSUPPORTED;
            int start = Math.min(mLastSelectionStart, mLastSelectionEnd);
            int end = Math.max(mLastSelectionStart, mLastSelectionEnd);
            if (!ic.setSelection(start, end) || !ic.commitText("", 1)) {
                return SoulKeysCommandResult.FAILED;
            }
            mSoulKeysMark = -1;
            return SoulKeysCommandResult.EXECUTED;
        }

        int point = getSoulKeysCursorOffset(ic);
        SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
        if (region == null) return SoulKeysCommandResult.NO_OP;
        if (region.end - region.start > 65536) return SoulKeysCommandResult.UNSUPPORTED;

        String value = getSoulKeysMarkedText(ic, region, point);
        if (value == null) return SoulKeysCommandResult.UNSUPPORTED;
        if (value.isEmpty()) return SoulKeysCommandResult.NO_OP;
        if (!kill) {
            rememberSoulKeysKill(value);
            return SoulKeysCommandResult.EXECUTED;
        }

        if (!ic.setSelection(region.start, region.end) || !ic.commitText("", 1)) {
            return SoulKeysCommandResult.FAILED;
        }
        rememberSoulKeysKill(value);
        mSoulKeysMark = -1;
        return SoulKeysCommandResult.EXECUTED;
    }

    private void reportSoulKeysRegionResult(SoulKeysCommandResult result, boolean kill) {
        if (result == SoulKeysCommandResult.FAILED) {
            android.widget.Toast.makeText(this,
                    "The editor rejected the " + (kill ? "kill" : "copy")
                            + " region operation.",
                    android.widget.Toast.LENGTH_SHORT).show();
        } else if (result == SoulKeysCommandResult.UNSUPPORTED) {
            android.widget.Toast.makeText(this,
                    "This editor does not expose the text required for this operation.",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }
    private boolean handleSoulKeysRegionCase(InputConnection ic, boolean uppercase) {
        if (ic == null) return true;
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (!adapter.mayReadText()) return true;
        CharSequence selected = ic.getSelectedText(0);
        if (selected != null && selected.length() > 0) {
            String value = selected.toString();
            String converted = uppercase
                    ? value.toUpperCase(java.util.Locale.ROOT)
                    : value.toLowerCase(java.util.Locale.ROOT);
            if (ic.commitText(converted, 1)) mSoulKeysMark = -1;
            return true;
        }

        int point = getSoulKeysCursorOffset(ic);
        SoulKeysReadline.Region region = getSoulKeysActiveRegion(point);
        if (region == null || region.end - region.start > 65536) return true;
        String value = getSoulKeysMarkedText(ic, region, point);
        if (value == null || value.isEmpty()) return true;
        String converted = uppercase
                ? value.toUpperCase(java.util.Locale.ROOT)
                : value.toLowerCase(java.util.Locale.ROOT);
        if (ic.setSelection(region.start, region.end)
                && ic.commitText(converted, 1)) {
            mSoulKeysMark = -1;
        }
        return true;
    }

    private void clearSoulKeysSearch(InputConnection ic, boolean restoreOrigin) {
        if (ic != null && mSoulKeysSearchActive) {
            if (restoreOrigin && mSoulKeysSearchOriginStart >= 0
                    && mSoulKeysSearchOriginEnd >= 0) {
                ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginEnd);
            } else if (mSoulKeysSearchMatchStart >= 0) {
                int matchEnd = mSoulKeysSearchMatchStart + mSoulKeysSearchQuery.length();
                ic.setSelection(matchEnd, matchEnd);
            } else if (restoreOrigin && mSoulKeysSearchOriginStart >= 0) {
                ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginStart);
            }
        }
        mSoulKeysSearchActive = false;
        mSoulKeysSearchBackward = false;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = -1;
        mSoulKeysSearchOriginEnd = -1;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
    }

    private boolean beginSoulKeysSearch(InputConnection ic, boolean backwards) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) return false;
        int start = extracted.selectionStart;
        int end = extracted.selectionEnd;
        if (start < 0 || end < 0 || start > extracted.text.length()
                || end > extracted.text.length()) return false;
        mSoulKeysSearchActive = true;
        mSoulKeysSearchBackward = backwards;
        mSoulKeysSearchQuery = "";
        mSoulKeysSearchOriginStart = start;
        mSoulKeysSearchOriginEnd = end;
        mSoulKeysSearchMatchStart = -1;
        mSoulKeysSearchNoMatchShown = false;
        return true;
    }

    private boolean updateSoulKeysSearch(InputConnection ic, boolean advance) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) {
            clearSoulKeysSearch(ic, true);
            return false;
        }
        if (mSoulKeysSearchQuery.isEmpty()) {
            ic.setSelection(mSoulKeysSearchOriginStart, mSoulKeysSearchOriginEnd);
            mSoulKeysSearchMatchStart = -1;
            mSoulKeysSearchNoMatchShown = false;
            return true;
        }
        int from;
        if (advance && mSoulKeysSearchMatchStart >= 0) {
            from = mSoulKeysSearchBackward
                    ? mSoulKeysSearchMatchStart
                    : mSoulKeysSearchMatchStart + mSoulKeysSearchQuery.length();
        } else {
            from = mSoulKeysSearchBackward
                    ? mSoulKeysSearchOriginStart : mSoulKeysSearchOriginEnd;
        }
        int match = SoulKeysReadline.findMatch(
                extracted.text.toString(), mSoulKeysSearchQuery, from,
                mSoulKeysSearchBackward);
        if (match >= 0) {
            mSoulKeysSearchMatchStart = match;
            mSoulKeysSearchNoMatchShown = false;
            ic.setSelection(match, match + mSoulKeysSearchQuery.length());
        } else if (!mSoulKeysSearchNoMatchShown) {
            android.widget.Toast.makeText(this, "No match", android.widget.Toast.LENGTH_SHORT).show();
            mSoulKeysSearchNoMatchShown = true;
        }
        return true;
    }

    private boolean handleSoulKeysIncrementalSearch(int primaryCode, InputConnection ic) {
        final boolean controlActive = mSoulKeysInputController.isControlActive();
        final boolean metaActive = mSoulKeysInputController.isMetaActive();
        int key = Character.toLowerCase(primaryCode);
        if ((controlActive && key == 'g') || primaryCode == 27) {
            clearSoulKeysSearch(ic, true);
            return true;
        }
        if (primaryCode == 10) {
            clearSoulKeysSearch(ic, false);
            return true;
        }
        if (controlActive && key == 'r') {
            mSoulKeysSearchBackward = true;
            updateSoulKeysSearch(ic, true);
            return true;
        }
        if (controlActive && key == 's') {
            mSoulKeysSearchBackward = false;
            updateSoulKeysSearch(ic, true);
            return true;
        }
        if (primaryCode == Keyboard.KEYCODE_DELETE) {
            mSoulKeysSearchQuery = SoulKeysReadline.removeLastCodePoint(mSoulKeysSearchQuery);
            updateSoulKeysSearch(ic, false);
            return true;
        }
        if (!controlActive && !metaActive && primaryCode >= 32
                && Character.isValidCodePoint(primaryCode)
                && !(primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode))
                && !Character.isISOControl(primaryCode)) {
            if (mSoulKeysSearchQuery.codePointCount(
                    0, mSoulKeysSearchQuery.length()) >= 128) return true;
            mSoulKeysSearchQuery += new String(Character.toChars(primaryCode));
            updateSoulKeysSearch(ic, false);
            return true;
        }
        clearSoulKeysSearch(ic, false);
        return false;
    }

    private boolean isSoulKeysSoftModifier(int primaryCode) {
        return primaryCode == LatinKeyboardView.KEYCODE_CTRL_LEFT
                || primaryCode == LatinKeyboardView.KEYCODE_ALT_LEFT;
    }

    private void syncSoulKeysModifiers() {
        boolean control = mSoulKeysInputController.isControlActive();
        boolean meta = mSoulKeysInputController.isMetaActive();
        if (mModCtrl != control) setModCtrl(control);
        if (mModAlt != meta) setModAlt(meta);
    }

    private boolean handleSoulKeysEditorCommand(int primaryCode) {
        return handleSoulKeysEditorCommand(primaryCode, null);
    }

    private boolean handleSoulKeysEditorCommand(
            int primaryCode, String hardwareKeyName) {
        final boolean controlActive = mSoulKeysInputController.isControlActive();
        final boolean metaActive = mSoulKeysInputController.isMetaActive();
        final InputConnection ic = getCurrentInputConnection();
        final SoulKeysEditorAdapter editorAdapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        boolean terminalOwned = editorAdapter.isTerminalOwned();
        if (editorAdapter.isPasswordField() && !terminalOwned) {
            mSoulKeysEmacsEngine.clear();
            if (mSoulKeysSearchActive) clearSoulKeysSearch(null, false);
            return false;
        }
        boolean textRestricted = !terminalOwned && !editorAdapter.mayReadText();
        if (textRestricted && mSoulKeysSearchActive) {
            clearSoulKeysSearch(null, false);
        }
        if (mSoulKeysSearchActive) {
            InputConnection searchConnection = getCurrentInputConnection();
            if (searchConnection == null) {
                clearSoulKeysSearch(null, false);
                return false;
            }
            return handleSoulKeysIncrementalSearch(primaryCode, searchConnection);
        }
        long sequenceNow = android.os.SystemClock.uptimeMillis();
        mSoulKeysEmacsEngine.expire(sequenceNow, SoulKeysKeymap.PREFIX_TIMEOUT_MS);
        if (!controlActive && !metaActive && !mSoulKeysEmacsEngine.hasPending()
                && !mSoulKeysArgumentActive && !mSoulKeysQuotedInsertActive
                && !mSoulKeysGotoLinePromptActive) {
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
            return false;
        }
        if (ic == null) return false;

        String keyName = hardwareKeyName;
        if (keyName == null && primaryCode == Keyboard.KEYCODE_DELETE) keyName = "Backspace";
        else if (keyName == null && primaryCode == ' ') keyName = "Space";
        else if (keyName == null && primaryCode == 10) keyName = "Enter";
        else if (keyName == null && (primaryCode == 9 || primaryCode == KeyEvent.KEYCODE_TAB)) keyName = "Tab";
        else if (keyName == null && primaryCode == 27) keyName = "Esc";
        else if (keyName == null && primaryCode >= 0 && Character.isValidCodePoint(primaryCode)
                && !(primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode))
                && !Character.isISOControl(primaryCode)) {
            keyName = new String(Character.toChars(primaryCode));
        }
        if (keyName == null) {
            mSoulKeysEmacsEngine.clear();
            return false;
        }

        // Terminal InputConnections do not expose an editor buffer to SoulKeys.
        // Forward bytes before requesting any surrounding or extracted text.
        if (terminalOwned) {
            if (editorAdapter.forwardTerminalChord(controlActive, metaActive, keyName)) return true;
            mSoulKeysEmacsEngine.clear();
            return false;
        }
        if (mSoulKeysQuotedInsertActive) {
            mSoulKeysQuotedInsertActive = false;
            String literal = null;
            if ("Enter".equals(keyName)) literal = "\n";
            else if ("Tab".equals(keyName)) literal = "\t";
            else if (primaryCode >= 0 && Character.isValidCodePoint(primaryCode)
                    && !Character.isISOControl(primaryCode)
                    && !(primaryCode <= Character.MAX_VALUE
                            && Character.isSurrogate((char) primaryCode))) {
                literal = new String(Character.toChars(primaryCode));
            }
            if (literal != null) ic.commitText(literal, 1);
            return true;
        }

        if (mSoulKeysGotoLinePromptActive && !controlActive && !metaActive) {
            if ("Enter".equals(keyName)) {
                int requestedLine = mSoulKeysArgumentHasDigits
                        ? Math.max(1, mSoulKeysArgumentValue) : 1;
                mSoulKeysGotoLinePromptActive = false;
                mSoulKeysArgumentActive = false;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 1;
                return goToSoulKeysLine(ic, requestedLine);
            }
            if ("Backspace".equals(keyName)) {
                if (mSoulKeysArgumentHasDigits) {
                    mSoulKeysArgumentValue /= 10;
                    if (mSoulKeysArgumentValue == 0) {
                        mSoulKeysArgumentHasDigits = false;
                    }
                }
                return true;
            }
            boolean isDigit = keyName.length() == 1
                    && keyName.charAt(0) >= '0' && keyName.charAt(0) <= '9';
            if (!isDigit) {
                mSoulKeysGotoLinePromptActive = false;
                mSoulKeysArgumentActive = false;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 1;
            }
        }

        if (mSoulKeysGotoLinePromptActive && (controlActive || metaActive)
                && !(controlActive && "g".equalsIgnoreCase(keyName))) {
            mSoulKeysGotoLinePromptActive = false;
            mSoulKeysArgumentActive = false;
            mSoulKeysArgumentHasDigits = false;
            mSoulKeysArgumentNegative = false;
            mSoulKeysArgumentValue = 1;
        }

        if (mSoulKeysArgumentActive && !controlActive && !metaActive
                && keyName.length() == 1 && keyName.charAt(0) >= '0'
                && keyName.charAt(0) <= '9') {
            int digit = keyName.charAt(0) - '0';
            if (!mSoulKeysArgumentHasDigits) {
                mSoulKeysArgumentValue = 0;
                mSoulKeysArgumentHasDigits = true;
            }
            mSoulKeysArgumentValue = Math.min(10000,
                    mSoulKeysArgumentValue * 10 + digit);
            return true;
        }

        if (controlActive && "g".equalsIgnoreCase(keyName)) {
            mSoulKeysEmacsEngine.cancel();
            mSoulKeysArgumentActive = false;
            mSoulKeysArgumentHasDigits = false;
            mSoulKeysArgumentNegative = false;
            mSoulKeysArgumentValue = 1;
            mSoulKeysQuotedInsertActive = false;
            mSoulKeysGotoLinePromptActive = false;
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
            if (mSoulKeysSearchActive) clearSoulKeysSearch(ic, true);
            return true;
        }
        SharedPreferences keymapPreferences =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean emacsEnabled = "emacs".equals(mSoulKeysEditorMode);
        boolean readlineEnabled = "readline".equals(mSoulKeysEditorMode);
        java.util.Map<String, String> presetBindings = emacsEnabled
                ? SoulKeysKeymap.defaultBindings()
                : (readlineEnabled ? SoulKeysReadlineKeymap.defaultBindings()
                        : java.util.Collections.<String, String>emptyMap());
        java.util.Map<String, String> customBindings = emacsEnabled
                ? SoulKeysKeymapStore.customBindings(keymapPreferences)
                : java.util.Collections.<String, String>emptyMap();
        SoulKeysEmacsEngine.Dispatch dispatch = mSoulKeysEmacsEngine.dispatch(
                presetBindings, customBindings, controlActive, metaActive, keyName, sequenceNow);
        if (dispatch.status == SoulKeysEmacsEngine.Status.PREFIX_PENDING) {
            scheduleSoulKeysPrefixExpiry(dispatch.pendingPrefix);
            return true;
        }
        if (dispatch.status == SoulKeysEmacsEngine.Status.UNBOUND_SEQUENCE
                || dispatch.status == SoulKeysEmacsEngine.Status.DISABLED) {
            return true;
        }
        if (dispatch.status == SoulKeysEmacsEngine.Status.NOT_HANDLED) return false;
        String command = dispatch.command;
        if (!"yank".equals(command) && !"rotate-yank".equals(command)) {
            mSoulKeysCanRotateYank = false;
            mSoulKeysLastYankLength = 0;
        }
        if ("universal-argument".equals(command)) {
            if (mSoulKeysArgumentActive) {
                mSoulKeysArgumentValue = Math.min(10000,
                        Math.max(1, mSoulKeysArgumentValue) * 4);
            } else {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 4;
            }
            mSoulKeysArgumentHasDigits = false;
            return true;
        }
        if ("digit-argument".equals(command)) {
            int digit = keyName.charAt(0) - '0';
            if (!mSoulKeysArgumentActive) {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 0;
                mSoulKeysArgumentNegative = false;
            } else if (!mSoulKeysArgumentHasDigits) {
                mSoulKeysArgumentValue = 0;
            }
            mSoulKeysArgumentHasDigits = true;
            mSoulKeysArgumentValue = Math.min(10000,
                    mSoulKeysArgumentValue * 10 + digit);
            return true;
        }
        if ("negative-argument".equals(command)) {
            if (!mSoulKeysArgumentActive) {
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentValue = 1;
                mSoulKeysArgumentHasDigits = false;
            }
            mSoulKeysArgumentNegative = !mSoulKeysArgumentNegative;
            return true;
        }

        boolean hasNumericArgument = mSoulKeysArgumentActive;
        int argument = mSoulKeysArgumentActive
                ? (mSoulKeysArgumentHasDigits ? mSoulKeysArgumentValue
                        : Math.max(1, mSoulKeysArgumentValue)) : 1;
        if (mSoulKeysArgumentNegative) argument = -argument;
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;

        if ("describe-bindings".equals(command)) {
            showSoulKeysBindings();
            return true;
        }
        if ("isearch-backward".equals(command)) {
            if (!textRestricted) beginSoulKeysSearch(ic, true);
            return true;
        }
        if ("isearch-forward".equals(command)) {
            if (!textRestricted) beginSoulKeysSearch(ic, false);
            return true;
        }
        if ("undo".equals(command)) {
            if (editorAdapter.supportsUndo()) editorAdapter.performUndo();
            return true;
        }
        if ("redo".equals(command)) {
            if (editorAdapter.supportsRedo()) editorAdapter.performRedo();
            return true;
        }
        if (textRestricted && ("yank".equals(command) || "rotate-yank".equals(command))) {
            return true;
        }

        final String before = textRestricted ? "" : editorAdapter.textBeforeCursor(2048);
        final String after = textRestricted ? "" : editorAdapter.textAfterCursor(2048);
        if ("scroll-up".equals(command) || "scroll-down".equals(command)) {
            moveSoulKeysCursor("scroll-up".equals(command)
                    ? KeyEvent.KEYCODE_PAGE_DOWN : KeyEvent.KEYCODE_PAGE_UP, argument);
            return true;
        }
        if ("open-line".equals(command)) {
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) {
                ic.commitText("\n", 1);
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, 1);
            }
            return true;
        }
        if ("newline".equals(command)) {
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) ic.commitText("\n", 1);
            return true;
        }
        if ("quoted-insert".equals(command)) {
            mSoulKeysQuotedInsertActive = true;
            return true;
        }
        if ("newline-and-indent".equals(command)) {
            int lineStart = Math.max(before.lastIndexOf('\n'), before.lastIndexOf('\r')) + 1;
            int indentEnd = lineStart;
            while (indentEnd < before.length()
                    && (before.charAt(indentEnd) == ' ' || before.charAt(indentEnd) == '\t')) {
                indentEnd++;
            }
            String indent = before.substring(lineStart, indentEnd);
            ic.commitText("\n" + indent, 1);
            return true;
        }
        if ("indent-tab".equals(command)) {
            ic.commitText("\t", 1);
            return true;
        }
        if ("delete-horizontal-space".equals(command)) {
            int left = 0;
            for (int i = before.length() - 1; i >= 0; i--) {
                char c = before.charAt(i);
                if (c != ' ' && c != '\t') break;
                left++;
            }
            int right = 0;
            while (right < after.length()
                    && (after.charAt(right) == ' ' || after.charAt(right) == '\t')) right++;
            if (left + right > 0) ic.deleteSurroundingText(left, right);
            return true;
        }
        if ("delete-indentation".equals(command)) {
            SoulKeysReadline.Edit edit =
                    SoulKeysReadline.deleteIndentation(before, after, 2048);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("backward-paragraph".equals(command) || "forward-paragraph".equals(command)) {
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0
                    ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > value.length()) return false;
            boolean backwards = "backward-paragraph".equals(command);
            if (argument < 0) backwards = !backwards;
            int target = point;
            for (int i = 0; i < Math.min(100, Math.abs(argument)); i++) {
                target = backwards
                        ? SoulKeysReadline.paragraphStart(value, target)
                        : SoulKeysReadline.paragraphEnd(value, target);
            }
            ic.setSelection(extracted.startOffset + target, extracted.startOffset + target);
            return true;
        }
        if ("beginning-of-sentence".equals(command)) {
            int target = SoulKeysReadline.beginningOfSentence(before);
            int movement = before.codePointCount(target, before.length());
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, movement);
            return true;
        }
        if ("end-of-sentence".equals(command)) {
            int boundary = SoulKeysReadline.endOfSentence(after);
            if (boundary >= 0) {
                int movement = after.codePointCount(0, boundary);
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, movement);
            }
            return true;
        }
        if ("goto-line".equals(command)) {
            if (textRestricted) return true;
            if (!hasNumericArgument) {
                if (getSoulKeysCompleteExtractedText(ic) == null) return true;
                mSoulKeysGotoLinePromptActive = true;
                mSoulKeysArgumentActive = true;
                mSoulKeysArgumentHasDigits = false;
                mSoulKeysArgumentNegative = false;
                mSoulKeysArgumentValue = 0;
                return true;
            }
            goToSoulKeysLine(ic, Math.max(1, Math.abs(argument)));
            return true;
        }
        if ("beginning-of-line".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(KeyEvent.KEYCODE_MOVE_HOME, argument);
                return true;
            }
            if (!SoulKeysReadline.hasCompleteLineBefore(before, 2048)) return true;
            int chars = charsToLineBoundary(before, true);
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                    before.codePointCount(before.length() - chars, before.length()));
            return true;
        }
        if ("end-of-line".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(KeyEvent.KEYCODE_MOVE_END, argument);
                return true;
            }
            if (!SoulKeysReadline.hasCompleteLineAfter(after, 2048)) return true;
            int chars = charsToLineBoundary(after, false);
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                    after.codePointCount(0, chars));
            return true;
        }
        if ("backward-char".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT, argument);
            return true;
        }
        if ("forward-char".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT, argument);
            return true;
        }
        if ("previous-line".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_UP, argument);
            return true;
        }
        if ("next-line".equals(command)) {
            moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_DOWN, argument);
            return true;
        }
        if ("delete-char".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(argument < 0
                        ? KeyEvent.KEYCODE_DEL : KeyEvent.KEYCODE_FORWARD_DEL, argument);
                return true;
            }
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteCodePointsAfter(after, argument)
                    : SoulKeysReadline.deleteCodePointsBefore(before, -argument);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("backward-delete-char".equals(command)) {
            if (textRestricted) {
                moveSoulKeysCursor(argument < 0
                        ? KeyEvent.KEYCODE_FORWARD_DEL : KeyEvent.KEYCODE_DEL, argument);
                return true;
            }
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteCodePointsBefore(before, argument)
                    : SoulKeysReadline.deleteCodePointsAfter(after, -argument);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("kill-line".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.killLineAfter(after, argument, 2048)
                    : SoulKeysReadline.killLineBefore(before, argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("backward-kill-line".equals(command)) {
            SoulKeysReadline.Edit edit = SoulKeysReadline.killToLineStart(before, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("unix-word-rubout".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWhitespaceWordsBefore(before, argument, 2048)
                    : SoulKeysReadline.deleteWhitespaceWordsAfter(after, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("backward-kill-word".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWordsBefore(before, argument, 2048)
                    : SoulKeysReadline.deleteWordsAfter(after, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("kill-word".equals(command)) {
            SoulKeysReadline.Edit edit = argument >= 0
                    ? SoulKeysReadline.deleteWordsAfter(after, argument, 2048)
                    : SoulKeysReadline.deleteWordsBefore(before, -argument, 2048);
            applySoulKeysEdit(ic, edit, true);
            return true;
        }
        if ("yank".equals(command)) {
            if (!mSoulKeysKillBuffer.isEmpty()) {
                ic.commitText(mSoulKeysKillBuffer, 1);
                mSoulKeysLastYankLength = mSoulKeysKillBuffer.length();
                mSoulKeysCanRotateYank = true;
            }
            return true;
        }
        if ("rotate-yank".equals(command)) {
            if (mSoulKeysCanRotateYank && mSoulKeysLastYankLength > 0
                    && mSoulKeysKillRingIndex >= 0) {
                int availableEntries = 0;
                for (String entry : mSoulKeysKillRing) {
                    if (entry != null) availableEntries++;
                }
                if (availableEntries > 1) {
                    for (int i = 1; i < mSoulKeysKillRing.length; i++) {
                        int ringCandidate = (mSoulKeysKillRingIndex + i)
                                % mSoulKeysKillRing.length;
                        if (mSoulKeysKillRing[ringCandidate] != null) {
                            String replacement = mSoulKeysKillRing[ringCandidate];
                            if (!replacement.equals(mSoulKeysKillBuffer)) {
                                mSoulKeysKillRingIndex = ringCandidate;
                                mSoulKeysKillBuffer = replacement;
                                ic.deleteSurroundingText(mSoulKeysLastYankLength, 0);
                                ic.commitText(mSoulKeysKillBuffer, 1);
                                mSoulKeysLastYankLength = mSoulKeysKillBuffer.length();
                                break;
                            }
                        }
                    }
                }
            }
            return true;
        }
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        if ("backward-word".equals(command)) {
            int chars = 0;
            if (argument >= 0) {
                String remaining = before;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordBefore(remaining, remainingWindow)) break;
                    int step = previousWordLength(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(0, remaining.length() - step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                        before.codePointCount(before.length() - chars, before.length()));
            } else {
                String remaining = after;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, -argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordAfter(remaining, remainingWindow)) break;
                    int step = SoulKeysReadline.nextWordEnd(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                        after.codePointCount(0, chars));
            }
            return true;
        }
        if ("forward-word".equals(command)) {
            int chars = 0;
            if (argument >= 0) {
                String remaining = after;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordAfter(remaining, remainingWindow)) break;
                    int step = SoulKeysReadline.nextWordEnd(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_RIGHT,
                        after.codePointCount(0, chars));
            } else {
                String remaining = before;
                int remainingWindow = 2048;
                for (int i = 0; i < Math.min(100, -argument); i++) {
                    if (!SoulKeysReadline.hasCompleteWordBefore(remaining, remainingWindow)) break;
                    int step = previousWordLength(remaining);
                    if (step <= 0 || step > remaining.length()) break;
                    chars += step;
                    remaining = remaining.substring(0, remaining.length() - step);
                    remainingWindow = Math.max(0, remainingWindow - step);
                }
                moveSoulKeysCursor(KeyEvent.KEYCODE_DPAD_LEFT,
                        before.codePointCount(before.length() - chars, before.length()));
            }
            return true;
        }
        if ("transpose-chars".equals(command)) {
            SoulKeysReadline.Edit edit = SoulKeysReadline.transposeCharacters(before, after);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("transpose-words".equals(command)) {
            if (!SoulKeysReadline.hasCompleteWordBefore(before, 2048)
                    || !SoulKeysReadline.hasCompleteWordAfter(after, 2048)) return true;
            SoulKeysReadline.Edit edit = SoulKeysReadline.transposeWords(before, after);
            applySoulKeysEdit(ic, edit, false);
            return true;
        }
        if ("upcase-word".equals(command) || "downcase-word".equals(command)
                || "capitalize-word".equals(command)) {
            if (!SoulKeysReadline.hasCompleteWordAfter(after, 2048)) return true;
            int wordStart = SoulKeysReadline.nextWordStart(after);
            int wordEnd = SoulKeysReadline.nextWordEnd(after);
            if (wordStart < wordEnd) {
                String word = after.substring(wordStart, wordEnd);
                String converted;
                if ("upcase-word".equals(command)) {
                    converted = word.toUpperCase(java.util.Locale.ROOT);
                } else if ("downcase-word".equals(command)) {
                    converted = word.toLowerCase(java.util.Locale.ROOT);
                } else {
                    int firstLength = Character.charCount(word.codePointAt(0));
                    converted = word.substring(0, firstLength).toUpperCase(java.util.Locale.ROOT)
                            + word.substring(firstLength).toLowerCase(java.util.Locale.ROOT);
                }
                ic.deleteSurroundingText(0, wordEnd);
                ic.commitText(after.substring(0, wordStart) + converted, 1);
            }
            return true;
        }
        if ("beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)) {
            if (textRestricted) return true;
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return true;
            int target = "beginning-of-buffer".equals(command)
                    ? extracted.startOffset
                    : extracted.startOffset + extracted.text.length();
            ic.setSelection(target, target);
            return true;
        }
        if ("keyboard-quit".equals(command)) {
            mSoulKeysEmacsEngine.clear();
            return true;
        }
        if ("set-mark".equals(command)) {
            int point = getSoulKeysCursorOffset(ic);
            if (point >= 0) mSoulKeysMark = point;
            return true;
        }
        if ("exchange-point-and-mark".equals(command)) {
            int point = getSoulKeysCursorOffset(ic);
            if (point >= 0 && mSoulKeysMark >= 0 && ic.setSelection(point, mSoulKeysMark)) {
                mSoulKeysMark = point;
            }
            return true;
        }
        if ("select-buffer".equals(command)) {
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            mSoulKeysMark = extracted.startOffset;
            ic.setSelection(extracted.startOffset,
                    extracted.startOffset + extracted.text.length());
            return true;
        }
        if ("delete-blank-lines".equals(command)) {
            android.view.inputmethod.ExtractedText extracted = getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0 ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > value.length()) return false;
            int lineStart = value.lastIndexOf('\n', point - 1) + 1;
            int lineEnd = value.indexOf('\n', point);
            if (lineEnd < 0) lineEnd = value.length();
            int start = lineStart;
            int end = lineEnd < value.length() ? lineEnd + 1 : lineEnd;
            boolean blank = value.substring(lineStart, lineEnd).trim().isEmpty();
            if (blank) {
                while (start > 0) {
                    int previousEnd = start - 1;
                    int previousStart = value.lastIndexOf('\n', previousEnd - 1) + 1;
                    if (!value.substring(previousStart, previousEnd).trim().isEmpty()) break;
                    start = previousStart;
                }
                while (end < value.length()) {
                    int nextEnd = value.indexOf('\n', end);
                    if (nextEnd < 0) nextEnd = value.length();
                    if (!value.substring(end, nextEnd).trim().isEmpty()) {
                        end = nextEnd < value.length() ? nextEnd + 1 : nextEnd;
                    } else break;
                }
            } else {
                start = end;
                while (end < value.length()) {
                    int nextEnd = value.indexOf('\n', end);
                    if (nextEnd < 0) nextEnd = value.length();
                    if (!value.substring(end, nextEnd).trim().isEmpty()) {
                        end = nextEnd < value.length() ? nextEnd + 1 : nextEnd;
                    } else break;
                }
            }
            if (end > start) {
                ic.setSelection(extracted.startOffset + start, extracted.startOffset + end);
                ic.commitText("", 1);
            }
            return true;
        }
        if ("transpose-lines".equals(command)) {
            android.view.inputmethod.ExtractedText extracted = getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return false;
            String value = extracted.text.toString();
            int point = extracted.selectionEnd >= 0 ? extracted.selectionEnd : extracted.selectionStart;
            int lineStart = value.lastIndexOf('\n', point - 1) + 1;
            if (lineStart > 0 && point >= 0 && point <= value.length()) {
                int previousStart = value.lastIndexOf('\n', lineStart - 2) + 1;
                int previousEnd = lineStart - 1;
                int currentEnd = value.indexOf('\n', lineStart);
                if (currentEnd < 0) currentEnd = value.length();
                boolean hasTrailingNewline = currentEnd < value.length();
                String previousLine = value.substring(previousStart, previousEnd);
                String currentLine = value.substring(lineStart, currentEnd);
                String replacement = currentLine + "\n" + previousLine
                        + (hasTrailingNewline ? "\n" : "");
                int newPoint = previousStart + Math.max(0, point - lineStart);
                ic.setSelection(extracted.startOffset + previousStart,
                        extracted.startOffset + currentEnd + (hasTrailingNewline ? 1 : 0));
                ic.commitText(replacement, 1);
                ic.setSelection(extracted.startOffset + newPoint,
                        extracted.startOffset + newPoint);
            }
            return true;
        }
        if ("upcase-region".equals(command) || "downcase-region".equals(command)) {
            return handleSoulKeysRegionCase(
                    ic, "upcase-region".equals(command));
        }
        if ("mark-word".equals(command) || "mark-paragraph".equals(command)) {
            if (textRestricted) return true;
            android.view.inputmethod.ExtractedText extracted =
                    getSoulKeysCompleteExtractedText(ic);
            if (extracted == null) return true;
            int point = extracted.selectionEnd >= 0
                    ? extracted.selectionEnd : extracted.selectionStart;
            if (point < 0 || point > extracted.text.length()) return false;
            String value = extracted.text.toString();
            int start = point;
            int end = point;
            if ("mark-word".equals(command)) {
                while (start > 0 && !SoulKeysReadline.isWordCharacter(value.codePointBefore(start))) {
                    start -= Character.charCount(value.codePointBefore(start));
                }
                while (start > 0 && SoulKeysReadline.isWordCharacter(value.codePointBefore(start))) {
                    start -= Character.charCount(value.codePointBefore(start));
                }
                while (end < value.length()
                        && !SoulKeysReadline.isWordCharacter(value.codePointAt(end))) {
                    end += Character.charCount(value.codePointAt(end));
                }
                while (end < value.length()
                        && SoulKeysReadline.isWordCharacter(value.codePointAt(end))) {
                    end += Character.charCount(value.codePointAt(end));
                }
            } else {
                SoulKeysReadline.Region region =
                        SoulKeysReadline.paragraphRegion(value, point);
                if (region == null) return true;
                start = region.start;
                end = region.end;
            }
            if (start < end) {
                int anchor = "mark-paragraph".equals(command) ? start : point;
                mSoulKeysMark = extracted.startOffset + anchor;
                ic.setSelection(extracted.startOffset + anchor, extracted.startOffset + end);
            }
            return true;
        }
        if ("copy-region".equals(command) || "kill-region".equals(command)) {
            boolean kill = "kill-region".equals(command);
            SoulKeysCommandResult result = handleSoulKeysRegion(ic, kill);
            reportSoulKeysRegionResult(result, kill);
            return true;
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

    private boolean moveSoulKeysCursorWithSelection(int keyCode, int count) {
        if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT
                && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        InputConnection ic = getCurrentInputConnection();
        SoulKeysEditorAdapter adapter =
                new SoulKeysEditorAdapter(ic, getCurrentInputEditorInfo());
        if (ic == null || !adapter.mayReadText()) return false;
        int cursor = getSoulKeysCursorOffset(ic);
        if (cursor < 0) return false;
        boolean backwards = keyCode == KeyEvent.KEYCODE_DPAD_LEFT;
        if (count < 0) backwards = !backwards;
        int bounded = count == Integer.MIN_VALUE
                ? 2048 : Math.min(Math.abs(count), 2048);
        CharSequence surrounding = backwards
                ? ic.getTextBeforeCursor(Math.max(1, bounded * 2), 0)
                : ic.getTextAfterCursor(Math.max(1, bounded * 2), 0);
        if (surrounding == null) return false;
        int target = SoulKeysReadline.horizontalMoveTarget(
                cursor, surrounding, backwards, bounded);
        return target >= 0 && ic.setSelection(target, target);
    }

    private void moveSoulKeysCursor(int keyCode, int count) {
        if (moveSoulKeysCursorWithSelection(keyCode, count)) return;
        int bounded = count == Integer.MIN_VALUE
                ? 2048 : Math.min(Math.abs(count), 2048);
        int actualCode = keyCode;
        if (count < 0) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) actualCode = KeyEvent.KEYCODE_DPAD_RIGHT;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) actualCode = KeyEvent.KEYCODE_DPAD_LEFT;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_UP) actualCode = KeyEvent.KEYCODE_DPAD_DOWN;
            else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) actualCode = KeyEvent.KEYCODE_DPAD_UP;
            else if (keyCode == KeyEvent.KEYCODE_PAGE_UP) actualCode = KeyEvent.KEYCODE_PAGE_DOWN;
            else if (keyCode == KeyEvent.KEYCODE_PAGE_DOWN) actualCode = KeyEvent.KEYCODE_PAGE_UP;
        }
        for (int i = 0; i < bounded; i++) sendDownUpKeyEvents(actualCode);
    }

    private boolean goToSoulKeysLine(
            InputConnection ic, int requestedLine) {
        android.view.inputmethod.ExtractedText extracted =
                getSoulKeysCompleteExtractedText(ic);
        if (extracted == null) return false;
        CharSequence text = extracted.text;
        int offset = 0;
        int wantedLine = Math.max(1, requestedLine);
        for (int line = 1; line < wantedLine && offset < text.length(); line++) {
            int next = text.toString().indexOf('\n', offset);
            if (next < 0) {
                offset = text.length();
                break;
            }
            offset = next + 1;
        }
        return ic.setSelection(extracted.startOffset + offset,
                extracted.startOffset + offset);
    }

    private void showSoulKeysBindings() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        java.util.Map<String, String> bindings = SoulKeysKeymapStore.effectiveBindings(
                preferences, "emacs".equals(mSoulKeysEditorMode));
        StringBuilder content = new StringBuilder();
        for (java.util.Map.Entry<String, String> entry : bindings.entrySet()) {
            String command = entry.getValue();
            if (SoulKeysKeymap.DISABLED.equals(command)) continue;
            content.append(entry.getKey())
                    .append("    ")
                    .append(SoulKeysKeymap.bindingLabel(command))
                    .append('\n');
        }
        if (content.length() == 0) content.append("No active Emacs bindings.");
        float density = getResources().getDisplayMetrics().density;
        android.widget.TextView text = new android.widget.TextView(this);
        text.setText(content.toString());
        text.setTextSize(14.0f);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setTextIsSelectable(true);
        int padding = Math.round(16.0f * density);
        text.setPadding(padding, padding, padding, padding);
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(text, new android.widget.ScrollView.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        new android.app.AlertDialog.Builder(this)
                .setTitle("Emacs key bindings")
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private boolean isSoulKeysLanguageControlHit(int x) {
        LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null) return false;
        Keyboard keyboard = view.getKeyboard();
        if (keyboard == null) return false;
        boolean compact = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        int expectedCode = compact ? ' ' : SoulKeysModes.KEYCODE_MODE_LINE;
        int hitWidth = Math.round(36.0f * getResources().getDisplayMetrics().density);
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes == null || key.codes.length == 0
                    || key.codes[0] != expectedCode) continue;
            return x >= key.x && x <= key.x + hitWidth;
        }
        return false;
    }

    public void updateSoulKeysModeLine() {
        LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null) return;
        Keyboard keyboard = view.getKeyboard();
        if (keyboard == null) return;

        SoulKeysEditorAdapter adapter = new SoulKeysEditorAdapter(
                getCurrentInputConnection(), getCurrentInputEditorInfo());
        boolean terminalOwned = adapter.isTerminalOwned();
        boolean restricted = adapter.isSensitive()
                || (!terminalOwned && !adapter.mayReadText());
        android.content.SharedPreferences modeLinePreferences =
                android.preference.PreferenceManager.getDefaultSharedPreferences(this);
        boolean emacsMode = "emacs".equals(mSoulKeysEditorMode);
        String cursorPosition = "";
        if (!terminalOwned && !restricted) {
            android.view.inputmethod.ExtractedText snapshot = adapter.completeText(65536);
            if (snapshot != null && snapshot.text != null) {
                int cursor = snapshot.selectionEnd >= 0
                        ? snapshot.selectionEnd : snapshot.selectionStart;
                cursorPosition = SoulKeysModeLine.cursorPosition(snapshot.text, cursor);
            }
        }
        String pendingPrefix = mSoulKeysGotoLinePromptActive
                ? (mSoulKeysArgumentHasDigits
                        ? "GOTO " + mSoulKeysArgumentValue : "GOTO LINE")
                : (mSoulKeysQuotedInsertActive ? "QUOTE"
                        : (mSoulKeysArgumentActive
                                ? "ARG " + (mSoulKeysArgumentNegative ? "-" : "")
                                        + Math.max(1, mSoulKeysArgumentValue)
                                : mSoulKeysEmacsEngine.pending()));
        String availableBindings = pendingPrefix == null || pendingPrefix.isEmpty()
                || mSoulKeysQuotedInsertActive || mSoulKeysArgumentActive
                || mSoulKeysGotoLinePromptActive
                ? "" : SoulKeysKeymap.availableBindings(emacsMode,
                        SoulKeysKeymapStore.customBindings(modeLinePreferences), pendingPrefix);
        SoulKeysModeLine.Display display = SoulKeysModeLine.describe(
                mSoulKeysEditorMode, terminalOwned, restricted,
                pendingPrefix, mSoulKeysSearchActive, mSoulKeysSearchBackward,
                mSoulKeysSearchQuery, mSoulKeysMark >= 0, mModCtrl, mModAlt,
                cursorPosition, availableBindings);
        java.util.Locale activeLanguage = mLanguageSwitcher == null
                ? null : mLanguageSwitcher.getInputLocale();
        String languageCode = activeLanguage == null ? "??"
                : activeLanguage.getLanguage().toUpperCase(java.util.Locale.ROOT);
        int languageCount = mLanguageSwitcher == null
                ? 0 : mLanguageSwitcher.getLocaleCount();

        boolean compactModeLine = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes == null || key.codes.length == 0) continue;
            int code = key.codes[0];
            if ((compactModeLine && code == ' ')
                    || (!compactModeLine && code == SoulKeysModes.KEYCODE_MODE_LINE)) {
                key.soulKeysModeLineEngine = display.label;
                if (code == SoulKeysModes.KEYCODE_MODE_LINE) {
                    key.label = "Editor status";
                }
                key.hint = display.hint;
                key.altHint = display.detail;
                key.soulKeysModeLinePosition = display.position;
                key.soulKeysModeLineSuggestions = display.suggestions;
                key.soulKeysModeLineLanguage = languageCode;
                key.soulKeysModeLineLanguageCount = languageCount;
                view.invalidateKey(key);
            }
        }
    }

    private int normalizeSoulKeysHardwareMetaState(
            int metaState, int keyCode, boolean keyDown) {
        int normalized = 0;
        if ((metaState & (KeyEvent.META_CTRL_ON
                | KeyEvent.META_CTRL_LEFT_ON | KeyEvent.META_CTRL_RIGHT_ON)) != 0) {
            normalized |= SoulKeysInputController.META_CONTROL;
        }
        if ((metaState & (KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON
                | KeyEvent.META_ALT_RIGHT_ON | KeyEvent.META_META_ON
                | KeyEvent.META_META_LEFT_ON | KeyEvent.META_META_RIGHT_ON)) != 0) {
            normalized |= SoulKeysInputController.META_ALT;
        }
        if (keyCode == KeyEvent.KEYCODE_CTRL_LEFT || keyCode == KeyEvent.KEYCODE_CTRL_RIGHT) {
            if (keyDown) normalized |= SoulKeysInputController.META_CONTROL;
            else normalized &= ~SoulKeysInputController.META_CONTROL;
        }
        if (keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT
                || keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT) {
            if (keyDown) normalized |= SoulKeysInputController.META_ALT;
            else normalized &= ~SoulKeysInputController.META_ALT;
        }
        return normalized;
    }

    /**
     * Normalize Android hardware-key events through the same command resolver
     * used by the touch keyboard. Some Android builds deliver physical Ctrl/
     * Alt chords to InputMethodService instead of the soft-key listener.
     */
    private boolean handleSoulKeysHardwareKeyDown(int keyCode, KeyEvent event) {
        if (event == null || event.getAction() != KeyEvent.ACTION_DOWN) return false;
        boolean alreadyConsumed = mSoulKeysConsumedHardwareKeys.contains(keyCode);
        if (alreadyConsumed && event.getRepeatCount() == 0) return true;

        boolean control = mSoulKeysInputController.isControlActive();
        boolean alt = mSoulKeysInputController.isMetaActive();
        boolean waiting = mSoulKeysEmacsEngine.hasPending()
                || mSoulKeysArgumentActive || mSoulKeysQuotedInsertActive
                || mSoulKeysGotoLinePromptActive;
        boolean softModifierActive = mSoulKeysInputController.isControlActive()
                || mSoulKeysInputController.isMetaActive();
        if (!control && !alt && !waiting && !softModifierActive) {
            return alreadyConsumed;
        }

        String hardwareKeyName = null;
        int primaryCode = 0;
        switch (keyCode) {
        case KeyEvent.KEYCODE_DEL:
            hardwareKeyName = "Backspace";
            primaryCode = Keyboard.KEYCODE_DELETE;
            break;
        case KeyEvent.KEYCODE_FORWARD_DEL:
            hardwareKeyName = "Delete";
            break;
        case KeyEvent.KEYCODE_ENTER:
            hardwareKeyName = "Enter";
            primaryCode = 10;
            break;
        case KeyEvent.KEYCODE_TAB:
            hardwareKeyName = "Tab";
            primaryCode = 9;
            break;
        case KeyEvent.KEYCODE_ESCAPE:
            hardwareKeyName = "Esc";
            primaryCode = 27;
            break;
        case KeyEvent.KEYCODE_SPACE:
            hardwareKeyName = "Space";
            primaryCode = ' ';
            break;
        case KeyEvent.KEYCODE_DPAD_LEFT:
            hardwareKeyName = "Left";
            break;
        case KeyEvent.KEYCODE_DPAD_RIGHT:
            hardwareKeyName = "Right";
            break;
        case KeyEvent.KEYCODE_DPAD_UP:
            hardwareKeyName = "Up";
            break;
        case KeyEvent.KEYCODE_DPAD_DOWN:
            hardwareKeyName = "Down";
            break;
        case KeyEvent.KEYCODE_MOVE_HOME:
            hardwareKeyName = "Home";
            break;
        case KeyEvent.KEYCODE_MOVE_END:
            hardwareKeyName = "End";
            break;
        case KeyEvent.KEYCODE_PAGE_UP:
            hardwareKeyName = "PageUp";
            break;
        case KeyEvent.KEYCODE_PAGE_DOWN:
            hardwareKeyName = "PageDown";
            break;
        case KeyEvent.KEYCODE_INSERT:
            hardwareKeyName = "Insert";
            break;
        default:
            int characterMeta = metaState & ~(KeyEvent.META_CTRL_ON
                    | KeyEvent.META_CTRL_LEFT_ON | KeyEvent.META_CTRL_RIGHT_ON
                    | KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON
                    | KeyEvent.META_ALT_RIGHT_ON | KeyEvent.META_META_ON
                    | KeyEvent.META_META_LEFT_ON | KeyEvent.META_META_RIGHT_ON);
            primaryCode = event.getUnicodeChar(characterMeta);
            if (primaryCode == 0) primaryCode = event.getDisplayLabel();
            break;
        }

        if (hardwareKeyName == null && (primaryCode <= 0
                || !Character.isValidCodePoint(primaryCode)
                || (primaryCode <= Character.MAX_VALUE
                        && Character.isSurrogate((char) primaryCode)))) {
            return alreadyConsumed;
        }

        mSoulKeysInputController.noteOtherKeyPressed();
        syncSoulKeysModifiers();
        boolean handled;
        try {
            handled = handleSoulKeysEditorCommand(primaryCode, hardwareKeyName);
            mSoulKeysInputController.consumeLatchedModifiers();
        } finally {
            syncSoulKeysModifiers();
        }
        if (!handled) return alreadyConsumed;
        mSoulKeysConsumedHardwareKeys.add(keyCode);
        if (mKeyboardSwitcher != null) updateSoulKeysModeLine();
        return true;
    }

    private boolean handleSoulKeysHardwareKeyUp(int keyCode) {
        return mSoulKeysConsumedHardwareKeys.remove(keyCode);
    }

    private void scheduleSoulKeysPrefixExpiry(final String prefix) {
        final LatinKeyboardView view = mKeyboardSwitcher.getInputView();
        if (view == null || prefix == null || prefix.isEmpty()) return;
        view.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (prefix.equals(mSoulKeysEmacsEngine.pending())
                        && mSoulKeysEmacsEngine.expire(
                                SystemClock.uptimeMillis(), SoulKeysKeymap.PREFIX_TIMEOUT_MS)) {
                    updateSoulKeysModeLine();
                }
            }
        }, SoulKeysKeymap.PREFIX_TIMEOUT_MS + 25L);
    }

'''
    soft_press_anchor = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    soft_press_new = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        mSoulKeysSoftInputAdapter.onPress(primaryCode, Integer.toString(primaryCode),
                android.os.SystemClock.uptimeMillis(),
                android.view.ViewConfiguration.getDoubleTapTimeout());
        if (isSoulKeysSoftModifier(primaryCode)) {
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            return;
        }
        syncSoulKeysModifiers();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    if text.count(soft_press_anchor) != 1:
        fail("Could not normalize on-screen Ctrl/Alt press events")
    text = text.replace(soft_press_anchor, soft_press_new)

    soft_release_anchor = """        ((LatinKeyboard) mKeyboardSwitcher.getInputView().getKeyboard())
                .keyReleased();
        // vibrate();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();
        InputConnection ic = getCurrentInputConnection();"""
    soft_release_new = """        ((LatinKeyboard) mKeyboardSwitcher.getInputView().getKeyboard())
                .keyReleased();
        mSoulKeysSoftInputAdapter.onRelease(primaryCode, Integer.toString(primaryCode),
                android.os.SystemClock.uptimeMillis(),
                android.view.ViewConfiguration.getDoubleTapTimeout());
        if (isSoulKeysSoftModifier(primaryCode)) {
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            return;
        }
        // vibrate();
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();
        InputConnection ic = getCurrentInputConnection();"""
    if text.count(soft_release_anchor) != 1:
        fail("Could not normalize on-screen Ctrl/Alt release events")
    text = text.replace(soft_release_anchor, soft_release_new)

    soft_cancel_anchor = """    public void onCancel() {
        // User released a finger outside any key
        mKeyboardSwitcher.onCancelInput();
    }"""
    soft_cancel_new = """    public void onCancel() {
        // User released a finger outside any key.
        InputConnection current = getCurrentInputConnection();
        if (mSoulKeysSearchActive) clearSoulKeysSearch(current, true);
        mSoulKeysSoftInputAdapter.cancel();
        syncSoulKeysModifiers();
        mSoulKeysEmacsEngine.cancel();
        mSoulKeysArgumentActive = false;
        mSoulKeysArgumentHasDigits = false;
        mSoulKeysArgumentNegative = false;
        mSoulKeysArgumentValue = 1;
        mSoulKeysQuotedInsertActive = false;
        mSoulKeysGotoLinePromptActive = false;
        mSoulKeysCanRotateYank = false;
        mSoulKeysLastYankLength = 0;
        updateSoulKeysModeLine();
        mKeyboardSwitcher.onCancelInput();
    }"""
    if text.count(soft_cancel_anchor) != 1:
        fail("Could not reset SoulKeys modifier state on input cancellation")
    text = text.replace(soft_cancel_anchor, soft_cancel_new)

    on_text_start = text.find("    public void onText(CharSequence text) {")
    on_text_end = text.find("\n    public void onCancel()", on_text_start + 1)
    if on_text_start < 0 or on_text_end < 0:
        fail("Could not locate LatinIME.onText callback")
    on_text_source = text[on_text_start:on_text_end]
    on_text_start_anchor = """        InputConnection ic = getCurrentInputConnection();
        if (ic == null)
            return;"""
    if on_text_source.count(on_text_start_anchor) != 1:
        fail("Could not locate text-backed key input lifecycle")
    on_text_source = on_text_source.replace(
        on_text_start_anchor,
        on_text_start_anchor + """
        mSoulKeysInputController.noteOtherKeyPressed();
        syncSoulKeysModifiers();
        if ((mModCtrl || mModAlt)
                && Character.codePointCount(text, 0, text.length()) == 1) {
            int primaryCode = Character.codePointAt(text, 0);
            if (handleSoulKeysEditorCommand(primaryCode)) {
                mSoulKeysInputController.consumeLatchedModifiers();
                syncSoulKeysModifiers();
                updateSoulKeysModeLine();
                mKeyboardSwitcher.onKey(primaryCode);
                mEnteredText = null;
                return;
            }
        }""",
    )
    text_key_anchor = """                handleCharacter(c, codes);
                return;"""
    if on_text_source.count(text_key_anchor) != 1:
        fail("Could not locate predictive text-backed key completion")
    on_text_source = on_text_source.replace(
        text_key_anchor,
        """                handleCharacter(c, codes);
                mSoulKeysInputController.consumeLatchedModifiers();
                syncSoulKeysModifiers();
                updateSoulKeysModeLine();
                return;""",
    )
    text_commit_anchor = "        mEnteredText = text;"
    if on_text_source.count(text_commit_anchor) != 1:
        fail("Could not locate committed text-backed key completion")
    on_text_source = on_text_source.replace(
        text_commit_anchor,
        text_commit_anchor + """
        mSoulKeysInputController.consumeLatchedModifiers();
        syncSoulKeysModifiers();
        updateSoulKeysModeLine();""",
    )
    text = text[:on_text_start] + on_text_source + text[on_text_end:]

    onkey_anchor = '    public void onKey(int primaryCode, int[] keyCodes, int x, int y) {'
    if text.count(onkey_anchor) != 1:
        fail("Could not locate LatinIME onKey method")
    text = text.replace(onkey_anchor, method + onkey_anchor)
    onkey_body_anchor = '''        mLastKeyTime = when;
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    onkey_body_new = '''        mLastKeyTime = when;
        boolean compactLanguageModeLine = "space".equals(
                android.preference.PreferenceManager.getDefaultSharedPreferences(this)
                        .getString("soulkeys_mode_line_layout", "seventh"));
        if (primaryCode == SoulKeysModes.KEYCODE_MODE_LINE
                || (primaryCode == ' ' && compactLanguageModeLine
                        && isSoulKeysLanguageControlHit(x))) {
            if (isSoulKeysLanguageControlHit(x)) {
                if (mLanguageSwitcher != null
                        && mLanguageSwitcher.getLocaleCount() > 1) {
                    toggleLanguage(false, true);
                } else {
                    Intent languages = new Intent(this, InputLanguageSelection.class);
                    languages.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(languages);
                }
            }
            updateSoulKeysModeLine();
            return;
        }
        if (isSoulKeysSoftModifier(primaryCode)) {
            updateSoulKeysModeLine();
            mKeyboardSwitcher.onKey(primaryCode);
            mEnteredText = null;
            return;
        }
        syncSoulKeysModifiers();
        boolean soulKeysCommandHandled = handleSoulKeysEditorCommand(primaryCode);
        mSoulKeysInputController.consumeLatchedModifiers();
        syncSoulKeysModifiers();
        if (soulKeysCommandHandled) {
            updateSoulKeysModeLine();
            mKeyboardSwitcher.onKey(primaryCode);
            mEnteredText = null;
            return;
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();'''
    if text.count(onkey_body_anchor) != 1:
        fail("Could not hook SoulKeys editor commands into LatinIME.onKey")
    text = text.replace(onkey_body_anchor, onkey_body_new)

    hardware_down_anchor = '''    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {'''
    if text.count(hardware_down_anchor) != 1:
        fail("Could not locate LatinIME hardware onKeyDown callback")
    text = text.replace(
        hardware_down_anchor,
        '''    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        mSoulKeysInputController.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.DOWN, SoulKeysInputController.Source.HARDWARE,
                keyCode, KeyEvent.keyCodeToString(keyCode), event.getRepeatCount(),
                normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, true), event.getEventTime()));
        syncSoulKeysModifiers();
        if (handleSoulKeysHardwareKeyDown(keyCode, event)) return true;
        switch (keyCode) {''',
    )

    hardware_up_anchor = '''    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        switch (keyCode) {'''
    if text.count(hardware_up_anchor) != 1:
        fail("Could not locate LatinIME hardware onKeyUp callback")
    text = text.replace(
        hardware_up_anchor,
        '''    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        mSoulKeysInputController.accept(new SoulKeysInputController.KeyEvent(
                SoulKeysInputController.Action.UP, SoulKeysInputController.Source.HARDWARE,
                keyCode, KeyEvent.keyCodeToString(keyCode), 0,
                normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, false), event.getEventTime()));
        syncSoulKeysModifiers();
        if (handleSoulKeysHardwareKeyUp(keyCode)) return true;
        switch (keyCode) {''',
    )

    ctrl_anchor = """        mKeyboardSwitcher.setCtrlIndicator(val);
        mModCtrl = val;
    }"""
    if text.count(ctrl_anchor) != 1:
        fail("Could not locate generated Ctrl modifier state")
    text = text.replace(ctrl_anchor, """        mKeyboardSwitcher.setCtrlIndicator(val);
        mModCtrl = val;
        if (!val) mSoulKeysInputController.clearControlLatch();
        updateSoulKeysModeLine();
    }""")

    alt_anchor = """        mKeyboardSwitcher.setAltIndicator(val);
        mModAlt = val;
    }"""
    if text.count(alt_anchor) != 1:
        fail("Could not locate generated Alt modifier state")
    text = text.replace(alt_anchor, """        mKeyboardSwitcher.setAltIndicator(val);
        mModAlt = val;
        if (!val) mSoulKeysInputController.clearMetaLatch();
        updateSoulKeysModeLine();
    }""")

    keyboard_ready_anchor = """        mKeyboardSwitcher.makeKeyboards(false);"""
    if text.count(keyboard_ready_anchor) != 1:
        fail("Could not locate generated input-view keyboard initialization")
    text = text.replace(keyboard_ready_anchor, """        mKeyboardSwitcher.makeKeyboards(false);
        syncSoulKeysModifiers();
        updateSoulKeysModeLine();""")

    expiry_anchor = "        mSoulKeysEmacsEngine.expire(sequenceNow, SoulKeysKeymap.PREFIX_TIMEOUT_MS);"
    if text.count(expiry_anchor) != 1:
        fail("Could not locate generated Readline prefix expiry")
    text = text.replace(
        expiry_anchor,
        "        if (mSoulKeysEmacsEngine.expire(sequenceNow, SoulKeysKeymap.PREFIX_TIMEOUT_MS)) {\n"
        "            updateSoulKeysModeLine();\n"
        "        }",
    )


    selection_tail = """            }
        }
    }

    /**
     * This is called when the user has clicked on the extracted text view"""
    selection_update = """            }
        }
        updateSoulKeysModeLine();
    }

    /**
     * This is called when the user has clicked on the extracted text view"""
    if text.count(selection_tail) != 1:
        fail("Could not locate the existing LatinIME selection callback")
    text = text.replace(selection_tail, selection_update)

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



def prepare_shift_behavior(java_dir: Path) -> None:
    """Apply the explicit one-shot Shift and double-tap Caps Lock state machine."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    source = ime.read_text(encoding="utf-8")

    def replace_once(old: str, new: str, description: str) -> None:
        nonlocal source
        count = source.count(old)
        if count != 1:
            fail(f"Could not locate {description} in LatinIME.java (found {count})")
        source = source.replace(old, new)

    replace_once(
        "    private ModifierKeyState mShiftKeyState = new ModifierKeyState();\n",
        "    private long mSoulKeysLastShiftTapTime;\n"
        "    private long mSoulKeysShiftPressTime;\n"
        "    private ModifierKeyState mShiftKeyState = new ModifierKeyState();\n",
        "Shift state fields",
    )

    replace_once(
        """            int oldState = getShiftState();
            boolean isShifted = mShiftKeyState.isChording();
            boolean isCapsLock = (oldState == Keyboard.SHIFT_CAPS_LOCKED || oldState == Keyboard.SHIFT_LOCKED);
            boolean isCaps = isCapsLock || getCursorCapsMode(ic, attr) != 0;
            //Log.i(TAG, "updateShiftKeyState isShifted=" + isShifted + " isCaps=" + isCaps + " isMomentary=" + mShiftKeyState.isMomentary() + " cursorCaps=" + getCursorCapsMode(ic, attr));
            int newState = Keyboard.SHIFT_OFF;
            if (isShifted) {
                newState = (mSavedShiftState == Keyboard.SHIFT_LOCKED) ? Keyboard.SHIFT_CAPS : Keyboard.SHIFT_ON;
            } else if (isCaps) {
                newState = isCapsLock ? getCapsOrShiftLockState() : Keyboard.SHIFT_CAPS;
            }""",
        """            int oldState = getShiftState();
            boolean isShifted = mShiftKeyState.isChording();
            int newState = SoulKeysShiftState.afterEditorUpdate(
                    oldState, isShifted, mSavedShiftState,
                    getCursorCapsMode(ic, attr) != 0, sKeyboardSettings.capsLock);""",
        "editor-driven Shift state update",
    )

    replace_once(
        """    private void startMultitouchShift() {
        int newState = Keyboard.SHIFT_ON;
        if (mKeyboardSwitcher.isAlphabetMode()) {
            mSavedShiftState = getShiftState();
            if (mSavedShiftState == Keyboard.SHIFT_LOCKED) newState = Keyboard.SHIFT_CAPS;
        }
        handleShiftInternal(true, newState);
    }""",
        """    private void startMultitouchShift() {
        int newState = Keyboard.SHIFT_ON;
        if (mKeyboardSwitcher.isAlphabetMode()) {
            mSavedShiftState = getShiftState();
            newState = SoulKeysShiftState.stateWhilePressed(mSavedShiftState);
        }
        handleShiftInternal(true, newState);
    }""",
        "Shift press preview state",
    )

    replace_once(
        """    private void commitMultitouchShift() {
        if (mKeyboardSwitcher.isAlphabetMode()) {
            int newState = nextShiftState(mSavedShiftState, true);
            handleShiftInternal(true, newState);
        } else {
            // do nothing, keyboard is already flipped
        }
    }""",
        """    private void commitMultitouchShift() {
        if (mKeyboardSwitcher.isAlphabetMode()) {
            int newState = getSoulKeysNextShiftTapState(mSavedShiftState);
            handleShiftInternal(true, newState);
        } else {
            // do nothing, keyboard is already flipped
        }
    }""",
        "Shift tap commit",
    )

    replace_once(
        """    private void resetMultitouchShift() {
        int newState = Keyboard.SHIFT_OFF;""",
        """    private void resetMultitouchShift() {
        mSoulKeysLastShiftTapTime = 0L;
        mSoulKeysShiftPressTime = 0L;
        int newState = Keyboard.SHIFT_OFF;""",
        "Shift chord cleanup",
    )

    old_shift_helpers = """    private static int getCapsOrShiftLockState() {
        return sKeyboardSettings.capsLock ? Keyboard.SHIFT_CAPS_LOCKED : Keyboard.SHIFT_LOCKED;
    }
    
    // Rotate through shift states by successively pressing and releasing the Shift key.
    private static int nextShiftState(int prevState, boolean allowCapsLock) {
        if (allowCapsLock) {
            if (prevState == Keyboard.SHIFT_OFF) {
                return Keyboard.SHIFT_ON;
            } else if (prevState == Keyboard.SHIFT_ON) {
                return getCapsOrShiftLockState();
            } else {
                return Keyboard.SHIFT_OFF;
            }
        } else {
            // currently unused, see toggleShift()
            if (prevState == Keyboard.SHIFT_OFF) {
                return Keyboard.SHIFT_ON;
            } else {
                return Keyboard.SHIFT_OFF;
            }
        }
    }
"""
    new_shift_helpers = """    private int getSoulKeysNextShiftTapState(int previousState) {
        long tapTime = mSoulKeysShiftPressTime > 0
                ? mSoulKeysShiftPressTime : SystemClock.uptimeMillis();
        long elapsed = tapTime - mSoulKeysLastShiftTapTime;
        boolean doubleTap = mSoulKeysLastShiftTapTime > 0
                && elapsed >= 0
                && elapsed <= android.view.ViewConfiguration.getDoubleTapTimeout();
        mSoulKeysLastShiftTapTime = tapTime;
        mSoulKeysShiftPressTime = 0L;
        return SoulKeysShiftState.nextTapState(
                previousState, sKeyboardSettings.capsLock, doubleTap);
    }
"""
    replace_once(old_shift_helpers, new_shift_helpers, "legacy Shift state cycle")

    replace_once(
        "                switcher.setShiftState(nextShiftState(getShiftState(), true));",
        "                switcher.setShiftState(getSoulKeysNextShiftTapState(getShiftState()));",
        "single-touch Shift tap handling",
    )

    replace_once(
        "        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);",
        """        mSoulKeysLastShiftTapTime = 0L;
        mSoulKeysShiftPressTime = 0L;
        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);""",
        "Shift double-tap lifecycle reset",
    )

    replace_once(
        """    public void onPress(int primaryCode) {
        InputConnection ic = getCurrentInputConnection();""",
        """    public void onPress(int primaryCode) {
        if (primaryCode == Keyboard.KEYCODE_SHIFT) {
            mSoulKeysShiftPressTime = SystemClock.uptimeMillis();
        } else {
            mSoulKeysLastShiftTapTime = 0L;
            mSoulKeysShiftPressTime = 0L;
        }
        InputConnection ic = getCurrentInputConnection();""",
        "Shift tap timing",
    )

    mode_line_press_anchor = "    public void onPress(int primaryCode) {\n"
    if source.count(mode_line_press_anchor) != 1:
        fail("Could not locate final LatinIME.onPress for mode-line display key")
    source = source.replace(
        mode_line_press_anchor,
        mode_line_press_anchor
        + "        if (primaryCode == SoulKeysModes.KEYCODE_MODE_LINE) return;\n",
    )

    ime.write_text(source, encoding="utf-8")


def prepare_keyboard_view(java_dir: Path) -> None:
    # Repeat timing is configurable and is loaded when each pointer tracker is created.
    tracker = java_dir / "org/pocketworkstation/pckeyboard/PointerTracker.java"
    tracker_text = tracker.read_text(encoding="utf-8")
    tracker_import = "import android.content.res.Resources;\n"
    if tracker_text.count(tracker_import) != 1:
        fail("Could not locate PointerTracker resource imports")
    tracker_text = tracker_text.replace(
        tracker_import,
        "import android.content.Context;\n"
        "import android.content.SharedPreferences;\n"
        "import android.preference.PreferenceManager;\n"
        + tracker_import,
    )
    tracker_signature = "Resources res, boolean slideKeyHack)"
    if tracker_text.count(tracker_signature) != 1:
        fail("Could not locate PointerTracker constructor signature")
    tracker_text = tracker_text.replace(
        tracker_signature,
        "Resources res, boolean slideKeyHack, Context context)",
    )
    tracker_delay = "mDelayBeforeKeyRepeatStart = res.getInteger(R.integer.config_delay_before_key_repeat_start);"
    if tracker_text.count(tracker_delay) != 1:
        fail("Could not locate the initial repeat delay assignment")
    tracker_text = tracker_text.replace(
        tracker_delay,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mDelayBeforeKeyRepeatStart = Math.max(200, Math.min(800,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_start_delay\",\n"
        "                        res.getInteger(R.integer.config_delay_before_key_repeat_start))));",
    )
    cancel_anchor = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
    }"""
    cancel_replacement = """    public void onCancelEvent(int x, int y, long eventTime) {
        if (DEBUG)
            debugLog("onCancelEvt:", x, y);
        mHandler.cancelKeyTimers();
        mHandler.cancelPopupPreview();
        showKeyPreviewAndUpdateKey(NOT_A_KEY);
        mIsInSlidingKeyInput = false;
        int keyIndex = mKeyState.getKeyIndex();
        if (isValidKeyIndex(keyIndex))
           mProxy.invalidateKey(mKeys[keyIndex]);
        if (mListener != null) mListener.onCancel();
    }"""
    if tracker_text.count(cancel_anchor) != 1:
        fail("Could not locate PointerTracker cancellation callback")
    tracker_text = tracker_text.replace(cancel_anchor, cancel_replacement)
    tracker.write_text(tracker_text, encoding="utf-8")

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

    repeat_interval_anchor = "mKeyRepeatInterval = res.getInteger(R.integer.config_key_repeat_interval);"
    if base_text.count(repeat_interval_anchor) != 1:
        fail("Could not locate the repeat interval assignment")
    base_text = base_text.replace(
        repeat_interval_anchor,
        "SharedPreferences repeatPreferences = PreferenceManager.getDefaultSharedPreferences(context);\n"
        "        mKeyRepeatInterval = Math.max(25, Math.min(120,\n"
        "                repeatPreferences.getInt(\"soulkeys_repeat_interval\",\n"
        "                        res.getInteger(R.integer.config_key_repeat_interval))));",
    )

    tracker_call = "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack());"
    if base_text.count(tracker_call) != 1:
        fail("Could not locate PointerTracker construction")
    base_text = base_text.replace(
        tracker_call,
        "new PointerTracker(i, mHandler, mKeyDetector, this, getResources(), enableSlideKeyHack(), getContext());",
    )

    hint_padding_anchor = "        final Rect padding = mPadding;\n"
    if base_text.count(hint_padding_anchor) != 1:
        fail("Could not locate the key-hint drawing padding")
    base_text = base_text.replace(
        hint_padding_anchor,
        hint_padding_anchor
        + "        // Read hint controls once per keyboard redraw.\n"
        + "        final SharedPreferences soulHintPrefs = PreferenceManager.getDefaultSharedPreferences(getContext());\n"
        + "        final float soulHintDensity = getResources().getDisplayMetrics().density;\n"
        + "        final float soulHintScale = Math.max(0.60f, Math.min(1.40f, soulHintPrefs.getInt(\"soulkeys_hint_scale\", 100) / 100.0f));\n"
        + "        final int soulHintOpacity = Math.max(10, Math.min(100, soulHintPrefs.getInt(\"soulkeys_hint_opacity\", 75)));\n"
        + "        final int soulHintOffsetX = Math.max(-12, Math.min(12, soulHintPrefs.getInt(\"soulkeys_hint_offset_x\", 0)));\n"
        + "        final int soulHintOffsetY = Math.max(-12, Math.min(12, soulHintPrefs.getInt(\"soulkeys_hint_offset_y\", 0)));\n"
        + "        final int hintEdgeInset = Math.round((10.0f + soulHintOffsetX) * soulHintDensity);\n",
    )

    hint_position_anchor = "int x = key.width - padding.right;"
    if base_text.count(hint_position_anchor) != 2:
        fail("Expected exactly two upper-right hint-label positions")
    base_text = base_text.replace(
        hint_position_anchor,
        "int x = key.width - padding.right - hintEdgeInset;",
    )

    hint_baseline_replacements = (
        ("int baseline = padding.top + hintLabelHeight * 12/10;",
         "int baseline = padding.top + hintLabelHeight * 12/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
        ("int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10;",
         "int baseline = padding.top + hintLabelHeight * (hint.equals(\"\") ? 12 : 26)/10 + Math.round(soulHintOffsetY * soulHintDensity);"),
    )
    for old_baseline, new_baseline in hint_baseline_replacements:
        if base_text.count(old_baseline) != 1:
            fail("Could not locate both shift-hint baseline positions")
        base_text = base_text.replace(old_baseline, new_baseline)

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
        + "        final float soulPressIntensity = Math.max(50, Math.min(150, soulPrefs.getInt(\"soulkeys_press_intensity\", 100))) / 100.0f;\n"
        + "        final String soulTheme = soulPrefs.getString(\"soulkeys_theme\", \"phosphor\");\n"
        + "        canvas.drawColor(SoulKeysTheme.keyboardBackground(soulTheme));\n"
        + "        final int soulTextColor = SoulKeysTheme.text(soulTheme, mKeyTextColor);\n"
        + "        final int soulHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);\n"
        + "        final int soulAccentColor = SoulKeysTheme.accent(soulTheme);\n"
        + "        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n"
        + "        paintHint.setColor(soulHintColor);\n"
        + "        paintHint.setAlpha(Math.round(soulHintOpacity * 2.55f));\n"
        + "        String soulHintFont = soulHintPrefs.getString(\"soulkeys_hint_font\", \"system\");\n"
        + "        String soulHintFamily = \"monospace\".equals(soulHintFont) ? \"monospace\" : (\"serif\".equals(soulHintFont) ? \"serif\" : \"sans-serif\");\n"
        + "        paintHint.setTypeface(Typeface.create(soulHintFamily, Typeface.NORMAL));\n"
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
                    : ("soft".equals(soulPressAnimation) ? 0.032f : 0.055f)))))) * soulPressIntensity;
            if (!"off".equals(soulPressAnimation)) {
                float pressProgress = Math.max(0.0f,
                        Math.min(soulPressLimit, soulPressRaw));
                float pressScaleX = 1.0f - pressProgress * soulPressStrength;
                float pressScaleY = pressScaleX;
                if ("squish".equals(soulPressAnimation)) {
                    pressScaleX = 1.0f + 0.025f * pressProgress * soulPressIntensity;
                    pressScaleY = 1.0f - 0.09f * pressProgress * soulPressIntensity;
                } else if ("tilt".equals(soulPressAnimation)) {
                    float direction = key.x + key.width * 0.5f
                            < mKeyboard.getMinWidth() * 0.5f ? 1.0f : -1.0f;
                    canvas.rotate(direction * 1.35f * pressProgress * soulPressIntensity,
                            key.width * 0.5f, key.height * 0.5f);
                    pressScaleX = 1.0f - 0.02f * pressProgress * soulPressIntensity;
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
            int soulKeyRestColor;
            if (soulKeyChecked) {
                soulKeyRestColor = SoulKeysTheme.pressedBackground(soulTheme);
            } else {
                int soulKeyBaseFillColor = SoulKeysTheme.background(soulTheme);
                if ("accent".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = soulAccentColor;
                } else if ("function".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = SoulKeysTheme.functionBackground(soulTheme);
                } else if ("custom".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = soulConfiguredKeyFillColor;
                }
                if (soulKeyFunction && !"function".equals(soulKeyFillMode)) {
                    soulKeyBaseFillColor = blendSoulMotionColor(
                            soulKeyBaseFillColor,
                            SoulKeysTheme.functionBackground(soulTheme), soulFunctionKeyTint);
                }
                soulKeyRestColor = soulKeyBaseFillColor;
            }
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
                            ? (0.8f + glowPass * 1.7f) * soulPressIntensity * soulDensity
                            : ("pulse".equals(soulPressAnimation)
                                    ? (1.0f - Math.min(1.0f, soulPressVisual)) * 2.5f * soulPressIntensity * soulDensity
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
                            soulKeyDrawRadius + soulDensity + spread,
                            soulKeyDrawRadius + soulDensity + spread, soulKeyPulsePaint);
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
         "int hintTextSize = (int)(mKeyTextSize * 0.6 * mLabelScale * soulLabelScale * soulHintScale);", 2),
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
                long hideDelay = Math.max(0L, Math.min(300L,
                        previewPrefs.getInt("soulkeys_preview_hide_delay", 0)));
                long maximumVisible = Math.max(200L, Math.min(2000L,
                        previewPrefs.getInt("soulkeys_preview_max_duration", 900)));
                boolean holdVisibleWhilePressed =
                        previewPrefs.getBoolean("soulkeys_preview_hold_visible", true);
                long maximumRemaining = holdVisibleWhilePressed
                        ? maximumVisible : Math.max(0L, maximumVisible - elapsed);
                removeMessages(MSG_DISMISS_PREVIEW);
                sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW),
                        Math.min(Math.max(delay + hideDelay, remaining), maximumRemaining));
            }
        }

        public void scheduleMaximumPreviewDismiss(long delay) {
            removeMessages(MSG_DISMISS_PREVIEW);
            sendMessageDelayed(obtainMessage(MSG_DISMISS_PREVIEW), Math.max(0L, delay));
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
        // Optional short text labels can be previewed; modifier and icon keys stay excluded.
        boolean allowSpecialPreview =
                soulPreviewPrefs.getBoolean("soulkeys_preview_special_keys", false);
        boolean validPreviewLabel = key.label != null && key.label.length() > 0
                && key.label.length() <= (allowSpecialPreview ? 8 : 1)
                && !key.label.toString().trim().isEmpty();
        boolean invalidPreviewCharacter = false;
        if (validPreviewLabel) {
            for (int i = 0; i < key.label.length(); i++) {
                if (Character.isISOControl(key.label.charAt(i))) invalidPreviewCharacter = true;
            }
        }
        if (key.modifier || key.icon != null || key.codes == null
                || key.codes.length == 0 || (!allowSpecialPreview && key.codes[0] <= 0)
                || !validPreviewLabel || invalidPreviewCharacter
                || (!allowSpecialPreview && key.label.length() != 1)) {
            resetSoulPreviewAnimation();
            mPreviewPopup.dismiss();
            mPreviewText.setVisibility(INVISIBLE);
            return;
        }
        if (!mPreviewPopup.isShowing()) {
            mSoulKeysPreviewShownAt = SystemClock.uptimeMillis();
        }
        //Log.i(TAG, "showKey() for " + this);"""
    if base_text.count(preview_key_anchor) != 1:
        fail("Could not locate the upstream showKey preview method in LatinKeyboardBaseView")
    base_text = base_text.replace(preview_key_anchor, preview_key_replacement)
    preview_style_anchor = "        mPreviewText.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),"
    if base_text.count(preview_style_anchor) != 1:
        fail("Could not locate the preview measurement point")
    preview_style = """        String soulPreviewFont = soulPreviewPrefs.getString("soulkeys_preview_font", "system");
        String soulPreviewFamily = "monospace".equals(soulPreviewFont) ? "monospace"
                : ("serif".equals(soulPreviewFont) ? "serif" : "sans-serif");
        String soulPreviewWeight = soulPreviewPrefs.getString("soulkeys_preview_weight", "medium");
        int soulPreviewTypefaceStyle = "regular".equals(soulPreviewWeight)
                ? Typeface.NORMAL : Typeface.BOLD;
        mPreviewText.setTypeface(Typeface.create(soulPreviewFamily, soulPreviewTypefaceStyle));
        int soulPreviewTextSize = Math.max(20, Math.min(34,
                soulPreviewPrefs.getInt("soulkeys_preview_size", 26)));
        if (key.label.length() > 1) {
            soulPreviewTextSize = Math.max(12,
                    soulPreviewTextSize - (key.label.length() - 1) * 2);
        }
        mPreviewText.setTextSize(TypedValue.COMPLEX_UNIT_SP, soulPreviewTextSize);
        String soulPreviewTextColor = soulPreviewPrefs.getString("soulkeys_preview_text_color", "accent");
        String soulPreviewTheme = soulPreviewPrefs.getString("soulkeys_theme", "phosphor");
        int soulPreviewForeground = "key".equals(soulPreviewTextColor)
                ? SoulKeysTheme.text(soulPreviewTheme, mKeyTextColor)
                : SoulKeysTheme.accent(soulPreviewTheme);
        if ("custom".equals(soulPreviewTextColor)) {
            try {
                soulPreviewForeground = Color.parseColor(
                        soulPreviewPrefs.getString("soulkeys_preview_custom_text_color", "#B8E49B"));
            } catch (IllegalArgumentException ignored) { }
        }
        int soulPreviewOpacity = Math.max(20, Math.min(100,
                soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
        soulPreviewForeground = Color.argb(Math.round(soulPreviewOpacity * 2.55f),
                Color.red(soulPreviewForeground), Color.green(soulPreviewForeground),
                Color.blue(soulPreviewForeground));
        mPreviewText.setTextColor(soulPreviewForeground);
        float soulPreviewDensity = getResources().getDisplayMetrics().density;
        int soulPreviewPadding = Math.max(0, Math.min(16,
                soulPreviewPrefs.getInt("soulkeys_preview_padding", 5)));
        int soulPreviewPaddingPx = Math.round(soulPreviewPadding * soulPreviewDensity);
        mPreviewText.setPadding(soulPreviewPaddingPx, soulPreviewPaddingPx,
                soulPreviewPaddingPx, soulPreviewPaddingPx);
        String soulPreviewBackground = soulPreviewPrefs.getString("soulkeys_preview_background", "none");
        int soulPreviewShadow = Math.max(0, Math.min(12,
                soulPreviewPrefs.getInt("soulkeys_preview_shadow", 0)));
        if ("none".equals(soulPreviewBackground)) {
            if (soulPreviewShadow > 0) {
                android.graphics.drawable.GradientDrawable transparentSurface =
                        new android.graphics.drawable.GradientDrawable();
                transparentSurface.setColor(Color.TRANSPARENT);
                mPreviewText.setBackgroundDrawable(transparentSurface);
            } else {
                mPreviewText.setBackgroundDrawable(null);
            }
        } else {
            String soulPreviewBackgroundColor = soulPreviewPrefs.getString(
                    "soulkeys_preview_background_color", "surface");
            int soulPreviewFill = "accent".equals(soulPreviewBackgroundColor)
                    ? SoulKeysTheme.accent(soulPreviewTheme)
                    : ("key".equals(soulPreviewBackgroundColor)
                        ? SoulKeysTheme.pressedBackground(soulPreviewTheme)
                        : SoulKeysTheme.background(soulPreviewTheme));
            int soulPreviewBackgroundOpacity = Math.max(20, Math.min(100,
                    soulPreviewPrefs.getInt("soulkeys_preview_opacity", 100)));
            if ("translucent".equals(soulPreviewBackground)) {
                soulPreviewBackgroundOpacity = Math.min(soulPreviewBackgroundOpacity, 65);
            }
            soulPreviewFill = Color.argb(Math.round(soulPreviewBackgroundOpacity * 2.55f),
                    Color.red(soulPreviewFill), Color.green(soulPreviewFill),
                    Color.blue(soulPreviewFill));
            android.graphics.drawable.GradientDrawable soulPreviewSurface =
                    new android.graphics.drawable.GradientDrawable();
            soulPreviewSurface.setColor(soulPreviewFill);
            String soulPreviewShape = soulPreviewPrefs.getString("soulkeys_preview_shape", "rounded");
            float soulPreviewRadius = Math.max(0, Math.min(24,
                    soulPreviewPrefs.getInt("soulkeys_preview_radius", 8))) * soulPreviewDensity;
            if ("pill".equals(soulPreviewShape)) soulPreviewRadius = 36 * soulPreviewDensity;
            else if ("square".equals(soulPreviewShape)) soulPreviewRadius = 0;
            else if ("keycap".equals(soulPreviewShape)) soulPreviewRadius = 5 * soulPreviewDensity;
            soulPreviewSurface.setCornerRadius(soulPreviewRadius);
            int soulPreviewBorder = Math.max(0, Math.min(3,
                    soulPreviewPrefs.getInt("soulkeys_preview_border_width", 0)));
            if (soulPreviewBorder > 0) {
                soulPreviewSurface.setStroke(Math.max(1,
                        Math.round(soulPreviewBorder * soulPreviewDensity)),
                        SoulKeysTheme.accent(soulPreviewTheme));
            }
            mPreviewText.setBackgroundDrawable(soulPreviewSurface);
        }
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            mPreviewText.setElevation(soulPreviewShadow * soulPreviewDensity);
        }
        """ + preview_style_anchor
    base_text = base_text.replace(preview_style_anchor, preview_style)

    old_background = """        // Set the preview background state.
        // Retrieve and cache the popup keyboard if any.
        boolean hasPopup = (getLongPressKeyboard(key) != null);
        // Set background manually, the StateListDrawable doesn't work.
        mPreviewText.setBackgroundDrawable(getResources().getDrawable(hasPopup ? R.drawable.keyboard_key_feedback_more_background : R.drawable.keyboard_key_feedback_background));"""
    new_background = """        // The appearance is already supplied by the independent SoulKeys preview preferences."""
    if base_text.count(old_background) != 1:
        fail("LatinKeyboardBaseView preview-background anchor changed upstream")
    base_text = base_text.replace(old_background, new_background)

    popup_dimensions_anchor = """        int popupWidth = Math.max(mPreviewText.getMeasuredWidth(), key.width
                + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        final int popupHeight = mPreviewHeight;"""
    popup_dimensions_replacement = """        int popupWidth = Math.max(mPreviewText.getMeasuredWidth(), key.width
                + mPreviewText.getPaddingLeft() + mPreviewText.getPaddingRight());
        int fixedPreviewWidth = Math.max(0, Math.min(96,
                soulPreviewPrefs.getInt("soulkeys_preview_width", 0)));
        if (fixedPreviewWidth > 0) {
            popupWidth = Math.max(popupWidth,
                    Math.round(fixedPreviewWidth * soulPreviewDensity));
        }
        final int popupHeight = Math.round(Math.max(32, Math.min(72,
                soulPreviewPrefs.getInt("soulkeys_preview_height", 44)))
                * soulPreviewDensity);"""
    if base_text.count(popup_dimensions_anchor) != 1:
        fail("Could not locate popup width and height calculation")
    base_text = base_text.replace(popup_dimensions_anchor, popup_dimensions_replacement)

    popup_position_anchor = """        int popupPreviewX = key.x - (popupWidth - key.width) / 2;
        int popupPreviewY = key.y - popupHeight + mPreviewOffset;"""
    popup_position_replacement = """        int popupPreviewX;
        int popupPreviewY;
        if ("centered".equals(soulPreviewPrefs.getString("soulkeys_preview_position", "above_key"))) {
            popupPreviewX = (getWidth() - popupWidth) / 2;
            popupPreviewY = -popupHeight + mPreviewOffset;
        } else {
            popupPreviewX = key.x - (popupWidth - key.width) / 2;
            popupPreviewY = key.y - popupHeight + mPreviewOffset;
        }"""
    if base_text.count(popup_position_anchor) != 1:
        fail("Could not locate popup position calculation")
    base_text = base_text.replace(popup_position_anchor, popup_position_replacement)

    popup_offset_anchor = """        popupPreviewX += mOffsetInWindow[0];
        popupPreviewY += mOffsetInWindow[1];"""
    popup_offset_replacement = """        popupPreviewX += mOffsetInWindow[0]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_x", 0))) * soulPreviewDensity);
        popupPreviewY += mOffsetInWindow[1]
                + Math.round(Math.max(-48, Math.min(48,
                        soulPreviewPrefs.getInt("soulkeys_preview_offset_y", 0))) * soulPreviewDensity);
        int displayWidth = getResources().getDisplayMetrics().widthPixels;
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, displayWidth - popupWidth)));"""
    if base_text.count(popup_offset_anchor) != 1:
        fail("Could not locate popup window offset calculation")
    base_text = base_text.replace(popup_offset_anchor, popup_offset_replacement)

    popup_fallback_anchor = """        if (popupPreviewY + mWindowY < 0) {
            // If the key you're pressing is on the left side of the keyboard, show the popup on
            // the right, offset by enough to see at least one key to the left/right.
            if (key.x + key.width <= getWidth() / 2) {
                popupPreviewX += (int) (key.width * 2.5);
            } else {
                popupPreviewX -= (int) (key.width * 2.5);
            }
            popupPreviewY += popupHeight;
        }

        if (mPreviewPopup.isShowing()) {"""
    if base_text.count(popup_fallback_anchor) != 1:
        fail("Could not locate popup fallback for final screen-edge clamping")
    popup_fallback_replacement = popup_fallback_anchor.replace(
        "        if (mPreviewPopup.isShowing()) {",
        """        // Clamp after fallback placement so the final popup never crosses screen edges.
        popupPreviewX = Math.max(0, Math.min(popupPreviewX,
                Math.max(0, getWidth() - popupWidth)));
        int displayHeight = getResources().getDisplayMetrics().heightPixels;
        popupPreviewY = Math.max(-mWindowY, Math.min(popupPreviewY,
                displayHeight - popupHeight - mWindowY));

        if (mPreviewPopup.isShowing()) {""",
    )
    base_text = base_text.replace(popup_fallback_anchor, popup_fallback_replacement)

    # Animate the preview glyph itself so all six popup styles behave consistently.
    # The motion helpers own popup entry, label handoff and delayed exit animation.
    base_view.write_text(base_text, encoding="utf-8")



def prepare_ime_navigation_bar(java_dir: Path) -> None:
    """Hide the system IME caption bar without drawing replacement navigation controls."""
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

    input_view_anchor = """    @Override
    public View onCreateInputView() {"""
    input_view_code = """    private void hideSoulKeysImeNavigationBar() {
        if (Build.VERSION.SDK_INT < 30) {
            return;
        }
        final android.app.Dialog imeDialog = getWindow();
        final Window imeWindow = imeDialog != null ? imeDialog.getWindow() : null;
        if (imeWindow == null) {
            return;
        }
        final View imeDecor = imeWindow.getDecorView();
        // Keep the legacy immersive request as an OEM compatibility fallback.
        final int navigationFlags = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        imeDecor.setSystemUiVisibility(navigationFlags);

        final WindowInsetsController controller = imeWindow.getInsetsController();
        if (controller != null) {
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsets.Type.navigationBars()
                    | WindowInsets.Type.captionBar());
        }
        // Apply again after attachment because the IME decor may receive its insets later.
        imeDecor.post(() -> {
            imeDecor.setSystemUiVisibility(navigationFlags);
            final WindowInsetsController retryController = imeWindow.getInsetsController();
            if (retryController != null) {
                retryController.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                retryController.hide(WindowInsets.Type.navigationBars()
                        | WindowInsets.Type.captionBar());
            }
        });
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

    start_input_anchor = "    public void onStartInputView(EditorInfo attribute, boolean restarting) {\n"
    if text.count(start_input_anchor) != 1:
        fail("Could not locate LatinIME.onStartInputView")
    text = text.replace(
        start_input_anchor,
        start_input_anchor + "        hideSoulKeysImeNavigationBar();\n",
    )

    ime.write_text(text, encoding="utf-8")



def prepare_keyboard_appearance(java_dir: Path) -> None:
    """Apply the independent keycap, primary-label and hint preferences to the renderer."""
    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")

    def replace_once(old: str, new: str, description: str) -> None:
        nonlocal source
        count = source.count(old)
        if count != 1:
            fail(f"Could not locate {description} in the generated keyboard renderer (found {count})")
        source = source.replace(old, new)

    replace_once(
        '        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);\n',
        '''        final int soulCursorColor = SoulKeysTheme.cursor(soulTheme, mKeyCursorColor);
        final String soulKeyShape = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_shape");
        final String soulKeyFillMode = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_fill");
        final String soulKeyFillCustomColor = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_fill_custom_color");
        int soulConfiguredKeyFillColor = SoulKeysTheme.background(soulTheme);
        if ("custom".equals(soulKeyFillMode)) {
            try {
                soulConfiguredKeyFillColor = Color.parseColor(soulKeyFillCustomColor);
            } catch (IllegalArgumentException ignored) { }
        }
        final int soulKeyShadow = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_shadow");
        final String soulKeyLabelWeight = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_weight");
        final String soulKeyLabelColorMode = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_color");
        final int soulKeyLabelOpacity = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_label_opacity");
        final int soulKeyLabelOffsetY = SoulKeysKeyboardSettings.integer(soulPrefs, "soulkeys_key_label_offset_y");
        final String soulKeyLabelAlignment = SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_alignment");
        int soulConfiguredLabelColor = soulTextColor;
        if ("accent".equals(soulKeyLabelColorMode)) soulConfiguredLabelColor = soulAccentColor;
        else if ("muted".equals(soulKeyLabelColorMode)) soulConfiguredLabelColor = soulHintColor;
        else if ("custom".equals(soulKeyLabelColorMode)) {
            try {
                soulConfiguredLabelColor = Color.parseColor(
                        SoulKeysKeyboardSettings.string(soulPrefs, "soulkeys_key_label_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
        final String soulHintWeight = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_weight");
        final String soulHintColorMode = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_color");
        final String soulHintAlignment = SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_alignment");
        int soulConfiguredHintColor = soulHintColor;
        if ("accent".equals(soulHintColorMode)) soulConfiguredHintColor = soulAccentColor;
        else if ("muted".equals(soulHintColorMode)) soulConfiguredHintColor = SoulKeysTheme.hint(soulTheme, mKeyHintColor);
        else if ("custom".equals(soulHintColorMode)) {
            try {
                soulConfiguredHintColor = Color.parseColor(
                        SoulKeysKeyboardSettings.string(soulHintPrefs, "soulkeys_hint_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
''',
        "keyboard appearance preference values",
    )

    replace_once(
        "        paintHint.setColor(soulHintColor);",
        "        paintHint.setColor(soulConfiguredHintColor);",
        "hint text color",
    )
    replace_once(
        "        paintHint.setTypeface(Typeface.create(soulHintFamily, Typeface.NORMAL));",
        '''        int soulHintTypefaceStyle = "bold".equals(soulHintWeight) ? Typeface.BOLD : Typeface.NORMAL;
        if ("medium".equals(soulHintWeight) && !"system".equals(soulHintFont)) {
            soulHintTypefaceStyle = Typeface.BOLD;
        }
        Typeface soulHintTypeface = Typeface.create(soulHintFamily, soulHintTypefaceStyle);
        if ("medium".equals(soulHintWeight) && "system".equals(soulHintFont)) {
            soulHintTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        paintHint.setTypeface(soulHintTypeface);
        paintHint.setTextAlign("left".equals(soulHintAlignment) ? Paint.Align.LEFT : Paint.Align.RIGHT);''',
        "hint font weight and alignment",
    )

    replace_once(
        "            paint.setColor(key.isCursor ? soulCursorColor : soulTextColor);",
        '''            paint.setColor(key.isCursor ? soulCursorColor : soulConfiguredLabelColor);
            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);''',
        "primary label color and opacity",
    )

    replace_once(
        '''                paint.setFakeBoldText(key.isCursor);
''',
        '''                int soulLabelTypefaceStyle = "bold".equals(soulKeyLabelWeight)
                        ? Typeface.BOLD : Typeface.NORMAL;
                if ("medium".equals(soulKeyLabelWeight) && !"system".equals(soulKeyFont)) {
                    soulLabelTypefaceStyle = Typeface.BOLD;
                }
                Typeface soulLabelTypeface = Typeface.create(
                        paint.getTypeface(), soulLabelTypefaceStyle);
                if ("medium".equals(soulKeyLabelWeight) && "system".equals(soulKeyFont)) {
                    soulLabelTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
                }
                paint.setTypeface(soulLabelTypeface);
                paint.setFakeBoldText(key.isCursor);
''',
        "primary label font weight",
    )

    replace_once(
        "final int centerX = (key.width + padding.left - padding.right) / 2;",
        '''final int centerX = "left".equals(soulKeyLabelAlignment) ? padding.left
                        : ("right".equals(soulKeyLabelAlignment) ? key.width - padding.right
                                : (key.width + padding.left - padding.right) / 2);
                paint.setTextAlign("left".equals(soulKeyLabelAlignment) ? Paint.Align.LEFT
                        : ("right".equals(soulKeyLabelAlignment) ? Paint.Align.RIGHT : Paint.Align.CENTER));''',
        "primary label alignment",
    )
    replace_once(
        "final float baseline = centerY\n                        + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR;",
        "final float baseline = centerY + labelHeight * KEY_LABEL_VERTICAL_ADJUSTMENT_FACTOR\n"
        "                        + Math.round(soulKeyLabelOffsetY * soulDensity);",
        "primary label vertical offset",
    )

    hint_x_anchor = "int x = key.width - padding.right - hintEdgeInset;"
    if source.count(hint_x_anchor) != 2:
        fail("Expected exactly two generated hint-label positions")
    source = source.replace(
        hint_x_anchor,
        '''int x = "left".equals(soulHintAlignment)
                            ? padding.left + hintEdgeInset : key.width - padding.right - hintEdgeInset;''',
    )

    replace_once(
        "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);",
        "        final Paint soulKeyBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);\n"
        "        final Paint soulKeyShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);",
        "key shadow paint",
    )

    replace_once(
        '''            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));''',
        '''            keyContentBounds.set(keyCapInset, keyCapInset,
                    Math.max(keyCapInset, key.width - keyCapInset),
                    Math.max(keyCapInset, key.height - keyCapInset));
            float soulKeyDrawRadius = "square".equals(soulKeyShape) ? 0.0f
                    : ("pill".equals(soulKeyShape)
                            ? Math.min(keyContentBounds.width(), keyContentBounds.height()) * 0.5f
                            : keyCapRadius);''',
        "keycap shape calculation",
    )

    replace_once(
        "            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);",
        '''            if (soulKeyShadow > 0) {
                RectF soulShadowBounds = new RectF(keyContentBounds);
                float soulShadowOffset = soulKeyShadow * soulDensity * 0.35f;
                soulShadowBounds.offset(0.0f, soulShadowOffset);
                soulKeyShadowPaint.setColor(Color.argb(72, 0, 0, 0));
                canvas.drawRoundRect(soulShadowBounds, soulKeyDrawRadius,
                        soulKeyDrawRadius, soulKeyShadowPaint);
            }
            soulKeyBackgroundPaint.setColor(soulKeyBackgroundColor);''',
        "keycap shadow drawing",
    )
    replace_once(
        "canvas.drawRoundRect(keyContentBounds, keyCapRadius, keyCapRadius,",
        "canvas.drawRoundRect(keyContentBounds, soulKeyDrawRadius, soulKeyDrawRadius,",
        "keycap fill radius",
    )
    replace_once(
        "Math.max(0.0f, keyCapRadius - borderInset),\n                        Math.max(0.0f, keyCapRadius - borderInset), soulKeyBorderPaint);",
        "Math.max(0.0f, soulKeyDrawRadius - borderInset),\n                        Math.max(0.0f, soulKeyDrawRadius - borderInset), soulKeyBorderPaint);",
        "keycap border radius",
    )
    replace_once(
        "keyContentClip.addRoundRect(keyContentBounds, keyCapRadius,\n                    keyCapRadius, Path.Direction.CW);",
        "keyContentClip.addRoundRect(keyContentBounds, soulKeyDrawRadius,\n"
        "                    soulKeyDrawRadius, Path.Direction.CW);",
        "keycap clip radius",
    )

    path.write_text(source, encoding="utf-8")


def prepare_mode_line_renderer(java_dir: Path) -> None:
    """Draw the SoulKeys terminal mark and compact editor status as a real mode line."""
    keyboard_path = java_dir / "org/pocketworkstation/pckeyboard/Keyboard.java"
    keyboard_source = keyboard_path.read_text(encoding="utf-8")
    key_class_anchor = "    public static class Key {"
    if keyboard_source.count(key_class_anchor) != 1:
        fail("Could not locate Keyboard.Key for mode-line engine metadata")
    keyboard_source = keyboard_source.replace(
        key_class_anchor,
        key_class_anchor + "\n"
        + "        public String soulKeysModeLineEngine;\n"
        + "        public String soulKeysModeLinePosition;\n"
        + "        public String soulKeysModeLineSuggestions;\n"
        + "        public String soulKeysModeLineLanguage;\n"
        + "        public int soulKeysModeLineLanguageCount;\n",
    )
    keyboard_path.write_text(keyboard_source, encoding="utf-8")

    path = java_dir / "org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
    source = path.read_text(encoding="utf-8")

    draw_anchor = "    private void onBufferDraw(Canvas canvas) {"
    if source.count(draw_anchor) != 1:
        fail("Could not locate the keyboard renderer for the mode-line surface")

    helper = r'''
    private String fitSoulKeysModeLineText(String value, Paint paint, float maximumWidth) {
        if (value == null || value.length() == 0 || maximumWidth <= 0.0f) return "";
        if (paint.measureText(value) <= maximumWidth) return value;
        int end = value.length();
        while (end > 0) {
            int points = value.codePointCount(0, end);
            if (points <= 1) return "";
            end = value.offsetByCodePoints(0, points - 1);
            String candidate = value.substring(0, end) + "\u2026";
            if (paint.measureText(candidate) <= maximumWidth) return candidate;
        }
        return "";
    }

    private void drawSoulKeysModeLine(
            Canvas canvas, Key key, int paddingLeft, int paddingTop,
            int accentColor, int hintColor, float density, String theme,
            boolean compact) {
        final float unit = Math.max(1.0f, density);
        final float insetX = 2.0f * unit;
        final float insetY = compact ? 4.0f * unit : 2.0f * unit;
        final float radius = 6.0f * unit;
        final float centerY = key.height * 0.5f;
        canvas.save();
        canvas.translate(key.x + paddingLeft, key.y + paddingTop);

        RectF panel = new RectF(insetX, insetY,
                Math.max(insetX, key.width - insetX),
                Math.max(insetY, key.height - insetY));
        Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        panelPaint.setColor(compact && key.pressed
                ? SoulKeysTheme.pressedBackground(theme)
                : SoulKeysTheme.functionBackground(theme));
        canvas.drawRoundRect(panel, radius, radius, panelPaint);

        Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(Math.max(1.0f, 0.55f * unit));
        edgePaint.setColor(Color.argb(115, Color.red(accentColor),
                Color.green(accentColor), Color.blue(accentColor)));
        canvas.drawRoundRect(panel, radius, radius, edgePaint);

        final float globeCenterX = panel.left + 10.0f * unit;
        final float globeRadius = 5.6f * unit;
        Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        globePaint.setStyle(Paint.Style.STROKE);
        globePaint.setStrokeWidth(Math.max(1.0f, 1.0f * unit));
        globePaint.setColor(accentColor);
        globePaint.setAlpha(key.soulKeysModeLineLanguageCount > 1 ? 245 : 175);
        canvas.drawCircle(globeCenterX, centerY, globeRadius, globePaint);
        RectF longitude = new RectF(globeCenterX - globeRadius * 0.48f,
                centerY - globeRadius, globeCenterX + globeRadius * 0.48f,
                centerY + globeRadius);
        canvas.drawOval(longitude, globePaint);
        canvas.drawLine(globeCenterX - globeRadius * 0.92f, centerY,
                globeCenterX + globeRadius * 0.92f, centerY, globePaint);
        RectF latitude = new RectF(globeCenterX - globeRadius,
                centerY - globeRadius * 0.38f, globeCenterX + globeRadius,
                centerY + globeRadius * 0.38f);
        canvas.drawOval(latitude, globePaint);
        globePaint.setAlpha(255);
        String language = key.soulKeysModeLineLanguage == null
                ? "" : key.soulKeysModeLineLanguage.trim();
        if (!language.isEmpty()) {
            Paint languagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            languagePaint.setColor(hintColor);
            languagePaint.setAlpha(key.soulKeysModeLineLanguageCount > 1 ? 235 : 175);
            languagePaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            languagePaint.setTextAlign(Paint.Align.LEFT);
            languagePaint.setTextSize((compact ? 6.0f : 6.8f) * unit);
            float languageBaseline = centerY
                    - (languagePaint.ascent() + languagePaint.descent()) * 0.5f;
            canvas.drawText(language, panel.left + 18.0f * unit,
                    languageBaseline, languagePaint);
        }

        final float blockSize = Math.min(compact ? 21.0f : 23.0f,
                Math.max(15.0f, key.height / unit - (compact ? 9.0f : 5.0f))) * unit;
        final float blockWidth = blockSize + (compact ? 8.0f : 10.0f) * unit;
        final float identityLeft = panel.left + 33.0f * unit;
        RectF identity = new RectF(identityLeft,
                centerY - blockSize * 0.5f,
                identityLeft + blockWidth,
                centerY + blockSize * 0.5f);

        String engine = key.soulKeysModeLineEngine == null
                ? "STANDARD" : key.soulKeysModeLineEngine.trim();
        boolean emacsIdentity = "EMACS".equals(engine);
        boolean readlineIdentity = "READLINE".equals(engine);
        if (emacsIdentity) {
            android.graphics.drawable.Drawable emacsLogo =
                    getContext().getDrawable(R.drawable.soulkeys_editor_emacs);
            if (emacsLogo != null) {
                int logoSize = Math.max(1, Math.round(blockSize));
                int logoLeft = Math.round(identity.centerX() - logoSize * 0.5f);
                int logoTop = Math.round(centerY - logoSize * 0.5f);
                emacsLogo.setBounds(logoLeft, logoTop,
                        logoLeft + logoSize, logoTop + logoSize);
                emacsLogo.draw(canvas);
            }
        } else if (readlineIdentity) {
            Paint terminalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            terminalPaint.setColor(accentColor);
            terminalPaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            terminalPaint.setTextAlign(Paint.Align.CENTER);
            terminalPaint.setTextSize((compact ? 13.0f : 15.0f) * unit);
            float terminalBaseline = centerY
                    - (terminalPaint.ascent() + terminalPaint.descent()) * 0.5f;
            canvas.drawText(">_", identity.centerX(), terminalBaseline, terminalPaint);
        } else {
            Paint identityPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            identityPaint.setColor(accentColor);
            canvas.drawRoundRect(identity, 4.0f * unit, 4.0f * unit, identityPaint);
            String identityText = "VIM".equals(engine) ? "V" : ">_";
            Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            brandPaint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
            brandPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            brandPaint.setTextAlign(Paint.Align.CENTER);
            brandPaint.setTextSize((compact ? 8.5f : 9.0f) * unit);
            float brandBaseline = centerY - (brandPaint.ascent() + brandPaint.descent()) * 0.5f;
            canvas.drawText(identityText, identity.centerX(), brandBaseline, brandPaint);
        }

        final float dividerX = identity.right + 6.0f * unit;
        Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Color.argb(100, Color.red(hintColor),
                Color.green(hintColor), Color.blue(hintColor)));
        dividerPaint.setStrokeWidth(Math.max(1.0f, 0.6f * unit));
        canvas.drawLine(dividerX, panel.top + 5.0f * unit,
                dividerX, panel.bottom - 5.0f * unit, dividerPaint);

        String state = key.hint == null ? "READY" : key.hint.trim();
        String detail = key.altHint == null ? "" : key.altHint.trim();
        String position = key.soulKeysModeLinePosition == null
                ? "" : key.soulKeysModeLinePosition.trim();
        String suggestions = key.soulKeysModeLineSuggestions == null
                ? "" : key.soulKeysModeLineSuggestions.trim();
        boolean detailIsContext = "SEARCH".equals(state) || "REVERSE".equals(state)
                || "PRIVATE".equals(state) || "HOST".equals(state);
        String rightText = !suggestions.isEmpty() ? suggestions
                : (detailIsContext && !detail.isEmpty() ? detail : position);
        if (rightText.isEmpty()) rightText = detail;

        Paint statePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        statePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        statePaint.setTextSize((compact ? 8.5f : 9.0f) * unit);
        statePaint.setColor(SoulKeysTheme.text(theme, Color.WHITE));
        statePaint.setTextAlign(Paint.Align.LEFT);

        Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        detailPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        detailPaint.setTextSize((compact ? 7.0f : 7.5f) * unit);
        detailPaint.setColor(hintColor);
        detailPaint.setAlpha(suggestions.isEmpty() ? 190 : 135);
        detailPaint.setTextAlign(Paint.Align.RIGHT);

        final float textX = dividerX + 7.0f * unit;
        final float baseline = centerY - (statePaint.ascent() + statePaint.descent()) * 0.5f;
        float available = Math.max(0.0f, panel.right - textX - 7.0f * unit);
        float rightWidth = rightText.isEmpty() ? 0.0f
                : Math.min(available * 0.60f, detailPaint.measureText(rightText));
        float stateAvailable = Math.max(12.0f * unit,
                available - rightWidth - (rightText.isEmpty() ? 0.0f : 9.0f * unit));
        state = fitSoulKeysModeLineText(state, statePaint, stateAvailable);
        if (!state.isEmpty()) {
            float stateWidth = statePaint.measureText(state);
            float pillHalfHeight = Math.max(4.0f * unit,
                    Math.min(8.0f * unit, (panel.bottom - panel.top) * 0.5f - 2.0f * unit));
            RectF statePill = new RectF(textX - 4.0f * unit,
                    centerY - pillHalfHeight,
                    textX + stateWidth + 4.0f * unit,
                    centerY + pillHalfHeight);
            Paint stateBlockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            stateBlockPaint.setColor(Color.argb(54, Color.red(accentColor),
                    Color.green(accentColor), Color.blue(accentColor)));
            canvas.drawRoundRect(statePill, 3.5f * unit, 3.5f * unit, stateBlockPaint);
            canvas.drawText(state, textX, baseline, statePaint);
        }

        if (!rightText.isEmpty()) {
            float maximum = Math.max(0.0f, Math.min(available * 0.60f,
                    available - statePaint.measureText(state) - 18.0f * unit));
            String fitted = fitSoulKeysModeLineText(rightText, detailPaint, maximum);
            if (!fitted.isEmpty()) {
                canvas.drawText(fitted, panel.right - 7.0f * unit, baseline, detailPaint);
            }
        }
        canvas.restore();
    }

'''
    source = source.replace(draw_anchor, helper + draw_anchor)

    color_anchor = "            paint.setAlpha(soulKeyLabelOpacity * 255 / 100);"
    if source.count(color_anchor) != 1:
        fail("Could not locate the renderer key-label setup for the mode-line branch")
    mode_line_branch = r'''
            if (key.codes != null && key.codes.length > 0
                    && key.codes[0] == SoulKeysModes.KEYCODE_MODE_LINE) {
                drawSoulKeysModeLine(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                        soulAccentColor, soulHintColor, soulDensity, soulTheme, false);
                continue;
            }
            if (key.codes != null && key.codes.length > 0 && key.codes[0] == ' '
                    && "space".equals(android.preference.PreferenceManager
                            .getDefaultSharedPreferences(getContext())
                            .getString("soulkeys_mode_line_layout", "seventh"))) {
                drawSoulKeysModeLine(canvas, key, kbdPaddingLeft, kbdPaddingTop,
                        soulAccentColor, soulHintColor, soulDensity, soulTheme, true);
                continue;
            }'''
    source = source.replace(color_anchor, color_anchor + "\n" + mode_line_branch)
    path.write_text(source, encoding="utf-8")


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
    prepare_launcher_icon(work / "res")
    overlay_project_java(work / "java")
    overlay_project_assets(work / "assets")
    prepare_monkeytype_sound_assets(work / "assets")
    prepare_manifest(work / "AndroidManifest.xml", application_id)
    prepare_strings(work / "res")
    prepare_keyboard_defaults(work / "java", work / "res")
    prepare_standard_layouts(work / "java", work / "res")
    prepare_repeatable_character_keys(work / "res")
    prepare_main_activity(work / "java")
    prepare_editor_modes(work / "java")
    prepare_shift_behavior(work / "java")
    prepare_keyboard_view(work / "java")
    prepare_motion(work / "java")
    prepare_keyboard_appearance(work / "java")
    prepare_mode_line_renderer(work / "java")
    prepare_sound(work / "java")
    prepare_haptics(work / "java")
    prepare_ime_navigation_bar(work / "java")
    prepare_notification_receiver(work / "java")
    prepare_platform_notifications(work / "java")
    validate_java_braces(work / "java/org/pocketworkstation/pckeyboard/LatinIME.java")

    print("[OK] Prepared SoulKeys application sources.")
    print("[INFO] Package: " + application_id)
    print("[INFO] Base keyboard: SoulKeys six-row compact (portrait and landscape)")
    print("[INFO] Default mode line: dedicated seventh row")
    print("[INFO] Former swipe-up extension row: permanently visible at the top")
    print("[INFO] Printable character keys: hold-to-repeat; modifiers excluded")
    print("[INFO] Ampersand: Shift+7; no dedicated ampersand key")
    print("[INFO] Ctrl+A: Readline beginning-of-line enabled by default")
    print("[INFO] Renderer: Gingerbread keycaps with compact SoulKeys dimensions")
    print("[INFO] Legacy Fn resource retained internally for compatibility; no main-layer Fn key is exposed")
    print("[INFO] Shift transitions: configurable morph, flip and cascade animations")
    print("[INFO] Key presses: configurable spring and soft press/release animation")
    print("[INFO] Character-only animated previews: printable keys only; alternate-character mini keyboards: disabled")
    print("[INFO] Character-key hold repeat: enabled (400 ms start, 50 ms interval)")


if __name__ == "__main__":
    main()
