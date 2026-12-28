package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/** Typed defaults, validation and per-profile storage for keyboard presentation and timing. */
public final class SoulKeysKeyboardSettings {
    public static final String PROFILE_MAP_KEY = "soulkeys_keyboard_profiles";
    private static final String MODE_LINE_SPACEBAR_MIGRATION_KEY =
            "soulkeys_mode_line_spacebar_removed_0_0_8_7";

    public static final String[] STRING_KEYS = {
        "soulkeys_theme", "soulkeys_key_font", "soulkeys_press_animation",
        "soulkeys_key_shape", "soulkeys_key_fill", "soulkeys_key_fill_custom_color",
        "soulkeys_key_label_weight",
        "soulkeys_key_label_color", "soulkeys_key_label_alignment",
        "soulkeys_key_label_custom_color", "soulkeys_hint_font", "soulkeys_hint_weight",
        "soulkeys_hint_color", "soulkeys_hint_alignment", "soulkeys_hint_custom_color",
        SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY,
        SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY
    };

    public static final String[] INTEGER_KEYS = {
        "soulkeys_key_radius", "soulkeys_key_gap", "soulkeys_key_border_width",
        "soulkeys_function_key_tint", "soulkeys_key_label_scale",
        "soulkeys_press_speed", "soulkeys_press_intensity", "soulkeys_motion_speed",
        "soulkeys_popup_speed",
        "soulkeys_key_shadow", "soulkeys_key_fill_opacity", "soulkeys_key_label_opacity",
        "soulkeys_key_label_offset_y", "soulkeys_hint_scale", "soulkeys_hint_opacity",
        "soulkeys_hint_offset_x", "soulkeys_hint_offset_y", "soulkeys_repeat_start_delay",
        "soulkeys_repeat_interval"
    };

    public static final String[] BOOLEAN_KEYS = {
        "soulkeys_reduce_motion", "soulkeys_key_labels_visible", "soulkeys_hint_visible",
        "soulkeys_sound_characters", "soulkeys_sound_space",
        "soulkeys_sound_delete", "soulkeys_sound_enter",
        "soulkeys_sound_modifiers", "soulkeys_sound_function"
    };

    private SoulKeysKeyboardSettings() { }

    private static String defaultString(String key) {
        if ("soulkeys_theme".equals(key)) return "phosphor";
        if ("soulkeys_key_font".equals(key)) return "system";
        if ("soulkeys_press_animation".equals(key)) return "spring";
        if ("soulkeys_key_shape".equals(key)) return "rounded";
        if ("soulkeys_key_fill".equals(key)) return "theme";
        if ("soulkeys_key_fill_custom_color".equals(key)) return "#202C24";
        if ("soulkeys_key_label_weight".equals(key)) return "medium";
        if ("soulkeys_key_label_color".equals(key)) return "theme";
        if ("soulkeys_key_label_alignment".equals(key)) return "center";
        if ("soulkeys_key_label_custom_color".equals(key)) return "#C6CAD8";
        if ("soulkeys_hint_font".equals(key)) return "system";
        if ("soulkeys_hint_weight".equals(key)) return "regular";
        if ("soulkeys_hint_color".equals(key)) return "theme";
        if ("soulkeys_hint_alignment".equals(key)) return "right";
        if ("soulkeys_hint_custom_color".equals(key)) return "#777D99";
        if (SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY.equals(key)
                || SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY.equals(key)) return "{}";
        return "";
    }

    private static int defaultInt(String key) {
        if ("soulkeys_key_radius".equals(key)) return 10;
        if ("soulkeys_key_gap".equals(key)) return 2;
        if ("soulkeys_key_label_scale".equals(key)) return 100;
        if ("soulkeys_press_speed".equals(key) || "soulkeys_press_intensity".equals(key)
                || "soulkeys_motion_speed".equals(key) || "soulkeys_popup_speed".equals(key)
                || "soulkeys_function_key_tint".equals(key)) return 100;
        if ("soulkeys_key_fill_opacity".equals(key)) return 100;
        if ("soulkeys_key_label_opacity".equals(key)
                || "soulkeys_hint_opacity".equals(key)) return 100;
        if ("soulkeys_hint_scale".equals(key)) return 100;
        if ("soulkeys_repeat_start_delay".equals(key)) return 400;
        if ("soulkeys_repeat_interval".equals(key)) return 50;
        return 0;
    }

    private static boolean defaultBoolean(String key) {
        return !"soulkeys_reduce_motion".equals(key);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static String normalizeString(String key, String value) {
        if ("soulkeys_theme".equals(key))
            return SoulKeysTheme.isValid(value) ? value : "phosphor";
        if ("soulkeys_key_font".equals(key))
            return oneOf(value, "system", "system", "sans", "serif", "monospace");
        if ("soulkeys_press_animation".equals(key)) {
            if ("off".equals(value)) return "off";
            return SoulKeysInteractionMotion.isPressStyle(value) ? value : "spring";
        }
        if (SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY.equals(key)
                || SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY.equals(key))
            return SoulKeysKeyStyleOverrides.normalizeJson(key, value);
        if ("soulkeys_key_shape".equals(key))
            return oneOf(value, "rounded", "rounded", "square", "pill");
        if ("soulkeys_key_fill".equals(key))
            return oneOf(value, "theme", "theme", "accent", "function", "custom");
        if ("soulkeys_key_fill_custom_color".equals(key))
            return validColor(value) ? value.toUpperCase(java.util.Locale.ROOT) : "#202C24";
        if ("soulkeys_key_label_weight".equals(key)
                || "soulkeys_hint_weight".equals(key))
            return oneOf(value, "medium", "regular", "medium", "bold");
        if ("soulkeys_key_label_color".equals(key)
                || "soulkeys_hint_color".equals(key))
            return oneOf(value, "theme", "theme", "accent", "muted", "custom");
        if ("soulkeys_key_label_alignment".equals(key))
            return oneOf(value, "center", "center", "left", "right");
        if ("soulkeys_hint_alignment".equals(key))
            return oneOf(value, "right", "right", "left");
        if ("soulkeys_key_label_custom_color".equals(key))
            return validColor(value) ? value.toUpperCase(java.util.Locale.ROOT) : "#C6CAD8";
        if ("soulkeys_hint_custom_color".equals(key))
            return validColor(value) ? value.toUpperCase(java.util.Locale.ROOT) : "#777D99";
        return defaultString(key);
    }

    private static String oneOf(String value, String fallback, String... choices) {
        if (value != null) {
            for (String choice : choices) if (choice.equals(value)) return choice;
        }
        return fallback;
    }

    private static boolean validColor(String value) {
        return value != null && value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?");
    }

    public static int normalizeInt(String key, int value) {
        if ("soulkeys_key_radius".equals(key)) return clamp(value, 0, 24);
        if ("soulkeys_key_gap".equals(key)) return clamp(value, 0, 6);
        if ("soulkeys_key_border_width".equals(key)) return clamp(value, 0, 4);
        if ("soulkeys_key_label_scale".equals(key)) return clamp(value, 60, 150);
        if ("soulkeys_function_key_tint".equals(key)) return clamp(value, 0, 100);
        if ("soulkeys_press_speed".equals(key) || "soulkeys_press_intensity".equals(key)
                || "soulkeys_motion_speed".equals(key) || "soulkeys_popup_speed".equals(key))
            return clamp(value, 50, 150);
        if ("soulkeys_key_fill_opacity".equals(key)) return clamp(value, 0, 100);
        if ("soulkeys_key_shadow".equals(key)) return clamp(value, 0, 8);
        if ("soulkeys_key_label_opacity".equals(key)) return clamp(value, 10, 100);
        if ("soulkeys_key_label_offset_y".equals(key)) return clamp(value, -10, 10);
        if ("soulkeys_hint_scale".equals(key)) return clamp(value, 60, 140);
        if ("soulkeys_hint_opacity".equals(key)) return clamp(value, 10, 100);
        if ("soulkeys_hint_offset_x".equals(key)
                || "soulkeys_hint_offset_y".equals(key)) return clamp(value, -12, 12);
        if ("soulkeys_repeat_start_delay".equals(key)) return clamp(value, 200, 800);
        if ("soulkeys_repeat_interval".equals(key)) return clamp(value, 25, 120);
        return defaultInt(key);
    }

    public static String string(SharedPreferences preferences, String key) {
        String value = defaultString(key);
        if (preferences != null) {
            try { value = preferences.getString(key, value); }
            catch (RuntimeException ignored) { }
        }
        return normalizeString(key, value);
    }

    public static int integer(SharedPreferences preferences, String key) {
        int value = defaultInt(key);
        if (preferences != null) {
            try { value = preferences.getInt(key, value); }
            catch (RuntimeException ignored) { }
        }
        return normalizeInt(key, value);
    }

    public static boolean bool(SharedPreferences preferences, String key) {
        if (preferences == null) return defaultBoolean(key);
        try { return preferences.getBoolean(key, defaultBoolean(key)); }
        catch (RuntimeException ignored) { return defaultBoolean(key); }
    }

    private static JSONObject readProfiles(SharedPreferences preferences) {
        try {
            return new JSONObject(preferences == null ? "{}"
                    : preferences.getString(PROFILE_MAP_KEY, "{}"));
        } catch (RuntimeException | JSONException ignored) {
            return new JSONObject();
        }
    }

    private static JSONObject capture(SharedPreferences preferences) {
        JSONObject result = new JSONObject();
        for (String key : STRING_KEYS) {
            try { result.put(key, string(preferences, key)); }
            catch (JSONException ignored) { }
        }
        for (String key : INTEGER_KEYS) {
            try { result.put(key, integer(preferences, key)); }
            catch (JSONException ignored) { }
        }
        for (String key : BOOLEAN_KEYS) {
            try { result.put(key, bool(preferences, key)); }
            catch (JSONException ignored) { }
        }
        return result;
    }

    private static void apply(SharedPreferences preferences, JSONObject values) {
        if (preferences == null) return;
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : STRING_KEYS) {
            editor.putString(key, normalizeString(key,
                    values == null ? null : values.optString(key, null)));
        }
        for (String key : INTEGER_KEYS) {
            Object raw = values == null ? null : values.opt(key);
            int value = raw instanceof Number
                    ? ((Number) raw).intValue() : defaultInt(key);
            editor.putInt(key, normalizeInt(key, value));
        }
        for (String key : BOOLEAN_KEYS) {
            Object raw = values == null ? null : values.opt(key);
            editor.putBoolean(key, raw instanceof Boolean
                    ? (Boolean) raw : defaultBoolean(key));
        }
        editor.apply();
    }

    public static void migrateDefaults(SharedPreferences preferences) {
        if (preferences == null) return;
        boolean migrated;
        try {
            migrated = preferences.getBoolean(MODE_LINE_SPACEBAR_MIGRATION_KEY, false);
        } catch (RuntimeException ignored) {
            migrated = false;
        }
        if (migrated) return;

        // The mode line is now always a dedicated seventh row. Remove the old
        // choice from top-level preferences and previously captured profiles.
        JSONObject profiles = readProfiles(preferences);
        java.util.Iterator<String> profileIds = profiles.keys();
        while (profileIds.hasNext()) {
            JSONObject profile = profiles.optJSONObject(profileIds.next());
            if (profile != null) profile.remove("soulkeys_mode_line_layout");
        }
        preferences.edit()
                .remove("soulkeys_mode_line_layout")
                .putString(PROFILE_MAP_KEY, profiles.toString())
                .putBoolean(MODE_LINE_SPACEBAR_MIGRATION_KEY, true)
                .apply();
    }
    public static void sanitizePreferences(SharedPreferences preferences) {
        if (preferences == null) return;
        migrateDefaults(preferences);
        apply(preferences, capture(preferences));
    }

    public static void captureProfile(SharedPreferences preferences, String id) {
        if (preferences == null || id == null || id.isEmpty()) return;
        JSONObject profiles = readProfiles(preferences);
        try {
            profiles.put(id, capture(preferences));
            preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
        } catch (JSONException ignored) { }
    }

    public static void copyProfile(SharedPreferences preferences,
            String sourceId, String targetId) {
        if (preferences == null || sourceId == null || targetId == null) return;
        JSONObject profiles = readProfiles(preferences);
        JSONObject source = profiles.optJSONObject(sourceId);
        if (source == null) return;
        try {
            profiles.put(targetId, new JSONObject(source.toString()));
            preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
        } catch (JSONException ignored) { }
    }

    public static void applyProfile(SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        JSONObject profiles = readProfiles(preferences);
        apply(preferences, profiles.optJSONObject(id));
    }

    public static void deleteProfile(SharedPreferences preferences, String id) {
        if (preferences == null || id == null) return;
        JSONObject profiles = readProfiles(preferences);
        profiles.remove(id);
        preferences.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }

    public static void reset(SharedPreferences.Editor editor) {
        if (editor == null) return;
        for (String key : STRING_KEYS) editor.remove(key);
        for (String key : INTEGER_KEYS) editor.remove(key);
        for (String key : BOOLEAN_KEYS) editor.remove(key);
    }
}
