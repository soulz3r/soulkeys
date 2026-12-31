# Releasing SoulKeys 0.0.9

## Candidate identity

- Repository: `soulz3r/soulkeys`
- Development branch: `0.0.9-suggestions`
- Version: `0.0.9`
- Android versionCode: `9000`
- APK: `soulkeys-0.0.9.apk`
- Tag: `v0.0.9`
- Release type: GitHub pre-release; the stable public target remains `0.1.0`.

The current release candidate must be built with the existing persistent signing key. The regular build no longer creates a debug keystore or substitutes a new key.

## 1. Update the working branch

```zsh
cd ~/Projects/soulkeys
git switch 0.0.9-suggestions
git pull --ff-only origin 0.0.9-suggestions
git status --short --branch
scripts/version.sh --all
```

Confirm the branch is `0.0.9-suggestions`, the worktree is clean, the version is `0.0.9`, and versionCode is `9000`. Do not switch to or modify `main` or the original `0.0.9` branch.

## 2. Select the existing release keystore

The default is:

```text
$ANDROID_HOME/keystores/soulkeys-release.jks
```

Override the path only when the existing release keystore is stored elsewhere:

```zsh
export SOULKEYS_KEYSTORE="/absolute/path/to/the/existing/soulkeys-release.jks"
export SOULKEYS_KEY_ALIAS=soulkeys
```

For an interactive local build, leave the passwords unset: the script securely prompts for the existing keystore password and key password through the controlling terminal without echoing them. Non-interactive builds must provide `SOULKEYS_KEYSTORE_PASSWORD` and `SOULKEYS_KEY_PASSWORD` through protected environment variables. Never put passwords in the repository, release notes, or command history. The build validates the keystore and alias before downloading or compiling anything. It never creates a replacement key.

## 3. Run local acceptance

```zsh
./scripts/test-local.sh
```

The exact candidate APK is `build/soulkeys-0.0.9.apk`. Record its SHA-256 and signing certificate. Do not install a CI test-key artifact as an update to the published release; CI test signing is intentionally separate.

## 4. Physical-device acceptance

On the Realme C71 / Android 16, verify suggestion taps, candidate freshness, next-word casing and learning, editor command hints, sensitive-field suppression, settings preview/runtime parity, profile and backup round-trips, portrait/landscape, touch cancellation and TalkBack. The current development plan marks this acceptance as outstanding until it is recorded.

## 5. Publish the pre-release

After the exact local candidate and physical-device gates pass:

```zsh
git status --short --branch
git tag -a v0.0.9 -m "SoulKeys 0.0.9"
git push origin v0.0.9
```

A push to `0.0.9-suggestions` builds and publishes a numbered GitHub pre-release candidate (`v0.0.9-rc.N`). The workflow imports the existing protected release keystore, runs the full build gate, and checks the resulting APK certificate against the known-good `v0.0.8.7` release. It also compares the currently published `v0.0.8.9` certificate and warns if that release was signed with a different identity. The candidate APK must use the known-good certificate and versionCode 9000. This gives us a real release-page APK to install-test without incorrectly declaring the 0.1.0 stable release. A certificate mismatch or failed check aborts publication.

After physical-device acceptance, the final `v0.0.9` tag can publish the accepted candidate as the normal 0.0.9 pre-release. The public stable target remains `0.1.0`.

Do not create a new signing key, overwrite `v0.0.8.9`, modify `main`, or publish a version above `0.1.0`.
