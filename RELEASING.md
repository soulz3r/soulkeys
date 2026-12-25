# Releasing SoulKeys 0.0.4

SoulKeys 0.0.4 is prepared as a **GitHub pre-release** for direct sideloading. Do not create `v0.0.4` until the device checks below pass. CI verifies compilation, packaging, source wiring and all 100 bundled WAV files; it cannot verify the Android IME lifecycle or real audio behavior on your phone.

## 1. Device validation gate

Use the latest source from branch `0.0.4`, build it and install it on the target phone. Check:

- Open a normal text field. The keyboard must appear and remain visible.
- Switch between at least two apps and repeatedly open their text fields.
- Type with normal and shifted keys. Confirm labels remain inside every keycap.
- Hold printable keys. Characters must continue repeating, alternate-character popups must stay disabled, and **the sound must play only once on initial key-down, never on repeat ticks**.
- Tap keys individually and verify each new key-down produces one sound.
- Preview all ten switch packs: Akko Lavenders, Cherry MX Black ABS/PBT, Cherry MX Blue ABS/PBT, Cherry MX Brown PBT, Kailh Box White, Razer Green, Tealios V2 and Trust GXT 865.
- Change the sound pack and volume, restart the IME, and verify the settings persist.
- Test the six-row layout, Fn layer, Esc, Tab, Ctrl, Alt, Space and all four arrows.
- Test Default and Emacs/Readline modes in both a regular text field and a terminal.
- Dismiss the keyboard with Android Back/gesture navigation, then reopen it.
- Rotate between portrait and landscape and test the keyboard-height slider at low, default and high settings.
- On Android 16, verify the in-keyboard switcher opens Android's IME picker. On earlier Android versions, verify the normal system navigation and input-method controls remain usable.

Do not tag the release while the keyboard can close unexpectedly, key repeat is broken, or held keys replay sounds.

## 2. Configure a persistent signing key

The release workflow requires these repository Actions secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Use the same private keystore for every future release. The expected alias is `soulkeys`. Create a dedicated key once, outside the repository, and keep an offline backup:

```sh
mkdir -p "$HOME/Android/keystores"
KEYSTORE="$HOME/Android/keystores/soulkeys-release.jks"
keytool -genkeypair -v \
  -keystore "$KEYSTORE" \
  -alias soulkeys \
  -keyalg RSA -keysize 3072 -validity 10000
keytool -list -keystore "$KEYSTORE" -alias soulkeys

gh auth status
gh secret set SOULKEYS_RELEASE_KEYSTORE_BASE64 \
  --repo soulz3r/soulkeys < <(base64 < "$KEYSTORE" | tr -d '\n')
gh secret set SOULKEYS_KEYSTORE_PASSWORD --repo soulz3r/soulkeys
gh secret set SOULKEYS_KEY_PASSWORD --repo soulz3r/soulkeys
```

The last two commands prompt for the values through standard input, so passwords do not appear in shell history. If the three secrets were already configured for an earlier release, keep using the same keystore. Changing signing keys prevents Android from installing the new APK as an in-place update.

## 3. Build, install and validate

```sh
cd ~/Projects/soulkeys
git status --short
git fetch --prune origin
git switch 0.0.4
git pull --ff-only origin 0.0.4
./build.sh --no-serve

APK="build/$(scripts/version.sh --apk)"
test -s "$APK"
adb install -r "$APK"
```

After all device checks pass, review PR #3 and its checks:

```sh
gh pr view 3 --repo soulz3r/soulkeys
gh pr checks 3 --repo soulz3r/soulkeys --watch
```

Then mark it ready and merge it:

```sh
gh pr ready 3 --repo soulz3r/soulkeys
gh pr merge 3 --repo soulz3r/soulkeys --merge
```

Update `main` and confirm the version metadata:

```sh
git switch main
git pull --ff-only origin main
test "$(scripts/version.sh --name)" = "0.0.4"
test "$(scripts/version.sh --tag)" = "v0.0.4"
```

## 4. Publish the GitHub pre-release

Only after the PR is merged and the phone checks pass:

```sh
git tag -a v0.0.4 -m "SoulKeys 0.0.4"
git push origin v0.0.4
```

Pushing the tag starts `.github/workflows/release-0.0.4.yml`. It validates the tag and version, imports the persistent signing key, rebuilds the APK from the tagged source, verifies the APK signature, creates `SHA256SUMS`, and publishes a GitHub pre-release.

Watch the release job:

```sh
gh run list --repo soulz3r/soulkeys \
  --workflow release-0.0.4.yml --limit 5
# Copy the run ID from the output:
gh run watch RUN_ID --repo soulz3r/soulkeys --exit-status
gh release view v0.0.4 --repo soulz3r/soulkeys
```

Download and verify the published files:

```sh
mkdir -p release-download
gh release download v0.0.4 --repo soulz3r/soulkeys --dir release-download
cd release-download
sha256sum -c SHA256SUMS
```

## Distribution scope

This workflow publishes a GitHub pre-release for direct sideloading. Google Play publication is a separate release process with its own target-API, policy, signing and store-listing requirements.
