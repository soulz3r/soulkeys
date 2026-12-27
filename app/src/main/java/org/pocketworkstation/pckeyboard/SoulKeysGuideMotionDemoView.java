package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Owns the guide preview animation lifecycle and viewport visibility. */
final class SoulKeysGuideMotionDemoView extends View {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysGuideMotionDemoRenderer renderer;
    private ValueAnimator animator;
    private float progress;
    private boolean autoPlayStarted;

    SoulKeysGuideMotionDemoView(SoulKeysSettingsActivity host, String shortcut,
            String command, SoulKeysGuidePreview.Example example, String editorMode) {
        super(host);
        this.host = host;
        this.renderer = new SoulKeysGuideMotionDemoRenderer(
                host, shortcut, command, example, editorMode);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    void play() {
        stop();
        progress = 0.0f;
        if (host.settingsPreferences().getBoolean("soulkeys_reduce_motion", false)) {
            progress = 1.0f;
            invalidate();
            return;
        }
        int speed = Math.max(50, Math.min(150,
                host.settingsPreferences().getInt("soulkeys_motion_speed", 100)));
        animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration(Math.max(1L, 2200L * 100L / speed));
        animator.setInterpolator(new LinearInterpolator());
        animator.setRepeatCount(0);
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                if (animator == animation) {
                    animator = null;
                    progress = 0.0f;
                    invalidate();
                }
            }
        });
        animator.addUpdateListener(value -> {
            android.graphics.Rect visible = new android.graphics.Rect();
            if (!isShown() || !getGlobalVisibleRect(visible)) {
                progress = 0.0f;
                stop();
                invalidate();
                return;
            }
            progress = (Float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!autoPlayStarted && animator == null
                && !host.settingsPreferences().getBoolean("soulkeys_reduce_motion", false) && isShown()) {
            android.graphics.Rect visible = new android.graphics.Rect();
            if (getGlobalVisibleRect(visible)) {
                autoPlayStarted = true;
                play();
            }
        }
        renderer.draw(canvas, getWidth(), getHeight(), progress);
    }
}
