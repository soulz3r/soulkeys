# SoulKeys Work Log

## Current checkpoint

- **State:** 0.1.0 work window started; initial feature matrix committed; deeper runtime audit in progress.
- **Integration branch:** `0.1.0-development`
- **Baseline branch:** `0.0.8.7`
- **Public release target/ceiling:** `0.1.0`
- **Requested duration:** 12 hours
- **Window start:** 2026-12-28 00:25:44 +06:00
- **Target end:** 2026-12-28 12:25:44 +06:00
- **APK size ceiling:** 50 MiB (52,428,800 bytes)
- **Current task:** `0.1.0-01` — full product and architecture audit
- **Next action:** finish runtime audit for globe tap/hold, mode-line actions, keyboard layout entry points, clipboard integration, and settings-to-runtime wiring; then begin the first dependency-ready implementation task.

## User's 0.1.0 product direction

The user wants a complete, polished, feature-rich Android keyboard by public version 0.1.0, with no public version beyond 0.1.0. The requested feature scope is recorded in `WORKPLAN.md`, including:
- Deep mode-line customization, editor-inspired presets, functional clickable controls, globe tap/long-press behavior, animations, and optional loadable pets.
- Improved Standard QWERTY and extensive user customization.
- Emoji/Unicode browser, search, recents, pinning, custom collections, and Terminal-layout access.
- Real copy/cut/paste and a keyboard-accessible clipboard experience.
- Offline dictionary and word completion/autocomplete in Standard and Terminal layouts.
- A polished, expanded, organized Settings app.
- Release hardening, privacy, tests, documentation, and an APK no larger than 50 MiB.

The user's 500,000-line request is treated as a desire for a substantial product, not a literal code-volume target. Do not create filler, duplicate code, or generated bulk.

## Repository and branch state

- Created `0.1.0-development` from `0.0.8.7`.
- Updated `AGENTS.md` to allow scoped `0.1.0-*` feature branches, preserve `main`, and enforce the public version ceiling.
- Replaced the starter work plan with the comprehensive 0.1.0 feature plan.
- Added [`docs/0.1.0-FEATURE-MATRIX.md`](docs/0.1.0-FEATURE-MATRIX.md) with the initial source-tree audit.
- The active public VERSION remains `0.0.8.7` until the final 0.1.0 release preparation; no version above 0.1.0 is permitted.
- `main` remains untouched.

## Initial source audit findings

- Recursive tree snapshot at the initial integration checkpoint: 336 tracked paths.
- Existing mode-line foundation is substantial: component model/configuration, visual presets (27 listed in the 0.0.8.7 changelog), component ordering/visibility, dimensions, accent/style, and seven animation effects plus Off.
- Mode-line interaction is partial: language-area hit testing and pending key-chord suggestion chips exist. Generic utility/action buttons and pets are not established by the inspected code.
- The existing mode-line suggestions are pending key-chord hints, not lexical word prediction.
- `SoulKeysCharacterPanel` is a curated list of 41 Unicode symbols, not a full emoji/Unicode search and favorites system.
- Settings already contains snippets, text macros, and a manual clipboard shelf. Clipboard shelf capture is explicitly user-triggered. This is not yet a complete keyboard-accessible clipboard manager.
- Standard QWERTY and Terminal layouts exist; the mode-line renderer/prepared-source integration is shared.
- Settings, named profiles, and versioned backup/restore are substantial existing foundations and should be extended rather than replaced.
- The architecture documents privacy restrictions for password/no-personalized-learning fields and terminal-owned buffers. New learning, completion, and clipboard features must preserve them.
- The actual 0.1.0 APK size has not been measured.

## Session entries

### 2026-12-28 00:48 +06:00 — mode-line interaction surface inventory

- **Task:** Inventory current mode-line touch behavior before designing the 0.1.0 action system.
- **Finding:** The active seventh row has two routed interaction types: the fixed globe control and pending key-chord suggestion chips. Other components are display-only; there is no general per-component action registry or configurable action binding yet.
- **Changes:** Updated the feature matrix to distinguish the existing two interaction types from the missing general action system.
- **Verification:** Compared `getSoulKeysModeLineSuggestionIndex` geometry with the renderer's suggestion region and confirmed the fixed globe reservation now matches when the language label is hidden or shown. No local tests/build/device test run.
- **Next:** Finish the remaining source/settings/build audit, then design the action registry and user-facing component action editor as the next implementation milestone.

### 2026-12-28 00:46 +06:00 — timestamp field declaration completed

- **Task:** Finish the mode-line long-press state lifecycle audit.
- **Finding:** The timestamp was referenced by the generated `LatinIME` methods but was not declared in the class fields injected by `editor_mode_pipeline.py`. The prior route therefore had a second source-level defect beyond missing key-down capture.
- **Changes:** Added `private long mSoulKeysModeLinePressTime;` to the generated IME field block and reset it when a new editor session starts, when input finishes, and on cancellation. Added a prepared-source assertion for the field declaration.
- **Verification:** Inspected the exact field injection anchor, input-session reset block, finish-input block, press callback and release handler. Source now contains the declaration, assignment and resets. No local compile/test or device test has been run.
- **Next:** Continue the renderer/hit-region audit, then run the focused JVM and prepared-source suites as soon as a local checkout is available.

### 2026-12-28 00:42 +06:00 — globe remains fixed when label is hidden

- **Task:** Complete the default-preset globe visibility audit.
- **Finding:** The globe was only rendered when a visible `LANGUAGE` component survived `Display.withConfiguration`. The default preset hides the language label, so the globe could disappear entirely; hit testing also rejected it. Suggestion hit regions could overlap the globe area when the label was hidden.
- **Changes:** `SoulKeysModeLine.Display.withConfiguration` now always retains a language component as the fixed globe anchor and blanks only its label when hidden. The globe hit test no longer depends on label visibility. Renderer and suggestion hit geometry reserve the globe area. Added host-JVM coverage for the fixed globe and optional language label, plus prepared-source checks for touch/render geometry.
- **Verification:** Re-fetched the updated Java model, hit-test template, prepared-source checks, and JVM test from `0.1.0-development` and confirmed the new logic is present. Tests/build still have not been executed locally; no device test performed.
- **Next:** Inspect the remaining mode-line hit regions and check that every configured component's touch behavior matches its visual bounds; then finish task `0.1.0-01` and move to the next dependency-ready implementation task.

### 2026-12-28 00:38 +06:00 — fixed globe visibility and touch target

- **Task:** Continue the mode-line runtime audit after tracing the default preset configuration.
- **Finding:** The default visibility list excludes the optional `language` label. `Display.withConfiguration` therefore removed the language component entirely, while the renderer only drew the globe when that component existed. The hit-test helper also returned false unless the label was enabled. The globe was consequently not a reliable fixed control in the default configuration.
- **Changes:** The display snapshot now always retains the language component as a globe anchor, blanking only its optional label when hidden. Globe hit testing no longer depends on language-label visibility. Suggestion hit geometry and renderer content width now reserve the fixed globe touch area. Added host-JVM coverage for hidden-label globe retention and prepared-source assertions for hit/render geometry.
- **Verification:** Traced `SoulKeysModeLineConfig.DEFAULT_VISIBLE`, `Display.withConfiguration`, `mode_line_renderer.py`, and the language hit-test template. The source/test changes are committed. Tests have not been executed locally.
- **Next:** Re-audit the mode-line renderer and action routing for any remaining dead/overlapping touch regions, then move to the wider product audit.

### 2026-12-28 00:34 +06:00 — long-press timing defect corrected

- **Task:** Continue `0.1.0-01` audit of the mode-line touch lifecycle.
- **Finding:** `mSoulKeysModeLinePressTime` was read by the globe release handler and reset on cancellation, but no key-down path ever assigned it. Therefore the long-press duration check could not distinguish a hold from a tap.
- **Changes:** `scripts/prepare_source/editor_mode_pipeline.py` now captures `SystemClock.uptimeMillis()` when the mode-line key receives `onPress`. Added prepared-source assertions for timestamp capture, reset, and the distinct tap/hold routes.
- **Verification:** Source-level trace confirms capture is in the soft-key press callback, dispatch reads the timestamp, and cancel resets it. No local test/build or physical-device test has been run.
- **Next:** Audit whether the globe remains hit-testable when its language component is hidden by the default/preset visibility configuration; ensure the rendered control and hit region cannot diverge.

### 2026-12-28 00:32 +06:00 — settings destination wiring confirmed

- **Task:** Close the settings-launch side of the globe route audit.
- **Changes:** Added prepared-source assertions that `SoulKeysSettingsActivity` is declared as an internal activity and exposes `PAGE_EXTRA` / `PAGE_KEYBOARD` for the globe destination. Clarified README wording so the historical 0.0.8.7 tap behavior is not confused with the 0.1.0 target.
- **Verification:** Inspected `scripts/prepare_source/resources.py`; it registers `SoulKeysSettingsActivity` with `android:exported="false"`. Confirmed the activity declares `PAGE_EXTRA` and `PAGE_KEYBOARD`. Regression checks are authored but not run locally.
- **Next:** Inspect mode-line press-time capture and touch dispatch for short/long press correctness; then finish the broader audit.

### 2026-12-28 00:30 +06:00 — globe routing audit and first behavior correction

- **Task:** Continue `0.1.0-01` runtime audit; correct a directly observed mismatch against the user's requested globe behavior.
- **Finding:** `scripts/prepare_source/editor_mode_pipeline.py` routed a short globe tap to language cycling or the language-selection activity. Long-press already called Android's `showInputMethodPicker()`.
- **Changes:** Short globe tap now opens `SoulKeysSettingsActivity` on `PAGE_KEYBOARD`; long-press remains the Android IME picker. Added a prepared-source regression assertion in `scripts/prepared_layout_checks/keyboard_rendering.py` and updated README/feature-matrix behavior descriptions.
- **Verification:** Inspected the exact generated-source template and route block; confirmed the patch was applied to the source-preparation pipeline. No local prepared-source test or Android build was run in this connector-only pass. No physical-device test performed.
- **CI:** Not awaited; no CI result claimed.
- **Commit:** Latest source commits are on `0.1.0-development`; branch head was not yet re-fetched after this sequence.
- **Blockers:** Need a working local checkout/toolchain to execute the prepared-source regression suite and Android build. Globe tap/hold still requires physical-device verification.
- **Next:** Finish the IME lifecycle/touch timing audit, verify settings launch path and activity registration through the prepared source, then continue into the mode-line action model.

### 2026-12-28 00:25:44 +06:00 — 0.1.0 task intake and initial source audit

- **Task:** Translate the user's product brief into an actionable 0.1.0 roadmap and inspect the repository's feature foundations.
- **Changes:** Created `0.1.0-development`; updated `AGENTS.md`, `WORKPLAN.md`, `.work/state.json`, and this log; added `docs/0.1.0-FEATURE-MATRIX.md`.
- **Verification:** Confirmed the branch was created from `0.0.8.7`; fetched the new branch's work files; fetched the recursive Git tree (336 paths); inspected architecture/roadmap/release docs and core mode-line, character-panel, Settings, profile, backup, productivity, and prepared-source files.
- **CI:** Not run. Continue independent work without waiting for in-progress CI.
- **Device:** No physical-device testing performed in this run.
- **Commit:** Planning and audit commits are on `0.1.0-development`; see branch history.
- **Blockers:** This environment cannot guarantee a 12-hour uninterrupted ChatGPT Work session or automatically relaunch a new Work run. Repository checkpoints support continuation, not autonomous relaunch.
- **Next:** Finish runtime route and settings wiring audit; then implement features in dependency order.

## Entry template

### YYYY-MM-DD HH:MM TZ — checkpoint title

- **Task:** What was being implemented or audited.
- **Changes:** Exact files and behavior changed.
- **Verification:** Exact commands run and their actual results.
- **CI:** Workflow/run URL and status, if applicable.
- **Device:** Actual physical-device checks performed, or explicitly pending.
- **Commit:** Commit SHA and branch.
- **Blockers:** Exact unresolved issue, or none.
- **Next:** One concrete next action.

## Rules

- Never record an unrun test as passed.
- Never infer physical-device acceptance from a successful build.
- Record failed commands and meaningful warnings, not only successes.
- Keep the latest checkpoint at the top of this file.
- Before pausing or ending a run, update this file and `.work/state.json`.
