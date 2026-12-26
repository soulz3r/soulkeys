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
    static final String PAGE_READLINE = "readline_guide";
    static final String PAGE_EMACS = "emacs_guide";
    private static final String PAGE_VIM = "vim_guide";
    static final String PAGE_EMACS_CHAPTER_PREFIX = "emacs_chapter:";
    static final String PAGE_READLINE_CHAPTER_PREFIX = "readline_chapter:";
    static final String PAGE_EMACS_LESSON_PREFIX = "emacs_lesson:";
    static final String PAGE_READLINE_LESSON_PREFIX = "readline_lesson:";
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

    static final int FALLBACK_TEXT = Color.rgb(198, 202, 216);
    private static final int FALLBACK_MUTED = Color.rgb(119, 125, 153);

    private SharedPreferences prefs;
    private final SoulKeysGuidePages guidePages = new SoulKeysGuidePages(this);
    private SoulKeysSoundManager previewSounds;
    private SoulKeysMotionDemoView motionPreview;
    private SoulKeysControlDeckView homeSignalView;
    private SoulKeysThemePreviewView themePreviewView;
    private String currentPage = PAGE_HOME;
    private ScrollView settingsScrollView;
    private final HashMap<String, Integer> pageScrollPositions =
            new HashMap<String, Integer>();
    private String appearanceFilter = "All";
    private String soundFilter = "Mechanical";
    private String motionDemoKind = "soulkeys_press_animation";
    private boolean keyboardEnabled;
    private boolean keyboardSelected;

    SharedPreferences settingsPreferences() {
        return prefs;
    }

    ArrayList<String[]> guideShortcutSteps(String shortcut) {
        return guidePages.guideShortcutSteps(shortcut);
    }

    String currentTheme() {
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
        themePreviewView = new SoulKeysThemePreviewView(this);
        themePreviewView.setContentDescription(
                "Live six-row keyboard preview using the selected palette, keycap geometry and label styling.");
        previewCard.addView(themePreviewView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(158)));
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
        if (guidePages.isEmacsChapterPage(page)) return page.substring(PAGE_EMACS_CHAPTER_PREFIX.length());
        if (guidePages.isReadlineChapterPage(page)) return page.substring(PAGE_READLINE_CHAPTER_PREFIX.length());
        if (guidePages.isEmacsLessonPage(page)) return guidePages.guideLessonCommand(page).replace('-', ' ');
        if (guidePages.isReadlineLessonPage(page)) return guidePages.guideLessonCommand(page).replace('-', ' ');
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

        homeSignalView = new SoulKeysControlDeckView(this);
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

    String currentEditorLabel() {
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
        motionPreview = new SoulKeysMotionDemoView(this);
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
