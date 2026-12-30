## 0.0.9 — Contextual suggestion buttons (development, not released)

- Keep the existing mode-line panel, Left / Center / Right regions, presets and row geometry intact; use the existing center `SUGGESTIONS` component as three equal, stable, independently tappable buttons.
- Integrate the pinned Hacker's Keyboard Suggest engine rather than adding a parallel lexical engine. Show up to three in-progress-word candidates, learned/dictionary next-word candidates after a word boundary, or editor command hints while an Emacs/Readline prefix is pending.
- Add Contextual, Words-only and Commands-only source modes. In Contextual mode, active editor command hints take priority over lexical predictions.
- Validate candidate snapshots and touch geometry so empty slots, inter-button gaps and stale candidates cannot select a different result.
- Preserve normal word acceptance through the upstream manual candidate path. Add guarded next-word acceptance that rechecks the preceding word, commits through the normal acceptance path, and records the previous-word to chosen-word bigram only after acceptance succeeds.
- Suppress lexical suggestions and learning for password/sensitive fields, terminal-owned buffers and editors that do not permit text access.
- Add a dedicated Suggestions settings page with enablement, source mode, button shape and surface, custom fill/text/border colors, spacing, inset, corner radius, border width, text scale, font weight and inactive-slot opacity.
- Share the button renderer between the live keyboard and Settings preview. Persist new values through named mode-line profiles and Settings backup/restore; reset all live mode-line settings without deleting named profiles.
- Add host regression coverage for fixed slot encoding, gap/bounds hit-testing and stale-snapshot rejection, plus prepared-source contracts for the IME, renderer, Settings, reset, profile and backup paths.
- Local FreeBSD build and physical-device acceptance remain required. No release tag or GitHub Release is created by this development checkpoint.
## 0.0.8.8 — Section-based mode-line architecture (development, not released)

- Make Left, Center and Right first-class, persisted layout regions instead of treating section membership as metadata on a flat component list.
- Route live IME snapshots and real keyboard-key geometry through the same section configuration and layout engine.
- Anchor Left and Right to the row edges and Center to the true row midpoint; collapse empty sections and trim temporary context before persistent edge controls.
- Replace the flat component list in Settings with a three-region editor, per-region ordering, explicit cross-region moves, visibility controls and per-component tap actions.
- Keep Mode, live Status, cursor Position and the pinned globe as the minimal baseline. Prefix, Search, Selection and Suggestions are enabled as contextual components but render only while they contain relevant state.
- Make the Neovim preset a quiet square, flat, monospaced, no-animation statusline. Keep the larger preset gallery under Advanced designs.
- Persist section membership and order in profiles and settings backup/restore; migrate legacy flat order without discarding custom layouts.
- Update section layout, empty-center, edge anchoring, action and migration regression coverage.
- Organize the mode-line editor into Presets, Section layout, Components, Appearance & geometry, and Motion & effects subpages; keep a live preview in a separate pinned panel above the scrolling controls.
- Add the same pinned-preview host for appearance, motion and character-preview style pages. Page caching preserves each page's preview across navigation.
- Scale settings typography against the current display's available dimensions while leaving Android dp touch-target dimensions intact. Let long option labels wrap and allow palette tiles to grow instead of clipping inside fixed-height parents.
- Add prepared-source checks for the new page routes, sticky-preview lifecycle, responsive typography and dynamic text layout.
- Give the minimal Neovim-style default and newly selected presets a subtle muted whole-row border, with width, opacity, inset, color and independent corner-radius controls. Users can still choose per-component outlines or turn the border off.
- Add one shared outline around the complete visible Left / Center / Right mode-line, with selectable whole-row, per-component or no-border modes plus width, opacity, inset and color controls.
- Add independent per-component label override, text scale, horizontal inset, text color and font-weight settings.
- Expand the Right panel with its own component gap and edge inset, cursor position formats, globe-only / code-only / combined language display, globe scale and optional section divider.
- Apply right-panel geometry to the live keyboard layout and pinned preview; retain the keyboard background as the mode-line surface.
- Preserve the new border, component and right-panel options in named mode-line profiles and Settings backup/restore.

- Source validation, host-JVM tests, prepared-source integration and CI Android build/package/alignment checks passed for candidate commit `540ce354f2d8fae1f3e439829c09955846b3c528`. Local FreeBSD build and physical-device acceptance remain unconfirmed.
- The `v0.0.8.8` tag now points to that candidate. Signed release workflow run [52340388830](https://github.com/soulz3r/soulkeys/actions/runs/52340388830) failed during persistent signing-key import, and no GitHub Release was published. Do not recreate the tag.

## 0.0.8.9 — Unified keyboard customization (development, not released)

Planned development scope:

- Unify keycap backgrounds, fills, outlines, geometry, shadows and opacity with class-level styling and individual key overrides.
- Customize primary and secondary key labels, including font family, weight, scale, color, alignment and padding.
- Add at least 20 real key-press animation styles, all powered by shared definitions used by both the Settings preview and the live keyboard.
- Add key-class and individual-key press overrides for animation style, speed, intensity and effect color; make the interactive Settings key preview resolve the same key appearance, animation and timing configuration as the live keyboard.
- Add a discoverable key-preview popup editor for surfaces, colors, border, radius, shadow, padding, width and height.
- Add at least 20 distinct popup-entry and 20 distinct popup-exit motions using the same runtime/preview engine.
- Provide independent appearance and motion presets plus one coherent keyboard preset.
- Preserve settings through profiles and backup/restore, respect reduced-motion settings and test runtime performance.
- Do not expose placeholder settings: every advertised control must change real runtime behavior and have regression coverage.
- Keep key-class and individual-key controls directly in the scrollable editor instead of displacing them with a pinned full-keyboard preview; open individual customization with a representative key selected for the active class, offer common-key shortcuts, and retain the resolved live keypress preview.
- Route the class-style and individual-key editor pages directly from the main Settings renderer; keep route IDs, destination builders and page labels in sync, and show a visible diagnostic for unregistered Appearance destinations instead of allowing an empty page.
- Log the selected editor destination and test both direct routes through the prepared-layout regression suite.

- Keep Mode, Editor engine and Keyboard layout on one fixed interaction contract: tap changes the physical keyboard layout; hold opens the editing-engine picker.
- Remove obsolete custom tap-action overrides for those fixed-gesture components during preference migration; keep custom tap actions available for other supported components.
- Show the active physical layout as a compact STD / TERM statusline component in the minimal Neovim default, and use Terminal consistently in current Settings summaries.
- Add prepared-layout regression guards for visible key-class, individual-key and live-preview sections.
- Resolve individual-key inheritance from the key's actual label/code class rather than the currently selected class tab, keeping the editor values and live preview aligned with the physical keyboard renderer.
- Use primary-code identities for Enter, Space and Shift shortcuts so icon labels do not change which key receives an individual override; unknown special codes defer to the selected class instead of guessing.
- Keep the interactive keypress preview aligned with live key padding, shape and shadow geometry, and render readable glyphs for code-addressed keys.
- Add pure-Java regression coverage for letter, symbol, action, space, modifier and utility class inference plus representative class samples.
- Connect class and individual-key customization changes to a lifecycle-managed live-keyboard preference listener; refresh the full dirty drawing buffer on the UI queue and unregister cleanly when the keyboard view detaches.
- Add a focused prepared-source regression suite for listener registration, full-buffer invalidation and detach cleanup.

Implementation and rendering-audit additions:
- Added a post-layout visibility audit for the Key classes and Individual keys editors. It verifies the page root, title, interactive controls, and measured keyboard-layout and animated keypress previews; on failure it replaces an empty/incomplete screen with an actionable diagnostic.
- New editor visits start at the top so stale saved scroll positions cannot hide the preview and controls.
- The live keyboard preview catches drawing/model failures and renders an on-canvas diagnostic instead of silently remaining blank. The animated keypress preview has the same failure-visible guard, accessible status, and canvas recovery.
- Expanded the Android emulator smoke test to open both editors and verify their keyboard previews, controls, and keypress-preview sections. The test now checks on-screen accessibility bounds and EditText hints so off-screen nodes cannot satisfy a visibility assertion.

## 0.0.8.7 — Configurable mode-line system (published prerelease)

- Replace the fixed status strip with an independently configurable component renderer on the dedicated seventh row.
- Add live Engine, Selection, Search, Pending Command, and Held Modifiers components alongside context, command hints, cursor position, custom text, optional mode glyph, optional brand mark, and optional language control.
- Make the default layout icon-free and remove the idle READY status; identify the active editor with text.
- Make the language label and globe control genuinely optional instead of leaving a permanent icon when the component is hidden.
- Reserve sufficient row height for a 16–42 dp visible mode-line surface and redraw the keyboard immediately when geometry or component settings change.
- Add 27 presets, including Developer HUD, Command Flow, and Selection Focus.
- Add independent text scale, border width, Glass/Solid/Outline surface styles, width, height, spacing, radius, opacity, density, alignment, visibility, and ordering controls.
- Add continuously animated Glow, Pulse, Soft, Breathe, Scan, Orbit, and Ripple effects; respect independent mode-line speed and global reduced-motion settings.
- Add an independently selectable keyboard-layout element and six accent choices, with matching live preview, profile persistence, and settings backup/restore.
- Animate the settings preview using the same selected effect and timing as the keyboard renderer.
- Persist all mode-line geometry and surface styling in named profiles and JSON backup/restore.
- Migrate untouched legacy Phosphor defaults and saved Phosphor profiles to the cleaner icon-free layout without overwriting customized layouts.
- Extend prepared-source regression checks for default visibility, component registration, presets, animation wiring, row geometry, profile/backup persistence, and live preference refresh.
- Exact-commit build validation and physical-device acceptance remain pending. No release or tag has been created.

## 0.0.8.6 — Input reliability and editor compatibility (published GitHub pre-release)

- Harden the existing Standard and Readline experience across touch and hardware input, layouts, Android editor compatibility, privacy and lifecycle behavior.
- Preserve the existing normalized input controller and apply narrow fixes with regression coverage.
- Publish the signed APK and SHA256SUMS as GitHub pre-release v0.0.8.6.


This milestone is focused on validating and hardening the existing Standard and Readline experience. It intentionally adds no new editing engine or major feature surface.

- Consolidate outstanding physical-device checks for on-screen and hardware modifiers, repeats, cancellation and multi-key sequences.
- Validate Terminal and Standard QWERTY layouts, touch targets, Shift output and layout switching on the device.
- Exercise active Readline command families across representative Android editors and document host-dependent capabilities.
- Recheck restricted-field privacy, terminal ownership, focus changes and input-session lifecycle.
- Add targeted regression coverage for every confirmed defect before changing the responsible runtime layer.
- Require exact-commit CI, complete local verification and physical-device/editor acceptance before publishing.

## 0.0.8.5 — Readline-focused application and deferred editor modes

- Keep Standard and Readline as the only editing modes exposed by the active application.
- Keep Readline as the default mode and preserve the separation between keyboard layout and editing behaviour.
- Preserve the Emacs and Vim implementations, their tests and their design contracts in source for future work, while disabling their application entry points.
- Normalize legacy Emacs/Vim preferences and imported profiles to Readline.
- Remove deferred editor selectors, guide entry points, home shortcuts, search results, deep-link destinations and mode-line branding from the active application.
- Keep the active Readline guide free of deferred-engine comparison copy.
- Archive deferred Emacs/Vim design documents under `docs/deferred/`.
- Align prepared-source checks with the current Readline mode-line identity and absent deferred logo assets.
- Split prepared-layout guide assertions into a focused module so the source-structure checks remain within their size limits.
- Add a version-specific signed GitHub pre-release workflow and acceptance checklist for direct APK sideloading.

## 0.0.8.4 — Beginner-friendly editing tutorials and configuration (development)

### Reliability and integration

- Keep a bounded six-page Settings view cache so navigation preserves scroll, focus and in-progress practice state; invalidate stale cached pages after preference changes.
- Move Settings page-cache ownership out of the Activity, stop rebuilding page trees on ordinary back/forward navigation, and narrow transitions to explicit page motion and container resizing.
- Add an emulator smoke assertion that the Settings search query survives opening a result and returning to the cached Search page.
- Replace APK-building push CI with source, pinned-upstream, prepared-source and host-JVM validation; APK builds remain a local acceptance step.
- Correct prepared-source checks to inspect the current implementation owners and focused test suites after the source modules were split.

### Persistence and platform safety

- Validate imported integer preferences as finite, integral signed 32-bit values; reject fractions, non-finite values and overflow instead of truncating or wrapping.
- Warn before users export backups that the JSON is unencrypted and may contain snippets, macros, clipboard entries, custom bindings and profiles.
- Document the current Android API 28 target, API 21 minimum and ARM64-only native package, with explicit migration acceptance requirements.

### Editing tutorials

- Split Readline and Emacs guides into overview, chapter and individual lesson pages with dedicated practice, command-aware checks and cross-mode comparisons.
- Preserve the exact command path in lesson practice and keep host-dependent or unobservable operations guided-only.
- Consolidate Readline and Emacs into a shared, view-independent curriculum model that owns chapters, lesson metadata, prerequisite links, key sequences, animated demo data, practice/self-check scenarios and cross-mode comparisons.
- Generate Emacs lessons from the canonical command inventory and effective keymap, retaining disabled/reassigned commands and exposing built-in, custom and disabled shortcut status.
- Add on-device lesson completion, mode-specific progress totals and reset; automatic exercises complete on verified pass, while host-dependent guided lessons can be marked reviewed.
- Persist each lesson's practice text, selection/cursor and exact command trace across Settings navigation and bounded page-cache eviction without invalidating the cache on every keystroke.
- Add lesson-level configure, disable and restore actions backed by the existing keybinding store and conflict validation.
- Keep Vim explicitly non-executable while reserving the same curriculum contract for its later engine.
- Render persistent Ctrl/Alt lock state from the normalized input controller and add regression checks for the visual lock lifecycle.
- Add a version-specific 0.0.8.4 signed GitHub pre-release workflow and release acceptance checklist; publication remains gated on local candidate verification and explicit approval.


## 0.0.8.3 — Complete Emacs editing profile (development)

- Align the public app version, Android versionCode 8003, APK filename and development branch.
- Specify the complete supported Emacs command surface and exact cursor, text, mark, kill-ring, search, argument, insertion, transformation and cancellation behavior.
- Return explicit command outcomes for pending, executed, no-op, unsupported, failed and cancelled operations.
- Preserve terminal ownership and never inspect password or no-personalized-learning text.
- Add fake-editor behavioral tests for resulting text, cursor, mark, selection and kill-ring state.
 

## 0.0.8.2 — Shared input controller

- Keep app version 0.0.8.2, Android versionCode 8002 and APK name `soulkeys-0.0.8.2.apk` aligned across the milestone.
- Make the normalized input controller the sole owner of touch modifier lifecycle, hardware modifier snapshots, held-key identity, repeat state, cancellation and session reset.
- Add a narrow soft-input adapter around the legacy Hacker's Keyboard renderer; route touch down, repeat, up and cancellation through normalized controller events.
- Normalize Android hardware Ctrl/Alt/Meta masks at the hardware adapter boundary; command handling reads modifier snapshots from the shared controller.
- Keep soft and physical cancellation source-isolated so cancelling a touch gesture cannot clear a physically held modifier.
- Reset all held and latched input state when the editor input or keyboard view finishes.
- Add host-JVM lifecycle tests and prepared-source checks for adapter boundaries, repeat routing, source-isolated cancellation and session cleanup.
- Published as the signed GitHub pre-release `v0.0.8.2`; the user confirmed physical-device acceptance.

# Changelog

All notable SoulKeys changes are documented here.

## 0.0.8.1

#### Standard QWERTY layout
- Add an optional Standard QWERTY keyboard with a permanent number row, conventional shifted number symbols, comma and period punctuation, and standard Shift, Backspace, Space and Return controls.
- Keep keyboard layout selection independent from the Readline, Standard and Emacs editing-engine preference.
- Preserve the dedicated seventh-row and compact Spacebar mode-line arrangements on Standard QWERTY and its symbol pages.
- Add an Ω entry point on both Standard symbol pages for a Unicode character picker; persistent favorites remain planned for 0.0.8.9.
- Add prepared-resource and host-JVM checks for row order, stagger, touch-target geometry, punctuation output, picker access and Unicode catalog validity.
- Match Standard QWERTY punctuation Shift outputs: comma produces `<` and period produces `>` with their faded alternate hints.
- The character-library panel entry point remains part of the later 0.0.8.9 character-panel milestone.
- Restore the Terminal utility-row Shift + backslash mapping to insert `|`, with the matching faded alternate hint and no layout-width changes.
- Keep the Terminal forward-slash key's faded `?` hint while removing the extra faded backslash hint.

## 0.0.8

- Audited the Readline and Emacs guide walkthrough examples against their command semantics; corrected next-line column preservation, made the saved mark visible in its preview, and clarified that go-to-line moves the cursor rather than selecting a line.
- The animated guide mode-line step counter now advances for each individual key tap, including modifier and key presses within one shortcut, instead of counting only shortcut chords.

### Appearance and mode-line controls

- Turn Appearance into a dedicated hub with a live keyboard preview and focused pages for palettes, keycap geometry, primary typography, and alternate hints.
- Show the installed package version in the home badge, About, Diagnostics, and copied diagnostic reports instead of stale hardcoded versions.
- Add a real globe control to the mode line. Tap it to cycle configured input languages, or open the language selector when only one or no language is configured; keep it available in both seventh-row and compact Spacebar mode-line layouts.

### Default behavior and learning polish

- Make Readline the default editing profile whenever no editor mode has been saved; preserve an explicitly saved Standard or Emacs choice.
- Make the dedicated seventh-row editor mode line the default for new installs and migrate the previously persisted compact default once on upgrade; compact Spacebar mode remains selectable.
- Select the Akko Lavenders sound pack when no sound pack has been saved, including runtime playback, Settings, and newly created profiles. The separate master sound switch remains opt-in.
- Replace static Readline and Emacs before/after examples with replayable animated editor previews.
- Audit every built-in guide example against its edit operation; correct cursor direction, deletion results, character and line transposition, sentence and paragraph navigation, blank-line deletion, line joining, mark/region state, quoted insertion, and kill-ring rotation.
- Make the Emacs quick start demonstrate setting the mark first, extending the region with two M-f commands, then killing and yanking it.
- Play each visible guide preview once, return its timeline to the beginning when finished, and let the Play demo button restart it on demand.
- Show the active editor profile and live command state in each guide preview's bottom mode line; use a filled block cursor instead of a pipe.
- Animate actual shortcut keycaps in every command preview, including latched Ctrl/Alt modifiers and ordered multi-stroke sequences; show the editor result after the key sequence completes.
- Autoplay each visible guide preview once and return it to the beginning when complete; keep manual replay available and stop playback when a preview leaves the screen.
- Put the animated key sequence at the preview's upper right and center the current step counter in the bottom mode line.
- Use filled, palette-based Settings buttons with clear idle, focused, and pressed states.
- Make on-screen Ctrl/Alt follow Shift's tap lifecycle: one tap enables, a slow second tap cancels, a quick double-tap locks, and a tap unlocks.
- Increase the dedicated mode-line row to 30dp and give Readline a plain terminal `>_` identity without a separate logo badge.
- Support held Ctrl/Alt chords alongside one-shot and locked modifier states.
- Consume one-shot Ctrl/Alt after any next key, including unbound and text-backed keys, and keep their state synchronized through held chords.
- Cancel pending one-shot or held Ctrl/Alt state when Android cancels a pointer stream, but preserve deliberate locks just as Shift does.
- Keep explicitly saved sound-pack choices and post-migration mode-line choices intact.

## 0.0.7 - GNU Readline and Emacs editing engine

### Release-candidate hardening
- Audit all 57 built-in Readline and Emacs bindings against concrete runtime executor branches in the prepared-source test.
- Extract bounded Unicode-safe character deletion, word rubout/kills, line kills and line joining into shared edit plans used by the Android handler and host-JVM tests.
- Assert resulting text and cursor positions for representative Readline and Emacs edit operations, including CRLF, supplementary Unicode and paragraph selection.
- Make paragraph marking cover the complete paragraph, preserve the existing line prefix when joining lines, and keep sentence-end movement at punctuation with Unicode code-point cursor counts.
- Clear pending search, numeric argument, quoted insertion, line prompt, modifier and yank-rotation state when touch input is cancelled; stop stale yank rotation after unrelated commands.
- Trigger the version-specific signing workflow from the `v0.0.7` tag push; the workflow creates the signed GitHub pre-release.
- Add a release operator guide for persistent signing secrets, local acceptance, the GitHub pre-release and device/editor sign-off.

### Mode line and main-row redesign
- Added selectable full seventh-row and compact Space-key mode-line layouts; compact Space mode is the default.
- Added a live, theme-aware status line with Unicode-safe line/column position, search, mark, pending-prefix, numeric-argument, quoted-insert, terminal and protected-field states.
- Replaced the Emacs badge treatment with a transparent vector logo; Standard retains the SoulKeys terminal identity. Vim remains unavailable until its editing engine exists.
- Added right-aligned, low-opacity next-key hints generated directly from the active keymap, including custom user bindings.
- Removed the permanent Fn key and dedicated main-layer arrows. The main bottom row is now Ctrl, Space, Alt.
- Persisted the mode-line layout choice through named profiles and settings backup/restore.
- Added a version-specific signed GitHub pre-release workflow and a 0.0.7 physical-device release checklist.

### Editing engine boundaries
- Separate command registration, pure keymap resolution, multi-key sequence state, Android editor capabilities and terminal-owned control-sequence forwarding.
- Keep terminal input terminal-owned: forward canonical Ctrl/Meta bytes before any surrounding-text or extracted-text request.
- Keep custom command text access disabled in password, visible-password, web-password, numeric-password and no-personalized-learning fields.
- Defer surrounding-text reads until a supported command has been resolved.

### Emacs editing operations
- Add the common Emacs editing map: character/line/buffer movement, page scrolling, word and sentence navigation, deletion, line/word kills, yank and kill-ring rotation.
- Match Emacs region semantics: C-w kills the active region, M-w copies it, C-Space sets the mark, and C-x C-x exchanges point and mark.
- Add universal and numeric arguments (C-u, M--, M-0 through M-9), repeated movement and kill operations, quoted insertion (C-q), open-line/newline/indentation, horizontal-space and indentation cleanup, blank-line deletion and line transposition.
- Add C-h b, a scrollable reference of the active built-in and user-defined bindings.
- Add C-x region case conversion, M-g g line navigation, and the standard C-m/C-Enter and C-i/C-Tab soft-key aliases.
- Add mark, exchange-point-and-mark, select-buffer, copy-region and kill-region operations, guarded by complete host text snapshots. Copy/kill-region resolve the stored mark against the active cursor even when Android has collapsed the visible selection.
- Refuse line/word navigation, deletion, transpose and case-conversion edits when the 2,048-character surrounding-text window cannot prove the relevant line or word boundary is complete.
- Add incremental forward/reverse search with repeat, cancellation and acceptance. It is available only when a non-sensitive editor supplies the complete text buffer within the 65,536-character cap.
- Add case conversion and Unicode-aware character/word transposition, including cursor-at-buffer-boundary and cursor-inside-word handling.
- Use code-point-safe scanning for supplementary Unicode characters and combining marks; handle LF and CRLF line endings.
- Keep terminal history in the terminal: Ctrl/Meta control sequences are forwarded, while ordinary text editors retain their own Up/Down behavior.
- Normalize physical Android Ctrl/Alt/Meta key events through the same Emacs keymap resolver as the on-screen modifiers, including named navigation keys and held-key repeats.
- Draw the GNU Emacs mode-line logo as a transparent foreground mark with no colored badge behind it.
- Use bounded InputConnection text windows and absolute setSelection offsets for horizontal Emacs cursor movement, with Android key-event fallback for editors that do not support direct selection.
- Make C-w region deletion work with both native Android selections and stored Emacs marks, including editors that return null from getSelectedText() or only expose partial ExtractedText windows.
- Keep text access fail-closed in password and no-personalized-learning fields while allowing safe non-reading editing actions; never use restricted selected text for the kill ring.

### Keymaps and safety
- Add C-x, C-c and C-h multi-key prefix support with a 1.5-second timeout and C-g cancellation.
- Support up to three chords per shortcut, a bounded custom map, deterministic import normalization, and prefix/direct-binding conflict detection.
- Add a keybinding editor, preset reset, custom overrides and explicit disabled bindings.
- Include user keymaps in profile capture/apply/delete and the versioned settings-backup allowlist.
- Add undo/redo commands only for editors that explicitly advertise the relevant capability in `EditorInfo.extras`. Default undo bindings are C-/, C-_ and C-x u; redo can be assigned with a custom binding.
- Keep unsupported multi-key undo/redo commands from leaking their final chord into the text field.

### On-keyboard editor mode line
- Keep the same compact Space-key and full seventh-row layouts, but make the line reflect the actual host editor state rather than a static mode label.
- Render the Emacs identity as a transparent vector asset and Standard as the SoulKeys terminal identity.
- Show live line/column position only when the complete host buffer is safely available. Refresh it on Android selection updates and after SoulKeys editing commands.
- Show pending prefixes as the primary state and dynamically render available next chords at the right edge with reduced opacity. Hints come from the same effective map used to resolve commands.
- Show incremental-search direction/query, mark state, numeric argument, quoted insertion, Ctrl/Alt modifiers, terminal ownership and protected-field status.
- Render the mode line independently from ordinary key labels and ignore taps on its display-only keycode.
- Keep one shared display model for Readline/Emacs and future Vim modal states; identify Vim as unavailable until the Vim editing engine is implemented.
- Desktop-only operations that require Emacs Lisp, files, windows, or application-owned buffers remain outside the IME command set; those operations belong to the host application.

### Verification
- Expand host-JVM coverage for command resolution, prefix composition/timeout/cancellation, Unicode search and editing, transpose boundaries, terminal control bytes and editor capability policy.
- Extend prepared-source checks to verify the Android editor adapter, terminal-before-text-read ordering, keymap profile/backup hooks, prefix cancellation and forward-word behavior.
- Android build and source-bootstrap CI run on branch 0.0.7. Physical-device validation remains required before any 0.0.7 release tag.


### Device-independent modifier lifecycle
- Replace device-capability-dependent on-screen Ctrl/Alt handling with the SoulKeys-owned `SoulKeysInputState` tap-latch and held-chord state machine; reset modifiers on cancellation and input-session changes.
- Route normalized on-screen and physical modifier state through the shared Emacs command dispatcher.
- Add host-JVM tests for modifier tap, hold, one-shot consumption, unlock, combined Ctrl/Alt, cancellation, and connection to C-f command resolution.

### Emacs dispatcher and Settings follow-up
- Introduce <code>SoulKeysEmacsEngine</code>, a platform-independent dispatcher for normalized touch and hardware chords, prefix composition, prefix expiry, custom overrides, disabled bindings, and unbound sequences.
- Keep the Emacs Settings reference synchronized with the active keymap through <code>SoulKeysEmacsGuide</code>; document every default binding and expose custom/disabled overrides.
- Add an Emacs learning page with modifier explanations, workflow examples, and a local practice editor.
- Add an explicit Vim learning placeholder without presenting the unimplemented Vim engine as functional.
- Give region copy/kill operations explicit <code>EXECUTED</code>, <code>NO_OP</code>, <code>UNSUPPORTED</code>, and <code>FAILED</code> outcomes; show feedback when an editor rejects or cannot support the operation.
- Preserve private-field text-access restrictions and correct disabled custom-binding normalization.

## 0.0.6 - Independent customization and keyboard interaction

### Keyboard appearance
- Add independent keycap controls for shape, fill, custom fill color and shadow.
- Separate primary labels from Shift hints and customize each independently.
- Add controls for label and hint typeface, weight, color, alignment, opacity, scale and position.
- Add Minimal, Soft and Terminal Contrast appearance presets.
- Store appearance settings in profiles and include them in versioned settings backup and restore.

### Motion and input
- Add independent character-preview entry and exit directions, durations, intensity and scale.
- Add configurable key-repeat start delay and repeat interval.
- Make Shift behavior explicit: one tap activates shifted labels for the next character, a double tap locks Caps Lock, and a subsequent tap unlocks it.
- Keep Shift, Fn, keypress and character-preview behavior independently configurable.

### Sound and haptics
- Add per-event sound controls for character, space, delete, enter, modifiers and function/navigation keys.
- Keep haptic strength and duration independent from sound and animation settings.

### App identity
- Add the SoulKeys launcher icon from the canonical `assets/icons/app_icon.png` source and use it for Android app icon resources.

### Release scope
- GitHub pre-release for direct APK sideloading.
- Physical-device checks remain part of release validation; automated CI does not replace testing the IME on a real phone.

## 0.0.5 - Architecture foundation and release candidate

### Keyboard foundation and input safety
- Introduce independent, stable keyboard-layout and editing-engine identifiers.
- Migrate legacy Default/Emacs preferences to Standard/Readline identifiers while retaining backwards-compatible values.
- Add an immutable, validated profile snapshot and local profile manager covering layout, editing engine, independent portrait/landscape heights, appearance, per-system motion speed, sound and haptic settings. Support create, apply, overwrite, rename, duplicate and delete.
- Extract Readline line and word boundary calculations into a pure Java component with host-JVM regression tests.
- Prevent SoulKeys Readline editing shortcuts from running in password and no-personalized-learning fields.
- Make Ctrl+Backspace and Ctrl+Delete remove complete Unicode code points instead of splitting UTF-16 surrogate pairs.
- Clear the in-memory Readline kill buffer when a new input view starts.
- Preserve the existing Terminal layout, Android IME integration, touch renderer and key-repeat machinery.

### Fn layer and presentation
- Make the Fn transition default to Morph, folding matching keycaps while their labels transform between layers.
- Add Morph, Cascade, Crossfade, Slide, Vertical Flip, Ripple, Zoom, Dissolve and Off as selectable Fn transition styles; implement distinct Slide and Ripple label transitions.
- Replace the desktop-heavy Fn layer with a phone-focused terminal/Neovim layout: Esc, F1-F12, Tab, Ctrl, Alt, Shift, compact arrows, Home/End, Page Up/Down, forward Delete and programming symbols.
- Remove Break, SysRq, Scroll Lock, Num Lock, Insert, Meta, duplicate cursor-select, .com, :-) and the legacy settings key from the Fn layer.
- Add configurable Shift Hint Morph, Vertical Flip, Cascade, Slide, Ripple, Zoom and Off transitions, plus Spring, Soft, Impact, Bounce, Glow, Pulse, Tilt, Squish and Off keypress animations.
- Add 44 palettes spanning all Catppuccin flavours, Dracula and Alucard, Tokyo Night variants, Everforest, Gruvbox, Nord, Rosé Pine, Kanagawa, One Dark, Solarized, Monokai Pro, GitHub, Ayu, Material Ocean and expanded MinMax Phosphor colours.
- Apply built-in and user-created seven-color palettes to the keyboard deck, keycaps, labels, hints, accents and cursor.
- Add selectable key-preview animation, adjustable preview character size and minimum display duration.

### Sound library
- Add ten classic Monkeytype sound packs alongside the ten mechanical-switch packs: Click, Beep, Pop, NK Creams, Typewriter, osu!, Hitmarker, Fist Fight, Rubber Keys and Fart.
- Bundle 148 original Monkeytype WAV recordings across 20 packs and retain their separate GPL-3.0 license and attribution.
- Add a Gboard-style Android system-click option as the default selected sound pack.
- Track SoundPool decode completion per recording, isolate individual WAV/cache failures, retry failed decodes and allow packs with no usable samples to retry on demand.
- Add six synthesized sound options: Sine, Sawtooth, Square, Triangle, Pentatonic and Wholetone. Render them on a dedicated background audio worker, handle partial AudioTrack writes and map keys to stable musical notes.
- Keep sound selection, master enable, absolute 0–100 per-key output gain and preview controls in the SoulKeys settings screen. The master sound toggle is off for a fresh installation.

### Settings experience
- Replace the numbered preference hub with a keyboard-focused dashboard containing a live palette preview, keyboard activation status, quick controls and concise setting summaries.
- Use one shared fullscreen controller for the launcher and settings Activity: configure edge-to-edge after content installation, hide Android system bars through the WindowInsets controller on API 30+, and retain the legacy immersive fallback on older Android versions.
- Match Termux Launcher's transient system-bar behavior: bars appear temporarily on swipe and Android hides them again without focus-change callbacks or repeated flag writes.
- Use transparent system-bar surfaces, disable Android's automatic bar-contrast scrims, and apply system-bar insets only; gesture regions do not shrink the content.
- Use one consistent 16dp outer content gutter with system-bar inset padding, avoiding custom gesture-inset calculations.
- Navigate Appearance, Motion, Sound and Feedback inside one settings Activity instead of launching nested copies; preserve the current page across recreation and return to the dashboard with Back.
- Make keyboard activation status detection resilient when Android restricts secure-settings reads.
- Replace the long palette button list with a filtered two-column swatch browser covering all 44 palettes and immediate preview updates.
- Replace per-option animation Demo buttons with compact choice tiles, a shared preview panel and one replay action.
- Categorize sound packs into System, Classic, Mechanical and Synthesized groups instead of presenting one long list.
- Refresh page hierarchy, section surfaces, touch targets, switch colors, reset actions and quick-control summaries without changing persisted preference keys.

### Field Console expansion
- Replace the launcher home with the same theme-aware SoulKeys Field Console visual system used by Settings, including the phosphor signal trace, matching surfaces, typography, status and fullscreen behavior.
- Add Keyboard, Appearance, Motion, Sound, Touch response, Profiles, Productivity and System modules, plus settings search, user-pinned shortcuts and one-tap home controls.
- Add independent portrait/landscape height controls, an in-settings keyboard test and explicit Standard/Vim roadmap states without pretending those future layouts or engines are implemented.
- Add key typeface, label scale, key outlines, function-key emphasis and a validated seven-color custom palette editor.
- Add global and independent Shift/Fn/keypress/popup speed controls, reduced motion, and configurable haptic strength and duration.
- Add local profile create/apply/overwrite/rename/duplicate/delete, plus versioned JSON settings backup and restore.
- Add local snippets, text-template macros and a manually saved clipboard shelf. Clipboard content is never collected automatically; these entries are saved or copied only after an explicit action.
- Add an About/licensing section, local diagnostics, privacy information, global reset and pinned-page backup support.

### Settings and polish pass
- Redesign the launcher as the same Field Console dashboard as Settings: shared hero hierarchy, signal trace, dynamic keyboard status, matching module tiles, search entry, pinned shortcuts, quick controls and feedback actions. Open launcher modules directly at their matching settings page; refresh launcher status when returning from Android input-method settings.
- Replace the four-key appearance sample with a live six-row Terminal keyboard preview that reflects palette, key geometry, outlines, function-key tint, font and label scale while sliders move. The preview also keeps the backslash key plain and shows the question-mark hint only on forward slash.
- Make saved snippets, text macros and clipboard-shelf entries editable in place; add copyable local diagnostics and cap settings-backup imports at 1 MiB.
- Add adjustable keypress intensity and keep the live motion preview, keyboard renderer, saved profiles, backup/restore and reset actions synchronized with the same preference.
- Add a one-tap haptic test that uses the currently selected strength and duration without requiring the keyboard to be enabled.
- Make settings restore replace the complete SoulKeys-owned preference snapshot, clearing values omitted by older backups while leaving unrelated Android preferences untouched.
- Add a direct System-to-Accessibility entry and expose reduced-motion preference alongside label legibility and contrast controls.
- Validate pinned settings destinations and add a local prepared-layout regression test proving the backslash shifted hint is removed while the forward-slash question-mark hint remains intact.
- Redesign the settings landing page as a SoulKeys field console with a live phosphor waveform, animated scan line, travelling key pulse, keyboard activation state and compact two-column module navigation.
- Give Shift, Fn, keypress and character-popup motion systems independent detail pages, each with its own replayable preview and focused style choices.
- Rework the previews to demonstrate each animation family separately, including popup entry and exit, radial Fn ripple, spring key response, multi-ring glow and pulse feedback.
- Add restrained animated page transitions and prevent long module summaries from clipping; keep the dashboard's editor-engine status in sync with the actual preference.
- Refresh keyboard activation state when returning from Android's input-method settings, and route unknown saved pages back to the dashboard cleanly.
- Pause the animated field-console signal while the settings Activity is backgrounded, then resume it only when the dashboard is visible.
- Release the detached dashboard view reference when navigating into a detail page.
- Make popup entry, label handoff and dismissal use the selected style consistently; remove the restricted PopupWindow animation preset so all popup styles are available to the preview glyph.
- Separate the directional Cascade transition from the center-out radial Ripple transition in the Fn layer.
- Keep keycap motion consistent with the renderer's shared fold and tilt response; let each animation style control its labels rather than adding fake keycap transformations in the preview.
- Match keypress preview interpolation and glow-ring opacity to the real press, hold and release animators; preserve the sustained Pulse state during the preview.
- Use Android-equivalent bounce and overshoot curves, the same popup entry/hold/exit durations, and runtime-specific Shift/Fn stagger timing in the previews.
- Align profile key-radius and key-gap validation ranges with their appearance controls.
- Cancel preview animators before immediately hiding disabled or non-character key previews, preventing stale transforms from leaking into the next popup.
- Add structured GitHub bug-report and feature-feedback forms; collect useful reproduction details and link both forms plus the issue tracker from the settings footer.
- Remove the shifted hint from the backslash utility key; preserve the forward-slash key and its shifted question-mark hint unchanged.
- Smooth Shift and Fn easing, replace the clamped overshooting key-release curve, and give Bounce a dedicated keypress interpolator.
- Render synthesized notes on a high-priority background audio worker using Android's system-sonification stream; preload the selected recorded pack during IME startup.
- Add resilience logging for AudioTrack failures and retain the custom-theme-editor placeholder.

### Verification and release status
- Add CI coverage for mode mapping, text boundaries, Unicode deletion and profile validation/round-tripping.
- Add Android 16 emulator coverage for launcher startup, all eight settings modules, all four motion detail pages, pinned shortcuts, profiles, custom palettes, snippets, clipboard shelf, sound preview and fatal-exception detection.
- Verify the generated Fn layout, all 148 WAV assets, audio-on-key-down wiring, animation resources and Android APK packaging.
- Source validation, host-JVM foundation tests, signed preview APK build, prepared-source checks and Android 16 emulator interaction tests must pass on the latest commit. Physical-device regression testing remains required before publishing the 0.0.5 pre-release.
- Standard QWERTY, functional Vim editing, interactive profiles and dictionary suggestions remain planned milestones, not 0.0.5 features.

## 0.0.4 - Customization and motion (development)

- Replace procedural key noises with the original Monkeytype mechanical-switch WAV recordings.
- Add ten switch packs: Akko Lavenders, Cherry MX Black ABS/PBT, Cherry MX Blue ABS/PBT, Cherry MX Brown PBT, Kailh Box White, Razer Green, Tealios V2 and Trust GXT 865.
- Preserve ten original WAV variants per pack byte-for-byte and include the source attribution and separate GPL-3.0 license in the APK.
- Decode the source bundles during build preparation, then preload the recordings through Android SoundPool on a background thread.
- Select varied samples while avoiding immediate repeats; remain silent rather than substitute unrelated system click effects if a sample cannot load.
- Play one mechanical-switch recording on the initial key-down only; printable-key hold-to-repeat continues entering characters silently without replaying the sound on every repeat tick.


- Add a dedicated SoulKeys appearance settings screen, separate from upstream Hacker's Keyboard preferences.
- Add persistent MinMax Phosphor, Terminal Amber and Monochrome label palettes.
- Add persistent keycap corner-radius and key-separation controls; these change drawing geometry without changing touch hitboxes.
- Add animated Shift-label transitions: Hint Morph, Vertical Flip and Cascade, with the faded alternate symbol moving between its corner hint and the main label position.
- Correct centered-label positioning in the animation renderer so the moving character settles on the exact static label baseline and center.
- Animate Fn layout changes by matching old/new key positions and transitioning changed labels with Cascade, Crossfade, Slide or Vertical Flip.
- Add Spring, Soft, Impact and Off keypress motion. The keycap scales, shifts its surface color and receives a restrained theme-accent pulse.
- Add a staggered keycap arrival response during Fn changes: a subtle scale settle and brief theme-accent surface tint accompany the label transition.
- Refine enlarged key previews with Bounce, Soft and Off entrance/exit styles plus animated character handoffs while a pointer moves between keys.
- Cancel and clean up motion animators on layout replacement and view detach; avoid starting no-op release animations for keys that were never pressed.
- Coordinate modifier transitions so a Shift-state update triggered during Fn switching does not compete with the active Fn label handoff.
- Keep motion settings independent from haptics, key sounds and the animated character preview.
- Apply visual preferences in the keyboard renderer from the shared preference store; read preferences once per redraw rather than once per key.
- Keep the default palette and geometry aligned with MinMax Phosphor.
- Keep GPU shaders, glow and blur out until frame time, battery use and thermal behavior can be measured on physical Android devices.
- Physical-device validation, lifecycle testing, accessibility checks and performance profiling are required before release.


## 0.0.3 - Compact keyboard visual refresh (GitHub pre-release)

- Use dynamic screen-relative sizing, defaulting to 30% with a 20–45% in-app slider. Normalize the final row so the five-row Fn layer and six-row normal layer retain exactly the same total height.
- Draw individually separated 10dp rounded keycaps with no outline strokes, retaining the MinMax normal, function, pressed and checked surfaces.
- Replace the boxed preview with one accent-colored glyph above printable keys; keep it visible for at least 180ms and animate its rise/fade without a background card.
- Apply the exact MinMax Phosphor dark surfaces and light foreground to every keyboard state; use the fullscreen launcher/setup screen.
- Add a prefilled editable keyboard-test field to the app so Emacs/Readline shortcuts can be exercised without opening another application.
- Keep alternate-character mini-keyboards disabled while preserving printable-key hold-to-repeat.
- Remove the dedicated ampersand key; Shift+7 remains the standard ampersand mapping. Preserve hold-to-repeat, the six-row layout, the Fn layer and existing editor modes.
- Merge SoulKeys Android value overlays by resource name so upstream dimensions and timing defaults are not discarded.


### Validation note

The automated Linux build, APK signing, package alignment and generated-source checks pass. Physical-device input-method lifecycle testing remains required before promoting this pre-release to a stable release.


## 0.0.2 - Terminal editing modes (development)

- Promote the extension row into the permanent six-row compact layout.
- Add a dedicated ampersand key and printable-key hold repeat.
- Add persistent Default and Emacs mode selection; reserve Vim mode for a later implementation.
- Implement Emacs/Readline cursor movement, word movement, deletion, kill and yank commands inside the IME.
- Keep terminal-specific history, redraw and interrupt commands forwarded to the focused app.

## 0.0.1 - Compact keyboard foundation

- Establish the standalone Neovim Android-style APK build.
- Fetch and pin Hacker's Keyboard upstream source.
- Retain the six-row compact layout and compact Fn layer as defaults.
- Retain the upstream keyboard model, base view renderer, touch tracking, hit-testing, and Android IME integration.
- Replace the upstream setup/tutorial screen with a minimal SoulKeys setup screen.
- Fix the app to one base renderer and remove alternate theme layout variants and theme selection.
- Hide the legacy in-keyboard settings key and disable default suggestions, voice input, and key preview popups.
- Keep the upstream source pristine; apply all source adaptations in the disposable build tree.

This remains a development build pending real-device validation and the SoulKeys-owned visual redesign.
