package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Named, reproducible combinations for keypress and character-preview motion. */
public final class SoulKeysInteractionPresets {
    public static final class Preset {
        public final String id;
        public final String label;
        public final String pressStyle;
        public final int pressSpeed;
        public final int pressIntensity;
        public final String popupEntry;
        public final String popupExit;
        public final int popupSpeed;
        public final String popupBackground;
        public final String popupBackgroundColor;
        public final String popupShape;
        public final int popupRadius;
        public final int popupBorderWidth;
        public final int popupOpacity;
        public final int popupShadow;

        private Preset(String id, String label, String pressStyle, int pressSpeed,
                int pressIntensity, String popupEntry, String popupExit, int popupSpeed,
                String popupBackground, String popupBackgroundColor, String popupShape,
                int popupRadius, int popupBorderWidth, int popupOpacity, int popupShadow) {
            this.id = id;
            this.label = label;
            this.pressStyle = pressStyle;
            this.pressSpeed = clamp(pressSpeed, 50, 150);
            this.pressIntensity = clamp(pressIntensity, 50, 150);
            this.popupEntry = popupEntry;
            this.popupExit = popupExit;
            this.popupSpeed = clamp(popupSpeed, 50, 150);
            this.popupBackground = popupBackground;
            this.popupBackgroundColor = popupBackgroundColor;
            this.popupShape = popupShape;
            this.popupRadius = clamp(popupRadius, 0, 24);
            this.popupBorderWidth = clamp(popupBorderWidth, 0, 3);
            this.popupOpacity = clamp(popupOpacity, 20, 100);
            this.popupShadow = clamp(popupShadow, 0, 12);
        }

        public void applyPress(SharedPreferences preferences) {
            if (preferences == null) return;
            preferences.edit()
                    .putString("soulkeys_press_animation", pressStyle)
                    .putInt("soulkeys_press_speed", pressSpeed)
                    .putInt("soulkeys_press_intensity", pressIntensity)
                    .apply();
        }

        public void applyPopup(SharedPreferences preferences) {
            if (preferences == null) return;
            preferences.edit()
                    .putString("soulkeys_preview_entry_animation", popupEntry)
                    .putString("soulkeys_preview_exit_animation", popupExit)
                    .putString("soulkeys_popup_animation", popupEntry)
                    .putInt("soulkeys_popup_speed", popupSpeed)
                    .putString("soulkeys_preview_background", popupBackground)
                    .putString("soulkeys_preview_background_color", popupBackgroundColor)
                    .putString("soulkeys_preview_shape", popupShape)
                    .putInt("soulkeys_preview_radius", popupRadius)
                    .putInt("soulkeys_preview_border_width", popupBorderWidth)
                    .putInt("soulkeys_preview_opacity", popupOpacity)
                    .putInt("soulkeys_preview_shadow", popupShadow)
                    .apply();
        }
    }

    private static final Preset[] PRESETS = {
        new Preset("balanced", "Balanced", "spring", 100, 100,
                "material", "fade", 100, "none", "surface", "rounded", 8, 0, 100, 0),
        new Preset("soft", "Soft", "soft", 90, 85,
                "glide", "sink", 90, "translucent", "surface", "rounded", 12, 0, 65, 3),
        new Preset("tactile", "Tactile", "impact", 105, 110,
                "snap", "shrink", 100, "solid", "key", "keycap", 5, 1, 100, 2),
        new Preset("elastic", "Elastic", "elastic", 95, 110,
                "spring", "elastic", 95, "solid", "accent", "pill", 18, 0, 100, 5),
        new Preset("arcade", "Arcade", "bounce", 115, 120,
                "bounce", "collapse", 110, "solid", "accent", "rounded", 14, 1, 100, 4),
        new Preset("glass", "Glass", "glow", 100, 95,
                "zoom-blur", "shrink-blur", 105, "translucent", "surface", "rounded", 16, 1, 65, 8)
    };

    private SoulKeysInteractionPresets() { }

    public static Preset[] all() {
        return PRESETS.clone();
    }

    public static Preset find(String id) {
        if (id == null) return null;
        for (Preset preset : PRESETS) if (preset.id.equals(id)) return preset;
        return null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
