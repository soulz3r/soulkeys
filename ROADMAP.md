# SoulKeys roadmap

**Current milestone:** 0.0.5  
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
- [x] Build a theme-aware SoulKeys Field Console in the launcher and a matching eight-module settings experience.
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

The Field Console and settings experience are part of the 0.0.5 release surface. Keep the existing visual identity, but make the interface a practical control surface rather than letting visual effects and an expanding settings catalog compete with the keyboard itself.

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
- [ ] Audit every homepage and settings animation for reduced-motion and global motion-speed compliance, including the Field Console effects.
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

**Do not begin the 0.0.6 keyboard-state or editing-engine implementation until every gate below is satisfied.** These are release-readiness requirements for 0.0.5, not optional polish tasks.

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
6. Only after all entry gates pass, begin 0.0.6 keyboard-state and editing-engine work.

## 0.0.6 — Terminal, editing engines and keyboard-state core

**Goal:** make the developer keyboard dependable and implement real editing engines.

- Refactor shared key-event processing behind explicit keyboard-engine interfaces.
- Centralize modifier state and modifier-release rules.
- Define and test repeat policy: initial delay, repeat interval, cancellation and touch transitions.
- Preserve long-press-to-repeat behavior without alternate-character popups or repeated sound during a hold.
- Complete GNU Readline and Emacs-style shortcuts.
- Implement Vim Normal, Insert and Visual modes as a real modal state machine.
- Add Vim motions: h, j, k, l, w, b, e, 0 and $.
- Add operators and commands: d, y, c, p and x, including operator-motion combinations.
- Add configurable mappings and clear mode feedback.
- Improve Ctrl, Alt, Esc, Tab, arrows, function keys and programming-symbol access.
- Implement a dedicated Command Mode for Termux, SSH clients and remote shells.
- Handle unsupported editor operations gracefully.

**Acceptance criteria**

- Readline behavior is deterministic in supported text fields.
- Vim transitions and operator/motion combinations are unit-tested.
- Modifier state is released correctly after consumed commands, cancellation and field changes.
- Repeat never continues after pointer release, cancellation or keyboard teardown.
- No editor engine silently rewrites terminal commands.

## 0.0.7 — Standard Mode

**Goal:** make SoulKeys a credible everyday keyboard, not a terminal keyboard with a row removed.

- Implement a conventional QWERTY layout and dedicated number row.
- Add familiar punctuation and symbol access.
- Implement Shift, Caps Lock, backspace, enter and space behavior.
- Add emoji access and a familiar typing toolbar.
- Add Standard editing as the default engine for Standard layout.
- Add reliable switching between Standard and Terminal layouts.
- Keep the shared keyboard engine, renderer and settings model.
- Preserve independent editing-engine selection when switching layouts where appropriate.

**Acceptance criteria**

- A user can use Standard Mode for everyday typing without needing Terminal Mode.
- Standard and Terminal layouts share one tested input engine.
- Layout switching does not leave stale modifier, touch or animation state.

## 0.0.8 — Intelligent typing

**Goal:** provide useful local typing assistance without interfering with power-user workflows.

- Add an English dictionary and word suggestions.
- Add configurable autocorrection and a personal dictionary.
- Add custom words and abbreviation expansion.
- Add context-aware behavior for messaging, search, email, URLs, code and terminal fields where Android exposes enough information.
- Protect password and private fields.
- Disable autocorrection in Terminal Mode and never silently alter shell commands.
- Add emoji suggestions and optional next-word prediction.
- Design dictionaries as independently installable language data.
- Keep vocabulary and personalization local.

**Acceptance criteria**

- Suggestions are responsive and can be disabled.
- Autocorrection is predictable, reversible and configurable.
- Terminal, password and private fields do not receive inappropriate suggestions or corrections.
- The typing engine can support more languages without replacing the keyboard engine.

## 0.0.9 — Productivity and personalization

**Goal:** make SoulKeys configurable as a complete working environment.

- Add opt-in local clipboard history, pinned entries and configurable expiration.
- Exclude password and other sensitive fields from clipboard collection.
- Add a snippet manager with one-tap insertion and abbreviation expansion.
- Add date/time snippets and user-defined templates.
- Add a local, user-controlled macro system for text and editing operations.
- Add profiles such as Everyday, Developer, Terminal, Vim and Minimal.
- Persist and restore profile layout, editing engine, portrait/landscape height, appearance, sound, haptics and typing behavior.
- Make profile switching quick and safe while the keyboard is active.
- Extend theme customization: MinMax Phosphor, Terminal Amber, Monochrome and user-defined palettes.
- Add keyboard size, spacing, key radius, borders and optional effects.
- Add sound-pack selection, volume, haptic and animation controls.

**Acceptance criteria**

- Profiles survive app restarts and switch without stale key or modifier state.
- Clipboard history is opt-in, local and excludes sensitive contexts.
- Snippets and macros are predictable, editable and user-controlled.
- Appearance and feedback settings never block or delay key input.

## 0.1.0 — Complete, polish and public release

**Goal:** deliver the first complete version of the product vision.

- Add Bangla typing and dictionary support.
- Add additional language dictionaries through a documented local installation model.
- Add optional swipe typing if it meets responsiveness and accuracy requirements.
- Finish personal-vocabulary management.
- Profile keyboard/typing performance, memory and battery use.
- Complete accessibility review for touch targets, contrast, key labels and feedback.
- Test representative Android versions, screen sizes, orientations and input-field types.
- Audit permissions, data handling, clipboard behavior and privacy.
- Review third-party assets, licenses and attributions.
- Write onboarding, settings, troubleshooting and contributor documentation.
- Verify release signing, upgrade continuity, APK identity and checksums.
- Run the full regression suite and resolve all release-blocking defects.

**Acceptance criteria**

- Every advertised 0.1.0 feature has a usable, tested implementation.
- Standard and Terminal experiences both work reliably.
- Standard, Readline and Vim editing engines behave predictably.
- Profiles, dictionaries, snippets and preferences persist correctly.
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
