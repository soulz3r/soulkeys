# SoulKeys Work Log

## Current checkpoint

- State: active roadmap, returned to the user's requested branch
- Authorized branch: `0.0.8.8`
- Public version: `0.0.8.7`
- Public version ceiling: `0.1.0`
- Original requested work window: 2026-12-28 00:25:44 to 12:25:44 +06:00
- Current task: `0.1.0-02` mode-line interaction and action architecture
- Next action: run the local FreeBSD verification and complete physical-device acceptance on the exact `.8.8` source before marking this task complete

## 2026-12-28 12:14 +06:00 — returned to 0.0.8.7

- **User direction:** Stop using the separate `0.1.0-development` branch and return to `0.0.8.7`, continuing the 0.1.0 product roadmap.
- **Branch verification:** `0.0.8.7` exists at `669d14dbea1a50c47bb5e65d9ba286eba0638164`. `0.1.0-development` remains at `76afdee43e05779c9fa84a78505615e922267128`. `main` remains at `7641aefebc71881cd62c062c72cb4204a2c575f1`.
- **Changes:** Replaced the placeholder `WORKPLAN.md` on `0.0.8.7` with the full 13-step 0.1.0 roadmap. Updated `.work/state.json` to authorize `0.0.8.7` and resume task `0.1.0-01`.
- **Branch handling:** No merge, deletion, tag, release or change to `main`. The separate `0.1.0-development` branch is left untouched and is no longer the active work branch.
- **Verification:** Read the current workplan, worklog, state, continuation guide, agent instructions and 0.0.8.7 milestone plan from the selected branch before updating. The 0.0.8.7 branch still has public version `0.0.8.7`.
- **Tests/build/device:** No local test, build, APK generation or physical-device test was performed in this branch-switch checkpoint.
- **12-hour target:** The original target end remains 12:25:44 +06:00. The current time is close to that deadline; this does not imply a continuous background process was running.
- **Next:** Continue the baseline audit and roadmap implementation on `0.0.8.7`.

## Verified starting point

- The 0.0.8.7 branch contains the mode-line implementation documented in `docs/0.0.8.7-PLAN.md`.
- The project uses a custom Android source-preparation/build pipeline rather than a conventional Gradle project.
- Do not edit disposable fetched upstream source or generated build output instead of the SoulKeys-owned preparation/overlay sources.
- Keep local PC builds and real-phone testing as the acceptance loop.

## Rules

- Never record an unrun test as passed.
- Never infer physical-device acceptance from a successful build.
- Do not wait for GitHub Actions before continuing independent work.
- Do not generate or provide APKs unless explicitly requested.
- Keep `main` untouched unless the user explicitly authorizes a merge or release operation.

## 2026-12-28 — 0.0.8.8 mode-line interaction checkpoint

- **User direction:** Continue development on branch 0.0.8.8; do not use main, merge or publish a release.
- **Branch:** All implementation changes in this checkpoint are on 0.0.8.8, based on the existing 0.0.8.7 development baseline. The tracked public VERSION remains 0.0.8.7; CI uses an ephemeral 0.0.8.8 build version.
- **Globe behavior:** Tap opens the SoulKeys mode-line settings page. Long-press opens Android's keyboard picker. The globe remains drawn and hit-testable when its optional language label is hidden. Press timing is captured on the real keyboard press callback and cleared on cancellation and input lifecycle transitions.
- **Hit testing:** Suggestion chips reserve the globe region. Globe, suggestion and component action coordinates include the keyboard view's left padding to match canvas drawing.
- **Action architecture:** Added stable component action IDs, per-component tap-action settings, visible tappable pills, runtime dispatch, and reusable action lookup. Actions persist in named profiles and settings backups. Only actions with actual runtime destinations are exposed; the character-panel action remains deferred until a runtime panel exists.
- **Regression coverage:** Added host-JVM tests for action defaults/overrides, reserved components, malformed mappings, action-table resolution and bounded hit targets. Prepared-source checks verify action dispatch, press timing, globe visibility/hit testing, persistence and real action destinations.
- **CI verification:** GitHub Source/JVM workflow run 52244581895 passed on source commit 7d3e531c128e26c554f0136dc8974e498ac49b25, including source validation, host-JVM tests, prepared-source integration, debug APK compilation, APK verification and checksum generation.
- **Not yet verified:** Local FreeBSD build and physical-device interaction, profile/backup round-trip on device, and TalkBack behavior. CI success does not replace those checks.
- **Release state:** No 0.0.8.8 release/tag was created. No changes to main.
- **Next:** Pull 0.0.8.8 on the user's PC, run the local build gate with the ephemeral version override, then test globe tap/hold, suggestion-chip isolation, custom actions, profiles/backup and accessibility on the real phone.
