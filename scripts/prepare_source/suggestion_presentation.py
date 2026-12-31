"""Keep the upstream candidate model while routing its visible UI to the mode line."""

from .common import *


def prepare_suggestion_presentation(java_dir: Path) -> None:
    """Suppress the legacy candidate strip when the mode line owns suggestions."""
    ime = java_dir / "org/pocketworkstation/pckeyboard/LatinIME.java"
    text = ime.read_text(encoding="utf-8")

    candidate_strip_anchor = """    private void setCandidatesViewShownInternal(boolean shown,
            boolean needsInputViewShown) {"""
    candidate_strip_new = """    private void setCandidatesViewShownInternal(boolean shown,
            boolean needsInputViewShown) {
        if (isSoulKeysModeLineSuggestionsEnabled()) {
            // Keep CandidateView as the upstream selection-data store, but show
            // suggestions only in the three mode-line buttons.
            if (mCandidateViewContainer == null) onCreateCandidatesView();
            super.setCandidatesViewShown(false);
            return;
        }"""
    if text.count(candidate_strip_anchor) != 1:
        fail("Could not locate the upstream candidate-strip visibility callback")
    text = text.replace(candidate_strip_anchor, candidate_strip_new, 1)

    finish_candidates_anchor = """    public void onFinishCandidatesView(boolean finishingInput) {
        //Log.i(TAG, "onFinishCandidatesView(), mCandidateViewContainer=" + mCandidateViewContainer);
        super.onFinishCandidatesView(finishingInput);
        if (mCandidateViewContainer != null) {
            removeCandidateViewContainer();
        }
    }"""
    finish_candidates_replacement = """    public void onFinishCandidatesView(boolean finishingInput) {
        //Log.i(TAG, "onFinishCandidatesView(), mCandidateViewContainer=" + mCandidateViewContainer);
        super.onFinishCandidatesView(finishingInput);
        if (!isSoulKeysModeLineSuggestionsEnabled()
                && mCandidateViewContainer != null) {
            removeCandidateViewContainer();
        }
    }"""
    if text.count(finish_candidates_anchor) != 1:
        fail("Could not preserve the upstream candidate data store while the mode-line owns suggestions")
    text = text.replace(finish_candidates_anchor, finish_candidates_replacement, 1)

    suggestion_preference_anchor = """        updateKeyboardOptions();
        if (needReload) {"""
    suggestion_preference_replacement = """        boolean suggestionPreferenceChanged =
                SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY.equals(key)
                || SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY.equals(key)
                || key.startsWith("soulkeys_mode_line_component_suggestions_");
        if (SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY.equals(key)) {
            setCandidatesViewShown(isPredictionOn());
        }
        if (suggestionPreferenceChanged) {
            updateSoulKeysModeLineWordSuggestions(
                    mCandidateView == null ? null : mCandidateView.getSuggestions());
        }
        updateKeyboardOptions();
        if (needReload) {"""
    if text.count(suggestion_preference_anchor) != 1:
        fail("Could not connect the mode-line suggestion toggle to the live IME")
    text = text.replace(
        suggestion_preference_anchor, suggestion_preference_replacement, 1)

    candidate_update_anchor = """    private void setSuggestions(List<CharSequence> suggestions,
            boolean completions, boolean typedWordValid,
            boolean haveMinimalSuggestion) {

        if (mIsShowingHint) {
            setCandidatesViewShown(true);
            mIsShowingHint = false;
        }

        if (mCandidateView != null) {
            mCandidateView.setSuggestions(suggestions, completions,
                    typedWordValid, haveMinimalSuggestion);
        }
    }"""
    candidate_update_replacement = """    private void setSuggestions(List<CharSequence> suggestions,
            boolean completions, boolean typedWordValid,
            boolean haveMinimalSuggestion) {

        if (mIsShowingHint) {
            setCandidatesViewShown(true);
            mIsShowingHint = false;
        }

        if (mCandidateView != null) {
            mCandidateView.setSuggestions(suggestions, completions,
                    typedWordValid, haveMinimalSuggestion);
        }
        // CandidateView remains the upstream prediction source; mirror each
        // fresh candidate snapshot into SoulKeys' visible mode-line slots.
        try {
            updateSoulKeysModeLineWordSuggestions(suggestions);
        } catch (RuntimeException | AbstractMethodError failure) {
            android.util.Log.e("SoulKeys", "Mode-line candidate synchronization failed", failure);
        }
    }"""
    if text.count(candidate_update_anchor) != 1:
        fail("Could not connect SoulKeys mode-line slots to the upstream candidate-update callback")
    text = text.replace(candidate_update_anchor, candidate_update_replacement, 1)

    learning_anchor = """    private void checkAddToDictionary(CharSequence suggestion,
            int frequencyDelta, boolean addToBigramDictionary) {
        if (suggestion == null || suggestion.length() < 1)
            return;"""
    learning_replacement = """    private void checkAddToDictionary(CharSequence suggestion,
            int frequencyDelta, boolean addToBigramDictionary) {
        SharedPreferences learningPreferences =
                PreferenceManager.getDefaultSharedPreferences(this);
        if (!learningPreferences.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY, false)) return;
        if (suggestion == null || suggestion.length() < 1)
            return;"""
    if text.count(learning_anchor) != 1:
        fail("Could not gate Hacker's Keyboard automatic word and bigram learning")
    text = text.replace(learning_anchor, learning_replacement, 1)

    prediction_wanted_anchor = """    private boolean isPredictionWanted() {
        return (mShowSuggestions || mSuggestionForceOn) && !suggestionsDisabled();
    }"""
    prediction_wanted_replacement = """    private boolean isSoulKeysModeLineWordPredictionsEnabled() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        return preferences.getBoolean(
                SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY, true)
                && !\"commands\".equals(preferences.getString(
                        SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY, \"contextual\"));
    }

    private boolean isPredictionWanted() {
        boolean soulKeysWordPredictions =
                isSoulKeysModeLineWordPredictionsEnabled();
        return (mShowSuggestions || mSuggestionForceOn || soulKeysWordPredictions)
                && (!suggestionsDisabled() || soulKeysWordPredictions);
    }"""
    if text.count(prediction_wanted_anchor) != 1:
        fail("Could not decouple SoulKeys word predictions from legacy visibility preferences")
    text = text.replace(
        prediction_wanted_anchor, prediction_wanted_replacement, 1)

    pick_suggestion_anchor = """    private void pickSuggestion(CharSequence suggestion, boolean correcting) {
        LatinKeyboardView inputView = mKeyboardSwitcher.getInputView();
        int shiftState = getShiftState();
        if (shiftState == Keyboard.SHIFT_LOCKED || shiftState == Keyboard.SHIFT_CAPS_LOCKED) {
            suggestion = suggestion.toString().toUpperCase(); // all UPPERCASE
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            rememberReplacedWord(suggestion);
            ic.commitText(suggestion, 1);
        }
        saveWordInHistory(suggestion);
        mPredicting = false;
        mCommittedLength = suggestion.length();
        ((LatinKeyboard) inputView.getKeyboard()).setPreferredLetters(null);
        // If we just corrected a word, then don't show punctuations
        if (!correcting) {
            setNextSuggestions();
        }
        updateShiftKeyState(getCurrentInputEditorInfo());
    }"""
    pick_suggestion_replacement = """    private boolean pickSuggestion(CharSequence suggestion, boolean correcting) {
        if (suggestion == null || mKeyboardSwitcher == null) return false;
        LatinKeyboardView inputView = mKeyboardSwitcher.getInputView();
        if (inputView == null || !(inputView.getKeyboard() instanceof LatinKeyboard)) {
            return false;
        }
        int shiftState = getShiftState();
        if (shiftState == Keyboard.SHIFT_LOCKED || shiftState == Keyboard.SHIFT_CAPS_LOCKED) {
            suggestion = suggestion.toString().toUpperCase(java.util.Locale.ROOT);
        }
        InputConnection ic = getCurrentInputConnection();
        SoulKeysEditorAdapter editorAdapter = new SoulKeysEditorAdapter(
                ic, getCurrentInputEditorInfo());
        if (ic == null || !editorAdapter.mayReadText()) return false;
        try {
            rememberReplacedWord(suggestion);
        } catch (RuntimeException ignored) {
            // Optional replacement bookkeeping must not block a valid commit.
        }
        if (!editorAdapter.commitText(suggestion, 1)) return false;

        // The editor has accepted the text. Later UI or dictionary failures must not
        // report rejection, retry the candidate, or train an incorrect replacement.
        mPredicting = false;
        mCommittedLength = suggestion.length();
        try {
            saveWordInHistory(suggestion);
        } catch (RuntimeException ignored) {
            // Text is already committed; history is optional.
        }
        try {
            ((LatinKeyboard) inputView.getKeyboard()).setPreferredLetters(null);
        } catch (RuntimeException ignored) {
            // The keyboard may have been replaced after the host accepted the text.
        }
        if (!correcting) {
            try {
                setNextSuggestions();
            } catch (RuntimeException ignored) {
                // Candidate refresh must not undo or misreport accepted text.
            }
        }
        try {
            updateShiftKeyState(getCurrentInputEditorInfo());
        } catch (RuntimeException ignored) {
            // Shift-state refresh is independent from the committed text.
        }
        return true;
    }"""
    if text.count(pick_suggestion_anchor) != 1:
        fail("Could not locate the pinned upstream manual suggestion acceptance method")
    text = text.replace(pick_suggestion_anchor, pick_suggestion_replacement, 1)

    ime.write_text(text, encoding="utf-8")
