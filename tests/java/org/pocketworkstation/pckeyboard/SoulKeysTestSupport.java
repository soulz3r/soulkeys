package org.pocketworkstation.pckeyboard;

final class SoulKeysTestSupport {
    private SoulKeysTestSupport() { }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static String repeat(char value, int count) {
        StringBuilder result = new StringBuilder(count);
        for (int i = 0; i < count; i++) result.append(value);
        return result.toString();
    }
}
