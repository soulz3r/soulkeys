package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

final class SoulKeysInteractionMotionTest {
    private SoulKeysInteractionMotionTest() { }

    static void run() {
        verifyCatalog(SoulKeysInteractionMotion.pressStyles(), "press");
        verifyCatalog(SoulKeysInteractionMotion.popupEntryStyles(), "entry");
        verifyCatalog(SoulKeysInteractionMotion.popupExitStyles(), "exit");
        verifyPressFrames();
        verifyPopupFrames();
        verifyEasingCurves();
        verifyReusableFrames();
        verifyReducedMotion();
        verifyInputClamping();
    }

    private static void verifyCatalog(String[] styles, String family) {
        check(styles.length == 20, family + " motion catalog must contain 20 styles");
        java.util.HashSet<String> unique = new java.util.HashSet<String>();
        for (String style : styles) {
            check(style != null && !style.isEmpty(), family + " style IDs must be non-empty");
            check(unique.add(style), family + " style IDs must be unique: " + style);
        }
    }

    private static void verifyPressFrames() {
        String[] styles = SoulKeysInteractionMotion.pressStyles();
        java.util.HashSet<String> signatures = new java.util.HashSet<String>();
        for (String style : styles) {
            check(SoulKeysInteractionMotion.isPressStyle(style),
                    "press style must be discoverable: " + style);
            SoulKeysInteractionMotion.Frame frame =
                    SoulKeysInteractionMotion.evaluatePress(style, 0.43f);
            verifyFrame(frame, "press " + style);
            signatures.add(signature(frame));
        }
        check(signatures.size() == styles.length,
                "each press style must produce a distinct visual trajectory");
        check(!SoulKeysInteractionMotion.isPressStyle("made-up"),
                "unknown press styles must not be accepted");
    }

    private static void verifyPopupFrames() {
        String[] entry = SoulKeysInteractionMotion.popupEntryStyles();
        java.util.HashSet<String> entrySignatures = new java.util.HashSet<String>();
        for (String style : entry) {
            check(SoulKeysInteractionMotion.isPopupEntryStyle(style),
                    "popup entry style must be discoverable: " + style);
            SoulKeysInteractionMotion.Frame frame =
                    SoulKeysInteractionMotion.evaluatePopupEntry(style, 0.43f);
            verifyFrame(frame, "popup entry " + style);
            entrySignatures.add(signature(frame));
        }
        check(entrySignatures.size() == entry.length,
                "each popup entry style must have a distinct transition");

        String[] exit = SoulKeysInteractionMotion.popupExitStyles();
        java.util.HashSet<String> exitSignatures = new java.util.HashSet<String>();
        for (String style : exit) {
            check(SoulKeysInteractionMotion.isPopupExitStyle(style),
                    "popup exit style must be discoverable: " + style);
            SoulKeysInteractionMotion.Frame frame =
                    SoulKeysInteractionMotion.evaluatePopupExit(style, 0.43f);
            verifyFrame(frame, "popup exit " + style);
            exitSignatures.add(signature(frame));
        }
        check(exitSignatures.size() == exit.length,
                "each popup exit style must have a distinct transition");
        check(!SoulKeysInteractionMotion.isPopupEntryStyle("made-up")
                        && !SoulKeysInteractionMotion.isPopupExitStyle("made-up"),
                "unknown popup styles must not be accepted");
    }

    private static void verifyEasingCurves() {
        String[] curves = {"system", "linear", "accelerate", "decelerate", "bounce", "overshoot"};
        for (String curve : curves) {
            float start = SoulKeysInteractionMotion.applyEasing(curve, 0.0f);
            float middle = SoulKeysInteractionMotion.applyEasing(curve, 0.5f);
            float end = SoulKeysInteractionMotion.applyEasing(curve, 1.0f);
            check(finite(start) && finite(middle) && finite(end),
                    curve + " easing must remain finite");
            check(start == 0.0f && end == 1.0f,
                    curve + " easing must preserve exact endpoints");
            check(middle >= 0.0f && middle <= 1.0f,
                    curve + " easing must remain normalized");
        }
        check(SoulKeysInteractionMotion.applyEasing("linear", 0.5f) == 0.5f,
                "linear easing must preserve normalized progress");
        check(SoulKeysInteractionMotion.applyEasing("accelerate", 0.5f) < 0.5f,
                "accelerate easing must start more slowly");
        check(SoulKeysInteractionMotion.applyEasing("decelerate", 0.5f) > 0.5f,
                "decelerate easing must advance more quickly at the midpoint");
    }

    private static void verifyReusableFrames() {
        SoulKeysInteractionMotion.Frame reusable =
                SoulKeysInteractionMotion.reusableFrame();
        SoulKeysInteractionMotion.Frame press =
                SoulKeysInteractionMotion.evaluatePress("spring", 0.35f, reusable);
        check(press == reusable, "press evaluation must reuse the supplied frame");
        float firstScale = reusable.scaleX;
        SoulKeysInteractionMotion.Frame entry =
                SoulKeysInteractionMotion.evaluatePopupEntry("zoom", 0.6f, reusable);
        check(entry == reusable, "popup entry evaluation must reuse the supplied frame");
        check(reusable.scaleX != firstScale,
                "reused frame values must be overwritten by the next evaluation");
        SoulKeysInteractionMotion.Frame exit =
                SoulKeysInteractionMotion.evaluatePopupExit("fade", 0.8f, reusable);
        check(exit == reusable, "popup exit evaluation must reuse the supplied frame");
        check(SoulKeysInteractionMotion.reusableFrame() == reusable,
                "the UI thread reusable frame must keep a stable identity");
    }

    private static void verifyReducedMotion() {
        check(!SoulKeysInteractionMotion.isAnimationEnabled("spring", true),
                "reduced motion must disable an otherwise valid animation");
        check(!SoulKeysInteractionMotion.isAnimationEnabled("off", false),
                "off must disable animation");
        check(!SoulKeysInteractionMotion.isAnimationEnabled(null, false),
                "missing style must not enable animation");
        check(SoulKeysInteractionMotion.isAnimationEnabled("spring", false),
                "normal motion must preserve valid styles");
    }

    private static void verifyInputClamping() {
        SoulKeysInteractionMotion.Frame below =
                SoulKeysInteractionMotion.evaluatePress("spring", -10.0f);
        SoulKeysInteractionMotion.Frame above =
                SoulKeysInteractionMotion.evaluatePress("spring", 10.0f);
        SoulKeysInteractionMotion.Frame nan =
                SoulKeysInteractionMotion.evaluatePopupEntry("fade", Float.NaN);
        verifyFrame(below, "negative progress");
        verifyFrame(above, "overflow progress");
        verifyFrame(nan, "NaN progress");
        check(below.scaleX == 1.0f && below.alpha == 1.0f,
                "negative progress must resolve to the initial press frame");
        check(nan.alpha == 0.0f,
                "invalid progress must safely resolve to the initial fade frame");
    }

    private static void verifyFrame(SoulKeysInteractionMotion.Frame frame, String label) {
        check(frame != null, label + " must return a frame");
        check(finite(frame.scaleX) && finite(frame.scaleY)
                        && frame.scaleX >= 0.04f && frame.scaleX <= 2.0f
                        && frame.scaleY >= 0.04f && frame.scaleY <= 2.0f,
                label + " scale must remain finite and safe");
        check(finite(frame.rotation) && finite(frame.translateX)
                        && finite(frame.translateY) && finite(frame.lift),
                label + " geometry must remain finite");
        check(frame.alpha >= 0.0f && frame.alpha <= 1.0f
                        && frame.colorMix >= 0.0f && frame.colorMix <= 1.0f
                        && frame.glow >= 0.0f && frame.glow <= 1.0f
                        && frame.ripple >= 0.0f && frame.ripple <= 1.0f,
                label + " normalized channels must stay in range");
    }

    private static boolean finite(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private static String signature(SoulKeysInteractionMotion.Frame frame) {
        return round(frame.scaleX) + ":" + round(frame.scaleY) + ":"
                + round(frame.rotation) + ":" + round(frame.translateX) + ":"
                + round(frame.translateY) + ":" + round(frame.alpha) + ":"
                + round(frame.colorMix) + ":" + round(frame.glow) + ":"
                + round(frame.ripple) + ":" + round(frame.lift);
    }

    private static int round(float value) {
        return Math.round(value * 10000.0f);
    }
}
