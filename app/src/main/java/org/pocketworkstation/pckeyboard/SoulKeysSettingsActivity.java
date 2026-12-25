package org.pocketworkstation.pckeyboard;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.HorizontalScrollView;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** SoulKeys settings hub with focused appearance, motion, sound and feedback screens. */
public final class SoulKeysSettingsActivity extends Activity {
    private static final String PAGE_EXTRA = "soulkeys.settings.page";
    private static final String PAGE_HOME = "home";
    private static final String PAGE_APPEARANCE = "appearance";
    private static final String PAGE_MOTION = "motion";
    private static final String PAGE_SOUND = "sound";
    private static final String PAGE_FEEDBACK = "feedback";

    private static final int FALLBACK_TEXT = Color.rgb(198, 202, 216);
    private static final int FALLBACK_MUTED = Color.rgb(119, 125, 153);

    private SharedPreferences prefs;
    private SoulKeysSoundManager previewSounds;
    private MotionDemoView motionPreview;
    private String currentPage = PAGE_HOME;
    private boolean hasResumed;
    private String appearanceFilter = "All";
    private String soundFilter = "System";
    private String motionDemoKind = "soulkeys_press_animation";

    private String currentTheme() {
        return prefs.getString("soulkeys_theme", "phosphor");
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
        button.setTextColor(primary ? pageBackground() : textColor());
        button.setPadding(dp(14), dp(10), dp(14), dp(10));
        button.setBackground(surface(primary ? accentColor() : panelColor(), 13));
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
        Intent intent = new Intent(this, SoulKeysSettingsActivity.class);
        intent.putExtra(PAGE_EXTRA, page);
        startActivity(intent);
    }

    private void chooseTheme(LinearLayout parent, final String value, String label) {
        boolean selected = value.equals(currentTheme());
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label + (selected ? "  ✓" : ""));
        button.setTextColor(SoulKeysTheme.text(value, FALLBACK_TEXT));
        GradientDrawable swatch = surface(SoulKeysTheme.background(value), 13);
        swatch.setStroke(dp(selected ? 2 : 1),
                selected ? accentColor() : SoulKeysTheme.accent(value));
        button.setBackground(swatch);
        button.setOnClickListener(view -> {
            prefs.edit().putString("soulkeys_theme", value).apply();
            recreate();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(7);
        parent.addView(button, params);
    }

    private void chooseOption(LinearLayout parent, final String preference,
            final String defaultValue, final String value, String label) {
        boolean selected = value.equals(prefs.getString(preference, defaultValue));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button choose = new Button(this);
        choose.setAllCaps(false);
        choose.setText(label + (selected ? "  ✓" : ""));
        choose.setTextSize(13);
        choose.setTextColor(selected ? pageBackground() : textColor());
        choose.setBackground(surface(selected ? accentColor() : pageBackground(), 12));
        choose.setOnClickListener(view -> {
            prefs.edit().putString(preference, value).apply();
            recreate();
        });
        row.addView(choose, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Button demo = new Button(this);
        demo.setAllCaps(false);
        demo.setText("Demo");
        demo.setTextSize(12);
        demo.setTextColor(textColor());
        demo.setBackground(surface(panelColor(), 12));
        demo.setOnClickListener(view -> {
            if (motionPreview != null) motionPreview.play(preference, value);
        });
        LinearLayout.LayoutParams demoParams = new LinearLayout.LayoutParams(
                dp(82), LinearLayout.LayoutParams.WRAP_CONTENT);
        demoParams.leftMargin = dp(8);
        row.addView(demo, demoParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(7);
        parent.addView(row, rowParams);
    }

    private void chooseSoundPack(LinearLayout parent, final String value, String label) {
        boolean selected = value.equals(prefs.getString("soulkeys_sound_pack", "gboard"));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button select = new Button(this);
        select.setAllCaps(false);
        select.setText(label + (selected ? "  ✓" : ""));
        select.setTextSize(13);
        select.setTextColor(selected ? pageBackground() : textColor());
        select.setBackground(surface(selected ? accentColor() : pageBackground(), 12));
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
        preview.setTextColor(textColor());
        preview.setBackground(surface(panelColor(), 12));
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
                value.setText((progress + min) + suffix);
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
        toggle.setOnCheckedChangeListener((button, checked) ->
                prefs.edit().putBoolean(key, checked).apply());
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
                        .remove("soulkeys_key_radius")
                        .remove("soulkeys_key_gap");
            } else if (PAGE_MOTION.equals(page)) {
                editor.remove("soulkeys_press_scale")
                        .remove("soulkeys_press_animation")
                        .remove("soulkeys_shift_animation")
                        .remove("soulkeys_fn_animation")
                        .remove("soulkeys_popup_animation");
            } else if (PAGE_SOUND.equals(page)) {
                editor.remove("sound_on")
                        .remove("soulkeys_sound_pack")
                        .remove("soulkeys_sound_volume");
            } else if (PAGE_FEEDBACK.equals(page)) {
                editor.remove("soulkeys_preview_enabled")
                        .remove("soulkeys_preview_size")
                        .remove("soulkeys_preview_duration")
                        .remove("vibrate_on");
            }
            editor.apply();
            renderPage(currentPage);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        params.topMargin = dp(18);
        root.addView(reset, params);
    }


    private void addPageHeader(LinearLayout root, String title, String subtitle) {
        TextView heading = text(title, 27, textColor());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(heading);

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
            chip.setMinHeight(dp(38));
            chip.setMinimumHeight(dp(38));
            chip.setPadding(dp(14), 0, dp(14), 0);
            chip.setTextColor(active ? pageBackground() : textColor());
            chip.setBackground(surface(active ? accentColor() : panelColor(), 20));
            chip.setOnClickListener(view -> action.choose(value));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(38));
            params.rightMargin = dp(7);
            chips.addView(chip, params);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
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
            tile.setTextColor(SoulKeysTheme.text(id, FALLBACK_TEXT));
            GradientDrawable swatch = surface(SoulKeysTheme.background(id), 13);
            swatch.setStroke(dp(selected ? 2 : 1),
                    selected ? SoulKeysTheme.accent(id) : SoulKeysTheme.functionBackground(id));
            tile.setBackground(swatch);
            tile.setContentDescription(palette[1] + (selected ? ", selected" : ""));
            tile.setOnClickListener(view -> {
                prefs.edit().putString("soulkeys_theme", id).apply();
                renderPage(PAGE_APPEARANCE);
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
            tile.setTextColor(selected ? pageBackground() : textColor());
            tile.setBackground(surface(selected ? accentColor() : pageBackground(), 12));
            tile.setMinHeight(dp(52));
            tile.setMinimumHeight(dp(52));
            tile.setPadding(dp(8), dp(7), dp(8), dp(7));
            tile.setContentDescription(label + (selected ? ", selected" : ""));
            tile.setOnClickListener(view -> {
                prefs.edit().putString(preference, value).apply();
                renderPage(PAGE_MOTION);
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
        String defaultIme = android.provider.Settings.Secure.getString(
                getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
        String enabledImes = android.provider.Settings.Secure.getString(
                getContentResolver(), android.provider.Settings.Secure.ENABLED_INPUT_METHODS);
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
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        params.topMargin = dp(12);
        card.addView(manage, params);
    }


    private void buildHome(LinearLayout root) {
        addPageHeader(root, "Your keyboard. Your way.",
                "A focused control center for the way you type.");

        LinearLayout previewCard = section(root, "Keyboard appearance",
                currentThemeLabel() + " · Live palette preview");
        ThemePreviewView preview = new ThemePreviewView(this);
        previewCard.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(112)));

        addKeyboardStatus(root);

        LinearLayout quick = section(root, "Quick controls",
                "The everyday switches, without another trip through settings.");
        addToggle(quick, "Key sounds", "Play the selected sound on a fresh key press.",
                "sound_on", false);
        addToggle(quick, "Haptic feedback", "Vibrate when a key is pressed.",
                "vibrate_on", false);
        addToggle(quick, "Character preview", "Show the enlarged character above printable keys.",
                "soulkeys_preview_enabled", true);

        addPageCard(root, "Aa", "Appearance", "Palettes, keycap shape and spacing.",
                PAGE_APPEARANCE, currentThemeLabel());
        addPageCard(root, "◌", "Motion & animation",
                "Shift, Fn, keypress and popup behavior.",
                PAGE_MOTION, motionSummary());
        addPageCard(root, "♫", "Sound library",
                "System clicks, classic packs, switches and synthesized tones.",
                PAGE_SOUND, soundSummary());
        addPageCard(root, "✦", "Touch feedback",
                "Haptics and character-preview tuning.",
                PAGE_FEEDBACK, feedbackSummary());

        LinearLayout about = section(root, "About SoulKeys",
                "An open-source keyboard built around comfortable text editing.");
        about.addView(text("Version 0.0.5 · Architecture foundation", 12, mutedColor()));
    }

    private String currentThemeLabel() {
        return currentTheme().replace('-', ' ');
    }

    private String motionSummary() {
        return prefs.getString("soulkeys_press_animation", "spring") + " · "
                + prefs.getString("soulkeys_fn_animation", "morph") + " · "
                + prefs.getString("soulkeys_shift_animation", "morph");
    }

    private String soundSummary() {
        String pack = prefs.getString("soulkeys_sound_pack", "gboard");
        int volume = Math.max(0, Math.min(100, prefs.getInt("soulkeys_sound_volume", 65)));
        return (prefs.getBoolean("sound_on", false) ? "Enabled" : "Muted")
                + " · " + pack + " · " + volume + "%";
    }

    private String feedbackSummary() {
        return (prefs.getBoolean("vibrate_on", false) ? "Haptics on" : "Haptics off")
                + " · " + (prefs.getBoolean("soulkeys_preview_enabled", true)
                        ? "Character preview on" : "Character preview off");
    }


    private void buildAppearance(LinearLayout root) {
        addPageHeader(root, "Appearance", "Shape the keyboard's visual identity.");

        LinearLayout previewCard = section(root, "Live preview",
                "Your selected palette is reflected on the keyboard itself.");
        ThemePreviewView preview = new ThemePreviewView(this);
        previewCard.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(120)));

        LinearLayout themes = section(root, "Color palettes",
                "Browse all 44 palettes. Changes apply immediately.");
        addFilterChips(themes,
                new String[] {"All", "Phosphor", "Catppuccin", "Dracula", "Tokyo Night", "More"},
                appearanceFilter, value -> {
                    appearanceFilter = value;
                    renderPage(PAGE_APPEARANCE);
                });
        addPaletteGrid(themes);

        LinearLayout geometry = section(root, "Keycap geometry",
                "Adjust the shape and separation of individual keycaps.");
        addSlider(geometry, "Corner radius", "soulkeys_key_radius",
                4, 16, 10, " dp");
        addSlider(geometry, "Key separation", "soulkeys_key_gap",
                0, 6, 2, " dp");

        addResetButton(root, PAGE_APPEARANCE);
    }


    private void buildMotion(LinearLayout root) {
        addPageHeader(root, "Motion & animation",
                "Choose how the keyboard responds, transitions and settles.");

        LinearLayout demoCard = section(root, "Animation preview",
                "Select a behavior below, then replay it here.");
        motionPreview = new MotionDemoView(this);
        demoCard.addView(motionPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(132)));
        String[] kinds = {"soulkeys_shift_animation", "soulkeys_fn_animation",
                "soulkeys_press_animation", "soulkeys_popup_animation"};
        String[] labels = {"Shift", "Fn", "Keypress", "Popup"};
        String selectedLabel = motionDemoKind.equals(kinds[0]) ? labels[0]
                : motionDemoKind.equals(kinds[1]) ? labels[1]
                : motionDemoKind.equals(kinds[3]) ? labels[3] : labels[2];
        addFilterChips(demoCard, labels, selectedLabel, value -> {
            for (int i = 0; i < labels.length; i++) {
                if (labels[i].equals(value)) motionDemoKind = kinds[i];
            }
            renderPage(PAGE_MOTION);
        });
        Button replay = action("Replay selected animation", true,
                view -> motionPreview.play(motionDemoKind, selectedMotionStyle()));
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        replayParams.topMargin = dp(9);
        demoCard.addView(replay, replayParams);
        motionPreview.play(motionDemoKind, selectedMotionStyle());

        LinearLayout shift = section(root, "Shift transition",
                "How lowercase letters and alternate hints become uppercase.");
        addOptionTiles(shift, "soulkeys_shift_animation", "morph",
                new String[] {"morph","flip","cascade","slide","ripple","zoom","off"},
                new String[] {"Hint Morph","Vertical Flip","Cascade","Slide","Ripple","Zoom","Off"});

        LinearLayout fn = section(root, "Fn layer transition",
                "How the typing layer transforms into terminal controls.");
        addOptionTiles(fn, "soulkeys_fn_animation", "morph",
                new String[] {"morph","cascade","crossfade","slide","flip","ripple","zoom","dissolve","off"},
                new String[] {"Morph","Cascade","Crossfade","Slide","Vertical Flip","Ripple","Zoom","Dissolve","Off"});

        LinearLayout press = section(root, "Keypress response",
                "The visual response when a key is pressed and released.");
        addOptionTiles(press, "soulkeys_press_animation", "spring",
                new String[] {"spring","soft","impact","bounce","glow","pulse","tilt","squish","off"},
                new String[] {"Spring","Soft","Impact","Bounce","Glow","Pulse","Tilt","Squish","Off"});

        LinearLayout popup = section(root, "Character popup",
                "How the enlarged character preview appears and disappears.");
        addOptionTiles(popup, "soulkeys_popup_animation", "bounce",
                new String[] {"bounce","soft","elastic","fade","slide","off"},
                new String[] {"Bounce","Soft","Elastic","Fade","Slide","Off"});

        addResetButton(root, PAGE_MOTION);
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

        LinearLayout packs = section(root, "Sound packs",
                "Preview a pack before selecting it. Only one pack is active at a time.");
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


    private void buildFeedback(LinearLayout root) {
        addPageHeader(root, "Touch feedback",
                "Tune the small details that make typing feel responsive.");

        LinearLayout haptics = section(root, "Haptics",
                "Use Android vibration independently from sound effects.");
        addToggle(haptics, "Haptic feedback", "Vibrate on a fresh key press.",
                "vibrate_on", false);

        LinearLayout preview = section(root, "Character preview",
                "A preview appears above printable keys, not modifiers or icons.");
        motionPreview = new MotionDemoView(this);
        motionPreview.play("soulkeys_popup_animation",
                prefs.getString("soulkeys_popup_animation", "bounce"));
        preview.addView(motionPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(112)));
        addToggle(preview, "Show character preview",
                "Display the enlarged character while a key is pressed.",
                "soulkeys_preview_enabled", true);
        addSlider(preview, "Character size", "soulkeys_preview_size",
                20, 34, 26, " sp");
        addSlider(preview, "Minimum visibility", "soulkeys_preview_duration",
                120, 360, 180, " ms");

        addResetButton(root, PAGE_FEEDBACK);
    }


    private void renderPage(String page) {
        currentPage = page;
        if (motionPreview != null) {
            motionPreview.stop();
            motionPreview = null;
        }

        LinearLayout root = column();
        root.setGravity(Gravity.TOP);
        root.setPadding(dp(18), dp(18), dp(18), dp(28));
        root.setBackgroundColor(pageBackground());

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setMinimumHeight(dp(48));
        if (!PAGE_HOME.equals(page)) {
            Button back = new Button(this);
            back.setText("‹");
            back.setTextSize(27);
            back.setAllCaps(false);
            back.setTextColor(textColor());
            back.setBackground(surface(panelColor(), 14));
            back.setMinHeight(dp(44));
            back.setMinimumHeight(dp(44));
            back.setOnClickListener(view -> finish());
            LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(dp(48), dp(44));
            top.addView(back, backParams);
        }

        TextView brand = text("soulkeys", 16, accentColor());
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        brandParams.leftMargin = PAGE_HOME.equals(page) ? 0 : dp(10);
        top.addView(brand, brandParams);

        TextView tag = text(PAGE_HOME.equals(page) ? "CONTROL CENTER" : "SETTINGS",
                10, mutedColor());
        tag.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        top.addView(tag);
        root.addView(top);

        if (PAGE_APPEARANCE.equals(page)) {
            buildAppearance(root);
        } else if (PAGE_MOTION.equals(page)) {
            buildMotion(root);
        } else if (PAGE_SOUND.equals(page)) {
            buildSound(root);
        } else if (PAGE_FEEDBACK.equals(page)) {
            buildFeedback(root);
        } else {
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
            int left = 0;
            int topInset = 0;
            int right = 0;
            int bottom = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(
                        WindowInsets.Type.displayCutout() | WindowInsets.Type.systemGestures());
                left = safe.left;
                topInset = safe.top;
                right = safe.right;
                bottom = safe.bottom;
            } else if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                android.view.DisplayCutout cutout = insets.getDisplayCutout();
                left = cutout.getSafeInsetLeft();
                topInset = cutout.getSafeInsetTop();
                right = cutout.getSafeInsetRight();
                bottom = cutout.getSafeInsetBottom();
            }
            scroll.setPadding(dp(12) + left, dp(10) + topInset,
                    dp(12) + right, dp(18) + bottom);
            return insets;
        });
        setContentView(scroll);

        getWindow().setStatusBarColor(pageBackground());
        getWindow().setNavigationBarColor(pageBackground());
        enterImmersive();
        scroll.requestApplyInsets();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);

        if (!prefs.contains("soulkeys_press_animation")
                && prefs.contains("soulkeys_press_scale")
                && !prefs.getBoolean("soulkeys_press_scale", true)) {
            prefs.edit().putString("soulkeys_press_animation", "off").apply();
        }
        String page = getIntent().getStringExtra(PAGE_EXTRA);
        if (page == null) page = PAGE_HOME;
        if (PAGE_SOUND.equals(page)) {
            previewSounds = new SoulKeysSoundManager(this);
            previewSounds.configure(prefs);
        }
        renderPage(page);
    }

    @Override protected void onResume() {
        super.onResume();
        if (hasResumed) {
            // Refresh the hub summaries after returning from a detail page.
            renderPage(currentPage);
        }
        hasResumed = true;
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


    private void enterImmersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enterImmersive();
    }

    private final class ThemePreviewView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ThemePreviewView(android.content.Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = currentTheme();
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(SoulKeysTheme.keyboardBackground(theme));
            int[] colors = {
                SoulKeysTheme.background(theme),
                SoulKeysTheme.functionBackground(theme),
                SoulKeysTheme.pressedBackground(theme)
            };
            String[] labels = {"a", "S", "⌘"};
            float gap = dp(9);
            float keyWidth = (width - gap * 5.0f) / 4.0f;
            float keyHeight = height * 0.54f;
            float top = (height - keyHeight) * 0.5f;
            for (int i = 0; i < 4; i++) {
                float left = gap + i * (keyWidth + gap);
                paint.setColor(colors[i == 3 ? 2 : i == 1 ? 1 : 0]);
                canvas.drawRoundRect(left, top, left + keyWidth, top + keyHeight,
                        dp(11), dp(11), paint);
                paint.setColor(SoulKeysTheme.text(theme, FALLBACK_TEXT));
                paint.setTextSize(dp(18));
                paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                paint.setTextAlign(Paint.Align.CENTER);
                String label = i == 3 ? "↵" : labels[i % labels.length];
                canvas.drawText(label, left + keyWidth * 0.5f,
                        top + keyHeight * 0.62f, paint);
            }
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
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void play(String nextKind, String nextStyle) {
            kind = nextKind;
            style = nextStyle;
            if (animator != null) animator.cancel();
            animator = ValueAnimator.ofFloat(0.0f, 1.0f, 0.0f);
            animator.setDuration(760L);
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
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

        private void rounded(Canvas canvas, float left, float top, float right,
                float bottom, int color, float radius) {
            paint.setColor(color);
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        }

        private void drawLabel(Canvas canvas, String label, float x, float baseline,
                float size, int color, float alpha, float scaleX, float scaleY) {
            paint.setColor(color);
            paint.setAlpha(Math.max(0, Math.min(255, Math.round(alpha * 255.0f))));
            paint.setTextSize(size);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            canvas.save();
            canvas.translate(x, baseline);
            canvas.scale(Math.max(0.05f, scaleX), Math.max(0.05f, scaleY));
            canvas.drawText(label, 0.0f, 0.0f, paint);
            canvas.restore();
            paint.setAlpha(255);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            String theme = currentTheme();
            int deck = SoulKeysTheme.keyboardBackground(theme);
            int key = SoulKeysTheme.background(theme);
            int function = SoulKeysTheme.functionBackground(theme);
            int pressed = SoulKeysTheme.pressedBackground(theme);
            int label = SoulKeysTheme.text(theme, FALLBACK_TEXT);
            int accent = SoulKeysTheme.accent(theme);
            float width = getWidth();
            float height = getHeight();
            canvas.drawColor(deck);

            float gap = dp(8);
            float keyWidth = (width - gap * 6.0f) / 5.0f;
            float keyHeight = height * 0.43f;
            float keyTop = height * 0.49f;
            float centerY = keyTop + keyHeight * 0.5f;
            String[] letters = {"a", "s", "d", "f", "g"};
            String[] fnLabels = {"Esc", "F1", "F2", "F3", "F4"};
            String[] shiftLabels = {"A", "S", "D", "F", "G"};
            boolean popup = "soulkeys_popup_animation".equals(kind);
            boolean fn = "soulkeys_fn_animation".equals(kind);
            boolean shift = "soulkeys_shift_animation".equals(kind);
            boolean press = "soulkeys_press_animation".equals(kind);

            float wave = (float) Math.sin(Math.PI * progress);
            float targetProgress = progress;
            if ("cascade".equals(style)) targetProgress = Math.max(0.0f, Math.min(1.0f,
                    (progress - 0.12f) / 0.88f));
            for (int i = 0; i < 5; i++) {
                float delay = ("cascade".equals(style) || "dissolve".equals(style))
                        ? i * 0.07f : 0.0f;
                float p = Math.max(0.0f, Math.min(1.0f, targetProgress - delay));
                float left = gap + i * (keyWidth + gap);
                float scaleX = 1.0f;
                float scaleY = 1.0f;
                float rotation = 0.0f;
                float alpha = 1.0f;
                float keyLift = 0.0f;

                if (press && i == 2) {
                    if ("squish".equals(style)) {
                        scaleX = 1.0f + 0.03f * wave;
                        scaleY = 1.0f - 0.13f * wave;
                    } else if ("tilt".equals(style)) {
                        rotation = -3.0f * wave;
                        scaleX = 1.0f - 0.025f * wave;
                    } else if ("impact".equals(style)) {
                        scaleX = 1.0f - 0.11f * progress;
                        scaleY = 1.0f - 0.11f * progress;
                        keyLift = -dp(2) * wave;
                    } else if ("glow".equals(style) || "pulse".equals(style)) {
                        scaleX = 1.0f - 0.025f * wave;
                        scaleY = scaleX;
                    } else if ("bounce".equals(style)) {
                        scaleX = 1.0f - 0.065f * wave;
                        scaleY = 1.0f - 0.065f * wave;
                        keyLift = -dp(3) * wave;
                    } else if ("soft".equals(style)) {
                        scaleX = 1.0f - 0.035f * wave;
                        scaleY = scaleX;
                    } else if (!"off".equals(style)) {
                        scaleX = 1.0f - 0.055f * wave;
                        scaleY = scaleX;
                        keyLift = -dp(2) * wave;
                    }
                } else if ((fn || shift) && i == 2) {
                    if ("flip".equals(style)) {
                        scaleY = Math.abs(1.0f - 2.0f * p);
                    } else if ("slide".equals(style)) {
                        keyLift = -dp(8) * wave;
                    } else if ("ripple".equals(style)) {
                        scaleX = 0.82f + 0.18f * Math.abs(1.0f - 2.0f * p);
                        scaleY = 0.92f + 0.08f * Math.abs(1.0f - 2.0f * p);
                    } else if ("zoom".equals(style)) {
                        scaleX = 0.72f + 0.28f * Math.abs(1.0f - 2.0f * p);
                        scaleY = scaleX;
                    } else if ("dissolve".equals(style)) {
                        alpha = Math.abs(1.0f - 2.0f * p);
                    } else if (!"off".equals(style)) {
                        scaleX = 0.9f + 0.1f * Math.abs(1.0f - 2.0f * p);
                    }
                    rotation = ("morph".equals(style) || "cascade".equals(style))
                            ? wave * 1.8f : 0.0f;
                }

                float cx = left + keyWidth * 0.5f;
                canvas.save();
                canvas.translate(cx, centerY + keyLift);
                canvas.rotate(rotation);
                canvas.scale(scaleX, scaleY);
                boolean transitionColor = press || ((fn || shift) && !"off".equals(style));
                int keyColor = i == 2 && transitionColor && progress > 0.0f
                        ? pressed : (i == 0 || i == 4 ? function : key);
                rounded(canvas, -keyWidth * 0.5f, -keyHeight * 0.5f,
                        keyWidth * 0.5f, keyHeight * 0.5f, keyColor, dp(10));
                String currentLabel = letters[i];
                String targetLabel = fn ? fnLabels[i] : shiftLabels[i];
                if ((fn || shift) && !"off".equals(style)) {
                    if (shift && i == 2 && "morph".equals(style)) {
                        float hintX = keyWidth * 0.27f * (1.0f - p);
                        float hintY = -keyHeight * 0.5f + dp(14)
                                + (dp(5) - (-keyHeight * 0.5f + dp(14))) * p;
                        float hintSize = dp(10) + dp(7) * p;
                        drawLabel(canvas, letters[i], 0,
                                dp(5) + dp(2) * p, dp(17), label,
                                1.0f - p, 1.0f, 1.0f);
                        drawLabel(canvas, targetLabel, hintX, hintY, hintSize, accent,
                                1.0f, 1.0f, 1.0f);
                        canvas.restore();
                        continue;
                    }
                    float oldAlpha = 1.0f - p;
                    float newAlpha = p;
                    float oldScaleX = 1.0f;
                    float oldScaleY = 1.0f;
                    float newScaleX = 1.0f;
                    float newScaleY = 1.0f;
                    float oldX = 0.0f;
                    float newX = 0.0f;
                    float oldY = dp(5);
                    float newY = dp(5);
                    if ("flip".equals(style)) {
                        oldScaleY = Math.max(0.06f, 1.0f - 2.0f * p);
                        newScaleY = Math.max(0.06f, 2.0f * p - 1.0f);
                    } else if ("slide".equals(style)) {
                        oldX = -dp(12) * p;
                        newX = dp(12) * (1.0f - p);
                    } else if ("ripple".equals(style) || "morph".equals(style)) {
                        oldScaleX = 1.0f - 0.18f * p;
                        oldScaleY = oldScaleX;
                        newScaleX = 0.82f + 0.18f * p;
                        newScaleY = newScaleX;
                    } else if ("zoom".equals(style)) {
                        oldScaleX = 1.0f - 0.75f * p;
                        oldScaleY = oldScaleX;
                        newScaleX = 0.25f + 0.75f * p;
                        newScaleY = newScaleX;
                    } else if ("dissolve".equals(style)) {
                        oldAlpha = p < 0.5f ? 1.0f - p * 2.0f : 0.0f;
                        newAlpha = p < 0.5f ? 0.0f : (p - 0.5f) * 2.0f;
                    }
                    drawLabel(canvas, letters[i], oldX, oldY, dp(17), label,
                            oldAlpha, oldScaleX, oldScaleY);
                    drawLabel(canvas, targetLabel, newX, newY, dp(17), label,
                            newAlpha, newScaleX, newScaleY);
                } else {
                    if (fn && !"off".equals(style) && progress > 0.5f) {
                        currentLabel = fnLabels[i];
                    } else if (shift && !"off".equals(style) && progress > 0.5f) {
                        currentLabel = shiftLabels[i];
                    }
                    drawLabel(canvas, currentLabel, 0, dp(5), dp(17), label,
                            alpha, 1.0f, 1.0f);
                }
                if (press && i == 2 && ("glow".equals(style) || "pulse".equals(style))) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(1.5f));
                    paint.setColor(accent);
                    paint.setAlpha(Math.round(180.0f * wave));
                    canvas.drawRoundRect(-keyWidth * 0.5f - dp(2),
                            -keyHeight * 0.5f - dp(2),
                            keyWidth * 0.5f + dp(2), keyHeight * 0.5f + dp(2),
                            dp(12), dp(12), paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setAlpha(255);
                }
                canvas.restore();
            }

            if (popup) {
                float previewWidth = dp(54);
                float previewHeight = dp(42);
                float centerX = width * 0.5f;
                float top = height * 0.03f;
                float popupScale = "off".equals(style) ? 1.0f
                        : ("bounce".equals(style) || "elastic".equals(style)
                                ? 0.65f + 0.35f * progress : 0.8f + 0.2f * progress);
                float popupAlpha = "fade".equals(style) ? progress
                        : ("off".equals(style) ? 1.0f : 0.35f + 0.65f * progress);
                float popupX = "slide".equals(style) ? (1.0f - progress) * dp(22) : 0.0f;
                canvas.save();
                canvas.translate(centerX + popupX, top + previewHeight * 0.5f);
                canvas.scale(popupScale, popupScale);
                paint.setColor(accent);
                paint.setAlpha(Math.max(0, Math.min(255, Math.round(255 * popupAlpha))));
                canvas.drawRoundRect(-previewWidth * 0.5f, -previewHeight * 0.5f,
                        previewWidth * 0.5f, previewHeight * 0.5f,
                        dp(10), dp(10), paint);
                paint.setAlpha(255);
                drawLabel(canvas, "A", 0, dp(7), dp(24), deck, popupAlpha, 1.0f, 1.0f);
                paint.setAlpha(255);
                canvas.restore();
            }
        }
    }
}
