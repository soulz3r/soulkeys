package org.pocketworkstation.pckeyboard;

/** Stable identifiers for keyboard layouts and text-editing engines. */
public final class SoulKeysModes {
    public static final int KEYCODE_MODE_LINE = -29001;
    public static final int KEYCODE_CHARACTER_PANEL = -29002;

    private SoulKeysModes() {
    }

    public enum KeyboardLayout {
        STANDARD("standard"),
        TERMINAL("terminal");

        private final String storageValue;

        KeyboardLayout(String storageValue) {
            this.storageValue = storageValue;
        }

        public String storageValue() {
            return storageValue;
        }

        public static KeyboardLayout fromStorage(String value) {
            if (STANDARD.storageValue.equalsIgnoreCase(value)) return STANDARD;
            return TERMINAL;
        }
    }

    public enum EditorEngine {
        STANDARD("standard", "default"),
        READLINE("readline", "readline"),
        EMACS("emacs", "emacs"),
        VIM("vim", "vim");

        private final String storageValue;
        private final String legacyPreferenceValue;

        EditorEngine(String storageValue, String legacyPreferenceValue) {
            this.storageValue = storageValue;
            this.legacyPreferenceValue = legacyPreferenceValue;
        }

        public String storageValue() {
            return storageValue;
        }

        public String legacyPreferenceValue() {
            return legacyPreferenceValue;
        }

        public static EditorEngine defaultEngine() {
            return READLINE;
        }

        /** Only engines exposed by the current application may be selected. */
        public boolean isAvailable() {
            return this == STANDARD || this == READLINE;
        }

        /** Normalize deferred engines to the supported default without deleting their identifiers. */
        public static EditorEngine normalizeForApplication(EditorEngine engine) {
            return engine != null && engine.isAvailable() ? engine : READLINE;
        }

        public static EditorEngine fromStorage(String value) {
            if ("readline".equalsIgnoreCase(value)) return READLINE;
            if ("emacs".equalsIgnoreCase(value) || "vim".equalsIgnoreCase(value)) {
                return READLINE;
            }
            return STANDARD;
        }
    }
}
