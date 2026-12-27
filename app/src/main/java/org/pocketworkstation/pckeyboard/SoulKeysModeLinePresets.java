package org.pocketworkstation.pckeyboard;

import android.content.SharedPreferences;

/** Built-in mode-line layouts. Each preset is a complete, editable starting point. */
public final class SoulKeysModeLinePresets {
    public static final String PRESET_KEY = "soulkeys_mode_line_preset";
    public static final String WIDTH_KEY = "soulkeys_mode_line_width";
    public static final String HEIGHT_KEY = "soulkeys_mode_line_height";
    public static final String GAP_KEY = "soulkeys_mode_line_gap";
    public static final String RADIUS_KEY = "soulkeys_mode_line_radius";
    public static final String OPACITY_KEY = "soulkeys_mode_line_opacity";
    public static final String ANIMATION_KEY = "soulkeys_mode_line_animation";

    public static final class Preset {
        public final String id;
        public final String name;
        public final String order;
        public final String visible;
        public final int density;
        public final int alignment;
        public final int width;
        public final int height;
        public final int gap;
        public final int radius;
        public final int opacity;
        public final String animation;

        private Preset(String id, String name, String order, String visible,
                int density, int alignment, int width, int height,
                int gap, int radius, int opacity, String animation) {
            this.id = id;
            this.name = name;
            this.order = order;
            this.visible = visible;
            this.density = density;
            this.alignment = alignment;
            this.width = width;
            this.height = height;
            this.gap = gap;
            this.radius = radius;
            this.opacity = opacity;
            this.animation = animation;
        }

        public void apply(SharedPreferences preferences) {
            if (preferences == null) return;
            preferences.edit()
                    .putString(PRESET_KEY, id)
                    .putString(SoulKeysModeLineConfig.ORDER_KEY, order)
                    .putString(SoulKeysModeLineConfig.VISIBILITY_KEY, visible)
                    .putInt(SoulKeysModeLineConfig.DENSITY_KEY, density)
                    .putInt(SoulKeysModeLineConfig.ALIGNMENT_KEY, alignment)
                    .putInt(WIDTH_KEY, width)
                    .putInt(HEIGHT_KEY, height)
                    .putInt(GAP_KEY, gap)
                    .putInt(RADIUS_KEY, radius)
                    .putInt(OPACITY_KEY, opacity)
                    .putString(ANIMATION_KEY, animation)
                    .apply();
        }
    }

    private static final String ALL =
            "brand,mode,status,detail,suggestions,position,language";
    private static final String EDITOR =
            "mode,status,detail,suggestions,position,language";
    private static final String STATUS =
            "mode,status,position,language";
    private static final String CONTEXT =
            "mode,detail,suggestions,position,language";

    private static final Preset[] PRESETS = {
        p("phosphor", "Phosphor", ALL, EDITOR, 1, 0, 100, 28, 7, 8, 92, "glow"),
        p("minimal", "Minimal", EDITOR, "mode,status,position", 0, 0, 88, 22, 4, 3, 72, "none"),
        p("vimline", "Vimline", ALL, "mode,status,detail,position,language", 1, 0, 96, 28, 5, 5, 100, "pulse"),
        p("emacs", "Emacs", ALL, "mode,status,suggestions,position", 1, 0, 100, 30, 7, 7, 96, "glow"),
        p("command-deck", "Command Deck", ALL, "mode,status,suggestions,language", 2, 0, 100, 30, 9, 10, 100, "pulse"),
        p("status-strip", "Status Strip", ALL, STATUS, 0, 0, 100, 18, 3, 0, 80, "none"),
        p("focus", "Focus", ALL, "mode,status,position", 1, 1, 72, 24, 6, 12, 88, "soft"),
        p("compact", "Compact", ALL, "mode,status,position,language", 0, 0, 82, 20, 3, 4, 90, "none"),
        p("wide", "Wide", ALL, EDITOR, 2, 0, 100, 38, 12, 14, 100, "glow"),
        p("centered", "Centered", ALL, EDITOR, 1, 1, 84, 26, 8, 13, 90, "soft"),
        p("split", "Split", ALL, CONTEXT, 1, 0, 100, 28, 10, 2, 94, "pulse"),
        p("left-rail", "Left Rail", ALL, EDITOR, 1, 0, 76, 26, 5, 1, 100, "none"),
        p("right-rail", "Right Rail", ALL, EDITOR, 1, 2, 76, 26, 5, 1, 100, "none"),
        p("balanced", "Balanced", ALL, EDITOR, 1, 1, 94, 26, 7, 8, 90, "soft"),
        p("dense", "Dense", ALL, "mode,status,detail,suggestions,position", 0, 0, 100, 20, 2, 2, 78, "none"),
        p("spacious", "Spacious", ALL, EDITOR, 2, 1, 100, 42, 12, 14, 100, "glow"),
        p("cursor-first", "Cursor First", "position,mode,status,detail,suggestions,brand,language",
                "position,mode,status,language", 1, 0, 100, 26, 6, 5, 96, "pulse"),
        p("language-first", "Language First", "language,mode,status,detail,suggestions,position,brand",
                "language,mode,status,position", 1, 0, 92, 26, 6, 8, 88, "soft"),
        p("mono", "Mono", ALL, "mode,status,detail,suggestions,position", 1, 0, 100, 26, 6, 0, 100, "none"),
        p("soft", "Soft", ALL, EDITOR, 1, 1, 92, 28, 8, 14, 66, "soft"),
        p("outline", "Outline", ALL, EDITOR, 1, 0, 100, 26, 7, 5, 45, "pulse"),
        p("pill", "Pill", ALL, "mode,status,detail,position,language", 1, 1, 86, 34, 9, 14, 100, "glow"),
        p("utility", "Utility", ALL, "status,suggestions,position,language", 1, 2, 100, 24, 5, 3, 94, "none"),
        p("bare", "Bare", ALL, "mode,position", 0, 0, 68, 18, 2, 0, 52, "none")
    };

    private SoulKeysModeLinePresets() {
    }

    private static Preset p(String id, String name, String order, String visible,
            int density, int alignment, int width, int height,
            int gap, int radius, int opacity, String animation) {
        return new Preset(id, name, order, visible, density, alignment,
                width, height, gap, radius, opacity, animation);
    }

    public static Preset[] all() {
        return PRESETS.clone();
    }

    public static Preset find(String id) {
        if (id == null) return null;
        for (Preset preset : PRESETS) {
            if (preset.id.equals(id)) return preset;
        }
        return null;
    }

    public static String nameOf(String id) {
        Preset preset = find(id);
        return preset == null ? "Custom" : preset.name;
    }

    public static void markCustom(SharedPreferences preferences) {
        if (preferences != null) {
            preferences.edit().putString(PRESET_KEY, "custom").apply();
        }
    }
}
