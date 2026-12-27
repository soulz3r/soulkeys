package org.pocketworkstation.pckeyboard;

import android.app.AlertDialog;
import android.widget.Button;
import android.widget.LinearLayout;

import java.util.ArrayList;

/** Preference-backed completion state and progress UI for Readline and Emacs guides. */
final class SoulKeysGuideProgressUi {
    private final SoulKeysSettingsActivity host;
    private final SoulKeysGuideProgress.Store store;

    SoulKeysGuideProgressUi(SoulKeysSettingsActivity host) {
        this.host = host;
        this.store = new SoulKeysGuideProgress.Store() {
            @Override public boolean getBoolean(String key, boolean fallback) {
                return host.prefs.getBoolean(key, fallback);
            }
            @Override public void putBoolean(String key, boolean value) {
                host.prefs.edit().putBoolean(key, value).apply();
            }
            @Override public void remove(String key) {
                host.prefs.edit().remove(key).apply();
            }
            @Override public void removePrefix(String prefix) {
                android.content.SharedPreferences.Editor editor = host.prefs.edit();
                for (String key : host.prefs.getAll().keySet()) {
                    if (key.startsWith(prefix)) editor.remove(key);
                }
                editor.apply();
            }
        };
    }

    boolean isLessonCompleted(boolean emacs, String command) {
        return SoulKeysGuideProgress.isCompleted(store, emacs, command);
    }

    void markLessonCompleted(boolean emacs, String command) {
        SoulKeysGuideProgress.markCompleted(store, emacs, command);
    }

    void clearLessonCompletion(boolean emacs, String command) {
        SoulKeysGuideProgress.markIncomplete(store, emacs, command);
    }

    private ArrayList<String> commandIds(SoulKeysGuideCurriculum.Guide guide) {
        ArrayList<String> commands = new ArrayList<String>();
        if (guide != null) {
            for (SoulKeysGuideCurriculum.Lesson lesson : guide.lessons) {
                commands.add(lesson.command);
            }
        }
        return commands;
    }

    void addGuideProgress(LinearLayout root, boolean emacs,
            SoulKeysGuideCurriculum.Guide guide) {
        ArrayList<String> commands = commandIds(guide);
        int completed = SoulKeysGuideProgress.completedCount(store, emacs, commands);
        int total = commands.size();
        LinearLayout progress = host.section(root, "LEARNING PROGRESS",
                completed + " of " + total + " lessons completed. Progress is saved on this device.");
        progress.addView(host.text(total == 0 ? "No lessons are currently available."
                : (completed == total ? "All available lessons completed."
                        : "Checkable lessons are completed when practice passes. For guided-only lessons, mark them reviewed after trying the workflow."),
                12, host.mutedColor()));
        Button reset = host.action("Reset " + (emacs ? "Emacs" : "Readline") + " progress",
                false, view -> new AlertDialog.Builder(host)
                        .setTitle("Reset learning progress?")
                        .setMessage("This clears completion markers for this guide only. It does not change keybindings or editor settings.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Reset", (dialog, which) -> {
                            SoulKeysGuideProgress.reset(store, emacs, commands);
                            host.renderPage(emacs ? SoulKeysSettingsActivity.PAGE_EMACS
                                    : SoulKeysSettingsActivity.PAGE_READLINE);
                        }).show());
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dp(42));
        resetParams.topMargin = host.dp(7);
        progress.addView(reset, resetParams);
    }
}
