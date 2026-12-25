# SoulKeys architecture boundary

## Keep

The pinned Hacker's Keyboard source is a base implementation, not the product UI. Retain the parts that already implement the hard keyboard fundamentals:

- `kbd_compact.xml` and `kbd_compact_fn.xml`: six-row SoulKeys compact default and Fn layer.
- `Keyboard` and `LatinKeyboard`: keyboard data model, row/key geometry and layout behavior.
- `LatinKeyboardBaseView` and `LatinKeyboardView`: Canvas drawing, input hit-testing, touch/pointer tracking, swipe processing and repeat behavior.
- `KeyDetector`, `PointerTracker` and supporting classes: the input/rendering pipeline.
- `LatinIME`: Android `InputMethodService` and `InputConnection` implementation.

## Replace or remove from the product

- Upstream theme chooser and unused alternate theme variants.
- Upstream tutorial and settings-heavy launcher.
- In-keyboard settings key.
- Upstream settings and preference screens as the user-facing settings experience.
- Voice and predictive suggestion UI defaults.
- Legacy alternate-character mini-keyboard popup behavior (the independent pressed-key preview remains enabled).

## SoulKeys-owned layers

- Application screen and settings: fullscreen Java activity using Android framework APIs; the height slider writes the IME's portrait/landscape height preferences, and a prefilled text field lets users test the Emacs/Readline key bindings in place.
- SoulKeys-owned editor-mode preferences and Emacs command dispatch: Java at the IME/InputConnection boundary for the current milestone.
- Future keyboard state, key mapping, modifier state, repeat policy and gesture engine: C, behind the Java IME/JNI boundary.
- Keyboard presentation: retain the upstream Gingerbread keycap renderer, with borderless SoulKeys-owned MinMax Phosphor surfaces and a screen-relative height percentage. A zero fixed key-height resource lets the upstream model divide the selected display percentage across the active layer; the final row is normalized so normal and Fn layouts have exactly the same total height. The Termux Launcher influence is visual only; its GPL-3.0 Unexpected Keyboard port is not copied.
- Android integration: Java IME service and JNI boundary.

## Build model

The upstream revision is pinned in `UPSTREAM.md`. `setup.sh` fetches it. `scripts/prepare-source.py` creates a throwaway working copy and applies deterministic transformations. `build.sh` compiles and packages the result without Gradle or CMake. Never edit the downloaded upstream checkout directly.


## 0.0.5 ownership boundaries

SoulKeys now owns the configuration vocabulary and editing-mode adapter around the retained upstream keyboard engine:

- `SoulKeysModes`: stable keyboard-layout and editing-engine identifiers. Layout and editor are separate dimensions.
- `SoulKeysPreferences`: typed preference access and migration from the legacy Default/Emacs strings.
- `SoulKeysProfile`: immutable, validated profile snapshot covering independent portrait/landscape height, layout, editing engine, appearance, animation, sound and haptics; persistence UI and profile switching remain future work.
- `SoulKeysReadline`: pure line, word and Unicode-code-point boundary calculations used by the Readline adapter.
- `LatinIME`: Android IME lifecycle, key-event dispatch and `InputConnection` adapter. Stable mode identifiers, preference migration and Readline text-boundary calculations are delegated to SoulKeys-owned helpers.

The current runtime still uses the six-row Terminal layout. The Standard layout and Vim engine identifiers are architectural foundations, not claims that those user experiences are already implemented. The existing Hacker's Keyboard key model, touch tracking, rendering and repeat machinery remain retained until a later milestone can replace a responsibility with tested parity.

## 0.0.5 verification

The foundation model is tested on the host JVM for mode identifiers, unknown-value fallbacks, line and word boundaries, supplementary Unicode deletion lengths, profile validation, bounds and map round-tripping. The normal Android build additionally compiles every SoulKeys overlay and the generated upstream integration.


## 0.0.7 editor-engine boundaries

The 0.0.7 editing engine is deliberately split into pure logic and Android integration:

- `SoulKeysEditorCommands`: canonical list and validation of executable editor commands.
- `SoulKeysKeymap`: normalized chord parsing, default Readline bindings, user override resolution and prefix-conflict detection.
- `SoulKeysKeySequence`: deterministic multi-chord state with expiry and explicit cancellation.
- `SoulKeysReadline`: host-JVM-testable line/word, code-point, search and transpose operations. Text offsets remain UTF-16 lengths because that is what Android `InputConnection` deletion APIs accept.
- `SoulKeysEditorCapabilities`: pure policy for terminal ownership, sensitive text, complete-buffer search and opt-in undo/redo.
- `SoulKeysEditorAdapter`: the Android boundary for `InputConnection`, `EditorInfo`, complete extracted text and host key events.
- `SoulKeysTerminalForwarder`: canonical Ctrl control bytes and Escape-prefixed Meta sequences for terminal-owned editors.

Terminal handling is checked before any editor text read. A `TYPE_NULL` terminal receives the supported control/Meta sequence through its `InputConnection`; SoulKeys does not inspect, select, delete or rewrite the terminal's command buffer. In ordinary Android text fields, SoulKeys uses text APIs only after a command has resolved and only when the field is not password/private.

Incremental search and buffer/region operations require a complete extracted-text snapshot no larger than 65,536 UTF-16 code units. Partial or oversized host buffers are not treated as complete documents. Search is unavailable in terminal and sensitive contexts. Line- and word-based operations use smaller 2,048-character surrounding-text windows; when the required boundary is not visible, the command is consumed without making a partial edit.

The mark is stored as an absolute buffer offset for the lifetime of the current input session. Region commands resolve it against the current active selection endpoint, so copy/kill-region continue to work after cursor movement collapses Android's visual selection. Exchange-point-and-mark swaps the active endpoint with the saved mark; a successful kill-region clears the now-stale mark. The mark and kill ring are reset when a new input session starts.

Undo and redo are not assumed to exist on every Android editor. A host may opt in through `EditorInfo.extras` using `SoulKeysEditorAdapter.EXTRA_SUPPORTS_UNDO` and/or `SoulKeysEditorAdapter.EXTRA_SUPPORTS_REDO`. SoulKeys sends Ctrl+Z or Ctrl+Shift+Z only when the matching flag is true. Without that declaration, a one-chord undo/redo key follows the normal host key-event path. There is no generic text-field history API; terminal history remains owned by the terminal line editor.

Custom keymaps are limited to 64 bindings and three chords per shortcut. Prefixes expire after 1.5 seconds, C-g cancels a pending sequence, conflicting prefix/direct bindings are rejected, and user mappings are carried by profile and settings-backup persistence.
