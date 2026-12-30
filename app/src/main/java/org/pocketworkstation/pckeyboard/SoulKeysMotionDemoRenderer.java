package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Selects the focused renderer for each motion preview family. */
final class SoulKeysMotionDemoRenderer {
    private final SoulKeysSettingsActivity host;
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SoulKeysMotionTransitionRenderer transitions;
    private final SoulKeysMotionInteractionRenderer interactions;

    SoulKeysMotionDemoRenderer(SoulKeysSettingsActivity host) {
        this.host = host;
        this.transitions = new SoulKeysMotionTransitionRenderer(host);
        this.interactions = new SoulKeysMotionInteractionRenderer(host);
    }

    void draw(Canvas canvas, String theme, float width, float height,
            String kind, String style, float progress,
            SoulKeysKeyStyleOverrides.Style keyStyle, String keyClass, String keyLabel) {
        int deck = SoulKeysTheme.keyboardBackground(theme);
        canvas.drawColor(deck);
        backgroundPaint.setStyle(Paint.Style.STROKE);
        backgroundPaint.setStrokeWidth(host.dp(0.6f));
        backgroundPaint.setColor(SoulKeysTheme.hint(theme, host.mutedColor()));
        backgroundPaint.setAlpha(22);
        for (int i = 1; i < 5; i++) {
            float x = width * i / 5.0f;
            canvas.drawLine(x, host.dp(22), x, height - host.dp(17), backgroundPaint);
        }
        boolean popup = "soulkeys_popup_animation".equals(kind)
                || "soulkeys_preview_entry_animation".equals(kind);
        boolean fn = "soulkeys_fn_animation".equals(kind);
        boolean shift = "soulkeys_shift_animation".equals(kind);
        boolean press = "soulkeys_press_animation".equals(kind);
        if (popup) interactions.drawPopup(canvas, theme, width, height, style, progress);
        else if (press) interactions.drawPress(canvas, theme, width, height,
                style, progress, keyStyle, keyClass, keyLabel);
        else transitions.draw(canvas, theme, width, height, fn, shift, style, progress);
    }
}
