# Changelog

All notable SoulKeys changes are documented here.

## 0.0.5 - Architecture foundation (development)

- Add independent, stable keyboard-layout and editing-engine identifiers.
- Add safe migration from the legacy Default/Emacs preference to the new Standard/Readline identifiers while retaining a compatibility value for the current IME adapter.
- Add an immutable, validated keyboard-profile snapshot covering layout, editing engine, portrait and landscape keyboard height, appearance, motion, sound and haptic settings.
- Extract Readline line and word boundary calculations into a pure Java component with host-JVM regression tests.
- Prevent SoulKeys Readline editing shortcuts from running in text, visible-text, web and numeric password fields.
- Make Ctrl+Backspace and Ctrl+Delete remove complete Unicode code points instead of splitting UTF-16 surrogate pairs.
- Clear the in-memory Readline kill buffer when a new input view starts, preventing text from one field from being yanked into another.
- Preserve the existing Terminal layout, Android IME integration, touch renderer and key-repeat behavior while establishing the next architecture boundaries.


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
