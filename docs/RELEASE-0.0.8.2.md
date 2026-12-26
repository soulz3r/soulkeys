# SoulKeys 0.0.8.2 release candidate

**Version:** 0.0.8.2  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 8002  
**Git tag:** `v0.0.8.2`  
**Distribution:** GitHub pre-release for direct sideloading

This document is the release gate and operator guide for the 0.0.8.2 tag. Pushing the `v0.0.8.2` Git tag starts the release workflow. It checks out the tagged source, builds and signs the APK with the existing release key, then creates the GitHub pre-release and uploads the APK plus checksum. Do not publish it until the signing secrets are configured and the final device checklist is complete.

## Scope and known limitations

0.0.8.2 consolidates the Readline and Emacs editing experience with Shift-matched Ctrl/Alt behavior, replayable key-by-key guides, the seventh-row mode-line default, the Akko Lavenders sound default, a live Appearance hub, dynamic version reporting and a working mode-line language control.

The profiles implement the documented SoulKeys command sets. This does not claim full desktop GNU Readline or GNU Emacs compatibility. Android editors expose different `InputConnection` capabilities, so search, buffer navigation, regions, undo and other operations can be unavailable in a particular host.

Standard QWERTY is included as an optional layout in 0.0.8.2 and remains independent of the selected editing profile. Vim editing is not implemented in this version; the Settings Vim page is intentionally marked as planned. The full 0.1.0 product target remains outside this milestone.

## 0.0.8.2-specific acceptance

- [ ] A fresh install selects Readline, the dedicated seventh-row mode line and Akko Lavenders.
- [ ] An existing install with an explicitly saved Standard or Emacs profile retains that choice.
- [ ] An existing install migrates the old compact mode-line default to the seventh row once; an explicit compact selection remains unchanged.
- [ ] An explicitly selected sound pack survives restart, profile capture/apply, and settings backup/restore. Akko Lavenders is only the fallback when no pack is saved.
- [ ] The master sound switch remains off unless the user enables it.
- [ ] Appearance opens as a hub with a live keyboard preview and working Colors, Geometry, Typography, and Hints subpages.
- [ ] Palette changes, presets, custom palette/color dialogs, sliders and resets keep the correct Appearance page open and refresh the preview without flashing or losing scroll position.
- [ ] The Home version badge, About, Diagnostics, copied report and settings export name use the installed package version.
- [ ] In seventh-row mode, tapping the globe cycles through selected input languages; with zero or one configured language it opens the language selector.
- [ ] In compact mode, the globe hit area is confined to the left edge of Space; the remaining Space area still inserts exactly one space.
- [ ] The active language abbreviation follows the selected locale and updates after switching or returning from the language selector.
- [ ] Every guide preview shows its actual ordered key sequence, modifier state, resulting editor state and live mode-line progress.
- [ ] Guide demos play once, reset to their start frame, and replay from the beginning when Play demo is tapped.
- [ ] The guide step counter advances for each key tap, including modifier and key taps within one shortcut.

## 0.0.8.2 input-controller acceptance

Run these checks on the exact 0.0.8.2 candidate APK after the shared-controller migration:

- [ ] Touch Ctrl tap-to-latch, double-tap lock, unlock, held chord, and one-shot consumption.
- [ ] Touch Alt tap-to-latch, double-tap lock, unlock, held chord, and one-shot consumption.
- [ ] Hold Ctrl and repeatedly tap A/C/V/X/Z; hold Ctrl+Alt and release in both orders.
- [ ] Hold Backspace, arrows and a letter; confirm repeat continues only while held and stops after release.
- [ ] Cancel a touch gesture while physical Ctrl is held; physical Ctrl must remain active.
- [ ] Cancel physical input while touch Ctrl is latched; the touch latch must remain active.
- [ ] Dismiss the keyboard while holding touch Ctrl/Alt and verify the next session starts clean.
- [ ] Finish editor input, switch fields and switch host apps while modifiers are active; verify no stale held or latched state.
- [ ] Mix touch and physical input in both directions and confirm commands resolve from the same modifier snapshot.
- [ ] Confirm Shift behavior remains unchanged.
- [ ] Confirm Readline and Emacs command behavior still works in at least two Android editor apps.

## Automated acceptance

Run the full local gate from the repository root:

```zsh
./scripts/test-local.sh
```

The script checks shell/Python syntax, runs host-JVM foundation and editor-operation tests, prepares upstream source, builds the Android APK, checks prepared-source integration, verifies package identity and versionCode, checks 16 KB APK alignment, and verifies the APK signature.

The release workflow repeats the source and foundation checks, imports the persistent release key, builds the signed APK, verifies its package identity and 16 KB native alignment, runs prepared-source checks, creates `SHA256SUMS`, and attaches both files to the GitHub pre-release.

A passing build does not replace the device/editor checks below.

## Device and editor acceptance

Complete these checks on the exact release-candidate commit, not on an earlier build.

- [ ] Readline: C-a/C-e, C-b/C-f and C-p/C-n move to the expected positions.
- [ ] Readline: C-w deletes to a whitespace boundary; test ordinary spaces, repeated spaces, tabs, punctuation and an empty boundary.
- [ ] Readline: C-u and C-k delete the intended part of the current line.
- [ ] Readline: M-Backspace and M-d delete the previous and next word; C-y restores killed text.
- [ ] Readline: C-x C-x runs as a two-key sequence; C-g cancels a pending prefix.
- [ ] Readline: search, undo and numeric arguments behave correctly where the host editor supports them.
- [ ] Emacs: C-w kills the active region; without a region it does not behave like Readline word rubout.
- [ ] Emacs: M-Backspace and M-d kill the previous and next word; C-y and M-y use the kill ring correctly.
- [ ] Emacs: C-Space, movement, C-x C-x and region copy/case commands preserve the intended anchor and cursor.
- [ ] Emacs: movement, deletion, transpose and case commands preserve supplementary Unicode characters and combining marks.
- [ ] Emacs: C-s/C-r search, Enter accepts, and C-g restores the original cursor when cancelling.
- [ ] Numeric arguments, quoted insertion, C-x/C-h/M-g prefixes, timeout and cancellation leave no stale modifier or pending state.
- [ ] On-screen Ctrl/Alt tap-to-latch, held chords, one-shot consumption, unlock and cancellation work consistently.
- [ ] Physical keyboard Ctrl/Alt/Meta, named keys, repeats and multi-key sequences work when a hardware keyboard is available.
- [ ] Settings guides show the per-command walkthroughs, including before/after previews and the C-x prefix explanation.
- [ ] Changing Settings options and navigating between sections does not reset the scroll position unexpectedly.
- [ ] Appearance subpage navigation, pinned state, quick presets, custom color dialogs and resets return to the expected page.
- [ ] Verify Readline and Emacs in more than one Android editor. Record which editor does not expose search, selection, undo or complete-buffer features.
- [ ] Confirm protected fields are not read and terminal-owned input remains terminal-owned.
- [ ] Verify all new 0.0.8.2-specific acceptance checks above on the release-candidate APK.
- [ ] Select Standard QWERTY independently from Readline, Standard, or Emacs editing behavior; changing the layout must not silently change the editing profile.
- [ ] Confirm the permanent number row displays 1 through 0 and Shift produces the conventional US symbols.
- [ ] Confirm the comma key shifts to < and the period key shifts to >.
- [ ] Confirm the normal bottom row has Symbol, comma, Space, period, and Return, with usable hit targets and no overlap.
- [ ] Confirm both Standard symbol pages and the Unicode character picker open and insert the selected character into the focused editor.
- [ ] Confirm the dedicated seventh-row mode line and compact Spacebar mode line both work with Standard QWERTY and its symbol pages.
- [ ] Confirm portrait and landscape keyboard sizing remain independent and the Standard QWERTY rows retain their prepared geometry.
- [ ] Confirm switching back to Terminal restores the Terminal layout without changing the selected editing profile.
- [ ] Confirm the Terminal backslash Shift output remains | and the forward-slash key retains only its ? alternate hint.

Record the Android version, device model, keyboard source and editor app for the checks that were actually completed. Do not describe an untested editor as supported.

## Persistent release signing key

The workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

**Keep the existing release key.** The published `v0.0.7` release successfully imported and used these same three secrets. Do not generate a replacement keystore or overwrite these secrets with a new key. Android will reject updates if the signing certificate changes. Keep the original keystore backed up offline; GitHub Secrets cannot be read back after upload.

Check that the existing secret names are still configured:

```zsh
gh secret list --repo soulz3r/soulkeys
```

The list displays secret names, not values. All three names must be present. The release workflow imports the stored keystore as `$ANDROID_HOME/keystores/soulkeys-release.jks` and builds the public APK with that same signing identity.

### Local build versus public release signature

`./scripts/test-local.sh` uses your PC's persistent local debug keystore by default. That is suitable for source/build testing and for updating an installation previously signed by that same PC debug keystore. The public GitHub release is signed with the existing release keystore from GitHub Secrets. Those signatures are different, so do not expect a debug-signed local APK to update an installation from a public GitHub release.

For normal local candidate testing, run:

```zsh
./scripts/test-local.sh
```

Only install that local APK with `adb install -r` when the phone's installed SoulKeys app was also signed with the same local debug keystore. To upgrade an installation from the previous public release, install the APK attached to the new GitHub release instead; it will use the same persistent public signing key as `v0.0.7`.

If you have the original release keystore backed up on this PC, you can also use it for a locally signed candidate. Do not create a new file at this path as a substitute for the original:

```zsh
export SOULKEYS_KEYSTORE="$HOME/.local/share/soulkeys/soulkeys-release.jks"
read -rs "SOULKEYS_KEYSTORE_PASSWORD?Keystore password: "
export SOULKEYS_KEYSTORE_PASSWORD
read -rs "SOULKEYS_KEY_PASSWORD?Key password: "
export SOULKEYS_KEY_PASSWORD
./scripts/test-local.sh
unset SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD
```

## Publish from the PC with GitHub CLI

First make sure the release candidate is the exact commit you reviewed and tested:

```zsh
cd ~/Projects/soulkeys
git switch 0.0.8.2
git fetch origin
git pull --ff-only origin 0.0.8.2
git status --short
./scripts/test-local.sh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Only after the acceptance checklist and signing-secret checks are complete, create and push the annotated tag. The tag push starts `.github/workflows/release-0.0.8.2.yml`; that workflow builds/signs the APK and creates the GitHub pre-release with the APK and checksum attached.

```zsh
test "$(scripts/version.sh --name)" = "0.0.8.2"
test "$(scripts/version.sh --code)" = "8002"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.2.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.2"
test -z "$(git ls-remote origin refs/tags/v0.0.8.2)"
git tag -a v0.0.8.2 -m "SoulKeys 0.0.8.2"
git push origin v0.0.8.2
```

Monitor the tag-triggered workflow and confirm that the GitHub pre-release contains the signed APK and checksum:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.2.yml --limit 10
RUN_ID="$(gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.2.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
test -n "$RUN_ID"
gh run watch "$RUN_ID" --repo soulz3r/soulkeys --exit-status
gh release view v0.0.8.2 --repo soulz3r/soulkeys
```

The workflow publishes a **pre-release**, not a Google Play release. If the workflow fails, inspect the failed job and fix the source or signing configuration before attempting another release. Do not force-move or recreate an existing tag to hide a failed run.

## Final release checklist

- [ ] Release candidate commit is on branch `0.0.8.2`.
- [ ] Local verification passes on the release candidate.
- [ ] Push CI is green for that exact commit.
- [ ] Physical-device and representative-editor checks are recorded.
- [ ] Persistent signing keystore and all three repository secrets are confirmed.
- [ ] No uncommitted release-blocking changes remain.
- [ ] User explicitly approves pushing the `v0.0.8.2` tag.
- [ ] Release-triggered workflow succeeds and uploads the APK plus `SHA256SUMS`.
