# #96 (P0-13) — plan

## Files (5, inside the declared surfaces)

| # | File | Change |
|---|---|---|
| 1 | `app/src/main/assets/egypt-food-offline.json` | five `recipe_estimate` rows, `count` 235→240, `dataset_version` 2026-12-17.1→2026-12-19.1 (one line, the file is minified) |
| 2 | `app/src/test/java/com/mohammad/sport/FoodScoreboardTest.kt` | fixture 60→63 queries, three expectations re-pointed at the new rows, `FLOOR` 81.0→88.9, doc comment |
| 3 | `app/src/test/java/com/mohammad/sport/FoodDatasetMigrationTest.kt` | catalog row count 235→240 in the two assertions that read the real asset |
| 4 | `app/src/main/assets/egypt-food-attribution.md` | header 235→240 and the version; one line saying the five new rows are JSON-only pending the review CSV |
| 5 | `docs/work/96/spec.md`, `docs/work/96/plan.md` | this artefact pair |

## Order of work

1. Measure the fixture on current `main` with the exact replica → 51/60 = 85.0%, nine misses.
2. Read the two FDC records that were not already in the catalog (170440, 170000).
3. Build the five rows from published component values (script kept out of the repo; the
   weights are written into each row's `note_ar` so the arithmetic is checkable).
4. Update the fixture: re-point `رز بشعرية`, `بطاطس مقلية`, `بطاطا مقلية`; add `حواوشي`,
   `كفتة`, `سلطة`.
5. Re-measure → 56/63 = 88.9%. Set `FLOOR = 88.9`.
6. Bump `count` and `dataset_version`; update the two migration assertions and the
   attribution header.
7. Push, CI green on the head, independent review, squash merge.

## The test that proves each criterion

| Criterion | Proof |
|---|---|
| 1 | `FoodScoreboardTest.egyptianScoreboard` — asserts `pct >= 88.9`; red if the floor is raised without the rows |
| 2 | `FoodDatasetMigrationTest.catalogHasSourceLabelsAndBackupsKeepPinnedNutrition` — `assertEquals(240, catalog.foods.size)`; `FoodCatalog.read` itself rejects a count/rows/id mismatch |
| 3 | the same test (`sourceLabel` non-blank for every row) plus the row bodies in the diff; `FoodCatalog.read` rejects a non-positive portion or a non-finite macro |
| 4 | the scoreboard fixture lines for the five names |
| 5 | `assertEquals("2026-12-19.1", db.foodDatasetDao().get()?.version)` is not in the test today; the version is asserted through `catalog.version` round-trips, and the migration test fails if the count and the asset disagree |

## Red evidence

The fixture with the three re-pointed expectations and the three added queries fails against
the catalog before the rows exist: `رز بشعرية`, `بطاطس مقلية`, `بطاطا مقلية`, `حواوشي`,
`كفتة`, `سلطة` are six misses and the accuracy is 50/63 = 79.4%, below any floor. The replica
output for that state is in the PR body.

## Risks

- **The replica could disagree with the Kotlin run.** CI is the authority; if the printed
  `SCOREBOARD accuracy` differs from 88.9 the floor moves to the printed number in a second
  commit and this plan records it.
- **Recipe weights are a reference, not a measurement.** Each `note_ar` says so, and the
  portion is a defined weighed amount rather than a household guess.
- **Frying oil is the biggest lever** in `بطاطس مقلية`; the note states the 10 g per 100 g
  assumption and what moves it.
