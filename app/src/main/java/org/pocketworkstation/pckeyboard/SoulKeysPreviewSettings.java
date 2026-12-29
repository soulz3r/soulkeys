package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;

/** Typed validation and profile persistence for character-preview appearance and behavior. */
public final class SoulKeysPreviewSettings {
    public static final String PROFILE_MAP_KEY = "soulkeys_preview_profiles";

    public static final String[] STRING_KEYS = {
        "soulkeys_preview_font", "soulkeys_preview_weight", "soulkeys_preview_text_color",
        "soulkeys_preview_custom_text_color", "soulkeys_preview_background",
        "soulkeys_preview_background_color", "soulkeys_preview_background_custom_color",
        "soulkeys_preview_border_color", "soulkeys_preview_border_custom_color",
        "soulkeys_preview_shape",
        "soulkeys_preview_position", "soulkeys_preview_entry_animation",
        "soulkeys_preview_exit_animation", "soulkeys_preview_easing",
        "soulkeys_preview_entry_direction", "soulkeys_preview_exit_direction",
        "soulkeys_hint_font"
    };
    public static final String[] INTEGER_KEYS = {
        "soulkeys_preview_radius", "soulkeys_preview_padding", "soulkeys_preview_border_width",
        "soulkeys_preview_opacity", "soulkeys_preview_width", "soulkeys_preview_height",
        "soulkeys_preview_offset_x", "soulkeys_preview_offset_y",
        "soulkeys_preview_size", "soulkeys_preview_duration",
        "soulkeys_preview_max_duration", "soulkeys_preview_hide_delay",
        "soulkeys_preview_entry_duration", "soulkeys_preview_exit_duration",
        "soulkeys_preview_movement_intensity", "soulkeys_preview_scale_intensity",
        "soulkeys_preview_shadow", "soulkeys_hint_scale", "soulkeys_hint_opacity",
        "soulkeys_hint_offset_x", "soulkeys_hint_offset_y"
    };
    public static final String[] BOOLEAN_KEYS = {
        "soulkeys_preview_enabled", "soulkeys_preview_special_keys",
        "soulkeys_preview_hold_visible"
    };

    private SoulKeysPreviewSettings() { }

    private static String readString(SharedPreferences p, String key, String fallback) {
        if (p == null) return fallback;
        try { return p.getString(key, fallback); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static String defaultString(String key, SharedPreferences p) {
        if ("soulkeys_hint_font".equals(key)) return "system";
        if ("soulkeys_preview_font".equals(key)) return "system";
        if ("soulkeys_preview_weight".equals(key)) return "medium";
        if ("soulkeys_preview_text_color".equals(key)) return "accent";
        if ("soulkeys_preview_custom_text_color".equals(key)) return "#B8E49B";
        if ("soulkeys_preview_background".equals(key)) return "none";
        if ("soulkeys_preview_background_color".equals(key)) return "surface";
        if ("soulkeys_preview_background_custom_color".equals(key)) return "#202C24";
        if ("soulkeys_preview_border_color".equals(key)) return "accent";
        if ("soulkeys_preview_border_custom_color".equals(key)) return "#B8E49B";
        if ("soulkeys_preview_shape".equals(key)) return "rounded";
        if ("soulkeys_preview_position".equals(key)) return "above_key";
        if ("soulkeys_preview_entry_animation".equals(key))
            return readString(p, "soulkeys_popup_animation", "bounce");
        if ("soulkeys_preview_exit_animation".equals(key)) return "fade";
        if ("soulkeys_preview_easing".equals(key)) return "system";
        if ("soulkeys_preview_entry_direction".equals(key)) return "up";
        if ("soulkeys_preview_exit_direction".equals(key)) return "down";
        return "";
    }

    public static String string(SharedPreferences p, String key) {
        return normalizeString(key, readString(p, key, defaultString(key, p)), p);
    }

    public static int integer(SharedPreferences p, String key) {
        int fallback = defaultInt(key);
        int value = fallback;
        if (p != null) {
            try { value = p.getInt(key, fallback); }
            catch (RuntimeException ignored) { value = fallback; }
        }
        return normalizeInt(key, value);
    }

    public static boolean bool(SharedPreferences p, String key) {
        boolean fallback = "soulkeys_preview_hold_visible".equals(key)
                || "soulkeys_preview_enabled".equals(key);
        if (p == null) return fallback;
        try { return p.getBoolean(key, fallback); }
        catch (RuntimeException ignored) { return fallback; }
    }

    private static int defaultInt(String key) {
        if ("soulkeys_preview_radius".equals(key)) return 8;
        if ("soulkeys_preview_padding".equals(key)) return 5;
        if ("soulkeys_preview_border_width".equals(key)) return 0;
        if ("soulkeys_preview_opacity".equals(key)) return 100;
        if ("soulkeys_preview_width".equals(key)) return 0;
        if ("soulkeys_preview_height".equals(key)) return 44;
        if ("soulkeys_preview_size".equals(key)) return 26;
        if ("soulkeys_preview_duration".equals(key)) return 180;
        if ("soulkeys_preview_max_duration".equals(key)) return 900;
        if ("soulkeys_preview_entry_duration".equals(key)) return 210;
        if ("soulkeys_preview_exit_duration".equals(key)) return 130;
        if ("soulkeys_preview_movement_intensity".equals(key)) return 100;
        if ("soulkeys_preview_scale_intensity".equals(key)) return 100;
        if ("soulkeys_preview_shadow".equals(key)) return 0;
        if ("soulkeys_hint_scale".equals(key)) return 100;
        if ("soulkeys_hint_opacity".equals(key)) return 75;
        return 0;
    }

    private static String oneOf(String value, String fallback, String... options) {
        if (value != null) {
            for (String option : options) if (option.equals(value)) return option;
        }
        return fallback;
    }

    public static String normalizeString(String key, String value, SharedPreferences p) {
        if ("soulkeys_hint_font".equals(key))
            return oneOf(value, "system", "system", "sans", "serif", "monospace");
        if ("soulkeys_preview_font".equals(key))
            return oneOf(value, "system", "system", "sans", "serif", "monospace");
        if ("soulkeys_preview_weight".equals(key))
            return oneOf(value, "medium", "regular", "medium", "bold");
        if ("soulkeys_preview_text_color".equals(key))
            return oneOf(value, "accent", "accent", "key", "custom");
        if ("soulkeys_preview_custom_text_color".equals(key))
            return value != null && value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")
                    ? value.toUpperCase(java.util.Locale.ROOT) : "#B8E49B";
        if ("soulkeys_preview_background".equals(key))
            return oneOf(value, "none", "none", "solid", "translucent");
        if ("soulkeys_preview_background_color".equals(key))
            return oneOf(value, "surface", "surface", "key", "accent", "custom");
        if ("soulkeys_preview_background_custom_color".equals(key))
            return value != null && value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")
                    ? value.toUpperCase(java.util.Locale.ROOT) : "#202C24";
        if ("soulkeys_preview_border_color".equals(key))
            return oneOf(value, "accent", "accent", "text", "muted", "custom");
        if ("soulkeys_preview_border_custom_color".equals(key))
            return value != null && value.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")
                    ? value.toUpperCase(java.util.Locale.ROOT) : "#B8E49B";
        if ("soulkeys_preview_shape".equals(key))
            return oneOf(value, "rounded", "rounded", "pill", "square", "keycap");
        if ("soulkeys_preview_position".equals(key))
            return oneOf(value, "above_key", "above_key", "centered");
        if ("soulkeys_preview_entry_animation".equals(key)) {
            String migrated = "slide".equals(value) ? "slide-left" : value;
            return oneOf(migrated, defaultString(key, p),
                    withOff(SoulKeysInteractionMotion.popupEntryStyles()));
        }
        if ("soulkeys_preview_exit_animation".equals(key)) {
            String migrated = "slide".equals(value) ? "slide-left" : value;
            return oneOf(migrated, defaultString(key, p),
                    withOff(SoulKeysInteractionMotion.popupExitStyles()));
        }
        if ("soulkeys_preview_easing".equals(key))
            return oneOf(value, "system", "system", "decelerate", "accelerate",
                    "bounce", "overshoot", "linear");
        if ("soulkeys_preview_entry_direction".equals(key)
                || "soulkeys_preview_exit_direction".equals(key))
            return oneOf(value, "up", "up", "down", "left", "right", "center");
        return defaultString(key, p);
    }

    private static String[] withOff(String[] styles) {
        String[] result = java.util.Arrays.copyOf(styles, styles.length + 1);
        result[styles.length] = "off";
        return result;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int normalizeInt(String key, int value) {
        if ("soulkeys_preview_radius".equals(key)) return clamp(value, 0, 24);
        if ("soulkeys_preview_padding".equals(key)) return clamp(value, 0, 16);
        if ("soulkeys_preview_border_width".equals(key)) return clamp(value, 0, 3);
        if ("soulkeys_preview_opacity".equals(key)) return clamp(value, 20, 100);
        if ("soulkeys_preview_width".equals(key)) return clamp(value, 0, 96);
        if ("soulkeys_preview_height".equals(key)) return clamp(value, 32, 72);
        if ("soulkeys_preview_size".equals(key)) return clamp(value, 20, 34);
        if ("soulkeys_preview_duration".equals(key)) return clamp(value, 120, 360);
        if ("soulkeys_preview_offset_x".equals(key)
                || "soulkeys_preview_offset_y".equals(key)) return clamp(value, -48, 48);
        if ("soulkeys_preview_max_duration".equals(key)) return clamp(value, 200, 2000);
        if ("soulkeys_preview_hide_delay".equals(key)) return clamp(value, 0, 300);
        if ("soulkeys_preview_entry_duration".equals(key)
                || "soulkeys_preview_exit_duration".equals(key)) return clamp(value, 60, 400);
        if ("soulkeys_preview_movement_intensity".equals(key)) return clamp(value, 0, 200);
        if ("soulkeys_preview_scale_intensity".equals(key)) return clamp(value, 0, 150);
        if ("soulkeys_preview_shadow".equals(key)) return clamp(value, 0, 12);
        if ("soulkeys_hint_scale".equals(key)) return clamp(value, 60, 140);
        if ("soulkeys_hint_opacity".equals(key)) return clamp(value, 10, 100);
        if ("soulkeys_hint_offset_x".equals(key)
                || "soulkeys_hint_offset_y".equals(key)) return clamp(value, -12, 12);
        return defaultInt(key);
    }

    private static JSONObject readProfiles(SharedPreferences p) {
        try { return new JSONObject(readString(p, PROFILE_MAP_KEY, "{}")); }
        catch (JSONException ignored) { return new JSONObject(); }
    }

    private static JSONObject capture(SharedPreferences p) {
        JSONObject result = new JSONObject();
        for (String key : STRING_KEYS) {
            try { result.put(key, string(p, key)); }
            catch (JSONException ignored) { }
        }
        for (String key : INTEGER_KEYS) {
            try { result.put(key, integer(p, key)); }
            catch (JSONException ignored) { }
        }
        for (String key : BOOLEAN_KEYS) {
            try { result.put(key, bool(p, key)); }
            catch (JSONException ignored) { }
        }
        return result;
    }

    private static void apply(SharedPreferences p, JSONObject values) {
        if (p == null) return;
        SharedPreferences.Editor editor = p.edit();
        for (String key : STRING_KEYS) {
            String value = values == null ? null : values.optString(key, null);
            editor.putString(key, normalizeString(key, value, p));
        }
        for (String key : INTEGER_KEYS) {
            Object raw = values == null ? null : values.opt(key);
            int value = raw instanceof Number ? ((Number) raw).intValue() : defaultInt(key);
            editor.putInt(key, normalizeInt(key, value));
        }
        for (String key : BOOLEAN_KEYS) {
            Object raw = values == null ? null : values.opt(key);
            editor.putBoolean(key, raw instanceof Boolean && (Boolean) raw);
        }
        editor.apply();
    }

    public static int borderColor(SharedPreferences preferences, String theme) {
        String mode = string(preferences, "soulkeys_preview_border_color");
        if ("text".equals(mode)) {
            return SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        }
        if ("muted".equals(mode)) {
            return SoulKeysTheme.hint(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
        }
        if ("custom".equals(mode)) {
            try {
                return android.graphics.Color.parseColor(
                        string(preferences, "soulkeys_preview_border_custom_color"));
            } catch (IllegalArgumentException ignored) { }
        }
        return SoulKeysTheme.accent(theme);
    }

    public static void sanitizePreferences(SharedPreferences p) {
        if (p != null) apply(p, capture(p));
    }

    public static void resetAppearanceAndBehavior(SharedPreferences.Editor editor) {
        for (String key : STRING_KEYS) {
            if (!"soulkeys_preview_entry_animation".equals(key)
                    && !"soulkeys_preview_exit_animation".equals(key)
                    && !"soulkeys_preview_easing".equals(key)) editor.remove(key);
        }
        for (String key : INTEGER_KEYS) {
            if (!"soulkeys_preview_entry_duration".equals(key)
                    && !"soulkeys_preview_exit_duration".equals(key)) editor.remove(key);
        }
        for (String key : BOOLEAN_KEYS) editor.remove(key);
    }

    public static void resetPopupAppearance(SharedPreferences.Editor editor) {
        if (editor == null) return;
        editor.remove("soulkeys_preview_background")
                .remove("soulkeys_preview_background_color")
                .remove("soulkeys_preview_background_custom_color")
                .remove("soulkeys_preview_border_color")
                .remove("soulkeys_preview_border_custom_color")
                .remove("soulkeys_preview_shape")
                .remove("soulkeys_preview_radius")
                .remove("soulkeys_preview_padding")
                .remove("soulkeys_preview_border_width")
                .remove("soulkeys_preview_opacity")
                .remove("soulkeys_preview_width")
                .remove("soulkeys_preview_height")
                .remove("soulkeys_preview_shadow");
    }

    public static void resetMotion(SharedPreferences.Editor editor) {
        editor.remove("soulkeys_preview_entry_animation")
                .remove("soulkeys_preview_exit_animation")
                .remove("soulkeys_preview_easing")
                .remove("soulkeys_preview_entry_duration")
                .remove("soulkeys_preview_exit_duration")
                .remove("soulkeys_preview_entry_direction")
                .remove("soulkeys_preview_exit_direction")
                .remove("soulkeys_preview_movement_intensity")
                .remove("soulkeys_preview_scale_intensity");
    }

    public static void reset(SharedPreferences.Editor editor) {
        resetAppearanceAndBehavior(editor);
        resetMotion(editor);
    }

    public static void captureProfile(SharedPreferences p, String id) {
        if (p == null || id == null) return;
        JSONObject profiles = readProfiles(p);
        try { profiles.put(id, capture(p)); }
        catch (JSONException ignored) { return; }
        p.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }

    public static void copyProfile(SharedPreferences p, String sourceId, String targetId) {
        if (p == null || sourceId == null || targetId == null) return;
        JSONObject profiles = readProfiles(p);
        JSONObject source = profiles.optJSONObject(sourceId);
        if (source == null) return;
        try {
            profiles.put(targetId, new JSONObject(source.toString()));
            p.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
        } catch (JSONException ignored) { }
    }

    public static void applyProfile(SharedPreferences p, String id) {
        if (p == null || id == null) return;
        apply(p, readProfiles(p).optJSONObject(id));
    }

    public static void deleteProfile(SharedPreferences p, String id) {
        if (p == null || id == null) return;
        JSONObject profiles = readProfiles(p);
        profiles.remove(id);
        p.edit().putString(PROFILE_MAP_KEY, profiles.toString()).apply();
    }
}
