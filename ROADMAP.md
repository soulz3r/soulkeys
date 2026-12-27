# SoulKeys roadmap

**Current development milestone and public app version:** 0.0.8.5  
**First complete product release target:** 0.1.0

SoulKeys is an Android keyboard with four planned editing profiles: Standard, Readline, Emacs, and Vim. The product target is a useful everyday QWERTY keyboard with serious text-editing controls, a configurable seventh-row mode line, and a user-managed character panel.

A milestone is complete only when its behavior is implemented, tested, documented, and verified on representative Android devices and editors. A successful APK build alone does not complete a feature.

## Product rules

1. Standard, Readline, Emacs, and Vim are selectable editing profiles, not separate applications or unrelated keyboard forks.
2. Touch and physical key events must converge on one normalized input and command-resolution architecture.
3. Each editing mode owns its command grammar, key bindings, internal state, learning reference, and tests.
4. Android text operations stay behind a well-defined editor adapter. Do not make the command engine depend directly on Activity or View classes.
5. The Settings UI edits persisted configuration; it does not own runtime keyboard behavior.
6. The mode line is a component system. Mode selection, completion content, utility controls, and the globe action must have independent responsibilities.
7. Every advertised command must be reachable, execute correctly where the host editor supports it, be explained in its mode guide, and have a regression test.
8. Do not read password or no-personalized-learning text. Terminal-owned command buffers remain owned by the terminal.
9. Keep Java for Android IME and InputConnection integration. Add native C/C++ only when profiling or a real cross-platform need proves it necessary.
10. Preserve working Hacker's Keyboard rendering and touch infrastructure behind boundaries until a replacement has tested parity.

## 0.0.7 — Emacs reliability and foundation

**Goal:** separate and harden the Readline and Emacs profiles so their shortcut semantics are explicit, testable, and documented.

- [x] Keep editing-profile keymaps in pure Java registries.
- [x] Separate Readline and Emacs presets and preserve their distinct Ctrl+W semantics.
- [x] Add a dedicated Readline Settings guide and generated command reference.
- [x] Normalize multi-chord bindings and support prefix timeout/cancellation.
- [x] Add an Emacs dispatcher that accepts normalized key names and modifier state.
- [x] Add a Settings learning page with examples and a practice field.
- [x] Generate the Emacs binding reference from the active keymap.
- [x] Give each Readline and Emacs binding its own detailed walkthrough with a before/after text preview; explain multi-key prefix states such as C-x.
- [x] Preserve Settings scroll position across in-page updates, page navigation, and Activity recreation.
- [x] Keep disabled custom bindings visible and correctly resolved.
- [x] Distinguish executed, no-op, unsupported, and failed region copy/kill operations.
- [x] Add a SoulKeys-owned, device-independent on-screen Ctrl/Alt lifecycle for tap-to-latch, held chords, one-shot consumption, and cancellation.
- [x] Cover the soft modifier state machine and its Emacs dispatcher handoff with host-JVM tests.
- [x] Audit every built-in Readline and Emacs binding against the prepared IME runtime executor; fail prepared-source checks if a binding has no executor branch.
- [ ] Verify tap-to-latch and held Ctrl/Alt behavior across touch devices.
- [ ] Verify physical keyboard modifiers, named keys, repeats, and multi-key sequences.
- [ ] Verify Readline whitespace word deletion, line deletion, word movement, Unicode, search, and numeric arguments across representative Android editors.
- [ ] Verify cursor, selection, region, kill-ring, Unicode, search, and numeric argument behavior across representative Android editors.
- [x] Add host-JVM editor-operation tests that apply the same edit plans as the IME and assert resulting text and cursor positions for word rubout/kills, line kills, Unicode deletion, paragraph marks and line joining.
- [ ] Have the user complete physical-device verification before declaring 0.0.7 finished.
- [ ] Record device, Android version, input source and editor app results using [the 0.0.7 release checklist](docs/RELEASE-0.0.7.md).

The host audit confirms that every built-in binding has a runtime executor branch. Host-JVM edit-plan tests assert concrete text and cursor results for the operations extracted into the shared pure-Java layer. Touch/hardware event acceptance and cross-editor behavior still require real-device verification; a branch match or passing unit test does not prove every Android host implements the same optional capability.

## 0.0.8.x implementation milestones

The active milestone number is also the app's public version. Keep VERSION, Android versionName, monotonically increasing versionCode, APK filename, CI checks, documentation and release tag aligned. The current 0.0.8.5 development build uses versionName 0.0.8.5, versionCode 8005 and APK name soulkeys-0.0.8.5.apk.

### 0.0.8.1 — Standard QWERTY layout

**Goal:** provide an everyday mobile QWERTY arrangement without coupling it to the selected editing engine.

- [x] Add a selectable Standard QWERTY layout with a permanent number row while retaining Terminal as the default.
- [x] Define the primary letter row, secondary number row, and symbol-page access using the pinned upstream keyboard resources.
- [x] Keep keyboard layout and Readline/Standard/Emacs editor-engine preferences independent across Settings and runtime keyboard routing.
- [x] Preserve independent portrait and landscape sizing controls.
- [x] Keep the dedicated seventh-row and compact Spacebar mode-line options available on Standard QWERTY and its symbol pages.
- [x] Add prepared-layout checks for row geometry, stagger, hit-target widths, punctuation output and mode-line resources.
- [x] Add a character-picker entry point to both Standard symbol pages; keep persistent favorites in the 0.0.8.9 character-panel milestone.
- [ ] Verify actual touch hit targets, typing, Shift behavior and layout switching on a physical Android device.

### 0.0.8.2 — Shared input controller

**Goal:** route soft and physical keyboard input through one deterministic event and modifier lifecycle, without coupling editing engines to Android device details.

- [x] Define one normalized key-event model for soft and physical keyboards, including down, repeat, up, and cancellation.
- [x] Centralize modifier state, tap-to-latch, held chords, repeat, release, source-isolated cancellation, and input-session reset in the shared controller.
- [x] Keep Android modifier masks at the hardware adapter boundary; editing command resolution reads controller-owned modifier snapshots.
- [x] Keep the Hacker's Keyboard touch renderer behind a narrow soft-input adapter.
- [x] Add deterministic host-side tests for source-specific key tracking, repeat, release, cancellation, modifier latching, and session reset.
- [x] Route soft down/repeat/up/cancel and hardware down/repeat/up callbacks through normalized controller events; assert prepared IME wiring and session cleanup.
- [x] Re-run touch and hardware parity, modifier lifecycle, repeat, focus changes, and keyboard dismissal on a physical device after this migration (confirmed by the user for 0.0.8.2).

### 0.0.8.3 — Complete Emacs editing profile

**Goal:** make every advertised Emacs command a specified, executable, capability-aware operation with observable results and deterministic behavioral tests.

- [x] Define the exact built-in command and shortcut inventory, including prefix sequences, custom-only commands, and commands not bound in the default Emacs map.
- [x] Specify movement semantics, Unicode/code-point behavior, word boundaries, logical line boundaries, vertical goal-column behavior, sentence rules, paragraph boundaries, and buffer-navigation requirements.
- [x] Specify signed numeric-argument behavior and bounded repetition for every repeatable command.
- [x] Complete mark, point, native selection, mark-word, mark-paragraph, exchange-point-and-mark, and full-buffer selection semantics.
- [x] Make region copy/kill distinguish native selections from the saved mark and preserve the mark when an operation is unsupported or fails.
- [x] Define kill-ring capacity, insertion order, duplicate handling, yank position, immediate yank rotation, and invalidation after unrelated commands.
- [x] Complete incremental forward/reverse search, repeat, backspace, accept, no-match behavior, and cancellation/restoration.
- [x] Complete quoted insertion, newline/open-line/newline-and-indent/tab, horizontal-space deletion, line joining, blank-line deletion, and line transposition.
- [x] Complete character/word/line/region transformations with Unicode-safe boundaries and deterministic cursor placement.
- [x] Treat undo and redo as explicit host capabilities; report unsupported operations instead of silently consuming them as successful.
- [x] Make editor command execution return explicit outcomes: not handled, pending, executed, no-op, unsupported, failed, or cancelled.
- [x] Keep terminal-owned input outside the editor executor. Never inspect terminal command buffers, password fields, or no-personalized-learning fields.
- [x] Add a fake editor with observable text, point, mark, selection, kill ring, and undo/redo history.
- [x] Assert resulting text, cursor, mark, selection, kill ring and state transitions for every command family, not only registry lookup.
- [x] Verify prepared IME routing uses the same command executor and report contract tested by the host-JVM suite.
- [x] Add the version-specific release acceptance checklist and persistent-key GitHub pre-release workflow.
- [ ] Verify the completed Emacs workflow on representative Android editors and record capabilities that remain host-dependent.

### 0.0.8.4 — Beginner-friendly editing tutorials and configuration

**Goal:** turn the command reference into a guided learning product that teaches someone how to use an editing mode from zero, while keeping lessons synchronized with the runtime keymaps.

**Implementation note:** The shared curriculum drives Readline and Emacs chapters, lesson metadata, exact key sequences, animated demos, real-IME practice/self-check scenarios, prerequisites and bidirectional comparisons. Completion and practice text/cursor/command traces persist on-device. Emacs lessons expose live built-in/custom/disabled binding state with direct configure, disable and restore actions. Vim is represented only by a non-executable future-mode entry. The 0.0.8.4 GitHub pre-release is published with its signed APK and SHA256SUMS; the user confirmed physical-device acceptance. See [the learning guide system](docs/LEARNING-GUIDE-SYSTEM.md).

- [x] Build one reusable, data-driven tutorial framework for Readline, Emacs and the future Vim guide; the framework owns chapters, lessons, prerequisites, key sequences, explanations, demos, practice samples, self-checks and related-mode comparisons.
- [x] Give each guide a landing page with a clear learning path, chapter pages, dedicated inner lesson pages, and previous/next lesson navigation.
- [x] Persist lesson completion and learning progress across Settings sessions.
- [x] Give every lesson a beginner explanation of what the command does, when to use it, how to press it on SoulKeys, exact before/after behavior, common mistakes and host-editor limitations.
- [x] Give every lesson a playable animated demo and an editable practice field using the real SoulKeys IME command path, not a static mock editor.
- [x] Validate the exact resolved SoulKeys command sequence and exact final text, cursor and selection; reject manual typing/pasting, wrong shortcuts and touch-repositioned cursors.
- [x] Add a dedicated practice example per lesson, restore-sample action, task prompt and self-check result so learners can try the shortcut before moving on.
- [x] Generate the Emacs lesson inventory from the canonical Emacs keymap and command documentation; include custom bindings and visibly explain disabled overrides without inventing unsupported behavior.
- [x] Explain related Readline shortcuts beside Emacs lessons. Distinguish equivalent behavior, similar workflows with different shortcuts, and deliberately different semantics. At minimum teach Emacs C-w region-kill versus Readline C-w whitespace word-rubout, and Emacs C-u numeric argument versus Readline C-u backward line kill.
- [x] Build Readline lessons on the same framework and make cross-mode comparisons useful in both directions.
- [x] Keep Vim represented as a future guide mode in the shared architecture, but do not present it as executable until the Vim editing engine exists.
- [x] Integrate each lesson with Emacs keybinding configuration: show the effective shortcut, custom override, conflict/disabled state and direct route to edit/reset the binding.
- [x] Preserve guide chapter/lesson navigation and reading/practice state when navigating back and forth.
- [x] Keep on-screen Alt's locked state visibly persistent after a keypress, in parity with the actual modifier controller state and Shift's lock indication.
- [x] Add regression coverage for guide registry completeness, cross-mode binding comparisons, lesson navigation metadata and modifier visual-state derivation.
- [x] Add host-JVM coverage for practice command sequences, text/cursor/selection results, external touch changes, wrong commands and multiline examples.

### 0.0.8.5 — Independent Vim modal editing engine

**Goal:** deliver a dependable, genuinely modal Vim-style editor profile for Android. Vim must own its grammar and state; it must never borrow the Emacs dispatcher or pretend a consumed key is a successful edit. The normative command list and exact behavior live in [the Vim command contract](docs/VIM.md).

- [x] Implement an independent pure-Java Vim keymap, parser/state machine, command executor and dedicated Android editor adapter.
- [x] Implement Normal, Insert, Replace, Visual character, Visual line, Visual block and Operator-pending states, including cancellation and input-session reset.
- [x] Implement typed motions with explicit inclusive, exclusive and linewise ranges; support composable counts and count multiplication.
- [x] Implement word/WORD motions, line and paragraph navigation, character find/till/repeat, matching delimiters and sentence motions; viewport-dependent motions remain explicitly unsupported without host geometry.
- [x] Implement d/c/y, indent/dedent, case operators, doubled line operators, line-tail commands, paste, join, substitute and replace.
- [ ] Implement the configurable re-indent operator; it remains unsupported until an indentation profile is exposed to the engine.
- [x] Implement inner/around text objects for words, WORDs, quotes, brackets, braces and paragraphs.
- [x] Implement unnamed, named, append, yank, numbered-delete, small-delete and black-hole registers with characterwise/linewise types.
- [x] Implement session marks, forward/reverse search, repeat-search, word-under-cursor search and safe wrap behavior.
- [ ] Complete dot-repeat coverage for every change family, including Visual-block edits; the current regression-tested subset is documented in the test suite.
- [x] Implement independent bounded undo/redo transactions with external-edit detection.
- [x] Make motion and edit boundaries grapheme-safe for Unicode text, including combining sequences and joined emoji.
- [x] Route touch and hardware input through the independent normalized Vim command path; physical/on-screen parity still requires device acceptance.
- [x] Expose Vim mode and pending-command state in the mode line; reset state on profile/editor/session changes.
- [ ] Expand fake-editor tests to cover every documented command and final text, cursor, selection, mode, pending parser state, registers, marks, search, undo and repeat.
- [x] Add prepared-source checks proving Vim routes to its own engine/adapter and cannot fall through to Emacs execution.
- [ ] Build the exact Android candidate and verify it on a physical phone in at least two Android editor apps; record unsupported host capabilities honestly.

The 0.0.8.5 profile is a documented SoulKeys Vim subset, not a claim of full desktop Vim, Ex, Vimscript, plugin or terminal compatibility. A command is not done until its behavior is tested and reachable from touch input.

### 0.0.8.6 — Vim learning and configuration

- Add a dedicated Vim Settings panel.
- Document every supported command and motion.
- Include practical examples, a command reference, and an interactive practice editor.
- Generate shortcut and command data from the Vim registry.

### 0.0.8.7 — Seventh-row mode line

- [x] Make the seventh row the default mode-line placement.
- Add Standard, Emacs, and Vim logo controls that switch editing modes when tapped.
- Keep the globe control at the far right.
- Globe tap opens SoulKeys Settings.
- Globe hold opens Android's system keyboard picker.
- Define component layout, minimum touch targets, and behavior when the row has limited width.

### 0.0.8.8 — Configurable mode line and completion

- Allow users to show/hide and reorder supported mode-line components.
- Support mode-specific content.
- Make the Standard-mode mode line a completion and suggestion menu.
- Define empty, loading, overflow, selection, and dismissal behavior.
- Persist and migrate mode-line configuration independently from the Settings UI.
- Test layout and behavior at different screen sizes and keyboard heights.

### 0.0.8.9 — Character panel

- Replace the legacy Fn-key expectation with a dedicated character-library panel.
- Include emoji, ASCII, and Unicode browsing.
- Add search, recent characters, manually pinned entries, and custom collections.
- Persist saved characters independently from keyboard layouts and profiles.
- Add tests for Unicode code points, variation selectors, and multi-code-point emoji sequences.

## 0.0.9 — Integration and quality

- Integrate Standard, Readline, Emacs, and Vim with the shared input controller.
- Verify mode-line selectors, globe tap/hold, settings persistence, completion, and character panel.
- Audit privacy and permissions.
- Verify TalkBack behavior, touch targets, key sizing, and reduced-motion support.
- Verify portrait, landscape, different screen sizes, keyboard hardware, and multiple Android editor implementations.
- Resolve performance, memory, and lifecycle issues.
- Finish migration and upgrade tests for persisted user configuration.
- Update screenshots, documentation, and release notes.

## 0.1.0 — First complete release

Release only when all 0.1.0 requirements have acceptance tests and have passed user/device verification:

- Standard QWERTY keyboard.
- Complete documented SoulKeys Readline editing profile.
- Complete documented SoulKeys Emacs editing profile.
- Complete documented SoulKeys Vim editing profile.
- Dedicated Emacs and Vim learning/configuration panels with examples and practice editors.
- Default seventh-row mode line with mode selectors and globe behavior.
- User-configurable mode-line components.
- Standard-mode completion menu.
- Emoji/ASCII/Unicode character panel with pinned and recent characters.
- Stable settings, privacy behavior, accessibility, and Android editor compatibility.

“Complete Emacs” and “complete Vim” refer to the documented SoulKeys profiles, not all desktop GNU Emacs or Vim commands, plugins, scripting interfaces, or application features.

## After 0.1.0

These are explicitly post-0.1.0 extensions. The 0.1.0 architecture should leave extension points, but these features must not delay the first complete keyboard release:

- AI assistant panel for questions from the keyboard.
- Read Aloud panel with pasted text and text-to-speech.
- Translation integrated into Read Aloud.

AI chat, speech, and translation must have separate service boundaries, clear network/provider settings, and explicit text-sharing/privacy controls. Text-to-speech itself does not require an AI model.

## Release discipline

- Keep work on the active feature branch. Do not merge into <code>main</code> until the user explicitly approves.
- Do not create release tags or public releases before the user approves the release candidate.
- Build and source checks may run in CI; physical-device verification remains a separate user acceptance step.
- Never describe a feature as universally compatible without a documented device/editor test matrix.
- The 0.0.7 release operator checklist and signing-key instructions live in [docs/RELEASE-0.0.7.md](docs/RELEASE-0.0.7.md).
