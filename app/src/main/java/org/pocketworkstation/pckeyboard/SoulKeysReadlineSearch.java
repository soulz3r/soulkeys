package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysReadline.Edit;
import org.pocketworkstation.pckeyboard.SoulKeysReadline.Region;
import static org.pocketworkstation.pckeyboard.SoulKeysReadline.*;

/** Unicode-aware forward and backward text search. */
final class SoulKeysReadlineSearch {
    private SoulKeysReadlineSearch() { }

        static int findMatch(String text, String query, int fromIndex, boolean backwards) {
            if (text == null || query == null || query.isEmpty()
                    || query.length() > text.length()) return -1;
    
            if (backwards) {
                int limit = Math.min(Math.max(fromIndex, 0), text.length());
                int candidate = limit;
                if (candidate > 0 && candidate < text.length()
                        && Character.isLowSurrogate(text.charAt(candidate))) {
                    candidate--;
                }
                while (candidate >= 0) {
                    int end = matchEndIgnoreCase(text, candidate, query);
                    if (end >= 0 && end <= limit) return candidate;
                    if (candidate == 0) break;
                    int previous = text.codePointBefore(candidate);
                    candidate -= Character.charCount(previous);
                }
                return -1;
            }
    
            int candidate = Math.max(0, fromIndex);
            if (candidate > text.length()) return -1;
            if (candidate > 0 && candidate < text.length()
                    && Character.isLowSurrogate(text.charAt(candidate))) {
                candidate++;
            }
            while (candidate <= text.length()) {
                int end = matchEndIgnoreCase(text, candidate, query);
                if (end >= 0) return candidate;
                if (candidate == text.length()) break;
                int current = text.codePointAt(candidate);
                candidate += Character.charCount(current);
            }
            return -1;
        }

        private static int matchEndIgnoreCase(String text, int start, String query) {
            if (start < 0 || start > text.length()
                    || (start > 0 && start < text.length()
                    && Character.isLowSurrogate(text.charAt(start)))) return -1;
            int textOffset = start;
            int queryOffset = 0;
            while (queryOffset < query.length()) {
                if (textOffset >= text.length()) return -1;
                int textCodePoint = text.codePointAt(textOffset);
                int queryCodePoint = query.codePointAt(queryOffset);
                int textUpper = Character.toUpperCase(textCodePoint);
                int queryUpper = Character.toUpperCase(queryCodePoint);
                if (textUpper != queryUpper
                        && Character.toLowerCase(textUpper) != Character.toLowerCase(queryUpper)) {
                    return -1;
                }
                textOffset += Character.charCount(textCodePoint);
                queryOffset += Character.charCount(queryCodePoint);
            }
            return textOffset;
        }
}
