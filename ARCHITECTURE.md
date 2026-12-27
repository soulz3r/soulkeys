# SoulKeys architecture

## Product and engineering boundaries

SoulKeys is an Android input method with four planned editing profiles: Standard, Readline, Emacs, and Vim. The 0.1.0 target adds a Standard QWERTY layout, complete supported Emacs and Vim profiles, a configurable default seventh-row mode line, a Standard completion menu, and a user-managed character panel.

The implementation must keep product behavior independent from the retained Hacker's Keyboard foundation. Do not solve a feature by adding another unrelated branch to <code>LatinIME</code> or by making Settings responsible for runtime behavior.

## Retained Hacker's Keyboard foundation

The upstream revision is pinned in <code>UPSTREAM.md</code>. The following components remain useful:

- <code>Keyboard</code> and <code>LatinKeyboard</code>: keyboard data model, row/key geometry, and layout behavior.
- <code>LatinKeyboardBaseView</code> and <code>LatinKeyboardView</code>: drawing, hit testing, pointer tracking, swipe, and repeat behavior.
- <code>KeyDetector</code>, <code>PointerTracker</code>, and supporting classes: the retained touch-input/rendering pipeline.
- <code>LatinIME</code>: Android <code>InputMethodService</code> lifecycle and Android <code>InputConnection</code> integration.

The upstream checkout is fetched into a disposable directory. <code>scripts/prepare-source.py</code> creates the prepared build tree and applies SoulKeys-owned overlays and transformations. Never edit the fetched checkout directly.

## Runtime layers

### 1. Input adapters

Android currently provides two event-entry paths:

- Soft-keyboard touch events enter through <code>LatinKeyboardView</code>/<code>PointerTracker</code> and the IME's <code>onPress</code>, <code>onKey</code>, <code>onRelease</code>, and cancellation callbacks.
- Physical keyboard events enter through <code>InputMethodService</code> key callbacks and Android <code>KeyEvent</code> metadata.

These paths are not identical at the raw-event or modifier-lifecycle level. The adapters must normalize the key name and modifier state before dispatch. The selected profile's command resolver must not know whether an event came from touch or hardware.

`SoulKeysInputController` is the normalized event and Ctrl/Alt modifier owner. It tracks source-specific held keys and down/repeat/up/cancel events, owns the soft Ctrl/Alt tap-to-latch and lock lifecycle through its internal `SoulKeysInputState`, combines that state with normalized hardware Ctrl/Alt snapshots, and clears state at input-session boundaries. Cancellation is source-isolated: a cancelled touch gesture cannot clear a modifier that is still held on a physical keyboard.

`SoulKeysSoftInputAdapter` is the narrow compatibility boundary around the retained touch renderer. It translates renderer press, repeat, release, and cancellation callbacks into normalized controller events. The repeat callback is emitted by the patched `PointerTracker` only for actual timed repeat events. The hardware adapter at the `LatinIME` key callback boundary converts Android key codes and Meta masks into normalized controller events; Android-specific masks are not used by editing command resolution. Command handling reads the controller's modifier snapshot, while the existing `SoulKeysEmacsEngine` resolves normalized key names against the selected Readline or Emacs preset map.

The legacy view still owns drawing, hit testing, swipe detection, and pointer tracking. Shift keeps its existing dedicated shift state machine; the shared controller centralizes the Ctrl/Alt lifecycle targeted by 0.0.8.2. The renderer remains an adapter, not a second owner of Ctrl/Alt state.

### 2. Mode manager and editing engines

Mode selection is a product-level concern, separate from internal mode state:

- Standard is the everyday typing engine.
- The Readline profile owns an independent line-editing keymap, including whitespace-delimited `C-w` word rubout, line deletion, word operations, search, and numeric arguments. Its terminal-history and completion functions are not exposed as Android text-field operations.
- The Emacs profile defines its own command map, prefix sequences, numeric arguments, mark/point semantics, and kill-ring behavior. `C-w` remains region killing; `M-Backspace` and `M-d` delete words. Prefix dispatch is shared with Readline. `SoulKeysEmacsCommandExecutor` owns platform-independent command semantics through a capability-aware editor interface, while `SoulKeysEditorAdapter` is the Android `InputConnection` boundary. The generated IME routes Emacs commands through that executor and reports its explicit result states.
- Vim will own a separate modal state machine and command grammar. Vim Normal/Insert/Visual states must never be confused with switching between Standard, Emacs, and Vim.

Visual-row Vim motions use an optional editor-owned viewport bridge. A cooperating host publishes a bounded immutable mapping of visual rows, grapheme-boundary UTF-16 offsets, caret X coordinates and viewport bounds through an opt-in Binder attached to EditorInfo extras. The response contains no document text and is accepted only when its length, selection and document fingerprint match the complete safe snapshot. Editors without the bridge, stale maps, malformed maps or targets outside the supplied row window report unsupported rather than guessing from logical lines. See <code>docs/VIM-EDITOR-BRIDGE.md</code> for the host integration contract.

The normalized input owner is <code>SoulKeysInputController</code>. It embeds the pure <code>SoulKeysInputState</code> machine for soft Ctrl/Alt tap-to-latch, held chords, one-shot consumption, double-tap locking, unlock, and cancellation. The controller adds source-aware held-key tracking, normalized repeat/release events, hardware modifier snapshots, source-specific cancellation, and full session reset. Host-JVM tests cover those transitions and the adapter boundary.

The shared command-sequence dispatcher is <code>SoulKeysEmacsEngine</code>. It accepts normalized key names and modifier flags and returns explicit resolution states:

- <code>NOT_HANDLED</code>
- <code>PREFIX_PENDING</code>
- <code>COMMAND</code>
- <code>DISABLED</code>
- <code>UNBOUND_SEQUENCE</code>

It owns multi-key prefix state and timeout handling. The dispatcher accepts the selected preset map. The Emacs map remains in <code>SoulKeysKeymap</code>; Readline uses <code>SoulKeysReadlineKeymap</code>. Custom preference overrides remain Emacs-specific in <code>SoulKeysKeymapStore</code>.

### 3. Binding and command registry

<code>SoulKeysKeymap</code> is the canonical source for Emacs default shortcuts. <code>SoulKeysReadlineKeymap</code> is the independent Readline preset. Shared normalization, prefix detection, and conflict validation remain in <code>SoulKeysKeymap</code>; custom preference overrides are Emacs-specific.

<code>SoulKeysEditorCommands</code> validates the known command identifiers. The Emacs learning reference is described by <code>SoulKeysEmacsGuide</code>, and Readline by <code>SoulKeysReadlineGuide</code>. Both derive shortcut strings from their active preset maps rather than maintaining a second shortcut list. Every default command must have a guide entry, and the foundation test enforces that coverage.

A command is not complete merely because a shortcut resolves. It must also have a reachable on-screen input path, successful editor behavior where supported, an explanation in Settings, and a regression test.

### 4. Editor adapter and command execution

Android text editing is performed through <code>InputConnection</code> and <code>EditorInfo</code>. <code>SoulKeysEditorAdapter</code> is the policy boundary for:

- Text before/after the cursor.
- Complete extracted-text snapshots.
- Terminal ownership.
- Password and no-personalized-learning restrictions.
- Explicit host support for undo/redo.

Pure cursor, word, line, paragraph, search, Unicode and bounded edit-plan calculations belong in <code>SoulKeysReadline</code>, not in Android views. Its <code>Edit</code> values describe deletion before/after point, replacement text and killed text. The generated IME handler applies those same plans through one <code>applySoulKeysEdit</code> boundary. Host-JVM tests apply the plans to a text/cursor model and assert the resulting content and cursor, so the tested calculation is also the one used by Android.

<code>LatinIME</code> still contains transitional Android command-execution integration generated by <code>prepare-source.py</code>. The current milestone separates binding resolution and several editor algorithms from the large IME handler; command execution is not yet a fully standalone platform-independent subsystem. Continue moving operation logic behind testable interfaces in small steps rather than claiming the migration is complete.

Region operations return <code>SoulKeysCommandResult</code>:

- <code>EXECUTED</code>: the editor accepted the requested operation.
- <code>NO_OP</code>: the command was valid but no region was active.
- <code>UNSUPPORTED</code>: the host did not expose the information required for the operation.
- <code>FAILED</code>: the host rejected the attempted edit.

The shortcut remains consumed when a valid command is attempted, but failed/unsupported region operations provide visible feedback. A no-region Emacs <code>C-w</code> is a valid no-op under kill-region semantics; Emacs word deletion uses <code>M-Backspace</code> or <code>M-d</code>. Readline <code>C-w</code> instead performs whitespace-delimited backward word deletion.

### 4a. Emacs command execution contract

The 0.0.8.3 command layer is separate from key resolution. The resolver identifies a command; the executor applies its documented behavior through an editor contract and returns a `SoulKeysCommandResult`. A shortcut being consumed is not proof that an edit succeeded.

The result states are:

- `NOT_HANDLED`: this executor does not own the command.
- `PENDING`: the command has armed a multi-step interaction such as a prefix, numeric argument, search or quoted insertion.
- `EXECUTED`: the host accepted the requested state or text change.
- `NO_OP`: the command was valid but had no effect, for example a kill-region with no active region.
- `UNSUPPORTED`: the editor does not expose the required safe capability.
- `FAILED`: the host rejected a requested cursor, selection, undo, redo or text operation.
- `CANCELLED`: an active interaction was explicitly cancelled and its origin state restored where applicable.

The Emacs command contract records, for every registered command, its exact effect, point/mark result, signed-argument behavior, required editor capability and cancellation behavior. The guide and the host-JVM command tests must cover the same registry. A command cannot be advertised as implemented merely because its identifier normalizes or its binding resolves.

The fake editor models a complete document, UTF-16 storage offsets, Unicode code-point movement, point, mark, selection, kill-ring history and optional undo/redo support. Tests assert resulting text and positions after command execution. Android adapters translate those operations to `InputConnection`; a missing capability must become `UNSUPPORTED`, never a fabricated success. The adapter must not expose a complete document when the host supplies only a partial extracted-text window.

Search, numeric arguments and quoted insertion are stateful interactions. They report `PENDING` while awaiting input and `CANCELLED` when aborted. Yank rotation is valid only immediately after a successful yank; any unrelated command invalidates the rotation target.

### 5. Terminal and privacy policy

Terminal ownership is checked before any editor text read. A <code>TYPE_NULL</code> terminal receives supported Ctrl control bytes and Escape-prefixed Meta sequences. SoulKeys must not inspect, select, delete, or rewrite the terminal's command buffer.

Password and <code>IME_FLAG_NO_PERSONALIZED_LEARNING</code> fields are restricted. Commands must not read surrounding or extracted text in those fields. A restricted field may expose a selection operation, but copying text is unavailable when reading is forbidden.

Full-buffer operations require a complete extracted-text snapshot, bounded to 65,536 UTF-16 code units. A partial or oversized snapshot must never be treated as the whole document. Line and word operations use bounded surrounding-text windows and must not make destructive partial edits when the required boundary is unknown.

Undo and redo are not universal Android editor APIs. They are sent only when the host explicitly advertises the matching capability through <code>EditorInfo.extras</code>.

## Settings and learning UI

<code>SoulKeysSettingsActivity</code> is the user-facing settings hub. Settings panels modify persisted configuration; they do not own keyboard execution.

The Emacs guide includes:
- Ctrl/Meta shortcut conventions and prefix-sequence instructions.
- Practical command examples and workflows.
- A local practice editor.
- A live binding reference generated from <code>SoulKeysEmacsGuide</code> plus the active keymap.
- Custom overrides and disabled mappings.

The Vim guide is currently an honest placeholder because the Vim engine is not implemented in 0.0.7. Its eventual panel should use the same registry-driven reference and practice-editor structure.

Future settings areas should be isolated by responsibility: layout, mode preferences, mode-line composition, completion, character collections, theme, and feedback. Persisted configuration needs validation and migrations so a screen redesign cannot erase user settings.

## Future seven-row mode line and character panel

The 0.1.0 design target is a default seventh row composed from independently configurable components:

- Mode selectors for Standard, Readline, Emacs, and the planned Vim profile.
- Mode-specific content.
- Standard-mode completion/suggestion content.
- A fixed globe control at the far right: tap opens SoulKeys Settings; hold opens Android's system keyboard picker.

The Standard character panel will own emoji, ASCII, Unicode, recent characters, pinned entries, search, and custom collections. It is not the legacy Fn key layer.

AI assistant, Read Aloud, and translation panels are post-0.1.0 extensions. They must remain separate services with explicit privacy, permissions, and provider boundaries.

## Configuration and persistence

Settings UI changes should flow through typed configuration APIs and versioned storage. Components should observe configuration changes without the Settings Activity directly manipulating view internals.

Mode state and user preferences have different lifetimes:
- User preferences persist across keyboard sessions and application upgrades.
- Temporary modifiers, prefix sequences, mark/point, search, and numeric arguments are cleared at the appropriate input-session or mode boundary.
- Profile changes must not leak transient state from one editor into another.

## Source and UI module boundaries

The Settings Activity is the navigation and lifecycle host, not the owner of reusable drawing and input widgets. Custom practice input, the control-deck visualization, theme preview, guided lesson animation, and motion preview live in package-level view classes. Those views receive the Activity host explicitly for the small set of theme, dimension, preference, and lesson-shortcut services they need.

The editing engines keep stable public facades while implementation is grouped by responsibility:
- Readline exposes the established static API while navigation, editing plans, and search are implemented in separate package classes.
- Emacs keeps command dispatch and its editor contract in the executor while incremental-search state, kill-ring state, and line-boundary calculations are isolated collaborators.
- Guide practice keeps trace validation and editor state separate from the catalog that builds deterministic scenarios.

The source-preparation command is a small orchestration entry point over the `scripts/prepare_source` package. Resource overlays, layout normalization, editor integration, pointer tracking, keyboard rendering, appearance, haptics, notification integration, and Java validation have separate modules. Generated LatinIME additions are kept as ordered `.javafrag` templates; the editor-command handler delegates navigation, text editing, word operations, buffer operations, and region operations to focused helper methods. Template order is lexical and deterministic.

Host-JVM foundation tests are divided into suites by feature area and run through the existing `SoulKeysFoundationTest` entry point. The preparation package has its own structural regression check, and prepared-source checks inspect both facade and extracted implementation files. A module move is incomplete until the source compiler list and every structural test that inspects that code have been updated.

## Build model

The build is a custom pipeline, not Gradle:

1. <code>setup.sh</code> fetches the pinned Hacker's Keyboard revision.
2. <code>scripts/prepare-source.py</code> creates a disposable build tree and applies source/resource transformations.
3. AAPT2 compiles resources.
4. <code>javac</code> compiles Java sources and D8 converts them to DEX.
5. The NDK builds the upstream dictionary JNI library.
6. The APK is aligned and signed.

Do not patch generated build files or the fetched upstream checkout. Update tracked SoulKeys sources and deterministic preparation steps.

## Testing strategy

Tests are layered:

- Host-JVM unit tests for binding normalization, dispatch state, prefix expiry, keymap overrides, editor algorithms, and guide completeness.
- Prepared-source checks for injected runtime integration and required resources.
- Android build checks for compilation, DEX packaging, native library alignment, and APK integrity.
- Instrumented or device tests for actual <code>InputConnection</code> behavior, touch modifier lifecycle, selection reporting, keyboard switching, and host-app differences.

A successful APK build is not evidence that every shortcut works in every editor. Physical device verification remains necessary, and compatibility claims must name the tested Android/input/editor combinations.

## Language and native-code policy

Java remains the Android IME and <code>InputConnection</code> integration language. Pure state machines and algorithms should stay plain Java while they are easy to test and fast enough. Native C/C++ should be introduced only for a demonstrated performance or cross-platform need, not as an architectural preference. The existing native dictionary component is upstream functionality, not the SoulKeys editing engine.

## Settings learning references and navigation

The Readline and Emacs learning pages render their command lists from the same keymap registries used by dispatch. Each binding owns a detailed, expandable walkthrough with its own before/after sample. The shared preview registry is checked against both built-in maps so a newly advertised command cannot silently lack an explanation or example. Prefix-only keys such as C-x are documented separately from the completed multi-key commands they begin.

Settings page rendering may rebuild the view after a selection. The Activity stores scroll offsets per page before rebuilding, restores the selected page's previous offset after layout, and includes the current offset in instance state so an in-progress guide is not sent back to the top.

## Release candidate verification

The prepared-source check extracts the built-in command identifiers from both preset maps and verifies that every identifier has a corresponding runtime executor branch in generated <code>LatinIME</code>. This is a structural completeness check, not proof that every command works in every Android editor. Device acceptance must cover actual <code>InputConnection</code> behavior, hardware key metadata, touch modifier transitions, and host-specific unsupported capabilities. The local and GitHub release gates are documented in <code>docs/RELEASE-0.0.7.md</code>.

## Build identity guard

The public app version is read from the root `VERSION` file. `scripts/version.sh` derives the Android versionCode, Git tag name, and APK filename from that single value. Before any APK build work, `build.sh` identifies the checked-out branch or exact tag and runs `scripts/check-build-ref.sh`; a milestone branch must match `VERSION`, and a release build must use its matching version tag. `main` is allowed to build the version that has actually been merged there. The Android workflow repeats this check immediately after checkout, before installing Android SDK build components.
