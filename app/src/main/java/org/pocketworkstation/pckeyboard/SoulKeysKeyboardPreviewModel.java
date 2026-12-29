package org.pocketworkstation.pckeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** Shared selection and key lookup for Settings previews that render the real keyboard model. */
final class SoulKeysKeyboardPreviewModel {
    private SoulKeysKeyboardPreviewModel() { }

    static int resource(SharedPreferences preferences) {
        return SoulKeysPreferences.getKeyboardLayout(preferences)
                == SoulKeysModes.KeyboardLayout.STANDARD
                ? R.xml.soulkeys_standard_seventh : R.xml.kbd_compact_seventh;
    }

    static int heightPercent(Context context, SharedPreferences preferences) {
        String key = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE
                ? "settings_height_landscape" : "settings_height_portrait";
        String raw = "30";
        if (preferences != null) {
            try { raw = preferences.getString(key, "30"); }
            catch (RuntimeException ignored) { }
        }
        try {
            return Math.max(20, Math.min(45,
                    Integer.parseInt(raw.replace("%", "").trim())));
        } catch (RuntimeException ignored) {
            return 30;
        }
    }

    static LatinKeyboard create(Context context, SharedPreferences preferences) {
        return new LatinKeyboard(context, resource(preferences), 0,
                heightPercent(context, preferences));
    }

    static Keyboard.Key representativeKey(Keyboard keyboard,
            String keyClass, String keyLabel) {
        if (keyboard == null || keyboard.getKeys() == null) return null;
        String role = SoulKeysKeyIdentity.classForLabel(keyLabel);
        if (role == null) role = keyClass;
        if (role == null) role = "letter";

        Integer primaryCode = parsePrimaryCode(keyLabel);
        String labelId = keyLabel == null || keyLabel.startsWith("code:")
                ? null : SoulKeysKeyIdentity.fromLabel(keyLabel);
        Keyboard.Key fallback = null;
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key == null || key.width <= 0 || key.height <= 0
                    || !role.equals(SoulKeysKeyStyleOverrides.classify(key))) continue;
            if (primaryCode != null && key.codes != null && key.codes.length > 0
                    && key.codes[0] == primaryCode.intValue()) return key;
            if (labelId != null) {
                if (key.label != null && labelId.equals(
                        SoulKeysKeyIdentity.fromLabel(key.label.toString()))) return key;
                if (key.shiftLabel != null && labelId.equals(
                        SoulKeysKeyIdentity.fromLabel(key.shiftLabel.toString()))) return key;
            }
            if (fallback == null) fallback = key;
        }
        return fallback;
    }

    private static Integer parsePrimaryCode(String keyLabel) {
        if (keyLabel == null || !keyLabel.startsWith("code:")) return null;
        try { return Integer.valueOf(keyLabel.substring(5).trim()); }
        catch (NumberFormatException ignored) { return null; }
    }
}
