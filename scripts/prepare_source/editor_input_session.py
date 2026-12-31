"""Input-session lifecycle fragment for the prepared LatinIME class."""


def build_input_start_method() -> str:
    return """    @Override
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
