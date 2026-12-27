# Releasing SoulKeys 0.0.8.4

SoulKeys 0.0.8.4 is a GitHub pre-release for direct APK sideloading, not a Google Play release. Pushing the annotated `v0.0.8.4` tag triggers `.github/workflows/release-0.0.8.4.yml`. It builds the tagged source with the existing persistent release keystore, verifies package identity/signature/alignment, creates `SHA256SUMS`, and publishes the APK plus checksum.

**Do not create or push the tag until the exact candidate passes local and device acceptance in [docs/RELEASE-0.0.8.4.md](docs/RELEASE-0.0.8.4.md) and the release is explicitly approved.** The user builds and tests the candidate APK locally.

## 1. Sync and identify the candidate

```zsh
cd ~/Projects/soulkeys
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

Keep branch, `VERSION`, Android metadata, APK filename, changelog and tag aligned. Do not merge this branch into `main` as part of the release.

## 2. Run local acceptance

```zsh
./setup.sh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
python3 scripts/test-prepare-structure.py
./scripts/test-local.sh
```

The local gate includes source/structure validation, host-JVM regressions, prepared-source integration, Android compilation, package metadata, APK signature and 16 KB alignment. Complete the tutorial, progress, practice-persistence, keybinding and Ctrl/Alt visual-lock checks in the 0.0.8.4 checklist on the exact APK.

For an optional emulator Settings smoke test after the local build:

```zsh
./scripts/test-local.sh --emulator
```

That smoke test covers the Java-only Settings surface. It does not replace physical IME, native-library or editor acceptance.

## 3. Verify CI for the exact commit

The `Source and JVM validation` workflow must be successful on the candidate SHA:

```zsh
gh run list --repo soulz3r/soulkeys --branch 0.0.8.4 --limit 10
```

Confirm the latest push run is green for the exact commit built and tested locally. This workflow validates source preparation, host-JVM behavior and prepared-source integration; it intentionally does not assemble an APK.

## 4. Verify persistent signing secrets

The release workflow requires these repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

The values are intentionally not readable through GitHub CLI. Use the existing persistent release keystore. Never generate a replacement or commit the keystore. Android requires the same signing certificate to update an installed release in place.

## 5. Publish only after explicit approval

Before tagging, confirm the candidate branch is clean, the local Android acceptance passes, the exact commit has green CI, the device/editor checklist is complete and all three signing secrets exist.

Only after explicit release approval:

```zsh
test "$(git branch --show-current)" = "0.0.8.4"
test "$(scripts/version.sh --tag)" = "v0.0.8.4"
test -z "$(git status --porcelain)"
test -z "$(git ls-remote origin refs/tags/v0.0.8.4)"
git tag -a v0.0.8.4 -m "SoulKeys 0.0.8.4"
git push origin v0.0.8.4
```

The tag push starts the signed release workflow. Monitor it:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.4.yml --limit 5
RUN_ID="$(gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.4.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
test -n "$RUN_ID"
gh run watch "$RUN_ID" --repo soulz3r/soulkeys --exit-status
gh release view v0.0.8.4 --repo soulz3r/soulkeys
```

Confirm the pre-release contains `soulkeys-0.0.8.4.apk` and `SHA256SUMS`. If the workflow fails, fix the cause; do not force-move or recreate the tag.

## Distribution scope

This is a GitHub pre-release for direct sideloading. Google Play publication, store listing preparation and store-policy checks are separate work. Do not merge to `main`, create the release tag or publish without explicit approval.
