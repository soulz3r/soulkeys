# SoulKeys APK install diagnostic

This small companion app runs a selected APK through Android's public
PackageInstaller session API and displays the returned status code and
EXTRA_STATUS_MESSAGE. It is intended to diagnose the generic “package appears
to be invalid” message without ADB.

## Use

1. Install and open SoulKeys Install Diagnostic.
2. Permit this helper to install apps when Android asks.
3. Tap **Choose SoulKeys APK** and select the exact 0.0.8.9 APK.
4. Complete Android's normal system confirmation screen.
5. Return to the helper and copy or photograph the detailed result.

The helper uses a full-install session and does not uninstall the existing
SoulKeys app or request its data to be cleared. Do not use an uninstall option
from Android Settings while diagnosing.

## Build

The CI workflow builds this helper with the pinned Android API 36 SDK and
publishes it as an Actions artifact. The helper is signed with a temporary
CI-only debug key because it is a separate diagnostic app, not a SoulKeys
update.
