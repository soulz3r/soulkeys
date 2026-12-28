"""Mode-line renderer, preset and persistence prepared-source checks."""

from .common import *


view_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
if not view_path.is_file():
    sys.exit("Missing prepared keyboard renderer.")
view_source = view_path.read_text(encoding="utf-8")
if any(marker in view_source for marker in (
        "R.drawable.soulkeys_editor_emacs",
        "R.drawable.soulkeys_editor_vim",
        "emacsLogo.draw(canvas)",
)):
    sys.exit("The generated mode-line renderer must not reference deferred editor logos.")
mode_line_renderer_path = base / "scripts/prepare_source/mode_line_renderer.py"
mode_line_renderer_source = mode_line_renderer_path.read_text(encoding="utf-8")
mode_line_template_path = (
    base / "scripts/prepare_source/templates/editor_mode/"
    "31_update_soul_keys_mode_line.javafrag"
)
mode_line_template_source = mode_line_template_path.read_text(encoding="utf-8")
mode_line_api_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLine.java"
)
mode_line_api_source = mode_line_api_path.read_text(encoding="utf-8")
keymap_api_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
)
keymap_api_source = keymap_api_path.read_text(encoding="utf-8")
mode_line_config_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineConfig.java"
)
mode_line_config_source = mode_line_config_path.read_text(encoding="utf-8")
mode_line_presets_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLinePresets.java"
)
mode_line_presets_source = mode_line_presets_path.read_text(encoding="utf-8")
mode_line_settings_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLinePages.java"
)
mode_line_settings_source = mode_line_settings_path.read_text(encoding="utf-8")
keyboard_switcher_preparation_path = base / "scripts/prepare_source/keyboard_switcher.py"
keyboard_switcher_preparation_source = keyboard_switcher_preparation_path.read_text(encoding="utf-8")

default_visible_match = re.search(
    r'DEFAULT_VISIBLE\s*=\s*"([^"]+)"', mode_line_config_source
)
if default_visible_match is None:
    sys.exit("Mode-line component defaults are missing.")
default_visible = set(default_visible_match.group(1).split(","))
if default_visible.intersection({"brand", "mode", "status"}):
    sys.exit("The default mode line must not show a brand/mode icon, READY state or language icon.")
if not {"engine", "detail", "selection", "search", "prefix",
        "modifiers", "position", "suggestions"}.issubset(default_visible):
    sys.exit("The default mode line must expose its live contextual components.")
preset_default_match = re.search(
    r'DEFAULT_VISIBLE\s*=\s*"([^"]+)"', mode_line_presets_source
)
if preset_default_match is None or set(preset_default_match.group(1).split(",")).intersection(
        {"brand", "mode", "status"}):
    sys.exit("The default Neovim preset must preserve the icon-free, status-free layout.")
if ('p("neovim", "Neovim"' not in mode_line_presets_source
        or 'p("neovim", "Neovim", DEFAULT_ORDER, DEFAULT_VISIBLE' not in mode_line_presets_source):
    sys.exit("The Neovim preset must be the canonical simple default.")

preset_count = sum(
    1 for line in mode_line_presets_source.splitlines()
    if line.lstrip().startswith('p("')
)
if preset_count < 28:
    sys.exit("The mode-line preset catalogue must contain at least 28 complete presets.")
for component in ("ENGINE", "SELECTION", "SEARCH", "PREFIX", "MODIFIERS"):
    if "ComponentId." + component not in mode_line_api_source:
        sys.exit(f"Mode-line component model is missing {component}.")
    if component.lower() not in mode_line_config_source:
        sys.exit(f"Mode-line component configuration is missing {component.lower()}.")

for animation in ("breathe", "scan"):
    if '"' + animation + '"' not in mode_line_renderer_source:
        sys.exit(f"Mode-line renderer is missing the {animation} animation.")
    if '"' + animation + '"' not in mode_line_settings_source:
        sys.exit(f"Mode-line settings are missing the {animation} animation option.")
if "postInvalidateOnAnimation()" not in mode_line_renderer_source:
    sys.exit("Mode-line animations must redraw continuously while enabled.")
if 'modeLinePrefs.getBoolean("soulkeys_reduce_motion", false)' not in mode_line_renderer_source:
    sys.exit("Mode-line motion must respect the global reduced-motion preference.")
if ("int suggestionCount = Math.min(3, suggestionItems.length);" not in mode_line_renderer_source
        or "soulKeysModeLineBasePill" not in mode_line_renderer_source
        or "boolean pill = basePill || clickable" not in mode_line_renderer_source
        or "new SoulKeysModeLine.HitTarget" not in mode_line_renderer_source
        or "ComponentId.MODIFIERS" not in mode_line_renderer_source):
    sys.exit("Mode-line contextual chips and completion hit targets must use the same layout.")
if "soulkeys_mode_line_text_scale" not in mode_line_renderer_source:
    sys.exit("Mode-line renderer is missing independent text scaling.")

if ("boolean first = true;" not in mode_line_renderer_source
        or "boolean last = true;" not in mode_line_renderer_source
        or "theme, first, last" not in mode_line_renderer_source):
    sys.exit("Mode-line keyboard segments must share one panel surface and preserve individual target edges.")
renderer_java_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/"
    "SoulKeysModeLineKeyRenderer.java"
)
renderer_java_source = renderer_java_path.read_text(encoding="utf-8")
if ("segmentPath(segment, corner, isFirst, isLast, shape)" not in renderer_java_source
        or "first ? r : 0.0f" not in renderer_java_source
        or "if (key.pressed && !plainStatusline)" not in renderer_java_source):
    sys.exit("Mode-line renderer must draw connected outer corners, dividers and segment press feedback.")

profile_store_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
)
profile_store_source = profile_store_path.read_text(encoding="utf-8")
backup_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
)
backup_source = backup_path.read_text(encoding="utf-8")
preferences_path = (
    base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreferences.java"
)
preferences_source = preferences_path.read_text(encoding="utf-8")
if ("SoulKeysModeLinePresets.TEXT_SCALE_KEY" not in profile_store_source
        or "SoulKeysModeLinePresets.TEXT_SCALE_KEY" not in backup_source
        or "SoulKeysModeLinePresets.BORDER_KEY" not in profile_store_source
        or "SoulKeysModeLinePresets.BORDER_KEY" not in backup_source
        or "SoulKeysModeLinePresets.STYLE_KEY" not in profile_store_source
        or "SoulKeysModeLinePresets.STYLE_KEY" not in backup_source
        or "SoulKeysModeLinePresets.ANIMATION_SPEED_KEY" not in profile_store_source
        or "SoulKeysModeLinePresets.ANIMATION_SPEED_KEY" not in backup_source):
    sys.exit("Mode-line text and surface styling must survive profiles and settings backup.")
if ("soulkeys_mode_line_style" not in mode_line_renderer_source
        or "soulkeys_mode_line_animation_speed" not in mode_line_renderer_source
        or "SoulKeysModeLinePresets.STYLE_KEY" not in mode_line_settings_source
        or "SoulKeysModeLinePresets.ANIMATION_SPEED_KEY" not in mode_line_settings_source):
    sys.exit("Mode-line surface styles must be wired from settings through the renderer.")
if "migrateModeLineDefaults(preferences)" not in preferences_source:
    sys.exit("Existing default mode-line settings must be migrated to the clean layout.")
if 'key.startsWith("soulkeys_mode_line_")' not in keyboard_switcher_preparation_source:
    sys.exit("Mode-line preferences must invalidate the live keyboard renderer.")

for marker in (
    "display.components()",
    "components.get(i).priority",
    "display.density",
    "case BRAND",
    "case MODE",
    "case STATUS",
):
    if marker not in mode_line_renderer_source:
        sys.exit(f"Mode-line renderer preparation is missing visual support: {marker}")

for marker in (
    "SoulKeysModeLine.cursorPosition",
    "SoulKeysKeymap.availableBindings",
    "SoulKeysModeLineConfig.fromStorage",
    "display.withConfiguration",
):
    if marker not in mode_line_template_source:
        sys.exit(f"Prepared IME mode-line integration is missing: {marker}")

if "static String cursorPosition(" not in mode_line_api_source:
    sys.exit("SoulKeysModeLine does not own the cursor-position formatter.")
if "static String availableBindings(" not in keymap_api_source:
    sys.exit("SoulKeysKeymap does not own the prefix-binding formatter.")
if any(
    marker in view_source
    for marker in ("R.drawable.soulkeys_editor_emacs", "R.drawable.soulkeys_editor_vim")
):
    sys.exit("The generated keyboard renderer must not consume deferred editor logo assets.")
