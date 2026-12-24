# Changelog

All notable SoulKeys changes are documented here.

## 0.0.1 - Compact keyboard foundation

- Establish the standalone Neovim Android-style APK build.
- Fetch and pin Hacker's Keyboard upstream source.
- Retain the five-row compact layout and compact Fn layer as defaults.
- Retain the upstream keyboard model, base view renderer, touch tracking, hit-testing, and Android IME integration.
- Replace the upstream setup/tutorial screen with a minimal SoulKeys setup screen.
- Fix the app to one base renderer and remove alternate theme layout variants and theme selection.
- Hide the legacy in-keyboard settings key and disable default suggestions, voice input, and key preview popups.
- Keep the upstream source pristine; apply all source adaptations in the disposable build tree.

This remains a development build pending real-device validation and the SoulKeys-owned visual redesign.
