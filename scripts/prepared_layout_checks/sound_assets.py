"""Sound pack catalog, generated assets and preference persistence checks."""

import base64
import json
import re
import sys

from .common import base


def source(relative: str) -> str:
    path = base / relative
    if not path.is_file():
        sys.exit(f"Missing sound source: {relative}")
    return path.read_text(encoding="utf-8")


def array_body(text: str, declaration: str) -> str:
    start = text.find(declaration)
    if start < 0:
        sys.exit(f"Missing sound catalog declaration: {declaration}")
    start = text.find("{", start)
    end = text.find("};", start)
    if start < 0 or end < 0:
        sys.exit(f"Malformed sound catalog declaration: {declaration}")
    return text[start + 1:end]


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

pack_ids = re.findall(
    r'"([^"]+)"',
    array_body(manager, "private static final String[] PACK_IDS"),
)
variant_counts = [
    int(value) for value in re.findall(
        r"[0-9]+",
        array_body(manager, "private static final int[] VARIANT_COUNTS"),
    )
]
if len(pack_ids) != 20 or len(set(pack_ids)) != len(pack_ids):
    sys.exit("The sound manager must expose twenty unique packaged sound packs.")
if len(variant_counts) != len(pack_ids):
    sys.exit("Every sound pack must have exactly one variant-count entry.")

map_start = resources.find("    pack_map = {")
map_end = resources.find("\n    }", map_start)
if map_start < 0 or map_end < 0:
    sys.exit("The sound asset preparation map is missing.")
resource_packs = dict(re.findall(
    r'"([^"]+)": "([^"]+)"',
    resources[map_start:map_end],
))
if set(resource_packs) != set(pack_ids):
    missing = sorted(set(pack_ids) - set(resource_packs))
    extra = sorted(set(resource_packs) - set(pack_ids))
    sys.exit(f"Sound manager and asset builder disagree. Missing={missing}; extra={extra}")

ui_choices = []
for line in settings.splitlines():
    if "chooseSoundPack(packs, " in line:
        parts = line.split('"')
        if len(parts) >= 2:
            ui_choices.append(parts[1])
ui_pack_ids = [pack for pack in ui_choices if pack not in {
    "gboard", "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone"
}]
if set(ui_pack_ids) != set(pack_ids) or len(ui_pack_ids) != len(pack_ids):
    sys.exit("Sound pack Settings choices must match the twenty playable packaged packs.")
tone_ids = re.findall(
    r'"([^"]+)"',
    array_body(manager, "private static final String[] TONE_IDS"),
)
ui_tone_ids = [tone for tone in ui_choices if tone in {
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
    if not isinstance(files, dict):
        sys.exit(f"Sound source bundle has no file map for {pack}.")
    declared_count = bundle.get("variant_count", len(files))
    if declared_count != expected_count:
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
keyboard_boolean_keys = array_body(
    keyboard_settings, "public static final String[] BOOLEAN_KEYS"
)
backup_boolean_start = backup.find("private static final Set<String> BOOLEAN_KEYS")
backup_boolean_end = backup.find("));", backup_boolean_start)
if backup_boolean_start < 0 or backup_boolean_end <= backup_boolean_start:
    sys.exit("Settings backup must declare a typed boolean preference set.")
backup_boolean_keys = backup[backup_boolean_start:backup_boolean_end]
for key in event_keys:
    if (f'"{key}"' not in keyboard_boolean_keys
            or f'"{key}"' not in backup_boolean_keys):
        sys.exit(f"Per-key sound event must be typed as a boolean in profiles and backups: {key}")
if ("for (String key : BOOLEAN_KEYS)" not in keyboard_settings
        or "editor.putBoolean(key" not in keyboard_settings
        or "for (String key : BOOLEAN_KEYS) editor.remove(key)" not in keyboard_settings):
    sys.exit("Per-key sound booleans must be captured, restored and reset through the same typed list.")
if ("SoulKeysKeyboardSettings.captureProfile" not in profile_store
        or "SoulKeysKeyboardSettings.applyProfile" not in profile_store):
    sys.exit("Per-key sound event preferences must be captured and restored with keyboard profiles.")

if ('"akko-lavenders"' not in manager
        or '"akko-lavenders"' not in settings
        or '"akko-lavenders"' not in profile_store):
    sys.exit("Akko Lavenders must be the default sound pack in playback, Settings and profiles.")

configure_block = manager.split("public synchronized void configure(", 1)[1].split(
    "public synchronized void play(", 1
)[0]
play_block = manager.split("public synchronized void play(", 1)[1].split(
    "public synchronized void preview(", 1
)[0]
preview_block = manager.split("public synchronized void preview(", 1)[1].split(
    "public synchronized void release(", 1
)[0]
if ("masterEnabled = preferences.getBoolean(\"sound_on\", false);" not in configure_block
        or "if (masterEnabled && volume > 0.0f" not in configure_block):
    sys.exit("The IME must not preload sound assets when the master sound switch is disabled.")
if "if (released || !masterEnabled || volume <= 0.0f" not in play_block:
    sys.exit("Normal keypress playback must honor the master sound switch inside the sound manager.")
if "ensureSamplesLoading(pendingPreview)" not in preview_block:
    sys.exit("Explicit Settings sound previews must continue loading even while master output is disabled.")
if ("pendingPreview = NO_PENDING_PREVIEW;" not in preview_block
        or "if (!nextSound.equals(selectedSound))" not in configure_block
        or "pendingPreview = NO_PENDING_PREVIEW;" not in configure_block):
    sys.exit("A new sound preview or selected-pack change must cancel stale asynchronous preview playback.")

print(f"[OK] {len(pack_ids)} sound packs, {total_variants} byte-identical WAV assets, six event preferences and profile/backup paths.")
