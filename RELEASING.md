# Releasing SoulKeys 0.0.6

SoulKeys 0.0.6 is a GitHub pre-release for direct APK sideloading. It is not a Google Play release.

The release tag triggers `.github/workflows/release-0.0.6.yml`. The workflow rebuilds the APK from the tagged source with the persistent release keystore, verifies its signature and alignment, creates `SHA256SUMS`, and publishes both files.

Do not create or push `v0.0.6` until the physical-device checklist passes. A green CI build does not prove that the Android input method behaves correctly on a real phone.

## 1. Physical-device validation

Install the latest 0.0.6 preview APK and check:

- Tap Shift once. Shifted letters and hints must appear. Type one printable character and verify one-shot Shift is consumed.
- Double-tap Shift within Android's double-tap timeout. Caps Lock must engage and remain active across typed characters.
- Tap Shift while Caps Lock is active. Caps Lock must turn off.
- Tap Shift twice with the second tap outside the double-tap timeout. It must not lock Caps Lock.
- Verify ordinary Shift shortcuts and modifier behavior still work.
- Open and dismiss the keyboard repeatedly in multiple apps and text fields. Switch apps, rotate the phone and reopen the IME without stale state or unexpected dismissal.
- Test the Terminal layout and Fn layer in portrait and landscape. Check Esc, F1-F12, Tab, Ctrl, Alt, Shift, arrows, Home/End, Page Up/Down, forward Delete and programming symbols.
- Exercise keycap shape, fill, color and shadow controls. Verify labels and Shift hints respond independently to their font, weight, color, alignment, opacity, scale and position controls.
- Exercise character-preview entry and exit directions, durations, intensity and scale. Confirm the preview remains inside the screen and dismisses cleanly.
- Check Minimal, Soft and Terminal Contrast presets. Restart the app and verify choices persist.
- Change repeat start delay and repeat interval. Hold printable keys and verify the selected repeat behavior.
- Test event-specific sounds for characters, space, delete, enter, modifiers and function/navigation keys. Check master mute, sound selection and volume.
- Test haptics independently from sound and animation.
- Create, apply, rename and delete a profile. Export and restore a settings backup. Verify restored settings are applied and invalid backups are rejected.
- Install over the previous release-signed APK, when available, and verify Android accepts the update with the persistent release certificate.

## 2. Prepare and validate the branch

Run these commands from the project checkout:

    cd ~/Projects/soulkeys
    git fetch --prune origin
    git switch 0.0.6
    git pull --ff-only origin 0.0.6
    test "$(git branch --show-current)" = "0.0.6"
    test "$(scripts/version.sh --name)" = "0.0.6"
    test "$(scripts/version.sh --code)" = "6"
    test "$(scripts/version.sh --tag)" = "v0.0.6"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.6 >/dev/null

Run the local source checks and build:

    bash -n build.sh setup.sh scripts/fetch-upstream.sh scripts/version.sh scripts/test-foundation.sh
    python3 -m py_compile scripts/prepare-source.py scripts/soulkeys_motion.py scripts/soulkeys_sound.py scripts/test-prepared-layout.py
    bash scripts/test-foundation.sh
    ./build.sh --no-serve
    python3 scripts/test-prepared-layout.py

Install the generated preview APK:

    adb devices
    adb install -r build/soulkeys-0.0.6.apk

On FreeBSD, the build script handles Linuxulator invocation for Android build tools. A direct invocation of the Linux `apksigner` launcher from a non-Linux shell may need the configured Linux bash.

## 3. Verify release signing configuration

The release workflow uses these existing repository Actions secrets:

- `SOULKEYS_RELEASE_KEYSTORE_BASE64`
- `SOULKEYS_KEYSTORE_PASSWORD`
- `SOULKEYS_KEY_PASSWORD`

Check that the names are present:

    gh auth status
    gh secret list --repo soulz3r/soulkeys

The values are intentionally not readable through GitHub CLI. Do not generate a replacement keystore when a persistent release key already exists. Android requires the same signing certificate to update an installed release in place.

A local build uses the debug keystore unless `SOULKEYS_KEYSTORE` points to the persistent release keystore. Do not publish a debug-signed APK. If you have the same release keystore locally and need to test an in-place upgrade, set the environment variables for that build:

    export SOULKEYS_KEYSTORE="$HOME/Android/keystores/soulkeys-release.jks"
    printf 'Keystore password: '
    read -rs SOULKEYS_KEYSTORE_PASSWORD
    printf '\nKey password: '
    read -rs SOULKEYS_KEY_PASSWORD
    printf '\n'
    export SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD
    ./build.sh --no-serve
    unset SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD

Only use that path if the keystore is exactly the same one stored in the repository secret. Keep the keystore and an offline backup private. Never commit it.

## 4. Publish the pre-release

The latest branch CI must be green, the working tree must be clean, the device checklist must pass, and the signing secret names must be present before tagging.

    gh run list --repo soulz3r/soulkeys --branch 0.0.6 --limit 10
    test "$(git branch --show-current)" = "0.0.6"
    test "$(scripts/version.sh --tag)" = "v0.0.6"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.6 >/dev/null
    git tag -a v0.0.6 -m "SoulKeys 0.0.6"
    git push origin v0.0.6

Pushing the tag starts the release workflow. Watch it and inspect the published release:

    gh run list --repo soulz3r/soulkeys --workflow release-0.0.6.yml --limit 5
    gh run watch RUN_ID --repo soulz3r/soulkeys --exit-status
    gh release view v0.0.6 --repo soulz3r/soulkeys

Replace `RUN_ID` with the ID printed by the first command. If the release workflow fails, fix the cause and rerun that workflow. Do not move or recreate the tag to work around a failed run.

## 5. Download and verify the release

    mkdir -p release-download
    gh release download v0.0.6 --repo soulz3r/soulkeys --dir release-download
    cd release-download
    if command -v sha256sum >/dev/null 2>&1; then
      sha256sum -c SHA256SUMS
    else
      sha256 -c SHA256SUMS
    fi
    adb install -r soulkeys-0.0.6.apk

If Android reports `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app was signed with a different key. Preserve any data you need, uninstall only that differently signed build, then install the release APK.

## Distribution scope

This workflow publishes a GitHub pre-release for direct sideloading. Google Play publication, store listing preparation and store-policy checks are separate work.
