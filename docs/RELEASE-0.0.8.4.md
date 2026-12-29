# SoulKeys 0.0.8.4 release candidate

**Version:** 0.0.8.4  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 8004  
**APK:** `soulkeys-0.0.8.4.apk`  
**Git branch:** `0.0.8.4`  
**Git tag:** `v0.0.8.4`  
**Distribution:** GitHub pre-release for direct APK sideloading

The user has confirmed that the existing 0.0.8.4 build runs correctly on their physical Android phone. The exact final candidate must still pass the local build and the learning/configuration checks below. A green source-only CI run does not replace an Android build or device test.

## Scope

0.0.8.4 completes the Readline and Emacs tutorial experience around a shared curriculum model. A lesson owns its chapter placement, resolved key sequence, explanation, prerequisite guidance, animated demo, practice/self-check scenario, binding state and related-mode comparison.

The release includes overview/chapter/lesson pages, real-IME practice with exact command and editor-state verification where observable, guided-only host-dependent exercises, persistent per-mode progress, per-lesson practice-state persistence, Emacs keybinding configuration actions, bidirectional Readline/Emacs comparisons, and visible Ctrl/Alt lock state. Vim remains explicitly non-executable. This is not full GNU Emacs, GNU Readline or Vim compatibility, and the 0.1.0 product target remains separate work.

## Version and candidate identity

- [ ] Candidate is the intended latest commit on branch `0.0.8.4`.
- [ ] `VERSION` is `0.0.8.4`.
- [ ] Android package is `com.soulz3r.soulkeys`.
- [ ] Android `versionName` is `0.0.8.4` and `versionCode` is `8004`.
- [ ] APK filename is `soulkeys-0.0.8.4.apk`.
- [ ] Git tag `v0.0.8.4` does not already exist.
- [ ] Working tree is clean and tested commit matches the latest successful source-validation run.

```zsh
git fetch --prune origin
git switch 0.0.8.4
git pull --ff-only origin 0.0.8.4
test "$(git branch --show-current)" = "0.0.8.4"
test "$(scripts/version.sh --name)" = "0.0.8.4"
test "$(scripts/version.sh --code)" = "8004"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.4.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.4"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.4)"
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

The local gate must pass source/structure checks, version checks, host-JVM command/curriculum/progress/practice tests, prepared-source integration, Android compilation, package identity, APK signature and 16 KB alignment.

The `Source and JVM validation` GitHub Actions workflow must pass for the exact candidate commit. It validates the pinned upstream checkout, source preparation, prepared-source integration and host-JVM regression suite. It intentionally does not build, sign or publish APKs.

```zsh
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
"$ANDROID_HOME/build-tools/36.0.0/aapt2" dump badging build/soulkeys-0.0.8.4.apk | grep "versionCode='8004' versionName='0.0.8.4'"
```

## Learning system and configuration acceptance

Complete these checks on the exact candidate APK.

### Shared Readline and Emacs curriculum

- [ ] Both guide landing pages open and show their learning progress.
- [ ] Both guides show ordered chapters and individual lessons with previous, next and chapter navigation.
- [ ] Lesson shortcuts match the effective binding shown for that profile.
- [ ] Multi-stroke shortcuts appear in the correct order, including Emacs prefix commands such as `M-g g`.
- [ ] Every lesson shows its explanation, when-to-use guidance, common mistake, host limitations, animated demo and the appropriate practice/self-check.
- [ ] Readline comparisons explain the Emacs equivalent or explicitly say no direct equivalent exists.
- [ ] Emacs comparisons explain the Readline equivalent or explicitly say no direct equivalent exists.
- [ ] C-w and C-u differences are explained correctly in both guide directions.
- [ ] Vim is clearly marked unavailable; no Vim placeholder looks executable.

### Practice and persistence

- [ ] A deterministic exercise passes only after the exact required SoulKeys command sequence and expected text/cursor/selection result.
- [ ] Typing or pasting the expected answer, using a wrong shortcut or manually dragging the cursor does not produce a pass.
- [ ] Passing practice marks the lesson complete and updates overview/chapter totals.
- [ ] Guided-only exercises can be marked reviewed but are never reported as automatically verified.
- [ ] Completion survives leaving Settings, closing the keyboard and reopening the guide.
- [ ] Readline and Emacs progress remain separate.
- [ ] Resetting one guide clears all completion records for that mode and leaves the other mode intact.
- [ ] Change practice text and cursor/selection, visit another lesson, return and confirm the unfinished exercise is restored.
- [ ] Navigate through enough Settings pages to evict a cached page, then confirm its practice state still restores.
- [ ] Typing in a practice field does not cause Settings flicker or rebuild on every keystroke.
- [ ] Reset exercise restores the sample and clears its saved practice state.

### Emacs keybinding integration

- [ ] Use a lesson's Configure action to assign a custom shortcut.
- [ ] Confirm the lesson shows the custom active shortcut and binding status.
- [ ] Attempt an invalid or conflicting shortcut and confirm it is rejected without corrupting the current mapping.
- [ ] Disable a built-in shortcut and confirm its lesson remains visible, is marked disabled/reassigned and cannot falsely pass automatic practice.
- [ ] Restore the preset mapping and confirm the built-in shortcut is active again.
- [ ] For custom-only commands, confirm the action removes the custom shortcut rather than claiming a nonexistent preset was restored.

### Modifier and Settings regression

- [ ] Tap Ctrl once, then tap quickly again to lock it. The key remains visibly active after the next command.
- [ ] Tap locked Ctrl again and confirm it unlocks.
- [ ] Repeat the lock/unlock test for Alt.
- [ ] Held chords, one-shot state, pointer cancellation and input-session cleanup remain correct.
- [ ] Settings page cache, fixed toolbar, search restoration and back/forward navigation still behave correctly.
- [ ] Keyboard layout selection remains independent from Readline/Emacs profile selection.
- [ ] Password and no-personalized-learning protections remain intact.
- [ ] The installed 0.0.8.3 build upgrades in place only when the candidate is signed with the same persistent release certificate.

## Android editor compatibility record

The current build has been confirmed running on the user's physical phone. Test the exact candidate in the primary editor and at least one other representative Android editor with different `InputConnection` behavior. Record unsupported host operations honestly.

| Field | Result |
| --- | --- |
| Candidate commit | |
| APK SHA-256 | |
| Device model | |
| Android version | |
| Primary editor and version | |
| Second editor and version | |
| Input source (touch/hardware) | |
| Lesson progress persistence | |
| Practice state persistence | |
| Custom/disabled binding behavior | |
| Ctrl/Alt lock indication | |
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

Never generate a replacement key, expose secret values or commit the keystore. Android must see the same signing certificate to update an existing installation in place.

Do not create or push `v0.0.8.4` until local acceptance, exact-commit CI, physical-device/editor checks and signing-secret checks are complete and the release is explicitly approved. The tag triggers the signed GitHub pre-release workflow automatically.

This is a GitHub pre-release for direct sideloading, not a Google Play release.
