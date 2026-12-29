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

/** Shared rendering and keycap helpers for the command guides. */
final class SoulKeysGuidePageExamples {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysGuideCatalog catalog;

    SoulKeysGuidePageExamples(SoulKeysSettingsActivity host, SoulKeysGuideCatalog catalog) {
        this.host = host;
        this.catalog = catalog;
    }

    CharSequence guidePreviewContent(String source) {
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

    String guideKeyLabel(String raw) {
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

    CharSequence guideShortcutKeycaps(String shortcut) {
        ArrayList<String[]> steps = host.guideShortcutSteps(shortcut);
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

    String guideCategoryDescription(String category) { return catalog.guideCategoryDescription(category); }

    String preferredGuideShortcut(String command, boolean emacs) {
        return catalog.preferredGuideShortcut(command, emacs);
    }

    ArrayList<String[]> guideLessons(boolean emacs, String category) {
        return catalog.guideLessons(emacs, category);
    }

    ArrayList<String> guideCategories(boolean emacs) { return catalog.guideCategories(emacs); }

    void addGuideQuickStart(LinearLayout root, boolean emacs) {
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

    void addGuidePrefixCard(LinearLayout root, boolean emacs) {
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

    void addGuideModeActivation(LinearLayout root, boolean emacs) {
        String mode = emacs ? "Emacs" : "Readline";
        LinearLayout activation = host.section(root, "ACTIVE EDITING PROFILE",
                "Select " + mode + " here, then reopen the keyboard to start a fresh input session.");
        activation.addView(host.text("Current setting: " + host.currentEditorLabel(), 13, host.accentColor()));
        activation.addView(host.action("Use " + mode + " mode", true, view -> {
            SoulKeysPreferences.setEditorEngine(host.settingsPreferences(), emacs
                    ? SoulKeysModes.EditorEngine.EMACS : SoulKeysModes.EditorEngine.READLINE);
            Toast.makeText(host, mode + " selected. Reopen the keyboard to apply it.",
                    Toast.LENGTH_LONG).show();
            host.renderPage(emacs ? SoulKeysSettingsActivity.PAGE_EMACS : SoulKeysSettingsActivity.PAGE_READLINE);
        }), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
    }

    String guideLessonTip(boolean emacs, String command) {
        if (!emacs) {
            if ("unix-word-rubout".equals(command)) {
                return "Readline C-w removes text backward to the previous whitespace boundary. "
                        + "The cursor can be anywhere in the word.";
            }
            if ("backward-kill-line".equals(command)) {
                return "Readline C-u removes text from the beginning of the current line to point.";
            }
            if ("isearch-forward".equals(command) || "isearch-backward".equals(command)) {
                return "Search needs the host editor to expose the complete text. It is unavailable "
                        + "in protected fields and terminal-owned command buffers.";
            }
            if ("undo".equals(command) || "redo".equals(command)) {
                return "Undo and redo depend on explicit support from the Android editor. "
                        + "An unsupported operation is reported instead of being treated as successful.";
            }
            return "Try the shortcut in the practice field below. This lesson uses the active "
                    + "Readline binding.";
        }
        if ("kill-region".equals(command)) {
            return "Important: Emacs C-w kills the active mark-to-point region. It does not mean "
                    + "delete the previous word. Use M-Backspace for backward word deletion.";
        }
        if ("universal-argument".equals(command)) {
            return "Remember: Emacs C-u starts a numeric argument and repeated C-u multiplies it "
                    + "by four. Readline C-u instead deletes from the line start to the cursor.";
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
        return "Try the shortcut in the practice field below. The lesson uses the effective "
                + "binding from your current Emacs keymap.";
    }
}
