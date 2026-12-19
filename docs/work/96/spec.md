# #96 (P0-13) — scoreboard floor and the five missing catalog foods

**Slice:** one PR, `slice(96): scoreboard floor and five missing foods`
**Priority:** P0 (user-visible: a food he types today returns nothing or the wrong row)

## Problem

1. `FoodScoreboardTest.FLOOR` is `81.0`. The number was written against the catalog and
   ranking of `2249d32e`. Ranking changed in #108 and the parser in #102, so the floor no
   longer states what the suite actually guarantees: the same fixture now scores
   **51/60 = 85.0%**. A floor below the truth lets a regression pass unnoticed.
2. `docs/food/audit.md` names five Egyptian foods that have no catalog row at all, so the
   parser cannot answer them: **حواوشي، بطاطس مقلية، رز بشعرية، كفتة، سلطة**. Two of them
   are already scored in the fixture (`بطاطس مقلية`, `بطاطا مقلية`) and fail on every run;
   the other three were left out of the fixture because there was nothing to match.
   The fixture also expected `fdc:170440` for fried potatoes, and that FDC record is
   *boiled* potato flesh, not fries — a wrong expectation, not a missing row.

## Outcome

The scoreboard floor is the measured accuracy of its own fixture on `main`, and the five
named foods resolve to their own catalog rows, from published sources, with no invented
numbers.

## Non-goals

- No change to `FoodParser` or the ranking (that is #93/#25 territory).
- No new dependency, no network, no UI change.
- Not regenerating `egypt-food-review.csv`; the five new rows are JSON-only for now and the
  attribution file says so.

## Acceptance criteria

1. `FoodScoreboardTest` runs 63 queries and asserts `pct >= FLOOR` with `FLOOR = 88.9`,
   the accuracy this fixture scores with the new rows. Before this slice the same fixture
   scores 51/60 = 85.0% (floor 81.0).
2. `egypt-food-offline.json` carries five new rows — `eg:hawawshi-cooked-model`,
   `eg:kofta-grilled-model`, `eg:rice-vermicelli-model`, `eg:salad-green-model`,
   `eg:batatis-fried-model` — and `count` equals rows equals unique ids equals 240
   (`FoodCatalog.read` requires it).
3. Every new row states its per-100 g values, `kind: recipe_estimate`, a positive portion
   weight, and a `nutrition_source` plus one `recipe_components` entry per ingredient, each
   with a published dataset, record id, url and licence. No value is typed by hand: each is
   the weighted mean of its components' published per-100 g values, and `note_ar` shows the
   recipe weights.
4. The five names resolve: `حواوشي`, `كفتة`, `سلطة`, `بطاطس مقلية`, `بطاطا مقلية` and
   `رز بشعرية` return the new rows as top-1 in the fixture.
5. `dataset_version` is `2026-12-19.1`, so `FoodDatasetUpgrade` installs the new rows on an
   existing install instead of no-oping on the same version; `FoodDatasetMigrationTest`
   asserts 240 catalog rows.

## Evidence

- Local replica of `FoodParser.parse` (exact port, `team/reports/` convention): before
  51/60 = 85.0%, after 56/63 = 88.9%, miss list in the PR body.
- CI: `android` run id + SHA on the PR head; `FoodScoreboardTest` and
  `FoodDatasetMigrationTest` green, test count not decreased.
- FDC API read on 2026-12-19 for `170440` (boiled potato flesh: 86 kcal / 1.71 P /
  20.01 C / 0.1 F) and `170000` (raw onion: 40 kcal / 1.1 P / 9.34 C / 0.1 F).

## Rollback

Revert the single commit. The catalog is data plus a version string; nothing reads the new
ids unless they are present, and the migration test returns to 235 rows with the revert.
