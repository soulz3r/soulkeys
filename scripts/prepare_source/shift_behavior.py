"""Keyboard shift animation preparation."""

from .common import *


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
        "    private long mSoulKeysModeLinePressTime;\n"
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
        mSoulKeysModeLinePressTime = 0L;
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
        + "        if (primaryCode == SoulKeysModes.KEYCODE_MODE_LINE) {\n"
        + "            mSoulKeysModeLinePressTime = SystemClock.uptimeMillis();\n"
        + "            return;\n"
        + "        }\n",
    )

    ime.write_text(source, encoding="utf-8")
