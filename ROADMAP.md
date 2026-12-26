# SoulKeys roadmap

**Current milestone:** 0.0.7 implementation (automated verification pending; physical-device verification required)  
**Target:** 0.1.0, the first complete public release

SoulKeys is a customizable Android keyboard combining everyday typing, terminal productivity and modal text editing.

> A keyboard that feels natural for everyday typing and gives developers and power users direct control when they need it.

This roadmap is the implementation plan. A milestone is complete only when its functionality is implemented, tested, documented and verified against its acceptance criteria. A version number alone does not make a feature complete.

## Product model

SoulKeys has two independent configuration dimensions:

- **Keyboard layout:** Standard or Terminal.
- **Editing engine:** Standard, Readline or Vim.

These dimensions must remain independent. Supported combinations include Standard + Standard, Standard + Vim, Terminal + Readline and Terminal + Vim.

One shared keyboard engine handles touch input, key state, modifiers, repeat and event dispatch. Layouts provide key arrangements and labels; editing engines interpret editing commands. Presentation, typing, productivity and persistence remain separate responsibilities.

## Architecture boundaries

- **Android IME:** input-method lifecycle, editor context and InputConnection integration.
- **Keyboard engine:** layout selection, touch/key state, modifiers, repeat policy and key event dispatch.
- **Layouts:** Standard and Terminal definitions using shared key behavior.
- **Editing engines:** Standard, Readline/Emacs and Vim.
- **Typing engine:** dictionaries, suggestions, autocorrection and personal vocabulary.
- **Presentation:** rendering, themes, animation, sound and haptics.
- **Productivity:** clipboard, snippets, macros and profiles.
- **Settings and storage:** typed preferences, local profile persistence, import/export and privacy controls.

Keep Android framework integration in Java or Kotlin. Consider a native C core only if profiling demonstrates a need for deterministic key processing or mapping performance. Do not introduce JNI merely to use C.

## 0.0.5 — Architecture foundation and stability

**Goal:** establish clear ownership boundaries and testable foundations without regressing the current Terminal keyboard.

- [x] Introduce independent keyboard-layout and editing-engine identifiers.
- [x] Migrate legacy Default/Emacs preferences safely and retain backwards-compatible values.
- [x] Add a validated, immutable keyboard-profile data model.
- [x] Persist named local profiles with create, apply, overwrite, rename, duplicate and delete operations.
- [x] Include independent portrait and landscape keyboard heights in profile snapshots.
- [x] Build one theme-aware SoulKeys Home experience, opened from both the launcher and Android IME settings.
- [x] Add settings search, pinned shortcuts, home quick controls, keyboard test and independent portrait/landscape height controls.
- [x] Add built-in and user-defined palettes, key typography, key-label scale, borders and function-key emphasis.
- [x] Add global and per-system motion speeds, reduced motion, and configurable haptic strength and duration.
- [x] Add versioned JSON settings backup and restore with an explicit SoulKeys preference allowlist.
- [x] Add local snippets, text-template macros and an explicitly manual clipboard shelf; no automatic clipboard collection.
- [x] Extract Readline line/word boundary calculations into a host-JVM-testable component.
- [x] Prevent custom Readline commands from inspecting password or no-personalized-learning fields.
- [x] Make Ctrl+H and Ctrl+D delete complete Unicode code points.
- [x] Clear the in-memory kill buffer when a new input view starts.
- [x] Add CI coverage for mode mapping, text boundaries, Unicode deletion and profile validation/round-tripping.
- [x] Document the current architecture and retained upstream keyboard-engine boundary.
- [ ] Complete physical-device regression testing for Terminal behavior, lifecycle, modifiers, repeat, sounds and animations.


### 0.0.5 UI/UX stabilization

The canonical Home experience is part of the 0.0.5 release surface. Keep the existing visual identity, but make the interface a practical control surface rather than letting visual effects and an expanding settings catalog compete with the keyboard itself.

**Homepage and dashboard**

- [ ] Put the two primary configuration dimensions first: Keyboard Layout (Terminal / Standard) and Editing Engine (Standard / Readline / Vim). Clearly distinguish implemented choices from planned or unavailable ones; never present an unfinished engine as usable.
- [ ] Use prominent, accessible segmented controls or choice cards for those dimensions.
- [ ] Reduce the phosphor waveform, scan line and key-pulse effects to a restrained status treatment. Respect reduced-motion and global motion-speed settings; allow decorative animation to be disabled.
- [ ] Add a compact live status strip showing the active layout, editing engine, keyboard height, palette and sound pack.
- [ ] Make homepage modules scannable with an icon, short label and one-line current value instead of long descriptions.
- [ ] Keep a persistent keyboard test field visible or reachable in one tap, so changes can be checked without leaving settings.

**Information architecture and navigation**

- [ ] Consolidate navigation around Home, Keyboard, Appearance, Motion, Sound & Haptics, Productivity, Profiles & Backup, and System / About.
- [ ] Reduce deep Motion navigation by bringing Shift, Fn, keypress and character-preview controls into one clearly sectioned page with a shared preview. Expandable sections are preferred where they improve phone-sized navigation.
- [ ] Keep page transitions restrained and make decorative transitions respect reduced-motion and global motion speed.
- [ ] Finish and verify global settings search across every relevant setting, description and page; retain the existing search entry point.

**Density, hierarchy and feedback**

- [ ] Add Recently Used and Favorites areas to the palette browser so users do not have to repeatedly scan all 44 palettes.
- [ ] Make the currently selected motion option obvious without requiring a Demo tap; retain replayable previews.
- [ ] Ensure live-capable settings produce immediate, visible keyboard feedback. For settings that require an IME restart or cannot apply live, state that requirement clearly.
- [ ] Standardize spacing, corner radii, control hierarchy and touch-target sizing. Reduce nested cards and avoid competing animations on the same screen.
- [ ] Keep the interface readable and navigable at phone-sized dimensions and with accessibility settings enabled.

**Implementation hygiene**

- [ ] Extract reusable Java UI building blocks such as SectionCard, ChoiceTile, PaletteSwatch, MotionPreview and StatusStrip instead of duplicating layout construction.
- [ ] Keep the current Java implementation stable for this release; evaluate XML or a hybrid structure for complex screens after 0.0.5 is stable rather than combining a wholesale UI rewrite with the engine refactor.
- [ ] Audit every homepage and settings animation for reduced-motion and global motion-speed compliance, including Home-screen effects.
- [ ] Preserve the existing profile, backup/restore, reset and preference-migration behavior as settings are reorganized.

**UI/UX completion criteria**

- The homepage makes the active layout and editing engine immediately clear and exposes the most-used controls without requiring a tour through multiple pages.
- The status strip reflects the actual persisted and active configuration, not merely the last selected UI value.
- Motion controls are discoverable in a consolidated structure, with current selections visible and previews usable.
- Search returns relevant settings reliably.
- Reusable components reduce duplication without changing input behavior or breaking settings persistence.
- Visual customization never changes keyboard hitboxes, touch targets, key timing or typing responsiveness.

**Acceptance criteria**

- Existing 0.0.4 Terminal layout, sound, preview, animation and repeat behavior remain intact.
- Existing Default and Emacs preference values migrate without losing the selected mode.
- Custom Readline editing does not access surrounding text in sensitive fields.
- Foundation JVM tests and the complete Android preview build pass.
- Documentation does not claim that Standard QWERTY or functional Vim editing are already implemented.


### Mandatory 0.0.6 entry gates

**Do not begin 0.0.6 feature implementation until every gate below is satisfied.** These are release-readiness requirements for 0.0.5, not optional polish tasks.

1. **Physical-device regression suite is green**
   - [ ] Verify IME show and hide behavior across representative apps.
   - [ ] Verify portrait/landscape orientation changes and height restoration.
   - [ ] Verify modifier sticky, latch, release and cancellation behavior.
   - [ ] Verify hold-to-repeat timing, release cancellation and absence of repeated sound spam.
   - [ ] Verify animation cleanup on layout changes, view detach and keyboard teardown.
   - [ ] Verify password and no-suggestions fields: custom Readline behavior must remain inactive and must not inspect surrounding text.
   - [ ] Verify multi-pointer interactions, rapid key transitions and quick app switching.
   - [ ] Record device, Android version, test result and any remaining defects in the release checklist.

2. **No regressions from 0.0.4**
   - [ ] Confirm the Terminal layout, sound behavior, character previews, basic animations and repeat behavior remain identical or better.
   - [ ] Fix and retest any regression before proceeding.

3. **Foundation tests and profile model are stable**
   - [ ] Keep immutable profile validation and round-tripping green.
   - [ ] Keep legacy mode migration green.
   - [ ] Keep Unicode code-point deletion and text-boundary tests green.
   - [ ] Keep sensitive-field guards green.
   - [ ] Run the complete local and CI test suites after the final 0.0.5 changes.

4. **Settings information architecture is stable**
   - [ ] Surface Layout and Editing Engine clearly on the homepage, without advertising unfinished combinations as functional.
   - [ ] Make keyboard height, palette, sound and motion enable/disable controls easy to reach.
   - [ ] Complete the status strip, global search and the agreed navigation cleanup.
   - [ ] Avoid starting a large settings restructure while the keyboard engine is being rewritten.

5. **0.0.5 has a defensible done state**
   - [ ] Execute the physical-device checklist in `RELEASING.md`; do not treat an APK build or emulator smoke test as a substitute.
   - [ ] Close animation and lifecycle edge cases found during device testing.
   - [ ] Confirm documentation, version metadata, CI and the working tree are release-ready.
   - [ ] Create the 0.0.5 release tag only after the checks above have actually passed and signing continuity is verified.

**Required order of work**

1. Complete the physical-device regression checklist and fix what it exposes.
2. Tighten the homepage: Layout and Engine prominence, truthful live status, and less competing animation.
3. Consolidate Motion navigation and improve settings search and discoverability.
4. Extract the first reusable UI building blocks and verify settings persistence and previews.
5. Re-run foundation, local, CI and device tests; close the 0.0.5 release checklist.
6. Only after all entry gates pass, begin 0.0.6 customization and quality-of-life work.

## 0.0.6 — Customization and quality of life

**Goal:** make every visible and interactive keyboard subsystem independently configurable, while keeping the existing Terminal layout reliable.

**Implementation status:** the feature set below has been implemented on the `0.0.6` branch. This is not a release-complete status: the Android build, automated checks and physical-device acceptance suite must still be run against the final branch head.

**Character preview overhaul**
- [x] Add independent Appearance, Position, Behavior and Motion sections.
- [x] Appearance: font family, weight, size, text color, background mode/color, shape, corner radius, padding, border, shadow and opacity.
- [x] Position: above-key or keyboard-centered anchoring, offsets, dimensions and final horizontal and vertical screen-edge clamping after the above-key fallback.
- [x] Behavior: minimum and maximum visibility, hide delay, held-key updates, printable/special-key policy and hold visibility.
- [x] Motion: independent entry/exit styles and durations, direction, movement/scale intensity, easing and interruption behavior.
- [x] Provide a live appearance preview and preserve the compact default.

**Keyboard appearance and interaction**
- [x] Separate keycap shape, radius, spacing, fill, border and shadow from key-label typography.
- [x] Customize primary labels and shift hints independently: family, weight, scale, alignment, color, opacity and position.
- [x] Give Fn-layer transitions and keypress feedback independent visual and motion controls.
- [x] Keep Shift behavior predictable: one tap enables one-shot shifted labels, a second tap inside Android's double-tap timeout locks Caps Lock, another tap unlocks it, and typing consumes one-shot Shift.
- [x] Keep sound packs, per-event sound behavior, volume and haptics independently configurable.
- [x] Add bounded repeat timing controls and load the settings when pointer trackers and the keyboard view are created.
- [x] Keep presentation drawing separate from the keyboard key objects and their touch hitboxes.

**Settings and persistence**
- [x] Use typed, validated preferences with migration-safe defaults.
- [x] Route new keyboard appearance, sound and repeat settings through profile capture/apply/delete and versioned JSON backup/restore.
- [x] Preserve old 0.0.5 profiles and backups by applying validated defaults for settings they do not contain.
- [x] Add common appearance presets and progressive disclosure for advanced typography and hint controls.
- [x] Keep the launcher and IME settings entry points on the same canonical Home experience.
- [x] Reuse shared section, slider, toggle, choice-tile and action builders as screens are extended.

**Acceptance criteria**
- [ ] Every advertised control changes real keyboard rendering or behavior; verify on a built APK.
- [ ] Visual settings do not change hitboxes, touch targets, key timing or input latency; verify by device testing.
- [ ] Character preview remains correctly positioned at screen edges and through orientation changes.
- [ ] Existing profiles/backups migrate safely and round-trip all new settings in a running app.
- [ ] Local tests and CI pass on the final branch head.
- [ ] Physical-device regression testing passes, including the IME and system navigation-bar hiding, plus repeat/sound lifecycle.

**0.0.7 release gate:** complete real-device IME and terminal regression checks before creating the release tag.
## 0.0.7 — GNU Readline and Emacs editing engine

**Goal:** provide a dependable, configurable editing-command engine without pretending an Android IME is a full Emacs editor.

**Implementation status:** in final verification on branch `0.0.7`. Host-JVM tests, prepared-source checks and Android CI are the automated acceptance gate. Real-device IME and terminal regression checks remain required before creating a release tag.

- [x] Separate keymap resolution, command registration, editor adapters and host-application forwarding.
- [x] Support Emacs/Readline movement, word and line navigation, deletion, kill/yank, mark and region operations.
- [x] Add kill-ring rotation, incremental search where the host editor supports it, transpose and case commands.
- [x] Keep history terminal-owned and forward canonical control sequences instead of simulating shell history in Android text fields.
- [x] Add undo/redo only when the target editor explicitly advertises support through `EditorInfo.extras`.
- [x] Support multi-key prefixes C-x, C-c and C-h, with a 1.5-second timeout and cancellation with C-g.
- [x] Keep terminal behavior terminal-owned: forward control and Meta sequences before reading editor text.
- [x] Add customizable keymaps, conflict detection, reset-to-preset and profile/backup persistence.
- [x] Keep sensitive-field guards: custom commands do not inspect surrounding text in password or private fields.
- [x] Add JVM coverage for command resolution, key-sequence timeout/cancellation, Unicode editing/search, terminal bytes and editor-capability policy.
- [x] Add a logo-led, theme-aware adaptive mode line with full seventh-row and compact Space-key layouts; compact mode is the default.
- [x] Remove the permanent Fn key and main-layer arrow keys; use a Ctrl, Space, Alt bottom row.
- [x] Persist the mode-line layout preference through profiles and settings backup/restore.
- [x] Add a live status line with Unicode Emacs identity, safe line/column position, editor/search/mark/argument states and dynamic right-aligned prefix hints.
- [x] Generate prefix hints from the same active keymap used for command resolution, including custom bindings.
- [x] Expand the Emacs editing map with region semantics, numeric arguments, quoted insertion, sentence/word movement and line editing commands.
- [ ] Complete physical-device regression for terminal forwarding, incremental search, selection/region operations and host-specific undo/redo opt-in.

**Automated acceptance criteria**
- [x] Command resolution and supported pure editing operations are deterministic in the host-JVM suite.
- [x] Terminal forwarding is ordered before any text reads and tested with canonical Ctrl/Meta sequences.
- [x] Prefix sequences time out or cancel safely; the state machine does not retain expired or cancelled prefixes.
- [x] User mappings are wired into profile capture/apply/delete and the settings-backup allowlist.
- [x] Sensitive and terminal contexts are excluded from surrounding-text and complete-buffer reads.

## 0.0.8 — Vim modal editing engine

**Goal:** add a real, testable modal editing state machine.

- Implement Normal, Insert and Visual modes with clear keyboard feedback.
- Add motions: h, j, k, l, w, b, e, 0 and $.
- Add operators and commands: d, y, c, p and x, including operator-motion combinations.
- Add configurable mappings, mode-specific keymaps and escape/cancellation behavior.
- Keep Vim independent from keyboard layout: Terminal + Vim and Standard + Vim must remain possible.
- Forward host-specific commands when an Android editor cannot safely implement them.

**Acceptance criteria**
- Mode transitions, motions and operator/motion combinations are unit-tested.
- Unsupported operations fail safely without corrupting text or leaving the keyboard in a stale mode.
- Modifier, pointer and keyboard lifecycle changes cannot strand the state machine.

## 0.0.9 — Standard QWERTY and everyday typing

**Goal:** make SoulKeys useful as an everyday keyboard, not just a terminal keyboard with a row removed.

- Implement a conventional QWERTY layout and dedicated number row.
- Add familiar punctuation, symbol and emoji access.
- Implement Shift, Caps Lock, backspace, enter, space and a familiar typing toolbar.
- Add a Standard editing engine for ordinary typing.
- Add reliable switching between Standard and Terminal layouts.
- Keep layout, editing engine, appearance and keymaps as independent configuration dimensions.
- Preserve the shared keyboard engine, renderer and settings model.

**Acceptance criteria**
- Standard Mode supports ordinary everyday typing without requiring Terminal Mode.
- Standard and Terminal layouts share one tested input engine.
- Layout switching does not leave stale modifier, touch, animation or editor state.

## 0.1.0 — Intelligent typing, polish and public release

**Goal:** deliver the first complete SoulKeys experience with useful local typing assistance and release-quality reliability.

**First follow-up after 0.1.0:** make the keyboard status line customizable from the Settings app. Allow users to choose visible segments, ordering, position display, prefix-hint visibility, identity glyph and compact/full presentation, and persist those choices through profiles and settings backup/restore.

- Add an English dictionary, suggestions, configurable autocorrection and a personal dictionary.
- Add custom words, abbreviation expansion, emoji suggestions and optional next-word prediction.
- Add context-aware behavior for messaging, search, email, URLs, code and terminal fields where Android exposes enough information.
- Protect password and private fields; disable autocorrection in Terminal Mode and never silently alter shell commands.
- Add opt-in local clipboard history, pinned entries and configurable expiration; exclude sensitive fields.
- Add a snippet manager, date/time snippets, templates and a local user-controlled macro system.
- Add profiles such as Everyday, Developer, Terminal, Vim and Minimal, with fast safe switching.
- Finish user-defined palettes, keyboard size/spacing and sound/haptic customization.
- Add Bangla typing and dictionary support, with additional languages through a documented local installation model.
- Profile keyboard/typing performance, memory and battery use.
- Complete accessibility review for touch targets, contrast, key labels and feedback.
- Test representative Android versions, screen sizes, orientations and input-field types.
- Audit permissions, local data handling, clipboard behavior, third-party assets, licenses and attributions.
- Write onboarding, settings, troubleshooting and contributor documentation.
- Verify release signing, upgrade continuity, APK identity and checksums.
- Run the full regression suite and resolve all release-blocking defects.

**Acceptance criteria**
- Every advertised 0.1.0 feature has a usable, tested implementation.
- Standard and Terminal experiences both work reliably.
- Standard, Readline/Emacs and Vim editing engines behave predictably within their supported host capabilities.
- Profiles, dictionaries, snippets and preferences persist correctly.
- Sensitive fields remain protected and terminal commands are never silently autocorrected.
- No known release-blocking defects remain.
- The signed release APK upgrades the previous release without changing signing identity.

## Global engineering rules

1. Keep one shared keyboard engine. Do not fork the keyboard implementation for each layout or editor.
2. Test behavior, not just compilation. A feature is not complete because the APK builds.
3. Preserve existing functionality unless a deliberate behavior change is documented.
4. Keep dictionaries, profiles, clipboard data and personalization local-first.
5. Never silently autocorrect Terminal Mode commands.
6. Protect password and private fields from suggestions, autocorrection and clipboard collection.
7. Prioritize input latency and reliability over animation or decoration.
8. Keep preferences typed, validated and migration-safe.
9. Test input-field transitions, keyboard hide/show, orientation changes, modifier release and repeat cancellation.
10. Do not introduce accounts, advertising, cloud typing analytics or unnecessary network permissions.

## Explicit non-goals

SoulKeys is a keyboard, not an operating system. Do not add built-in AI chat, mandatory accounts, advertising, cloud-based typing analytics, aggressive prediction or heavy effects that compromise responsiveness.
