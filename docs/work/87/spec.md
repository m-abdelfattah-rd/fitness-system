# #87 (P0-12) — muscle-group filter in the exercise library

**Slice:** one PR, `slice(87): muscle-group filter in the exercise library`
**Priority:** P0 (the library lists every group stacked, with no way to narrow it)

## Problem

`ExerciseLibraryContent` renders every category one after another and offers no filter. The
older `ExercisesLibraryScreen` had muscle-group chips; the current screen lost them. PR #75
(`sw/exercise-group-filter`, 59 additions in `Exercises.kt`) adds the chips but has been
blocked since it was opened: the `swarm-scope` guard reads `docs/swarm/owners.tsv` from
`origin/main` and refuses `ui/Exercises.kt` from a non-`muse-3` branch, so its build job never
ran. #87 is the handoff that asks for the change to be applied by whoever owns the path.

## Outcome

The library has a row of chips — الكل plus one per muscle group — and choosing one shows only
that group. The filter predicate is a pure function with its own test, so the behaviour is
checkable without a device.

## Non-goals

- No change to the exercise asset, the catalog loader or the detail screen.
- No new dependency; `FilterChip` is already in Material3.
- Not touching `docs/swarm/*` or the guard itself (that is the operating-model migration).

## Acceptance criteria

1. `visibleExerciseCategories(categories, null)` returns every group in catalog order.
2. `visibleExerciseCategories(categories, key)` returns exactly that group with its Arabic label.
3. An unknown key returns an empty list, not the full catalog.
4. The screen shows `الكل` plus one chip per group, each tagged `exercise-group-<key>`, and only
   the selected group's heading and exercises render.
5. PR #75 is closed as superseded once this lands.

## Evidence

- `ExerciseFilterTest`: five tests, red before the helper exists.
- CI `android` green on the head (the Compose screen compiles and the existing
  `ScreenRendersTest` still renders the library).
- Screenshot of the chips row from the Roborazzi render if the test harness captures it.

## Rollback

Revert the single commit: the helper and the chips row go away and the library renders as it
does today. No schema, no data, no stored state.
