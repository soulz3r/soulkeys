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

    final class SoulKeysGuideMotionDemoView extends View {
    private final SoulKeysSettingsActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String shortcut;
        private final String command;
        private final String editorMode;
        private final SoulKeysGuidePreview.Example example;
        private final ArrayList<String[]> keyStrokes;
        private ValueAnimator animator;
        private float progress;
        private boolean autoPlayStarted;

        SoulKeysGuideMotionDemoView(SoulKeysSettingsActivity host, String shortcut,
                String command, SoulKeysGuidePreview.Example example, String editorMode) {
            super(host);
            this.host = host;
            this.shortcut = shortcut == null ? "" : shortcut;
            this.command = command == null ? "editor command" : command;
            this.example = example;
            this.editorMode = "EMACS".equals(editorMode) ? "EMACS" : "READLINE";
            this.keyStrokes = host.guideShortcutSteps(this.shortcut);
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

        private float clamp(float value) {
            return Math.max(0.0f, Math.min(1.0f, value));
        }

        private void drawGuideModeLine(Canvas canvas, float top, float bottom,
                int panel, int foreground, int muted, int accent, float progress) {
            float left = host.dp(10);
            float right = getWidth() - host.dp(10);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(panel);
            canvas.drawRoundRect(left, top, right, bottom, host.dp(5), host.dp(5), paint);

            float centerY = (top + bottom) * 0.5f;
            float badgeLeft = left + host.dp(5);
            float badgeRight = badgeLeft + ("READLINE".equals(editorMode) ? host.dp(27) : host.dp(43));
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.CENTER);
            if ("READLINE".equals(editorMode)) {
                paint.setTextSize(host.dp(12));
                paint.setColor(accent);
                canvas.drawText(">_", (badgeLeft + badgeRight) * 0.5f,
                        centerY + host.dp(4), paint);
            } else {
                paint.setColor(SoulKeysTheme.functionBackground(host.currentTheme()));
                canvas.drawRoundRect(badgeLeft, top + host.dp(3), badgeRight,
                        bottom - host.dp(3), host.dp(3), host.dp(3), paint);
                paint.setTextSize(host.dp(7));
                paint.setColor(accent);
                canvas.drawText(editorMode, (badgeLeft + badgeRight) * 0.5f,
                        centerY + host.dp(2.5f), paint);
            }

            float dividerX = badgeRight + host.dp(6);
            paint.setColor(muted);
            paint.setAlpha(90);
            paint.setStrokeWidth(host.dp(0.7f));
            canvas.drawLine(dividerX, top + host.dp(4), dividerX, bottom - host.dp(4), paint);
            paint.setAlpha(255);

            String state = progress < 0.04f ? "READY"
                    : (progress < 0.64f ? "KEYS"
                            : (progress < 0.84f ? "RUNNING" : "APPLIED"));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(host.dp(8));
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            float stateX = dividerX + host.dp(7);
            float stateWidth = paint.measureText(state);
            paint.setColor(Color.argb(48, Color.red(accent),
                    Color.green(accent), Color.blue(accent)));
            canvas.drawRoundRect(stateX - host.dp(3), centerY - host.dp(7),
                    stateX + stateWidth + host.dp(3), centerY + host.dp(7),
                    host.dp(3), host.dp(3), paint);
            paint.setColor(foreground);
            canvas.drawText(state, stateX, centerY + host.dp(2.5f), paint);

            int totalTokens = 0;
            for (String[] stroke : keyStrokes) totalTokens += stroke.length;
            int activeStep = SoulKeysGuidePreview.activeStepNumber(totalTokens, progress);
            String step = activeStep == 0 ? "READY"
                    : "STEP " + activeStep + "/" + totalTokens;
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(host.dp(7));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(accent);
            canvas.drawText(step, (left + right) * 0.5f, centerY + host.dp(2.5f), paint);

            String detail = progress < 0.04f ? "WAITING"
                    : (progress < 0.64f ? "INPUT"
                            : (progress < 0.84f ? command.replace('-', ' ').toUpperCase()
                                    : "DONE"));
            paint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            paint.setTextSize(host.dp(7));
            paint.setTextAlign(Paint.Align.RIGHT);
            paint.setColor(muted);
            float available = Math.max(0, right - host.dp(7) - stateX - stateWidth - host.dp(12));
            while (detail.length() > 1 && paint.measureText(detail) > available) {
                detail = detail.substring(0, detail.length() - 1);
            }
            canvas.drawText(detail, right - host.dp(7), centerY + host.dp(2.5f), paint);
        }

        private void drawGuideKeySequence(Canvas canvas, float labelY,
                float keyTop, float keyBottom, int foreground, int muted, int accent,
                float progress) {
            ArrayList<String> labels = new ArrayList<String>();
            ArrayList<Integer> strokeIds = new ArrayList<Integer>();
            ArrayList<Boolean> modifiers = new ArrayList<Boolean>();
            for (int stroke = 0; stroke < keyStrokes.size(); stroke++) {
                String[] keys = keyStrokes.get(stroke);
                for (int key = 0; key < keys.length; key++) {
                    labels.add(keys[key]);
                    strokeIds.add(stroke);
                    modifiers.add(key < keys.length - 1);
                }
            }
            if (labels.isEmpty()) {
                drawCaption(canvas, "NO KEY SEQUENCE", host.dp(14), labelY, muted);
                return;
            }

            int activeToken = -1;
            int activeStroke = -1;
            float tokenProgress = 0.0f;
            if (progress >= 0.04f && progress < 0.64f) {
                float position = clamp((progress - 0.04f) / 0.60f) * labels.size();
                activeToken = Math.min(labels.size() - 1, (int) position);
                tokenProgress = position - activeToken;
                activeStroke = strokeIds.get(activeToken);
            }

            String action = "PRESS IN ORDER";
            if (activeToken >= 0) action = "TAP " + labels.get(activeToken);
            else if (progress >= 0.64f) action = "KEYS RELEASED";
            else if (progress > 0.0f) action = "GET READY";
            drawCaption(canvas, action, host.dp(14), labelY,
                    activeToken >= 0 ? accent : muted);

            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(host.dp(7));
            float[] widths = new float[labels.size()];
            float contentWidth = 0.0f;
            for (int i = 0; i < labels.size(); i++) {
                widths[i] = Math.max(host.dp(19), Math.min(host.dp(43),
                        paint.measureText(labels.get(i)) + host.dp(9)));
                contentWidth += widths[i];
                if (i + 1 < labels.size()) {
                    contentWidth += strokeIds.get(i).equals(strokeIds.get(i + 1))
                            ? host.dp(13) : host.dp(18);
                }
            }
            float right = getWidth() - host.dp(14);
            float available = Math.max(host.dp(36), getWidth() * 0.53f);
            float scale = Math.min(1.0f, available / Math.max(1.0f, contentWidth));
            float x = right - contentWidth * scale;
            float centerY = (keyTop + keyBottom) * 0.5f;
            for (int i = 0; i < labels.size(); i++) {
                float capWidth = widths[i] * scale;
                boolean isCurrent = i == activeToken && tokenProgress < 0.78f;
                boolean isLatched = modifiers.get(i) && activeStroke >= 0
                        && strokeIds.get(i) == activeStroke
                        && (i < activeToken || (i == activeToken && !isCurrent));
                int fill = isCurrent ? accent
                        : (isLatched ? SoulKeysTheme.pressedBackground(host.currentTheme())
                                : SoulKeysTheme.functionBackground(host.currentTheme()));
                int labelColor = isCurrent
                        ? SoulKeysTheme.background(host.currentTheme()) : foreground;

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fill);
                if (isCurrent) {
                    paint.setShadowLayer(host.dp(2), 0, host.dp(1), Color.argb(90,
                            Color.red(accent), Color.green(accent), Color.blue(accent)));
                } else {
                    paint.clearShadowLayer();
                }
                RectF cap = new RectF(x, keyTop, x + capWidth, keyBottom);
                canvas.drawRoundRect(cap, host.dp(3), host.dp(3), paint);
                paint.clearShadowLayer();
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(host.dp(0.7f));
                paint.setColor(isCurrent || isLatched ? accent : muted);
                paint.setAlpha(isCurrent || isLatched ? 220 : 90);
                canvas.drawRoundRect(cap, host.dp(3), host.dp(3), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(255);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(Math.max(host.dp(5), host.dp(7) * scale));
                paint.setColor(labelColor);
                float baseline = centerY - (paint.ascent() + paint.descent()) * 0.5f;
                canvas.drawText(labels.get(i), x + capWidth * 0.5f, baseline, paint);
                x += capWidth;

                if (i + 1 < labels.size()) {
                    boolean sameStroke = strokeIds.get(i).equals(strokeIds.get(i + 1));
                    float separatorWidth = (sameStroke ? host.dp(13) : host.dp(18)) * scale;
                    paint.setTextSize(host.dp(8) * scale);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setColor(muted);
                    canvas.drawText("→", x + separatorWidth * 0.5f,
                            centerY - (paint.ascent() + paint.descent()) * 0.5f, paint);
                    x += separatorWidth;
                }
            }
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }

        private void drawCaption(Canvas canvas, String value, float x, float y, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(host.dp(8));
            paint.setColor(color);
            paint.setAlpha(225);
            canvas.drawText(value, x, y, paint);
            paint.setAlpha(255);
        }

        private void drawCursor(Canvas canvas, float x, float baseline,
                float cursorWidth, int accent, float alpha) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
            float width = Math.max(host.dp(6), cursorWidth);
            canvas.drawRoundRect(x, baseline - host.dp(11), x + width,
                    baseline + host.dp(3), host.dp(1), host.dp(1), paint);
            paint.setAlpha(255);
        }

        private void drawEditorState(Canvas canvas, String source, float top,
                int foreground, int accent, float alpha) {
            if (source == null || alpha <= 0.01f) return;

            StringBuilder visible = new StringBuilder();
            int selectionStart = -1;
            int selectionEnd = -1;
            int cursor = -1;
            for (int i = 0; i < source.length(); i++) {
                char value = source.charAt(i);
                if (value == '[') {
                    selectionStart = visible.length();
                } else if (value == ']') {
                    selectionEnd = visible.length();
                } else if (value == '▏') {
                    cursor = visible.length();
                } else {
                    visible.append(value);
                }
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(host.dp(10));
            float left = host.dp(15);
            float right = getWidth() - host.dp(15);
            float x = left;
            float baseline = top;
            float lineHeight = host.dp(15);
            for (int index = 0; index < visible.length();) {
                int codePoint = visible.codePointAt(index);
                int count = Character.charCount(codePoint);
                String glyph = visible.substring(index, index + count);
                if (codePoint == '\n') {
                    if (index == cursor) drawCursor(canvas, x, baseline, host.dp(7), accent, alpha);
                    x = left;
                    baseline += lineHeight;
                    index += count;
                    if (baseline > getHeight() - host.dp(48)) break;
                    continue;
                }
                float glyphWidth = paint.measureText(glyph);
                if (x + glyphWidth > right && x > left) {
                    x = left;
                    baseline += lineHeight;
                    if (baseline > getHeight() - host.dp(48)) break;
                }
                if (index == cursor) {
                    drawCursor(canvas, x, baseline, glyphWidth, accent, alpha);
                }
                if (index >= selectionStart && index < selectionEnd && index != cursor) {
                    paint.setColor(accent);
                    paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 76.0f))));
                    canvas.drawRoundRect(x - host.dp(1), baseline - host.dp(11),
                            x + glyphWidth + host.dp(1), baseline + host.dp(3),
                            host.dp(2), host.dp(2), paint);
                }
                paint.setColor(index == cursor
                        ? SoulKeysTheme.background(host.currentTheme())
                        : (index >= selectionStart && index < selectionEnd
                                ? accent : foreground));
                paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
                canvas.drawText(glyph, x, baseline, paint);
                x += glyphWidth;
                index += count;
            }
            if (cursor == visible.length()) {
                drawCursor(canvas, x, baseline, host.dp(7), accent, alpha);
            }
            paint.setAlpha(255);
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
            String theme = host.currentTheme();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int panel = SoulKeysTheme.background(theme);
            int foreground = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
            int muted = SoulKeysTheme.hint(theme, host.mutedColor());
            int accent = SoulKeysTheme.accent(theme);
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(0.6f));
            paint.setColor(muted);
            paint.setAlpha(24);
            for (int i = 1; i < 5; i++) {
                float x = width * i / 5.0f;
                canvas.drawLine(x, host.dp(19), x, height - host.dp(12), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);

            drawCaption(canvas, "KEY PRESSES  /  LIVE EDITOR PREVIEW",
                    host.dp(9), host.dp(12), accent);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(host.dp(9));
            float badgeWidth = Math.min(width * 0.56f,
                    paint.measureText(shortcut) + host.dp(16));
            float badgeLeft = width - badgeWidth - host.dp(8);
            paint.setColor(SoulKeysTheme.functionBackground(theme));
            canvas.drawRoundRect(badgeLeft, host.dp(17), badgeLeft + badgeWidth, host.dp(35),
                    host.dp(6), host.dp(6), paint);
            paint.setColor(accent);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(shortcut, badgeLeft + badgeWidth * 0.5f, host.dp(29), paint);

            float panelTop = host.dp(41);
            float panelBottom = height - host.dp(14);
            paint.setColor(panel);
            canvas.drawRoundRect(host.dp(7), panelTop, width - host.dp(7), panelBottom,
                    host.dp(9), host.dp(9), paint);

            float p = clamp(progress);
            float blend = clamp((p - 0.64f) / 0.20f);
            float beforeAlpha = 1.0f - blend;
            float afterAlpha = blend;
            String state = p < 0.64f ? "BEFORE"
                    : (p < 0.84f ? "APPLYING COMMAND" : "AFTER");
            drawCaption(canvas, state + "  /  " + command.replace('-', ' ').toUpperCase(),
                    host.dp(14), host.dp(54), p < 0.84f ? accent : foreground);
            drawGuideKeySequence(canvas, host.dp(67), host.dp(58), host.dp(76),
                    foreground, muted, accent, p);
            drawEditorState(canvas, example.before, host.dp(88),
                    foreground, accent, beforeAlpha);
            drawEditorState(canvas, example.after, host.dp(88),
                    foreground, accent, afterAlpha);
            drawGuideModeLine(canvas, height - host.dp(42), height - host.dp(14),
                    deck, foreground, muted, accent, p);

            float trackLeft = host.dp(9);
            float trackRight = width - host.dp(9);
            float trackY = height - host.dp(6);
            paint.setColor(muted);
            paint.setAlpha(70);
            canvas.drawRoundRect(trackLeft, trackY, trackRight, trackY + host.dp(2),
                    host.dp(1), host.dp(1), paint);
            paint.setColor(accent);
            paint.setAlpha(230);
            canvas.drawRoundRect(trackLeft, trackY,
                    trackLeft + (trackRight - trackLeft) * p, trackY + host.dp(2),
                    host.dp(1), host.dp(1), paint);
            paint.setAlpha(255);
        }
    }
