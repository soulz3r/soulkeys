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

/** MotionSound settings page construction and interactions. */
final class SoulKeysSettingsMotionSoundPages {
    private final SoulKeysSettingsActivity host;

    SoulKeysSettingsMotionSoundPages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    String soundCategoryForPack(String pack) {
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

    private static String[] withOff(String[] styles) {
        String[] result = java.util.Arrays.copyOf(styles, styles.length + 1);
        result[styles.length] = "off";
        return result;
    }

    private static String[] labelsForStyles(String[] styles) {
        String[] labels = new String[styles.length];
        for (int i = 0; i < styles.length; i++) {
            String[] words = styles[i].replace('-', ' ').split(" ");
            StringBuilder label = new StringBuilder();
            for (String word : words) {
                if (word.isEmpty()) continue;
                if (label.length() > 0) label.append(' ');
                label.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) label.append(word.substring(1));
            }
            labels[i] = label.toString();
        }
        return labels;
    }

    private void addInteractionPresets(LinearLayout parent, boolean popup,
            String demoPreference) {
        LinearLayout presets = host.section(parent, "PREBUILT PRESETS",
                popup
                        ? "Each preset configures popup motion and its actual background treatment."
                        : "Each preset configures the live key-down and key-up response.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysInteractionPresets.Preset preset : SoulKeysInteractionPresets.all()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rowParams.topMargin = host.dp(8);
                presets.addView(row, rowParams);
            }
            Button choice = host.action(preset.label, false, view -> {
                if (popup) {
                    preset.applyPopup(host.prefs);
                    host.motionPreview.play(demoPreference,
                            host.prefs.getString(demoPreference, preset.popupEntry));
                } else {
                    preset.applyPress(host.prefs);
                    host.motionPreview.play(demoPreference, preset.pressStyle);
                }
                if (host.themePreviewView != null) host.themePreviewView.invalidate();
            });
            LinearLayout.LayoutParams choiceParams = new LinearLayout.LayoutParams(
                    0, host.dp(48), 1.0f);
            choiceParams.leftMargin = host.dp(4);
            choiceParams.rightMargin = host.dp(4);
            row.addView(choice, choiceParams);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null) {
            row.addView(new View(host), new LinearLayout.LayoutParams(
                    0, host.dp(48), 1.0f));
        }
    }

    private void addPressMotionPresets(LinearLayout root) {
        LinearLayout section = host.section(root, "INDEPENDENT KEYPRESS PRESETS",
                "These presets affect only key-down and key-up motion.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysVisualPresets.PressMotion preset : SoulKeysVisualPresets.pressMotions()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                section.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Button button = host.action(preset.label, false, view -> {
                SoulKeysVisualPresetApplier.applyPressMotion(host.prefs, preset);
                host.renderPage(SoulKeysSettingsActivity.PAGE_MOTION_PRESS);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, host.dp(46), 1.0f);
            params.leftMargin = host.dp(4);
            params.rightMargin = host.dp(4);
            params.topMargin = host.dp(6);
            row.addView(button, params);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null)
            row.addView(new View(host), new LinearLayout.LayoutParams(0, host.dp(46), 1.0f));
    }

    private void addPopupAppearancePresets(LinearLayout root) {
        LinearLayout section = host.section(root, "INDEPENDENT POPUP APPEARANCE PRESETS",
                "These change the popup surface only, without changing entry or exit motion.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysVisualPresets.PopupAppearance preset : SoulKeysVisualPresets.popupAppearances()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                section.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Button button = host.action(preset.label, false, view -> {
                SoulKeysVisualPresetApplier.applyPopupAppearance(host.prefs, preset);
                host.renderPage(SoulKeysSettingsActivity.PAGE_MOTION_POPUP);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, host.dp(46), 1.0f);
            params.leftMargin = host.dp(4);
            params.rightMargin = host.dp(4);
            params.topMargin = host.dp(6);
            row.addView(button, params);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null)
            row.addView(new View(host), new LinearLayout.LayoutParams(0, host.dp(46), 1.0f));
    }

    private void addPopupMotionPresets(LinearLayout root) {
        LinearLayout section = host.section(root, "INDEPENDENT POPUP MOTION PRESETS",
                "These set the entry, exit and easing curves while leaving popup appearance unchanged.");
        LinearLayout row = null;
        int column = 0;
        for (SoulKeysVisualPresets.PopupMotion preset : SoulKeysVisualPresets.popupMotions()) {
            if (column == 0) {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                section.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Button button = host.action(preset.label, false, view -> {
                SoulKeysVisualPresetApplier.applyPopupMotion(host.prefs, preset);
                host.renderPage(SoulKeysSettingsActivity.PAGE_MOTION_POPUP);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, host.dp(46), 1.0f);
            params.leftMargin = host.dp(4);
            params.rightMargin = host.dp(4);
            params.topMargin = host.dp(6);
            row.addView(button, params);
            column = (column + 1) % 2;
        }
        if (column == 1 && row != null)
            row.addView(new View(host), new LinearLayout.LayoutParams(0, host.dp(46), 1.0f));
    }

    String selectedMotionStyle() {
        if ("soulkeys_shift_animation".equals(host.motionDemoKind)
                || "soulkeys_fn_animation".equals(host.motionDemoKind)) {
            return host.prefs.getString(host.motionDemoKind, "morph");
        }
        if ("soulkeys_popup_animation".equals(host.motionDemoKind)) {
            return host.prefs.getString(host.motionDemoKind, "bounce");
        }
        return host.prefs.getString("soulkeys_press_animation", "spring");
    }

    void buildMotion(LinearLayout root) {
        host.addPageHeader(root, "Motion lab",
                "Global movement and each animated transition have independent controls.");
        host.addPageCard(root, "◌", "Global motion",
                "Overall speed and reduced-motion behaviour.",
                SoulKeysSettingsActivity.PAGE_MOTION_GLOBAL,
                host.prefs.getInt("soulkeys_motion_speed", 100) + "%");
        host.addPageCard(root, "⇧", "Shift transition",
                "How case changes and corner hints move.",
                SoulKeysSettingsActivity.PAGE_MOTION_SHIFT, host.prefs.getString("soulkeys_shift_animation", "morph"));
        host.addPageCard(root, "Fn", "Fn transition",
                "How the keyboard labels transform between layers.",
                SoulKeysSettingsActivity.PAGE_MOTION_FN, host.prefs.getString("soulkeys_fn_animation", "morph"));
        host.addPageCard(root, "●", "Keypress response",
                "The feel of a key going down and returning.",
                SoulKeysSettingsActivity.PAGE_MOTION_PRESS, host.prefs.getString("soulkeys_press_animation", "spring"));
        host.addPageCard(root, "Aa", "Character preview",
                "Entry, exit, direction, scale and movement controls.",
                SoulKeysSettingsActivity.PAGE_MOTION_POPUP,
                host.prefs.getString("soulkeys_preview_entry_animation",
                        host.prefs.getString("soulkeys_popup_animation", "bounce")));
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_MOTION);
    }

    void buildMotionGlobal(LinearLayout root) {
        host.addPageHeader(root, "Global motion",
                "Set the overall animation pace or reduce movement across the keyboard.");
        LinearLayout globalMotion = host.section(root, "GLOBAL MOTION",
                "This multiplier applies in addition to each transition's own speed.");
        host.addSlider(globalMotion, "Animation speed", "soulkeys_motion_speed",
                50, 150, 100, "%");
        host.addToggle(globalMotion, "Reduce motion",
                "Use near-instant keyboard transitions while keeping key state feedback.",
                "soulkeys_reduce_motion", false);
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_MOTION);
    }

    void buildMotionDetail(LinearLayout root, String page) {
        String preference;
        String fallback;
        String title;
        String description;
        String[] values;
        String[] labels;
        String speedPreference;
        if (SoulKeysSettingsActivity.PAGE_MOTION_SHIFT.equals(page)) {
            preference = "soulkeys_shift_animation";
            speedPreference = "soulkeys_shift_speed";
            fallback = "morph";
            title = "Shift transition";
            description = "The small corner hint becomes the main character as Shift changes state.";
            values = new String[] {"morph","flip","cascade","slide","ripple","zoom","off"};
            labels = new String[] {"Hint Morph","Vertical Flip","Cascade","Slide","Ripple","Zoom","Off"};
        } else if (SoulKeysSettingsActivity.PAGE_MOTION_FN.equals(page)) {
            preference = "soulkeys_fn_animation";
            speedPreference = "soulkeys_fn_speed";
            fallback = "morph";
            title = "Fn layer transition";
            description = "Watch the key labels transform between the typing layer and terminal layer.";
            values = new String[] {"morph","cascade","crossfade","slide","flip","ripple","zoom","dissolve","off"};
            labels = new String[] {"Morph","Cascade","Crossfade","Slide","Vertical Flip","Ripple","Zoom","Dissolve","Off"};
        } else if (SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)) {
            preference = "soulkeys_press_animation";
            speedPreference = "soulkeys_press_speed";
            fallback = "spring";
            title = "Keypress response";
            description = "The keycap compresses, reacts and settles. Pick the amount of character it has.";
            values = withOff(SoulKeysInteractionMotion.pressStyles());
            labels = labelsForStyles(values);
        } else {
            preference = "soulkeys_popup_animation";
            speedPreference = "soulkeys_popup_speed";
            fallback = "bounce";
            title = "Character preview";
            description = "Tune the character popup, including independent entry and exit motion.";
            values = withOff(SoulKeysInteractionMotion.popupEntryStyles());
            labels = labelsForStyles(values);
        }

        String demoPreference = SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)
                ? "soulkeys_preview_entry_animation" : preference;
        String demoFallback = SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)
                ? host.prefs.getString("soulkeys_popup_animation", "bounce") : fallback;
        host.motionDemoKind = demoPreference;
        host.addPageHeader(root, title, description);
        LinearLayout timing = host.section(root, "TRANSITION TIMING",
                "Adjust this motion system independently. Global Motion settings apply as an additional multiplier.");
        host.addSlider(timing, "System speed", speedPreference, 50, 150, 100, "%");
        if (SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) {
            LinearLayout entry = host.section(root, "ENTRY ANIMATION",
                    "Choose how the enlarged character enters and updates while moving across keys.");
            host.addOptionTiles(entry, "soulkeys_preview_entry_animation",
                    host.prefs.getString("soulkeys_preview_entry_animation",
                            host.prefs.getString("soulkeys_popup_animation", "bounce")),
                    values, labels);
            host.addSlider(entry, "Entry duration", "soulkeys_preview_entry_duration",
                    60, 400, 210, " ms");
            host.addOptionTiles(entry, "soulkeys_preview_entry_direction", "up",
                    new String[] {"up", "down", "left", "right", "center"},
                    new String[] {"Up", "Down", "Left", "Right", "Center"});

            LinearLayout exit = host.section(root, "EXIT ANIMATION",
                    "Exit motion is independent from the entry animation.");
            host.addOptionTiles(exit, "soulkeys_preview_exit_animation", "fade",
                    withOff(SoulKeysInteractionMotion.popupExitStyles()),
                    labelsForStyles(withOff(SoulKeysInteractionMotion.popupExitStyles())));
            host.addSlider(exit, "Exit duration", "soulkeys_preview_exit_duration",
                    60, 400, 130, " ms");
            host.addOptionTiles(exit, "soulkeys_preview_exit_direction", "down",
                    new String[] {"up", "down", "left", "right", "center"},
                    new String[] {"Up", "Down", "Left", "Right", "Center"});
            host.addOptionTiles(exit, "soulkeys_preview_easing", "system",
                    new String[] {"system", "decelerate", "accelerate", "bounce", "overshoot", "linear"},
                    new String[] {"System", "Decelerate", "Accelerate", "Bounce", "Overshoot", "Linear"});
            LinearLayout intensity = host.section(root, "MOTION INTENSITY",
                    "Adjust travel distance and scale independently from timing.");
            host.addSlider(intensity, "Movement intensity", "soulkeys_preview_movement_intensity",
                    0, 200, 100, "%");
            host.addSlider(intensity, "Scale intensity", "soulkeys_preview_scale_intensity",
                    0, 150, 100, "%");
            LinearLayout appearance = host.section(root, "POPUP BACKGROUND & SURFACE",
                    "These controls affect the actual enlarged character popup, not just this demonstration.");
            host.addOptionTiles(appearance, "soulkeys_preview_background", "none",
                    new String[] {"none", "solid", "translucent"},
                    new String[] {"None", "Solid", "Translucent"});
            host.addOptionTiles(appearance, "soulkeys_preview_background_color", "surface",
                    new String[] {"surface", "key", "accent", "custom"},
                    new String[] {"Surface", "Key", "Accent", "Custom"});
            appearance.addView(host.action("Set custom popup background color", false,
                    view -> host.promptCustomColor("Custom popup background",
                            "soulkeys_preview_background_custom_color",
                            "soulkeys_preview_background_color", "#202C24",
                            SoulKeysSettingsActivity.PAGE_MOTION_POPUP)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
            host.addOptionTiles(appearance, "soulkeys_preview_shape", "rounded",
                    new String[] {"rounded", "pill", "square", "keycap"},
                    new String[] {"Rounded", "Pill", "Square", "Keycap"});
            host.addSlider(appearance, "Corner radius", "soulkeys_preview_radius", 0, 24, 8, " dp");
            host.addSlider(appearance, "Padding", "soulkeys_preview_padding", 0, 16, 5, " dp");
            host.addSlider(appearance, "Opacity", "soulkeys_preview_opacity", 20, 100, 100, "%");
            host.addOptionTiles(appearance, "soulkeys_preview_border_color", "accent",
                    new String[] {"accent", "text", "muted", "custom"},
                    new String[] {"Accent", "Text", "Muted", "Custom"});
            appearance.addView(host.action("Set custom popup border color", false,
                    view -> host.promptCustomColor("Custom popup border",
                            "soulkeys_preview_border_custom_color",
                            "soulkeys_preview_border_color", "#B8E49B",
                            SoulKeysSettingsActivity.PAGE_MOTION_POPUP)),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48)));
            host.addSlider(appearance, "Border width", "soulkeys_preview_border_width", 0, 3, 0, " dp");
            host.addSlider(appearance, "Shadow depth", "soulkeys_preview_shadow", 0, 12, 0, " dp");
            host.addSlider(appearance, "Popup width", "soulkeys_preview_width", 0, 96, 0, " dp");
            host.addSlider(appearance, "Popup height", "soulkeys_preview_height", 32, 72, 44, " dp");
            addInteractionPresets(root, true, demoPreference);
            addPopupAppearancePresets(root);
            addPopupMotionPresets(root);
            host.section(root, "INTERRUPTION BEHAVIOUR",
                    "A new key press continues from the preview current visual state instead of snapping back to its start.");
        }
        if (SoulKeysSettingsActivity.PAGE_MOTION_PRESS.equals(page)) {
            host.addSlider(timing, "Press intensity", "soulkeys_press_intensity",
                    50, 150, 100, "%");
            addInteractionPresets(root, false, demoPreference);
            addPressMotionPresets(root);
        }
        LinearLayout previewCard = host.section(root, "LIVE PREVIEW",
                "Tap replay to see the selected transition again.");
        host.motionPreview = new SoulKeysMotionDemoView(host);
        previewCard.addView(host.motionPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(156)));
        Button replay = host.action("Replay animation  ↻", true,
                view -> host.motionPreview.play(demoPreference,
                        host.prefs.getString(demoPreference, demoFallback)));
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(48));
        replayParams.topMargin = host.dp(10);
        previewCard.addView(replay, replayParams);
        host.motionPreview.play(demoPreference, host.prefs.getString(demoPreference, demoFallback));
        host.pinPagePreview(previewCard);

        if (!SoulKeysSettingsActivity.PAGE_MOTION_POPUP.equals(page)) {
            LinearLayout choices = host.section(root, "CHOOSE A STYLE",
                    "Changes are saved immediately and apply to the keyboard.");
            host.addOptionTiles(choices, preference, fallback, values, labels);
        }
        host.addResetButton(root, page);
    }

    void buildSound(LinearLayout root) {
        host.addPageHeader(root, "Sound library",
                "Configure sound output, choose which keys make sounds and browse sound packs.");
        host.addPageCard(root, "◖", "Output",
                "Master sound switch and output volume.",
                SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT,
                host.prefs.getBoolean("sound_on", false) ? "ENABLED" : "MUTED");
        host.addPageCard(root, "⌨", "Key events",
                "Choose which classes of key presses trigger a sound.",
                SoulKeysSettingsActivity.PAGE_SOUND_EVENTS, "6 EVENT TYPES");
        host.addPageCard(root, "♫", "Sound packs",
                "Preview and select a sound pack from the local library.",
                SoulKeysSettingsActivity.PAGE_SOUND_PACKS,
                host.prefs.getString("soulkeys_sound_pack", "akko-lavenders"));
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_SOUND);
    }

    void buildSoundDetail(LinearLayout root, String page) {
        if (SoulKeysSettingsActivity.PAGE_SOUND_OUTPUT.equals(page)) {
            host.addPageHeader(root, "Sound output",
                    "The master switch and output level apply to every sound event.");
            LinearLayout output = host.section(root, "MASTER OUTPUT",
                    "Sound is independent from haptic feedback.");
            host.addToggle(output, "Enable key sounds",
                    "Play a sample on the initial key press, not on every repeat.",
                    "sound_on", false);
            host.addSlider(output, "Output level", "soulkeys_sound_volume",
                    0, 100, 65, "%");
        } else if (SoulKeysSettingsActivity.PAGE_SOUND_EVENTS.equals(page)) {
            host.addPageHeader(root, "Key sound events",
                    "Choose which kinds of key presses make a sound. The master switch can mute all events.");
            LinearLayout events = host.section(root, "PER-KEY SOUND EVENTS",
                    "Disable individual event types without changing the selected sound pack.");
            host.addToggle(events, "Printable characters", "Letters, numbers and punctuation.",
                    "soulkeys_sound_characters", true);
            host.addToggle(events, "Space", "Play a sound when Space is pressed.",
                    "soulkeys_sound_space", true);
            host.addToggle(events, "Delete", "Play a sound on Backspace or Delete.",
                    "soulkeys_sound_delete", true);
            host.addToggle(events, "Enter", "Play a sound when Enter is pressed.",
                    "soulkeys_sound_enter", true);
            host.addToggle(events, "Modifiers", "Shift, Ctrl, Alt and Meta keys.",
                    "soulkeys_sound_modifiers", true);
            host.addToggle(events, "Function keys",
                    "Navigation, editor commands and other non-character keys.",
                    "soulkeys_sound_function", true);
        } else {
            host.addPageHeader(root, "Sound packs",
                    "Preview a pack before selecting it. Your selection is stored locally.");
            LinearLayout packs = host.section(root, "SOUND LIBRARY",
                    "Akko Lavenders is selected when no sound pack has been saved.");
            host.addFilterChips(packs,
                    new String[] {"System", "Classic", "Mechanical", "Synthesized"},
                    host.soundFilter, value -> {
                        host.soundFilter = value;
                        host.renderPage(SoulKeysSettingsActivity.PAGE_SOUND_PACKS);
                    });
            if ("System".equals(host.soundFilter)) {
                host.chooseSoundPack(packs, "gboard", "Gboard system click");
            } else if ("Classic".equals(host.soundFilter)) {
                host.chooseSoundPack(packs, "click", "Click");
                host.chooseSoundPack(packs, "beep", "Beep");
                host.chooseSoundPack(packs, "pop", "Pop");
                host.chooseSoundPack(packs, "nk-creams", "NK Creams");
                host.chooseSoundPack(packs, "typewriter", "Typewriter");
                host.chooseSoundPack(packs, "osu", "osu!");
                host.chooseSoundPack(packs, "hitmarker", "Hitmarker");
                host.chooseSoundPack(packs, "fist-fight", "Fist Fight");
                host.chooseSoundPack(packs, "rubber-keys", "Rubber Keys");
                host.chooseSoundPack(packs, "fart", "Fart");
            } else if ("Mechanical".equals(host.soundFilter)) {
                host.chooseSoundPack(packs, "akko-lavenders", "Akko Lavenders");
                host.chooseSoundPack(packs, "cherrymx-black-abs", "Cherry MX Black ABS");
                host.chooseSoundPack(packs, "cherrymx-black-pbt", "Cherry MX Black PBT");
                host.chooseSoundPack(packs, "cherrymx-blue-abs", "Cherry MX Blue ABS");
                host.chooseSoundPack(packs, "cherrymx-blue-pbt", "Cherry MX Blue PBT");
                host.chooseSoundPack(packs, "cherrymx-brown-pbt", "Cherry MX Brown PBT");
                host.chooseSoundPack(packs, "kailh-box-white", "Kailh Box White");
                host.chooseSoundPack(packs, "razer-green", "Razer Green");
                host.chooseSoundPack(packs, "tealios-v2", "Tealios V2");
                host.chooseSoundPack(packs, "trust-gxt-865", "Trust GXT 865");
            } else {
                host.chooseSoundPack(packs, "sine", "Sine");
                host.chooseSoundPack(packs, "sawtooth", "Sawtooth");
                host.chooseSoundPack(packs, "square", "Square");
                host.chooseSoundPack(packs, "triangle", "Triangle");
                host.chooseSoundPack(packs, "pentatonic", "Pentatonic");
                host.chooseSoundPack(packs, "wholetone", "Wholetone");
            }
        }
        host.addResetButton(root, SoulKeysSettingsActivity.PAGE_SOUND);
    }

}
