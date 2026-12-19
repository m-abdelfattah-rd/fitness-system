# #87 (P0-12) — plan

## Files (3, inside the declared surfaces)

| # | File | Change |
|---|---|---|
| 1 | `app/src/main/java/com/mohammad/sport/ui/Exercises.kt` | `groupFilter` state, chips row (`الكل` + one per group), `visibleExerciseCategories` helper used by the list |
| 2 | `app/src/test/java/com/mohammad/sport/ExerciseFilterTest.kt` | five tests on the helper |
| 3 | `docs/work/87/spec.md`, `docs/work/87/plan.md` | this pair |

## Order of work

1. Write `ExerciseFilterTest` against a helper that does not exist yet → red (compile error is
   the red state for a new function; the test names state the behaviour).
2. Add `visibleExerciseCategories` and route the `LazyColumn` through it.
3. Add the chips row from PR #75 unchanged (tags `exercise-group-filter`, `exercise-group-all`,
   `exercise-group-<key>`), because that diff is already written and reviewed by its author.
4. Push, CI green, review, squash merge, then close #75 as superseded.

## The test that proves each criterion

| Criterion | Test |
|---|---|
| 1 | `noFilterShowsEveryGroupInCatalogOrder` |
| 2 | `oneGroupFilterShowsOnlyThatGroup`, `filterKeepsTheArabicLabelOfTheGroup` |
| 3 | `unknownGroupShowsNothingInsteadOfFallingBackToAll` |
| 4 | `ScreenRendersTest`/`ScreenshotTest` still render the library; the chips carry test tags for a UI test later |
| 5 | the close comment on #75 |

## Risks

- **A keyed `LazyColumn` item can keep a stale scroll position** when the filter changes; the
  list is short and the model already keys items by id, so no extra work in this slice.
- **#75's author is not me.** I reuse its diff but I am the author of this PR, so the review
  must be independent of me (operating model §5.2).
