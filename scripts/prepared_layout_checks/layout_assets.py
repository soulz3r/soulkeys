"""layout assets prepared-source checks."""

from .common import *


root = base / "build/work/res/xml/kbd_compact.xml"
if not root.is_file():
    sys.exit("Missing prepared compact keyboard. Run ./build.sh --no-serve first.")

ns = "{http://schemas.android.com/apk/res-auto}"
mode_line_component_names = (
    "brand", "mode", "status", "engine", "layout", "detail",
    "suggestions", "position", "selection", "search", "prefix",
    "modifiers", "custom", "language",
)
mode_line_component_codes = [
    "@integer/soulkeys_keycode_mode_line_" + name
    for name in mode_line_component_names
]


def require_mode_line_component_row(row, description):
    keys = list(row.findall("Key")) if row is not None else []
    codes = [key.get(ns + "codes") for key in keys]
    if codes != mode_line_component_codes:
        sys.exit(f"{description} must contain the fourteen individual component keys in stable order.")
    if any(key.get(ns + "keyWidth") != "1%p" for key in keys):
        sys.exit(f"{description} component keys must be separately sized by the runtime layout model.")


layout = ET.parse(root).getroot()
keys = list(layout.iter("Key"))
rows = [node for node in layout if node.tag == "Row"]
if len(rows) != 6 or layout.get(ns + "layoutRows") != "6":
    sys.exit("The six-row compact base keyboard resource must contain six rows.")
if any(key.get(ns + "codes") == "@integer/key_fn" for key in keys):
    sys.exit("The main keyboard must not expose a permanent Fn key.")
arrow_codes = {
    "@integer/key_dpad_left", "@integer/key_dpad_down",
    "@integer/key_dpad_up", "@integer/key_dpad_right",
}
if any(key.get(ns + "codes") in arrow_codes for key in keys):
    sys.exit("The main keyboard must not expose dedicated arrow keys.")
if any(key.get(ns + "codes") in mode_line_component_codes
       or key.get(ns + "codes") == "@integer/soulkeys_keycode_mode_line"
       for key in keys):
    sys.exit("The six-row base template must not contain mode-line component keys.")

bottom = list(rows[-1].findall("Key"))
bottom_codes = [key.get(ns + "codes") for key in bottom]
bottom_labels = [key.get(ns + "keyLabel") for key in bottom]
if bottom_labels != ["Ctrl", None, "Alt"] or bottom_codes[1] != "@integer/key_space":
    sys.exit(f"Main bottom row must be Ctrl, Space, Alt; found {bottom_labels}.")
widths = [float(key.get(ns + "keyWidth").removesuffix("%p")) for key in bottom]
if widths != [18.635, 62.73, 18.635] or abs(sum(widths) - 100.0) > 0.001:
    sys.exit(f"Main bottom-row widths must match Esc/Tab with Space filling the remainder, found {widths}.")
if widths[0] != 18.635 or widths[2] != 18.635:
    sys.exit("Ctrl and Alt must match the Esc and Tab key widths.")


seventh_path = root.parent / "kbd_compact_seventh.xml"
switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
switcher_source = switcher_path.read_text(encoding="utf-8")
if "return R.xml.kbd_compact_seventh;" not in switcher_source:
    sys.exit("The active Terminal layout must always select its dedicated seventh-row resource.")
if "return R.xml.soulkeys_standard_seventh;" not in switcher_source:
    sys.exit("The active Standard QWERTY layout must always select its dedicated seventh-row resource.")

for symbol_name in ("kbd_symbols_seventh.xml", "kbd_symbols_shift_seventh.xml"):
    symbol_path = root.parent / symbol_name
    if not symbol_path.is_file():
        sys.exit(f"Missing dedicated Terminal symbol mode-line resource: {symbol_name}")
    symbol_root = ET.parse(symbol_path).getroot()
    symbol_rows = [node for node in symbol_root if node.tag == "Row"]
    symbol_bottom = symbol_rows[-1] if symbol_rows else None
    require_mode_line_component_row(symbol_bottom, f"Terminal symbol page {symbol_name}")
    if any(key.get(ns + "codes") in mode_line_component_codes
           or key.get(ns + "codes") == "@integer/soulkeys_keycode_mode_line"
           for key in ET.parse(root.parent / symbol_name.replace("_seventh", "")).getroot().iter("Key")):
        sys.exit(f"Base Terminal symbol page must not contain mode-line component keys: {symbol_name}")

for function_name in ("kbd_compact_fn_seventh.xml", "kbd_full_fn_seventh.xml"):
    function_path = root.parent / function_name
    if not function_path.is_file():
        sys.exit(f"Missing dedicated function-layer mode-line resource: {function_name}")
    function_root = ET.parse(function_path).getroot()
    function_rows = [node for node in function_root if node.tag == "Row"]
    function_bottom = function_rows[-1] if function_rows else None
    require_mode_line_component_row(function_bottom, f"Function layer {function_name}")

if not seventh_path.is_file():
    sys.exit("Missing the seventh-row mode-line layout.")
seventh = ET.parse(seventh_path).getroot()
seventh_rows = [node for node in seventh if node.tag == "Row"]
if len(seventh_rows) != 7 or seventh.get(ns + "layoutRows") != "7":
    sys.exit("Full mode-line layout must contain seven keyboard rows.")
require_mode_line_component_row(seventh_rows[-1], "Terminal seventh row")

full_terminal_path = root.parent / "kbd_full.xml"
full_terminal_seventh_path = root.parent / "kbd_full_seventh.xml"
if not full_terminal_path.is_file() or not full_terminal_seventh_path.is_file():
    sys.exit("Full Terminal keyboard and its seventh-row variant must both exist.")
full_terminal = ET.parse(full_terminal_path).getroot()
full_terminal_rows = [node for node in full_terminal if node.tag == "Row"]
if any(key.get(ns + "codes") in mode_line_component_codes for key in full_terminal.iter("Key")):
    sys.exit("The base full Terminal keyboard must not contain mode-line component keys.")
full_terminal_seventh = ET.parse(full_terminal_seventh_path).getroot()
full_terminal_seventh_rows = [node for node in full_terminal_seventh if node.tag == "Row"]
if (len(full_terminal_seventh_rows) != len(full_terminal_rows) + 1
        or int(full_terminal_seventh.get(ns + "layoutRows", "0"))
                != int(full_terminal.get(ns + "layoutRows", "0")) + 1):
    sys.exit("Full Terminal seventh-row layout must add exactly one measured keyboard row.")
require_mode_line_component_row(full_terminal_seventh_rows[-1], "Full Terminal seventh row")

if any(key.get(ns + "codes") == "@integer/key_fn" for key in seventh.iter("Key")):
    sys.exit("Seventh-row layout must not reintroduce the Fn key.")
backslash_label = chr(92) * 2
backslashes = [
    key for key in keys
    if key.get(ns + "keyLabel") == backslash_label
]
slashes = [key for key in keys if key.get(ns + "keyLabel") == "/"]

if len(backslashes) != 1:
    sys.exit(f"Expected one backslash key, found {len(backslashes)}")
if backslashes[0].get(ns + "shiftLabel") != "|":
    sys.exit("Terminal Backslash must show a pipe hint and output | while Shift is active")
if len(slashes) != 1:
    sys.exit(f"Expected one forward-slash key, found {len(slashes)}")
if slashes[0].get(ns + "shiftLabel") not in ("?", r"\?"):
    sys.exit("Forward slash must retain only its shifted question-mark hint")
if slashes[0].get(ns + "popupCharacters") is not None:
    sys.exit("Forward slash must not show the backslash as a faded alternate hint")


modes_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java"
modes_source = modes_path.read_text(encoding="utf-8")
keycodes_path = base / "app/src/main/res/values/soulkeys_keycodes.xml"
keycodes_source = keycodes_path.read_text(encoding="utf-8")
if ("KEYCODE_CHARACTER_PANEL = -29002" not in modes_source
        or '<integer name="soulkeys_keycode_character_panel">-29002</integer>' not in keycodes_source):
    sys.exit("The Standard character-picker keycode is missing or inconsistent.")

standard_path = base / "build/work/res/xml/soulkeys_standard.xml"
standard_seventh_path = base / "build/work/res/xml/soulkeys_standard_seventh.xml"
if not standard_path.is_file() or not standard_seventh_path.is_file():
    sys.exit("Missing the prepared Standard QWERTY layouts.")
standard = ET.parse(standard_path).getroot()
standard_rows = [node for node in standard if node.tag == "Row"]
if standard.get(ns + "layoutRows") != "5":
    sys.exit("Standard QWERTY must use five ordinary keyboard rows.")
if standard_rows[0].get(ns + "extension") is not None:
    sys.exit("The Standard QWERTY number row must be permanently visible.")
number_keys = standard_rows[0].findall("Key")
if [key.get(ns + "keyLabel") for key in number_keys] != list("1234567890"):
    sys.exit("Standard QWERTY must have all ten number keys in order.")
if [key.get(ns + "shiftLabel") for key in number_keys] != [
    "!", r"\@", r"\#", "$", "%", "^", "&", "*", "(", ")"
]:
    sys.exit("Standard QWERTY number-row Shift output must match the US symbol row.")

default_key_width = float(standard.get(ns + "keyWidth", "10%p").removesuffix("%p"))
qwerty_keys = standard_rows[1].findall("Key")
if [key.get(ns + "keyLabel") for key in qwerty_keys] != list("qwertyuiop"):
    sys.exit("Standard QWERTY top letter row must contain QWERTYUIOP.")
if len(qwerty_keys) != 10 or any(
    float(key.get(ns + "keyWidth", f"{default_key_width}%p").removesuffix("%p"))
    < 9.0 for key in qwerty_keys
):
    sys.exit("Standard QWERTY top letter row has an invalid touch-target width.")

home_keys = standard_rows[2].findall("Key")
if [key.get(ns + "keyLabel") for key in home_keys] != list("asdfghjkl"):
    sys.exit("Standard QWERTY home row must contain ASDFGHJKL.")
home_gap = float(home_keys[0].get(ns + "horizontalGap", "0px").removesuffix("%p"))
home_width = sum(
    float(key.get(ns + "keyWidth", f"{default_key_width}%p").removesuffix("%p"))
    for key in home_keys
)
if len(home_keys) != 9 or abs(home_gap - 5.0) > 0.001 or abs(home_width - 90.0) > 0.001:
    sys.exit("Standard QWERTY home-row stagger and nine key hit targets are incorrect.")

third_keys = standard_rows[3].findall("Key")
third_widths = [
    float(key.get(ns + "keyWidth", f"{default_key_width}%p").removesuffix("%p"))
    for key in third_keys
]
if (len(third_keys) != 9
        or third_keys[0].get(ns + "codes") != "@integer/key_shift"
        or [key.get(ns + "keyLabel") for key in third_keys[1:8]] != list("zxcvbnm")
        or third_keys[-1].get(ns + "codes") != "@integer/key_delete"
        or third_widths != [15.0] + [10.0] * 7 + [15.0]
        or third_keys[0].get(ns + "isSticky") != "true"
        or third_keys[-1].get(ns + "isRepeatable") != "true"):
    sys.exit("Standard QWERTY bottom letter row order, modifier behavior or hit-target geometry is invalid.")

normal_row = next(
    (row for row in standard_rows
     if row.get(ns + "keyboardMode") == "@+id/mode_normal"),
    None,
)
if normal_row is None:
    sys.exit("Standard QWERTY is missing its normal-text bottom row.")
normal_keys = normal_row.findall("Key")
normal_labels = [key.get(ns + "keyLabel") for key in normal_keys]
normal_codes = [key.get(ns + "codes") for key in normal_keys]
normal_widths = [
    float(key.get(ns + "keyWidth", f"{default_key_width}%p").removesuffix("%p"))
    for key in normal_keys
]
if (len(normal_keys) != 5
        or normal_codes[0] != "@integer/key_symbol"
        or normal_labels[1] != ","
        or normal_keys[1].get(ns + "codes") is not None
        or normal_keys[1].get(ns + "shiftLabel") != "<"
        or normal_codes[2] != "@integer/key_space"
        or normal_labels[3] != "."
        or normal_keys[3].get(ns + "shiftLabel") != ">"
        or normal_codes[4] != "@integer/key_return"
        or normal_widths != [20.0, 10.0, 40.0, 10.0, 20.0]
        or abs(sum(normal_widths) - 100.0) > 0.001):
    sys.exit("Standard QWERTY punctuation, Space, Return or bottom-row hit targets are incorrect.")

period_keys = [
    key
    for row in standard_rows
    if row.get(ns + "keyboardMode") is not None
    for key in row.findall("Key")
    if key.get(ns + "keyLabel") == "."
]
if (not period_keys
        or any(
            key.get(ns + "isModifier") is not None
            or key.get(ns + "isSticky") is not None
            or key.get(ns + "isRepeatable") is not None
            or key.get(ns + "keyIcon") is not None
            or key.get(ns + "iconPreview") is not None
            or key.get(ns + "shiftLabel") != ">"
            or key.get(ns + "popupKeyboard") != "@xml/popup_punctuation"
            for key in period_keys
        )):
    sys.exit("Standard QWERTY period keys must use normal printable-key styling in every input mode.")

for row in standard_rows[4:]:
    mode = row.get(ns + "keyboardMode", "")
    if mode:
        widths = [
            float(key.get(ns + "keyWidth", f"{default_key_width}%p").removesuffix("%p"))
            for key in row.findall("Key")
        ]
        if abs(sum(widths) - 100.0) > 0.001:
            sys.exit(f"Standard QWERTY input-mode row does not fill its width: {mode}")

if any(
    key.get(ns + "codes") == "@integer/key_f1"
    for key in standard.iter("Key")
):
    sys.exit("Standard QWERTY must not retain F1 placeholders in place of typing keys.")

standard_seventh = ET.parse(standard_seventh_path).getroot()
standard_seventh_rows = [
    node for node in standard_seventh if node.tag == "Row"
]
if standard_seventh.get(ns + "layoutRows") != "6" or len(standard_seventh_rows) != len(standard_rows) + 1:
    sys.exit("Standard QWERTY seventh-row variant must add one physical row.")
require_mode_line_component_row(
    standard_seventh_rows[-1], "Standard QWERTY seventh row")

for name in (
    "soulkeys_standard_symbols.xml",
    "soulkeys_standard_symbols_shift.xml",
):
    symbol_path = base / "build/work/res/xml" / name
    if not symbol_path.is_file():
        sys.exit(f"Missing Standard symbols page: {name}")
    symbol_root = ET.parse(symbol_path).getroot()
    if symbol_root.get(ns + "layoutRows") != "4":
        sys.exit(f"Standard symbols page has an invalid row count: {name}")
    if not any(
        row.get(ns + "keyboardMode") == "@+id/mode_symbols"
        for row in symbol_root.findall("Row")
    ):
        sys.exit(f"Standard symbols page has no normal symbol mode: {name}")

for name in (
    "soulkeys_standard_symbols.xml",
    "soulkeys_standard_symbols_shift.xml",
):
    symbol_path = base / "build/work/res/xml" / name
    symbol_root = ET.parse(symbol_path).getroot()
    symbol_row = next(
        row for row in symbol_root.findall("Row")
        if row.get(ns + "keyboardMode") == "@+id/mode_symbols"
    )
    picker_keys = [
        key for key in symbol_row.findall("Key")
        if key.get(ns + "codes") == "@integer/soulkeys_keycode_character_panel"
    ]
    if (len(picker_keys) != 1
            or picker_keys[0].get(ns + "keyLabel") != "Ω"
            or picker_keys[0].get(ns + "keyWidth") != "10%p"):
        sys.exit(f"Standard symbol page is missing its Ω character-picker key: {name}")

for name in (
    "soulkeys_standard_symbols_seventh.xml",
    "soulkeys_standard_symbols_shift_seventh.xml",
):
    symbol_path = base / "build/work/res/xml" / name
    if not symbol_path.is_file():
        sys.exit(f"Missing Standard symbols seventh-row page: {name}")
    symbol_root = ET.parse(symbol_path).getroot()
    bottom_rows = symbol_root.findall("Row")
    if symbol_root.get(ns + "layoutRows") != "5" or not bottom_rows:
        sys.exit(f"Standard symbols seventh-row layout is invalid: {name}")
    require_mode_line_component_row(bottom_rows[-1], f"Standard symbols seventh row {name}")


icon_source = base / "assets/icons/app_icon.jpg"
if not icon_source.is_file():
    sys.exit("Missing the canonical SoulKeys launcher icon source.")
icon_data = icon_source.read_bytes()
if icon_data.startswith(b"\x89PNG\r\n\x1a\n"):
    icon_extension = "png"
elif icon_data.startswith(b"\xff\xd8\xff"):
    icon_extension = "jpg"
else:
    sys.exit("The canonical SoulKeys launcher artwork must be a valid PNG or JPEG image.")
icon_res = base / "build/work/res"
for generated_icon in (
    icon_res / ("drawable-nodpi/soulkeys_launcher." + icon_extension),
    icon_res / ("mipmap-nodpi/ic_launcher." + icon_extension),
):
    if not generated_icon.is_file():
        sys.exit(f"Missing generated launcher icon: {generated_icon.relative_to(base)}")
    if generated_icon.read_bytes() != icon_data:
        sys.exit(f"Generated launcher icon differs from the canonical source: {generated_icon}")

adaptive_icon_path = icon_res / "mipmap-anydpi-v26/ic_launcher.xml"
if not adaptive_icon_path.is_file():
    sys.exit("Missing adaptive SoulKeys launcher icon.")
adaptive_icon = ET.parse(adaptive_icon_path).getroot()
if adaptive_icon.tag != "adaptive-icon":
    sys.exit("Android 8+ launcher icon must use an adaptive-icon resource.")
adaptive_foreground = adaptive_icon.find("foreground")
if adaptive_foreground is None or adaptive_foreground.get(
    "{http://schemas.android.com/apk/res/android}drawable"
) != "@drawable/soulkeys_launcher":
    sys.exit("Adaptive launcher icon does not use the canonical SoulKeys artwork.")
if (icon_res / "mipmap-anydpi/ic_launcher.xml").exists():
    sys.exit("An obsolete non-adaptive launcher icon can override the canonical artwork.")
if (icon_res / "drawable/ic_launcher_foreground.xml").exists():
    sys.exit("The obsolete vector launcher foreground was not removed.")

manifest_path = base / "build/work/AndroidManifest.xml"
if not manifest_path.is_file():
    sys.exit("Missing prepared Android manifest.")
manifest = ET.parse(manifest_path).getroot()
application = manifest.find("application")
if application is None or application.get("{http://schemas.android.com/apk/res/android}icon") != "@mipmap/ic_launcher":
    sys.exit("Android manifest is not using the generated SoulKeys launcher icon.")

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
if default_visible.intersection({"brand", "mode", "status", "language"}):
    sys.exit("The default mode line must not show a brand/mode icon, READY state or language icon.")
if not {"engine", "detail", "selection", "search", "prefix",
        "modifiers", "position", "suggestions"}.issubset(default_visible):
    sys.exit("The default mode line must expose its live contextual components.")
preset_default_match = re.search(
    r'DEFAULT_VISIBLE\s*=\s*"([^"]+)"', mode_line_presets_source
)
if preset_default_match is None or set(preset_default_match.group(1).split(",")).intersection(
        {"brand", "mode", "status", "language"}):
    sys.exit("The default Phosphor preset must preserve the icon-free, status-free layout.")

preset_count = sum(
    1 for line in mode_line_presets_source.splitlines()
    if line.lstrip().startswith('p("')
)
if preset_count < 27:
    sys.exit("The mode-line preset catalogue must contain at least 27 complete presets.")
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
