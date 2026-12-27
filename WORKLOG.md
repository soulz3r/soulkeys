# SoulKeys Work Log

## Current checkpoint

- **State:** 0.1.0 product work window started; initial repository audit is next.
- **Integration branch:** `0.1.0-development`
- **Baseline branch:** `0.0.8.7`
- **Public release target/ceiling:** `0.1.0`
- **Requested duration:** 12 hours
- **Window start:** 2026-12-28 00:25:44 +06:00
- **Target end:** 2026-12-28 12:25:44 +06:00
- **APK size ceiling:** 50 MiB (52,428,800 bytes)
- **Current task:** `0.1.0-01` — full product and architecture audit
- **Next action:** inspect the repository structure, current implementation, docs, tests, and build pipeline; create a feature matrix and dependency-aware execution queue.

## User's 0.1.0 product direction

The user wants a complete, polished, feature-rich Android keyboard by public version 0.1.0, with no public version beyond 0.1.0. The requested feature scope is recorded in `WORKPLAN.md`, including:
- Deep mode-line customization, presets inspired by established editors, functional clickable controls, globe tap/long-press behavior, animations, and optional loadable pets.
- Improved Standard QWERTY keyboard and extensive user customization.
- Emoji/Unicode browser, pinning/favorites, and terminal-layout access.
- Real copy/cut/paste and clipboard experience.
- Offline dictionary and completion/autocomplete in Standard and Terminal layouts.
- A polished, expanded, organized Settings app.
- Release hardening, privacy, tests, docs, and an APK no larger than 50 MiB.

The user's 500,000-line request is treated as a desire for a substantial product, not a literal code-volume target. Do not create filler, duplicate code, or generated bulk.

## Repository setup and branch history

- Created `0.1.0-development` from `0.0.8.7`.
- Updated `AGENTS.md` to allow scoped `0.1.0-*` feature branches, preserve `main`, and enforce the public version ceiling.
- Replaced the starter work plan with the comprehensive 0.1.0 feature plan.
- This log and machine-readable state are being updated on `0.1.0-development`.
- `main` remains untouched. The public version has not been changed.

## Session entries

### 2026-12-28 00:25:44 +06:00 — 0.1.0 task intake and planning

- **Task:** Translate the user's product brief into an actionable 0.1.0 roadmap.
- **Changes:** Created `0.1.0-development`; updated `AGENTS.md` and `WORKPLAN.md`; set the requested 12-hour window and 50 MiB APK ceiling.
- **Verification:** The new branch was created from `0.0.8.7`; repository files were fetched from the new branch before updating. Further verification is pending.
- **CI:** Not run. Do not wait for CI before proceeding with independent work.
- **Device:** No physical-device testing performed.
- **Commit:** See branch history for the planning commits.
- **Blockers:** A 12-hour uninterrupted ChatGPT Work run or automatic relaunch cannot be guaranteed by this environment. Repository checkpoints support manual continuation.
- **Next:** Complete repository and architecture audit, then implement in dependency order.

## Entry template

### YYYY-MM-DD HH:MM TZ — checkpoint title

- **Task:** What was being implemented or audited.
- **Changes:** Exact files and behavior changed.
- **Verification:** Exact commands run and their actual results.
- **CI:** Workflow/run URL and status, if applicable.
- **Device:** Actual physical-device checks performed, or explicitly pending.
- **Commit:** Commit SHA and branch.
- **Blockers:** Exact unresolved issue, or none.
- **Next:** One concrete next action.

## Rules

- Never record an unrun test as passed.
- Never infer physical-device acceptance from a successful build.
- Record failed commands and meaningful warnings, not only successes.
- Keep the latest checkpoint at the top of this file.
- Before pausing or ending a run, update this file and `.work/state.json`.
