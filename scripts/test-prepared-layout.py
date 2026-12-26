#!/usr/bin/env python3
"""Verify the prepared compact keyboard keeps slash and backslash distinct."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

base = Path(__file__).resolve().parents[1]

prepare_source_package = base / "scripts/prepare_source"
prepare_source = prepare_source
for prepare_path in sorted(prepare_source_package.rglob("*.py")):
    prepare_source += "\n" + prepare_path.read_text(encoding="utf-8")
for template_path in sorted(
        (prepare_source_package / "templates" / "editor_mode").glob("*.javafrag")):
    prepare_source += "\n" + template_path.read_text(encoding="utf-8")
root = base / "build/work/res/xml/kbd_compact.xml"
if not root.is_file():
    sys.exit("Missing prepared compact keyboard. Run ./build.sh --no-serve first.")

ns = "{http://schemas.android.com/apk/res-auto}"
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
if any(key.get(ns + "codes") == "@integer/soulkeys_keycode_mode_line" for key in keys):
    sys.exit("Compact default must render the status on the Space key, not a separate key.")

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
if not seventh_path.is_file():
    sys.exit("Missing the seventh-row mode-line layout.")
seventh = ET.parse(seventh_path).getroot()
seventh_rows = [node for node in seventh if node.tag == "Row"]
if len(seventh_rows) != 7 or seventh.get(ns + "layoutRows") != "7":
    sys.exit("Full mode-line layout must contain seven keyboard rows.")
top_keys = list(seventh_rows[0].findall("Key"))
if len(top_keys) != 1 or top_keys[0].get(ns + "codes") != "@integer/soulkeys_keycode_mode_line":
    sys.exit("Seventh row must contain exactly one dedicated mode-line display.")
if top_keys[0].get(ns + "keyWidth") != "100%p" or top_keys[0].get(ns + "isModifier") != "true":
    sys.exit("Seventh-row mode line must span the row and remain display-only.")
if seventh_rows[0].get(ns + "keyHeight") != "30dp":
    sys.exit("Seventh-row mode line height must be increased to 30dp.")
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
standard_mode_keys = standard_seventh_rows[0].findall("Key")
if (standard_seventh_rows[0].get(ns + "keyHeight") != "30dp"
        or len(standard_mode_keys) != 1
        or standard_mode_keys[0].get(ns + "codes") != "@integer/soulkeys_keycode_mode_line"
        or standard_mode_keys[0].get(ns + "keyWidth") != "100%p"):
    sys.exit("Standard QWERTY dedicated mode-line row has invalid geometry or key output.")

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
    top_rows = symbol_root.findall("Row")
    if (symbol_root.get(ns + "layoutRows") != "5"
            or not top_rows
            or top_rows[0].get(ns + "keyHeight") != "30dp"
            or len(top_rows[0].findall("Key")) != 1
            or top_rows[0].find("Key").get(ns + "codes")
                != "@integer/soulkeys_keycode_mode_line"):
        sys.exit(f"Standard symbols seventh-row mode-line geometry is invalid: {name}")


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
emacs_logo = base / "app/src/main/res/drawable/soulkeys_editor_emacs.xml"
emacs_logo_root = ET.parse(emacs_logo).getroot()
if len(emacs_logo_root.findall("path")) != 1:
    sys.exit("The Emacs logo must be a transparent foreground mark without its purple background.")
if "R.drawable.soulkeys_editor_emacs" not in view_source or "boolean emacsIdentity" not in view_source:
    sys.exit("The Emacs mode line must draw the transparent GNU Emacs logo asset.")
if 'boolean readlineIdentity = "READLINE".equals(engine);' not in view_source:
    sys.exit("The Readline mode line must have its own terminal identity.")
readline_identity_start = view_source.find("} else if (readlineIdentity) {")
readline_identity_end = view_source.find("} else {", readline_identity_start + 1)
if (readline_identity_start < 0 or readline_identity_end < readline_identity_start
        or 'canvas.drawText(">_", identity.centerX()' not in view_source[
            readline_identity_start:readline_identity_end]
        or "canvas.drawRoundRect(identity" in view_source[
            readline_identity_start:readline_identity_end]):
    sys.exit("Readline must show a plain terminal prompt mark without a logo badge.")
if 'identityText = "EMACS".equals(engine)' in view_source:
    sys.exit("The Emacs mode line must not replace its logo with a Unicode lambda.")
for marker in (
    "boolean emacsIdentity",
    "emacsLogo.draw(canvas)",
    'Paint.Align.RIGHT',
    'soulKeysModeLinePosition',
    'soulKeysModeLineSuggestions',
    'SoulKeysModeLine.cursorPosition',
    'SoulKeysKeymap.availableBindings',
):
    if marker not in view_source and marker not in (base / "scripts/prepare-source.py").read_text(encoding="utf-8"):
        sys.exit(f"Prepared renderer is missing live mode-line support: {marker}")

keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java").read_text(encoding="utf-8")
readline_keymap_source = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java").read_text(encoding="utf-8")
ime_source = (base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java").read_text(encoding="utf-8")
for marker in (
    "isSoulKeysLanguageControlHit(x)",
    "toggleLanguage(false, true)",
    "new Intent(this, InputLanguageSelection.class)",
    "mLanguageSwitcher.getLocaleCount() > 1",
    "key.soulKeysModeLineLanguage = languageCode",
    "key.soulKeysModeLineLanguageCount = languageCount",
    "compactLanguageModeLine",
    "primaryCode == ' '",
):

    if marker not in ime_source and marker not in (
            base / "scripts/prepare-source.py").read_text(encoding="utf-8"):
        sys.exit(f"The mode-line language control is incomplete: {marker}")

selection_start = ime_source.find("public void onUpdateSelection")
selection_end = ime_source.find("\n    }\n", selection_start)
if selection_start < 0 or selection_end < 0 or "updateSoulKeysModeLine();" not in ime_source[selection_start:selection_end]:
    sys.exit("The existing Android selection callback is not refreshing the mode line.")
default_commands = set(re.findall(r'bind\("[^"]+",\s*"([^"]+)"\)', keymap_source))
for command in sorted(default_commands - {"disabled"}):
    if f'"{command}".equals(command)' not in ime_source and command not in {
        "keyboard-quit", "universal-argument", "digit-argument", "negative-argument"
    }:
        sys.exit(f"Default Emacs binding has no generated execution path: {command}")

readline_commands = set(re.findall(
    r'bind\("[^"]+",\s*"([^"]+)"\)', readline_keymap_source
))
if not readline_commands:
    sys.exit("The Readline preset map must not be empty.")
for command in sorted(readline_commands):
    if f'"{command}".equals(command)' not in ime_source and command not in {
        "keyboard-quit", "negative-argument", "digit-argument"
    }:
        sys.exit(f"Readline binding has no generated execution path: {command}")

if 'SoulKeysReadlineKeymap.defaultBindings()' not in ime_source:
    sys.exit("The generated IME is not selecting the Readline preset map.")
if 'boolean readlineEnabled = "readline".equals(mSoulKeysEditorMode);' not in ime_source:
    sys.exit("The generated IME does not distinguish Readline from Emacs mode.")
if '"unix-word-rubout".equals(command)' not in ime_source:
    sys.exit("Readline Ctrl+W has no whitespace-delimited deletion implementation.")

if 'showSoulKeysBindings()' not in ime_source:
    sys.exit("The C-h b Emacs binding reference is missing from the generated IME.")

if "mSoulKeysSoftInputAdapter.onPress(" not in ime_source:
    sys.exit("The legacy touch renderer is not routed through the normalized soft-input adapter.")
if "mSoulKeysSoftInputAdapter.onRelease(" not in ime_source:
    sys.exit("Touch key release is not routed through the normalized soft-input adapter.")
if "mSoulKeysSoftInputAdapter.cancel()" not in ime_source:
    sys.exit("Touch cancellation is not routed through the normalized soft-input adapter.")
if "mSoulKeysInputController.noteOtherKeyPressed()" not in ime_source:
    sys.exit("Text-backed and hardware inputs must notify the shared controller.")
if "mSoulKeysInputController.consumeLatchedModifiers()" not in ime_source:
    sys.exit("One-shot modifiers must be consumed by the shared controller.")
hardware_dispatch = ime_source.find(
    "handled = handleSoulKeysEditorCommand(primaryCode, hardwareKeyName);")
hardware_consume = ime_source.find(
    "mSoulKeysInputController.consumeLatchedModifiers();", hardware_dispatch)
if hardware_dispatch < 0 or hardware_consume < hardware_dispatch:
    sys.exit("Hardware keys must consume one-shot modifiers after every dispatch.")
touch_dispatch = ime_source.find(
    "boolean soulKeysCommandHandled = handleSoulKeysEditorCommand(primaryCode);")
touch_consume = ime_source.find(
    "mSoulKeysInputController.consumeLatchedModifiers();", touch_dispatch)
if touch_dispatch < 0 or touch_consume < touch_dispatch:
    sys.exit("Touch keys must consume one-shot modifiers even when unbound.")
touch_end = ime_source.find("final boolean distinctMultiTouch", touch_dispatch)
touch_dispatch_source = ime_source[touch_dispatch:touch_end] if (
    touch_dispatch >= 0 and touch_end > touch_dispatch) else ""
if ("mKeyboardSwitcher.onKey(primaryCode);\\n            syncSoulKeysModifiers();"
        not in touch_dispatch_source):
    sys.exit("The touch modifier indicator must be restored from controller state after keyboard dispatch.")
text_start = ime_source.find("public void onText(CharSequence text)")
text_end = ime_source.find("public void onCancel()", text_start + 1)
text_callback = ime_source[text_start:text_end] if text_start >= 0 and text_end > text_start else ""
for marker in (
    "mSoulKeysInputController.noteOtherKeyPressed()",
    "mSoulKeysInputController.consumeLatchedModifiers()",
    "syncSoulKeysModifiers()",
    "if ((mModCtrl || mModAlt)",
    "Character.codePointCount(text, 0, text.length()) == 1",
    "handleSoulKeysEditorCommand(primaryCode)",
    "mKeyboardSwitcher.onKey(primaryCode)",
):
    if marker not in text_callback:
        sys.exit("Text-backed keys must use shared modifier state and consume lifecycle.")
hardware_start = ime_source.find("private boolean handleSoulKeysHardwareKeyDown")
hardware_end = ime_source.find("private boolean handleSoulKeysHardwareKeyUp", hardware_start + 1)
hardware_source = ime_source[hardware_start:hardware_end] if hardware_start >= 0 and hardware_end > hardware_start else ""
if ("mSoulKeysInputController.isControlActive()" not in hardware_source
        or "mSoulKeysInputController.isMetaActive()" not in hardware_source
        or "mSoulKeysInputController.noteOtherKeyPressed()" not in hardware_source
        or "mSoulKeysInputController.consumeLatchedModifiers()" not in hardware_source):
    sys.exit("Hardware command dispatch must use the normalized controller snapshot.")
if ("boolean control = (metaState &" in hardware_source
        or "boolean alt = (metaState &" in hardware_source
        or "boolean meta = (metaState &" in hardware_source):
    sys.exit("Android modifier masks must be normalized at the hardware adapter boundary.")
sync_start = ime_source.find("private void syncSoulKeysModifiers()")
sync_end = ime_source.find("\n    private ", sync_start + 1)
sync_source = ime_source[sync_start:sync_end] if (
    sync_start >= 0 and sync_end > sync_start) else ""
if ("mSoulKeysInputController.isControlActive()" not in sync_source
        or "mSoulKeysInputController.isMetaActive()" not in sync_source
        or "setModCtrl(control)" not in sync_source
        or "setModAlt(meta)" not in sync_source):
    sys.exit("Modifier indicators must be synchronized from the shared controller snapshot.")
if ("mSoulKeysSoftInputAdapter.onPress(" not in ime_source
        or "mSoulKeysSoftInputAdapter.onRelease(" not in ime_source):
    sys.exit("On-screen modifier press and release are not routed through the adapter.")
if ("android.os.SystemClock.uptimeMillis()" not in ime_source
        or "android.view.ViewConfiguration.getDoubleTapTimeout()" not in ime_source):
    sys.exit("Touch modifier timing must use the monotonic clock and platform double-tap timeout.")
if "mSoulKeysInputState" in ime_source:
    sys.exit("Prepared IME must not own a second modifier-state instance.")
if "mSoulKeysEmacsEngine.dispatch(" not in ime_source:
    sys.exit("Generated IME is not using the shared Emacs dispatcher.")

if "SoulKeysCommandResult handleSoulKeysRegion" not in ime_source:
    sys.exit("Region operations must expose execution outcomes.")

if "mSoulKeysEmacsCommandExecutor.execute(" not in ime_source:
    sys.exit("Emacs commands are not routed through the platform-independent executor.")
if "new SoulKeysEmacsCommandExecutor()" not in ime_source:
    sys.exit("The generated IME does not own a session-scoped Emacs command executor.")
if "SoulKeysCommandResult execution" not in ime_source:
    sys.exit("The generated IME is not consuming explicit Emacs execution outcomes.")
if "handleSoulKeysExecutorSearch(" not in ime_source:
    sys.exit("Incremental Emacs search is not routed through the command executor.")
if "mSoulKeysEmacsCommandExecutor.reset()" not in ime_source:
    sys.exit("The Emacs executor is not reset at input-session boundaries.")

if 'mSoulKeysGotoLinePromptActive' not in ime_source or 'goToSoulKeysLine' not in ime_source:
    sys.exit("The M-g g interactive line-navigation command is missing from the generated IME.")

for marker in (
    'soulkeys_preview_font',
    'soulkeys_preview_text_color',
    'soulkeys_preview_background',
    'soulkeys_preview_position',
    'soulkeys_preview_entry_direction',
    'soulkeys_preview_exit_direction',
    'soulkeys_preview_movement_intensity',
    'soulkeys_preview_scale_intensity',
    'soulkeys_preview_hold_visible',
    'soulkeys_preview_max_duration',
    'soulkeys_preview_offset_x',
    'scheduleMaximumPreviewDismiss',
    'soulPreviewShadow',
    'soulkeys_hint_scale',
    'soulkeys_hint_opacity',
    'soulkeys_hint_offset_y',
):
    if marker not in view_source:
        sys.exit(f"Prepared renderer is missing preview/hint support: {marker}")

for marker in (
    "soulkeys_key_shape",
    "soulkeys_key_fill",
    "soulkeys_key_fill_custom_color",
    "soulkeys_key_shadow",
    "soulkeys_key_label_weight",
    "soulkeys_key_label_alignment",
    "soulkeys_key_label_opacity",
    "soulkeys_hint_weight",
    "soulkeys_hint_color",
    "soulkeys_hint_alignment",
    "soulKeyDrawRadius",
    "soulKeyFillMode",
    "soulKeyBaseFillColor",
    "soulKeyShadowPaint",
    "displayHeight - popupHeight - mWindowY",
    "getWidth() - popupWidth",
    "soulConfiguredLabelColor",
    "soulConfiguredHintColor",
):
    if marker not in view_source:
        sys.exit(f"Prepared renderer is missing keyboard appearance support: {marker}")

pointer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/PointerTracker.java"
if not pointer_path.is_file():
    sys.exit("Missing prepared key repeat tracker.")
pointer_source = pointer_path.read_text(encoding="utf-8")
if "soulkeys_repeat_start_delay" not in pointer_source:
    sys.exit("Initial key repeat delay is not preference-driven.")

if "soulkeys_repeat_interval" not in view_source:
    sys.exit("Key repeat interval is not preference-driven.")

for marker in (
    "interface OnRepeatKeyListener",
    "onKeyRepeat(key.getPrimaryCode())",
    "mIsRepeatableKey && mListener instanceof OnRepeatKeyListener",
):
    if marker not in pointer_source:
        sys.exit(f"Legacy touch repeat is not routed into the normalized controller: {marker}")

activity_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
activity = activity_path.read_text(encoding="utf-8")
for marker in ("PREVIEW APPEARANCE", "PREVIEW POSITION & SIZE",
               "PREVIEW BEHAVIOUR", "ENTRY ANIMATION", "EXIT ANIMATION",
               "MOTION INTENSITY", "INTERRUPTION BEHAVIOUR",
               "soulkeys_preview_entry_direction", "soulkeys_preview_exit_direction",
               "Shift & alternate hints"):
    if marker not in activity:
        sys.exit(f"Settings UI is missing a planned customization section: {marker}")

keyboard_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
if not keyboard_settings.is_file():
    sys.exit("Missing validated keyboard appearance, sound and repeat settings.")
keyboard_settings_source = keyboard_settings.read_text(encoding="utf-8")
for marker in ("soulkeys_hint_font", "soulkeys_hint_scale", "soulkeys_hint_opacity",
               "soulkeys_hint_offset_x", "soulkeys_hint_offset_y"):
    if marker not in keyboard_settings_source:
        sys.exit(f"Profile settings are missing hint typography persistence: {marker}")

profile_store = (base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java").read_text(encoding="utf-8")
for marker in ("SoulKeysKeyboardSettings.captureProfile", "SoulKeysKeyboardSettings.applyProfile",
               "SoulKeysKeyboardSettings.deleteProfile"):
    if marker not in profile_store:
        sys.exit(f"Saved profiles are missing keyboard settings support: {marker}")

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
for marker in ("SoulKeysKeyboardSettings.PROFILE_MAP_KEY", "soulkeys_key_fill",
               "soulkeys_repeat_start_delay",
               "soulkeys_sound_characters", "soulkeys_key_shape"):
    if marker not in backup_source:
        sys.exit(f"Settings backup is missing keyboard settings support: {marker}")

sound_manager_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
sound_manager = sound_manager_path.read_text(encoding="utf-8")
for marker in ("isSoundEventEnabled", "soundCharacters", "soundSpace",
               "soundDelete", "soundEnter", "soundModifiers", "soundFunction"):
    if marker not in sound_manager:
        sys.exit(f"Sound engine is missing per-event control: {marker}")

for marker in (
    "PER-KEY SOUND EVENTS",
    "soulkeys_sound_characters",
    "soulkeys_sound_space",
    "soulkeys_sound_delete",
    "soulkeys_sound_enter",
    "soulkeys_sound_modifiers",
    "soulkeys_sound_function",
    "Initial repeat delay",
    "Repeat interval",
    "QUICK APPEARANCE PRESETS",
    "Terminal contrast",
    "Colors & palettes",
    "Keycap geometry",
    "Key typography",
    "Shift & alternate hints",
    "buildAppearanceDetail",
    "PAGE_APPEARANCE_COLORS",
    "PAGE_APPEARANCE_KEYS",
    "PAGE_APPEARANCE_LABELS",
    "PAGE_APPEARANCE_HINTS",
    "installedVersion()",
    "isAppearancePage(page)",
    "private void showCustomPaletteDialog(String returnPage)",
    "renderPage(currentPage)",
):
    if marker not in activity:
        sys.exit(f"Settings UI is missing a planned 0.0.6 control: {marker}")

for marker in (
    'TextView version = text(installedVersion(), 10, mutedColor());',
    'diagnostics.addView(text("Version  ·  " + installedVersion()',
    'about.addView(text("Version  ·  " + installedVersion()',
    'String report = "SoulKeys " + installedVersion()',
    'intent.putExtra(Intent.EXTRA_TITLE, "soulkeys-settings-" + installedVersion() + ".json");',
):
    if marker not in activity:
        sys.exit(f"Settings version display is not package-driven: {marker}")
for stale_version in ('text("0.0.7", 10, mutedColor())',
                      'Version  ·  0.0.6', 'SoulKeys 0.0.6'):
    if stale_version in activity:
        sys.exit(f"Settings UI still contains a stale version string: {stale_version}")

profile_helper = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreviewSettings.java"
if not profile_helper.is_file():
    sys.exit("Missing validated preview preference/profile helper.")

renderer_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinKeyboardBaseView.java"
if not renderer_path.is_file():
    sys.exit("Missing prepared keyboard mode-line renderer.")
renderer_source = renderer_path.read_text(encoding="utf-8")
for logo in ("soulkeys_editor_emacs.xml", "soulkeys_editor_vim.xml"):
    source_logo = base / "app/src/main/res/drawable" / logo
    generated_logo = base / "build/work/res/drawable" / logo
    if not source_logo.is_file() or not generated_logo.is_file():
        sys.exit(f"Missing bundled editor logo drawable: {logo}")

third_party_assets = base / "app/src/main/assets/third-party"
for license_file in ("EDITOR-LOGOS-NOTICE.txt", "MONKEYTYPE-GPL-3.0.txt", "VIM-LICENSE.txt"):
    if not (third_party_assets / license_file).is_file():
        sys.exit(f"Missing bundled editor logo license material: {license_file}")

settings_activity = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
settings_source = settings_activity.read_text(encoding="utf-8")
for obsolete in ("Function and navigation keys", "Fn, arrows and other utility keys"):
    if obsolete in settings_source:
        sys.exit(f"Obsolete Fn-layer setting is still exposed: {obsolete}")

keyboard_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
backup_settings = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
if "soulkeys_mode_line_layout" not in keyboard_settings.read_text(encoding="utf-8"):
    sys.exit("Mode-line layout must be included in profile persistence.")
if "soulkeys_mode_line_layout" not in backup_settings.read_text(encoding="utf-8"):
    sys.exit("Mode-line layout must be included in settings backup/restore.")

for marker in (
    "drawSoulKeysModeLine",
    "fitSoulKeysModeLineText",
    "SoulKeysTheme.functionBackground(theme)",
    "SoulKeysTheme.pressedBackground(theme)",
    "key.pressed",
    "SoulKeysModes.KEYCODE_MODE_LINE",
    "boolean emacsIdentity",
    "emacsLogo.draw(canvas)",
    "Paint.Align.RIGHT",
    "key.soulKeysModeLineEngine",
    "key.soulKeysModeLinePosition",
    "key.soulKeysModeLineSuggestions",
    "key.soulKeysModeLineLanguage",
    "key.soulKeysModeLineLanguageCount",
    "globeCenterX",
    "canvas.drawCircle(globeCenterX",
    "canvas.drawOval(longitude",
    "canvas.drawText(language, panel.left + 18.0f * unit",
    "identityLeft = panel.left + 33.0f * unit",
    "soulkeys_mode_line_layout",
    "key.hint",
    "key.altHint",
    "stateBlockPaint",
    "statePill",
):
    if marker not in renderer_source:
        sys.exit(f"Prepared mode-line renderer is missing: {marker}")
mode_line_dispatch = renderer_source.find("drawSoulKeysModeLine(canvas")
space_dispatch = renderer_source.find("key.codes[0] == ' '")
ordinary_key_render = renderer_source.find("boolean shouldDrawIcon = true;")
if mode_line_dispatch < 0 or space_dispatch < 0 or ordinary_key_render < mode_line_dispatch:
    sys.exit("Full and compact mode-line rendering must bypass ordinary key-label drawing.")

keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
keymap_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
if not keymap_path.is_file() or not keymap_store_path.is_file():
    sys.exit("Missing the validated keymap resolver or Android preference adapter.")

switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
if not switcher_path.is_file():
    sys.exit("Missing prepared keyboard layout switcher.")
switcher_source = switcher_path.read_text(encoding="utf-8")
for marker in (
    "compactKeyboardXml()",
    "soulkeys_mode_line_layout",
    "R.xml.kbd_compact_seventh",
    "isStandardLayout()",
    "standardKeyboardXml()",
    "standardSymbolsXml(boolean shifted)",
    "SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)",
    "R.xml.soulkeys_standard_seventh",
    "R.xml.soulkeys_standard_symbols_shift_seventh",
    "mFullMode > 0 && !isStandardLayout()",
    "standardSymbols",
    "mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary)",
    "mInputMethodService.updateSoulKeysModeLine()",
):
    if marker not in switcher_source:
        sys.exit(f"Keyboard switcher is missing live mode-line layout support: {marker}")

keyboard_model_path = base / "build/work/java/org/pocketworkstation/pckeyboard/Keyboard.java"
if not keyboard_model_path.is_file():
    sys.exit("Missing the prepared Keyboard.Key mode-line model.")
keyboard_model_source = keyboard_model_path.read_text(encoding="utf-8")
for marker in ("soulKeysModeLineEngine", "soulKeysModeLineLanguage",
               "soulKeysModeLineLanguageCount"):
    if marker not in keyboard_model_source:
        sys.exit(f"Keyboard.Key is missing mode-line metadata: {marker}")

input_language_activity = next(
    (item for item in application.findall("activity")
     if item.get("{http://schemas.android.com/apk/res/android}name")
     == "org.pocketworkstation.pckeyboard.InputLanguageSelection"),
    None)
if input_language_activity is None or input_language_activity.get(
        "{http://schemas.android.com/apk/res/android}exported") != "false":
    sys.exit("The built-in language-selection activity must be available internally.")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared input-method command adapter.")
ime_source = ime_path.read_text(encoding="utf-8")
for marker in (
    "private void reportSoulKeysGuidePracticeCommand(",
    'reportSoulKeysGuidePracticeCommand(ic, command);',
    'ic, "prefix:" + dispatch.pendingPrefix',
    '"com.soulz3r.soulkeys.GUIDE_PRACTICE".equals(editorInfo.privateImeOptions)',
    "handleSoulKeysEditorCommand",
    "SoulKeysModeLine.describe",
    "updateSoulKeysModeLine",
    "public void updateSoulKeysModeLine()",
    "boolean compactModeLine",
    "compactModeLine && code == ' '",
    "!compactModeLine && code == SoulKeysModes.KEYCODE_MODE_LINE",
    "key.soulKeysModeLineEngine = display.label",
    'key.label = "Editor status"',
    "scheduleSoulKeysPrefixExpiry",
    "KEYCODE_MODE_LINE",
    "KEYCODE_CHARACTER_PANEL",
    "showSoulKeysCharacterPanel()",
    "SoulKeysCharacterPanel.labels()",
    "SoulKeysCharacterPanel.characterAt(which)",
    '"capitalize-word".equals(command)',
    '"copy-region".equals(command) || "kill-region".equals(command)',
    '"beginning-of-buffer".equals(command) || "end-of-buffer".equals(command)',
    "SoulKeysEmacsEngine.Dispatch dispatch",
    "mSoulKeysEmacsEngine.dispatch",
    "SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter",
    "mSoulKeysSoftInputAdapter.onPress(",
    "mSoulKeysSoftInputAdapter.onRepeat(",
    "mSoulKeysSoftInputAdapter.onRelease(",
    "PointerTracker.OnRepeatKeyListener",
    "public void onKeyRepeat(int primaryCode)",
    "mSoulKeysInputController.noteOtherKeyPressed()",
    "mSoulKeysInputController.consumeLatchedModifiers()",
    "isSoulKeysSoftModifier(primaryCode)",
    "SoulKeysKeymapStore.customBindings",
    "mSoulKeysEmacsEngine.expire",
    "mSoulKeysEmacsEngine.pending",
    "mSoulKeysEmacsEngine.cancel",
    "mSoulKeysEmacsEngine.clear",
    "beginSoulKeysSearch",
    "updateSoulKeysSearch",
    "performUndo",
    "performRedo",
    "rotate-yank",
    "transpose-chars",
    "transpose-words",
    "exchange-point-and-mark",
    "SoulKeysEditorAdapter",
    "forwardTerminalChord",
    "getSoulKeysCursorOffset",
    "getSoulKeysMarkedText",
    "handleSoulKeysRegion",
    "handleSoulKeysRegionCase",
    "handleSoulKeysHardwareKeyDown",
    "handleSoulKeysHardwareKeyUp",
    "event.getRepeatCount() == 0",
    "event.getDisplayLabel()",
    "hardwareKeyName = \"Delete\"",
    "hardwareKeyName = \"PageUp\"",
    "handleSoulKeysEditorCommand(primaryCode, hardwareKeyName)",
    "getSelectedText(0)",
    "deleteSurroundingText",
    "moveSoulKeysCursorWithSelection",
    "horizontalMoveTarget",
    "ic.setSelection(target, target)",
    "mSoulKeysConsumedHardwareKeys",
    "boolean textRestricted",
):
    if marker not in ime_source:
        sys.exit(f"Prepared editor engine is missing keymap support: {marker}")

input_state_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysInputState.java"
if not input_state_path.is_file():
    sys.exit("Missing the device-independent soft modifier state machine.")
input_state_source = input_state_path.read_text(encoding="utf-8")
for marker in (
    "modifierPressed",
    "modifierReleased",
    "otherKeyPressed",
    "consumeLatchedModifiers",
    "cancelPending",
    "clear",
    "long doubleTapTimeoutMs",
    "boolean doubleTap",
    "controlPressTime",
    "metaPressTime",
    "modifierPressed(int modifier, long eventTimeMs)",
    "controlLocked = doubleTap",
    "metaLocked = doubleTap",
    "if (controlUsed)",
    "if (metaUsed)",
    "controlLatched = false;",
    "metaLatched = false;",
):

    if marker not in input_state_source:
        sys.exit(f"Soft modifier state machine is missing: {marker}")

cancel_pending_start = input_state_source.find("public void cancelPending()")
cancel_method_end = input_state_source.find("public void clear()", cancel_pending_start + 1)
cancel_pending_source = input_state_source[cancel_pending_start:cancel_method_end] if (
    cancel_pending_start >= 0 and cancel_method_end > cancel_pending_start) else ""
if ("controlDown = false;" not in cancel_pending_source
        or "metaDown = false;" not in cancel_pending_source
        or "controlLocked = false;" in cancel_pending_source
        or "metaLocked = false;" in cancel_pending_source):
    sys.exit("Cancelled gestures must clear held state while preserving persistent modifier locks.")

soft_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java"
if not soft_adapter_path.is_file():
    sys.exit("Missing the legacy renderer's normalized input adapter.")
soft_adapter_source = soft_adapter_path.read_text(encoding="utf-8")
for marker in (
    "controller.accept(",
    "SoulKeysInputController.Source.SOFT",
    "modifierFor(keyCode)",
    "public SoulKeysInputController.Result onRepeat(",
    "Action.DOWN, SoulKeysInputController.Source.SOFT",
    "keyName, 1, 0, eventTimeMs",
    "controller.cancel(SoulKeysInputController.Source.SOFT)",
):
    if marker not in soft_adapter_source:
        sys.exit(f"Soft renderer adapter is missing: {marker}")
for callback in ("mSoulKeysSoftInputAdapter.onPress(", "mSoulKeysSoftInputAdapter.onRelease("):
    start = ime_source.find(callback)
    end = ime_source.find(");", start)
    call = ime_source[start:end + 2] if start >= 0 and end >= 0 else ""
    if ("android.os.SystemClock.uptimeMillis()" not in call
            or "android.view.ViewConfiguration.getDoubleTapTimeout()" not in call):
        sys.exit(f"Soft modifier callback must preserve monotonic tap timing: {callback}")
readline_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java"
if not readline_path.is_file():
    sys.exit("Missing prepared Unicode-safe Readline operations.")
readline_source = readline_path.read_text(encoding="utf-8")
for marker in (
    "hasCompleteLineBefore",
    "hasCompleteLineAfter",
    "hasCompleteWordBefore",
    "hasCompleteWordAfter",
    "hasCompleteWhitespaceWordBefore",
    "hasCompleteWhitespaceWordAfter",
):
    if marker not in readline_source:
        sys.exit(f"Readline text-window guard is missing: {marker}")

window_guards = (
    ('if ("beginning-of-line".equals(command))', "hasCompleteLineBefore(before, 2048)"),
    ('if ("end-of-line".equals(command))', "hasCompleteLineAfter(after, 2048)"),
    ('if ("backward-kill-word".equals(command))', "SoulKeysReadline.deleteWordsBefore(before, argument, 2048)"),
    ('if ("kill-word".equals(command))', "SoulKeysReadline.deleteWordsAfter(after, argument, 2048)"),
    ('if ("backward-word".equals(command))', "hasCompleteWordBefore(remaining, remainingWindow)"),
    ('if ("forward-word".equals(command))', "hasCompleteWordAfter(remaining, remainingWindow)"),
    ('if ("transpose-words".equals(command))', "hasCompleteWordBefore(before, 2048)"),
)
for command_marker, guard_marker in window_guards:
    branch = ime_source.find(command_marker)
    if branch < 0 or guard_marker not in ime_source[branch:branch + 1400]:
        sys.exit(f"Surrounding-text truncation guard is missing for {command_marker}")

readline_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java"
readline_source = readline_path.read_text(encoding="utf-8")
for helper_name in (
        "SoulKeysReadlineNavigation.java",
        "SoulKeysReadlineEditing.java",
        "SoulKeysReadlineSearch.java"):
    helper_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard" / helper_name
    readline_source += "\n" + helper_path.read_text(encoding="utf-8")
for marker in (
    "charsToKillLineAfter",
    "charsToKillLineBefore",
    "hasCompleteLineAfter(tail, remainingWindow)",
    "hasCompleteLineBefore(head, remainingWindow)",
    "lineTerminatorWidthAfter",
    "lineTerminatorWidthBefore",
    "deleteCodePointsBefore",
    "deleteCodePointsAfter",
    "deleteWhitespaceWordsBefore",
    "deleteWordsBefore",
    "killToLineStart",
    "deleteIndentation",
    "paragraphRegion",
):
    if marker not in readline_source:
        sys.exit(f"Numeric Emacs kill-line boundary support is missing: {marker}")

word_edit_guards = (
    ("static Edit deleteWhitespaceWordsBefore(", "hasCompleteWhitespaceWordBefore(remaining, remainingWindow)"),
    ("static Edit deleteWhitespaceWordsAfter(", "hasCompleteWhitespaceWordAfter(remaining, remainingWindow)"),
    ("static Edit deleteWordsBefore(", "hasCompleteWordBefore(remaining, remainingWindow)"),
    ("static Edit deleteWordsAfter(", "hasCompleteWordAfter(remaining, remainingWindow)"),
)
for method_marker, guard_marker in word_edit_guards:
    method = readline_source.find(method_marker)
    if method < 0 or guard_marker not in readline_source[method:method + 1800]:
        sys.exit(f"Shared word edit is missing its complete-window guard: {method_marker}")
if "SoulKeysReadline.killLineAfter(after, argument, 2048)" not in ime_source:
    sys.exit("Positive numeric C-k does not use the shared bounded line edit plan.")
if "SoulKeysReadline.killLineBefore(before, argument, 2048)" not in ime_source:
    sys.exit("Negative numeric C-k does not use the shared bounded line edit plan.")
if "charsToKillLineAfter(value, lineCount, maximumCharacters)" not in readline_source:
    sys.exit("Positive numeric C-k edit plan must use the bounded line calculation.")
if "charsToKillLineBefore(value, lineCount, maximumCharacters)" not in readline_source:
    sys.exit("Negative numeric C-k edit plan must use the bounded line calculation.")

region_branch = ime_source.find('if ("copy-region".equals(command) || "kill-region".equals(command))')
if region_branch < 0 or "handleSoulKeysRegion(ic," not in ime_source[
        region_branch:region_branch + 300]:
    sys.exit("Copy/kill-region must use the partial-snapshot-compatible region handler.")
region_handler = ime_source.find("private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill)")
if region_handler < 0:
    sys.exit("Missing the result-based InputConnection region handler.")
region_handler_source = ime_source[region_handler:region_handler + 5200]
for marker in (
    "getSelectedText(0)",
    "getSoulKeysActiveRegion(point)",
    "getSoulKeysMarkedText(ic, region, point)",
    "mLastSelectionStart != mLastSelectionEnd",
    "ic.setSelection(start, end)",
    'ic.commitText("", 1)',
    "SoulKeysCommandResult.EXECUTED",
    "SoulKeysCommandResult.NO_OP",
    "SoulKeysCommandResult.UNSUPPORTED",
    "SoulKeysCommandResult.FAILED",
    "if (!adapter.mayReadText())",
    "mSoulKeysMark = -1;",
):
    if marker not in region_handler_source:
        sys.exit(f"Region handler is missing cross-editor compatibility: {marker}")
active_region = ime_source.find("private SoulKeysReadline.Region getSoulKeysActiveRegion(int point)")
if active_region < 0 or "resolveAbsoluteRegion(mSoulKeysMark, point)" not in ime_source[
        active_region:active_region + 700]:
    sys.exit("Region handling must support both stored marks and native Android selections.")
exchange_branch = ime_source.find('if ("exchange-point-and-mark".equals(command))')
if exchange_branch < 0 or "ic.setSelection(point, mSoulKeysMark)" not in ime_source[
        exchange_branch:exchange_branch + 500]:
    sys.exit("Exchange-point-and-mark must swap the active point and stored mark.")

editor_adapter_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysEditorAdapter.java"
if not editor_adapter_path.is_file():
    sys.exit("Missing the Android host editor adapter.")
editor_adapter = editor_adapter_path.read_text(encoding="utf-8")
for marker in (
    "isTerminalOwned",
    "isSensitive",
    "isPasswordField",
    "editorInfo != null",
    "mayReadText",
    "textBeforeCursor",
    "textAfterCursor",
    "completeText",
    "forwardTerminalChord",
    "EXTRA_SUPPORTS_UNDO",
    "EXTRA_SUPPORTS_REDO",
    "supportsUndo",
    "supportsRedo",
    "performUndo",
    "performRedo",
    "sendControlKey",
    "SoulKeysTerminalForwarder.encode",
):
    if marker not in editor_adapter:
        sys.exit(f"Android host editor adapter is missing capability handling: {marker}")

for marker in (
    "if (handleSoulKeysHardwareKeyDown(keyCode, event)) return true;",
    "if (handleSoulKeysHardwareKeyUp(keyCode)) return true;",
    "boolean control = mSoulKeysInputController.isControlActive();",
    "boolean alt = mSoulKeysInputController.isMetaActive();",
    "if (!control && !alt && !waiting)",
    "mSoulKeysInputController.noteOtherKeyPressed();",
    "mSoulKeysInputController.consumeLatchedModifiers();",
    "syncSoulKeysModifiers();",
    "mSoulKeysConsumedHardwareKeys.add(keyCode);",
):
    if marker not in ime_source:
        sys.exit(f"Hardware Emacs modifier normalization is missing: {marker}")

if "if (editorAdapter.isPasswordField() && !terminalOwned)" not in ime_source:
    sys.exit("Password fields must remain a hard boundary for Emacs commands.")
if "textRestricted ? \"\" : editorAdapter.textBeforeCursor(2048)" not in ime_source:
    sys.exit("No-personalized-learning fields must not read surrounding text.")

forward_word_branch = ime_source.find('if ("forward-word".equals(command))')
if forward_word_branch < 0 or "nextWordEnd(remaining)" not in ime_source[forward_word_branch:forward_word_branch + 1400]:
    sys.exit("Forward-word must land at the end of the next word.")

kill_word_branch = ime_source.find('if ("kill-word".equals(command))')
if kill_word_branch < 0 or "SoulKeysReadline.deleteWordsAfter(after, argument, 2048)" not in ime_source[
        kill_word_branch:kill_word_branch + 700]:
    sys.exit("Kill-word must use the shared, bounded editor-operation helper.")
kill_word_operation = readline_source.find("public static Edit deleteWordsAfter(")
if kill_word_operation < 0 or "nextWordEnd(remaining)" not in readline_source[
        kill_word_operation:kill_word_operation + 1800]:
    sys.exit("Kill-word must stop at the end of the next word without consuming trailing whitespace.")

foundation_test_path = base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java"
if not foundation_test_path.is_file():
    sys.exit("Missing host-JVM editor-operation tests.")
foundation_test_source = foundation_test_path.read_text(encoding="utf-8")
for marker in (
    "assertAllBindingsDispatch",
    "testEditorOperations()",
    "SoulKeysReadline.deleteIndentation(",
    "SoulKeysReadline.paragraphRegion(",
    "SoulKeysReadline.beginningOfSentence(sentenceBefore)",
    "SoulKeysReadline.endOfSentence(sentenceAfter)",
    "sentenceBefore.codePointCount(sentenceStart, sentenceBefore.length())",
    "sentenceAfter.codePointCount(0, sentenceEnd)",
):
    if marker not in foundation_test_source:
        sys.exit(f"Host-JVM release-candidate coverage is missing: {marker}")

for marker in (
    "slow second Ctrl tap",
    "slow second Alt tap",
    "quick second Ctrl key-down must lock Ctrl even if its release is later",
    "quick second Alt tap must lock Alt",
    "tapping locked Ctrl must release it",
    "tapping locked Alt must release it",
    "consumed Ctrl tap must not count toward a later double tap",
    "using a one-shot Ctrl latch for a held chord must consume it on release",
    "using a one-shot Alt latch for a held chord must consume it on release",
    "a locked Ctrl modifier must remain locked after a held chord",
    "a locked Alt modifier must remain locked after a held chord",
    "pointer cancellation must preserve deliberate Ctrl and Alt locks",
    "locked modifiers preserved through cancellation must still unlock on tap",
    "pointer cancellation must clear one-shot modifiers without locks",
    "pointer cancellation must release physically held soft modifiers",
):
    if marker not in foundation_test_source:
        sys.exit(f"Shift-matching Ctrl/Alt modifier regression coverage is missing: {marker}")

unbound_command_branch = ime_source.find(
    "dispatch.status == SoulKeysEmacsEngine.Status.UNBOUND_SEQUENCE")
disabled_command_branch = ime_source.find(
    "dispatch.status == SoulKeysEmacsEngine.Status.DISABLED", unbound_command_branch)
if unbound_command_branch < 0 or disabled_command_branch < unbound_command_branch:
    sys.exit("Explicitly disabled bindings and unbound prefix sequences must be consumed by the shared dispatcher.")

handler_start = ime_source.find("private boolean handleSoulKeysEditorCommand")
password_policy_guard = ime_source.find(
    "if (editorAdapter.isPasswordField() && !terminalOwned)", handler_start)
text_policy_guard = ime_source.find(
    "boolean textRestricted = !terminalOwned && !editorAdapter.mayReadText()", handler_start)
search_state_branch = ime_source.find("if (mSoulKeysSearchActive) {", handler_start)
region_handler_start = ime_source.find(
    "private SoulKeysCommandResult handleSoulKeysRegion(InputConnection ic, boolean kill)")
restricted_region_guard = ime_source.find(
    "if (!adapter.mayReadText())", region_handler_start)
if (handler_start < 0 or password_policy_guard < handler_start
        or text_policy_guard < password_policy_guard
        or search_state_branch < text_policy_guard
        or restricted_region_guard < 0):
    sys.exit("Editor commands must block password fields and gate all text reads before editor operations.")

cursor_helper = ime_source.find("private int getSoulKeysCursorOffset(InputConnection ic)")
cursor_read = ime_source.find("ic.getExtractedText(request, 0)", cursor_helper)
cursor_privacy_guard = ime_source.find("if (!adapter.mayReadText())", cursor_helper)
if (cursor_helper < 0 or cursor_privacy_guard < cursor_helper
        or cursor_read < cursor_privacy_guard):
    sys.exit("Cursor lookup must use cached offsets instead of reading restricted editor text.")

before_text_read = ime_source.find(
    'final String before = textRestricted ? "" : editorAdapter.textBeforeCursor(2048)',
    handler_start)
after_text_read = ime_source.find(
    'final String after = textRestricted ? "" : editorAdapter.textAfterCursor(2048)',
    handler_start)
if before_text_read < text_policy_guard or after_text_read < text_policy_guard:
    sys.exit("Surrounding text must never be requested when the host disallows text access.")

terminal_branch = ime_source.find("if (terminalOwned)")
terminal_forward = ime_source.find("forwardTerminalChord", terminal_branch)
text_read = ime_source.find("textBeforeCursor", terminal_branch)
if terminal_branch < 0 or terminal_forward < terminal_branch or text_read < terminal_forward:
    sys.exit("Terminal chords must be forwarded before any surrounding-text read.")

sequence_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysKeySequence.java"
if not sequence_path.is_file():
    sys.exit("Missing the testable multi-key sequence state machine.")
sequence_source = sequence_path.read_text(encoding="utf-8")
for marker in ("hasPending", "candidate", "begin", "expire", "cancel", "clear"):
    if marker not in sequence_source:
        sys.exit(f"Multi-key sequence state is missing: {marker}")

keymap_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymapStore.java"
keymap_store = keymap_store_path.read_text(encoding="utf-8")
for marker in ("bindingConflict", "resetToPreset", "captureProfile", "applyProfile"):
    if marker not in keymap_store:
        sys.exit(f"Keymap persistence is missing: {marker}")

backup_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsBackup.java"
backup_source = backup_path.read_text(encoding="utf-8")
for marker in ("SoulKeysKeymapStore.PREFERENCES_KEY", "SoulKeysKeymapStore.PROFILE_MAP_KEY"):
    if marker not in backup_source:
        sys.exit(f"Keymap backup/restore is missing: {marker}")

pointer_tracker_path = base / "build/work/java/org/pocketworkstation/pckeyboard/PointerTracker.java"
if not pointer_tracker_path.is_file():
    sys.exit("Missing prepared keyboard pointer tracker.")
pointer_tracker_source = pointer_tracker_path.read_text(encoding="utf-8")
cancel_start = pointer_tracker_source.find("public void onCancelEvent(")
if (cancel_start < 0 or "mListener.onCancel();" not in pointer_tracker_source[
        cancel_start:cancel_start + 1000]):
    sys.exit("Pointer cancellation must reach LatinIME to clear modifier state.")

ime_cancel_start = ime_source.find("public void onCancel()")
ime_cancel_end = ime_source.find("\n    private ", ime_cancel_start + 1)
ime_cancel_source = ime_source[ime_cancel_start:ime_cancel_end] if (
    ime_cancel_start >= 0 and ime_cancel_end > ime_cancel_start) else ""
if "mSoulKeysSoftInputAdapter.cancel();" not in ime_cancel_source:
    sys.exit("Touch cancellation must clear transient modifiers through the shared controller.")
if "mSoulKeysInputController.resetSession();" in ime_cancel_source:
    sys.exit("Pointer cancellation must not reset the complete input session.")

finish_input_start = ime_source.find("public void onFinishInput()")
finish_input_end = ime_source.find("\n    public void onFinishInputView", finish_input_start + 1)
finish_input_source = ime_source[finish_input_start:finish_input_end] if (
    finish_input_start >= 0 and finish_input_end > finish_input_start) else ""
if ("mSoulKeysInputController.resetSession();" not in finish_input_source
        or "syncSoulKeysModifiers();" not in finish_input_source):
    sys.exit("Finishing the editor input must reset held and latched controller state.")

finish_view_start = ime_source.find("public void onFinishInputView(boolean finishingInput)")
finish_view_end = ime_source.find("\n    public ", finish_view_start + 1)
finish_view_source = ime_source[finish_view_start:finish_view_end] if (
    finish_view_start >= 0 and finish_view_end > finish_view_start) else ""
if ("mSoulKeysInputController.resetSession();" not in finish_view_source
        or "syncSoulKeysModifiers();" not in finish_view_source):
    sys.exit("Dismissing the keyboard view must reset held and latched controller state.")

shift_ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not shift_ime_path.is_file():
    sys.exit("Missing prepared input-method Shift handler.")
shift_ime_source = shift_ime_path.read_text(encoding="utf-8")
for marker in (
    "SoulKeysShiftState.afterEditorUpdate",
    "SoulKeysShiftState.stateWhilePressed",
    "SoulKeysShiftState.nextTapState",
    "ViewConfiguration.getDoubleTapTimeout()",
    "mSoulKeysLastShiftTapTime",
    "mSoulKeysShiftPressTime",
):
    if marker not in shift_ime_source:
        sys.exit(f"Prepared Shift behavior is missing: {marker}")
if "nextShiftState(" in shift_ime_source or "getCapsOrShiftLockState()" in shift_ime_source:
    sys.exit("Legacy un-timed Shift state cycling is still present.")

for marker in (
    "hideSoulKeysImeNavigationBar",
    "Build.VERSION.SDK_INT < 30",
    "WindowInsets.Type.captionBar()",
    "WindowInsets.Type.navigationBars()",
    "BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE",
    "View.SYSTEM_UI_FLAG_HIDE_NAVIGATION",
    "View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY",
    "View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION",
    "setSystemUiVisibility(navigationFlags)",
):
    if marker not in ime_source:
        sys.exit(f"Prepared IME is missing Android navigation-bar handling: {marker}")

for marker in (
    "createSoulKeysInputRoot",
    "mSoulKeysSwitcherButtonRequestedVisible",
    "switcherBar",
    "onCustomImeSwitcherButtonRequestedVisible",
    "setSoulKeysInputView",
):
    if marker in ime_source:
        sys.exit(f"Prepared IME unexpectedly recreates a navigation control: {marker}")

if ime_source.count("hideSoulKeysImeNavigationBar();") < 2:
    sys.exit("Prepared IME does not reapply navigation-bar hiding when shown.")

switcher_path = base / "build/work/java/org/pocketworkstation/pckeyboard/KeyboardSwitcher.java"
if not switcher_path.is_file():
    sys.exit("Missing prepared keyboard switcher.")
switcher_source = switcher_path.read_text(encoding="utf-8")
if "setSoulKeysInputView" in switcher_source:
    sys.exit("KeyboardSwitcher references a removed SoulKeys input-view wrapper.")
if "mInputMethodService.setInputView(mInputView);" not in switcher_source:
    sys.exit("KeyboardSwitcher does not attach its input view directly.")

for marker in ("KEYBINDINGS", "addKeybindingEditor", "promptForKeyBinding"):
    if marker not in activity:
        sys.exit(f"Settings UI is missing custom keybinding support: {marker}")

settings_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsActivity.java"
if not settings_path.is_file():
    sys.exit("Missing prepared SoulKeys Settings activity.")
settings_source = settings_path.read_text(encoding="utf-8")
for widget_name in (
        "SoulKeysGuidePracticeEditText.java",
        "SoulKeysControlDeckView.java",
        "SoulKeysThemePreviewView.java",
        "SoulKeysGuideMotionDemoView.java",
        "SoulKeysMotionDemoView.java"):
    widget_path = base / "build/work/java/org/pocketworkstation/pckeyboard" / widget_name
    if not widget_path.is_file():
        sys.exit(f"Missing extracted Settings UI module: {widget_name}")
    settings_source += "\n" + widget_path.read_text(encoding="utf-8")
if '"Readline editing  ·  default"' not in settings_source:
    sys.exit("Settings must identify Readline as the default editing profile.")
home_start = settings_source.find("private void buildHome(LinearLayout root)")
home_end = settings_source.find("\n    private void ", home_start + 1)
if home_start < 0 or home_end < 0:
    sys.exit("Could not inspect the Settings home navigation.")
home_source = settings_source[home_start:home_end]
if 'addDeckTile(fifthRow, "10", "Readline guide"' not in home_source:
    sys.exit("The Settings home page must expose the Readline guide as a visible module.")
if "PAGE_READLINE" not in home_source:
    sys.exit("The Settings home Readline guide tile must open the Readline guide page.")

emacs_keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeymap.java"
readline_keymap_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadlineKeymap.java"
for keymap_path in (emacs_keymap_path, readline_keymap_path):
    if not keymap_path.is_file():
        sys.exit(f"Missing built-in editing keymap: {keymap_path.name}")

built_in_commands = set()
for keymap_path in (emacs_keymap_path, readline_keymap_path):
    keymap_source = keymap_path.read_text(encoding="utf-8")
    built_in_commands.update(re.findall(
        r'bind\([^,\n]*,\s*"([a-z][a-z0-9-]+)"\)', keymap_source))

runtime_commands = set(re.findall(
    r'"([a-z][a-z0-9-]+)"\.equals\(command\)', ime_source))
missing_runtime_commands = sorted(built_in_commands - runtime_commands)
if missing_runtime_commands:
    sys.exit("Built-in keymap commands have no runtime executor: "
             + ", ".join(missing_runtime_commands))

for marker in (
    "private boolean applySoulKeysEdit(",
    "SoulKeysReadline.deleteCodePointsBefore(before, -argument)",
    "SoulKeysReadline.deleteCodePointsAfter(after, argument)",
    "SoulKeysReadline.deleteWhitespaceWordsBefore(before, argument, 2048)",
    "SoulKeysReadline.deleteWordsBefore(before, argument, 2048)",
    "SoulKeysReadline.killLineAfter(after, argument, 2048)",
    "SoulKeysReadline.deleteIndentation(before, after, 2048)",
    "SoulKeysReadline.paragraphRegion(value, point)",
    "SoulKeysReadline.beginningOfSentence(before)",
    "SoulKeysReadline.endOfSentence(after)",
    "before.codePointCount(target, before.length())",
    "after.codePointCount(0, boundary)",
    "if (!\"yank\".equals(command) && !\"rotate-yank\".equals(command))",
    "if (mSoulKeysSearchActive) clearSoulKeysSearch(current, true);",
    "mSoulKeysGotoLinePromptActive = false;",
    "mSoulKeysQuotedInsertActive = false;",
    "mSoulKeysCanRotateYank = false;",
):
    if marker not in ime_source:
        sys.exit(f"Prepared editor runtime is missing an audited behavior: {marker}")

for marker in (
    "addGuideCommandReference",
    "SoulKeysGuidePreview.forCommand(command)",
    "addGuidePrefixCard(root, true)",
    "addGuidePrefixCard(root, false)",
):
    if marker not in settings_source:
        sys.exit(f"Settings guide walkthrough support is missing: {marker}")
for marker in (
    "pageScrollPositions.put(currentPage, settingsScrollView.getScrollY())",
    "scroll.post(() -> scroll.scrollTo(0, restoreScrollY))",
    "soulkeys.settings.scroll_y",
):
    if marker not in settings_source:
        sys.exit(f"Settings navigation does not preserve scroll position: {marker}")

for marker in (
    "addGuideQuickStart(root, true)",
    "addGuideQuickStart(root, false)",
    "private CharSequence guidePreviewContent(",
    "guideTouchInstruction(shortcut)",
    "guideShortcutSteps(shortcut)",
    "private CharSequence guideShortcutKeycaps(String shortcut)",
    'new android.text.SpannableStringBuilder("TAP  ")',
    "NO KEYS  ·  POSITION THE CURSOR",
    "keySequence.setText(guideShortcutKeycaps(",
    '"C-Space"',
    '"C-w"',
    '"C-y"',
    "new SoulKeysGuideMotionDemoView(this, shortcut, command, preview,",
    "this.keyStrokes = guideShortcutSteps(this.shortcut)",
    "private void drawGuideKeySequence(",
    "drawGuideKeySequence(canvas",
    'action = "TAP " + labels.get(activeToken);',
    "boolean isLatched = modifiers.get(i)",
    'if ("Backspace".equalsIgnoreCase(raw)) return "BKSP";',
    'if ("Space".equalsIgnoreCase(raw)) return "SPACE";',
    'canvas.drawText("→", x + separatorWidth * 0.5f,',
    "KEYS RELEASED",
    "progress < 0.64f",
    "ValueAnimator.ofFloat(0.0f, 1.0f)",
    "drawEditorState(canvas, example.before",
    "drawEditorState(canvas, example.after",
    "ANIMATED EDITOR PREVIEW",
    "Play demo  ▶",
    "KEY PRESSES  /  LIVE EDITOR PREVIEW",
    'if ("READLINE".equals(editorMode))',
    'canvas.drawText(">_", (badgeLeft + badgeRight) * 0.5f',
    "drawGuideModeLine(canvas, height - dp(42), height - dp(14)",
    "animator.setRepeatCount(0)",
    "android.animation.AnimatorListenerAdapter",
    "if (animator == animation)",
    "animator.setDuration(Math.max(1L, 2200L * 100L / speed))",
    "autoPlayStarted",
    "canvas.drawText(step, (left + right) * 0.5f",
    "SoulKeysGuidePreview.activeStepNumber(totalTokens, progress)",

    "float right = getWidth() - host.dp(14)",
    "float x = right - contentWidth * scale",
    "drawGuideKeySequence(canvas, host.dp(67), host.dp(58), host.dp(76)",
    "drawEditorState(canvas, example.before, host.dp(88)",
    "getGlobalVisibleRect(visible)",
    "host.dp(190)",
):
    if marker not in settings_source:
        sys.exit(f"Interactive guide keypress teaching support is missing: {marker}")

guide_demo_path = base / "build/work/java/org/pocketworkstation/pckeyboard/SoulKeysGuideMotionDemoView.java"
guide_demo_source = guide_demo_path.read_text(encoding="utf-8")
if "ValueAnimator.INFINITE" in guide_demo_source:
    sys.exit("Guide demos must play once and return to the beginning, not loop forever.")

if settings_source.count("new Button(this)") != 7:
    sys.exit("Every Settings button must be included in shared palette styling.")

for marker in (
    "private android.graphics.drawable.StateListDrawable buttonBackground(",
    "button.setBackgroundTintList(null)",
    "button.setBackground(buttonBackground(normal, pressed, radius, outline))",
    "SoulKeysTheme.functionBackground(currentTheme())",
    "SoulKeysTheme.pressedBackground(currentTheme())",
    "styleSettingsButton(button, primary, 13)",
    "styleSettingsButton(select, selected, 12)",
    "styleSettingsButton(preview, false, 12)",
    "styleSettingsButton(chip, active, 20)",
    "styleSettingsButton(tile, selected, 12)",
    "styleSettingsButton(back, false, 14)",
):
    if marker not in settings_source:
        sys.exit(f"Settings buttons are missing visible palette styling: {marker}")

if "scroll.animate().alpha" in settings_source or "scroll.setAlpha(0.96f)" in settings_source:
    sys.exit("Settings navigation must not fade or slide the entire screen on every rebuild.")
if "scroll.setAlpha(1.0f)" not in settings_source or "scroll.setTranslationY(0.0f)" not in settings_source:
    sys.exit("Settings content must be laid out at its final position without a transition flash.")

if "Standard QWERTY layout" not in settings_source or "Terminal layout" not in settings_source:
    sys.exit("Settings must expose both selectable keyboard layouts.")
if ("SoulKeysPreferences.setKeyboardLayout(" not in settings_source
        or "SoulKeysPreferences.getKeyboardLayout(prefs)" not in settings_source):
    sys.exit("Keyboard layout selection is not persisted independently.")
if "SoulKeysPreferences.setEditorEngine(" not in settings_source:
    sys.exit("Editing engine selection must remain a separate Settings control.")
if ('addTextHeightSlider(size, "Portrait height", "settings_height_portrait")' not in settings_source
        or 'addTextHeightSlider(size, "Landscape height", "settings_height_landscape")' not in settings_source):
    sys.exit("Standard keyboard must retain independent portrait and landscape height controls.")

keyboard_defaults_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysKeyboardSettings.java"
keyboard_defaults = keyboard_defaults_path.read_text(encoding="utf-8")
for marker in (
    'if ("soulkeys_mode_line_layout".equals(key)) return "seventh";',
    'return oneOf(value, "seventh", "seventh", "space");',
    "MODE_LINE_DEFAULT_MIGRATION_KEY",
    "public static void migrateDefaults(SharedPreferences preferences)",
):
    if marker not in keyboard_defaults:
        sys.exit(f"Keyboard settings are missing the seventh-row default/migration: {marker}")

preferences_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysPreferences.java"
preferences_source = preferences_path.read_text(encoding="utf-8")
if "SoulKeysKeyboardSettings.migrateDefaults(preferences);" not in preferences_source:
    sys.exit("Existing installations are not migrated to the seventh-row mode-line default.")

modes_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java"
modes_source = modes_path.read_text(encoding="utf-8")
if "public static EditorEngine defaultEngine()" not in modes_source or "return READLINE;" not in modes_source:
    sys.exit("Readline must be the default editing engine.")
if "SoulKeysModes.EditorEngine.defaultEngine()" not in preferences_source:
    sys.exit("Missing editor-mode preferences must fall back to the Readline default.")
if 'engine == null ? SoulKeysModes.EditorEngine.defaultEngine() : engine' not in preferences_source:
    sys.exit("Resetting the editor engine must use the Readline default.")

sound_manager_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoundManager.java"
sound_manager_source = sound_manager_path.read_text(encoding="utf-8")
for marker in (
    'private String selectedSound = "akko-lavenders";',
    'preferences.getString("soulkeys_sound_pack", "akko-lavenders")',
    'return "akko-lavenders";',
):
    if marker not in sound_manager_source:
        sys.exit(f"Akko Lavenders is not the runtime sound fallback: {marker}")

profile_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfile.java"
profile_source = profile_path.read_text(encoding="utf-8")
for marker in (
    'choose(soundPack, "akko-lavenders"',
    '"akko-lavenders", 65, false, false, true',
):
    if marker not in profile_source:
        sys.exit(f"Default profiles are missing the Akko Lavenders sound pack: {marker}")

profile_store_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfileStore.java"
profile_store_source = profile_store_path.read_text(encoding="utf-8")
if 'preferences.getString("soulkeys_sound_pack", "akko-lavenders")' not in profile_store_source:
    sys.exit("New profile captures do not use Akko Lavenders when no pack is saved.")

settings_defaults = (
    'prefs.getString("soulkeys_sound_pack", "akko-lavenders")',
    'addOptionTiles(modeLine, "soulkeys_mode_line_layout", "seventh"',
    'new String[] {"seventh", "space"}',
    'private String soundFilter = "Mechanical";',
    '"Akko Lavenders is selected when no sound pack has been saved.',
)
for marker in settings_defaults:
    if marker not in settings_source:
        sys.exit(f"Settings UI is missing the new default selection: {marker}")

prepare_source = (base / "scripts/prepare-source.py").read_text(encoding="utf-8")
for marker in (
    "reportSoulKeysGuidePracticeCommand(ic, command);",
    'ic, "prefix:" + dispatch.pendingPrefix',
    'reportSoulKeysGuidePracticeCommand(ic, "keyboard-quit");',
    "GUIDE_PRACTICE_COMMAND",
    "editorInfo.privateImeOptions",
):
    if marker not in prepare_source:
        sys.exit(f"Prepared IME is missing practice command signaling: {marker}")
for marker in (
    "final class SoulKeysGuidePracticeEditText extends EditText",
    "if (trace != null && !suppressSelectionTracking && !inputConnectionOperation)",
    'outAttrs.privateImeOptions = "com.soulz3r.soulkeys.GUIDE_PRACTICE"',
    'trace.recordCommand(data.getString("command"))',
    "firstPracticeTouch = true;",
    "firstPracticeTouch = false;",
    "private String preferredGuideShortcut(",
    "LinkedHashMap<String, String[]> unique",
):
    if marker not in settings_source:
        sys.exit(f"Guide practice UI is missing: {marker}")
practice_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuidePractice.java"
practice_source = practice_path.read_text(encoding="utf-8")
scenario_catalog_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysGuideScenarioCatalog.java"
practice_source += "\n" + scenario_catalog_path.read_text(encoding="utf-8")
for marker in (
    "scenario.expectedCommands",
    "trace.hasExternalSelectionChange()",
    "CheckStatus.COMMAND_MISMATCH",
    '"digit-argument".equals(name) ? "M-4"',
    'sequence.add("prefix:" + prefix.toString());',
):
    if marker not in practice_source:
        sys.exit(f"Guide practice validation is missing: {marker}")
if prepare_source.count('getString("soulkeys_mode_line_layout", "seventh")') != 7:
    sys.exit("Prepared IME layout and mode-line selection/rendering must default to the seventh row.")
for marker in (
    'print("[INFO] Default mode line: dedicated seventh row")',
    "soulkeys_mode_line_layout",
):
    if marker not in prepare_source:
        sys.exit(f"Prepared build setup is missing the seventh-row default: {marker}")

foundation_test = (base / "tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java").read_text(encoding="utf-8")
if '"akko-lavenders".equals(defaults.getSoundPack())' not in foundation_test:
    sys.exit("Host-JVM tests do not assert Akko Lavenders as the default profile sound.")

ime_path = base / "build/work/java/org/pocketworkstation/pckeyboard/LatinIME.java"
if not ime_path.is_file():
    sys.exit("Missing prepared LatinIME source for normalized input-controller checks.")
ime_source = ime_path.read_text(encoding="utf-8")
for marker in (
    "new SoulKeysInputController()",
    "SoulKeysSoftInputAdapter mSoulKeysSoftInputAdapter",
    "mSoulKeysSoftInputAdapter.onPress(",
    "mSoulKeysSoftInputAdapter.onRelease(",
    "mSoulKeysSoftInputAdapter.cancel()",
    "SoulKeysInputController.Source.HARDWARE",
    "mSoulKeysInputController.resetSession()",
    "normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, true)",
    "normalizeSoulKeysHardwareMetaState(event.getMetaState(), keyCode, false)",
    "final boolean controlActive = mSoulKeysInputController.isControlActive()",
):
    if marker not in ime_source:
        sys.exit(f"Prepared IME is missing shared input-controller integration: {marker}")
if "mSoulKeysInputState" in ime_source:
    sys.exit("Prepared IME must not retain a parallel modifier-state owner.")
if "handleSoulKeysSoftModifierPress" in ime_source or "handleSoulKeysSoftModifierRelease" in ime_source:
    sys.exit("Soft modifier transitions must be owned by the soft adapter and shared controller.")

hardware_start = ime_source.find("private boolean handleSoulKeysHardwareKeyDown")
hardware_end = ime_source.find("private boolean handleSoulKeysHardwareKeyUp", hardware_start)
if hardware_start < 0 or hardware_end < 0:
    sys.exit("Prepared IME is missing its hardware input adapter.")
hardware_handler = ime_source[hardware_start:hardware_end]
if ("boolean control = (metaState &" in hardware_handler
        or "boolean alt = (metaState &" in hardware_handler
        or "boolean meta = (metaState &" in hardware_handler):
    sys.exit("Editing command resolution must consume normalized controller state, not Android modifier masks.")

controller_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysInputController.java"
controller_source = controller_path.read_text(encoding="utf-8")
for marker in (
    "enum Action { DOWN, UP, CANCEL }",
    "enum Source { SOFT, HARDWARE }",
    "repeatCount > 0",
    "private final SoulKeysInputState modifiers",
    "hardwareControl",
    "hardwareMeta",
    "consumeLatchedModifiers()",
    "public synchronized void cancel(Source source)",
    "public synchronized void cancelPending()",
    "public synchronized void resetSession()",
):
    if marker not in controller_source:
        sys.exit(f"Shared input controller is missing lifecycle support: {marker}")

soft_adapter_path = base / "app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSoftInputAdapter.java"
soft_adapter_source = soft_adapter_path.read_text(encoding="utf-8")
for marker in (
    "controller.accept(",
    "Source.SOFT",
    "modifierFor(keyCode)",
    "public SoulKeysInputController.Result onRepeat(",
    "keyName, 1, 0, eventTimeMs",
    "controller.cancel(SoulKeysInputController.Source.SOFT)",
):
    if marker not in soft_adapter_source:
        sys.exit(f"Legacy renderer adapter is missing normalized event routing: {marker}")

print("Prepared layout, input controller, seventh-row default, Akko sound default, guide walkthroughs, scroll restoration and IME checks passed.")
