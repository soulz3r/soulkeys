package org.pocketworkstation.pckeyboard;

/** Built-in mode-line layouts. Each preset is a complete, editable starting point. */
public final class SoulKeysModeLinePresets {
    public static final String PRESET_KEY = "soulkeys_mode_line_preset";
    public static final String WIDTH_KEY = "soulkeys_mode_line_width";
    public static final String HEIGHT_KEY = "soulkeys_mode_line_height";
    public static final String ROW_HEIGHT_SCALE_KEY = "soulkeys_mode_line_row_height_scale";
    public static final int DEFAULT_ROW_HEIGHT_SCALE = 100;
    public static final String PALETTE_KEY = "soulkeys_mode_line_palette";
    public static final String SHAPE_KEY = "soulkeys_mode_line_shape";
    public static final String TYPEFACE_KEY = "soulkeys_mode_line_typeface";
    public static final String SURFACE_KEY = "soulkeys_mode_line_surface";
    public static final String GAP_KEY = "soulkeys_mode_line_gap";
    public static final String RADIUS_KEY = "soulkeys_mode_line_radius";
    public static final String OPACITY_KEY = "soulkeys_mode_line_opacity";
    public static final String TEXT_SCALE_KEY = "soulkeys_mode_line_text_scale";
    public static final String BORDER_KEY = "soulkeys_mode_line_border";
    public static final String STYLE_KEY = "soulkeys_mode_line_style";
    public static final String ANIMATION_SPEED_KEY = "soulkeys_mode_line_animation_speed";
    public static final String ANIMATION_KEY = "soulkeys_mode_line_animation";
    public static final String CUSTOM_TEXT_KEY = "soulkeys_mode_line_custom_text";
    public static final String BORDER_SCOPE_KEY = "soulkeys_mode_line_border_scope";
    public static final String BORDER_OPACITY_KEY = "soulkeys_mode_line_border_opacity";
    public static final String BORDER_INSET_KEY = "soulkeys_mode_line_border_inset";
    public static final String BORDER_COLOR_KEY = "soulkeys_mode_line_border_color";
    public static final String BORDER_RADIUS_KEY = "soulkeys_mode_line_border_radius";

    public static final int DEFAULT_BORDER_WIDTH = 1;
    public static final String DEFAULT_BORDER_SCOPE = "row";
    public static final int DEFAULT_BORDER_OPACITY = 65;
    public static final int DEFAULT_BORDER_INSET = 0;
    public static final String DEFAULT_BORDER_COLOR = "muted";
    public static final int DEFAULT_BORDER_RADIUS = 6;
    public static final String RIGHT_GAP_KEY = "soulkeys_mode_line_right_gap";
    public static final String RIGHT_INSET_KEY = "soulkeys_mode_line_right_inset";
    public static final String RIGHT_POSITION_FORMAT_KEY = "soulkeys_mode_line_right_position_format";
    public static final String RIGHT_LANGUAGE_STYLE_KEY = "soulkeys_mode_line_right_language_style";
    public static final String RIGHT_GLOBE_SCALE_KEY = "soulkeys_mode_line_right_globe_scale";
    public static final String RIGHT_DIVIDER_KEY = "soulkeys_mode_line_right_divider";
    public static final String SUGGESTIONS_ENABLED_KEY = "soulkeys_mode_line_suggestions_enabled";
    public static final String SUGGESTIONS_SOURCE_KEY = "soulkeys_mode_line_suggestions_source";
    public static final String SUGGESTIONS_LEARN_KEY = "soulkeys_mode_line_suggestions_learn";


    public static String componentKey(
            SoulKeysModeLine.ComponentId component, String setting) {
        if (component == null || setting == null || setting.trim().isEmpty()) return "";
        return "soulkeys_mode_line_component_" + component.key + "_" + setting;
    }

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
        public final int rowHeightScale;
        public final String palette;
        public final String shape;
        public final String typeface;
        public final String surface;
        public final String description;
        public final boolean minimal;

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
            this.rowHeightScale = rowHeightScaleFor(id);
            this.palette = paletteFor(id);
            this.shape = shapeFor(id);
            this.typeface = typefaceFor(id);
            this.surface = surfaceFor(id);
            this.description = descriptionFor(id);
            this.minimal = isMinimal(id);
        }

    }

    private static boolean isMinimal(String id) {
        switch (id) {
        case "neovim":
        case "lualine":
        case "cursorline":
        case "minimal":
        case "compact":
        case "status-strip":
        case "mono":
        case "bare":
            return true;
        default:
            return false;
        }
    }

    private static final String ALL =
            "brand,mode,status,engine,layout,detail,suggestions,position,selection,search,prefix,modifiers,custom,language";
    private static final String DEFAULT_ORDER =
            "mode,status,engine,layout,detail,modifiers,custom,brand,prefix,search,selection,suggestions,position,language";
    private static final String DEFAULT_VISIBLE =
            "mode,status,prefix,search,selection,suggestions,position,language";
    private static final String EDITOR =
            "mode,status,detail,suggestions,position,language";
    private static final String STATUS =
            "mode,status,position,language";
    private static final String CONTEXT =
            "mode,detail,suggestions,position,language";

    private static int rowHeightScaleFor(String id) {
        if ("spacious".equals(id)) return 155;
        if ("wide".equals(id) || "developer-hud".equals(id)) return 135;
        if ("pill".equals(id) || "command-flow".equals(id)) return 125;
        return DEFAULT_ROW_HEIGHT_SCALE;
    }

    private static String paletteFor(String id) {
        switch (id) {
        case "neovim": case "lualine": return "theme";
        case "cursorline": case "minimal": case "compact": case "mono": case "bare": return "graphite";
        case "vimline": case "utility": return "amber";
        case "emacs": case "pill": return "violet";
        case "command-deck": case "wide": case "language-accent": return "ocean";
        case "status-strip": case "left-rail": return "steel";
        case "focus": case "soft": return "rose";
        case "centered": case "balanced": case "selection-focus": return "mint";
        case "split": return "sunset";
        case "right-rail": return "paper";
        case "dense": return "copper";
        case "spacious": case "outline": return "arctic";
        case "cursor-first": return "lime";
        case "developer-hud": return "matrix";
        case "command-flow": return "synthwave";
        default: return "phosphor";
        }
    }

    private static String shapeFor(String id) {
        switch (id) {
        case "neovim": case "lualine": case "cursorline":
        case "minimal": case "compact": case "dense": case "mono": case "bare":
            return "square";
        case "vimline": case "split": case "developer-hud":
            return "cut";
        case "command-deck": case "language-accent":
            return "segmented";
        case "status-strip": case "cursor-first": return "underline";
        case "focus": case "centered": case "spacious": case "pill":
        case "selection-focus": return "pill";
        case "left-rail": case "right-rail": return "rail";
        case "soft": return "glass";
        case "outline": return "outline";
        case "utility": case "phosphor": return "bevel";
        case "command-flow": return "capsule";
        default: return "rounded";
        }
    }

    private static String typefaceFor(String id) {
        switch (id) {
        case "neovim": case "lualine": case "cursorline":
        case "minimal": case "mono": case "developer-hud": case "command-flow":
        case "cursor-first": return "mono";
        case "vimline": case "command-deck": case "status-strip":
        case "dense": return "condensed";
        default: return "sans";
        }
    }

    private static String surfaceFor(String id) {
        switch (id) {
        case "outline": return "outline";
        case "bare": case "status-strip": case "cursor-first": return "line";
        case "soft": case "centered": case "language-accent": return "glass";
        case "neovim": case "lualine": case "cursorline":
        case "right-rail": case "minimal": case "mono": return "line";
        case "utility": case "phosphor": return "metal";
        default: return "solid";
        }
    }

    private static String descriptionFor(String id) {
        switch (id) {
        case "neovim": return "Neovim-style · mode and layout left, context center, cursor and language right";
        case "lualine": return "Lualine-inspired · engine, layout and cursor · flat separators";
        case "cursorline": return "Cursor-first statusline · clean monochrome";
        case "phosphor": return "CRT phosphor · beveled keys · soft glow";
        case "minimal": return "Quiet monochrome · square keys · no motion";
        case "vimline": return "Amber modal rail · clipped caps · pulse";
        case "emacs": return "Violet command console · rounded controls";
        case "command-deck": return "Segmented cyan controls · high contrast";
        case "status-strip": return "Thin status rail · underline indicators";
        case "focus": return "Rose focus pills · centered composition";
        case "compact": return "Tight graphite controls · low profile";
        case "wide": return "Ocean-wide keys · generous spacing";
        case "centered": return "Mint glass segments · anchored sections";
        case "split": return "Sunset split deck · angular caps";
        case "left-rail": return "Steel controls · left anchored";
        case "right-rail": return "Paper rail · right anchored";
        case "balanced": return "Mint balanced console · even rhythm";
        case "dense": return "Copper micro-HUD · compressed";
        case "spacious": return "Large arctic keys · expanded row height";
        case "cursor-first": return "Cursor-led underline rail";
        case "language-accent": return "Ocean segmented rail · language focus";
        case "mono": return "Graphite monospace · square utility keys";
        case "soft": return "Soft rose glass · low contrast";
        case "outline": return "Arctic outline controls · pulse edge";
        case "pill": return "Violet floating pills · taller touch targets";
        case "utility": return "Amber metal utility deck";
        case "bare": return "Bare graphite text rail";
        case "developer-hud": return "Matrix developer HUD · scan motion";
        case "command-flow": return "Synthwave capsules · flowing motion";
        case "selection-focus": return "Mint selection spotlight · ripple";
        default: return "Custom mode-line design";
        }
    }

    private static final Preset[] PRESETS = {
        p("neovim", "Neovim", DEFAULT_ORDER, DEFAULT_VISIBLE, 0, 0, 100, 24, 0, 0, 100, "none"),
        p("lualine", "Lualine", DEFAULT_ORDER,
                "mode,status,engine,layout,position", 0, 0, 100, 24, 0, 0, 100, "none"),
        p("cursorline", "Cursorline", DEFAULT_ORDER,
                "engine,position", 0, 2, 76, 20, 0, 0, 100, "none"),
        p("phosphor", "Phosphor", DEFAULT_ORDER, DEFAULT_VISIBLE, 1, 0, 100, 32, 7, 8, 92, "glow"),
        p("minimal", "Minimal", EDITOR, "mode,status,position", 0, 0, 92, 22, 0, 0, 100, "none"),
        p("vimline", "Vimline", ALL, "mode,status,detail,position,language", 1, 0, 96, 28, 5, 5, 100, "pulse"),
        p("emacs", "Emacs", ALL, "mode,status,suggestions,position", 1, 0, 100, 30, 7, 7, 96, "glow"),
        p("command-deck", "Command Deck", ALL, "mode,status,suggestions,language", 2, 0, 100, 30, 9, 10, 100, "pulse"),
        p("status-strip", "Status Strip", ALL, STATUS, 0, 0, 100, 18, 3, 0, 80, "none"),
        p("focus", "Focus", ALL, "mode,status,position", 1, 1, 72, 24, 6, 12, 88, "soft"),
        p("compact", "Compact", ALL, "mode,status,position,language", 0, 0, 82, 20, 3, 4, 90, "none"),
        p("wide", "Wide", ALL, EDITOR, 2, 0, 100, 38, 12, 14, 100, "glow"),
        p("centered", "Centered", ALL, EDITOR, 1, 1, 84, 26, 8, 13, 90, "orbit"),
        p("split", "Split", ALL, CONTEXT, 1, 0, 100, 28, 10, 2, 94, "pulse"),
        p("left-rail", "Left Rail", ALL, EDITOR, 1, 0, 76, 26, 5, 1, 100, "none"),
        p("right-rail", "Right Rail", ALL, EDITOR, 1, 2, 76, 26, 5, 1, 100, "none"),
        p("balanced", "Balanced", ALL, EDITOR, 1, 1, 94, 26, 7, 8, 90, "soft"),
        p("dense", "Dense", ALL, "mode,status,detail,suggestions,position", 0, 0, 100, 20, 2, 2, 78, "none"),
        p("spacious", "Spacious", ALL, EDITOR, 2, 1, 100, 42, 12, 14, 100, "glow"),
        p("cursor-first", "Cursor First", "position,mode,status,detail,suggestions,brand,language",
                "position,mode,status,language", 1, 0, 100, 26, 6, 5, 96, "pulse"),
        p("language-accent", "Language Accent", ALL,
                "mode,status,position,language", 1, 0, 92, 26, 6, 8, 88, "soft"),
        p("mono", "Mono", ALL, "mode,status,detail,suggestions,position", 1, 0, 100, 26, 6, 0, 100, "none"),
        p("soft", "Soft", ALL, EDITOR, 1, 1, 92, 28, 8, 14, 66, "soft"),
        p("outline", "Outline", ALL, EDITOR, 1, 0, 100, 26, 7, 5, 45, "pulse"),
        p("pill", "Pill", ALL, "mode,status,detail,position,language", 1, 1, 86, 34, 9, 14, 100, "glow"),
        p("utility", "Utility", ALL, "status,suggestions,position,language", 1, 2, 100, 24, 5, 3, 94, "none"),
        p("bare", "Bare", ALL, "mode,position", 0, 0, 68, 18, 2, 0, 52, "none"),
        p("developer-hud", "Developer HUD", ALL,
                "engine,layout,selection,search,prefix,modifiers,detail,position,language",
                1, 0, 100, 36, 6, 8, 94, "scan"),
        p("command-flow", "Command Flow", ALL,
                "engine,layout,prefix,suggestions,modifiers,position,language",
                1, 0, 100, 34, 8, 10, 96, "breathe"),
        p("selection-focus", "Selection Focus", ALL,
                "engine,selection,detail,position,language",
                1, 1, 88, 30, 6, 12, 90, "ripple")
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

}
