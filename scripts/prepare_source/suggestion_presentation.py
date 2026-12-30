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

    ime.write_text(text, encoding="utf-8")
