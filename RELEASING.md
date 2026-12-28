# Releasing SoulKeys 0.0.8.8

## Current state

- Validated candidate commit: `540ce354f2d8fae1f3e439829c09955846b3c528`
- Branch: `0.0.8.8`
- Tag: `v0.0.8.8` now points to the validated candidate commit.
- Source/JVM/prepared-source CI and the CI Android build/package/alignment checks passed: [run 52339892760](https://github.com/soulz3r/soulkeys/actions/runs/52339892760).
- Signed release workflow run [52340388830](https://github.com/soulz3r/soulkeys/actions/runs/52340388830) failed at **Import persistent release signing key**.
- GitHub has not published a `v0.0.8.8` release.
- Local FreeBSD build and physical-device acceptance have not been confirmed in this release record.

**Do not delete, recreate, or force-move `v0.0.8.8` again.** The tag already points to the validated candidate. If the 0.0.8.8 release is resumed, inspect and repair the signing-secret import failure, then rerun the existing workflow against the existing tag.

## 1. Inspect signing secret availability

The workflow requires these repository Actions secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

List names only:

```zsh
gh auth status
gh secret list --repo soulz3r/soulkeys
```

Never print, paste, or expose secret values. Use the existing persistent keystore at `/home/soulz3r/Android/keystores/soulkeys-release.jks`; never generate a replacement key.

## 2. Inspect the failed release job

```zsh
gh run view 52340388830 --repo soulz3r/soulkeys
gh run view 52340388830 --repo soulz3r/soulkeys --log
```

The observed failing step is the import/validation of the persistent release signing key. Do not assume which secret or keystore check failed until the job log identifies it.

## 3. Rerun without recreating the tag

After the signing-secret issue is corrected and the local FreeBSD plus physical-device acceptance is complete:

```zsh
gh run rerun 52340388830 --repo soulz3r/soulkeys
gh run watch --repo soulz3r/soulkeys
```

Then verify the pre-release contains `soulkeys-0.0.8.8.apk` and `SHA256SUMS`, and compare the APK signing certificate with the existing published SoulKeys certificate.

## Distribution scope

This is a GitHub prerelease for direct APK sideloading, not a Google Play release. Keep 0.0.8.9 development on its own branch; do not merge it into the 0.0.8.8 release candidate.
