# Agent Instructions

These instructions apply to all work in this repository.

## Source of truth and startup

Before doing any work, read these files in order:

1. `AGENTS.md`
2. `WORKPLAN.md`
3. `WORKLOG.md`
4. `.work/state.json`
5. Any project-specific plan, architecture, contribution, or test documentation relevant to the task.

The user's task list will be added to `WORKPLAN.md). The user's natural-language descriptions are authoritative; translate them into concrete, testable tasks without silently narrowing their intent. Ask for clarification only when an ambiguity blocks safe or correct implementation.

## Branch and repository safety

- The 0.1.0 development target is the active integration branch recorded in `.work/state.json`; it is initially `0.1.0-development`, based on `0.0.8.7`.
- The user explicitly authorizes creating as many internal feature branches as needed for the 0.1.0 effort. Name all such branches with the `0.1.0-` prefix, keep their scope below the 0.1.0 release target, and integrate them into `0.1.0-development` when verified.
- Never create a public version greater than `0.1.0`. Do not bump public version numbers casually; the only intended public release target is `0.1.0`.
- Never merge into `main`, modify `main`, create release tags, publish a release, or alter release publication settings unless the user explicitly authorizes that exact release action.
- Do not overwrite unrelated user changes. Inspect repository status and the current diff before editing.
- Keep commits focused and descriptive. Push only to the authorized active branch.
- Do not modify fetched upstream source or generated build output when project documentation says those are disposable; change the SoulKeys-owned overlay or preparation scripts instead.
- Never claim a build, test, CI run, or physical-device check passed unless it was actually run and its result inspected.
- Do not build, package, download, or provide APKs unless the user explicitly asks.

## Execution loop

When the user supplies the task list:

1. Convert it into an ordered, dependency-aware checklist in `WORKPLAN.md`. Preserve the user's intended scope. Add acceptance criteria and relevant test commands.
2. Set `.work/state.json` to `active`, record the start timestamp, and set the target duration to 12 hours.
3. Work the highest-priority incomplete task. Do not stop after one task or one milestone merely because it is complete.
4. After each meaningful change, run the narrowest relevant tests. At sensible checkpoints, run the broader project verification suite.
5. Audit the complete connected feature surface: runtime behavior, settings/navigation, user-facing labels and guides, persistence and migrations, backups, build/prepared-source integration, documentation, and regression tests where applicable.
6. Update `WORKLOG.md` and `.work/state.json` after every completed task and before any pause. Record exact files, commands, results, commit IDs, blockers, and the next concrete action.
7. Re-read `WORKPLAN.md` after each task and continue with the next incomplete item.
8. If all user-listed tasks are complete before the target duration, do not manufacture pointless changes. Use remaining available execution time for meaningful audits, missing regression coverage, compatibility checks, documentation consistency, and reproducible verification. Record findings. Fix only real, in-scope defects. If no meaningful work remains, report that honestly rather than introducing churn.
9. If blocked, record the exact blocker and continue with independent tasks.
10. Before ending a run, leave a complete checkpoint and a ready-to-copy continuation instruction in `.work/CONTINUE.md`.

## Twelve-hour target and execution limits

The requested target is a 12-hour development window measured from the moment the user supplies the task list and authorizes the run. Treat 12 hours as the desired project-work window, not as permission to exceed platform, tool, account, or session limits.

Repository files preserve state across runs, but they cannot keep a ChatGPT Work session alive, override execution limits, or automatically launch a new Work run. Never claim otherwise. If a run is interrupted or reaches its limit, checkpoint immediately when possible. A later run must resume from the repository state without repeating verified work. Do not claim that the full 12-hour window elapsed unless elapsed time is actually known.

## Quality and reporting

- Prefer small, reviewable changes over broad rewrites.
- Preserve established architecture and compatibility contracts.
- Treat tests as evidence, not as a substitute for manual device acceptance.
- Keep the worklog factual and concise.
- The final report must distinguish implemented, locally tested, CI-tested, and physically device-tested behavior.
- List remaining tasks and blockers explicitly.
