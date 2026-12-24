# Changelog

All notable SoulKeys changes are documented here.

## 0.0.1 - Initial APK bring-up

- Add a standalone Android APK build pipeline modeled on Neovim Android.
- Fetch the pinned Hacker's Keyboard source and prepare a branded build copy.
- Keep Hacker's Keyboard's five-row compact layout as the default in portrait and landscape.
- Select the upstream Material Dark keyboard view by default.
- Change the installed application identity to `com.soulz3r.soulkeys`.
- Remove the support-library notification dependency from the initial build.
- Disable the legacy alternate-character mini-keyboard popup layer.
- Build and package the existing Android ARM64 dictionary JNI library.
- Add Linux CI that builds, signs, and uploads the APK artifact.

The first APK is an initial bring-up build. It is not the finished custom renderer or a validated public release.
