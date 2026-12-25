# #261 (P1) — the screen tour captures every reachable screen, or goes red

**Slice:** one PR, `slice(261): screen-tour captures all 22 reachable screens and fails when one is missing`

## Problem

After #226 moved لوحة / يوميات / أهداف / مساعد / خيارات into the «المزيد» hub, `ScreenTourTest`
still taps `dashboard-tab`, `diary-tab`, `goals-tab`, `assistant-tab` and `settings-tab` straight
from the Today screen. `AppHome` keeps those five behind `more-tab`, so the nodes are not in the
tree when the tour looks for them: the five screens fail, and backup and huawei import fail
downstream of settings because they are only reachable through the settings screen.

Three reachable destinations have no coverage at all: exercise detail (`exercise-detail`),
exercise credits (`exercise-credits`), and progress / النوم والإنجازات (`progress`, opened from
Today by `open-progress`).

None of that surfaces as a failure. `screen-tour.yml` ends its tour step with `exit 0`, so run
50978909930 (#204, main at d1c766d) is green at run level while its own report reads
PASS 11 / FAIL 10 and the artifact holds 10 PNGs.

`apk-proof.yml` carries the same defect in a different shape: it taps «يلا نبدأ» before the year
and height are filled, the button is disabled until both parse, so the app never leaves
onboarding and all 14 of its PNGs are the same first screen (run 50978909979).

## Outcome

One `screen-tour` run captures all 22 reachable screens, and the run is red when any of them is
missing — whether the screen is not reached, an assertion fails, or the PNG is not written.

## Non-goals

- No navigation change. The hub stays where #226 put it; the tour learns to open it.
- No app-code change beyond a testTag if a screen has no stable one (none needed here).
- No new screens, no new app-behaviour tests, no change to the capture mechanism
  (`uiAutomation.takeScreenshot`).
- `apk-proof` does not gain a screen tour of its own; it stops claiming one.

## Acceptance criteria

1. `ScreenTourTest` carries an `expectedScreens` manifest of 22 screen → PNG pairs and fails when
   any entry is not `PASS` or has no PNG on disk; the failure message names what is missing.
2. The tour opens «المزيد» (`more-tab`) before dashboard, diary, goals, assistant and settings,
   and captures the hub itself as a screen.
3. exercise detail, exercise credits and progress are captured.
4. `screen-tour.yml`'s tour step exits with gradle's status, and a separate always-on step fails
   the run when any of the 22 PNGs is missing from the evidence directory.
5. Evidence: a red run on this branch (gate in place, selectors still stale) whose report lists
   the missing screens, then a green run at 22/22.
6. `apk-proof` proves install, launch and first frame, and no longer produces or names screen
   captures.

## Evidence

- Red: the run linked in the PR body — the gate names the missing screens and the last step
  prints `captures present: 10 of 22`.
- Green: the run linked in the PR body — 22 of 22 PNGs in artifact `screen-tour`.
- The 22 screens and their PNG names are the manifest in `ScreenTourTest.kt` and the loop in
  `screen-tour.yml`; both lists are identical.

## Rollback

Revert the PR: the tour goes back to `exit 0` and the old selectors, which is the current
behaviour. Nothing in the app changes, so no data, schema or user-visible surface is involved.
