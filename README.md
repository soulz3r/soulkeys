# SoulKeys

**A configurable Android keyboard for deliberate text editing.**

SoulKeys combines the familiar foundation of Hacker's Keyboard with a SoulKeys-owned editing layer. Its four editing profiles are Standard, Readline, Emacs, and Vim. **Readline is the default editing profile when no mode has been saved**; Standard and Emacs remain selectable alternatives. Keyboard layouts and editing profiles are independent: Standard QWERTY is a layout, while Readline, Emacs, and Vim define text-editing behavior. The goal is not to imitate a desktop keyboard visually; it is to make precise text editing practical on a touchscreen while remaining useful as an everyday Android keyboard.

> **Development status:** The active development branch and app version are 0.0.8.5. The 0.0.8.4 learning system is implemented and its signed pre-release has been published. The 0.0.8.5 milestone now contains an independent Vim parser/executor, Android editor adapter, generated IME dispatch, Settings selection, modal mode-line state, and host-JVM regression coverage. Source/JVM and prepared-source CI pass; the Android candidate build and physical-device acceptance are still pending. This is not the 0.1.0 feature-complete release.

## Current state

| Area | Current status |
| --- | --- |
| Terminal-oriented keyboard layout | Available |
| Readline editing profile and guide | Default editing profile; implemented with release-candidate behavior checks |
| Standard editing profile | Available as an optional editor path |
| Emacs editing profile and guide | Command executor and behavioral tests implemented in 0.0.8.3; shared beginner tutorial system implemented in 0.0.8.4 |
| Emacs binding reference and practice screen | Shared curriculum with chaptered lessons, live demos, command-aware practice, saved progress and practice state, prerequisite guidance, dynamic custom/disabled binding status, and direct configure/disable/restore actions |
| Custom Emacs key bindings | Available |
| Seven-row mode-line layout | Available and enabled by default |
| Compact mode-line layout | Available as an optional alternative |
| Default sound pack | Akko Lavenders (sound output remains opt-in) |
| Shared normalized input controller | Implemented, release-published and physically device-tested in 0.0.8.2 |
| Standard QWERTY keyboard layout | Implemented as an optional layout; final physical-device acceptance is a release gate; Terminal remains the default |
| Unicode character picker | Available from both Standard symbol pages; saved favorites planned for 0.0.8.9 |
| Vim modal editing profile | Independent engine, Android adapter, IME routing, Settings selection and mode-line state implemented in 0.0.8.5; Android build and device acceptance pending |
| Configurable mode-line components | Planned for 0.1.0 |
| Saved character favorites and custom character sets | Planned for 0.0.8.9 |

The Readline and Emacs command sets are documented SoulKeys editing profiles, not claims of complete desktop GNU Readline or GNU Emacs compatibility. Both Settings guides derive their bindings from the runtime maps and provide an explanation plus a replayable animated editor demonstration for each built-in command. The shared host-JVM suite now checks editor edit plans against resulting text and cursor positions, while prepared-source checks audit every built-in binding against a runtime executor branch. Android editors still expose different capabilities through <code>InputConnection</code>, so search, region operations, full-buffer navigation and undo depend on the host editor. Device/editor acceptance remains a release gate.

### Readline mode

Readline is a separate editing profile with its own binding registry and guide. Its **C-w** binding runs **unix-word-rubout**: it deletes backward to a whitespace boundary. **C-u** deletes from the start of the current line to the cursor, **C-k** deletes to the end of the line, and **C-y** restores the latest killed text. Meta/Alt word movement and deletion, text transformations, search, undo, and numeric arguments are listed in the in-app guide and **docs/READLINE.md**.

This is a SoulKeys Readline-style Android text-editing profile, not a promise to implement shell history, terminal completion, macros, or other host-specific GNU Readline features in every Android text field. Search and undo depend on the capabilities exposed by the current editor.

### Emacs mode

Emacs mode uses Ctrl (<code>C-</code>) and Meta (<code>M-</code>) bindings, multi-chord commands, numeric arguments, mark/point regions, a kill ring, search, navigation, and text transformations. On-screen Ctrl and Alt follow Shift's tap lifecycle: tap once to enable, tap again slowly to cancel, double-tap to lock, and tap again to unlock.

A few important examples:

- <code>C-a</code> / <code>C-e</code>: beginning/end of line.
- <code>C-f</code> / <code>C-b</code>: forward/backward character.
- <code>M-f</code> / <code>M-b</code>: forward/backward word.
- <code>C-Space</code>, move, <code>C-w</code>: set a mark, extend a region, then kill it.
- <code>M-Backspace</code> / <code>M-d</code>: kill the previous/next word.
- <code>C-y</code>: yank the latest kill-ring entry.
- <code>C-s</code> / <code>C-r</code>: incremental forward/reverse search where the editor exposes a complete buffer.
- <code>M-g g</code>: enter a line number and jump to it.

**Important:** <code>C-w</code> means *kill the active region*. It does not mean “delete the previous word.” Use <code>M-Backspace</code> for backward word deletion or <code>M-d</code> for forward word deletion.

The 0.0.8.4 learning system is being built around shared, data-driven lessons for Readline, Emacs and the future Vim guide. The guide now follows an overview → chapter → individual lesson flow for both Readline and Emacs. Each lesson has its own active shortcut, explanation, animated demo, editable practice field and cross-mode comparison. Practice checks require the exact SoulKeys command sequence and expected text/cursor/selection; manual cursor repositioning, typing or pasting cannot produce a pass. Unobservable host-dependent operations are guided-only. Persistent learning progress and direct configuration links remain in progress. See docs/LEARNING-GUIDE-SYSTEM.md.

### Vim mode

The Vim profile is now selectable in Settings and has its own parser, modal state machine, command executor, Android editor adapter, and generated IME dispatch path. It does not route editing through the Emacs executor. The on-screen and physical-keyboard paths use the same Vim command grammar, and the mode line reports Normal, Insert, Replace, Visual and Operator-pending states.

The supported SoulKeys Vim subset, exact command semantics, privacy rules and host-dependent limitations are specified in [docs/VIM.md](docs/VIM.md). The host-JVM regression suite covers the core parser, motions, operators, text objects, registers, search, marks, undo/redo and selected dot-repeat recipes. The current gate is a successful local Android build followed by physical-device verification in representative Android editors. Vim's guided command reference and interactive practice curriculum belong to 0.0.8.6.

## 0.1.0 product target

The 0.1.0 release target is a complete, coherent keyboard product rather than a collection of experimental shortcuts.

### Editing modes

- Standard QWERTY layout for everyday typing.
- A documented, complete SoulKeys Readline editing profile.
- A documented, complete SoulKeys Emacs editing profile.
- A documented, complete SoulKeys Vim editing profile.
- A shared input pipeline so touch and physical keyboard events reach the mode engines through consistent normalized key events.

“Complete” means every command listed in the supported SoulKeys profile has a working implementation, a reachable keyboard binding, a Settings explanation, and a regression test. It does not mean implementing every GNU Emacs or Vim feature, plugin, or desktop application command.

### Seventh-row mode line

- The seventh row is enabled by default.
- The mode line is configurable: users can choose which components appear, their order, and mode-specific content.
- The Standard-mode mode line also presents word completions and suggestions.
- The Emacs, Vim, and Standard logos are mode selectors. Tapping a logo switches to that editing mode.
- The globe control is fixed at the far right. Tapping it opens SoulKeys Settings; holding it opens Android's system keyboard picker.

### Character panel

Standard mode will include a dedicated character panel rather than a conventional legacy Fn layer:

- Emoji, ASCII, and Unicode browsing.
- Search and recently used characters.
- Manually pinned characters and custom saved entries.
- User-managed collections.

### Settings and learning

Each editing mode will have its own Settings area with its supported commands, explanations, examples, and a practice editor. Configuration will be stored independently from UI screens so layout, mode-line, mode, and character-library preferences survive upgrades and future UI changes.

## After 0.1.0

These features are intentionally outside the first major release:

- An AI assistant panel for asking questions from the keyboard.
- A Read Aloud panel that accepts pasted text and uses text-to-speech.
- Translation inside the Read Aloud panel.

The AI, speech, and translation features will be separate services with explicit privacy, permission, provider, and offline-behavior decisions. Text-to-speech does not inherently require an AI model.

## Architecture

SoulKeys retains selected Hacker's Keyboard components for the Android keyboard foundation while owning its product UI, editing modes, preferences, and feature logic.

- <code>SoulKeysReadlineKeymap</code> is the independent Readline-style binding map.
- <code>SoulKeysKeymap</code> is the canonical Emacs binding map and validates shortcuts and command names.
- <code>SoulKeysEmacsEngine</code> is the shared platform-independent modifier-key dispatcher for normalized chords, multi-key prefixes, expiry, custom overrides, and disabled bindings.
- <code>SoulKeysReadlineGuide</code> generates the Readline reference from its active preset map.
- <code>SoulKeysEmacsGuide</code> builds the Settings reference from the active binding map, keeping displayed shortcuts aligned with the resolver.
- <code>SoulKeysReadline</code> contains host-JVM-testable text and Unicode algorithms.
- <code>SoulKeysEditorAdapter</code> is the boundary for Android <code>InputConnection</code> and <code>EditorInfo</code> capabilities.
- <code>SoulKeysCommandResult</code> distinguishes successful, no-op, unsupported, and failed region operations.
- <code>LatinIME</code> remains the Android IME lifecycle and text-operation integration point. The command execution layer is being separated incrementally rather than replaced with an untested rewrite.

On-screen and physical keyboard events enter Android through different callbacks, then pass through `SoulKeysInputController` as normalized source-aware key events. The controller tracks key-down, repeat, key-up, cancellation, and input-session reset while the existing Ctrl/Alt modifier state machine and command dispatcher remain behind their compatibility boundaries. The Hacker's Keyboard renderer and touch tracking are retained during migration. This milestone is the first step toward making all modifier and repeat behavior originate from the same controller; physical-device parity remains an acceptance requirement. Build success alone is not proof of identical behavior on every keyboard, editor, or Android build.

### Privacy and editor capabilities

- Password fields and fields marked <code>IME_FLAG_NO_PERSONALIZED_LEARNING</code> are treated as restricted. SoulKeys does not read their surrounding or extracted text for editing commands.
- Terminal-owned fields (<code>TYPE_NULL</code>) receive terminal control sequences. SoulKeys does not inspect the terminal's command buffer.
- Undo and redo are used only when an Android host explicitly advertises support.
- Full-buffer commands require a complete, bounded extracted-text snapshot. If the host does not expose the required information, the operation is unavailable.

## Build and test

The build is a custom Android toolchain pipeline rather than a Gradle project. It fetches the pinned upstream source, creates a disposable prepared source tree, compiles Android resources and Java, builds the upstream dictionary JNI library, and packages a locally signed debug APK. GitHub CI validates source preparation and host-JVM behavior but deliberately does not build or publish APKs; the APK build remains a local acceptance step.

Requirements include:

- Git and Python 3.
- Java compiler/runtime.
- Android SDK Platform 36 and Android Build Tools 36.0.0.
- Android NDK r27c.
- Linux build tools, or the supported FreeBSD/Linuxulator setup.

Fetch the pinned upstream source and build locally:

~~~sh
./setup.sh
./build.sh --no-serve
~~~

Run the host-side foundation tests:

~~~sh
bash scripts/test-foundation.sh
~~~

After building the prepared source tree, run the prepared-layout and source checks:

~~~sh
python3 scripts/test-prepared-layout.py
~~~

The local verification script combines shell/Python syntax checks, foundation tests, an Android build, prepared-layout checks, and APK signature verification:

~~~sh
bash scripts/test-local.sh
~~~

To run the Settings Activity smoke test on an attached Android emulator after the local build:

~~~sh
bash scripts/test-local.sh --emulator
~~~

The emulator smoke test uses a temporary Java-only APK copy with native libraries removed. It verifies Settings navigation and cached UI state; it does not verify the IME engine or native dictionary library.

No automated build can replace checking the installed keyboard in real Android editors. Physical-device behavior, touch modifier handling, and host-specific <code>InputConnection</code> behavior still require hands-on verification.

## Upstream source

Hacker's Keyboard is fetched at the exact revision recorded in <code>UPSTREAM.md</code>. <code>scripts/prepare-source.py</code> overlays SoulKeys-owned code and applies deterministic transformations into a disposable build directory.

Do not edit the fetched <code>third_party/hackerskeyboard</code> checkout directly. Change the SoulKeys overlay or the preparation transformations, then verify the generated source.

## Development principles

1. Keep editing engines independent from Android UI and input-event adapters.
2. Route touch and hardware input through the same normalized command-resolution path.
3. Keep Android-specific text operations behind a narrow editor adapter.
4. Never read private editor text to make an editing feature appear more capable.
5. Treat each documented binding as a tested product contract.
6. Prefer small, reviewable milestones over a large version-wide rewrite.
7. Keep native code only where it solves a measured need. Android IME and <code>InputConnection</code> integration remain Java.

## License and third-party notices

Review <code>UPSTREAM.md</code> and the notices under <code>app/src/main/assets/third-party/</code> for upstream and bundled-component licensing information.

## 0.0.8.3 development milestone

SoulKeys 0.0.8.3 completes the documented Emacs executor foundation. Its Android versionName is `0.0.8.3`, versionCode is `8003`, and local APK name is `soulkeys-0.0.8.3.apk`. The branch-level build preflight rejects a milestone branch whose name does not match the version in `VERSION`, before Android build tools or the APK compiler run.

The Emacs contract in `docs/EMACS.md` defines supported default and custom-only commands, exact movement and editing semantics, signed numeric arguments, mark and region behavior, kill-ring/yank rotation, search, insertion, transformation, cancellation, host capability handling, and explicit execution outcomes. `SoulKeysEmacsCommandExecutor` contains the platform-independent edit operations; fake-editor host tests assert resulting document text, point, mark, selection, kill-ring state, and undo/redo capability outcomes.

Terminal-owned input remains terminal-owned. Password and no-personalized-learning fields are excluded from text snapshots. The remaining acceptance gate is running the full local suite, building the exact 0.0.8.3 APK, and testing the Emacs workflow in representative Android editors on the physical device. No 0.0.8.3 release tag has been created.

