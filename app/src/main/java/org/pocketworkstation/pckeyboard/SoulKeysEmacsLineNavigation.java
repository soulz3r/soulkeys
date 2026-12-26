package org.pocketworkstation.pckeyboard;

/** Shared line-boundary calculations used by Emacs navigation and editing commands. */
final class SoulKeysEmacsLineNavigation {
    private SoulKeysEmacsLineNavigation() { }

        static int undefined(
                String text, int point, boolean toStart, int argument) {
            if (argument == 0) return point;
            int repetitions = Math.min(Math.abs(argument), SoulKeysEmacsCommandExecutor.MAX_REPETITIONS);
            boolean towardLaterLines = toStart ? argument < 0 : argument > 0;
            int target;
            if (toStart) {
                target = towardLaterLines
                        ? lineEndAfterTerminator(text, point) : lineStart(text, point);
            } else {
                if (towardLaterLines) {
                    target = lineContentEnd(text, point);
                } else {
                    int currentStart = lineStart(text, point);
                    target = currentStart == 0 ? 0 : previousLineContentEnd(text, currentStart);
                }
            }
            for (int i = 1; i < repetitions; i++) {
                if (toStart) {
                    if (towardLaterLines) {
                        if (target >= text.length()) break;
                        target = lineEndAfterTerminator(text, target);
                    } else {
                        if (target <= 0) break;
                        target = lineStart(text, target - 1);
                    }
                } else if (towardLaterLines) {
                    if (target >= text.length()) break;
                    int nextStart = lineEndAfterTerminator(text, target);
                    target = lineContentEnd(text, nextStart);
                } else {
                    if (target <= 0) break;
                    int previousStart = lineStart(text, target - 1);
                    target = previousLineContentEnd(text, previousStart);
                }
            }
            return target;
        }
    
        static int undefined(String text, int lineNumber) {
            int target = 0;
            for (int line = 1; line < lineNumber && target < text.length(); line++) {
                int end = lineContentEnd(text, target);
                target = Math.min(text.length(), end + lineTerminatorLength(text, end));
            }
            return target;
        }
    
        static int undefined(String text, int point) {
            int target = Math.max(0, Math.min(point, text.length()));
            while (target > 0) {
                char c = text.charAt(target - 1);
                if (c == '\n' || c == '\r') break;
                target--;
            }
            return target;
        }
    
        static int undefined(String text, int point) {
            int target = Math.max(0, Math.min(point, text.length()));
            while (target < text.length() && text.charAt(target) != '\n' && text.charAt(target) != '\r') target++;
            return target;
        }
    
        static int undefined(String text, int offset) {
            if (offset < 0 || offset >= text.length()) return 0;
            if (text.charAt(offset) == '\r' && offset + 1 < text.length()
                    && text.charAt(offset + 1) == '\n') return 2;
            return text.charAt(offset) == '\r' || text.charAt(offset) == '\n' ? 1 : 0;
        }
    
        static int undefined(String text, int point) {
            int end = lineContentEnd(text, point);
            return Math.min(text.length(), end + lineTerminatorLength(text, end));
        }
    
        static int undefined(String text, int lineStart) {
            int end = Math.max(0, lineStart - 1);
            if (end > 0 && text.charAt(end - 1) == '\r' && text.charAt(end) == '\n') end--;
            return end;
        }
    
        static boolean undefined(char c) {
            return c == ' ' || c == '\t';
        }
}
