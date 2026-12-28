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
        String migrationKey = "soulkeys_mode_line_statusline_default_migrated";
        if (preferences.getBoolean(migrationKey, false)) return;
        String preset = readString(preferences, SoulKeysModeLinePresets.PRESET_KEY);
        String storedOrder = readString(preferences, SoulKeysModeLineConfig.ORDER_KEY);
        String storedVisibility = readString(preferences, SoulKeysModeLineConfig.VISIBILITY_KEY);
        boolean hasSectionLayout = preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        String storedLeft = readString(preferences, SoulKeysModeLineConfig.LEFT_KEY);
        String storedCenter = readString(preferences, SoulKeysModeLineConfig.CENTER_KEY);
        String storedRight = readString(preferences, SoulKeysModeLineConfig.RIGHT_KEY);
        boolean defaultSectionLayout = hasSectionLayout
                && (SoulKeysModeLineConfig.DEFAULT_LEFT.equals(storedLeft)
                        || "mode,status,engine,layout,detail,selection,modifiers,custom,brand"
                                .equals(storedLeft))
                && (SoulKeysModeLineConfig.DEFAULT_CENTER.equals(storedCenter)
                        || "prefix,search,suggestions".equals(storedCenter))
                && SoulKeysModeLineConfig.DEFAULT_RIGHT.equals(storedRight);
        boolean legacyDefaultOrder = storedOrder == null
                || SoulKeysModeLineConfig.DEFAULT_ORDER.equals(storedOrder)
                || "mode,status,engine,layout,detail,selection,search,prefix,modifiers,suggestions,position,custom,brand,language"
                        .equals(storedOrder);
        boolean legacyDefaultVisibility = storedVisibility == null
                || "mode,status,position".equals(storedVisibility)
                || SoulKeysModeLineConfig.DEFAULT_VISIBLE.equals(storedVisibility);
        boolean existingCustomLayout = (hasSectionLayout && !defaultSectionLayout)
                || (!hasSectionLayout && (!legacyDefaultOrder || !legacyDefaultVisibility));
        if ((preset != null && !"neovim".equals(preset)) || existingCustomLayout) {
            preferences.edit().putBoolean(migrationKey, true).apply();
            return;
        }
        preferences.edit()
                .putString(SoulKeysModeLinePresets.PRESET_KEY, "neovim")
                .putString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER)
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE)
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, 0)
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, 0)
                .putInt(SoulKeysModeLinePresets.WIDTH_KEY, 100)
                .putInt(SoulKeysModeLinePresets.HEIGHT_KEY, 24)
                .putInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY, 100)
                .putString(SoulKeysModeLinePresets.PALETTE_KEY, "phosphor")
                .putString(SoulKeysModeLinePresets.SHAPE_KEY, "square")
                .putString(SoulKeysModeLinePresets.TYPEFACE_KEY, "mono")
                .putString(SoulKeysModeLinePresets.SURFACE_KEY, "flat")
                .putInt(SoulKeysModeLinePresets.GAP_KEY, 0)
                .putInt(SoulKeysModeLinePresets.RADIUS_KEY, 0)
                .putInt(SoulKeysModeLinePresets.OPACITY_KEY, 100)
                .putInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100)
                .putInt(SoulKeysModeLinePresets.BORDER_KEY, 0)
                .putString(SoulKeysModeLinePresets.STYLE_KEY, "flat")
                .putString(SoulKeysModeLinePresets.ANIMATION_KEY, "none")
                .putInt(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100)
                .putString("soulkeys_mode_line_accent", "theme")
                .putBoolean(migrationKey, true)
                .apply();
    }

    private static void migrateModeLineSections(SharedPreferences preferences) {
        boolean current = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0)
                >= SoulKeysModeLineConfig.CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        if (current) return;

        SoulKeysModeLineConfig config = SoulKeysModeLineConfig.fromPreferences(preferences);
        preferences.edit()
                .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                .putInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
                        SoulKeysModeLineConfig.CONFIG_VERSION)
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT)
                .apply();
    }

    public static void migrate(SharedPreferences preferences) {
        if (preferences == null) return;
        migrateModeLineDefaults(preferences);
        migrateModeLineSections(preferences);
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
