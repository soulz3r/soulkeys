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
        return 1.0f - (1.0f - p) * (1.0f - p) * (1.0f - p);
    }

    protected float decelerate(float value, float factor) {
        float p = clamp(value);
        return 1.0f - (float) Math.pow(1.0f - p, 2.0f * factor);
    }

    protected float bounceOut(float value) {
        float p = clamp(value) * 1.1226f;
        if (p < 0.3535f) {
            return 8.0f * p * p;
        } else if (p < 0.7408f) {
            p -= 0.54719f;
            return 8.0f * p * p + 0.7f;
        } else if (p < 0.9644f) {
            p -= 0.8526f;
            return 8.0f * p * p + 0.9f;
        }
        p -= 1.0435f;
        return 8.0f * p * p + 0.95f;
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
        int red = Math.round(Color.red(from)
                + (Color.red(to) - Color.red(from)) * p);
        int green = Math.round(Color.green(from)
                + (Color.green(to) - Color.green(from)) * p);
        int blue = Math.round(Color.blue(from)
                + (Color.blue(to) - Color.blue(from)) * p);
        return Color.rgb(red, green, blue);
    }

    protected void rounded(Canvas canvas, float left, float top, float right,
            float bottom, int color, float radius) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setAlpha(255);
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
    }

    protected void label(Canvas canvas, String value, float x, float baseline,
            float size, int color, float alpha, float scaleX, float scaleY) {
        if (value == null) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
        canvas.save();
        canvas.translate(x, baseline);
        canvas.scale(Math.max(0.04f, scaleX), Math.max(0.04f, scaleY));
        canvas.drawText(value, 0.0f, 0.0f, paint);
        canvas.restore();
        paint.setAlpha(255);
    }

    protected void keycap(Canvas canvas, float centerX, float centerY,
            float width, float height, int color, float radius,
            float scaleX, float scaleY, float rotation) {
        canvas.save();
        canvas.translate(centerX, centerY);
        canvas.rotate(rotation);
        canvas.scale(scaleX, scaleY);
        rounded(canvas, -width * 0.5f, -height * 0.5f,
                width * 0.5f, height * 0.5f, color, radius);
        canvas.restore();
    }

    protected void caption(Canvas canvas, String value, float x, float y, int color) {
        paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(host.dp(9));
        paint.setColor(color);
        paint.setAlpha(220);
        canvas.drawText(value, x, y, paint);
        paint.setAlpha(255);
    }

    protected long pressDownDuration(String selectedStyle) {
        if ("off".equals(selectedStyle)) return 0L;
        if ("spring".equals(selectedStyle)) return 245L;
        if ("impact".equals(selectedStyle)) return 68L;
        if ("soft".equals(selectedStyle)) return 112L;
        if ("bounce".equals(selectedStyle)) return 96L;
        if ("pulse".equals(selectedStyle)) return 235L;
        return 96L;
    }

    protected long pressUpDuration(String selectedStyle) {
        if ("off".equals(selectedStyle)) return 0L;
        if ("spring".equals(selectedStyle)) return 215L;
        if ("impact".equals(selectedStyle)) return 150L;
        if ("soft".equals(selectedStyle)) return 150L;
        if ("bounce".equals(selectedStyle)) return 205L;
        if ("pulse".equals(selectedStyle)) return 185L;
        return 185L;
    }

    protected long popupEntryDuration(String selectedStyle) {
        if ("bounce".equals(selectedStyle)) return 330L;
        if ("elastic".equals(selectedStyle)) return 300L;
        if ("soft".equals(selectedStyle)) return 145L;
        if ("fade".equals(selectedStyle)) return 155L;
        if ("slide".equals(selectedStyle)) return 175L;
        return 0L;
    }

    protected long popupExitDuration(String selectedStyle) {
        if ("off".equals(selectedStyle)) return 0L;
        return "soft".equals(selectedStyle) ? 105L : 145L;
    }

    protected float localProgress(float centerX, float centerY, float width,
            float height, float center, boolean fn, boolean cascade,
            boolean ripple, boolean fnMorph) {
        float x = centerX / Math.max(1.0f, width);
        float y = centerY / Math.max(1.0f, height);
        float delay = 0.0f;
        if (cascade) {
            delay = (fn ? 0.28f : 0.24f) * (0.7f * x + 0.3f * y);
        } else if (ripple) {
            float dx = x - 0.5f;
            float dy = y - 0.5f;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            delay = (fn ? 0.30f : 0.25f)
                    * Math.min(1.0f, distance / 0.7072f);
        } else if (fnMorph) {
            delay = 0.08f * x;
        }
        return clamp((center - delay) / (1.0f - delay));
    }
}
