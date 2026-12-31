package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Versioned backup and restore for SoulKeys-owned settings only. */
public final class SoulKeysSettingsBackup {
    private static final Set<String> STRING_KEYS = new HashSet<String>(Arrays.asList(
            "soulkeys_keyboard_layout", "soulkeys_editor_engine", "soulkeys_editor_mode",
            SoulKeysModeLineConfig.ORDER_KEY, SoulKeysModeLineConfig.VISIBILITY_KEY,
            SoulKeysModeLineConfig.LEFT_KEY, SoulKeysModeLineConfig.CENTER_KEY,
            SoulKeysModeLineConfig.RIGHT_KEY, SoulKeysModeLineConfig.PROFILE_MAP_KEY, SoulKeysModeLinePresets.PRESET_KEY,
            SoulKeysModeLinePresets.ANIMATION_KEY, SoulKeysModeLinePresets.STYLE_KEY,
            SoulKeysModeLinePresets.PALETTE_KEY, SoulKeysModeLinePresets.SHAPE_KEY,
            SoulKeysModeLinePresets.TYPEFACE_KEY, SoulKeysModeLinePresets.SURFACE_KEY,
            SoulKeysModeLineActions.STORAGE_KEY,
            "soulkeys_mode_line_accent", SoulKeysModeLinePresets.CUSTOM_TEXT_KEY,
            SoulKeysModeLinePresets.BORDER_SCOPE_KEY,
            SoulKeysModeLinePresets.BORDER_COLOR_KEY,
            SoulKeysModeLinePresets.RIGHT_POSITION_FORMAT_KEY,
            SoulKeysModeLinePresets.RIGHT_LANGUAGE_STYLE_KEY,
            SoulKeysModeLinePresets.SUGGESTIONS_SOURCE_KEY,
            "settings_height_portrait", "settings_height_landscape", "soulkeys_theme",
            "soulkeys_shift_animation", "soulkeys_fn_animation", "soulkeys_press_animation",
            "soulkeys_popup_animation", "soulkeys_key_font", "soulkeys_sound_pack", "soulkeys_saved_profiles",
            "soulkeys_text_snippets", "soulkeys_text_macros", "soulkeys_clipboard_shelf",
            "soulkeys_active_profile", "soulkeys_pinned_pages",
            "soulkeys_preview_font", "soulkeys_preview_weight", "soulkeys_preview_text_color",
            "soulkeys_preview_custom_text_color", "soulkeys_preview_background",
            "soulkeys_preview_background_color", "soulkeys_preview_background_custom_color",
            "soulkeys_preview_border_color", "soulkeys_preview_border_custom_color",
            "soulkeys_preview_shape",
            "soulkeys_preview_position", "soulkeys_preview_entry_animation",
            "soulkeys_preview_exit_animation", "soulkeys_preview_easing",
            "soulkeys_preview_entry_direction", "soulkeys_preview_exit_direction",
            "soulkeys_hint_font", SoulKeysPreviewSettings.PROFILE_MAP_KEY, SoulKeysKeyboardSettings.PROFILE_MAP_KEY,
            "soulkeys_key_shape", "soulkeys_key_fill", "soulkeys_key_fill_custom_color",
            "soulkeys_key_label_weight", "soulkeys_key_label_color",
            "soulkeys_key_label_alignment", "soulkeys_key_label_custom_color",
            "soulkeys_hint_weight", "soulkeys_hint_color", "soulkeys_hint_alignment",
            "soulkeys_hint_custom_color",
            SoulKeysKeyStyleOverrides.CLASS_STYLES_KEY,
            SoulKeysKeyStyleOverrides.KEY_OVERRIDES_KEY,
            SoulKeysKeymapStore.PREFERENCES_KEY, SoulKeysKeymapStore.PROFILE_MAP_KEY));
    private static final Set<String> INTEGER_KEYS = new HashSet<String>(Arrays.asList(
            "soulkeys_key_radius", "soulkeys_key_gap", "soulkeys_key_label_scale",
            "soulkeys_key_border_width", "soulkeys_function_key_tint",
            "soulkeys_motion_speed", "soulkeys_sound_volume",
            "soulkeys_haptic_strength", "soulkeys_haptic_duration",
            "soulkeys_shift_speed", "soulkeys_fn_speed", "soulkeys_press_speed",
            "soulkeys_popup_speed", "soulkeys_press_intensity",
            "soulkeys_preview_size", "soulkeys_preview_duration",
            "soulkeys_preview_radius", "soulkeys_preview_padding",
            "soulkeys_preview_border_width", "soulkeys_preview_opacity",
            "soulkeys_preview_width", "soulkeys_preview_height",
            "soulkeys_preview_offset_x", "soulkeys_preview_offset_y",
            "soulkeys_preview_max_duration", "soulkeys_preview_hide_delay",
            "soulkeys_preview_entry_duration", "soulkeys_preview_exit_duration",
            SoulKeysModeLineConfig.DENSITY_KEY, SoulKeysModeLineConfig.ALIGNMENT_KEY,
            SoulKeysModeLineConfig.CONFIG_VERSION_KEY,
            SoulKeysModeLinePresets.WIDTH_KEY, SoulKeysModeLinePresets.HEIGHT_KEY,
            SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY,
            SoulKeysModeLinePresets.GAP_KEY, SoulKeysModeLinePresets.RADIUS_KEY,
            SoulKeysModeLinePresets.OPACITY_KEY, SoulKeysModeLinePresets.TEXT_SCALE_KEY,
            SoulKeysModeLinePresets.BORDER_KEY,
            SoulKeysModeLinePresets.BORDER_OPACITY_KEY, SoulKeysModeLinePresets.BORDER_INSET_KEY,
            SoulKeysModeLinePresets.BORDER_RADIUS_KEY,
            SoulKeysModeLinePresets.RIGHT_GAP_KEY, SoulKeysModeLinePresets.RIGHT_INSET_KEY,
            SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY,
            SoulKeysModeLinePresets.ANIMATION_SPEED_KEY,
            "soulkeys_preview_movement_intensity", "soulkeys_preview_scale_intensity",
            "soulkeys_preview_shadow", "soulkeys_hint_scale", "soulkeys_hint_opacity",
            "soulkeys_hint_offset_x", "soulkeys_hint_offset_y",
            "soulkeys_key_shadow", "soulkeys_key_fill_opacity", "soulkeys_key_label_opacity",
            "soulkeys_key_label_offset_y", "soulkeys_repeat_start_delay",
            "soulkeys_repeat_interval"));
    private static final Set<String> BOOLEAN_KEYS = new HashSet<String>(Arrays.asList(
            "sound_on", "vibrate_on", "soulkeys_preview_enabled", "soulkeys_reduce_motion",
            "soulkeys_preview_special_keys", "soulkeys_preview_hold_visible",
            "soulkeys_key_labels_visible", "soulkeys_hint_visible",
            "soulkeys_sound_characters", "soulkeys_sound_space",
            "soulkeys_sound_delete", "soulkeys_sound_enter",
            "soulkeys_sound_modifiers", "soulkeys_sound_function",
            SoulKeysModeLinePresets.RIGHT_DIVIDER_KEY,
            SoulKeysModeLinePresets.SUGGESTIONS_ENABLED_KEY,
            SoulKeysModeLinePresets.SUGGESTIONS_LEARN_KEY,
            SoulKeysTerminalAppPolicy.ALLOW_READLINE_KEY,
            SoulKeysTerminalAppPolicy.ALLOW_SUGGESTIONS_KEY));

    private SoulKeysSettingsBackup() {
    }

    public static String exportJson(SharedPreferences preferences) throws JSONException {
        JSONObject root = new JSONObject();
        JSONObject values = new JSONObject();
        Map<String, ?> all = preferences.getAll();
        for (String key : STRING_KEYS) {
            Object value = all.get(key);
            if (value instanceof String) values.put(key, value);
        }
        for (String key : INTEGER_KEYS) {
            Object value = all.get(key);
            if (value instanceof Integer) values.put(key, value);
        }
        for (String key : BOOLEAN_KEYS) {
            Object value = all.get(key);
            if (value instanceof Boolean) values.put(key, value);
        }
        for (Map.Entry<String, ?> entry : all.entrySet()) {
            if (isModeLineComponentPreference(entry.getKey())) {
                Object value = entry.getValue();
                if (value instanceof String || value instanceof Integer) {
                    values.put(entry.getKey(), value);
                }
            }
        }
        root.put("format", "soulkeys-settings");
        root.put("version", 1);
        root.put("preferences", values);
        return root.toString(2);
    }

    public static int importJson(SharedPreferences preferences, String encoded)
            throws JSONException {
        JSONObject root = new JSONObject(encoded);
        if (!"soulkeys-settings".equals(root.optString("format"))
                || root.optInt("version", -1) != 1) {
            throw new JSONException("Unsupported SoulKeys settings backup");
        }
        JSONObject values = root.optJSONObject("preferences");
        if (values == null) throw new JSONException("Backup has no preferences object");

        for (String key : STRING_KEYS) {
            if (values.has(key) && !values.isNull(key)
                    && !(values.opt(key) instanceof String)) {
                throw new JSONException("Invalid string preference: " + key);
            }
        }
        for (String key : INTEGER_KEYS) {
            if (!values.has(key) || values.isNull(key)) continue;
            Object value = values.opt(key);
            if (!(value instanceof Number)
                    || !SoulKeysBackupIntegerValidator.isValid((Number) value)) {
                throw new JSONException("Invalid integer preference: " + key);
            }
        }
        for (String key : BOOLEAN_KEYS) {
            if (values.has(key) && !values.isNull(key)
                    && !(values.opt(key) instanceof Boolean)) {
                throw new JSONException("Invalid boolean preference: " + key);
            }
        }

        java.util.Iterator<String> dynamicKeys = values.keys();
        while (dynamicKeys.hasNext()) {
            String key = dynamicKeys.next();
            if (!isModeLineComponentPreference(key) || values.isNull(key)) continue;
            Object value = values.opt(key);
            if (isModeLineComponentIntegerPreference(key)) {
                if (!(value instanceof Number)
                        || !SoulKeysBackupIntegerValidator.isValid((Number) value)) {
                    throw new JSONException("Invalid mode-line component setting: " + key);
                }
            } else if (!(value instanceof String)) {
                throw new JSONException("Invalid mode-line component setting: " + key);
            }
        }

        SharedPreferences.Editor editor = preferences.edit();
        // Restore is a snapshot operation: values absent from an older backup
        // return to defaults instead of leaking settings from the current device.
        for (String key : STRING_KEYS) editor.remove(key);
        for (String key : INTEGER_KEYS) editor.remove(key);
        for (String key : BOOLEAN_KEYS) editor.remove(key);
        for (String key : preferences.getAll().keySet()) {
            if (isModeLineComponentPreference(key)) editor.remove(key);
        }
        int imported = 0;
        for (String key : STRING_KEYS) {
            if (values.has(key) && !values.isNull(key)) {
                String value = values.optString(key, null);
                if (value != null) {
                    if (SoulKeysModeLineActions.STORAGE_KEY.equals(key)) {
                        value = SoulKeysModeLineActions.normalizeStorage(value);
                    }
                    editor.putString(key, value);
                    imported++;
                }
            }
        }
        for (String key : INTEGER_KEYS) {
            if (values.has(key) && !values.isNull(key)) {
                Object value = values.opt(key);
                if (value instanceof Number) {
                    int number = ((Number) value).intValue();
                    if ("soulkeys_key_radius".equals(key)) number = clamp(number, 4, 16);
                    else if ("soulkeys_key_gap".equals(key)) number = clamp(number, 0, 6);
                    else if ("soulkeys_key_label_scale".equals(key)) number = clamp(number, 80, 120);
                    else if ("soulkeys_key_border_width".equals(key)) number = clamp(number, 0, 3);
                    else if ("soulkeys_function_key_tint".equals(key)) number = clamp(number, 0, 100);
                    else if ("soulkeys_motion_speed".equals(key)) number = clamp(number, 50, 150);
                    else if ("soulkeys_shift_speed".equals(key)
                            || "soulkeys_fn_speed".equals(key)
                            || "soulkeys_press_speed".equals(key)
                            || "soulkeys_popup_speed".equals(key)
                            || "soulkeys_press_intensity".equals(key)) number = clamp(number, 50, 150);
                    else if (SoulKeysModeLineConfig.DENSITY_KEY.equals(key)
                            || SoulKeysModeLineConfig.ALIGNMENT_KEY.equals(key)) number = clamp(number, 0, 2);
                    else if (SoulKeysModeLineConfig.CONFIG_VERSION_KEY.equals(key)) {
                        number = clamp(number, 0, SoulKeysModeLineConfig.CONFIG_VERSION);
                    }
                    else if (SoulKeysModeLinePresets.WIDTH_KEY.equals(key)) number = clamp(number, 60, 100);
                    else if (SoulKeysModeLinePresets.HEIGHT_KEY.equals(key)) number = clamp(number, 16, 42);
                    else if (SoulKeysModeLinePresets.ROW_HEIGHT_SCALE_KEY.equals(key)) {
                        number = clamp(number, 100, 180);
                    }
                    else if (SoulKeysModeLinePresets.GAP_KEY.equals(key)) number = clamp(number, 0, 14);
                    else if (SoulKeysModeLinePresets.RADIUS_KEY.equals(key)) number = clamp(number, 0, 16);
                    else if (SoulKeysModeLinePresets.OPACITY_KEY.equals(key)) number = clamp(number, 20, 100);
                    else if (SoulKeysModeLinePresets.TEXT_SCALE_KEY.equals(key)) number = clamp(number, 75, 140);
                    else if (SoulKeysModeLinePresets.BORDER_KEY.equals(key)) number = clamp(number, 0, 3);
                    else if (SoulKeysModeLinePresets.BORDER_OPACITY_KEY.equals(key)) number = clamp(number, 10, 100);
                    else if (SoulKeysModeLinePresets.BORDER_INSET_KEY.equals(key)) number = clamp(number, 0, 8);
                    else if (SoulKeysModeLinePresets.BORDER_RADIUS_KEY.equals(key)) number = clamp(number, 0, 16);
                    else if (SoulKeysModeLinePresets.RIGHT_GAP_KEY.equals(key)) number = clamp(number, 0, 14);
                    else if (SoulKeysModeLinePresets.RIGHT_INSET_KEY.equals(key)) number = clamp(number, 0, 24);
                    else if (SoulKeysModeLinePresets.RIGHT_GLOBE_SCALE_KEY.equals(key)) number = clamp(number, 70, 140);
                    else if (SoulKeysModeLinePresets.ANIMATION_SPEED_KEY.equals(key)) number = clamp(number, 50, 150);
                    else if ("soulkeys_sound_volume".equals(key)) number = clamp(number, 0, 100);
                    else if ("soulkeys_haptic_strength".equals(key)) number = clamp(number, 10, 100);
                    else if ("soulkeys_haptic_duration".equals(key)) number = clamp(number, 8, 50);
                    else if ("soulkeys_preview_size".equals(key)) number = clamp(number, 20, 34);
                    else if ("soulkeys_preview_duration".equals(key)) number = clamp(number, 120, 360);
                    else if ("soulkeys_preview_radius".equals(key)) number = clamp(number, 0, 24);
                    else if ("soulkeys_preview_padding".equals(key)) number = clamp(number, 0, 16);
                    else if ("soulkeys_preview_border_width".equals(key)) number = clamp(number, 0, 3);
                    else if ("soulkeys_preview_opacity".equals(key)) number = clamp(number, 20, 100);
                    else if ("soulkeys_preview_width".equals(key)) number = clamp(number, 0, 96);
                    else if ("soulkeys_preview_height".equals(key)) number = clamp(number, 32, 72);
                    else if ("soulkeys_preview_offset_x".equals(key)
                            || "soulkeys_preview_offset_y".equals(key)) number = clamp(number, -48, 48);
                    else if ("soulkeys_preview_max_duration".equals(key)) number = clamp(number, 200, 2000);
                    else if ("soulkeys_preview_hide_delay".equals(key)) number = clamp(number, 0, 300);
                    else if ("soulkeys_preview_entry_duration".equals(key)
                            || "soulkeys_preview_exit_duration".equals(key)) number = clamp(number, 60, 400);
                    else if ("soulkeys_preview_movement_intensity".equals(key)) number = clamp(number, 0, 200);
                    else if ("soulkeys_preview_scale_intensity".equals(key)) number = clamp(number, 0, 150);
                    else if ("soulkeys_preview_shadow".equals(key)) number = clamp(number, 0, 12);
                    else if ("soulkeys_hint_scale".equals(key)) number = clamp(number, 60, 140);
                    else if ("soulkeys_hint_opacity".equals(key)) number = clamp(number, 10, 100);
                    else if ("soulkeys_hint_offset_x".equals(key)
                            || "soulkeys_hint_offset_y".equals(key)) number = clamp(number, -12, 12);
                    editor.putInt(key, number);
                    imported++;
                }
            }
        }
        for (String key : BOOLEAN_KEYS) {
            if (values.has(key) && !values.isNull(key)) {
                Object value = values.opt(key);
                if (value instanceof Boolean) {
                    editor.putBoolean(key, (Boolean) value);
                    imported++;
                }
            }
        }
        java.util.Iterator<String> importedDynamicKeys = values.keys();
        while (importedDynamicKeys.hasNext()) {
            String key = importedDynamicKeys.next();
            if (!isModeLineComponentPreference(key) || values.isNull(key)) continue;
            Object value = values.opt(key);
            if (value instanceof Number) {
                int number = ((Number) value).intValue();
                if (key.endsWith("_scale")) number = clamp(number, 75, 140);
                else if (key.endsWith("_padding")) number = clamp(number, 0, 12);
                else if (key.endsWith("_radius")) number = clamp(number, 0, 14);
                else if (key.endsWith("_gap")) number = clamp(number, 0, 8);
                else if (key.endsWith("_border")) number = clamp(number, 0, 3);
                else if (key.endsWith("_inactiveOpacity")) number = clamp(number, 0, 100);
                editor.putInt(key, number);
                imported++;
            } else if (value instanceof String) {
                editor.putString(key, (String) value);
                imported++;
            }
        }
        editor.apply();
        SoulKeysPreviewSettings.sanitizePreferences(preferences);
        SoulKeysKeyboardSettings.sanitizePreferences(preferences);
        SoulKeysKeymapStore.sanitizePreferences(preferences);
        SoulKeysPreferences.migrate(preferences);
        return imported;
    }

    private static boolean isModeLineComponentPreference(String key) {
        if (key == null) return false;
        for (SoulKeysModeLine.ComponentId component : SoulKeysModeLine.ComponentId.values()) {
            String prefix = SoulKeysModeLinePresets.componentKey(component, "");
            if (!key.startsWith(prefix)) continue;
            String setting = key.substring(prefix.length());
            return "label".equals(setting) || "scale".equals(setting)
                    || "padding".equals(setting) || "color".equals(setting)
                    || "weight".equals(setting) || "shape".equals(setting)
                    || "fill".equals(setting) || "radius".equals(setting)
                    || "gap".equals(setting) || "border".equals(setting)
                    || "borderColor".equals(setting) || "fillColor".equals(setting)
                    || "textColor".equals(setting) || "borderColorValue".equals(setting)
                    || "inactiveOpacity".equals(setting);
        }
        return false;
    }

    private static boolean isModeLineComponentIntegerPreference(String key) {
        return key != null && (key.endsWith("_scale") || key.endsWith("_padding")
                || key.endsWith("_radius") || key.endsWith("_gap")
                || key.endsWith("_border") || key.endsWith("_inactiveOpacity"));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
