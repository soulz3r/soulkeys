package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Android adapter for loading and migrating the platform-independent mode-line configuration. */
public final class SoulKeysModeLinePreferenceReader {
    private SoulKeysModeLinePreferenceReader() { }

    /** Reads the stored layout without migrating, writing preferences or capturing profiles. */
    public static SoulKeysModeLineConfig readStoredPreferences(
            SharedPreferences preferences) {
        if (preferences == null) return SoulKeysModeLineConfig.defaults();
        int version = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0);
        boolean hasSections = version >= SoulKeysModeLineConfig.SECTION_CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        String visibility = preferences.getString(
                SoulKeysModeLineConfig.VISIBILITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = preferences.getInt(
                SoulKeysModeLineConfig.DENSITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_DENSITY);
        int alignment = preferences.getInt(
                SoulKeysModeLineConfig.ALIGNMENT_KEY,
                SoulKeysModeLineConfig.DEFAULT_ALIGNMENT);
        if (hasSections) {
            return SoulKeysModeLineConfig.fromSectionStorage(
                    preferences.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    preferences.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    preferences.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    visibility, density, alignment);
        }
        return SoulKeysModeLineConfig.fromStorage(
                preferences.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                visibility, density, alignment);
    }

    /** Loads and performs the one-time compatibility migration for an active settings lifecycle. */
    public static SoulKeysModeLineConfig fromPreferences(SharedPreferences preferences) {
        if (preferences == null) return SoulKeysModeLineConfig.defaults();
        int version = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0);
        SoulKeysModeLineConfig config = readStoredPreferences(preferences);
        if (version < SoulKeysModeLineConfig.CONFIG_VERSION) {
            // Position was introduced in schema 5. Older schemas could not
            // express a deliberate hidden state for a component that did not exist.
            if (version < SoulKeysModeLineConfig.POSITION_COMPONENT_CONFIG_VERSION) {
                config = config.withVisibility(
                        SoulKeysModeLine.ComponentId.POSITION, true);
            }
            SharedPreferences.Editor migration = preferences.edit()
                    .putString(SoulKeysModeLineConfig.LEFT_KEY, config.leftStorage())
                    .putString(SoulKeysModeLineConfig.CENTER_KEY, config.centerStorage())
                    .putString(SoulKeysModeLineConfig.RIGHT_KEY, config.rightStorage())
                    .putString(SoulKeysModeLineConfig.ORDER_KEY, config.orderStorage())
                    .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, config.visibilityStorage())
                    .putInt(SoulKeysModeLineConfig.DENSITY_KEY, config.density())
                    .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, config.alignment())
                    .putInt(SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
                            SoulKeysModeLineConfig.CONFIG_VERSION);
            // Fill only absent settings. Existing explicit choices must survive
            // a schema migration instead of being reset to the new defaults.
            if (!preferences.contains(SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY)) {
                migration.putString(
                        SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY, "column-only");
            }
            if (!preferences.contains(SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY)) {
                migration.putString(
                        SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY, "globe-code");
            }
            migration.apply();
            String activeProfile = SoulKeysProfileStore.activeId(preferences);
            if (activeProfile != null && !activeProfile.isEmpty()) {
                SoulKeysProfileStore.captureModeLineProfile(preferences, activeProfile);
            }
        }
        return config;
    }
}
