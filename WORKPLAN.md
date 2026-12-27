# SoulKeys Autonomous Work Plan

## Run configuration

- Repository: `soulz3r/soulkeys`
- Authorized branch: `0.0.8.7`
- Requested work window: 12 hours
- Start condition: the user supplies the task list and explicitly starts the run
- Current state: waiting for the user's task list
- Public app version: do not change unless explicitly requested

The 12-hour duration is a target for the overall work window. It is not enforceable by repository files and does not override ChatGPT Work execution/session limits. If execution is interrupted, resume from `WORKLOG.md` and `.work/state.json`.

## User task list

_No task list has been supplied yet. Do not invent project requirements or begin feature work until the user provides the tasks._

When tasks arrive, rewrite them here as an ordered checklist. Preserve the user's intent, resolve dependencies, and define observable acceptance criteria. If the user describes a broad outcome in informal language, translate it into the concrete implementation work needed across the relevant project surfaces.

## Task queue

- [ ] Await user task list.

## Completion criteria

A task may be marked complete only when:
- Its implementation is present on the authorized branch.
- Relevant automated tests pass, or the exact reason they cannot run is documented.
- Connected settings, navigation, guides, persistence, migrations, backups, build integration, and documentation have been checked where relevant.
- The worklog records the files changed and exact verification results.
- Any physical-device acceptance still required is clearly identified and is not represented as complete.

## After the task queue is empty

Do not stop just because the listed tasks are complete if meaningful work remains within the requested window. Perform a structured, non-destructive audit:

1. Re-run relevant focused and broad test suites.
2. Audit runtime paths and edge cases touched by the work.
3. Check configuration defaults, migration behavior, persistence, and backup/restore.
4. Check Settings navigation, help text, guides, labels, and documentation consistency.
5. Check prepared-source/build integration and CI configuration.
6. Review privacy, restricted editor behavior, accessibility, performance, and compatibility for affected features.
7. Add regression tests for real uncovered defects.
8. Fix only verified, in-scope issues. Do not create arbitrary features, cosmetic churn, or unnecessary refactors to consume time.
9. If no meaningful work remains, record that the queue and audit are complete. Do not pretend to be busy or claim a 12-hour duration that did not occur.

## Release and device restrictions

- Do not merge to `main`, tag, publish, or change public version without explicit approval.
- Do not build or distribute APKs unless explicitly requested.
- Physical-device acceptance belongs to the user unless an actual device-testing facility is available and used. Record it as pending otherwise.
