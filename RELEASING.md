# Releasing SoulKeys 0.0.5

SoulKeys 0.0.5 is a **GitHub pre-release** for direct sideloading. The release is intentionally gated on physical-device validation. CI proves that the project compiles, its host-JVM foundation tests pass, the prepared resources match their checks, and the APK is signed and packaged; CI cannot prove that the Android IME behaves correctly on a phone.

Do not create or push v0.0.5 until the device checklist below passes.

## 1. Physical-device release gate

Install the current 0.0.5 preview APK on the target phone and check:

- Open and dismiss the keyboard repeatedly in multiple apps. Open new text fields after switching apps; the keyboard must not close unexpectedly or retain stale state.
- Test the Terminal layout in portrait and landscape, including the phone-focused Fn layer: Esc, F1-F12, Tab, Ctrl, Alt, Shift, compact arrows, Home/End, Page Up/Down, forward Delete and programming symbols.
- Switch between the normal and Fn layers repeatedly. Verify Morph, Cascade, Crossfade, Slide, Vertical Flip and Off. Confirm the layout stays aligned and every key remains tappable throughout transitions.
- Test Shift press/release and each keypress animation. Verify character previews appear, hand off correctly while moving between held keys, and disappear on release or keyboard dismissal.
- Hold printable keys. Characters must repeat, alternate-character mini-keyboards must stay disabled, and **sound must play only once on initial key-down, never on repeat ticks**.
- Enable Key sounds and preview all 20 recorded packs, including every variant in any pack that previously failed. Check the Gboard-style system-click option and all six synthesized choices. Verify volume, mute and selection persistence after closing/reopening the IME.
- Test haptics independently from sounds and animations.
- Test Default and Emacs/Readline editing in regular text fields and a terminal. Check Ctrl+A/E, Ctrl+B/F, Alt+B/F, Alt+D, Alt+Backspace, Ctrl+D/H, Ctrl+K/U, Ctrl+W and Ctrl+Y.
- Verify password, visible-password, web-password, numeric-password and no-personalized-learning fields do not run SoulKeys' custom Readline editing commands.
- Switch apps and input fields after killing text; the in-memory kill buffer must not leak text into a new field.
- Rotate the device and adjust keyboard height. Check the lower, default and upper slider values, then restart the IME and verify preferences persist.
- Dismiss with Android Back/gesture navigation, then reopen from a fresh field. On Android 16, verify the IME switcher control opens the system input-method picker.
- Install over the prior app using the same signing key and verify the package updates without losing the settings that should persist.

The Standard layout and functional Vim editor are not part of 0.0.5 and should not be treated as release blockers for this milestone.

## 2. Prepare the PC

Use the same PC/build environment that successfully builds the preview APK. Required tools and SDK components are listed in the README. From the repository:

    cd ~/Projects/soulkeys
    git fetch --prune origin
    git switch 0.0.5
    git pull --ff-only origin 0.0.5
    test "$(git branch --show-current)" = "0.0.5"
    test "$(scripts/version.sh --name)" = "0.0.5"
    test "$(scripts/version.sh --tag)" = "v0.0.5"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.5 >/dev/null

The working tree must be clean before tagging. Run the local build and verify the APK:

    bash -n build.sh setup.sh scripts/fetch-upstream.sh scripts/version.sh
    python3 -m py_compile scripts/prepare-source.py scripts/soulkeys_motion.py scripts/soulkeys_sound.py
    mkdir -p build/foundation-tests
    javac --release 8 -encoding UTF-8 -d build/foundation-tests \
      app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModes.java \
      app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysReadline.java \
      app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysProfile.java \
      tests/java/org/pocketworkstation/pckeyboard/SoulKeysFoundationTest.java
    java -cp build/foundation-tests org.pocketworkstation.pckeyboard.SoulKeysFoundationTest
    ./build.sh --no-serve
    APK="build/$(scripts/version.sh --apk)"
    BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$ANDROID_HOME/build-tools/36.0.0}"
    test -s "$APK"
    "$BUILD_TOOLS/apksigner" verify --verbose "$APK"

On FreeBSD, use the Android Build Tools path configured for your Linuxulator environment if it is not $ANDROID_HOME/build-tools/36.0.0; the build script supports ANDROID_BUILD_TOOLS.

A local build uses the local debug keystore unless you configure a persistent signing key. Do not publish an APK signed with the automatically generated debug key.

When the persistent release keystore is available on this PC, use it for the phone's upgrade test so the installed preview and the eventual release have the same certificate:

    export SOULKEYS_KEYSTORE="$HOME/Android/keystores/soulkeys-release.jks"
    printf 'Keystore password: '
    read -rs SOULKEYS_KEYSTORE_PASSWORD
    printf '\nKey password: '
    read -rs SOULKEYS_KEY_PASSWORD
    printf '\n'
    export SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD
    ./build.sh --no-serve
    unset SOULKEYS_KEYSTORE_PASSWORD SOULKEYS_KEY_PASSWORD

Only use this when that file is the same persistent keystore stored in the repository secrets. If you do not have the release keystore locally, test the preview with the debug key and expect to uninstall that debug-signed build before installing the differently signed published APK.

## 3. Configure the persistent release signing key

The tag workflow requires these repository Actions secrets:

- SOULKEYS_RELEASE_KEYSTORE_BASE64
- SOULKEYS_KEYSTORE_PASSWORD
- SOULKEYS_KEY_PASSWORD

Check which secret names exist:

    gh auth status
    gh secret list --repo soulz3r/soulkeys

**Reuse the exact keystore already used for any SoulKeys APK you need to upgrade in place.** In particular, do not generate a new key if the repository already has the persistent release keystore configured. Android rejects an in-place update signed by a different certificate.

Only when there is no existing persistent release key, create one once and keep an offline backup:

    mkdir -p "$HOME/Android/keystores"
    KEYSTORE="$HOME/Android/keystores/soulkeys-release.jks"
    keytool -genkeypair -v -keystore "$KEYSTORE" \
      -alias soulkeys -keyalg RSA -keysize 3072 -validity 10000
    keytool -list -keystore "$KEYSTORE" -alias soulkeys

Upload that keystore and set its passwords as repository secrets:

    gh secret set SOULKEYS_RELEASE_KEYSTORE_BASE64 \
      --repo soulz3r/soulkeys < <(base64 < "$KEYSTORE" | tr -d '\n')
    gh secret set SOULKEYS_KEYSTORE_PASSWORD --repo soulz3r/soulkeys
    gh secret set SOULKEYS_KEY_PASSWORD --repo soulz3r/soulkeys

The password commands prompt for their values; they do not require passwords in shell history. Keep the keystore and its offline backup private. Never commit it to Git.

## 4. Publish from your PC

The branch build must be green, the working tree must be clean, the physical-device checklist must pass, and the three signing secrets must be present before creating the tag.

    gh run list --repo soulz3r/soulkeys --workflow build-0.0.5.yml --branch 0.0.5 --limit 5
    test "$(git branch --show-current)" = "0.0.5"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.5 >/dev/null
    git tag -a v0.0.5 -m "SoulKeys 0.0.5"
    git push origin v0.0.5

Pushing the tag starts .github/workflows/release-0.0.5.yml. It checks the tag/version, imports the persistent signing key, rebuilds the APK from the tagged source, verifies the signature and alignment, creates SHA256SUMS, and publishes a GitHub pre-release with the APK and checksum.

Watch the release job from your PC:

    gh run list --repo soulz3r/soulkeys --workflow release-0.0.5.yml --limit 5
    gh run watch RUN_ID --repo soulz3r/soulkeys --exit-status
    gh release view v0.0.5 --repo soulz3r/soulkeys

Replace RUN_ID with the run ID printed by the first command. If the run fails because a repository secret is missing, add the secret and rerun the failed workflow; do not move or recreate the tag.

## 5. Download and verify the published APK

    mkdir -p release-download
    gh release download v0.0.5 --repo soulz3r/soulkeys --dir release-download
    cd release-download
    if command -v sha256sum >/dev/null 2>&1; then
      sha256sum -c SHA256SUMS
    else
      sha256 -c SHA256SUMS
    fi
    adb install -r soulkeys-0.0.5.apk

If Android reports INSTALL_FAILED_UPDATE_INCOMPATIBLE, the installed app was signed with a different key. Preserve any data you need, uninstall that build, then install the release APK. Do not uninstall simply to work around an unexplained build or lifecycle failure.

## Distribution scope

This workflow publishes a GitHub pre-release for direct sideloading. It is not a Google Play release. Store publication, target-API policy checks and store-listing work are separate tasks.
