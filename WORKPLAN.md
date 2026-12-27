# SoulKeys 0.1.0 — Product Completion Work Plan

## Release contract

- Repository: `soulz3r/soulkeys`
- Integration branch: `0.1.0-development`
- Baseline: `0.0.8.7`
- Sole public release target: `0.1.0`
- Hard public-version ceiling: `0.1.0`; do not create or publish 0.1.1 or any higher version.
- User-authorized internal feature branches: any number as needed, all named with the `0.1.0-` prefix and integrated into `0.1.0-development` after verification.
- Requested autonomous work window: 12 hours from 2026-12-28T00:25:44+06:00, target end 2026-12-28T12:25:44+06:00.
- APK size ceiling: strictly less than or equal to 50 MiB (52,428,800 bytes); measure the actual release APK.
- The user wants a complete, polished, genuinely usable keyboard product, not a code-volume contest.

The 12-hour target is a project window, not a promise of uninterrupted execution. ChatGPT session and tool limits take precedence. Repository checkpoints allow a later run to resume, but cannot keep a session alive or launch another Work run automatically. Do not claim the full window elapsed unless that is known.

## Product vision, translated from the user's request

Deliver SoulKeys 0.1.0 as a complete, polished, highly customizable Android keyboard. The keyboard should feel like a user-configurable environment with a rich feature set, while remaining coherent, fast, accessible, privacy-conscious, and maintainable.

The requested 500,000 lines of code is interpreted as a desire for a substantial, feature-complete product. It is not an acceptance criterion. Do not generate filler, duplicate code, vendored bulk, or meaningless files to inflate line count. Real feature coverage, quality, testability, and a working APK matter more than LOC.

## Priority and task queue

The work is ordered by dependency and product risk. Reassess priorities after repository audit and after each completed task. Split work into internal `0.1.0-*` branches when parallel or isolated work materially helps; keep the integration branch current and do not create branches just for ceremony.

### 0.1.0-01 — Full product and architecture audit
- [x] Create the initial source-tree inventory and feature matrix in [docs/0.1.0-FEATURE-MATRIX.md](docs/0.1.0-FEATURE-MATRIX.md). This is an initial pass, not a completed full audit.
- [ ] Inventory all existing features, incomplete stubs, disabled/deferred code, known bugs, tests, and build/release constraints.
- [ ] Map current Android IME lifecycle, keyboard layouts, editor/input pipeline, settings navigation, preferences, migrations, backup/restore, and prepared-source integration.
- [ ] Build a feature matrix for every requested feature: existing / partial / missing, implementation location, dependencies, test plan, and device acceptance.
- [ ] Identify what can realistically be completed within the work window; never misrepresent incomplete features as complete.
- Acceptance: checked-in 0.1.0 feature matrix and dependency-aware task queue; baseline test/build state recorded accurately.

### 0.1.0-02 — Mode-line engine and interaction system
- [ ] Audit and evolve the existing mode-line component architecture into a robust, configurable engine.
- [ ] Provide useful built-in presets and editor-inspired visual profiles (for example, Vim/Neovim, Emacs, terminal/editor status lines) without copying protected assets or implying official affiliation.
- [ ] Support component visibility, ordering, alignment, sizing, density, spacing, width, height, colors/accent, typography, borders, opacity, and per-profile configuration.
- [ ] Add functional clickable components and action routing. Every visible interactive component must have a real, documented action and accessible touch target.
- [ ] Globe tap opens SoulKeys keyboard settings / language configuration as appropriate. Globe long-press opens Android's system input-method picker so the user can choose SoulKeys, Gboard, and other installed keyboards. Preserve distinct tap/hold behavior and verify on device.
- [ ] Add useful mode-line buttons and contextual controls for keyboard settings, layout switching, clipboard, emoji/Unicode, completion controls, and other features where interaction is coherent.
- [ ] Add animation choices with reduced-motion/off options, lifecycle-safe rendering, and performance limits.
- [ ] Add optional loadable/selectable pet companions with a sensible asset/data model, enable/disable controls, position/size/animation options, and no interference with typing or touch targets.
- [ ] Add customizable editor-inspired mode-line presets and component combinations, including optional status/context/position/keymap information.
- [ ] Ensure mode-line behavior is consistent across Terminal, Standard QWERTY, and symbol/character layouts.
- Acceptance: no dead buttons; correct globe tap/long-press; presets and every customization persist and restore; animations can be disabled; pets are optional; no overlap or keyboard geometry regressions; automated tests plus physical-device checks.

### 0.1.0-03 — Standard QWERTY keyboard quality
- [ ] Audit key geometry, spacing, touch targets, long-press/repeat, shift/caps behavior, punctuation, number/symbol layers, landscape/narrow-screen behavior, and accessibility.
- [ ] Improve key layout and customization without breaking existing layouts or normalized input handling.
- [ ] Add configurable key height/width/spacing, rows, themes, typography, haptics/sounds, and per-layout options where practical.
- [ ] Verify soft-keyboard and physical-keyboard paths remain consistent.
- Acceptance: coherent everyday typing, no lost key events or regressions, responsive layouts, persisted settings, host tests and device acceptance.

### 0.1.0-04 — Emoji, Unicode, and pinned character library
- [ ] Build a discoverable emoji and Unicode browser with categories, search, recent items, and insertion.
- [ ] Support user-pinned/favorite emoji and Unicode characters, custom collections, and reliable persistence/backup/restore.
- [ ] Handle Unicode grapheme clusters, variation selectors, skin-tone modifiers, ZWJ sequences, and multi-code-point emoji correctly.
- [ ] Make the character/emoji system reachable from both Standard and Terminal layouts, including a compact terminal-friendly entry point.
- Acceptance: exact character insertion in supported editors, correct display/search/pinning, persistence and restore, and Unicode regression tests.

### 0.1.0-05 — Real clipboard and copy/paste experience
- [ ] Implement a coherent copy/cut/paste/select-all path using Android editor capabilities and ClipboardManager.
- [ ] Add a keyboard-accessible clipboard panel with recent clips and pinning if supported by privacy policy and Android clipboard restrictions.
- [ ] Respect password/restricted fields, sensitive clipboard flags, Android clipboard access limits, and user privacy. Never collect editor text covertly.
- [ ] Handle unsupported editor operations explicitly rather than pretending success.
- [ ] Make clipboard actions accessible from Standard, Terminal, and relevant mode-line controls.
- Acceptance: real copy/cut/paste works in representative Android editors; unsupported paths are reported honestly; sensitive fields and clipboard restrictions are respected; tests and physical-device verification.

### 0.1.0-06 — Offline dictionary and completion engine
- [ ] Design an on-device dictionary/completion engine with clear source/licensing and a bounded memory/storage footprint.
- [ ] Provide word suggestions/autocomplete in the mode line or suggestion strip, with configurable candidate count and behavior.
- [ ] Support word learning and user dictionary entries with explicit controls, reset/export/import, and restricted-field protections.
- [ ] Make completion available in both Standard QWERTY and Terminal layouts without stealing terminal shortcuts or inserting text unexpectedly.
- [ ] Add ranking/context rules, punctuation/space acceptance behavior, backspace correction, and a clear way to dismiss suggestions.
- [ ] Keep the engine responsive and avoid blocking the IME input thread; consider dictionary download/packaging choices against APK size.
- Acceptance: suggestions are useful, deterministic enough to test, fast, privacy-safe, configurable, and available in both layouts; dictionary licensing is documented; APK remains under 50 MiB.

### 0.1.0-07 — Settings application redesign and expansion
- [ ] Audit the complete Settings hierarchy and remove confusing, duplicated, stale, or unreachable controls.
- [ ] Organize settings into clear categories with consistent navigation, search/discovery where practical, descriptions, previews, reset behavior, and sensible defaults.
- [ ] Polish UI/UX, spacing, typography, color hierarchy, icons, responsive behavior, transitions, and animations.
- [ ] Add settings for mode-line presets/components/actions/animations/pets, keyboard layouts, key geometry, themes, sound/haptics, emoji/Unicode, clipboard, dictionary/completions, and user customization.
- [ ] Ensure every setting actually affects runtime behavior, persists correctly, is included in backup/restore where appropriate, and has a migration/default strategy.
- [ ] Provide accessibility, reduced motion, and discoverable help/guide content.
- Acceptance: no dead settings; consistent visual system; complete navigation; state survives restart/upgrade/backup restore; UI smoke tests and physical-device review.

### 0.1.0-08 — Deep keyboard personalization
- [ ] Make SoulKeys feel like a configurable keyboard builder through cohesive customization of themes, key geometry, rows/layouts, labels, typography, sound/haptics, mode-line, animations, and optional extras.
- [ ] Provide named profiles/presets, preview before applying, reset-to-default, import/export, and safe validation of user configuration.
- [ ] Avoid arbitrary executable plugins or unsafe code-loading unless separately designed and explicitly approved.
- Acceptance: customization is discoverable, composable, persisted per profile, safely validated, and covered by tests.

### 0.1.0-09 — Terminal layout feature parity
- [ ] Design terminal-friendly access to emoji/Unicode, clipboard, and dictionary/completion features.
- [ ] Preserve terminal control sequences and shortcut behavior; do not leak normal typing actions into terminal command sequences.
- [ ] Keep editor/terminal text opaque where required and respect privacy boundaries.
- Acceptance: feature access is usable without breaking terminal input; representative terminal apps tested on device.

### 0.1.0-10 — Release hardening and 0.1.0 acceptance
- [ ] Run a full feature-surface audit across runtime, UI, persistence, migrations, guides, backup/restore, prepared source, tests, and docs.
- [ ] Run focused host tests continuously. Do not block implementation on a currently running CI workflow; continue independent work and inspect CI results later.
- [ ] Run the full local test/build pipeline when useful, fix failures, and rerun affected tests.
- [ ] Verify APK size is at most 50 MiB; reduce assets/dependencies or adjust packaging if necessary without deleting required functionality.
- [ ] Verify install/upgrade behavior, keyboard enable/select flow, globe picker behavior, restricted fields, copy/paste, dictionary, emoji, Terminal and Standard layouts.
- [ ] Prepare release notes, user guide, known limitations, permissions/privacy disclosures, and reproducible build instructions.
- [ ] Physical-device acceptance is required for touch behavior and Android IME interactions. Do not claim it passed unless the user or a real device test confirms it.
- Acceptance: all committed 0.1.0 features work; tests/build pass; APK size cap passes; privacy and documentation are complete; remaining known limitations are explicit.

## Execution policy

1. Begin with the product audit and feature matrix, then work through dependencies.
2. Work continuously through the queue within available execution time; do not stop at the end of one task if another task is ready.
3. Do not wait for an in-progress CI workflow before beginning the next independent task. Run fast local tests and inspect CI results asynchronously/later.
4. Keep WORKPLAN, WORKLOG, and `.work/state.json` updated after each meaningful checkpoint.
5. Create internal feature branches as needed, all prefixed `0.1.0-`. Integrate verified work into `0.1.0-development`. Keep `main` untouched.
6. Do not inflate LOC. Add only meaningful, maintainable implementation and tests.
7. Do not change the public version above 0.1.0. Do not tag or publish without explicit release authorization.
8. Do not build or distribute an APK unless explicitly requested; when building for acceptance, enforce the 50 MiB cap.
9. Distinguish code implemented, host-tested, CI-tested, APK-built, and physically device-tested.

## Remaining after queue completion

If the queue is complete before the requested target end, use remaining available time for substantive audits, edge cases, performance/accessibility checks, missing regression tests, documentation consistency, install/upgrade checks, and real defect fixes. If no meaningful work remains, stop and report that honestly. Never add fake features or generated code to consume time.
