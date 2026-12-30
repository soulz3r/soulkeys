package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Resets the active mode-line configuration without deleting saved named profiles. */
final class SoulKeysSettingsModeLineReset {
    private SoulKeysSettingsModeLineReset() {
    }

    static void reset(SharedPreferences preferences) {
        if (preferences == null) return;
        String profileId = SoulKeysProfileStore.activeId(preferences);
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith("soulkeys_mode_line_")
                    && !SoulKeysModeLineConfig.PROFILE_MAP_KEY.equals(key)) {
                editor.remove(key);
            }
        }
        editor.apply();
        if (profileId != null && !profileId.isEmpty()) {
            SoulKeysProfileStore.captureModeLineProfile(preferences, profileId);
        }
    }
}
