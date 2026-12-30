package org.pocketworkstation.pckeyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Shared, view-independent curriculum model for Readline, Emacs and future Vim lessons. */
public final class SoulKeysGuideCurriculum {
    public static final class Lesson {
        public final String mode;
        public final String category;
        public final String command;
        public final String shortcut;
        public final String description;
        public final String example;
        public final String whenToUse;
        public final String commonMistake;
        public final String hostLimitations;
        public final String bindingStatus;
        public final List<String> activeBindings;
        public final List<String> keySequence;
        public final List<String> prerequisites;
        public final String relatedMode;
        public final SoulKeysGuidePreview.Example demo;
        public final SoulKeysGuidePractice.Scenario practice;

        private Lesson(String mode, String category, String command, String shortcut,
                String description, String example, String bindingStatus,
                List<String> activeBindings, List<String> prerequisites) {
            this.mode = mode;
            this.category = category;
            this.command = command;
            this.shortcut = shortcut;
            this.description = description;
            this.example = example;
            this.whenToUse = whenToUseFor(category, command);
            this.commonMistake = commonMistakeFor(mode, command);
            this.hostLimitations = hostLimitationsFor(command);
            this.bindingStatus = bindingStatus == null ? "Binding status unavailable" : bindingStatus;
            this.activeBindings = immutable(activeBindings);
            this.keySequence = immutable(parseKeySequence(shortcut));
            this.prerequisites = immutable(prerequisites);
            this.demo = "vim".equals(mode)
                    ? SoulKeysGuidePreview.unavailable("Vim")
                    : SoulKeysGuidePreview.forCommand(command);
            boolean bindingUnavailable = this.activeBindings.isEmpty()
                    && (this.bindingStatus.startsWith("Disabled")
                            || this.bindingStatus.startsWith("Built-in shortcut reassigned"));
            this.practice = SoulKeysGuidePractice.forCommand(
                    "vim".equals(mode) || bindingUnavailable ? "disabled" : command,
                    "emacs".equals(mode), shortcut, demo.before, demo.after);
            if ("emacs".equals(mode)) {
                this.relatedMode = readlineRelation(command);
            } else if ("readline".equals(mode)) {
                this.relatedMode = "";
            } else {
                this.relatedMode = vimStatus();
            }
        }

        public String title() {
            return command.replace('-', ' ');
        }

        public String activeShortcutSummary() {
            if (activeBindings.isEmpty()) return "No active shortcut";
            StringBuilder result = new StringBuilder();
            for (String binding : activeBindings) {
                if (result.length() > 0) result.append(" · ");
                result.append(binding);
            }
            return result.toString();
        }
    }

    public static final class Chapter {
        public final String id;
        public final String title;
        public final String description;
        public final List<Lesson> lessons;

        private Chapter(String title, List<Lesson> lessons) {
            this.id = title;
            this.title = title;
            this.description = chapterDescription(title);
            this.lessons = immutable(lessons);
        }
    }

    public static final class Guide {
        public final String mode;
        public final List<Chapter> chapters;
        public final List<Lesson> lessons;

        private Guide(String mode, List<Chapter> chapters, List<Lesson> lessons) {
            this.mode = mode;
            this.chapters = immutable(chapters);
            this.lessons = immutable(lessons);
        }

        public Chapter chapter(String title) {
            for (Chapter chapter : chapters) {
                if (chapter.title.equals(title)) return chapter;
            }
            return null;
        }

        public Lesson lesson(String category, String command) {
            Chapter chapter = chapter(category);
            if (chapter == null) return null;
            for (Lesson lesson : chapter.lessons) {
                if (lesson.command.equals(command)) return lesson;
            }
            return null;
        }
    }

    private SoulKeysGuideCurriculum() { }

    public static Guide build(String mode, List<Lesson> source, List<String> categoryOrder) {
        String normalizedMode = mode == null ? "emacs" : mode.trim().toLowerCase(Locale.ROOT);
        if (!"readline".equals(normalizedMode) && !"emacs".equals(normalizedMode)
                && !"vim".equals(normalizedMode)) normalizedMode = "emacs";
        ArrayList<Lesson> input = new ArrayList<Lesson>();
        if (source != null) input.addAll(source);
        Set<String> commands = new LinkedHashSet<String>();
        for (Lesson lesson : input) commands.add(lesson.command);

        LinkedHashMap<String, ArrayList<Lesson>> grouped =
                new LinkedHashMap<String, ArrayList<Lesson>>();
        if (categoryOrder != null) {
            for (String category : categoryOrder) {
                if (category != null && !grouped.containsKey(category)) {
                    grouped.put(category, new ArrayList<Lesson>());
                }
            }
        }
        for (Lesson lesson : input) {
            ArrayList<Lesson> chapter = grouped.get(lesson.category);
            if (chapter == null) {
                chapter = new ArrayList<Lesson>();
                grouped.put(lesson.category, chapter);
            }
            ArrayList<String> prerequisites = new ArrayList<String>();
            for (String prerequisite : prerequisitesFor(lesson.command)) {
                if (commands.contains(prerequisite)) prerequisites.add(prerequisite);
            }
            chapter.add(new Lesson(normalizedMode, lesson.category, lesson.command,
                    lesson.shortcut, lesson.description, lesson.example,
                    lesson.bindingStatus, lesson.activeBindings, prerequisites));
        }

        ArrayList<Chapter> chapters = new ArrayList<Chapter>();
        ArrayList<Lesson> ordered = new ArrayList<Lesson>();
        for (Map.Entry<String, ArrayList<Lesson>> entry : grouped.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            Chapter chapter = new Chapter(entry.getKey(), entry.getValue());
            chapters.add(chapter);
            ordered.addAll(chapter.lessons);
        }
        return new Guide(normalizedMode, chapters, ordered);
    }

    public static Lesson lesson(String mode, String category, String command,
            String shortcut, String description, String example,
            String bindingStatus, List<String> activeBindings) {
        String normalizedMode = mode == null ? "emacs" : mode.trim().toLowerCase(Locale.ROOT);
        return new Lesson(normalizedMode, category, command, shortcut, description, example,
                bindingStatus, activeBindings, Collections.<String>emptyList());
    }

    private static List<String> parseKeySequence(String shortcut) {
        ArrayList<String> result = new ArrayList<String>();
        if (shortcut == null || shortcut.trim().isEmpty()) return result;
        for (String stroke : shortcut.trim().split(" ")) {
            if (!stroke.isEmpty()) result.add(stroke);
        }
        return result;
    }

    private static List<String> prerequisitesFor(String command) {
        ArrayList<String> result = new ArrayList<String>();
        if ("kill-region".equals(command) || "copy-region".equals(command)
                || "exchange-point-and-mark".equals(command)
                || "upcase-region".equals(command) || "downcase-region".equals(command)) {
            result.add("set-mark");
        } else if ("rotate-yank".equals(command)) {
            result.add("yank");
        } else if ("isearch-backward".equals(command)) {
            result.add("isearch-forward");
        } else if ("goto-line".equals(command)) {
            result.add("beginning-of-line");
        } else if ("digit-argument".equals(command) || "negative-argument".equals(command)) {
            result.add("forward-char");
        }
        return result;
    }

    private static String whenToUseFor(String category, String command) {
        if ("kill-region".equals(command)) return "Use this after selecting text when you want to remove it and keep a copy in the kill ring.";
        if ("copy-region".equals(command)) return "Use this when you want to keep selected text in place and reuse it elsewhere.";
        if ("rotate-yank".equals(command)) return "Use this immediately after a yank when you want to replace it with an older saved entry.";
        if ("set-mark".equals(command)) return "Use this to create an anchor before moving the cursor to define a region.";
        if ("isearch-forward".equals(command) || "isearch-backward".equals(command)) return "Use this to find text in the current editor without manually scanning the document.";
        if ("goto-line".equals(command)) return "Use this when you know the destination line number and want to jump there directly.";
        if ("universal-argument".equals(command) || "digit-argument".equals(command) || "negative-argument".equals(command)) return "Use this before a repeatable command when one action is not enough or the direction must be reversed.";
        if ("Movement".equals(category) || "Word movement".equals(category) || "Document navigation".equals(category)) return "Use this when you need to reposition the cursor precisely without changing the document.";
        if ("Kill ring and deletion".equals(category) || "Deletion and kill ring".equals(category)) return "Use this when editing or removing text faster than selecting it manually.";
        if ("Text transformation".equals(category)) return "Use this to correct or reformat existing text without retyping it.";
        if ("Insertion and formatting".equals(category) || "Insertion and selection".equals(category)) return "Use this to insert, join, or clean up text at the current cursor position.";
        return "Use this when the described editing action is useful in the current text field.";
    }

    private static String commonMistakeFor(String mode, String command) {
        if ("kill-region".equals(command) && "emacs".equals(mode)) return "Do not treat C-w as backward-word deletion in Emacs. It kills the active mark-to-point region.";
        if ("unix-word-rubout".equals(command)) return "Readline C-w deletes backward to the previous whitespace boundary. It works directly from the cursor and does not require a selection.";
        if ("universal-argument".equals(command) && "emacs".equals(mode)) return "Emacs C-u starts or multiplies a numeric argument. It is not Readline's line-discard command.";
        if ("backward-kill-word".equals(command)) return "This deletes text before the cursor. M-d is the forward word-kill command.";
        if ("kill-word".equals(command)) return "This deletes text after the cursor. M-Backspace is the backward word-kill command.";
        if ("set-mark".equals(command)) return "Setting a mark does not immediately select text. Move the cursor after setting the mark.";
        if ("yank".equals(command)) return "Yank inserts the saved kill-ring entry at the cursor; it does not copy arbitrary text currently under the cursor.";
        if ("rotate-yank".equals(command)) return "Yank rotation is only meaningful immediately after a successful yank.";
        return "Read the starting cursor or selection shown in the practice task before pressing the shortcut.";
    }

    private static String hostLimitationsFor(String command) {
        if ("scroll-up".equals(command) || "scroll-down".equals(command)) return "This changes the host editor viewport. The practice field cannot reliably grade viewport movement, so this lesson is guided-only.";
        if ("undo".equals(command) || "redo".equals(command)) return "Undo and redo depend on explicit support from the Android editor. Unsupported results are not treated as success.";
        if ("isearch-forward".equals(command) || "isearch-backward".equals(command) || "beginning-of-buffer".equals(command) || "end-of-buffer".equals(command) || "select-buffer".equals(command) || "goto-line".equals(command)) return "The host must expose enough of the document through InputConnection. Some fields provide only a limited surrounding-text window.";
        if ("kill-region".equals(command) || "copy-region".equals(command) || "set-mark".equals(command) || "exchange-point-and-mark".equals(command)) return "Selection and marked-region behavior depends on the selection operations supported by the host editor.";
        return "Android editors expose different InputConnection capabilities. SoulKeys reports unsupported operations instead of claiming that they worked.";
    }

    private static String chapterDescription(String category) {
        if ("Movement".equals(category) || "Word movement".equals(category) || "Document navigation".equals(category)) return "Learn to move precisely through text and the available document.";
        if ("Selection and regions".equals(category)) return "Learn to set an anchor, select text and operate on a region.";
        if ("Kill ring and deletion".equals(category) || "Deletion and kill ring".equals(category)) return "Learn to remove text, save it and bring it back.";
        if ("Search and history".equals(category) || "Search and control".equals(category)) return "Learn to find text and control pending editing operations.";
        if ("Arguments and control".equals(category) || "Arguments".equals(category)) return "Learn to repeat commands and cancel pending operations.";
        return "Learn the editing commands in this part of the workflow.";
    }

    private static <T> List<T> immutable(List<T> values) {
        return Collections.unmodifiableList(new ArrayList<T>(
                values == null ? Collections.<T>emptyList() : values));
    }

    public static String readlineRelation(String emacsCommand) {
        if (emacsCommand == null) return "";
        switch (emacsCommand) {
            case "beginning-of-line": return "Readline: C-a. Same action and shortcut.";
            case "end-of-line": return "Readline: C-e. Same action and shortcut.";
            case "backward-char": return "Readline: C-b. Same action and shortcut.";
            case "forward-char": return "Readline: C-f. Same action and shortcut.";
            case "previous-line": return "Readline: C-p. Same action and shortcut.";
            case "next-line": return "Readline: C-n. Same action and shortcut.";
            case "kill-line": return "Readline: C-k. Similar line-kill behavior; exact line-ending details follow each profile's contract.";
            case "yank": return "Readline: C-y. Both insert the newest saved kill.";
            case "backward-word": return "Readline: M-b. Both move to the previous word boundary.";
            case "forward-word": return "Readline: M-f. Both move to the next word boundary.";
            case "kill-word": return "Readline: M-d. Both kill the next word.";
            case "backward-kill-word": return "Readline: M-Backspace. Both kill the previous word.";
            case "isearch-forward": return "Readline: C-s. Both start forward incremental search when the host supports it.";
            case "isearch-backward": return "Readline: C-r. Both start backward incremental search when the host supports it.";
            case "beginning-of-buffer": return "Readline: M-<. Both move to the beginning of the available buffer.";
            case "end-of-buffer": return "Readline: M->. Both move to the end of the available buffer.";
            case "kill-region": return "Readline difference: C-w is unix-word-rubout. Emacs C-w kills the active mark-to-point region. These are different operations.";
            case "universal-argument": return "Readline difference: C-u is unix-line-discard. Emacs C-u starts a numeric argument.";
            case "copy-region": return "Readline has no direct default equivalent for copying the active Emacs region into the kill ring.";
            case "rotate-yank": return "Readline has no direct default equivalent for Emacs M-y yank rotation.";
            case "set-mark":
            case "exchange-point-and-mark":
            case "mark-word":
            case "mark-paragraph":
            case "select-buffer": return "Readline has no direct default equivalent for Emacs mark and region selection.";
            default: return "Readline comparison: no direct equivalent is documented for this command. The Readline profile remains a separate command set.";
        }
    }

    public static String emacsRelation(String readlineCommand) {
        if (readlineCommand == null) return "";
        switch (readlineCommand) {
            case "beginning-of-line": return "Emacs: C-a. Same action and shortcut.";
            case "end-of-line": return "Emacs: C-e. Same action and shortcut.";
            case "backward-char": return "Emacs: C-b. Same action and shortcut.";
            case "forward-char": return "Emacs: C-f. Same action and shortcut.";
            case "previous-line": return "Emacs: C-p. Same action and shortcut.";
            case "next-line": return "Emacs: C-n. Same action and shortcut.";
            case "kill-line": return "Emacs: C-k. Similar line-kill behavior; check the line-ending details.";
            case "yank": return "Emacs: C-y. Both insert the newest saved kill.";
            case "backward-word": return "Emacs: M-b. Same word-navigation intent.";
            case "forward-word": return "Emacs: M-f. Same word-navigation intent.";
            case "kill-word": return "Emacs: M-d. Same forward word-kill intent.";
            case "backward-kill-word": return "Emacs: M-Backspace. Same backward word-kill intent.";
            case "isearch-forward": return "Emacs: C-s. Both start forward search when supported.";
            case "isearch-backward": return "Emacs: C-r. Both start reverse search when supported.";
            case "beginning-of-buffer": return "Emacs: M-<. Same buffer-start intent.";
            case "end-of-buffer": return "Emacs: M->. Same buffer-end intent.";
            case "unix-word-rubout": return "Emacs difference: C-w kills the active mark-to-point region. Readline C-w deletes backward to whitespace. Same key, different operation.";
            case "unix-line-discard": return "Emacs difference: C-u starts a numeric argument. Readline C-u discards text back to the start of the line. Same key, different operation.";
            default: return "Emacs comparison: no direct equivalent is documented for this Readline command.";
        }
    }

    public static String vimStatus() {
        return "Vim tutorial pages use this shared curriculum model, but Vim editing is not available yet. No Vim shortcut is executable in this milestone.";
    }
}
