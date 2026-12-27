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

/** Page routing, lesson discovery and shortcut selection for editor guides. */
final class SoulKeysGuideCatalog {
    private final SoulKeysSettingsActivity host;

    SoulKeysGuideCatalog(SoulKeysSettingsActivity host) {
        this.host = host;
    }

    boolean isEmacsChapterPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_EMACS_CHAPTER_PREFIX);
    }

    boolean isReadlineChapterPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_READLINE_CHAPTER_PREFIX);
    }

    boolean isEmacsLessonPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX);
    }

    boolean isReadlineLessonPage(String page) {
        return page != null && page.startsWith(SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX);
    }

    boolean isGuideSubPage(String page) {
        return isEmacsChapterPage(page) || isReadlineChapterPage(page)
                || isEmacsLessonPage(page) || isReadlineLessonPage(page);
    }

    String guideChapterPage(boolean emacs, String category) {
        return (emacs ? SoulKeysSettingsActivity.PAGE_EMACS_CHAPTER_PREFIX : SoulKeysSettingsActivity.PAGE_READLINE_CHAPTER_PREFIX)
                + category;
    }

    String guideLessonPage(boolean emacs, String category, String command) {
        return (emacs ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX : SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX)
                + category + ":" + command;
    }

    String guideLessonCategory(String page) {
        String prefix = isEmacsLessonPage(page) ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(prefix.length(), separator);
    }

    String guideLessonCommand(String page) {
        String prefix = isEmacsLessonPage(page) ? SoulKeysSettingsActivity.PAGE_EMACS_LESSON_PREFIX
                : isReadlineLessonPage(page) ? SoulKeysSettingsActivity.PAGE_READLINE_LESSON_PREFIX : "";
        if (prefix.isEmpty()) return "";
        int separator = page.indexOf(':', prefix.length());
        return separator < 0 ? "" : page.substring(separator + 1);
    }

    String guideParentPage(String page) {
        if (isEmacsChapterPage(page)) return SoulKeysSettingsActivity.PAGE_EMACS;
        if (isEmacsLessonPage(page)) return guideChapterPage(true, guideLessonCategory(page));
        if (isReadlineChapterPage(page)) return SoulKeysSettingsActivity.PAGE_READLINE;
        if (isReadlineLessonPage(page)) return guideChapterPage(false, guideLessonCategory(page));
        return null;
    }

    String guideCategoryDescription(String category) {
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

    String preferredGuideShortcut(String command, boolean emacs) {
        if ("set-mark".equals(command)) return "C-Space";
        if ("digit-argument".equals(command)) return "M-4";
        if ("goto-line".equals(command)) return "M-g g";
        if ("undo".equals(command) && emacs) return "C-x u";
        if ("newline".equals(command)) return emacs ? "C-Enter" : "C-j";
        if ("quoted-insert".equals(command)) return "C-q";
        return null;
    }

    private ArrayList<String[]> buildGuideLessonRows(boolean emacs, String category) {
        java.util.LinkedHashMap<String, String[]> unique =
                new java.util.LinkedHashMap<String, String[]>();
        if (emacs) {
            java.util.Map<String, String> defaults = SoulKeysKeymap.defaultBindings();
            java.util.Map<String, String> custom =
                    SoulKeysKeymapStore.customBindings(host.settingsPreferences());
            java.util.Map<String, String> effective =
                    SoulKeysKeymapStore.effectiveBindings(host.settingsPreferences(), true);

            for (SoulKeysEmacsGuide.Command documented :
                    SoulKeysEmacsGuide.commands(defaults)) {
                if (category != null && !category.equals(documented.category)) continue;
                ArrayList<String> defaultShortcuts = new ArrayList<String>();
                ArrayList<String> activeShortcuts = new ArrayList<String>();
                for (java.util.Map.Entry<String, String> entry : defaults.entrySet()) {
                    if (documented.name.equals(entry.getValue())) defaultShortcuts.add(entry.getKey());
                }
                for (java.util.Map.Entry<String, String> entry : effective.entrySet()) {
                    if (documented.name.equals(SoulKeysKeymap.normalizeCommand(entry.getValue()))) {
                        activeShortcuts.add(entry.getKey());
                    }
                }

                boolean defaultOverridden = false;
                boolean defaultDisabled = false;
                for (String defaultShortcut : defaultShortcuts) {
                    if (!custom.containsKey(defaultShortcut)) continue;
                    defaultOverridden = true;
                    if (SoulKeysKeymap.DISABLED.equals(custom.get(defaultShortcut))) {
                        defaultDisabled = true;
                    }
                }
                String status;
                if (activeShortcuts.isEmpty()) {
                    status = defaultDisabled ? "Disabled by a user override"
                            : "Built-in shortcut reassigned by a user override";
                } else if (defaultDisabled) {
                    status = "One built-in shortcut disabled; another remains active";
                } else {
                    boolean customActive = false;
                    for (String activeShortcut : activeShortcuts) {
                        if (!defaultShortcuts.contains(activeShortcut)) {
                            customActive = true;
                            break;
                        }
                    }
                    status = defaultOverridden || customActive
                            ? "Custom shortcut / active binding" : "Built-in binding";
                }
                String preferred = preferredGuideShortcut(documented.name, true);
                String primary = defaultShortcuts.isEmpty()
                        ? documented.shortcut : defaultShortcuts.get(0);
                if (preferred != null && activeShortcuts.contains(preferred)) primary = preferred;
                else if (!activeShortcuts.isEmpty()) primary = activeShortcuts.get(0);

                unique.put(documented.name, new String[] {
                        primary, documented.name, documented.description, documented.example,
                        status, joinShortcuts(activeShortcuts)
                });
            }

            for (SoulKeysEmacsGuide.Command active : SoulKeysEmacsGuide.commands(effective)) {
                if (category != null && !category.equals(active.category)) continue;
                if (unique.containsKey(active.name) || "disabled".equals(active.name)) continue;
                ArrayList<String> activeShortcuts = new ArrayList<String>();
                for (java.util.Map.Entry<String, String> entry : effective.entrySet()) {
                    if (active.name.equals(SoulKeysKeymap.normalizeCommand(entry.getValue()))) {
                        activeShortcuts.add(entry.getKey());
                    }
                }
                unique.put(active.name, new String[] {
                        active.shortcut, active.name, active.description, active.example,
                        "Custom command binding", joinShortcuts(activeShortcuts)
                });
            }
        } else {
            for (SoulKeysReadlineGuide.Command command :
                    SoulKeysReadlineGuide.commands(SoulKeysReadlineKeymap.defaultBindings())) {
                if (category != null && !category.equals(command.category)) continue;
                unique.put(command.name, new String[] {
                        command.shortcut, command.name, command.description, command.example,
                        "Built-in Readline binding", command.shortcut
                });
            }
        }
        return new ArrayList<String[]>(unique.values());
    }

    private static String joinShortcuts(List<String> shortcuts) {
        StringBuilder result = new StringBuilder();
        for (String shortcut : shortcuts) {
            if (result.length() > 0) result.append(" · ");
            result.append(shortcut);
        }
        return result.toString();
    }

    SoulKeysGuideCurriculum.Guide curriculum(boolean emacs) {
        ArrayList<SoulKeysGuideCurriculum.Lesson> lessons =
                new ArrayList<SoulKeysGuideCurriculum.Lesson>();
        ArrayList<String> categories = guideCategories(emacs);
        String mode = emacs ? "emacs" : "readline";
        for (String category : categories) {
            for (String[] raw : buildGuideLessonRows(emacs, category)) {
                ArrayList<String> active = new ArrayList<String>();
                if (raw.length > 5 && raw[5] != null && !raw[5].isEmpty()) {
                    for (String shortcut : raw[5].split(" · ")) active.add(shortcut);
                }
                lessons.add(SoulKeysGuideCurriculum.lesson(mode, category,
                        raw[1], raw[0], raw[2], raw[3],
                        raw.length > 4 ? raw[4] : "Binding status unavailable", active));
            }
        }
        return SoulKeysGuideCurriculum.build(mode, lessons, categories);
    }

    ArrayList<String[]> guideLessons(boolean emacs, String category) {
        SoulKeysGuideCurriculum.Chapter chapter = curriculum(emacs).chapter(category);
        ArrayList<String[]> result = new ArrayList<String[]>();
        if (chapter == null) return result;
        for (SoulKeysGuideCurriculum.Lesson lesson : chapter.lessons) {
            result.add(new String[] {
                    lesson.shortcut, lesson.command, lesson.description, lesson.example,
                    lesson.bindingStatus, lesson.activeShortcutSummary()
            });
        }
        return result;
    }

    SoulKeysGuideCurriculum.Lesson lesson(boolean emacs, String category, String command) {
        return curriculum(emacs).lesson(category, command);
    }

    SoulKeysGuideCurriculum.Guide futureVimCurriculum() {
        return SoulKeysGuideCurriculum.build("vim",
                new ArrayList<SoulKeysGuideCurriculum.Lesson>(),
                new ArrayList<String>());
    }
    ArrayList<String> guideCategories(boolean emacs) {
        return new ArrayList<String>(emacs
                ? SoulKeysEmacsGuide.categories() : SoulKeysReadlineGuide.categories());
    }
}
