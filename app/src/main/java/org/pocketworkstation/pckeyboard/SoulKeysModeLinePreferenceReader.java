package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Android adapter for loading the platform-independent mode-line configuration. */
public final class SoulKeysModeLinePreferenceReader {
    private SoulKeysModeLinePreferenceReader() { }

    public static SoulKeysModeLineConfig fromPreferences(SharedPreferences preferences) {
        if (preferences == null) return SoulKeysModeLineConfig.defaults();
        int version = preferences.getInt(
                SoulKeysModeLineConfig.CONFIG_VERSION_KEY, 0);
        boolean hasSections = version >= SoulKeysModeLineConfig.CONFIG_VERSION
                && preferences.contains(SoulKeysModeLineConfig.LEFT_KEY)
                && preferences.contains(SoulKeysModeLineConfig.CENTER_KEY)
                && preferences.contains(SoulKeysModeLineConfig.RIGHT_KEY);
        String visibility = preferences.getString(
                SoulKeysModeLineConfig.VISIBILITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_VISIBLE);
        int density = preferences.getInt(
                SoulKeysModeLineConfig.DENSITY_KEY,
                SoulKeysModeLineConfig.DEFAULT_DENSITY);
        if (hasSections) {
            return SoulKeysModeLineConfig.fromSectionStorage(
                    preferences.getString(SoulKeysModeLineConfig.LEFT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_LEFT),
                    preferences.getString(SoulKeysModeLineConfig.CENTER_KEY,
                            SoulKeysModeLineConfig.DEFAULT_CENTER),
                    preferences.getString(SoulKeysModeLineConfig.RIGHT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_RIGHT),
                    visibility, density,
                    preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                            SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
        }
        return SoulKeysModeLineConfig.fromStorage(
                preferences.getString(SoulKeysModeLineConfig.ORDER_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ORDER),
                visibility, density,
                preferences.getInt(SoulKeysModeLineConfig.ALIGNMENT_KEY,
                        SoulKeysModeLineConfig.DEFAULT_ALIGNMENT));
    }
}
