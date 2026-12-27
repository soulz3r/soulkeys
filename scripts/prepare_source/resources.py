"""resources source transformations."""

from .common import *


def overlay_project_resources(res_dir: Path) -> None:
    """Overlay SoulKeys-owned Android resources after copying upstream resources."""
    project_root = Path(__file__).resolve().parents[2]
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
    project_root = Path(__file__).resolve().parents[2]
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
    project_root = Path(__file__).resolve().parents[2]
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
    project_root = Path(__file__).resolve().parents[2]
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
    project_root = Path(__file__).resolve().parents[2]
    source_java = project_root / "app/src/main/java"
    if not source_java.is_dir():
        fail(f"SoulKeys-owned Java sources are missing: {source_java}")
    for source in sorted(source_java.rglob("*.java")):
        destination = java_dir / source.relative_to(source_java)
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)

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
