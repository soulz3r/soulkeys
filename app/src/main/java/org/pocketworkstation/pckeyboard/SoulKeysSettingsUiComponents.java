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

/** Shared settings uicomponents construction and behavior. */
final class SoulKeysSettingsUiComponents {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsUiComponents(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    int pageBackground() {
        return SoulKeysTheme.keyboardBackground(host.currentTheme());
    }

    int panelColor() {
        return SoulKeysTheme.background(host.currentTheme());
    }

    int accentColor() {
        return SoulKeysTheme.accent(host.currentTheme());
    }

    int textColor() {
        return SoulKeysTheme.text(host.currentTheme(), SoulKeysSettingsActivity.FALLBACK_TEXT);
    }

    int mutedColor() {
        return SoulKeysTheme.hint(host.currentTheme(), SoulKeysSettingsActivity.FALLBACK_MUTED);
    }

    private float responsiveScale() {
        android.util.DisplayMetrics metrics = host.getResources().getDisplayMetrics();
        float density = metrics.density > 0.0f ? metrics.density : 1.0f;
        float shortestSideDp = Math.min(metrics.widthPixels, metrics.heightPixels) / density;
        float widthScale = shortestSideDp / 400.0f;
        return Math.max(0.80f, Math.min(1.12f, widthScale));
    }

    int dp(float value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }

    float sp(float value) {
        return value * responsiveScale();
    }

    GradientDrawable surface(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    GradientDrawable outlinedButtonSurface(
            int fillColor, int radius, int strokeColor) {
        GradientDrawable drawable = surface(fillColor, radius);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    android.graphics.drawable.StateListDrawable buttonBackground(
            int normalColor, int pressedColor, int radius, int strokeColor) {
        android.graphics.drawable.StateListDrawable states =
                new android.graphics.drawable.StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed},
                outlinedButtonSurface(pressedColor, radius, strokeColor));
        states.addState(new int[] {android.R.attr.state_focused},
                outlinedButtonSurface(pressedColor, radius, strokeColor));
        states.addState(new int[0],
                outlinedButtonSurface(normalColor, radius, strokeColor));
        return states;
    }

    int mixButtonColor(int from, int to, float amount) {
        float p = Math.max(0.0f, Math.min(1.0f, amount));
        return Color.rgb(
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p));
    }

    void styleSettingsButton(Button button, boolean highlighted, int radius) {
        int normal = highlighted ? accentColor()
                : SoulKeysTheme.functionBackground(host.currentTheme());
        int pressed = highlighted
                ? mixButtonColor(accentColor(), textColor(), 0.18f)
                : SoulKeysTheme.pressedBackground(host.currentTheme());
        int accent = accentColor();
        int subtleOutline = Color.argb(132, Color.red(accent),
                Color.green(accent), Color.blue(accent));
        styleSettingsButton(button, normal, pressed,
                highlighted ? pageBackground() : textColor(),
                subtleOutline, radius);
    }

    void styleSettingsButton(Button button, int normal, int pressed,
            int foreground, int outline, int radius) {
        button.setBackgroundTintList(null);
        button.setBackground(buttonBackground(normal, pressed, radius, outline));
        button.setTextColor(foreground);
    }

    TextView text(String value, int size, int color) {
        TextView view = new TextView(host);
        view.setText(value);
        view.setTextSize(sp(size));
        view.setTextColor(color);
        view.setIncludeFontPadding(true);
        view.setHorizontallyScrolling(false);
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            view.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
            view.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NORMAL);
        }
        return view;
    }

    LinearLayout column() {
        LinearLayout view = new LinearLayout(host);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setClipChildren(false);
        view.setClipToPadding(false);
        return view;
    }


    LinearLayout section(LinearLayout parent, String heading, String description) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(surface(panelColor(), 18));
        card.setClipChildren(false);
        card.setClipToPadding(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(12);
        parent.addView(card, params);

        TextView title = text(heading, 16, textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(title);

        TextView detail = text(description, 12, mutedColor());
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(4);
        card.addView(detail, detailParams);
        return card;
    }

    Button action(String label, boolean primary, View.OnClickListener listener) {
        Button button = new Button(host);
        button.setText(label);
        button.setTextSize(sp(14));
        button.setAllCaps(false);
        button.setMaxLines(2);
        button.setHorizontallyScrolling(false);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        styleSettingsButton(button, primary, 13);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setPadding(dp(12), dp(6), dp(12), dp(6));
        button.setOnClickListener(listener);
        return button;
    }

    void addPageCard(LinearLayout parent, String icon, String title,
            String detail, String page, String summary) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setMinimumHeight(dp(88));
        card.setBackground(surface(panelColor(), 18));
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setFocusable(true);
        card.setClickable(true);
        card.setContentDescription(title + ". " + detail + ". " + summary);

        TextView glyph = text(icon, 17, accentColor());
        glyph.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        glyph.setGravity(Gravity.CENTER);
        glyph.setBackground(surface(pageBackground(), 13));
        card.addView(glyph, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout content = column();
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        contentParams.leftMargin = dp(12);
        contentParams.rightMargin = dp(8);
        card.addView(content, contentParams);

        TextView name = text(title, 15, textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(name);

        TextView body = text(detail, 12, mutedColor());
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(3);
        content.addView(body, bodyParams);

        TextView current = text(summary, 11, accentColor());
        current.setTag("summary:" + page);
        LinearLayout.LayoutParams currentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        currentParams.topMargin = dp(5);
        content.addView(current, currentParams);

        TextView arrow = text("›", 25, mutedColor());
        card.addView(arrow);
        card.setOnClickListener(view -> host.openPage(page));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        parent.addView(card, params);
    }

    void updateSoundPackChoices(LinearLayout parent, String selectedValue) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            LinearLayout row = (LinearLayout) child;
            for (int j = 0; j < row.getChildCount(); j++) {
                View candidate = row.getChildAt(j);
                Object tag = candidate.getTag();
                if (!(candidate instanceof Button) || !(tag instanceof String[])) continue;
                String[] data = (String[]) tag;
                boolean selected = selectedValue.equals(data[0]);
                Button button = (Button) candidate;
                button.setText(data[1] + (selected ? "  ✓" : ""));
                button.setContentDescription(data[1] + (selected ? ", selected" : ""));
                host.styleSettingsButton(button, selected, 12);
            }
        }
    }

    void addOptionTiles(LinearLayout parent, String preference,
            String defaultValue, String[] values, String[] labels) {
        LinearLayout row = null;
        final Button[] optionButtons = new Button[values.length];
        for (int i = 0; i < values.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = host.dp(8);
                parent.addView(row, rowParams);
            }
            String value = values[i];
            String label = labels[i];
            boolean selected = value.equals(SoulKeysPreferences.getString(host.prefs, preference, defaultValue));
            Button tile = new Button(host);
            tile.setAllCaps(false);
            tile.setTextSize(sp(13));
            tile.setText(label + (selected ? "  ✓" : ""));
            tile.setMaxLines(2);
            tile.setHorizontallyScrolling(false);
            tile.setGravity(Gravity.CENTER);
            tile.setIncludeFontPadding(true);
            optionButtons[i] = tile;
            host.styleSettingsButton(tile, selected, 12);
            tile.setMinHeight(host.dp(56));
            tile.setMinimumHeight(host.dp(56));
            tile.setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(6));
            tile.setContentDescription(label + (selected ? ", selected" : ""));
            tile.setSelected(selected);
            final Button[] choices = optionButtons;
            tile.setOnClickListener(view -> {
                host.prefs.edit().putString(preference, value).apply();
                for (int choiceIndex = 0; choiceIndex < choices.length; choiceIndex++) {
                    Button choice = choices[choiceIndex];
                    if (choice == null) continue;
                    boolean active = values[choiceIndex].equals(
                            SoulKeysPreferences.getString(host.prefs, preference, defaultValue));
                    choice.setText(labels[choiceIndex] + (active ? "  ✓" : ""));
                    choice.setContentDescription(labels[choiceIndex] + (active ? ", selected" : ""));
                    choice.setSelected(active);
                    host.styleSettingsButton(choice, active, 12);
                }
                if ((SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(host.currentPage)
                        || SoulKeysSettingsActivity.PAGE_FEEDBACK_POSITION.equals(host.currentPage))
                        && host.motionPreview != null) {
                    String selectedMotion = SoulKeysPreviewSettings.string(
                            host.prefs, "soulkeys_preview_entry_animation");
                    host.motionPreview.play(host.motionDemoKind, selectedMotion);
                }
                if (host.isAppearancePage(host.currentPage) && host.themePreviewView != null) {
                    host.themePreviewView.invalidate();
                }
            });
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            tileParams.leftMargin = host.dp(4);
            tileParams.rightMargin = host.dp(4);
            row.addView(tile, tileParams);
        }
        if (values.length % 2 != 0 && row != null) {
            View spacer = new View(host);
            row.addView(spacer, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        }
    }
}
