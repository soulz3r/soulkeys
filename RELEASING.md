# Releasing SoulKeys 0.1.0

## Release candidate

- Branch: `0.1.0`
- Version: `0.1.0`
- Android versionCode: `1000000`
- APK: `soulkeys-0.1.0.apk`
- Package: `com.soulz3r.soulkeys`
- Tag: `v0.1.0`

The 0.1.0 release is based on the 0.0.8.9 source line. Keep `main` unchanged. Do not replace the existing v0.0.8.9 tag or release.

## 1. Confirm source and version

```zsh
cd ~/Projects/soulkeys
git switch 0.1.0
git pull --ff-only origin 0.1.0
git status --short --branch
scripts/version.sh --all
```

Expected versionCode: `1000000`.

## 2. Use the existing release signing key

Release builds must never create a new key. Set these to the existing persistent release keystore and credentials already used for published SoulKeys releases. Never paste passwords or keystore contents into chat.

```zsh
export SOULKEYS_RELEASE_BUILD=1
export SOULKEYS_KEYSTORE="$ANDROID_HOME/keystores/soulkeys-release.jks"
export SOULKEYS_KEY_ALIAS=soulkeys
export SOULKEYS_KEYSTORE_PASSWORD='[existing store password]'
export SOULKEYS_KEY_PASSWORD='[existing key password]'
```

If the existing key is stored elsewhere on the PC, set `SOULKEYS_KEYSTORE` to that exact path. The build must stop if the file, password or alias is wrong.

**Never use `soulkeys-debug.jks` for a release.** The normal local validation build is intentionally named `soulkeys-0.1.0-debug.apk`; it is not a release artifact and must not be uploaded as the release APK. The release build requires `SOULKEYS_RELEASE_BUILD=1`, the explicit persistent keystore path above, its credentials, and the pinned known-good certificate.

Fetch the last known-good published APK and derive its signing certificate fingerprint:

```zsh
fetch -o /tmp/soulkeys-reference.apk https://github.com/soulz3r/soulkeys/releases/download/v0.0.8.7/soulkeys-0.0.8.7.apk
export SOULKEYS_EXPECTED_CERT_SHA256="$("$LINUX_BASH" "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs /tmp/soulkeys-reference.apk | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print tolower($2); exit}')"
```

The release build compares its resulting APK certificate against this reference and aborts on a mismatch.

A push to branch `0.1.0` also runs the signed release-candidate workflow. It imports the same persistent release keystore, verifies the new APK against the known-good `v0.0.8.7` certificate, and uploads a signed candidate artifact without publishing a GitHub release. Use that artifact for pre-release installation testing. Only pushing tag `v0.1.0` publishes the stable release.

## 3. Run local acceptance and build

```zsh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
./scripts/test-local.sh
./build.sh --no-serve
```

Check the resulting APK identity, signature, alignment and checksum. Compare its signing certificate SHA-256 with a previously installed/published SoulKeys APK before distributing it.

## 4. Device acceptance

Install only `build/soulkeys-0.1.0.apk` as an update on the Realme C71 without uninstalling the existing app. Never install `build/soulkeys-0.1.0-debug.apk` as an update: it is a debug-build artifact and may be signed by a different key. Confirm Android accepts the release package and that keyboard activation, typing, settings, profiles, mode-line and customization work. Do not publish if Android rejects the update.

## 5. Publish

Only after local acceptance and physical-device installation succeed, tag the exact tested commit:

```zsh
git tag -a v0.1.0 -m "SoulKeys 0.1.0"
git push origin v0.1.0
```

The release workflow publishes `soulkeys-0.1.0.apk` and `SHA256SUMS`. Keep `main` unchanged unless separately authorized.
