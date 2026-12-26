# Releasing SoulKeys 0.0.7

SoulKeys 0.0.7 is a GitHub pre-release for direct APK sideloading. It is not a Google Play release.

The release tag triggers `.github/workflows/release-0.0.7.yml`. The workflow rebuilds the APK from the tagged source with the persistent release keystore, verifies its signature and alignment, creates `SHA256SUMS`, and publishes both files.

Do not create or push `v0.0.7` until the physical-device checklist passes. A green CI build does not prove that the Android input method behaves correctly on a real phone.

## 1. Physical-device validation

Install the latest 0.0.7 preview APK and check:

- Verify the main bottom row is Ctrl, Space, Alt. The permanent Fn key and dedicated main-layer arrows must not appear.
- Tap Shift once and type a printable character. Verify one-shot Shift is consumed after that character.
- Double-tap Shift within Android's double-tap timeout to lock Caps Lock, then tap Shift to unlock it. A second tap outside the timeout must not lock Caps Lock.
- Verify Ctrl and Alt still send real modifier events to the focused application.
- Exercise keycap shape, fill, custom fill color and shadow. Verify primary labels and Shift hints respond independently to font, weight, color, alignment, opacity, scale and position.
- Exercise Shift, keypress and character-preview animation styles, speed and reduced-motion behavior.
- In the default compact mode-line layout, verify the Unicode editor identity and status appear inside the Space key. Tap Space repeatedly and confirm every tap inserts exactly one ordinary space.
- Switch to the seventh-row mode-line option. Verify the status row appears at the top, the normal Space key still works, and the layout does not clip or make the typing keys uncomfortably small.
- Switch between compact and seventh-row mode lines while the keyboard is open. Verify the layout changes immediately and the correct editor status remains visible.
- Change themes and verify the mode-line panel, accent block, text and Standard `>_` mark remain legible.
- In Emacs mode, verify the GNU Emacs logo appears without a colored badge or background behind the logo. Standard mode must use the SoulKeys `>_` mark. Vim is not enabled in 0.0.7.
- Exercise status transitions: ready, pending prefix, search/reverse search, mark, numeric argument, quoted insertion, terminal-owned and protected-field states. Verify line/column refreshes when the cursor moves and long text truncates without overlap.
- Press C-x and verify the next-key hints are dynamically derived from active bindings, aligned to the right and visibly faded. Add/remove a custom C-x binding and verify the hints update. Press C-g and let the prefix time out to verify the hints disappear.
- Press C-h b and verify the scrollable binding reference lists the active preset and custom commands.
- Verify tapping the status display does not insert text, trigger a command or steal focus.
- Verify the Space key retains its normal pressed feedback, sound and haptic behavior while displaying the compact status line.
- Test Emacs editing: C-a/e/b/f/p/n, C-v/M-v, M-b/f/a/e/{/}, C-d, C-k with positive and negative numeric arguments, C-u, M-- and M-digit arguments, C-w region kill, M-w region copy, C-y/M-y kill-ring rotation, C-q quoted insertion, C-o, C-j, C-m/C-Enter, C-i/C-Tab, M-d, M-Backspace, C-x C-u/C-l/C-o/C-t, C-h b and M-g g.
- Test C-w in at least three different editor implementations: select text with the app's native selection handles and kill it; then set the Emacs mark with C-Space, move the cursor, and kill the marked region. Verify C-w is not expected to delete a word when no region is active; M-Backspace and M-d are the word-kill commands.
- Test editor commands in fields with and without IME_FLAG_NO_PERSONALIZED_LEARNING. Verify password fields block editor commands, no-personalized-learning fields never expose surrounding/selected text to SoulKeys, and safe selection deletion still works.
- Test both the on-screen Ctrl key and an attached hardware keyboard's Ctrl/Alt chords where available. Hold C-f, C-b, M-f and M-b to verify hardware key repeat; test Backspace, Delete, Enter, Tab, Space, arrows, Home, End, PageUp and PageDown through the shared chord resolver. Include at least one editor that returns null from getSelectedText() while still reporting a selection.
- Customize an Emacs keymap, create a conflicting mapping and verify the conflict is reported. Reset to the preset and verify the mapping is restored.
- Test the built-in C-x and C-h prefixes, the 1.5-second timeout, and cancellation with Ctrl+G. Add a custom C-c sequence, verify that C-c then shows its available next keys, and remove the mapping to confirm the unused reserved prefix no longer appears.
- Test incremental search, mark and region behavior in supported host editors.
- In terminal fields, verify canonical Ctrl/Meta sequences are forwarded to the terminal before any text read. Verify terminal history remains terminal-owned.
- Test password and private fields. Custom commands must not inspect surrounding text or alter protected content.
- Verify undo/redo is available only when the host explicitly advertises support.
- Save and apply a profile containing each mode-line layout and a customized keymap. Export and restore a settings backup and verify both the selected layout and keymap persist.
- Open and dismiss the keyboard repeatedly in multiple apps and text fields. Switch apps, rotate the phone and reopen the IME without stale state or unexpected dismissal.
- Change repeat start delay and repeat interval. Hold printable keys and verify the selected repeat behavior.
- Test event-specific sounds for characters, Space, Delete, Enter and modifiers. Check master mute, sound selection and volume.
- Test haptics independently from sound and animation.
- Check Minimal, Soft and Terminal Contrast presets. Restart the app and verify choices persist.
- For an in-place upgrade test, use a local build signed with the same persistent release keystore described below. Branch CI preview artifacts are not guaranteed to use that certificate. Otherwise uninstall the previous differently signed build before installing the preview APK.

## 2. Prepare and validate the branch

Run these commands from the project checkout:

    cd ~/Projects/soulkeys
    git fetch --prune origin
    git switch 0.0.7
    git pull --ff-only origin 0.0.7
    test "$(git branch --show-current)" = "0.0.7"
    test "$(scripts/version.sh --name)" = "0.0.7"
    test "$(scripts/version.sh --code)" = "7"
    test "$(scripts/version.sh --tag)" = "v0.0.7"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.7 >/dev/null

Run the local source checks and build:

    bash -n build.sh setup.sh scripts/fetch-upstream.sh scripts/version.sh scripts/test-foundation.sh
    python3 -m py_compile scripts/prepare-source.py scripts/soulkeys_motion.py scripts/soulkeys_sound.py scripts/test-prepared-layout.py
    bash scripts/test-foundation.sh
    ./build.sh --no-serve
    python3 scripts/test-prepared-layout.py

Install the generated preview APK:

    adb devices
    adb install -r build/soulkeys-0.0.7.apk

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

The release workflow is committed on the 0.0.7 branch. Pushing `v0.0.7` from that branch triggers the workflow from the tagged commit; merging the branch into `main` is not required for the tag-push workflow.

The latest 0.0.7 branch CI must be green, the working tree must be clean, the device checklist must pass, and the signing secret names must be present before tagging.

    gh run list --repo soulz3r/soulkeys --branch 0.0.7 --limit 10
    test "$(git branch --show-current)" = "0.0.7"
    test "$(scripts/version.sh --tag)" = "v0.0.7"
    test -z "$(git status --porcelain)"
    ! git rev-parse -q --verify refs/tags/v0.0.7 >/dev/null
    git tag -a v0.0.7 -m "SoulKeys 0.0.7"
    git push origin v0.0.7

Pushing the tag starts the release workflow. Watch it and inspect the published release:

    gh run list --repo soulz3r/soulkeys --workflow release-0.0.7.yml --limit 5
    gh run watch RUN_ID --repo soulz3r/soulkeys --exit-status
    gh release view v0.0.7 --repo soulz3r/soulkeys

Replace `RUN_ID` with the ID printed by the first command. If the release workflow fails, fix the cause and rerun that workflow. Do not move or recreate the tag to work around a failed run.

## 5. Download and verify the release

    mkdir -p release-download
    gh release download v0.0.7 --repo soulz3r/soulkeys --dir release-download
    cd release-download
    if command -v sha256sum >/dev/null 2>&1; then
      sha256sum -c SHA256SUMS
    else
      sha256 -c SHA256SUMS
    fi
    adb install -r soulkeys-0.0.7.apk

If Android reports `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app was signed with a different key. Preserve any data you need, uninstall only that differently signed build, then install the release APK.

## Distribution scope

This workflow publishes a GitHub pre-release for direct sideloading. Google Play publication, store listing preparation and store-policy checks are separate work.
