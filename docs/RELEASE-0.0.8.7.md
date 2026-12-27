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
- [ ] Host-JVM foundation tests pass, including mode-line component tests.
- [ ] Pinned upstream source preparation succeeds.
- [ ] Prepared-source integration confirms the component snapshot, dedicated seventh row, globe interaction and absence of a Spacebar mode-line path.
- [ ] Android APK builds locally and passes package/signature/alignment checks.
- [ ] GitHub Source/JVM CI passes on the exact candidate commit.

## Physical-device acceptance

- [ ] Terminal layout shows the dedicated seventh row and leaves Spacebar untouched.
- [ ] Standard QWERTY and every symbol/shifted-symbol page use the same dedicated row.
- [ ] Brand, mode, status, context, suggestions and cursor position update without stale values.
- [ ] Narrow keyboard widths truncate or omit lower-priority text without overlap or clipping.
- [ ] Language code and globe remain visible at the far right.
- [ ] Tapping the globe cycles enabled input languages, or opens the language selector when only one is configured.
- [ ] Holding the globe opens Android's system keyboard picker.
- [ ] Tapping other parts of the mode line never inserts text or changes editing mode.
- [ ] Space always inserts an ordinary space.
- [ ] Password/no-personalized-learning fields reveal no text or cursor information.
- [ ] Terminal-owned input reveals no terminal buffer content.
- [ ] TalkBack announces the mode-line action and its tap/hold behavior clearly.

Record device, Android version, editor versions, candidate commit, APK SHA-256 and host limitations before release.

## Signing requirements

The release workflow requires the existing persistent repository secrets:

- SOULKEYS_RELEASE_KEYSTORE_BASE64
- SOULKEYS_KEYSTORE_PASSWORD
- SOULKEYS_KEY_PASSWORD

Never generate a replacement signing key for this milestone.
