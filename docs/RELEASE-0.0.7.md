# SoulKeys 0.0.7 release candidate

**Version:** 0.0.7  
**Android package:** `com.soulz3r.soulkeys`  
**Version code:** 7  
**Git tag:** `v0.0.7`  
**Distribution:** GitHub pre-release for direct sideloading

This document is the release gate and operator guide for the 0.0.7 tag. Publishing the GitHub pre-release for the tag starts the release workflow. The workflow listens for the `release: published` event so that creating the release with `gh release create` starts the build. Do not publish it until the signing secrets are configured and the final device checklist is complete.

## Scope and known limitations

0.0.7 hardens the separate SoulKeys Readline and Emacs editing profiles, their shared normalized command dispatcher, prefix handling, modifier state, settings references and editor integration.

The profiles implement the documented SoulKeys command sets. This does not claim full desktop GNU Readline or GNU Emacs compatibility. Android editors expose different `InputConnection` capabilities, so search, buffer navigation, regions, undo and other operations can be unavailable in a particular host.

Vim is not implemented in 0.0.7. Standard QWERTY and the full 0.1.0 product target are also outside this milestone. The Settings Vim page is intentionally marked as planned.

## Automated acceptance

Run the full local gate from the repository root:

```zsh
./scripts/test-local.sh
```

The script checks shell/Python syntax, runs host-JVM foundation and editor-operation tests, prepares upstream source, builds the Android APK, checks prepared-source integration and verifies the APK signature.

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
- [ ] Verify Readline and Emacs in more than one Android editor. Record which editor does not expose search, selection, undo or complete-buffer features.
- [ ] Confirm protected fields are not read and terminal-owned input remains terminal-owned.

Record the Android version, device model, keyboard source and editor app for the checks that were actually completed. Do not describe an untested editor as supported.

## Persistent release signing key

The workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Use the same persistent keystore that signed any earlier SoulKeys build intended to be upgradeable. Do not generate a replacement key for an app that has already been distributed; Android will reject updates signed with a different certificate. Keep a secure offline backup of the keystore.

For a first distribution, create a persistent keystore locally with the required `soulkeys` alias. The following zsh commands create it only when the file does not already exist:

```zsh
KEYSTORE="$HOME/.local/share/soulkeys/soulkeys-release.jks"
mkdir -p "$(dirname "$KEYSTORE")"
if [[ ! -f "$KEYSTORE" ]]; then
  keytool -genkeypair -v -keystore "$KEYSTORE" -alias soulkeys -keyalg RSA -keysize 4096 -validity 10000
fi
base64 "$KEYSTORE" | tr -d '\n' | gh secret set SOULKEYS_RELEASE_KEYSTORE_BASE64 --repo soulz3r/soulkeys
read -rs "KEYSTORE_PASSWORD?Keystore password: "
printf '%s' "$KEYSTORE_PASSWORD" | gh secret set SOULKEYS_KEYSTORE_PASSWORD --repo soulz3r/soulkeys
unset KEYSTORE_PASSWORD
read -rs "KEY_PASSWORD?Key password: "
printf '%s' "$KEY_PASSWORD" | gh secret set SOULKEYS_KEY_PASSWORD --repo soulz3r/soulkeys
unset KEY_PASSWORD
gh secret list --repo soulz3r/soulkeys
```

The list command displays secret names, not their values. Verify that all three names are present before creating the tag.

### Keep the installed app upgradeable

The normal local build uses a separate debug keystore at `$ANDROID_HOME/keystores/soulkeys-debug.jks` when no signing environment variables are supplied. The release workflow uses the persistent release keystore imported from the three secrets. Android will reject an in-place update when the installed APK and new APK have different signing certificates.

Choose one signing identity for the phone that will receive the release:

- To preserve the existing local installation and its app data, configure the GitHub release secrets from the exact keystore that signed that installation. The default local debug keystore is not recommended for broader distribution, but it is the only way to keep that existing signature without uninstalling.
- To use a new dedicated release key, export any SoulKeys settings you need to keep, uninstall the debug-signed app once, and install the release-signed package. Afterward, keep using the same release keystore for all updates.

For local candidate testing with the persistent release key, run the build with the same keystore and passwords that were stored as GitHub secrets:

```zsh
export SOULKEYS_KEYSTORE="$HOME/.local/share/soulkeys/soulkeys-release.jks"
read -rs "SOULKEYS_KEYSTORE_PASSWORD?Keystore password: "
export SOULKEYS_KEYSTORE_PASSWORD
read -rs "SOULKEYS_KEY_PASSWORD?Key password: "
export SOULKEYS_KEY_PASSWORD
./scripts/test-local.sh
adb install -r build/soulkeys-0.0.7.apk
unset SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD
```

## Publish from the PC with GitHub CLI

First make sure the release candidate is the exact commit you reviewed and tested:

```zsh
cd ~/Projects/soulkeys
git switch 0.0.7
git fetch origin
git pull --ff-only origin 0.0.7
git status --short
./scripts/test-local.sh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Only after the acceptance checklist and signing-secret checks are complete, create the GitHub pre-release. This creates the `v0.0.7` tag and publishes the release; the resulting `release: published` event triggers `.github/workflows/release-0.0.7.yml`:

```zsh
gh release create v0.0.7 --repo soulz3r/soulkeys --target 0.0.7 --title "SoulKeys 0.0.7" --notes "SoulKeys 0.0.7 GitHub pre-release. See the repository changelog for scope and limitations." --prerelease
```

Then monitor the release-triggered workflow and confirm the release contains the signed APK and checksum:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.7.yml --limit 10
RUN_ID="$(gh run list --repo soulz3r/soulkeys --workflow release-0.0.7.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
test -n "$RUN_ID"
gh run watch "$RUN_ID" --repo soulz3r/soulkeys --exit-status
gh release view v0.0.7 --repo soulz3r/soulkeys
```

The workflow publishes a **pre-release**, not a Google Play release. If the workflow fails, inspect the failed job and fix the source or signing configuration before attempting another release. Do not force-move or recreate an existing tag to hide a failed run.

## Final release checklist

- [ ] Release candidate commit is on branch `0.0.7`.
- [ ] Local verification passes on the release candidate.
- [ ] Push CI is green for that exact commit.
- [ ] Physical-device and representative-editor checks are recorded.
- [ ] Persistent signing keystore and all three repository secrets are confirmed.
- [ ] No uncommitted release-blocking changes remain.
- [ ] User explicitly approves creating `v0.0.7`.
- [ ] Tag-triggered release workflow succeeds and uploads the APK plus `SHA256SUMS`.
