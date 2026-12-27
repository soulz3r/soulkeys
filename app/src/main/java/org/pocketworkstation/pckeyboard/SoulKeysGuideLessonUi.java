package org.pocketworkstation.pckeyboard;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Renders curriculum metadata and direct binding actions for one guide lesson. */
final class SoulKeysGuideLessonUi {
    private SoulKeysGuideLessonUi() { }

    private static void addNote(SoulKeysSettingsActivity host,
            LinearLayout parent, String heading, String body) {
        if (body == null || body.trim().isEmpty()) return;
        TextView note = host.text(heading + "\n" + body, 11, host.mutedColor());
        note.setLineSpacing(host.dp(2), 1.0f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = host.dp(7);
        parent.addView(note, params);
    }

    static void addMetadata(SoulKeysSettingsActivity host, SoulKeysGuidePages pages,
            LinearLayout parent, SoulKeysGuideCurriculum.Lesson lesson, boolean emacs) {
        if (lesson == null) return;
        addNote(host, parent, "WHEN TO USE IT", lesson.whenToUse);
        addNote(host, parent, "COMMON MISTAKE", lesson.commonMistake);
        addNote(host, parent, "ANDROID EDITOR LIMITS", lesson.hostLimitations);
        addNote(host, parent, "BINDING STATUS", lesson.bindingStatus
                + (lesson.activeBindings.isEmpty() ? ""
                        : "\nActive shortcuts: " + lesson.activeShortcutSummary()));
        StringBuilder prerequisites = new StringBuilder();
        if (lesson.prerequisites.isEmpty()) {
            prerequisites.append("No earlier lesson is required.");
        } else {
            prerequisites.append("Recommended earlier lessons:");
            for (String prerequisite : lesson.prerequisites) {
                prerequisites.append("\n")
                        .append(pages.isLessonCompleted(emacs, prerequisite) ? "✓ " : "○ ")
                        .append(prerequisite.replace('-', ' '));
            }
        }
        addNote(host, parent, "PREREQUISITES", prerequisites.toString());
    }

    static void addConfigurationActions(SoulKeysSettingsActivity host,
            LinearLayout parent, String command, String shortcut, boolean emacs,
            String bindingStatus) {
        if (!emacs) return;
        Button configure = host.action("Configure this command's shortcut", false,
                view -> host.settingsKeybindingActions.promptForCommand(command, shortcut));
        LinearLayout.LayoutParams configureParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        configureParams.topMargin = host.dp(7);
        parent.addView(configure, configureParams);

        Button disable = host.action("Disable " + shortcut, false,
                view -> host.settingsKeybindingActions.disable(shortcut));
        LinearLayout.LayoutParams disableParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
        disableParams.topMargin = host.dp(5);
        parent.addView(disable, disableParams);

        boolean hasOverrides = bindingStatus != null
                && !"Built-in binding".equals(bindingStatus)
                && !"Built-in Readline binding".equals(bindingStatus);
        if (hasOverrides) {
            boolean hasBuiltInCommand = SoulKeysKeymap.defaultBindings().containsValue(command);
            Button restore = host.action(hasBuiltInCommand
                            ? "Restore all built-in shortcuts"
                            : "Remove all custom shortcuts", false,
                    view -> host.settingsKeybindingActions.restoreCommand(command));
            LinearLayout.LayoutParams restoreParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, host.dp(40));
            restoreParams.topMargin = host.dp(5);
            parent.addView(restore, restoreParams);
        }
    }
}
