# SoulKeys 0.0.8.3 release candidate

**Version:** 0.0.8.3  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 8003  
**APK:** `soulkeys-0.0.8.3.apk`  
**Git tag:** `v0.0.8.3`  
**Distribution:** GitHub pre-release for direct APK sideloading

This checklist is the acceptance gate for the completed Emacs editing profile. The release is not accepted until the exact candidate commit passes automated checks and the physical-device/editor checks below are recorded. A successful APK build does not substitute for testing actual Android `InputConnection` behavior.

## Scope and compatibility

0.0.8.3 completes the documented SoulKeys Emacs command profile. It defines explicit command outcomes, capability-aware editor operations, safe text boundaries, deterministic cursor/selection/mark behavior, bounded numeric arguments, a 16-entry kill ring, incremental search, and Unicode-aware editing operations.

This is the SoulKeys command contract in [docs/EMACS.md](EMACS.md), not full GNU Emacs compatibility. It does not include Elisp, desktop buffers/windows/files, macros, registers, or arbitrary major/minor modes. Android editors expose different capabilities. Operations that need complete text, selection, or host undo/redo may correctly return unsupported in a particular editor.

The 0.1.0 product target and later Vim engine remain separate work. Do not describe Vim editing as implemented in this release.

## Version and candidate identity

- [ ] Candidate is the exact intended commit on branch `0.0.8.3`.
- [ ] `VERSION` is `0.0.8.3`.
- [ ] Android package is `com.soulz3r.soulkeys`.
- [ ] Android `versionName` is `0.0.8.3` and `versionCode` is `8003`.
- [ ] APK filename is `soulkeys-0.0.8.3.apk`.
- [ ] Git tag `v0.0.8.3` does not already exist.
- [ ] Working tree is clean and the tested commit matches the latest green push CI commit.

## Automated acceptance

Run from the repository root on the candidate branch:

```zsh
git fetch --prune origin
git switch 0.0.8.3
git pull --ff-only origin 0.0.8.3
test "$(git branch --show-current)" = "0.0.8.3"
test "$(scripts/version.sh --name)" = "0.0.8.3"
test "$(scripts/version.sh --code)" = "8003"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.3.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.3"
bash scripts/test-version.sh
bash scripts/test-foundation.sh
./scripts/test-local.sh
```

The local gate must pass shell/Python syntax checks, version checks, host-JVM foundation and Emacs executor tests, prepared-source integration, APK build, package identity, APK signature, and 16 KB alignment.

After the build, inspect the embedded package metadata:

```zsh
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android}"
"$ANDROID_HOME/build-tools/36.0.0/aapt2" dump badging build/soulkeys-0.0.8.3.apk | grep "versionCode='8003' versionName='0.0.8.3'"
```

The Android APK and source-bootstrap workflows must both pass on the exact candidate commit. The Android workflow must reach and pass Build APK, package identity, signature and alignment verification.

## Emacs device and editor acceptance

Complete every applicable check on the exact 0.0.8.3 APK. Test in at least two Android editor apps with different `InputConnection` behavior. Record unsupported capabilities instead of treating them as failures when the host genuinely does not expose them.

### Cursor and document movement

- [ ] C-a and C-e move to the beginning and end of the logical line.
- [ ] C-b and C-f move by one Unicode code point and stop safely at document boundaries.
- [ ] C-p and C-n move vertically and retain the preferred horizontal column where the host supports it.
- [ ] C-v and M-v request page-down and page-up movement.
- [ ] M-b and M-f move across words with the documented Unicode word-boundary rules.
- [ ] M-a and M-e move to the documented sentence boundaries.
- [ ] M-{ and M-} move across blank-line-separated paragraphs.
- [ ] M-< and M-> move to the beginning and end of the complete exposed buffer when complete-buffer access is supported.
- [ ] M-g g and M-g M-g accept a line number; C-g cancels the prompt without leaving stale state.

### Point, mark, regions and selection

- [ ] C-Space sets mark without moving point or changing text.
- [ ] C-x C-x exchanges point and mark and preserves the intended region.
- [ ] M-@ marks the word at/after point according to the contract.
- [ ] M-h marks the complete paragraph when full-buffer access is available.
- [ ] C-x h selects the complete host-exposed buffer only when the host supplies a complete buffer.
- [ ] C-w kills the native selection or mark/point region, and is a no-op when there is no region.
- [ ] M-w copies a region without deleting it.
- [ ] Failed or unsupported region operations do not silently report success or discard a saved mark.

### Deletion, kill ring and yank

- [ ] C-d and C-Backspace delete the code point at/behind point.
- [ ] C-k kills to logical line end; at line end it kills the line terminator.
- [ ] M-d and M-Backspace kill the next/previous word with the documented separator behavior.
- [ ] C-y inserts the newest kill-ring entry at point.
- [ ] M-y immediately rotates the previous yank to the next distinct older ring entry.
- [ ] M-y after unrelated input is a no-op and does not replace unrelated text.
- [ ] Repeated kills, duplicate entries, ring capacity and rotation order behave as documented.

### Search and cancellation

- [ ] C-s starts incremental forward search and C-r starts incremental backward search.
- [ ] Printable input extends the query and repeated C-s/C-r advances to the next/previous match.
- [ ] Search Backspace removes one Unicode code point and recomputes from the original search origin.
- [ ] Enter accepts a match and leaves point at its end.
- [ ] Enter with no match restores the original search position.
- [ ] C-g cancels search and restores the original cursor/selection.
- [ ] A no-match query does not move the cursor or leave stale search state.
- [ ] Search is reported unsupported when the editor cannot provide a complete safe buffer.

### Numeric arguments, insertion and transformation

- [ ] C-u starts a numeric argument at 4 and repeated C-u multiplies it by 4.
- [ ] M-0 through M-9 accumulate digits; M-- toggles the sign.
- [ ] Positive, negative and zero arguments follow the documented direction/no-op behavior and remain bounded.
- [ ] C-o inserts a newline while leaving point before it.
- [ ] C-j inserts a newline and leaves point after it.
- [ ] C-Enter, C-Tab and C-q perform newline, literal tab and quoted insertion as documented.
- [ ] Quoted insertion inserts exactly the next printable code point literally; C-g cancels it.
- [ ] M-\\ deletes horizontal spaces only; M-^ joins lines without deleting content.
- [ ] C-x C-u and C-x C-l transform the active region when a region exists.
- [ ] M-u, M-l and M-c transform the next/previous word with the expected cursor position.
- [ ] C-t, M-t and C-x C-t transpose characters, words and lines with the documented cursor placement.
- [ ] C-x C-o collapses blank lines around point as documented.

### Undo, redo, command reporting and prefix states

- [ ] C-/ / C-_ / C-? and C-x u request host undo only when the host explicitly advertises support.
- [ ] A custom redo binding requests redo only when the host explicitly advertises support.
- [ ] Missing undo/redo capability is reported unsupported; rejected host operations are reported failed.
- [ ] C-h b shows effective bindings, including custom overrides and disabled entries.
- [ ] C-x prefix sequences require separate chords and execute the documented command.
- [ ] C-g cancels pending prefixes, arguments, quoted insertion, line prompts and search.
- [ ] Prefix timeout, keyboard dismissal, editor switching and input-session reset leave no stale pending state.

### Unicode, privacy and terminal boundaries

- [ ] Supplementary characters are never split during movement, deletion, search Backspace or transformation.
- [ ] Combining marks and Unicode case expansion preserve valid text and cursor offsets.
- [ ] Password, visible-password, web-password and numeric-password fields are never inspected through text APIs.
- [ ] `IME_FLAG_NO_PERSONALIZED_LEARNING` fields are never read through surrounding-text or extracted-text APIs.
- [ ] Terminal-owned fields forward supported control sequences and are never inspected or rewritten by the Emacs text executor.
- [ ] Partial extracted text is never treated as a complete document.
- [ ] Unsupported host capabilities are reported honestly and do not corrupt text or selection.

## Regression checks

- [ ] On-screen Shift, Ctrl and Alt still support tap, latch, held chords, one-shot consumption, lock and unlock.
- [ ] Cancelling touch input does not clear a physically held modifier, and cancelling physical input does not clear a touch latch.
- [ ] Key repeat stops on release; dismissing the keyboard and starting a new editor session leaves no stale held state.
- [ ] Readline C-w retains its whitespace-delimited word-rubout behavior and remains distinct from Emacs C-w region killing.
- [ ] Standard QWERTY and Terminal keyboard layout selection remain independent of the selected editing profile.
- [ ] Appearance, mode line, language control, sound settings and guides remain usable after the engine changes.

## Device record

Complete this table for each tested host editor. Do not mark an editor supported unless it was actually tested.

| Field | Result |
| --- | --- |
| Candidate commit | |
| APK SHA-256 | |
| Device model | |
| Android version | |
| SoulKeys installed version | |
| Input source (touch/hardware) | |
| Editor app and version | |
| Complete-buffer access | |
| Native selection/region behavior | |
| Search capability | |
| Undo/redo capability | |
| Unsupported operations observed | |
| Issues found and reproduction steps | |
| Tester and date | |

## Signing and publication gate

The signed GitHub pre-release uses the existing persistent release keystore. The version-specific release workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Check that all three secret names exist with `gh secret list --repo soulz3r/soulkeys`. Never generate a replacement key or overwrite the existing signing identity.

Do not create or push `v0.0.8.3` until all applicable checks above are complete, the device records are filled in, local acceptance passes, push CI is green for the exact commit, and the release is explicitly approved. The procedure is documented in [RELEASING.md](../RELEASING.md).

This is a GitHub pre-release for direct sideloading, not a Google Play release.
