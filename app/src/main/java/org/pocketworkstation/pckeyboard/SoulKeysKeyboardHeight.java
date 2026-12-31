package org.pocketworkstation.pckeyboard;

/** Resolves the user's orientation-specific keyboard-height preference. */
public final class SoulKeysKeyboardHeight {
    public static final int DEFAULT_PERCENT = 30;
    public static final int MIN_PERCENT = 20;
    public static final int MAX_PERCENT = 45;

    private SoulKeysKeyboardHeight() {
    }

    public static int forOrientation(
            boolean landscape, String portraitValue, String landscapeValue) {
        return normalize(landscape ? landscapeValue : portraitValue);
    }

    public static int normalize(String value) {
        if (value == null) return DEFAULT_PERCENT;
        String normalized = value.replace("%", "").trim();
        if (normalized.isEmpty()) return DEFAULT_PERCENT;
        try {
            int parsed = Integer.parseInt(normalized);
            return Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, parsed));
        } catch (NumberFormatException ignored) {
            return DEFAULT_PERCENT;
        }
    }
}
