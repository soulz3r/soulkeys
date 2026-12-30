# SoulKeys roadmap

**Current development branch:** `0.0.9-suggestions` (internal development)  
**Current development build version:** `0.0.9` / versionCode `9000` (not released)  
**Latest published pre-release:** [v0.0.8.9](https://github.com/soulz3r/soulkeys/releases/tag/v0.0.8.9)  
**First complete product release target:** 0.1.0

SoulKeys is an Android keyboard whose active editing modes are Standard and Readline. The product target is a useful everyday QWERTY keyboard with serious text-editing controls, a configurable seventh-row mode line, and a user-managed character panel. The Emacs and Vim implementations are preserved as deferred source and are unavailable in the current app.

A milestone is complete only when its behavior is implemented, tested, documented, and verified on representative Android devices and editors. A successful APK build alone does not complete a feature. Keep each milestone focused on one problem area; do not begin the next feature while the current acceptance contract still has unexplained failures.

## Product rules

1. Standard and Readline are the only selectable editing modes in the current app. Deferred engine source must not be exposed through Settings, profiles, mode-line controls or runtime preference restoration.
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
The active Readline and input behavior checks that still need physical-device evidence are consolidated into the 0.0.8.6 acceptance matrix. Emacs-only command verification remains deferred with the Emacs engine.
- [x] Add host-JVM editor-operation tests that apply the same edit plans as the IME and assert resulting text and cursor positions for word rubout/kills, line kills, Unicode deletion, paragraph marks and line joining.
Historical device acceptance that has not been explicitly recorded is tracked in [the 0.0.8.6 acceptance checklist](docs/RELEASE-0.0.8.6.md), rather than left as orphaned work in this closed milestone.

The host audit confirms that every built-in active Readline binding has a runtime executor branch. Host-JVM edit-plan tests assert concrete text and cursor results for the shared pure-Java operations. The remaining touch, hardware, layout and cross-editor checks are now owned by 0.0.8.6; Emacs-specific acceptance is deferred.

## 0.0.9 — contextual suggestions

**Goal:** turn the existing center Suggestions component into three stable, clickable candidate buttons without redesigning the mode line.

- [x] Keep the current panel and section geometry unchanged; use three equal touch slots in the center Suggestions component.
- [x] Reuse the pinned Hacker's Keyboard Suggest engine for in-progress-word candidates and dictionary/user bigrams for next-word predictions.
- [x] Retain editor command hints during pending prefixes and add Contextual / Words / Commands source selection.
- [x] Add candidate snapshot validation, gap-aware touch mapping, privacy gates, and correct next-word bigram acceptance.
- [x] Add a dedicated Settings page with button styling, custom colors, spacing/inset, radius, border, text scale/weight and inactive-slot controls.
- [x] Connect settings to live rendering, preview, named profiles, backup/restore and section reset.
- [ ] Pass source-validation, host-JVM, prepared-source and full local FreeBSD build checks.
- [ ] Complete physical Android typing, privacy, touch, profile and visual acceptance before tagging or publishing.

The detailed implementation and acceptance contract is in [docs/0.0.9-PLAN.md](docs/0.0.9-PLAN.md). No merge, tag or release is part of this milestone unless explicitly approved.
## 0.0.8.x implementation milestones

The active milestone number is also the app's public version. Keep VERSION, Android versionName, monotonically increasing versionCode, APK filename, CI checks, documentation and release tag aligned. The published 0.0.8.5 baseline uses versionName 0.0.8.5, versionCode 8005 and APK name soulkeys-0.0.8.5.apk. The active 0.0.8.6 branch uses versionName 0.0.8.6, versionCode 8006 and APK name soulkeys-0.0.8.6.apk.

### 0.0.8.1 — Standard QWERTY layout

**Goal:** provide an everyday mobile QWERTY arrangement without coupling it to the selected editing engine.

- [x] Add a selectable Standard QWERTY layout with a permanent number row while retaining Terminal as the default.
- [x] Define the primary letter row, secondary number row, and symbol-page access using the pinned upstream keyboard resources.
- [x] Keep keyboard layout and Readline/Standard/Emacs editor-engine preferences independent across Settings and runtime keyboard routing.
- [x] Preserve independent portrait and landscape sizing controls.
- [x] Keep the dedicated seventh-row mode line available on Standard QWERTY and its symbol pages.
- [x] Add prepared-layout checks for row geometry, stagger, hit-target widths, punctuation output and mode-line resources.
- [x] Add a character-picker entry point to both Standard symbol pages; keep persistent favorites in the 0.0.8.9 character-panel milestone.
Physical verification of actual touch hit targets, typing, Shift behavior and layout switching is carried into the 0.0.8.6 device acceptance matrix.

### 0.0.8.2 — Shared input controller

**Goal:** route soft and physical keyboard input through one deterministic event and modifier lifecycle, without coupling editing engines to Android device details.

- [x] Define one normalized key-event model for soft and physical keyboards, including down, repeat, up, and cancellation.
- [x] Centralize modifier state, tap-to-latch, held chords, repeat, release, source-isolated cancellation, and input-session reset in the shared controller.
- [x] Keep Android modifier masks at the hardware adapter boundary; editing command resolution reads controller-owned modifier snapshots.
- [x] Keep the Hacker's Keyboard touch renderer behind a narrow soft-input adapter.
- [x] Add deterministic host-side tests for source-specific key tracking, repeat, release, cancellation, modifier latching, and session reset.
- [x] Route soft down/repeat/up/cancel and hardware down/repeat/up callbacks through normalized controller events; assert prepared IME wiring and session cleanup.
- [x] Re-run touch and hardware parity, modifier lifecycle, repeat, focus changes, and keyboard dismissal on a physical device after this migration (confirmed by the user for 0.0.8.2).

### 0.0.8.3 — Emacs editing engine (deferred)

**Status:** The implementation and tests are preserved, but Emacs is disabled and hidden from the current application. Legacy saved preferences and imported profiles fall back to Readline. Revisit this milestone only when explicitly resuming Emacs work.

**Original goal:** make every Emacs command a specified, executable, capability-aware operation with observable results and deterministic behavioral tests.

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
The disabled Emacs engine has no active device-acceptance target. Resume this work only as a separately scoped milestone after explicit approval.

### 0.0.8.4 — Readline learning guide

**Status:** The shared guide infrastructure remains active for Readline. Emacs/Vim guide content and configuration pages are hidden and their design notes are archived. The 0.0.8.4 GitHub pre-release was published with its signed APK and SHA256SUMS; the user confirmed physical-device acceptance.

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

### 0.0.8.5 — Vim modal editing engine (deferred)

**Status:** The independent parser, executor, Android adapter, viewport bridge and tests remain in the repository, but Vim is disabled and hidden from the application. Legacy preferences and profiles fall back to Readline. Its command contract is preserved under [the deferred Vim contract](docs/deferred/VIM.md); this engine is not part of the active release scope.

**Original goal:** deliver a dependable, genuinely modal Vim-style editor profile for Android.

- [x] Implement an independent pure-Java Vim keymap, parser/state machine, command executor and dedicated Android editor adapter.
- [x] Implement Normal, Insert, Replace, Visual character, Visual line, Visual block and Operator-pending states, including cancellation and input-session reset.
- [x] Implement typed motions with explicit inclusive, exclusive and linewise ranges; support composable counts and count multiplication.
- [x] Implement word/WORD motions, line and paragraph navigation, character find/till/repeat, matching delimiters and sentence motions; viewport-dependent motions remain explicitly unsupported without host geometry.
- [x] Implement d/c/y, indent/dedent, case operators, doubled line operators, line-tail commands, paste, join, substitute and replace.
- [x] Implement inner/around text objects for words, WORDs, quotes, brackets, braces and paragraphs.
- [x] Implement unnamed, named, append, yank, numbered-delete, small-delete and black-hole registers with characterwise/linewise types.
- [x] Implement session marks, forward/reverse search, repeat-search, word-under-cursor search and safe wrap behavior.
- [x] Implement independent bounded undo/redo transactions with external-edit detection.
- [x] Make motion and edit boundaries grapheme-safe for Unicode text, including combining sequences and joined emoji.
- [x] Route touch and hardware input through the independent normalized Vim command path; physical/on-screen parity still requires device acceptance.
- [x] Expose Vim mode and pending-command state in the mode line; reset state on profile/editor/session changes.
- [x] Add prepared-source checks proving Vim routes to its own engine/adapter and cannot fall through to Emacs execution.

The archived prototype is a documented SoulKeys Vim subset, not a claim of full desktop Vim, Ex, Vimscript, plugin or terminal compatibility. It remains disabled and is not part of the active 0.1.0 scope. Its deferred backlog is configurable indentation/re-indent, complete dot-repeat coverage including Visual-block edits, exhaustive fake-editor command verification, and physical-device acceptance. Resume it only under a separately approved milestone.

### 0.0.8.6 — Input and editor compatibility hardening (published)

**Status:** Released as the signed GitHub pre-release [v0.0.8.6](https://github.com/soulz3r/soulkeys/releases/tag/v0.0.8.6). Local acceptance, exact-commit CI and physical-device/editor acceptance were completed before publication.

- [x] Record a baseline for the current published 0.0.8.5 APK: device, Android version, primary and secondary editor, input source, and APK hash.
- [x] Verify touch Ctrl/Alt one-shot latch, slow-tap cancellation, double-tap lock, unlock, held chords, key-up, repeat and cancellation.
- [x] Verify physical keyboard Ctrl/Alt/Shift/Meta, named keys, repeat and multi-key sequences.
- [x] Confirm touch cancellation cannot clear a physically held modifier; confirm focus/session reset clears stale transient state.
- [x] Verify Terminal and Standard QWERTY layout selection, key hit targets, punctuation/Shift output, Backspace, Space, Enter and portrait/landscape sizing.
- [x] Exercise every active Readline command family in the primary editor and at least one independent second editor; record unsupported host capabilities instead of implying they work.
- [x] Verify password and no-personalized-learning fields remain unread, and terminal-owned TYPE_NULL input remains terminal-owned.
- [x] Verify editor focus changes, keyboard dismissal/reopen, external cursor/selection movement and input-session reset.
- [x] Add a focused regression test for every confirmed software defect and keep prepared-source checks aligned with the runtime owner.
- [x] Complete local source/JVM/prepared-source/Android build acceptance and exact-commit CI.
- [x] Complete physical-device acceptance and record the exact commit, APK SHA-256, editor versions and any host limitations.

**Non-goals:** no Emacs or Vim reactivation, no new editing mode, no mode-line customization, no suggestion/completion feature, no character-panel expansion, and no broad input-stack rewrite. Change an existing boundary only when a reproducible defect or missing contract requires it.

The work sequence is deliberately strict: baseline and reproduce; write the behavior contract; add a failing regression test; fix the narrowest responsible layer; run host and prepared-source tests; then verify the exact APK on the phone. A failure that depends on an Android editor is recorded as a host capability or compatibility issue, not hidden behind a successful unit test.

### 0.0.8.7 — Initial configurable mode-line system (published baseline)

**Goal:** deliver a genuinely configurable, animated component system on one dedicated seventh row. The spacebar remains a functional space key, never a mode-line surface.

- [x] Define stable component identities, immutable display snapshots, values, and priority-aware overflow.
- [x] Keep editor state providers separate from drawing; render one immutable snapshot.
- [x] Add Engine, Selection, Search, Pending Command, Held Modifiers, Context, Command Hints, Cursor Position, Custom Text, optional Mode Glyph, optional Brand Mark, and optional Language components.
- [x] Make the default layout icon-free and omit the idle READY status; show the active engine as text.
- [x] Make the language label and globe control removable rather than leaving a permanent icon.
- [x] Use the dedicated seventh-row resource across Terminal, Standard QWERTY, and symbol layouts; remove Spacebar mode-line dispatch.
- [x] Reserve row space for the 16–42 dp visible panel-height range; update the actual rendered surface and refresh it immediately after preference changes.
- [x] Provide 27 complete starting presets, including Developer HUD, Command Flow, and Selection Focus.
- [x] Add controls for component visibility/order/alignment, density, width, height, text scale, spacing, radius, opacity, border width, and Glass/Solid/Outline surface style.
- [x] Add continuously animated Glow, Pulse, Soft, Breathe, and Scan effects with independent mode-line speed and global reduced-motion support.
- [x] Keep the settings preview animated and synchronized with the selected surface style, geometry, component layout, and motion.
- [x] Persist component configuration, geometry, style, animation and custom text per named profile and in JSON backup/restore.
- [x] Migrate untouched legacy Phosphor defaults and saved Phosphor profiles without replacing customized layouts.
- [x] Extend prepared-source regression checks for default visibility, component registration, preset count, animation wiring, row geometry, profile/backup persistence, and live preference refresh.
- [ ] Complete exact-commit local source/JVM/prepared-source/Android build checks and inspect the generated APK.
- [ ] Complete physical-device acceptance for height changes, every preset, live animations, optional language control, overflow, and profile/backup round-trips.

**Non-goals:** no arbitrary user-defined code modules, no new editing mode, and no mode-line editor selector. User-created components remain a later extension, not executable code.

### 0.0.8.8 — Section-based mode-line architecture

**Status:** The section-based mode-line implementation and automated CI build validation are complete on candidate commit `540ce354f2d8fae1f3e439829c09955846b3c528`. Local FreeBSD acceptance and physical-device acceptance remain unconfirmed. The `v0.0.8.8` tag now points to this candidate, but signed release workflow run [52340388830](https://github.com/soulz3r/soulkeys/actions/runs/52340388830) failed at the persistent signing-key import step. No GitHub Release has been published; do not recreate or move the tag again.

- [x] Make Left, Center and Right first-class persisted regions with independent ordering, cross-region moves and Center alignment.
- [x] Keep the minimal Neovim-inspired default with Mode, live Status, cursor Position and a pinned language control.
- [x] Keep the mode line on the dedicated seventh row; Space remains an ordinary typing key.
- [x] Provide minimal and advanced presets through one shared renderer.
- [x] Add muted whole-row, per-component and Off border modes with width, opacity, inset, color and independent radius controls.
- [x] Add per-component labels, text scale, horizontal inset, text color and weight.
- [x] Add right-panel spacing, edge inset, cursor formats, language display modes, globe sizing and optional divider.
- [x] Persist layouts, visual overrides and actions in profiles and Settings backup/restore.
- [x] Split mode-line controls into focused Settings pages with a pinned live preview and responsive typography.
- [x] Pass source, host-JVM, prepared-source and CI Android build/package/alignment validation on the current candidate.
- [ ] Complete the exact local FreeBSD build and physical-device acceptance checklist.
- [ ] Publish the signed prerelease from the accepted final commit.

The previously drafted Standard-mode suggestions/completion idea is not part of this mode-line candidate. Revisit it as a separate scoped feature after keyboard customization rather than mixing it into 0.0.8.8.

### 0.0.8.9 — Unified keyboard customization

**Goal:** make the actual keyboard surface, keycaps, press feedback and character-preview popups deeply customizable through one coherent system. Every control must affect the runtime renderer and its live preview.

- [ ] Define a shared key-style model for key classes and individual keys, including backgrounds, fills, surfaces, outlines, radius, shadows and opacity.
- [ ] Define label styling by key class and individual key: font family, weight, scale, color, alignment, primary/secondary labels and padding.
- [ ] Implement at least 20 genuinely distinct key-press animation styles, with timing, easing, motion, scale, ripple, glow, color and press/release behavior where applicable.
- [ ] Make the live key-press preview and actual keyboard use the same animation definitions and runtime engine.
- [ ] Add a discoverable key-preview popup background editor for theme/key/accent/custom colors, opacity, border color/width, radius, shadow, padding, width, height and surface behavior.
- [ ] Implement at least 20 genuinely distinct popup-entry styles and 20 genuinely distinct popup-exit styles; avoid renamed variants of one generic fade/slide.
- [ ] Use shared popup motion definitions for actual Android key previews and the Settings preview.
- [ ] Provide independent presets for key appearance, key-press motion, popup appearance and popup motion, plus a coherent whole-keyboard preset.
- [ ] Persist every supported customization in named profiles and Settings backup/restore.
- [ ] Add responsive Settings pages, pinned live previews, reduced-motion handling and runtime performance safeguards.
- [ ] Add host-JVM tests for pure models/animation definitions and prepared-source checks for actual renderer wiring.
- [ ] Verify that every visible setting changes the runtime behavior; reject placeholder controls and preview-only effects.
- [ ] Complete local build and physical-device acceptance before preparing the signed prerelease.

**Non-goals:** no new editing engine, no arbitrary user scripts or executable customization code, and no character-library expansion in this milestone. The character library remains the 0.0.8.10 milestone.

### 0.0.8.10 — Character library

- Expand the existing Standard symbol-page character-picker entry point into a dedicated character library.
- Include emoji, ASCII and Unicode browsing, search and recently used characters.
- Add manually pinned characters and custom collections with local persistence.
- Preserve Unicode code points, variation selectors, combining marks and multi-code-point emoji sequences.
- Define import/export and backup behavior before exposing user-created collections.
- Test search, insertion, persistence, migration, touch targets and TalkBack descriptions.

## 0.0.9 — Integration and quality

- Integrate Standard and Readline with the shared input controller.
- Verify the mode-line component renderer, dedicated seventh row, globe tap/hold, settings persistence, completion and character panel.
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
- Default seventh-row mode line with mode selectors and globe behavior.
- User-configurable mode-line components.
- Standard-mode completion menu.
- Emoji/ASCII/Unicode character panel with pinned and recent characters.
- Stable settings, privacy behavior, accessibility, and Android editor compatibility.

Emacs and Vim implementations remain deferred source projects and are not part of the active 0.1.0 acceptance scope.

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
- The active 0.0.8.6 candidate checklist and persistent-key signing instructions live in [docs/RELEASE-0.0.8.6.md](docs/RELEASE-0.0.8.6.md).
