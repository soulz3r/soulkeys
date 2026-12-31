"""IME editor-command source preparation."""
from .common import *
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
    private String mSoulKeysInputIdentity = "";
    private boolean mSoulKeysTerminalAppSession;
    private boolean mSoulKeysTerminalReadlineAllowed = true;
    private boolean mSoulKeysTerminalSuggestionsAllowed = true;
    private final String[] mSoulKeysWordSuggestionSlots =
            new String[SoulKeysModeLineSuggestionSlots.SLOT_COUNT];
    private final SoulKeysModeLineSuggestionHistory mSoulKeysSuggestionHistory =
            new SoulKeysModeLineSuggestionHistory();
    private int mSoulKeysWordSuggestionCount;
    private boolean mSoulKeysWordSuggestionIsNextWord;
    private String mSoulKeysNextWordContext = "";
    private String mSoulKeysWordSuggestionPrefix = "";
    private int mSoulKeysAcceptedSuggestionIndex = -1;
    private float mSoulKeysSuggestionAcceptProgress = 1.0f;
    private android.animation.ValueAnimator mSoulKeysSuggestionAcceptanceAnimator;
    private final SoulKeysModeLineSuggestionPresses mSoulKeysSuggestionPresses =
            new SoulKeysModeLineSuggestionPresses();
    private int mSoulKeysPressedSuggestionMask;
    private SoulKeysModeLine.Display mSoulKeysPendingSuggestionReleaseDisplay;
    private int mSoulKeysPendingSuggestionReleaseSlot = -1;
    private long mSoulKeysGlobePressStartedAtMs = 0L;
    private boolean mSoulKeysLayoutPressArmed;
    private boolean mSoulKeysLayoutLongPressTriggered;
    private long mSoulKeysLayoutPressStartedAtMs;
    private long mSoulKeysLayoutPressReleasedAtMs;
    private final android.os.Handler mSoulKeysLayoutPressHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable mSoulKeysLayoutLongPressRunnable = new Runnable() {
        @Override public void run() {
            if (!mSoulKeysLayoutPressArmed) return;
            mSoulKeysLayoutLongPressTriggered = true;
            showSoulKeysEditorEnginePicker();
        }
    };
    private String mSoulKeysKillBuffer = "";
    private final SoulKeysEmacsEngine mSoulKeysEmacsEngine = new SoulKeysEmacsEngine();
    private final SoulKeysEmacsCommandExecutor mSoulKeysEmacsCommandExecutor =
            new SoulKeysEmacsCommandExecutor();
    private final SoulKeysVimCommandExecutor mSoulKeysVimCommandExecutor =
            new SoulKeysVimCommandExecutor();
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
    if text.count(start_anchor) != 1:
        fail("Could not locate LatinIME input-view editor metadata")
    text = text.replace(start_anchor, start_anchor)

    input_start_anchor = '''    @Override
    public void onStartInputView(EditorInfo attribute, boolean restarting) {'''
    input_start_method = """    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        SharedPreferences soulKeysPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(soulKeysPreferences);
        boolean nextTerminalAppSession = attribute != null
                && SoulKeysTerminalAppPolicy.isTerminalApp(
                        attribute.packageName, attribute.inputType);
        boolean nextTerminalReadlineAllowed = SoulKeysTerminalAppPolicy.isReadlineAllowed(
                nextTerminalAppSession,
                SoulKeysPreferences.getBoolean(soulKeysPreferences,
                        SoulKeysTerminalAppPolicy.ALLOW_READLINE_KEY, false));
        boolean nextTerminalSuggestionsAllowed =
                SoulKeysTerminalAppPolicy.areSuggestionsAllowed(
                        nextTerminalAppSession,
                        SoulKeysPreferences.getBoolean(soulKeysPreferences,
                                SoulKeysTerminalAppPolicy.ALLOW_SUGGESTIONS_KEY, false));
        String nextEditorMode = SoulKeysTerminalAppPolicy.effectiveEditorMode(
                nextTerminalAppSession, nextTerminalReadlineAllowed,
                SoulKeysPreferences.getLegacyEditorMode(soulKeysPreferences));
        mSoulKeysTerminalAppSession = nextTerminalAppSession;
        mSoulKeysTerminalReadlineAllowed = nextTerminalReadlineAllowed;
        mSoulKeysTerminalSuggestionsAllowed = nextTerminalSuggestionsAllowed;
        setCandidatesViewShown(isPredictionOn());
        if (!nextTerminalSuggestionsAllowed) {
            mPredicting = false;
            clearSoulKeysModeLineWordSuggestions();
        }
        String nextInputIdentity = attribute == null ? ""
                : String.valueOf(attribute.packageName) + ":"
                        + attribute.fieldId + ":" + attribute.inputType + ":"
                        + String.valueOf(attribute.fieldName) + ":"
                        + nextTerminalAppSession + ":" + nextTerminalReadlineAllowed + ":"
                        + nextTerminalSuggestionsAllowed;
        boolean sameEditorSession = restarting
                && nextInputIdentity.equals(mSoulKeysInputIdentity)
                && nextEditorMode.equals(mSoulKeysEditorMode);
        if (!sameEditorSession) {
            mSoulKeysEditorMode = nextEditorMode;
            mSoulKeysInputIdentity = nextInputIdentity;
            mSoulKeysGlobePressStartedAtMs = 0L;
            mSoulKeysKillBuffer = "";
            mSoulKeysEmacsEngine.clear();
            mSoulKeysEmacsCommandExecutor.reset();
            mSoulKeysVimCommandExecutor.reset();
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
            mSoulKeysSuggestionHistory.clear();
            clearSoulKeysModeLineWordSuggestions();
            clearSoulKeysModeLineSuggestionPresses();
            clearSoulKeysSuggestionAcceptance();
        }
    }

"""
    if text.count(input_start_anchor) != 1:
        fail("Could not locate LatinIME input-view lifecycle callback")
    text = text.replace(input_start_anchor, input_start_method + input_start_anchor)

    finish_input_anchor = """    public void onFinishInput() {
        super.onFinishInput();"""
    finish_input_new = """    public void onFinishInput() {
        finishSoulKeysVimSession();
        super.onFinishInput();
        mSoulKeysEmacsCommandExecutor.reset();
        mSoulKeysVimCommandExecutor.reset();
        mSoulKeysInputController.resetSession();
        mSoulKeysInputIdentity = "";
        mSoulKeysSuggestionHistory.clear();
        clearSoulKeysModeLineWordSuggestions();
        clearSoulKeysModeLineSuggestionPresses();
        mSoulKeysGlobePressStartedAtMs = 0L;
        syncSoulKeysModifiers();"""
    if text.count(finish_input_anchor) != 1:
        fail("Could not reset the normalized input session when editor input finishes")
    text = text.replace(finish_input_anchor, finish_input_new)

    finish_view_anchor = """    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);"""
    finish_view_new = """    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        clearSoulKeysModeLineSuggestionPresses();
        // The view can hide while the same editor session remains active.
        // Clear transient modifiers, but preserve Vim mode, parser and undo state.
        mSoulKeysInputController.resetSession();
        mSoulKeysGlobePressStartedAtMs = 0L;
        mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable);
        mSoulKeysLayoutPressArmed = false;
        mSoulKeysLayoutLongPressTriggered = false;
        mSoulKeysLayoutPressStartedAtMs = 0L;
        mSoulKeysLayoutPressReleasedAtMs = 0L;
        syncSoulKeysModifiers();
        updateSoulKeysModeLine();"""
    if text.count(finish_view_anchor) != 1:
        fail("Could not reset the normalized input session when the keyboard view closes")
    text = text.replace(finish_view_anchor, finish_view_new)

    method = load_template_fragments("editor_mode")
    suggestion_setter_anchor = """        if (mCandidateView != null) {
            mCandidateView.setSuggestions(suggestions, completions,
                    typedWordValid, haveMinimalSuggestion);
        }
    }

    private void updateSuggestions() {"""
    suggestion_setter_new = """        if (mCandidateView != null) {
            mCandidateView.setSuggestions(suggestions, completions,
                    typedWordValid, haveMinimalSuggestion);
        }
        updateSoulKeysModeLineWordSuggestions(suggestions);
    }

    private void updateSuggestions() {"""
    if text.count(suggestion_setter_anchor) != 1:
        fail("Could not connect the upstream candidate-list lifecycle")
    text = text.replace(suggestion_setter_anchor, suggestion_setter_new)

    stale_candidate_anchor = """            mComposing.setLength(0);
            mPredicting = false;
            postUpdateSuggestions();"""
    if text.count(stale_candidate_anchor) != 1:
        fail("Could not locate cursor-driven prediction invalidation")
    text = text.replace(stale_candidate_anchor, """            clearSoulKeysModeLineWordSuggestions();
            mComposing.setLength(0);
            mPredicting = false;
            postUpdateSuggestions();""")

    soft_press_anchor = """        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher
                .hasDistinctMultitouch();"""
    soft_press_new = """        LatinKeyboardView pressedInputView = mKeyboardSwitcher == null
                ? null : mKeyboardSwitcher.getInputView();
        if (pressedInputView == null || pressedInputView.getKeyboard() == null) return;
        if (mKeyboardSwitcher.isVibrateAndSoundFeedbackRequired()) {
            vibrate();
            playKeyClick(primaryCode);
        }
        if (primaryCode == SoulKeysModes.keyCodeForModeLineComponent(
                SoulKeysModeLine.ComponentId.LANGUAGE)) {
            mSoulKeysGlobePressStartedAtMs = android.os.SystemClock.uptimeMillis();
        }
        SoulKeysModeLine.ComponentId pressedModeLineComponent =
                SoulKeysModes.modeLineComponentForKeyCode(primaryCode);
        if (pressedModeLineComponent == SoulKeysModeLine.ComponentId.MODE) {
            mSoulKeysLayoutPressArmed = true;
            mSoulKeysLayoutLongPressTriggered = false;
            mSoulKeysLayoutPressStartedAtMs = android.os.SystemClock.uptimeMillis();
            mSoulKeysLayoutPressReleasedAtMs = 0L;
            mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable);
            mSoulKeysLayoutPressHandler.postDelayed(mSoulKeysLayoutLongPressRunnable,
                    android.view.ViewConfiguration.getLongPressTimeout());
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
    soft_release_new = """        LatinKeyboardView releasedInputView = mKeyboardSwitcher == null
                ? null : mKeyboardSwitcher.getInputView();
        Keyboard releasedKeyboard = releasedInputView == null
                ? null : releasedInputView.getKeyboard();
        if (releasedKeyboard instanceof LatinKeyboard) {
            ((LatinKeyboard) releasedKeyboard).keyReleased();
        }
        SoulKeysModeLine.ComponentId releasedModeLineComponent =
                SoulKeysModes.modeLineComponentForKeyCode(primaryCode);
        if (releasedModeLineComponent == SoulKeysModeLine.ComponentId.MODE) {
            mSoulKeysLayoutPressReleasedAtMs = android.os.SystemClock.uptimeMillis();
            mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable);
            mSoulKeysLayoutPressArmed = false;
        }
        mSoulKeysSoftInputAdapter.onRelease(primaryCode, Integer.toString(primaryCode),
                android.os.SystemClock.uptimeMillis(),
                android.view.ViewConfiguration.getDoubleTapTimeout());
        if (isSoulKeysSoftModifier(primaryCode)) {
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            return;
        }
        // vibrate();
        if (mKeyboardSwitcher == null || releasedInputView == null
                || releasedKeyboard == null) {
            mSoulKeysGlobePressStartedAtMs = 0L;
            clearSoulKeysModeLineSuggestionPresses();
            syncSoulKeysModifiers();
            return;
        }
        final boolean distinctMultiTouch = mKeyboardSwitcher.hasDistinctMultitouch();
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
        mSoulKeysGlobePressStartedAtMs = 0L;
        boolean layoutLongPressConsumed = mSoulKeysLayoutLongPressTriggered;
        mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable);
        mSoulKeysLayoutPressArmed = false;
        if (!layoutLongPressConsumed) {
            mSoulKeysLayoutLongPressTriggered = false;
            mSoulKeysLayoutPressStartedAtMs = 0L;
            mSoulKeysLayoutPressReleasedAtMs = 0L;
        }
        clearSoulKeysModeLineSuggestionPresses();
        updateSoulKeysModeLine();
        if (mKeyboardSwitcher != null) mKeyboardSwitcher.onCancelInput();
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
        if ("vim".equals(mSoulKeysEditorMode) && handleSoulKeysVimText(text)) {
            mSoulKeysInputController.consumeLatchedModifiers();
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            mEnteredText = null;
            return;
        }
        if (!"vim".equals(mSoulKeysEditorMode) && (mModCtrl || mModAlt)
                && Character.codePointCount(text, 0, text.length()) == 1) {
            int primaryCode = Character.codePointAt(text, 0);
            if (handleSoulKeysEditorCommand(primaryCode)) {
                mSoulKeysInputController.consumeLatchedModifiers();
                syncSoulKeysModifiers();
                updateSoulKeysModeLine();
                if (mKeyboardSwitcher != null) mKeyboardSwitcher.onKey(primaryCode);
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
        LatinKeyboardView activeInputView = mKeyboardSwitcher == null
                ? null : mKeyboardSwitcher.getInputView();
        if (activeInputView == null || activeInputView.getKeyboard() == null) {
            mSoulKeysGlobePressStartedAtMs = 0L;
            clearSoulKeysModeLineSuggestionPresses();
            return;
        }
        SoulKeysModeLine.ComponentId modeLineComponent =
                SoulKeysModes.modeLineComponentForKeyCode(primaryCode);
        if (modeLineComponent != null) {
            if (modeLineComponent == SoulKeysModeLine.ComponentId.MODE) {
                long pressedAt = mSoulKeysLayoutPressStartedAtMs;
                long completedAt = mSoulKeysLayoutPressReleasedAtMs > 0L
                        ? mSoulKeysLayoutPressReleasedAtMs
                        : android.os.SystemClock.uptimeMillis();
                boolean longPressTriggered = mSoulKeysLayoutLongPressTriggered
                        || (pressedAt > 0L
                                && completedAt - pressedAt
                                        >= android.view.ViewConfiguration.getLongPressTimeout());
                if (longPressTriggered && !mSoulKeysLayoutLongPressTriggered) {
                    showSoulKeysEditorEnginePicker();
                }
                mSoulKeysLayoutPressHandler.removeCallbacks(mSoulKeysLayoutLongPressRunnable);
                mSoulKeysLayoutPressArmed = false;
                mSoulKeysLayoutLongPressTriggered = false;
                mSoulKeysLayoutPressStartedAtMs = 0L;
                mSoulKeysLayoutPressReleasedAtMs = 0L;
                if (!longPressTriggered) {
                    toggleSoulKeysKeyboardLayout();
                }
            } else if (modeLineComponent == SoulKeysModeLine.ComponentId.LANGUAGE) {
                long pressedAt = mSoulKeysGlobePressStartedAtMs;
                mSoulKeysGlobePressStartedAtMs = 0L;
                long pressDuration = pressedAt <= 0L ? 0L
                        : android.os.SystemClock.uptimeMillis() - pressedAt;
                if (pressDuration >= android.view.ViewConfiguration.getLongPressTimeout()) {
                    showInputMethodPicker();
                } else {
                    openSoulKeysSettingsPage(
                            SoulKeysSettingsActivity.PAGE_KEYBOARD_MODE_LINE);
                }
            } else if (modeLineComponent == SoulKeysModeLine.ComponentId.SUGGESTIONS) {
                SoulKeysModeLine.Display pressedDisplay =
                        mSoulKeysPendingSuggestionReleaseDisplay;
                int pressedSlot = mSoulKeysPendingSuggestionReleaseSlot;
                mSoulKeysPendingSuggestionReleaseDisplay = null;
                mSoulKeysPendingSuggestionReleaseSlot = -1;
                int suggestionIndex = getSoulKeysModeLineSuggestionIndex(x);
                SoulKeysModeLine.Display currentDisplay =
                        getSoulKeysModeLineSuggestionDisplay();
                if (suggestionIndex >= 0 && suggestionIndex == pressedSlot
                        && pressedDisplay != null && currentDisplay != null
                        && android.text.TextUtils.equals(
                                pressedDisplay.componentText(
                                        SoulKeysModeLine.ComponentId.SUGGESTIONS),
                                currentDisplay.componentText(
                                        SoulKeysModeLine.ComponentId.SUGGESTIONS))
                        && executeSoulKeysModeLineSuggestion(suggestionIndex)) {
                    animateSoulKeysSuggestionAcceptance(suggestionIndex);
                }
            } else {
                executeSoulKeysModeLineComponentAction(modeLineComponent);
            }
            updateSoulKeysModeLine();
            return;
        }
        if (isSoulKeysSoftModifier(primaryCode)) {
            updateSoulKeysModeLine();
            if (mKeyboardSwitcher != null) mKeyboardSwitcher.onKey(primaryCode);
            syncSoulKeysModifiers();
            updateSoulKeysModeLine();
            mEnteredText = null;
            return;
        }
        syncSoulKeysModifiers();
        boolean soulKeysCommandHandled = safeHandleSoulKeysEditorCommand(primaryCode);
        mSoulKeysInputController.consumeLatchedModifiers();
        syncSoulKeysModifiers();
        if (soulKeysCommandHandled) {
            updateSoulKeysModeLine();
            if (mKeyboardSwitcher != null) mKeyboardSwitcher.onKey(primaryCode);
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
    text = text.replace(ctrl_anchor, """        if (mKeyboardSwitcher != null) mKeyboardSwitcher.setCtrlIndicator(val);
        mModCtrl = val;
        if (!val) mSoulKeysInputController.clearControlLatch();
        updateSoulKeysModeLine();
    }""")

    alt_anchor = """        mKeyboardSwitcher.setAltIndicator(val);
        mModAlt = val;
    }"""
    if text.count(alt_anchor) != 1:
        fail("Could not locate generated Alt modifier state")
    text = text.replace(alt_anchor, """        if (mKeyboardSwitcher != null) mKeyboardSwitcher.setAltIndicator(val);
        mModAlt = val;
        if (!val) mSoulKeysInputController.clearMetaLatch();
        updateSoulKeysModeLine();
    }""")

    input_view_ready_anchor = """        checkReCorrectionOnStart();"""
    if text.count(input_view_ready_anchor) != 1:
        fail("Could not locate completed input-view setup before rendering the mode line")
    text = text.replace(
        input_view_ready_anchor,
        input_view_ready_anchor + """
        syncSoulKeysModifiers();
        updateSoulKeysModeLine();""",
    )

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
