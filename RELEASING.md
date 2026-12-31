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

Fetch the last known-good published APK and derive its signing certificate fingerprint:

```zsh
fetch -o /tmp/soulkeys-reference.apk https://github.com/soulz3r/soulkeys/releases/download/v0.0.8.7/soulkeys-0.0.8.7.apk
export SOULKEYS_EXPECTED_CERT_SHA256="$("$LINUX_BASH" "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs /tmp/soulkeys-reference.apk | awk -F': ' '/Signer #1 certificate SHA-256 digest:/ {print tolower($2); exit}')"
```

The release build compares its resulting APK certificate against this reference and aborts on a mismatch.

## 3. Run local acceptance and build

```zsh
bash scripts/test-version.sh
bash scripts/test-foundation.sh
./scripts/test-local.sh
./build.sh --no-serve
```

Check the resulting APK identity, signature, alignment and checksum. Compare its signing certificate SHA-256 with a previously installed/published SoulKeys APK before distributing it.

## 4. Device acceptance

Install the candidate as an update on the Realme C71 without uninstalling the existing app. Confirm Android accepts the package and that keyboard activation, typing, settings, profiles, mode-line and customization work. Do not publish if Android rejects the update.

## 5. Publish

Only after local acceptance and physical-device installation succeed, tag the exact tested commit:

```zsh
git tag -a v0.1.0 -m "SoulKeys 0.1.0"
git push origin v0.1.0
```

The release workflow publishes `soulkeys-0.1.0.apk` and `SHA256SUMS`. Keep `main` unchanged unless separately authorized.
