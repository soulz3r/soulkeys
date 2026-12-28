# Releasing SoulKeys 0.0.8.8

SoulKeys 0.0.8.8 is a GitHub pre-release for direct APK sideloading, not a Google Play release. Pushing the annotated `v0.0.8.8` tag triggers `.github/workflows/release-0.0.8.8.yml`. The workflow validates the tagged source, builds with the existing persistent release keystore, verifies package identity/signature/alignment, creates `SHA256SUMS`, and publishes the APK plus checksum.

**Do not create or push the tag until the exact candidate passes local automated checks and physical-device acceptance in [docs/RELEASE-0.0.8.8.md](docs/RELEASE-0.0.8.8.md), and the signing secrets exist.** The user builds and tests the candidate on the FreeBSD PC and physical Android device. The tagged release workflow repeats automated validation on the exact tag; do not wait for a separate branch CI run.

## 1. Sync and identify the candidate

```zsh
cd ~/Projects/soulkeys
git fetch --prune origin
git switch 0.0.8.8
git pull --ff-only origin 0.0.8.8
test "$(git branch --show-current)" = "0.0.8.8"
test "$(scripts/version.sh --name)" = "0.0.8.8"
test "$(scripts/version.sh --code)" = "8008"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.8.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.8"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.8)"
```

Keep branch, `VERSION`, Android metadata, APK filename, changelog and tag aligned. Do not merge this branch into `main` as part of the release.

## 2. Prepare upstream and run local acceptance

```zsh
./setup.sh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
python3 scripts/test-prepare-structure.py
./scripts/test-local.sh
```

`test-local.sh` repeats the version/foundation checks, prepares the pinned upstream sources, builds the APK, runs prepared-layout checks and verifies package metadata, APK signature and 16 KB alignment. Fix every failure before continuing.

## 3. Install and verify on the physical Android device

```zsh
adb install -r build/soulkeys-0.0.8.8.apk
```

Complete every applicable item in the physical-device checklist in [docs/RELEASE-0.0.8.8.md](docs/RELEASE-0.0.8.8.md), including the borderless default, optional border modes, per-component tuning, right-panel geometry, globe actions, pinned previews, profile persistence and backup/restore. Confirm the seventh row on Terminal, Standard QWERTY and symbol pages and verify Space remains ordinary. Record the device, Android version, exact candidate commit and APK SHA-256.

Do not publish if the app fails to install over the currently tested release, if the signing certificate changes, or if any checklist item fails.

## 4. Verify the persistent signing setup

The release workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

The values are intentionally not readable through GitHub CLI. Confirm all three names exist. Use the existing persistent release keystore. Never generate a replacement or commit the keystore. Android requires the same signing certificate to update an installed release in place.

## 5. Publish the tested commit

Run these commands only after the local build and physical-device checklist pass on the exact current HEAD and the branch is clean.

```zsh
test "$(git branch --show-current)" = "0.0.8.8"
test "$(scripts/version.sh --tag)" = "v0.0.8.8"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.8)"
git tag -a v0.0.8.8 -m "SoulKeys 0.0.8.8"
git push origin v0.0.8.8
```

The tag push starts the signed release workflow. Inspect the workflow and published prerelease:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.8.yml --limit 5
gh release view v0.0.8.8 --repo soulz3r/soulkeys
```

Confirm the prerelease contains `soulkeys-0.0.8.8.apk` and `SHA256SUMS`. Do not force-move or recreate the tag if the workflow fails; fix the cause and use a new version only when explicitly planned.

## Distribution scope

This is a GitHub pre-release for direct APK sideloading. Google Play publication, store listing preparation and store-policy checks are separate work. Do not merge to `main` as part of this release.
