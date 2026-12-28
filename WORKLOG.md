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

## 2026-12-28 — individual-key mode-line and real row geometry

- **User direction:** The mode-line must be a real row of individual tappable keys, match normal key height by default, grow when configured, and use genuinely distinct animated design presets.
- **Component-key architecture:** The seventh row uses fourteen independent Android key objects and distinct component keycodes. Rendering, pressed state, labels, action dispatch and accessibility hints are attached to each real key. The old single-wide-key/x-coordinate overlay approach is no longer the interaction architecture.
- **Actual row placement:** Moved the generated mode-line row to the bottom of Compact Terminal, full Terminal, Standard QWERTY, Terminal symbols, Standard symbols, and function-layer resources. Each layout now preserves its own normal keyboard rows and appends the mode-line as the seventh/last row.
- **Height behavior:** The 100% baseline is the normal keyboard row height. The user-controlled scale supports 100–180%. The row-height setting rebuilds the keyboard; the keyboard model recalculates its total measured height so larger keycaps are not clipped. The mode-line's touch geometry is invalidated only when component key geometry changes.
- **Full Terminal parity:** Added `kbd_full_seventh.xml` and switched full Terminal mode to that resource. Prepared-source checks require the full Terminal base/variant pair and fourteen-key bottom row.
- **Preset gallery:** The 27-preset catalogue uses different component arrangements, palettes, shapes, surfaces, typefaces, dimensions and animations. Preset cards display miniature independent keycaps and descriptive names; the live preview row baseline was increased to reflect real keycap height.
- **Action system:** Component tap actions are configurable and dispatched by component keycode. Globe tap/hold and completion-chip execution keep dedicated handlers. Per-key accessibility hints describe the actual action.
- **Validation structure:** Split mode-line visual/preset checks into `scripts/prepared_layout_checks/mode_line_assets.py`; the general layout check is now within the repository's module size limit. The prepared-layout runner and repository structure guard both require the new module.
- **CI:** Source/JVM workflow run `52257071081` completed successfully on commit `99f67bd58b63b77e313b29aa6579c7c3833d44f0`. It passed source validation, host-JVM tests, prepared-source integration, Android debug APK compilation, APK verification, checksum generation and artifact upload.
- **Branch/version:** Active branch `0.0.8.8`; tracked `VERSION` remains `0.0.8.7` and CI uses an ephemeral `0.0.8.8` build version. `main` remains at `7641aefebc71881cd62c062c72cb4204a2c575f1`. No tag or release was created.
- **Not yet verified:** Local FreeBSD build and real-phone acceptance, including keypress hit behavior at multiple row heights, profile/backup round-trip, animation smoothness, restricted fields and TalkBack. CI success does not replace device acceptance.
- **Next:** Pull the current `.8.8` branch on the user's PC, run the local build gate with the temporary version file, then test the actual bottom-row keys at 100%, 120%, 150% and 180%, all layouts, custom actions, presets and accessibility.
