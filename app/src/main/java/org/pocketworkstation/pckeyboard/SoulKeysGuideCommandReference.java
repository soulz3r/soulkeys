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

/** Renders one lesson's command reference, animated walkthrough and practice lab. */
final class SoulKeysGuideCommandReference {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysGuidePages pages;
    private final SoulKeysGuidePracticePersistence practicePersistence;

    SoulKeysGuideCommandReference(SoulKeysSettingsActivity host, SoulKeysGuidePages pages) {
        this.host = host;
        this.pages = pages;
        this.practicePersistence = new SoulKeysGuidePracticePersistence(host);
    }


    void add(LinearLayout parent, String shortcut,
            String command, String description, String example, boolean emacs,
            SoulKeysGuideCurriculum.Lesson lesson) {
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

        SoulKeysGuideLessonUi.addMetadata(host, pages, item, lesson, emacs);

        SoulKeysGuidePreview.Example preview =
                lesson == null ? SoulKeysGuidePreview.forCommand(command) : lesson.demo;
        TextView gesture = host.text(pages.guideTouchInstruction(shortcut), 11, host.accentColor());
        gesture.setPadding(host.dp(8), host.dp(7), host.dp(8), host.dp(7));
        gesture.setBackground(host.surface(host.panelColor(), 9));
        LinearLayout.LayoutParams gestureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gestureParams.topMargin = host.dp(8);
        item.addView(gesture, gestureParams);

        SoulKeysGuideLessonUi.addConfigurationActions(
                host, item, command, shortcut, emacs,
                lesson == null ? "" : lesson.bindingStatus);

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

        SoulKeysGuidePractice.Scenario scenario = lesson == null
                ? SoulKeysGuidePractice.forCommand(
                        command, emacs, shortcut, preview.before, preview.after)
                : lesson.practice;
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
        practicePersistence.restore(emacs, command, scenario, practiceInput, practiceTrace);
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

        TextView relation = host.text(lesson == null
                ? (emacs ? SoulKeysGuideCurriculum.readlineRelation(command)
                        : SoulKeysGuideCurriculum.emacsRelation(command))
                : lesson.relatedMode,
                11, host.accentColor());
        LinearLayout.LayoutParams relationParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        relationParams.topMargin = host.dp(6);
        practice.addView(relation, relationParams);

        boolean alreadyCompleted = pages.isLessonCompleted(emacs, command);
        TextView result = host.text(alreadyCompleted
                ? "COMPLETED · Progress is saved on this device."
                : (scenario.isCheckable()
                        ? "Ready. Run the shortcut on this field, then check the exercise."
                        : "NOT AUTOMATICALLY GRADED · Mark this lesson reviewed when finished."),
                11, alreadyCompleted ? host.accentColor() : host.mutedColor());
        result.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams resultParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resultParams.topMargin = host.dp(7);
        practice.addView(result, resultParams);

        practiceInput.setPracticeChangeListener(() -> {
            practicePersistence.save(emacs, command, practiceInput, practiceTrace);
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
                if (checkResult.passed()) {
                    pages.markLessonCompleted(emacs, command);
                    result.setText(checkResult.message + "  ·  Progress saved.");
                }
                result.setTextColor(checkResult.passed() ? host.accentColor() : host.mutedColor());
            });
            practiceActions.addView(check, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        } else {
            Button reviewed = host.action(alreadyCompleted ? "Reviewed ✓" : "Mark as reviewed",
                    true, view -> {
                        pages.markLessonCompleted(emacs, command);
                        result.setText("Marked as reviewed. Progress saved on this device.");
                        result.setTextColor(host.accentColor());
                    });
            practiceActions.addView(reviewed, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        }

        if (alreadyCompleted) {
            Button clearCompletion = host.action("Clear completion", false, view -> {
                pages.clearLessonCompletion(emacs, command);
                result.setText("Completion cleared. Complete or review this lesson again when ready.");
                result.setTextColor(host.mutedColor());
            });
            LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(38));
            clearParams.topMargin = host.dp(6);
            practice.addView(clearCompletion, clearParams);
        }

        Button resetPractice = host.action("Reset exercise", false, view -> {
            practiceInput.resetPracticeState(scenario.before);
            practicePersistence.clear(emacs, command);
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
}
