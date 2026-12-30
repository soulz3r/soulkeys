# Continue the 0.0.9 Contextual Suggestions Milestone

## Required startup

Read `AGENTS.md`, `WORKPLAN.md`, `WORKLOG.md`, `.work/state.json`, and this file. Confirm the active branch is `0.0.9-suggestions`, `VERSION` is `0.0.9`, Android versionCode is `9000`, and `main` plus the original `0.0.9` ref remain untouched.

## Current implementation

The mode-line design is intentionally unchanged. Its existing center `SUGGESTIONS` component displays exactly three equal, independently tappable slots. Contextual source mode prefers pending editor-command hints, otherwise word or next-word predictions. Words-only and Commands-only modes are also available.

The implementation reuses the pinned Hacker's Keyboard `Suggest` engine, adds a small next-word Bigram API preparation module, and includes privacy gates, stale-snapshot validation, source-specific acceptance, custom button rendering shared by the live keyboard and Settings preview, source/style settings, profile/backup persistence and mode-line reset that preserves saved profiles.

Important new modules:
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionSlots.java`
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysModeLineSuggestionRenderer.java`
- `app/src/main/java/org/pocketworkstation/pckeyboard/SoulKeysSettingsModeLineReset.java`
- `scripts/prepare_source/suggestion_engine.py`
- `scripts/prepared_layout_checks/suggestion_settings.py`
- `docs/0.0.9-PLAN.md`

## Next actions

1. Inspect the newest `Source and JVM validation` workflow run for the current `0.0.9-suggestions` head. Earlier runs caught and prompted fixes for the 500-line prepared-layout limit and 420-line Settings controls limit; do not assume the latest run passes.
2. If source validation passes, verify host-JVM tests, upstream source preparation, prepared-layout checks, Android debug APK compile and APK verification in that same run.
3. The user must then run `bash scripts/test-local.sh` on their FreeBSD machine. This is the canonical local gate and builds `build/soulkeys-0.0.9.apk` only after the tests.
4. The user must install the APK on the physical Android device and test word candidates, next-word candidates/casing/bigram learning, pending command hints, stale candidate taps, password/private/terminal suppression, customization, profile switching and backup/restore.
5. Record exact outcomes in `WORKLOG.md`, `.work/state.json` and `WORKPLAN.md`. Do not claim 0.0.9 complete until local and physical-device gates pass.

## Boundaries

- Keep all 0.0.9 work on `0.0.9-suggestions`; do not modify `main` or the original `0.0.9` ref.
- Public version must never exceed `0.1.0`.
- Do not merge, create/alter tags or publish a release without explicit user approval.
- Do not generate an APK from this source connection; the user builds locally.
- Do not claim local FreeBSD or physical-device acceptance unless actually performed.
- Do not wait for CI before continuing independent work; check completed runs when available.
