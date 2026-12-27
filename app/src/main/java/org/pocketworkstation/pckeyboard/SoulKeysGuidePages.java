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
    private final SoulKeysGuideCommandReference commandReference;
    private final SoulKeysGuideCatalog catalog;
    private final SoulKeysGuidePageExamples examples;
    private final SoulKeysGuideProgressUi progressUi;

    SoulKeysGuidePages(SoulKeysSettingsActivity host) {
        this.host = host;
        this.commandReference = new SoulKeysGuideCommandReference(host, this);
        this.catalog = new SoulKeysGuideCatalog(host);
        this.examples = new SoulKeysGuidePageExamples(host, catalog);
        this.progressUi = new SoulKeysGuideProgressUi(host);
    }

    boolean isLessonCompleted(boolean emacs, String command) {
        return progressUi.isLessonCompleted(emacs, command);
    }

    void markLessonCompleted(boolean emacs, String command) {
        progressUi.markLessonCompleted(emacs, command);
    }

    void clearLessonCompletion(boolean emacs, String command) {
        progressUi.clearLessonCompletion(emacs, command);
    }


    private CharSequence guidePreviewContent(String source) { return examples.guidePreviewContent(source); }
    private String guideKeyLabel(String raw) { return examples.guideKeyLabel(raw); }
    private CharSequence guideShortcutKeycaps(String shortcut) { return examples.guideShortcutKeycaps(shortcut); }
    private String guideCategoryDescription(String category) { return examples.guideCategoryDescription(category); }
    private String preferredGuideShortcut(String command, boolean emacs) { return examples.preferredGuideShortcut(command, emacs); }
    private ArrayList<String[]> guideLessons(boolean emacs, String category) {
        return catalog.guideLessons(emacs, category);
    }
    private ArrayList<String> guideCategories(boolean emacs) {
        return catalog.guideCategories(emacs);
    }
    private void addGuideQuickStart(LinearLayout root, boolean emacs) { examples.addGuideQuickStart(root, emacs); }
    private void addGuidePrefixCard(LinearLayout root, boolean emacs) { examples.addGuidePrefixCard(root, emacs); }
    private void addGuideModeActivation(LinearLayout root, boolean emacs) { examples.addGuideModeActivation(root, emacs); }
    private String guideLessonTip(boolean emacs, String command) { return examples.guideLessonTip(emacs, command); }


    private void addEmacsExample(
            LinearLayout root, String title, String shortcuts, String explanation) {
        LinearLayout card = host.section(root, title, explanation);
        TextView keys = host.text(shortcuts, 13, host.accentColor());
        keys.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        keys.setPadding(host.dp(2), host.dp(8), host.dp(2), host.dp(2));
        keys.setTextIsSelectable(true);
        card.addView(keys);
    }





    String guideTouchInstruction(String shortcut) {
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






    boolean isEmacsChapterPage(String page) { return catalog.isEmacsChapterPage(page); }
    boolean isReadlineChapterPage(String page) { return catalog.isReadlineChapterPage(page); }
    boolean isEmacsLessonPage(String page) { return catalog.isEmacsLessonPage(page); }
    boolean isReadlineLessonPage(String page) { return catalog.isReadlineLessonPage(page); }
    boolean isGuideSubPage(String page) { return catalog.isGuideSubPage(page); }
    String guideChapterPage(boolean emacs, String category) { return catalog.guideChapterPage(emacs, category); }
    String guideLessonPage(boolean emacs, String category, String command) {
        return catalog.guideLessonPage(emacs, category, command);
    }
    String guideLessonCategory(String page) { return catalog.guideLessonCategory(page); }
    String guideLessonCommand(String page) { return catalog.guideLessonCommand(page); }
    String guideParentPage(String page) { return catalog.guideParentPage(page); }











    private void addGuideCommandReference(LinearLayout parent, String shortcut,
            String command, String description, String example, boolean emacs,
            SoulKeysGuideCurriculum.Lesson lesson) {
        commandReference.add(
                parent, shortcut, command, description, example, emacs, lesson);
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

        SoulKeysGuideCurriculum.Guide guide = catalog.curriculum(emacs);
        progressUi.addGuideProgress(root, emacs, guide);

        LinearLayout chapters = host.section(root, "YOUR LEARNING PATH",
                "Choose a chapter. Inside it, open one command at a time and move through the lessons.");
        ArrayList<String> categories = guideCategories(emacs);
        int chapterNumber = 0;
        for (String category : categories) {
            ArrayList<String[]> lessons = guideLessons(emacs, category);
            if (lessons.isEmpty()) continue;
            chapterNumber++;
            int chapterCompleted = 0;
            for (String[] lesson : lessons) {
                if (progressUi.isLessonCompleted(emacs, lesson[1])) chapterCompleted++;
            }
            host.addPageCard(chapters, String.format(java.util.Locale.ROOT, "%02d", chapterNumber),
                    category, guideCategoryDescription(category),
                    guideChapterPage(emacs, category),
                    chapterCompleted + "/" + lessons.size() + " completed  ·  OPEN CHAPTER");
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
        int completedInChapter = 0;
        for (String[] lesson : lessons) {
            if (progressUi.isLessonCompleted(emacs, lesson[1])) completedInChapter++;
        }
        intro.addView(host.text(completedInChapter + " of " + lessons.size()
                + " lessons completed. Progress is saved between Settings sessions.",
                12, host.mutedColor()));

        LinearLayout lessonList = host.section(root, "LESSONS",
                "Open a lesson to see the shortcut, explanation and hands-on exercise.");
        int number = 0;
        for (String[] lesson : lessons) {
            number++;
            String commandTitle = lesson[1].replace('-', ' ');
            boolean completed = progressUi.isLessonCompleted(emacs, lesson[1]);
            String binding = lesson[0];
            if (lesson.length > 4 && lesson[4] != null) binding += "  ·  " + lesson[4];
            host.addPageCard(lessonList,
                    String.format(java.util.Locale.ROOT, "%02d", number),
                    (completed ? "✓  " : "") + commandTitle,
                    lesson[2],
                    guideLessonPage(emacs, category, lesson[1]),
                    binding + "  ·  " + (completed ? "COMPLETED" : "OPEN LESSON"));
        }

        LinearLayout footer = host.section(root, "KEEP GOING",
                "You can return here at any time without losing your place in the guide.");
        footer.addView(host.action("Back to " + (emacs ? "Emacs" : "Readline") + " overview",
                false, view -> host.renderPage(emacs ? SoulKeysSettingsActivity.PAGE_EMACS : SoulKeysSettingsActivity.PAGE_READLINE)),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, host.dp(44)));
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

        SoulKeysGuideCurriculum.Lesson lessonModel =
                catalog.lesson(emacs, category, commandName);
        addGuideCommandReference(root, selected[0], selected[1],
                selected[2], selected[3], emacs, lessonModel);
        addGuideLessonNavigation(root, emacs, category, lessons, currentIndex);
    }

    void buildEmacsGuide(LinearLayout root) {
        buildGuideOverview(root, true);
    }

    void buildReadlineGuide(LinearLayout root) {
        buildGuideOverview(root, false);
    }

    void buildVimGuide(LinearLayout root) {
        SoulKeysGuideCurriculum.Guide futureVimGuide = catalog.futureVimCurriculum();
        host.addPageHeader(root, "Vim mode",
                futureVimGuide.mode.toUpperCase(java.util.Locale.ROOT) + "  ·  "
                        + SoulKeysGuideCurriculum.vimStatus());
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
