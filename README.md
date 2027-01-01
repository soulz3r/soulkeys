# SoulKeys

**A configurable Android keyboard for deliberate text editing.**

SoulKeys combines the familiar foundation of Hacker's Keyboard with a SoulKeys-owned editing layer. The active application exposes two editing modes: **Standard** and **Readline**. Readline is the default when no mode has been saved. Keyboard layouts and editing behaviour are independent: Standard QWERTY is a layout, while Standard and Readline determine how text commands are handled. The goal is to make precise text editing practical on a touchscreen while remaining useful as an everyday Android keyboard.

> **Development status:** Active development is on `0.0.9-suggestions` with app version `0.0.9` (unreleased); the latest published pre-release is [v0.0.8.9](https://github.com/soulz3r/soulkeys/releases/tag/v0.0.8.9). The app currently exposes Standard and Readline; Emacs and Vim remain preserved but disabled. The 0.0.9 milestone adds three clickable suggestion buttons inside the existing center Suggestions component, backed by Hacker's Keyboard word and bigram prediction plus contextual editor-command hints. Local FreeBSD build and physical-device acceptance are still required. This is not the 0.1.0 feature-complete release.

## Current state

| Area | Current status |
| --- | --- |
| Terminal-oriented keyboard layout | Available |
| Readline editing profile and guide | Default editing profile; included in the published 0.0.8.5 baseline |
| Standard editing profile | Available as an optional editor path |
| Seven-row mode-line layout | Available and enabled by default |
| Default sound pack | Akko Lavenders (sound output remains opt-in) |
| Shared normalized input controller | Implemented, release-published and physically device-tested in 0.0.8.2 |
| Standard QWERTY keyboard layout | Implemented and device-accepted in 0.0.8.6; Terminal remains the default |
| Unicode character picker | Available from both Standard symbol pages; saved favorites and custom sets remain planned for 0.1.0 |
| Configurable mode-line components | Implemented baseline; 0.0.9 adds three center suggestion buttons, with local/device acceptance pending |
| Three-button word and command suggestions | Implemented on `0.0.9-suggestions`; local build and physical-device acceptance pending |
| Saved character favorites and custom character sets | Planned for 0.1.0 |

### Offline word predictions

SoulKeys bundles an English offline prediction dictionary, so the Words suggestion source works without installing a separate dictionary app or using a network service. The bundled English data is Apache-2.0-licensed CyanogenMod dictionary data. An installed locale-specific Hacker's Keyboard or AnySoftKeyboard dictionary pack takes precedence over the English fallback.

### Terminal app behavior

SoulKeys detects common terminal and SSH apps, package names associated with Emacs and Neovim ports, and raw `TYPE_NULL` command fields. Those input sessions use Standard editing and hide dictionary and command suggestions by default. **Keyboard → Terminal app behaviour** provides separate opt-ins for Readline commands and word suggestions in detected terminal apps; both are off by default. Normal text fields keep their selected editing engine and ordinary dictionary suggestions. The physical keyboard layout remains user-selected, preserving terminal keys such as Ctrl, Esc and Tab.

The Readline command set is a documented SoulKeys editing profile, not a claim of complete desktop GNU Readline compatibility. Its Settings guide derives bindings from the runtime map and provides explanations and replayable demonstrations. Host-JVM tests check edit plans against resulting text and cursor positions, while prepared-source checks audit built-in bindings against runtime executor branches. Android editors expose different capabilities through <code>InputConnection</code>, so search, full-buffer navigation and undo still depend on the host editor.

### Readline mode

Readline is a separate editing profile with its own binding registry and guide. Its **C-w** binding runs **unix-word-rubout**: it deletes backward to a whitespace boundary. **C-u** deletes from the start of the current line to the cursor, **C-k** deletes to the end of the line, and **C-y** restores the latest killed text. Meta/Alt word movement and deletion, text transformations, search, undo, and numeric arguments are listed in the in-app guide and **docs/READLINE.md**.

This is a SoulKeys Readline-style Android text-editing profile, not a promise to implement shell history, terminal completion, macros, or other host-specific GNU Readline features in every Android text field. Search and undo depend on the capabilities exposed by the current editor.

The active application currently exposes Standard and Readline only. The other editor implementations and their tests are preserved as deferred source, but their Settings, guide, profile and mode-line entry points are disabled.

## 0.1.0 product target

The 0.1.0 release target is a complete, coherent keyboard product rather than a collection of experimental shortcuts.

### Editing modes

- Standard QWERTY layout for everyday typing.
- A documented, complete SoulKeys Readline editing profile.
- A shared input pipeline so touch and physical keyboard events reach the mode engines through consistent normalized key events.

“Complete” means every command listed in the active Readline profile has a working implementation, a reachable keyboard binding, a Settings explanation, and a regression test.

### Seventh-row mode line

- The seventh row is enabled by default.
- The mode line is configurable: users can choose which components appear, their order, and mode-specific content.
- The Standard-mode mode line also presents word completions and suggestions.
- The mode line displays the active Standard or Readline identity and editor status. It is not an editor-mode selector.
- The globe control is fixed at the far right. Tapping it cycles enabled input languages or opens the language selector; holding it opens Android's system keyboard picker.

### Character panel

Standard mode will include a dedicated character panel rather than a conventional legacy Fn layer:

- Emoji, ASCII, and Unicode browsing.
- Search and recently used characters.
- Manually pinned characters and custom saved entries.
- User-managed collections.

### Settings and learning

The Readline guide provides supported commands, explanations, examples and a practice editor. Configuration is stored independently from UI screens so layout, mode-line, editing behaviour and character-library preferences survive upgrades and future UI changes.

## After 0.1.0

These features are intentionally outside the first major release:

- An AI assistant panel for asking questions from the keyboard.
- A Read Aloud panel that accepts pasted text and uses text-to-speech.
- Translation inside the Read Aloud panel.

The AI, speech, and translation features will be separate services with explicit privacy, permission, provider, and offline-behavior decisions. Text-to-speech does not inherently require an AI model.

## Architecture

SoulKeys retains selected Hacker's Keyboard components for the Android keyboard foundation while owning its product UI, editing modes, preferences, and feature logic.

- <code>SoulKeysReadlineKeymap</code> is the active, independent Readline-style binding map.
- <code>SoulKeysEmacsEngine</code> currently supplies shared normalized key-sequence dispatch used by the active Readline path; its Emacs editing profile remains disabled.
- <code>SoulKeysReadlineGuide</code> generates the visible command reference from the active preset map.
- The previous Emacs and Vim implementations remain preserved in source, but are not selectable or exposed by the current application.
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

The build is a custom Android toolchain pipeline rather than a Gradle project. It fetches the pinned upstream source, creates a disposable prepared source tree, compiles Android resources and Java, builds the upstream dictionary JNI library, and packages a locally signed debug APK. GitHub CI runs source validation, host-JVM tests, prepared-source integration, Android SDK compilation, APK signing/alignment checks and checksum generation. The CI APK is a debug validation artifact, not a release; local FreeBSD validation and physical-device acceptance remain required.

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

SoulKeys-owned materials are governed by the proprietary terms in <code>LICENSE</code>. You may install and run officially published, unmodified SoulKeys binaries and inspect the public source, but you may not modify, build your own version, or redistribute SoulKeys-owned source or binaries without prior written permission. SoulKeys is source-available, not open-source.

Third-party components are excluded from those proprietary terms and remain governed by their own licences. Review <code>UPSTREAM.md</code> and the notices under <code>app/src/main/assets/third-party/</code> for upstream and bundled-component licensing information.

## Historical architecture baseline — 0.0.8.7

The 0.0.8.7 milestone replaces the old hard-coded status strip with a small component system:

- Give each mode-line component a stable identifier, immutable value and layout priority.
- Render one component snapshot through a dedicated seventh-row surface on Terminal, Standard QWERTY and symbol layouts.
- Use a compact modern hierarchy: SoulKeys identity, editing mode, live state, contextual information, cursor position and language.
- Keep the language/globe control fixed at the far right. Tap cycles enabled input languages or opens the language selector; hold opens Android's system keyboard picker.
- Remove the old Spacebar mode-line path and migrate its saved preference out of profiles and settings.
- Preserve restricted-field privacy and terminal-owned input. The component provider must not expose protected editor text.
- Keep component visibility and ordering as a later configuration milestone.

This historical milestone established the renderer and state contract. The current `0.0.9-suggestions` milestone adds contextual suggestion buttons on top of that architecture.
