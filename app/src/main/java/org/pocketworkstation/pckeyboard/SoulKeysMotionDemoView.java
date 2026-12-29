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
        private final SoulKeysMotionDemoRenderer renderer;
        private final Paint failurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private RuntimeException renderFailure;
        private String kind = "soulkeys_press_animation";
        private String style = "spring";
        private float progress;
        private String keyStyleClass;
        private String keyStyleLabel;
        private int keyStyleSpeed = -1;
        private SoulKeysKeyStyleOverrides.Style resolvedKeyStyle;

        SoulKeysMotionDemoView(SoulKeysSettingsActivity host) {
            super(host);
            this.host = host;
            this.renderer = new SoulKeysMotionDemoRenderer(host);
            setContentDescription("Live keypress preview. Tap to replay the current keypress effect.");
            setClickable(true);
            setOnClickListener(view -> {
                if (keyStyleClass != null) playKeyStyle(keyStyleClass, keyStyleLabel);
                else play(kind, style);
            });
        }

        void playKeyStyle(String keyClass, String keyLabel) {
            keyStyleClass = keyClass;
            keyStyleLabel = keyLabel;
            host.motionDemoKind = "soulkeys_press_animation";
            play("soulkeys_press_animation", null);
        }

        private long pressDownDuration(String selectedStyle) {
            return SoulKeysInteractionMotion.pressDurationMillis(selectedStyle, true);
        }

        private long pressUpDuration(String selectedStyle) {
            return SoulKeysInteractionMotion.pressDurationMillis(selectedStyle, false);
        }

        private long popupEntryDuration(String selectedStyle) {
            return SoulKeysInteractionMotion.popupEntryDurationMillis(selectedStyle);
        }

        private long popupExitDuration(String selectedStyle) {
            return SoulKeysInteractionMotion.popupExitDurationMillis(selectedStyle);
        }

        private long scaledMotionDuration(String nextKind, long duration) {
            if (SoulKeysPreferences.getBoolean(host.settingsPreferences(), "soulkeys_reduce_motion", false)) return 1L;
            int globalSpeed = Math.max(50, Math.min(150,
                    SoulKeysPreferences.getInt(host.settingsPreferences(), "soulkeys_motion_speed", 100)));
            String speedKey = "soulkeys_popup_speed";
            if ("soulkeys_shift_animation".equals(nextKind)) speedKey = "soulkeys_shift_speed";
            else if ("soulkeys_fn_animation".equals(nextKind)) speedKey = "soulkeys_fn_speed";
            else if ("soulkeys_press_animation".equals(nextKind)) speedKey = "soulkeys_press_speed";
            int localSpeed = "soulkeys_press_animation".equals(nextKind)
                    && keyStyleClass != null && keyStyleSpeed > 0
                    ? Math.max(50, Math.min(200, keyStyleSpeed))
                    : Math.max(50, Math.min(150,
                            SoulKeysPreferences.getInt(host.settingsPreferences(), speedKey, 100)));
            int speed = Math.max(25, Math.min(300, globalSpeed * localSpeed / 100));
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
                        SoulKeysPreviewSettings.integer(host.settingsPreferences(), "soulkeys_preview_entry_duration")));
                String exitStyle = SoulKeysPreviewSettings.string(
                        host.settingsPreferences(), "soulkeys_preview_exit_animation");
                long exit = Math.max(60L, Math.min(400L,
                        SoulKeysPreviewSettings.integer(host.settingsPreferences(), "soulkeys_preview_exit_duration")));
                return entry + 180L + exit;
            }
            return 760L;
        }

        void play(String nextKind, String nextStyle) {
            renderFailure = null;
            setContentDescription("Live keypress preview. Tap to replay the current keypress effect.");
            kind = nextKind;
            if (!"soulkeys_press_animation".equals(nextKind)) {
                keyStyleClass = null;
                keyStyleLabel = null;
                keyStyleSpeed = -1;
                resolvedKeyStyle = null;
            } else {
                if (keyStyleClass == null) {
                    keyStyleClass = "letter";
                    keyStyleLabel = null;
                }
                resolvedKeyStyle = SoulKeysKeyStyleOverrides.snapshot(
                        host.settingsPreferences()).resolve(keyStyleClass, keyStyleLabel);
                keyStyleSpeed = resolvedKeyStyle.pressSpeed;
                nextStyle = resolvedKeyStyle.pressAnimation;
            }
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

        void resume() {
            post(() -> {
                if (isShown()) play(kind, style);
            });
        }
































        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (renderFailure != null) {
                drawRenderFailure(canvas);
                return;
            }
            int initialSaveCount = canvas.getSaveCount();
            try {
                renderer.draw(canvas, host.currentTheme(), getWidth(), getHeight(),
                        kind, style, progress, resolvedKeyStyle, keyStyleClass, keyStyleLabel);
            } catch (RuntimeException error) {
                renderFailure = error;
                setContentDescription("Keypress preview unavailable: "
                        + error.getClass().getSimpleName());
                stop();
                Log.e(SoulKeysSettingsActivity.TAG,
                        "Unable to render the keypress appearance preview", error);
                if (canvas.getSaveCount() > initialSaveCount) {
                    canvas.restoreToCount(initialSaveCount);
                }
                drawRenderFailure(canvas);
            }
        }

        private void drawRenderFailure(Canvas canvas) {
            int background = Color.BLACK;
            try {
                background = SoulKeysTheme.keyboardBackground(host.currentTheme());
            } catch (RuntimeException ignored) { }
            canvas.drawColor(background);
            failurePaint.setStyle(Paint.Style.FILL);
            failurePaint.setColor(host.textColor());
            failurePaint.setTextSize(host.sp(13));
            failurePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            canvas.drawText("Keypress preview unavailable",
                    host.dp(14), host.dp(28), failurePaint);
            failurePaint.setColor(host.mutedColor());
            failurePaint.setTextSize(host.sp(11));
            String detail = renderFailure == null ? "Unknown preview error"
                    : renderFailure.getClass().getSimpleName() + ": "
                            + String.valueOf(renderFailure.getMessage());
            if (detail.length() > 76) detail = detail.substring(0, 73) + "...";
            canvas.drawText(detail, host.dp(14), host.dp(48), failurePaint);
            canvas.drawText("The appearance controls remain available.",
                    host.dp(14), host.dp(68), failurePaint);
        }

    }
