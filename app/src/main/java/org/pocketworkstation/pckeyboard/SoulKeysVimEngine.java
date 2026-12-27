package org.pocketworkstation.pckeyboard;

/** Pure-Java parser and modal state machine for the SoulKeys Vim profile. */
public final class SoulKeysVimEngine {
    public enum Mode { NORMAL, INSERT, VISUAL_CHARACTER, VISUAL_LINE, VISUAL_BLOCK, OPERATOR_PENDING, REPLACE }
    public enum Status { NOT_HANDLED, MODE_CHANGED, PENDING, COMMAND, CANCELLED, INVALID }

    private enum Awaiting { NONE, G_PREFIX, SECTION_PREFIX, FIND_TARGET, REPLACE_TARGET, REGISTER, MARK_SET, MARK_LINE, MARK_EXACT, TEXT_OBJECT, SEARCH_FORWARD, SEARCH_BACKWARD }

    public static final class Command {
        public final String name;
        public final int count;
        public final String operator;
        public final String motion;
        public final String textObject;
        public final String register;
        public final String target;
        public final Mode sourceMode;
        public final boolean explicitCount;

        private Command(String name, int count, String operator, String motion,
                String textObject, String register, String target, Mode sourceMode,
                boolean explicitCount) {
            this.name = name;
            this.count = count;
            this.operator = operator;
            this.motion = motion;
            this.textObject = textObject;
            this.register = register;
            this.target = target;
            this.sourceMode = sourceMode;
            this.explicitCount = explicitCount;
        }

        static Command action(String name, int count, String register, String target, Mode source) {
            return action(name, count, register, target, source, false);
        }

        static Command action(String name, int count, String register, String target,
                Mode source, boolean explicitCount) {
            return new Command(name, count, null, null, null, register, target, source, explicitCount);
        }

        static Command motion(String motion, int count, String register, Mode source) {
            return motion(motion, count, register, source, false);
        }

        static Command motion(String motion, int count, String register, Mode source,
                boolean explicitCount) {
            return new Command("motion", count, null, motion, null, register, null, source, explicitCount);
        }

        static Command operator(String operator, int count, String motion,
                String textObject, String register, Mode source) {
            return operator(operator, count, motion, textObject, register, source, false);
        }

        static Command operator(String operator, int count, String motion,
                String textObject, String register, Mode source, boolean explicitCount) {
            return new Command("operator", count, operator, motion, textObject,
                    register, null, source, explicitCount);
        }
    }

    public static final class Result {
        public final Status status;
        public final Mode mode;
        public final Command command;
        public final String pendingSequence;
        public final int pendingCount;
        public final long pendingGeneration;

        private Result(Status status, Mode mode, Command command, String pending,
                int count, long pendingGeneration) {
            this.status = status;
            this.mode = mode;
            this.command = command;
            this.pendingSequence = pending;
            this.pendingCount = count;
            this.pendingGeneration = pendingGeneration;
        }

        public boolean consumed() { return status != Status.NOT_HANDLED; }
    }

    private Mode mode = Mode.NORMAL;
    private Awaiting awaiting = Awaiting.NONE;
    private String prefix = "";
    private String pendingOperator;
    private int operatorCount = 1;
    private boolean operatorHasCount;
    private int count;
    private boolean hasCount;
    private String selectedRegister;
    private StringBuilder searchQuery;
    private long pendingSince;
    private long pendingGeneration;

    public synchronized Mode mode() { return mode; }

    public synchronized long pendingGeneration() { return pendingGeneration; }

    synchronized void enterVisualCharacterMode() {
        enterVisualMode(Mode.VISUAL_CHARACTER);
    }

    synchronized void enterVisualMode(Mode visualMode) {
        if (!visual(visualMode)) return;
        mode = visualMode;
        clearPending();
        selectedRegister = null;
        clearCount();
    }

    public synchronized String pendingSequence() {
        if (awaiting == Awaiting.SEARCH_FORWARD || awaiting == Awaiting.SEARCH_BACKWARD) {
            return (awaiting == Awaiting.SEARCH_FORWARD ? "/" : "?")
                    + (searchQuery == null ? "" : searchQuery.toString());
        }
        if (selectedRegister != null && awaiting == Awaiting.NONE && pendingOperator == null) {
            return String.valueOf((char) 34) + selectedRegister;
        }
        return pendingOperator == null ? prefix : pendingOperator + prefix;
    }

    public synchronized int pendingCount() {
        return pendingOperator == null ? effectiveCount()
                : safeMultiply(operatorCount, effectiveCount());
    }

    public synchronized boolean hasPending() {
        return awaiting != Awaiting.NONE || pendingOperator != null || selectedRegister != null || hasCount;
    }

    public synchronized Result dispatch(String key, long now) {
        if (key == null || key.isEmpty()) return result(Status.NOT_HANDLED, null);
        pendingGeneration++;
        String token = normalize(key);
        if (isEscape(token)) return escape();

        if (mode == Mode.INSERT || mode == Mode.REPLACE) {
            return result(Status.COMMAND, Command.action(
                    mode == Mode.INSERT ? "insert-input" : "replace-input",
                    1, null, token, mode));
        }

        if (awaiting == Awaiting.SEARCH_FORWARD || awaiting == Awaiting.SEARCH_BACKWARD) {
            return searchInput(token);
        }
        if (awaiting == Awaiting.REGISTER) return registerInput(token, now);
        if (awaiting == Awaiting.MARK_SET) return markInput(token, "set-mark");
        if (awaiting == Awaiting.MARK_LINE) return markInput(token, "jump-mark-line");
        if (awaiting == Awaiting.MARK_EXACT) return markInput(token, "jump-mark-exact");
        if (awaiting == Awaiting.FIND_TARGET) return findInput(token);
        if (awaiting == Awaiting.REPLACE_TARGET) return replaceInput(token);
        if (awaiting == Awaiting.G_PREFIX) return gInput(token, now);
        if (awaiting == Awaiting.SECTION_PREFIX) return sectionInput(token);
        if (awaiting == Awaiting.TEXT_OBJECT) return textObjectInput(token);

        if (token.length() == 1 && token.charAt(0) >= '0' && token.charAt(0) <= '9') {
            int digit = token.charAt(0) - '0';
            if (digit == 0 && !hasCount) {
                return mode == Mode.OPERATOR_PENDING
                        ? operatorInput(token, now) : motion("0");
            }
            appendCount(digit);
            return result(Status.PENDING, null);
        }

        if (token.equals(String.valueOf((char) 34))) {
            return begin(Awaiting.REGISTER, token, now);
        }
        if (mode == Mode.OPERATOR_PENDING) return operatorInput(token, now);
        if (visual(mode)) return visualInput(token, now);
        return normalInput(token, now);
    }

    private Result normalInput(String key, long now) {
        int n = effectiveCount();
        if ("g".equals(key)) return begin(Awaiting.G_PREFIX, "g", now);
        if ("[".equals(key) || "]".equals(key)) return begin(Awaiting.SECTION_PREFIX, key, now);
        if (oneOf(key, "f", "F", "t", "T")) return begin(Awaiting.FIND_TARGET, key, now);
        if ("r".equals(key)) return begin(Awaiting.REPLACE_TARGET, "r", now);
        if ("m".equals(key)) return begin(Awaiting.MARK_SET, "m", now);
        if ("'".equals(key)) return begin(Awaiting.MARK_LINE, "'", now);
        if (key.equals(String.valueOf((char) 96))) return begin(Awaiting.MARK_EXACT, key, now);
        if ("/".equals(key)) return beginSearch(false, now);
        if ("?".equals(key)) return beginSearch(true, now);

        if (SoulKeysVimKeymap.isOperator(key)) {
            pendingOperator = key;
            operatorCount = n;
            operatorHasCount = hasCount;
            clearCount();
            mode = Mode.OPERATOR_PENDING;
            prefix = "";
            pendingSince = now;
            return result(Status.MODE_CHANGED, null);
        }

        String action = actionFor(key);
        if (action != null) {
            if ("insert-before".equals(action) || "insert-after".equals(action)
                    || "insert-line-start".equals(action) || "insert-line-end".equals(action)
                    || "open-line-below".equals(action) || "open-line-above".equals(action)) {
                Mode source = mode;
                mode = Mode.INSERT;
                String register = selectedRegister;
                selectedRegister = null;
                clearCount();
                return result(Status.MODE_CHANGED, Command.action(action, n, register, null, source));
            }
            if ("replace-mode".equals(action)) {
                Mode source = mode;
                mode = Mode.REPLACE;
                String register = selectedRegister;
                selectedRegister = null;
                clearCount();
                return result(Status.MODE_CHANGED, Command.action(action, n, register, null, source));
            }
            String register = selectedRegister;
            selectedRegister = null;
            clearCount();
            if ("change-to-line-end".equals(action)
                    || "substitute-character".equals(action)
                    || "substitute-line".equals(action)) {
                Mode source = mode;
                mode = Mode.INSERT;
                return result(Status.MODE_CHANGED,
                        Command.action(action, n, register, null, source));
            }
            return result(Status.COMMAND, Command.action(action, n, register, null, mode));
        }

        if ("v".equals(key)) return enterVisual(Mode.VISUAL_CHARACTER);
        if ("V".equals(key)) return enterVisual(Mode.VISUAL_LINE);
        if ("Ctrl-v".equals(key)) return enterVisual(Mode.VISUAL_BLOCK);
        if (SoulKeysVimKeymap.isMotion(key)) return motion(key);
        return invalid();
    }

    private Result operatorInput(String key, long now) {
        if (("gu".equals(pendingOperator) && "u".equals(key))
                || ("gU".equals(pendingOperator) && "U".equals(key))
                || ("g~".equals(pendingOperator) && "~".equals(key))) {
            return completeOperator("line", null);
        }
        if (SoulKeysVimKeymap.isOperator(key)) {
            if (!pendingOperator.equals(key)) return invalid();
            return completeOperator("line", null);
        }
        if ("i".equals(key) || "a".equals(key)) return begin(Awaiting.TEXT_OBJECT, key, now);
        if ("g".equals(key)) return begin(Awaiting.G_PREFIX, "g", now);
        if ("[".equals(key) || "]".equals(key)) return begin(Awaiting.SECTION_PREFIX, key, now);
        if (oneOf(key, "f", "F", "t", "T")) return begin(Awaiting.FIND_TARGET, key, now);
        if (SoulKeysVimKeymap.isMotion(key)) return completeOperator(key, null);
        return invalid();
    }

    private Result visualInput(String key, long now) {
        int n = effectiveCount();
        if ("v".equals(key)) {
            mode = mode == Mode.VISUAL_CHARACTER ? Mode.NORMAL : Mode.VISUAL_CHARACTER;
            clearCount();
            return result(Status.MODE_CHANGED, null);
        }
        if ("V".equals(key)) {
            mode = mode == Mode.VISUAL_LINE ? Mode.NORMAL : Mode.VISUAL_LINE;
            clearCount();
            return result(Status.MODE_CHANGED, null);
        }
        if ("Ctrl-v".equals(key)) {
            mode = mode == Mode.VISUAL_BLOCK ? Mode.NORMAL : Mode.VISUAL_BLOCK;
            clearCount();
            return result(Status.MODE_CHANGED, null);
        }
        if ("o".equals(key)) return action("visual-swap", n, null);
        if ("g".equals(key)) return begin(Awaiting.G_PREFIX, "g", now);
        if ("[".equals(key) || "]".equals(key)) return begin(Awaiting.SECTION_PREFIX, key, now);
        if (oneOf(key, "f", "F", "t", "T")) return begin(Awaiting.FIND_TARGET, key, now);
        if ("i".equals(key) || "a".equals(key)) return begin(Awaiting.TEXT_OBJECT, key, now);
        if ("p".equals(key) || "P".equals(key)) {
            Mode source = mode;
            mode = Mode.NORMAL;
            clearCount();
            return result(Status.COMMAND, Command.action("visual-put", n,
                    selectedRegister, key, source));
        }
        if ("x".equals(key) || "X".equals(key)) {
            Mode source = mode;
            String register = selectedRegister;
            boolean explicit = hasCount;
            selectedRegister = null;
            mode = Mode.NORMAL;
            clearCount();
            return result(Status.COMMAND, Command.operator(
                    "d", n, "visual-selection", null, register, source, explicit));
        }
        if ("~".equals(key)) {
            Mode source = mode;
            String register = selectedRegister;
            boolean explicit = hasCount;
            selectedRegister = null;
            mode = Mode.NORMAL;
            clearCount();
            return result(Status.COMMAND, Command.operator(
                    "g~", n, "visual-selection", null, register, source, explicit));
        }
        if ("u".equals(key) || "U".equals(key)) {
            Mode source = mode;
            String register = selectedRegister;
            boolean explicit = hasCount;
            selectedRegister = null;
            mode = Mode.NORMAL;
            clearCount();
            return result(Status.COMMAND, Command.operator(
                    "g" + key, n, "visual-selection", null, register, source, explicit));
        }
        if ("I".equals(key) || "A".equals(key)) {
            if (mode != Mode.VISUAL_BLOCK) return invalid();
            Mode source = mode;
            mode = Mode.INSERT;
            clearCount();
            return result(Status.MODE_CHANGED, Command.action(
                    "A".equals(key) ? "block-insert-end" : "block-insert-start",
                    n, selectedRegister, null, source));
        }
        if (SoulKeysVimKeymap.isOperator(key)) {
            Mode source = mode;
            String register = selectedRegister;
            boolean explicit = hasCount;
            selectedRegister = null;
            mode = "c".equals(key) ? Mode.INSERT : Mode.NORMAL;
            clearCount();
            return result("c".equals(key) ? Status.MODE_CHANGED : Status.COMMAND,
                    Command.operator(key, n, "visual-selection", null, register, source, explicit));
        }
        if (SoulKeysVimKeymap.isMotion(key)) return motion(key);
        return invalid();
    }

    private Result gInput(String key, long now) {
        awaiting = Awaiting.NONE;
        prefix = "";
        if (pendingOperator != null) {
            if (oneOf(key, "g", "e", "E", "_", "0", "^", "m", "M", "$", "j", "k", "o", "n", "N")) {
                return completeOperator("g" + key, null);
            }
            return invalid();
        }
        if ("g".equals(key)) return motion("gg");
        if (oneOf(key, "e", "E", "j", "k", "_", "0", "^", "m", "M", "$", "o")) {
            return motion("g" + key);
        }
        if ("*".equals(key)) return action("search-word-forward-partial", effectiveCount(), null);
        if ("#".equals(key)) return action("search-word-backward-partial", effectiveCount(), null);
        if ("n".equals(key) || "N".equals(key)) {
            return action(visual(mode)
                    ? ("n".equals(key) ? "search-match-extend-forward" : "search-match-extend-backward")
                    : ("n".equals(key) ? "search-match-select-forward" : "search-match-select-backward"),
                    effectiveCount(), null);
        }
        if ("v".equals(key)) return action("restore-visual", effectiveCount(), null);
        if (oneOf(key, "u", "U", "~")) {
            if (visual(mode)) {
                int n = effectiveCount();
                boolean explicit = hasCount;
                Mode source = mode;
                String register = selectedRegister;
                selectedRegister = null;
                mode = Mode.NORMAL;
                clearCount();
                return result(Status.COMMAND, Command.operator(
                        "g" + key, n, "visual-selection", null, register, source, explicit));
            }
            pendingOperator = "g" + key;
            operatorCount = effectiveCount();
            operatorHasCount = hasCount;
            clearCount();
            pendingSince = now;
            mode = Mode.OPERATOR_PENDING;
            return result(Status.MODE_CHANGED, null);
        }
        return invalid();
    }

    private Result sectionInput(String key) {
        String sequence = prefix + key;
        if (!oneOf(sequence, "[[", "]]", "][", "[]",
                "[(", "[{", "])", "]}", "[m", "[M", "]m", "]M")) return invalid();
        if (pendingOperator != null) return completeOperator(sequence, null);
        awaiting = Awaiting.NONE;
        prefix = "";
        return motion(sequence);
    }

    private Result textObjectInput(String key) {
        String object = prefix + key;
        if (SoulKeysVimKeymap.backtickObject(false).equals(object)
                || SoulKeysVimKeymap.backtickObject(true).equals(object)
                || SoulKeysVimKeymap.isTextObject(object)) {
            int n = pendingOperator == null ? effectiveCount()
                    : safeMultiply(operatorCount, effectiveCount());
            boolean explicit = pendingOperator == null ? hasCount : operatorHasCount || hasCount;
            Mode source = mode;
            String register = selectedRegister;
            String operation = pendingOperator;
            selectedRegister = null;
            clearPending();
            clearCount();
            if (operation == null) {
                return result(Status.COMMAND,
                        Command.action("select-text-object", n, register, object, source, explicit));
            }
            mode = "c".equals(operation) ? Mode.INSERT : Mode.NORMAL;
            return result("c".equals(operation) ? Status.MODE_CHANGED : Status.COMMAND,
                    Command.operator(operation, n, null, object, register, source, explicit));
        }
        return invalid();
    }

    private Result findInput(String target) {
        if ("Space".equals(target)) target = " ";
        if (isNamedControl(target) || target.length() == 0) return invalid();
        String find = prefix + target;
        int n = pendingOperator == null ? effectiveCount()
                : safeMultiply(operatorCount, effectiveCount());
        boolean explicit = pendingOperator == null ? hasCount : operatorHasCount || hasCount;
        Mode source = mode;
        String register = selectedRegister;
        String operation = pendingOperator;
        selectedRegister = null;
        clearPending();
        clearCount();
        if (operation != null) {
            mode = "c".equals(operation) ? Mode.INSERT : Mode.NORMAL;
            return result("c".equals(operation) ? Status.MODE_CHANGED : Status.COMMAND,
                    Command.operator(operation, n, find, null, register, source, explicit));
        }
        return result(Status.COMMAND,
                Command.action("find-character", n, register, find, source, explicit));
    }

    private Result replaceInput(String target) {
        if ("Space".equals(target)) target = " ";
        if (isNamedControl(target) || target.length() == 0) return invalid();
        int n = effectiveCount();
        String register = selectedRegister;
        selectedRegister = null;
        clearPending();
        clearCount();
        return result(Status.COMMAND,
                Command.action("replace-character", n, register, target, mode));
    }

    private Result registerInput(String register, long now) {
        if (!SoulKeysVimKeymap.isRegister(register)) return invalid();
        selectedRegister = register;
        awaiting = Awaiting.NONE;
        prefix = "";
        pendingSince = now;
        return result(Status.PENDING, null);
    }

    private Result markInput(String target, String action) {
        if ("jump-mark-line".equals(action) && "'".equals(target)) {
            awaiting = Awaiting.NONE;
            prefix = "";
            return action("jump-previous-context-line", 1, null);
        }
        if ("jump-mark-exact".equals(action) && "`".equals(target)) {
            awaiting = Awaiting.NONE;
            prefix = "";
            return action("jump-previous-context-exact", 1, null);
        }
        if (target.length() != 1 || !asciiLetter(target.charAt(0))) return invalid();
        awaiting = Awaiting.NONE;
        prefix = "";
        return action(action, 1, target);
    }

    private Result searchInput(String key) {
        if ("Enter".equals(key)) {
            boolean backwards = awaiting == Awaiting.SEARCH_BACKWARD;
            String query = searchQuery == null ? "" : searchQuery.toString();
            String register = selectedRegister;
            selectedRegister = null;
            clearPending();
            clearCount();
            return result(Status.COMMAND, Command.action(
                    backwards ? "search-accept-backward" : "search-accept-forward",
                    1, register, query, mode));
        }
        if ("Backspace".equals(key)) {
            if (searchQuery != null && searchQuery.length() > 0) {
                int[] boundaries = SoulKeysVimMotion.graphemeBoundaries(searchQuery.toString());
                if (boundaries.length > 1) {
                    searchQuery.delete(boundaries[boundaries.length - 2],
                            boundaries[boundaries.length - 1]);
                }
            }
            return result(Status.PENDING, null);
        }
        if ("Space".equals(key)) key = " ";
        if (oneOf(key, "Enter", "Tab", "Delete", "Esc", "Ctrl-v")) {
            return result(Status.PENDING, null);
        }
        if (searchQuery != null
                && SoulKeysVimMotion.graphemeCount(searchQuery.toString()) < 256
                && SoulKeysVimMotion.graphemeCount(key) == 1) {
            searchQuery.append(key);
        }
        return result(Status.PENDING, null);
    }

    private Result beginSearch(boolean backwards, long now) {
        awaiting = backwards ? Awaiting.SEARCH_BACKWARD : Awaiting.SEARCH_FORWARD;
        searchQuery = new StringBuilder();
        prefix = backwards ? "?" : "/";
        pendingSince = now;
        clearCount();
        return result(Status.PENDING, null);
    }

    private Result completeOperator(String motion, String textObject) {
        int n = safeMultiply(operatorCount, effectiveCount());
        boolean explicit = operatorHasCount || hasCount;
        Mode source = mode;
        String operation = pendingOperator;
        String register = selectedRegister;
        clearPending();
        selectedRegister = null;
        clearCount();
        mode = "c".equals(operation) ? Mode.INSERT : Mode.NORMAL;
        return result("c".equals(operation) ? Status.MODE_CHANGED : Status.COMMAND,
                Command.operator(operation, n, motion, textObject, register, source, explicit));
    }

    private Result motion(String value) {
        int n = effectiveCount();
        boolean explicit = hasCount;
        Mode source = mode;
        String register = selectedRegister;
        selectedRegister = null;
        clearCount();
        return result(Status.COMMAND, Command.motion(value, n, register, source, explicit));
    }

    private Result action(String name, int n, String target) {
        Mode source = mode;
        String register = selectedRegister;
        selectedRegister = null;
        clearCount();
        return result(Status.COMMAND, Command.action(name, n, register, target, source));
    }

    private Result enterVisual(Mode visualMode) {
        mode = visualMode;
        clearCount();
        return result(Status.MODE_CHANGED, null);
    }

    private Result begin(Awaiting state, String value, long now) {
        awaiting = state;
        prefix = value;
        pendingSince = now;
        return result(Status.PENDING, null);
    }

    private Result invalid() {
        clearPending();
        selectedRegister = null;
        clearCount();
        if (mode == Mode.OPERATOR_PENDING) mode = Mode.NORMAL;
        return result(Status.INVALID, null);
    }

    private Result escape() {
        clearPending();
        selectedRegister = null;
        clearCount();
        mode = Mode.NORMAL;
        // Escape always belongs to Vim, including when already in Normal mode.
        // It must never fall through to LatinIME's host-Escape or dismiss path.
        return result(Status.CANCELLED, null);
    }

    public synchronized boolean expire(long now, long timeoutMillis) {
        if (awaiting == Awaiting.NONE && pendingOperator == null && selectedRegister == null) return false;
        long timeout = Math.max(0L, timeoutMillis);
        if (now < pendingSince || now - pendingSince < timeout) return false;
        pendingGeneration++;
        clearPending();
        selectedRegister = null;
        clearCount();
        if (mode == Mode.OPERATOR_PENDING) mode = Mode.NORMAL;
        return true;
    }

    public synchronized void cancelToNormal() {
        pendingGeneration++;
        mode = Mode.NORMAL;
        clearPending();
        clearCount();
        selectedRegister = null;
    }

    public synchronized void reset() {
        cancelToNormal();
    }

    private void appendCount(int digit) {
        if (!hasCount) {
            count = digit;
            hasCount = true;
        } else {
            count = Math.min(SoulKeysVimKeymap.MAX_COUNT, count * 10 + digit);
        }
    }

    private int effectiveCount() {
        return hasCount ? Math.max(1, Math.min(SoulKeysVimKeymap.MAX_COUNT, count)) : 1;
    }

    private static int safeMultiply(int left, int right) {
        long value = (long) Math.max(1, left) * Math.max(1, right);
        return (int) Math.min(SoulKeysVimKeymap.MAX_COUNT, value);
    }

    private void clearCount() {
        count = 0;
        hasCount = false;
    }

    private void clearPending() {
        awaiting = Awaiting.NONE;
        prefix = "";
        pendingOperator = null;
        operatorCount = 1;
        operatorHasCount = false;
        searchQuery = null;
    }

    private Result result(Status status, Command command) {
        return new Result(status, mode, command, pendingSequence(), pendingCount(),
                pendingGeneration);
    }

    private static boolean visual(Mode mode) {
        return mode == Mode.VISUAL_CHARACTER || mode == Mode.VISUAL_LINE || mode == Mode.VISUAL_BLOCK;
    }

    private static boolean asciiLetter(char ch) {
        return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z');
    }

    private static boolean oneOf(String value, String... choices) {
        for (String choice : choices) if (choice.equals(value)) return true;
        return false;
    }

    private static boolean isEscape(String key) {
        return "Esc".equals(key) || "Escape".equals(key) || "Ctrl-[".equals(key);
    }

    private static boolean isNamedControl(String key) {
        return oneOf(key, "Enter", "Backspace", "Delete", "Tab", "Space", "Esc", "Ctrl-v");
    }

    private static String normalize(String key) {
        if (" ".equals(key)) return "Space";
        String value = key.trim();
        if ("Esc".equalsIgnoreCase(value) || "Escape".equalsIgnoreCase(value)) return "Esc";
        if ("Return".equalsIgnoreCase(value) || "Enter".equalsIgnoreCase(value)) return "Enter";
        if ("Backspace".equalsIgnoreCase(value)) return "Backspace";
        if ("Delete".equalsIgnoreCase(value)) return "Delete";
        if ("Ctrl-v".equalsIgnoreCase(value) || "C-v".equalsIgnoreCase(value)) return "Ctrl-v";
        if ("Ctrl-r".equalsIgnoreCase(value) || "C-r".equalsIgnoreCase(value)) return "Ctrl-r";
        if ("Ctrl-o".equalsIgnoreCase(value) || "C-o".equalsIgnoreCase(value)) return "Ctrl-o";
        if ("Ctrl-i".equalsIgnoreCase(value) || "C-i".equalsIgnoreCase(value)) return "Ctrl-i";
        if ("Ctrl-[".equalsIgnoreCase(value) || "C-[".equalsIgnoreCase(value)) return "Ctrl-[";
        if ("Space".equalsIgnoreCase(value) || " ".equals(key)) return " ";
        return value;
    }

    private static String actionFor(String key) {
        if ("i".equals(key)) return "insert-before";
        if ("a".equals(key)) return "insert-after";
        if ("I".equals(key)) return "insert-line-start";
        if ("A".equals(key)) return "insert-line-end";
        if ("o".equals(key)) return "open-line-below";
        if ("O".equals(key)) return "open-line-above";
        if ("R".equals(key)) return "replace-mode";
        if ("x".equals(key)) return "delete-character";
        if ("X".equals(key)) return "delete-previous-character";
        if ("D".equals(key)) return "delete-to-line-end";
        if ("C".equals(key)) return "change-to-line-end";
        if ("Y".equals(key)) return "yank-line";
        if ("s".equals(key)) return "substitute-character";
        if ("S".equals(key)) return "substitute-line";
        if ("J".equals(key)) return "join-lines";
        if ("~".equals(key)) return "toggle-case-character";
        if ("p".equals(key)) return "put-after";
        if ("P".equals(key)) return "put-before";
        if ("u".equals(key)) return "undo";
        if ("Ctrl-r".equals(key)) return "redo";
        if ("Ctrl-o".equals(key)) return "jump-older";
        if ("Ctrl-i".equals(key)) return "jump-newer";
        if (".".equals(key)) return "repeat-change";
        if ("n".equals(key)) return "search-next";
        if ("N".equals(key)) return "search-previous";
        if ("*".equals(key)) return "search-word-forward";
        if ("#".equals(key)) return "search-word-backward";
        if (";".equals(key)) return "find-repeat";
        if (",".equals(key)) return "find-repeat-opposite";
        return null;
    }
}
