---
name: dataset-seed-and-upgrade
description: Use when changing the bundled food catalog, the seed path, USER_COPY rows or the dataset version: keeps seeding idempotent, keeps user edits and snapshots intact, and proves an upgrade changes no logged meal.
---

# Food dataset seeding and upgrade

## When to use
- Adding, editing or removing rows in `app/src/main/assets/egypt-food-offline.json` or the seed path.
- Changing `FoodCatalog`, `Seed`, `FoodDatasetUpgrade` or the `USER_COPY` behaviour.
- Bumping the dataset version.
- A user reports that a logged meal's calories changed after an update.

**Not for**: search ranking and accuracy (food-catalog-accuracy), or the schema change itself (room-migration-gate).

## The state this skill exists to fix
The catalog is 235 Egyptian rows seeded into `foods`, with a `USER_COPY` mechanism that lets a user edit a food without touching the source row, and `FoodDatasetUpgrade.snapshot(...)` which pins the nutrition a meal was logged against so a later dataset change cannot rewrite history. Tests that guard this: `FoodDatasetMigrationTest.kt`, `CopyFoodTest.kt`, `UserCopy202Test.kt`, `BulkFoodEdit208Test.kt`, `ManualFoodTest.kt`. `FoodDatasetMigrationTest.kt` asserts `Backup.backupFormatVersion == current.schema`, which couples the dataset test to the backup version: know that before you bump either.

## The rule
Seeding is idempotent: running it twice changes nothing. A logged meal's nutrition comes from its own snapshot, never from the live row. A dataset upgrade is a versioned, testable event that leaves user copies, manual foods and logged meals untouched.

## Steps
1. Read the current path end to end before editing data:
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/data/FoodCatalog.kt
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/data/Seed.kt
       sed -n '1,80p' app/src/main/java/com/mohammad/sport/data/FoodDatasetUpgrade.kt
2. Check idempotency explicitly: what happens on a second launch with the same dataset version? Rows must be inserted once, keyed by id, with `INSERT OR IGNORE` semantics or an explicit existence check. Test it: seed twice, assert row count unchanged.
3. Preserve user state across an upgrade: `USER_COPY` rows keep their own id and a `copyOfId` link; a dataset change must not overwrite them, and a deleted source row must not orphan them silently.
4. Keep nutrition history pinned: a logged meal stores `nutritionFoodId` pointing at a snapshot row; when the live food changes, `FoodDatasetUpgrade.snapshot` pins the old values to the meal. Any new field on a food must be added to the snapshot too, or the pin is partial.
5. Add the test that matters before touching data: log a meal, change the catalog row's `kcal100`, run the upgrade, assert the meal's calories are unchanged. `CopyFoodTest.kt` and `UserCopy202Test.kt` show the harness.
6. Version the dataset: bump `datasetVersion`, record what changed (added rows, fixed values), and include it in the backup DTO (`Backup.build(..., datasetVersion = ...)`), so a restore can tell which catalog the file expects.
7. Keep the file honest: the JSON is data, not a test fixture. Validate it in a test (every row has id, nameAr, kcal100, and no duplicate ids) so a bad merge fails the build instead of the app.
8. State the effect on the scoreboard: `FoodScoreboardTest.kt` has a floor over 60 queries; a catalog change that lowers it needs a decision, not a lower floor.

## Failure modes this prevents
- A logged meal whose calories silently change after a catalog update.
- A user's edited food overwritten by a re-seed.
- Duplicate rows after a second launch, with two ids for the same food.
- A backup restored against a different catalog generation, showing numbers the user never logged.

## Evidence required before done
- The seed path with its idempotency mechanism, quoted.
- The pinned-nutrition test name and run id.
- Dataset version before and after, and the changelog line.
- Row count before and after, and the validator test result.
- The scoreboard floor and its value after the change.

## Relation to the existing library
- Extends team/skills/fitness-nutrition (formulas and reference tables): **this skill wins** on how the catalog is stored, seeded and upgraded. Use theirs for the nutrition maths.
- Extends .github/skills/data/android-offline-first for the offline seed-and-sync shape, and team/skills/room-schema-change-gate when the change also touches the schema.
