# SoulKeys 0.0.8.8 release acceptance

## Candidate identity

- Branch: `0.0.8.8`
- Version: `0.0.8.8`
- Android versionCode: `8008`
- APK: `soulkeys-0.0.8.8.apk`
- Tag: `v0.0.8.8`
- Distribution: GitHub pre-release with signed APK and SHA256SUMS
- Previous published pre-release: `v0.0.8.6`

## Automated acceptance

- [ ] Working tree is clean and the active branch is `0.0.8.8`.
- [ ] Version name, Android versionCode, APK name and tag agree.
- [ ] Shell/Python syntax, source-structure and prepared-source checks pass.
- [ ] Host-JVM foundation suite passes, including mode-line section layout and right-panel spacing/inset tests.
- [ ] Pinned upstream source preparation succeeds.
- [ ] Android APK builds locally and passes package identity, signature and 16 KB alignment checks.
- [ ] The release workflow has access to the existing signing secrets and builds the exact tagged commit.

## Physical-device acceptance

Test on the Realme C71 running Android 16 and record the exact candidate commit and APK SHA-256.

### Mode-line layout and defaults

- [ ] Dedicated seventh row appears on Terminal and Standard QWERTY layouts.
- [ ] Symbol and shifted-symbol pages retain the same mode-line row.
- [ ] Space remains an ordinary space key.
- [ ] Default Neovim-style mode-line is minimal and uses a subtle muted whole-row border without changing the keyboard surface.
- [ ] Empty Left, Center and Right regions collapse without reserving width.
- [ ] Left stays anchored left, Center alignment options work and Right stays anchored right.
- [ ] Narrow layouts never produce overlapping component hit areas.
- [ ] The globe remains pinned to the far right.

### Mode-line appearance and customization

- [ ] Whole-row border, per-component border and Off modes render correctly.
- [ ] Newly applied presets start with the same muted whole-row border defaults.
- [ ] Border width, opacity, inset, color and independent radius update both the live preview and actual keyboard.
- [ ] Each component's label, text size, horizontal inset, text color and weight update the actual row.
- [ ] Right-panel gap and edge inset update the actual keyboard layout.
- [ ] Cursor formats render correctly.
- [ ] Globe + code, globe-only and code-only modes render correctly; globe-only is centered.
- [ ] Globe size and optional right-panel divider work.
- [ ] Tap and hold on the globe preserve their language/settings and Android picker actions.

### Settings and persistence

- [ ] Mode-line settings subpages navigate correctly and Back returns to the overview.
- [ ] The pinned live preview remains visible while controls scroll and survives page navigation.
- [ ] Settings labels do not clip in portrait/landscape or at supported Android font scales.
- [ ] Mode-line settings survive app restart.
- [ ] Named profile create, duplicate, overwrite, switch and delete preserve mode-line layout and visual settings.
- [ ] Settings backup export/restore preserves border, component, right-panel and action settings.
- [ ] Protected fields do not reveal text or cursor information.
- [ ] Terminal-owned input does not reveal terminal buffer content.

## Signing requirements

The release workflow requires the existing persistent repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Never generate a replacement signing key. Do not create or push the tag until local automated checks and physical-device acceptance pass.
