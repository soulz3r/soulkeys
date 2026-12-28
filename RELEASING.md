# Releasing SoulKeys 0.0.8.8

SoulKeys 0.0.8.8 is a signed GitHub pre-release for direct APK sideloading, not a Google Play release. The release workflow must exist on the repository's default branch before a tag push can trigger it.

The first `v0.0.8.8` tag was pushed too early. It points to the pre-border-update commit, and no GitHub Release was created because `.github/workflows/release-0.0.8.8.yml` was not present on `main`. The corrected source is on branch `0.0.8.8`. A workflow-only PR must be merged into `main` before replacing the tag after acceptance.

**Never delete or replace the existing tag until the updated source passes the FreeBSD automated build and the physical-device checklist, the workflow PR is merged, the required signing secrets are present, and GitHub confirms that no release exists for `v0.0.8.8`.**

## 1. Install the release workflow on the default branch

The workflow file is kept on a separate branch based on `main`, then merged by the repository owner through a PR. This keeps release infrastructure separate from the feature branch.

PR: [Install SoulKeys 0.0.8.8 release workflow](https://github.com/soulz3r/soulkeys/pulls)

After merging that PR, verify the workflow is visible:

```zsh
gh workflow list --repo soulz3r/soulkeys
gh workflow view release-0.0.8.8.yml --repo soulz3r/soulkeys
```

## 2. Sync and identify the updated candidate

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
test "$(git rev-parse HEAD)" = "$(git rev-parse origin/0.0.8.8)"
```

The tag already exists, so do not use the old `test -z "$(git ls-remote ...)"` check here. It must be replaced only after all release gates pass.

## 3. Run local acceptance on FreeBSD

```zsh
./setup.sh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
python3 scripts/test-prepare-structure.py
./scripts/test-local.sh
```

`test-local.sh` prepares the pinned upstream sources, builds the APK, runs prepared-layout checks and verifies package metadata, signature and 16 KB alignment. Fix every failure before continuing.

## 4. Install and test on the physical Android device

```zsh
adb install -r build/soulkeys-0.0.8.8.apk
```

Complete [docs/RELEASE-0.0.8.8.md](docs/RELEASE-0.0.8.8.md) on the Realme C71 running Android 16. In particular, verify the default minimal Neovim mode-line has a subtle muted whole-row border, its independent border radius works in both live preview and actual keyboard, the whole-row/per-component/Off options work, and profile plus backup/restore persistence survives restart.

Record the tested commit and APK checksum. Do not proceed on a failed item or a signing-certificate mismatch.

## 5. Verify the existing signing key secrets

The release workflow requires all three repository secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

The earlier `gh secret list` output was empty, so confirm these names are now present. Add any missing secret interactively using the **existing persistent release keystore**:

```zsh
gh secret set SOULKEYS_RELEASE_KEYSTORE_BASE64 --repo soulz3r/soulkeys
gh secret set SOULKEYS_KEYSTORE_PASSWORD --repo soulz3r/soulkeys
gh secret set SOULKEYS_KEY_PASSWORD --repo soulz3r/soulkeys
gh secret list --repo soulz3r/soulkeys
```

Enter values only into the CLI prompt. Never paste them into chat, commit the keystore, or generate a replacement signing key.

## 6. Replace the premature tag and trigger the release

Only run this after Sections 1–5 pass. The current tag points to an earlier commit, so it must be replaced to make the updated code the release source. This is safe only because the initial tag push did not create a GitHub Release.

```zsh
test "$(git branch --show-current)" = "0.0.8.8"
test "$(scripts/version.sh --tag)" = "v0.0.8.8"
test -z "$(git status --porcelain)"
test "$(git rev-parse HEAD)" = "$(git rev-parse origin/0.0.8.8)"
if gh release view v0.0.8.8 --repo soulz3r/soulkeys >/dev/null 2>&1; then
    printf '%s\n' "A GitHub Release already exists. Stop; do not replace the tag." >&2
    exit 1
fi
git push origin :refs/tags/v0.0.8.8
git tag -d v0.0.8.8
git tag -a v0.0.8.8 -m "SoulKeys 0.0.8.8"
git push origin v0.0.8.8
```

The tag push should now trigger the workflow on the default branch:

```zsh
gh run list --repo soulz3r/soulkeys --workflow release-0.0.8.8.yml --limit 5
gh release view v0.0.8.8 --repo soulz3r/soulkeys
```

Verify the published pre-release contains `soulkeys-0.0.8.8.apk` and `SHA256SUMS`, then verify the APK checksum and signing certificate on the device. Do not force-move or recreate the tag again if the workflow fails; inspect the failed run and repair the cause.

## Distribution scope

This is a GitHub pre-release for direct APK sideloading. Google Play publication, store listing preparation and store-policy checks are separate work. Do not merge the feature branch into `main` as part of this release.
