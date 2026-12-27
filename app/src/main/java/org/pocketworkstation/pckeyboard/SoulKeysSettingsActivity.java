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
     static final String TAG = "SoulKeysSettings";
     static final String PAGE_EXTRA = "soulkeys.settings.page";
     static final String PAGE_HOME = "home";
     static final String PAGE_KEYBOARD = "keyboard";
     static final String PAGE_PROFILES = "profiles";
     static final String PAGE_PRODUCTIVITY = "productivity";
     static final String PAGE_SYSTEM = "system";
     static final String PAGE_ACCESSIBILITY = "accessibility";
     static final String PAGE_SEARCH = "search";
    static final String PAGE_READLINE = "readline_guide";
    static final String PAGE_EMACS = "emacs_guide";
     static final String PAGE_VIM = "vim_guide";
    static final String PAGE_EMACS_CHAPTER_PREFIX = "emacs_chapter:";
    static final String PAGE_READLINE_CHAPTER_PREFIX = "readline_chapter:";
    static final String PAGE_EMACS_LESSON_PREFIX = "emacs_lesson:";
    static final String PAGE_READLINE_LESSON_PREFIX = "readline_lesson:";
     static final int REQUEST_EXPORT_SETTINGS = 7301;
     static final int REQUEST_IMPORT_SETTINGS = 7302;
     static final String PAGE_APPEARANCE = "appearance";
     static final String PAGE_APPEARANCE_COLORS = "appearance_colors";
     static final String PAGE_APPEARANCE_KEYS = "appearance_keys";
     static final String PAGE_APPEARANCE_LABELS = "appearance_labels";
     static final String PAGE_APPEARANCE_HINTS = "appearance_hints";
     static final String PAGE_MOTION = "motion";
     static final String PAGE_SOUND = "sound";
     static final String PAGE_FEEDBACK = "feedback";
     static final String PAGE_MOTION_SHIFT = "motion_shift";
     static final String PAGE_MOTION_FN = "motion_fn";
     static final String PAGE_MOTION_PRESS = "motion_press";
     static final String PAGE_MOTION_POPUP = "motion_popup";

    static final int FALLBACK_TEXT = Color.rgb(198, 202, 216);
     static final int FALLBACK_MUTED = Color.rgb(119, 125, 153);

     SharedPreferences prefs;
     final SoulKeysGuidePages guidePages = new SoulKeysGuidePages(this);
     final SoulKeysSettingsAppearancePages settingsAppearance = new SoulKeysSettingsAppearancePages(this);
     final SoulKeysSettingsMotionSoundPages settingsMotionSound = new SoulKeysSettingsMotionSoundPages(this);
     final SoulKeysSettingsFeedbackPages settingsFeedback = new SoulKeysSettingsFeedbackPages(this);
     final SoulKeysSettingsHomePages settingsHome = new SoulKeysSettingsHomePages(this);
     final SoulKeysSettingsKeyboardProfilePages settingsKeyboardProfile = new SoulKeysSettingsKeyboardProfilePages(this);
     final SoulKeysSettingsProductivityPages settingsProductivity = new SoulKeysSettingsProductivityPages(this);
     final SoulKeysSettingsSystemPages settingsSystem = new SoulKeysSettingsSystemPages(this);
     SoulKeysSoundManager previewSounds;
     SoulKeysMotionDemoView motionPreview;
     SoulKeysControlDeckView homeSignalView;
     SoulKeysThemePreviewView themePreviewView;
     String currentPage = PAGE_HOME;
     ScrollView settingsScrollView;
     final HashMap<String, Integer> pageScrollPositions =
            new HashMap<String, Integer>();
     String appearanceFilter = "All";
     String soundFilter = "Mechanical";
     String motionDemoKind = "soulkeys_press_animation";
     boolean keyboardEnabled;
     boolean keyboardSelected;

    SharedPreferences settingsPreferences() {
        return prefs;
    }

    ArrayList<String[]> guideShortcutSteps(String shortcut) {
        return guidePages.guideShortcutSteps(shortcut);
    }

    String currentTheme() {
        return prefs.getString("soulkeys_theme", "phosphor");
    }

    String installedVersion() {
        return settingsSystem.installedVersion();
    }

    boolean isAppearancePage(String page) {
        return settingsAppearance.isAppearancePage(page);
    }

    void addAppearancePreview(LinearLayout root) {
        settingsAppearance.addAppearancePreview(root);
    }

    int pageBackground() {
        return SoulKeysTheme.keyboardBackground(currentTheme());
    }

    int panelColor() {
        return SoulKeysTheme.background(currentTheme());
    }

    int accentColor() {
        return SoulKeysTheme.accent(currentTheme());
    }

    int textColor() {
        return SoulKeysTheme.text(currentTheme(), FALLBACK_TEXT);
    }

    int mutedColor() {
        return SoulKeysTheme.hint(currentTheme(), FALLBACK_MUTED);
    }

    int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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

     void styleSettingsButton(Button button, int normal, int pressed,
            int foreground, int outline, int radius) {
        button.setBackgroundTintList(null);
        button.setBackground(buttonBackground(normal, pressed, radius, outline));
        button.setTextColor(foreground);
    }

    TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    LinearLayout section(LinearLayout parent, String heading, String description) {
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

    Button action(String label, boolean primary, View.OnClickListener listener) {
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


    void addPageCard(LinearLayout parent, String icon, String title,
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

     void openPage(String page) {
        renderPage(page);
    }

     void chooseSoundPack(LinearLayout parent, final String value, String label) {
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

     void addSlider(LinearLayout parent, String title, String key,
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


     void addToggle(LinearLayout parent, String title, String detail,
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


     void addResetButton(LinearLayout root, String page) {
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


     boolean isPinnablePage(String page) {
        return PAGE_KEYBOARD.equals(page) || isAppearancePage(page)
                || PAGE_MOTION.equals(page) || PAGE_MOTION_SHIFT.equals(page)
                || PAGE_MOTION_PRESS.equals(page)
                || PAGE_MOTION_POPUP.equals(page) || PAGE_SOUND.equals(page)
                || PAGE_FEEDBACK.equals(page) || PAGE_PROFILES.equals(page)
                || PAGE_PRODUCTIVITY.equals(page) || PAGE_SYSTEM.equals(page)
                || PAGE_ACCESSIBILITY.equals(page) || PAGE_READLINE.equals(page)
                || PAGE_EMACS.equals(page) || PAGE_VIM.equals(page);
    }

     List<String> pinnedPages() {
        ArrayList<String> result = new ArrayList<String>();
        String stored = prefs.getString("soulkeys_pinned_pages", "");
        if (stored == null || stored.trim().isEmpty()) return result;
        for (String page : stored.split(",")) {
            if (isPinnablePage(page) && !result.contains(page)) result.add(page);
        }
        return result;
    }

     boolean isPinnedPage(String page) {
        return pinnedPages().contains(page);
    }

     String pageDisplayName(String page) {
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
        if (guidePages.isEmacsChapterPage(page)) return page.substring(PAGE_EMACS_CHAPTER_PREFIX.length());
        if (guidePages.isReadlineChapterPage(page)) return page.substring(PAGE_READLINE_CHAPTER_PREFIX.length());
        if (guidePages.isEmacsLessonPage(page)) return guidePages.guideLessonCommand(page).replace('-', ' ');
        if (guidePages.isReadlineLessonPage(page)) return guidePages.guideLessonCommand(page).replace('-', ' ');
        return "System";
    }

     void togglePinnedPage(String page) {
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

    void addPageHeader(LinearLayout root, String title, String subtitle) {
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


     interface FilterAction {
        void choose(String value);
    }

     void addFilterChips(LinearLayout parent, String[] values,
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

    String paletteGroup(String id) {
        return settingsAppearance.paletteGroup(id);
    }

    void addPaletteGrid(LinearLayout parent) {
        settingsAppearance.addPaletteGrid(parent);
    }

     void addOptionTiles(LinearLayout parent, String preference,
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

    String soundCategoryForPack(String pack) {
        return settingsMotionSound.soundCategoryForPack(pack);
    }

    String selectedMotionStyle() {
        return settingsMotionSound.selectedMotionStyle();
    }

    void addKeyboardStatus(LinearLayout root) {
        settingsHome.addKeyboardStatus(root);
    }


    void addDeckTile(LinearLayout row, String index, String title,
            String detail, String summary, String destination) {
        settingsHome.addDeckTile(row, index, title, detail, summary, destination);
    }

    void refreshKeyboardStatus() {
        settingsHome.refreshKeyboardStatus();
    }

    String keyboardStatusTitle() {
        return settingsHome.keyboardStatusTitle();
    }

    String keyboardStatusDetail() {
        return settingsHome.keyboardStatusDetail();
    }

    void addDeckStatus(LinearLayout root) {
        settingsHome.addDeckStatus(root);
    }
    void addQuickToggle(LinearLayout parent, String title,
            String preference, boolean fallback) {
        settingsHome.addQuickToggle(parent, title, preference, fallback);
    }

    void buildHome(LinearLayout root) {
        settingsHome.buildHome(root);
    }

    void openExternal(String address) {
        settingsHome.openExternal(address);
    }

    String currentThemeLabel() {
        return settingsHome.currentThemeLabel();
    }

    String currentEditorLabel() {
        String mode = SoulKeysPreferences.getLegacyEditorMode(prefs);
        if ("readline".equals(mode)) return "READLINE";
        if ("emacs".equals(mode)) return "EMACS";
        if ("vim".equals(mode)) return "VIM  /  NOT ACTIVE";
        return "STANDARD";
    }

    String motionSummary() {
        return settingsHome.motionSummary();
    }

    String soundSummary() {
        return settingsHome.soundSummary();
    }

    String feedbackSummary() {
        return settingsHome.feedbackSummary();
    }

    void updateHomeSummaries() {
        settingsHome.updateHomeSummaries();
    }


    void showCustomPaletteDialog(String returnPage) {
        settingsAppearance.showCustomPaletteDialog(returnPage);
    }

    void buildAppearance(LinearLayout root) {
        settingsAppearance.buildAppearance(root);
    }

    void buildAppearanceDetail(LinearLayout root, String page) {
        settingsAppearance.buildAppearanceDetail(root, page);
    }


    void applyAppearancePreset(String preset) {
        settingsAppearance.applyAppearancePreset(preset);
    }

    void buildMotion(LinearLayout root) {
        settingsMotionSound.buildMotion(root);
    }

    void buildMotionDetail(LinearLayout root, String page) {
        settingsMotionSound.buildMotionDetail(root, page);
    }


    void buildSound(LinearLayout root) {
        settingsMotionSound.buildSound(root);
    }


    void testHapticFeedback() {
        settingsFeedback.testHapticFeedback();
    }

    void buildFeedback(LinearLayout root) {
        settingsFeedback.buildFeedback(root);
    }

    void stylePreviewDemo(TextView demo) {
        settingsFeedback.stylePreviewDemo(demo);
    }

    void promptKeyLabelColor() {
        settingsAppearance.promptKeyLabelColor();
    }

    void promptHintColor() {
        settingsAppearance.promptHintColor();
    }

    void promptCustomColor(String title, String storageKey, String modeKey,
            String fallback, String page) {
        settingsAppearance.promptCustomColor(title, storageKey, modeKey, fallback, page);
    }

    void promptPreviewTextColor() {
        settingsFeedback.promptPreviewTextColor();
    }



    void addTextHeightSlider(LinearLayout parent, String title, String key) {
        settingsKeyboardProfile.addTextHeightSlider(parent, title, key);
    }

    Button modeChoice(String label, boolean selected, View.OnClickListener listener) {
        return settingsKeyboardProfile.modeChoice(label, selected, listener);
    }

    void buildKeyboard(LinearLayout root) {
        settingsKeyboardProfile.buildKeyboard(root);
    }

    void addKeybindingEditor(LinearLayout root) {
        settingsKeyboardProfile.addKeybindingEditor(root);
    }

    void promptForKeyBinding() {
        settingsKeyboardProfile.promptForKeyBinding();
    }


    void promptForProfile() {
        settingsKeyboardProfile.promptForProfile();
    }

    void confirmDeleteProfile(SoulKeysProfile profile) {
        settingsKeyboardProfile.confirmDeleteProfile(profile);
    }

    void showProfileNameDialog(SoulKeysProfile profile, boolean duplicate) {
        settingsKeyboardProfile.showProfileNameDialog(profile, duplicate);
    }



    void buildProfiles(LinearLayout root) {
        settingsKeyboardProfile.buildProfiles(root);
    }

    void copyText(String label, String value) {
        settingsProductivity.copyText(label, value);
    }

    void showTextEntryDialog(String kind, String title) {
        settingsProductivity.showTextEntryDialog(kind, title);
    }

    void showTextEntryDialog(String kind, String title,
            SoulKeysTextLibrary.Entry existing) {
        settingsProductivity.showTextEntryDialog(kind, title, existing);
    }

    void addTextLibraryEntries(LinearLayout parent, String kind, String emptyMessage) {
        settingsProductivity.addTextLibraryEntries(parent, kind, emptyMessage);
    }

    void saveClipboardEntry() {
        settingsProductivity.saveClipboardEntry();
    }

    void buildProductivity(LinearLayout root) {
        settingsProductivity.buildProductivity(root);
    }

    void launchSettingsExport() {
        settingsProductivity.launchSettingsExport();
    }

    void launchSettingsImport() {
        settingsProductivity.launchSettingsImport();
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

    void resetAllSoulKeysSettings() {
        settingsSystem.resetAllSoulKeysSettings();
    }

    void buildAccessibility(LinearLayout root) {
        settingsSystem.buildAccessibility(root);
    }

    void buildSystem(LinearLayout root) {
        settingsSystem.buildSystem(root);
    }



    void buildSearch(LinearLayout root) {
        settingsSystem.buildSearch(root);
    }

    void renderPage(String requestedPage) {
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
                || guidePages.isGuideSubPage(requestedPage);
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
                String guideParent = guidePages.guideParentPage(page);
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
            guidePages.buildReadlineGuide(root);
        } else if (PAGE_EMACS.equals(page)) {
            guidePages.buildEmacsGuide(root);
        } else if (guidePages.isEmacsChapterPage(page)) {
            buildGuideChapter(root, true, page.substring(PAGE_EMACS_CHAPTER_PREFIX.length()));
        } else if (guidePages.isReadlineChapterPage(page)) {
            buildGuideChapter(root, false, page.substring(PAGE_READLINE_CHAPTER_PREFIX.length()));
        } else if (guidePages.isEmacsLessonPage(page)) {
            buildGuideLesson(root, true, guidePages.guideLessonCategory(page), guidePages.guideLessonCommand(page));
        } else if (guidePages.isReadlineLessonPage(page)) {
            buildGuideLesson(root, false, guidePages.guideLessonCategory(page), guidePages.guideLessonCommand(page));
        } else if (PAGE_VIM.equals(page)) {
            guidePages.buildVimGuide(root);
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














}
