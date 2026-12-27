package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Owns persistent keyboard configuration and legacy preference migration. */
public final class SoulKeysPreferences {
    public static final String KEYBOARD_LAYOUT = "soulkeys_keyboard_layout";
    public static final String EDITOR_ENGINE = "soulkeys_editor_engine";
    public static final String LEGACY_EDITOR_MODE = "soulkeys_editor_mode";

    private SoulKeysPreferences() {
    }

    private static String readString(SharedPreferences preferences, String key) {
        if (preferences == null) return null;
        try {
            return preferences.getString(key, null);
        } catch (ClassCastException ignored) {
            return null;
        }
    }

    public static SoulKeysModes.KeyboardLayout getKeyboardLayout(SharedPreferences preferences) {
        return SoulKeysModes.KeyboardLayout.fromStorage(readString(preferences, KEYBOARD_LAYOUT));
    }

    public static SoulKeysModes.EditorEngine getEditorEngine(SharedPreferences preferences) {
        String value = readString(preferences, EDITOR_ENGINE);
        if (value == null) value = readString(preferences, LEGACY_EDITOR_MODE);
        return value == null
                ? SoulKeysModes.EditorEngine.defaultEngine()
                : SoulKeysModes.EditorEngine.fromStorage(value);
    }

    public static String getLegacyEditorMode(SharedPreferences preferences) {
        return getEditorEngine(preferences).legacyPreferenceValue();
    }

    private static void migrateModeLineDefaults(SharedPreferences preferences) {
        String preset = readString(preferences, SoulKeysModeLinePresets.PRESET_KEY);
        String order = readString(preferences, SoulKeysModeLineConfig.ORDER_KEY);
        String visible = readString(preferences, SoulKeysModeLineConfig.VISIBILITY_KEY);
        String previousOrder =
                "brand,mode,status,detail,suggestions,position,custom,language";
        String previousVisible =
                "brand,mode,status,detail,suggestions,position,language";
        boolean defaultPreset = preset == null || "phosphor".equals(preset);
        boolean defaultOrder = order == null || previousOrder.equals(order);
        boolean defaultVisibility = visible == null || previousVisible.equals(visible);
        if (defaultPreset && defaultOrder && defaultVisibility) {
            preferences.edit()
                    .putString(SoulKeysModeLineConfig.ORDER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ORDER)
                    .putString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                            SoulKeysModeLineConfig.DEFAULT_VISIBLE)
                    .apply();
        }
    }

    public static void migrate(SharedPreferences preferences) {
        if (preferences == null) return;
        migrateModeLineDefaults(preferences);
        SoulKeysKeyboardSettings.migrateDefaults(preferences);
        SoulKeysModes.KeyboardLayout layout = getKeyboardLayout(preferences);
        SoulKeysModes.EditorEngine engine = getEditorEngine(preferences);
        String storedLayout = readString(preferences, KEYBOARD_LAYOUT);
        String storedEngine = readString(preferences, EDITOR_ENGINE);
        String storedLegacy = readString(preferences, LEGACY_EDITOR_MODE);
        boolean changed = !layout.storageValue().equals(storedLayout)
                || !engine.storageValue().equals(storedEngine)
                || !engine.legacyPreferenceValue().equals(storedLegacy);
        if (!changed) return;
        preferences.edit()
                .putString(KEYBOARD_LAYOUT, layout.storageValue())
                .putString(EDITOR_ENGINE, engine.storageValue())
                .putString(LEGACY_EDITOR_MODE, engine.legacyPreferenceValue())
                .apply();
    }

    public static void setKeyboardLayout(
            SharedPreferences preferences, SoulKeysModes.KeyboardLayout layout) {
        if (preferences == null) return;
        SoulKeysModes.KeyboardLayout value =
                layout == null ? SoulKeysModes.KeyboardLayout.TERMINAL : layout;
        preferences.edit().putString(KEYBOARD_LAYOUT, value.storageValue()).apply();
    }

    public static void setEditorEngine(
            SharedPreferences preferences, SoulKeysModes.EditorEngine engine) {
        if (preferences == null) return;
        SoulKeysModes.EditorEngine value =
                SoulKeysModes.EditorEngine.normalizeForApplication(engine);
        preferences.edit()
                .putString(EDITOR_ENGINE, value.storageValue())
                .putString(LEGACY_EDITOR_MODE, value.legacyPreferenceValue())
                .apply();
    }
}
