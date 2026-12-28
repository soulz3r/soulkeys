package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Applies one visual preset family without clearing class or individual-key overrides. */
public final class SoulKeysVisualPresetApplier {
    private SoulKeysVisualPresetApplier() { }

    public static void applyKeyAppearance(SharedPreferences preferences,
            SoulKeysVisualPresets.KeyAppearance preset) {
        if (preferences == null || preset == null) return;
        preferences.edit()
                .putString("soulkeys_theme", preset.theme)
                .putString("soulkeys_key_fill", preset.fill)
                .putString("soulkeys_key_fill_custom_color", preset.customFill)
                .putString("soulkeys_key_shape", preset.shape)
                .putInt("soulkeys_key_radius", preset.radius)
                .putInt("soulkeys_key_gap", preset.gap)
                .putInt("soulkeys_key_fill_opacity", preset.fillOpacity)
                .putInt("soulkeys_key_border_width", preset.borderWidth)
                .putInt("soulkeys_key_shadow", preset.shadow)
                .putString("soulkeys_key_font", preset.font)
                .putString("soulkeys_key_label_weight", preset.weight)
                .putInt("soulkeys_key_label_scale", preset.labelScale)
                .putInt("soulkeys_key_label_opacity", preset.labelOpacity)
                .apply();
    }

    public static void applyPopupAppearance(SharedPreferences preferences,
            SoulKeysVisualPresets.PopupAppearance preset) {
        if (preferences == null || preset == null) return;
        preferences.edit()
                .putString("soulkeys_preview_background", preset.background)
                .putString("soulkeys_preview_background_color", preset.backgroundColor)
                .putString("soulkeys_preview_background_custom_color", preset.customBackground)
                .putString("soulkeys_preview_border_color", preset.borderColor)
                .putString("soulkeys_preview_border_custom_color", preset.customBorder)
                .putString("soulkeys_preview_shape", preset.shape)
                .putInt("soulkeys_preview_radius", preset.radius)
                .putInt("soulkeys_preview_padding", preset.padding)
                .putInt("soulkeys_preview_opacity", preset.opacity)
                .putInt("soulkeys_preview_border_width", preset.borderWidth)
                .putInt("soulkeys_preview_shadow", preset.shadow)
                .putInt("soulkeys_preview_width", preset.width)
                .putInt("soulkeys_preview_height", preset.height)
                .apply();
    }

    public static void applyPressMotion(SharedPreferences preferences,
            SoulKeysVisualPresets.PressMotion preset) {
        if (preferences == null || preset == null) return;
        preferences.edit()
                .putString("soulkeys_press_animation", preset.style)
                .putInt("soulkeys_press_speed", preset.speed)
                .putInt("soulkeys_press_intensity", preset.intensity)
                .apply();
    }

    public static void applyPopupMotion(SharedPreferences preferences,
            SoulKeysVisualPresets.PopupMotion preset) {
        if (preferences == null || preset == null) return;
        preferences.edit()
                .putString("soulkeys_preview_entry_animation", preset.entry)
                .putString("soulkeys_preview_exit_animation", preset.exit)
                .putString("soulkeys_popup_animation", preset.entry)
                .putString("soulkeys_preview_easing", preset.easing)
                .putInt("soulkeys_popup_speed", preset.speed)
                .putInt("soulkeys_preview_entry_duration", preset.entryDuration)
                .putInt("soulkeys_preview_exit_duration", preset.exitDuration)
                .putInt("soulkeys_preview_movement_intensity", preset.movement)
                .putInt("soulkeys_preview_scale_intensity", preset.scale)
                .apply();
    }

    public static void applyComplete(SharedPreferences preferences,
            SoulKeysVisualPresets.Complete preset) {
        if (preferences == null || preset == null) return;
        applyKeyAppearance(preferences, SoulKeysVisualPresets.keyAppearance(preset.keyAppearance));
        applyPressMotion(preferences, SoulKeysVisualPresets.pressMotion(preset.pressMotion));
        applyPopupAppearance(preferences, SoulKeysVisualPresets.popupAppearance(preset.popupAppearance));
        applyPopupMotion(preferences, SoulKeysVisualPresets.popupMotion(preset.popupMotion));
    }
}
