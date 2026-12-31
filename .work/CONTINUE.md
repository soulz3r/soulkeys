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

## Signing and install-candidate checkpoint — 2026-12-31

The normal build requires the existing persistent release keystore, validates alias `soulkeys`, prompts securely for local passwords when not supplied through protected environment variables, and never creates a replacement key.

- Signing fix: commit `bafaf96e0fac161aba29c2a92685326a88a1a0eb`; executable modes restored in `ccf71a115bd9d40ec17e9a3ed039a849a4cd5940`.
- Local password prompt correction: `a510b5d0d44d98a6524ba2101d3c4e637267ea72`.
- Actual release candidate: GitHub pre-release `v0.0.9-rc.1`, https://github.com/soulz3r/soulkeys/releases/tag/v0.0.9-rc.1.
- Candidate source commit: `9e9fd4e26eb1c09b25f73e2897b02777999c2897`; release workflow run `52972575915` passed and uploaded the signed APK plus SHA256SUMS.
- Candidate: `com.soulz3r.soulkeys`, versionName `0.0.9`, versionCode `9000`, SHA-256 `51248ce210a62a59893505767af80466c81601b32338711793224847ac68a346`.
- Signing diagnostic: `v0.0.8.7`, published `v0.0.8.9`, and the new `v0.0.9-rc.1` APK all use certificate SHA-256 `5c7e793491dad844c6bcadd5f99f07fd2891fa3a9a5225c29f89bc250522eb27`. Signing mismatch is ruled out for the published 0.0.8.9 artifact.
- The existing stable/latest release page had only `v0.0.8.9`; no `v0.0.9` release existed. The newly published RC is a different, higher-version APK.
- Source/JVM run `52972575701` and CI test APK run `52972575700` passed on the same source commit.
- No physical-device install test has yet been performed. The user prefers no ADB; the next step is manually installing this exact RC on the Realme C71.

## Next actions

1. Download `soulkeys-0.0.9.apk` from the `v0.0.9-rc.1` release page above, not the old `v0.0.8.9` Latest release.
2. Verify the download against the adjacent `SHA256SUMS` file if desired.
3. Install the RC normally on Android without opening an ADB session. Do not uninstall the existing app first.
4. If Android still rejects this exact candidate, record the exact package-installer error/details before any more builds; certificate mismatch and versionCode downgrade from 0.0.8.9 have been addressed/ruled out for this candidate.
5. After installation succeeds, complete physical-device acceptance for contextual suggestions, privacy, persistence, layouts and accessibility before the 0.1.0 stable release.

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