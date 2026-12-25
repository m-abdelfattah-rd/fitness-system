# #261 — plan

## Files (6)

1. `app/src/androidTest/java/com/mohammad/sport/ScreenTourTest.kt` — 22-screen manifest and the
   gate, hub-first navigation, three new screens.
2. `.github/workflows/screen-tour.yml` — the tour step exits with gradle's status, plus an
   always-on step that fails when a capture is missing.
3. `.github/workflows/apk-proof.yml` — install/launch proof instead of a capture claim.
4. `docs/work/261/spec.md`, `docs/work/261/plan.md`.
5. `team/log.md` — one line.

## Order of work

1. The gate first, selectors untouched: the tour goes red and names the 12 missing screens. That
   red run is the artefact acceptance criterion 5 asks for.
2. Then the selector fix and the three new screens: the same gate goes green at 22/22.
3. `apk-proof` last — it is not on the capture path.

## Which criterion each step proves

| Criterion | Proof |
|---|---|
| 1 | red run: `MISSING …` lines in the report and in the assertion message |
| 2, 3 | green run: `more.png`, `exercise-detail.png`, `exercise-credits.png`, `progress.png` in the artifact |
| 4 | the red run is red through the step exit, and the last step prints `captures present: 10 of 22` |
| 5 | both run ids in the PR body |
| 6 | the apk-proof run on the branch: install + first frame, no screen names |

## Risks

- `performScrollToNode` needs the target inside the lazy list's index; the exercise ids come from
  the bundled `offline-exercises.json`, where `barbell-back-squat` is the first exercise.
- The emulator is slow on a cold boot; every wait in the tour already has a timeout and the new
  steps reuse the same helpers.
- If a screen genuinely cannot be captured the run stays red on purpose: the manifest is the
  contract, and dropping a screen means editing the manifest in the same PR.
