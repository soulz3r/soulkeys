package org.pocketworkstation.pckeyboard;

/**
 * Deterministic practice scenarios and result validation for the editing guides.
 * This class has no Android dependencies so its rules can be covered by host-JVM tests.
 */
public final class SoulKeysGuidePractice {
    public enum CheckType {
        TEXT_EDIT,
        CURSOR_MOVE,
        SELECTION,
        MANUAL
    }

    public enum CheckStatus {
        PASSED,
        ACTION_NOT_RECEIVED,
        COMMAND_MISMATCH,
        TEXT_MISMATCH,
        CURSOR_MISMATCH,
        SELECTION_MISMATCH,
        NOT_AUTOMATICALLY_CHECKABLE
    }

    public static final class EditorState {
        public final String text;
        public final int selectionStart;
        public final int selectionEnd;

        public EditorState(String text, int selectionStart, int selectionEnd) {
            this.text = text == null ? "" : text;
            this.selectionStart = clamp(selectionStart, 0, this.text.length());
            this.selectionEnd = clamp(selectionEnd, 0, this.text.length());
        }

        public int point() {
            return selectionEnd;
        }

        public boolean hasSelection() {
            return selectionStart != selectionEnd;
        }
    }

    public static final class Scenario {
        public final String command;
        public final String instructions;
        public final String manualReason;
        public final CheckType checkType;
        public final EditorState before;
        public final EditorState after;
        public final String[] expectedCommands;

        private Scenario(String command, String instructions, String manualReason,
                CheckType checkType, EditorState before, EditorState after,
                String[] expectedCommands) {
            this.command = command;
            this.instructions = instructions;
            this.manualReason = manualReason;
            this.checkType = checkType;
            this.before = before;
            this.after = after;
            this.expectedCommands = expectedCommands == null
                    ? new String[0] : expectedCommands.clone();
        }

        public boolean isCheckable() {
            return checkType != CheckType.MANUAL;
        }
    }

    /** Records operations received by the practice field's InputConnection. */
    public static final class Trace {
        private int selectionOperations;
        private int textOperations;
        private int keyEvents;
        private int externalSelectionChanges;
        private final java.util.ArrayList<String> commands =
                new java.util.ArrayList<String>();

        public synchronized void recordCommand(String command) {
            if (command != null && !command.isEmpty()) commands.add(command);
        }

        public synchronized java.util.List<String> commands() {
            return java.util.Collections.unmodifiableList(
                    new java.util.ArrayList<String>(commands));
        }

        public synchronized void recordSelection() {
            selectionOperations++;
        }

        public synchronized void recordTextMutation() {
            textOperations++;
        }

        public synchronized void recordKeyEvent() {
            keyEvents++;
        }

        public synchronized void recordExternalSelectionChange() {
            externalSelectionChanges++;
        }

        public synchronized void reset() {
            selectionOperations = 0;
            textOperations = 0;
            keyEvents = 0;
            externalSelectionChanges = 0;
            commands.clear();
        }

        public synchronized boolean hasExternalSelectionChange() {
            return externalSelectionChanges > 0;
        }

        public synchronized boolean hasSelectionAction() {
            return selectionOperations > 0 || keyEvents > 0;
        }

        public synchronized boolean hasTextAction() {
            return textOperations > 0 || keyEvents > 0;
        }

        public synchronized boolean hasAnyAction() {
            return selectionOperations > 0 || textOperations > 0 || keyEvents > 0;
        }
    }

    public static final class CheckResult {
        public final CheckStatus status;
        public final String message;

        private CheckResult(CheckStatus status, String message) {
            this.status = status;
            this.message = message;
        }

        public boolean passed() {
            return status == CheckStatus.PASSED;
        }
    }

    private SoulKeysGuidePractice() {
    }

    public static Scenario forCommand(
            String command, boolean emacs, String before, String after) {
        java.util.Map<String, String> bindings = emacs
                ? SoulKeysKeymap.defaultBindings()
                : SoulKeysReadlineKeymap.defaultBindings();
        String name = SoulKeysKeymap.normalizeCommand(command);
        String shortcut = "digit-argument".equals(name) ? "M-4"
                : shortcutFor(bindings, name, "");
        return forCommand(command, emacs, shortcut, before, after);
    }

    public static Scenario forCommand(String command, boolean emacs,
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
            EditorState initial = parse(before);
            EditorState expected = parse(after);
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

        EditorState initial = parse(before);
        EditorState expected = parse(after);
        String instruction = "Start from the cursor or selection shown in the field, then use "
                + "the SoulKeys shortcut. The check verifies the exact text and final cursor or "
                + "selection. Tapping or dragging the cursor does not count as running the command.";

        String[] requiredCommands = commandSequence(new String[] {shortcut},
                new String[] {name});
        if (!initial.text.equals(expected.text)) {
            return new Scenario(name, instruction, null, CheckType.TEXT_EDIT,
                    initial, expected, requiredCommands);
        }
        if (initial.selectionStart != expected.selectionStart
                || initial.selectionEnd != expected.selectionEnd) {
            return new Scenario(name, instruction, null, CheckType.SELECTION,
                    initial, expected, requiredCommands);
        }
        if (initial.point() != expected.point()) {
            return new Scenario(name, instruction, null, CheckType.CURSOR_MOVE,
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

    public static CheckResult check(Scenario scenario, String actualText,
            int actualSelectionStart, int actualSelectionEnd, Trace trace) {
        if (scenario == null || !scenario.isCheckable()) {
            String message = scenario == null
                    ? "This lesson has no automatic practice check."
                    : scenario.manualReason;
            return new CheckResult(CheckStatus.NOT_AUTOMATICALLY_CHECKABLE, message);
        }

        if (trace != null && trace.hasExternalSelectionChange()) {
            return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                    "The cursor or selection was moved by touching the editor after the exercise "
                            + "started. Press Reset exercise to restore the required starting "
                            + "position, then run the shortcut without dragging the cursor.");
        }

        if (trace == null || trace.commands().isEmpty()) {
            return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                    "No SoulKeys command reached this practice field. Typing, pasting, or "
                            + "moving the cursor manually cannot complete the exercise. Reset "
                            + "and run the displayed shortcut with the SoulKeys keyboard.");
        }

        if (!java.util.Arrays.equals(scenario.expectedCommands,
                trace.commands().toArray(new String[0]))) {
            return new CheckResult(CheckStatus.COMMAND_MISMATCH,
                    "The editor did not receive the expected SoulKeys command sequence. "
                            + "Reset the exercise and follow the shortcut steps in order.");
        }

        if (!trace.hasAnyAction()) {
            return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                    "The expected command was received, but it produced no editor operation. "
                            + "Check the active profile and editor support, then reset and retry.");
        }

        String text = actualText == null ? "" : actualText;
        if (!scenario.after.text.equals(text)) {
            return new CheckResult(CheckStatus.TEXT_MISMATCH,
                    "The document text is not correct yet. Check every character, space and "
                            + "line break, then try the shortcut again.");
        }

        if (scenario.checkType == CheckType.TEXT_EDIT
                && !trace.hasTextAction()) {
            return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                    "The expected text was not produced by an editing action from SoulKeys. "
                            + "Reset the exercise and perform the shortcut.");
        }

        if (scenario.checkType == CheckType.CURSOR_MOVE) {
            if (!trace.hasSelectionAction()) {
                return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                        "No cursor movement command reached the editor. Tapping the target "
                                + "position is not a substitute for the shortcut.");
            }
            if (actualSelectionStart != scenario.after.selectionStart
                    || actualSelectionEnd != scenario.after.selectionEnd) {
                return new CheckResult(CheckStatus.CURSOR_MISMATCH,
                        "The text is correct, but the cursor is not at the required position. "
                                + "Compare it with the cursor shown in the expected result.");
            }
        } else if (scenario.checkType == CheckType.SELECTION) {
            if (!trace.hasSelectionAction()) {
                return new CheckResult(CheckStatus.ACTION_NOT_RECEIVED,
                        "No selection command reached the editor. Creating a selection by "
                                + "dragging the handles does not complete this exercise.");
            }
            if (actualSelectionStart != scenario.after.selectionStart
                    || actualSelectionEnd != scenario.after.selectionEnd) {
                return new CheckResult(CheckStatus.SELECTION_MISMATCH,
                        "The text is correct, but the selected range or active cursor end "
                                + "does not match the expected result.");
            }
        } else {
            if (actualSelectionStart != scenario.after.selectionStart
                    || actualSelectionEnd != scenario.after.selectionEnd) {
                return new CheckResult(CheckStatus.CURSOR_MISMATCH,
                        "The text changed, but the final cursor or selection is incorrect.");
            }
        }

        return new CheckResult(CheckStatus.PASSED,
                "Verified. SoulKeys sent an editor operation, and the document plus final "
                        + "cursor/selection match the expected result.");
    }

    private static Scenario scenario(String command, String instructions,
            String beforeText, int beforeStart, int beforeEnd,
            String afterText, int afterStart, int afterEnd) {
        return workflowScenario(command, instructions, beforeText, beforeStart, beforeEnd,
                afterText, afterStart, afterEnd, command);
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
            String afterText, int afterStart, int afterEnd) {
        return new Scenario(command, instructions, null, CheckType.CURSOR_MOVE,
                new EditorState(beforeText, beforeStart, beforeEnd),
                new EditorState(afterText, afterStart, afterEnd),
                new String[] {command});
    }

    public static String describeState(EditorState state) {
        if (state == null) return "";
        String value = state.text;
        int start = state.selectionStart;
        int end = state.selectionEnd;
        if (start == end) {
            return value.substring(0, end) + "▏" + value.substring(end);
        }
        if (start < end) {
            return value.substring(0, start) + "["
                    + value.substring(start, end) + "]▏" + value.substring(end);
        }
        return value.substring(0, end) + "▏["
                + value.substring(end, start) + "]" + value.substring(start);
    }

    private static EditorState parse(String marked) {
        String source = marked == null ? "" : marked;
        StringBuilder document = new StringBuilder();
        int regionStart = -1;
        int regionEnd = -1;
        int point = -1;
        boolean hasDocumentLine = false;

        String[] lines = source.split("\\n", -1);
        for (String line : lines) {
            if (isMetadataLine(line)) continue;
            if (hasDocumentLine) document.append('\n');
            hasDocumentLine = true;
            for (int i = 0; i < line.length(); i++) {
                char value = line.charAt(i);
                if (value == '[') {
                    regionStart = document.length();
                } else if (value == ']') {
                    regionEnd = document.length();
                } else if (value == '▏') {
                    point = document.length();
                } else {
                    document.append(value);
                }
            }
        }

        if (regionStart >= 0 && regionEnd >= regionStart) {
            if (point >= 0 && point <= regionStart) {
                return new EditorState(document.toString(), regionEnd, regionStart);
            }
            if (point >= 0 && point > regionEnd) {
                return new EditorState(document.toString(), regionStart, regionEnd);
            }
            return new EditorState(document.toString(), regionStart, regionEnd);
        }
        int cursor = point >= 0 ? point : document.length();
        return new EditorState(document.toString(), cursor, cursor);
    }

    private static boolean isMetadataLine(String line) {
        String value = line.trim();
        return value.equals("VIEWPORT")
                || value.startsWith("KILL RING:")
                || value.startsWith("LAST YANK:")
                || value.startsWith("NEXT ENTRY:")
                || value.startsWith("MARK:")
                || value.startsWith("QUERY:")
                || value.startsWith("MATCH:")
                || value.startsWith("PROMPT:")
                || value.startsWith("DOCUMENT:")
                || value.startsWith("ARGUMENT:")
                || value.startsWith("PENDING:")
                || value.startsWith("RESULT:")
                || value.startsWith("CURRENT STATE:")
                || value.startsWith("BINDING STATE:")
                || value.startsWith("TEXT:")
                || value.equals("REDO AVAILABLE")
                || value.equals("LAST EDIT UNDONE");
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
