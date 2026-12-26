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

    final class SoulKeysThemePreviewView extends View {
    private final SoulKeysSettingsActivity host;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String[][] KEY_ROWS = {
            {"Esc", "`", "~", "!", "@", "#", "$", "%", "\\", "/", "Tab"},
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
            {"A", "S", "D", "F", "G", "H", "J", "K", "L"},
            {"⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫"},
            {"Ctrl", "Space", "Alt"}
        };
        private final float[][] KEY_WEIGHTS = {
            {1.15f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.15f},
            {1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f},
            {1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f},
            {1.15f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.15f},
            {1.45f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.45f},
            {1.05f, 4.4f, 1.05f}
        };

        SoulKeysThemePreviewView(SoulKeysSettingsActivity host) {
            super(host);
            this.host = host;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        private int blendColors(int from, int to, float amount) {
            float p = Math.max(0.0f, Math.min(1.0f, amount));
            int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p);
            int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p);
            int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p);
            return Color.rgb(red, green, blue);
        }

        private boolean isFunctionKey(int row, int index) {
            return row == 0 && (index == 0 || index == 10)
                    || row == 4 && (index == 0 || index == 8)
                    || row == 5 && index != 1;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = host.currentTheme();
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(SoulKeysTheme.keyboardBackground(theme));

            int keyColor = SoulKeysTheme.background(theme);
            int functionColor = SoulKeysTheme.functionBackground(theme);
            int pressedColor = SoulKeysTheme.pressedBackground(theme);
            int labelColor = SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT);
            int accent = SoulKeysTheme.accent(theme);
            int outlineWidth = Math.max(0, Math.min(3,
                    host.settingsPreferences().getInt("soulkeys_key_border_width", 0)));
            int radius = Math.max(4, Math.min(16,
                    host.settingsPreferences().getInt("soulkeys_key_radius", 10)));
            int separation = Math.max(0, Math.min(6,
                    host.settingsPreferences().getInt("soulkeys_key_gap", 2)));
            int labelScale = Math.max(80, Math.min(120,
                    host.settingsPreferences().getInt("soulkeys_key_label_scale", 100)));
            int functionTint = Math.max(0, Math.min(100,
                    host.settingsPreferences().getInt("soulkeys_function_key_tint", 100)));
            float gap = host.dp(2.0f + separation * 0.55f);
            float rowGap = host.dp(3);
            float horizontalInset = host.dp(5);
            float verticalInset = host.dp(3);
            float keyHeight = (height - verticalInset * 2.0f
                    - rowGap * (KEY_ROWS.length - 1)) / KEY_ROWS.length;
            String font = host.settingsPreferences().getString("soulkeys_key_font", "system");
            Typeface typeface = "monospace".equals(font)
                    ? Typeface.create("monospace", Typeface.NORMAL)
                    : ("serif".equals(font) ? Typeface.create("serif", Typeface.NORMAL)
                            : Typeface.create("sans-serif-medium", Typeface.NORMAL));
            float textSize = host.dp(7.4f * labelScale / 100.0f);

            for (int row = 0; row < KEY_ROWS.length; row++) {
                String[] labels = KEY_ROWS[row];
                float[] weights = KEY_WEIGHTS[row];
                float totalWeight = 0.0f;
                for (float weight : weights) totalWeight += weight;
                float usableWidth = width - horizontalInset * 2.0f
                        - gap * (labels.length - 1);
                float x = horizontalInset;
                float y = verticalInset + row * (keyHeight + rowGap);
                for (int index = 0; index < labels.length; index++) {
                    float keyWidth = usableWidth * weights[index] / totalWeight;
                    boolean function = isFunctionKey(row, index);
                    int surface = function
                            ? blendColors(keyColor, functionColor, functionTint / 100.0f)
                            : keyColor;
                    if (row == 5 && index == 3) {
                        surface = blendColors(surface, pressedColor, 0.38f);
                    }
                    RectF key = new RectF(x, y, x + keyWidth, y + keyHeight);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(surface);
                    canvas.drawRoundRect(key, host.dp(radius), host.dp(radius), paint);
                    if (outlineWidth > 0) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(host.dp(outlineWidth));
                        paint.setColor(blendColors(surface, accent, 0.42f));
                        canvas.drawRoundRect(key, host.dp(radius), host.dp(radius), paint);
                    }

                    paint.setStyle(Paint.Style.FILL);
                    paint.setTypeface(typeface);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setTextSize(labels[index].length() > 3
                            ? textSize * 0.82f : textSize);
                    paint.setColor(labelColor);
                    Paint.FontMetrics metrics = paint.getFontMetrics();
                    float baseline = y + keyHeight * 0.5f
                            - (metrics.ascent + metrics.descent) * 0.5f;
                    canvas.drawText(labels[index], x + keyWidth * 0.5f, baseline, paint);
                    if (row == 0 && "/".equals(labels[index])) {
                        paint.setTextAlign(Paint.Align.RIGHT);
                        paint.setTextSize(host.dp(5));
                        paint.setColor(accent);
                        canvas.drawText("?", x + keyWidth - host.dp(2), y + host.dp(5), paint);
                    }
                    x += keyWidth + gap;
                }
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(host.dp(0.7f));
            paint.setColor(SoulKeysTheme.hint(theme, host.mutedColor()));
            paint.setAlpha(110);
            canvas.drawRoundRect(host.dp(1), host.dp(1), width - host.dp(1), height - host.dp(1),
                    host.dp(8), host.dp(8), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }
    }
