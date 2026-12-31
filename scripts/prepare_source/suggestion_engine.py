"""Preparation of upstream Hacker's Keyboard word and bigram suggestions."""

from __future__ import annotations

from pathlib import Path


def prepare_suggestions(java_dir: Path) -> None:
    """Add a ranked next-word query to the pinned Hacker's Keyboard Suggest engine."""
    suggest = java_dir / "org/pocketworkstation/pckeyboard/Suggest.java"
    source = suggest.read_text(encoding="utf-8")

    # The prepared-resource overlay replaces upstream's tiny sample with the
    # licensed English resource at app/src/main/res/raw/main.dict.
    # A full bundled English dictionary is the offline fallback.
    # Prefer an installed locale-specific dictionary pack over bundled English fallback.
    plugin_anchor = """        if (!hasMainDictionary()) {
            Locale locale = context.getResources().getConfiguration().locale;
            BinaryDictionary plug = PluginManager.getDictionary(context, locale.getLanguage());
            if (plug != null) {
                mMainDict.close();
                mMainDict = plug;
            }
        }"""
    plugin_replacement = """        Locale locale = context.getResources().getConfiguration().locale;
        BinaryDictionary plug = PluginManager.getDictionary(context, locale.getLanguage());
        if (plug != null) {
            mMainDict.close();
            mMainDict = plug;
        }"""
    if source.count(plugin_anchor) != 1:
        raise SystemExit("[ERROR] Could not locate the pinned Suggest dictionary fallback block.")
    source = source.replace(plugin_anchor, plugin_replacement, 1)

    anchor = "    public int[] getNextLettersFrequencies() {"
    if source.count(anchor) != 1:
        raise SystemExit("[ERROR] Could not locate the pinned Suggest insertion point.")

    method = """    /** Returns ranked next-word predictions for the word before the cursor. */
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
        // Contacts-derived candidates are intentionally excluded from this path.
        if (mMainDict != null) {
            String[] firstLetterGroups = {"abcdefghijklm", "nopqrstuvwxyz"};
            for (String group : firstLetterGroups) {
                int[] alternatives = new int[group.length()];
                for (int i = 0; i < group.length(); i++) alternatives[i] = group.charAt(i);
                WordComposer prefix = new WordComposer();
                prefix.add(alternatives[0], alternatives);
                mMainDict.getBigrams(prefix, normalizedPreviousWord, callback, null);
            }
        }
        java.util.ArrayList<java.util.Map.Entry<String, Integer>> ranked =
                new java.util.ArrayList<java.util.Map.Entry<String, Integer>>(scores.entrySet());
        java.util.Collections.sort(ranked,
                new java.util.Comparator<java.util.Map.Entry<String, Integer>>() {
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
    source = source.replace(anchor, method + anchor, 1)
    suggest.write_text(source, encoding="utf-8")
