# Continue the SoulKeys Work Run

Use this file when starting a later ChatGPT Work run for the same task window.

## Required startup

Read, in order:

1. `AGENTS.md`
2. `WORKPLAN.md`
3. `WORKLOG.md`
4. `.work/state.json`

Confirm the current branch is the authorized branch in `.work/state.json`. Inspect the current repository status and latest commits before editing.

## Continuation instruction

Continue the existing SoulKeys task window. Do not restart completed work.

Use `WORKPLAN.md` as the task queue and `WORKLOG.md` plus `.work/state.json` as the persistent checkpoint. Resume the first incomplete, unblocked task. Verify the repository state rather than assuming the previous run's final operation succeeded.

After each meaningful task:
- Run the relevant tests and record exact results.
- Update the task checklist.
- Update `WORKLOG.md` and `.work/state.json`.
- Commit and push only to the authorized branch when appropriate.
- Continue with the next incomplete task.

If the listed tasks are complete, perform only meaningful, in-scope audits and fixes. Do not invent work merely to fill time.

The target duration is 12 hours from the original `started_at` timestamp, not 12 hours per continuation. Respect all platform and execution limits. These files cannot trigger a new Work run; a person or external orchestrator must start it.
