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

/** SoulKeys settings hub with focused appearance, motion, sound and feedback screens. */
public final class SoulKeysSettingsActivity extends Activity {
    private static final String TAG = "SoulKeysSettings";
    private static final String PAGE_EXTRA = "soulkeys.settings.page";
    private static final String PAGE_HOME = "home";
    private static final String PAGE_KEYBOARD = "keyboard";
    private static final String PAGE_PROFILES = "profiles";
    private static final String PAGE_PRODUCTIVITY = "productivity";
    private static final String PAGE_SYSTEM = "system";
    private static final String PAGE_ACCESSIBILITY = "accessibility";
    private static final String PAGE_SEARCH = "search";
    private static final String PAGE_READLINE = "readline_guide";
    private static final String PAGE_EMACS = "emacs_guide";
    private static final String PAGE_VIM = "vim_guide";
    private static final String PAGE_EMACS_CHAPTER_PREFIX = "emacs_chapter:";
    private static final String PAGE_READLINE_CHAPTER_PREFIX = "readline_chapter:";
    private static final String PAGE_EMACS_LESSON_PREFIX = "emacs_lesson:";
    private static final String PAGE_READLINE_LESSON_PREFIX = "readline_lesson:";
    private static final int REQUEST_EXPORT_SETTINGS = 7301;
    private static final int REQUEST_IMPORT_SETTINGS = 7302;
    private static final String PAGE_APPEARANCE = "appearance";
    private static final String PAGE_APPEARANCE_COLORS = "appearance_colors";
    private static final String PAGE_APPEARANCE_KEYS = "appearance_keys";
    private static final String PAGE_APPEARANCE_LABELS = "appearance_labels";
    private static final String PAGE_APPEARANCE_HINTS = "appearance_hints";
    private static final String PAGE_MOTION = "motion";
    private static final String PAGE_SOUND = "sound";
    private static final String PAGE_FEEDBACK = "feedback";
    private static final String PAGE_MOTION_SHIFT = "motion_shift";
    private static final String PAGE_MOTION_FN = "motion_fn";
    private static final String PAGE_MOTION_PRESS = "motion_press";
    private static final String PAGE_MOTION_POPUP = "motion_popup";

    private static final int FALLBACK_TEXT = Color.rgb(198, 202, 216);
    private static final int FALLBACK_MUTED = Color.rgb(119, 125, 153);

    private SharedPreferences prefs;
    private SoulKeysSoundManager previewSounds;
    private MotionDemoView motionPreview;
    private ControlDeckView homeSignalView;
    private ThemePreviewView themePreviewView;
    private String currentPage = PAGE_HOME;
    private ScrollView settingsScrollView;
    private final HashMap<String, Integer> pageScrollPositions =
            new HashMap<String, Integer>();
    private String appearanceFilter = "All";
    private String soundFilter = "Mechanical";
    private String motionDemoKind = "soulkeys_press_animation";
    private boolean keyboardEnabled;
    private boolean keyboardSelected;

    private String currentTheme() {
        return prefs.getString("soulkeys_theme", "phosphor");
    }

    private String installedVersion() {
        try {
            android.content.pm.PackageInfo info =
                    getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName == null || info.versionName.trim().isEmpty()
                    ? "unknown" : info.versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException error) {
            Log.w(TAG, "Could not read the installed package version", error);
            return "unknown";
        }
    }

    private boolean isAppearancePage(String page) {
        return PAGE_APPEARANCE.equals(page)
                || PAGE_APPEARANCE_COLORS.equals(page)
                || PAGE_APPEARANCE_KEYS.equals(page)
                || PAGE_APPEARANCE_LABELS.equals(page)
                || PAGE_APPEARANCE_HINTS.equals(page);
    }

    private void addAppearancePreview(LinearLayout root) {
        LinearLayout previewCard = section(root, "LIVE KEYBOARD",
                "Changes appear here immediately, using the same palette and key geometry as the keyboard.");
        themePreviewView = new ThemePreviewView(this);
        themePreviewView.setContentDescription(
                "Live six-row keyboard preview using the selected palette, keycap geometry and label styling.");
        previewCard.addView(themePreviewView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(158)));
    }

    private int pageBackground() {
        return SoulKeysTheme.keyboardBackground(currentTheme());
    }

    private int panelColor() {
        return SoulKeysTheme.background(currentTheme());
    }

    private int accentColor() {
        return SoulKeysTheme.accent(currentTheme());
    }

    private int textColor() {
        return SoulKeysTheme.text(currentTheme(), FALLBACK_TEXT);
    }

    private int mutedColor() {
        return SoulKeysTheme.hint(currentTheme(), FALLBACK_MUTED);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable surface(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable outlinedButtonSurface(
            int fillColor, int radius, int strokeColor) {
        GradientDrawable drawable = surface(fillColor, radius);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private android.graphics.drawable.StateListDrawable buttonBackground(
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

    private int mixButtonColor(int from, int to, float amount) {
        float p = Math.max(0.0f, Math.min(1.0f, amount));
        return Color.rgb(
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * p),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * p),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * p));
    }

    private void styleSettingsButton(Button button, boolean highlighted, int radius) {
        int normal = highlighted ? accentColor()
                : SoulKeysTheme.functionBackground(currentTheme());
        int pressed = highlighted
                ? mixButtonColor(accentColor(), textColor(), 0.18f)
                : SoulKeysTheme.pressedBackground(currentTheme());
        int accent = accentColor();
        int subtleOutline = Color.argb(132, Color.red(accent),
                Color.green(accent), Color.blue(accent));
        styleSettingsButton(button, normal, pressed,
                highlighted ? pageBackground() : textColor(),
                subtleOutline, radius);
    }

    private void styleSettingsButton(Button button, int normal, int pressed,
            int foreground, int outline, int radius) {
        button.setBackgroundTintList(null);
        button.setBackground(buttonBackground(normal, pressed, radius, outline));
        button.setTextColor(foreground);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout section(LinearLayout parent, String heading, String description) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(surface(panelColor(), 18));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(14);
        parent.addView(card, params);

        TextView title = text(heading, 17, textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(title);

        TextView detail = text(description, 13, mutedColor());
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(5);
        card.addView(detail, detailParams);
        return card;
    }

    private Button action(String label, boolean primary, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        styleSettingsButton(button, primary, 13);
        button.setPadding(dp(14), dp(10), dp(14), dp(10));
        button.setOnClickListener(listener);
        return button;
    }


    private void addPageCard(LinearLayout parent, String icon, String title,
            String detail, String page, String summary) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(surface(panelColor(), 18));
        card.setFocusable(true);
        card.setClickable(true);
        card.setContentDescription(title + ". " + detail + ". " + summary);

        TextView glyph = text(icon, 17, accentColor());
        glyph.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        glyph.setGravity(Gravity.CENTER);
        glyph.setBackground(surface(pageBackground(), 13));
        card.addView(glyph, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout content = column();
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        contentParams.leftMargin = dp(13);
        contentParams.rightMargin = dp(8);
        card.addView(content, contentParams);

        TextView name = text(title, 16, textColor());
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
        currentParams.topMargin = dp(6);
        content.addView(current, currentParams);

        TextView arrow = text("›", 25, mutedColor());
        card.addView(arrow);
        card.setOnClickListener(view -> openPage(page));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(9);
        parent.addView(card, params);
    }

    private void openPage(String page) {
        renderPage(page);
    }

    private void chooseSoundPack(LinearLayout parent, final String value, String label) {
        boolean selected = value.equals(prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button select = new Button(this);
        select.setAllCaps(false);
        select.setText(label + (selected ? "  ✓" : ""));
        select.setTextSize(13);
        styleSettingsButton(select, selected, 12);
        select.setOnClickListener(view -> {
            prefs.edit().putString("soulkeys_sound_pack", value).apply();
            if (previewSounds != null) previewSounds.configure(prefs);
            renderPage(currentPage);
        });
        row.addView(select, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Button preview = new Button(this);
        preview.setAllCaps(false);
        preview.setText("Preview");
        preview.setTextSize(12);
        styleSettingsButton(preview, false, 12);
        preview.setOnClickListener(view -> {
            if (previewSounds != null) {
                previewSounds.configure(prefs);
                previewSounds.preview(value, 'a');
            }
        });
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                dp(88), LinearLayout.LayoutParams.WRAP_CONTENT);
        previewParams.leftMargin = dp(8);
        row.addView(preview, previewParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(7);
        parent.addView(row, rowParams);
    }

    private void addSlider(LinearLayout parent, String title, String key,
            int min, int max, int fallback, String suffix) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = text(title, 14, textColor());
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView value = text("", 13, accentColor());
        row.addView(value);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(16);
        parent.addView(row, rowParams);

        SeekBar slider = new SeekBar(this);
        slider.setMax(max - min);
        int initial = Math.max(min, Math.min(max, prefs.getInt(key, fallback)));
        slider.setProgress(initial - min);
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor()));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor()));
        value.setText(initial + suffix);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int selected = progress + min;
                value.setText(selected + suffix);
                if (fromUser && isAppearancePage(currentPage)
                        && themePreviewView != null) {
                    prefs.edit().putInt(key, selected).apply();
                    themePreviewView.invalidate();
                } else if (fromUser && PAGE_FEEDBACK.equals(currentPage)) {
                    prefs.edit().putInt(key, selected).apply();
                    View demo = bar.getRootView().findViewWithTag("soulkeys-preview-demo");
                    if (demo instanceof TextView) stylePreviewDemo((TextView) demo);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                prefs.edit().putInt(key, bar.getProgress() + min).apply();
            }
        });
        parent.addView(slider);
    }


    private void addToggle(LinearLayout parent, String title, String detail,
            final String key, boolean fallback) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = text(title, 14, textColor());
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Switch toggle = new Switch(this);
        toggle.setChecked(prefs.getBoolean(key, fallback));
        int[][] states = new int[][] {
            new int[] { android.R.attr.state_checked },
            new int[] { }
        };
        int[] colors = new int[] { accentColor(), mutedColor() };
        android.content.res.ColorStateList tint =
                new android.content.res.ColorStateList(states, colors);
        toggle.setThumbTintList(tint);
        toggle.setTrackTintList(tint);
        toggle.setContentDescription(title);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(key, checked).apply();
            if (PAGE_HOME.equals(currentPage)) updateHomeSummaries();
        });
        row.addView(toggle);
        parent.addView(row);

        TextView help = text(detail, 12, mutedColor());
        LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        helpParams.topMargin = dp(3);
        parent.addView(help, helpParams);
    }


    private void addResetButton(LinearLayout root, String page) {
        Button reset = action("Reset section to defaults", false, view -> {
            SharedPreferences.Editor editor = prefs.edit();
            if (PAGE_APPEARANCE.equals(page)) {
                editor.remove("soulkeys_theme")
                        .remove("soulkeys_custom_palette")
                        .remove("soulkeys_key_radius")
                        .remove("soulkeys_key_gap")
                        .remove("soulkeys_key_label_scale")
                        .remove("soulkeys_key_border_width")
                        .remove("soulkeys_function_key_tint")
                        .remove("soulkeys_key_font")
                        .remove("soulkeys_hint_font")
                        .remove("soulkeys_hint_scale")
                        .remove("soulkeys_hint_opacity")
                        .remove("soulkeys_hint_offset_x")
                        .remove("soulkeys_hint_offset_y")
                        .remove("soulkeys_key_shape")
                        .remove("soulkeys_key_fill")
                        .remove("soulkeys_key_fill_custom_color")
                        .remove("soulkeys_key_shadow")
                        .remove("soulkeys_key_label_weight")
                        .remove("soulkeys_key_label_color")
                        .remove("soulkeys_key_label_alignment")
                        .remove("soulkeys_key_label_custom_color")
                        .remove("soulkeys_key_label_opacity")
                        .remove("soulkeys_key_label_offset_y")
                        .remove("soulkeys_hint_weight")
                        .remove("soulkeys_hint_color")
                        .remove("soulkeys_hint_alignment")
                        .remove("soulkeys_hint_custom_color");
            } else if (PAGE_APPEARANCE_COLORS.equals(page)) {
                editor.remove("soulkeys_theme").remove("soulkeys_custom_palette");
            } else if (PAGE_APPEARANCE_KEYS.equals(page)) {
                editor.remove("soulkeys_key_radius")
                        .remove("soulkeys_key_gap")
                        .remove("soulkeys_key_border_width")
                        .remove("soulkeys_function_key_tint")
                        .remove("soulkeys_key_shape")
                        .remove("soulkeys_key_fill")
                        .remove("soulkeys_key_fill_custom_color")
                        .remove("soulkeys_key_shadow");
            } else if (PAGE_APPEARANCE_LABELS.equals(page)) {
                editor.remove("soulkeys_key_font")
                        .remove("soulkeys_key_label_scale")
                        .remove("soulkeys_key_label_weight")
                        .remove("soulkeys_key_label_color")
                        .remove("soulkeys_key_label_alignment")
                        .remove("soulkeys_key_label_custom_color")
                        .remove("soulkeys_key_label_opacity")
                        .remove("soulkeys_key_label_offset_y");
            } else if (PAGE_APPEARANCE_HINTS.equals(page)) {
                editor.remove("soulkeys_hint_font")
                        .remove("soulkeys_hint_scale")
                        .remove("soulkeys_hint_opacity")
                        .remove("soulkeys_hint_offset_x")
                        .remove("soulkeys_hint_offset_y")
                        .remove("soulkeys_hint_weight")
                        .remove("soulkeys_hint_color")
                        .remove("soulkeys_hint_alignment")
                        .remove("soulkeys_hint_custom_color");
            } else if (PAGE_MOTION_SHIFT.equals(page)) {
                editor.remove("soulkeys_shift_animation").remove("soulkeys_shift_speed");
            } else if (PAGE_MOTION_FN.equals(page)) {
                editor.remove("soulkeys_fn_animation").remove("soulkeys_fn_speed");
            } else if (PAGE_MOTION_PRESS.equals(page)) {
                editor.remove("soulkeys_press_scale").remove("soulkeys_press_animation")
                        .remove("soulkeys_press_speed").remove("soulkeys_press_intensity");
            } else if (PAGE_MOTION_POPUP.equals(page)) {
                editor.remove("soulkeys_popup_animation").remove("soulkeys_popup_speed");
                SoulKeysPreviewSettings.resetMotion(editor);
            } else if (PAGE_MOTION.equals(page)) {
                SoulKeysPreviewSettings.resetMotion(editor);
                editor.remove("soulkeys_press_scale")
                        .remove("soulkeys_press_animation")
                        .remove("soulkeys_shift_animation")
                        .remove("soulkeys_fn_animation")
                        .remove("soulkeys_popup_animation")
                        .remove("soulkeys_motion_speed")
                        .remove("soulkeys_reduce_motion")
                        .remove("soulkeys_shift_speed")
                        .remove("soulkeys_fn_speed")
                        .remove("soulkeys_press_speed")
                        .remove("soulkeys_press_intensity")
                        .remove("soulkeys_popup_speed");
            } else if (PAGE_SOUND.equals(page)) {
                editor.remove("sound_on")
                        .remove("soulkeys_sound_pack")
                        .remove("soulkeys_sound_volume")
                        .remove("soulkeys_sound_characters")
                        .remove("soulkeys_sound_space")
                        .remove("soulkeys_sound_delete")
                        .remove("soulkeys_sound_enter")
                        .remove("soulkeys_sound_modifiers")
                        .remove("soulkeys_sound_function");
            } else if (PAGE_FEEDBACK.equals(page)) {
                SoulKeysPreviewSettings.resetAppearanceAndBehavior(editor);
                editor.remove("soulkeys_preview_enabled")
                        .remove("soulkeys_preview_size")
                        .remove("soulkeys_preview_duration")
                        .remove("vibrate_on")
                        .remove("soulkeys_haptic_strength")
                        .remove("soulkeys_haptic_duration");
            } else if (PAGE_KEYBOARD.equals(page)) {
                editor.remove("settings_height_portrait")
                        .remove("settings_height_landscape")
                        .remove("soulkeys_repeat_start_delay")
                        .remove("soulkeys_repeat_interval")
                        .remove(SoulKeysPreferences.KEYBOARD_LAYOUT)
                        .remove(SoulKeysPreferences.EDITOR_ENGINE)
                        .remove(SoulKeysPreferences.LEGACY_EDITOR_MODE);
            } else if (PAGE_ACCESSIBILITY.equals(page)) {
                editor.remove("soulkeys_key_label_scale").remove("soulkeys_reduce_motion");
            }
            editor.apply();
            renderPage(currentPage);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(18);
        root.addView(reset, params);
    }


    private boolean isPinnablePage(String page) {
        return PAGE_KEYBOARD.equals(page) || isAppearancePage(page)
                || PAGE_MOTION.equals(page) || PAGE_MOTION_SHIFT.equals(page)
                || PAGE_MOTION_PRESS.equals(page)
                || PAGE_MOTION_POPUP.equals(page) || PAGE_SOUND.equals(page)
                || PAGE_FEEDBACK.equals(page) || PAGE_PROFILES.equals(page)
                || PAGE_PRODUCTIVITY.equals(page) || PAGE_SYSTEM.equals(page)
                || PAGE_ACCESSIBILITY.equals(page) || PAGE_READLINE.equals(page)
                || PAGE_EMACS.equals(page) || PAGE_VIM.equals(page);
    }

    private List<String> pinnedPages() {
        ArrayList<String> result = new ArrayList<String>();
        String stored = prefs.getString("soulkeys_pinned_pages", "");
        if (stored == null || stored.trim().isEmpty()) return result;
        for (String page : stored.split(",")) {
            if (isPinnablePage(page) && !result.contains(page)) result.add(page);
        }
        return result;
    }

    private boolean isPinnedPage(String page) {
        return pinnedPages().contains(page);
    }

    private String pageDisplayName(String page) {
        if (PAGE_KEYBOARD.equals(page)) return "Keyboard";
        if (PAGE_APPEARANCE.equals(page)) return "Appearance";
        if (PAGE_APPEARANCE_COLORS.equals(page)) return "Colors & palettes";
        if (PAGE_APPEARANCE_KEYS.equals(page)) return "Keycap geometry";
        if (PAGE_APPEARANCE_LABELS.equals(page)) return "Key typography";
        if (PAGE_APPEARANCE_HINTS.equals(page)) return "Shift & alternate hints";
        if (PAGE_MOTION.equals(page)) return "Motion lab";
        if (PAGE_MOTION_SHIFT.equals(page)) return "Shift transition";
        if (PAGE_MOTION_FN.equals(page)) return "Fn transition";
        if (PAGE_MOTION_PRESS.equals(page)) return "Keypress response";
        if (PAGE_MOTION_POPUP.equals(page)) return "Character preview";
        if (PAGE_SOUND.equals(page)) return "Sound library";
        if (PAGE_FEEDBACK.equals(page)) return "Touch response";
        if (PAGE_PROFILES.equals(page)) return "Profiles";
        if (PAGE_PRODUCTIVITY.equals(page)) return "Productivity";
        if (PAGE_ACCESSIBILITY.equals(page)) return "Accessibility";
        if (PAGE_READLINE.equals(page)) return "Readline guide";
        if (PAGE_EMACS.equals(page)) return "Emacs guide";
        if (PAGE_VIM.equals(page)) return "Vim guide";
        if (isEmacsChapterPage(page)) return page.substring(PAGE_EMACS_CHAPTER_PREFIX.length());
        if (isReadlineChapterPage(page)) return page.substring(PAGE_READLINE_CHAPTER_PREFIX.length());
        if (isEmacsLessonPage(page)) return guideLessonCommand(page).replace('-', ' ');
        if (isReadlineLessonPage(page)) return guideLessonCommand(page).replace('-', ' ');
        return "System";
    }

    private void togglePinnedPage(String page) {
        ArrayList<String> pages = new ArrayList<String>(pinnedPages());
        if (pages.contains(page)) pages.remove(page);
        else if (pages.size() < 8) pages.add(page);
        else {
            Toast.makeText(this, "You can pin up to eight settings shortcuts.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder encoded = new StringBuilder();
        for (String value : pages) {
            if (encoded.length() > 0) encoded.append(',');
            encoded.append(value);
        }
        prefs.edit().putString("soulkeys_pinned_pages", encoded.toString()).apply();
    }

    private void addPageHeader(LinearLayout root, String title, String subtitle) {
        LinearLayout headingRow = new LinearLayout(this);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text(title, 27, textColor());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headingRow.addView(heading, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        if (isPinnablePage(currentPage)) {
            boolean pinned = isPinnedPage(currentPage);
            Button pin = action(pinned ? "★ Pinned" : "☆ Pin", pinned, view -> {
                String page = currentPage;
                togglePinnedPage(page);
                renderPage(page);
            });
            pin.setTextSize(11);
            pin.setPadding(dp(8), 0, dp(8), 0);
            headingRow.addView(pin, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(40)));
        }
        root.addView(headingRow);

        TextView details = text(subtitle, 13, mutedColor());
        details.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailsParams.topMargin = dp(5);
        detailsParams.bottomMargin = dp(7);
        root.addView(details, detailsParams);
    }


    private interface FilterAction {
        void choose(String value);
    }

    private void addFilterChips(LinearLayout parent, String[] values,
            String selected, FilterAction action) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String value : values) {
            Button chip = new Button(this);
            boolean active = value.equals(selected);
            chip.setText(value);
            chip.setAllCaps(false);
            chip.setTextSize(12);
            chip.setMinHeight(dp(48));
            chip.setMinimumHeight(dp(48));
            chip.setPadding(dp(14), 0, dp(14), 0);
            styleSettingsButton(chip, active, 20);
            chip.setOnClickListener(view -> action.choose(value));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(48));
            params.rightMargin = dp(7);
            chips.addView(chip, params);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        scrollParams.topMargin = dp(10);
        parent.addView(scroll, scrollParams);
    }

    private String paletteGroup(String id) {
        if (id.startsWith("phosphor")) return "Phosphor";
        if (id.startsWith("catppuccin")) return "Catppuccin";
        if (id.startsWith("dracula")) return "Dracula";
        if (id.startsWith("tokyo")) return "Tokyo Night";
        return "More";
    }

    private void addPaletteGrid(LinearLayout parent) {
        String[][] palettes = {
            {"phosphor","Phosphor"},{"phosphor-dim","Phosphor Dim"},
            {"phosphor-amber","Phosphor Amber"},{"phosphor-ice","Phosphor Ice"},
            {"phosphor-violet","Phosphor Violet"},{"phosphor-rose","Phosphor Rose"},
            {"phosphor-cyan","Phosphor Cyan"},{"phosphor-mint","Phosphor Mint"},
            {"phosphor-red","Phosphor Red"},{"phosphor-high-contrast","Phosphor High Contrast"},
            {"catppuccin-latte","Latte"},{"catppuccin-frappe","Frappé"},
            {"catppuccin-macchiato","Macchiato"},{"catppuccin-mocha","Mocha"},
            {"dracula","Dracula"},{"dracula-soft","Dracula Soft"},
            {"dracula-alucard","Dracula Alucard"},{"tokyo-night","Tokyo Night"},
            {"tokyo-storm","Tokyo Storm"},{"tokyo-moon","Tokyo Moon"},
            {"tokyo-day","Tokyo Day"},{"everforest-dark","Everforest Dark"},
            {"everforest-medium","Everforest Medium"},{"everforest-light","Everforest Light"},
            {"gruvbox-dark","Gruvbox Dark"},{"gruvbox-light","Gruvbox Light"},
            {"nord","Nord"},{"rose-pine","Rosé Pine"},{"rose-pine-moon","Rosé Pine Moon"},
            {"kanagawa-wave","Kanagawa Wave"},{"kanagawa-dragon","Kanagawa Dragon"},
            {"kanagawa-lotus","Kanagawa Lotus"},{"one-dark","One Dark"},
            {"solarized-dark","Solarized Dark"},{"solarized-light","Solarized Light"},
            {"monokai-pro","Monokai Pro"},{"github-dark","GitHub Dark"},
            {"github-light","GitHub Light"},{"ayu-dark","Ayu Dark"},
            {"ayu-mirage","Ayu Mirage"},{"ayu-light","Ayu Light"},
            {"material-ocean","Material Ocean"},{"amber","Terminal Amber"},
            {"mono","Monochrome"}
        };

        LinearLayout row = null;
        int column = 0;
        for (String[] palette : palettes) {
            String id = palette[0];
            if (!"All".equals(appearanceFilter)
                    && !paletteGroup(id).equals(appearanceFilter)) continue;

            if (row == null || column == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = dp(7);
                parent.addView(row, rowParams);
            }

            boolean selected = id.equals(currentTheme());
            Button tile = new Button(this);
            tile.setAllCaps(false);
            tile.setTextSize(12);
            tile.setGravity(Gravity.CENTER);
            tile.setMinHeight(dp(58));
            tile.setMinimumHeight(dp(58));
            tile.setPadding(dp(5), dp(6), dp(5), dp(6));
            tile.setText(palette[1] + (selected ? "\n✓ Selected" : ""));
            styleSettingsButton(tile,
                    SoulKeysTheme.background(id), SoulKeysTheme.pressedBackground(id),
                    SoulKeysTheme.text(id, FALLBACK_TEXT),
                    selected ? SoulKeysTheme.accent(id) : SoulKeysTheme.functionBackground(id),
                    13);
            tile.setContentDescription(palette[1] + (selected ? ", selected" : ""));
            tile.setOnClickListener(view -> {
                prefs.edit().putString("soulkeys_theme", id).apply();
                renderPage(currentPage);
            });

            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, dp(64), 1.0f);
            tileParams.leftMargin = dp(3);
            tileParams.rightMargin = dp(3);
            row.addView(tile, tileParams);
            column = (column + 1) % 2;
        }
        if (row != null && column == 1) {
            View spacer = new View(this);
            row.addView(spacer, new LinearLayout.LayoutParams(0, dp(64), 1.0f));
        }
    }

    private void addOptionTiles(LinearLayout parent, String preference,
            String defaultValue, String[] values, String[] labels) {
        LinearLayout row = null;
        for (int i = 0; i < values.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = dp(7);
                parent.addView(row, rowParams);
            }
            String value = values[i];
            String label = labels[i];
            boolean selected = value.equals(prefs.getString(preference, defaultValue));
            Button tile = new Button(this);
            tile.setAllCaps(false);
            tile.setTextSize(13);
            tile.setText(label + (selected ? "  ✓" : ""));
            styleSettingsButton(tile, selected, 12);
            tile.setMinHeight(dp(52));
            tile.setMinimumHeight(dp(52));
            tile.setPadding(dp(8), dp(7), dp(8), dp(7));
            tile.setContentDescription(label + (selected ? ", selected" : ""));
            tile.setOnClickListener(view -> {
                prefs.edit().putString(preference, value).apply();
                renderPage(currentPage);
            });
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, dp(54), 1.0f);
            tileParams.leftMargin = dp(3);
            tileParams.rightMargin = dp(3);
            row.addView(tile, tileParams);
        }
        if (values.length % 2 != 0 && row != null) {
            View spacer = new View(this);
            row.addView(spacer, new LinearLayout.LayoutParams(0, dp(54), 1.0f));
        }
    }

    private String soundCategoryForPack(String pack) {
        if ("gboard".equals(pack)) return "System";
        if ("sine".equals(pack) || "sawtooth".equals(pack) || "square".equals(pack)
                || "triangle".equals(pack) || "pentatonic".equals(pack)
                || "wholetone".equals(pack)) return "Synthesized";
        if ("akko-lavenders".equals(pack) || pack.startsWith("cherrymx-")
                || "kailh-box-white".equals(pack) || "razer-green".equals(pack)
                || "tealios-v2".equals(pack) || "trust-gxt-865".equals(pack)) {
            return "Mechanical";
        }
        return "Classic";
    }

    private String selectedMotionStyle() {
        if ("soulkeys_shift_animation".equals(motionDemoKind)
                || "soulkeys_fn_animation".equals(motionDemoKind)) {
            return prefs.getString(motionDemoKind, "morph");
        }
        if ("soulkeys_popup_animation".equals(motionDemoKind)) {
            return prefs.getString(motionDemoKind, "bounce");
        }
        return prefs.getString("soulkeys_press_animation", "spring");
    }

    private void addKeyboardStatus(LinearLayout root) {
        String defaultIme = null;
        String enabledImes = null;
        try {
            defaultIme = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
            enabledImes = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.ENABLED_INPUT_METHODS);
        } catch (SecurityException error) {
            Log.w(TAG, "Could not read enabled input-method state", error);
        }
        boolean selected = defaultIme != null && defaultIme.contains(getPackageName());
        boolean enabled = enabledImes != null && enabledImes.contains(getPackageName());
        String status = selected ? "Selected as your current keyboard"
                : (enabled ? "Enabled, but not selected" : "Not enabled yet");

        LinearLayout card = section(root, "Keyboard status", status);
        Button manage = action("Manage keyboards", true, view -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (android.content.ActivityNotFoundException ignored) {
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            }
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(12);
        card.addView(manage, params);
    }


    private void addDeckTile(LinearLayout row, String index, String title,
            String detail, String summary, String destination) {
        LinearLayout tile = column();
        tile.setPadding(dp(14), dp(13), dp(14), dp(13));
        tile.setBackground(surface(panelColor(), 18));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(title + ". " + detail + ". " + summary);

        TextView code = text(index + "  /  MODULE", 9, accentColor());
        code.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        tile.addView(code);

        TextView name = text(title, 17, textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = dp(8);
        tile.addView(name, nameParams);

        TextView description = text(detail, 11, mutedColor());
        description.setMaxLines(2);
        description.setLineSpacing(dp(1), 1.0f);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(3);
        tile.addView(description, detailParams);

        TextView state = text(summary, 10, accentColor());
        state.setSingleLine(true);
        state.setEllipsize(android.text.TextUtils.TruncateAt.END);
        state.setTag("summary:" + destination);
        LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stateParams.topMargin = dp(8);
        tile.addView(state, stateParams);

        tile.setOnClickListener(view -> openPage(destination));
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                0, dp(128), 1.0f);
        tileParams.rightMargin = dp(4);
        tileParams.leftMargin = dp(4);
        row.addView(tile, tileParams);
    }

    private void refreshKeyboardStatus() {
        String defaultIme = null;
        String enabledImes = null;
        try {
            defaultIme = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
            enabledImes = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.ENABLED_INPUT_METHODS);
        } catch (SecurityException error) {
            Log.w(TAG, "Could not refresh enabled input-method state", error);
        }
        keyboardSelected = defaultIme != null && defaultIme.contains(getPackageName());
        keyboardEnabled = enabledImes != null && enabledImes.contains(getPackageName());
    }

    private String keyboardStatusTitle() {
        return keyboardSelected ? "ACTIVE  /  CURRENT INPUT"
                : (keyboardEnabled ? "READY  /  NOT SELECTED" : "SETUP REQUIRED");
    }

    private String keyboardStatusDetail() {
        return keyboardSelected ? "SoulKeys is handling your text input."
                : (keyboardEnabled ? "Choose SoulKeys from Android's keyboard switcher."
                        : "Enable SoulKeys before using it to type.");
    }

    private void addDeckStatus(LinearLayout root) {
        refreshKeyboardStatus();

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(12), dp(12));
        card.setBackground(surface(panelColor(), 17));

        TextView indicator = text(keyboardSelected ? "●" : "○", 19,
                keyboardSelected ? accentColor() : mutedColor());
        indicator.setTag("deck:indicator");
        card.addView(indicator, new LinearLayout.LayoutParams(dp(30),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout labels = column();
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        labelParams.leftMargin = dp(7);
        labelParams.rightMargin = dp(8);
        card.addView(labels, labelParams);

        TextView state = text(keyboardStatusTitle(), 10,
                keyboardSelected ? accentColor() : textColor());
        state.setTag("deck:status");
        state.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        labels.addView(state);
        TextView explanation = text(keyboardStatusDetail(), 11, mutedColor());
        explanation.setTag("deck:detail");
        LinearLayout.LayoutParams explanationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        explanationParams.topMargin = dp(3);
        labels.addView(explanation, explanationParams);

        Button manage = action("Manage", false, view -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (android.content.ActivityNotFoundException ignored) {
                startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
            }
        });
        card.addView(manage, new LinearLayout.LayoutParams(dp(92), dp(44)));

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(12);
        root.addView(card, cardParams);
    }
    private void addQuickToggle(LinearLayout parent, String title,
            String preference, boolean fallback) {
        boolean enabled = prefs.getBoolean(preference, fallback);
        Button toggle = action(title + "  ·  " + (enabled ? "ON" : "OFF"),
                enabled, view -> {
                    prefs.edit().putBoolean(preference,
                            !prefs.getBoolean(preference, fallback)).apply();
                    renderPage(PAGE_HOME);
                });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, dp(44), 1.0f);
        params.leftMargin = dp(3);
        params.rightMargin = dp(3);
        parent.addView(toggle, params);
    }

    private void buildHome(LinearLayout root) {
        LinearLayout hero = column();
        hero.setPadding(dp(18), dp(17), dp(18), dp(15));
        GradientDrawable heroSurface = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {panelColor(), pageBackground(), panelColor()});
        heroSurface.setCornerRadius(dp(23));
        hero.setBackground(heroSurface);

        LinearLayout identity = new LinearLayout(this);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("SOULKEYS  /  HOME", 10, accentColor());
        brand.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        identity.addView(brand, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView version = text(installedVersion(), 10, mutedColor());
        version.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        identity.addView(version);
        hero.addView(identity);

        TextView headline = text("Input, with\nintention.", 31, textColor());
        headline.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headline.setLineSpacing(dp(1), 1.0f);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headlineParams.topMargin = dp(14);
        hero.addView(headline, headlineParams);

        TextView subtitle = text("A keyboard is an instrument. This is where you tune it.",
                12, mutedColor());
        subtitle.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(5);
        hero.addView(subtitle, subtitleParams);

        homeSignalView = new ControlDeckView(this);
        LinearLayout.LayoutParams signalParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(154));
        signalParams.topMargin = dp(15);
        hero.addView(homeSignalView, signalParams);

        TextView palette = text("PALETTE  /  " + currentThemeLabel().toUpperCase()
                + "        ENGINE  /  " + currentEditorLabel(), 9, accentColor());
        palette.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams paletteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paletteParams.topMargin = dp(11);
        hero.addView(palette, paletteParams);

        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        root.addView(hero, heroParams);

        addDeckStatus(root);

        Button search = action("⌕   Search settings", false,
                view -> renderPage(PAGE_SEARCH));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        searchParams.topMargin = dp(16);
        root.addView(search, searchParams);

        TextView modules = text("THE INSTRUMENT  /  TEN MODULES", 10, mutedColor());
        modules.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams modulesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(28));
        modulesParams.topMargin = dp(17);
        root.addView(modules, modulesParams);

        LinearLayout firstRow = new LinearLayout(this);
        firstRow.setOrientation(LinearLayout.HORIZONTAL);
        addDeckTile(firstRow, "01", "Keyboard", "Layout, editing engine and screen height.",
                currentEditorLabel(), PAGE_KEYBOARD);
        addDeckTile(firstRow, "02", "Appearance", "Palette, shape, borders and label size.",
                currentThemeLabel(), PAGE_APPEARANCE);
        root.addView(firstRow);

        LinearLayout secondRow = new LinearLayout(this);
        secondRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams secondRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        secondRowParams.topMargin = dp(8);
        addDeckTile(secondRow, "03", "Motion lab", "Four independent animation systems.",
                motionSummary(), PAGE_MOTION);
        addDeckTile(secondRow, "04", "Sound library", "Packs, samples and output level.",
                soundSummary(), PAGE_SOUND);
        root.addView(secondRow, secondRowParams);

        LinearLayout thirdRow = new LinearLayout(this);
        thirdRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams thirdRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        thirdRowParams.topMargin = dp(8);
        addDeckTile(thirdRow, "05", "Touch response", "Haptics and character-preview tuning.",
                feedbackSummary(), PAGE_FEEDBACK);
        addDeckTile(thirdRow, "06", "Profiles", "Save and switch named configurations.",
                SoulKeysProfileStore.list(prefs).size() + " saved", PAGE_PROFILES);
        root.addView(thirdRow, thirdRowParams);

        LinearLayout fourthRow = new LinearLayout(this);
        fourthRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fourthRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fourthRowParams.topMargin = dp(8);
        addDeckTile(fourthRow, "07", "Productivity", "Snippets, text macros and clipboard shelf.",
                "LOCAL  /  PRIVATE", PAGE_PRODUCTIVITY);
        addDeckTile(fourthRow, "08", "System", "Accessibility, backup and diagnostics.",
                "DEVICE  /  CONFIG", PAGE_SYSTEM);
        root.addView(fourthRow, fourthRowParams);

        LinearLayout fifthRow = new LinearLayout(this);
        fifthRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fifthRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fifthRowParams.topMargin = dp(8);
        addDeckTile(fifthRow, "09", "Emacs guide",
                "Learn every built-in binding and practise editing.",
                "COMMAND REFERENCE", PAGE_EMACS);
        addDeckTile(fifthRow, "10", "Readline guide",
                "Learn Readline bindings and practise line editing.",
                "COMMAND REFERENCE", PAGE_READLINE);
        root.addView(fifthRow, fifthRowParams);

        LinearLayout pinned = section(root, "PINNED SETTINGS",
                "Pin any settings page with the star button in its header for quick access here.");
        List<String> savedPins = pinnedPages();
        if (savedPins.isEmpty()) {
            pinned.addView(text("No pinned settings yet.", 12, mutedColor()));
        } else {
            for (String page : savedPins) {
                addPageCard(pinned, "★", pageDisplayName(page),
                        "Pinned shortcut to this settings page.", page, "PINNED  /  QUICK ACCESS");
            }
        }

        LinearLayout quick = section(root, "QUICK CONTROLS",
                "One-tap switches for the settings you change most often.");
        LinearLayout quickFirstRow = new LinearLayout(this);
        quickFirstRow.setOrientation(LinearLayout.HORIZONTAL);
        addQuickToggle(quickFirstRow, "Key sounds", "sound_on", false);
        addQuickToggle(quickFirstRow, "Haptics", "vibrate_on", false);
        quick.addView(quickFirstRow);
        LinearLayout quickSecondRow = new LinearLayout(this);
        quickSecondRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams quickSecondParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        quickSecondParams.topMargin = dp(7);
        addQuickToggle(quickSecondRow, "Character preview",
                "soulkeys_preview_enabled", true);
        addQuickToggle(quickSecondRow, "Reduce motion",
                "soulkeys_reduce_motion", false);
        quick.addView(quickSecondRow, quickSecondParams);

        LinearLayout footer = column();
        footer.setPadding(dp(16), dp(15), dp(16), dp(15));
        footer.setBackground(surface(panelColor(), 18));
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerParams.topMargin = dp(18);
        root.addView(footer, footerParams);

        TextView footerTitle = text("FIELD NOTES  /  FEEDBACK", 10, accentColor());
        footerTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        footer.addView(footerTitle);
        TextView footerDescription = text(
                "Found a fault or have a sharp idea? Send it straight to the project.",
                12, mutedColor());
        LinearLayout.LayoutParams footerDescriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerDescriptionParams.topMargin = dp(5);
        footer.addView(footerDescription, footerDescriptionParams);

        Button report = action("Report a bug  ↗", true, view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues/new?template=bug_report.yml&title=%5BBug%5D%20"));
        LinearLayout.LayoutParams reportParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        reportParams.topMargin = dp(12);
        footer.addView(report, reportParams);

        Button feedback = action("Share an idea or feedback  ↗", false, view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues/new?template=feature_request.yml&title=%5BFeedback%5D%20"));
        LinearLayout.LayoutParams feedbackParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        feedbackParams.topMargin = dp(7);
        footer.addView(feedback, feedbackParams);

        TextView issueLink = text("BROWSE OPEN ISSUES  ↗", 10, mutedColor());
        issueLink.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        issueLink.setGravity(Gravity.CENTER);
        issueLink.setPadding(0, dp(13), 0, dp(2));
        issueLink.setFocusable(true);
        issueLink.setClickable(true);
        issueLink.setOnClickListener(view ->
                openExternal("https://github.com/soulz3r/soulkeys/issues"));
        footer.addView(issueLink);

        TextView signature = text("MADE FOR PEOPLE WHO CARE ABOUT INPUT.", 9, mutedColor());
        signature.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        signature.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams signatureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        signatureParams.topMargin = dp(12);
        root.addView(signature, signatureParams);
    }

    private void openExternal(String address) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
        } catch (android.content.ActivityNotFoundException error) {
            Log.w(TAG, "No browser available for " + address, error);
        }
    }

    private String currentThemeLabel() {
        return currentTheme().startsWith("custom:") ? "Custom palette"
                : currentTheme().replace('-', ' ');
    }

    private String currentEditorLabel() {
        String mode = SoulKeysPreferences.getLegacyEditorMode(prefs);
        if ("readline".equals(mode)) return "READLINE";
        if ("emacs".equals(mode)) return "EMACS";
        if ("vim".equals(mode)) return "VIM  /  NOT ACTIVE";
        return "STANDARD";
    }

    private String motionSummary() {
        return prefs.getString("soulkeys_press_animation", "spring") + " · "
                + prefs.getString("soulkeys_fn_animation", "morph") + " · "
                + prefs.getString("soulkeys_shift_animation", "morph") + " · "
                + prefs.getString("soulkeys_popup_animation", "bounce");
    }

    private String soundSummary() {
        String pack = prefs.getString("soulkeys_sound_pack", "akko-lavenders");
        String packLabel = "akko-lavenders".equals(pack) ? "Akko Lavenders" : pack;
        int volume = Math.max(0, Math.min(100, prefs.getInt("soulkeys_sound_volume", 65)));
        return (prefs.getBoolean("sound_on", false) ? "Enabled" : "Muted")
                + " · " + packLabel + " · " + volume + "%";
    }

    private String feedbackSummary() {
        return (prefs.getBoolean("vibrate_on", false) ? "Haptics on" : "Haptics off")
                + " · " + (prefs.getBoolean("soulkeys_preview_enabled", true)
                        ? "Character preview on" : "Character preview off");
    }

    private void updateHomeSummaries() {
        View decor = getWindow().getDecorView();
        TextView sound = decor.findViewWithTag("summary:" + PAGE_SOUND);
        TextView feedback = decor.findViewWithTag("summary:" + PAGE_FEEDBACK);
        if (sound != null) sound.setText(soundSummary());
        if (feedback != null) feedback.setText(feedbackSummary());

        TextView deckStatus = decor.findViewWithTag("deck:status");
        TextView deckDetail = decor.findViewWithTag("deck:detail");
        TextView deckIndicator = decor.findViewWithTag("deck:indicator");
        if (deckStatus != null) {
            deckStatus.setText(keyboardStatusTitle());
            deckStatus.setTextColor(keyboardSelected ? accentColor() : textColor());
        }
        if (deckDetail != null) deckDetail.setText(keyboardStatusDetail());
        if (deckIndicator != null) {
            deckIndicator.setText(keyboardSelected ? "●" : "○");
            deckIndicator.setTextColor(keyboardSelected ? accentColor() : mutedColor());
        }
    }


    private void showCustomPaletteDialog(String returnPage) {
        String[] labels = {"Key and deck base", "Function key", "Pressed key",
                "Foreground", "Hint text", "Accent", "Cursor"};
        int[] defaults = {
            SoulKeysTheme.background("phosphor"),
            SoulKeysTheme.functionBackground("phosphor"),
            SoulKeysTheme.pressedBackground("phosphor"),
            SoulKeysTheme.text("phosphor", FALLBACK_TEXT),
            SoulKeysTheme.hint("phosphor", FALLBACK_MUTED),
            SoulKeysTheme.accent("phosphor"),
            SoulKeysTheme.cursor("phosphor", FALLBACK_TEXT)
        };
        LinearLayout form = column();
        form.setPadding(dp(4), dp(6), dp(4), dp(2));
        EditText[] fields = new EditText[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView title = text(labels[i], 12, mutedColor());
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            titleParams.topMargin = dp(i == 0 ? 0 : 8);
            form.addView(title, titleParams);
            EditText field = new EditText(this);
            field.setSingleLine(true);
            field.setHint("#RRGGBB");
            field.setText(String.format(java.util.Locale.ROOT, "#%06X", defaults[i] & 0xffffff));
            field.setTextColor(textColor());
            field.setHintTextColor(mutedColor());
            form.addView(field, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            fields[i] = field;
        }
        new AlertDialog.Builder(this)
                .setTitle("Custom keyboard palette")
                .setMessage("Enter seven hexadecimal colors. The palette is stored locally in your settings.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply palette", (dialog, which) -> {
                    StringBuilder encoded = new StringBuilder("custom:");
                    try {
                        for (int i = 0; i < fields.length; i++) {
                            int color = Color.parseColor(fields[i].getText().toString().trim());
                            if (i > 0) encoded.append(',');
                            encoded.append(String.format(java.util.Locale.ROOT,
                                    "#%06X", color & 0xffffff));
                        }
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(this, "Use valid #RRGGBB colors for every field.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!SoulKeysTheme.isValid(encoded.toString())) {
                        Toast.makeText(this, "The custom palette is invalid.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString("soulkeys_theme", encoded.toString()).apply();
                    renderPage(returnPage);
                }).show();
    }

    private void buildAppearance(LinearLayout root) {
        addPageHeader(root, "Appearance",
                "A visual workspace for the keyboard. Preview changes, then open a focused panel to tune each part.");
        addAppearancePreview(root);

        LinearLayout active = section(root, "ACTIVE APPEARANCE",
                "The selected palette and visual settings are applied immediately.");
        active.addView(text("PALETTE  ·  " + currentThemeLabel(), 13, accentColor()));
        active.addView(text("KEYCAPS  ·  "
                + prefs.getString("soulkeys_key_shape", "rounded") + "  /  "
                + prefs.getInt("soulkeys_key_radius", 10) + " dp radius  /  "
                + prefs.getInt("soulkeys_key_gap", 2) + " gap", 12, mutedColor()));
        active.addView(text("TYPE  ·  "
                + prefs.getString("soulkeys_key_font", "system") + "  /  "
                + prefs.getString("soulkeys_key_label_weight", "medium"), 12, mutedColor()));

        addPageCard(root, "◉", "Colors & palettes",
                "Browse the palette library, make a custom palette or apply a complete preset.",
                PAGE_APPEARANCE_COLORS, currentThemeLabel());
        addPageCard(root, "▦", "Keycap geometry",
                "Shape, fill, spacing, borders, function-key contrast and shadow.",
                PAGE_APPEARANCE_KEYS,
                prefs.getString("soulkeys_key_shape", "rounded") + "  ·  "
                        + prefs.getInt("soulkeys_key_radius", 10) + " dp");
        addPageCard(root, "Aa", "Key typography",
                "Typeface, size, weight, alignment, color and label placement.",
                PAGE_APPEARANCE_LABELS,
                prefs.getString("soulkeys_key_font", "system") + "  ·  "
                        + prefs.getInt("soulkeys_key_label_scale", 100) + "%");
        addPageCard(root, "˙", "Shift & alternate hints",
                "Tune the small corner legends independently from primary key labels.",
                PAGE_APPEARANCE_HINTS,
                prefs.getString("soulkeys_hint_font", "system") + "  ·  "
                        + prefs.getInt("soulkeys_hint_scale", 100) + "%");
        addResetButton(root, PAGE_APPEARANCE);
    }

    private void buildAppearanceDetail(LinearLayout root, String page) {
        String title;
        String description;
        if (PAGE_APPEARANCE_COLORS.equals(page)) {
            title = "Colors & palettes";
            description = "Choose the keyboard's color identity and build a palette that belongs to you.";
        } else if (PAGE_APPEARANCE_KEYS.equals(page)) {
            title = "Keycap geometry";
            description = "Shape and separate keycaps without changing their touch targets.";
        } else if (PAGE_APPEARANCE_LABELS.equals(page)) {
            title = "Key typography";
            description = "Tune primary legends independently from their smaller alternate hints.";
        } else {
            title = "Shift & alternate hints";
            description = "Control the small secondary legends shown in key corners.";
        }
        addPageHeader(root, title, description);
        addAppearancePreview(root);

        if (PAGE_APPEARANCE_COLORS.equals(page)) {
            LinearLayout themes = section(root, "COLOR PALETTES",
                    "Browse all 44 built-in palettes. Selection is applied immediately.");
            addFilterChips(themes,
                    new String[] {"All", "Phosphor", "Catppuccin", "Dracula", "Tokyo Night", "More"},
                    appearanceFilter, value -> {
                        appearanceFilter = value;
                        renderPage(PAGE_APPEARANCE_COLORS);
                    });
            addPaletteGrid(themes);

            LinearLayout presets = section(root, "QUICK APPEARANCE PRESETS",
                    "Apply a complete visual starting point, then fine-tune individual settings.");
            presets.addView(action("Minimal", false, view -> applyAppearancePreset("minimal")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
            presets.addView(action("Soft", false, view -> applyAppearancePreset("soft")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
            presets.addView(action("Terminal contrast", false,
                    view -> applyAppearancePreset("terminal")),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));

            LinearLayout custom = section(root, "CUSTOM PALETTE",
                    "Create a local seven-color palette for the keyboard deck, keycaps and labels.");
            custom.addView(action("Edit custom palette", true,
                    view -> showCustomPaletteDialog(PAGE_APPEARANCE_COLORS)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
            custom.addView(action("Return to Phosphor", false, view -> {
                prefs.edit().putString("soulkeys_theme", "phosphor").apply();
                renderPage(PAGE_APPEARANCE_COLORS);
            }), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        } else if (PAGE_APPEARANCE_KEYS.equals(page)) {
            LinearLayout geometry = section(root, "KEYCAP GEOMETRY",
                    "Spacing and radius affect appearance only. The underlying hit areas remain unchanged.");
            addSlider(geometry, "Corner radius", "soulkeys_key_radius", 4, 16, 10, " dp");
            addSlider(geometry, "Key separation", "soulkeys_key_gap", 0, 6, 2, " dp");
            addSlider(geometry, "Key outline width", "soulkeys_key_border_width", 0, 3, 0, " dp");
            addOptionTiles(geometry, "soulkeys_key_shape", "rounded",
                    new String[] {"rounded", "square", "pill"},
                    new String[] {"Rounded", "Square", "Pill"});
            addSlider(geometry, "Key shadow depth", "soulkeys_key_shadow", 0, 8, 0, " dp");

            LinearLayout fill = section(root, "KEYCAP FILL",
                    "Choose the surface treatment for primary and function keys.");
            addOptionTiles(fill, "soulkeys_key_fill", "theme",
                    new String[] {"theme", "accent", "function", "custom"},
                    new String[] {"Theme", "Accent", "Function", "Custom"});
            fill.addView(action("Set custom keycap fill", false,
                    view -> promptCustomColor("Custom keycap fill",
                            "soulkeys_key_fill_custom_color", "soulkeys_key_fill",
                            "#202C24", PAGE_APPEARANCE_KEYS)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            addSlider(fill, "Function key emphasis", "soulkeys_function_key_tint",
                    0, 100, 100, "%");
        } else if (PAGE_APPEARANCE_LABELS.equals(page)) {
            LinearLayout typography = section(root, "PRIMARY KEY LABELS",
                    "Choose the typeface used for key legends. System preserves platform symbol fallback.");
            addOptionTiles(typography, "soulkeys_key_font", "system",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Monospace"});
            addSlider(typography, "Primary label size", "soulkeys_key_label_scale",
                    80, 120, 100, "%");
            addOptionTiles(typography, "soulkeys_key_label_weight", "medium",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"});
            addOptionTiles(typography, "soulkeys_key_label_color", "theme",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"});
            typography.addView(action("Set custom key-label color", false,
                    view -> promptKeyLabelColor()),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            addOptionTiles(typography, "soulkeys_key_label_alignment", "center",
                    new String[] {"left", "center", "right"},
                    new String[] {"Left", "Center", "Right"});
            addSlider(typography, "Label opacity", "soulkeys_key_label_opacity",
                    10, 100, 100, "%");
            addSlider(typography, "Vertical label position", "soulkeys_key_label_offset_y",
                    -10, 10, 0, " dp");
        } else {
            LinearLayout hints = section(root, "SECONDARY LEGENDS",
                    "Small shift and alternate characters can use their own type, weight, color and alignment.");
            addOptionTiles(hints, "soulkeys_hint_font", "system",
                    new String[] {"system", "sans", "serif", "monospace"},
                    new String[] {"System", "Sans", "Serif", "Monospace"});
            addOptionTiles(hints, "soulkeys_hint_weight", "regular",
                    new String[] {"regular", "medium", "bold"},
                    new String[] {"Regular", "Medium", "Bold"});
            addOptionTiles(hints, "soulkeys_hint_color", "theme",
                    new String[] {"theme", "accent", "muted", "custom"},
                    new String[] {"Theme", "Accent", "Muted", "Custom"});
            hints.addView(action("Set custom hint color", false,
                    view -> promptHintColor()),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            addOptionTiles(hints, "soulkeys_hint_alignment", "right",
                    new String[] {"left", "right"},
                    new String[] {"Left", "Right"});
            addSlider(hints, "Hint size", "soulkeys_hint_scale", 60, 140, 100, "%");
            addSlider(hints, "Hint opacity", "soulkeys_hint_opacity", 10, 100, 75, "%");
            addSlider(hints, "Horizontal position", "soulkeys_hint_offset_x",
                    -12, 12, 0, " dp");
            addSlider(hints, "Vertical position", "soulkeys_hint_offset_y",
                    -12, 12, 0, " dp");
        }
        addResetButton(root, page);
    }


    private void applyAppearancePreset(String preset) {
        SharedPreferences.Editor editor = prefs.edit();
        if ("minimal".equals(preset)) {
            editor.putString("soulkeys_theme", "mono")
                    .putString("soulkeys_key_shape", "square")
                    .putInt("soulkeys_key_radius", 4)
                    .putInt("soulkeys_key_gap", 2)
                    .putInt("soulkeys_key_shadow", 0)
                    .putInt("soulkeys_key_border_width", 0)
                    .putString("soulkeys_key_font", "system")
                    .putString("soulkeys_key_label_weight", "regular")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_weight", "regular")
                    .putString("soulkeys_hint_color", "muted");
        } else if ("soft".equals(preset)) {
            editor.putString("soulkeys_theme", "catppuccin-mocha")
                    .putString("soulkeys_key_shape", "rounded")
                    .putInt("soulkeys_key_radius", 14)
                    .putInt("soulkeys_key_gap", 3)
                    .putInt("soulkeys_key_shadow", 3)
                    .putInt("soulkeys_key_border_width", 0)
                    .putString("soulkeys_key_font", "sans")
                    .putString("soulkeys_key_label_weight", "medium")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_weight", "regular")
                    .putString("soulkeys_hint_color", "muted");
        } else {
            editor.putString("soulkeys_theme", "phosphor-high-contrast")
                    .putString("soulkeys_key_shape", "square")
                    .putInt("soulkeys_key_radius", 6)
                    .putInt("soulkeys_key_gap", 1)
                    .putInt("soulkeys_key_shadow", 0)
                    .putInt("soulkeys_key_border_width", 1)
                    .putString("soulkeys_key_font", "monospace")
                    .putString("soulkeys_key_label_weight", "bold")
                    .putString("soulkeys_key_label_color", "theme")
                    .putInt("soulkeys_key_label_opacity", 100)
                    .putString("soulkeys_hint_font", "monospace")
                    .putString("soulkeys_hint_weight", "medium")
                    .putString("soulkeys_hint_color", "accent");
        }
        editor.apply();
        renderPage(isAppearancePage(currentPage) ? currentPage : PAGE_APPEARANCE);
    }

    private void buildMotion(LinearLayout root) {
        addPageHeader(root, "Motion lab",
                "Three independent systems. Open one to tune it and see exactly what it does.");

        LinearLayout globalMotion = section(root, "GLOBAL MOTION",
                "Set the overall animation pace or reduce movement across the keyboard.");
        addSlider(globalMotion, "Animation speed", "soulkeys_motion_speed",
                50, 150, 100, "%");
        addToggle(globalMotion, "Reduce motion",
                "Use near-instant keyboard transitions while keeping key state feedback.",
                "soulkeys_reduce_motion", false);

        addPageCard(root, "⇧", "Shift transition",
                "How case changes and corner hints move.",
                PAGE_MOTION_SHIFT, prefs.getString("soulkeys_shift_animation", "morph"));
        addPageCard(root, "●", "Keypress response",
                "The feel of a key going down and returning.",
                PAGE_MOTION_PRESS, prefs.getString("soulkeys_press_animation", "spring"));
        addPageCard(root, "Aa", "Character preview",
                "Entry, exit, direction, scale and movement controls.",
                PAGE_MOTION_POPUP, prefs.getString("soulkeys_preview_entry_animation",
                        prefs.getString("soulkeys_popup_animation", "bounce")));

        addResetButton(root, PAGE_MOTION);
    }

    private void buildMotionDetail(LinearLayout root, String page) {
        String preference;
        String fallback;
        String title;
        String description;
        String[] values;
        String[] labels;
        String speedPreference;
        if (PAGE_MOTION_SHIFT.equals(page)) {
            preference = "soulkeys_shift_animation";
            speedPreference = "soulkeys_shift_speed";
            fallback = "morph";
            title = "Shift transition";
            description = "The small corner hint becomes the main character as Shift changes state.";
            values = new String[] {"morph","flip","cascade","slide","ripple","zoom","off"};
            labels = new String[] {"Hint Morph","Vertical Flip","Cascade","Slide","Ripple","Zoom","Off"};
        } else if (PAGE_MOTION_FN.equals(page)) {
            preference = "soulkeys_fn_animation";
            speedPreference = "soulkeys_fn_speed";
            fallback = "morph";
            title = "Fn layer transition";
            description = "Watch the key labels transform between the typing layer and terminal layer.";
            values = new String[] {"morph","cascade","crossfade","slide","flip","ripple","zoom","dissolve","off"};
            labels = new String[] {"Morph","Cascade","Crossfade","Slide","Vertical Flip","Ripple","Zoom","Dissolve","Off"};
        } else if (PAGE_MOTION_PRESS.equals(page)) {
            preference = "soulkeys_press_animation";
            speedPreference = "soulkeys_press_speed";
            fallback = "spring";
            title = "Keypress response";
            description = "The keycap compresses, reacts and settles. Pick the amount of character it has.";
            values = new String[] {"spring","soft","impact","bounce","glow","pulse","tilt","squish","off"};
            labels = new String[] {"Spring","Soft","Impact","Bounce","Glow","Pulse","Tilt","Squish","Off"};
        } else {
            preference = "soulkeys_popup_animation";
            speedPreference = "soulkeys_popup_speed";
            fallback = "bounce";
            title = "Character preview";
            description = "Tune the character popup, including independent entry and exit motion.";
            values = new String[] {"bounce","soft","elastic","fade","slide","off"};
            labels = new String[] {"Bounce","Soft","Elastic","Fade","Slide","Off"};
        }

        String demoPreference = PAGE_MOTION_POPUP.equals(page)
                ? "soulkeys_preview_entry_animation" : preference;
        String demoFallback = PAGE_MOTION_POPUP.equals(page)
                ? prefs.getString("soulkeys_popup_animation", "bounce") : fallback;
        motionDemoKind = demoPreference;
        addPageHeader(root, title, description);
        LinearLayout timing = section(root, "TRANSITION TIMING",
                "Adjust this motion system independently. Global Motion settings apply as an additional multiplier.");
        addSlider(timing, "System speed", speedPreference, 50, 150, 100, "%");
        if (PAGE_MOTION_POPUP.equals(page)) {
            LinearLayout entry = section(root, "ENTRY ANIMATION",
                    "Choose how the enlarged character enters and updates while moving across keys.");
            addOptionTiles(entry, "soulkeys_preview_entry_animation",
                    prefs.getString("soulkeys_popup_animation", "bounce"),
                    new String[] {"bounce", "soft", "elastic", "fade", "slide", "off"},
                    new String[] {"Bounce", "Soft", "Elastic", "Fade", "Slide", "Off"});
            addSlider(entry, "Entry duration", "soulkeys_preview_entry_duration",
                    60, 400, 210, " ms");
            addOptionTiles(entry, "soulkeys_preview_entry_direction", "up",
                    new String[] {"up", "down", "left", "right", "center"},
                    new String[] {"Up", "Down", "Left", "Right", "Center"});

            LinearLayout exit = section(root, "EXIT ANIMATION",
                    "Exit motion is independent from the entry animation.");
            addOptionTiles(exit, "soulkeys_preview_exit_animation", "fade",
                    new String[] {"bounce", "soft", "elastic", "fade", "slide", "off"},
                    new String[] {"Bounce", "Soft", "Elastic", "Fade", "Slide", "Off"});
            addSlider(exit, "Exit duration", "soulkeys_preview_exit_duration",
                    60, 400, 130, " ms");
            addOptionTiles(exit, "soulkeys_preview_exit_direction", "down",
                    new String[] {"up", "down", "left", "right", "center"},
                    new String[] {"Up", "Down", "Left", "Right", "Center"});
            addOptionTiles(exit, "soulkeys_preview_easing", "system",
                    new String[] {"system", "decelerate", "accelerate", "bounce", "overshoot", "linear"},
                    new String[] {"System", "Decelerate", "Accelerate", "Bounce", "Overshoot", "Linear"});
            LinearLayout intensity = section(root, "MOTION INTENSITY",
                    "Adjust travel distance and scale independently from timing.");
            addSlider(intensity, "Movement intensity", "soulkeys_preview_movement_intensity",
                    0, 200, 100, "%");
            addSlider(intensity, "Scale intensity", "soulkeys_preview_scale_intensity",
                    0, 150, 100, "%");
            section(root, "INTERRUPTION BEHAVIOUR",
                    "A new key press continues from the preview current visual state instead of snapping back to its start.");
        }
        if (PAGE_MOTION_PRESS.equals(page)) {
            addSlider(timing, "Press intensity", "soulkeys_press_intensity",
                    50, 150, 100, "%");
        }
        LinearLayout previewCard = section(root, "LIVE PREVIEW",
                "Tap replay to see the selected transition again.");
        motionPreview = new MotionDemoView(this);
        previewCard.addView(motionPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(156)));
        Button replay = action("Replay animation  ↻", true,
                view -> motionPreview.play(demoPreference,
                        prefs.getString(demoPreference, demoFallback)));
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        replayParams.topMargin = dp(10);
        previewCard.addView(replay, replayParams);
        motionPreview.play(demoPreference, prefs.getString(demoPreference, demoFallback));

        if (!PAGE_MOTION_POPUP.equals(page)) {
            LinearLayout choices = section(root, "CHOOSE A STYLE",
                    "Changes are saved immediately and apply to the keyboard.");
            addOptionTiles(choices, preference, fallback, values, labels);
        }
        addResetButton(root, page);
    }


    private void buildSound(LinearLayout root) {
        addPageHeader(root, "Sound library",
                "Find a sound that feels right, then tune its output.");

        LinearLayout output = section(root, "Sound output",
                "Sound is independent from haptic feedback.");
        addToggle(output, "Enable key sounds",
                "Play a sample on the initial key press, not on every repeat.",
                "sound_on", false);
        addSlider(output, "Output level", "soulkeys_sound_volume",
                0, 100, 65, "%");
        LinearLayout events = section(root, "PER-KEY SOUND EVENTS",
                "Choose which classes of key presses make a sound. The master switch above still overrides all events.");
        addToggle(events, "Printable characters", "Letters, numbers and punctuation.",
                "soulkeys_sound_characters", true);
        addToggle(events, "Space", "Play a sound when Space is pressed.",
                "soulkeys_sound_space", true);
        addToggle(events, "Delete", "Play a sound on Backspace or Delete.",
                "soulkeys_sound_delete", true);
        addToggle(events, "Enter", "Play a sound when Enter is pressed.",
                "soulkeys_sound_enter", true);
        addToggle(events, "Modifiers", "Shift, Ctrl, Alt and Meta keys.",
                "soulkeys_sound_modifiers", true);

        LinearLayout packs = section(root, "Sound packs",
                "Akko Lavenders is selected when no sound pack has been saved. Preview a pack before selecting it.");
        addFilterChips(packs,
                new String[] {"System", "Classic", "Mechanical", "Synthesized"},
                soundFilter, value -> {
                    soundFilter = value;
                    renderPage(PAGE_SOUND);
                });

        if ("System".equals(soundFilter)) {
            chooseSoundPack(packs, "gboard", "Gboard system click");
        } else if ("Classic".equals(soundFilter)) {
            chooseSoundPack(packs, "click", "Click");
            chooseSoundPack(packs, "beep", "Beep");
            chooseSoundPack(packs, "pop", "Pop");
            chooseSoundPack(packs, "nk-creams", "NK Creams");
            chooseSoundPack(packs, "typewriter", "Typewriter");
            chooseSoundPack(packs, "osu", "osu!");
            chooseSoundPack(packs, "hitmarker", "Hitmarker");
            chooseSoundPack(packs, "fist-fight", "Fist Fight");
            chooseSoundPack(packs, "rubber-keys", "Rubber Keys");
            chooseSoundPack(packs, "fart", "Fart");
        } else if ("Mechanical".equals(soundFilter)) {
            chooseSoundPack(packs, "akko-lavenders", "Akko Lavenders");
            chooseSoundPack(packs, "cherrymx-black-abs", "Cherry MX Black ABS");
            chooseSoundPack(packs, "cherrymx-black-pbt", "Cherry MX Black PBT");
            chooseSoundPack(packs, "cherrymx-blue-abs", "Cherry MX Blue ABS");
            chooseSoundPack(packs, "cherrymx-blue-pbt", "Cherry MX Blue PBT");
            chooseSoundPack(packs, "cherrymx-brown-pbt", "Cherry MX Brown PBT");
            chooseSoundPack(packs, "kailh-box-white", "Kailh Box White");
            chooseSoundPack(packs, "razer-green", "Razer Green");
            chooseSoundPack(packs, "tealios-v2", "Tealios V2");
            chooseSoundPack(packs, "trust-gxt-865", "Trust GXT 865");
        } else {
            chooseSoundPack(packs, "sine", "Sine");
            chooseSoundPack(packs, "sawtooth", "Sawtooth");
            chooseSoundPack(packs, "square", "Square");
            chooseSoundPack(packs, "triangle", "Triangle");
            chooseSoundPack(packs, "pentatonic", "Pentatonic");
            chooseSoundPack(packs, "wholetone", "Wholetone");
        }

        addResetButton(root, PAGE_SOUND);
    }


    private void testHapticFeedback() {
        android.os.Vibrator vibrator = (android.os.Vibrator)
                getSystemService(android.content.Context.VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) {
            Toast.makeText(this, "This device does not provide vibration feedback.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        int strength = Math.max(10, Math.min(100,
                prefs.getInt("soulkeys_haptic_strength", 65)));
        long duration = Math.max(8L, Math.min(50L,
                prefs.getInt("soulkeys_haptic_duration", 18)));
        if (Build.VERSION.SDK_INT >= 26) {
            int amplitude = Math.max(1, Math.min(255, Math.round(strength * 2.55f)));
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(duration, amplitude));
        } else {
            vibrator.vibrate(duration);
        }
    }

    private void buildFeedback(LinearLayout root) {
        addPageHeader(root, "Touch response",
                "Tune the physical feedback that accompanies a key press.");

        LinearLayout haptics = section(root, "HAPTIC FEEDBACK",
                "Vibration is independent from sound and visual animation.");
        addToggle(haptics, "Haptic feedback", "Vibrate on the initial key press.",
                "vibrate_on", false);

        LinearLayout preview = section(root, "CHARACTER PREVIEW",
                "The enlarged glyph appears above printable keys only.");
        addToggle(preview, "Show character preview",
                "Display the enlarged character while a key is pressed.",
                "soulkeys_preview_enabled", true);
        addSlider(preview, "Character size", "soulkeys_preview_size",
                20, 34, 26, " sp");
        addSlider(preview, "Minimum visibility", "soulkeys_preview_duration",
                120, 360, 180, " ms");

        LinearLayout hapticTune = section(root, "HAPTIC TUNING",
                "Adjust the duration and amplitude of each initial keypress vibration.");
        addSlider(hapticTune, "Haptic strength", "soulkeys_haptic_strength",
                10, 100, 65, "%");
        addSlider(hapticTune, "Haptic duration", "soulkeys_haptic_duration",
                8, 50, 18, " ms");
        Button testHaptic = action("Test haptic feedback", false,
                view -> testHapticFeedback());
        LinearLayout.LayoutParams testHapticParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        testHapticParams.topMargin = dp(10);
        hapticTune.addView(testHaptic, testHapticParams);

        LinearLayout previewAppearance = section(root, "PREVIEW APPEARANCE",
                "Customize the popup independently from key labels and keycap appearance.");
        TextView previewDemo = text("a", 28, accentColor());
        previewDemo.setTag("soulkeys-preview-demo");
        previewDemo.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72));
        demoParams.topMargin = dp(10);
        previewAppearance.addView(previewDemo, demoParams);
        stylePreviewDemo(previewDemo);

        addOptionTiles(previewAppearance, "soulkeys_preview_font", "system",
                new String[] {"system", "sans", "serif", "monospace"},
                new String[] {"System", "Sans", "Serif", "Monospace"});
        addOptionTiles(previewAppearance, "soulkeys_preview_weight", "medium",
                new String[] {"regular", "medium", "bold"},
                new String[] {"Regular", "Medium", "Bold"});
        addOptionTiles(previewAppearance, "soulkeys_preview_text_color", "accent",
                new String[] {"accent", "key", "custom"},
                new String[] {"Theme accent", "Key text", "Custom"});
        Button customColor = action("Set custom text color", false,
                view -> promptPreviewTextColor());
        LinearLayout.LayoutParams customColorParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        customColorParams.topMargin = dp(8);
        previewAppearance.addView(customColor, customColorParams);
        addOptionTiles(previewAppearance, "soulkeys_preview_background", "none",
                new String[] {"none", "solid", "translucent"},
                new String[] {"None", "Solid", "Translucent"});
        addOptionTiles(previewAppearance, "soulkeys_preview_background_color", "surface",
                new String[] {"surface", "key", "accent"},
                new String[] {"Surface", "Key", "Accent"});
        addOptionTiles(previewAppearance, "soulkeys_preview_shape", "rounded",
                new String[] {"rounded", "pill", "square", "keycap"},
                new String[] {"Rounded", "Pill", "Square", "Keycap"});
        addSlider(previewAppearance, "Corner radius", "soulkeys_preview_radius", 0, 24, 8, " dp");
        addSlider(previewAppearance, "Inner padding", "soulkeys_preview_padding", 0, 16, 5, " dp");
        addSlider(previewAppearance, "Border width", "soulkeys_preview_border_width", 0, 3, 0, " dp");
        addSlider(previewAppearance, "Opacity", "soulkeys_preview_opacity", 20, 100, 100, "%");
        addSlider(previewAppearance, "Shadow depth", "soulkeys_preview_shadow",
                0, 12, 0, " dp");

        LinearLayout previewPosition = section(root, "PREVIEW POSITION & SIZE",
                "Positioning only moves the popup surface. It never changes key hitboxes.");
        addOptionTiles(previewPosition, "soulkeys_preview_position", "above_key",
                new String[] {"above_key", "centered"},
                new String[] {"Above pressed key", "Centered above keyboard"});
        addSlider(previewPosition, "Minimum width (0 = automatic)", "soulkeys_preview_width",
                0, 96, 0, " dp");
        addSlider(previewPosition, "Popup height", "soulkeys_preview_height", 32, 72, 44, " dp");
        addSlider(previewPosition, "Horizontal offset", "soulkeys_preview_offset_x",
                -48, 48, 0, " dp");
        addSlider(previewPosition, "Vertical offset", "soulkeys_preview_offset_y",
                -48, 48, 0, " dp");

        LinearLayout previewBehavior = section(root, "PREVIEW BEHAVIOUR",
                "Control special-key previews and how long the popup stays visible.");
        addToggle(previewBehavior, "Preview special keys",
                "Allow short text labels such as Tab and Esc. Modifier-only keys stay excluded.",
                "soulkeys_preview_special_keys", false);
        addToggle(previewBehavior, "Keep preview visible while holding",
                "Keep the preview open during a long press; maximum visibility starts after release.",
                "soulkeys_preview_hold_visible", true);
        addSlider(previewBehavior, "Maximum visibility", "soulkeys_preview_max_duration",
                200, 2000, 900, " ms");
        addSlider(previewBehavior, "Hide delay", "soulkeys_preview_hide_delay",
                0, 300, 0, " ms");

        addResetButton(root, PAGE_FEEDBACK);
    }

    private void stylePreviewDemo(TextView demo) {
        if (demo == null) return;
        String font = prefs.getString("soulkeys_preview_font", "system");
        String family = "monospace".equals(font) ? "monospace"
                : ("serif".equals(font) ? "serif" : "sans-serif");
        String weight = prefs.getString("soulkeys_preview_weight", "medium");
        int style = "regular".equals(weight) ? Typeface.NORMAL : Typeface.BOLD;
        demo.setTypeface(Typeface.create(family, style));
        demo.setTextSize(Math.max(20, Math.min(34, prefs.getInt("soulkeys_preview_size", 26))));
        String textChoice = prefs.getString("soulkeys_preview_text_color", "accent");
        int foreground = accentColor();
        if ("key".equals(textChoice)) foreground = textColor();
        else if ("custom".equals(textChoice)) {
            try {
                foreground = Color.parseColor(
                        prefs.getString("soulkeys_preview_custom_text_color", "#B8E49B"));
            } catch (IllegalArgumentException ignored) {
                foreground = accentColor();
            }
        }
        demo.setTextColor(foreground);
        int opacity = Math.max(20, Math.min(100,
                prefs.getInt("soulkeys_preview_opacity", 100)));
        demo.setAlpha(opacity / 100.0f);
        int demoWidth = SoulKeysPreviewSettings.integer(prefs, "soulkeys_preview_width");
        int demoHeight = SoulKeysPreviewSettings.integer(prefs, "soulkeys_preview_height");
        LinearLayout.LayoutParams demoParams = (LinearLayout.LayoutParams) demo.getLayoutParams();
        if (demoParams != null) {
            demoParams.width = demoWidth > 0 ? dp(demoWidth) : LinearLayout.LayoutParams.WRAP_CONTENT;
            demoParams.height = dp(demoHeight);
            demoParams.gravity = Gravity.CENTER;
            demoParams.leftMargin = dp(Math.max(-48, Math.min(48,
                    prefs.getInt("soulkeys_preview_offset_x", 0))));
            demoParams.topMargin = dp(Math.max(-48, Math.min(48,
                    prefs.getInt("soulkeys_preview_offset_y", 0))));
            demo.setLayoutParams(demoParams);
        }
        demo.setMinWidth(dp(44));
        if (Build.VERSION.SDK_INT >= 21) {
            demo.setElevation(dp(SoulKeysPreviewSettings.integer(prefs, "soulkeys_preview_shadow")));
        }
        int padding = dp(Math.max(0, Math.min(16,
                prefs.getInt("soulkeys_preview_padding", 5))));
        demo.setPadding(padding, padding, padding, padding);
        String background = prefs.getString("soulkeys_preview_background", "none");
        if ("none".equals(background)) {
            demo.setBackground(null);
            return;
        }
        String colorChoice = prefs.getString("soulkeys_preview_background_color", "surface");
        int fill = "accent".equals(colorChoice) ? accentColor()
                : ("key".equals(colorChoice) ? pageBackground() : panelColor());
        if ("translucent".equals(background)) fill = (fill & 0x00ffffff) | 0x99000000;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        String kind = prefs.getString("soulkeys_preview_shape", "rounded");
        float radius = dp(Math.max(0, Math.min(24,
                prefs.getInt("soulkeys_preview_radius", 8))));
        if ("pill".equals(kind)) radius = dp(36);
        else if ("square".equals(kind)) radius = 0;
        else if ("keycap".equals(kind)) radius = dp(5);
        shape.setCornerRadius(radius);
        int border = Math.max(0, Math.min(3,
                prefs.getInt("soulkeys_preview_border_width", 0)));
        if (border > 0) shape.setStroke(dp(border), accentColor());
        demo.setBackground(shape);
    }

    private void promptKeyLabelColor() {
        promptCustomColor("Custom key-label color", "soulkeys_key_label_custom_color",
                "soulkeys_key_label_color", "#C6CAD8", PAGE_APPEARANCE_LABELS);
    }

    private void promptHintColor() {
        promptCustomColor("Custom hint color", "soulkeys_hint_custom_color",
                "soulkeys_hint_color", "#777D99", PAGE_APPEARANCE_HINTS);
    }

    private void promptCustomColor(String title, String storageKey, String modeKey,
            String fallback, String page) {
        EditText value = new EditText(this);
        value.setSingleLine(true);
        value.setHint(fallback);
        value.setText(prefs.getString(storageKey, fallback));
        value.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("Enter a six- or eight-digit hexadecimal color, for example " + fallback + ".")
                .setView(value)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Apply", (dialog, which) -> {
                    String color = value.getText().toString().trim();
                    try {
                        Color.parseColor(color);
                        if (!color.matches("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
                            throw new IllegalArgumentException("Invalid hexadecimal color.");
                        }
                        prefs.edit().putString(storageKey,
                                color.toUpperCase(java.util.Locale.ROOT))
                                .putString(modeKey, "custom").apply();
                        renderPage(page);
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(this, "Use #RRGGBB or #AARRGGBB.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void promptPreviewTextColor() {
        EditText value = new EditText(this);
        value.setSingleLine(true);
        value.setHint("#B8E49B");
        value.setText(prefs.getString("soulkeys_preview_custom_text_color", "#B8E49B"));
        value.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        new AlertDialog.Builder(this)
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
                        prefs.edit().putString("soulkeys_preview_custom_text_color",
                                color.toUpperCase(java.util.Locale.ROOT))
                                .putString("soulkeys_preview_text_color", "custom").apply();
                        renderPage(PAGE_FEEDBACK);
                    } catch (IllegalArgumentException error) {
                        Toast.makeText(this, "Use #RRGGBB or #AARRGGBB.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }



    private void addTextHeightSlider(LinearLayout parent, String title, String key) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = text(title, 14, textColor());
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        int initial;
        try {
            initial = Integer.parseInt(prefs.getString(key, "30").replace("%", "").trim());
        } catch (RuntimeException ignored) {
            initial = 30;
        }
        initial = Math.max(20, Math.min(45, initial));
        TextView value = text(initial + "%", 14, accentColor());
        row.addView(value);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(12);
        parent.addView(row, rowParams);

        SeekBar slider = new SeekBar(this);
        slider.setMax(25);
        slider.setProgress(initial - 20);
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(accentColor()));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(accentColor()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText((progress + 20) + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                prefs.edit().putString(key, Integer.toString(bar.getProgress() + 20)).apply();
            }
        });
        parent.addView(slider);
    }

    private Button modeChoice(String label, boolean selected, View.OnClickListener listener) {
        Button choice = action(label + (selected ? "  ✓" : ""), selected, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(7);
        return choice;
    }

    private void buildKeyboard(LinearLayout root) {
        addPageHeader(root, "Keyboard",
                "Configure the active layout, editing engine and independent screen heights.");

        LinearLayout layout = section(root, "KEYBOARD LAYOUT",
                "Choose the physical key arrangement independently from Readline, Emacs or Standard editing.");
        SoulKeysModes.KeyboardLayout selectedLayout =
                SoulKeysPreferences.getKeyboardLayout(prefs);
        layout.addView(modeChoice("Terminal layout",
                selectedLayout == SoulKeysModes.KeyboardLayout.TERMINAL, view -> {
                    SoulKeysPreferences.setKeyboardLayout(
                            prefs, SoulKeysModes.KeyboardLayout.TERMINAL);
                    renderPage(PAGE_KEYBOARD);
                }));
        layout.addView(modeChoice("Standard QWERTY layout",
                selectedLayout == SoulKeysModes.KeyboardLayout.STANDARD, view -> {
                    SoulKeysPreferences.setKeyboardLayout(
                            prefs, SoulKeysModes.KeyboardLayout.STANDARD);
                    renderPage(PAGE_KEYBOARD);
                }));

        LinearLayout engine = section(root, "EDITING ENGINE",
                "Readline is the default editing profile on fresh installs. Standard and Emacs remain selectable.");
        String selected = SoulKeysPreferences.getLegacyEditorMode(prefs);
        engine.addView(modeChoice("Standard editing", "default".equals(selected), view -> {
            SoulKeysPreferences.setEditorEngine(prefs, SoulKeysModes.EditorEngine.STANDARD);
            renderPage(PAGE_KEYBOARD);
        }));
        engine.addView(modeChoice("Readline editing  ·  default", "readline".equals(selected), view -> {
            SoulKeysPreferences.setEditorEngine(prefs, SoulKeysModes.EditorEngine.READLINE);
            renderPage(PAGE_KEYBOARD);
        }));
        engine.addView(modeChoice("Emacs editing", "emacs".equals(selected), view -> {
            SoulKeysPreferences.setEditorEngine(prefs, SoulKeysModes.EditorEngine.EMACS);
            renderPage(PAGE_KEYBOARD);
        }));
        Button vim = modeChoice("Vim modal editing  ·  planned for a future milestone", false, null);
        vim.setEnabled(false);
        vim.setAlpha(0.52f);
        engine.addView(vim);

        LinearLayout modeLine = section(root, "MODE LINE LAYOUT",
                "The full seventh row is the default. Switch to the Spacebar layout for a more compact keyboard.");
        addOptionTiles(modeLine, "soulkeys_mode_line_layout", "seventh",
                new String[] {"seventh", "space"},
                new String[] {"7th row · Full", "Spacebar · Compact"});

        addKeybindingEditor(root);

        LinearLayout learning = section(root, "LEARN THE EDITING MODES",
                "The guides explain the supported commands and show practical workflows.");
        learning.addView(action("Open Readline guide", true,
                view -> renderPage(PAGE_READLINE)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        LinearLayout.LayoutParams emacsGuideParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        emacsGuideParams.topMargin = dp(7);
        learning.addView(action("Open Emacs guide", false,
                view -> renderPage(PAGE_EMACS)), emacsGuideParams);
        LinearLayout.LayoutParams vimGuideParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        vimGuideParams.topMargin = dp(7);
        learning.addView(action("Open Vim guide", false,
                view -> renderPage(PAGE_VIM)), vimGuideParams);

        LinearLayout size = section(root, "KEYBOARD HEIGHT",
                "Portrait and landscape values are independent and saved separately.");
        addTextHeightSlider(size, "Portrait height", "settings_height_portrait");
        addTextHeightSlider(size, "Landscape height", "settings_height_landscape");

        LinearLayout testCard = section(root, "INPUT TEST",
                "Try the current layout and editing engine without leaving the settings console.");
        EditText test = new EditText(this);
        test.setText("Type here. Try Ctrl+A, Ctrl+E, Alt+B and Alt+F.");
        test.setTextColor(textColor());
        test.setHintTextColor(mutedColor());
        test.setTextSize(15);
        test.setMinLines(3);
        test.setMaxLines(4);
        test.setGravity(Gravity.TOP | Gravity.START);
        test.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        test.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NONE
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        test.setPadding(dp(14), dp(12), dp(14), dp(12));
        test.setBackground(surface(SoulKeysTheme.functionBackground(currentTheme()), 14));
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        testParams.topMargin = dp(10);
        testCard.addView(test, testParams);

        LinearLayout repeat = section(root, "KEY REPEAT",
                "Printable keys repeat while held. Modifier keys do not repeat, and sounds play only on initial key-down.");
        addSlider(repeat, "Initial repeat delay", "soulkeys_repeat_start_delay",
                200, 800, 400, " ms");
        addSlider(repeat, "Repeat interval", "soulkeys_repeat_interval",
                25, 120, 50, " ms");
        repeat.addView(text("Timing changes apply when the keyboard is reopened.",
                12, mutedColor()));
        addResetButton(root, PAGE_KEYBOARD);
    }

    private void addKeybindingEditor(LinearLayout root) {
        LinearLayout bindings = section(root, "EMACS KEYBINDINGS",
                "Custom bindings override the built-in Emacs map and are saved with profiles. Multi-key prefixes are shown in the Emacs guide.");
        TextView presetSummary = text(
                "The Emacs guide lists every built-in shortcut, explains each command, and includes practical exercises. Custom bindings are resolved by the same dispatcher.",
                12, mutedColor());
        presetSummary.setPadding(dp(2), dp(4), dp(2), dp(10));
        bindings.addView(presetSummary);

        java.util.Map<String, String> custom =
                SoulKeysKeymapStore.customBindings(prefs);
        if (custom.isEmpty()) {
            TextView empty = text("No custom overrides. The selected editing engine uses its built-in bindings.",
                    13, mutedColor());
            bindings.addView(empty);
        } else {
            for (java.util.Map.Entry<String, String> entry : custom.entrySet()) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(10), dp(3), dp(5), dp(3));
                row.setBackground(surface(panelColor(), 10));
                TextView mapping = text(entry.getKey() + "  →  " + entry.getValue(),
                        13, textColor());
                mapping.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
                row.addView(mapping, new LinearLayout.LayoutParams(0, dp(42), 1.0f));
                Button remove = action("Remove", false, view -> {
                    SoulKeysKeymapStore.removeBinding(prefs, entry.getKey());
                    renderPage(PAGE_KEYBOARD);
                });
                row.addView(remove, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = dp(6);
                bindings.addView(row, rowParams);
            }
        }

        Button add = action("＋  Add or change binding", true,
                view -> promptForKeyBinding());
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        addParams.topMargin = dp(10);
        bindings.addView(add, addParams);
        Button reset = action("Reset to Emacs preset", false, view -> {
            SoulKeysKeymapStore.resetToPreset(prefs);
            renderPage(PAGE_KEYBOARD);
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        resetParams.topMargin = dp(6);
        bindings.addView(reset, resetParams);
    }

    private void promptForKeyBinding() {
        EditText shortcut = new EditText(this);
        shortcut.setSingleLine(true);
        shortcut.setHint("C-b, M-f, or C-x C-x");
        shortcut.setTextColor(textColor());
        shortcut.setHintTextColor(mutedColor());
        shortcut.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        LinearLayout form = column();
        form.setPadding(dp(4), dp(6), dp(4), dp(2));
        form.addView(shortcut);
        new AlertDialog.Builder(this)
                .setTitle("Choose a shortcut")
                .setMessage("Use C- for Ctrl, M- for Alt/Meta, and separate prefix chords with spaces. Up to three chords are supported.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Choose command", (dialog, which) -> {
                    String normalized = SoulKeysKeymap.normalizeShortcut(
                            shortcut.getText().toString());
                    if (normalized == null) {
                        Toast.makeText(this, "Use a shortcut such as C-b or C-x C-x.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    String conflict = SoulKeysKeymap.bindingConflict(
                            SoulKeysKeymapStore.customBindings(prefs), normalized);
                    if (conflict != null) {
                        Toast.makeText(this, conflict, Toast.LENGTH_LONG).show();
                        return;
                    }
                    String[] commands = SoulKeysKeymap.commands().toArray(new String[0]);
                    new AlertDialog.Builder(this)
                            .setTitle(normalized + "  →")
                            .setItems(commands, (choice, selected) -> {
                                String command = commands[selected];
                                if (!SoulKeysKeymapStore.setBinding(prefs, normalized, command)) {
                                    Toast.makeText(this,
                                            "Could not save the binding. Check the shortcut, command and prefix conflicts.",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                renderPage(PAGE_KEYBOARD);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                })
                .show();
    }


    private void promptForProfile() {
        LinearLayout form = column();
        form.setPadding(dp(4), dp(6), dp(4), dp(2));
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("Profile name");
        name.setTextColor(textColor());
        name.setHintTextColor(mutedColor());
        form.addView(name);
        new AlertDialog.Builder(this)
                .setTitle("Save current configuration")
                .setMessage("Create a local profile with the current keyboard, appearance, motion and feedback settings.")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String profileName = name.getText().toString().trim();
                    if (profileName.isEmpty()) {
                        Toast.makeText(this, "Enter a profile name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = SoulKeysProfileStore.createId(profileName, prefs);
                    SoulKeysProfile profile = SoulKeysProfileStore.capture(prefs, id, profileName);
                    SoulKeysProfileStore.save(prefs, profile);
                    SoulKeysProfileStore.apply(prefs, profile);
                    renderPage(PAGE_PROFILES);
                })
                .show();
    }

    private void confirmDeleteProfile(SoulKeysProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle("Delete " + profile.getName() + "?")
                .setMessage("This removes the saved profile. Your current keyboard settings will not change.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    SoulKeysProfileStore.delete(prefs, profile.getId());
                    renderPage(PAGE_PROFILES);
                })
                .show();
    }

    private void showProfileNameDialog(SoulKeysProfile profile, boolean duplicate) {
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setTextColor(textColor());
        name.setHintTextColor(mutedColor());
        name.setHint("Profile name");
        name.setText(duplicate ? "Copy of " + profile.getName() : profile.getName());
        name.setSelection(name.getText().length());
        new AlertDialog.Builder(this)
                .setTitle(duplicate ? "Duplicate profile" : "Rename profile")
                .setView(name)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(duplicate ? "Duplicate" : "Rename", (dialog, which) -> {
                    String newName = name.getText().toString().trim();
                    if (newName.isEmpty() || newName.length() > 48) {
                        Toast.makeText(this, "Use a profile name between 1 and 48 characters.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = duplicate
                            ? SoulKeysProfileStore.createId(newName, prefs)
                            : profile.getId();
                    HashMap<String, String> values =
                            new HashMap<String, String>(profile.toMap());
                    values.put("id", id);
                    values.put("name", newName);
                    SoulKeysProfileStore.save(prefs, SoulKeysProfile.fromMap(values));
                    renderPage(PAGE_PROFILES);
                }).show();
    }



    private void buildProfiles(LinearLayout root) {
        addPageHeader(root, "Profiles",
                "Save complete local configurations and switch between them without rebuilding every setting.");
        LinearLayout create = section(root, "YOUR CONFIGURATIONS",
                "A profile captures layout, editing engine, portrait and landscape height, appearance, motion, sound and haptics.");
        Button save = action("＋  Save current configuration", true,
                view -> promptForProfile());
        create.addView(save, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        List<SoulKeysProfile> profiles = SoulKeysProfileStore.list(prefs);
        String active = SoulKeysProfileStore.activeId(prefs);
        if (profiles.isEmpty()) {
            LinearLayout empty = section(root, "NO SAVED PROFILES",
                    "Create a profile to keep a named snapshot of your current setup.");
            empty.addView(text("Profiles stay on this device. Nothing is uploaded.",
                    12, mutedColor()));
        }
        for (SoulKeysProfile profile : profiles) {
            LinearLayout card = section(root, profile.getName(),
                    profile.getLayout().storageValue().toUpperCase() + "  ·  "
                    + profile.getEditorEngine().storageValue().toUpperCase()
                    + "  ·  " + profile.getTheme()
                    + "  ·  " + profile.getKeyboardHeightPortraitPercent() + "% / "
                    + profile.getKeyboardHeightLandscapePercent() + "%");
            if (profile.getId().equals(active)) {
                TextView badge = text("ACTIVE PROFILE", 10, accentColor());
                badge.setTypeface(Typeface.create("monospace", Typeface.BOLD));
                card.addView(badge);
            }
            LinearLayout firstActions = new LinearLayout(this);
            firstActions.setOrientation(LinearLayout.HORIZONTAL);
            Button apply = action("Use profile", true, view -> {
                SoulKeysProfileStore.apply(prefs, profile);
                renderPage(PAGE_PROFILES);
            });
            firstActions.addView(apply, new LinearLayout.LayoutParams(
                    0, dp(44), 1.0f));
            Button rename = action("Rename", false,
                    view -> showProfileNameDialog(profile, false));
            LinearLayout.LayoutParams renameParams = new LinearLayout.LayoutParams(
                    0, dp(44), 1.0f);
            renameParams.leftMargin = dp(6);
            firstActions.addView(rename, renameParams);
            Button duplicate = action("Duplicate", false,
                    view -> showProfileNameDialog(profile, true));
            LinearLayout.LayoutParams duplicateParams = new LinearLayout.LayoutParams(
                    0, dp(44), 1.0f);
            duplicateParams.leftMargin = dp(6);
            firstActions.addView(duplicate, duplicateParams);
            LinearLayout.LayoutParams firstActionsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
            firstActionsParams.topMargin = dp(10);
            card.addView(firstActions, firstActionsParams);

            LinearLayout secondActions = new LinearLayout(this);
            secondActions.setOrientation(LinearLayout.HORIZONTAL);
            Button update = action("Overwrite with current settings", false, view -> {
                new AlertDialog.Builder(this)
                        .setTitle("Overwrite " + profile.getName() + "?")
                        .setMessage("Replace this saved snapshot with the current settings.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Overwrite", (dialog, which) -> {
                            SoulKeysProfile updated = SoulKeysProfileStore.capture(
                                    prefs, profile.getId(), profile.getName());
                            SoulKeysProfileStore.save(prefs, updated);
                            SoulKeysProfileStore.apply(prefs, updated);
                            renderPage(PAGE_PROFILES);
                        }).show();
            });
            secondActions.addView(update, new LinearLayout.LayoutParams(
                    0, dp(44), 1.0f));
            Button delete = action("Delete", false, view -> confirmDeleteProfile(profile));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    0, dp(44), 0.55f);
            deleteParams.leftMargin = dp(6);
            secondActions.addView(delete, deleteParams);
            LinearLayout.LayoutParams secondActionsParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
            secondActionsParams.topMargin = dp(6);
            card.addView(secondActions, secondActionsParams);
        }
    }

    private void copyText(String label, String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard == null) {
            Toast.makeText(this, "Clipboard is unavailable.", Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value));
        Toast.makeText(this, "Copied to clipboard.", Toast.LENGTH_SHORT).show();
    }

    private void showTextEntryDialog(String kind, String title) {
        showTextEntryDialog(kind, title, null);
    }

    private void showTextEntryDialog(String kind, String title,
            SoulKeysTextLibrary.Entry existing) {
        LinearLayout form = column();
        form.setPadding(dp(4), dp(6), dp(4), dp(2));
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("Name");
        name.setTextColor(textColor());
        name.setHintTextColor(mutedColor());
        if (existing != null) name.setText(existing.name);
        form.addView(name);
        EditText body = new EditText(this);
        body.setHint("Text or reusable command");
        body.setTextColor(textColor());
        body.setHintTextColor(mutedColor());
        body.setMinLines(4);
        body.setGravity(Gravity.TOP | Gravity.START);
        if (existing != null) body.setText(existing.text);
        form.addView(body);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String value = body.getText().toString();
                    String entryName = name.getText().toString().trim();
                    if (entryName.isEmpty() || value.trim().isEmpty()) {
                        Toast.makeText(this, "A name and some text are required.",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String id = existing == null
                            ? kind + "-" + System.currentTimeMillis() : existing.id;
                    SoulKeysTextLibrary.save(prefs, kind, id, entryName, value);
                    renderPage(PAGE_PRODUCTIVITY);
                }).show();
    }

    private void addTextLibraryEntries(LinearLayout parent, String kind, String emptyMessage) {
        List<SoulKeysTextLibrary.Entry> entries = SoulKeysTextLibrary.list(prefs, kind);
        if (entries.isEmpty()) {
            parent.addView(text(emptyMessage, 12, mutedColor()));
            return;
        }
        for (SoulKeysTextLibrary.Entry entry : entries) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout info = column();
            TextView title = text(entry.name, 14, textColor());
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            info.addView(title);
            String preview = entry.text.replace('\n', ' ');
            if (preview.length() > 74) preview = preview.substring(0, 71) + "…";
            TextView detail = text(preview, 11, mutedColor());
            detail.setMaxLines(2);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            row.addView(info, infoParams);
            info.addView(detail);
            Button edit = action("Edit", false, view ->
                    showTextEntryDialog(kind, "Edit " + entry.name, entry));
            row.addView(edit, new LinearLayout.LayoutParams(dp(62), dp(42)));
            LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(dp(68), dp(42));
            copyParams.leftMargin = dp(5);
            Button copy = action("Copy", false, view -> copyText(entry.name, entry.text));
            row.addView(copy, copyParams);
            Button delete = action("×", false, view -> {
                SoulKeysTextLibrary.delete(prefs, kind, entry.id);
                renderPage(PAGE_PRODUCTIVITY);
            });
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(42), dp(42));
            deleteParams.leftMargin = dp(5);
            row.addView(delete, deleteParams);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = dp(8);
            parent.addView(row, rowParams);
        }
    }

    private void saveClipboardEntry() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()
                || clipboard.getPrimaryClip() == null
                || clipboard.getPrimaryClip().getItemCount() == 0) {
            Toast.makeText(this, "There is no clipboard text to save.", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence value = clipboard.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (value == null || value.toString().trim().isEmpty()) {
            Toast.makeText(this, "The clipboard does not contain text.", Toast.LENGTH_SHORT).show();
            return;
        }
        String id = "clip-" + System.currentTimeMillis();
        String name = "Saved " + java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(new java.util.Date());
        SoulKeysTextLibrary.save(prefs, SoulKeysTextLibrary.CLIPS, id, name, value.toString());
        renderPage(PAGE_PRODUCTIVITY);
    }

    private void buildProductivity(LinearLayout root) {
        addPageHeader(root, "Productivity",
                "Small local tools for reusable text. Clipboard capture is manual and never runs in the background.");
        LinearLayout snippets = section(root, "SNIPPETS",
                "Keep reusable text and copy it into the current editor.");
        snippets.addView(action("＋  New snippet", true, view ->
                showTextEntryDialog(SoulKeysTextLibrary.SNIPPETS, "New snippet")),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        addTextLibraryEntries(snippets, SoulKeysTextLibrary.SNIPPETS, "No snippets saved yet.");

        LinearLayout macros = section(root, "TEXT MACROS",
                "Store longer text templates or command fragments. Copy them when needed.");
        macros.addView(action("＋  New text macro", true, view ->
                showTextEntryDialog(SoulKeysTextLibrary.MACROS, "New text macro")),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        addTextLibraryEntries(macros, SoulKeysTextLibrary.MACROS, "No text macros saved yet.");

        LinearLayout clips = section(root, "LOCAL CLIPBOARD SHELF",
                "Nothing is collected automatically. Save an item explicitly from the current system clipboard.");
        clips.addView(action("＋  Save current clipboard text", false,
                view -> saveClipboardEntry()),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        addTextLibraryEntries(clips, SoulKeysTextLibrary.CLIPS, "No clipboard entries saved.");
    }

    private void launchSettingsExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "soulkeys-settings-" + installedVersion() + ".json");
        startActivityForResult(intent, REQUEST_EXPORT_SETTINGS);
    }

    private void launchSettingsImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_IMPORT_SETTINGS);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQUEST_EXPORT_SETTINGS) {
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new java.io.IOException("Cannot open destination");
                    output.write(SoulKeysSettingsBackup.exportJson(prefs).getBytes("UTF-8"));
                    output.flush();
                }
                Toast.makeText(this, "Settings backup exported.", Toast.LENGTH_SHORT).show();
            } else if (requestCode == REQUEST_IMPORT_SETTINGS) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new java.io.IOException("Cannot open backup");
                    byte[] buffer = new byte[4096];
                    int count;
                    int total = 0;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > 1024 * 1024) {
                            throw new java.io.IOException("Settings backup exceeds the 1 MiB limit");
                        }
                        bytes.write(buffer, 0, count);
                    }
                }
                int imported = SoulKeysSettingsBackup.importJson(
                        prefs, new String(bytes.toByteArray(), "UTF-8"));
                Toast.makeText(this, "Restored " + imported + " settings values.",
                        Toast.LENGTH_LONG).show();
                renderPage(PAGE_SYSTEM);
            }
        } catch (Exception error) {
            Log.w(TAG, "Settings backup operation failed", error);
            Toast.makeText(this, "Settings backup failed: " + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void resetAllSoulKeysSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Reset SoulKeys settings?")
                .setMessage("All appearance, keyboard, motion and feedback preferences will return to defaults. Saved profiles, snippets, macros and the clipboard shelf will be kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", (dialog, which) -> {
                    String[] keys = {
                        SoulKeysPreferences.KEYBOARD_LAYOUT,
                        SoulKeysPreferences.EDITOR_ENGINE,
                        SoulKeysPreferences.LEGACY_EDITOR_MODE,
                        "settings_height_portrait", "settings_height_landscape",
                        "soulkeys_theme", "soulkeys_key_radius", "soulkeys_key_gap",
                        "soulkeys_key_font", "soulkeys_key_label_scale",
                        "soulkeys_key_border_width", "soulkeys_function_key_tint",
                        "soulkeys_shift_animation", "soulkeys_fn_animation",
                        "soulkeys_press_animation", "soulkeys_press_scale",
                        "soulkeys_press_intensity",
                        "soulkeys_popup_animation", "soulkeys_motion_speed", "soulkeys_reduce_motion",
                        "soulkeys_shift_speed", "soulkeys_fn_speed",
                        "soulkeys_press_speed", "soulkeys_popup_speed",
                        "soulkeys_sound_pack", "soulkeys_sound_volume", "sound_on",
                        "soulkeys_active_profile", "soulkeys_pinned_pages", "vibrate_on", "soulkeys_haptic_strength", "soulkeys_haptic_duration",
                        "soulkeys_preview_enabled", "soulkeys_preview_size",
                        "soulkeys_preview_duration"
                    };
                    SharedPreferences.Editor editor = prefs.edit();
                    for (String key : keys) editor.remove(key);
                    SoulKeysPreviewSettings.reset(editor);
                    SoulKeysKeyboardSettings.reset(editor);
                    editor.apply();
                    SoulKeysPreferences.migrate(prefs);
                    SoulKeysPreviewSettings.sanitizePreferences(prefs);
                    SoulKeysKeyboardSettings.sanitizePreferences(prefs);
                    renderPage(PAGE_SYSTEM);
                }).show();
    }

    private void buildAccessibility(LinearLayout root) {
        addPageHeader(root, "Accessibility",
                "Improve readability and reduce visual strain.");
        LinearLayout labels = section(root, "KEY LEGIBILITY",
                "Adjust key labels independently from the enlarged character preview.");
        addSlider(labels, "Key label scale", "soulkeys_key_label_scale",
                80, 120, 100, "%");
        LinearLayout contrast = section(root, "CONTRAST",
                "For stronger separation, choose Phosphor High Contrast or another high-contrast palette in Appearance.");
        contrast.addView(action("Open appearance palettes", false,
                view -> renderPage(PAGE_APPEARANCE)),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        LinearLayout motion = section(root, "MOTION SENSITIVITY",
                "Reduce decorative movement while preserving essential key-state feedback.");
        addToggle(motion, "Reduce motion",
                "Use near-instant transitions across keyboard animation systems.",
                "soulkeys_reduce_motion", false);
        addResetButton(root, PAGE_ACCESSIBILITY);
    }

    private void buildSystem(LinearLayout root) {
        addPageHeader(root, "System",
                "Backup, restore, inspect and reset SoulKeys configuration.");
        LinearLayout backup = section(root, "BACKUP & RESTORE",
                "Export your SoulKeys preferences and saved local data to a JSON file.");
        backup.addView(action("Export settings backup", true,
                view -> launchSettingsExport()),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
        Button importButton = action("Import settings backup", false,
                view -> launchSettingsImport());
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        importParams.topMargin = dp(8);
        backup.addView(importButton, importParams);

        LinearLayout diagnostics = section(root, "DIAGNOSTICS",
                "Useful local information for bug reports. No diagnostic data is uploaded.");
        refreshKeyboardStatus();
        String model = Build.MANUFACTURER + " " + Build.MODEL;
        diagnostics.addView(text("Version  ·  " + installedVersion(), 13, textColor()));
        diagnostics.addView(text("Android  ·  " + Build.VERSION.RELEASE
                + "  /  API " + Build.VERSION.SDK_INT, 13, mutedColor()));
        diagnostics.addView(text("Device  ·  " + model, 13, mutedColor()));
        diagnostics.addView(text("Package  ·  " + getPackageName(), 12, mutedColor()));
        diagnostics.addView(text("Keyboard  ·  "
                + (keyboardSelected ? "Selected" : (keyboardEnabled ? "Enabled" : "Not enabled")),
                13, accentColor()));
        diagnostics.addView(text("Profiles  ·  " + SoulKeysProfileStore.list(prefs).size(),
                13, mutedColor()));
        Button copyDiagnostics = action("Copy diagnostics", false, view -> {
            String report = "SoulKeys " + installedVersion() + "\n"
                    + "Android: " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT + "\n"
                    + "Device: " + model + "\n"
                    + "Package: " + getPackageName() + "\n"
                    + "Keyboard: " + (keyboardSelected ? "Selected"
                            : (keyboardEnabled ? "Enabled" : "Not enabled")) + "\n"
                    + "Layout: " + SoulKeysPreferences.getKeyboardLayout(prefs).storageValue() + "\n"
                    + "Editor: " + SoulKeysPreferences.getEditorEngine(prefs).storageValue() + "\n"
                    + "Theme: " + currentTheme() + "\n"
                    + "Profiles: " + SoulKeysProfileStore.list(prefs).size();
            copyText("SoulKeys diagnostics", report);
        });
        LinearLayout.LayoutParams diagnosticsButtonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        diagnosticsButtonParams.topMargin = dp(8);
        diagnostics.addView(copyDiagnostics, diagnosticsButtonParams);

        LinearLayout privacy = section(root, "PRIVACY",
                "SoulKeys does not require an account or send typing data to a server. Clipboard entries are saved only when you explicitly tap Save.");
        privacy.addView(text("Read the project privacy and licensing notes in the repository.",
                12, mutedColor()));

        LinearLayout accessibility = section(root, "ACCESSIBILITY",
                "Key legibility, contrast and reduced-motion preferences.");
        accessibility.addView(action("Open accessibility settings", false,
                view -> renderPage(PAGE_ACCESSIBILITY)),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        LinearLayout about = section(root, "ABOUT SOULKEYS",
                "A local-first Android keyboard for everyday typing, terminal work and deliberate input.");
        about.addView(text("Version  ·  " + installedVersion(), 13, textColor()));
        about.addView(text("Application  ·  " + getPackageName(), 12, mutedColor()));
        about.addView(text("App source  ·  MIT", 12, mutedColor()));
        about.addView(text("Hacker's Keyboard engine  ·  Apache-2.0", 12, mutedColor()));
        about.addView(text("Monkeytype WAV recordings  ·  GPL-3.0", 12, mutedColor()));
        about.addView(action("Project repository  ↗", false,
                view -> openExternal("https://github.com/soulz3r/soulkeys")),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        Button roadmap = action("Roadmap and architecture  ↗", false,
                view -> openExternal("https://github.com/soulz3r/soulkeys/blob/0.0.8/ROADMAP.md"));
        LinearLayout.LayoutParams roadmapParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        roadmapParams.topMargin = dp(7);
        about.addView(roadmap, roadmapParams);

        LinearLayout reset = section(root, "RESET",
                "Reset active settings without deleting saved profiles, snippets or manually saved clipboard entries.");
        reset.addView(action("Reset all SoulKeys settings", false,
                view -> resetAllSoulKeysSettings()),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)));
    }


    private void addEmacsExample(
            LinearLayout root, String title, String shortcuts, String explanation) {
        LinearLayout card = section(root, title, explanation);
        TextView keys = text(shortcuts, 13, accentColor());
        keys.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        keys.setPadding(dp(2), dp(8), dp(2), dp(2));
        keys.setTextIsSelectable(true);
        card.addView(keys);
    }



    private CharSequence guidePreviewContent(String source) {
        StringBuilder visible = new StringBuilder();
        ArrayList<int[]> selections = new ArrayList<int[]>();
        ArrayList<Integer> cursors = new ArrayList<Integer>();
        int selectionStart = -1;
        for (int i = 0; i < source.length(); i++) {
            char value = source.charAt(i);
            if (value == '[') {
                selectionStart = visible.length();
            } else if (value == ']') {
                if (selectionStart >= 0 && visible.length() > selectionStart) {
                    selections.add(new int[] {selectionStart, visible.length()});
                }
                selectionStart = -1;
            } else if (value == '▏') {
                cursors.add(visible.length());
                if (i + 1 >= source.length() || source.charAt(i + 1) == '\n') {
                    visible.append(' ');
                }
            } else {
                visible.append(value);
            }
        }

        android.text.SpannableString result =
                new android.text.SpannableString(visible.toString());
        for (int[] range : selections) {
            result.setSpan(new android.text.style.BackgroundColorSpan(
                    SoulKeysTheme.pressedBackground(currentTheme())),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new android.text.style.ForegroundColorSpan(accentColor()),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        for (Integer cursor : cursors) {
            if (cursor >= 0 && cursor < result.length()) {
                result.setSpan(new android.text.style.BackgroundColorSpan(accentColor()),
                        cursor, cursor + 1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                result.setSpan(new android.text.style.ForegroundColorSpan(
                        SoulKeysTheme.background(currentTheme())),
                        cursor, cursor + 1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                result.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        cursor, cursor + 1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return result;
    }

    private String guideTouchInstruction(String shortcut) {
        if (shortcut == null || shortcut.trim().length() == 0) {
            return "On-screen: use the shortcut shown by your active custom binding.";
        }
        String[] strokes = shortcut.trim().split("\\s+");
        StringBuilder instruction = new StringBuilder("ON-SCREEN: ");
        for (int i = 0; i < strokes.length; i++) {
            String stroke = strokes[i];
            String modifier = null;
            String key = stroke;
            if (stroke.startsWith("C-")) {
                modifier = "Ctrl";
                key = stroke.substring(2);
            } else if (stroke.startsWith("M-")) {
                modifier = "Alt";
                key = stroke.substring(2);
            }
            if (i > 0) instruction.append("  ·  ");
            if (strokes.length > 1) instruction.append("Step ").append(i + 1).append(": ");
            if (modifier != null) {
                instruction.append("tap ").append(modifier)
                        .append(" once to enable, then tap ").append(key);
            } else {
                instruction.append("tap ").append(key);
            }
            if (i + 1 < strokes.length) instruction.append("; release before the next step");
        }
        if (strokes.length == 1) {
            instruction.append(". Hold the modifier and key together on a hardware keyboard.");
        } else {
            instruction.append(". The sequence is not one long chord.");
        }
        if (instruction.indexOf("Ctrl") >= 0 || instruction.indexOf("Alt") >= 0) {
            instruction.append(" On-screen Ctrl/Alt: tap once to enable, tap again before the target to cancel,")
                    .append(" double-tap to lock, and tap again to unlock.");
        }
        return instruction.toString();
    }

    private ArrayList<String[]> guideShortcutSteps(String shortcut) {
        ArrayList<String[]> result = new ArrayList<String[]>();
        if (shortcut == null || shortcut.trim().isEmpty()) return result;
        String[] chords = shortcut.trim().split("\\s+");
        for (String chord : chords) {
            String rest = chord;
            ArrayList<String> tokens = new ArrayList<String>();
            while (!rest.isEmpty()) {
                if (rest.regionMatches(true, 0, "Ctrl-", 0, 5)) {
                    tokens.add("CTRL");
                    rest = rest.substring(5);
                } else if (rest.regionMatches(true, 0, "Meta-", 0, 5)) {
                    tokens.add("ALT");
                    rest = rest.substring(5);
                } else if (rest.regionMatches(true, 0, "Alt-", 0, 4)) {
                    tokens.add("ALT");
                    rest = rest.substring(4);
                } else if (rest.length() > 2 && rest.charAt(1) == '-') {
                    char modifier = Character.toUpperCase(rest.charAt(0));
                    if (modifier == 'C') tokens.add("CTRL");
                    else if (modifier == 'M' || modifier == 'A') tokens.add("ALT");
                    else break;
                    rest = rest.substring(2);
                } else {
                    break;
                }
            }
            tokens.add(guideKeyLabel(rest));
            result.add(tokens.toArray(new String[0]));
        }
        return result;
    }

    private String guideKeyLabel(String raw) {
        if (raw == null || raw.isEmpty()) return "KEY";
        if ("Backspace".equalsIgnoreCase(raw)) return "BKSP";
        if ("Delete".equalsIgnoreCase(raw)) return "DEL";
        if ("Space".equalsIgnoreCase(raw)) return "SPACE";
        if ("Enter".equalsIgnoreCase(raw) || "Return".equalsIgnoreCase(raw)) return "ENTER";
        if ("Tab".equalsIgnoreCase(raw)) return "TAB";
        if ("Escape".equalsIgnoreCase(raw) || "Esc".equalsIgnoreCase(raw)) return "ESC";
        if ("PageUp".equalsIgnoreCase(raw) || "Page-Up".equalsIgnoreCase(raw)) return "PGUP";
        if ("PageDown".equalsIgnoreCase(raw) || "Page-Down".equalsIgnoreCase(raw)) return "PGDN";
        if ("Left".equalsIgnoreCase(raw)) return "LEFT";
        if ("Right".equalsIgnoreCase(raw)) return "RIGHT";
        if ("Up".equalsIgnoreCase(raw)) return "UP";
        if ("Down".equalsIgnoreCase(raw)) return "DOWN";
        return raw.toUpperCase(java.util.Locale.ROOT);
    }

    private CharSequence guideShortcutKeycaps(String shortcut) {
        ArrayList<String[]> steps = guideShortcutSteps(shortcut);
        if (steps.isEmpty()) return "NO KEYS  ·  POSITION THE CURSOR";
        android.text.SpannableStringBuilder result =
                new android.text.SpannableStringBuilder("TAP  ");
        ArrayList<int[]> ranges = new ArrayList<int[]>();
        for (int i = 0; i < steps.size(); i++) {
            if (i > 0) result.append("   →   ");
            String[] keys = steps.get(i);
            for (int j = 0; j < keys.length; j++) {
                if (j > 0) result.append("  →  ");
                int start = result.length();
                result.append('[').append(keys[j]).append(']');
                ranges.add(new int[] {start, result.length()});
            }
        }
        android.text.SpannableString value =
                new android.text.SpannableString(result);
        for (int[] range : ranges) {
            value.setSpan(new android.text.style.BackgroundColorSpan(
                    SoulKeysTheme.pressedBackground(currentTheme())),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            value.setSpan(new android.text.style.ForegroundColorSpan(
                    SoulKeysTheme.text(currentTheme(), FALLBACK_TEXT)),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            value.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return value;
    }

    private void addGuideQuickStart(LinearLayout root, boolean emacs) {
        LinearLayout demo = section(root,
                emacs ? "TRY YOUR FIRST EMACS COMMAND" : "TRY YOUR FIRST READLINE COMMAND",
                emacs
                        ? "Follow this small kill-ring example. Each step shows what the editor should look like."
                        : "Try Readline Ctrl+W, then restore the removed word with Ctrl+Y.");
        final String[][] steps = emacs
                ? new String[][] {
                    {"START", "Put the cursor just before “quick”.",
                            "The ▏quick brown fox", "No command has run yet.", ""},
                    {"SET MARK", "Tap Ctrl, then Space to save the mark. The cursor stays where it is.",
                            "The ▏quick brown fox", "C-Space saves the anchor; it does not select text yet.", "C-Space"},
                    {"EXTEND REGION", "Tap Alt, then F. Repeat Alt+F once more to move across “quick brown” and extend the region.",
                            "The [quick brown]▏ fox", "M-f moves forward by word; two strokes select both words.", "M-f M-f"},
                    {"KILL THE REGION", "Tap Ctrl, then W. The selected text is removed and saved in the kill ring.",
                            "The ▏ fox\nKILL RING: quick brown", "C-w kills the active region in Emacs mode.", "C-w"},
                    {"YANK IT BACK", "Tap Ctrl, then Y to insert the newest kill-ring entry at the cursor.",
                            "The quick brown▏ fox", "C-y restores the saved text. M-y can rotate to another entry.", "C-y"}
                }
                : new String[][] {
                    {"START", "Place the cursor immediately after “two”.",
                            "one two▏ three", "The cursor is just after the word you want to remove.", ""},
                    {"KILL BACKWARD", "Tap Ctrl once to enable it, then tap W. Readline removes back to the previous whitespace boundary.",
                            "one ▏ three\nKILL RING: two", "C-w removes the word but preserves the surrounding whitespace in Readline.", "C-w"},
                    {"YANK IT BACK", "Tap Ctrl, then Y to restore the text saved by the kill.",
                            "one two▏ three", "C-y inserts the newest kill-ring entry at the cursor.", "C-y"}
                };
        final int[] stepIndex = new int[] {0};
        TextView progress = text("", 10, accentColor());
        progress.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        demo.addView(progress);
        TextView instruction = text("", 13, textColor());
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.topMargin = dp(5);
        demo.addView(instruction, instructionParams);
        TextView keySequence = text("", 11, textColor());
        keySequence.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        keySequence.setPadding(dp(9), dp(7), dp(9), dp(7));
        keySequence.setBackground(surface(panelColor(), 8));
        LinearLayout.LayoutParams keySequenceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        keySequenceParams.topMargin = dp(7);
        demo.addView(keySequence, keySequenceParams);

        TextView stateTitle = text("", 10, mutedColor());
        stateTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams stateTitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stateTitleParams.topMargin = dp(10);
        demo.addView(stateTitle, stateTitleParams);
        TextView editor = text("", 13, textColor());
        editor.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        editor.setPadding(dp(10), dp(10), dp(10), dp(10));
        editor.setBackground(surface(pageBackground(), 10));
        LinearLayout.LayoutParams editorParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        editorParams.topMargin = dp(5);
        demo.addView(editor, editorParams);
        TextView modeLine = text("", 10, accentColor());
        modeLine.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        modeLine.setPadding(dp(9), dp(6), dp(9), dp(6));
        modeLine.setBackground(surface(panelColor(), 8));
        LinearLayout.LayoutParams modeLineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        modeLineParams.topMargin = dp(5);
        demo.addView(modeLine, modeLineParams);

        TextView keyHelp = text("", 11, accentColor());
        LinearLayout.LayoutParams keyHelpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        keyHelpParams.topMargin = dp(6);
        demo.addView(keyHelp, keyHelpParams);

        Runnable update = () -> {
            String[] current = steps[stepIndex[0]];
            progress.setText("STEP " + (stepIndex[0] + 1) + " OF " + steps.length
                    + "  ·  " + current[0]);
            instruction.setText(current[1]);
            keySequence.setText(guideShortcutKeycaps(
                    current.length > 4 ? current[4] : ""));
            stateTitle.setText("EDITOR PREVIEW");
            editor.setText(guidePreviewContent(current[2]));
            String status = "READY";
            if ("SET MARK".equals(current[0])) status = "MARK SET";
            else if ("EXTEND REGION".equals(current[0])) status = "REGION ACTIVE";
            else if ("KILL THE REGION".equals(current[0])
                    || "KILL BACKWARD".equals(current[0])) status = "KILLED";
            else if ("YANK IT BACK".equals(current[0])) status = "YANKED";
            modeLine.setText((emacs ? "EMACS" : "READLINE") + "   " + status);
            keyHelp.setText(current[3]);
        };
        update.run();

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        controlsParams.topMargin = dp(9);
        demo.addView(controls, controlsParams);
        Button[] next = new Button[1];
        next[0] = action("Next step  →", true, view -> {
            stepIndex[0] = (stepIndex[0] + 1) % steps.length;
            update.run();
            next[0].setText(stepIndex[0] == steps.length - 1
                    ? "Restart demo  ↺" : "Next step  →");
        });
        controls.addView(next[0], new LinearLayout.LayoutParams(
                0, dp(42), 1.0f));
        Button reset = action("Start over", false, view -> {
            stepIndex[0] = 0;
            update.run();
            next[0].setText("Next step  →");
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                0, dp(42), 1.0f);
        resetParams.leftMargin = dp(8);
        controls.addView(reset, resetParams);
    }


    private final class GuidePracticeEditText extends EditText {
        private final SoulKeysGuidePractice.Trace trace;
        private boolean inputConnectionOperation;
        private boolean suppressSelectionTracking;
        private int initialSelectionStart;
        private int initialSelectionEnd;
        private boolean firstFocusTouch;
        private boolean firstPracticeTouch = true;

        GuidePracticeEditText(android.content.Context context,
                SoulKeysGuidePractice.Trace trace) {
            super(context);
            this.trace = trace;
        }

        void resetPracticeState(SoulKeysGuidePractice.EditorState state) {
            initialSelectionStart = state.selectionStart;
            initialSelectionEnd = state.selectionEnd;
            firstPracticeTouch = true;
            firstFocusTouch = false;
            suppressSelectionTracking = true;
            setText(state.text);
            setSelection(state.selectionStart, state.selectionEnd);
            trace.reset();
            suppressSelectionTracking = false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event != null && event.getAction() == MotionEvent.ACTION_DOWN
                    && firstPracticeTouch) {
                firstFocusTouch = true;
                suppressSelectionTracking = true;
            }
            boolean handled = super.onTouchEvent(event);
            if (firstFocusTouch && event != null
                    && (event.getAction() == MotionEvent.ACTION_UP
                            || event.getAction() == MotionEvent.ACTION_CANCEL)) {
                setSelection(initialSelectionStart, initialSelectionEnd);
                trace.reset();
                suppressSelectionTracking = false;
                firstFocusTouch = false;
                firstPracticeTouch = false;
            }
            return handled;
        }

        @Override
        protected void onSelectionChanged(int selStart, int selEnd) {
            super.onSelectionChanged(selStart, selEnd);
            // EditText can dispatch virtual callbacks from its superclass constructor,
            // before this subclass receives and stores its trace instance.
            if (trace != null && !suppressSelectionTracking && !inputConnectionOperation) {
                trace.recordExternalSelectionChange();
                notifyPracticeChanged();
            }
        }

        @Override
        protected void onTextChanged(CharSequence text, int start, int lengthBefore,
                int lengthAfter) {
            super.onTextChanged(text, start, lengthBefore, lengthAfter);
            if (!suppressSelectionTracking) notifyPracticeChanged();
        }

        private Runnable practiceChangeListener;

        void setPracticeChangeListener(Runnable listener) {
            practiceChangeListener = listener;
        }

        private void notifyPracticeChanged() {
            if (practiceChangeListener != null) practiceChangeListener.run();
        }

        @Override
        public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
            InputConnection target = super.onCreateInputConnection(outAttrs);
            if (target == null) return null;
            outAttrs.privateImeOptions = "com.soulz3r.soulkeys.GUIDE_PRACTICE";
            return new InputConnectionWrapper(target, false) {
                @Override
                public boolean setSelection(int start, int end) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.setSelection(start, end);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordSelection();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean commitText(CharSequence text, int newCursorPosition) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.commitText(text, newCursorPosition);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean setComposingText(CharSequence text, int newCursorPosition) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.setComposingText(text, newCursorPosition);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean deleteSurroundingText(int beforeLength, int afterLength) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.deleteSurroundingText(beforeLength, afterLength);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean deleteSurroundingTextInCodePoints(
                        int beforeLength, int afterLength) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.deleteSurroundingTextInCodePoints(
                                beforeLength, afterLength);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean sendKeyEvent(KeyEvent event) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.sendKeyEvent(event);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted && event != null && event.getAction() == KeyEvent.ACTION_DOWN) {
                        trace.recordKeyEvent();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }

                @Override
                public boolean performPrivateCommand(
                        String action, android.os.Bundle data) {
                    if ("com.soulz3r.soulkeys.GUIDE_PRACTICE_COMMAND".equals(action)
                            && data != null) {
                        trace.recordCommand(data.getString("command"));
                        return true;
                    }
                    return super.performPrivateCommand(action, data);
                }

                @Override
                public boolean performContextMenuAction(int id) {
                    boolean accepted;
                    inputConnectionOperation = true;
                    try {
                        accepted = super.performContextMenuAction(id);
                    } finally {
                        inputConnectionOperation = false;
                    }
                    if (accepted) {
                        trace.recordTextMutation();
                        notifyPracticeChanged();
                    }
                    return accepted;
                }
            };
        }
    }

    private void addGuideCommandReference(LinearLayout parent, String shortcut,
            String command, String description, String example, boolean emacs) {
        LinearLayout item = column();
        item.setPadding(dp(11), dp(10), dp(11), dp(10));
        item.setBackground(surface(pageBackground(), 12));

        TextView key = text(shortcut, 12, accentColor());
        key.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        item.addView(key);

        TextView name = text(command.replace('-', ' '), 14, textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = dp(2);
        item.addView(name, nameParams);

        TextView summary = text(description, 12, mutedColor());
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = dp(4);
        item.addView(summary, summaryParams);

        TextView sample = text("Example: " + example, 11, mutedColor());
        LinearLayout.LayoutParams sampleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sampleParams.topMargin = dp(5);
        item.addView(sample, sampleParams);

        SoulKeysGuidePreview.Example preview = SoulKeysGuidePreview.forCommand(command);
        TextView gesture = text(guideTouchInstruction(shortcut), 11, accentColor());
        gesture.setPadding(dp(8), dp(7), dp(8), dp(7));
        gesture.setBackground(surface(panelColor(), 9));
        LinearLayout.LayoutParams gestureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gestureParams.topMargin = dp(8);
        item.addView(gesture, gestureParams);

        TextView detail = text(preview.detail, 11, mutedColor());
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(6);
        item.addView(detail, detailParams);

        LinearLayout livePreview = column();
        livePreview.setPadding(dp(9), dp(8), dp(9), dp(8));
        livePreview.setBackground(surface(panelColor(), 10));
        LinearLayout.LayoutParams liveParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        liveParams.topMargin = dp(8);
        item.addView(livePreview, liveParams);

        TextView liveTitle = text("ANIMATED EDITOR PREVIEW", 10, accentColor());
        liveTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        livePreview.addView(liveTitle);

        GuideMotionDemoView animatedPreview =
                new GuideMotionDemoView(this, shortcut, command, preview,
                        emacs ? "EMACS" : "READLINE");
        animatedPreview.setContentDescription(
                "Animated editor demonstration of " + command + " using " + shortcut
                + ". Tap Ctrl or Alt once to enable it; double-tap to lock and tap again to unlock. "
                + "Multi-stroke shortcuts animate each key in order.");
        LinearLayout.LayoutParams animatedPreviewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(190));
        animatedPreviewParams.topMargin = dp(6);
        livePreview.addView(animatedPreview, animatedPreviewParams);

        Button replay = action("Play demo  ▶", true, view -> animatedPreview.play());
        replay.setContentDescription("Play animated example for " + shortcut
                + " " + command);
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(40));
        replayParams.topMargin = dp(7);
        livePreview.addView(replay, replayParams);

        LinearLayout practice = column();
        practice.setPadding(dp(9), dp(9), dp(9), dp(9));
        practice.setBackground(surface(pageBackground(), 10));
        LinearLayout.LayoutParams practiceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        practiceParams.topMargin = dp(9);
        item.addView(practice, practiceParams);

        TextView practiceTitle = text("PRACTICE LAB · REAL SOULKEYS INPUT", 10, accentColor());
        practiceTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        practice.addView(practiceTitle);
        practice.addView(text(
                "Start from the marked cursor or selection and use the actual SoulKeys shortcut. "
                + "The checker observes operations received by this field and verifies the "
                + "resulting text, cursor and selection. Touching or dragging the cursor does "
                + "not count as running the command.",
                11, mutedColor()));

        SoulKeysGuidePractice.Scenario scenario =
                SoulKeysGuidePractice.forCommand(command, emacs, shortcut,
                        preview.before, preview.after);
        SoulKeysGuidePractice.Trace practiceTrace = new SoulKeysGuidePractice.Trace();
        GuidePracticeEditText practiceInput = new GuidePracticeEditText(this, practiceTrace);
        practiceInput.setTextColor(textColor());
        practiceInput.setHintTextColor(mutedColor());
        practiceInput.setTextSize(14);
        practiceInput.setSingleLine(false);
        practiceInput.setMinLines(scenario.before.text.indexOf('\n') >= 0 ? 4 : 2);
        practiceInput.setMaxLines(6);
        practiceInput.setGravity(Gravity.TOP | Gravity.START);
        practiceInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        practiceInput.resetPracticeState(scenario.before);
        practiceInput.setImeOptions(EditorInfo.IME_ACTION_NONE
                | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        practiceInput.setPadding(dp(10), dp(9), dp(10), dp(9));
        practiceInput.setBackground(surface(
                SoulKeysTheme.functionBackground(currentTheme()), 9));
        LinearLayout.LayoutParams practiceInputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        practiceInputParams.topMargin = dp(7);
        practice.addView(practiceInput, practiceInputParams);

        TextView instruction = text("YOUR TASK\n" + scenario.instructions
                + (scenario.isCheckable() ? "" : "\n\nWHY THIS IS GUIDED ONLY\n"
                        + scenario.manualReason),
                12, textColor());
        instruction.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.topMargin = dp(6);
        practice.addView(instruction, instructionParams);

        if (scenario.isCheckable()) {
            TextView expected = text("EXPECTED EDITOR STATE\n"
                    + SoulKeysGuidePractice.describeState(scenario.after), 11, mutedColor());
            expected.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            expected.setPadding(dp(9), dp(8), dp(9), dp(8));
            expected.setBackground(surface(panelColor(), 8));
            LinearLayout.LayoutParams expectedParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            expectedParams.topMargin = dp(7);
            practice.addView(expected, expectedParams);
        }

        TextView relation = text(emacs
                ? SoulKeysGuideCurriculum.readlineRelation(command)
                : SoulKeysGuideCurriculum.emacsRelation(command),
                11, accentColor());
        LinearLayout.LayoutParams relationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        relationParams.topMargin = dp(6);
        practice.addView(relation, relationParams);

        TextView result = text(scenario.isCheckable()
                ? "Ready. Run the shortcut on this field, then check the exercise."
                : "NOT AUTOMATICALLY GRADED · See the explanation above.",
                11, mutedColor());
        result.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams resultParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resultParams.topMargin = dp(7);
        practice.addView(result, resultParams);

        practiceInput.setPracticeChangeListener(() -> {
            result.setText("Practice state changed. Check the exercise when you finish.");
            result.setTextColor(mutedColor());
        });

        LinearLayout practiceActions = new LinearLayout(this);
        practiceActions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams practiceActionsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        practiceActionsParams.topMargin = dp(7);
        practice.addView(practiceActions, practiceActionsParams);
        if (scenario.isCheckable()) {
            Button check = action("Check exercise", true, view -> {
                SoulKeysGuidePractice.CheckResult checkResult =
                        SoulKeysGuidePractice.check(scenario,
                                practiceInput.getText().toString(),
                                practiceInput.getSelectionStart(),
                                practiceInput.getSelectionEnd(),
                                practiceTrace);
                result.setText(checkResult.message);
                result.setTextColor(checkResult.passed() ? accentColor() : mutedColor());
            });
            practiceActions.addView(check, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        } else {
            TextView guided = text("No automatic pass is shown for this exercise.",
                    10, mutedColor());
            guided.setGravity(Gravity.CENTER_VERTICAL);
            practiceActions.addView(guided, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        }

        Button resetPractice = action("Reset exercise", false, view -> {
            practiceInput.resetPracticeState(scenario.before);
            result.setText(scenario.isCheckable()
                    ? "Reset. Start from the marked cursor/selection and use " + shortcut + "."
                    : "Reset. " + scenario.manualReason);
            result.setTextColor(mutedColor());
        });
        LinearLayout.LayoutParams resetPracticeParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT,
                scenario.isCheckable() ? 0.55f : 0.75f);
        resetPracticeParams.leftMargin = dp(7);
        practiceActions.addView(resetPractice, resetPracticeParams);

        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        itemParams.topMargin = dp(6);
        parent.addView(item, itemParams);
    }

    private void addGuidePrefixCard(LinearLayout root, boolean emacs) {
        LinearLayout prefix = section(root, "MULTI-KEY PREFIX: C-x",
                "Ctrl+X starts a sequence. It is not a complete editing command by itself.");
        prefix.addView(text(
                "Press Ctrl+X, release it, then press the next key. SoulKeys keeps the prefix "
                + "pending while it waits for that second key. Ctrl+G cancels a pending sequence. "
                + "The second key determines the operation.",
                12, textColor()));
        TextView before = text("BEFORE  ·  editor is ready for a command", 12, textColor());
        before.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        before.setPadding(dp(8), dp(7), dp(8), dp(7));
        before.setBackground(surface(pageBackground(), 8));
        prefix.addView(before);
        TextView pending = text("C-x  ↓  PREFIX PENDING", 11, accentColor());
        pending.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams pendingParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pendingParams.topMargin = dp(6);
        prefix.addView(pending, pendingParams);
        String continuations = emacs
                ? "C-x C-x  ·  exchange point and mark\\n"
                        + "C-x h  ·  select available buffer\\n"
                        + "C-x u / C-x C-/ / C-x C-_  ·  request undo\\n"
                        + "C-x C-u / C-x C-l  ·  change region case\\n"
                        + "C-x C-o  ·  remove adjacent blank lines\\n"
                        + "C-x C-t  ·  transpose lines"
                : "C-x C-x  ·  exchange point and mark";
        TextView after = text("NEXT KEY OPTIONS\\n" + continuations, 11, textColor());
        after.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        after.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams afterParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        afterParams.topMargin = dp(6);
        after.setBackground(surface(pageBackground(), 8));
        prefix.addView(after, afterParams);
    }


    private boolean isEmacsChapterPage(String page) {
        return page != null && page.startsWith(PAGE_EMACS_CHAPTER_PREFIX);
    }

    private boolean isReadlineChapterPage(String page) {
        return page != null && page.startsWith(PAGE_READLINE_CHAPTER_PREFIX);
    }

    private boolean isEmacsLessonPage(String page) {
        return page != null && page.startsWith(PAGE_EMACS_LESSON_PREFIX);
    }

    private boolean isReadlineLessonPage(String page) {
        return page != null && page.startsWith(PAGE_READLINE_LESSON_PREFIX);
    }

    private boolean isGuideSubPage(String page) {
        return isEmacsChapterPage(page) || isReadlineChapterPage(page)
                || isEmacsLessonPage(page) || isReadlineLessonPage(page);
    }

    private String guideChapterPage(boolean emacs, String category) {
        return (emacs ? PAGE_EMACS_CHAPTER_PREFIX : PAGE_READLINE_CHAPTER_PREFIX)
                + category;
    }

    private String guideLessonPage(boolean emacs, String category, String command) {
        return (emacs ? PAGE_EMACS_LESSON_PREFIX : PAGE_READLINE_LESSON_PREFIX)
                + category + ":" + command;
    }

    private String guideLessonCategory(String page) {
        String prefix = isEmacsLessonPage(page) ? PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(prefix.length(), separator);
    }

    private String guideLessonCommand(String page) {
        String prefix = isEmacsLessonPage(page) ? PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(separator + 1);
    }

    private String guideParentPage(String page) {
        if (isEmacsChapterPage(page)) return PAGE_EMACS;
        if (isEmacsLessonPage(page)) return guideChapterPage(true, guideLessonCategory(page));
        if (isReadlineChapterPage(page)) return PAGE_READLINE;
        if (isReadlineLessonPage(page)) return guideChapterPage(false, guideLessonCategory(page));
        return null;
    }

    private String guideCategoryDescription(String category) {
        if ("Movement".equals(category)) return "Move through characters, lines and the document.";
        if ("Word movement".equals(category)) return "Navigate words, sentences and paragraphs.";
        if ("Document navigation".equals(category)) return "Jump to useful positions in the text.";
        if ("Selection and regions".equals(category)) return "Set marks and work with selected text.";
        if ("Kill ring and deletion".equals(category)
                || "Deletion and kill ring".equals(category)) {
            return "Remove, save, restore and rotate text.";
        }
        if ("Search and history".equals(category)
                || "Search and control".equals(category)) {
            return "Find text, undo supported edits and cancel commands.";
        }
        if ("Text transformation".equals(category)) return "Change case and rearrange text.";
        if ("Insertion and formatting".equals(category)
                || "Insertion and selection".equals(category)) {
            return "Insert characters, format lines and manage selections.";
        }
        if ("Arguments and control".equals(category) || "Arguments".equals(category)) {
            return "Repeat commands and control pending operations.";
        }
        if ("Custom commands".equals(category)) return "Review custom bindings and disabled shortcuts.";
        return "Learn the commands in this part of the editing workflow.";
    }

    private String preferredGuideShortcut(String command, boolean emacs) {
        if ("set-mark".equals(command)) return "C-Space";
        if ("digit-argument".equals(command)) return "M-4";
        if ("goto-line".equals(command)) return "M-g g";
        if ("undo".equals(command) && emacs) return "C-x u";
        if ("newline".equals(command)) return emacs ? "C-Enter" : "C-j";
        if ("quoted-insert".equals(command)) return "C-q";
        return null;
    }

    private ArrayList<String[]> guideLessons(boolean emacs, String category) {
        java.util.LinkedHashMap<String, String[]> unique =
                new java.util.LinkedHashMap<String, String[]>();
        if (emacs) {
            java.util.Map<String, String> bindings =
                    SoulKeysKeymapStore.effectiveBindings(prefs, true);
            for (SoulKeysEmacsGuide.Command command : SoulKeysEmacsGuide.commands(bindings)) {
                if (category != null && !category.equals(command.category)) continue;
                String[] lesson = new String[] {
                        command.shortcut, command.name, command.description, command.example
                };
                String[] existing = unique.get(command.name);
                String preferred = preferredGuideShortcut(command.name, true);
                if (existing == null || (preferred != null
                        && preferred.equals(command.shortcut))) {
                    unique.put(command.name, lesson);
                }
            }
        } else {
            for (SoulKeysReadlineGuide.Command command :
                    SoulKeysReadlineGuide.commands(SoulKeysReadlineKeymap.defaultBindings())) {
                if (category != null && !category.equals(command.category)) continue;
                String[] lesson = new String[] {
                        command.shortcut, command.name, command.description, command.example
                };
                String[] existing = unique.get(command.name);
                String preferred = preferredGuideShortcut(command.name, false);
                if (existing == null || (preferred != null
                        && preferred.equals(command.shortcut))) {
                    unique.put(command.name, lesson);
                }
            }
        }
        return new ArrayList<String[]>(unique.values());
    }

    private ArrayList<String> guideCategories(boolean emacs) {
        return new ArrayList<String>(emacs
                ? SoulKeysEmacsGuide.categories() : SoulKeysReadlineGuide.categories());
    }

    private void addGuideModeActivation(LinearLayout root, boolean emacs) {
        String mode = emacs ? "Emacs" : "Readline";
        LinearLayout activation = section(root, "ACTIVE EDITING PROFILE",
                "Select " + mode + " here, then reopen the keyboard to start a fresh input session.");
        activation.addView(text("Current setting: " + currentEditorLabel(), 13, accentColor()));
        activation.addView(action("Use " + mode + " mode", true, view -> {
            SoulKeysPreferences.setEditorEngine(prefs, emacs
                    ? SoulKeysModes.EditorEngine.EMACS : SoulKeysModes.EditorEngine.READLINE);
            Toast.makeText(this, mode + " selected. Reopen the keyboard to apply it.",
                    Toast.LENGTH_LONG).show();
            renderPage(emacs ? PAGE_EMACS : PAGE_READLINE);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
    }

    private void buildGuideOverview(LinearLayout root, boolean emacs) {
        String mode = emacs ? "Emacs" : "Readline";
        addPageHeader(root, mode + " guide",
                "Learn the editing profile one chapter at a time. Every command opens its own lesson.");

        LinearLayout welcome = section(root, "START WITH THE BASICS",
                "A guided path, not a wall of shortcuts.");
        welcome.addView(text(
                "C- means Ctrl. M- means Meta, which is Alt on SoulKeys. "
                + "For example, M-f means hold or latch Alt, then press F. "
                + "A space between key groups means press them in sequence: C-x C-x is "
                + "Ctrl+X, release, then Ctrl+X again.",
                13, textColor()));
        welcome.addView(text(
                emacs
                        ? "Emacs and Readline share some familiar motions, but not every shortcut "
                                + "means the same thing. Each lesson points out the important differences."
                        : "Readline shares several motions with Emacs. Its deletion rules are different, "
                                + "so each lesson calls out the matching Emacs command and any semantic mismatch.",
                12, mutedColor()));

        if (emacs) addGuidePrefixCard(root, true);

        LinearLayout chapters = section(root, "YOUR LEARNING PATH",
                "Choose a chapter. Inside it, open one command at a time and move through the lessons.");
        ArrayList<String> categories = guideCategories(emacs);
        int chapterNumber = 0;
        for (String category : categories) {
            ArrayList<String[]> lessons = guideLessons(emacs, category);
            if (lessons.isEmpty()) continue;
            chapterNumber++;
            addPageCard(chapters, String.format(java.util.Locale.ROOT, "%02d", chapterNumber),
                    category, guideCategoryDescription(category),
                    guideChapterPage(emacs, category),
                    lessons.size() + (lessons.size() == 1 ? " lesson" : " lessons")
                            + "  ·  OPEN CHAPTER");
        }

        LinearLayout notes = section(root, "HOW LESSONS WORK",
                "Each lesson is a small practice session.");
        notes.addView(text(
                "Read what the command does, watch the animated walkthrough, then try the same "
                + "shortcut in the editable practice field with the active SoulKeys profile. "
                + "Use Check my result and Reset before moving to the next lesson.",
                12, mutedColor()));
        addGuideModeActivation(root, emacs);
    }

    private void buildGuideChapter(LinearLayout root, boolean emacs, String category) {
        ArrayList<String[]> lessons = guideLessons(emacs, category);
        String mode = emacs ? "EMACS" : "READLINE";
        addPageHeader(root, category,
                mode + "  ·  " + lessons.size() + " lessons  ·  "
                        + guideCategoryDescription(category));

        LinearLayout intro = section(root, "CHAPTER OVERVIEW",
                "Work through the lessons in order. Each one has its own example, demo and practice editor.");
        intro.addView(text(guideCategoryDescription(category), 13, textColor()));

        LinearLayout lessonList = section(root, "LESSONS",
                "Open a lesson to see the shortcut, explanation and hands-on exercise.");
        int number = 0;
        for (String[] lesson : lessons) {
            number++;
            String commandTitle = lesson[1].replace('-', ' ');
            addPageCard(lessonList,
                    String.format(java.util.Locale.ROOT, "%02d", number),
                    commandTitle,
                    lesson[2],
                    guideLessonPage(emacs, category, lesson[1]),
                    lesson[0] + "  ·  OPEN LESSON");
        }

        LinearLayout footer = section(root, "KEEP GOING",
                "You can return here at any time without losing your place in the guide.");
        footer.addView(action("Back to " + (emacs ? "Emacs" : "Readline") + " overview",
                false, view -> renderPage(emacs ? PAGE_EMACS : PAGE_READLINE)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
    }

    private String guideLessonTip(boolean emacs, String command) {
        if ("kill-region".equals(command)) {
            return "Important: Emacs C-w kills the active mark-to-point region. It does not mean "
                    + "delete the previous word. Use M-Backspace for backward word deletion.";
        }
        if ("unix-word-rubout".equals(command)) {
            return "Important: Readline C-w deletes backward to the previous whitespace boundary. "
                    + "It is not the Emacs region-kill command.";
        }
        if ("universal-argument".equals(command)) {
            return "Remember: Emacs C-u starts a numeric argument and repeated C-u multiplies it "
                    + "by four. Readline C-u instead deletes from the line start to the cursor.";
        }
        if ("backward-kill-line".equals(command)) {
            return "Remember: Readline C-u removes text from the start of the current line to point. "
                    + "Emacs C-u is a numeric argument, not a line deletion command.";
        }
        if ("rotate-yank".equals(command)) {
            return "M-y only rotates the kill ring immediately after a successful C-y yank. "
                    + "It is not a general-purpose paste-history browser.";
        }
        if ("isearch-forward".equals(command) || "isearch-backward".equals(command)) {
            return "Search needs the host editor to expose the complete text. It is unavailable "
                    + "in protected fields and terminal-owned command buffers.";
        }
        if ("undo".equals(command) || "redo".equals(command)) {
            return "Undo and redo depend on explicit support from the Android editor. "
                    + "An unsupported operation is reported instead of being treated as successful.";
        }
        if ("disabled".equals(command)) {
            return "This binding is disabled by a custom override. Remove that override in "
                    + "Emacs keybinding settings to restore the built-in shortcut.";
        }
        return emacs
                ? "Try the shortcut in the practice field below. The lesson uses the effective "
                        + "binding from your current Emacs keymap."
                : "Try the shortcut in the practice field below. This lesson uses the built-in "
                        + "Readline binding and compares it with the closest Emacs behavior.";
    }

    private void addGuideLessonNavigation(LinearLayout root, boolean emacs,
            String category, ArrayList<String[]> lessons, int currentIndex) {
        LinearLayout navigation = section(root, "LESSON NAVIGATION",
                "Move through this chapter without returning to the overview.");
        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        buttonsParams.topMargin = dp(7);
        navigation.addView(buttons, buttonsParams);

        Button previous = action(currentIndex > 0 ? "‹ Previous" : "‹ Chapter",
                false, view -> {
                    if (currentIndex > 0) {
                        String[] lesson = lessons.get(currentIndex - 1);
                        renderPage(guideLessonPage(emacs, category, lesson[1]));
                    } else {
                        renderPage(guideChapterPage(emacs, category));
                    }
                });
        previous.setTextSize(10);
        buttons.addView(previous, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));

        Button chapter = action("Chapter", false,
                view -> renderPage(guideChapterPage(emacs, category)));
        chapter.setTextSize(10);
        LinearLayout.LayoutParams chapterParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 0.82f);
        chapterParams.leftMargin = dp(5);
        buttons.addView(chapter, chapterParams);

        Button next = action(currentIndex + 1 < lessons.size() ? "Next ›" : "Done ✓",
                true, view -> {
                    if (currentIndex + 1 < lessons.size()) {
                        String[] lesson = lessons.get(currentIndex + 1);
                        renderPage(guideLessonPage(emacs, category, lesson[1]));
                    } else {
                        renderPage(guideChapterPage(emacs, category));
                    }
                });
        next.setTextSize(10);
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f);
        nextParams.leftMargin = dp(5);
        buttons.addView(next, nextParams);
    }

    private void buildGuideLesson(LinearLayout root, boolean emacs,
            String category, String commandName) {
        ArrayList<String[]> lessons = guideLessons(emacs, category);
        int currentIndex = -1;
        String[] selected = null;
        for (int i = 0; i < lessons.size(); i++) {
            if (commandName.equals(lessons.get(i)[1])) {
                currentIndex = i;
                selected = lessons.get(i);
                break;
            }
        }

        String mode = emacs ? "EMACS" : "READLINE";
        if (selected == null) {
            addPageHeader(root, "Lesson unavailable",
                    "This command is no longer present in the active binding list.");
            root.addView(action("Return to chapter", true,
                    view -> renderPage(guideChapterPage(emacs, category))),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
            return;
        }

        addPageHeader(root, selected[1].replace('-', ' '),
                mode + "  ·  " + category + "  ·  LESSON "
                        + (currentIndex + 1) + " OF " + lessons.size());

        LinearLayout tip = section(root, "REMEMBER",
                guideLessonTip(emacs, commandName));

        addGuideCommandReference(root, selected[0], selected[1],
                selected[2], selected[3], emacs);
        addGuideLessonNavigation(root, emacs, category, lessons, currentIndex);
    }

    private void buildEmacsGuide(LinearLayout root) {
        buildGuideOverview(root, true);
    }

    private void buildReadlineGuide(LinearLayout root) {
        buildGuideOverview(root, false);
    }

    private void buildVimGuide(LinearLayout root) {
        addPageHeader(root, "Vim mode",
                "The dedicated Vim learning area is reserved for the Vim engine milestone.");
        LinearLayout status = section(root, "NOT IMPLEMENTED YET",
                "Vim's command model is planned, but the current keyboard does not yet execute "
                        + "Vim editing commands. This page intentionally does not advertise "
                        + "unimplemented shortcuts as working.");
        status.addView(text(
                "The finished guide will teach Normal, Insert, Visual, and Operator-pending "
                + "states; motions; operators; text objects; registers; search; repeat; and "
                + "practical editing workflows. It will use the same command registry and "
                + "practice-editor pattern as the Emacs guide.",
                13, mutedColor()));
        status.addView(action("Open Emacs guide", true,
                view -> renderPage(PAGE_EMACS)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
    }

    private void buildSearch(LinearLayout root) {
        addPageHeader(root, "Search settings", "Find a setting by name or behavior.");
        EditText query = new EditText(this);
        query.setSingleLine(true);
        query.setHint("Search keyboard, motion, theme, sound…");
        query.setTextColor(textColor());
        query.setHintTextColor(mutedColor());
        query.setPadding(dp(14), dp(10), dp(14), dp(10));
        query.setBackground(surface(panelColor(), 14));
        root.addView(query, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        LinearLayout results = column();
        LinearLayout.LayoutParams resultsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resultsParams.topMargin = dp(12);
        root.addView(results, resultsParams);
        String[][] entries = {
            {"K", "Keyboard", "Layout, editing engine, repeat and portrait or landscape height.",
                PAGE_KEYBOARD, "layout qwerty terminal editor height repeat"},
            {"A", "Appearance", "Palettes, key radius, spacing, borders and label scale.",
                PAGE_APPEARANCE, "theme color palette radius gap border font label"},
            {"M", "Motion lab", "Shift, keypress, popup and global motion speed.",
                PAGE_MOTION, "animation motion shift keypress popup global speed timing"},
            {"S", "Sound library", "Sound packs, sample previews, output level and mute.",
                PAGE_SOUND, "sound audio volume pack click typewriter mechanical"},
            {"T", "Touch response", "Haptics, vibration and full character-preview tuning.",
                PAGE_FEEDBACK, "haptic vibration character preview size font color position background radius padding opacity special keys duration"},
            {"P", "Profiles", "Save, apply, overwrite or delete local configurations.",
                PAGE_PROFILES, "profile save switch configuration"},
            {"W", "Productivity", "Snippets, text macros and manually saved clipboard entries.",
                PAGE_PRODUCTIVITY, "snippet macro clipboard template"},
            {"D", "System", "Diagnostics, privacy, backup, restore and reset.",
                PAGE_SYSTEM, "diagnostics privacy export import backup restore reset"},
            {"A11Y", "Accessibility", "Reduced motion and key-label legibility.",
                PAGE_ACCESSIBILITY, "accessibility reduced motion legibility"},
            {"R", "Readline guide", "Readline bindings, whitespace word deletion and line editing.",
                PAGE_READLINE, "readline ctrl meta keybindings unix-word-rubout word deletion line editing"},
            {"E", "Emacs guide", "Built-in Emacs binding reference, explanations and practice editor.",
                PAGE_EMACS, "emacs ctrl meta keybindings commands regions kill ring search tutorial guide"},
            {"V", "Vim guide", "Planned Vim modes, motions, operators and practice lessons.",
                PAGE_VIM, "vim modal normal insert visual operator motion text objects tutorial guide"}
        };
        Runnable[] update = new Runnable[] {() -> { }};
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                results.removeAllViews();
                String term = s.toString().trim().toLowerCase(java.util.Locale.ROOT);
                int found = 0;
                for (String[] entry : entries) {
                    String searchable = (entry[1] + " " + entry[2] + " " + entry[4])
                            .toLowerCase(java.util.Locale.ROOT);
                    if (term.isEmpty() || searchable.contains(term)) {
                        addPageCard(results, entry[0], entry[1], entry[2],
                                entry[3], "OPEN  /  SETTINGS");
                        found++;
                    }
                }
                if (found == 0) results.addView(text("No matching settings found.",
                        13, mutedColor()));
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        query.setText("");
    }

    private void renderPage(String requestedPage) {
        boolean knownPage = PAGE_HOME.equals(requestedPage) || PAGE_KEYBOARD.equals(requestedPage)
                || PAGE_APPEARANCE.equals(requestedPage)
                || PAGE_APPEARANCE_COLORS.equals(requestedPage)
                || PAGE_APPEARANCE_KEYS.equals(requestedPage)
                || PAGE_APPEARANCE_LABELS.equals(requestedPage)
                || PAGE_APPEARANCE_HINTS.equals(requestedPage)
                || PAGE_MOTION.equals(requestedPage)
                || PAGE_MOTION_SHIFT.equals(requestedPage) || PAGE_MOTION_FN.equals(requestedPage)
                || PAGE_MOTION_PRESS.equals(requestedPage) || PAGE_MOTION_POPUP.equals(requestedPage)
                || PAGE_SOUND.equals(requestedPage) || PAGE_FEEDBACK.equals(requestedPage)
                || PAGE_PROFILES.equals(requestedPage) || PAGE_PRODUCTIVITY.equals(requestedPage)
                || PAGE_SYSTEM.equals(requestedPage) || PAGE_ACCESSIBILITY.equals(requestedPage)
                || PAGE_SEARCH.equals(requestedPage) || PAGE_READLINE.equals(requestedPage)
                || PAGE_EMACS.equals(requestedPage) || PAGE_VIM.equals(requestedPage)
                || isGuideSubPage(requestedPage);
        final String page = knownPage ? requestedPage : PAGE_HOME;
        if (settingsScrollView != null) {
            pageScrollPositions.put(currentPage, settingsScrollView.getScrollY());
        }
        final int restoreScrollY = pageScrollPositions.containsKey(page)
                ? pageScrollPositions.get(page) : 0;
        if (!isAppearancePage(page)) themePreviewView = null;
        if (!PAGE_HOME.equals(page) && homeSignalView != null) {
            homeSignalView.setActive(false);
            homeSignalView = null;
        }

        boolean enteringSound = PAGE_SOUND.equals(page) && !PAGE_SOUND.equals(currentPage);
        if (enteringSound) {
            soundFilter = soundCategoryForPack(
                    prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        }
        if (PAGE_SOUND.equals(page) && previewSounds == null) {
            previewSounds = new SoulKeysSoundManager(this);
            previewSounds.configure(prefs);
        }
        currentPage = page;
        if (motionPreview != null) {
            motionPreview.stop();
            motionPreview = null;
        }

        LinearLayout root = column();
        root.setGravity(Gravity.TOP);
        // Keep one consistent outer gutter; individual sections add no side padding.
        root.setPadding(0, dp(6), 0, dp(20));
        root.setBackgroundColor(pageBackground());

        if (!PAGE_HOME.equals(page)) {
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setMinimumHeight(dp(48));

            Button back = new Button(this);
            back.setText("‹");
            back.setTextSize(27);
            back.setAllCaps(false);
            styleSettingsButton(back, false, 14);
            back.setMinHeight(dp(48));
            back.setMinimumHeight(dp(48));
            back.setOnClickListener(view -> {
                String guideParent = guideParentPage(page);
                if (guideParent != null) {
                    renderPage(guideParent);
                } else {
                    renderPage(PAGE_MOTION_SHIFT.equals(page) || PAGE_MOTION_FN.equals(page)
                            || PAGE_MOTION_PRESS.equals(page) || PAGE_MOTION_POPUP.equals(page)
                            ? PAGE_MOTION
                            : (isAppearancePage(page) && !PAGE_APPEARANCE.equals(page)
                                    ? PAGE_APPEARANCE : PAGE_HOME));
                }
            });
            LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            top.addView(back, backParams);

            TextView brand = text("soulkeys", 16, accentColor());
            brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            brandParams.leftMargin = dp(10);
            top.addView(brand, brandParams);

            TextView tag = text("SETTINGS", 10, mutedColor());
            tag.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            top.addView(tag);
            root.addView(top);
        }

        if (PAGE_READLINE.equals(page)) {
            buildReadlineGuide(root);
        } else if (PAGE_EMACS.equals(page)) {
            buildEmacsGuide(root);
        } else if (isEmacsChapterPage(page)) {
            buildGuideChapter(root, true, page.substring(PAGE_EMACS_CHAPTER_PREFIX.length()));
        } else if (isReadlineChapterPage(page)) {
            buildGuideChapter(root, false, page.substring(PAGE_READLINE_CHAPTER_PREFIX.length()));
        } else if (isEmacsLessonPage(page)) {
            buildGuideLesson(root, true, guideLessonCategory(page), guideLessonCommand(page));
        } else if (isReadlineLessonPage(page)) {
            buildGuideLesson(root, false, guideLessonCategory(page), guideLessonCommand(page));
        } else if (PAGE_VIM.equals(page)) {
            buildVimGuide(root);
        } else if (PAGE_KEYBOARD.equals(page)) {
            buildKeyboard(root);
        } else if (PAGE_APPEARANCE.equals(page)) {
            buildAppearance(root);
        } else if (PAGE_APPEARANCE_COLORS.equals(page)
                || PAGE_APPEARANCE_KEYS.equals(page)
                || PAGE_APPEARANCE_LABELS.equals(page)
                || PAGE_APPEARANCE_HINTS.equals(page)) {
            buildAppearanceDetail(root, page);
        } else if (PAGE_MOTION.equals(page)) {
            buildMotion(root);
        } else if (PAGE_MOTION_SHIFT.equals(page) || PAGE_MOTION_FN.equals(page)
                || PAGE_MOTION_PRESS.equals(page) || PAGE_MOTION_POPUP.equals(page)) {
            buildMotionDetail(root, page);
        } else if (PAGE_SOUND.equals(page)) {
            buildSound(root);
        } else if (PAGE_FEEDBACK.equals(page)) {
            buildFeedback(root);
        } else if (PAGE_PROFILES.equals(page)) {
            buildProfiles(root);
        } else if (PAGE_PRODUCTIVITY.equals(page)) {
            buildProductivity(root);
        } else if (PAGE_SYSTEM.equals(page)) {
            buildSystem(root);
        } else if (PAGE_ACCESSIBILITY.equals(page)) {
            buildAccessibility(root);
        } else if (PAGE_SEARCH.equals(page)) {
            buildSearch(root);
        } else {
            currentPage = PAGE_HOME;
            buildHome(root);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(pageBackground());
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int[] bars = SoulKeysWindow.systemBarInsets(insets);
            scroll.setPadding(dp(16) + bars[0], dp(12) + bars[1],
                    dp(16) + bars[2], dp(18) + bars[3]);
            return insets;
        });
        scroll.setPadding(dp(16), dp(12), dp(16), dp(18));
        scroll.setAlpha(1.0f);
        scroll.setTranslationY(0.0f);
        setContentView(scroll);
        settingsScrollView = scroll;
        scroll.post(() -> scroll.scrollTo(0, restoreScrollY));
        scroll.requestApplyInsets();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        SoulKeysPreferences.migrate(prefs);
        SoulKeysPreviewSettings.sanitizePreferences(prefs);
        SoulKeysKeyboardSettings.sanitizePreferences(prefs);

        if (!prefs.contains("soulkeys_press_animation")
                && prefs.contains("soulkeys_press_scale")
                && !prefs.getBoolean("soulkeys_press_scale", true)) {
            prefs.edit().putString("soulkeys_press_animation", "off").apply();
        }
        String page = state != null ? state.getString("soulkeys.settings.current_page")
                : getIntent().getStringExtra(PAGE_EXTRA);
        if (page == null) page = PAGE_HOME;
        if (state != null) {
            pageScrollPositions.put(page, Math.max(0,
                    state.getInt("soulkeys.settings.scroll_y", 0)));
        }
        renderPage(page);
        SoulKeysWindow.applyFullscreen(this);
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("soulkeys.settings.current_page", currentPage);
        if (settingsScrollView != null) {
            state.putInt("soulkeys.settings.scroll_y", settingsScrollView.getScrollY());
        }
        super.onSaveInstanceState(state);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshKeyboardStatus();
        if (PAGE_HOME.equals(currentPage)) {
            if (homeSignalView != null) homeSignalView.setActive(true);
            updateHomeSummaries();
        }
    }

    @Override protected void onPause() {
        if (homeSignalView != null) homeSignalView.setActive(false);
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (PAGE_MOTION_SHIFT.equals(currentPage) || PAGE_MOTION_FN.equals(currentPage)
                || PAGE_MOTION_PRESS.equals(currentPage) || PAGE_MOTION_POPUP.equals(currentPage)) {
            renderPage(PAGE_MOTION);
            return;
        }
        if (!PAGE_HOME.equals(currentPage)) {
            renderPage(PAGE_HOME);
            return;
        }
        super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (motionPreview != null) {
            motionPreview.stop();
            motionPreview = null;
        }
        if (previewSounds != null) {
            previewSounds.release();
            previewSounds = null;
        }
        super.onDestroy();
    }


    private final class ControlDeckView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private float phase;
        private boolean active = true;

        ControlDeckView(android.content.Context context) {
            super(context);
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
            String theme = currentTheme();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int function = SoulKeysTheme.functionBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, FALLBACK_TEXT);
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(0.6f));
            paint.setColor(SoulKeysTheme.hint(theme, FALLBACK_MUTED));
            paint.setAlpha(28);
            for (int i = 1; i < 8; i++) {
                float x = width * i / 8.0f;
                canvas.drawLine(x, dp(20), x, height - dp(8), paint);
            }
            for (int i = 1; i < 4; i++) {
                float y = height * i / 4.0f;
                canvas.drawLine(dp(5), y, width - dp(5), y, paint);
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
            paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(accent);
            paint.setAlpha(205);
            canvas.drawPath(waveform, paint);

            float scanX = phase * width;
            paint.setStrokeWidth(dp(1.0f));
            paint.setColor(accent);
            paint.setAlpha(90);
            canvas.drawLine(scanX, dp(10), scanX, height - dp(8), paint);

            float gap = dp(7);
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
                        dp(8), dp(8), paint);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                paint.setTextSize(dp(14));
                paint.setColor(foreground);
                canvas.drawText(labels[i], 0.0f, dp(5), paint);
                canvas.restore();
            }

            drawText(canvas, "SIGNAL TRACE  /  001", dp(9), dp(13), dp(8), accent);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(accent);
            paint.setAlpha(100);
            canvas.drawRoundRect(dp(1), dp(1), width - dp(1), height - dp(1),
                    dp(11), dp(11), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private final class ThemePreviewView extends View {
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

        ThemePreviewView(android.content.Context context) {
            super(context);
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
            String theme = currentTheme();
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(SoulKeysTheme.keyboardBackground(theme));

            int keyColor = SoulKeysTheme.background(theme);
            int functionColor = SoulKeysTheme.functionBackground(theme);
            int pressedColor = SoulKeysTheme.pressedBackground(theme);
            int labelColor = SoulKeysTheme.text(theme, FALLBACK_TEXT);
            int accent = SoulKeysTheme.accent(theme);
            int outlineWidth = Math.max(0, Math.min(3,
                    prefs.getInt("soulkeys_key_border_width", 0)));
            int radius = Math.max(4, Math.min(16,
                    prefs.getInt("soulkeys_key_radius", 10)));
            int separation = Math.max(0, Math.min(6,
                    prefs.getInt("soulkeys_key_gap", 2)));
            int labelScale = Math.max(80, Math.min(120,
                    prefs.getInt("soulkeys_key_label_scale", 100)));
            int functionTint = Math.max(0, Math.min(100,
                    prefs.getInt("soulkeys_function_key_tint", 100)));
            float gap = dp(2.0f + separation * 0.55f);
            float rowGap = dp(3);
            float horizontalInset = dp(5);
            float verticalInset = dp(3);
            float keyHeight = (height - verticalInset * 2.0f
                    - rowGap * (KEY_ROWS.length - 1)) / KEY_ROWS.length;
            String font = prefs.getString("soulkeys_key_font", "system");
            Typeface typeface = "monospace".equals(font)
                    ? Typeface.create("monospace", Typeface.NORMAL)
                    : ("serif".equals(font) ? Typeface.create("serif", Typeface.NORMAL)
                            : Typeface.create("sans-serif-medium", Typeface.NORMAL));
            float textSize = dp(7.4f * labelScale / 100.0f);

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
                    canvas.drawRoundRect(key, dp(radius), dp(radius), paint);
                    if (outlineWidth > 0) {
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(dp(outlineWidth));
                        paint.setColor(blendColors(surface, accent, 0.42f));
                        canvas.drawRoundRect(key, dp(radius), dp(radius), paint);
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
                        paint.setTextSize(dp(5));
                        paint.setColor(accent);
                        canvas.drawText("?", x + keyWidth - dp(2), y + dp(5), paint);
                    }
                    x += keyWidth + gap;
                }
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(0.7f));
            paint.setColor(SoulKeysTheme.hint(theme, FALLBACK_MUTED));
            paint.setAlpha(110);
            canvas.drawRoundRect(dp(1), dp(1), width - dp(1), height - dp(1),
                    dp(8), dp(8), paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private final class GuideMotionDemoView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String shortcut;
        private final String command;
        private final String editorMode;
        private final SoulKeysGuidePreview.Example example;
        private final ArrayList<String[]> keyStrokes;
        private ValueAnimator animator;
        private float progress;
        private boolean autoPlayStarted;

        GuideMotionDemoView(android.content.Context context, String shortcut,
                String command, SoulKeysGuidePreview.Example example, String editorMode) {
            super(context);
            this.shortcut = shortcut == null ? "" : shortcut;
            this.command = command == null ? "editor command" : command;
            this.example = example;
            this.editorMode = "EMACS".equals(editorMode) ? "EMACS" : "READLINE";
            this.keyStrokes = guideShortcutSteps(this.shortcut);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void play() {
            stop();
            progress = 0.0f;
            if (prefs.getBoolean("soulkeys_reduce_motion", false)) {
                progress = 1.0f;
                invalidate();
                return;
            }
            int speed = Math.max(50, Math.min(150,
                    prefs.getInt("soulkeys_motion_speed", 100)));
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
            float left = dp(10);
            float right = getWidth() - dp(10);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(panel);
            canvas.drawRoundRect(left, top, right, bottom, dp(5), dp(5), paint);

            float centerY = (top + bottom) * 0.5f;
            float badgeLeft = left + dp(5);
            float badgeRight = badgeLeft + ("READLINE".equals(editorMode) ? dp(27) : dp(43));
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.CENTER);
            if ("READLINE".equals(editorMode)) {
                paint.setTextSize(dp(12));
                paint.setColor(accent);
                canvas.drawText(">_", (badgeLeft + badgeRight) * 0.5f,
                        centerY + dp(4), paint);
            } else {
                paint.setColor(SoulKeysTheme.functionBackground(currentTheme()));
                canvas.drawRoundRect(badgeLeft, top + dp(3), badgeRight,
                        bottom - dp(3), dp(3), dp(3), paint);
                paint.setTextSize(dp(7));
                paint.setColor(accent);
                canvas.drawText(editorMode, (badgeLeft + badgeRight) * 0.5f,
                        centerY + dp(2.5f), paint);
            }

            float dividerX = badgeRight + dp(6);
            paint.setColor(muted);
            paint.setAlpha(90);
            paint.setStrokeWidth(dp(0.7f));
            canvas.drawLine(dividerX, top + dp(4), dividerX, bottom - dp(4), paint);
            paint.setAlpha(255);

            String state = progress < 0.04f ? "READY"
                    : (progress < 0.64f ? "KEYS"
                            : (progress < 0.84f ? "RUNNING" : "APPLIED"));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(dp(8));
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            float stateX = dividerX + dp(7);
            float stateWidth = paint.measureText(state);
            paint.setColor(Color.argb(48, Color.red(accent),
                    Color.green(accent), Color.blue(accent)));
            canvas.drawRoundRect(stateX - dp(3), centerY - dp(7),
                    stateX + stateWidth + dp(3), centerY + dp(7),
                    dp(3), dp(3), paint);
            paint.setColor(foreground);
            canvas.drawText(state, stateX, centerY + dp(2.5f), paint);

            int totalTokens = 0;
            for (String[] stroke : keyStrokes) totalTokens += stroke.length;
            int activeStep = SoulKeysGuidePreview.activeStepNumber(totalTokens, progress);
            String step = activeStep == 0 ? "READY"
                    : "STEP " + activeStep + "/" + totalTokens;
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(dp(7));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(accent);
            canvas.drawText(step, (left + right) * 0.5f, centerY + dp(2.5f), paint);

            String detail = progress < 0.04f ? "WAITING"
                    : (progress < 0.64f ? "INPUT"
                            : (progress < 0.84f ? command.replace('-', ' ').toUpperCase()
                                    : "DONE"));
            paint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            paint.setTextSize(dp(7));
            paint.setTextAlign(Paint.Align.RIGHT);
            paint.setColor(muted);
            float available = Math.max(0, right - dp(7) - stateX - stateWidth - dp(12));
            while (detail.length() > 1 && paint.measureText(detail) > available) {
                detail = detail.substring(0, detail.length() - 1);
            }
            canvas.drawText(detail, right - dp(7), centerY + dp(2.5f), paint);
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
                drawCaption(canvas, "NO KEY SEQUENCE", dp(14), labelY, muted);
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
            drawCaption(canvas, action, dp(14), labelY,
                    activeToken >= 0 ? accent : muted);

            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(dp(7));
            float[] widths = new float[labels.size()];
            float contentWidth = 0.0f;
            for (int i = 0; i < labels.size(); i++) {
                widths[i] = Math.max(dp(19), Math.min(dp(43),
                        paint.measureText(labels.get(i)) + dp(9)));
                contentWidth += widths[i];
                if (i + 1 < labels.size()) {
                    contentWidth += strokeIds.get(i).equals(strokeIds.get(i + 1))
                            ? dp(13) : dp(18);
                }
            }
            float right = getWidth() - dp(14);
            float available = Math.max(dp(36), getWidth() * 0.53f);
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
                        : (isLatched ? SoulKeysTheme.pressedBackground(currentTheme())
                                : SoulKeysTheme.functionBackground(currentTheme()));
                int labelColor = isCurrent
                        ? SoulKeysTheme.background(currentTheme()) : foreground;

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fill);
                if (isCurrent) {
                    paint.setShadowLayer(dp(2), 0, dp(1), Color.argb(90,
                            Color.red(accent), Color.green(accent), Color.blue(accent)));
                } else {
                    paint.clearShadowLayer();
                }
                RectF cap = new RectF(x, keyTop, x + capWidth, keyBottom);
                canvas.drawRoundRect(cap, dp(3), dp(3), paint);
                paint.clearShadowLayer();
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(0.7f));
                paint.setColor(isCurrent || isLatched ? accent : muted);
                paint.setAlpha(isCurrent || isLatched ? 220 : 90);
                canvas.drawRoundRect(cap, dp(3), dp(3), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(255);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(Math.max(dp(5), dp(7) * scale));
                paint.setColor(labelColor);
                float baseline = centerY - (paint.ascent() + paint.descent()) * 0.5f;
                canvas.drawText(labels.get(i), x + capWidth * 0.5f, baseline, paint);
                x += capWidth;

                if (i + 1 < labels.size()) {
                    boolean sameStroke = strokeIds.get(i).equals(strokeIds.get(i + 1));
                    float separatorWidth = (sameStroke ? dp(13) : dp(18)) * scale;
                    paint.setTextSize(dp(8) * scale);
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
            paint.setTextSize(dp(8));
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
            float width = Math.max(dp(6), cursorWidth);
            canvas.drawRoundRect(x, baseline - dp(11), x + width,
                    baseline + dp(3), dp(1), dp(1), paint);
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
            paint.setTextSize(dp(10));
            float left = dp(15);
            float right = getWidth() - dp(15);
            float x = left;
            float baseline = top;
            float lineHeight = dp(15);
            for (int index = 0; index < visible.length();) {
                int codePoint = visible.codePointAt(index);
                int count = Character.charCount(codePoint);
                String glyph = visible.substring(index, index + count);
                if (codePoint == '\n') {
                    if (index == cursor) drawCursor(canvas, x, baseline, dp(7), accent, alpha);
                    x = left;
                    baseline += lineHeight;
                    index += count;
                    if (baseline > getHeight() - dp(48)) break;
                    continue;
                }
                float glyphWidth = paint.measureText(glyph);
                if (x + glyphWidth > right && x > left) {
                    x = left;
                    baseline += lineHeight;
                    if (baseline > getHeight() - dp(48)) break;
                }
                if (index == cursor) {
                    drawCursor(canvas, x, baseline, glyphWidth, accent, alpha);
                }
                if (index >= selectionStart && index < selectionEnd && index != cursor) {
                    paint.setColor(accent);
                    paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 76.0f))));
                    canvas.drawRoundRect(x - dp(1), baseline - dp(11),
                            x + glyphWidth + dp(1), baseline + dp(3),
                            dp(2), dp(2), paint);
                }
                paint.setColor(index == cursor
                        ? SoulKeysTheme.background(currentTheme())
                        : (index >= selectionStart && index < selectionEnd
                                ? accent : foreground));
                paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
                canvas.drawText(glyph, x, baseline, paint);
                x += glyphWidth;
                index += count;
            }
            if (cursor == visible.length()) {
                drawCursor(canvas, x, baseline, dp(7), accent, alpha);
            }
            paint.setAlpha(255);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!autoPlayStarted && animator == null
                    && !prefs.getBoolean("soulkeys_reduce_motion", false) && isShown()) {
                android.graphics.Rect visible = new android.graphics.Rect();
                if (getGlobalVisibleRect(visible)) {
                    autoPlayStarted = true;
                    play();
                }
            }
            String theme = currentTheme();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int panel = SoulKeysTheme.background(theme);
            int foreground = SoulKeysTheme.text(theme, FALLBACK_TEXT);
            int muted = SoulKeysTheme.hint(theme, FALLBACK_MUTED);
            int accent = SoulKeysTheme.accent(theme);
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(0.6f));
            paint.setColor(muted);
            paint.setAlpha(24);
            for (int i = 1; i < 5; i++) {
                float x = width * i / 5.0f;
                canvas.drawLine(x, dp(19), x, height - dp(12), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);

            drawCaption(canvas, "KEY PRESSES  /  LIVE EDITOR PREVIEW",
                    dp(9), dp(12), accent);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(dp(9));
            float badgeWidth = Math.min(width * 0.56f,
                    paint.measureText(shortcut) + dp(16));
            float badgeLeft = width - badgeWidth - dp(8);
            paint.setColor(SoulKeysTheme.functionBackground(theme));
            canvas.drawRoundRect(badgeLeft, dp(17), badgeLeft + badgeWidth, dp(35),
                    dp(6), dp(6), paint);
            paint.setColor(accent);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(shortcut, badgeLeft + badgeWidth * 0.5f, dp(29), paint);

            float panelTop = dp(41);
            float panelBottom = height - dp(14);
            paint.setColor(panel);
            canvas.drawRoundRect(dp(7), panelTop, width - dp(7), panelBottom,
                    dp(9), dp(9), paint);

            float p = clamp(progress);
            float blend = clamp((p - 0.64f) / 0.20f);
            float beforeAlpha = 1.0f - blend;
            float afterAlpha = blend;
            String state = p < 0.64f ? "BEFORE"
                    : (p < 0.84f ? "APPLYING COMMAND" : "AFTER");
            drawCaption(canvas, state + "  /  " + command.replace('-', ' ').toUpperCase(),
                    dp(14), dp(54), p < 0.84f ? accent : foreground);
            drawGuideKeySequence(canvas, dp(67), dp(58), dp(76),
                    foreground, muted, accent, p);
            drawEditorState(canvas, example.before, dp(88),
                    foreground, accent, beforeAlpha);
            drawEditorState(canvas, example.after, dp(88),
                    foreground, accent, afterAlpha);
            drawGuideModeLine(canvas, height - dp(42), height - dp(14),
                    deck, foreground, muted, accent, p);

            float trackLeft = dp(9);
            float trackRight = width - dp(9);
            float trackY = height - dp(6);
            paint.setColor(muted);
            paint.setAlpha(70);
            canvas.drawRoundRect(trackLeft, trackY, trackRight, trackY + dp(2),
                    dp(1), dp(1), paint);
            paint.setColor(accent);
            paint.setAlpha(230);
            canvas.drawRoundRect(trackLeft, trackY,
                    trackLeft + (trackRight - trackLeft) * p, trackY + dp(2),
                    dp(1), dp(1), paint);
            paint.setAlpha(255);
        }
    }

    private final class MotionDemoView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private String kind = "soulkeys_press_animation";
        private String style = "spring";
        private float progress;

        MotionDemoView(android.content.Context context) {
            super(context);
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
            if (prefs.getBoolean("soulkeys_reduce_motion", false)) return 1L;
            int globalSpeed = Math.max(50, Math.min(150,
                    prefs.getInt("soulkeys_motion_speed", 100)));
            String speedKey = "soulkeys_popup_speed";
            if ("soulkeys_shift_animation".equals(nextKind)) speedKey = "soulkeys_shift_speed";
            else if ("soulkeys_fn_animation".equals(nextKind)) speedKey = "soulkeys_fn_speed";
            else if ("soulkeys_press_animation".equals(nextKind)) speedKey = "soulkeys_press_speed";
            int localSpeed = Math.max(50, Math.min(150, prefs.getInt(speedKey, 100)));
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
                        prefs.getInt("soulkeys_preview_entry_duration",
                                (int) popupEntryDuration(selectedStyle))));
                String exitStyle = prefs.getString("soulkeys_preview_exit_animation", "fade");
                long exit = Math.max(60L, Math.min(400L,
                        prefs.getInt("soulkeys_preview_exit_duration",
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
            paint.setTextSize(dp(9));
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
            float gap = dp(7);
            float keyWidth = (width - gap * 6.0f) / 5.0f;
            float keyHeight = height * 0.38f;
            float centerY = height * 0.65f;
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int keyColor = SoulKeysTheme.background(theme);
            int pressed = SoulKeysTheme.pressedBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, FALLBACK_TEXT);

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
                        keySurface, dp(10), scaleX, scaleY, rotation);

                if ("off".equals(style)) {
                    label(canvas, after[i], centerX, centerY + dp(6),
                            dp(15), foreground, 1.0f, 1.0f, 1.0f);
                } else if (shift && "morph".equals(style)) {
                    label(canvas, before[i], centerX, centerY + dp(6),
                            dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                    float hintX = centerX + keyWidth * 0.27f * (1.0f - p);
                    float hintY = centerY - keyHeight * 0.5f + dp(12)
                            + (dp(6) - (-keyHeight * 0.5f + dp(12))) * p;
                    label(canvas, after[i], hintX, hintY,
                            dp(10) + dp(7) * p, accent, 1.0f, 1.0f, 1.0f);
                } else if (fn && "morph".equals(style)) {
                    if (p < 0.43f) {
                        float phase = clamp(p / 0.43f);
                        float shrink = (float) Math.sin(phase * Math.PI * 0.5f);
                        label(canvas, before[i], centerX, centerY + dp(6) - dp(5) * shrink,
                                dp(17), foreground, 1.0f - shrink,
                                1.0f - 0.92f * shrink, 1.0f + 0.05f * shrink);
                    } else {
                        float phase = clamp((p - 0.43f) / 0.57f);
                        float grow = 1.0f - (float) Math.pow(1.0f - phase, 3.0);
                        label(canvas, after[i], centerX,
                                centerY + dp(6) + dp(5) * (1.0f - grow),
                                dp(17), foreground, grow,
                                0.08f + 0.92f * grow, 0.88f + 0.12f * grow);
                    }
                } else if ("flip".equals(style)) {
                    if (p < 0.5f) {
                        float phase = p * 2.0f;
                        label(canvas, before[i], centerX, centerY + dp(6),
                                dp(17), foreground, 1.0f - phase, 1.0f, 1.0f - phase);
                    } else {
                        float phase = (p - 0.5f) * 2.0f;
                        label(canvas, after[i], centerX, centerY + dp(6),
                                dp(17), foreground, phase, 1.0f, phase);
                    }
                } else if ("slide".equals(style)) {
                    label(canvas, before[i], centerX - dp(12) * p, centerY + dp(6),
                            dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                    label(canvas, after[i], centerX + dp(12) * (1.0f - p), centerY + dp(6),
                            dp(17), foreground, p, 1.0f, 1.0f);
                } else if ("zoom".equals(style)) {
                    float phase = p < 0.5f ? p * 2.0f : (p - 0.5f) * 2.0f;
                    boolean incoming = p >= 0.5f;
                    float alpha = incoming ? phase : 1.0f - phase;
                    float scale = incoming ? 0.1f + 0.9f * phase : 1.0f - 0.9f * phase;
                    label(canvas, incoming ? after[i] : before[i], centerX, centerY + dp(6),
                            dp(17), foreground, alpha, scale, scale);
                } else if ("dissolve".equals(style) || "crossfade".equals(style)
                        || "ripple".equals(style)) {
                    float labelOffset = "crossfade".equals(style) ? dp(1) : 0.0f;
                    label(canvas, before[i], centerX,
                            centerY + dp(6) - labelOffset * p,
                            dp(17), foreground, 1.0f - p,
                            1.0f - (ripple ? 0.18f * p : 0.0f),
                            1.0f - (ripple ? 0.18f * p : 0.0f));
                    label(canvas, after[i], centerX,
                            centerY + dp(6) + labelOffset * (1.0f - p),
                            dp(17), foreground, p,
                            ripple ? 0.82f + 0.18f * p : 1.0f,
                            ripple ? 0.82f + 0.18f * p : 1.0f);
                } else {
                    label(canvas, before[i], centerX, centerY + dp(6) - dp(4) * p,
                            dp(17), foreground, 1.0f - p, 1.0f, 1.0f);
                    label(canvas, after[i], centerX, centerY + dp(6) + dp(4) * (1.0f - p),
                            dp(17), foreground, p, 1.0f, 1.0f);
                }
            }
            caption(canvas, shift ? "SHIFT STATE  /  HINT TO GLYPH"
                    : "LAYER HANDOFF  /  KEY MAP", dp(8), dp(14), accent);
            caption(canvas, style.toUpperCase(), dp(8), height - dp(7), deck);
        }

        private void drawPress(Canvas canvas, String theme, float width, float height) {
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int pressed = SoulKeysTheme.pressedBackground(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, FALLBACK_TEXT);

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
            float keyWidth = Math.min(dp(104), width * 0.30f);
            float keyHeight = height * 0.37f;
            float scaleX = 1.0f;
            float scaleY = 1.0f;
            float rotation = 0.0f;
            float intensity = Math.max(50, Math.min(150,
                    prefs.getInt("soulkeys_press_intensity", 100))) / 100.0f;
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
                    blend(key, pressed, press), dp(12), scaleX, scaleY, rotation);

            if ("glow".equals(style) || "pulse".equals(style)
                    || "impact".equals(style)) {
                int rings = "glow".equals(style) ? 3 : 1;
                for (int i = 0; i < rings; i++) {
                    float spread = "glow".equals(style)
                            ? (0.8f + i * 1.7f) * intensity
                            : ("pulse".equals(style)
                                    ? (1.0f - press) * 2.5f * intensity : 0.0f);
                    float outset = dp(1.0f + spread);
                    float alphaFactor = "glow".equals(style)
                            ? (76.0f - i * 18.0f) / 255.0f
                            : ("impact".equals(style) ? 82.0f / 255.0f
                                    : 132.0f / 255.0f);
                    float stroke = "glow".equals(style) ? 1.5f - i * 0.3f
                            : ("impact".equals(style) ? 1.1f : 1.35f);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(stroke));
                    paint.setColor(accent);
                    paint.setAlpha(Math.max(0, Math.min(255,
                            Math.round(255.0f * press * alphaFactor))));
                    canvas.drawRoundRect(centerX - keyWidth * 0.5f - outset,
                            centerY - keyHeight * 0.5f - outset,
                            centerX + keyWidth * 0.5f + outset,
                            centerY + keyHeight * 0.5f + outset,
                            dp(14) + outset, dp(14) + outset, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
            label(canvas, "S", centerX, centerY + dp(7), dp(27), foreground,
                    1.0f, 1.0f, 1.0f);
            caption(canvas, "KEY DOWN  /  KEY UP", dp(8), dp(14), accent);
            caption(canvas, style.toUpperCase(), dp(8), height - dp(7), deck);
        }

        private void drawPopup(Canvas canvas, String theme, float width, float height) {
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int accent = SoulKeysTheme.accent(theme);
            int foreground = SoulKeysTheme.text(theme, FALLBACK_TEXT);
            String exitStyle = prefs.getString("soulkeys_preview_exit_animation", "fade");
            long entryDuration = Math.max(60L, Math.min(400L,
                    prefs.getInt("soulkeys_preview_entry_duration",
                            (int) popupEntryDuration(style))));
            long holdDuration = 180L;
            long exitDuration = Math.max(60L, Math.min(400L,
                    prefs.getInt("soulkeys_preview_exit_duration",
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
                    offsetY = dp(7) * (1.0f - eased);
                }
            } else if ("elastic".equals(activeStyle)) {
                if (exiting) {
                    scale = 1.0f - 0.22f * exitEased;
                    alpha = 1.0f - exitEased;
                } else {
                    float eased = overshootOut(p, 1.65f);
                    scale = 0.58f + 0.42f * eased;
                    alpha = 0.78f + 0.22f * eased;
                    offsetY = dp(5) * (1.0f - eased);
                }
            } else if ("soft".equals(activeStyle)) {
                if (exiting) {
                    scale = 1.0f - 0.04f * exitEased;
                    alpha = 1.0f - exitEased;
                } else {
                    float eased = decelerate(p, 1.8f);
                    scale = 0.96f + 0.04f * eased;
                    alpha = 0.90f + 0.10f * eased;
                    offsetY = dp(2) * (1.0f - eased);
                }
            } else if ("fade".equals(activeStyle)) {
                alpha = exiting ? 1.0f - exitEased : decelerate(p, 1.8f);
            } else if ("slide".equals(activeStyle)) {
                if (exiting) {
                    alpha = 1.0f - exitEased;
                    offsetY = dp(12) * exitEased;
                } else {
                    alpha = 1.0f;
                    offsetY = dp(14) * (1.0f - decelerate(p, 1.8f));
                }
            } else if ("off".equals(activeStyle) && exiting) {
                alpha = 0.0f;
            }

            float movementIntensity = Math.max(0.0f, Math.min(200.0f,
                    prefs.getInt("soulkeys_preview_movement_intensity", 100))) / 100.0f;
            float scaleIntensity = Math.max(0.0f, Math.min(150.0f,
                    prefs.getInt("soulkeys_preview_scale_intensity", 100))) / 100.0f;
            String direction = prefs.getString(exiting
                    ? "soulkeys_preview_exit_direction"
                    : "soulkeys_preview_entry_direction", exiting ? "down" : "up");
            float directionalDistance = dp(14) * movementIntensity;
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
            float popupWidth = Math.min(dp(66), width * 0.25f);
            float popupHeight = dp(48);
            float top = dp(22) + offsetY;
            canvas.save();
            canvas.translate(centerX + offsetX, top + popupHeight * 0.5f);
            canvas.scale(scale, scale);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            paint.setAlpha(Math.max(0, Math.min(255, Math.round(255.0f * alpha))));
            canvas.drawRoundRect(-popupWidth * 0.5f, -popupHeight * 0.5f,
                    popupWidth * 0.5f, popupHeight * 0.5f,
                    dp(11), dp(11), paint);
            paint.setAlpha(255);
            label(canvas, "A", 0.0f, dp(8), dp(27), deck, alpha, 1.0f, 1.0f);
            canvas.restore();

            float keyWidth = Math.min(dp(98), width * 0.28f);
            float keyHeight = height * 0.32f;
            float centerY = height * 0.73f;
            keycap(canvas, centerX, centerY, keyWidth, keyHeight,
                    key, dp(11), 1.0f, 1.0f, 0.0f);
            label(canvas, "a", centerX, centerY + dp(6), dp(21),
                    foreground, 1.0f, 1.0f, 1.0f);
            caption(canvas, exiting ? "CHARACTER PREVIEW  /  EXIT"
                    : "CHARACTER PREVIEW  /  ENTRY", dp(8), dp(14), accent);
            caption(canvas, activeStyle.toUpperCase(), dp(8), height - dp(7), deck);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = currentTheme();
            float width = getWidth();
            float height = getHeight();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            canvas.drawColor(deck);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(0.6f));
            paint.setColor(SoulKeysTheme.hint(theme, FALLBACK_MUTED));
            paint.setAlpha(22);
            for (int i = 1; i < 5; i++) {
                float x = width * i / 5.0f;
                canvas.drawLine(x, dp(22), x, height - dp(17), paint);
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

}
