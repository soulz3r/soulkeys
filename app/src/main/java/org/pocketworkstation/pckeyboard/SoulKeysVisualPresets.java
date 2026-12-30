package org.pocketworkstation.pckeyboard;

/**
 * Independent, data-only catalogs for each customization family.
 * Applying one family must not erase class or individual-key overrides.
 */
public final class SoulKeysVisualPresets {
    public static final class KeyAppearance {
        public final String id;
        public final String label;
        public final String theme;
        public final String fill;
        public final String customFill;
        public final String shape;
        public final int radius;
        public final int gap;
        public final int fillOpacity;
        public final int borderWidth;
        public final int shadow;
        public final String font;
        public final String weight;
        public final int labelScale;
        public final int labelOpacity;

        private KeyAppearance(String id, String label, String theme, String fill,
                String customFill, String shape, int radius, int gap, int fillOpacity,
                int borderWidth, int shadow, String font, String weight,
                int labelScale, int labelOpacity) {
            this.id = id;
            this.label = label;
            this.theme = theme;
            this.fill = fill;
            this.customFill = customFill;
            this.shape = shape;
            this.radius = clamp(radius, 0, 24);
            this.gap = clamp(gap, 0, 6);
            this.fillOpacity = clamp(fillOpacity, 0, 100);
            this.borderWidth = clamp(borderWidth, 0, 4);
            this.shadow = clamp(shadow, 0, 12);
            this.font = font;
            this.weight = weight;
            this.labelScale = clamp(labelScale, 60, 150);
            this.labelOpacity = clamp(labelOpacity, 0, 100);
        }
    }

    public static final class PopupAppearance {
        public final String id;
        public final String label;
        public final String background;
        public final String backgroundColor;
        public final String customBackground;
        public final String borderColor;
        public final String customBorder;
        public final String shape;
        public final int radius;
        public final int padding;
        public final int opacity;
        public final int borderWidth;
        public final int shadow;
        public final int width;
        public final int height;

        private PopupAppearance(String id, String label, String background,
                String backgroundColor, String customBackground, String borderColor,
                String customBorder, String shape, int radius, int padding, int opacity,
                int borderWidth, int shadow, int width, int height) {
            this.id = id;
            this.label = label;
            this.background = background;
            this.backgroundColor = backgroundColor;
            this.customBackground = customBackground;
            this.borderColor = borderColor;
            this.customBorder = customBorder;
            this.shape = shape;
            this.radius = clamp(radius, 0, 24);
            this.padding = clamp(padding, 0, 16);
            this.opacity = clamp(opacity, 20, 100);
            this.borderWidth = clamp(borderWidth, 0, 3);
            this.shadow = clamp(shadow, 0, 12);
            this.width = clamp(width, 0, 96);
            this.height = clamp(height, 32, 72);
        }
    }

    public static final class PressMotion {
        public final String id;
        public final String label;
        public final String style;
        public final int speed;
        public final int intensity;

        private PressMotion(String id, String label, String style, int speed, int intensity) {
            this.id = id;
            this.label = label;
            this.style = style;
            this.speed = clamp(speed, 50, 150);
            this.intensity = clamp(intensity, 50, 150);
        }
    }

    public static final class PopupMotion {
        public final String id;
        public final String label;
        public final String entry;
        public final String exit;
        public final String easing;
        public final int speed;
        public final int entryDuration;
        public final int exitDuration;
        public final int movement;
        public final int scale;

        private PopupMotion(String id, String label, String entry, String exit,
                String easing, int speed, int entryDuration, int exitDuration,
                int movement, int scale) {
            this.id = id;
            this.label = label;
            this.entry = entry;
            this.exit = exit;
            this.easing = easing;
            this.speed = clamp(speed, 50, 150);
            this.entryDuration = clamp(entryDuration, 60, 400);
            this.exitDuration = clamp(exitDuration, 60, 400);
            this.movement = clamp(movement, 0, 200);
            this.scale = clamp(scale, 0, 150);
        }
    }

    public static final class Complete {
        public final String id;
        public final String label;
        public final String keyAppearance;
        public final String pressMotion;
        public final String popupAppearance;
        public final String popupMotion;

        private Complete(String id, String label, String keyAppearance,
                String pressMotion, String popupAppearance, String popupMotion) {
            this.id = id;
            this.label = label;
            this.keyAppearance = keyAppearance;
            this.pressMotion = pressMotion;
            this.popupAppearance = popupAppearance;
            this.popupMotion = popupMotion;
        }
    }

    private static final KeyAppearance[] KEY_APPEARANCE = {
        new KeyAppearance("minimal", "Minimal", "phosphor", "theme", "#202C24",
                "square", 3, 2, 100, 0, 0, "system", "regular", 100, 100),
        new KeyAppearance("soft", "Soft", "phosphor", "theme", "#202C24",
                "rounded", 13, 3, 88, 0, 2, "system", "medium", 100, 100),
        new KeyAppearance("glass", "Glass", "phosphor", "theme", "#202C24",
                "rounded", 17, 3, 72, 1, 7, "sans", "medium", 100, 96),
        new KeyAppearance("tactile", "Tactile", "phosphor", "function", "#202C24",
                "square", 5, 2, 100, 1, 2, "system", "bold", 100, 100),
        new KeyAppearance("arcade", "Arcade", "dracula", "accent", "#202C24",
                "pill", 18, 3, 100, 1, 5, "sans", "bold", 108, 100),
        new KeyAppearance("terminal", "Terminal", "mono", "custom", "#151B19",
                "square", 2, 2, 100, 1, 0, "monospace", "medium", 100, 100)
    };

    private static final PopupAppearance[] POPUP_APPEARANCE = {
        new PopupAppearance("none", "Minimal", "none", "surface", "#202C24",
                "accent", "#B8E49B", "rounded", 8, 5, 100, 0, 0, 0, 44),
        new PopupAppearance("glass", "Glass", "translucent", "surface", "#202C24",
                "accent", "#B8E49B", "rounded", 16, 7, 72, 1, 8, 76, 48),
        new PopupAppearance("keycap", "Keycap", "solid", "key", "#202C24",
                "text", "#C6CAD8", "keycap", 6, 5, 100, 1, 2, 72, 46),
        new PopupAppearance("pill", "Pill", "solid", "accent", "#202C24",
                "accent", "#B8E49B", "pill", 24, 7, 100, 0, 3, 80, 48),
        new PopupAppearance("terminal", "Terminal", "solid", "custom", "#151B19",
                "muted", "#8A998F", "square", 2, 5, 100, 1, 0, 84, 46),
        new PopupAppearance("soft", "Soft", "translucent", "surface", "#202C24",
                "muted", "#8A998F", "rounded", 12, 6, 82, 0, 4, 74, 46)
    };

    private static final PressMotion[] PRESS_MOTION = {
        new PressMotion("crisp", "Crisp", "impact", 90, 90),
        new PressMotion("soft", "Soft", "soft", 110, 85),
        new PressMotion("spring", "Spring", "spring", 100, 100),
        new PressMotion("elastic", "Elastic", "elastic", 95, 112),
        new PressMotion("rubber", "Rubber", "rubber", 105, 110),
        new PressMotion("bounce", "Bounce", "bounce", 100, 120)
    };

    private static final PopupMotion[] POPUP_MOTION = {
        new PopupMotion("material", "Material", "material", "fade", "decelerate",
                100, 210, 130, 100, 100),
        new PopupMotion("soft", "Soft", "glide", "sink", "decelerate",
                90, 240, 150, 75, 80),
        new PopupMotion("snappy", "Snappy", "snap", "shrink", "accelerate",
                95, 150, 110, 95, 85),
        new PopupMotion("spring", "Spring", "spring", "spring", "overshoot",
                100, 300, 240, 110, 110),
        new PopupMotion("arcade", "Arcade", "bounce", "collapse", "bounce",
                110, 330, 145, 125, 120),
        new PopupMotion("glass", "Glass", "zoom-blur", "shrink-blur", "linear",
                105, 260, 190, 65, 85)
    };

    private static final Complete[] COMPLETE = {
        new Complete("neovim", "Neovim Minimal", "minimal", "crisp", "none", "material"),
        new Complete("soft-touch", "Soft Touch", "soft", "soft", "soft", "soft"),
        new Complete("glass-desk", "Glass Desk", "glass", "soft", "glass", "glass"),
        new Complete("terminal", "Terminal", "terminal", "crisp", "terminal", "snappy"),
        new Complete("arcade", "Arcade", "arcade", "bounce", "pill", "arcade")
    };

    private SoulKeysVisualPresets() { }

    public static KeyAppearance[] keyAppearances() { return KEY_APPEARANCE.clone(); }
    public static PopupAppearance[] popupAppearances() { return POPUP_APPEARANCE.clone(); }
    public static PressMotion[] pressMotions() { return PRESS_MOTION.clone(); }
    public static PopupMotion[] popupMotions() { return POPUP_MOTION.clone(); }
    public static Complete[] complete() { return COMPLETE.clone(); }

    public static KeyAppearance keyAppearance(String id) {
        for (KeyAppearance value : KEY_APPEARANCE) if (value.id.equals(id)) return value;
        return null;
    }

    public static PopupAppearance popupAppearance(String id) {
        for (PopupAppearance value : POPUP_APPEARANCE) if (value.id.equals(id)) return value;
        return null;
    }

    public static PressMotion pressMotion(String id) {
        for (PressMotion value : PRESS_MOTION) if (value.id.equals(id)) return value;
        return null;
    }

    public static PopupMotion popupMotion(String id) {
        for (PopupMotion value : POPUP_MOTION) if (value.id.equals(id)) return value;
        return null;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
