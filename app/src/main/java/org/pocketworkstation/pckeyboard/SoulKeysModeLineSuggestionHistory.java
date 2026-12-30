package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;

/** Recently completed or accepted words exposed through the left suggestion button. */
final class SoulKeysModeLineSuggestionHistory {
    private static final int MAX_ENTRIES = 12;
    private final ArrayList<String> entries = new ArrayList<String>();
    private int selected;

    void remember(CharSequence value) {
        if (value == null) return;
        String word = value.toString().trim();
        if (word.isEmpty()) return;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).equalsIgnoreCase(word)) {
                selected = i;
                return;
            }
        }
        entries.add(0, word);
        while (entries.size() > MAX_ENTRIES) entries.remove(entries.size() - 1);
        selected = 0;
    }

    String current() {
        return entries.isEmpty() ? "" : entries.get(selected % entries.size());
    }

    void advance() {
        if (!entries.isEmpty()) selected = (selected + 1) % entries.size();
    }

    int size() {
        return entries.size();
    }
}
