package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;

/** Prefix matcher over recently accepted words for the left suggestion button. */
final class SoulKeysModeLineSuggestionHistory {
    private static final int MAX_ENTRIES = 12;
    private final ArrayList<String> entries = new ArrayList<String>();

    void remember(CharSequence value) {
        if (value == null) return;
        String word = value.toString().trim();
        if (word.isEmpty()) return;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).equalsIgnoreCase(word)) {
                entries.remove(i);
                break;
            }
        }
        entries.add(0, word);
        while (entries.size() > MAX_ENTRIES) entries.remove(entries.size() - 1);
    }

    /** Finds the newest earlier word completing the prefix, excluding visible dictionary candidates. */
    String match(CharSequence prefix, String... excludedCandidates) {
        if (prefix == null || prefix.length() == 0) return "";
        String typed = prefix.toString().trim();
        if (typed.isEmpty()) return "";
        for (String word : entries) {
            if (word.length() <= typed.length()
                    || !word.regionMatches(true, 0, typed, 0, typed.length())) continue;
            boolean duplicate = false;
            if (excludedCandidates != null) {
                for (String candidate : excludedCandidates) {
                    if (candidate != null && word.equalsIgnoreCase(candidate.trim())) {
                        duplicate = true;
                        break;
                    }
                }
            }
            if (!duplicate) return word;
        }
        return "";
    }

    void clear() {
        entries.clear();
    }

    int size() {
        return entries.size();
    }
}
