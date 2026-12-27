package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;

/** Renders Shift and Fn state transition previews. */
final class SoulKeysMotionTransitionRenderer extends SoulKeysMotionDrawingBase {
    SoulKeysMotionTransitionRenderer(SoulKeysSettingsActivity host) {
        super(host);
    }

    void draw(Canvas canvas, String theme, float width, float height,
            boolean fn, boolean shift, String style, float progress) {
        setFrame(style, progress);
        drawTransition(canvas, theme, width, height, fn, shift);
    }

    void drawTransition(Canvas canvas, String theme, float width, float height,
            boolean fn, boolean shift) {
        String[] before = {"a", "s", "d", "f", "g"};
        String[] after = fn
                ? new String[] {"Esc", "F1", "F2", "F3", "F4"}
                : new String[] {"A", "S", "D", "F", "G"};
        float gap = host.dp(7);
        float keyWidth = (width - gap * 6.0f) / 5.0f;
        float keyHeight = height * 0.38f;
        float centerY = height * 0.65f;
        int deck = SoulKeysTheme.keyboardBackground(theme);
        int keyColor = SoulKeysTheme.background(theme);
        int pressed = SoulKeysTheme.pressedBackground(theme);
        int accent = SoulKeysTheme.accent(theme);
        int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);

        for (int i = 0; i < before.length; i++) {
            float centerX = gap + keyWidth * 0.5f + i * (keyWidth + gap);
            boolean cascade = "cascade".equals(style);
            boolean ripple = "ripple".equals(style);
            float layerProgress = accelerateDecelerate(progress);
            float p = localProgress(centerX, centerY, width, height,
                    layerProgress, fn, cascade, ripple,
                    fn && "morph".equals(style));
            if ("off".equals(style)) p = 1.0f;

            float wave = (float) Math.sin(Math.PI * p);
            float fold = Math.abs(1.0f - 2.0f * p);
            float scaleX = fn ? 0.84f + 0.16f * fold : 1.0f - 0.025f * wave;
            float scaleY = fn ? 0.94f + 0.06f * fold : scaleX;
            float rotation = fn ? (i < 2 ? -1.0f : 1.0f) * 2.6f * wave : wave;
            float tint = fn ? 0.18f : 0.13f;
            int keySurface = blend(keyColor, accent, tint * wave);
            keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                    keySurface, host.dp(10), scaleX, scaleY, rotation);

            if ("off".equals(style)) {
                label(canvas, after[i], centerX, centerY + host.dp(6),
                        host.dp(15), foreground, 1.0f, 1.0f, 1.0f);
            } else if (shift && "morph".equals(style)) {
                label(canvas, before[i], centerX, centerY + host.dp(6),
                        host.dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                float hintX = centerX + keyWidth * 0.27f * (1.0f - p);
                float hintY = centerY - keyHeight * 0.5f + host.dp(12)
                        + (host.dp(6) - (-keyHeight * 0.5f + host.dp(12))) * p;
                label(canvas, after[i], hintX, hintY,
                        host.dp(10) + host.dp(7) * p, accent, 1.0f, 1.0f, 1.0f);
            } else if (fn && "morph".equals(style)) {
                if (p < 0.43f) {
                    float phase = clamp(p / 0.43f);
                    float shrink = (float) Math.sin(phase * Math.PI * 0.5f);
                    label(canvas, before[i], centerX, centerY + host.dp(6) - host.dp(5) * shrink,
                            host.dp(17), foreground, 1.0f - shrink,
                            1.0f - 0.92f * shrink, 1.0f + 0.05f * shrink);
                } else {
                    float phase = clamp((p - 0.43f) / 0.57f);
                    float grow = 1.0f - (float) Math.pow(1.0f - phase, 3.0);
                    label(canvas, after[i], centerX,
                            centerY + host.dp(6) + host.dp(5) * (1.0f - grow),
                            host.dp(17), foreground, grow,
                            0.08f + 0.92f * grow, 0.88f + 0.12f * grow);
                }
            } else if ("flip".equals(style)) {
                if (p < 0.5f) {
                    float phase = p * 2.0f;
                    label(canvas, before[i], centerX, centerY + host.dp(6),
                            host.dp(17), foreground, 1.0f - phase, 1.0f, 1.0f - phase);
                } else {
                    float phase = (p - 0.5f) * 2.0f;
                    label(canvas, after[i], centerX, centerY + host.dp(6),
                            host.dp(17), foreground, phase, 1.0f, phase);
                }
            } else if ("slide".equals(style)) {
                label(canvas, before[i], centerX - host.dp(12) * p, centerY + host.dp(6),
                        host.dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                label(canvas, after[i], centerX + host.dp(12) * (1.0f - p), centerY + host.dp(6),
                        host.dp(17), foreground, p, 1.0f, 1.0f);
            } else if ("zoom".equals(style)) {
                float phase = p < 0.5f ? p * 2.0f : (p - 0.5f) * 2.0f;
                boolean incoming = p >= 0.5f;
                float alpha = incoming ? phase : 1.0f - phase;
                float scale = incoming ? 0.1f + 0.9f * phase : 1.0f - 0.9f * phase;
                label(canvas, incoming ? after[i] : before[i], centerX, centerY + host.dp(6),
                        host.dp(17), foreground, alpha, scale, scale);
            } else if ("dissolve".equals(style) || "crossfade".equals(style)
                    || "ripple".equals(style)) {
                float labelOffset = "crossfade".equals(style) ? host.dp(1) : 0.0f;
                label(canvas, before[i], centerX,
                        centerY + host.dp(6) - labelOffset * p,
                        host.dp(17), foreground, 1.0f - p,
                        1.0f - (ripple ? 0.18f * p : 0.0f),
                        1.0f - (ripple ? 0.18f * p : 0.0f));
                label(canvas, after[i], centerX,
                        centerY + host.dp(6) + labelOffset * (1.0f - p),
                        host.dp(17), foreground, p,
                        ripple ? 0.82f + 0.18f * p : 1.0f,
                        ripple ? 0.82f + 0.18f * p : 1.0f);
            } else {
                label(canvas, before[i], centerX, centerY + host.dp(6) - host.dp(4) * p,
                        host.dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                label(canvas, after[i], centerX, centerY + host.dp(6) + host.dp(4) * (1.0f - p),
                        host.dp(17), foreground, p, 1.0f, 1.0f);
            }
        }
        caption(canvas, shift ? "SHIFT STATE  /  HINT TO GLYPH"
                : "LAYER HANDOFF  /  KEY MAP", host.dp(8), host.dp(14), accent);
        caption(canvas, style.toUpperCase(), host.dp(8), height - host.dp(7), deck);
    }
}
