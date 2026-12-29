package org.pocketworkstation.pckeyboard;

import java.util.Map;
import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysProfileThemeSoundTest {
    static void runBody() {
            check(SoulKeysTheme.withOpacity(0x80ffffff, 50) == 0x40ffffff,
                    "opacity must multiply, not replace, an ARGB color's alpha channel");
            check(SoulKeysTheme.withOpacity(0x40abcdef, 0) == 0x00abcdef,
                    "zero opacity must preserve RGB while clearing alpha");
            check(SoulKeysTheme.withOpacity(0xffabcdef, 100) == 0xffabcdef,
                    "full opacity must preserve the original color");
            check(SoulKeysInteractionMotion.popupEntryDurationMillis("bounce", 275L) == 275L,
                    "popup entry preview must honor the configured duration");
            check(SoulKeysInteractionMotion.popupExitDurationMillis("fade", 125L) == 125L,
                    "popup exit preview must honor the configured duration");
            check(SoulKeysInteractionMotion.popupEntryDurationMillis("bounce", 1L) == 60L
                            && SoulKeysInteractionMotion.popupExitDurationMillis("fade", 999L) == 400L,
                    "configured popup durations must stay inside the shared timing bounds");
            check(SoulKeysInteractionMotion.popupEntryDurationMillis("off", 275L) == 1L
                            && SoulKeysInteractionMotion.popupExitDurationMillis("off", 125L) == 1L,
                    "disabled popup animations must remain instantaneous");
            check(SoulKeysTheme.blend(0xff000000, 0xffffffff, 0.0f) == 0xff000000,
                    "color blend at zero must preserve the source");
            check(SoulKeysTheme.blend(0xff000000, 0xffffffff, 1.0f) == 0xffffffff,
                    "color blend at one must preserve the destination");
            check(SoulKeysTheme.blend(0xff000000, 0xffffffff, 0.5f) == 0xff808080,
                    "color blend midpoint must interpolate every channel");
            check(SoulKeysTheme.blend(0xff000000, 0xffffffff, Float.NaN) == 0xff000000,
                    "invalid color blend progress must safely use the source color");
            SoulKeysProfile defaults = SoulKeysProfile.terminalDefault();
            check(defaults.getLayout() == SoulKeysModes.KeyboardLayout.TERMINAL,
                    "Terminal default layout");
            check(defaults.getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                    "Terminal profile must default to Readline");
            check(defaults.getKeyRadius() == 10 && defaults.getKeyGap() == 2,
                    "current geometry defaults");
            check(!defaults.isSoundEnabled() && defaults.isPreviewEnabled(),
                    "current sound and preview defaults");
            check("akko-lavenders".equals(defaults.getSoundPack()),
                    "new profiles must use Akko Lavenders by default");
    
            SoulKeysProfile custom = new SoulKeysProfile(
                    "developer", "  Developer  ", SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.READLINE, 99, 15, "amber", 99, -3, "flip", "slide",
                    "impact", "soft", "razer-green", 140, true, true, false);
            SoulKeysProfile motionPresets = new SoulKeysProfile(
                    "motion", "Motion", SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 10, 2,
                    "ripple", "ripple", "tilt", "elastic", "gboard",
                    65, false, false, true);
            check("tilt".equals(motionPresets.getPressAnimation()),
                    "tilt press preset must be accepted");
            SoulKeysProfile squishPreset = new SoulKeysProfile(
                    "squish", "Squish", SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 10, 2,
                    "ripple", "ripple", "squish", "elastic", "gboard",
                    65, false, false, true);
            check("squish".equals(squishPreset.getPressAnimation()),
                    "squish press preset must be accepted");
            SoulKeysProfile complete = new SoulKeysProfile(
                    "complete", "Complete", SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.READLINE, 32, 28, "phosphor", 12, 3,
                    "cascade", "ripple", "tilt", "elastic", "gboard",
                    72, true, true, true, 115, 2, 80, 125, true, 90, 24, 31, 240,
                    "monospace", 120, 90, 110, 80, 125);
            SoulKeysProfile completeRestored = SoulKeysProfile.fromMap(complete.toMap());
            check("monospace".equals(completeRestored.getKeyFont())
                            && completeRestored.getKeyLabelScale() == 115
                            && completeRestored.getKeyBorderWidth() == 2
                            && completeRestored.getFunctionKeyTint() == 80
                            && completeRestored.getMotionSpeed() == 125
                            && completeRestored.getShiftSpeed() == 120
                            && completeRestored.getFnSpeed() == 90
                            && completeRestored.getPressSpeed() == 110
                            && completeRestored.getPopupSpeed() == 80
                            && completeRestored.getPressIntensity() == 125
                            && completeRestored.isReduceMotion()
                            && completeRestored.getHapticStrength() == 90
                            && completeRestored.getHapticDuration() == 24
                            && completeRestored.getPreviewSize() == 31
                            && completeRestored.getPreviewDuration() == 240,
                    "complete profiles must round-trip every appearance, motion and feedback setting");
    
            check("Developer".equals(custom.getName()), "profile name trimming");
            check(custom.getKeyboardHeightPortraitPercent() == 45
                    && custom.getKeyboardHeightLandscapePercent() == 20,
                    "profile keyboard height bounds");
            check(custom.getKeyRadius() == 16 && custom.getKeyGap() == 0
                    && custom.getSoundVolume() == 100, "profile numeric bounds");
            SoulKeysProfile minimumGeometry = new SoulKeysProfile(
                    "minimum", "Minimum", SoulKeysModes.KeyboardLayout.TERMINAL,
                    SoulKeysModes.EditorEngine.READLINE, 30, 30, "phosphor", 0, 99,
                    "morph", "morph", "spring", "bounce", "gboard",
                    65, false, false, true);
            check(minimumGeometry.getKeyRadius() == 4 && minimumGeometry.getKeyGap() == 6,
                    "minimum geometry bounds must match the appearance controls");
            Map<String, String> saved = custom.toMap();
            SoulKeysProfile restored = SoulKeysProfile.fromMap(saved);
            check(restored.getEditorEngine() == SoulKeysModes.EditorEngine.READLINE,
                    "profile editor engine round-trip");
            check(restored.getKeyboardHeightPortraitPercent() == 45
                    && restored.getKeyboardHeightLandscapePercent() == 20,
                    "profile keyboard height round-trip");
            check("razer-green".equals(restored.getSoundPack()), "profile sound pack round-trip");
            check(restored.isHapticsEnabled() && !restored.isPreviewEnabled(),
                    "profile boolean round-trip");
            check("phosphor".equals(SoulKeysProfile.fromMap(null).getTheme()),
                    "missing profile data must use safe defaults");
            check(SoulKeysTheme.isValid("catppuccin-mocha")
                    && SoulKeysTheme.isValid("tokyo-storm")
                    && SoulKeysTheme.isValid("phosphor-rose")
                    && SoulKeysTheme.isValid("phosphor-high-contrast")
                    && SoulKeysTheme.isValid("kanagawa-dragon")
                    && SoulKeysTheme.isValid("solarized-light")
                    && SoulKeysTheme.isValid("github-dark")
                    && SoulKeysTheme.isValid("dracula-alucard")
                    && SoulKeysTheme.isValid("ayu-mirage")
                    && SoulKeysTheme.isValid("material-ocean"),
                    "named theme families and variants must be recognized");
            check(SoulKeysTheme.keyboardBackground("phosphor")
                            != SoulKeysTheme.background("phosphor")
                    && SoulKeysTheme.keyboardBackground("catppuccin-latte")
                            != SoulKeysTheme.background("catppuccin-latte")
                    && SoulKeysTheme.keyboardBackground("tokyo-night")
                            != SoulKeysTheme.background("tokyo-night")
                    && SoulKeysTheme.keyboardBackground("dracula")
                            != SoulKeysTheme.background("dracula"),
                    "keyboard deck must differ from normal keycaps across default, light and dark themes");
            check(!SoulKeysTheme.isValid("made-up-theme"),
                    "unknown theme identifiers must be rejected");
            String customPalette = "custom:#151822,#1B1F2A,#22283A,#3A4057,"
                    + "#C6CAD8,#777D99,#B8E49B";
            check(SoulKeysTheme.isValid(customPalette),
                    "seven-color custom palettes must be accepted");
            check(SoulKeysTheme.background(customPalette) == 0xff151822
                            && SoulKeysTheme.functionBackground(customPalette) == 0xff1b1f2a
                            && SoulKeysTheme.pressedBackground(customPalette) == 0xff22283a
                            && SoulKeysTheme.text(customPalette, 0) == 0xff3a4057
                            && SoulKeysTheme.hint(customPalette, 0) == 0xffc6cad8
                            && SoulKeysTheme.accent(customPalette) == 0xff777d99
                            && SoulKeysTheme.cursor(customPalette, 0) == 0xffb8e49b,
                    "custom palette colors must map to stable keyboard roles");
            check(!SoulKeysTheme.isValid("custom:#000000,#000000")
                            && !SoulKeysTheme.isValid("custom:#GGGGGG,#000000,#000000,#000000,#000000,#000000,#000000"),
                    "malformed custom palettes must be rejected");
    
    
            String[] toneModes = {
                "sine", "sawtooth", "square", "triangle", "pentatonic", "wholetone"
            };
            for (String mode : toneModes) {
                short[] pcm = SoulKeysToneGenerator.synthesize(mode, -65, 0.65f, 22050, 1190);
                check(pcm.length == 1190, "tone sample count for " + mode);
                boolean audible = false;
                for (short sample : pcm) {
                    check(sample != Short.MIN_VALUE && sample != Short.MAX_VALUE,
                            "tone must retain headroom for " + mode);
                    audible |= sample != 0;
                }
                check(audible, "tone must contain audible samples for " + mode);
            }
            short[] lowerA = SoulKeysToneGenerator.synthesize("sine", 'a', 0.65f, 22050, 1190);
            short[] upperA = SoulKeysToneGenerator.synthesize("sine", 'A', 0.65f, 22050, 1190);
            short[] lowerB = SoulKeysToneGenerator.synthesize("sine", 'b', 0.65f, 22050, 1190);
            check(java.util.Arrays.equals(lowerA, upperA),
                    "synthesized note must be stable across Shift state");
            check(!java.util.Arrays.equals(lowerA, lowerB),
                    "adjacent letters must produce distinct synthesized notes");
            short[] silentTone = SoulKeysToneGenerator.synthesize("sine", 65, 0.0f, 22050, 1190);
            for (short sample : silentTone) {
                check(sample == 0, "zero tone volume must produce silence");
            }
    
            Map<String, String> malformed = new java.util.HashMap<String, String>();
            malformed.put("id", "Invalid Profile ID");
            malformed.put("name", "   ");
            malformed.put("theme", "unknown-theme");
            malformed.put("key_radius", "not-a-number");
            malformed.put("sound_volume", "999999999999999999999");
            malformed.put("sound_pack", "unknown-pack");
            malformed.put("haptics_enabled", "not-a-boolean");
            SoulKeysProfile sanitized = SoulKeysProfile.fromMap(malformed);
            check("terminal".equals(sanitized.getId()) && "Terminal".equals(sanitized.getName()),
                    "malformed profile identity must use defaults");
            check("phosphor".equals(sanitized.getTheme())
                    && sanitized.getKeyRadius() == 10 && sanitized.getSoundVolume() == 65
                    && sanitized.getKeyboardHeightPortraitPercent() == 30,
                    "malformed profile options must use defaults");
            check("akko-lavenders".equals(sanitized.getSoundPack())
                    && !sanitized.isHapticsEnabled(),
                    "malformed sound and haptic options must use defaults");
    
            boolean rejected = false;
            try {
                new SoulKeysProfile("Not A Stable ID", "Broken",
                        SoulKeysModes.KeyboardLayout.TERMINAL,
                        SoulKeysModes.EditorEngine.STANDARD, 30, 30, "phosphor", 10, 2,
                        "morph", "cascade", "spring", "bounce", "akko-lavenders",
                        65, false, false, true);
            } catch (IllegalArgumentException expected) {
                rejected = true;
            }
            check(rejected, "invalid profile IDs must be rejected");
    
    }

    static void run() {
        runBody();
    }
}
