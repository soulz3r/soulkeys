# SoulKeys engineering audit: 0.0.8.4

**Audit date:** 2026-12-27  
**Branch reviewed:** `0.0.8.4`  
**Public version:** `0.0.8.4` (`versionCode 8004`)  
**Scope:** source-level review before beginning the Vim engine.

This is a source and test-architecture audit, not a claim that every device-level behavior has been exercised. Visual measurements, typing latency, TalkBack behavior, and editor-specific `InputConnection` behavior still require emulator/physical-device verification.

## Executive assessment

The project has a solid base worth protecting: command registries are separate from Android views, the editor adapter has explicit privacy/capability boundaries, the soft/hardware input controller has host-JVM tests, the Emacs executor uses explicit result states, practice fields exercise real SoulKeys input, and the build verifies package identity, signing, and 16 KB native alignment.

The main concern is that the product has reached the point where several parallel implementations and lifecycle paths are harder to reason about than the individual features. The next milestone should be a hardening milestone, not another engine. Fix deterministic command defects, establish a single owner for editor state, make CI trustworthy, measure the typing/render hot path, and validate Android host compatibility before implementing Vim.

## P0: release-blocking consistency and correctness

### 1. The stated Emacs-first product direction conflicts with current defaults

The current first-run/default model is Readline:
- `SoulKeysModes.EditorEngine.defaultEngine()` returns `READLINE`.
- `SoulKeysProfile.terminalDefault()` stores Readline.
- Empty profiles inherit that Readline default.
- Configuration tests explicitly require Readline.
- User-facing copy and README describe Readline as the default.
- Source-preparation output still says Ctrl+A is enabled as a Readline default.

This conflicts with the intended Emacs-first Android keyboard direction. It must be changed as one coordinated product decision across fresh-install defaults, settings, migration, profiles, tests, guides, and documentation.

**Migration warning:** older installs may already have a persisted `readline` value even when the user never explicitly chose it. The current preferences do not reliably distinguish an explicit choice from a value written by an earlier default migration. Do not blindly overwrite stored Readline preferences. Define a safe fresh-install policy and a transparent upgrade policy that preserves intentional choices.

### 2. Prepared-layout test execution must remain self-contained

The reported local failure was:

```
NameError: name 'prepare_source' is not defined
```

The runner was subsequently updated to supply this input. A later CI run then exposed the separate source-ownership defect: after the source-preparation code was modularized, `SoulKeysModeLine.cursorPosition` and `SoulKeysKeymap.availableBindings` moved into `31_update_soul_keys_mode_line.javafrag`, while visual mode-line generation lives in `scripts/prepare_source/mode_line_renderer.py`. The check still searched only the generated view and the small top-level `prepare-source.py` orchestrator, so it failed even though the correct implementation existed.

**Hardening follow-up:** the assertions now check each marker at its actual owner:
- renderer and visual fields in `mode_line_renderer.py`;
- live IME calls in `31_update_soul_keys_mode_line.javafrag`;
- public formatter APIs in `SoulKeysModeLine.java` and `SoulKeysKeymap.java`;
- drawable consumption in the generated keyboard view.

The runner also previously executed all suites in one mutable `exec()` namespace, so modules could silently depend on variables created by earlier suites. It now imports each suite as an isolated package module. Genuinely shared inputs (`prepare_source`, generated `view_source`, and generated `ime_source`) are loaded explicitly by `prepared_layout_checks.common`. The structural test guards this arrangement and rejects a return to shared `exec()` globals.

The next CI attempt passed the mode-line ownership checks and exposed another independent test defect: the touch modifier assertion searched for the two literal characters `\\n` instead of an actual newline between statements. The assertion now uses a real newline, and the structural test prevents the double-escaped form from returning.

Reviewing the remaining suites also found the same source-layer mistake in guide-practice and seventh-row checks. They searched the top-level preparation orchestrator for code now owned by the editor-mode Java fragments or the generated `LatinIME.java`. Those checks now inspect the specific practice templates and generated IME source, and the structural guard rejects the old lookup pattern.

The Settings checks had the same stale assumption: customization labels were expected in the old monolithic Activity even though the UI had been split into page-owner classes. The checks now aggregate all extracted Settings page sources. This also corrected stale assertions for the package-private palette-dialog delegate and the current `renderPage(String requestedPage)` API.

That review exposed one genuine missing control rather than another test-only issue: the sound engine, profile schema, and backup schema supported `soulkeys_sound_function`, but the Sound library page had no Function keys toggle. The toggle has now been restored and guarded alongside the other per-key sound controls.

**Gate:** prepared-layout tests must pass on the same exact commit as APK verification before this branch is considered green.

## P1: editor-engine behavior and architecture

### 3. Emacs incremental search is not wired into the mode-line state

The executor owns Emacs search state through `SoulKeysEmacsIncrementalSearch`, including its direction and query. The generated mode-line updater instead supplies the older IME-level `mSoulKeysSearchActive`, `mSoulKeysSearchBackward`, and `mSoulKeysSearchQuery` fields, which are used by the legacy search path.

The result is that Emacs search can be active while the mode line does not report SEARCH/REVERSE or the current query. Add an executor search-direction accessor and have the mode line read the active engine's actual state. Keep Readline state independent.

### 4. Repeated numeric yank rotation does not advance through the ring correctly

`SoulKeysEmacsKillRing.rotateYank()` calls `nextKill(replacement)` for repeated rotations, but `nextKill()` always scans from the newest ring entry. It does not continue from the previously selected ring position. With multiple rotations, the selection can bounce between entries instead of advancing through older entries as the documented repeated-rotation behavior requires.

Track the current yank-ring index and move relative to it. Add tests for:
- one and multiple rotations;
- wraparound;
- duplicate kill entries;
- ring capacity rollover;
- negative/zero/bounded arguments;
- invalidation after unrelated typing, movement, selection changes, and commands.

### 5. Emacs mark offsets can become stale after ordinary editing

The executor stores mark as an integer UTF-16 document offset. Ordinary text typed between commands invalidates that offset if the insertion/deletion happens before the mark. The executor's ordinary-input handling invalidates yank rotation, but does not rebase the saved mark. Later region commands can therefore target the wrong range.

Define point/mark ownership and update semantics against Android selection/text-change callbacks. If an edit cannot be tracked reliably, invalidate the mark rather than silently using a stale offset. Add tests for edits before/after mark, replacement of selected text, cursor movement, external edits, and editor/session changes.

### 6. Paragraph navigation does not handle CRLF blank-line separators

Paragraph navigation searches for literal `\n\n`. A blank line in CRLF text is `\r\n\r\n`, so paragraph start/end calculations do not recognize it as the same boundary. The line helpers already contain CR/LF/CRLF handling, but the paragraph helpers do not share that model.

Use one logical-line/paragraph boundary implementation and test LF, CRLF, standalone CR, mixed line endings, consecutive blank lines, and cursor positions on boundaries.

### 7. Similar command state and execution paths coexist

The newer executor owns mark, kill-ring, and incremental-search logic, while the generated `LatinIME` integration still carries legacy mark, kill-buffer/ring, search, and command state. Some older paths remain needed for Readline or restricted-field fallbacks, but the ownership boundary is not obvious from the runtime.

Before Vim, create a command/state ownership matrix that identifies for every command:
- resolver and active keymap;
- transient state owner;
- command execution owner;
- Android capability requirements;
- cancellation/reset behavior;
- mode-line status source;
- guide and practice scenario;
- regression test.

Then consolidate duplicate Emacs state. The class named `SoulKeysEmacsEngine` is primarily a shared normalized key-sequence dispatcher, not the text-editing engine; rename it when doing a focused API cleanup so the architecture is obvious.

### 8. Editor operations need explicit partial-failure semantics

The Android adapter performs compound operations through `InputConnection`, for example selecting a range and then committing replacement text. Some executor operations then set the final selection after a successful replacement. A host can accept the text mutation but reject a later selection update. The operation may return FAILED even though the document has already changed.

Do not assume Android editor operations are atomic. Specify what each result means when a partial mutation has occurred, keep the editor state recoverable where possible, and add fake-editor tests that fail each stage independently. Verify the behavior on multiple real editor implementations.

### 9. Unicode correctness needs a documented boundary

The current movement/deletion contract is code-point-aware and avoids splitting UTF-16 surrogate pairs. That is better than raw code-unit movement, but it can still split user-perceived grapheme clusters such as emoji with skin-tone modifiers, flags, and ZWJ family sequences.

Make an explicit product decision: either use grapheme-cluster boundaries for user-facing character motion/deletion, or clearly document code-point behavior as a deliberate limitation. Add tests for combining marks, variation selectors, regional-indicator flags, skin tones, ZWJ sequences, and case expansion. The mode-line display-column calculation is also heuristic and should not be presented as exact terminal-cell width for all fonts/scripts.

## P1: typing latency and rendering

### 10. Mode-line updates do too much work on the typing path

The generated updater requests a complete extracted-text snapshot (up to 65,536 characters) and scans it to calculate line/column. It also reads preferences, builds display strings, and iterates keyboard keys each time it is called. The updater is reached from typing, modifier, selection, and other IME events.

This creates repeated editor IPC plus O(document length) work on a high-frequency path. It is a credible latency risk, but the actual impact must be measured on device.

Improvements:
- separate cheap state updates from expensive cursor-position calculation;
- coalesce redundant redraws;
- cache preferences and stable display state;
- avoid fetching a whole document when the cursor line/column is not shown or has not changed;
- calculate position incrementally where possible;
- refresh after confirmed selection/text changes rather than every modifier callback.

### 11. Mode-line drawing allocates objects repeatedly

The generated draw method creates multiple `Paint` and `RectF` instances and retrieves the Emacs drawable during keyboard drawing. Keyboard redraws can happen frequently. Cache paint objects, typefaces, drawables, and reusable geometry in the view; update only their properties when the theme or state changes.

Benchmark before and after on a low/mid-range Android device, with the mode line visible and hidden. Track key-to-render latency and frame timing rather than relying on visual intuition.

### 12. Animation specifications are duplicated

Motion timing values live in runtime code and are repeated in preview/demo views. Duplicated constants can drift, making the animation shown in Settings differ from actual typing behavior. Create a shared motion specification used by runtime, settings preview, and guide demos. Ensure reduced-motion behavior, interruption behavior, and lifecycle cleanup are consistent.

## P1: Settings navigation, lifecycle, and Android platform compatibility

### 13. System Back and the in-app back arrow navigate differently

The toolbar arrow uses guide hierarchy to return from a lesson to its chapter and from a chapter to its guide overview. `onBackPressed()` sends nearly every non-home page directly to Home. Users get different navigation depending on how they go back.

Centralize parent-page resolution and use it for toolbar Back, system Back, and predictive Back. Add tests for guide nesting, appearance details, motion details, search, and restoration after Activity recreation.

### 14. Settings rebuilds the whole screen for many small changes

`renderPage()` creates a new view tree and ScrollView and calls `setContentView()`. Numerous setting callbacks rerender the entire page. This can reset focus, cursor/selection, accessibility focus, transient form state, and expensive child views. Scroll positions are kept in an in-memory map, but only the current page/current scroll offset is saved across Activity recreation.

Prefer targeted updates for a changed control, preserve screen state, and avoid recreating practice fields or animated previews when their settings do not require it. Measure page-open and control-change frame times before choosing whether to cache views or introduce fragments. A wholesale UI framework rewrite is not required to fix this.

### 15. Android target SDK is far behind the compile SDK

The build uses compile/platform API 36 but `build.sh` sets `TARGET_API=28`. This is an old compatibility target. Raising it is not just changing one number:
- Target 35 enables enforced edge-to-edge on Android 15+, so all launcher/settings surfaces must handle system-bar and IME insets and avoid obscured controls.
- Target 36 disables the Android 16 edge-to-edge opt-out and changes predictive-back behavior; `onBackPressed()` is no longer called for apps targeting API 36 on Android 16+.

Create a staged target-SDK migration with screenshots/inset checks, keyboard/IME behavior verification, and predictive-back tests. Official references: [Android 15 behavior changes](https://developer.android.com/about/versions/15/behavior-changes-15), [Android 16 behavior changes](https://developer.android.com/about/versions/16/behavior-changes-16), [Views edge-to-edge guide](https://developer.android.com/develop/ui/views/layout/edge-to-edge).

If Google Play distribution is planned, the current policy (as of this audit date) requires new apps and updates to target API 36 from August 31, 2026. The project's current documentation describes GitHub sideloading, so this is a future distribution requirement unless Play is selected. [Google Play target API policy](https://support.google.com/googleplay/android-developer/answer/11926878).

### 16. Layout responsiveness and accessibility need acceptance coverage

The home screen uses fixed-height dashboard cards and some settings/guide actions use 38–42dp heights. Fixed heights and narrow two-column layouts can clip at larger font scales, small widths, landscape, split-screen, or translated labels. Some controls have no explicit accessible description, including the toolbar back glyph.

Use responsive columns and content-driven heights, keep interactive targets comfortably sized (48dp baseline), add clear TalkBack names/selected states, and test font scaling, TalkBack, keyboard navigation, portrait/landscape, and small screens. Source review cannot establish visual quality without screenshots and device checks; treat this as an acceptance gap, not a claim that every page is visibly broken.

## P2: guides, settings data, and maintenance

### 17. Guide completeness is behind the documented design

The practice system is a strong foundation: it uses the actual IME path, verifies the command trace and text/cursor/selection, and avoids claiming success for unobservable operations.

Still open:
- lesson completion/progress is not persisted;
- prerequisite tracking is incomplete;
- lesson pages do not deep-link to the binding editor;
- multiple disabled custom bindings can collapse into one generic “disabled” lesson because the guide catalog deduplicates by command name;
- the displayed effective shortcut, custom override, disabled state, and direct configuration action should remain synchronized;
- guide/demo state can be recreated when the page is rebuilt.

Fix the catalog model so each disabled override remains identifiable by its shortcut and underlying command, and make lesson configuration links use the active keymap. Keep the honest guided-only handling for viewport/host-dependent behavior.

### 18. Settings defaults, reset, profile, and backup schemas are scattered

Preference keys and defaults are maintained across settings UI code, typed settings helpers, profile serialization, backup allowlists, reset logic, and tests. Adding a setting can omit one of these surfaces without a compiler error.

Create a single preference schema (key, type, default, valid range/enum, profile inclusion, backup inclusion, reset behavior, migration) and generate or validate the related operations from it. Add round-trip tests for defaults, reset, profile capture/apply/delete, and export/import. Preserve unknown future backup fields safely if forward compatibility is desired.

### 19. Backup import validation and IO can be improved

Import currently accepts any JSON numeric value for integer preferences and truncates it via `intValue()`. It should reject fractional values and validate per-key limits before mutation. The Activity also reads the selected backup synchronously on the UI thread (with a 1 MiB cap). Validate fully before changing preferences and move file IO/parsing off the main thread with visible progress/result handling.

### 20. User text libraries need size limits and stable IDs

Snippets/macros/clipboard shelf entries are stored as JSON strings in SharedPreferences. There is a 30-entry cap, but no per-entry or total text-size cap, and IDs are based on millisecond timestamps. Large payloads can inflate preference reads/writes and backups; rapid creates can collide.

Set clear per-entry and total-storage limits, use collision-resistant IDs, report errors in the UI, and consider moving larger text payloads out of SharedPreferences. Manual clipboard capture is a good privacy choice and should remain explicit.

### 21. The optional emulator smoke script previously pointed at an obsolete APK

At the audit baseline, `scripts/smoke-settings-emulator.sh` hardcoded `build/soulkeys-0.0.5.apk` even though the active version was 0.0.8.4. This made the `--emulator` route stale. The hardening follow-up now derives the APK path through `scripts/version.sh --apk`, and the structural test rejects a return to the obsolete filename.

The smoke test covers several settings surfaces, but not the active IME, Emacs command execution, touch/hardware modifier parity, real editor compatibility, or full accessibility behavior.

### 22. Release documentation is stale for the active branch

`RELEASING.md` still instructs the user to work on branch/version 0.0.8.3 and tag `v0.0.8.3`. Keep historical release records immutable, but make the general release procedure branch/version-driven so it cannot accidentally send a future candidate through an old release path.

### 23. Preparation modules and runtime wiring should have one clear source of truth

The source-preparation package contains focused modules and Java fragments, but the actual generated runtime is composed by an orchestration script. Audit every module for dead/unused code and every fragment for a matching generated-source assertion. In particular, do not keep a preparation module that appears authoritative but is not imported/called by the current orchestrator. Keep transformations deterministic, idempotent, and tied to the pinned upstream revision.

## Ordered hardening plan before Vim

1. **Make CI trustworthy:** fix the source-ownership assertions, remove hidden test namespace dependencies, fix the stale emulator APK path, and require both workflows green on the exact candidate SHA.
2. **Freeze the Emacs-first product policy:** define first-run behavior and safe upgrade semantics, then synchronize defaults, profiles, settings, migration, guides, and docs without overwriting deliberate user choices.
3. **Fix deterministic command defects:** mode-line search state, yank rotation, mark rebasing/invalidation, CRLF paragraph logic, and partial-operation result semantics.
4. **Consolidate state ownership:** document command/state ownership, reduce duplicate Emacs/IME state, and keep Readline compatibility explicitly separated.
5. **Lock down Unicode and Android editor contracts:** decide grapheme semantics, document capability limitations, and test at least two materially different Android editor apps on physical hardware with both touch and physical keyboard input.
6. **Measure and optimize hot paths:** instrument mode-line updates, editor snapshot calls, rendering allocations, sound warm-up, and animation frame timing; optimize against measurements.
7. **Repair Settings navigation and lifecycle:** consistent parent navigation/system Back, state preservation, targeted updates, responsive layout, TalkBack, and large font support.
8. **Harden persistence and guides:** unified preference schema, profile/backup round-trips, bounded text libraries, persisted learning progress, per-binding disabled lessons, and configuration deep links.
9. **Modernize Android targeting in stages:** handle API 35 edge-to-edge and API 36 predictive Back before raising target SDK; validate IME behavior on current Android versions.
10. **Freeze the Emacs acceptance contract:** all supported commands, guides, tests, device records, privacy boundaries, and regression checks agree. Only then begin the Vim engine.

## Acceptance gate to start Vim

Do not start Vim until all of the following are true:

- Both GitHub workflows pass on the exact branch commit.
- `./scripts/test-local.sh` passes, including prepared-source checks and emulator smoke where available.
- Emacs keymap, executor, mode-line, guide, practice, and settings all describe the same active behavior.
- No known deterministic editor-operation defect remains in the supported command contract.
- Touch and physical keyboard modifier behavior has been tested on the target phone.
- At least two Android editor apps have documented capability/behavior results.
- Mode-line and keyboard typing performance has been measured before/after changes.
- Settings Back navigation, recreation, accessibility, font scaling, and orientation have been accepted.
- Preference/profile/backup round-trips pass without changing intentionally selected engine/layout values.
- Android target-SDK migration has an explicit compatibility plan and passing device tests.

**Audit conclusion:** SoulKeys has a credible foundation, but it is not ready to add another engine without first tightening these contracts. The next work should make the existing keyboard predictable, measurable, and boringly reliable. That is the foundation a good Vim engine deserves.
