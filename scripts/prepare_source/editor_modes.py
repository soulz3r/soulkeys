"""editor modes source transformations."""

from .common import *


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
    class_anchor = """public class LatinIME extends InputMethodService implements
        ComposeSequencing,
        LatinKeyboardBaseView.OnKeyboardActionListener,
        SharedPreferences.OnSharedPreferenceChangeListener {"""
    if text.count(class_anchor) != 1:
        fail("Could not add normalized soft-repeat listener to LatinIME")
    text = text.replace(
        class_anchor,
        """public class LatinIME extends InputMethodService implements
        ComposeSequencing,
        LatinKeyboardBaseView.OnKeyboardActionListener,
        SharedPreferences.OnSharedPreferenceChangeListener,
        PointerTracker.OnRepeatKeyListener {""",
    )
    field_anchor = '    private static final String PREF_VOICE_MODE = "voice_mode";'
    field_add = field_anchor + '''
    // SoulKeys editor mode is stored by the SoulKeys launcher/settings screen.
    private String mSoulKeysEditorMode = "default";
    private String mSoulKeysKillBuffer = "";
    private final SoulKeysEmacsEngine mSoulKeysEmacsEngine = new SoulKeysEmacsEngine();
    private final SoulKeysEmacsCommandExecutor mSoulKeysEmacsCommandExecutor =
            new SoulKeysEmacsCommandExecutor();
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
        mSoulKeysEmacsCommandExecutor.reset();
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

    finish_input_anchor = """    public void onFinishInput() {
        super.onFinishInput();"""
    finish_input_new = """    public void onFinishInput() {
        super.onFinishInput();
        mSoulKeysEmacsCommandExecutor.reset();
        mSoulKeysInputController.resetSession();
        syncSoulKeysModifiers();"""
    if text.count(finish_input_anchor) != 1:
        fail("Could not reset the normalized input session when editor input finishes")
    text = text.replace(finish_input_anchor, finish_input_new)

    finish_view_anchor = """    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);"""
    finish_view_new = """    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        mSoulKeysEmacsCommandExecutor.reset();
        mSoulKeysInputController.resetSession();
        syncSoulKeysModifiers();"""
    if text.count(finish_view_anchor) != 1:
        fail("Could not reset the normalized input session when the keyboard view closes")
    text = text.replace(finish_view_anchor, finish_view_new)

    method = load_template_fragments("editor_mode")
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
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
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
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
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
