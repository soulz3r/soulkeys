package org.pocketworkstation.pckeyboard;

import static org.pocketworkstation.pckeyboard.SoulKeysTestSupport.check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SoulKeysGuideProgressTest {
    private static final class MemoryStore implements SoulKeysGuideProgress.Store {
        private final Map<String, Boolean> values = new HashMap<String, Boolean>();

        @Override public boolean getBoolean(String key, boolean fallback) {
            Boolean value = values.get(key);
            return value == null ? fallback : value.booleanValue();
        }

        @Override public void putBoolean(String key, boolean value) {
            values.put(key, Boolean.valueOf(value));
        }

        @Override public void remove(String key) {
            values.remove(key);
        }

        @Override public void removePrefix(String prefix) {
            values.keySet().removeIf(key -> key.startsWith(prefix));
        }
    }

    private static void testProgressPersistenceAndIsolation() {
        MemoryStore store = new MemoryStore();
        List<String> commands = Arrays.asList("set-mark", "kill-region", "copy-region");
        check(SoulKeysGuideProgress.completedCount(store, true, commands) == 0,
                "new guide progress must start empty");
        SoulKeysGuideProgress.markCompleted(store, true, "set-mark");
        check(SoulKeysGuideProgress.isCompleted(store, true, "set-mark"),
                "completed Emacs lessons must persist in the preference store");
        check(!SoulKeysGuideProgress.isCompleted(store, false, "set-mark"),
                "Readline progress must not inherit Emacs completion");
        check(SoulKeysGuideProgress.completedCount(store, true, commands) == 1,
                "progress totals must count only completed lessons");
        check(SoulKeysGuideProgress.prerequisitesComplete(
                        store, true, Arrays.asList("set-mark")),
                "completed prerequisites must be recognized");
        check(!SoulKeysGuideProgress.prerequisitesComplete(
                        store, true, Arrays.asList("set-mark", "copy-region")),
                "an incomplete prerequisite must remain visible");
        SoulKeysGuideProgress.markIncomplete(store, true, "set-mark");
        check(!SoulKeysGuideProgress.isCompleted(store, true, "set-mark"),
                "a learner must be able to clear one lesson completion");
        SoulKeysGuideProgress.markCompleted(store, true, "set-mark");
        SoulKeysGuideProgress.markCompleted(store, true, "kill-region");
        store.putBoolean("soulkeys_guide_completed_v1_emacs_stale-custom-command", true);
        SoulKeysGuideProgress.markCompleted(store, false, "set-mark");
        SoulKeysGuideProgress.reset(store, true, commands);
        check(!store.getBoolean(
                        "soulkeys_guide_completed_v1_emacs_stale-custom-command", false)
                        && SoulKeysGuideProgress.completedCount(store, true, commands) == 0
                        && SoulKeysGuideProgress.isCompleted(store, false, "set-mark"),
                "reset must clear one mode only and preserve the other mode's progress");
        check(SoulKeysGuideProgress.key(true, "disabled") == null,
                "disabled placeholders must not become completion records");
    }

    private static void testSharedCurriculumModel() {
        ArrayList<SoulKeysGuideCurriculum.Lesson> emacsLessons =
                new ArrayList<SoulKeysGuideCurriculum.Lesson>();
        emacsLessons.add(SoulKeysGuideCurriculum.lesson("emacs",
                "Selection and regions", "set-mark", "C-Space",
                "Set the mark at the cursor.", "Set a mark before moving.",
                "Built-in binding", Arrays.asList("C-Space")));
        emacsLessons.add(SoulKeysGuideCurriculum.lesson("emacs",
                "Kill ring and deletion", "kill-region", "C-w",
                "Kill the active region.", "Mark, move, kill.",
                "Built-in binding", Arrays.asList("C-w")));
        SoulKeysGuideCurriculum.Guide emacs = SoulKeysGuideCurriculum.build(
                "emacs", emacsLessons,
                Arrays.asList("Selection and regions", "Kill ring and deletion"));
        SoulKeysGuideCurriculum.Lesson killRegion =
                emacs.lesson("Kill ring and deletion", "kill-region");
        check("emacs".equals(emacs.mode) && emacs.chapters.size() == 2,
                "the shared curriculum must group lessons into ordered chapters");
        check(killRegion != null
                        && killRegion.prerequisites.contains("set-mark")
                        && !killRegion.whenToUse.isEmpty()
                        && !killRegion.commonMistake.isEmpty()
                        && !killRegion.hostLimitations.isEmpty(),
                "lessons must expose prerequisites, beginner guidance and host limitations");
        check(killRegion.keySequence.equals(Arrays.asList("C-w"))
                        && killRegion.activeBindings.equals(Arrays.asList("C-w"))
                        && killRegion.demo.before.contains("quick brown")
                        && killRegion.practice.isCheckable(),
                "each lesson must own its key sequence, active bindings, demo and practice contract");
        check(killRegion.relatedMode.contains("C-w")
                        && killRegion.relatedMode.contains("different operations"),
                "Emacs lessons must explain the Readline C-w semantic difference");
        check(SoulKeysGuideCurriculum.readlineRelation("kill-region").contains("unix-word-rubout")
                        && SoulKeysGuideCurriculum.emacsRelation("unix-word-rubout")
                                .contains("Readline C-w"),
                "cross-mode comparisons must explain the C-w difference from both guide directions");

        ArrayList<SoulKeysGuideCurriculum.Lesson> readlineLessons =
                new ArrayList<SoulKeysGuideCurriculum.Lesson>();
        readlineLessons.add(SoulKeysGuideCurriculum.lesson("readline",
                "Deletion and kill ring", "unix-word-rubout", "C-w",
                "Delete backward to whitespace.", "one two▏ three",
                "Built-in Readline binding", Arrays.asList("C-w")));
        SoulKeysGuideCurriculum.Guide readline = SoulKeysGuideCurriculum.build(
                "readline", readlineLessons, Arrays.asList("Deletion and kill ring"));
        check("readline".equals(readline.mode)
                        && readline.lessons.get(0).relatedMode.contains("Emacs")
                        && readline.lessons.get(0).practice.isCheckable(),
                "Readline lessons must use the same model and provide an Emacs comparison");

        ArrayList<SoulKeysGuideCurriculum.Lesson> vimLessons =
                new ArrayList<SoulKeysGuideCurriculum.Lesson>();
        vimLessons.add(SoulKeysGuideCurriculum.lesson("vim", "Navigation", "vim-placeholder",
                "", "Vim is not implemented.", "No command is executable.",
                "Unavailable", new ArrayList<String>()));
        SoulKeysGuideCurriculum.Guide vim = SoulKeysGuideCurriculum.build(
                "vim", vimLessons, Arrays.asList("Navigation"));
        check("vim".equals(vim.mode)
                        && vim.lessons.get(0).relatedMode.equals(
                                SoulKeysGuideCurriculum.vimStatus())
                        && !vim.lessons.get(0).practice.isCheckable()
                        && vim.lessons.get(0).demo.detail.contains("not implemented"),
                "the shared curriculum must keep future Vim lessons explanatory, never executable");
        check(SoulKeysEmacsGuide.isComplete() && SoulKeysReadlineGuide.isComplete()
                        && SoulKeysGuidePreview.isComplete(),
                "every supported Emacs and Readline command must have documentation and a demo");
    }

    static void run() {
        testProgressPersistenceAndIsolation();
        testSharedCurriculumModel();
    }
}
