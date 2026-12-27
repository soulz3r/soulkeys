# SoulKeys 0.0.8.5 release candidate

**Version:** 0.0.8.5  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 8005  
**APK:** `soulkeys-0.0.8.5.apk`  
**Git branch:** `0.0.8.5`  
**Git tag:** `v0.0.8.5`  
**Distribution:** GitHub pre-release for direct APK sideloading

This release keeps the active SoulKeys application focused on Standard and Readline. Emacs and Vim implementations, tests and design notes remain preserved in the repository, but their modes are disabled and hidden from the active application. Old stored values and imported profiles normalize to Readline. This is not the 0.1.0 feature-complete release and is not a Google Play release.

## Scope

- Standard and Readline are the only selectable editing modes.
- Readline is the default editing mode.
- Standard QWERTY layout selection remains independent of editing behaviour.
- Emacs/Vim choices, guide entry points, search results, home shortcuts and mode-line identities are hidden.
- Legacy stored Emacs/Vim values fall back to Readline.
- Readline's active guide does not present deferred-engine comparisons.
- Deferred engine source and design documentation remain available under `docs/deferred/`.

## Version and candidate identity

- [ ] Candidate is the intended latest commit on branch `0.0.8.5`.
- [ ] `VERSION` is `0.0.8.5`.
- [ ] Android package is `com.soulz3r.soulkeys`.
- [ ] Android `versionName` is `0.0.8.5` and `versionCode` is `8005`.
- [ ] APK filename is `soulkeys-0.0.8.5.apk`.
- [ ] Git tag `v0.0.8.5` does not already exist.
- [ ] Working tree is clean and local test results match the exact candidate commit.

Run:

```zsh
git fetch --prune origin
git switch 0.0.8.5
git pull --ff-only origin 0.0.8.5
test "$(git branch --show-current)" = "0.0.8.5"
test "$(scripts/version.sh --name)" = "0.0.8.5"
test "$(scripts/version.sh --code)" = "8005"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.5.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.5"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.5)"
```

## Automated acceptance

Run the complete local gate on the exact candidate:

```zsh
./setup.sh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
python3 scripts/test-prepare-structure.py
./scripts/test-local.sh
```

The local gate must pass version checks, Python/source structure validation, host-JVM regressions, pinned-source preparation, prepared-source integration, Android compilation, package identity, APK signature and 16 KB alignment. The prepared-layout test must pass after the disposable prepared source tree has been created.

The `Source and JVM validation` GitHub Actions workflow must pass for the exact candidate commit. It validates source preparation, prepared-source integration and host-JVM regression tests; it does not build or publish an APK.

Verify APK identity locally:

```zsh
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
"$ANDROID_HOME/build-tools/36.0.0/aapt2" dump badging build/soulkeys-0.0.8.5.apk | grep "versionCode='8005' versionName='0.0.8.5'"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose build/soulkeys-0.0.8.5.apk
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -c -P 16 -v 4 build/soulkeys-0.0.8.5.apk
sha256sum build/soulkeys-0.0.8.5.apk
```

## Active application acceptance

Complete these checks on the exact candidate APK.

### Editing modes and legacy configuration

- [ ] Settings exposes Standard and Readline only.
- [ ] New installations default to Readline.
- [ ] Existing installations with a stored Emacs or Vim value start in Readline.
- [ ] Imported profiles containing legacy Emacs or Vim values normalize to Readline.
- [ ] Profile editing offers no Emacs or Vim selector.
- [ ] Settings search has no Emacs/Vim guide or Emacs keybinding result.
- [ ] Home shortcuts expose the Readline guide and no deferred editor guides.
- [ ] Old Emacs/Vim deep links route to the supported Readline guide.
- [ ] The mode line shows only Standard or Readline identity; no Emacs/Vim badge or logo is visible.

### Standard and Readline behavior

- [ ] Standard and Terminal keyboard layouts remain independently selectable.
- [ ] Switching keyboard layout does not change the editing mode.
- [ ] Readline is the default editing mode and its active guide opens from Settings.
- [ ] Readline shortcut practice uses the real SoulKeys IME command path.
- [ ] Readline guide completion and practice state survive leaving Settings and reopening it.
- [ ] Ctrl/Alt tap-to-latch, held chords, lock/unlock indication and cancellation behave correctly.
- [ ] Password/no-personalized-learning fields remain protected.
- [ ] Terminal-owned input remains terminal-owned.
- [ ] Test the primary editor and at least one second Android editor; record unsupported host operations rather than treating them as successful.

### Android editor compatibility record

| Field | Result |
| --- | --- |
| Candidate commit | |
| APK SHA-256 | |
| Device model | |
| Android version | |
| Primary editor and version | |
| Second editor and version | |
| Input source (touch/hardware) | |
| Legacy profile fallback | |
| Standard/Terminal layout switching | |
| Readline command behavior | |
| Ctrl/Alt lock indication | |
| Password/terminal protections | |
| Unsupported host operations | |
| Issues and reproduction steps | |
| Tester and date | |

## Signing and publication gate

The release workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Check that all three secret names exist:

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Never generate a replacement key, expose secret values or commit the keystore. Android must see the same persistent signing certificate to update an installed release in place.

Do not create or push `v0.0.8.5` until local acceptance, exact-commit CI, physical-device/editor checks and signing-secret checks are complete. The annotated tag triggers the signed GitHub pre-release workflow in `.github/workflows/release-0.0.8.5.yml`.

The published pre-release must contain `soulkeys-0.0.8.5.apk` and `SHA256SUMS`. If the workflow fails, fix the cause; do not force-move or recreate the tag.
