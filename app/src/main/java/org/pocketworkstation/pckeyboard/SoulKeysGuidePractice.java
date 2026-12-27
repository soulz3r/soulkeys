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

        Scenario(String command, String instructions, String manualReason,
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

        /** Stable bounded snapshot so a lesson can survive Settings page eviction. */
        public synchronized String snapshot() {
            StringBuilder value = new StringBuilder();
            value.append(selectionOperations).append(',')
                    .append(textOperations).append(',')
                    .append(keyEvents).append(',')
                    .append(externalSelectionChanges).append('|');
            int count = Math.min(commands.size(), 256);
            for (int i = 0; i < count; i++) {
                if (i > 0) value.append(';');
                String command = commands.get(i);
                if (command != null) value.append(command.replace(";", ""));
            }
            return value.toString();
        }

        /** Restore only validated counters and known-size command tokens. */
        public synchronized void restore(String snapshot) {
            reset();
            if (snapshot == null || snapshot.length() > 16384) return;
            int separator = snapshot.indexOf('|');
            if (separator < 0) return;
            String[] counters = snapshot.substring(0, separator).split(",", -1);
            if (counters.length != 4) return;
            try {
                int selections = boundedCounter(counters[0]);
                int text = boundedCounter(counters[1]);
                int keys = boundedCounter(counters[2]);
                int external = boundedCounter(counters[3]);
                selectionOperations = selections;
                textOperations = text;
                keyEvents = keys;
                externalSelectionChanges = external;
                String encodedCommands = snapshot.substring(separator + 1);
                if (!encodedCommands.isEmpty()) {
                    String[] values = encodedCommands.split(";", -1);
                    for (int i = 0; i < values.length && i < 256; i++) {
                        String command = values[i];
                        if (!command.isEmpty() && command.length() <= 128
                                && command.matches("[A-Za-z0-9:_-]+")) {
                            commands.add(command);
                        }
                    }
                }
            } catch (NumberFormatException ignored) {
                reset();
            }
        }

        private static int boundedCounter(String value) {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 4096) throw new NumberFormatException("counter");
            return parsed;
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

    public static Scenario forCommand(
            String command, boolean emacs, String before, String after) {
        return SoulKeysGuideScenarioCatalog.forCommand(command, emacs, before, after);
    }

    public static Scenario forCommand(String command, boolean emacs,
            String shortcut, String before, String after) {
        return SoulKeysGuideScenarioCatalog.forCommand(
                command, emacs, shortcut, before, after);
    }

    private SoulKeysGuidePractice() {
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

    static EditorState parse(String marked) {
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




    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
