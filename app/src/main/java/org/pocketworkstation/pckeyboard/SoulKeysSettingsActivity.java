package org.pocketworkstation.pckeyboard;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Switch;

/** SoulKeys-owned appearance and interaction settings. */
public final class SoulKeysSettingsActivity extends Activity {
    private static final int BG = Color.rgb(21, 24, 34);
    private static final int PANEL = Color.rgb(27, 31, 42);
    private static final int ACCENT = Color.rgb(184, 228, 155);
    private static final int TEXT = Color.rgb(198, 202, 216);
    private static final int MUTED = Color.rgb(119, 125, 153);
    private SharedPreferences prefs;
    private SoulKeysSoundManager previewSounds;

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable surface(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        return v;
    }

    private LinearLayout section(LinearLayout parent, String heading, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(surface(PANEL, 16));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.topMargin = dp(14);
        parent.addView(card, cp);
        TextView title = text(heading, 18, TEXT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        card.addView(title);
        TextView detail = text(description, 13, MUTED);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(5);
        card.addView(detail, detailParams);
        return card;
    }

    private void chooseTheme(LinearLayout parent, final String value, String label) {
        Button b = new Button(this);
        b.setAllCaps(false);
        boolean selected = value.equals(prefs.getString("soulkeys_theme", "phosphor"));
        b.setText(label + (selected ? "  ✓" : ""));
        b.setTextColor(SoulKeysTheme.text(value, TEXT));
        GradientDrawable swatch = surface(SoulKeysTheme.background(value), 12);
        swatch.setStroke(dp(selected ? 2 : 1),
                selected ? ACCENT : SoulKeysTheme.accent(value));
        b.setBackground(swatch);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                prefs.edit().putString("soulkeys_theme", value).apply();
                recreate();
            }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(8);
        parent.addView(b, p);
    }

    private void chooseOption(LinearLayout parent, final String preference,
            final String defaultValue, final String value, String label) {
        boolean selected = value.equals(prefs.getString(preference, defaultValue));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label + (selected ? "  ✓" : ""));
        button.setTextColor(selected ? BG : TEXT);
        button.setBackground(surface(selected ? ACCENT : Color.rgb(34, 40, 58), 12));
        button.setOnClickListener(view -> {
            prefs.edit().putString(preference, value).apply();
            recreate();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(8);
        parent.addView(button, params);
    }

    private void chooseSoundPack(LinearLayout parent,
            final String value, String label) {
        boolean selected = value.equals(prefs.getString("soulkeys_sound_pack", "gboard"));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button select = new Button(this);
        select.setAllCaps(false);
        select.setText(label + (selected ? "  ✓" : ""));
        select.setTextColor(selected ? BG : TEXT);
        select.setBackground(surface(selected ? ACCENT : Color.rgb(34, 40, 58), 12));
        select.setOnClickListener(view -> {
            prefs.edit().putString("soulkeys_sound_pack", value).apply();
            recreate();
        });
        LinearLayout.LayoutParams selectParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        row.addView(select, selectParams);

        Button preview = new Button(this);
        preview.setAllCaps(false);
        preview.setText("Preview");
        preview.setTextColor(TEXT);
        preview.setBackground(surface(Color.rgb(48, 56, 79), 12));
        preview.setOnClickListener(view -> {
            if (previewSounds != null) {
                previewSounds.configure(prefs);
                previewSounds.preview(value, 'a');
            }
        });
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        previewParams.leftMargin = dp(8);
        row.addView(preview, previewParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(8);
        parent.addView(row, rowParams);
    }

    private void addSlider(LinearLayout parent, String title, String key,
            int min, int max, int fallback, String suffix) {
        TextView label = text(title, 14, TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        parent.addView(label, lp);
        final TextView value = text("", 13, ACCENT);
        parent.addView(value);
        SeekBar slider = new SeekBar(this);
        slider.setMax(max - min);
        int initial = Math.max(min, Math.min(max, prefs.getInt(key, fallback)));
        slider.setProgress(initial - min);
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        parent.addView(slider);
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
    }

    private void addToggle(LinearLayout parent, String title, String detail,
            final String key, boolean fallback) {
        Switch toggle = new Switch(this);
        toggle.setText(title);
        toggle.setTextColor(TEXT);
        toggle.setTextSize(15);
        toggle.setPadding(0, dp(12), 0, dp(8));
        toggle.setChecked(prefs.getBoolean(key, fallback));
        toggle.setOnCheckedChangeListener((button, checked) ->
                prefs.edit().putBoolean(key, checked).apply());
        parent.addView(toggle);
        TextView help = text(detail, 12, MUTED);
        parent.addView(help);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        previewSounds = new SoulKeysSoundManager(this);
        previewSounds.configure(prefs);
        // Preserve a previous explicit "pressed-key scale off" choice when the
        // old boolean setting is replaced by the richer motion preset selector.
        if (!prefs.contains("soulkeys_press_animation")
                && prefs.contains("soulkeys_press_scale")
                && !prefs.getBoolean("soulkeys_press_scale", true)) {
            prefs.edit().putString("soulkeys_press_animation", "off").apply();
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(24), dp(22), dp(28));
        root.setBackgroundColor(BG);

        TextView title = text("Appearance & motion", 27, ACCENT);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);
        TextView subtitle = text(
                "Changes are saved immediately and picked up by the keyboard renderer.",
                13, MUTED);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(6);
        root.addView(subtitle, sp);

        LinearLayout themes = section(root, "Color palette",
                "Choose the keyboard label palette. MinMax Phosphor remains the default.");
        themes.addView(text("MinMax Phosphor", 13, ACCENT));
        chooseTheme(themes, "phosphor", "Phosphor");
        chooseTheme(themes, "phosphor-dim", "Phosphor Dim");
        chooseTheme(themes, "phosphor-amber", "Phosphor Amber");
        chooseTheme(themes, "phosphor-ice", "Phosphor Ice");
        chooseTheme(themes, "phosphor-violet", "Phosphor Violet");
        chooseTheme(themes, "phosphor-rose", "Phosphor Rose");
        chooseTheme(themes, "phosphor-cyan", "Phosphor Cyan");
        chooseTheme(themes, "phosphor-mint", "Phosphor Mint");
        chooseTheme(themes, "phosphor-red", "Phosphor Red");
        chooseTheme(themes, "phosphor-high-contrast", "Phosphor High Contrast");
        themes.addView(text("Catppuccin", 13, ACCENT));
        chooseTheme(themes, "catppuccin-latte", "Latte");
        chooseTheme(themes, "catppuccin-frappe", "Frappé");
        chooseTheme(themes, "catppuccin-macchiato", "Macchiato");
        chooseTheme(themes, "catppuccin-mocha", "Mocha");
        themes.addView(text("Dracula", 13, ACCENT));
        chooseTheme(themes, "dracula", "Dracula");
        chooseTheme(themes, "dracula-soft", "Dracula Soft");
        chooseTheme(themes, "dracula-alucard", "Dracula Alucard");
        themes.addView(text("Tokyo Night", 13, ACCENT));
        chooseTheme(themes, "tokyo-night", "Tokyo Night");
        chooseTheme(themes, "tokyo-storm", "Tokyo Storm");
        chooseTheme(themes, "tokyo-moon", "Tokyo Moon");
        chooseTheme(themes, "tokyo-day", "Tokyo Day");
        themes.addView(text("Other palettes", 13, ACCENT));
        chooseTheme(themes, "everforest-dark", "Everforest Dark");
        chooseTheme(themes, "everforest-medium", "Everforest Medium");
        chooseTheme(themes, "everforest-light", "Everforest Light");
        chooseTheme(themes, "gruvbox-dark", "Gruvbox Dark");
        chooseTheme(themes, "gruvbox-light", "Gruvbox Light");
        chooseTheme(themes, "nord", "Nord");
        chooseTheme(themes, "rose-pine", "Rosé Pine");
        chooseTheme(themes, "rose-pine-moon", "Rosé Pine Moon");
        themes.addView(text("Kanagawa", 13, ACCENT));
        chooseTheme(themes, "kanagawa-wave", "Wave");
        chooseTheme(themes, "kanagawa-dragon", "Dragon");
        chooseTheme(themes, "kanagawa-lotus", "Lotus");
        themes.addView(text("Editor classics", 13, ACCENT));
        chooseTheme(themes, "one-dark", "One Dark");
        chooseTheme(themes, "solarized-dark", "Solarized Dark");
        chooseTheme(themes, "solarized-light", "Solarized Light");
        chooseTheme(themes, "monokai-pro", "Monokai Pro");
        chooseTheme(themes, "github-dark", "GitHub Dark");
        chooseTheme(themes, "github-light", "GitHub Light");
        themes.addView(text("Ayu & Material", 13, ACCENT));
        chooseTheme(themes, "ayu-dark", "Ayu Dark");
        chooseTheme(themes, "ayu-mirage", "Ayu Mirage");
        chooseTheme(themes, "ayu-light", "Ayu Light");
        chooseTheme(themes, "material-ocean", "Material Ocean");
        chooseTheme(themes, "amber", "Terminal Amber");
        chooseTheme(themes, "mono", "Monochrome");
        Button customTheme = new Button(this);
        customTheme.setAllCaps(false);
        customTheme.setText("Custom theme editor  ·  Planned for a future update");
        customTheme.setEnabled(false);
        customTheme.setTextColor(MUTED);
        customTheme.setContentDescription(
                "Custom theme editor is a planned feature and is not available yet.");
        customTheme.setBackground(surface(Color.rgb(34, 40, 58), 12));
        themes.addView(customTheme);

        LinearLayout geometry = section(root, "Key shape & spacing",
                "Adjust the visible keycap shape without shrinking touch targets.");
        addSlider(geometry, "Corner radius", "soulkeys_key_radius", 6, 10, 10, " dp");
        addSlider(geometry, "Extra key separation", "soulkeys_key_gap", 0, 4, 2, " dp");

        LinearLayout shiftMotion = section(root, "Shift transition",
                "Move faded alternate symbols into the key center, then settle them into their exact resting position.");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "morph", "Hint morph");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "flip", "Vertical flip");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "cascade", "Cascade");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "slide", "Slide");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "ripple", "Ripple");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "zoom", "Zoom");
        chooseOption(shiftMotion, "soulkeys_shift_animation", "morph", "off", "Off");

        LinearLayout fnMotion = section(root, "Fn key morph",
                "Each keycap folds, glows and transforms its label into the matching key on the other layer.");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "morph", "Morph");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "cascade", "Cascade");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "crossfade", "Crossfade");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "slide", "Slide");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "flip", "Vertical flip");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "ripple", "Ripple");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "zoom", "Zoom");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "dissolve", "Dissolve");
        chooseOption(fnMotion, "soulkeys_fn_animation", "morph", "off", "Off");

        LinearLayout pressMotion = section(root, "Key press animation",
                "Give each press a tactile response and each release a controlled rebound.");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "spring", "Spring");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "soft", "Soft");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "impact", "Impact");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "bounce", "Bounce");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "glow", "Glow");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "pulse", "Pulse");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "tilt", "Tilt");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "squish", "Squish");
        chooseOption(pressMotion, "soulkeys_press_animation", "spring", "off", "Off");

        LinearLayout popupMotion = section(root, "Key preview popup",
                "Choose how the enlarged character preview appears and changes while typing.");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "bounce", "Bounce");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "soft", "Soft");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "elastic", "Elastic");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "fade", "Fade");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "slide", "Slide");
        chooseOption(popupMotion, "soulkeys_popup_animation", "bounce", "off", "Off");
        addSlider(popupMotion, "Preview character size", "soulkeys_preview_size", 20, 34, 26, " sp");
        addSlider(popupMotion, "Minimum preview visibility", "soulkeys_preview_duration", 120, 360, 180, " ms");

        LinearLayout sounds = section(root, "Sound library & output",
                "Gboard-style clicks, all Monkeytype recordings and six synthesized tones. Set an independent per-key output level from silent to full volume.");
        addToggle(sounds, "Key sounds", "Play the selected sound while typing.",
                "sound_on", false);
        addSlider(sounds, "Absolute key sound volume", "soulkeys_sound_volume", 0, 100, 65, "%");

        sounds.addView(text("Default", 13, ACCENT));
        chooseSoundPack(sounds, "gboard", "Gboard sound");

        sounds.addView(text("Classic Monkeytype", 13, ACCENT));
        chooseSoundPack(sounds, "click", "Click");
        chooseSoundPack(sounds, "beep", "Beep");
        chooseSoundPack(sounds, "pop", "Pop");
        chooseSoundPack(sounds, "nk-creams", "NK Creams");
        chooseSoundPack(sounds, "typewriter", "Typewriter");
        chooseSoundPack(sounds, "osu", "Osu");
        chooseSoundPack(sounds, "hitmarker", "Hitmarker");
        chooseSoundPack(sounds, "fist-fight", "Fist Fight");
        chooseSoundPack(sounds, "rubber-keys", "Rubber Keys");
        chooseSoundPack(sounds, "fart", "Fart");

        sounds.addView(text("Mechanical switches", 13, ACCENT));
        chooseSoundPack(sounds, "akko-lavenders", "Akko Lavenders");
        chooseSoundPack(sounds, "cherrymx-black-abs", "Cherry MX Black ABS");
        chooseSoundPack(sounds, "cherrymx-black-pbt", "Cherry MX Black PBT");
        chooseSoundPack(sounds, "cherrymx-blue-abs", "Cherry MX Blue ABS");
        chooseSoundPack(sounds, "cherrymx-blue-pbt", "Cherry MX Blue PBT");
        chooseSoundPack(sounds, "cherrymx-brown-pbt", "Cherry MX Brown PBT");
        chooseSoundPack(sounds, "kailh-box-white", "Kailh Box White");
        chooseSoundPack(sounds, "razer-green", "Razer Green");
        chooseSoundPack(sounds, "tealios-v2", "Tealios V2");
        chooseSoundPack(sounds, "trust-gxt-865", "Trust GXT 865");

        sounds.addView(text("Synthesized", 13, ACCENT));
        chooseSoundPack(sounds, "sine", "Sine");
        chooseSoundPack(sounds, "sawtooth", "Sawtooth");
        chooseSoundPack(sounds, "square", "Square");
        chooseSoundPack(sounds, "triangle", "Triangle");
        chooseSoundPack(sounds, "pentatonic", "Pentatonic");
        chooseSoundPack(sounds, "wholetone", "Wholetone");

        LinearLayout feedback = section(root, "Feedback",
                "Control touch feedback independently from sound and key animations.");
        addToggle(feedback, "Haptic feedback", "Use Android vibration feedback for key presses.",
                "vibrate_on", false);
        addToggle(feedback, "Animated character preview", "Show the existing character preview animation.",
                "soulkeys_preview_enabled", true);

        Button reset = new Button(this);
        reset.setText("Reset appearance, motion & feedback");
        reset.setAllCaps(false);
        reset.setTextColor(TEXT);
        reset.setBackground(surface(Color.rgb(48, 56, 79), 12));
        reset.setOnClickListener(v -> {
            prefs.edit()
                    .remove("soulkeys_theme")
                    .remove("soulkeys_key_radius")
                    .remove("soulkeys_key_gap")
                    .remove("soulkeys_press_scale")
                    .remove("soulkeys_press_animation")
                    .remove("soulkeys_shift_animation")
                    .remove("soulkeys_fn_animation")
                    .remove("soulkeys_popup_animation")
                    .remove("soulkeys_preview_enabled")
                    .remove("soulkeys_preview_size")
                    .remove("soulkeys_preview_duration")
                    .remove("vibrate_on")
                    .remove("sound_on")
                    .remove("soulkeys_sound_pack")
                    .remove("soulkeys_sound_volume")
                    .remove("soulkeys_sound_space")
                    .remove("soulkeys_sound_enter")
                    .remove("soulkeys_sound_backspace")
                    .apply();
            recreate();
        });
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(18);
        root.addView(reset, rp);

        Button back = new Button(this);
        back.setText("Back");
        back.setAllCaps(false);
        back.setTextColor(BG);
        back.setBackground(surface(ACCENT, 12));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(18);
        root.addView(back, bp);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        enterImmersive();
    }

    @Override protected void onDestroy() {
        if (previewSounds != null) {
            previewSounds.release();
            previewSounds = null;
        }
        super.onDestroy();
    }

    private void enterImmersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enterImmersive();
    }
}
