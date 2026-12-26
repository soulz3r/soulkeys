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

/** Renders the Emacs, Readline and Vim learning pages. */
final class SoulKeysGuidePages {
    private final SoulKeysSettingsActivity host;

    SoulKeysGuidePages(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    private void addEmacsExample(
            LinearLayout root, String title, String shortcuts, String explanation) {
        LinearLayout card = host.section(root, title, explanation);
        TextView keys = host.text(shortcuts, 13, host.accentColor());
        keys.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        keys.setPadding(host.dp(2), host.dp(8), host.dp(2), host.dp(2));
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
                    SoulKeysTheme.pressedBackground(host.currentTheme())),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new android.text.style.ForegroundColorSpan(host.accentColor()),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        for (Integer cursor : cursors) {
            if (cursor >= 0 && cursor < result.length()) {
                result.setSpan(new android.text.style.BackgroundColorSpan(host.accentColor()),
                        cursor, cursor + 1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                result.setSpan(new android.text.style.ForegroundColorSpan(
                        SoulKeysTheme.background(host.currentTheme())),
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

    ArrayList<String[]> guideShortcutSteps(String shortcut) {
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
                    SoulKeysTheme.pressedBackground(host.currentTheme())),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            value.setSpan(new android.text.style.ForegroundColorSpan(
                    SoulKeysTheme.text(host.currentTheme(), SoulKeysSettingsActivity.FALLBACK_TEXT)),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            value.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                    range[0], range[1],
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return value;
    }

    private void addGuideQuickStart(LinearLayout root, boolean emacs) {
        LinearLayout demo = host.section(root,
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
        TextView progress = host.text("", 10, host.accentColor());
        progress.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        demo.addView(progress);
        TextView instruction = host.text("", 13, host.textColor());
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.topMargin = host.dp(5);
        demo.addView(instruction, instructionParams);
        TextView keySequence = host.text("", 11, host.textColor());
        keySequence.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        keySequence.setPadding(host.dp(9), host.dp(7), host.dp(9), host.dp(7));
        keySequence.setBackground(host.surface(host.panelColor(), 8));
        LinearLayout.LayoutParams keySequenceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        keySequenceParams.topMargin = host.dp(7);
        demo.addView(keySequence, keySequenceParams);

        TextView stateTitle = host.text("", 10, host.mutedColor());
        stateTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams stateTitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stateTitleParams.topMargin = host.dp(10);
        demo.addView(stateTitle, stateTitleParams);
        TextView editor = host.text("", 13, host.textColor());
        editor.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        editor.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        editor.setBackground(host.surface(host.pageBackground(), 10));
        LinearLayout.LayoutParams editorParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        editorParams.topMargin = host.dp(5);
        demo.addView(editor, editorParams);
        TextView modeLine = host.text("", 10, host.accentColor());
        modeLine.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        modeLine.setPadding(host.dp(9), host.dp(6), host.dp(9), host.dp(6));
        modeLine.setBackground(host.surface(host.panelColor(), 8));
        LinearLayout.LayoutParams modeLineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        modeLineParams.topMargin = host.dp(5);
        demo.addView(modeLine, modeLineParams);

        TextView keyHelp = host.text("", 11, host.accentColor());
        LinearLayout.LayoutParams keyHelpParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        keyHelpParams.topMargin = host.dp(6);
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

        LinearLayout controls = new LinearLayout(host);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        controlsParams.topMargin = host.dp(9);
        demo.addView(controls, controlsParams);
        Button[] next = new Button[1];
        next[0] = host.action("Next step  →", true, view -> {
            stepIndex[0] = (stepIndex[0] + 1) % steps.length;
            update.run();
            next[0].setText(stepIndex[0] == steps.length - 1
                    ? "Restart demo  ↺" : "Next step  →");
        });
        controls.addView(next[0], new LinearLayout.LayoutParams(
                0, host.dp(42), 1.0f));
        Button reset = host.action("Start over", false, view -> {
            stepIndex[0] = 0;
            update.run();
            next[0].setText("Next step  →");
        });
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                0, host.dp(42), 1.0f);
        resetParams.leftMargin = host.dp(8);
        controls.addView(reset, resetParams);
    }





    private void addGuideCommandReference(LinearLayout parent, String shortcut,
            String command, String description, String example, boolean emacs) {
        LinearLayout item = host.column();
        item.setPadding(host.dp(11), host.dp(10), host.dp(11), host.dp(10));
        item.setBackground(host.surface(host.pageBackground(), 12));

        TextView key = host.text(shortcut, 12, host.accentColor());
        key.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        item.addView(key);

        TextView name = host.text(command.replace('-', ' '), 14, host.textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nameParams.topMargin = host.dp(2);
        item.addView(name, nameParams);

        TextView summary = host.text(description, 12, host.mutedColor());
        LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = host.dp(4);
        item.addView(summary, summaryParams);

        TextView sample = host.text("Example: " + example, 11, host.mutedColor());
        LinearLayout.LayoutParams sampleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sampleParams.topMargin = host.dp(5);
        item.addView(sample, sampleParams);

        SoulKeysGuidePreview.Example preview = SoulKeysGuidePreview.forCommand(command);
        TextView gesture = host.text(guideTouchInstruction(shortcut), 11, host.accentColor());
        gesture.setPadding(host.dp(8), host.dp(7), host.dp(8), host.dp(7));
        gesture.setBackground(host.surface(host.panelColor(), 9));
        LinearLayout.LayoutParams gestureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gestureParams.topMargin = host.dp(8);
        item.addView(gesture, gestureParams);

        TextView detail = host.text(preview.detail, 11, host.mutedColor());
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = host.dp(6);
        item.addView(detail, detailParams);

        LinearLayout livePreview = host.column();
        livePreview.setPadding(host.dp(9), host.dp(8), host.dp(9), host.dp(8));
        livePreview.setBackground(host.surface(host.panelColor(), 10));
        LinearLayout.LayoutParams liveParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        liveParams.topMargin = host.dp(8);
        item.addView(livePreview, liveParams);

        TextView liveTitle = host.text("ANIMATED EDITOR PREVIEW", 10, host.accentColor());
        liveTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        livePreview.addView(liveTitle);

        SoulKeysGuideMotionDemoView animatedPreview =
                new SoulKeysGuideMotionDemoView(host, shortcut, command, preview,
                        emacs ? "EMACS" : "READLINE");
        animatedPreview.setContentDescription(
                "Animated editor demonstration of " + command + " using " + shortcut
                + ". Tap Ctrl or Alt once to enable it; double-tap to lock and tap again to unlock. "
                + "Multi-stroke shortcuts animate each key in order.");
        LinearLayout.LayoutParams animatedPreviewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(190));
        animatedPreviewParams.topMargin = host.dp(6);
        livePreview.addView(animatedPreview, animatedPreviewParams);

        Button replay = host.action("Play demo  ▶", true, view -> animatedPreview.play());
        replay.setContentDescription("Play animated example for " + shortcut
                + " " + command);
        LinearLayout.LayoutParams replayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
        replayParams.topMargin = host.dp(7);
        livePreview.addView(replay, replayParams);

        LinearLayout practice = host.column();
        practice.setPadding(host.dp(9), host.dp(9), host.dp(9), host.dp(9));
        practice.setBackground(host.surface(host.pageBackground(), 10));
        LinearLayout.LayoutParams practiceParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        practiceParams.topMargin = host.dp(9);
        item.addView(practice, practiceParams);

        TextView practiceTitle = host.text("PRACTICE LAB · REAL SOULKEYS INPUT", 10, host.accentColor());
        practiceTitle.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        practice.addView(practiceTitle);
        practice.addView(host.text(
                "Start from the marked cursor or selection and use the actual SoulKeys shortcut. "
                + "The checker observes operations received by this field and verifies the "
                + "resulting text, cursor and selection. Touching or dragging the cursor does "
                + "not count as running the command.",
                11, host.mutedColor()));

        SoulKeysGuidePractice.Scenario scenario =
                SoulKeysGuidePractice.forCommand(command, emacs, shortcut,
                        preview.before, preview.after);
        SoulKeysGuidePractice.Trace practiceTrace = new SoulKeysGuidePractice.Trace();
        SoulKeysGuidePracticeEditText practiceInput = new SoulKeysGuidePracticeEditText(host, practiceTrace);
        practiceInput.setTextColor(host.textColor());
        practiceInput.setHintTextColor(host.mutedColor());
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
        practiceInput.setPadding(host.dp(10), host.dp(9), host.dp(10), host.dp(9));
        practiceInput.setBackground(host.surface(
                SoulKeysTheme.functionBackground(host.currentTheme()), 9));
        LinearLayout.LayoutParams practiceInputParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        practiceInputParams.topMargin = host.dp(7);
        practice.addView(practiceInput, practiceInputParams);

        TextView instruction = host.text("YOUR TASK\n" + scenario.instructions
                + (scenario.isCheckable() ? "" : "\n\nWHY THIS IS GUIDED ONLY\n"
                        + scenario.manualReason),
                12, host.textColor());
        instruction.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams instructionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        instructionParams.topMargin = host.dp(6);
        practice.addView(instruction, instructionParams);

        if (scenario.isCheckable()) {
            TextView expected = host.text("EXPECTED EDITOR STATE\n"
                    + SoulKeysGuidePractice.describeState(scenario.after), 11, host.mutedColor());
            expected.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
            expected.setPadding(host.dp(9), host.dp(8), host.dp(9), host.dp(8));
            expected.setBackground(host.surface(host.panelColor(), 8));
            LinearLayout.LayoutParams expectedParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            expectedParams.topMargin = host.dp(7);
            practice.addView(expected, expectedParams);
        }

        TextView relation = host.text(emacs
                ? SoulKeysGuideCurriculum.readlineRelation(command)
                : SoulKeysGuideCurriculum.emacsRelation(command),
                11, host.accentColor());
        LinearLayout.LayoutParams relationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        relationParams.topMargin = host.dp(6);
        practice.addView(relation, relationParams);

        TextView result = host.text(scenario.isCheckable()
                ? "Ready. Run the shortcut on this field, then check the exercise."
                : "NOT AUTOMATICALLY GRADED · See the explanation above.",
                11, host.mutedColor());
        result.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams resultParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resultParams.topMargin = host.dp(7);
        practice.addView(result, resultParams);

        practiceInput.setPracticeChangeListener(() -> {
            result.setText("Practice state changed. Check the exercise when you finish.");
            result.setTextColor(host.mutedColor());
        });

        LinearLayout practiceActions = new LinearLayout(host);
        practiceActions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams practiceActionsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        practiceActionsParams.topMargin = host.dp(7);
        practice.addView(practiceActions, practiceActionsParams);
        if (scenario.isCheckable()) {
            Button check = host.action("Check exercise", true, view -> {
                SoulKeysGuidePractice.CheckResult checkResult =
                        SoulKeysGuidePractice.check(scenario,
                                practiceInput.getText().toString(),
                                practiceInput.getSelectionStart(),
                                practiceInput.getSelectionEnd(),
                                practiceTrace);
                result.setText(checkResult.message);
                result.setTextColor(checkResult.passed() ? host.accentColor() : host.mutedColor());
            });
            practiceActions.addView(check, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        } else {
            TextView guided = host.text("No automatic pass is shown for this exercise.",
                    10, host.mutedColor());
            guided.setGravity(Gravity.CENTER_VERTICAL);
            practiceActions.addView(guided, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        }

        Button resetPractice = host.action("Reset exercise", false, view -> {
            practiceInput.resetPracticeState(scenario.before);
            result.setText(scenario.isCheckable()
                    ? "Reset. Start from the marked cursor/selection and use " + shortcut + "."
                    : "Reset. " + scenario.manualReason);
            result.setTextColor(host.mutedColor());
        });
        LinearLayout.LayoutParams resetPracticeParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT,
                scenario.isCheckable() ? 0.55f : 0.75f);
        resetPracticeParams.leftMargin = host.dp(7);
        practiceActions.addView(resetPractice, resetPracticeParams);

        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        itemParams.topMargin = host.dp(6);
        parent.addView(item, itemParams);
    }

    private void addGuidePrefixCard(LinearLayout root, boolean emacs) {
        LinearLayout prefix = host.section(root, "MULTI-KEY PREFIX: C-x",
                "Ctrl+X starts a sequence. It is not a complete editing command by itself.");
        prefix.addView(host.text(
                "Press Ctrl+X, release it, then press the next key. SoulKeys keeps the prefix "
                + "pending while it waits for that second key. Ctrl+G cancels a pending sequence. "
                + "The second key determines the operation.",
                12, host.textColor()));
        TextView before = host.text("BEFORE  ·  editor is ready for a command", 12, host.textColor());
        before.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        before.setPadding(host.dp(8), host.dp(7), host.dp(8), host.dp(7));
        before.setBackground(host.surface(host.pageBackground(), 8));
        prefix.addView(before);
        TextView pending = host.text("C-x  ↓  PREFIX PENDING", 11, host.accentColor());
        pending.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        LinearLayout.LayoutParams pendingParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pendingParams.topMargin = host.dp(6);
        prefix.addView(pending, pendingParams);
        String continuations = emacs
                ? "C-x C-x  ·  exchange point and mark\\n"
                        + "C-x h  ·  select available buffer\\n"
                        + "C-x u / C-x C-/ / C-x C-_  ·  request undo\\n"
                        + "C-x C-u / C-x C-l  ·  change region case\\n"
                        + "C-x C-o  ·  remove adjacent blank lines\\n"
                        + "C-x C-t  ·  transpose lines"
                : "C-x C-x  ·  exchange point and mark";
        TextView after = host.text("NEXT KEY OPTIONS\\n" + continuations, 11, host.textColor());
        after.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        after.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));
        LinearLayout.LayoutParams afterParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        afterParams.topMargin = host.dp(6);
        after.setBackground(host.surface(host.pageBackground(), 8));
        prefix.addView(after, afterParams);
    }


    private boolean isEmacsChapterPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_EMACS_CHAPTER_PREFIX);
    }

    private boolean isReadlineChapterPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_READLINE_CHAPTER_PREFIX);
    }

    private boolean isEmacsLessonPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX);
    }

    private boolean isReadlineLessonPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX);
    }

    private boolean isGuideSubPage(String page) {
        return isEmacsChapterPage(page) || isReadlineChapterPage(page)
                || isEmacsLessonPage(page) || isReadlineLessonPage(page);
    }

    private String guideChapterPage(boolean emacs, String category) {
        return (emacs ? SoulKeysSettingsActivity.PAGE_EMACS_CHAPTER_PREFIX : SoulKeysSettingsActivity.PAGE_READLINE_CHAPTER_PREFIX)
                + category;
    }

    private String guideLessonPage(boolean emacs, String category, String command) {
        return (emacs ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX : SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX)
                + category + ":" + command;
    }

    private String guideLessonCategory(String page) {
        String prefix = isEmacsLessonPage(page) ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(prefix.length(), separator);
    }

    private String guideLessonCommand(String page) {
        String prefix = isEmacsLessonPage(page) ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(separator + 1);
    }

    private String guideParentPage(String page) {
        if (isEmacsChapterPage(page)) return SoulKeysSettingsActivity.PAGE_EMACS;
        if (isEmacsLessonPage(page)) return guideChapterPage(true, guideLessonCategory(page));
        if (isReadlineChapterPage(page)) return SoulKeysSettingsActivity.PAGE_READLINE;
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
                    SoulKeysKeymapStore.effectiveBindings(host.settingsPreferences(), true);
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
        LinearLayout activation = host.section(root, "ACTIVE EDITING PROFILE",
                "Select " + mode + " here, then reopen the keyboard to start a fresh input session.");
        activation.addView(host.text("Current setting: " + host.currentEditorLabel(), 13, host.accentColor()));
        activation.addView(host.action("Use " + mode + " mode", true, view -> {
            SoulKeysPreferences.setEditorEngine(host.settingsPreferences(), emacs
                    ? SoulKeysModes.EditorEngine.EMACS : SoulKeysModes.EditorEngine.READLINE);
            Toast.makeText(this, mode + " selected. Reopen the keyboard to apply it.",
                    Toast.LENGTH_LONG).show();
            host.renderPage(emacs ? SoulKeysSettingsActivity.PAGE_EMACS : SoulKeysSettingsActivity.PAGE_READLINE);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
    }

    void buildGuideOverview(LinearLayout root, boolean emacs) {
        String mode = emacs ? "Emacs" : "Readline";
        host.addPageHeader(root, mode + " guide",
                "Learn the editing profile one chapter at a time. Every command opens its own lesson.");

        LinearLayout welcome = host.section(root, "START WITH THE BASICS",
                "A guided path, not a wall of shortcuts.");
        welcome.addView(host.text(
                "C- means Ctrl. M- means Meta, which is Alt on SoulKeys. "
                + "For example, M-f means hold or latch Alt, then press F. "
                + "A space between key groups means press them in sequence: C-x C-x is "
                + "Ctrl+X, release, then Ctrl+X again.",
                13, host.textColor()));
        welcome.addView(host.text(
                emacs
                        ? "Emacs and Readline share some familiar motions, but not every shortcut "
                                + "means the same thing. Each lesson points out the important differences."
                        : "Readline shares several motions with Emacs. Its deletion rules are different, "
                                + "so each lesson calls out the matching Emacs command and any semantic mismatch.",
                12, host.mutedColor()));

        if (emacs) addGuidePrefixCard(root, true);

        LinearLayout chapters = host.section(root, "YOUR LEARNING PATH",
                "Choose a chapter. Inside it, open one command at a time and move through the lessons.");
        ArrayList<String> categories = guideCategories(emacs);
        int chapterNumber = 0;
        for (String category : categories) {
            ArrayList<String[]> lessons = guideLessons(emacs, category);
            if (lessons.isEmpty()) continue;
            chapterNumber++;
            host.addPageCard(chapters, String.format(java.util.Locale.ROOT, "%02d", chapterNumber),
                    category, guideCategoryDescription(category),
                    guideChapterPage(emacs, category),
                    lessons.size() + (lessons.size() == 1 ? " lesson" : " lessons")
                            + "  ·  OPEN CHAPTER");
        }

        LinearLayout notes = host.section(root, "HOW LESSONS WORK",
                "Each lesson is a small practice session.");
        notes.addView(host.text(
                "Read what the command does, watch the animated walkthrough, then try the same "
                + "shortcut in the editable practice field with the active SoulKeys profile. "
                + "Use Check my result and Reset before moving to the next lesson.",
                12, host.mutedColor()));
        addGuideModeActivation(root, emacs);
    }

    void buildGuideChapter(LinearLayout root, boolean emacs, String category) {
        ArrayList<String[]> lessons = guideLessons(emacs, category);
        String mode = emacs ? "EMACS" : "READLINE";
        host.addPageHeader(root, category,
                mode + "  ·  " + lessons.size() + " lessons  ·  "
                        + guideCategoryDescription(category));

        LinearLayout intro = host.section(root, "CHAPTER OVERVIEW",
                "Work through the lessons in order. Each one has its own example, demo and practice editor.");
        intro.addView(host.text(guideCategoryDescription(category), 13, host.textColor()));

        LinearLayout lessonList = host.section(root, "LESSONS",
                "Open a lesson to see the shortcut, explanation and hands-on exercise.");
        int number = 0;
        for (String[] lesson : lessons) {
            number++;
            String commandTitle = lesson[1].replace('-', ' ');
            host.addPageCard(lessonList,
                    String.format(java.util.Locale.ROOT, "%02d", number),
                    commandTitle,
                    lesson[2],
                    guideLessonPage(emacs, category, lesson[1]),
                    lesson[0] + "  ·  OPEN LESSON");
        }

        LinearLayout footer = host.section(root, "KEEP GOING",
                "You can return here at any time without losing your place in the guide.");
        footer.addView(host.action("Back to " + (emacs ? "Emacs" : "Readline") + " overview",
                false, view -> host.renderPage(emacs ? SoulKeysSettingsActivity.PAGE_EMACS : SoulKeysSettingsActivity.PAGE_READLINE)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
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
        LinearLayout navigation = host.section(root, "LESSON NAVIGATION",
                "Move through this chapter without returning to the overview.");
        LinearLayout buttons = new LinearLayout(host);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(46));
        buttonsParams.topMargin = host.dp(7);
        navigation.addView(buttons, buttonsParams);

        Button previous = host.action(currentIndex > 0 ? "‹ Previous" : "‹ Chapter",
                false, view -> {
                    if (currentIndex > 0) {
                        String[] lesson = lessons.get(currentIndex - 1);
                        host.renderPage(guideLessonPage(emacs, category, lesson[1]));
                    } else {
                        host.renderPage(guideChapterPage(emacs, category));
                    }
                });
        previous.setTextSize(10);
        buttons.addView(previous, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));

        Button chapter = host.action("Chapter", false,
                view -> host.renderPage(guideChapterPage(emacs, category)));
        chapter.setTextSize(10);
        LinearLayout.LayoutParams chapterParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 0.82f);
        chapterParams.leftMargin = host.dp(5);
        buttons.addView(chapter, chapterParams);

        Button next = host.action(currentIndex + 1 < lessons.size() ? "Next ›" : "Done ✓",
                true, view -> {
                    if (currentIndex + 1 < lessons.size()) {
                        String[] lesson = lessons.get(currentIndex + 1);
                        host.renderPage(guideLessonPage(emacs, category, lesson[1]));
                    } else {
                        host.renderPage(guideChapterPage(emacs, category));
                    }
                });
        next.setTextSize(10);
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f);
        nextParams.leftMargin = host.dp(5);
        buttons.addView(next, nextParams);
    }

    void buildGuideLesson(LinearLayout root, boolean emacs,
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
            host.addPageHeader(root, "Lesson unavailable",
                    "This command is no longer present in the active binding list.");
            root.addView(host.action("Return to chapter", true,
                    view -> host.renderPage(guideChapterPage(emacs, category))),
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
            return;
        }

        host.addPageHeader(root, selected[1].replace('-', ' '),
                mode + "  ·  " + category + "  ·  LESSON "
                        + (currentIndex + 1) + " OF " + lessons.size());

        LinearLayout tip = host.section(root, "REMEMBER",
                guideLessonTip(emacs, commandName));

        addGuideCommandReference(root, selected[0], selected[1],
                selected[2], selected[3], emacs);
        addGuideLessonNavigation(root, emacs, category, lessons, currentIndex);
    }

    void buildEmacsGuide(LinearLayout root) {
        buildGuideOverview(root, true);
    }

    void buildReadlineGuide(LinearLayout root) {
        buildGuideOverview(root, false);
    }

    void buildVimGuide(LinearLayout root) {
        host.addPageHeader(root, "Vim mode",
                "The dedicated Vim learning area is reserved for the Vim engine milestone.");
        LinearLayout status = host.section(root, "NOT IMPLEMENTED YET",
                "Vim's command model is planned, but the current keyboard does not yet execute "
                        + "Vim editing commands. This page intentionally does not advertise "
                        + "unimplemented shortcuts as working.");
        status.addView(host.text(
                "The finished guide will teach Normal, Insert, Visual, and Operator-pending "
                + "states; motions; operators; text objects; registers; search; repeat; and "
                + "practical editing workflows. It will use the same command registry and "
                + "practice-editor pattern as the Emacs guide.",
                13, host.mutedColor()));
        status.addView(host.action("Open Emacs guide", true,
                view -> host.renderPage(SoulKeysSettingsActivity.PAGE_EMACS)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
    }

}
