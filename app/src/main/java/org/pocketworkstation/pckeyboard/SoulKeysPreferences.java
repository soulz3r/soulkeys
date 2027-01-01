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

    public static String getString(
            SharedPreferences preferences, String key, String fallback) {
        if (preferences == null) return fallback;
        try { return preferences.getString(key, fallback); }
        catch (RuntimeException ignored) { return fallback; }
    }

    public static int getInt(SharedPreferences preferences, String key, int fallback) {
        if (preferences == null) return fallback;
        try { return preferences.getInt(key, fallback); }
        catch (RuntimeException ignored) { return fallback; }
    }

    public static boolean getBoolean(
            SharedPreferences preferences, String key, boolean fallback) {
        if (preferences == null) return fallback;
        try { return preferences.getBoolean(key, fallback); }
        catch (RuntimeException ignored) { return fallback; }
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

    private static void migrateModeLineBorderDefaults(SharedPreferences preferences) {
        String migrationKey = "soulkeys_mode_line_border_defaults_v2";
        if (preferences.getBoolean(migrationKey, false)) return;

        String preset = readString(preferences, SoulKeysModeLinePresets.PRESET_KEY);
        String scope = readString(preferences, SoulKeysModeLinePresets.BORDER_SCOPE_KEY);
        int border = preferences.getInt(SoulKeysModeLinePresets.BORDER_KEY, 0);
        boolean oldBorderlessDefault = !"custom".equals(preset)
                && (scope == null || "none".equals(scope))
                && border == 0;

        SharedPreferences.Editor editor = preferences.edit();
        if (oldBorderlessDefault) {
            editor.putInt(SoulKeysModeLinePresets.BORDER_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH)
                    .putString(SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE)
                    .putInt(SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY)
                    .putInt(SoulKeysModeLinePresets.BORDER_INSET_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_INSET)
                    .putString(SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR)
                    .putInt(SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                            SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS);
        } else {
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_KEY)) {
                editor.putInt(SoulKeysModeLinePresets.BORDER_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH);
            }
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_SCOPE_KEY)) {
                editor.putString(SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE);
            }
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_OPACITY_KEY)) {
                editor.putInt(SoulKeysModeLinePresets.BORDER_OPACITY_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_OPACITY);
            }
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_INSET_KEY)) {
                editor.putInt(SoulKeysModeLinePresets.BORDER_INSET_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_INSET);
            }
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_COLOR_KEY)) {
                editor.putString(SoulKeysModeLinePresets.BORDER_COLOR_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_COLOR);
            }
            if (!preferences.contains(SoulKeysModeLinePresets.BORDER_RADIUS_KEY)) {
                editor.putInt(SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                        SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS);
            }
        }
        editor.putBoolean(migrationKey, true).apply();
    }

    private static void migrateModeLineDefaults(SharedPreferences preferences) {
        migrateModeLineBorderDefaults(preferences);
        String migrationKey = "soulkeys_mode_line_statusline_default_migrated";
        if (preferences.getBoolean(migrationKey, false)) {
            migrateModeLineNeovimSurfaceDefaults(preferences);
            return;
        }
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
                || "brand,mode,status,detail,suggestions,position,language".equals(storedVisibility)
                || "mode,status,prefix,search,selection,suggestions,position,language"
                        .equals(storedVisibility)
                || SoulKeysModeLineConfig.DEFAULT_VISIBLE.equals(storedVisibility);
        boolean existingCustomLayout = hasSectionLayout
                ? (!defaultSectionLayout || !legacyDefaultVisibility)
                : (!legacyDefaultOrder || !legacyDefaultVisibility);
        boolean legacyPhosphorDefault = "phosphor".equals(preset)
                && legacyDefaultVisibility
                && (hasSectionLayout ? defaultSectionLayout : legacyDefaultOrder);
        if ((preset != null && !"neovim".equals(preset) && !legacyPhosphorDefault)
                || existingCustomLayout) {
            preferences.edit().putBoolean(migrationKey, true).apply();
            return;
        }

        boolean oldPhosphorDefaults = legacyPhosphorDefault;
        SharedPreferences.Editor editor = preferences.edit()
                .putString(SoulKeysModeLinePresets.PRESET_KEY, "neovim")
                .putString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER)
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                        SoulKeysModeLineConfig.DEFAULT_VISIBLE)
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, 0)
                .putBoolean(migrationKey, true);
        if (!preferences.contains(SoulKeysModeLineConfig.DENSITY_KEY)
                || preferences.getInt(SoulKeysModeLineConfig.DENSITY_KEY, 0) == 0) {
            editor.putInt(SoulKeysModeLineConfig.DENSITY_KEY, 0);
        }

        if (!preferences.contains(SoulKeysModeLinePresets.WIDTH_KEY)
                || (oldPhosphorDefaults && preferences.getInt(
                        SoulKeysModeLinePresets.WIDTH_KEY, 100) == 100)) {
            editor.putInt(SoulKeysModeLinePresets.WIDTH_KEY, 100);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.HEIGHT_KEY)
                || (oldPhosphorDefaults && preferences.getInt(
                        SoulKeysModeLinePresets.HEIGHT_KEY, 32) == 32)) {
            editor.putInt(SoulKeysModeLinePresets.HEIGHT_KEY, 24);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY)) {
            editor.putInt(SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY, 100);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.PALETTE_KEY)
                || (oldPhosphorDefaults && "phosphor".equals(readString(
                        preferences, SoulKeysModeLinePresets.PALETTE_KEY)))) {
            editor.putString(SoulKeysModeLinePresets.PALETTE_KEY, "theme");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.SHAPE_KEY)
                || (oldPhosphorDefaults && "bevel".equals(readString(
                        preferences, SoulKeysModeLinePresets.SHAPE_KEY)))) {
            editor.putString(SoulKeysModeLinePresets.SHAPE_KEY, "square");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.TYPEFACE_KEY)
                || (oldPhosphorDefaults && "sans".equals(readString(
                        preferences, SoulKeysModeLinePresets.TYPEFACE_KEY)))) {
            editor.putString(SoulKeysModeLinePresets.TYPEFACE_KEY, "mono");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.SURFACE_KEY)
                || (oldPhosphorDefaults && ("metal".equals(readString(
                        preferences, SoulKeysModeLinePresets.SURFACE_KEY))
                        || "flat".equals(readString(
                                preferences, SoulKeysModeLinePresets.SURFACE_KEY))))) {
            editor.putString(SoulKeysModeLinePresets.SURFACE_KEY, "line");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.GAP_KEY)
                || (oldPhosphorDefaults && preferences.getInt(
                        SoulKeysModeLinePresets.GAP_KEY, 7) == 7)) {
            editor.putInt(SoulKeysModeLinePresets.GAP_KEY, 0);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.RADIUS_KEY)
                || (oldPhosphorDefaults && preferences.getInt(
                        SoulKeysModeLinePresets.RADIUS_KEY, 8) == 8)) {
            editor.putInt(SoulKeysModeLinePresets.RADIUS_KEY, 0);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.OPACITY_KEY)
                || (oldPhosphorDefaults && preferences.getInt(
                        SoulKeysModeLinePresets.OPACITY_KEY, 92) == 92)) {
            editor.putInt(SoulKeysModeLinePresets.OPACITY_KEY, 100);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.TEXT_SCALE_KEY)) {
            editor.putInt(SoulKeysModeLinePresets.TEXT_SCALE_KEY, 100);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.BORDER_KEY)) {
            editor.putInt(SoulKeysModeLinePresets.BORDER_KEY,
                    SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.BORDER_SCOPE_KEY)) {
            editor.putString(SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
                    SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.BORDER_RADIUS_KEY)) {
            editor.putInt(SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
                    SoulKeysModeLinePresets.DEFAULT_BORDER_RADIUS);
        }
        if (!preferences.contains(SoulKeysModeLinePresets.STYLE_KEY)
                || (oldPhosphorDefaults && ("glass".equals(readString(
                        preferences, SoulKeysModeLinePresets.STYLE_KEY))
                        || "flat".equals(readString(
                                preferences, SoulKeysModeLinePresets.STYLE_KEY))))) {
            editor.putString(SoulKeysModeLinePresets.STYLE_KEY, "line");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.ANIMATION_KEY)
                || (oldPhosphorDefaults && "glow".equals(readString(
                        preferences, SoulKeysModeLinePresets.ANIMATION_KEY)))) {
            editor.putString(SoulKeysModeLinePresets.ANIMATION_KEY, "none");
        }
        if (!preferences.contains(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY)) {
            editor.putInt(SoulKeysModeLinePresets.ANIMATION_SPEED_KEY, 100);
        }
        if (!preferences.contains("soulkeys_mode_line_accent")) {
            editor.putString("soulkeys_mode_line_accent", "theme");
        }
        editor.apply();
        migrateModeLineNeovimSurfaceDefaults(preferences);
    }

    private static void migrateModeLineNeovimSurfaceDefaults(
            SharedPreferences preferences) {
        String migrationKey = "soulkeys_mode_line_neovim_surface_migrated";
        if (preferences.getBoolean(migrationKey, false)) return;
        boolean previousNeovimDefault =
                "neovim".equals(readString(preferences, SoulKeysModeLinePresets.PRESET_KEY))
                && "phosphor".equals(readString(
                        preferences, SoulKeysModeLinePresets.PALETTE_KEY))
                && "flat".equals(readString(
                        preferences, SoulKeysModeLinePresets.SURFACE_KEY))
                && "square".equals(readString(
                        preferences, SoulKeysModeLinePresets.SHAPE_KEY))
                && "mono".equals(readString(
                        preferences, SoulKeysModeLinePresets.TYPEFACE_KEY))
                && preferences.getInt(SoulKeysModeLinePresets.GAP_KEY, 0) == 0
                && preferences.getInt(SoulKeysModeLinePresets.RADIUS_KEY, 0) == 0
                && preferences.getInt(SoulKeysModeLinePresets.OPACITY_KEY, 100) == 100
                && (preferences.getInt(SoulKeysModeLinePresets.BORDER_KEY, 0) == 0
                        || preferences.getInt(SoulKeysModeLinePresets.BORDER_KEY, 0)
                                == SoulKeysModeLinePresets.DEFAULT_BORDER_WIDTH)
                && (readString(preferences, SoulKeysModeLinePresets.BORDER_SCOPE_KEY) == null
                        || "none".equals(readString(
                                preferences, SoulKeysModeLinePresets.BORDER_SCOPE_KEY))
                        || SoulKeysModeLinePresets.DEFAULT_BORDER_SCOPE.equals(readString(
                                preferences, SoulKeysModeLinePresets.BORDER_SCOPE_KEY)))
                && "none".equals(readString(
                        preferences, SoulKeysModeLinePresets.ANIMATION_KEY));
        SharedPreferences.Editor editor = preferences.edit()
                .putBoolean(migrationKey, true);
        if (previousNeovimDefault) {
            editor.putString(SoulKeysModeLinePresets.PALETTE_KEY, "theme")
                    .putString(SoulKeysModeLinePresets.SURFACE_KEY, "line")
                    .putString(SoulKeysModeLinePresets.STYLE_KEY, "line");
        }
        editor.apply();
    }

    private static void migrateModeLineLayoutIndicatorDefault(
            SharedPreferences preferences) {
        String migrationKey = "soulkeys_mode_line_layout_indicator_migrated_v1";
        if (preferences.getBoolean(migrationKey, false)) return;

        String preset = readString(preferences, SoulKeysModeLinePresets.PRESET_KEY);
        String visibility = readString(preferences, SoulKeysModeLineConfig.VISIBILITY_KEY);
        boolean defaultPreset = preset == null || "neovim".equals(preset);
        boolean defaultVisibility = visibility == null
                || "mode,status,position".equals(visibility)
                || "brand,mode,status,detail,suggestions,position,language".equals(visibility)
                || "mode,status,prefix,search,selection,suggestions,position,language"
                        .equals(visibility)
                || SoulKeysModeLineConfig.DEFAULT_VISIBLE.equals(visibility);

        SharedPreferences.Editor editor = preferences.edit()
                .putBoolean(migrationKey, true);
        if (defaultPreset && defaultVisibility) {
            editor.putString(SoulKeysModeLineConfig.VISIBILITY_KEY,
                    SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        }
        editor.apply();
    }

    private static void migrateModeLineSections(SharedPreferences preferences) {
        boolean current = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0)
                >= SoulKeysModeLineConfig.CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        if (current) return;

        SoulKeysModeLineConfig config = SoulKeysModeLinePreferenceReader.fromPreferences(preferences);
        preferences.edit()
                .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                .putInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
                        SoulKeysModeLineConfig.CONFIG_VERSION)
                .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, config.alignment())
                .apply();
    }

    public static void migrate(SharedPreferences preferences) {
        if (preferences == null) return;
        migrateModeLineDefaults(preferences);
        migrateModeLineLayoutIndicatorDefault(preferences);
        migrateModeLineSections(preferences);
        SoulKeysKeyboardSettings.migrateDefaults(preferences);
        SoulKeysModes.KeyboardLayout layout = getKeyboardLayout(preferences);
        SoulKeysModes.EditorEngine engine = getEditorEngine(preferences);
        String storedLayout = readString(preferences, KEYBOARD_LAYOUT);
        String storedEngine = readString(preferences, EDITOR_ENGINE);
        String storedLegacy = readString(preferences, LEGACY_EDITOR_MODE);
        boolean hasStoredModeLineActions =
                preferences.contains(SoulKeysModeLineActions.STORAGE_KEY);
        String storedModeLineActions =
                readString(preferences, SoulKeysModeLineActions.STORAGE_KEY);
        String normalizedModeLineActions =
                SoulKeysModeLineActions.normalizeStorage(storedModeLineActions);
        boolean modeLineActionsNeedCleanup = hasStoredModeLineActions
                && (storedModeLineActions == null
                        || !normalizedModeLineActions.equals(storedModeLineActions));
        boolean removeLegacyTerminalOverrides =
                preferences.contains("soulkeys_terminal_apps_allow_readline")
                        || preferences.contains("soulkeys_terminal_apps_allow_suggestions");
        boolean changed = !layout.storageValue().equals(storedLayout)
                || !engine.storageValue().equals(storedEngine)
                || !engine.legacyPreferenceValue().equals(storedLegacy)
                || modeLineActionsNeedCleanup
                || removeLegacyTerminalOverrides;
        if (!changed) return;
        SharedPreferences.Editor editor = preferences.edit()
                .putString(KEYBOARD_LAYOUT, layout.storageValue())
                .putString(EDITOR_ENGINE, engine.storageValue())
                .putString(LEGACY_EDITOR_MODE, engine.legacyPreferenceValue());
        if (removeLegacyTerminalOverrides) {
            editor.remove("soulkeys_terminal_apps_allow_readline")
                    .remove("soulkeys_terminal_apps_allow_suggestions");
        }
        if (modeLineActionsNeedCleanup) {
            editor.putString(SoulKeysModeLineActions.STORAGE_KEY,
                    normalizedModeLineActions);
        }
        editor.apply();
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
