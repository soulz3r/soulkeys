# Releasing SoulKeys 0.0.8.1

SoulKeys 0.0.8.1 is a GitHub pre-release for direct APK sideloading. It is not a Google Play release.

Pushing the annotated `v0.0.8.1` tag will trigger `.github/workflows/release-0.0.8.1.yml`. That workflow rebuilds the tagged source with the existing persistent release keystore, verifies package identity, APK signature and alignment, creates `SHA256SUMS`, and publishes the APK plus checksum.

**Do not create or push the tag yet.** The release is ready to tag only after local acceptance, push CI for the exact candidate commit, signing-secret checks and the physical-device/editor checklist in [docs/RELEASE-0.0.8.1.md](docs/RELEASE-0.0.8.1.md) are complete and the release is explicitly approved.

## 1. Sync and identify the exact candidate

Run from the project checkout:

```zsh
cd ~/Projects/soulkeys
git fetch --prune origin
git switch 0.0.8.1
git pull --ff-only origin 0.0.8.1
test "$(git branch --show-current)" = "0.0.8.1"
test "$(scripts/version.sh --name)" = "0.0.8.1"
test "$(scripts/version.sh --code)" = "8001"
test "$(scripts/version.sh --apk)" = "soulkeys-0.0.8.1.apk"
test "$(scripts/version.sh --tag)" = "v0.0.8.1"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.1)"
```

The `0.0.8.1` branch is the active release candidate and the app version is also `0.0.8.1`. Keep the branch, VERSION file, Android metadata and APK name aligned.

## 2. Run local acceptance

```zsh
./setup.sh
bash scripts/test-version.sh
./scripts/test-local.sh
```

The local gate checks shell and Python syntax, host-JVM editing tests, prepared-source integration, an Android build, package/version metadata, APK signature and 16 KB alignment.

Install the resulting APK only when its signing certificate matches the app already installed on the phone. The default local build uses the PC's local debug keystore; the public release uses the persistent release keystore from GitHub Secrets. Do not uninstall the existing app as a shortcut around a signature mismatch. For an in-place release-upgrade test, use the exact persistent release keystore described in the release guide.

## 3. Verify push CI for the exact commit

The `android-apk.yml` and `source-bootstrap.yml` workflows both run on pushes to `0.0.8.1`. Confirm the latest candidate SHA has successful runs:

```zsh
gh run list --repo soulz3r/soulkeys --branch 0.0.8.1 --limit 10
```

Open each run for the candidate SHA and confirm it completed successfully. The Android workflow builds the APK, runs the prepared-source audit, and verifies the artifact's package metadata, signature and alignment. The bootstrap workflow verifies the pinned upstream checkout and required source files.

A green CI result does not prove that Android touch behavior or every host editor works. Complete the physical-device/editor checklist in [docs/RELEASE-0.0.8.1.md](docs/RELEASE-0.0.8.1.md), and record only the device, Android version, input source and editors actually tested.

## 4. Verify persistent signing secrets

The release workflow requires these existing repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Check that the names exist:

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

The values are intentionally not readable through GitHub CLI. Keep using the existing release keystore. Never generate a replacement or commit the keystore. Android requires the same signing certificate to update an installed release in place.

## 5. Publish only after approval

Before tagging, verify that the exact candidate commit is clean, local acceptance passes, push CI is green, the device checklist is complete, and all three signing secrets are present.

Only after explicit approval:

```zsh
test "$(git branch --show-current)" = "0.0.8.1"
test "$(scripts/version.sh --tag)" = "v0.0.8.1"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.1)"
git tag -a v0.0.8.1 -m "SoulKeys 0.0.8.1"
git push origin v0.0.8.1
```

The tag push starts the signed release workflow. Monitor it:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.1.yml --limit 5
RUN_ID="$(gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.1.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
test -n "$RUN_ID"
gh run watch "$RUN_ID" --repo soulz3r/soulkeys --exit-status
gh release view v0.0.8.1 --repo soulz3r/soulkeys
```

Confirm the GitHub pre-release contains `soulkeys-0.0.8.1.apk` and `SHA256SUMS`. If the workflow fails, inspect and fix the cause; do not force-move or recreate the tag.

## Distribution scope

This is a GitHub pre-release for direct sideloading. Google Play publication, store listing preparation and store-policy checks are separate work. Do not merge `0.0.8.1` into `main`, move the branch, create a release tag, or publish without explicit approval.
