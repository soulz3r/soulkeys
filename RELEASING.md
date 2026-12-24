# Releasing SoulKeys 0.0.3

SoulKeys 0.0.3 is prepared as a **GitHub pre-release**. Do not create `v0.0.3` until the device checks below pass. The CI build proves that the source compiles and packages; it cannot prove that Android keeps the IME window open on a real phone.

## 1. Device validation gate

Install the latest APK built from branch `0.0.3`, then test all of the following on the target phone:

- Open a normal text field. The keyboard must appear and remain visible instead of closing.
- Switch between at least two apps and open their text fields repeatedly.
- Type with normal and shifted keys. Confirm the faded shift labels remain inside every key.
- Hold printable keys and confirm repeat works without opening alternate-character popups.
- Test the six-row normal layout, Fn layer, Esc, Tab, Ctrl, Alt, Space and all four arrows.
- Test Default and Emacs modes in both a regular text field and a terminal.
- Dismiss the keyboard with Android Back/gesture navigation, then reopen it.
- Rotate between portrait and landscape and test the height slider at its low, default and high settings.
- On Android 16, confirm the system IME navigation controls disappear only when the system delegates the switcher button to SoulKeys, and confirm the in-keyboard switcher opens Android's IME picker.
- On Android 15 and earlier, confirm the normal system navigation/input-method controls remain usable.

Do not tag the release while the keyboard can still close unexpectedly, or if the input-method switcher cannot be used.

## 2. Configure a persistent signing key

The release workflow requires these repository Actions secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Use the same private keystore for every future release. The build script's expected key alias is `soulkeys`.

The existing local build key is usually at:

```sh
$HOME/Android/keystores/soulkeys-debug.jks
```

Check that it exists and contains the expected alias:

```sh
KEYSTORE="$HOME/Android/keystores/soulkeys-debug.jks"
test -s "$KEYSTORE"
keytool -list -keystore "$KEYSTORE" -alias soulkeys
```

If you already installed a test APK signed with this key, reusing it lets the GitHub release APK update that installation. Keep a secure offline backup. Never commit the keystore or its passwords.

Authenticate GitHub CLI and upload the keystore as an encrypted repository secret:

```sh
gh auth status
gh secret set SOULKEYS_RELEASE_KEYSTORE_BASE64 \
  --repo soulz3r/soulkeys < <(base64 < "$KEYSTORE" | tr -d '\\n')
```

Set the store and key passwords interactively. The commands read each value from standard input, so the passwords do not appear in shell history:

```sh
gh secret set SOULKEYS_KEYSTORE_PASSWORD --repo soulz3r/soulkeys
gh secret set SOULKEYS_KEY_PASSWORD --repo soulz3r/soulkeys
```

For the current local debug key created by `build.sh`, the defaults are usually `android` for both passwords. Use the actual passwords for your keystore.

## 3. Merge the release branch into main

Start with a clean working tree and make sure the latest 0.0.3 branch is checked out:

```sh
cd ~/Projects/soulkeys
git status --short
git fetch --prune origin
git switch 0.0.3
git pull --ff-only origin 0.0.3
```

Build and install this exact source before creating the tag:

```sh
./build.sh --no-serve
```

After the device validation gate passes, open a pull request and wait for all checks:

```sh
gh pr create \
  --repo soulz3r/soulkeys \
  --base main \
  --head 0.0.3 \
  --title "Release SoulKeys 0.0.3" \
  --body "Merge the validated SoulKeys 0.0.3 compact keyboard refresh. The tagged release workflow builds and publishes the signed ARM64 APK."
```

Then check the PR and merge it:

```sh
gh pr checks 0.0.3 --watch
gh pr merge 0.0.3 --merge
```

Update local main and confirm the version metadata:

```sh
git switch main
git pull --ff-only origin main
test "$(scripts/version.sh --name)" = "0.0.3"
test "$(scripts/version.sh --tag)" = "v0.0.3"
```

## 4. Tag and publish the GitHub pre-release

Create and push the annotated tag only after the PR is merged and the phone tests pass:

```sh
git tag -a v0.0.3 -m "SoulKeys 0.0.3"
git push origin v0.0.3
```

Pushing the tag starts `.github/workflows/release-0.0.3.yml`. It validates the tag/version match, imports the persistent signing key, rebuilds the APK from the tagged commit, verifies the APK signature, creates `SHA256SUMS`, and publishes a GitHub pre-release.

Watch the release workflow:

```sh
gh run list --repo soulz3r/soulkeys \
  --workflow release-0.0.3.yml --limit 5
```

Copy the run ID from the result, then:

```sh
gh run watch RUN_ID --repo soulz3r/soulkeys --exit-status
gh release view v0.0.3 --repo soulz3r/soulkeys
```

Download and verify the published files:

```sh
mkdir -p release-download
gh release download v0.0.3 --repo soulz3r/soulkeys --dir release-download
cd release-download
sha256sum -c SHA256SUMS
```

## Distribution scope

This workflow publishes a GitHub pre-release for direct sideloading. The current build targets Android API 28, so it is not ready for Google Play submission. Google Play requires new apps and app updates to target Android API 36 or higher from August 31, 2026. See the [current target API policy](https://support.google.com/googleplay/android-developer/answer/11926878).
