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

    final class SoulKeysMotionDemoView extends View {
    private final SoulKeysSettingsActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private String kind = "soulkeys_press_animation";
        private String style = "spring";
        private float progress;

        SoulKeysMotionDemoView(SoulKeysSettingsActivity host) {
            super(host);
            this.host = host;
        }

        private long pressDownDuration(String selectedStyle) {
            if ("off".equals(selectedStyle)) return 0L;
            if ("spring".equals(selectedStyle)) return 245L;
            if ("impact".equals(selectedStyle)) return 68L;
            if ("soft".equals(selectedStyle)) return 112L;
            if ("bounce".equals(selectedStyle)) return 96L;
            if ("pulse".equals(selectedStyle)) return 235L;
            return 96L;
        }

        private long pressUpDuration(String selectedStyle) {
            if ("off".equals(selectedStyle)) return 0L;
            if ("spring".equals(selectedStyle)) return 215L;
            if ("impact".equals(selectedStyle)) return 150L;
            if ("soft".equals(selectedStyle)) return 150L;
            if ("bounce".equals(selectedStyle)) return 205L;
            if ("pulse".equals(selectedStyle)) return 185L;
            return 185L;
        }

        private long popupEntryDuration(String selectedStyle) {
            if ("bounce".equals(selectedStyle)) return 330L;
            if ("elastic".equals(selectedStyle)) return 300L;
            if ("soft".equals(selectedStyle)) return 145L;
            if ("fade".equals(selectedStyle)) return 155L;
            if ("slide".equals(selectedStyle)) return 175L;
            return 0L;
        }

        private long popupExitDuration(String selectedStyle) {
            if ("off".equals(selectedStyle)) return 0L;
            return "soft".equals(selectedStyle) ? 105L : 145L;
        }

        private long scaledMotionDuration(String nextKind, long duration) {
            if (host.settingsPreferences().getBoolean("soulkeys_reduce_motion", false)) return 1L;
            int globalSpeed = Math.max(50, Math.min(150,
                    host.settingsPreferences().getInt("soulkeys_motion_speed", 100)));
            String speedKey = "soulkeys_popup_speed";
            if ("soulkeys_shift_animation".equals(nextKind)) speedKey = "soulkeys_shift_speed";
            else if ("soulkeys_fn_animation".equals(nextKind)) speedKey = "soulkeys_fn_speed";
            else if ("soulkeys_press_animation".equals(nextKind)) speedKey = "soulkeys_press_speed";
            int localSpeed = Math.max(50, Math.min(150, host.settingsPreferences().getInt(speedKey, 100)));
            int speed = Math.max(25, Math.min(225, globalSpeed * localSpeed / 100));
            return Math.max(1L, duration * 100L / speed);
        }

        private long demoDuration(String nextKind, String selectedStyle) {
            if ("soulkeys_shift_animation".equals(nextKind)) {
                return "cascade".equals(selectedStyle) ? 410L
                        : ("flip".equals(selectedStyle) ? 270L : 330L);
            }
            if ("soulkeys_fn_animation".equals(nextKind)) {
                return "morph".equals(selectedStyle) ? 360L
                        : ("cascade".equals(selectedStyle) ? 420L
                                : ("flip".equals(selectedStyle) ? 270L : 300L));
            }
            if ("soulkeys_press_animation".equals(nextKind)) {
                return pressDownDuration(selectedStyle) + 180L
                        + pressUpDuration(selectedStyle);
            }
            if ("soulkeys_popup_animation".equals(nextKind)
                    || "soulkeys_preview_entry_animation".equals(nextKind)) {
                long entry = Math.max(60L, Math.min(400L,
                        host.settingsPreferences().getInt("soulkeys_preview_entry_duration",
                                (int) popupEntryDuration(selectedStyle))));
                String exitStyle = host.settingsPreferences().getString("soulkeys_preview_exit_animation", "fade");
                long exit = Math.max(60L, Math.min(400L,
                        host.settingsPreferences().getInt("soulkeys_preview_exit_duration",
                                (int) popupExitDuration(exitStyle))));
                return entry + 180L + exit;
            }
            return 760L;
        }

        void play(String nextKind, String nextStyle) {
            kind = nextKind;
            style = nextStyle == null ? "off" : nextStyle;
            stop();
            progress = 0.0f;
            invalidate();
            animator = ValueAnimator.ofFloat(0.0f, 1.0f);
            animator.setDuration(scaledMotionDuration(kind,
                    Math.max(1L, demoDuration(kind, style))));
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(value -> {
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

        private float clamp(float value) {
            return Math.max(0.0f, Math.min(1.0f, value));
        }

        private float ease(float value) {
            float p = clamp(value);
            return 1.0f - (1.0f - p) * (1.0f - p) * (1.0f - p);
        }

        private float decelerate(float value, float factor) {
            float p = clamp(value);
            return 1.0f - (float) Math.pow(1.0f - p, 2.0f * factor);
        }

        private float bounceOut(float value) {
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

        private float overshootOut(float value, float tension) {
            float p = clamp(value) - 1.0f;
            return p * p * ((tension + 1.0f) * p + tension) + 1.0f;
        }

        private float accelerateDecelerate(float value) {
            float p = clamp(value);
            return (float) (Math.cos((p + 1.0f) * Math.PI) * 0.5 + 0.5);
        }

        private int blend(int from, int to, float amount) {
            float p = clamp(amount);
            int red = Math.round(Color.red(from)
                    + (Color.red(to) - Color.red(from)) * p);
            int green = Math.round(Color.green(from)
                    + (Color.green(to) - Color.green(from)) * p);
            int blue = Math.round(Color.blue(from)
                    + (Color.blue(to) - Color.blue(from)) * p);
            return Color.rgb(red, green, blue);
        }

        private void rounded(Canvas canvas, float left, float top, float right,
                float bottom, int color, float radius) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setAlpha(255);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }

        private void label(Canvas canvas, String value, float x, float baseline,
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

        private void keycap(Canvas canvas, float centerX, float centerY,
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

        private void caption(Canvas canvas, String value, float x, float y, int color) {
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(host.dp(9));
            paint.setColor(color);
            paint.setAlpha(220);
            canvas.drawText(value, x, y, paint);
            paint.setAlpha(255);
        }

        private float localProgress(float centerX, float centerY, float width,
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

        private void drawTransition(Canvas canvas, String theme, float width, float height,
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

        private void drawPress(Canvas canvas, String theme, float width, float height) {
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int pressed = SoulKeysTheme.pressedBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);

            long downDuration = pressDownDuration(style);
            long holdDuration = 180L;
            long upDuration = pressUpDuration(style);
            long totalDuration = Math.max(1L, downDuration + holdDuration + upDuration);
            long elapsed = Math.round(progress * totalDuration);
            boolean releasing = elapsed >= downDuration + holdDuration;
            float press = 0.0f;

            if (elapsed < downDuration && downDuration > 0L) {
                float stage = clamp((float) elapsed / (float) downDuration);
                if ("spring".equals(style)) {
                    float eased = accelerateDecelerate(stage);
                    if (eased < 1.0f / 3.0f) {
                        press = eased * 3.0f;
                    } else if (eased < 2.0f / 3.0f) {
                        press = 1.0f - 0.09f * (eased - 1.0f / 3.0f) * 3.0f;
                    } else {
                        press = 0.91f + 0.09f * (eased - 2.0f / 3.0f) * 3.0f;
                    }
                } else if ("pulse".equals(style)) {
                    float eased = decelerate(stage, 1.9f);
                    press = eased < 0.5f ? eased * 2.0f
                            : 1.0f - 0.42f * (eased - 0.5f) * 2.0f;
                } else if ("impact".equals(style)) {
                    press = decelerate(stage, 2.8f);
                } else if ("bounce".equals(style)) {
                    press = bounceOut(stage);
                } else {
                    press = decelerate(stage, 1.9f);
                }
            } else if (elapsed < downDuration + holdDuration) {
                press = "pulse".equals(style) ? 0.58f : 1.0f;
            } else if (upDuration > 0L) {
                float stage = clamp((float) (elapsed - downDuration - holdDuration)
                        / (float) upDuration);
                if ("spring".equals(style)) {
                    float eased = accelerateDecelerate(stage);
                    if (eased < 0.5f) {
                        press = 0.08f * eased * 2.0f;
                    } else {
                        press = 0.08f * (1.0f - (eased - 0.5f) * 2.0f);
                    }
                } else if ("pulse".equals(style)) {
                    press = 0.58f * (1.0f - decelerate(stage, 2.1f));
                } else {
                    press = 1.0f - decelerate(stage, 2.1f);
                }
            }
            press = clamp(press);

            float centerX = width * 0.5f;
            float centerY = height * 0.62f;
            float keyWidth = Math.min(host.dp(104), width * 0.30f);
            float keyHeight = height * 0.37f;
            float scaleX = 1.0f;
            float scaleY = 1.0f;
            float rotation = 0.0f;
            float intensity = Math.max(50, Math.min(150,
                    host.settingsPreferences().getInt("soulkeys_press_intensity", 100))) / 100.0f;
            float strength = ("off".equals(style) ? 0.0f
                    : ("impact".equals(style) ? 0.075f
                    : ("bounce".equals(style) ? 0.085f
                    : ("glow".equals(style) ? 0.025f
                    : ("pulse".equals(style) ? 0.06f
                    : ("squish".equals(style) ? 0.09f
                    : ("tilt".equals(style) ? 0.035f
                    : ("soft".equals(style) ? 0.032f : 0.055f)))))))) * intensity;
            scaleX = 1.0f - press * strength;
            scaleY = scaleX;
            if ("squish".equals(style)) {
                scaleX = 1.0f + 0.025f * press * intensity;
                scaleY = 1.0f - 0.09f * press * intensity;
            } else if ("tilt".equals(style)) {
                scaleX = 1.0f - 0.02f * press * intensity;
                scaleY = scaleX;
                rotation = -1.35f * press * intensity;
            }
            keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                    blend(key, pressed, press), host.dp(12), scaleX, scaleY, rotation);

            if ("glow".equals(style) || "pulse".equals(style)
                    || "impact".equals(style)) {
                int rings = "glow".equals(style) ? 3 : 1;
                for (int i = 0; i < rings; i++) {
                    float spread = "glow".equals(style)
                            ? (0.8f + i * 1.7f) * intensity
                            : ("pulse".equals(style)
                                    ? (1.0f - press) * 2.5f * intensity : 0.0f);
                    float outset = host.dp(1.0f + spread);
                    float alphaFactor = "glow".equals(style)
                            ? (76.0f - i * 18.0f) / 255.0f
                            : ("impact".equals(style) ? 82.0f / 255.0f
                                    : 132.0f / 255.0f);
                    float stroke = "glow".equals(style) ? 1.5f - i * 0.3f
                            : ("impact".equals(style) ? 1.1f : 1.35f);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(host.dp(stroke));
                    paint.setColor(accent);
                    paint.setAlpha(Math.max(0, Math.min(255,
                            Math.round(255.0f * press * alphaFactor))));
                    canvas.drawRoundRect(centerX - keyWidth * 0.5f - outset,
                            centerY - keyHeight * 0.5f - outset,
                            centerX + keyWidth * 0.5f + outset,
                            centerY + keyHeight * 0.5f + outset,
                            host.dp(14) + outset, host.dp(14) + outset, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
            label(canvas, "S", centerX, centerY + host.dp(7), host.dp(27), foreground,
                    1.0f, 1.0f, 1.0f);
            caption(canvas, "KEY DOWN  /  KEY UP", host.dp(8), host.dp(14), accent);
            caption(canvas, style.toUpperCase(), host.dp(8), height - host.dp(7), deck);
        }

        private void drawPopup(Canvas canvas, String theme, float width, float height) {
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
            String exitStyle = host.settingsPreferences().getString("soulkeys_preview_exit_animation", "fade");
            long entryDuration = Math.max(60L, Math.min(400L,
                    host.settingsPreferences().getInt("soulkeys_preview_entry_duration",
                            (int) popupEntryDuration(style))));
            long holdDuration = 180L;
            long exitDuration = Math.max(60L, Math.min(400L,
                    host.settingsPreferences().getInt("soulkeys_preview_exit_duration",
                            (int) popupExitDuration(exitStyle))));
            long totalDuration = Math.max(1L, entryDuration + holdDuration + exitDuration);
            long elapsed = Math.round(progress * totalDuration);
            boolean exiting = elapsed >= entryDuration + holdDuration;
            float p = entryDuration == 0L ? 1.0f
                    : clamp(Math.min(elapsed, entryDuration) / (float) entryDuration);
            float exitProgress = exiting && exitDuration > 0L
                    ? clamp((float) (elapsed - entryDuration - holdDuration)
                            / (float) exitDuration)
                    : (exiting ? 1.0f : 0.0f);
            float exitEased = accelerateDecelerate(exitProgress);
            String activeStyle = exiting ? exitStyle : style;
            float scale = 1.0f;
            float alpha = 1.0f;
            float offsetX = 0.0f;
            float offsetY = 0.0f;

            if ("bounce".equals(activeStyle)) {
                if (exiting) {
                    scale = 1.0f - 0.22f * exitEased;
                    alpha = 1.0f - exitEased;
                } else {
                    float eased = bounceOut(p);
                    scale = 0.70f + 0.30f * eased;
                    alpha = 0.84f + 0.16f * eased;
                    offsetY = host.dp(7) * (1.0f - eased);
                }
            } else if ("elastic".equals(activeStyle)) {
                if (exiting) {
                    scale = 1.0f - 0.22f * exitEased;
                    alpha = 1.0f - exitEased;
                } else {
                    float eased = overshootOut(p, 1.65f);
                    scale = 0.58f + 0.42f * eased;
                    alpha = 0.78f + 0.22f * eased;
                    offsetY = host.dp(5) * (1.0f - eased);
                }
            } else if ("soft".equals(activeStyle)) {
                if (exiting) {
                    scale = 1.0f - 0.04f * exitEased;
                    alpha = 1.0f - exitEased;
                } else {
                    float eased = decelerate(p, 1.8f);
                    scale = 0.96f + 0.04f * eased;
                    alpha = 0.90f + 0.10f * eased;
                    offsetY = host.dp(2) * (1.0f - eased);
                }
            } else if ("fade".equals(activeStyle)) {
                alpha = exiting ? 1.0f - exitEased : decelerate(p, 1.8f);
            } else if ("slide".equals(activeStyle)) {
                if (exiting) {
                    alpha = 1.0f - exitEased;
                    offsetY = host.dp(12) * exitEased;
                } else {
                    alpha = 1.0f;
                    offsetY = host.dp(14) * (1.0f - decelerate(p, 1.8f));
                }
            } else if ("off".equals(activeStyle) && exiting) {
                alpha = 0.0f;
            }

            float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                    host.settingsPreferences().getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
            float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                    host.settingsPreferences().getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
            String direction = host.settingsPreferences().getString(exiting
                    ? "soulkeys_preview_exit_direction"
                    : "soulkeys_preview_entry_direction", exiting ? "down" : "up");
            float directionalDistance = host.dp(14) * movementIntensity;
            float directionalProgress = exiting ? exitProgress : (1.0f - p);
            if ("up".equals(direction)) offsetY += (exiting ? -1.0f : 1.0f)
                    * directionalDistance * directionalProgress;
            else if ("down".equals(direction)) offsetY += (exiting ? 1.0f : -1.0f)
                    * directionalDistance * directionalProgress;
            else if ("left".equals(direction)) offsetX += (exiting ? -1.0f : 1.0f)
                    * directionalDistance * directionalProgress;
            else if ("right".equals(direction)) offsetX += (exiting ? 1.0f : -1.0f)
                    * directionalDistance * directionalProgress;
            scale = 1.0f + (scale - 1.0f) * scaleIntensity;

            float centerX = width * 0.5f;
            float popupWidth = Math.min(host.dp(66), width * 0.25f);
            float popupHeight = host.dp(48);
            float top = host.dp(22) + offsetY;
            canvas.save();
            canvas.translate(centerX + offsetX, top + popupHeight * 0.5f);
            canvas.scale(scale, scale);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
            canvas.drawRoundRect(-popupWidth * 0.5f, -popupHeight * 0.5f,
                    popupWidth * 0.5f, popupHeight * 0.5f,
                    host.dp(11), host.dp(11), paint);
            paint.setAlpha(255);
            label(canvas, "A", 0.0f, host.dp(8), host.dp(27), deck, alpha, 1.0f, 1.0f);
            canvas.restore();

            float keyWidth = Math.min(host.dp(98), width * 0.28f);
            float keyHeight = height * 0.32f;
            float centerY = height * 0.73f;
            keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                    key, host.dp(11), 1.0f, 1.0f, 0.0f);
            label(canvas, "a", centerX, centerY + host.dp(6), host.dp(21),
                    foreground, 1.0f, 1.0f, 1.0f);
            caption(canvas, exiting ? "CHARACTER PREVIEW  /  EXIT"
                    : "CHARACTER PREVIEW  /  ENTRY", host.dp(8), host.dp(14), accent);
            caption(canvas, activeStyle.toUpperCase(), host.dp(8), height - host.dp(7), deck);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = host.currentTheme();
            float width = getWidth();
            float height = getHeight();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(0.6f));
            paint.setColor(SoulKeysTheme.hint(theme, host.mutedColor()));
            paint.setAlpha(22);
            for (int i = 1; i < 5; i++) {
                float x = width * i / 5.0f;
                canvas.drawLine(x, host.dp(22), x, height - host.dp(17), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);

            boolean popup = "soulkeys_popup_animation".equals(kind)
                    || "soulkeys_preview_entry_animation".equals(kind);
            boolean fn = "soulkeys_fn_animation".equals(kind);
            boolean shift = "soulkeys_shift_animation".equals(kind);
            boolean press = "soulkeys_press_animation".equals(kind);
            if (popup) {
                drawPopup(canvas, theme, width, height);
            } else if (press) {
                drawPress(canvas, theme, width, height);
            } else {
                drawTransition(canvas, theme, width, height, fn, shift);
            }
        }
    }
