package org.pocketworkstation.pckeyboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Shared drawing primitives and frame state for motion preview renderers. */
abstract class SoulKeysMotionDrawingBase {
    protected final SoulKeysSettingsActivity host;
    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected String style = "spring";
    protected float progress;

    SoulKeysMotionDrawingBase(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    protected final void setFrame(String style, float progress) {
        this.style = style;
        this.progress = progress;
    }

    protected float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    protected float ease(float value) {
        float p = clamp(value);
        return p * p * (3.0f - 2.0f * p);
    }

    protected float decelerate(float value, float factor) {
        return (float) (1.0 - Math.pow(1.0 - clamp(value), 2.0 * factor));
    }

    protected float bounceOut(float value) {
        float p = clamp(value);
        if (p < 0.3535f) return 7.5625f * p * p;
        if (p < 0.7408f) {
            p -= 0.54719f;
            return 7.5625f * p * p + 0.75f;
        }
        if (p < 0.9644f) {
            p -= 0.8526f;
            return 7.5625f * p * p + 0.9375f;
        }
        p -= 0.984375f;
        return 7.5625f * p * p + 0.984375f;
    }

    protected float overshootOut(float value, float tension) {
        float p = clamp(value) - 1.0f;
        return p * p * ((tension + 1.0f) * p + tension) + 1.0f;
    }

    protected float accelerateDecelerate(float value) {
        float p = clamp(value);
        return (float) (Math.cos((p + 1.0f) * Math.PI) * 0.5 + 0.5);
    }

    protected int blend(int from, int to, float amount) {
        float p = clamp(amount);
        return Color.argb(
                Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * p),
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p));
    }

    protected void rounded(Canvas canvas, float left, float top, float right,
            float bottom, float radius, int color) {
        paint.setColor(color);
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
    }

    protected void label(Canvas canvas, String value, float x, float baseline,
            float size, int color, float alpha, float scaleX, float scaleY) {
        if (value == null) return;
        paint.setColor(color);
        paint.setAlpha(Math.round(255.0f * clamp(alpha)));
        paint.setTextSize(size);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextScaleX(scaleX);
        canvas.save();
        canvas.scale(1.0f, scaleY, x, baseline);
        canvas.drawText(value, x, baseline, paint);
        canvas.restore();
        paint.setAlpha(255);
        paint.setTextScaleX(1.0f);
    }

    protected void keycap(Canvas canvas, float centerX, float centerY,
            float width, float height, int color, float radius, float scaleX,
            float scaleY, float rotation) {
        canvas.save();
        canvas.rotate(rotation, centerX, centerY);
        canvas.scale(scaleX, scaleY, centerX, centerY);
        rounded(canvas, centerX - width * 0.5f, centerY - height * 0.5f,
                centerX + width * 0.5f, centerY + height * 0.5f, radius, color);
        canvas.restore();
    }

    protected void caption(Canvas canvas, String value, float x, float y, int color) {
        paint.setColor(color);
        paint.setAlpha(160);
        paint.setTextSize(host.dp(8));
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(value, x, y, paint);
        paint.setAlpha(255);
    }

    protected float localProgress(float centerX, float centerY, float width,
            float height, boolean cascade) {
        float center = (centerX / width + centerY / height) * 0.5f;
        float delay = cascade ? center * 0.42f : 0.0f;
        return clamp((progress - delay) / (1.0f - delay));
    }
}
