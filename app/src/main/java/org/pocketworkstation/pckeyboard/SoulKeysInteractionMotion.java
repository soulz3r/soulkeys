package org.pocketworkstation.pckeyboard;

/**
 * Pure motion definitions shared by the live keyboard and Settings previews.
 * All progress values are normalized to the inclusive range [0, 1].
 */
public final class SoulKeysInteractionMotion {
    private static final String[] PRESS_STYLES = {
        "spring", "soft", "impact", "bounce", "glow", "pulse", "tilt",
        "squish", "pop", "press", "rubber", "jelly", "wobble", "ripple",
        "flash", "magnetic", "sink", "float", "hinge", "elastic"
    };
    private static final String[] POPUP_ENTRY_STYLES = {
        "fade", "rise", "drop", "slide-left", "slide-right", "zoom",
        "zoom-blur", "bounce", "elastic", "flip", "unfold", "expand-x",
        "expand-y", "overshoot", "swing", "spiral", "snap", "glide",
        "material", "spring"
    };
    private static final String[] POPUP_EXIT_STYLES = {
        "fade", "sink", "lift", "slide-left", "slide-right", "shrink",
        "shrink-blur", "collapse", "elastic", "flip", "fold", "squeeze-x",
        "squeeze-y", "overshoot", "swing", "spiral", "snap", "glide",
        "material", "spring"
    };

    private SoulKeysInteractionMotion() { }

    public static final class Frame {
        public float scaleX;
        public float scaleY;
        public float rotation;
        public float translateX;
        public float translateY;
        public float alpha;
        public float colorMix;
        public float glow;
        public float ripple;
        public float lift;

        private Frame() {
            set(1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f,
                    0.0f, 0.0f, 0.0f, 0.0f);
        }

        private Frame set(float sx, float sy, float rotation, float tx, float ty,
                float alpha, float colorMix, float glow, float ripple, float lift) {
            this.scaleX = finite(sx, 1.0f);
            this.scaleY = finite(sy, 1.0f);
            this.rotation = finite(rotation, 0.0f);
            this.translateX = finite(tx, 0.0f);
            this.translateY = finite(ty, 0.0f);
            this.alpha = clamp(alpha);
            this.colorMix = clamp(colorMix);
            this.glow = clamp(glow);
            this.ripple = clamp(ripple);
            this.lift = finite(lift, 0.0f);
            return this;
        }
    }

    private static final ThreadLocal<Frame> REUSABLE_FRAME = new ThreadLocal<Frame>() {
        @Override protected Frame initialValue() {
            return new Frame();
        }
    };

    /** Ephemeral frame storage for synchronous render paths; do not retain it. */
    public static Frame reusableFrame() {
        return REUSABLE_FRAME.get();
    }

    public static String[] pressStyles() {
        return PRESS_STYLES.clone();
    }

    public static String[] popupEntryStyles() {
        return POPUP_ENTRY_STYLES.clone();
    }

    public static String[] popupExitStyles() {
        return POPUP_EXIT_STYLES.clone();
    }

    public static boolean isPressStyle(String id) {
        return contains(PRESS_STYLES, id);
    }

    public static boolean isPopupEntryStyle(String id) {
        return contains(POPUP_ENTRY_STYLES, id);
    }

    public static boolean isPopupExitStyle(String id) {
        return contains(POPUP_EXIT_STYLES, id);
    }

    public static boolean isAnimationEnabled(String style, boolean reduceMotion) {
        return !reduceMotion && style != null && !"off".equals(style);
    }

    public static boolean isEasingStyle(String id) {
        return "system".equals(id) || "linear".equals(id)
                || "accelerate".equals(id) || "decelerate".equals(id)
                || "bounce".equals(id) || "overshoot".equals(id);
    }

    public static long pressDurationMillis(String style, boolean pressing) {
        if ("impact".equals(style)) return pressing ? 58L : 132L;
        if ("soft".equals(style)) return pressing ? 118L : 146L;
        if ("spring".equals(style) || "elastic".equals(style)) return pressing ? 235L : 210L;
        if ("bounce".equals(style) || "rubber".equals(style)) return pressing ? 105L : 190L;
        if ("pulse".equals(style) || "ripple".equals(style)) return pressing ? 220L : 175L;
        if ("glow".equals(style) || "flash".equals(style)) return pressing ? 92L : 128L;
        if ("jelly".equals(style) || "wobble".equals(style)) return pressing ? 165L : 185L;
        if ("magnetic".equals(style) || "float".equals(style)) return pressing ? 185L : 205L;
        return pressing ? 110L : 155L;
    }

    public static long popupEntryDurationMillis(String style) {
        if ("off".equals(style)) return 1L;
        if ("bounce".equals(style) || "overshoot".equals(style)) return 330L;
        if ("elastic".equals(style) || "spring".equals(style)) return 300L;
        if ("flip".equals(style) || "spiral".equals(style) || "swing".equals(style)) return 260L;
        if ("fade".equals(style) || "snap".equals(style)) return 150L;
        if ("glide".equals(style) || "slide-left".equals(style)
                || "slide-right".equals(style)) return 190L;
        return 210L;
    }

    /** Resolve the configured Settings duration while keeping Off instantaneous. */
    public static long popupEntryDurationMillis(String style, long configuredDuration) {
        if ("off".equals(style)) return 1L;
        return Math.max(60L, Math.min(400L, configuredDuration));
    }


    public static long popupExitDurationMillis(String style) {
        if ("off".equals(style)) return 1L;
        if ("spring".equals(style) || "elastic".equals(style)) return 240L;
        if ("flip".equals(style) || "spiral".equals(style) || "swing".equals(style)) return 210L;
        if ("fade".equals(style) || "snap".equals(style)) return 125L;
        if ("glide".equals(style) || "slide-left".equals(style)
                || "slide-right".equals(style)) return 165L;
        return 145L;
    }

    /** Resolve the configured Settings duration while keeping Off instantaneous. */
    public static long popupExitDurationMillis(String style, long configuredDuration) {
        if ("off".equals(style)) return 1L;
        return Math.max(60L, Math.min(400L, configuredDuration));
    }


    public static float applyEasing(String easing, float progress) {
        float p = clamp(progress);
        if ("linear".equals(easing)) return p;
        if ("accelerate".equals(easing)) return p * p;
        if ("decelerate".equals(easing)) {
            float inverse = 1.0f - p;
            return 1.0f - inverse * inverse;
        }
        if ("bounce".equals(easing)) return clamp(bounceOut(p));
        if ("overshoot".equals(easing)) {
            float oscillation = (float) Math.sin(p * Math.PI * 2.0f);
            return clamp(p + oscillation * 0.12f * (1.0f - p));
        }
        return p;
    }

    public static Frame evaluatePress(String style, float progress) {
        return evaluatePress(style, progress, new Frame());
    }

    public static Frame evaluatePress(String style, float progress, Frame target) {
        Frame frame = target == null ? reusableFrame() : target;
        float p = clamp(progress);
        float eased = easeOut(p);
        float wave = wave(p);
        float decay = 1.0f - p;
        float sx = 1.0f;
        float sy = 1.0f;
        float rotation = 0.0f;
        float tx = 0.0f;
        float ty = 0.0f;
        float color = eased * 0.28f;
        float glow = 0.0f;
        float ripple = 0.0f;
        float lift = 0.0f;

        if ("spring".equals(style)) {
            float spring = p + (float) Math.sin(p * Math.PI * 2.4f) * decay * 0.12f;
            sx = 1.0f - spring * 0.055f;
            sy = 1.0f - spring * 0.055f;
            ty = -2.0f * spring;
            lift = spring * 0.7f;
        } else if ("soft".equals(style)) {
            float soft = smooth(p);
            sx = sy = 1.0f - soft * 0.032f;
            color = soft * 0.22f;
            lift = soft * 0.25f;
        } else if ("impact".equals(style)) {
            float hit = 1.0f - (float) Math.pow(decay, 7.0);
            sx = sy = 1.0f - hit * 0.082f;
            ty = hit * 1.7f;
            color = hit * 0.64f;
            glow = hit * 0.28f;
        } else if ("bounce".equals(style)) {
            float bounce = bounceOut(p);
            sx = sy = 1.0f - bounce * 0.075f;
            ty = -3.0f * bounce;
            lift = bounce;
        } else if ("glow".equals(style)) {
            sx = sy = 1.0f - eased * 0.018f;
            glow = eased;
            color = eased * 0.48f;
        } else if ("pulse".equals(style)) {
            sx = sy = 1.0f - eased * 0.045f;
            ripple = wave;
            glow = wave * 0.55f;
        } else if ("tilt".equals(style)) {
            sx = sy = 1.0f - eased * 0.018f;
            rotation = -3.2f * eased;
            tx = 1.4f * eased;
        } else if ("squish".equals(style)) {
            sx = 1.0f + eased * 0.035f;
            sy = 1.0f - eased * 0.105f;
            ty = 1.2f * eased;
        } else if ("pop".equals(style)) {
            float pop = Math.min(1.0f, p * 1.35f);
            sx = sy = 1.0f + (float) Math.sin(pop * Math.PI) * 0.075f - pop * 0.025f;
            glow = (float) Math.sin(pop * Math.PI) * 0.35f;
            color = pop * 0.42f;
        } else if ("press".equals(style)) {
            float press = smooth(p);
            sx = sy = 1.0f - press * 0.09f;
            ty = press * 2.4f;
            lift = -press;
        } else if ("rubber".equals(style)) {
            float rubber = p + (float) Math.sin(p * Math.PI * 4.0f) * decay * 0.07f;
            sx = 1.0f + rubber * 0.045f;
            sy = 1.0f - rubber * 0.075f;
            rotation = wave * 1.4f;
        } else if ("jelly".equals(style)) {
            float jelly = wave * decay;
            sx = 1.0f + jelly * 0.08f - p * 0.035f;
            sy = 1.0f - jelly * 0.06f - p * 0.035f;
            rotation = jelly * 2.6f;
            color = p * 0.38f;
        } else if ("wobble".equals(style)) {
            float wobble = (float) Math.sin(p * Math.PI * 5.0f) * decay;
            sx = sy = 1.0f - p * 0.035f;
            rotation = wobble * 4.0f;
            tx = wobble * 1.5f;
        } else if ("ripple".equals(style)) {
            sx = sy = 1.0f - eased * 0.025f;
            ripple = p;
            glow = p * 0.36f;
            color = p * 0.32f;
        } else if ("flash".equals(style)) {
            sx = sy = 1.0f - eased * 0.025f;
            color = (float) Math.sin(p * Math.PI) * 0.92f;
            glow = (float) Math.sin(p * Math.PI) * 0.5f;
        } else if ("magnetic".equals(style)) {
            sx = sy = 1.0f - eased * 0.035f;
            ty = -4.0f * eased;
            lift = eased * 1.4f;
            glow = eased * 0.22f;
        } else if ("sink".equals(style)) {
            sx = sy = 1.0f - eased * 0.065f;
            ty = 5.0f * eased;
            lift = -eased * 1.4f;
            color = eased * 0.2f;
        } else if ("float".equals(style)) {
            sx = sy = 1.0f - eased * 0.02f;
            ty = -5.0f * eased;
            lift = eased * 2.0f;
            glow = eased * 0.18f;
        } else if ("hinge".equals(style)) {
            sx = 1.0f - eased * 0.025f;
            sy = 1.0f - eased * 0.05f;
            rotation = 5.5f * eased;
            ty = eased * 1.5f;
        } else if ("elastic".equals(style)) {
            float elastic = overshoot(p, 1.8f);
            sx = sy = 1.0f - elastic * 0.065f;
            rotation = wave * 1.2f;
            glow = Math.max(0.0f, elastic - p) * 0.9f;
        }
        return frame.set(sx, sy, rotation, tx, ty, 1.0f, color,
                glow, ripple, lift);
    }

    public static Frame evaluatePopupEntry(String style, float progress) {
        return evaluatePopup(style, progress, false, new Frame());
    }

    public static Frame evaluatePopupEntry(String style, float progress, Frame target) {
        return evaluatePopup(style, progress, false, target);
    }

    public static Frame evaluatePopupExit(String style, float progress) {
        return evaluatePopup(style, progress, true, new Frame());
    }

    public static Frame evaluatePopupExit(String style, float progress, Frame target) {
        return evaluatePopup(style, progress, true, target);
    }

    private static Frame evaluatePopup(String style, float progress,
            boolean exit, Frame target) {
        Frame frame = target == null ? reusableFrame() : target;
        float p = clamp(progress);
        float e = easeOut(p);
        float wave = wave(p);
        float sx = 1.0f;
        float sy = 1.0f;
        float rotation = 0.0f;
        float tx = 0.0f;
        float ty = 0.0f;
        float alpha = 1.0f;
        float glow = 0.0f;
        float color = 0.0f;
        float ripple = 0.0f;
        float lift = 0.0f;

        if ("off".equals(style)) {
            alpha = exit ? 0.0f : 1.0f;
        } else if ("fade".equals(style)) {
            alpha = exit ? 1.0f - e : e;
        } else if ("rise".equals(style) || "sink".equals(style)) {
            ty = (exit ? 1.0f : -1.0f) * (1.0f - e) * 18.0f;
            alpha = exit ? 1.0f - e : e;
        } else if ("drop".equals(style) || "lift".equals(style)) {
            ty = (exit ? -1.0f : 1.0f) * (1.0f - e) * 20.0f;
            alpha = exit ? 1.0f - e : e;
            sx = sy = exit ? 1.0f - e * 0.06f : 0.94f + e * 0.06f;
        } else if ("slide-left".equals(style)) {
            tx = (exit ? -1.0f : 1.0f) * (1.0f - e) * 26.0f;
            alpha = exit ? 1.0f - e : e;
        } else if ("slide-right".equals(style)) {
            tx = (exit ? 1.0f : -1.0f) * (1.0f - e) * 26.0f;
            alpha = exit ? 1.0f - e : e;
        } else if ("zoom".equals(style) || "shrink".equals(style)) {
            float scale = exit ? 1.0f - e * 0.42f : 0.62f + e * 0.38f;
            sx = sy = scale;
            alpha = exit ? 1.0f - e : 0.55f + e * 0.45f;
        } else if ("zoom-blur".equals(style) || "shrink-blur".equals(style)) {
            float scale = exit ? 1.0f - e * 0.52f : 0.48f + e * 0.52f;
            sx = sy = scale;
            alpha = exit ? 1.0f - e : e;
            glow = (1.0f - e) * 0.7f;
        } else if ("bounce".equals(style) || "collapse".equals(style)) {
            float b = bounceOut(p);
            sx = sy = exit ? 1.0f - e * 0.20f : 0.58f + b * 0.42f;
            ty = exit ? 8.0f * e : 8.0f * (1.0f - b);
            alpha = exit ? 1.0f - e : 0.72f + 0.28f * b;
        } else if ("elastic".equals(style)) {
            float o = overshoot(p, 1.9f);
            sx = sy = exit ? 1.0f - e * 0.32f : 0.46f + o * 0.54f;
            rotation = wave * (exit ? 3.0f : -3.0f);
            alpha = exit ? 1.0f - e : 0.74f + 0.26f * e;
        } else if ("flip".equals(style)) {
            sx = Math.max(0.06f, exit ? 1.0f - e * 0.94f : 0.06f + e * 0.94f);
            rotation = (exit ? 1.0f : -1.0f) * (1.0f - e) * 84.0f;
            alpha = exit ? 1.0f - e : e;
        } else if ("unfold".equals(style) || "fold".equals(style)) {
            sy = exit ? 1.0f - e * 0.92f : 0.08f + e * 0.92f;
            sx = exit ? 1.0f - e * 0.12f : 0.88f + e * 0.12f;
            alpha = exit ? 1.0f - e : e;
        } else if ("expand-x".equals(style) || "squeeze-x".equals(style)) {
            sx = exit ? 1.0f - e * 0.92f : 0.08f + e * 0.92f;
            sy = exit ? 1.0f - e * 0.08f : 0.92f + e * 0.08f;
            alpha = exit ? 1.0f - e : e;
        } else if ("expand-y".equals(style) || "squeeze-y".equals(style)) {
            sy = exit ? 1.0f - e * 0.92f : 0.08f + e * 0.92f;
            sx = exit ? 1.0f - e * 0.08f : 0.92f + e * 0.08f;
            alpha = exit ? 1.0f - e : e;
        } else if ("overshoot".equals(style)) {
            float o = overshoot(p, 2.2f);
            float scale = exit ? 1.0f - e * 0.30f : 0.72f + o * 0.28f;
            sx = scale;
            sy = exit ? 1.0f - e * 0.12f : 0.88f + o * 0.12f;
            alpha = exit ? 1.0f - e : e;
            ty = exit ? 10.0f * e : 6.0f * (1.0f - e);
        } else if ("swing".equals(style)) {
            rotation = (exit ? 1.0f : -1.0f) * (1.0f - e) * 28.0f;
            ty = (1.0f - e) * (exit ? 5.0f : -5.0f);
            alpha = exit ? 1.0f - e : e;
        } else if ("spiral".equals(style)) {
            float scale = exit ? 1.0f - e * 0.52f : 0.48f + e * 0.52f;
            sx = sy = scale;
            rotation = (exit ? 1.0f : -1.0f) * (1.0f - e) * 48.0f;
            tx = (exit ? 1.0f : -1.0f) * (1.0f - e) * 12.0f;
            alpha = exit ? 1.0f - e : e;
        } else if ("snap".equals(style)) {
            float snap = e < 0.72f ? 0.0f : (e - 0.72f) / 0.28f;
            sx = sy = exit ? 1.0f - snap * 0.42f : 0.58f + snap * 0.42f;
            alpha = exit ? 1.0f - e : Math.min(1.0f, e * 1.35f);
            glow = (float) Math.sin(snap * Math.PI) * 0.42f;
        } else if ("glide".equals(style)) {
            tx = (exit ? -1.0f : 1.0f) * (1.0f - e) * 34.0f;
            ty = (exit ? 1.0f : -1.0f) * (1.0f - e) * 5.0f;
            sx = sy = exit ? 1.0f - e * 0.08f : 0.92f + e * 0.08f;
            alpha = exit ? 1.0f - e : e;
        } else if ("material".equals(style)) {
            float material = smooth(p);
            sx = sy = exit ? 1.0f - material * 0.18f : 0.82f + material * 0.18f;
            ty = (exit ? 1.0f : -1.0f) * (1.0f - material) * 9.0f;
            alpha = exit ? 1.0f - material : material;
            color = (1.0f - material) * 0.28f;
        } else if ("spring".equals(style)) {
            float spring = p + (float) Math.sin(p * Math.PI * 3.0f) * (1.0f - p) * 0.12f;
            sx = sy = exit ? 1.0f - spring * 0.20f : 0.74f + spring * 0.26f;
            ty = (exit ? 1.0f : -1.0f) * (1.0f - spring) * 12.0f;
            alpha = exit ? 1.0f - spring : 0.68f + spring * 0.32f;
            glow = (float) Math.sin(spring * Math.PI) * 0.24f;
        }
        return frame.set(sx, sy, rotation, tx, ty, alpha, color, glow, ripple, lift);
    }

    private static boolean contains(String[] values, String sought) {
        if (sought == null) return false;
        for (String value : values) if (value.equals(sought)) return true;
        return false;
    }

    private static float clamp(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0.0f;
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private static float finite(float value, float fallback) {
        return Float.isNaN(value) || Float.isInfinite(value) ? fallback : value;
    }

    private static float smooth(float p) {
        return p * p * (3.0f - 2.0f * p);
    }

    private static float easeOut(float p) {
        float inverse = 1.0f - p;
        return 1.0f - inverse * inverse * inverse;
    }

    private static float wave(float p) {
        return (float) Math.sin(p * Math.PI);
    }

    private static float overshoot(float p, float tension) {
        float shifted = p - 1.0f;
        return shifted * shifted * ((tension + 1.0f) * shifted + tension) + 1.0f;
    }

    private static float bounceOut(float value) {
        float p = clamp(value) * 1.1226f;
        if (p < 0.3535f) return 8.0f * p * p;
        if (p < 0.7408f) {
            p -= 0.54719f;
            return 8.0f * p * p + 0.7f;
        }
        if (p < 0.9644f) {
            p -= 0.8526f;
            return 8.0f * p * p + 0.9f;
        }
        p -= 1.0435f;
        return 8.0f * p * p + 0.95f;
    }
}
