package org.pocketworkstation.pckeyboard;

import java.util.List;

/** Stable, preference-backed completion keys for the shared editing tutorials. */
public final class SoulKeysGuideProgress {
    public interface Store {
        boolean getBoolean(String key, boolean fallback);
        void putBoolean(String key, boolean value);
        void remove(String key);
        void removePrefix(String prefix);
    }

    private static final String PREFIX = "soulkeys_guide_completed_v1_";

    private SoulKeysGuideProgress() { }

    public static String key(boolean emacs, String command) {
        String normalized = SoulKeysKeymap.normalizeCommand(command);
        if (normalized == null || SoulKeysKeymap.DISABLED.equals(normalized)) return null;
        return PREFIX + (emacs ? "emacs_" : "readline_") + normalized;
    }

    public static boolean isCompleted(Store store, boolean emacs, String command) {
        String key = key(emacs, command);
        return store != null && key != null && store.getBoolean(key, false);
    }

    public static void markCompleted(Store store, boolean emacs, String command) {
        String key = key(emacs, command);
        if (store != null && key != null) store.putBoolean(key, true);
    }

    public static void markIncomplete(Store store, boolean emacs, String command) {
        String key = key(emacs, command);
        if (store != null && key != null) store.remove(key);
    }

    public static int completedCount(Store store, boolean emacs, Iterable<String> commands) {
        int count = 0;
        if (commands == null) return count;
        for (String command : commands) {
            if (isCompleted(store, emacs, command)) count++;
        }
        return count;
    }

    public static boolean prerequisitesComplete(
            Store store, boolean emacs, List<String> prerequisites) {
        if (prerequisites == null) return true;
        for (String command : prerequisites) {
            if (!isCompleted(store, emacs, command)) return false;
        }
        return true;
    }

    public static void reset(Store store, boolean emacs, Iterable<String> commands) {
        if (store == null) return;
        store.removePrefix(PREFIX + (emacs ? "emacs_" : "readline_"));
        if (commands == null) return;
        for (String command : commands) {
            String key = key(emacs, command);
            if (key != null) store.remove(key);
        }
    }
}
