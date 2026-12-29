# SoulKeys 0.0.8.6 release candidate

**Version:** 0.0.8.6  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 8006  
**APK:** `soulkeys-0.0.8.6.apk`  
**Git branch:** `0.0.8.6`  
**Git tag:** `v0.0.8.6`  
**Distribution:** GitHub pre-release for direct APK sideloading

This release hardens the existing Standard and Readline application. Emacs and Vim remain disabled and hidden. No new editing mode or feature subsystem is part of this milestone.

## Candidate identity

- [ ] Candidate is the intended latest commit on branch `0.0.8.6`.
- [ ] `VERSION` is `0.0.8.6`.
- [ ] Android package is `com.soulz3r.soulkeys`.
- [ ] Android `versionName` is `0.0.8.6` and `versionCode` is `8006`.
- [ ] APK filename is `soulkeys-0.0.8.6.apk`.
- [ ] Tag `v0.0.8.6` does not already exist.
- [ ] Working tree is clean and local results match the exact candidate commit.

```zsh
git fetch --prune origin
git switch 0.0.8.6
git pull --ff-only origin 0.0.8.6
test "$(git branch --show-current)" = "0.0.8.6"
test "$(scripts/version.sh --name)" = "0.0.8.6"
test "$(scripts/version.sh --code)" = "8006"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.6.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.6"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.6)"
```

## Automated acceptance

```zsh
./setup.sh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
python3 scripts/test-prepare-structure.py
./scripts/test-local.sh
```

The local gate checks source structure, host-JVM regressions, prepared-source integration, Android compilation, package identity, APK signature and 16 KB alignment. The `Source and JVM validation` workflow must pass on the exact candidate SHA; it does not build or publish an APK.

Verify the built APK:

```zsh
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
"$ANDROID_HOME/build-tools/36.0.0/aapt2" dump badging build/soulkeys-0.0.8.6.apk | grep "versionCode='8006' versionName='0.0.8.6'"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --verbose build/soulkeys-0.0.8.6.apk
"$ANDROID_HOME/build-tools/36.0.0/zipalign" -c -P 16 -v 4 build/soulkeys-0.0.8.6.apk
sha256sum build/soulkeys-0.0.8.6.apk
```

## Physical-device acceptance

### Install and configuration

- [ ] Update from published 0.0.8.5 without losing supported appearance, layout or Readline-guide preferences.
- [ ] A clean installation defaults to Readline.
- [ ] Standard and Readline remain the only selectable editing modes.
- [ ] Standard QWERTY and Terminal layouts can be changed independently of editing mode.
- [ ] Legacy Emacs/Vim values and imported legacy profiles normalize to Readline.

### On-screen modifiers and key lifecycle

- [ ] Single Ctrl/Alt tap modifies the next key.
- [ ] Slow second tap cancels a one-shot modifier.
- [ ] Quick double-tap locks a modifier; another tap unlocks it.
- [ ] Held Ctrl/Alt chords work.
- [ ] Key-up, repeat and cancellation leave no stuck modifier.
- [ ] Switching fields, hiding the keyboard or ending an input session clears transient state.

### Physical keyboard

- [ ] Ctrl, Alt, Shift and Meta normalize correctly.
- [ ] Named navigation/editing keys work.
- [ ] Key repeat and multi-key/prefix sequences work.
- [ ] Cancelling touch input cannot clear a physically held modifier, and vice versa.
- [ ] Detaching/reconnecting or changing focus leaves no stale held-key state.

### Layouts and Standard typing

- [ ] Terminal typing and punctuation work.
- [ ] Standard QWERTY number row and symbol pages work.
- [ ] Shifted number-row and punctuation outputs are correct.
- [ ] Backspace, Space, Enter, touch targets and row height are usable.
- [ ] Layout switching does not change Standard/Readline mode.
- [ ] Portrait and landscape sizing remain usable.

### Readline command behavior

Use `docs/READLINE.md` as the authoritative binding inventory:

- [ ] Character/line movement: C-a, C-e, C-b, C-f, C-p, C-n.
- [ ] Word movement/deletion: M-b, M-f, M-d, M-Backspace, C-w.
- [ ] Character/line deletion: C-d, C-h, C-k, C-u.
- [ ] Kill/yank/region: C-y, M-y, M-w, C-Space, C-x C-x.
- [ ] Text transformations and transpose.
- [ ] Forward/reverse search and cancellation.
- [ ] Positive and negative numeric arguments.
- [ ] Undo where the host exposes the capability.
- [ ] Primary editor and at least one independent second Android editor tested.
- [ ] Unsupported host operations recorded, not marked as successful.

### Privacy, terminal ownership and lifecycle

- [ ] Password fields do not expose surrounding/extracted text to editing commands or status display.
- [ ] `IME_FLAG_NO_PERSONALIZED_LEARNING` fields remain protected.
- [ ] Terminal-owned `TYPE_NULL` input passes through without inspecting the terminal buffer.
- [ ] External cursor/selection movement does not leave stale Readline state.
- [ ] Switching editors, focus, orientation, and keyboard hide/show leave no stale prefixes, arguments, modifiers or pressed keys.

### Compatibility record

| Field | Result |
| --- | --- |
| Candidate commit | |
| APK SHA-256 | |
| Device model | |
| Android version | |
| Primary editor and version | |
| Second editor and version | |
| Touch input result | |
| Physical keyboard result | |
| Terminal layout result | |
| Standard QWERTY result | |
| Readline command coverage | |
| Restricted-field privacy | |
| Terminal ownership | |
| Unsupported host operations | |
| Issues and reproduction steps | |
| Tester and date | |

## Signing and publication gate

Required repository secret names:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Never generate a replacement key, expose secret values or commit the keystore. Use the existing persistent release key so Android can update installed builds in place.

Do not create or push `v0.0.8.6` until local acceptance, exact-commit CI, physical-device/editor acceptance and signing-secret checks are complete. The annotated tag triggers `.github/workflows/release-0.0.8.6.yml`, which must publish `soulkeys-0.0.8.6.apk` and `SHA256SUMS`.
