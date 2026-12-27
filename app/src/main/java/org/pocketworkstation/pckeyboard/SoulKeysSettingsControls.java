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

/** Shared settings controls construction and behavior. */
final class SoulKeysSettingsControls {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsControls(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    private void updateSoundPackChoices(LinearLayout parent, String selectedValue) {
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

    void chooseSoundPack(LinearLayout parent, final String value, String label) {
        boolean selected = value.equals(host.prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        Button select = new Button(host);
        select.setTag(new String[] {value, label});
        select.setAllCaps(false);
        select.setText(label + (selected ? "  ✓" : ""));
        select.setTextSize(13);
        host.styleSettingsButton(select, selected, 12);
        select.setContentDescription(label + (selected ? ", selected" : ""));
        select.setOnClickListener(view -> {
            host.prefs.edit().putString("soulkeys_sound_pack", value).apply();
            if (host.previewSounds != null) host.previewSounds.configure(host.prefs);
            updateSoundPackChoices(parent, value);
        });
        row.addView(select, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Button preview = new Button(host);
        preview.setAllCaps(false);
        preview.setText("Preview");
        preview.setTextSize(12);
        host.styleSettingsButton(preview, false, 12);
        preview.setOnClickListener(view -> {
            if (host.previewSounds != null) {
                host.previewSounds.configure(host.prefs);
                host.previewSounds.preview(value, 'a');
            }
        });
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                host.dp(88), LinearLayout.LayoutParams.WRAP_CONTENT);
        previewParams.leftMargin = host.dp(8);
        row.addView(preview, previewParams);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = host.dp(7);
        parent.addView(row, rowParams);
    }

    void addSlider(LinearLayout parent, String title, String key,
            int min, int max, int fallback, String suffix) {
        LinearLayout row = new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = host.text(title, 14, host.textColor());
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        TextView value = host.text("", 13, host.accentColor());
        row.addView(value);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = host.dp(16);
        parent.addView(row, rowParams);

        SeekBar slider = new SeekBar(host);
        slider.setMax(max - min);
        int initial = Math.max(min, Math.min(max, host.prefs.getInt(key, fallback)));
        slider.setProgress(initial - min);
        slider.setProgressTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        slider.setThumbTintList(android.content.res.ColorStateList.valueOf(host.accentColor()));
        value.setText(initial + suffix);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int selected = progress + min;
                value.setText(selected + suffix);
                if (!fromUser) return;
                if (host.isAppearancePage(host.currentPage)
                        && host.themePreviewView != null) {
                    host.previewIntegerOverrides.put(key, selected);
                    host.themePreviewView.invalidate();
                } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(host.currentPage)) {
                    host.previewIntegerOverrides.put(key, selected);
                    View demo = bar.getRootView().findViewWithTag("soulkeys-preview-demo");
                    if (demo instanceof TextView) host.stylePreviewDemo((TextView) demo);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                int selected = bar.getProgress() + min;
                host.prefs.edit().putInt(key, selected).apply();
                host.previewIntegerOverrides.remove(key);
                if (host.isAppearancePage(host.currentPage) && host.themePreviewView != null) {
                    host.themePreviewView.invalidate();
                } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(host.currentPage)) {
                    View demo = bar.getRootView().findViewWithTag("soulkeys-preview-demo");
                    if (demo instanceof TextView) host.stylePreviewDemo((TextView) demo);
                }
            }
        });
        parent.addView(slider);
    }

    void addToggle(LinearLayout parent, String title, String detail,
            final String key, boolean fallback) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView label = host.text(title, 14, host.textColor());
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        row.addView(label, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        Switch toggle = new Switch(host);
        toggle.setChecked(host.prefs.getBoolean(key, fallback));
        int[][] states = new int[][] {
            new int[] { android.R.attr.state_checked },
            new int[] { }
        };
        int[] colors = new int[] { host.accentColor(), host.mutedColor() };
        android.content.res.ColorStateList tint =
                new android.content.res.ColorStateList(states, colors);
        toggle.setThumbTintList(tint);
        toggle.setTrackTintList(tint);
        toggle.setContentDescription(title);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            host.prefs.edit().putBoolean(key, checked).apply();
            if (SoulKeysSettingsActivity.PAGE_HOME.equals(host.currentPage)) host.updateHomeSummaries();
        });
        row.addView(toggle);
        parent.addView(row);

        TextView help = host.text(detail, 12, host.mutedColor());
        LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        helpParams.topMargin = host.dp(3);
        parent.addView(help, helpParams);
    }

    void addResetButton(LinearLayout root, String page) {
        Button reset = host.action("Reset section to defaults", false, view -> {
            SharedPreferences.Editor editor = host.prefs.edit();
            if (SoulKeysSettingsActivity.PAGE_APPEARANCE.equals(page)) {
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
            } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_COLORS.equals(page)) {
                editor.remove("soulkeys_theme").remove("soulkeys_custom_palette");
            } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_KEYS.equals(page)) {
                editor.remove("soulkeys_key_radius")
                        .remove("soulkeys_key_gap")
                        .remove("soulkeys_key_border_width")
                        .remove("soulkeys_function_key_tint")
                        .remove("soulkeys_key_shape")
                        .remove("soulkeys_key_fill")
                        .remove("soulkeys_key_fill_custom_color")
                        .remove("soulkeys_key_shadow");
            } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_LABELS.equals(page)) {
                editor.remove("soulkeys_key_font")
                        .remove("soulkeys_key_label_scale")
                        .remove("soulkeys_key_label_weight")
                        .remove("soulkeys_key_label_color")
                        .remove("soulkeys_key_label_alignment")
                        .remove("soulkeys_key_label_custom_color")
                        .remove("soulkeys_key_label_opacity")
                        .remove("soulkeys_key_label_offset_y");
            } else if (SoulKeysSettingsActivity.PAGE_APPEARANCE_HINTS.equals(page)) {
                editor.remove("soulkeys_hint_font")
                        .remove("soulkeys_hint_scale")
                        .remove("soulkeys_hint_opacity")
                        .remove("soulkeys_hint_offset_x")
                        .remove("soulkeys_hint_offset_y")
                        .remove("soulkeys_hint_weight")
                        .remove("soulkeys_hint_color")
                        .remove("soulkeys_hint_alignment")
                        .remove("soulkeys_hint_custom_color");
            } else if (SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)) {
                editor.remove("soulkeys_shift_animation").remove("soulkeys_shift_speed");
            } else if (SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)) {
                editor.remove("soulkeys_fn_animation").remove("soulkeys_fn_speed");
            } else if (SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)) {
                editor.remove("soulkeys_press_scale").remove("soulkeys_press_animation")
                        .remove("soulkeys_press_speed").remove("soulkeys_press_intensity");
            } else if (SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) {
                editor.remove("soulkeys_popup_animation").remove("soulkeys_popup_speed");
                SoulKeysPreviewSettings.resetMotion(editor);
            } else if (SoulKeysSettingsActivity.PAGE_MOTION.equals(page)) {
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
            } else if (SoulKeysSettingsActivity.PAGE_SOUND.equals(page)) {
                editor.remove("sound_on")
                        .remove("soulkeys_sound_pack")
                        .remove("soulkeys_sound_volume")
                        .remove("soulkeys_sound_characters")
                        .remove("soulkeys_sound_space")
                        .remove("soulkeys_sound_delete")
                        .remove("soulkeys_sound_enter")
                        .remove("soulkeys_sound_modifiers")
                        .remove("soulkeys_sound_function");
            } else if (SoulKeysSettingsActivity.PAGE_FEEDBACK.equals(page)) {
                SoulKeysPreviewSettings.resetAppearanceAndBehavior(editor);
                editor.remove("soulkeys_preview_enabled")
                        .remove("soulkeys_preview_size")
                        .remove("soulkeys_preview_duration")
                        .remove("vibrate_on")
                        .remove("soulkeys_haptic_strength")
                        .remove("soulkeys_haptic_duration");
            } else if (SoulKeysSettingsActivity.PAGE_KEYBOARD.equals(page)) {
                editor.remove("settings_height_portrait")
                        .remove("settings_height_landscape")
                        .remove("soulkeys_repeat_start_delay")
                        .remove("soulkeys_repeat_interval")
                        .remove(SoulKeysPreferences.KEYBOARD_LAYOUT)
                        .remove(SoulKeysPreferences.EDITOR_ENGINE)
                        .remove(SoulKeysPreferences.LEGACY_EDITOR_MODE);
            } else if (SoulKeysSettingsActivity.PAGE_ACCESSIBILITY.equals(page)) {
                editor.remove("soulkeys_key_label_scale").remove("soulkeys_reduce_motion");
            }
            editor.apply();
            host.renderPage(host.currentPage);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48));
        params.topMargin = host.dp(18);
        root.addView(reset, params);
    }

    void addPageHeader(LinearLayout root, String title, String subtitle) {
        LinearLayout headingRow = new LinearLayout(host);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = host.text(title, 27, host.textColor());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headingRow.addView(heading, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        if (host.isPinnablePage(host.currentPage)) {
            boolean pinned = host.isPinnedPage(host.currentPage);
            Button pin = host.action(pinned ? "★ Pinned" : "☆ Pin", pinned, view -> {
                Button control = (Button) view;
                String page = host.currentPage;
                host.togglePinnedPage(page);
                boolean selected = host.isPinnedPage(page);
                control.setText(selected ? "★ Pinned" : "☆ Pin");
                control.setContentDescription(selected
                        ? "Unpin this settings page" : "Pin this settings page");
                host.styleSettingsButton(control, selected, 13);
            });
            pin.setContentDescription(pinned ? "Unpin this settings page" : "Pin this settings page");
            pin.setTextSize(11);
            pin.setPadding(host.dp(8), 0, host.dp(8), 0);
            headingRow.addView(pin, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, host.dp(40)));
        }
        root.addView(headingRow);

        TextView details = host.text(subtitle, 13, host.mutedColor());
        details.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailsParams.topMargin = host.dp(5);
        detailsParams.bottomMargin = host.dp(7);
        root.addView(details, detailsParams);
    }

    void addFilterChips(LinearLayout parent, String[] values,
            String selected, SoulKeysSettingsActivity.FilterAction action) {
        HorizontalScrollView scroll = new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(host);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String value : values) {
            Button chip = new Button(host);
            boolean active = value.equals(selected);
            chip.setText(value);
            chip.setAllCaps(false);
            chip.setTextSize(12);
            chip.setMinHeight(host.dp(48));
            chip.setMinimumHeight(host.dp(48));
            chip.setPadding(host.dp(14), 0, host.dp(14), 0);
            host.styleSettingsButton(chip, active, 20);
            chip.setOnClickListener(view -> action.choose(value));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, host.dp(48));
            params.rightMargin = host.dp(7);
            chips.addView(chip, params);
        }
        scroll.addView(chips);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(52));
        scrollParams.topMargin = host.dp(10);
        parent.addView(scroll, scrollParams);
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
                rowParams.topMargin = host.dp(7);
                parent.addView(row, rowParams);
            }
            String value = values[i];
            String label = labels[i];
            boolean selected = value.equals(host.prefs.getString(preference, defaultValue));
            Button tile = new Button(host);
            tile.setAllCaps(false);
            tile.setTextSize(13);
            tile.setText(label + (selected ? "  ✓" : ""));
            optionButtons[i] = tile;
            host.styleSettingsButton(tile, selected, 12);
            tile.setMinHeight(host.dp(52));
            tile.setMinimumHeight(host.dp(52));
            tile.setPadding(host.dp(8), host.dp(7), host.dp(8), host.dp(7));
            tile.setContentDescription(label + (selected ? ", selected" : ""));
            tile.setSelected(selected);
            final Button[] choices = optionButtons;
            tile.setOnClickListener(view -> {
                host.prefs.edit().putString(preference, value).apply();
                for (int choiceIndex = 0; choiceIndex < choices.length; choiceIndex++) {
                    Button choice = choices[choiceIndex];
                    if (choice == null) continue;
                    boolean active = values[choiceIndex].equals(
                            host.prefs.getString(preference, defaultValue));
                    choice.setText(labels[choiceIndex] + (active ? "  ✓" : ""));
                    choice.setContentDescription(labels[choiceIndex] + (active ? ", selected" : ""));
                    choice.setSelected(active);
                    host.styleSettingsButton(choice, active, 12);
                }
            });
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(
                    0, host.dp(54), 1.0f);
            tileParams.leftMargin = host.dp(3);
            tileParams.rightMargin = host.dp(3);
            row.addView(tile, tileParams);
        }
        if (values.length % 2 != 0 && row != null) {
            View spacer = new View(host);
            row.addView(spacer, new LinearLayout.LayoutParams(0, host.dp(54), 1.0f));
        }
    }
}
