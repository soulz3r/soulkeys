"""Editor source preparation facade."""

from .editor_activity import prepare_main_activity
from .common import Path, fail
from .editor_mode_pipeline import prepare_editor_modes as _prepare_editor_modes
from .repeatable_keys import prepare_repeatable_character_keys
from .shift_behavior import prepare_shift_behavior


def prepare_suggestions(java_dir: Path) -> None:
    """Extend the pinned upstream prediction engine with learned next-word candidates."""
        suggest = java_dir / "org/pocketworkstation/pckeyboard/Suggest.java"
        suggest_text = suggest.read_text(encoding="utf-8")
        next_word_anchor = "    public int[] getNextLettersFrequencies() {"
        if suggest_text.count(next_word_anchor) != 1:
            fail("Could not expose the pinned bigram dictionaries for next-word suggestions")
        next_word_method = """    /** Returns ranked next-word predictions for the word before the cursor. */
        public java.util.List<CharSequence> getNextWordSuggestions(
                CharSequence previousWord, int maximum) {
            if (TextUtils.isEmpty(previousWord) || maximum <= 0) {
                return java.util.Collections.emptyList();
            }
            final java.util.HashMap<String, Integer> scores =
                    new java.util.HashMap<String, Integer>();
            Dictionary.WordCallback callback = new Dictionary.WordCallback() {
                @Override public boolean addWord(char[] word, int offset, int length,
                        int frequency, int dictionaryId, Dictionary.DataType dataType) {
                    if (length < 2) return true;
                    String candidate = new String(word, offset, length);
                    for (int i = 0; i < candidate.length(); i++) {
                        if (!Character.isLetter(candidate.charAt(i))) return true;
                    }
                    Integer previous = scores.get(candidate);
                    if (previous == null || frequency > previous) scores.put(candidate, frequency);
                    return true;
                }
            };
            CharSequence normalizedPreviousWord =
                    previousWord.toString().toLowerCase(java.util.Locale.ROOT);
            WordComposer empty = new WordComposer();
            if (mUserBigramDictionary != null) {
                mUserBigramDictionary.getBigrams(empty, normalizedPreviousWord, callback, null);
            }
            if (mContactsDictionary != null) {
                mContactsDictionary.getBigrams(empty, normalizedPreviousWord, callback, null);
            }
            if (mMainDict != null) {
                String[] firstLetterGroups = {"abcdefghijklm", "nopqrstuvwxyz"};
                for (String group : firstLetterGroups) {
                    int[] alternatives = new int[group.length()];
                    for (int i = 0; i < group.length(); i++) alternatives[i] = group.charAt(i);
                    WordComposer prefix = new WordComposer();
                    prefix.add(alternatives[0], alternatives);
                    mMainDict.getBigrams(prefix, previousWord, callback, null);
                }
            }
            java.util.ArrayList<java.util.Map.Entry<String, Integer>> ranked =
                    new java.util.ArrayList<java.util.Map.Entry<String, Integer>>(scores.entrySet());
            java.util.Collections.sort(ranked, new java.util.Comparator<java.util.Map.Entry<String, Integer>>() {
                @Override public int compare(java.util.Map.Entry<String, Integer> first,
                        java.util.Map.Entry<String, Integer> second) {
                    int byFrequency = second.getValue().compareTo(first.getValue());
                    if (byFrequency != 0) return byFrequency;
                    int byLength = first.getKey().length() - second.getKey().length();
                    return byLength != 0 ? byLength : first.getKey().compareTo(second.getKey());
                }
            });
            java.util.ArrayList<CharSequence> result = new java.util.ArrayList<CharSequence>();
            for (java.util.Map.Entry<String, Integer> entry : ranked) {
                if (result.size() >= maximum) break;
                result.add(entry.getKey());
            }
            return result;
        }
    
    """
        suggest_text = suggest_text.replace(next_word_anchor, next_word_method + next_word_anchor)
        suggest.write_text(suggest_text, encoding="utf-8")


def prepare_editor_modes(java_dir: Path) -> None:
    """Prepare the editor command path and contextual suggestion integration."""
    prepare_suggestions(java_dir)
    _prepare_editor_modes(java_dir)
