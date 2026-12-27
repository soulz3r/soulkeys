# SoulKeys Work Log

## Current checkpoint

- State: waiting for user task list
- Authorized branch: `0.0.8.7`
- Requested duration: 12 hours from explicit task-list start
- Started at: not started
- Last updated: 2026-12-28
- Current task: none
- Next action: receive the user's task list, translate it into `WORKPLAN.md`, then begin the run

## Verified starting point

- The active development target is branch `0.0.8.7`.
- Public version in `VERSION`: `0.0.8.7`.
- The 0.0.8.7 mode-line implementation and its latest reported CI build are documented in the conversation history; do not treat historical reports as proof that a new checkout or later changes have been tested.
- Project build and test instructions are in `README.md` and milestone-specific documentation.
- The project uses a custom Android build pipeline, not a Gradle project.
- Do not modify the pinned fetched upstream checkout or generated build tree when the project's preparation workflow is the intended integration point.

## Session history

No autonomous task run has started. Append a dated entry after the user provides tasks and each meaningful work checkpoint.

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
