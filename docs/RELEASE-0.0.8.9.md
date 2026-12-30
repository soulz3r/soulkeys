# SoulKeys 0.0.8.9 release acceptance

## Candidate identity

- Branch: `0.0.8.9`
- Version: `0.0.8.9`
- Android versionCode: `8009`
- APK: `soulkeys-0.0.8.9.apk`
- Tag: `v0.0.8.9`
- Distribution: GitHub pre-release with signed APK and SHA256SUMS
- Previous published pre-release: `v0.0.8.7`

## Automated acceptance

- [ ] Active branch is `0.0.8.9`; working tree is clean and the local branch contains the exact validated candidate commit.
- [ ] Version name, Android versionCode, APK name and tag agree.
- [ ] Shell/Python syntax, source-structure and prepared-source checks pass, including live appearance listener lifecycle coverage.
- [ ] Host-JVM foundation tests pass, including key identity, appearance model, presets, motion and persistence tests.
- [ ] Pinned Hacker's Keyboard preparation succeeds.
- [ ] Local signed APK builds and passes package identity, signature and 16 KB ELF alignment checks.
- [ ] Prepared-layout checks pass against the exact generated renderer.
- [ ] Release signing uses the existing persistent keystore and certificate. Never generate a replacement key.
- [ ] The release workflow is configured to build the exact tagged commit and publish only the APK and SHA256SUMS.

## Physical-device acceptance

Test on the Realme C71 running Android 16 with the exact candidate APK. Record the candidate commit and APK SHA-256.

### Key-class appearance

- [ ] Settings → Appearance → Key classes & individual keys opens both dedicated editor pages.
- [ ] The Settings log contains `Rendering key-class appearance editor` when opening the class editor and `Rendering individual-key appearance editor` when opening the individual editor.
- [ ] Both dedicated routes render their own editor builders directly; neither screen is replaced by the parent card page.
- [ ] An invalid Appearance page ID displays a diagnostic destination instead of a blank page.
- [ ] The Letters, Symbols, Modifiers, Space, Actions and Utility class selectors all work.
- [ ] Changing class fill, opacity, shape, radius, border width/color, shadow, label font/weight/scale/color/opacity/alignment and padding changes the actual keyboard keys, not only the Settings preview.
- [ ] A class change updates the keyboard immediately after returning from Settings. No keyboard restart or app relaunch is required.
- [ ] A class override affects every matching physical key while leaving other classes unchanged.
- [ ] Reset class overrides returns that class to inherited global appearance.

### Individual-key appearance and inheritance

- [ ] Quick targets Q, A, @, 1, Enter, Space, Tab and Shift select the intended physical key.
- [ ] Visible-label and `code:<primary key code>` targets resolve icon-only keys without collisions.
- [ ] Individual fill, geometry, border, shadow, label and padding overrides change only the selected physical key.
- [ ] Unset individual properties inherit from the key's actual physical class, even when the editor's class tab differs.
- [ ] Individual-key changes refresh the actual keyboard without switching layouts or restarting the IME.
- [ ] Removing an individual override restores inherited class styling.

### Keypress motion and preview parity

- [ ] The keypress preview uses the selected class/key's resolved appearance and motion settings.
- [ ] Keypress style, speed, intensity and effect color change the real on-key down/up animation.
- [ ] Class-level keypress settings apply to all keys in that class; per-key settings override only the selected key.
- [ ] Reduced-motion disables nonessential keypress animation while preserving usable key feedback.
- [ ] The keyboard remains responsive during fast repeated typing and multi-touch input.

### Popup motion and presets

- [ ] Popup appearance settings change the real long-press character preview and its Settings preview.
- [ ] Popup entry and exit styles, direction, easing and duration behave consistently in preview and live use.
- [ ] Key appearance, keypress, popup appearance and popup motion preset families apply the intended settings.
- [ ] Applying one preset family does not erase individual-key overrides from unrelated families.

### Persistence and regression checks

- [ ] Class and individual-key overrides survive app restart.
- [ ] Named profile create, duplicate, overwrite, switch and delete preserve class/key overrides and motion configuration.
- [ ] Settings backup export/restore preserves class and individual-key appearance overrides.
- [ ] Reopening Settings, leaving Settings and reattaching the keyboard does not leave stale rendering or duplicate preference listeners.
- [ ] The dedicated seventh-row mode-line and the Standard/Terminal physical layout tap/hold contract remain functional.
- [ ] No regression in ordinary typing, Shift/Ctrl/Alt behavior, key repeat, popup selection, sound or haptics.

## Signing requirements

The release workflow uses the existing persistent repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Never print or paste secret values, and never generate a replacement signing key. The previous 0.0.8.8 release attempt failed during persistent signing-key import; verify the existing secret names and inspect that failure before creating the 0.0.8.9 tag.

## Tagging rule

Do not create or push `v0.0.8.9` until automated checks, the local FreeBSD build and the physical-device acceptance above pass for the exact candidate commit.
