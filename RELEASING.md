# Releasing SoulKeys 0.0.8.9

## Current candidate state

- Branch: `0.0.8.9`
- Version: `0.0.8.9`
- Android versionCode: `8009`
- APK: `soulkeys-0.0.8.9.apk`
- Tag: `v0.0.8.9` does not exist yet.
- Latest published pre-release: `v0.0.8.7`.
- Release workflow: `.github/workflows/release-0.0.8.9.yml` is prepared to build and publish a signed GitHub pre-release.
- Local FreeBSD build and physical-device acceptance for the final live-appearance refresh fix are still pending.

**Do not create or push `v0.0.8.9` until the exact candidate commit passes local verification and physical-device acceptance.** Do not modify the existing `v0.0.8.8` tag or its failed release attempt.

## 1. Confirm the candidate source

```zsh
cd ~/Projects/soulkeys
git status --short --branch
git branch --show-current
git log -1 --oneline
scripts/version.sh --all
```

The active branch must be `0.0.8.9`, the working tree must be clean, and the version output must report versionCode `8009`.

## 2. Run local acceptance

```zsh
python3 -m py_compile scripts/soulkeys_motion.py scripts/test-prepare-structure.py scripts/test-prepared-layout.py scripts/prepared_layout_checks/keyboard_rendering.py scripts/prepared_layout_checks/live_appearance_refresh.py
python3 scripts/test-prepare-structure.py
bash scripts/test-version.sh
bash scripts/test-foundation.sh
./scripts/test-local.sh 2>&1 | tee /tmp/soulkeys-build.log
build_status=$pipestatus[1]
print "Build exit status: $build_status"
```

The exact resulting APK must pass signature, 16 KB alignment, package identity and prepared-layout checks.

## 3. Complete physical-device acceptance

Follow [docs/RELEASE-0.0.8.9.md](docs/RELEASE-0.0.8.9.md) on the Realme C71 running Android 16. In particular, verify that changing a class or individual-key style refreshes the actual keyboard, not just the Settings preview, without restarting the IME. Record the candidate commit and APK SHA-256.

## 4. Check persistent signing configuration

The 0.0.8.8 release workflow previously failed during the persistent signing-key import step. Inspect that failed run before creating the 0.0.8.9 tag. List secret names only:

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Required repository Actions secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Never print, paste or expose secret values. Use the existing persistent keystore; never generate a replacement signing key.

## 5. Tag only the accepted candidate

After all local and device checks pass, confirm the branch is clean and tag the exact validated commit:

```zsh
git tag -a v0.0.8.9 -m "SoulKeys 0.0.8.9"
git push origin v0.0.8.9
```

The tag starts the release workflow. Verify that the GitHub pre-release contains `soulkeys-0.0.8.9.apk` and `SHA256SUMS`, then compare the APK signing certificate with the existing published SoulKeys certificate.

## Distribution

This is a GitHub pre-release for direct APK sideloading, not a Google Play release. Keep `main` unchanged unless separately authorized.
