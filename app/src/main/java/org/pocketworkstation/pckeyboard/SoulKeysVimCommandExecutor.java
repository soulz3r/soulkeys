package org.pocketworkstation.pckeyboard;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Executes the SoulKeys Vim grammar against its own editor contract.
 * It is intentionally independent of every Emacs and Readline executor.
 */
public final class SoulKeysVimCommandExecutor {
    public static final int UNDO_LIMIT = 64;
    public static final int UNDO_TEXT_LIMIT = 1048576;
    public static final int MAX_EDIT_COUNT = 10000;
    private static final String INDENT = "    ";

    public static final class Dispatch {
        public final SoulKeysVimEngine.Status status;
        public final SoulKeysVimEngine.Mode mode;
        public final SoulKeysCommandResult result;
        public final String pendingSequence;
        public final int pendingCount;

        private Dispatch(SoulKeysVimEngine.Result parsed, SoulKeysCommandResult result) {
            this.status = parsed.status;
            this.mode = parsed.mode;
            this.result = result;
            this.pendingSequence = parsed.pendingSequence;
            this.pendingCount = parsed.pendingCount;
        }
    }

    private static final class HistoryEntry {
        final String before;
        final String after;
        final int beforeStart;
        final int beforeEnd;
        final int afterStart;
        final int afterEnd;
        final String identity;
        final long beforeRevision;
        final long afterRevision;

        HistoryEntry(SoulKeysVimEditor.Snapshot before, SoulKeysVimEditor.Snapshot after) {
            this.before = before.text;
            this.after = after.text;
            this.beforeStart = before.selectionStart;
            this.beforeEnd = before.selectionEnd;
            this.afterStart = after.selectionStart;
            this.afterEnd = after.selectionEnd;
            this.identity = before.identity;
            this.beforeRevision = before.revision;
            this.afterRevision = after.revision;
        }

        int memoryCost() {
            return (before.length() + after.length()) * 2;
        }
    }

    private final SoulKeysVimEngine engine = new SoulKeysVimEngine();
    private final SoulKeysVimRegisters registers = new SoulKeysVimRegisters();
    private final SoulKeysVimMarks marks = new SoulKeysVimMarks();
    private final SoulKeysVimSearch search = new SoulKeysVimSearch();
    private final ArrayDeque<HistoryEntry> undo = new ArrayDeque<HistoryEntry>();
    private final ArrayDeque<HistoryEntry> redo = new ArrayDeque<HistoryEntry>();
    private int undoBytes;
    private int redoBytes;
    private int visualAnchor = -1;
    private int visualActive = -1;
    private int previousVisualAnchor = -1;
    private int previousVisualActive = -1;
    private SoulKeysVimEngine.Mode previousVisualMode =
            SoulKeysVimEngine.Mode.VISUAL_CHARACTER;
    private int goalColumn = -1;
    private int verticalMotionCursor = -1;
    private String verticalMotionText;
    private String verticalMotionIdentity;
    private float viewportGoalX = Float.NaN;
    private int viewportMotionCursor = -1;
    private String viewportMotionText;
    private String viewportMotionIdentity;
    private String lastFind;
    private SoulKeysVimEditor.Snapshot insertBefore;
    private ChangeRecipe insertRecipe;
    private boolean insertMarksAdjusted;
    private boolean insertTransaction;
    private String insertIdentity = "";
    private ArrayList<Integer> blockInsertPositions;
    private int insertBlockFirstLine = -1;
    private int insertBlockLastLine = -1;
    private ChangeRecipe lastChange;

    private static final class ChangeRecipe {
        final String operator;
        final String motion;
        final String textObject;
        final String action;
        final int count;
        final String insertedText;
        final String deletedText;
        final int startGraphemeDelta;
        final int baseStart;
        final int baseEnd;

        ChangeRecipe(String operator, String motion, String textObject,
                String action, int count, String insertedText) {
            this(operator, motion, textObject, action, count, insertedText,
                    "", 0, -1, -1);
        }

        ChangeRecipe(String operator, String motion, String textObject,
                String action, int count, String insertedText,
                String deletedText, int startGraphemeDelta) {
            this(operator, motion, textObject, action, count, insertedText,
                    deletedText, startGraphemeDelta, -1, -1);
        }

        ChangeRecipe(String operator, String motion, String textObject,
                String action, int count, String insertedText,
                String deletedText, int startGraphemeDelta, int baseStart, int baseEnd) {
            this.operator = operator;
            this.motion = motion;
            this.textObject = textObject;
            this.action = action;
            this.count = count;
            this.insertedText = insertedText == null ? "" : insertedText;
            this.deletedText = deletedText == null ? "" : deletedText;
            this.startGraphemeDelta = startGraphemeDelta;
            this.baseStart = baseStart;
            this.baseEnd = baseEnd;
        }
    }

    private static final class TextChange {
        final int start;
        final String deleted;
        final String inserted;

        TextChange(int start, String deleted, String inserted) {
            this.start = start;
            this.deleted = deleted;
            this.inserted = inserted;
        }
    }

    public SoulKeysVimEngine engine() {
        return engine;
    }

    public SoulKeysVimRegisters registers() {
        return registers;
    }

    public SoulKeysVimMarks marks() {
        return marks;
    }

    public SoulKeysVimSearch search() {
        return search;
    }

    public synchronized boolean isBlockInsertActive() {
        return blockInsertPositions != null && !blockInsertPositions.isEmpty();
    }

    public synchronized Dispatch dispatch(String normalizedKey,
            long now, SoulKeysVimEditor editor) {
        if (editor == null) {
            SoulKeysVimEngine.Result parsed = engine.dispatch(normalizedKey, now);
            return new Dispatch(parsed, SoulKeysCommandResult.UNSUPPORTED);
        }
        SoulKeysVimEngine.Mode beforeMode = engine.mode();
        // Ordinary Insert keystrokes are streamed directly to InputConnection.
        // Re-reading an entire extracted document for every typed character is
        // both unnecessary and prohibitively expensive in large editor buffers.
        SoulKeysVimEditor.Snapshot before =
                beforeMode == SoulKeysVimEngine.Mode.INSERT && blockInsertPositions == null
                        ? null : safeSnapshot(editor);
        SoulKeysVimEngine.Result parsed = engine.dispatch(normalizedKey, now);
        SoulKeysCommandResult result = SoulKeysCommandResult.NOT_HANDLED;

        if (beforeMode == SoulKeysVimEngine.Mode.INSERT
                || beforeMode == SoulKeysVimEngine.Mode.REPLACE) {
            if (parsed.status == SoulKeysVimEngine.Status.CANCELLED) {
                finishInsertTransaction(editor);
                collapseNormalCursor(editor);
                result = SoulKeysCommandResult.EXECUTED;
            } else if (parsed.command != null) {
                result = insertInput(parsed.command, editor, beforeMode);
            }
            return new Dispatch(parsed, result);
        }

        if (parsed.status == SoulKeysVimEngine.Status.CANCELLED) {
            if (isVisual(beforeMode) && before != null) {
                int cursor = visualActive >= 0 ? visualActive : before.point();
                editor.setSelection(cursor, cursor);
                visualAnchor = -1;
                visualActive = -1;
            } else if (beforeMode == SoulKeysVimEngine.Mode.OPERATOR_PENDING) {
                result = SoulKeysCommandResult.CANCELLED;
            }
            return new Dispatch(parsed, result == SoulKeysCommandResult.NOT_HANDLED
                    ? SoulKeysCommandResult.CANCELLED : result);
        }

        if (parsed.status == SoulKeysVimEngine.Status.INVALID) {
            return new Dispatch(parsed, SoulKeysCommandResult.NO_OP);
        }

        if (parsed.status == SoulKeysVimEngine.Status.MODE_CHANGED
                && isVisual(beforeMode) && !isVisual(parsed.mode)) {
            int cursor = visualActive >= 0 ? visualActive
                    : before == null ? -1 : before.point();
            clearVisualState();
            resetPreferredColumn();
            if (before == null) return new Dispatch(parsed, SoulKeysCommandResult.UNSUPPORTED);
            return new Dispatch(parsed, editor.setSelection(cursor, cursor)
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED);
        }

        if (parsed.status == SoulKeysVimEngine.Status.MODE_CHANGED
                && isVisual(parsed.mode)) {
            if (before == null) return new Dispatch(parsed, SoulKeysCommandResult.UNSUPPORTED);
            if (!isVisual(beforeMode)) {
                visualAnchor = before.point();
                visualActive = before.point();
            } else if (visualAnchor < 0 || visualActive < 0) {
                visualAnchor = before.anchor();
                visualActive = before.point();
            }
            boolean selected = setVisualSelection(editor, before.text,
                    parsed.mode, visualAnchor, visualActive);
            if (selected) {
                previousVisualAnchor = visualAnchor;
                previousVisualActive = visualActive;
                previousVisualMode = parsed.mode;
            }
            return new Dispatch(parsed, selected
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED);
        }

        if (parsed.command != null) {
            result = execute(parsed.command, editor, before);
        } else if (parsed.status == SoulKeysVimEngine.Status.MODE_CHANGED) {
            result = SoulKeysCommandResult.EXECUTED;
        } else if (parsed.status == SoulKeysVimEngine.Status.PENDING) {
            result = SoulKeysCommandResult.PENDING;
        }

        return new Dispatch(parsed, result);
    }

    private SoulKeysCommandResult execute(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if ("insert-input".equals(command.name) || "replace-input".equals(command.name)) {
            return insertInput(command, editor, command.sourceMode);
        }
        if (isInsertAction(command.name)) {
            return enterInsert(command, editor, before);
        }
        if ("block-insert-start".equals(command.name)
                || "block-insert-end".equals(command.name)) {
            return startBlockInsert(editor, before,
                    "block-insert-end".equals(command.name));
        }
        if ("replace-mode".equals(command.name)) {
            if (before != null) {
                insertRecipe = new ChangeRecipe(null, null, null,
                        "replace-mode", command.count, null);
                beginInsertTransaction(before);
            }
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("replace-character".equals(command.name)) {
            return replaceCharacters(command, editor, before);
        }
        if ("search-accept-forward".equals(command.name)
                || "search-accept-backward".equals(command.name)) {
            return acceptSearch(command, editor, before);
        }
        if ("find-character".equals(command.name)) {
            lastFind = command.target;
            SoulKeysVimMotion.Move move = resolveMotion(
                    before == null ? null : before.text,
                    before == null ? -1 : pointForCommand(command, before), command.target,
                    command.count, command.explicitCount, editor, before);
            return applyMotion(move, command, editor, before);
        }
        if ("motion".equals(command.name)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            String motion = resolveFindRepeatMotion(command.motion);
            if (motion == null) return SoulKeysCommandResult.NO_OP;
            if (command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_BLOCK
                    && isViewportMotion(motion)) return SoulKeysCommandResult.UNSUPPORTED;
            if ("j".equals(motion) || "k".equals(motion)) {
                int origin = pointForCommand(command, before);
                if (verticalMotionCursor != origin || verticalMotionText == null
                        || !before.text.equals(verticalMotionText)
                        || !before.identity.equals(verticalMotionIdentity)) {
                    resetPreferredColumn();
                }
            }
            SoulKeysVimMotion.Move move = resolveMotion(before.text,
                    pointForCommand(command, before), motion, command.count,
                    command.explicitCount, editor, before);
            return applyMotion(move, command, editor, before);
        }
        if ("operator".equals(command.name)) {
            return executeOperator(command, editor, before);
        }
        if ("select-text-object".equals(command.name)) {
            return selectTextObject(command, editor, before);
        }
        return executeAction(command, editor, before);
    }

    private SoulKeysVimMotion.Move resolveMotion(String text,int point,String motion,
            int count,boolean explicitCount,SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot snapshot) {
        SoulKeysVimMotionRegistry.Spec spec = SoulKeysVimMotionRegistry.get(motion);
        if (spec != null
                && spec.provider == SoulKeysVimMotionRegistry.Provider.EDITOR_SEMANTIC) {
            if (editor == null || snapshot == null || text == null) {
                return SoulKeysVimMotion.unsupportedMove(point, -1);
            }
            SoulKeysVimMotion.Move provided = editor.semanticMotion(snapshot, motion, count);
            if (provided == null || !provided.supported) {
                return SoulKeysVimMotion.unsupportedMove(point, -1);
            }
            if (!provided.found) return SoulKeysVimMotion.notFoundMove(point, -1);
            if (provided.target < 0 || provided.target > text.length()
                    || !SoulKeysVimMotion.isGraphemeBoundary(text, provided.target)) {
                return SoulKeysVimMotion.unsupportedMove(point, -1);
            }
            return provided;
        }
        if (!isViewportMotion(motion)) {
            return SoulKeysVimMotion.move(text,point,motion,count,goalColumn,explicitCount);
        }
        if (editor==null || snapshot==null || text==null) {
            return SoulKeysVimMotion.unsupportedMove(point,-1);
        }
        SoulKeysVimViewport viewport=editor.viewport(snapshot);
        if (viewport==null || !viewport.isValidFor(snapshot)) {
            return SoulKeysVimMotion.unsupportedMove(point,-1);
        }
        float preferred=Float.NaN;
        if (("gj".equals(motion)||"gk".equals(motion))
                && viewportMotionCursor==point && text.equals(viewportMotionText)
                && snapshot.identity.equals(viewportMotionIdentity)
                && !Float.isNaN(viewportGoalX) && !Float.isInfinite(viewportGoalX)) {
            preferred=viewportGoalX;
        }
        return viewport.move(text,point,motion,count,preferred);
    }

    private static boolean isViewportMotion(String motion) {
        return SoulKeysVimMotionRegistry.requiresViewport(motion);
    }

    private SoulKeysCommandResult applyMotion(SoulKeysVimMotion.Move move,
            SoulKeysVimEngine.Command command, SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot snapshot) {
        if (snapshot == null) return SoulKeysCommandResult.UNSUPPORTED;
        if (!move.supported) return SoulKeysCommandResult.UNSUPPORTED;
        if (!move.found) return SoulKeysCommandResult.NO_OP;
        int target = clampNormalPoint(snapshot.text, move.target);
        if (isVisual(command.sourceMode)) {
            int anchor = visualAnchor >= 0 ? visualAnchor : snapshot.anchor();
            visualActive = target;
            previousVisualAnchor = anchor;
            previousVisualActive = target;
            previousVisualMode = command.sourceMode;
            if (command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_LINE) {
                int firstLine = Math.min(SoulKeysVimMotion.lineNumber(snapshot.text, anchor),
                        SoulKeysVimMotion.lineNumber(snapshot.text, target));
                int lastLine = Math.max(SoulKeysVimMotion.lineNumber(snapshot.text, anchor),
                        SoulKeysVimMotion.lineNumber(snapshot.text, target));
                int start = SoulKeysVimMotion.lineStartByNumber(snapshot.text, firstLine);
                int lastStart = SoulKeysVimMotion.lineStartByNumber(snapshot.text, lastLine);
                int end = SoulKeysVimMotion.lineEnd(snapshot.text, lastStart);
                int afterEnd = SoulKeysVimMotion.nextLineStart(snapshot.text, end);
                if (afterEnd >= 0) end = afterEnd;
                if (!editor.setSelection(start, end)) return SoulKeysCommandResult.FAILED;
            } else if (command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_BLOCK) {
                if (!editor.setSelection(anchor, target)) return SoulKeysCommandResult.FAILED;
            } else {
                int low = Math.min(anchor, target);
                int high = Math.max(anchor, target);
                int inclusiveEnd = high < snapshot.text.length()
                        ? SoulKeysVimMotion.nextBoundary(snapshot.text, high) : high;
                if (target < anchor) {
                    if (!editor.setSelection(inclusiveEnd, low)) return SoulKeysCommandResult.FAILED;
                } else if (!editor.setSelection(low, inclusiveEnd)) {
                    return SoulKeysCommandResult.FAILED;
                }
            }
        } else if (!editor.setSelection(target, target)) {
            return SoulKeysCommandResult.FAILED;
        }
        if ("j".equals(command.motion) || "k".equals(command.motion)) {
            goalColumn = move.goalColumn;
            verticalMotionCursor = target;
            verticalMotionText = snapshot.text;
            verticalMotionIdentity = snapshot.identity;
            resetViewportPreferredColumn();
        } else if ("gj".equals(command.motion) || "gk".equals(command.motion)) {
            viewportGoalX = move.goalX;
            viewportMotionCursor = target;
            viewportMotionText = snapshot.text;
            viewportMotionIdentity = snapshot.identity;
            resetLogicalPreferredColumn();
        } else {
            resetPreferredColumn();
        }
        return target == snapshot.point() ? SoulKeysCommandResult.NO_OP
                : SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult executeOperator(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null || !editor.isWritable()) {
            if ("c".equals(command.operator)) engine.cancelToNormal();
            return before == null ? SoulKeysCommandResult.UNSUPPORTED : SoulKeysCommandResult.FAILED;
        }
        if (command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_BLOCK) {
            SoulKeysCommandResult blockResult = executeVisualBlockOperator(command, editor, before);
            if ("c".equals(command.operator)
                    && blockResult != SoulKeysCommandResult.EXECUTED) engine.cancelToNormal();
            return blockResult;
        }
        String operatorMotion = resolveFindRepeatMotion(command.motion);
        if (operatorMotion == null && command.textObject == null
                && !"line".equals(command.motion)
                && !"visual-selection".equals(command.motion)) {
            if ("c".equals(command.operator)) engine.cancelToNormal();
            return SoulKeysCommandResult.NO_OP;
        }
        if (operatorMotion != null && operatorMotion.length() > 1
                && ("f".equals(operatorMotion.substring(0, 1))
                    || "F".equals(operatorMotion.substring(0, 1))
                    || "t".equals(operatorMotion.substring(0, 1))
                    || "T".equals(operatorMotion.substring(0, 1)))) {
            lastFind = operatorMotion;
        }
        int operationPoint = before.point();
        if ("c".equals(command.operator) && "w".equals(operatorMotion)
                && SoulKeysVimMotion.isNonBlankAt(before.text, operationPoint)) {
            operatorMotion = "e";
        } else if ("c".equals(command.operator) && "W".equals(operatorMotion)
                && SoulKeysVimMotion.isNonBlankAt(before.text, operationPoint)) {
            operatorMotion = "E";
        }
        boolean explicitSelection = isVisual(command.sourceMode)
                || "line".equals(command.motion)
                || "gn".equals(operatorMotion) || "gN".equals(operatorMotion);
        SoulKeysVimMotion.Move preparedMotion = null;
        if (command.textObject == null && !explicitSelection) {
            preparedMotion = resolveMotion(before.text, operationPoint, operatorMotion,
                    command.count, command.explicitCount, editor, before);
            if (!preparedMotion.supported) {
                if ("c".equals(command.operator)) engine.cancelToNormal();
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            if (!preparedMotion.found) {
                if ("c".equals(command.operator)) engine.cancelToNormal();
                return SoulKeysCommandResult.NO_OP;
            }
        }
        SoulKeysVimMotion.Range range = resolveOperatorRange(
                command, before, operatorMotion, preparedMotion);
        if (range == null) {
            if ("c".equals(command.operator)) engine.cancelToNormal();
            return SoulKeysCommandResult.NO_OP;
        }
        int start = range.start;
        int end = range.end;
        if (start < 0 || end < start || end > before.text.length()) {
            return SoulKeysCommandResult.FAILED;
        }
        if (start == end && !"y".equals(command.operator)) return SoulKeysCommandResult.NO_OP;
        if ("y".equals(command.operator)) {
            registers.yank(before.text.substring(start, end),
                    range.kind == SoulKeysVimMotion.RangeKind.LINEWISE
                            ? SoulKeysVimRegisters.Kind.LINEWISE
                            : SoulKeysVimRegisters.Kind.CHARACTERWISE,
                    command.register);
            if (isVisual(command.sourceMode)) {
                visualAnchor = -1;
                visualActive = -1;
            }
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("d".equals(command.operator) || "c".equals(command.operator)) {
            String killed = before.text.substring(start, end);
            if (!editor.replace(start, end, "")) {
                if ("c".equals(command.operator)) engine.cancelToNormal();
                return SoulKeysCommandResult.FAILED;
            }
            registers.delete(killed,
                    range.kind == SoulKeysVimMotion.RangeKind.LINEWISE
                            ? SoulKeysVimRegisters.Kind.LINEWISE
                            : SoulKeysVimRegisters.Kind.CHARACTERWISE,
                    command.register);
            if (!"c".equals(command.operator)) marks.adjustEdit(start, end, 0);
            if (!editor.setSelection(start, start)) return SoulKeysCommandResult.FAILED;
            if ("c".equals(command.operator)) {
                visualAnchor = -1;
                visualActive = -1;
                insertRecipe = new ChangeRecipe("c", operatorMotion,
                        command.textObject, "change", command.count, null,
                        before.text.substring(range.start, range.end), 0,
                        range.start, range.end);
                beginInsertTransaction(before);
                return SoulKeysCommandResult.EXECUTED;
            }
            completeMutation(before, editor);
            if (isVisual(command.sourceMode)) {
                visualAnchor = -1;
                visualActive = -1;
            }
            lastChange = new ChangeRecipe("d", command.motion, command.textObject,
                    null, command.count, null);
            return SoulKeysCommandResult.EXECUTED;
        }
        if (">".equals(command.operator) || "<".equals(command.operator)) {
            return indentRange(command, range, before, editor,
                    ">".equals(command.operator));
        }
        if ("=".equals(command.operator)) return SoulKeysCommandResult.UNSUPPORTED;
        if (command.operator.startsWith("g")) {
            return caseRange(command, range, before, editor);
        }
        return SoulKeysCommandResult.NOT_HANDLED;
    }

    private SoulKeysCommandResult executeVisualBlockOperator(
            SoulKeysVimEngine.Command command, SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot before) {
        SoulKeysVimVisualBlock.Selection selection = SoulKeysVimVisualBlock.fromPoints(
                before.text, visualAnchor, visualActive);
        if (selection == null) return SoulKeysCommandResult.NO_OP;
        List<SoulKeysVimVisualBlock.Row> rows = SoulKeysVimVisualBlock.rows(
                before.text, selection);
        if ("y".equals(command.operator)) {
            registers.yankBlock(SoulKeysVimVisualBlock.extract(before.text, selection, true),
                    selection.width(), command.register);
            clearVisualState();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("d".equals(command.operator) || "c".equals(command.operator)) {
            if (!editor.supportsAtomicMultiEdit()) return SoulKeysCommandResult.UNSUPPORTED;
            List<SoulKeysVimEditor.Edit> edits =
                    SoulKeysVimVisualBlock.deletionEdits(before.text, selection);
            if (edits.isEmpty()) return SoulKeysCommandResult.NO_OP;
            String block = SoulKeysVimVisualBlock.extract(before.text, selection, true);
            if (!editor.replaceRanges(edits)) return SoulKeysCommandResult.FAILED;
            for (SoulKeysVimEditor.Edit edit : edits) {
                marks.adjustEdit(edit.start, edit.end, 0);
            }
            registers.deleteBlock(block, selection.width(), command.register);
            clearVisualState();
            SoulKeysVimEditor.Snapshot after = safeSnapshot(editor);
            if (after == null) return SoulKeysCommandResult.UNSUPPORTED;
            int top = SoulKeysVimMotion.offsetAtColumn(after.text,
                    selection.firstLine, selection.firstColumn);
            if (!editor.setSelection(top, top)) return SoulKeysCommandResult.FAILED;
            if ("c".equals(command.operator)) {
                insertBlockFirstLine = selection.firstLine;
                insertBlockLastLine = selection.lastLine;
                insertRecipe = new ChangeRecipe(null, null, "block",
                        "visual-block-change", command.count, null);
                beginInsertTransaction(before);
                insertMarksAdjusted = true;
                if (!populateBlockInsertPositions(editor, after, selection.firstColumn, true)) {
                    engine.cancelToNormal();
                    blockInsertPositions = null;
                    insertBlockFirstLine = -1;
                    insertBlockLastLine = -1;
                    return SoulKeysCommandResult.UNSUPPORTED;
                }
                return SoulKeysCommandResult.EXECUTED;
            }
            completeMutation(before, editor);
            lastChange = new ChangeRecipe("d", null, "block", null, command.count, null);
            return SoulKeysCommandResult.EXECUTED;
        }
        if (command.operator.startsWith("g")) {
            if (!editor.supportsAtomicMultiEdit()) return SoulKeysCommandResult.UNSUPPORTED;
            ArrayList<SoulKeysVimEditor.Edit> edits = new ArrayList<SoulKeysVimEditor.Edit>();
            for (SoulKeysVimVisualBlock.Row row : rows) {
                if (row.isEmpty()) continue;
                String original = before.text.substring(row.start, row.end);
                String replacement;
                if ("gu".equals(command.operator)) replacement = original.toLowerCase(Locale.ROOT);
                else if ("gU".equals(command.operator)) replacement = original.toUpperCase(Locale.ROOT);
                else replacement = toggleCase(original);
                if (!original.equals(replacement)) {
                    edits.add(new SoulKeysVimEditor.Edit(row.start, row.end, replacement));
                }
            }
            if (edits.isEmpty()) {
                clearVisualState();
                return SoulKeysCommandResult.NO_OP;
            }
            sortEditsDescending(edits);
            if (!editor.replaceRanges(edits)) return SoulKeysCommandResult.FAILED;
            for (SoulKeysVimEditor.Edit edit : edits) {
                marks.adjustEdit(edit.start, edit.end, edit.replacement.length());
            }
            SoulKeysVimEditor.Snapshot after = safeSnapshot(editor);
            if (after == null) return SoulKeysCommandResult.UNSUPPORTED;
            int cursor = SoulKeysVimMotion.offsetAtColumn(after.text,
                    selection.firstLine, selection.firstColumn);
            clearVisualState();
            if (!editor.setSelection(cursor, cursor)) return SoulKeysCommandResult.FAILED;
            completeMutation(before, editor);
            return SoulKeysCommandResult.EXECUTED;
        }
        if (">".equals(command.operator) || "<".equals(command.operator)) {
            SoulKeysVimMotion.Range selectedLines = SoulKeysVimMotion.createRange(
                    SoulKeysVimMotion.lineStartByNumber(before.text, selection.firstLine),
                    lineEndAfterLine(before.text, selection.lastLine),
                    SoulKeysVimMotion.RangeKind.LINEWISE);
            clearVisualState();
            return indentRange(command, selectedLines, before, editor, ">".equals(command.operator));
        }
        return SoulKeysCommandResult.UNSUPPORTED;
    }

    private SoulKeysCommandResult startBlockInsert(SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot before, boolean atEnd) {
        if (before == null || !editor.isWritable() || !editor.supportsAtomicMultiEdit()) {
            engine.cancelToNormal();
            clearVisualState();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        SoulKeysVimVisualBlock.Selection selection = SoulKeysVimVisualBlock.fromPoints(
                before.text, visualAnchor, visualActive);
        if (selection == null) {
            engine.cancelToNormal();
            clearVisualState();
            return SoulKeysCommandResult.NO_OP;
        }
        int column = atEnd ? selection.lastColumn + 1 : selection.firstColumn;
        insertBlockFirstLine = selection.firstLine;
        insertBlockLastLine = selection.lastLine;
        beginInsertTransaction(before);
        if (!populateBlockInsertPositions(editor, before, column, true)) {
            engine.cancelToNormal();
            blockInsertPositions = null;
            insertBlockFirstLine = -1;
            insertBlockLastLine = -1;
            clearVisualState();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        clearVisualState();
        return SoulKeysCommandResult.EXECUTED;
    }

    private boolean populateBlockInsertPositions(SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot snapshot, int column, boolean padShortLines) {
        if (snapshot == null || !snapshot.complete || !editor.supportsAtomicMultiEdit()
                || insertBlockFirstLine < 0 || insertBlockLastLine < insertBlockFirstLine) {
            return false;
        }
        ArrayList<Integer> offsets = new ArrayList<Integer>();
        ArrayList<SoulKeysVimEditor.Edit> padding = new ArrayList<SoulKeysVimEditor.Edit>();
        for (int line = insertBlockFirstLine; line <= insertBlockLastLine; line++) {
            int lineStart = SoulKeysVimMotion.lineStartByNumber(snapshot.text, line);
            int lineEnd = SoulKeysVimMotion.lineEnd(snapshot.text, lineStart);
            int width = SoulKeysVimMotion.column(snapshot.text, lineEnd);
            if (padShortLines && width < column) {
                padding.add(new SoulKeysVimEditor.Edit(lineEnd, lineEnd,
                        repeat(" ", column - width)));
            }
        }
        if (!padding.isEmpty()) {
            sortEditsDescending(padding);
            if (!editor.replaceRanges(padding)) return false;
            for (SoulKeysVimEditor.Edit edit : padding) {
                marks.adjustEdit(edit.start, edit.end, edit.replacement.length());
                insertMarksAdjusted = true;
            }
        }
        SoulKeysVimEditor.Snapshot current = safeSnapshot(editor);
        if (current == null) return false;
        for (int line = insertBlockFirstLine; line <= insertBlockLastLine; line++) {
            offsets.add(insertionOffsetAtColumn(current.text, line, column));
        }
        sortOffsetsDescending(offsets);
        blockInsertPositions = offsets;
        int topCursor = offsets.isEmpty() ? current.point() : offsets.get(offsets.size() - 1);
        return editor.setSelection(topCursor, topCursor);
    }

    private SoulKeysCommandResult applyBlockInsertInput(String value,
            SoulKeysVimEditor editor) {
        if (value == null) value = "";
        if ("Enter".equals(value) || "Tab".equals(value)) return SoulKeysCommandResult.UNSUPPORTED;
        SoulKeysVimEditor.Snapshot snapshot = safeSnapshot(editor);
        if (snapshot == null || blockInsertPositions == null
                || !editor.supportsAtomicMultiEdit()) return SoulKeysCommandResult.UNSUPPORTED;
        if ("Space".equals(value)) value = " ";
        boolean backwards = "Backspace".equals(value);
        boolean forwards = "Delete".equals(value);
        if (!backwards && !forwards && isNavigationKey(value)) return SoulKeysCommandResult.UNSUPPORTED;

        ArrayList<SoulKeysVimEditor.Edit> edits = new ArrayList<SoulKeysVimEditor.Edit>();
        for (int position : blockInsertPositions) {
            int lineStart = SoulKeysVimMotion.lineStart(snapshot.text, position);
            int lineEnd = SoulKeysVimMotion.lineEnd(snapshot.text, position);
            int start = position;
            int end = position;
            String replacement = value;
            if (backwards) {
                start = Math.max(lineStart,
                        SoulKeysVimMotion.previousBoundary(snapshot.text, position));
                if (start == position) continue;
                replacement = "";
            } else if (forwards) {
                end = Math.min(lineEnd,
                        SoulKeysVimMotion.nextBoundary(snapshot.text, position));
                if (end == position) continue;
                replacement = "";
            }
            edits.add(new SoulKeysVimEditor.Edit(start, end, replacement));
        }
        if (edits.isEmpty()) return SoulKeysCommandResult.NO_OP;
        sortEditsDescending(edits);
        if (!editor.replaceRanges(edits)) return SoulKeysCommandResult.FAILED;

        ArrayList<Integer> updated = new ArrayList<Integer>();
        for (int original : blockInsertPositions) {
            int next = original;
            for (SoulKeysVimEditor.Edit edit : edits) {
                int delta = edit.replacement.length() - (edit.end - edit.start);
                if (edit.start < original) next += delta;
                else if (!backwards && !forwards && edit.start == original) {
                    next += edit.replacement.length();
                }
            }
            updated.add(next);
        }
        for (SoulKeysVimEditor.Edit edit : edits) {
            marks.adjustEdit(edit.start, edit.end, edit.replacement.length());
            insertMarksAdjusted = true;
        }
        sortOffsetsDescending(updated);
        blockInsertPositions = updated;
        int topCursor = updated.get(updated.size() - 1);
        return editor.setSelection(topCursor, topCursor)
                ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
    }

    private static int insertionOffsetAtColumn(String text, int line, int column) {
        int start = SoulKeysVimMotion.lineStartByNumber(text, line);
        int end = SoulKeysVimMotion.lineEnd(text, start);
        int position = start;
        for (int i = 0; i < Math.max(0, column) && position < end; i++) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position || next > end) break;
            position = next;
        }
        return position;
    }

    private static int lineEndAfterLine(String text, int line) {
        int start = SoulKeysVimMotion.lineStartByNumber(text, line);
        int end = SoulKeysVimMotion.lineEnd(text, start);
        int next = SoulKeysVimMotion.nextLineStart(text, end);
        return next >= 0 ? next : end;
    }

    private static void sortEditsDescending(List<SoulKeysVimEditor.Edit> edits) {
        java.util.Collections.sort(edits,
                (left, right) -> Integer.compare(right.start, left.start));
    }

    private static void sortOffsetsDescending(List<Integer> offsets) {
        java.util.Collections.sort(offsets, java.util.Collections.reverseOrder());
    }

    private void clearVisualState() {
        visualAnchor = -1;
        visualActive = -1;
    }

    private String resolveFindRepeatMotion(String motion) {
        if (!";".equals(motion) && !",".equals(motion)) return motion;
        if (lastFind == null || lastFind.length() < 2) return null;
        String prefix = lastFind.substring(0, 1);
        if (",".equals(motion)) {
            if ("f".equals(prefix)) prefix = "F";
            else if ("F".equals(prefix)) prefix = "f";
            else if ("t".equals(prefix)) prefix = "T";
            else if ("T".equals(prefix)) prefix = "t";
        }
        return prefix + lastFind.substring(1);
    }

    private SoulKeysVimMotion.Range resolveOperatorRange(
            SoulKeysVimEngine.Command command, SoulKeysVimEditor.Snapshot snapshot) {
        return resolveOperatorRange(command, snapshot, command.motion, null);
    }

    private SoulKeysVimMotion.Range resolveOperatorRange(
            SoulKeysVimEngine.Command command, SoulKeysVimEditor.Snapshot snapshot,
            String operatorMotion) {
        return resolveOperatorRange(command, snapshot, operatorMotion, null);
    }

    private SoulKeysVimMotion.Range resolveOperatorRange(
            SoulKeysVimEngine.Command command, SoulKeysVimEditor.Snapshot snapshot,
            String operatorMotion, SoulKeysVimMotion.Move preparedMotion) {
        operatorMotion = resolveFindRepeatMotion(operatorMotion);
        if (operatorMotion == null && command.textObject == null
                && !"line".equals(command.motion)
                && !"visual-selection".equals(command.motion)) return null;
        String text = snapshot.text;
        int point = snapshot.point();
        if ("visual-selection".equals(command.motion)
                || isVisual(command.sourceMode)) {
            int start = snapshot.selectionLow();
            int end = snapshot.selectionHigh();
            int anchor = visualAnchor >= 0 ? visualAnchor : point;
            int active = visualActive >= 0 ? visualActive : point;
            if (command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_LINE) {
                int firstLine = Math.min(SoulKeysVimMotion.lineNumber(text, anchor),
                        SoulKeysVimMotion.lineNumber(text, active));
                int lastLine = Math.max(SoulKeysVimMotion.lineNumber(text, anchor),
                        SoulKeysVimMotion.lineNumber(text, active));
                int lineStart = SoulKeysVimMotion.lineStartByNumber(text, firstLine);
                int lastStart = SoulKeysVimMotion.lineStartByNumber(text, lastLine);
                int lineEnd = SoulKeysVimMotion.lineEnd(text, lastStart);
                int afterEnd = SoulKeysVimMotion.nextLineStart(text, lineEnd);
                return SoulKeysVimMotion.createRange(lineStart,
                        afterEnd >= 0 ? afterEnd : lineEnd,
                        SoulKeysVimMotion.RangeKind.LINEWISE);
            }
            int low = Math.min(anchor, active);
            int high = Math.max(anchor, active);
            int inclusiveEnd = high < text.length()
                    ? SoulKeysVimMotion.nextBoundary(text, high) : high;
            return SoulKeysVimMotion.createRange(low, inclusiveEnd,
                    SoulKeysVimMotion.RangeKind.CHARACTERWISE);
        }
        if ("gn".equals(operatorMotion) || "gN".equals(operatorMotion)) {
            SoulKeysVimSearch.Match match = search.repeatDirection(
                    text, point, "gN".equals(operatorMotion), command.count);
            if (!match.found || match.query == null) return null;
            int end = Math.min(text.length(), match.offset + match.query.length());
            if (!SoulKeysVimMotion.isGraphemeBoundary(text, end)) return null;
            return SoulKeysVimMotion.createRange(
                    match.offset, end, SoulKeysVimMotion.RangeKind.CHARACTERWISE);
        }
        if ("line".equals(command.motion)) {
            int line = SoulKeysVimMotion.lineNumber(text, point);
            int lastLine = Math.min(SoulKeysVimMotion.lineCount(text) - 1,
                    line + Math.max(1, command.count) - 1);
            int start = SoulKeysVimMotion.lineStartByNumber(text, line);
            int lastStart = SoulKeysVimMotion.lineStartByNumber(text, lastLine);
            int end = SoulKeysVimMotion.lineEnd(text, lastStart);
            int next = SoulKeysVimMotion.nextLineStart(text, end);
            if (next >= 0) end = next;
            return SoulKeysVimMotion.createRange(start, end,
                    SoulKeysVimMotion.RangeKind.LINEWISE);
        }
        if (command.textObject != null) {
            SoulKeysVimTextObject.Selection selection = SoulKeysVimTextObject.select(
                    text, point, command.textObject, command.count);
            return selection.supported && selection.found ? selection.range : null;
        }
        if (operatorMotion == null) return null;
        SoulKeysVimMotion.Move move = preparedMotion != null ? preparedMotion
                : SoulKeysVimMotion.move(text, point, operatorMotion, command.count,
                        goalColumn, command.explicitCount);
        if (("w".equals(operatorMotion) || "W".equals(operatorMotion))
                && move.found
                && move.target == SoulKeysVimMotion.lineStart(text, move.target)
                && SoulKeysVimMotion.lineNumber(text, move.target)
                        > SoulKeysVimMotion.lineNumber(text, point)) {
            SoulKeysVimMotion.Move wordEnd = SoulKeysVimMotion.move(text, move.target,
                    "w".equals(operatorMotion) ? "ge" : "gE", 1, -1, false);
            if (wordEnd.found && wordEnd.target >= point
                    && SoulKeysVimMotion.lineNumber(text, wordEnd.target)
                            < SoulKeysVimMotion.lineNumber(text, move.target)) {
                move = wordEnd;
            }
        }
        return SoulKeysVimMotion.operatorRange(text, point, move, operatorMotion);
    }

    private SoulKeysCommandResult indentRange(SoulKeysVimEngine.Command command,
            SoulKeysVimMotion.Range range, SoulKeysVimEditor.Snapshot before,
            SoulKeysVimEditor editor, boolean indent) {
        String text = before.text;
        int start = SoulKeysVimMotion.lineStart(text, range.start);
        int end = range.end;
        String selected = text.substring(start, end);
        String[] lines = selected.split("(?<=\\n)", -1);
        StringBuilder replacement = new StringBuilder(selected.length() + lines.length * INDENT.length());
        for (String line : lines) {
            if (line.isEmpty()) continue;
            if (indent) replacement.append(INDENT).append(line);
            else replacement.append(removeIndent(line));
        }
        if (replacement.toString().equals(selected)) return SoulKeysCommandResult.NO_OP;
        return replaceAndRecord(editor, before, start, end, replacement.toString(),
                start, start, true);
    }

    private static String removeIndent(String line) {
        if (line.startsWith("\t")) return line.substring(1);
        int count = 0;
        while (count < line.length() && count < INDENT.length()
                && line.charAt(count) == ' ') count++;
        return line.substring(count);
    }

    private SoulKeysCommandResult caseRange(SoulKeysVimEngine.Command command,
            SoulKeysVimMotion.Range range, SoulKeysVimEditor.Snapshot before,
            SoulKeysVimEditor editor) {
        String selected = before.text.substring(range.start, range.end);
        String converted;
        if ("gu".equals(command.operator)) converted = selected.toLowerCase(Locale.ROOT);
        else if ("gU".equals(command.operator)) converted = selected.toUpperCase(Locale.ROOT);
        else converted = toggleCase(selected);
        if (selected.equals(converted)) return SoulKeysCommandResult.NO_OP;
        SoulKeysCommandResult result = replaceAndRecord(editor, before,
                range.start, range.end, converted, range.start, range.start, false);
        if (result == SoulKeysCommandResult.EXECUTED
                && !"visual-selection".equals(command.motion)
                && !isVisual(command.sourceMode)) {
            lastChange = new ChangeRecipe(command.operator, command.motion,
                    command.textObject, "case", command.count, null);
        }
        return result;
    }

    private static String toggleCase(String text) {
        StringBuilder result = new StringBuilder(text.length());
        for (int offset = 0; offset < text.length();) {
            int cp = text.codePointAt(offset);
            String value = new String(Character.toChars(cp));
            if (Character.isUpperCase(cp)) result.append(value.toLowerCase(Locale.ROOT));
            else if (Character.isLowerCase(cp)) result.append(value.toUpperCase(Locale.ROOT));
            else result.append(value);
            offset += Character.charCount(cp);
        }
        return result.toString();
    }

    private SoulKeysCommandResult executeAction(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        String action = command.name;
        if ("undo".equals(action)) return undo(editor);
        if ("redo".equals(action)) return redo(editor);
        if ("repeat-change".equals(action)) return repeatLastChange(
                editor, before, command.count, command.explicitCount);
        if ("set-mark".equals(action)) {
            if (before == null || command.target == null || command.target.length() != 1) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            marks.set(command.target.charAt(0), before.point());
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("jump-mark-line".equals(action) || "jump-mark-exact".equals(action)
                || "jump-previous-context-line".equals(action)
                || "jump-previous-context-exact".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            boolean previousContext = action.startsWith("jump-previous-context-");
            Integer position = previousContext ? marks.previousContext()
                    : command.target == null || command.target.length() != 1
                            ? null : marks.jump(command.target.charAt(0));
            if (position == null || position < 0 || position > before.text.length()) {
                return SoulKeysCommandResult.NO_OP;
            }
            boolean linewise = action.endsWith("-line");
            int target = linewise
                    ? firstNonBlank(before.text, SoulKeysVimMotion.lineStart(before.text, position),
                            SoulKeysVimMotion.lineEnd(before.text, position))
                    : position;
            marks.setPreviousContext(before.point());
            if (!editor.setSelection(target, target)) return SoulKeysCommandResult.FAILED;
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("find-repeat".equals(action) || "find-repeat-opposite".equals(action)) {
            if (before == null || lastFind == null) return SoulKeysCommandResult.NO_OP;
            String commandPrefix = lastFind.substring(0, 1);
            if ("find-repeat-opposite".equals(action)) {
                if ("f".equals(commandPrefix)) commandPrefix = "F";
                else if ("F".equals(commandPrefix)) commandPrefix = "f";
                else if ("t".equals(commandPrefix)) commandPrefix = "T";
                else if ("T".equals(commandPrefix)) commandPrefix = "t";
            }
            String findMotion = commandPrefix + lastFind.substring(1);
            SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(before.text, before.point(),
                    findMotion, command.count, -1, command.explicitCount);
            return applyMotion(move, command, editor, before);
        }
        if ("search-next".equals(action) || "search-previous".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            SoulKeysVimSearch.Match match = search.repeat(before.text, before.point(),
                    "search-previous".equals(action), command.count);
            if (!match.found) return SoulKeysCommandResult.NO_OP;
            if (!editor.setSelection(match.offset, match.offset)) return SoulKeysCommandResult.FAILED;
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("search-word-forward".equals(action) || "search-word-backward".equals(action)
                || "search-word-forward-partial".equals(action)
                || "search-word-backward-partial".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            boolean backwards = "search-word-backward".equals(action)
                    || "search-word-backward-partial".equals(action);
            boolean wholeWord = !action.endsWith("-partial");
            SoulKeysVimSearch.Match match = search.searchWord(
                    before.text, before.point(), backwards, command.count, wholeWord);
            if (!match.found) return SoulKeysCommandResult.NO_OP;
            return editor.setSelection(match.offset, match.offset)
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if ("search-match-select-forward".equals(action)
                || "search-match-select-backward".equals(action)
                || "search-match-extend-forward".equals(action)
                || "search-match-extend-backward".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            boolean backwards = action.endsWith("backward");
            SoulKeysVimSearch.Match match = search.repeatDirection(
                    before.text, before.point(), backwards, command.count);
            if (!match.found || match.query == null) return SoulKeysCommandResult.NO_OP;
            int matchEnd = match.offset + match.query.length();
            if (matchEnd > before.text.length()
                    || !SoulKeysVimMotion.isGraphemeBoundary(before.text, match.offset)
                    || !SoulKeysVimMotion.isGraphemeBoundary(before.text, matchEnd)) {
                return SoulKeysCommandResult.FAILED;
            }
            int last = SoulKeysVimMotion.previousBoundary(before.text, matchEnd);
            if ("search-match-select-forward".equals(action)
                    || "search-match-select-backward".equals(action)) {
                visualAnchor = match.offset;
                visualActive = last;
                previousVisualAnchor = visualAnchor;
                previousVisualActive = visualActive;
                previousVisualMode = SoulKeysVimEngine.Mode.VISUAL_CHARACTER;
                if (!editor.setSelection(visualAnchor, matchEnd)) {
                    clearVisualState();
                    return SoulKeysCommandResult.FAILED;
                }
                resetPreferredColumn();
                engine.enterVisualCharacterMode();
                return SoulKeysCommandResult.EXECUTED;
            }
            int anchor = visualAnchor >= 0 ? visualAnchor : before.anchor();
            if (anchor < 0 || anchor > before.text.length()) return SoulKeysCommandResult.FAILED;
            visualAnchor = anchor;
            visualActive = backwards ? match.offset : last;
            previousVisualAnchor = visualAnchor;
            previousVisualActive = visualActive;
            previousVisualMode = SoulKeysVimEngine.Mode.VISUAL_CHARACTER;
            engine.enterVisualCharacterMode();
            if (!setVisualSelection(editor, before.text,
                    SoulKeysVimEngine.Mode.VISUAL_CHARACTER, visualAnchor, visualActive)) {
                return SoulKeysCommandResult.FAILED;
            }
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("search-accept-forward".equals(action) || "search-accept-backward".equals(action)) {
            return acceptSearch(command, editor, before);
        }
        if ("restore-visual".equals(action)) {
            if (before == null || previousVisualAnchor < 0 || previousVisualActive < 0) {
                return SoulKeysCommandResult.NO_OP;
            }
            visualAnchor = previousVisualAnchor;
            visualActive = previousVisualActive;
            if (!setVisualSelection(editor, before.text,
                    previousVisualMode, visualAnchor, visualActive)) {
                clearVisualState();
                return SoulKeysCommandResult.FAILED;
            }
            engine.enterVisualMode(previousVisualMode);
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("visual-swap".equals(action)) {
            if (before == null || !isVisual(command.sourceMode)) return SoulKeysCommandResult.NO_OP;
            int anchor = visualActive >= 0 ? visualActive : before.point();
            int active = visualAnchor >= 0 ? visualAnchor : before.anchor();
            visualAnchor = anchor;
            visualActive = active;
            previousVisualAnchor = anchor;
            previousVisualActive = active;
            previousVisualMode = command.sourceMode;
            if (!setVisualSelection(editor, before.text, command.sourceMode, anchor, active)) {
                return SoulKeysCommandResult.FAILED;
            }
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("delete-character".equals(action) || "delete-previous-character".equals(action)) {
            return deleteCharacters(command, editor, before,
                    "delete-previous-character".equals(action));
        }
        if ("delete-to-line-end".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            int end = SoulKeysVimMotion.lineEnd(before.text, before.point());
            String removed = before.text.substring(before.point(), end);
            if (removed.isEmpty()) return SoulKeysCommandResult.NO_OP;
            if (!editor.replace(before.point(), end, "")) return SoulKeysCommandResult.FAILED;
            registers.delete(removed, SoulKeysVimRegisters.Kind.CHARACTERWISE, command.register);
            marks.adjustEdit(before.point(), end, 0);
            if (!editor.setSelection(before.point(), before.point())) return SoulKeysCommandResult.FAILED;
            completeMutation(before, editor);
            lastChange = new ChangeRecipe("d", "$", null, null, command.count, null);
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("change-to-line-end".equals(action)) {
            int start = before == null ? -1 : before.point();
            int end = before == null ? -1 : SoulKeysVimMotion.lineEnd(before.text, before.point());
            insertRecipe = new ChangeRecipe("c", "$", null,
                    "change", command.count, null,
                    before == null ? "" : before.text.substring(start, end), 0, start, end);
            return changeRangeToInsert(before, editor, start, end, command.register);
        }
        if ("yank-line".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            SoulKeysVimMotion.Range range = lineRange(before.text, before.point(), command.count);
            registers.yank(before.text.substring(range.start, range.end),
                    SoulKeysVimRegisters.Kind.LINEWISE, command.register);
            return SoulKeysCommandResult.EXECUTED;
        }
        if ("substitute-character".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            int end = advanceGraphemes(before.text, before.point(), command.count);
            insertRecipe = new ChangeRecipe("c", "substitute-character", null,
                    "change", command.count, null,
                    before.text.substring(before.point(), end), 0, before.point(), end);
            return changeRangeToInsert(before, editor, before.point(), end, command.register);
        }
        if ("substitute-line".equals(action)) {
            if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
            SoulKeysVimMotion.Range range = lineRange(before.text, before.point(), command.count);
            insertRecipe = new ChangeRecipe("c", "substitute-line", null,
                    "change", command.count, null,
                    before.text.substring(range.start, range.end), 0, range.start, range.end);
            return changeRangeToInsert(before, editor, range.start, range.end, command.register);
        }
        if ("join-lines".equals(action)) return joinLines(command, editor, before);
        if ("toggle-case-character".equals(action)) return toggleCharacter(command, editor, before);
        if ("put-after".equals(action) || "put-before".equals(action)
                || "visual-put".equals(action)) return put(command, editor, before,
                        "put-after".equals(action), "visual-put".equals(action));
        if ("select-text-object".equals(action)) return selectTextObject(command, editor, before);
        if ("replace-character".equals(action)) return replaceCharacters(command, editor, before);
        if ("find-character".equals(action)) {
            if (before == null || command.target == null) return SoulKeysCommandResult.UNSUPPORTED;
            lastFind = command.target;
            SoulKeysVimMotion.Move move = SoulKeysVimMotion.move(before.text, before.point(),
                    command.target, command.count, -1, command.explicitCount);
            return applyMotion(move, command, editor, before);
        }
        if ("search-begin-forward".equals(action) || "search-begin-backward".equals(action)) {
            return SoulKeysCommandResult.PENDING;
        }
        if ("insert-input".equals(action) || "replace-input".equals(action)) {
            return insertInput(command, editor, command.sourceMode);
        }
        return SoulKeysCommandResult.NOT_HANDLED;
    }

    private SoulKeysCommandResult insertInput(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEngine.Mode inputMode) {
        String value = command.target == null ? "" : command.target;
        if (blockInsertPositions != null) {
            return applyBlockInsertInput(value, editor);
        }
        if ("Enter".equals(value)) value = "\n";
        else if ("Tab".equals(value)) value = "\t";
        else if ("Space".equals(value)) value = " ";
        else if ("Backspace".equals(value)) {
            return editor.sendDelete(true) ? SoulKeysCommandResult.EXECUTED
                    : SoulKeysCommandResult.FAILED;
        } else if ("Delete".equals(value)) {
            return editor.sendDelete(false) ? SoulKeysCommandResult.EXECUTED
                    : SoulKeysCommandResult.FAILED;
        } else if (isNavigationKey(value)) {
            return editor.sendKey(value) ? SoulKeysCommandResult.EXECUTED
                    : SoulKeysCommandResult.FAILED;
        }
        if (inputMode == SoulKeysVimEngine.Mode.REPLACE) {
            SoulKeysVimEditor.Snapshot snapshot = safeSnapshot(editor);
            if (snapshot == null) return SoulKeysCommandResult.UNSUPPORTED;
            int start = snapshot.point();
            int end = advanceGraphemes(snapshot.text, start, 1);
            if (!editor.replace(start, end, value)) return SoulKeysCommandResult.FAILED;
            marks.adjustEdit(start, end, value.length());
            insertMarksAdjusted = true;
            return editor.setSelection(start + value.length(), start + value.length())
                    ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        if (!editor.isWritable()) return SoulKeysCommandResult.FAILED;
        if (!editor.commitText(value)) return SoulKeysCommandResult.FAILED;
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult enterInsert(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        resetPreferredColumn();
        if (before == null) {
            if (!"insert-before".equals(command.name)) return SoulKeysCommandResult.UNSUPPORTED;
            return editor.isWritable() ? SoulKeysCommandResult.EXECUTED : SoulKeysCommandResult.FAILED;
        }
        int point = before.point();
        String text = before.text;
        insertRecipe = new ChangeRecipe(null, null, null,
                command.name, command.count, null);
        beginInsertTransaction(before);
        if ("insert-after".equals(command.name)) {
            point = advanceGraphemes(text, point, 1);
        } else if ("insert-line-start".equals(command.name)) {
            point = firstNonBlank(text, SoulKeysVimMotion.lineStart(text, point),
                    SoulKeysVimMotion.lineEnd(text, point));
        } else if ("insert-line-end".equals(command.name)) {
            point = SoulKeysVimMotion.lineEnd(text, point);
        } else if ("open-line-below".equals(command.name)) {
            int end = SoulKeysVimMotion.lineEnd(text, point);
            int insertAt = end;
            String newline = newlineFor(text);
            String insertion = newline;
            if (end == text.length()) insertion = newline;
            if (!editor.replace(insertAt, insertAt, insertion)) return failInsert();
            point = insertAt + insertion.length();
            return editor.setSelection(point, point)
                    ? SoulKeysCommandResult.EXECUTED : failInsert();
        } else if ("open-line-above".equals(command.name)) {
            int start = SoulKeysVimMotion.lineStart(text, point);
            String newline = newlineFor(text);
            if (!editor.replace(start, start, newline)) return failInsert();
            point = start;
        }
        if (!editor.setSelection(point, point)) return failInsert();
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult failInsert() {
        insertBefore = null;
        insertRecipe = null;
        insertMarksAdjusted = false;
        insertTransaction = false;
        insertIdentity = "";
        blockInsertPositions = null;
        insertBlockFirstLine = -1;
        insertBlockLastLine = -1;
        return SoulKeysCommandResult.FAILED;
    }

    private void beginInsertTransaction(SoulKeysVimEditor.Snapshot before) {
        if (before == null || !before.complete) return;
        insertBefore = before;
        insertIdentity = before.identity;
        insertMarksAdjusted = false;
        insertTransaction = true;
    }

    private void finishInsertTransaction(SoulKeysVimEditor editor) {
        resetPreferredColumn();
        if (!insertTransaction || insertBefore == null) {
            insertBefore = null;
            insertRecipe = null;
            insertMarksAdjusted = false;
            insertTransaction = false;
            insertIdentity = "";
            return;
        }
        SoulKeysVimEditor.Snapshot after = safeSnapshot(editor);
        if (after != null && insertIdentity.equals(after.identity)
                && !insertBefore.text.equals(after.text)) {
            pushUndo(insertBefore, after);
            ChangeRecipe recipe = insertRecipe == null
                    ? new ChangeRecipe(null, null, null, "replace", 1, null)
                    : insertRecipe;
            TextChange change;
            if ("c".equals(recipe.operator) && recipe.baseStart >= 0
                    && recipe.baseEnd >= recipe.baseStart) {
                int suffixLength = insertBefore.text.length() - recipe.baseEnd;
                int changedEnd = Math.max(recipe.baseStart,
                        after.text.length() - suffixLength);
                changedEnd = Math.min(after.text.length(), changedEnd);
                int safeStart = Math.min(recipe.baseStart, after.text.length());
                change = new TextChange(recipe.baseStart,
                        insertBefore.text.substring(recipe.baseStart, recipe.baseEnd),
                        after.text.substring(safeStart, changedEnd));
            } else {
                change = diff(insertBefore.text, after.text);
            }
            if (change != null) {
                int startDelta = graphemeDistance(
                        insertBefore.text, insertBefore.point(), change.start);
                lastChange = new ChangeRecipe(recipe.operator, recipe.motion,
                        recipe.textObject, recipe.action, recipe.count,
                        change.inserted, change.deleted, startDelta,
                        recipe.baseStart, recipe.baseEnd);
                if (!insertMarksAdjusted) {
                    marks.adjustEdit(change.start,
                            change.start + change.deleted.length(), change.inserted.length());
                }
            }
        }
        insertBefore = null;
        insertRecipe = null;
        insertMarksAdjusted = false;
        insertTransaction = false;
        insertIdentity = "";
        blockInsertPositions = null;
        insertBlockFirstLine = -1;
        insertBlockLastLine = -1;
    }

    private SoulKeysCommandResult changeRangeToInsert(SoulKeysVimEditor.Snapshot before,
            SoulKeysVimEditor editor, int start, int end, String selectedRegister) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        if (start < 0 || end < start || end > before.text.length()) {
            return SoulKeysCommandResult.FAILED;
        }
        String removed = before.text.substring(start, end);
        if (!editor.replace(start, end, "")) return SoulKeysCommandResult.FAILED;
        registers.delete(removed, end > start && containsLineBreak(removed)
                ? SoulKeysVimRegisters.Kind.LINEWISE
                : SoulKeysVimRegisters.Kind.CHARACTERWISE, selectedRegister);
        if (!editor.setSelection(start, start)) return SoulKeysCommandResult.FAILED;
        beginInsertTransaction(before);
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult deleteCharacters(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before, boolean backwards) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        int point = before.point();
        int start = backwards ? retreatGraphemes(before.text, point, command.count) : point;
        int end = backwards ? point : advanceGraphemes(before.text, point, command.count);
        if (start == end) return SoulKeysCommandResult.NO_OP;
        String deleted = before.text.substring(start, end);
        if (!editor.replace(start, end, "")) return SoulKeysCommandResult.FAILED;
        registers.delete(deleted, containsLineBreak(deleted)
                ? SoulKeysVimRegisters.Kind.LINEWISE
                : SoulKeysVimRegisters.Kind.CHARACTERWISE, command.register);
        marks.adjustEdit(start, end, 0);
        if (!editor.setSelection(start, start)) return SoulKeysCommandResult.FAILED;
        completeMutation(before, editor);
        lastChange = new ChangeRecipe("x", null, null, null, command.count, null);
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult replaceCharacters(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null || command.target == null
                || SoulKeysVimMotion.graphemeCount(command.target) != 1) {
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        int start = before.point();
        int end = advanceGraphemes(before.text, start, command.count);
        if (start == end) return SoulKeysCommandResult.NO_OP;
        int actualCount = SoulKeysVimMotion.graphemeCount(
                before.text.substring(start, end));
        String replacement = repeat(command.target, actualCount);
        return replaceAndRecord(editor, before, start, end, replacement,
                start, start + replacement.length(), true);
    }

    private SoulKeysCommandResult joinLines(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        String text = before.text;
        int start = before.point();
        int lineEnd = SoulKeysVimMotion.lineEnd(text, start);
        int nextStart = SoulKeysVimMotion.nextLineStart(text, lineEnd);
        if (nextStart < 0) return SoulKeysCommandResult.NO_OP;
        int nextEnd = SoulKeysVimMotion.lineEnd(text, nextStart);
        int left = lineEnd;
        while (left > SoulKeysVimMotion.lineStart(text, start)) {
            int previous = SoulKeysVimMotion.previousBoundary(text, left);
            if (!SoulKeysVimMotion.isWhitespaceAt(text, previous)) break;
            left = previous;
        }
        int right = nextStart;
        while (right < nextEnd && SoulKeysVimMotion.isWhitespaceAt(text, right)) {
            int next = SoulKeysVimMotion.nextBoundary(text, right);
            if (next <= right) break;
            right = next;
        }
        String separator = left > SoulKeysVimMotion.lineStart(text, start)
                && right < nextEnd ? " " : "";
        return replaceAndRecord(editor, before, left, right, separator,
                left, left, true);
    }

    private SoulKeysCommandResult toggleCharacter(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        int start = before.point();
        int end = advanceGraphemes(before.text, start, command.count);
        if (start == end) return SoulKeysCommandResult.NO_OP;
        String selected = before.text.substring(start, end);
        String replacement = toggleCase(selected);
        int cursor = start + replacement.length();
        return replaceAndRecord(editor, before, start, end, replacement,
                cursor, cursor, true);
    }

    private SoulKeysCommandResult put(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before,
            boolean after, boolean visualPut) {
        if (before == null || !editor.isWritable()) return SoulKeysCommandResult.UNSUPPORTED;
        SoulKeysVimRegisters.Value value = registers.get(command.register);
        if (value == null || value.text.isEmpty()) return SoulKeysCommandResult.NO_OP;
        if (value.kind == SoulKeysVimRegisters.Kind.BLOCKWISE) {
            return putBlock(command, editor, before, value, after, visualPut);
        }
        int start;
        int end;
        if (visualPut && value.kind == SoulKeysVimRegisters.Kind.LINEWISE) {
            int firstLine = SoulKeysVimMotion.lineNumber(before.text, before.selectionLow());
            int lastLine = SoulKeysVimMotion.lineNumber(before.text, before.selectionHigh());
            start = SoulKeysVimMotion.lineStartByNumber(before.text, firstLine);
            end = lineEndAfterLine(before.text, lastLine);
            String insertion = value.text;
            if (!insertion.endsWith("\n") && !insertion.endsWith("\r")) {
                insertion += newlineFor(before.text);
            }
            SoulKeysCommandResult result = replaceAndRecord(editor, before, start, end,
                    repeat(insertion, command.count), start, start + insertion.length(), true);
            if (result == SoulKeysCommandResult.EXECUTED) clearVisualState();
            return result;
        } else if (visualPut) {
            start = before.selectionLow();
            end = before.selectionHigh();
        } else if (value.kind == SoulKeysVimRegisters.Kind.LINEWISE) {
            int lineStart = SoulKeysVimMotion.lineStart(before.text, before.point());
            if (after) {
                int lineEnd = SoulKeysVimMotion.lineEnd(before.text, before.point());
                int next = SoulKeysVimMotion.nextLineStart(before.text, lineEnd);
                start = next < 0 ? before.text.length() : next;
            } else {
                start = lineStart;
            }
            end = start;
            String insertion = value.text;
            if (start > 0 && before.text.charAt(start - 1) != '\n'
                    && before.text.charAt(start - 1) != '\r') insertion = newlineFor(before.text) + insertion;
            if (start < before.text.length() && !insertion.endsWith("\n")
                    && !insertion.endsWith("\r")) insertion += newlineFor(before.text);
            return replaceAndRecord(editor, before, start, end,
                    repeat(insertion, command.count), start, start + insertion.length(), true);
        } else {
            start = after ? advanceGraphemes(before.text, before.point(), 1) : before.point();
            end = start;
        }
        String insertion = repeat(value.text, command.count);
        SoulKeysCommandResult result = replaceAndRecord(editor, before, start, end, insertion,
                start + insertion.length(), start + insertion.length(), true);
        if (visualPut) {
            visualAnchor = -1;
            visualActive = -1;
        }
        return result;
    }

    private SoulKeysCommandResult putBlock(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before,
            SoulKeysVimRegisters.Value value, boolean after, boolean visualPut) {
        if (!editor.supportsAtomicMultiEdit() || value.text.isEmpty()) {
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        String[] rows = value.text.split("\n", -1);
        int firstLine;
        int firstColumn;
        SoulKeysVimVisualBlock.Selection selected = null;
        if (visualPut && command.sourceMode == SoulKeysVimEngine.Mode.VISUAL_BLOCK) {
            selected = SoulKeysVimVisualBlock.fromPoints(before.text, visualAnchor, visualActive);
            if (selected == null || rows.length != selected.height()) return SoulKeysCommandResult.UNSUPPORTED;
            firstLine = selected.firstLine;
            firstColumn = selected.firstColumn;
        } else {
            firstLine = SoulKeysVimMotion.lineNumber(before.text, before.point());
            firstColumn = SoulKeysVimMotion.column(before.text, before.point())
                    + (after ? 1 : 0);
        }
        if (firstLine + rows.length > SoulKeysVimMotion.lineCount(before.text)) {
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        ArrayList<SoulKeysVimEditor.Edit> edits = new ArrayList<SoulKeysVimEditor.Edit>();
        int topStart = -1;
        for (int i = 0; i < rows.length; i++) {
            int line = firstLine + i;
            int lineStart = SoulKeysVimMotion.lineStartByNumber(before.text, line);
            int lineEnd = SoulKeysVimMotion.lineEnd(before.text, lineStart);
            int position;
            int end;
            String inserted = repeat(rows[i], command.count);
            if (selected != null) {
                SoulKeysVimVisualBlock.Row selectedRow =
                        SoulKeysVimVisualBlock.rows(before.text, selected).get(i);
                position = selectedRow.start;
                end = selectedRow.end;
            } else {
                int width = SoulKeysVimMotion.column(before.text, lineEnd);
                position = insertionOffsetAtColumn(before.text, line,
                        Math.min(firstColumn, width));
                end = position;
                if (firstColumn > width) {
                    inserted = repeat(" ", firstColumn - width) + inserted;
                    position = lineEnd;
                }
            }
            if (i == 0) {
                topStart = selected == null && position == lineEnd
                        ? lineEnd + Math.max(0, firstColumn
                            - SoulKeysVimMotion.column(before.text, lineEnd))
                        : position;
            }
            edits.add(new SoulKeysVimEditor.Edit(position, end, inserted));
        }
        sortEditsDescending(edits);
        if (!editor.replaceRanges(edits)) return SoulKeysCommandResult.FAILED;
        for (SoulKeysVimEditor.Edit edit : edits) {
            marks.adjustEdit(edit.start, edit.end, edit.replacement.length());
        }
        SoulKeysVimEditor.Snapshot current = safeSnapshot(editor);
        if (current == null) return SoulKeysCommandResult.UNSUPPORTED;
        int cursor = Math.min(current.text.length(), topStart
                + (selected == null && topStart > before.text.length() ? 0 : rows[0].length() * command.count));
        if (selected == null && firstColumn > SoulKeysVimMotion.column(before.text,
                SoulKeysVimMotion.lineEnd(before.text,
                        SoulKeysVimMotion.lineStartByNumber(before.text, firstLine)))) {
            cursor = Math.min(current.text.length(), topStart + rows[0].length() * command.count);
        }
        if (!editor.setSelection(cursor, cursor)) return SoulKeysCommandResult.FAILED;
        if (visualPut) clearVisualState();
        completeMutation(before, editor);
        lastChange = new ChangeRecipe(null, null, null, "block-put", command.count,
                value.text);
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult selectTextObject(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        SoulKeysVimTextObject.Selection selection = SoulKeysVimTextObject.select(
                before.text, before.point(), command.target, command.count);
        if (!selection.supported) return SoulKeysCommandResult.UNSUPPORTED;
        if (!selection.found) return SoulKeysCommandResult.NO_OP;
        if (isVisual(command.sourceMode)) {
            visualAnchor = selection.range.start;
            visualActive = selection.range.end > selection.range.start
                    ? SoulKeysVimMotion.previousBoundary(before.text, selection.range.end)
                    : selection.range.start;
            previousVisualAnchor = visualAnchor;
            previousVisualActive = visualActive;
            previousVisualMode = command.sourceMode;
            if (!setVisualSelection(editor, before.text, command.sourceMode,
                    visualAnchor, visualActive)) return SoulKeysCommandResult.FAILED;
            resetPreferredColumn();
            return SoulKeysCommandResult.EXECUTED;
        }
        if (!editor.setSelection(selection.range.start, selection.range.end)) {
            return SoulKeysCommandResult.FAILED;
        }
        resetPreferredColumn();
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult acceptSearch(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor editor, SoulKeysVimEditor.Snapshot before) {
        if (before == null) return SoulKeysCommandResult.UNSUPPORTED;
        boolean backwards = "search-accept-backward".equals(command.name);
        SoulKeysVimSearch.Match match = search.accept(before.text, command.target,
                backwards, before.point(), 1);
        if (!match.found) return SoulKeysCommandResult.NO_OP;
        if (!editor.setSelection(match.offset, match.offset)) return SoulKeysCommandResult.FAILED;
        resetPreferredColumn();
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult replaceAndRecord(SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot before, int start, int end, String replacement,
            int selectionStart, int selectionEnd, boolean changeRecipe) {
        if (before == null || !editor.isWritable()) return SoulKeysCommandResult.UNSUPPORTED;
        if (start < 0 || end < start || end > before.text.length()) return SoulKeysCommandResult.FAILED;
        if (!editor.replace(start, end, replacement)) return SoulKeysCommandResult.FAILED;
        int newStart = Math.max(0, Math.min(before.text.length() - (end - start)
                + replacement.length(), selectionStart));
        int newEnd = Math.max(0, Math.min(before.text.length() - (end - start)
                + replacement.length(), selectionEnd));
        if (!editor.setSelection(newStart, newEnd)) return SoulKeysCommandResult.FAILED;
        marks.adjustEdit(start, end, replacement.length());
        completeMutation(before, editor);
        if (changeRecipe) {
            lastChange = new ChangeRecipe(null, null, null, "replace", 1,
                    replacement, before.text.substring(start, end),
                    graphemeDistance(before.text, before.point(), start));
        }
        return SoulKeysCommandResult.EXECUTED;
    }

    private void completeMutation(SoulKeysVimEditor.Snapshot before, SoulKeysVimEditor editor) {
        resetPreferredColumn();
        SoulKeysVimEditor.Snapshot after = safeSnapshot(editor);
        if (after == null || !before.identity.equals(after.identity)) {
            clearHistory();
            return;
        }
        if (!before.text.equals(after.text)
                || before.selectionStart != after.selectionStart
                || before.selectionEnd != after.selectionEnd) {
            pushUndo(before, after);
        }
    }

    private void pushUndo(SoulKeysVimEditor.Snapshot before, SoulKeysVimEditor.Snapshot after) {
        HistoryEntry entry = new HistoryEntry(before, after);
        if (entry.memoryCost() > UNDO_TEXT_LIMIT) {
            clearHistory();
            return;
        }
        undo.addLast(entry);
        undoBytes += entry.memoryCost();
        redo.clear();
        redoBytes = 0;
        while (undo.size() > UNDO_LIMIT || undoBytes > UNDO_TEXT_LIMIT) {
            HistoryEntry removed = undo.removeFirst();
            undoBytes -= removed.memoryCost();
        }
    }

    private SoulKeysCommandResult undo(SoulKeysVimEditor editor) {
        SoulKeysVimEditor.Snapshot current = safeSnapshot(editor);
        if (current == null) return SoulKeysCommandResult.UNSUPPORTED;
        HistoryEntry entry = undo.peekLast();
        if (entry == null) return SoulKeysCommandResult.NO_OP;
        if (!entry.identity.equals(current.identity) || !entry.after.equals(current.text)) {
            clearHistory();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        if (!editor.replaceDocument(entry.after, entry.before,
                entry.beforeStart, entry.beforeEnd)) {
            clearHistory();
            return SoulKeysCommandResult.FAILED;
        }
        undo.removeLast();
        undoBytes -= entry.memoryCost();
        redo.addLast(entry);
        redoBytes += entry.memoryCost();
        resetPreferredColumn();
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult redo(SoulKeysVimEditor editor) {
        SoulKeysVimEditor.Snapshot current = safeSnapshot(editor);
        if (current == null) return SoulKeysCommandResult.UNSUPPORTED;
        HistoryEntry entry = redo.peekLast();
        if (entry == null) return SoulKeysCommandResult.NO_OP;
        if (!entry.identity.equals(current.identity) || !entry.before.equals(current.text)) {
            clearHistory();
            return SoulKeysCommandResult.UNSUPPORTED;
        }
        if (!editor.replaceDocument(entry.before, entry.after,
                entry.afterStart, entry.afterEnd)) {
            clearHistory();
            return SoulKeysCommandResult.FAILED;
        }
        redo.removeLast();
        redoBytes -= entry.memoryCost();
        undo.addLast(entry);
        undoBytes += entry.memoryCost();
        resetPreferredColumn();
        return SoulKeysCommandResult.EXECUTED;
    }

    private SoulKeysCommandResult repeatLastChange(SoulKeysVimEditor editor,
            SoulKeysVimEditor.Snapshot before, int count, boolean explicitCount) {
        if (lastChange == null || before == null) return SoulKeysCommandResult.NO_OP;
        int repetitions = explicitCount ? Math.max(1, count)
                : Math.max(1, lastChange.count);

        if ("change".equals(lastChange.action) && "c".equals(lastChange.operator)) {
            if (lastChange.baseStart < 0 || lastChange.baseEnd < lastChange.baseStart) {
                return SoulKeysCommandResult.UNSUPPORTED;
            }
            SoulKeysVimMotion.Range range;
            if ("substitute-character".equals(lastChange.motion)) {
                range = SoulKeysVimMotion.createRange(before.point(),
                        advanceGraphemes(before.text, before.point(), repetitions),
                        SoulKeysVimMotion.RangeKind.CHARACTERWISE);
            } else if ("substitute-line".equals(lastChange.motion)) {
                range = lineRange(before.text, before.point(), repetitions);
            } else if (lastChange.textObject != null) {
                SoulKeysVimTextObject.Selection selected = SoulKeysVimTextObject.select(
                        before.text, before.point(), lastChange.textObject, repetitions);
                range = selected.supported && selected.found ? selected.range : null;
            } else {
                SoulKeysVimMotion.Move move = resolveMotion(before.text,
                        before.point(), lastChange.motion, repetitions, true, editor, before);
                if (!move.supported) return SoulKeysCommandResult.UNSUPPORTED;
                if (!move.found) return SoulKeysCommandResult.NO_OP;
                range = SoulKeysVimMotion.operatorRange(
                        before.text, before.point(), move, lastChange.motion);
            }
            if (range == null) return SoulKeysCommandResult.NO_OP;
            String inserted = repeat(lastChange.insertedText,
                    explicitCount ? repetitions : 1);
            int cursor = range.start + inserted.length();
            return replaceAndRecord(editor, before, range.start, range.end,
                    inserted, cursor, cursor, false);
        }

        if ("case".equals(lastChange.action)) {
            SoulKeysVimMotion.Range range;
            if (lastChange.textObject != null) {
                SoulKeysVimTextObject.Selection selected = SoulKeysVimTextObject.select(
                        before.text, before.point(), lastChange.textObject, repetitions);
                range = selected.supported && selected.found ? selected.range : null;
            } else if ("line".equals(lastChange.motion)) {
                range = lineRange(before.text, before.point(), repetitions);
            } else {
                SoulKeysVimMotion.Move move = resolveMotion(before.text,
                        before.point(), lastChange.motion, repetitions, true, editor, before);
                if (!move.supported) return SoulKeysCommandResult.UNSUPPORTED;
                if (!move.found) return SoulKeysCommandResult.NO_OP;
                range = SoulKeysVimMotion.operatorRange(
                        before.text, before.point(), move, lastChange.motion);
            }
            if (range == null || range.isEmpty()) return SoulKeysCommandResult.NO_OP;
            String selectedText = before.text.substring(range.start, range.end);
            String replacement;
            if ("gu".equals(lastChange.operator)) {
                replacement = selectedText.toLowerCase(Locale.ROOT);
            } else if ("gU".equals(lastChange.operator)) {
                replacement = selectedText.toUpperCase(Locale.ROOT);
            } else {
                replacement = toggleCase(selectedText);
            }
            if (replacement.equals(selectedText)) return SoulKeysCommandResult.NO_OP;
            return replaceAndRecord(editor, before, range.start, range.end,
                    replacement, range.start, range.start, false);
        }

        if ("d".equals(lastChange.operator)) {
            if ("block".equals(lastChange.textObject)) return SoulKeysCommandResult.UNSUPPORTED;
            if ("line".equals(lastChange.motion)) {
                return deleteRange(before, editor,
                        lineRange(before.text, before.point(), repetitions), null);
            }
            if (lastChange.motion == null) return SoulKeysCommandResult.UNSUPPORTED;
            SoulKeysVimMotion.Move move = resolveMotion(before.text,
                    before.point(), lastChange.motion, repetitions, true, editor, before);
            if (!move.supported) return SoulKeysCommandResult.UNSUPPORTED;
            if (!move.found) return SoulKeysCommandResult.NO_OP;
            SoulKeysVimMotion.Range range = SoulKeysVimMotion.operatorRange(
                    before.text, before.point(), move, lastChange.motion);
            if (range == null) return SoulKeysCommandResult.NO_OP;
            return deleteRange(before, editor, range, null);
        }
        if ("x".equals(lastChange.operator)) {
            int end = advanceGraphemes(before.text, before.point(), repetitions);
            return deleteRange(before, editor,
                    SoulKeysVimMotion.createRange(before.point(), end,
                            SoulKeysVimMotion.RangeKind.CHARACTERWISE), null);
        }

        if ("replace".equals(lastChange.action)
                || "insert-before".equals(lastChange.action)
                || "insert-after".equals(lastChange.action)
                || "insert-line-start".equals(lastChange.action)
                || "insert-line-end".equals(lastChange.action)
                || "open-line-below".equals(lastChange.action)
                || "open-line-above".equals(lastChange.action)
                || "replace-mode".equals(lastChange.action)) {
            int start = offsetByGraphemes(before.text, before.point(),
                    lastChange.startGraphemeDelta);
            if ("insert-before".equals(lastChange.action)) start = before.point();
            else if ("insert-after".equals(lastChange.action)) {
                start = advanceGraphemes(before.text, before.point(), 1);
            } else if ("insert-line-start".equals(lastChange.action)) {
                start = firstNonBlank(before.text, SoulKeysVimMotion.lineStart(before.text, before.point()),
                        SoulKeysVimMotion.lineEnd(before.text, before.point()));
            } else if ("insert-line-end".equals(lastChange.action)
                    || "open-line-below".equals(lastChange.action)) {
                start = SoulKeysVimMotion.lineEnd(before.text, before.point());
            } else if ("open-line-above".equals(lastChange.action)) {
                start = SoulKeysVimMotion.lineStart(before.text, before.point());
            } else if ("replace-mode".equals(lastChange.action)) {
                start = before.point();
            }
            int deleteCount = SoulKeysVimMotion.graphemeCount(lastChange.deletedText)
                    * repetitions;
            int end = advanceGraphemes(before.text, start, deleteCount);
            String replacement = repeat(lastChange.insertedText, repetitions);
            int cursor = start + replacement.length();
            return replaceAndRecord(editor, before, start, end, replacement,
                    cursor, cursor, false);
        }
        return SoulKeysCommandResult.UNSUPPORTED;
    }

    private SoulKeysCommandResult deleteRange(SoulKeysVimEditor.Snapshot before,
            SoulKeysVimEditor editor, SoulKeysVimMotion.Range range, String selectedRegister) {
        if (range == null || range.isEmpty()) return SoulKeysCommandResult.NO_OP;
        String deleted = before.text.substring(range.start, range.end);
        if (!editor.replace(range.start, range.end, "")) return SoulKeysCommandResult.FAILED;
        registers.delete(deleted, range.kind == SoulKeysVimMotion.RangeKind.LINEWISE
                ? SoulKeysVimRegisters.Kind.LINEWISE : SoulKeysVimRegisters.Kind.CHARACTERWISE,
                selectedRegister);
        marks.adjustEdit(range.start, range.end, 0);
        if (!editor.setSelection(range.start, range.start)) return SoulKeysCommandResult.FAILED;
        completeMutation(before, editor);
        return SoulKeysCommandResult.EXECUTED;
    }

    private static SoulKeysVimMotion.Range lineRange(String text, int point, int count) {
        int line = SoulKeysVimMotion.lineNumber(text, point);
        int last = Math.min(SoulKeysVimMotion.lineCount(text) - 1,
                line + Math.max(1, count) - 1);
        int start = SoulKeysVimMotion.lineStartByNumber(text, line);
        int lastStart = SoulKeysVimMotion.lineStartByNumber(text, last);
        int end = SoulKeysVimMotion.lineEnd(text, lastStart);
        int next = SoulKeysVimMotion.nextLineStart(text, end);
        if (next >= 0) end = next;
        return SoulKeysVimMotion.createRange(start, end, SoulKeysVimMotion.RangeKind.LINEWISE);
    }

    private static int firstNonBlank(String text, int start, int end) {
        int position = start;
        while (position < end && SoulKeysVimMotion.isWhitespaceAt(text, position)) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position) break;
            position = next;
        }
        return position;
    }

    private static int offsetByGraphemes(String text, int point, int delta) {
        return delta < 0 ? retreatGraphemes(text, point, -delta)
                : advanceGraphemes(text, point, delta);
    }

    private static int graphemeDistance(String text, int from, int to) {
        if (from <= to) {
            return SoulKeysVimMotion.graphemeCount(text.substring(
                    Math.max(0, from), Math.min(text.length(), to)));
        }
        return -SoulKeysVimMotion.graphemeCount(text.substring(
                Math.max(0, to), Math.min(text.length(), from)));
    }

    private static TextChange diff(String before, String after) {
        int[] beforeBoundaries = SoulKeysVimMotion.graphemeBoundaries(before);
        int[] afterBoundaries = SoulKeysVimMotion.graphemeBoundaries(after);
        int beforeCount = beforeBoundaries.length - 1;
        int afterCount = afterBoundaries.length - 1;
        int prefix = 0;
        while (prefix < beforeCount && prefix < afterCount
                && before.substring(beforeBoundaries[prefix], beforeBoundaries[prefix + 1])
                        .equals(after.substring(afterBoundaries[prefix], afterBoundaries[prefix + 1]))) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < beforeCount - prefix && suffix < afterCount - prefix
                && before.substring(beforeBoundaries[beforeCount - suffix - 1],
                        beforeBoundaries[beforeCount - suffix])
                        .equals(after.substring(afterBoundaries[afterCount - suffix - 1],
                                afterBoundaries[afterCount - suffix]))) {
            suffix++;
        }
        int beforeStart = beforeBoundaries[prefix];
        int beforeEnd = beforeBoundaries[beforeCount - suffix];
        int afterStart = afterBoundaries[prefix];
        int afterEnd = afterBoundaries[afterCount - suffix];
        return new TextChange(beforeStart,
                before.substring(beforeStart, beforeEnd),
                after.substring(afterStart, afterEnd));
    }

    private static int advanceGraphemes(String text, int point, int count) {
        int position = SoulKeysVimMotion.snapToBoundary(text, point);
        for (int i = 0; i < Math.max(0, Math.min(MAX_EDIT_COUNT, count)); i++) {
            int next = SoulKeysVimMotion.nextBoundary(text, position);
            if (next <= position || next > text.length()) break;
            position = next;
        }
        return position;
    }

    private static int retreatGraphemes(String text, int point, int count) {
        int position = SoulKeysVimMotion.snapToBoundary(text, point);
        for (int i = 0; i < Math.max(0, Math.min(MAX_EDIT_COUNT, count)); i++) {
            int previous = SoulKeysVimMotion.previousBoundary(text, position);
            if (previous >= position || previous < 0) break;
            position = previous;
        }
        return position;
    }

    private static int clampNormalPoint(String text, int target) {
        if (text.isEmpty()) return 0;
        int position = SoulKeysVimMotion.snapToBoundary(text,
                Math.max(0, Math.min(text.length(), target)));
        int start = SoulKeysVimMotion.lineStart(text, position);
        int end = SoulKeysVimMotion.lineEnd(text, position);
        if (position >= end && end > start) position = SoulKeysVimMotion.previousBoundary(text, end);
        return position;
    }

    private static String newlineFor(String text) {
        return text.contains("\r\n") ? "\r\n" : "\n";
    }

    private static boolean containsLineBreak(String text) {
        return text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
    }

    private int pointForCommand(SoulKeysVimEngine.Command command,
            SoulKeysVimEditor.Snapshot snapshot) {
        return isVisual(command.sourceMode) && visualActive >= 0
                ? visualActive : snapshot.point();
    }

    private static boolean setVisualSelection(SoulKeysVimEditor editor, String text,
            SoulKeysVimEngine.Mode mode, int anchor, int active) {
        if (mode == SoulKeysVimEngine.Mode.VISUAL_LINE) {
            int firstLine = Math.min(SoulKeysVimMotion.lineNumber(text, anchor),
                    SoulKeysVimMotion.lineNumber(text, active));
            int lastLine = Math.max(SoulKeysVimMotion.lineNumber(text, anchor),
                    SoulKeysVimMotion.lineNumber(text, active));
            int start = SoulKeysVimMotion.lineStartByNumber(text, firstLine);
            int lastStart = SoulKeysVimMotion.lineStartByNumber(text, lastLine);
            int end = SoulKeysVimMotion.lineEnd(text, lastStart);
            int afterEnd = SoulKeysVimMotion.nextLineStart(text, end);
            if (afterEnd >= 0) end = afterEnd;
            return editor.setSelection(start, end);
        }
        if (mode == SoulKeysVimEngine.Mode.VISUAL_CHARACTER) {
            int low = Math.min(anchor, active);
            int high = Math.max(anchor, active);
            int end = high < text.length() ? SoulKeysVimMotion.nextBoundary(text, high) : high;
            return active < anchor ? editor.setSelection(end, low)
                    : editor.setSelection(low, end);
        }
        return editor.setSelection(anchor, active);
    }

    private static boolean isInsertAction(String action) {
        return "insert-before".equals(action) || "insert-after".equals(action)
                || "insert-line-start".equals(action) || "insert-line-end".equals(action)
                || "open-line-below".equals(action) || "open-line-above".equals(action);
    }

    private static boolean isNavigationKey(String key) {
        return "Left".equals(key) || "Right".equals(key) || "Up".equals(key)
                || "Down".equals(key) || "Home".equals(key) || "End".equals(key);
    }

    private static boolean isVisual(SoulKeysVimEngine.Mode mode) {
        return mode == SoulKeysVimEngine.Mode.VISUAL_CHARACTER
                || mode == SoulKeysVimEngine.Mode.VISUAL_LINE
                || mode == SoulKeysVimEngine.Mode.VISUAL_BLOCK;
    }

    private static SoulKeysVimEditor.Snapshot safeSnapshot(SoulKeysVimEditor editor) {
        if (editor == null || !editor.isSafeForTextCommands()) return null;
        SoulKeysVimEditor.Snapshot snapshot = editor.snapshot();
        return SoulKeysVimEditor.isValid(snapshot) ? snapshot : null;
    }

    private void collapseNormalCursor(SoulKeysVimEditor editor) {
        SoulKeysVimEditor.Snapshot snapshot = safeSnapshot(editor);
        if (snapshot != null) {
            int point = clampNormalPoint(snapshot.text, snapshot.point());
            editor.setSelection(point, point);
        }
        visualAnchor = -1;
        visualActive = -1;
    }

    private static String repeat(String value, int count) {
        StringBuilder result = new StringBuilder(value.length()
                * Math.max(0, Math.min(MAX_EDIT_COUNT, count)));
        for (int i = 0; i < Math.max(0, Math.min(MAX_EDIT_COUNT, count)); i++) {
            result.append(value);
        }
        return result.toString();
    }

    private void resetPreferredColumn() {
        resetLogicalPreferredColumn();
        resetViewportPreferredColumn();
    }

    private void resetLogicalPreferredColumn() {
        goalColumn=-1;
        verticalMotionCursor=-1;
        verticalMotionText=null;
        verticalMotionIdentity=null;
    }

    private void resetViewportPreferredColumn() {
        viewportGoalX=Float.NaN;
        viewportMotionCursor=-1;
        viewportMotionText=null;
        viewportMotionIdentity=null;
    }

    private void clearHistory() {
        undo.clear();
        redo.clear();
        undoBytes = 0;
        redoBytes = 0;
    }

    /** Closes editor-session transactions before Android ends or hides the input view. */
    public synchronized void finishSession(SoulKeysVimEditor editor) {
        SoulKeysVimEngine.Mode mode = engine.mode();
        if (mode == SoulKeysVimEngine.Mode.INSERT
                || mode == SoulKeysVimEngine.Mode.REPLACE) {
            finishInsertTransaction(editor);
            collapseNormalCursor(editor);
        } else if (isVisual(mode) && editor != null && editor.isSafeForTextCommands()
                && visualActive >= 0) {
            editor.setSelection(visualActive, visualActive);
        }
        clearVisualState();
        resetPreferredColumn();
        engine.cancelToNormal();
    }

    public synchronized void reset() {
        engine.reset();
        registers.clear();
        marks.clear();
        search.clear();
        clearHistory();
        visualAnchor = -1;
        visualActive = -1;
        previousVisualAnchor = -1;
        previousVisualActive = -1;
        previousVisualMode = SoulKeysVimEngine.Mode.VISUAL_CHARACTER;
        resetPreferredColumn();
        lastFind = null;
        insertBefore = null;
        insertRecipe = null;
        insertMarksAdjusted = false;
        insertTransaction = false;
        insertIdentity = "";
        blockInsertPositions = null;
        lastChange = null;
    }

    public synchronized boolean expire(long now, SoulKeysVimEditor editor) {
        boolean expired = engine.expire(now, SoulKeysVimKeymap.PREFIX_TIMEOUT_MS);
        if (expired && editor != null && !isVisual(engine.mode())) {
            collapseNormalCursor(editor);
        }
        return expired;
    }

    public synchronized int undoDepth() {
        return undo.size();
    }

    public synchronized int redoDepth() {
        return redo.size();
    }
}
