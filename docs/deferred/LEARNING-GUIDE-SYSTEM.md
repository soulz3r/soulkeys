# SoulKeys learning guide system

## Product intent

The guides are tutorials, not shortcut dictionaries. A first-time learner should be able to open a mode, start at lesson one, understand the key notation, watch the action, try it in an editable field using the real SoulKeys keyboard, check the result, and move to the next lesson without needing prior Emacs, Readline, or Vim knowledge.

## Shared curriculum model

All editing profiles use the same conceptual lesson model:

- **Mode:** Readline, Emacs, or Vim.
- **Chapter:** a learning goal such as navigation, deletion, selection, search, insertion, or configuration.
- **Lesson:** one command or a tightly related command group.
- **Prerequisites:** earlier concepts required by the lesson.
- **Binding:** effective runtime shortcut, including user overrides and disabled state.
- **Explanation:** what it does, when to use it, and the plain-language keypress sequence.
- **Walkthrough:** before state, ordered key presses, intermediate state, and after state.
- **Practice:** a dedicated editable input with a reset sample and a task prompt.
- **Self-check:** compares the learner's resulting text with the expected result where the command has a deterministic text result. Cursor-only and host-dependent operations need a behavior-specific check rather than pretending text equality proves success.
- **Related modes:** explicitly classified as equivalent, similar, different, or unavailable. Never infer equivalence because two modes happen to use the same key.

The curriculum data must remain independent of Android views. The guide UI renders the model; the runtime keymap remains the source of truth for the active shortcut.

## Beginner learning path

### Emacs
1. Start here: editor, point, mark, region, Ctrl, Meta/Alt, and how to tap, latch, lock, hold, and unlock modifiers.
2. Move around: character, line, visual line, word, sentence, paragraph, and buffer movement.
3. Edit text: delete, kill, copy, yank, kill ring, and yank rotation.
4. Select text: mark, region, exchange point and mark, select buffer, and word/paragraph marking.
5. Search: forward/reverse incremental search, repeat, backspace, accept, and cancel.
6. Insert and format: newline, open-line, indentation, quoted insertion, whitespace and joining.
7. Transform text: transpose and case conversion.
8. Prefixes and arguments: C-x, M-g, C-u, digits, negative arguments, and C-g cancellation.
9. Configure Emacs: inspect effective bindings, customize shortcuts, resolve conflicts, disable and restore defaults.

### Readline
1. Start here: line editing, Ctrl/Meta notation, and modifier use.
2. Move around: line, character, and word movement.
3. Remove and restore: C-w whitespace word-rubout, C-u line discard, C-k line kill, and C-y yank.
4. Search and history-related behavior supported by SoulKeys.
5. Configure Readline bindings and understand the difference between a keyboard layout and an editing profile.

### Vim
The shared framework reserves the Vim guide and lesson model, but the guide must clearly say that Vim editing is unavailable until the Vim engine milestone is implemented. Do not show executable-looking practice tasks for commands that cannot run.

## Cross-mode comparison rules

The comparison must teach meaning, not just shortcut spelling.

| Concept | Readline | Emacs | Relationship |
| --- | --- | --- | --- |
| Start of line | C-a | C-a | Equivalent |
| End of line | C-e | C-e | Equivalent |
| Previous word | M-b | M-b | Equivalent intent |
| Next word | M-f | M-f | Equivalent intent |
| Kill next word | M-d | M-d | Equivalent intent |
| Kill previous word | M-Backspace | M-Backspace | Equivalent intent |
| Kill to line end | C-k | C-k | Similar; explain edge behavior |
| Yank newest kill | C-y | C-y | Similar shared workflow |
| C-w | Delete backward to whitespace | Kill active mark/point region | Same key, different meaning |
| C-u | Readline line-discard behavior | Start universal numeric argument | Same key, different meaning |
| M-y | No default yank rotation | Rotate the previous yank | No direct Readline equivalent |

If a command has no real counterpart, say so. If the behavior depends on the Android editor's `InputConnection` capabilities, say that too.

## Lesson page interaction contract

Every lesson page must include, in this order:

1. Breadcrumb and chapter/lesson navigation.
2. Learning objective and a short prerequisite reminder.
3. Plain-language explanation with one everyday use case.
4. Shortcut card showing the effective binding and exactly how to press it.
5. A step-by-step animated demo with Play, Replay, and Reset. The animation returns to its initial state when complete; pressing Play again starts from the beginning.
6. A dedicated practice field prefilled with the exact example. It must receive actual SoulKeys IME input, not a fake command simulator.
7. A task prompt that tells the learner where to place the cursor or selection and which shortcut to try.
8. A self-check with a clear success/failure explanation. Where a host capability prevents the operation, report unsupported rather than a false failure.
9. A related Readline/Emacs/Vim comparison when one exists.
10. A configuration action that opens the binding editor for the lesson's command, showing custom overrides and disabled state.

The learner must be able to move between lesson pages without losing their current lesson, chapter position, or practice text unexpectedly.

## Configuration integration

The lesson's displayed shortcut is resolved from the active keymap, not duplicated in tutorial strings. Show whether the binding is default, customized, disabled, or unavailable. A custom binding changes the shortcut card and demo key sequence. A disabled command remains explainable but its lesson must say that the command is disabled until re-enabled or rebound.

## Current implementation in 0.0.8.4

The guide now uses a three-level page structure for both Emacs and Readline:

1. **Overview:** explains the key notation and learning flow, then lists the available chapters.
2. **Chapter:** shows a focused list of lessons for one topic, with the effective shortcut and a short description.
3. **Lesson:** opens one command at a time. The page shows the active shortcut, beginner-facing explanation, practical example, common warning where relevant, animated editor walkthrough, dedicated editable practice field, expected result, self-check, reset, and related-mode explanation.

The lesson lists are generated from the active Emacs binding map and the built-in Readline map. A lesson displays the binding currently associated with that command rather than keeping a second, stale shortcut list in the UI. The page header back action returns to its parent, and the lesson footer provides previous, chapter, and next navigation.

Each practice field is an actual Android text input connected to the SoulKeys IME. It is not a simulated command executor. The practice checker verifies the exact command sequence emitted by the SoulKeys dispatcher through a private InputConnection signal, then verifies the full document text and the final cursor or selection, including selection direction. A learner cannot pass by typing or pasting the expected text, choosing a different shortcut that happens to reach the same position, or tapping/dragging the cursor to the target. Touch changes invalidate the attempt and require Reset. The first tap only focuses the field; the prescribed starting cursor/selection is restored.

Multi-step concepts such as mark-and-copy, copy-and-yank, and yank rotation are taught as complete command sequences, not as isolated one-key exercises. Each scenario specifies the required command sequence independently from its expected editor state. Tests cover missing commands, wrong commands, touch changes, incorrect cursor positions, reversed selections, multiline documents, and text edits. The result message is invalidated whenever the learner changes the practice state after checking.

The guide deliberately does not award automatic passes for operations whose result cannot be observed reliably in this field, such as viewport scrolling, host-dependent undo/redo, disabled bindings, and opening a separate binding screen. These lessons still provide a guided task and explain exactly why grading is unavailable. A text field must not claim to verify a viewport or hidden keyboard state.

The Emacs and Readline guides remain separate profiles. Related-mode notes explain when commands are equivalent, merely similar, or intentionally different, especially C-w and C-u. Mark exercises show C-Space for Emacs and C-@ for Readline. The Vim guide remains a clearly marked non-executable placeholder until the Vim editing engine exists.

The shared curriculum model is the source of truth consumed by both guide renderers. Each lesson owns its resolved key sequence, active binding status, prerequisites, usage explanation, common mistake, host limitations, demo example and practice/self-check scenario. The same model groups lessons into chapters and provides related-mode comparisons in both directions. A future Vim guide is represented by the model, but Vim lessons are never presented as executable in this release.

Completion is stored separately for Readline and Emacs in SharedPreferences. Passing a deterministic practice check marks the lesson complete; a host-dependent guided-only lesson can be marked reviewed manually. Chapter and overview pages show completion totals and offer a mode-specific reset. Practice text, selection/cursor offsets and the observed command trace are also persisted per lesson, so moving between lessons or evicting a page from the bounded Settings cache does not silently discard an unfinished exercise. Reset clears the entire mode-specific progress namespace, including records for old custom lessons.

Emacs lessons read their binding state from the effective runtime keymap. The lesson explains whether a command has its built-in shortcut, a custom active shortcut, a disabled default or a reassigned shortcut. From the lesson itself, the learner can configure a binding, disable that shortcut or restore its preset mapping. Shortcut conflicts and unsupported command names are rejected by the same keybinding store used by Settings. The Readline guide shares the same curriculum and practice renderer, but its preset remains a separate command map.

The user has confirmed the existing 0.0.8.4 build runs correctly on their physical Android phone. The final updated candidate still needs the local source/Android build gate and the 0.0.8.4 release checklist after these changes are synchronized. Host-dependent or otherwise unobservable behavior remains guided-only; Vim remains an explanatory placeholder until its editing engine exists.
