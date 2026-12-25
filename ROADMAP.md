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

**Acceptance criteria**

- Existing 0.0.4 Terminal layout, sound, preview, animation and repeat behavior remain intact.
- Existing Default and Emacs preference values migrate without losing the selected mode.
- Custom Readline editing does not access surrounding text in sensitive fields.
- Foundation JVM tests and the complete Android preview build pass.
- Documentation does not claim that Standard QWERTY or functional Vim editing are already implemented.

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
