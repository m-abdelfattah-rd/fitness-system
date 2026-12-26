---
name: feature-completion-ledger
description: Use when asked what is left, when a feature is "almost done", or before planning a release: one row per unfinished slice with its owner surface, its blocking evidence and its next action, checked against the live repo instead of against memory.
---

# The completion ledger

## When to use
- Someone asks "how much is left" or "what is blocking the release".
- Starting a work session on a half-built feature.
- A report claims a feature is done and you need to check.
- Before writing release notes (release-notes-and-changelog).

**Not for**: triaging open pull requests (open-pr-triage), or the final definition of done (definition-of-done).

## The state this skill exists to fix
On main, several features are half-built and each has a different shape of missing piece:
- **Burned calories**: `domain/ExerciseCalories.kt` and `repository.burnedToday(...)` exist and the assistant snapshot reads a burn, but the surfaces that should show it (Today, Dashboard, Diary, Goals) and the logging entry point were handoffs (#98-#101) that never landed.
- **Workout logging**: `WorkoutDao`, `AppDb.workoutDao()` and `WorkoutRepository` are wired, `ui/screens/LogWorkoutScreen.kt` exists, but the flow has no test that proves a set reaches the database from the screen.
- **Assistant**: `domain/Assistant.kt` builds a snapshot from real data; #92 and #219 are open, so the assistant is not on main beyond routing.
- **Exercise filter**: #75 open, with a handoff issue.
- **Docs from the MFP stream**: #113 and #66 open.
A ledger that says "done / not done" per feature, with the evidence that decides it, is the only way to stop re-litigating this every session.

## The rule
Every row has: the user-visible outcome, the code that exists, the code that does not, the evidence that would close it, and one next action. A row is only "done" when its evidence exists in the repo or in a run. No row says "mostly".

## Steps
1. Build the ledger from the live repo, not from a previous report:
       git log --oneline -30
       ls app/src/main/java/com/mohammad/sport/ui app/src/main/java/com/mohammad/sport/ui/screens
       grep -rn "TODO\|FIXME\|not built yet\|not implemented" app/src/main --include=*.kt | head -30
2. Cross-check with the open work that carries the missing pieces: `gh pr list --state open` or the PR list in the browser. As of 23 Dec: #33, #61, #66, #75, #92, #105, #113, #117, #219, #229, #246.
3. Write one row per feature:
       | Outcome | Exists | Missing | Closing evidence | Next action |
       | Burned calories on Today | ExerciseCalories + burnedToday | the burned line on the four surfaces, the log entry point | render or device capture showing the line, plus a test asserting the number | wire the budget hook (#98) then the line (#99) |
4. For each row, name the single test or artifact that would close it. If you cannot name one, the row is not understood yet.
5. Order rows by what unblocks the release, not by what is interesting. Device install and a fail-closed gate outrank a new chart.
6. Re-check each row against the repo before repeating it. A row copied from an older report is a hypothesis: `FEATURES.md` was written at `1ba488f` and the repo has moved since.
7. Keep the ledger in one file the team reads (`docs/process/ledger.md`), one line per row in the PR that changes it.

## Failure modes this prevents
- "Almost done" repeated for a week because the missing piece was never named.
- Two people building the same surface from two open PRs.
- A release planned from memory of what landed.
- A feature marked done because its domain object has tests (see tested-logic-wiring-audit).

## Evidence required before done
- The ledger with one row per feature, and the file path.
- For each "done" row: the test name, run id, render or capture that proves it.
- For each "not done" row: the next action and the PR or issue that carries it.
- The date and commit the ledger was built from.

## Relation to the existing library
- Extends .github/skills/process/android-feature-implementation and .github/skills/process/planning-and-task-breakdown: they cover implementing and breaking down a feature; **this skill wins** on the standing picture of what is unfinished in this repo. Use theirs for the shape of a single feature's work.
- Extends .github/skills/process/incremental-implementation for sequencing.
