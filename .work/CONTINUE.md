# Continue the 0.0.9 Contextual Suggestions Milestone

## Required startup

Read `AGENTS.md`, `WORKPLAN.md`, `WORKLOG.md`, `.work/state.json`, and this file. Confirm the active branch is `0.0.9-suggestions`, `VERSION` is `0.0.9`, Android versionCode is `9000`, and `main` plus the original `0.0.9` ref remain untouched.

## Current implementation

The mode-line design is intentionally unchanged. Its existing center `SUGGESTIONS` component displays exactly three equal, independently tappable slots. Contextual source mode prefers pending editor-command hints, otherwise word or next-word predictions. Words-only and Commands-only modes are also available.

The implementation reuses the pinned Hacker's Keyboard `Suggest` engine, adds a small next-word Bigram API preparation module, and includes privacy gates, stale-snapshot validation, source-specific acceptance, fixed three-slot rendering with visible inactive placeholders, custom button rendering shared by the live keyboard and Settings preview, source/style settings, profile/backup persistence and mode-line reset that preserves saved profiles. Active editor command templates route host text reads and mutations through guarded `SoulKeysEditorAdapter` methods. Live mode-line refresh, keyboard geometry and preview use pure preference reads so migration/profile writes stay out of drawing/input hot paths. Saved-profile migration preserves explicit cursor/language settings and supplies missing defaults only.

Important new modules:
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionSlots.java`
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionRenderer.java`
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLineReset.java`
- `scripts/prepare_source/suggestion_engine.py`
- `scripts/prepared_layout_checks/suggestion_settings.py`
- `docs/0.0.9-PLAN.md`

## Signing and release checkpoint — 2026-12-31

The default local build now requires the existing persistent release keystore at `$ANDROID_HOME/keystores/soulkeys-release.jks` (or an explicit `SOULKEYS_KEYSTORE` override), alias `soulkeys`, and the existing passwords in the environment. The build validates the keystore before compilation and never generates a replacement key.

- Signing-fix commit: `bafaf96e0fac161aba29c2a92685326a88a1a0eb`.
- Source/JVM run `52964278855` and CI-only test APK run `52964278826` passed on that commit.
- The CI test artifact uses a separate public development-only key. Do not use it as an update to the release-signed application.
- Current branch head: `b3dae6c7b3ec912ed337ee5a58703497f6e48699`.
- Added `.github/workflows/release-0.0.9.yml`; it will import the persistent release key and compare the produced certificate SHA-256 with the published `v0.0.8.9` APK before creating a pre-release.
- No local FreeBSD build, physical-device acceptance, tag creation or GitHub release has happened.

## Next actions

1. Inspect the Source/JVM and CI build runs for the current head `b3dae6c7b3ec912ed337ee5a58703497f6e48699`.
2. After FreeBSD boots normally, pull `0.0.9-suggestions` and run `bash scripts/test-local.sh` with the existing release keystore and passwords. Do not generate or substitute a key.
3. Compare the resulting APK's signing certificate with the published `v0.0.8.9` APK. The release workflow repeats this check before publication.
4. Complete physical-device acceptance for word and next-word suggestions, command hints, privacy suppression, stale taps, persistence, layouts and accessibility.
5. Only after those gates pass, create and push `v0.0.9`; the prepared workflow publishes the signed GitHub pre-release and checksum.

## Boundaries

- Keep all 0.0.9 work on `0.0.9-suggestions`; do not modify `main` or the original `0.0.9` ref.
- Public version must never exceed `0.1.0`.
- Do not merge, create/alter tags or publish a release without explicit user approval.
- Do not generate an APK from this source connection; the user builds locally.
- Do not claim local FreeBSD or physical-device acceptance unless actually performed.
- Do not wait for CI before continuing independent work; check completed runs when available.


## Local password prompt correction — 2026-12-31

The user ran `./scripts/test-local.sh` on FreeBSD after pulling the signing changes. It reached the signing-key preflight, found the configured keystore path, and stopped because the user had not exported `SOULKEYS_KEYSTORE_PASSWORD`. This was a missing interactive-input path, not a confirmed keystore mismatch.

Commit `a510b5d0d44d98a6524ba2101d3c4e637267ea72` adds hidden prompts via `/dev/tty` for the existing keystore password and key password whenever the corresponding environment variables are empty. CI continues to use protected environment variables. The prompt patch includes a regression assertion and updated release instructions.

Next: fast-forward `0.0.9-suggestions` and rerun `./scripts/test-local.sh`; enter the existing passwords at the prompts. Do not create a new key. If validation fails after entering them, capture only the error text, never the password.