# SoulKeys 0.0.8.7 release acceptance

## Candidate identity

- Public version: 0.0.8.7
- Android versionCode: 8007
- APK: soulkeys-0.0.8.7.apk
- Tag: v0.0.8.7
- Distribution: GitHub pre-release with APK and SHA256SUMS
- Base: published v0.0.8.6

## Automated acceptance

- [ ] Version name, versionCode, tag and APK name agree.
- [ ] Shell/Python source checks pass.
- [ ] Host-JVM foundation tests pass, including config parsing, visibility, reorder, density, overflow priorities and immutable display snapshots.
- [ ] Pinned upstream source preparation succeeds.
- [ ] Prepared-source integration confirms saved configuration reaches the component-driven renderer, all layouts use the dedicated seventh row, globe tap/hold stays pinned and Spacebar has no mode-line path.
- [ ] Android APK builds locally and passes package/signature/alignment checks.
- [ ] GitHub Source/JVM CI passes on the exact candidate commit.

## Physical-device acceptance

- [ ] Terminal layout shows the dedicated seventh row and leaves Spacebar untouched.
- [ ] Standard QWERTY and every symbol/shifted-symbol page use the same dedicated row.
- [ ] Every enabled component updates without stale values; hidden components remain absent.
- [ ] Component visibility, order, left/center/right alignment and density controls update the mode line; narrow rows omit the lowest-priority visible components without overlap.
- [ ] Language code and globe remain visible at the far right.
- [ ] Tapping the globe cycles enabled input languages, or opens the language selector when only one is configured.
- [ ] Holding the globe opens Android's system keyboard picker.
- [ ] Tapping other parts of the mode line never inserts text or changes editing mode.
- [ ] Space always inserts an ordinary space.
- [ ] Password/no-personalized-learning fields reveal no text or cursor information.
- [ ] Terminal-owned input reveals no terminal buffer content.
- [ ] Mode-line settings persist across app restarts, named-profile create/duplicate/overwrite/switch/delete and settings backup export/restore.
- [ ] TalkBack announces the mode-line action and its tap/hold behavior clearly.

Record device, Android version, editor versions, candidate commit, APK SHA-256 and host limitations before release.

## Signing requirements

The release workflow requires the existing persistent repository secrets:

- SOULKEYS_RELEASE_KEYSTORE_BASE64
- SOULKEYS_KEYSTORE_PASSWORD
- SOULKEYS_KEY_PASSWORD

Never generate a replacement signing key for this milestone.
