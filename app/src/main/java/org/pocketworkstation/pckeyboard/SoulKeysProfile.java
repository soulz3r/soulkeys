package org.pocketworkstation.pckeyboard;

import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable, serialization-ready snapshot of a complete keyboard profile. */
public final class SoulKeysProfile {
    private final String id;
    private final String name;
    private final SoulKeysModes.KeyboardLayout layout;
    private final SoulKeysModes.EditorEngine editorEngine;
    private final int keyboardHeightPortraitPercent;
    private final int keyboardHeightLandscapePercent;
    private final String theme;
    private final int keyRadius;
    private final int keyGap;
    private final String keyFont;
    private final int keyLabelScale;
    private final int keyBorderWidth;
    private final int functionKeyTint;
    private final int motionSpeed;
    private final int shiftSpeed;
    private final int fnSpeed;
    private final int pressSpeed;
    private final int pressIntensity;
    private final int popupSpeed;
    private final boolean reduceMotion;
    private final int hapticStrength;
    private final int hapticDuration;
    private final int previewSize;
    private final int previewDuration;
    private final String shiftAnimation;
    private final String fnAnimation;
    private final String pressAnimation;
    private final String previewAnimation;
    private final String soundPack;
    private final int soundVolume;
    private final boolean soundEnabled;
    private final boolean hapticsEnabled;
    private final boolean previewEnabled;

    public SoulKeysProfile(
            String id, String name, SoulKeysModes.KeyboardLayout layout,
            SoulKeysModes.EditorEngine editorEngine, int keyboardHeightPortraitPercent,
            int keyboardHeightLandscapePercent, String theme, int keyRadius, int keyGap,
            String shiftAnimation, String fnAnimation,
            String pressAnimation, String previewAnimation, String soundPack,
            int soundVolume, boolean soundEnabled, boolean hapticsEnabled,
            boolean previewEnabled) {
        this(id, name, layout, editorEngine, keyboardHeightPortraitPercent,
                keyboardHeightLandscapePercent, theme, keyRadius, keyGap,
                shiftAnimation, fnAnimation, pressAnimation, previewAnimation, soundPack,
                soundVolume, soundEnabled, hapticsEnabled, previewEnabled,
                100, 0, 100, 100, false, 65, 18, 26, 180, "system",
                100, 100, 100, 100, 100);
    }

    public SoulKeysProfile(
            String id, String name, SoulKeysModes.KeyboardLayout layout,
            SoulKeysModes.EditorEngine editorEngine, int keyboardHeightPortraitPercent,
            int keyboardHeightLandscapePercent, String theme, int keyRadius, int keyGap,
            String shiftAnimation, String fnAnimation,
            String pressAnimation, String previewAnimation, String soundPack,
            int soundVolume, boolean soundEnabled, boolean hapticsEnabled,
            boolean previewEnabled, int keyLabelScale, int keyBorderWidth,
            int functionKeyTint, int motionSpeed, boolean reduceMotion, int hapticStrength,
            int hapticDuration, int previewSize, int previewDuration, String keyFont,
            int shiftSpeed, int fnSpeed, int pressSpeed, int popupSpeed,
            int pressIntensity) {
        if (id == null || !id.matches("[a-z0-9][a-z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Profile id must be a lowercase stable identifier");
        }
        if (name == null || name.trim().isEmpty() || name.trim().length() > 48) {
            throw new IllegalArgumentException("Profile name must contain 1 to 48 characters");
        }
        this.id = id;
        this.name = name.trim();
        this.layout = layout == null ? SoulKeysModes.KeyboardLayout.TERMINAL : layout;
        this.editorEngine = SoulKeysModes.EditorEngine.normalizeForApplication(editorEngine);
        this.keyboardHeightPortraitPercent = clamp(keyboardHeightPortraitPercent, 20, 45);
        this.keyboardHeightLandscapePercent = clamp(keyboardHeightLandscapePercent, 20, 45);
        this.theme = SoulKeysTheme.isValid(theme) ? theme : "phosphor";
        this.keyRadius = clamp(keyRadius, 4, 16);
        this.keyGap = clamp(keyGap, 0, 6);
        this.keyFont = choose(keyFont, "system", "system", "sans", "serif", "monospace");
        this.keyLabelScale = clamp(keyLabelScale, 80, 120);
        this.keyBorderWidth = clamp(keyBorderWidth, 0, 3);
        this.functionKeyTint = clamp(functionKeyTint, 0, 100);
        this.motionSpeed = clamp(motionSpeed, 50, 150);
        this.shiftSpeed = clamp(shiftSpeed, 50, 150);
        this.fnSpeed = clamp(fnSpeed, 50, 150);
        this.pressSpeed = clamp(pressSpeed, 50, 150);
        this.pressIntensity = clamp(pressIntensity, 50, 150);
        this.popupSpeed = clamp(popupSpeed, 50, 150);
        this.reduceMotion = reduceMotion;
        this.hapticStrength = clamp(hapticStrength, 10, 100);
        this.hapticDuration = clamp(hapticDuration, 8, 50);
        this.previewSize = clamp(previewSize, 20, 34);
        this.previewDuration = clamp(previewDuration, 120, 360);
        this.shiftAnimation = choose(shiftAnimation, "morph", "morph", "flip", "cascade", "slide", "ripple", "zoom", "off");
        this.fnAnimation = choose(fnAnimation, "morph", "morph", "cascade", "crossfade", "slide", "flip", "ripple", "zoom", "dissolve", "off");
        this.pressAnimation = choose(pressAnimation, "spring",
                withOff(SoulKeysInteractionMotion.pressStyles()));
        String migratedPreviewAnimation =
                "slide".equals(previewAnimation) ? "slide-left" : previewAnimation;
        this.previewAnimation = choose(migratedPreviewAnimation, "bounce",
                withOff(SoulKeysInteractionMotion.popupEntryStyles()));
        this.soundPack = choose(soundPack, "akko-lavenders",
                "gboard", "click", "beep", "pop", "nk-creams", "typewriter",
                "osu", "hitmarker", "fist-fight", "rubber-keys", "fart",
                "akko-lavenders", "cherrymx-black-abs", "cherrymx-black-pbt",
                "cherrymx-blue-abs", "cherrymx-blue-pbt", "cherrymx-brown-pbt",
                "kailh-box-white", "razer-green", "tealios-v2", "trust-gxt-865",
                "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone");
        this.soundVolume = clamp(soundVolume, 0, 100);
        this.soundEnabled = soundEnabled;
        this.hapticsEnabled = hapticsEnabled;
        this.previewEnabled = previewEnabled;
    }

    public static SoulKeysProfile terminalDefault() {
        return new SoulKeysProfile("terminal", "Terminal",
                SoulKeysModes.KeyboardLayout.TERMINAL,
                SoulKeysModes.EditorEngine.READLINE, 30, 30,
                "phosphor", 10, 2, "morph", "morph", "spring", "bounce",
                "akko-lavenders", 65, false, false, true);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String[] withOff(String[] styles) {
        String[] result = java.util.Arrays.copyOf(styles, styles.length + 1);
        result[styles.length] = "off";
        return result;
    }

    private static String choose(String value, String fallback, String... allowed) {
        if (value != null) {
            for (String candidate : allowed) {
                if (candidate.equals(value)) return candidate;
            }
        }
        return fallback;
    }

    private static String read(Map<String, String> values, String key, String fallback) {
        if (values == null) return fallback;
        String value = values.get(key);
        return value == null ? fallback : value;
    }

    private static int readInt(Map<String, String> values, String key, int fallback) {
        try {
            return Integer.parseInt(read(values, key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBoolean(Map<String, String> values, String key, boolean fallback) {
        String value = read(values, key, Boolean.toString(fallback));
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        return fallback;
    }

    public static SoulKeysProfile fromMap(Map<String, String> values) {
        SoulKeysProfile defaults = terminalDefault();
        String id = read(values, "id", defaults.id);
        String name = read(values, "name", defaults.name);
        if (id == null || !id.matches("[a-z0-9][a-z0-9._-]{0,63}")) id = defaults.id;
        if (name == null || name.trim().isEmpty() || name.trim().length() > 48) name = defaults.name;
        return new SoulKeysProfile(
                id, name,
                SoulKeysModes.KeyboardLayout.fromStorage(read(values, "layout", defaults.layout.storageValue())),
                SoulKeysModes.EditorEngine.fromStorage(read(values, "editor_engine", defaults.editorEngine.storageValue())),
                readInt(values, "height_portrait", defaults.keyboardHeightPortraitPercent),
                readInt(values, "height_landscape", defaults.keyboardHeightLandscapePercent),
                read(values, "theme", defaults.theme),
                readInt(values, "key_radius", defaults.keyRadius),
                readInt(values, "key_gap", defaults.keyGap),
                read(values, "shift_animation", defaults.shiftAnimation),
                read(values, "fn_animation", defaults.fnAnimation),
                read(values, "press_animation", defaults.pressAnimation),
                read(values, "preview_animation", defaults.previewAnimation),
                read(values, "sound_pack", defaults.soundPack),
                readInt(values, "sound_volume", defaults.soundVolume),
                readBoolean(values, "sound_enabled", defaults.soundEnabled),
                readBoolean(values, "haptics_enabled", defaults.hapticsEnabled),
                readBoolean(values, "preview_enabled", defaults.previewEnabled),
                readInt(values, "key_label_scale", defaults.keyLabelScale),
                readInt(values, "key_border_width", defaults.keyBorderWidth),
                readInt(values, "function_key_tint", defaults.functionKeyTint),
                readInt(values, "motion_speed", defaults.motionSpeed),
                readBoolean(values, "reduce_motion", defaults.reduceMotion),
                readInt(values, "haptic_strength", defaults.hapticStrength),
                readInt(values, "haptic_duration", defaults.hapticDuration),
                readInt(values, "preview_size", defaults.previewSize),
                readInt(values, "preview_duration", defaults.previewDuration),
                read(values, "key_font", defaults.keyFont),
                readInt(values, "shift_speed", defaults.shiftSpeed),
                readInt(values, "fn_speed", defaults.fnSpeed),
                readInt(values, "press_speed", defaults.pressSpeed),
                readInt(values, "popup_speed", defaults.popupSpeed),
                readInt(values, "press_intensity", defaults.pressIntensity));
    }

    public Map<String, String> toMap() {
        Map<String, String> values = new LinkedHashMap<String, String>();
        values.put("id", id);
        values.put("name", name);
        values.put("layout", layout.storageValue());
        values.put("editor_engine", editorEngine.storageValue());
        values.put("height_portrait", Integer.toString(keyboardHeightPortraitPercent));
        values.put("height_landscape", Integer.toString(keyboardHeightLandscapePercent));
        values.put("theme", theme);
        values.put("key_radius", Integer.toString(keyRadius));
        values.put("key_gap", Integer.toString(keyGap));
        values.put("key_font", keyFont);
        values.put("shift_speed", Integer.toString(shiftSpeed));
        values.put("fn_speed", Integer.toString(fnSpeed));
        values.put("press_speed", Integer.toString(pressSpeed));
        values.put("press_intensity", Integer.toString(pressIntensity));
        values.put("popup_speed", Integer.toString(popupSpeed));
        values.put("key_label_scale", Integer.toString(keyLabelScale));
        values.put("key_border_width", Integer.toString(keyBorderWidth));
        values.put("function_key_tint", Integer.toString(functionKeyTint));
        values.put("motion_speed", Integer.toString(motionSpeed));
        values.put("reduce_motion", Boolean.toString(reduceMotion));
        values.put("haptic_strength", Integer.toString(hapticStrength));
        values.put("haptic_duration", Integer.toString(hapticDuration));
        values.put("preview_size", Integer.toString(previewSize));
        values.put("preview_duration", Integer.toString(previewDuration));
        values.put("shift_animation", shiftAnimation);
        values.put("fn_animation", fnAnimation);
        values.put("press_animation", pressAnimation);
        values.put("preview_animation", previewAnimation);
        values.put("sound_pack", soundPack);
        values.put("sound_volume", Integer.toString(soundVolume));
        values.put("sound_enabled", Boolean.toString(soundEnabled));
        values.put("haptics_enabled", Boolean.toString(hapticsEnabled));
        values.put("preview_enabled", Boolean.toString(previewEnabled));
        return values;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public SoulKeysModes.KeyboardLayout getLayout() { return layout; }
    public SoulKeysModes.EditorEngine getEditorEngine() { return editorEngine; }
    public int getKeyboardHeightPortraitPercent() { return keyboardHeightPortraitPercent; }
    public int getKeyboardHeightLandscapePercent() { return keyboardHeightLandscapePercent; }
    public String getTheme() { return theme; }
    public int getKeyRadius() { return keyRadius; }
    public int getKeyGap() { return keyGap; }
    public String getKeyFont() { return keyFont; }
    public int getKeyLabelScale() { return keyLabelScale; }
    public int getKeyBorderWidth() { return keyBorderWidth; }
    public int getFunctionKeyTint() { return functionKeyTint; }
    public int getMotionSpeed() { return motionSpeed; }
    public int getShiftSpeed() { return shiftSpeed; }
    public int getFnSpeed() { return fnSpeed; }
    public int getPressSpeed() { return pressSpeed; }
    public int getPressIntensity() { return pressIntensity; }
    public int getPopupSpeed() { return popupSpeed; }
    public boolean isReduceMotion() { return reduceMotion; }
    public int getHapticStrength() { return hapticStrength; }
    public int getHapticDuration() { return hapticDuration; }
    public int getPreviewSize() { return previewSize; }
    public int getPreviewDuration() { return previewDuration; }
    public String getShiftAnimation() { return shiftAnimation; }
    public String getFnAnimation() { return fnAnimation; }
    public String getPressAnimation() { return pressAnimation; }
    public String getPreviewAnimation() { return previewAnimation; }
    public String getSoundPack() { return soundPack; }
    public int getSoundVolume() { return soundVolume; }
    public boolean isSoundEnabled() { return soundEnabled; }
    public boolean isHapticsEnabled() { return hapticsEnabled; }
    public boolean isPreviewEnabled() { return previewEnabled; }
}
