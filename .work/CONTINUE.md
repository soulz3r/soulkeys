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

## Next actions

1. The latest Source/JVM validation passed at code commit `d72fc56c3847888ccb236446251be2ac08cbec3e` (run `52770752711`), including host-JVM tests, prepared-source integration, Android debug APK build and APK verification. Re-run this gate after any further source change.
2. The user must run `bash scripts/test-local.sh` on their FreeBSD machine. This is the canonical local gate and builds `build/soulkeys-0.0.9.apk` only after the tests.
3. Install that exact local APK on the physical Android device and test word candidates, next-word candidates/casing/bigram learning, sentence boundaries, pending command hints, stale candidate taps, password/private/terminal suppression, fixed inactive empty slots, customization, profile switching and backup/restore.
4. Also test portrait/landscape, rapid press/release/cancel, keyboard switching, TalkBack, narrow widths and high display/font scaling.
5. Record exact local/device outcomes in `WORKLOG.md`, `.work/state.json` and `WORKPLAN.md`. Do not tag or publish until local and physical-device gates pass.

## Boundaries

- Keep all 0.0.9 work on `0.0.9-suggestions`; do not modify `main` or the original `0.0.9` ref.
- Public version must never exceed `0.1.0`.
- Do not merge, create/alter tags or publish a release without explicit user approval.
- Do not generate an APK from this source connection; the user builds locally.
- Do not claim local FreeBSD or physical-device acceptance unless actually performed.
- Do not wait for CI before continuing independent work; check completed runs when available.
