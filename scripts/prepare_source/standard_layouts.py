"""Standard and alternate keyboard layout transformations."""

from .common import *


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
            # Period is printable punctuation, not a modifier/function key.
            # Remove the upstream modifier state and popup glyph so it receives
            # the same normal keycap surface as letters and other characters.
            for attribute in ("isModifier", "isSticky", "isRepeatable", "keyIcon", "iconPreview"):
                period.attrib.pop(keyboard_attr(attribute), None)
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
        if (mFullMode == 1) {
            return new KeyboardId(KBD_COMPACT_FN, KEYBOARDMODE_SYMBOLS, true, hasVoice);
        } else if (mFullMode == 2) {
            return new KeyboardId(KBD_FULL_FN, KEYBOARDMODE_SYMBOLS, true, hasVoice);
        }
        return new KeyboardId(KBD_SYMBOLS,""",
        """    private KeyboardId makeSymbolsId(boolean hasVoice) {
        if (isStandardLayout()) {
            return new KeyboardId(standardSymbolsXml(false), KEYBOARDMODE_SYMBOLS, false, hasVoice);
        }
        if (mFullMode == 1) {
            return new KeyboardId(R.xml.kbd_compact_fn_seventh, KEYBOARDMODE_SYMBOLS, true, hasVoice);
        } else if (mFullMode == 2) {
            return new KeyboardId(R.xml.kbd_full_fn_seventh, KEYBOARDMODE_SYMBOLS, true, hasVoice);
        }
        return new KeyboardId(R.xml.kbd_symbols_seventh,""",
        "Standard and Terminal symbol page routing",
    )
    source = replace_once(
        source,
        """    private KeyboardId makeSymbolsShiftedId(boolean hasVoice) {
        if (mFullMode > 0)
            return null;
        return new KeyboardId(KBD_SYMBOLS_SHIFT,""",
        """    private KeyboardId makeSymbolsShiftedId(boolean hasVoice) {
        if (isStandardLayout()) {
            return new KeyboardId(standardSymbolsXml(true), KEYBOARDMODE_SYMBOLS, false, hasVoice);
        }
        if (mFullMode > 0)
            return null;
        return new KeyboardId(R.xml.kbd_symbols_shift_seventh,""",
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
        """                        isStandardLayout() ? standardSymbolsXml(false) : R.xml.kbd_symbols_seventh,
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
                    hasVoiceButton(id.mXml == R.xml.kbd_symbols
                            || id.mXml == R.xml.kbd_symbols_seventh || standardSymbols), mHasVoice);""",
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
        """        } else if (SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)) {
            mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary);
            mSymbolsShiftedId = makeSymbolsShiftedId(mHasVoice && !mVoiceOnPrimary);
            mKeyboards.clear();
            setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);
            mInputMethodService.updateSoulKeysModeLine();""",
        """        } else if (SoulKeysPreferences.KEYBOARD_LAYOUT.equals(key)) {
            mSymbolsId = makeSymbolsId(mHasVoice && !mVoiceOnPrimary);
            mSymbolsShiftedId = makeSymbolsShiftedId(mHasVoice && !mVoiceOnPrimary);
            mKeyboards.clear();
            setKeyboardMode(mMode, mImeOptions, mHasVoice, mIsSymbols);
            mInputMethodService.updateSoulKeysModeLine();""",
        "Keyboard layout preference listener",
    )

    helper = """    private boolean isStandardLayout() {
        return SoulKeysPreferences.getKeyboardLayout(
                PreferenceManager.getDefaultSharedPreferences(mInputMethodService))
                == SoulKeysModes.KeyboardLayout.STANDARD;
    }

    private int standardKeyboardXml() {
        return R.xml.soulkeys_standard_seventh;
    }

    private int standardSymbolsXml(boolean shifted) {
        return shifted ? R.xml.soulkeys_standard_symbols_shift_seventh
                : R.xml.soulkeys_standard_symbols_seventh;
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
