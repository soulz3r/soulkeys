# Continue the 0.0.8.9 Whole-Keyboard Audit

## Required startup

Read in order:
1. `AGENTS.md`
2. `WORKPLAN.md`
3. `WORKLOG.md`
4. `.work/state.json`

Confirm the branch is `0.0.8.9`, VERSION matches `0.0.8.9`, and inspect the latest branch head and changed paths before editing.

## Current task

Continue `0.0.8.9-whole-keyboard-consistency-audit` from the first incomplete item in WORKPLAN. The requested scope is the entire connected keyboard customization and actual keyboard experience, not a screenshot or isolated UI fix.

First fix the popup auto-width defect recorded in WORKLOG: automatic character-preview popup width must derive from its own text and surface padding, not the pressed physical key width. Add a testable pure geometry contract and prepared-source checks. Then proceed through keycap geometry, press state/animation, popup edge placement, preview parity, all customization controls, profiles/backup/migrations, all layouts/orientations, accessibility, performance and full local verification.

After each meaningful task:
- Run the narrowest relevant checks available and record exact commands/results.
- Update WORKPLAN.md, WORKLOG.md and .work/state.json.
- Commit and push only to `0.0.8.9` where appropriate.
- Continue to the next incomplete checklist item.

## Boundaries

Do not modify `main`, switch branches, create worktrees, change VERSION, create/alter tags, publish releases, or generate APKs. Do not claim local/Android/device tests passed unless actually run. Physical Realme C71 acceptance is not available via this source connection and must remain explicitly unverified until the user tests it.

The 12-hour target is a work window, not a promise of background execution. These files cannot keep a session alive or launch a later run.
