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
import android.util.TypedValue;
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

/** Feedback settings page construction and interactions. */
final class SoulKeysSettingsFeedbackPages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsFeedbackPages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    void testHapticFeedback() {
        android.os.Vibrator vibrator = (android.os.Vibrator)
                host.getSystemService(android.content.Context.VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) {
            Toast.makeText(host, "This device does not provide vibration feedback.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        int strength = Math.max(10, Math.min(100,
                host.prefs.getInt("soulkeys_haptic_strength", 65)));
        long duration = Math.max(8L, Math.min(50L,
                host.prefs.getInt("soulkeys_haptic_duration", 18)));
        if (Build.VERSION.SDK_INT >= 26) {
            int amplitude = Math.max(1, Math.min(255, Math.round(strength * 2.55f)));
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(duration, amplitude));
        } else {
            vibrator.vibrate(duration);
        }
    }

    void buildFeedback(LinearLayout root) {
        host.addPageHeader(root, "Touch response",
                "Tune vibration and the enlarged character preview in separate panels.");
        host.addPageCard(root, "≋", "Haptics",
                "Vibration enablement, strength, duration and a test button.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS,
                host.prefs.getBoolean("vibrate_on", false) ? "ENABLED" : "OFF");
        host.addPageCard(root, "Aa", "Preview",
                "Enable the enlarged key character and set its size and visibility.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW,
                SoulKeysPreviewSettings.bool(host.prefs, "soulkeys_preview_enabled") ? "VISIBLE" : "HIDDEN");
        host.addPageCard(root, "◧", "Preview appearance",
                "Typography, colors, background, shape, opacity and shadow.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE, "STYLE");
        host.addPageCard(root, "↕", "Position & size",
                "Popup position, dimensions and offsets.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION, "LAYOUT");
        host.addPageCard(root, "◷", "Preview behaviour",
                "Special-key previews, hold behaviour and hide timing.",
                SoulKeysSettingsActivity.PAGE_FEEDBACK_BEHAVIOR, "TIMING");
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_FEEDBACK);
    }

    void buildFeedbackDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_FEEDBACK_HAPTICS.equals(page)) {
            host.addPageHeader(root, "Haptic feedback",
                    "Vibration is independent from sound and visual animation.");
            LinearLayout haptics = host.section(root, "HAPTIC FEEDBACK",
                    "Vibrate on the initial key press.");
            host.addToggle(haptics, "Haptic feedback", "Vibrate on the initial key press.",
                    "vibrate_on", false);
            LinearLayout tuning = host.section(root, "HAPTIC TUNING",
                    "Adjust the duration and amplitude of each initial keypress vibration.");
            host.addSlider(tuning, "Haptic strength", "soulkeys_haptic_strength",
                    10, 100, 65, "%");
            host.addSlider(tuning, "Haptic duration", "soulkeys_haptic_duration",
                    8, 50, 18, " ms");
            Button testHaptic = host.action("Test haptic feedback", false,
                    view -> testHapticFeedback());
            LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            testParams.topMargin = host.dp(10);
            tuning.addView(testHaptic, testParams);
        } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK_PREVIEW.equals(page)) {
            host.addPageHeader(root, "Character preview",
                    "The enlarged glyph appears above printable keys. Special keys can be enabled separately.");
            LinearLayout preview = host.section(root, "PREVIEW VISIBILITY",
                    "Control the visibility and baseline size of the enlarged glyph.");
            host.addToggle(preview, "Show character preview",
                    "Display the enlarged character while a key is pressed.",
                    "soulkeys_preview_enabled", true);
            host.addSlider(preview, "Character size", "soulkeys_preview_size",
                    20, 34, 26, " sp");
            host.addSlider(preview, "Minimum visibility", "soulkeys_preview_duration",
                    120, 360, 180, " ms");
        } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE.equals(page)) {
            host.addPageHeader(root, "Preview appearance",
                    "Customize the popup independently from key labels and keycap appearance.");
            LinearLayout previewAppearance = host.section(root, "LIVE PREVIEW",
                    "The sample updates to reflect the current preview style.");
            TextView previewDemo = host.text("a", 28, host.accentColor());
            previewDemo.setTag("soulkeys-preview-demo");
            previewDemo.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(72));
            demoParams.topMargin = host.dp(10);
            previewAppearance.addView(previewDemo, demoParams);
            stylePreviewDemo(previewDemo);
            host.pinPagePreview(previewAppearance);
            LinearLayout appearanceSettings = host.section(root, "PREVIEW STYLE",
                    "Typography, color, surface and shape settings are grouped below the pinned sample.");
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_font", "system",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Monospace"});
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_weight", "medium",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"});
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_text_color", "accent",
                    new String[] {"accent", "key", "custom"},
                    new String[] {"Theme accent", "Key text", "Custom"});
            Button customColor = host.action("Set custom text color", false,
                    view -> promptPreviewTextColor());
            LinearLayout.LayoutParams customColorParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44));
            customColorParams.topMargin = host.dp(8);
            appearanceSettings.addView(customColor, customColorParams);
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_background", "none",
                    new String[] {"none", "solid", "translucent"},
                    new String[] {"None", "Solid", "Translucent"});
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_background_color", "surface",
                    new String[] {"surface", "key", "accent", "custom"},
                    new String[] {"Surface", "Key", "Accent", "Custom"});
            appearanceSettings.addView(host.action("Set custom popup background color", false,
                    view -> host.promptCustomColor("Custom popup background",
                            "soulkeys_preview_background_custom_color",
                            "soulkeys_preview_background_color", "#202C24",
                            SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_shape", "rounded",
                    new String[] {"rounded", "pill", "square", "keycap"},
                    new String[] {"Rounded", "Pill", "Square", "Keycap"});
            host.addSlider(appearanceSettings, "Corner radius", "soulkeys_preview_radius", 0, 24, 8, " dp");
            host.addSlider(appearanceSettings, "Inner padding", "soulkeys_preview_padding", 0, 16, 5, " dp");
            host.addOptionTiles(appearanceSettings, "soulkeys_preview_border_color", "accent",
                    new String[] {"accent", "text", "muted", "custom"},
                    new String[] {"Accent", "Text", "Muted", "Custom"});
            appearanceSettings.addView(host.action("Set custom popup border color", false,
                    view -> host.promptCustomColor("Custom popup border",
                            "soulkeys_preview_border_custom_color",
                            "soulkeys_preview_border_color", "#B8E49B",
                            SoulKeysSettingsActivity.PAGE_FEEDBACK_APPEARANCE)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            host.addSlider(appearanceSettings, "Border width", "soulkeys_preview_border_width", 0, 3, 0, " dp");
            host.addSlider(appearanceSettings, "Opacity", "soulkeys_preview_opacity", 20, 100, 100, "%");
            host.addSlider(appearanceSettings, "Shadow depth", "soulkeys_preview_shadow",
                    0, 12, 0, " dp");
        } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION.equals(page)) {
            host.addPageHeader(root, "Preview position & size",
                    "Move and resize the popup without changing keyboard key hitboxes.");
            LinearLayout livePosition = host.section(root, "LIVE POSITION PREVIEW",
                    "The sample uses the current popup dimensions, placement and offsets. Tap it to replay.");
            host.motionDemoKind = "soulkeys_preview_entry_animation";
            host.motionPreview = new SoulKeysMotionDemoView(host);
            host.motionPreview.play(host.motionDemoKind,
                    SoulKeysPreviewSettings.string(host.prefs, "soulkeys_preview_entry_animation"));
            livePosition.addView(host.motionPreview, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(176)));
            LinearLayout position = host.section(root, "POSITION & SIZE",
                    "Positioning only moves the popup surface. It never changes key hitboxes.");
            host.addOptionTiles(position, "soulkeys_preview_position", "above_key",
                    new String[] {"above_key", "centered"},
                    new String[] {"Above pressed key", "Centered above keyboard"});
            host.addSlider(position, "Minimum width (0 = automatic)", "soulkeys_preview_width",
                    0, 96, 0, " dp");
            host.addSlider(position, "Popup height", "soulkeys_preview_height", 32, 72, 44, " dp");
            host.addSlider(position, "Horizontal offset", "soulkeys_preview_offset_x",
                    -48, 48, 0, " dp");
            host.addSlider(position, "Vertical offset", "soulkeys_preview_offset_y",
                    -48, 48, 0, " dp");
        } else {
            host.addPageHeader(root, "Preview behaviour",
                    "Choose special-key labels and exactly when the enlarged preview disappears.");
            LinearLayout behavior = host.section(root, "PREVIEW BEHAVIOUR",
                    "Control special-key previews and how long the popup stays visible.");
            host.addToggle(behavior, "Preview special keys",
                    "Allow short text labels such as Tab and Esc. Modifier-only keys stay excluded.",
                    "soulkeys_preview_special_keys", false);
            host.addToggle(behavior, "Keep preview visible while holding",
                    "Keep the preview open during a long press; maximum visibility starts after release.",
                    "soulkeys_preview_hold_visible", true);
            host.addSlider(behavior, "Maximum visibility", "soulkeys_preview_max_duration",
                    200, 2000, 900, " ms");
            host.addSlider(behavior, "Hide delay", "soulkeys_preview_hide_delay",
                    0, 300, 0, " ms");
        }
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_FEEDBACK);
    }

    private int previewPopupInt(SharedPreferences prefs, String key) {
        return host.previewIntegerSetting(key, SoulKeysPreviewSettings.integer(prefs, key));
    }

    void stylePreviewDemo(TextView demo) {
        if (demo == null) return;
        SharedPreferences prefs = host.settingsPreferences();
        String theme = host.currentTheme();
        String font = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_font");
        String family = "monospace".equals(font) ? "monospace"
                : ("serif".equals(font) ? "serif" : "sans-serif");
        String weight = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_weight");
        int typefaceStyle = "regular".equals(weight) ? Typeface.NORMAL : Typeface.BOLD;
        demo.setTypeface(Typeface.create(family, typefaceStyle));
        int configuredTextSize = previewPopupInt(prefs, "soulkeys_preview_size");
        demo.setTextSize(TypedValue.COMPLEX_UNIT_PX, host.sp(configuredTextSize));
        demo.setSingleLine(true);
        demo.setEllipsize(android.text.TextUtils.TruncateAt.END);

        String textMode = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_text_color");
        int foreground = "key".equals(textMode)
                ? SoulKeysTheme.text(theme, SoulKeysSettingsActivity.FALLBACK_TEXT)
                : SoulKeysTheme.accent(theme);
        if ("custom".equals(textMode)) {
            try {
                foreground = Color.parseColor(SoulKeysPreviewSettings.string(
                        prefs, "soulkeys_preview_custom_text_color"));
            } catch (RuntimeException ignored) { }
        }
        int opacity = previewPopupInt(prefs, "soulkeys_preview_opacity");
        demo.setTextColor(SoulKeysTheme.withOpacity(foreground, opacity));
        demo.setAlpha(1.0f);

        int configuredWidth = previewPopupInt(prefs, "soulkeys_preview_width");
        int configuredHeight = previewPopupInt(prefs, "soulkeys_preview_height");
        int configuredPadding = previewPopupInt(prefs, "soulkeys_preview_padding");
        float density = host.getResources().getDisplayMetrics().density;
        Paint textPaint = demo.getPaint();
        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        android.util.DisplayMetrics display = host.getResources().getDisplayMetrics();
        SoulKeysPopupGeometry.Size popupSize = SoulKeysPopupGeometry.resolveSize(
                configuredWidth, configuredHeight, configuredPadding, density,
                Math.max(1, Math.round(textPaint.measureText(demo.getText().toString()))),
                Math.max(1, Math.round(metrics.descent - metrics.ascent)),
                display.widthPixels, display.heightPixels);
        demo.setPadding(popupSize.paddingXPx, popupSize.paddingYPx,
                popupSize.paddingXPx, popupSize.paddingYPx);
        if (popupSize.textScale < 0.999f) {
            demo.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    Math.max(1.0f, demo.getTextSize() * popupSize.textScale));
        }
        demo.setWidth(popupSize.widthPx);
        demo.setHeight(popupSize.heightPx);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) demo.getLayoutParams();
        if (params != null) {
            params.width = popupSize.widthPx;
            params.height = popupSize.heightPx;
            params.gravity = Gravity.CENTER;
            params.leftMargin = 0;
            params.topMargin = 0;
            demo.setLayoutParams(params);
        }

        String backgroundMode = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_background");
        boolean hasSurface = !"none".equals(backgroundMode);
        int shadow = previewPopupInt(prefs, "soulkeys_preview_shadow");
        int borderWidth = previewPopupInt(prefs, "soulkeys_preview_border_width");
        if (!hasSurface && shadow == 0 && borderWidth == 0) {
            demo.setBackground(null);
        } else {
            int fill = Color.TRANSPARENT;
            if (hasSurface) {
                String colorMode = SoulKeysPreviewSettings.string(
                        prefs, "soulkeys_preview_background_color");
                fill = "accent".equals(colorMode) ? SoulKeysTheme.accent(theme)
                        : ("key".equals(colorMode) ? SoulKeysTheme.pressedBackground(theme)
                                : SoulKeysTheme.background(theme));
                if ("custom".equals(colorMode)) {
                    try {
                        fill = Color.parseColor(SoulKeysPreviewSettings.string(
                                prefs, "soulkeys_preview_background_custom_color"));
                    } catch (RuntimeException ignored) { }
                }
                int fillOpacity = "translucent".equals(backgroundMode)
                        ? Math.min(opacity, 65) : opacity;
                fill = SoulKeysTheme.withOpacity(fill, fillOpacity);
            }
            GradientDrawable surface = new GradientDrawable();
            surface.setColor(fill);
            String shape = SoulKeysPreviewSettings.string(prefs, "soulkeys_preview_shape");
            float radius = host.dp(previewPopupInt(prefs, "soulkeys_preview_radius"));
            if ("pill".equals(shape)) radius = popupSize.heightPx * 0.5f;
            else if ("square".equals(shape)) radius = 0.0f;
            else if ("keycap".equals(shape)) radius = host.dp(5);
            radius = Math.min(radius, Math.min(popupSize.widthPx, popupSize.heightPx) * 0.5f);
            surface.setCornerRadius(radius);
            if (borderWidth > 0) {
                int borderColor = SoulKeysPreviewSettings.borderColor(prefs, theme);
                borderColor = SoulKeysTheme.withOpacity(borderColor, opacity);
                surface.setStroke(Math.max(1, host.dp(borderWidth)), borderColor);
            }
            demo.setBackground(surface);
        }
        if (Build.VERSION.SDK_INT >= 21) demo.setElevation(host.dp(shadow));
    }

    void promptPreviewTextColor() {
        EditText value = new EditText(host);
        value.setSingleLine(true);
        value.setHint("#B8E49B");
        value.setText(SoulKeysPreviewSettings.string(host.prefs, "soulkeys_preview_custom_text_color"));
        value.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        new AlertDialog.Builder(host)
                .setTitle("Custom preview text color")
                .setMessage("Enter a six- or eight-digit hexadecimal color, for example #B8E49B.")
                .setView(value)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    String color = value.getText().toString().trim();
                    try {
                        Color.parseColor(color);
                        if (!color.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
                            throw new IllegalArgumentException("Expected hexadecimal RGB or ARGB.");
                        }
                        host.prefs.edit().putString("soulkeys_preview_custom_text_color",
                                color.toUpperCase(java.util.Locale.ROOT))
                                .putString("soulkeys_preview_text_color", "custom").apply();
                        host.renderPage(SoulKeysSettingsActivity.PAGE_FEEDBACK);
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(host, "Use #RRGGBB or #AARRGGBB.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
