package org.pocketworkstation.pckeyboard;

import org.pocketworkstation.pckeyboard.SoulKeysGuidePractice.CheckType;
import org.pocketworkstation.pckeyboard.SoulKeysGuidePractice.EditorState;
import org.pocketworkstation.pckeyboard.SoulKeysGuidePractice.Scenario;

/** Builds deterministic command-aware practice exercises for the editing guides. */
final class SoulKeysGuideScenarioCatalog {
    private SoulKeysGuideScenarioCatalog() { }

    static Scenario forCommand(
            String command, boolean emacs, String before, String after) {
        java.util.Map<String, String> bindings = emacs
                ? SoulKeysKeymap.defaultBindings()
                : SoulKeysReadlineKeymap.defaultBindings();
        String name = SoulKeysKeymap.normalizeCommand(command);
        String shortcut = "digit-argument".equals(name) ? "M-4"
                : shortcutFor(bindings, name, "");
        return forCommand(command, emacs, shortcut, before, after);
    }

    static Scenario forCommand(String command, boolean emacs,
            String shortcut, String before, String after) {
        String name = SoulKeysKeymap.normalizeCommand(command);
        if (name == null) name = "custom-command";
        if (shortcut == null || shortcut.trim().isEmpty()) shortcut = name;

        if ("set-mark".equals(name)) {
            String sample = "The MARKME91C fox";
            int point = 4;
            String expected = sample + "MARKME91C";
            return workflowScenario(name,
                    "Press " + shortcut + " to set the mark before “MARKME91C”, press M-f "
                            + "to move past the token, press M-w to copy the marked region, "
                            + "then C-e and C-y. The copied token should be appended at the end.",
                    sample, point, point, expected, expected.length(), expected.length(),
                    commandSequence(
                            new String[] {shortcut, "M-f", "M-w", "C-e", "C-y"},
                            new String[] {"set-mark", "forward-word", "copy-region",
                                    "end-of-line", "yank"}));
        }

        if ("copy-region".equals(name)) {
            String sample = "The COPYME71B fox";
            int start = 4;
            int end = 13;
            String expected = sample + "COPYME71B";
            return workflowScenario(name,
                    "The token is selected for you. Press " + shortcut
                            + " to copy it, C-e to move to the end of the line, then C-y "
                            + "to insert the copied text. The document should end with "
                            + "“COPYME71B”.",
                    sample, start, end, expected, expected.length(), expected.length(),
                    commandSequence(new String[] {shortcut, "C-e", "C-y"},
                            new String[] {"copy-region", "end-of-line", "yank"}));
        }

        if ("rotate-yank".equals(name)) {
            String sample = "amber cobalt jade";
            String expected = " amber jade";
            return workflowScenario(name,
                    "Build two kill-ring entries, then rotate the latest yank: press "
                            + "M-Backspace after “amber”, M-f, M-Backspace, C-y, then "
                            + shortcut + ". The final yanked word should change from "
                            + "“cobalt” to “amber”.",
                    sample, 5, 5, expected, 6, 6,
                    commandSequence(
                            new String[] {"M-Backspace", "M-f", "M-Backspace", "C-y", shortcut},
                            new String[] {"backward-kill-word", "forward-word",
                                    "backward-kill-word", "yank", "rotate-yank"}));
        }

        if ("universal-argument".equals(name)) {
            String sample = "four moves";
            return cursorScenario(name,
                    "Press " + shortcut + ", then C-f. The universal argument should make "
                            + "the cursor move forward four characters.",
                    sample, 0, 0, sample, 4, 4,
                    commandSequence(new String[] {shortcut, "C-f"},
                            new String[] {"universal-argument", "forward-char"}));
        }

        if ("digit-argument".equals(name)) {
            String sample = "four moves";
            return cursorScenario(name,
                    "Press " + shortcut + ", then C-f. The numeric argument should move "
                            + "the cursor forward four characters.",
                    sample, 0, 0, sample, 4, 4,
                    commandSequence(new String[] {shortcut, "C-f"},
                            new String[] {"digit-argument", "forward-char"}));
        }

        if ("negative-argument".equals(name)) {
            String sample = "abcde";
            return cursorScenario(name,
                    "Place the cursor after “c”. Press " + shortcut
                            + ", then C-f. The negative argument should move one character "
                            + "to the left.",
                    sample, 3, 3, sample, 2, 2,
                    commandSequence(new String[] {shortcut, "C-f"},
                            new String[] {"negative-argument", "forward-char"}));
        }

        if ("keyboard-quit".equals(name)) {
            return workflowScenario(name,
                    "Press C-x to start a prefix, press " + shortcut
                            + " to cancel it, then type X. The X should be inserted normally, "
                            + "proving the pending command was cancelled.",
                    "ready", 5, 5, "readyx", 6, 6,
                    "prefix:C-x", "keyboard-quit");
        }

        if ("goto-line".equals(name)) {
            StringBuilder sample = new StringBuilder();
            for (int line = 1; line <= 12; line++) {
                if (line > 1) sample.append('\n');
                sample.append("line ").append(line);
            }
            String value = sample.toString();
            int lineStart = value.lastIndexOf("line 12");
            return cursorScenario(name,
                    "Press " + shortcut + ", enter 12 in the line prompt, and confirm. "
                            + "The cursor should land at the beginning of line 12.",
                    value, 0, 0, value, lineStart, lineStart,
                    commandSequence(new String[] {shortcut}, new String[] {"goto-line"}));
        }

        if ("isearch-forward".equals(name) || "isearch-backward".equals(name)) {
            String sample = "The quick brown fox jumps.";
            int point = "isearch-forward".equals(name) ? 0 : sample.length();
            int expectedPoint = sample.indexOf("fox") + "fox".length();
            String direction = "isearch-forward".equals(name) ? "forward" : "reverse";
            return cursorScenario(name,
                    "Start " + direction + " search with " + shortcut
                            + ", type fox, then press Enter to accept the match. The text "
                            + "must stay unchanged and the cursor must finish just after “fox”.",
                    sample, point, point, sample, expectedPoint, expectedPoint,
                    commandSequence(new String[] {shortcut}, new String[] {name}));
        }

        String manualReason = manualReason(name);
        if (manualReason != null) {
            EditorState initial = SoulKeysGuidePractice.parse(before);
            EditorState expected = SoulKeysGuidePractice.parse(after);
            String instructions = "Follow the walkthrough and try the shortcut in an editor where "
                    + "this behavior is observable. This practice field will not award an automatic pass.";

            if ("scroll-up".equals(name) || "scroll-down".equals(name)) {
                StringBuilder document = new StringBuilder();
                for (int line = 1; line <= 24; line++) {
                    if (line > 1) document.append('\n');
                    document.append("Practice line ").append(line);
                }
                String value = document.toString();
                int point = "scroll-up".equals(name) ? 0 : value.length();
                initial = new EditorState(value, point, point);
                expected = initial;
                instructions = "This field contains 24 lines. Press the scrolling shortcut and "
                        + "watch the visible lines move. The document itself should remain unchanged.";
            } else if ("quoted-insert".equals(name)) {
                initial = new EditorState("hello", 5, 5);
                expected = new EditorState("hellox", 6, 6);
                instructions = "Press C-q, then type X. The character should be inserted literally. "
                        + "This simple printable-key example has the same visible result as ordinary "
                        + "typing, so it is deliberately not graded automatically.";
            } else if ("undo".equals(name) || "redo".equals(name)) {
                String sample = "Change this sample text";
                initial = new EditorState(sample, sample.length(), sample.length());
                expected = initial;
                instructions = "Try an edit in this field, then use the undo/redo shortcut. "
                        + "This field does not advertise host undo/redo support, so the guide will "
                        + "not claim success when the editor cannot provide it.";
            } else if ("describe-bindings".equals(name)) {
                String sample = "The quick brown fox";
                initial = new EditorState(sample, sample.length(), sample.length());
                expected = initial;
                instructions = "Use the shortcut to open the active binding reference. Check the "
                        + "displayed preset and any custom overrides there.";
            } else if ("disabled".equals(name)) {
                String sample = "This text should remain unchanged.";
                initial = new EditorState(sample, sample.length(), sample.length());
                expected = initial;
                instructions = "Try the disabled shortcut shown above. The expected behavior is "
                        + "that the editor remains unchanged. The guide cannot distinguish a "
                        + "consumed disabled binding from an event that never reached the keyboard.";
            }

            return new Scenario(name, instructions, manualReason,
                    CheckType.MANUAL, initial, expected, new String[0]);
        }

        EditorState initial = SoulKeysGuidePractice.parse(before);
        EditorState expected = SoulKeysGuidePractice.parse(after);
        String instruction = "Start from the cursor or selection shown in the field, then use "
                + "the SoulKeys shortcut. The check verifies the exact text and final cursor or "
                + "selection. Tapping or dragging the cursor does not count as running the command.";

        String[] requiredCommands = commandSequence(new String[] {shortcut},
                new String[] {name});
        if (!initial.text.equals(expected.text)) {
            return new Scenario(name, instruction, null, CheckType.TEXT_EDIT,
                    initial, expected, requiredCommands);
        }
        if (initial.hasSelection() || expected.hasSelection()) {
            if (initial.selectionStart != expected.selectionStart
                    || initial.selectionEnd != expected.selectionEnd) {
                return new Scenario(name, instruction, null, CheckType.SELECTION,
                        initial, expected, requiredCommands);
            }
        }
        if (initial.point() != expected.point()) {
            return new Scenario(name, instruction, null, CheckType.CURSOR_MOVE,
                    initial, expected, requiredCommands);
        }
        if (initial.selectionStart != expected.selectionStart
                || initial.selectionEnd != expected.selectionEnd) {
            return new Scenario(name, instruction, null, CheckType.SELECTION,
                    initial, expected, requiredCommands);
        }

        String reason = "This command changes keyboard or host-editor state that cannot be "
                + "proved by comparing this text field. The guide will not award a false pass. "
                + "Use the walkthrough and verify the described behavior in the active editor.";
        return new Scenario(name,
                "Follow the walkthrough and try the shortcut in an editor where this behavior "
                        + "is observable. This practice field will not award an automatic pass.",
                reason, CheckType.MANUAL, initial, expected, new String[0]);
    }

    private static String shortcutFor(java.util.Map<String, String> bindings,
            String command, String fallback) {
        String normalized = SoulKeysKeymap.normalizeCommand(command);
        if (normalized == null || bindings == null) return fallback;
        for (java.util.Map.Entry<String, String> entry : bindings.entrySet()) {
            if (normalized.equals(SoulKeysKeymap.normalizeCommand(entry.getValue()))) {
                String candidate = SoulKeysKeymap.normalizeShortcut(entry.getKey());
                if (candidate != null && !candidate.isEmpty()) return candidate;
            }
        }
        return fallback;
    }

    private static String[] commandSequence(String[] shortcuts, String[] commands) {
        java.util.ArrayList<String> sequence = new java.util.ArrayList<String>();
        int count = Math.min(shortcuts == null ? 0 : shortcuts.length,
                commands == null ? 0 : commands.length);
        for (int i = 0; i < count; i++) {
            String shortcut = shortcuts[i] == null ? "" : shortcuts[i].trim();
            if (!shortcut.isEmpty()) {
                String[] parts = shortcut.split("\\s+");
                StringBuilder prefix = new StringBuilder();
                for (int part = 0; part + 1 < parts.length; part++) {
                    if (prefix.length() > 0) prefix.append(' ');
                    prefix.append(parts[part]);
                    sequence.add("prefix:" + prefix.toString());
                }
            }
            sequence.add(commands[i]);
        }
        return sequence.toArray(new String[0]);
    }

    private static Scenario workflowScenario(String command, String instructions,
            String beforeText, int beforeStart, int beforeEnd,
            String afterText, int afterStart, int afterEnd, String... expectedCommands) {
        return new Scenario(command, instructions, null, CheckType.TEXT_EDIT,
                new EditorState(beforeText, beforeStart, beforeEnd),
                new EditorState(afterText, afterStart, afterEnd), expectedCommands);
    }

    private static Scenario cursorScenario(String command, String instructions,
            String beforeText, int beforeStart, int beforeEnd,
            String afterText, int afterStart, int afterEnd, String... expectedCommands) {
        return new Scenario(command, instructions, null, CheckType.CURSOR_MOVE,
                new EditorState(beforeText, beforeStart, beforeEnd),
                new EditorState(afterText, afterStart, afterEnd), expectedCommands);
    }

    private static String manualReason(String command) {
        if ("scroll-up".equals(command) || "scroll-down".equals(command)) {
            return "This command changes the editor viewport, not the document or cursor. "
                    + "The current practice field cannot reliably inspect the host editor's "
                    + "visible scroll region, so this exercise is guided rather than falsely checked.";
        }
        if ("undo".equals(command) || "redo".equals(command)) {
            return "Undo and redo depend on explicit support from the Android editor. This "
                    + "practice field does not advertise that capability, so a passing result "
                    + "cannot be guaranteed here.";
        }
        if ("describe-bindings".equals(command)) {
            return "This command opens the keyboard's binding reference. It has no text-editing "
                    + "result to compare in this practice field.";
        }
        if ("disabled".equals(command)) {
            return "This binding is intentionally disabled. Its correct behavior is to do "
                    + "nothing, which cannot be distinguished from a shortcut that never reached "
                    + "the keyboard.";
        }
        if ("quoted-insert".equals(command)) {
            return "Quoted insertion changes how the next key is interpreted. This sample does "
                    + "not contain a distinct quoted key result, so the guide will not pass it "
                    + "merely because ordinary typing inserted a character.";
        }
        return null;
    }
}
