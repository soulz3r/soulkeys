package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.HorizontalScrollView;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

    final class SoulKeysControlDeckView extends View {
    private final SoulKeysSettingsActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private float phase;
        private boolean active = true;

        SoulKeysControlDeckView(SoulKeysSettingsActivity host) {
            super(host);
            this.host = host;
            setContentDescription("Animated phosphor signal trace and keyboard preview.");
        }

        void setActive(boolean enabled) {
            active = enabled;
            if (active) startAnimation();
            else stopAnimation();
        }

        private void startAnimation() {
            if (!active || animator != null || !isAttachedToWindow()) return;
            animator = ValueAnimator.ofFloat(0.0f, 1.0f);
            animator.setDuration(5200L);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(value -> {
                phase = (Float) value.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        private void stopAnimation() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            startAnimation();
        }

        @Override protected void onDetachedFromWindow() {
            stopAnimation();
            super.onDetachedFromWindow();
        }

        private int blend(int from, int to, float amount) {
            float p = Math.max(0.0f, Math.min(1.0f, amount));
            int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p);
            int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p);
            int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p);
            return Color.rgb(red, green, blue);
        }

        private void drawText(Canvas canvas, String value, float x, float baseline,
                float size, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(size);
            paint.setColor(color);
            paint.setAlpha(220);
            canvas.drawText(value, x, baseline, paint);
            paint.setAlpha(255);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = host.currentTheme();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int function = SoulKeysTheme.functionBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(0.6f));
            paint.setColor(SoulKeysTheme.hint(theme, host.mutedColor()));
            paint.setAlpha(28);
            for (int i = 1; i < 8; i++) {
                float x = width * i / 8.0f;
                canvas.drawLine(x, host.dp(20), x, height - host.dp(8), paint);
            }
            for (int i = 1; i < 4; i++) {
                float y = height * i / 4.0f;
                canvas.drawLine(host.dp(5), y, width - host.dp(5), y, paint);
            }

            Path waveform = new Path();
            float baseline = height * 0.34f;
            float amplitude = height * 0.095f;
            for (int step = 0; step <= 96; step++) {
                float x = width * step / 96.0f;
                float normalized = step / 96.0f;
                float oscillation = (float) Math.sin(
                        (normalized * 4.0f + phase * 2.0f) * Math.PI * 2.0f);
                float envelope = 0.42f + 0.58f
                        * (float) Math.pow(Math.sin(normalized * Math.PI), 2.0);
                float y = baseline + oscillation * amplitude * envelope;
                if (step == 0) waveform.moveTo(x, y);
                else waveform.lineTo(x, y);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(accent);
            paint.setAlpha(205);
            canvas.drawPath(waveform, paint);

            float scanX = phase * width;
            paint.setStrokeWidth(host.dp(1.0f));
            paint.setColor(accent);
            paint.setAlpha(90);
            canvas.drawLine(scanX, host.dp(10), scanX, height - host.dp(8), paint);

            float gap = host.dp(7);
            float keyHeight = height * 0.30f;
            float keyWidth = (width - gap * 6.0f) / 5.0f;
            float keyY = height * 0.70f;
            String[] labels = {"Esc", "A", "S", "D", "↵"};
            for (int i = 0; i < labels.length; i++) {
                float centerX = gap + keyWidth * 0.5f + i * (keyWidth + gap);
                float distance = Math.abs(phase * 4.0f - i);
                float pulse = (float) Math.exp(-distance * distance * 2.4f);
                float scale = 1.0f - 0.025f * pulse;
                int surface = i == 0 || i == 4 ? function : key;
                surface = blend(surface, SoulKeysTheme.pressedBackground(theme), pulse * 0.34f);
                canvas.save();
                canvas.translate(centerX, keyY);
                canvas.scale(scale, scale);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(surface);
                paint.setAlpha(255);
                canvas.drawRoundRect(-keyWidth * 0.5f, -keyHeight * 0.5f,
                        keyWidth * 0.5f, keyHeight * 0.5f,
                        host.dp(8), host.dp(8), paint);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                paint.setTextSize(host.dp(14));
                paint.setColor(foreground);
                canvas.drawText(labels[i], 0.0f, host.dp(5), paint);
                canvas.restore();
            }

            drawText(canvas, "SIGNAL TRACE  /  001", host.dp(9), host.dp(13), host.dp(8), accent);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(1));
            paint.setColor(accent);
            paint.setAlpha(100);
            canvas.drawRoundRect(host.dp(1), host.dp(1), width - host.dp(1), height - host.dp(1),
                    host.dp(11), host.dp(11), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }
    }
