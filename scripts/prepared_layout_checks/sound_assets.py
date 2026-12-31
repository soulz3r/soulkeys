"""Sound pack catalog, generated assets and preference persistence checks."""

import base64
import json
import re
import sys
from pathlib import Path

from .common import base


def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing sound source: {relative}")
    return path.read_text(encoding="utf-8")


manager = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
)
resources = source("scripts/prepare_source/resources.py")
settings = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsMotionSoundPages.java"
)
keyboard_settings = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
)
backup = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
)
profile_store = source(
    "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
)

def string_array(name: str):
    match = re.search(
        rf"private static final String\\[\\] {name} = \\{{(.*?)\\}};",
        manager,
        re.DOTALL,
    )
    if match is None:
        sys.exit(f"SoulKeysSoundManager is missing {name}.")
    return re.findall(r'"([^"]+)"', match.group(1))


def integer_array(name: str):
    match = re.search(
        rf"private static final int\\[\\] {name} = \\{{(.*?)\\}};",
        manager,
        re.DOTALL,
    )
    if match is None:
        sys.exit(f"SoulKeysSoundManager is missing {name}.")
    return [int(value) for value in re.findall(r"\\b[0-9]+\\b", match.group(1))]


pack_ids = string_array("PACK_IDS")
variant_counts = integer_array("VARIANT_COUNTS")
if len(pack_ids) != 20 or len(set(pack_ids)) != len(pack_ids):
    sys.exit("The sound manager must expose twenty unique packaged sound packs.")
if len(variant_counts) != len(pack_ids):
    sys.exit("Every sound pack must have exactly one variant-count entry.")

map_match = re.search(
    r"pack_map = \\{(.*?)\\n    \\}",
    resources,
    re.DOTALL,
)
if map_match is None:
    sys.exit("The sound asset preparation map is missing.")
resource_packs = dict(re.findall(
    r'"([^"]+)": "([^"]+)"',
    map_match.group(1),
))
if set(resource_packs) != set(pack_ids):
    missing = sorted(set(pack_ids) - set(resource_packs))
    extra = sorted(set(resource_packs) - set(pack_ids))
    sys.exit(f"Sound manager and asset builder disagree. Missing={missing}; extra={extra}")

ui_packs = re.findall(r'chooseSoundPack\\(packs, "([^"]+)"', settings)
ui_pack_ids = [pack for pack in ui_packs if pack != "gboard"]
if set(ui_pack_ids) != set(pack_ids) or len(ui_pack_ids) != len(pack_ids):
    sys.exit("Sound pack Settings choices must match the twenty playable packaged packs.")
tone_ids = string_array("TONE_IDS")
ui_tones = re.findall(r'chooseSoundPack\\(packs, "([^"]+)"', settings)
ui_tone_ids = [tone for tone in ui_tones if tone in {
    "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone"
}]
if set(ui_tone_ids) != set(tone_ids) or len(ui_tone_ids) != len(tone_ids):
    sys.exit("Synthesized sound choices must match the tone generator's supported waveforms.")

bundle_root = base / "third_party/monkeytype-sounds/packs"
asset_root = base / "build/work/assets/soulkeys/monkeytype-sounds"
total_variants = 0
for pack, expected_count in zip(pack_ids, variant_counts):
    bundle_path = bundle_root / (pack + ".json")
    if not bundle_path.is_file():
        sys.exit(f"Missing source sound bundle: {bundle_path}")
    bundle = json.loads(bundle_path.read_text(encoding="utf-8"))
    if bundle.get("format") != "soulkeys-monkeytype-wav-pack-v1":
        sys.exit(f"Unrecognized sound bundle format: {bundle_path}")
    if bundle.get("upstream_directory") != resource_packs[pack]:
        sys.exit(f"Wrong upstream sound directory for {pack}.")
    files = bundle.get("files")
    expected_names = {f"{index}.wav" for index in range(1, expected_count + 1)}
    if bundle.get("variant_count") != expected_count or not isinstance(files, dict):
        sys.exit(f"Sound manager variant count disagrees with bundle metadata for {pack}.")
    if set(files) != expected_names:
        sys.exit(f"Source bundle {pack} does not contain exactly {expected_count} variants.")

    prepared_dir = asset_root / pack
    if not prepared_dir.is_dir():
        sys.exit(f"Prepared sound assets are missing for {pack}.")
    prepared_files = {item.name for item in prepared_dir.glob("*.wav")}
    if prepared_files != expected_names:
        sys.exit(f"Prepared sound files for {pack} do not match the catalog.")
    for name in sorted(expected_names):
        audio = (prepared_dir / name).read_bytes()
        if len(audio) < 44 or audio[:4] != b"RIFF" or audio[8:12] != b"WAVE":
            sys.exit(f"Prepared sound asset is not a valid RIFF/WAVE file: {pack}/{name}")
        encoded = "".join(str(files[name]).split())
        if base64.b64decode(encoded, validate=True) != audio:
            sys.exit(f"Prepared sound asset differs from its checked-in source: {pack}/{name}")
    total_variants += expected_count

if total_variants != 148:
    sys.exit(f"Expected 148 original sound recordings, found {total_variants}.")

event_keys = (
    "soulkeys_sound_characters",
    "soulkeys_sound_space",
    "soulkeys_sound_delete",
    "soulkeys_sound_enter",
    "soulkeys_sound_modifiers",
    "soulkeys_sound_function",
)
for key in event_keys:
    if key not in keyboard_settings or key not in backup:
        sys.exit(f"Per-key sound preference is missing profile or backup support: {key}")
if ("SoulKeysKeyboardSettings.captureProfile" not in profile_store
        or "SoulKeysKeyboardSettings.applyProfile" not in profile_store):
    sys.exit("Per-key sound event preferences must be captured and restored with keyboard profiles.")

if ('"akko-lavenders"' not in manager
        or '"akko-lavenders"' not in settings
        or '"akko-lavenders"' not in profile_store):
    sys.exit("Akko Lavenders must be the default sound pack in playback, Settings and profiles.")

print(f"[OK] {len(pack_ids)} sound packs, {total_variants} byte-identical WAV assets, six event preferences and profile/backup paths.")
