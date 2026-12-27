# Android platform compatibility

This document records the actual build and test boundaries. It is intentionally explicit so a successful Java build is not mistaken for proof of compatibility with every modern Android version or device ABI.

## Current build contract

- Minimum Android API: 21.
- Target Android API: 28.
- Compile Android API: 36.
- Packaged native ABI: `arm64-v8a` only.
- Native library: SoulKeys' JNI dictionary library, compiled for the selected ABI.
- CI: source preparation, generated-source checks and host-JVM regression tests. CI does not assemble, sign or publish an APK.
- Local acceptance: the developer runs `./setup.sh` and `./scripts/test-local.sh`, then installs and tests the resulting APK on the target phone.

## Known compatibility debt

Targeting API 28 preserves legacy Android behavior, but it is not a modern target-SDK compatibility claim. Raising it changes platform behavior and must be treated as a dedicated migration, not a version-number edit. In particular, validate edge-to-edge/insets, IME window sizing, system-bar handling, keyboard picker integration, activity back navigation, and Settings behavior on Android 15/16 before changing `TARGET_API`.

The current APK is ARM64-only. The x86 emulator Settings smoke test intentionally removes native libraries from a temporary copy; that verifies Java-only Settings navigation and must not be counted as full IME/native integration coverage.

## Required migration acceptance

Before a future target-SDK or ABI expansion is considered complete:

1. Compile and install a locally built APK on the user's physical Android device without uninstalling the existing app or changing its signing identity.
2. Verify keyboard enable/select lifecycle and IME window dimensions in portrait and landscape.
3. Verify edge-to-edge insets, navigation-bar contrast, gesture navigation and back handling.
4. Exercise soft modifiers, hardware modifiers, repeat, cancellation, search, regions, Unicode edits and terminal forwarding.
5. Test password and no-personalized-learning fields, plus representative editors with limited `InputConnection` support.
6. Verify ARM64 native loading. For any added ABI, build and run its native library rather than stripping it from the test package.
7. Record Android version, device, ABI, editor and tested behavior in the release acceptance checklist.

Until those checks pass, keep API 28 and ARM64-only explicitly documented rather than pretending the app is already validated against a newer platform contract.
