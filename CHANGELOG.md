# Changelog

All notable SoulKeys changes are documented here.

## 0.0.3 - Compact keyboard visual refresh (development)

- Compress the six-row keyboard again: 0.230in key height, 0.005in vertical padding and 0.020in bottom padding.
- Keep the Gingerbread input renderer while applying SoulKeys-owned MinMax Phosphor colors to the keyboard, keycaps and pressed states.
- Add a compact raised character preview with fade, scale and lift animation; show it only for printable single-character keys.
- Keep alternate-character mini-keyboards disabled while preserving printable-key hold-to-repeat.
- Preserve hold-to-repeat, the six-row layout, the Fn layer and existing editor modes.
- Merge SoulKeys Android value overlays by resource name so upstream dimensions and timing defaults are not discarded.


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
